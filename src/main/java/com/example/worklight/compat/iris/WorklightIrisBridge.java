package com.example.worklight.compat.iris;

import com.example.worklight.LampColors;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.neoforged.fml.loading.FMLPaths;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Worklights × Iris 运行时桥。
 *
 * <p>不再修改光影包文件：在 Iris 加载光影包时，把工装灯具的「方块状态 → 彩色光材质 ID」映射
 * 直接注入到 Iris 的内存表里，并按需打开光影包的彩色方块光宏（BSL 约定：{@code MULTICOLORED_BLOCKLIGHT}）。</p>
 *
 * <p>本类<b>不得</b>直接引用任何 Iris 类型（Iris 是可选依赖，且这些钩子要能优雅降级），
 * 所有 Iris 交互都通过反射完成。</p>
 *
 * <h2>BSL 系列彩色光约定（运行时自动识别）</h2>
 * <ul>
 *   <li>{@code shaders/block.properties} 里的 {@code block.15ABC}：{@code 15} = 发光类别，{@code AB} = 子类别，{@code C} = 两位色表下标；</li>
 *   <li>色表在某个 GLSL 文件的 {@code vec3[N] lightColorsRGB = vec3[N](...)} 数组里；</li>
 *   <li>宏名通常为 {@code MULTICOLORED_BLOCKLIGHT}（{@code //#define} 形式，默认关闭）。</li>
 * </ul>
 *
 * <p>灯具的 {@code color} 方块状态把亮灭编码进数值（0–15 亮 / 16–31 灭），所以条目里只要匹配
 * 亮态 {@code color=N} 即可，熄灭的灯不会命中。</p>
 */
public final class WorklightIrisBridge {

    private static final Logger LOG = LoggerFactory.getLogger("worklight-iris");
    private static final String LOG_TAG = "[Worklight/Iris] ";

    /** 灯具方块的注册名（与 {@code ModBlocks} 保持一致） */
    private static final String[] LAMP_BLOCK_IDS = {"panel_light", "tube_light", "can_light", "spot_light"};

    /** 染料颜色数量（与 {@code DyeColor#getId()} 一致） */
    private static final int DYE_COUNT = 16;

    /** BSL 约定：发光类别 150 + 两位色表下标 → 15000 + 下标 */
    private static final int LIGHT_CATEGORY_BASE = 15000;

    /**
     * BSL 10 系列 50 色表下人工调好的映射（1 基下标）。
     * 当检测到的色表与 BSL 标准表一致时直接使用，保持既有观感。
     */
    private static final int[] BSL50_DYE_INDEX = {
            25, // 0  白
            2,  // 1  橙
            22, // 2  品红
            20, // 3  淡蓝
            3,  // 4  黄
            4,  // 5  黄绿
            23, // 6  粉红
            50, // 7  灰
            25, // 8  淡灰
            7,  // 9  青
            10, // 10 紫
            9,  // 11 蓝
            14, // 12 棕
            5,  // 13 绿
            1,  // 14 红
            50  // 15 黑
    };

    private static final Pattern BLOCK_KEY = Pattern.compile("(?m)^\\s*block\\.(\\d{4,5})\\s*=");
    private static final Pattern COLOR_TABLE = Pattern.compile(
            "lightColorsRGB\\s*=\\s*vec3\\s*\\[\\s*(\\d+)\\s*]\\s*\\((.*?)\\)\\s*;", Pattern.DOTALL);
    private static final Pattern VEC3 = Pattern.compile(
            "vec3\\(\\s*(-?[0-9.]+)\\s*,\\s*(-?[0-9.]+)\\s*,\\s*(-?[0-9.]+)\\s*\\)");
    private static final Pattern BLOCKLIGHT_MACRO = Pattern.compile(
            "\\b([A-Z][A-Z0-9_]*COLOR[A-Z0-9_]*BLOCKLIGHT[A-Z0-9_]*)\\b");
    private static final String DEFAULT_DEFINE = "MULTICOLORED_BLOCKLIGHT";

    /** 光影包分析结果缓存（key: 路径 + 修改时间） */
    private static final Map<String, PackAnalysis> ANALYSIS_CACHE = new ConcurrentHashMap<>();
    private static final Set<String> LOGGED_SKIPS = ConcurrentHashMap.newKeySet();

    private WorklightIrisBridge() {
    }

    // ------------------------------------------------------------------
    // 对外入口（由 Mixin 调用）
    // ------------------------------------------------------------------

    /**
     * 钩子 A：Iris 的 {@code IdMap} 构建完成后，把灯具的彩色光映射追加进 {@code blockPropertiesMap}。
     *
     * @param shaderPath        光影包根目录（Iris 解压后的临时目录或光影包目录）
     * @param blockPropertiesMap Iris {@code IdMap.blockPropertiesMap}（{@code int → List<BlockEntry>}）
     */
    public static void injectBlockEntries(Path shaderPath, Object blockPropertiesMap) {
        try {
            Config cfg = Config.get();
            if (!cfg.enabled || shaderPath == null || blockPropertiesMap == null) {
                return;
            }
            PackAnalysis analysis = analyzeCached(shaderPath);
            if (!analysis.supported) {
                logSkipOnce(shaderPath, analysis.reason);
                return;
            }

            Map<Integer, List<Object>> map = castMap(blockPropertiesMap);
            if (containsWorklightEntry(map)) {
                LOG.info("{}光影包 {} 已包含 worklight 条目（旧版补丁包），跳过注入；建议恢复为原版光影包。",
                        LOG_TAG, describe(shaderPath));
                return;
            }

            Method parse = Class.forName("net.irisshaders.iris.shaderpack.materialmap.BlockEntry")
                    .getMethod("parse", String.class);

            int[] dyeIndex = resolveDyeIndexes(analysis, cfg);
            int injected = 0;
            for (int dye = 0; dye < DYE_COUNT; dye++) {
                int tableIndex = dyeIndex[dye];
                if (tableIndex <= 0) {
                    continue;
                }
                int key = LIGHT_CATEGORY_BASE + tableIndex;
                // Iris 解析出来的列表不可变（例如 ImmutableList），必须复制成可变的再追加
                List<Object> existing = map.get(key);
                List<Object> entries = existing == null ? new ArrayList<>() : new ArrayList<>(existing);
                for (String blockId : LAMP_BLOCK_IDS) {
                    Object entry = parse.invoke(null, "worklight:" + blockId + ":color=" + dye);
                    if (entry != null) {
                        entries.add(entry);
                        injected++;
                    }
                }
                map.put(key, entries);
            }
            if (injected > 0) {
                LOG.info("{}光影包 {}：识别到彩色方块光约定（色表 {} 项，宏 {}），已注入 {} 条灯具映射。",
                        LOG_TAG, describe(shaderPath), analysis.colorTable.size(), analysis.defineName, injected);
                if (cfg.debug) {
                    LOG.info("{}染料 → 色表下标：{}", LOG_TAG, java.util.Arrays.toString(dyeIndex));
                }
            }
        } catch (Throwable t) {
            if (Config.get().debug) {
                LOG.warn("{}注入灯具彩色光映射失败（已忽略，灯具仍按原版光照工作）", LOG_TAG, t);
            } else {
                LOG.warn("{}注入灯具彩色光映射失败（已忽略，灯具仍按原版光照工作）：{}（开启 config/worklight-iris.json 的 debug 可看堆栈）", LOG_TAG, t.toString());
            }
        }
    }

    /**
     * 钩子 B：Iris 即将加载某个光影包之前，如果该包支持彩色方块光且用户没有显式关闭，
     * 就把彩色光宏（如 {@code MULTICOLORED_BLOCKLIGHT}）加入 Iris 的选项队列。
     *
     * @param packName 光影包文件名（相对 shaderpacks 目录）
     */
    public static void beforeShaderPackLoad(String packName) {
        try {
            Config cfg = Config.get();
            if (!cfg.enabled || !cfg.enableColoredLightDefine || packName == null || packName.isBlank()) {
                return;
            }
            Class<?> iris = Class.forName("net.irisshaders.iris.Iris");
            Path dir = (Path) iris.getMethod("getShaderpacksDirectory").invoke(null);
            if (dir == null) {
                return;
            }
            Path packPath = dir.resolve(packName);
            if (!Files.exists(packPath)) {
                return;
            }
            PackAnalysis analysis = analyzeCached(packPath);
            if (!analysis.supported) {
                logSkipOnce(packPath, analysis.reason);
                return;
            }
            Object queueObj = iris.getMethod("getShaderPackOptionQueue").invoke(null);
            if (!(queueObj instanceof Map<?, ?> rawQueue)) {
                return;
            }
            @SuppressWarnings("unchecked")
            Map<String, String> queue = (Map<String, String>) rawQueue;
            if (!queue.containsKey(analysis.defineName)) {
                queue.put(analysis.defineName, "true");
                LOG.info("{}光影包 {}：启用彩色方块光选项 {} = true。", LOG_TAG, packName, analysis.defineName);
            }
        } catch (Throwable t) {
            LOG.warn("{}设置彩色方块光选项失败（已忽略）：{}", LOG_TAG, t.toString());
        }
    }

    // ------------------------------------------------------------------
    // 光影包分析
    // ------------------------------------------------------------------

    private record PackAnalysis(boolean supported, String reason, String defineName, List<double[]> colorTable) {
        static PackAnalysis unsupported(String reason) {
            return new PackAnalysis(false, reason, null, List.of());
        }
    }

    private static PackAnalysis analyzeCached(Path packPath) {
        String key = cacheKey(packPath);
        PackAnalysis cached = ANALYSIS_CACHE.get(key);
        if (cached != null) {
            return cached;
        }
        PackAnalysis analysis;
        try {
            analysis = analyze(packPath);
        } catch (Throwable t) {
            analysis = PackAnalysis.unsupported("分析失败: " + t);
        }
        ANALYSIS_CACHE.put(key, analysis);
        return analysis;
    }

    private static String cacheKey(Path packPath) {
        // zipfs 里的光影包路径都是 "/shaders"，必须用 URI（含 zip 文件名）区分不同光影包
        String base;
        try {
            base = packPath.toUri().toString();
        } catch (Throwable t) {
            base = packPath.toAbsolutePath().toString();
        }
        String mtime = "";
        try {
            mtime = Long.toString(Files.getLastModifiedTime(packPath).toMillis());
        } catch (Throwable ignored) {
            // 路径可能无效，交给 analyze 处理
        }
        return base + "@" + mtime;
    }

    private static PackAnalysis analyze(Path packPath) throws IOException {
        try (PackSource src = PackSource.open(packPath)) {
            String blockProps = src.read("block.properties");
            if (blockProps == null) {
                return PackAnalysis.unsupported("没有 block.properties");
            }

            boolean hasColoredIds = false;
            Matcher keyMatcher = BLOCK_KEY.matcher(blockProps);
            while (keyMatcher.find()) {
                int id = Integer.parseInt(keyMatcher.group(1));
                if (id >= 15000 && id < 16000 && id % 100 >= 1 && id % 100 <= 50) {
                    hasColoredIds = true;
                    break;
                }
            }
            if (!hasColoredIds) {
                return PackAnalysis.unsupported("block.properties 里没有 BSL 风格彩色光条目 (block.15xx)");
            }

            List<double[]> colorTable = null;
            String defineName = null;

            // 优先看常见位置，避免整包扫描（路径均相对 shaders 目录）
            for (String candidate : List.of(
                    "lib/color/blocklightColor.glsl",
                    "lib/settings.glsl",
                    "shaders.properties")) {
                String text = src.read(candidate);
                if (text == null) {
                    continue;
                }
                if (colorTable == null) {
                    colorTable = parseColorTable(text);
                }
                if (defineName == null) {
                    defineName = findDefineName(text);
                }
            }

            if (colorTable == null || defineName == null) {
                for (String relative : src.list(".glsl")) {
                    if (colorTable != null && defineName != null) {
                        break;
                    }
                    String text = src.read(relative);
                    if (text == null) {
                        continue;
                    }
                    if (colorTable == null && text.contains("lightColorsRGB")) {
                        colorTable = parseColorTable(text);
                    }
                    if (defineName == null && text.contains("BLOCKLIGHT")) {
                        defineName = findDefineName(text);
                    }
                }
            }

            if (colorTable == null || colorTable.size() < 8) {
                return PackAnalysis.unsupported("找不到彩色光颜色表 (lightColorsRGB)");
            }
            if (defineName == null) {
                return PackAnalysis.unsupported("找不到彩色方块光宏定义");
            }
            return new PackAnalysis(true, "ok", defineName, colorTable);
        }
    }

    private static List<double[]> parseColorTable(String text) {
        if (!text.contains("lightColorsRGB")) {
            return null;
        }
        Matcher matcher = COLOR_TABLE.matcher(text);
        if (!matcher.find()) {
            return null;
        }
        List<double[]> table = new ArrayList<>();
        Matcher vec = VEC3.matcher(matcher.group(2));
        while (vec.find()) {
            table.add(new double[]{
                    Double.parseDouble(vec.group(1)),
                    Double.parseDouble(vec.group(2)),
                    Double.parseDouble(vec.group(3))
            });
        }
        return table.isEmpty() ? null : table;
    }

    private static String findDefineName(String text) {
        if (text.contains(DEFAULT_DEFINE)) {
            return DEFAULT_DEFINE;
        }
        Matcher matcher = BLOCKLIGHT_MACRO.matcher(text);
        if (matcher.find()) {
            return matcher.group(1);
        }
        return null;
    }

    /** 色表与 BSL 10 系列标准 50 色表一致？ */
    private static boolean matchesBsl50(List<double[]> table) {
        if (table.size() != 50) {
            return false;
        }
        double[][] anchors = {{4.0, 1.0, 1.0}, {4.0, 4.0, 4.0}, {1.0, 1.0, 1.0}};
        int[] positions = {0, 24, 49};
        for (int i = 0; i < anchors.length; i++) {
            double[] entry = table.get(positions[i]);
            for (int c = 0; c < 3; c++) {
                if (Math.abs(entry[c] - anchors[i][c]) > 0.05) {
                    return false;
                }
            }
        }
        return true;
    }

    private static int[] resolveDyeIndexes(PackAnalysis analysis, Config cfg) {
        int[] result = new int[DYE_COUNT];
        List<double[]> table = analysis.colorTable;
        boolean bsl50 = matchesBsl50(table);
        for (int dye = 0; dye < DYE_COUNT; dye++) {
            Integer override = cfg.dyeOverrides.get(dye);
            int index;
            if (override != null) {
                index = override;
            } else if (bsl50) {
                index = BSL50_DYE_INDEX[dye];
            } else {
                index = nearestIndex(table, LampColors.forState(dye, true));
            }
            if (index < 1 || index > table.size()) {
                index = 0; // 该染料不参与映射
            }
            result[dye] = index;
        }
        return result;
    }

    /**
     * 在色表里找与染料颜色最接近的下标（1 基）。
     * 有彩色相按归一化 RGB（sRGB 空间）比色相；近白色/近灰色选最亮的近中性条目。
     */
    private static int nearestIndex(List<double[]> table, int rgb) {
        double r = ((rgb >> 16) & 0xFF) / 255.0;
        double g = ((rgb >> 8) & 0xFF) / 255.0;
        double b = (rgb & 0xFF) / 255.0;
        double max = Math.max(r, Math.max(g, b));
        double min = Math.min(r, Math.min(g, b));
        boolean neutral = (max - min) / Math.max(max, 1e-9) < 0.12;

        int best = 1;
        double bestScore = Double.MAX_VALUE;
        for (int i = 0; i < table.size(); i++) {
            double[] t = table.get(i);
            double score;
            if (neutral) {
                double chromaPenalty = 5.0 * (sq(t[0] - t[1]) + sq(t[1] - t[2]));
                score = -luminance(t) + chromaPenalty * 10.0;
            } else {
                score = chromaDistance(r, g, b, t);
            }
            if (score < bestScore) {
                bestScore = score;
                best = i + 1;
            }
        }
        return best;
    }

    private static double chromaDistance(double r, double g, double b, double[] t) {
        double sumA = Math.max(r + g + b, 1e-9);
        double sumB = Math.max(t[0] + t[1] + t[2], 1e-9);
        double dr = r / sumA - t[0] / sumB;
        double dg = g / sumA - t[1] / sumB;
        double db = b / sumA - t[2] / sumB;
        return dr * dr + dg * dg + db * db;
    }

    private static double luminance(double[] color) {
        return 0.2126 * color[0] + 0.7152 * color[1] + 0.0722 * color[2];
    }

    private static double sq(double v) {
        return v * v;
    }

    // ------------------------------------------------------------------
    // 辅助
    // ------------------------------------------------------------------

    @SuppressWarnings("unchecked")
    private static Map<Integer, List<Object>> castMap(Object map) {
        return (Map<Integer, List<Object>>) map;
    }

    private static boolean containsWorklightEntry(Map<Integer, List<Object>> map) {
        for (List<Object> entries : map.values()) {
            if (entries == null) {
                continue;
            }
            for (Object entry : entries) {
                if (entry != null && String.valueOf(entry).contains("worklight:")) {
                    return true;
                }
            }
        }
        return false;
    }

    private static String describe(Path path) {
        Path fileName = path.getFileName();
        String name = fileName == null ? "" : fileName.toString();
        // Iris 传给 IdMap 的是 zipfs 内的 "/shaders" 或包内 shaders 目录，文件名没有辨识度，改用 URI
        if (name.isEmpty() || "shaders".equals(name)) {
            try {
                return path.toUri().toString();
            } catch (Throwable t) {
                return path.toString();
            }
        }
        return name;
    }

    private static void logSkipOnce(Path path, String reason) {
        String key = describe(path);
        if (LOGGED_SKIPS.add(key)) {
            LOG.info("{}光影包 {} 不支持彩色方块光（{}），灯具在它下面只发白光（原版光照）。",
                    LOG_TAG, key, reason);
        }
    }

    // ------------------------------------------------------------------
    // 配置 config/worklight-iris.json
    // ------------------------------------------------------------------

    static final class Config {
        private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
        private static volatile Config instance;

        boolean enabled = true;
        boolean enableColoredLightDefine = true;
        boolean debug = false;
        final Map<Integer, Integer> dyeOverrides = new LinkedHashMap<>();

        static Config get() {
            Config local = instance;
            if (local == null) {
                synchronized (Config.class) {
                    local = instance;
                    if (local == null) {
                        local = load();
                        instance = local;
                    }
                }
            }
            return local;
        }

        private static Config load() {
            Config cfg = new Config();
            try {
                Path file = FMLPaths.CONFIGDIR.get().resolve("worklight-iris.json");
                if (!Files.exists(file)) {
                    Files.createDirectories(file.getParent());
                    Files.writeString(file, defaultJson(), StandardCharsets.UTF_8);
                    return cfg;
                }
                JsonElement root = GSON.fromJson(Files.readString(file, StandardCharsets.UTF_8), JsonElement.class);
                if (root == null || !root.isJsonObject()) {
                    return cfg;
                }
                JsonObject obj = root.getAsJsonObject();
                if (obj.has("enabled")) {
                    cfg.enabled = obj.get("enabled").getAsBoolean();
                }
                if (obj.has("enableColoredLightDefine")) {
                    cfg.enableColoredLightDefine = obj.get("enableColoredLightDefine").getAsBoolean();
                }
                if (obj.has("debug")) {
                    cfg.debug = obj.get("debug").getAsBoolean();
                }
                if (obj.has("dyeOverrides") && obj.get("dyeOverrides").isJsonObject()) {
                    for (Map.Entry<String, JsonElement> e : obj.getAsJsonObject("dyeOverrides").entrySet()) {
                        try {
                            cfg.dyeOverrides.put(Integer.parseInt(e.getKey()), e.getValue().getAsInt());
                        } catch (Exception ignored) {
                            // 忽略无效配置项
                        }
                    }
                }
            } catch (Throwable t) {
                LOG.warn("{}读取 config/worklight-iris.json 失败，使用默认配置：{}", LOG_TAG, t.toString());
            }
            return cfg;
        }

        private static String defaultJson() {
            Map<String, Object> root = new LinkedHashMap<>();
            root.put("enabled", true);
            root.put("enableColoredLightDefine", true);
            root.put("debug", false);
            root.put("dyeOverrides", new HashMap<String, Integer>());
            return GSON.toJson(root);
        }
    }

    // ------------------------------------------------------------------
    // 光影包文件读取（包根目录 / shaders 目录 / zipfs / 真实 zip 四种形态）
    // ------------------------------------------------------------------

    /**
     * 读取光影包的 shaders 目录。{@code read}/{@code list} 的相对路径一律<b>相对 shaders 目录</b>
     * （例如 {@code block.properties}、{@code lib/color/blocklightColor.glsl}）。
     */
    private interface PackSource extends AutoCloseable {
        String read(String relativePath);

        /** 列出 shaders 目录下所有以 suffix 结尾的文件（返回相对 shaders 目录的路径） */
        List<String> list(String suffix);

        @Override
        void close();

        static PackSource open(Path path) throws IOException {
            if (Files.isDirectory(path)) {
                // Iris 传给 IdMap 的通常是 shaders 目录本身（目录光影包，或 zipfs 里的 /shaders）
                if (Files.isRegularFile(path.resolve("block.properties"))) {
                    return new DirectorySource(path);
                }
                // 传的是光影包根目录（含 shaders/ 子目录）
                Path inner = path.resolve("shaders");
                if (Files.isDirectory(inner)) {
                    return new DirectorySource(inner);
                }
                return new DirectorySource(path);
            }
            // 真实 zip 光影包文件（例如 shaderpacks/xxx.zip）
            return new ZipSource(path);
        }
    }

    private static final class DirectorySource implements PackSource {
        private final Path shaderDir;

        DirectorySource(Path shaderDir) {
            this.shaderDir = shaderDir;
        }

        @Override
        public String read(String relativePath) {
            try {
                Path file = shaderDir.resolve(relativePath);
                if (!Files.isRegularFile(file) || Files.size(file) > 4 * 1024 * 1024) {
                    return null;
                }
                return Files.readString(file, StandardCharsets.UTF_8);
            } catch (Throwable t) {
                return null;
            }
        }

        @Override
        public List<String> list(String suffix) {
            List<String> out = new ArrayList<>();
            if (!Files.isDirectory(shaderDir)) {
                return out;
            }
            try (Stream<Path> stream = Files.walk(shaderDir)) {
                stream.filter(Files::isRegularFile)
                        .filter(p -> p.getFileName().toString().endsWith(suffix))
                        .forEach(p -> out.add(shaderDir.relativize(p).toString().replace('\\', '/')));
            } catch (Throwable ignored) {
                // 忽略遍历错误
            }
            return out;
        }

        @Override
        public void close() {
            // nothing to close
        }
    }

    private static final class ZipSource implements PackSource {
        private final ZipFile zip;

        ZipSource(Path path) throws IOException {
            this.zip = new ZipFile(path.toFile());
        }

        private static final String PREFIX = "shaders/";

        @Override
        public String read(String relativePath) {
            ZipEntry entry = zip.getEntry(PREFIX + relativePath);
            if (entry == null || entry.isDirectory() || entry.getSize() > 4 * 1024 * 1024) {
                return null;
            }
            try (InputStream in = zip.getInputStream(entry)) {
                return new String(in.readAllBytes(), StandardCharsets.UTF_8);
            } catch (Throwable t) {
                return null;
            }
        }

        @Override
        public List<String> list(String suffix) {
            List<String> out = new ArrayList<>();
            zip.stream()
                    .filter(e -> !e.isDirectory())
                    .map(ZipEntry::getName)
                    .filter(n -> n.startsWith(PREFIX) && n.endsWith(suffix))
                    .forEach(n -> out.add(n.substring(PREFIX.length())));
            return out;
        }

        @Override
        public void close() {
            try {
                zip.close();
            } catch (IOException ignored) {
                // 忽略关闭错误
            }
        }
    }
}
