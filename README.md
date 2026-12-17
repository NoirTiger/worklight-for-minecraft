# Worklights（工装灯具）

[![Build](https://github.com/NoirTiger/worklight-for-minecraft/actions/workflows/build.yml/badge.svg)](https://github.com/NoirTiger/worklight-for-minecraft/actions/workflows/build.yml)
[![License](https://img.shields.io/badge/license-MIT-blue.svg)](LICENSE)
[![Minecraft](https://img.shields.io/badge/Minecraft-1.21.1-green.svg)](https://www.minecraft.net/)
[![NeoForge](https://img.shields.io/badge/NeoForge-21.1.x-orange.svg)](https://neoforged.net/)

针对 **Minecraft 1.21.1 / NeoForge 21.1.x** 的工装风装饰灯具模组：
4 种灯具 × 16 色染色 × 5 种模式（含 RGB 动画）× 红石控制 + 含水支持。

> **⚠️ 重要：染色灯的「彩色光」需要光影包支持。**
> 模组本身只提供发光方块（原版光照等级，发白光）；**彩色方块光必须由光影包实现**。
> 客户端安装 **Iris** 并使用 **BSL Shaders v10.1.x（推荐）** 等支持彩色方块光、采用 BSL "Colored Light Data" 约定的光影包时，
> 模组会在运行时**自动注入**灯具映射并打开光影包的彩色光开关（**无需修改光影包文件**）；
> 没有光影包 / 光影包不支持彩色方块光时，灯具**自动降级为原版白光**，不报错、不崩溃。详见 [彩色光与光影包](#彩色光与光影包重要)。

![Worklights showcase](docs/showcase.jpg)

## 特性

### 4 种灯具

| 方块 | 名称 | 外形 |
|---|---|---|
| `worklight:panel_light` | 平板灯 | 16×16 薄板，厚 2/16 格；外圈 1px 金属框 + 14×14 发光面 |
| `worklight:tube_light` | 长条灯管 | 16×4，厚 1/16 格；两端金属头，中间 14×4 发光段 |
| `worklight:can_light` | 吸顶筒灯 | 直径 6/16 圆盘（发光面 4×4），厚 1/16 |
| `worklight:spot_light` | 吸顶射灯 | 直径 4/16 圆盘（发光面 2×2），厚 1/16 |

- 亮度等级：平板灯 15 / 灯管 15 / 筒灯 13 / 射灯 7（熄灭为 0）
- 六向贴面摆放；灯管吸顶/贴地时按玩家朝向自动选择走向（东西/南北）
- 全部支持含水（可放在水里当泳池灯）

### 交互

| 操作 | 效果 |
|---|---|
| **扳手 蹲下 + 右键** | 循环切换扳手选中的动作：常开 → 常闭 → RGB1 彩虹流光 → RGB2 循环呼吸 → RGB3 单色呼吸 → 旋转灯具 |
| **扳手 普通右键灯具** | 把选中的动作作用到灯具上（RGB 与旋转仅灯管有效） |
| **染料右键** | 染色（16 色，只染发光面，金属件保持本色） |
| **空手右键** | 无操作 |
| **左键** | 空手挖不动；任意工具 / 扳手可挖（扳手一碰即拆） |

### 5 种模式

| 模式 | 说明 |
|---|---|
| **常开** | 无红石信号时亮，**有信号时灭** |
| **常闭** | 有红石信号时亮，无信号时灭 |
| **RGB1 彩虹流光** | 仅灯管；色相沿长度方向按世界坐标取值，相邻灯管首尾无缝衔接；忽略染色 |
| **RGB2 循环呼吸** | 仅灯管；整体色相循环 + 亮度呼吸 |
| **RGB3 单色呼吸** | 仅灯管；使用染料颜色 + 亮度呼吸 |

- 所有模式都受红石控制（RGB 与常开同极性：无信号亮、有信号灭）
- **旋转灯具**（仅灯管）：贴顶/贴地切换长轴（东西↔南北），墙面切换横向↔竖向

### 合成

`I = 铁锭`、`N = 铁粒`、`P = 玻璃板`、`L = 荧光素`

| 产物 | 配方 | 产出 |
|---|---|---|
| 平板灯 `panel_light` | `N N` / `PLP` | ×1 |
| 长条灯管 `tube_light` | `N N` / ` P ` / ` L ` | ×2 |
| 吸顶筒灯 `can_light` | `N N` / `PLP` / ` L ` | ×4 |
| 吸顶射灯 `spot_light` | `NPN` / `PLP` / `NL ` | ×6 |
| 荧光素 `fluorescein` | 红染料 + 绿染料 + 蓝染料 + 红石粉（无序） | ×4 |
| 工装扳手 `wrench` | `I I` / ` N ` | ×1 |

## 安装

1. 安装 **Minecraft 1.21.1** + **NeoForge 21.1.x**（Java 21）
2. 把 [`worklight-1.1.0.jar`](https://github.com/NoirTiger/worklight-for-minecraft/releases)（或自行构建的 jar）放进 `mods/` 目录
3. （可选）安装 **Iris Shaders** 并启用支持彩色方块光的光影包，见下一节

## 彩色光与光影包（重要）

**染色灯的彩色光不是原版能力，必须由光影包实现。** 模组自身只负责：

- 灯具方块本身的发光（原版光照等级：平板灯 / 灯管 15、筒灯 13、射灯 7，即白光）；
- 在 **Iris** 加载光影包时，把「灯具方块状态 → 彩色光材质 ID」映射**运行时注入**到 Iris 的内存表（**不修改光影包文件**，换包 / 更新光影包零维护），并按需打开光影包的彩色方块光开关。

### 环境要求

- 客户端安装 **Iris Shaders**（实测版本 1.8.14；作为可选依赖，未安装时模组其它功能不受影响）
- 当前光影包支持彩色方块光，且采用 **BSL 的 "Colored Light Data" 约定**：
  `shaders/block.properties` 的 `block.15xxx` 条目 + GLSL 里的 `lightColorsRGB` 颜色表 + `MULTICOLORED_BLOCKLIGHT` 宏

### 当前推荐 / 实测可用的光影包

| 光影包 | 状态 | 说明 |
|---|---|---|
| **BSL Shaders v10.1.x**（如 `BSL_v10.1.3`） | ✅ **推荐** | 主要适配目标；50 色表使用内置的精调染料映射 |
| BSL Shaders Classic v10.0 | ✅ 可用 | 与 BSL 10.1.x 同约定、同 50 色表，自动识别 |
| 其它 BSL 10 系衍生包 | ⚠️ 未逐一验证 | 只要保留 `block.15xxx` + `lightColorsRGB` + `MULTICOLORED_BLOCKLIGHT` 约定即可被自动识别，日志里会出现 `已注入 N 条灯具映射` |

### 已知不支持彩色光的光影包（会自动降级为白光）

| 光影包 | 原因 |
|---|---|
| Complementary Reimagined / Unbound | 彩色光写死在 `GetVoxelIDs(mat)` / `GetSpecialBlocklightColor()` 中，`block.properties` 不使用 `block.15xxx` |
| Rethinking Voxels | Complementary 派生，同上 |
| Photon | 自带的 LPV 彩色光照实现 |
| Bliss | Chocapic13 系 LPV 体素化彩色光，并非 BSL 约定 |
| Just Colored Lighting | 自定义 `block.1003x` 材质分组 |
| Solas | 只有全局「方块光颜色」RGB 调节，没有逐方块彩色光 |
| miniature-shader 等 | 无彩色方块光实现 |

### 降级机制

每个光影包加载时，桥接会读取它的 `shaders/` 目录做探测：

- **支持**：
  - 自动打开彩色方块光选项（如 `MULTICOLORED_BLOCKLIGHT=true`，会记录到该包在 `shaderpacks/` 下对应的 `.txt` 选项文件里）；
  - 把 4 种灯 × 16 色 × 亮态（`color=0..15`，熄灭态 `16..31` 不会命中）共 64 条映射**追加**到 Iris 材质表对应 ID 的列表里（不覆盖光影包原有的原版彩色光映射）。
- **不支持**：记录一条日志后跳过（`不支持彩色方块光…灯具在它下面只发白光`），**不改动光影包设置**；灯具继续按原版光照等级发白光 + 模组自带的灯面渲染光晕，**不会报错或崩溃**。
- **未安装 Iris / 未开启光影**：同不支持，只发原版白光。
- **旧版补丁包检测**：若光影包里已经带有 `worklight:` 条目（1.0.0 的补丁脚本留下的），桥接会识别并跳过注入，并在日志里提示恢复原版光影包。

### 旧版「补丁脚本」已废弃

1.0.0 时代需要用 `patch_worklights_shaders.ps1` 直接改写光影包 zip（并生成 `.bak` 备份），该做法已被运行时注入取代、脚本已移除。
如果之前打过补丁：把 `shaderpacks/xxx.zip.bak` 改回 `xxx.zip`（删除被打补丁的 zip）即可恢复原版光影包。

### 局限

- 彩色光按方块状态**静态取色**：RGB1 / RGB2 动画模式下彩色光仍为白光（灯面本身照常播放动画），RGB3 使用染料颜色；
- 彩色方块光受光影包自身的距离 / 性能设置限制；BSL 下需要启用实时阴影（`SHADOW`）；
- 若色表里没有精确同色项，染料色会匹配到表中色相最接近的项，可在配置中手动覆盖。

### 配置 `config/worklight-iris.json`

首次加载光影包时自动生成：

```json
{
  "enabled": true,
  "enableColoredLightDefine": true,
  "debug": false,
  "dyeOverrides": {}
}
```

| 字段 | 说明 |
|---|---|
| `enabled` | 是否启用 Iris 桥接（关闭后只发原版白光，不再注入映射 / 修改选项） |
| `enableColoredLightDefine` | 是否自动打开光影包的彩色方块光宏（如 `MULTICOLORED_BLOCKLIGHT`） |
| `debug` | 输出更详细的日志（异常堆栈、染料 → 色表下标映射） |
| `dyeOverrides` | 手动覆盖「染料下标（0–15）→ 色表下标（1 基）」，例如 `{"14": 1}` |

### 日志标识

桥接日志统一以 `[Worklight/Iris]` 前缀写入 `logs/latest.log`：

- `…识别到彩色方块光约定（色表 50 项，宏 MULTICOLORED_BLOCKLIGHT），已注入 64 条灯具映射`
- `…不支持彩色方块光（…），灯具在它下面只发白光（原版光照）`
- `…启用彩色方块光选项 MULTICOLORED_BLOCKLIGHT = true`

## 从源码构建

需要 **JDK 21**，Gradle 使用仓库自带的 wrapper：

```bash
./gradlew build        # 产物: build/libs/worklight-1.1.0.jar
./gradlew runClient    # 开发客户端
./gradlew runServer    # 开发服务端
```

> 如果网络需要代理，把代理写在本机的 `~/.gradle/gradle.properties` 里（不要改仓库里的 `gradle.properties`）。

## 项目结构

```
src/main/java/com/example/worklight/            模组源码（方块、模式、扳手、BER 渲染器…）
src/main/java/com/example/worklight/compat/iris  Iris 运行时桥（光影包探测 / 色表解析 / 映射注入 / Mixin，可选依赖）
src/main/resources/worklight.mixins.json         客户端 Mixin 配置（仅在检测到 Iris 时生效）
src/main/resources/                              资源与数据（blockstates / models / textures / recipes / lang …）
docs/                                            README 用截图
```

## 许可证

[MIT](LICENSE) © 2026 NoirTiger
