# 工装灯具 Worklights

Minecraft **1.21.1** / NeoForge **21.1.249** 装饰灯具模组，与目标整合包
（`F:\GTNH-2.9.0-Beta2\.minecraft\versions\Create_Industry_and_Pastoral`）版本一致。

- modid：`worklight`
- 显示名：工装灯具 (Worklights)
- 物品示例：`worklight:panel_light`

## 尺寸单位说明（重要）

游戏里有三套「尺寸」概念，别混用：

| 场景 | 单位 | 换算 |
|---|---|---|
| 方块模型 JSON 的 `from` / `to` | **1/16 方块**（Blockbench 里显示成 px） | `16` = 一整格，`2` = 2/16 = 0.125 格 |
| 代码里的 `VoxelShape` / 碰撞箱 | **0.0 ~ 1.0 的方块数（double）** | 2 像素 → `0.125` |
| 贴图 | **像素**，默认 16×16 覆盖一个方块面 | 32/64/128… 为高清材质 |
| 模型 `uv` | 0~16 的贴图空间 | 按贴图实际分辨率缩放 |

> 本文档下面提到的「px」都是指 1/16 方块的模型单位。

## 功能

### 4 种灯型

| 方块 ID | 名称 | 外形尺寸 |
|---|---|---|
| `worklight:panel_light` | 平板灯 | 16×16 薄板，厚 **2/16** 格，外圈 1px 金属框 + 14×14 发光面 |
| `worklight:tube_light` | 长条灯管 | 16 长 × 4 宽 × **1/16** 厚；两端各 1 单位**金属头**，中间 **14×4 发光段**；带 `axis` 属性（x/z），贴地/贴顶时按玩家朝向决定走向 |
| `worklight:can_light` | 吸顶筒灯 | 金属盘直径 **6/16**，其中**发光面 4×4**、外圈 1 单位不发光；厚 **1/16** |
| `worklight:spot_light` | 吸顶射灯 | 金属盘直径 **4/16**，其中**发光面 2×2**、外圈 1 单位不发光；厚 **1/16** |

> 圆盘造型 = 圆形贴图 + `render_type: cutout`。
> 边框和发光面是**两个独立元素**：`rim.png`（金属，不带 tintindex）→ 不会被染料染色；
> `lens_round.png` / `lens_round_off.png`（带 tintindex 0）→ 跟随染料颜色。

### 摆放

贴在**你点击的那个面**上，六个方向都支持（地面、天花板、四周墙壁），自动按朝向旋转模型。

**灯管的朝向**：吸顶/贴地放置时，灯管长度方向与玩家视线**垂直**（面朝南北 → 灯管东西向；面朝东西 → 灯管南北向），
由方块状态里的 `axis`（x/z）决定。

### 交互

| 操作 | 效果 |
|---|---|
| **空手右键** | 无（已取消旧版的开关功能） |
| **扳手 蹲下 + 右键** | 循环切换扳手选中的动作：常开 → 常闭 → RGB1 彩虹流光 → RGB2 循环呼吸 → RGB3 单色呼吸 → **旋转灯具** |
| **扳手 普通右键灯具** | 执行选中的动作（刷模式 / 旋转灯具） |
| **染料右键** | 把灯面染成该染料颜色（16 色；生存消耗 1 个染料、创造不消耗；同色时不消耗也不拦交互；播放原版 `DYE_USE` 音效） |

**旋转灯具（仅灯管）**：在所在平面内转 90° —— 贴顶/贴地时切换长轴（东西↔南北）；墙面安装时切换 横向↔竖向。
对其它灯具使用会提示「旋转仅支持灯管」并无效。

> 交互优先级：**扳手 > 染料 > 空手**。染料改的是方块状态里的 `color`，只作用在发光面（`tintindex: 0`），
> 金属框/金属头不带 tintindex，永远是本色灰金属。

### 关于 `color` 属性（重要）

`color` 取值 0–31：**低 4 位 = 染料颜色（0–15）**，**第 4 位（+16）= 熄灭**。
即 `color=14` 是"点亮的红灯"，`color=30` 是"熄灭的红灯"。

这样编码是为了光影兼容：Iris 的 `block.properties` 每条只允许一个属性过滤，
只有把亮灭并进 `color` 才能让彩色光条目（`worklight:xxx:color=0..15`）**只匹配点亮的灯**，
熄灭的灯（16–31）不命中任何条目，灯面就不会被 BSL 当成发光体。

> ⚠️ 改这个编码会改变方块状态注册表：**旧存档里已经放好的灯需要重新放置**。

### RGB 模式与光色

- RGB1/RGB2 忽略染色 → 光色自动变为**白光**（原染料颜色暂存到 `LampBlockEntity.savedDye`，切回其它模式时恢复）
- RGB3 单色呼吸使用染料颜色 → 光色 = 染色颜色
- BSL 的彩色光按方块状态静态取色，**无法跟随 RGB 动画实时变色**（要动需要写自定义光影）

### 物品模型

4 种灯的物品模型为 `parent: worklight:block/xxx`（3D 方块模型，掉落物在整合包内可正常显示），
并带 `display.gui` 变换（旋转 30°/225°、向上平移居中对齐、缩放 0.75）让薄片模型在物品栏里以斜视角展示；
`display.fixed` 用于物品展示框。

### 五种模式

| 模式 | 行为 |
|---|---|
| **常开 ALWAYS_ON** | 没有红石信号时亮，**有信号时灭** |
| **常闭 ALWAYS_OFF** | 有红石信号时亮，没有信号时灭（与常开相反） |
| **RGB1 彩虹流光** | 仅灯管；沿灯管长度方向按世界坐标取色相，相邻灯管无缝衔接；忽略染色；**红石信号可将其熄灭** |
| **RGB2 循环呼吸** | 仅灯管；整体色相循环 + 亮度呼吸；忽略染色；**红石信号可将其熄灭** |
| **RGB3 单色呼吸** | 仅灯管；用染料颜色做亮度呼吸；**红石信号可将其熄灭** |

> 红石极性：常开与三种 RGB 模式都是「**无信号亮、有信号灭**」；常闭相反（有信号亮）。

- RGB 模式**只对灯管有效**（对其它灯具刷 RGB 会提示「RGB 模式仅支持灯管」）；
- RGB 模式是**纯客户端渲染**（`LampBlockEntity` + `LampGlowRenderer` 在发光面上叠一层动态彩色四边形），
  方块状态/物品本身不变，光照仍按灯管的 15 级计算。

**含水（waterlogged）**：所有灯具都支持放进水里/水流中，水会「住」在方块空间里（和原版台阶一样），
可以直接做泳池灯、水下基地照明；拿桶右键能取回水。

- 亮度：点亮 15，熄灭 0（**每种灯不同**：平板 15 / 灯管 15 / 筒灯 13 / 射灯 7）。
- **挖掘**：硬度 3.5（同灯笼），**空手挖不动**，必须拿工具（剑/斧/镐/锹/锄 + 模组工具，见标签
  `worklight:breaking_tools`），避免"空手右键切开关"时误挖；破坏掉自身 1 个。
- 熄灭时玻璃面自动压暗（换用 `lens_off` 贴图 + 颜色 ×0.85）。
- **碰撞**：全部灯型都有碰撞箱（形状 = 视觉外形）。注意 2 格高通道里：平板灯净高 1.875（能过）、
  筒灯 1.8125（勉强）、灯管 1.75 / 射灯 1.625（**会挡人**）。
- **堆叠**：颜色和模式不做持久化，所以同型灯具堆叠上限 64/组。
- 模型已做面优化：发光板的底面、灯头底面等不可见面不生成，贴墙的那一面带 `cullface`。
- 扳手判定用标签 `worklight:wrenches`，已内置 `#c:tools/wrench`、`#forge:tools/wrench`、
  `create:wrench`、`immersiveengineering:hammer`、`mekanism:configurator`、铁路撬棍等（`required:false`，缺失不报错）。

### 合成（N=铁粒，P=玻璃板，L=荧光素）

| 灯具 | 配方 | 产出 |
|---|---|---|
| 平板灯 | `N N` / `PLP` | ×1 |
| 长条灯管 | `N N` / ` P ` / ` L ` | **×2** |
| 吸顶筒灯 | `N N` / `PLP` / ` L ` | **×4** |
| 吸顶射灯 | `NPN` / `PLP` / `NL ` | **×6** |

> 用铁粒（1 铁锭 → 9 粒）和玻璃板（6 玻璃 → 16 板）压成本：单盏平板灯 ≈ 0.22 铁锭 + 0.75 玻璃。
> 注意 `pattern` 每一行必须**等宽**（少一个字符就会报 `Invalid pattern: each row must be the same width`）。

**荧光素 `worklight:fluorescein`**（灯具核心材料）：红染料 + 绿染料 + 蓝染料 + 红石粉，
无序合成（正好占 2×2）→ **4 个**。贴图由原版红石粉像素重上色为黄绿色。

**工装扳手 `worklight:wrench`**：`I I` / ` N `（2 铁锭 + 1 铁粒）→ 1 把，不可堆叠。
- 右键灯具：常开 → 常闭 → 红石信号 循环
- 左键灯具：**一碰就拆**（`getDestroyProgress` 返回 1.0），方便返工
- 属于 `worklight:wrenches` 标签；该标签同时也被登记进 `worklight:breaking_tools`，
  所以 Create 扳手等第三方扳手同样能挖掉灯具

## 代码结构

```
src/main/java/com/example/worklight/
├── Worklight.java          # 主类（@Mod，MOD_ID = "worklight"）
├── WorklightClient.java    # 客户端：注册颜色处理器
├── ModBlocks.java          # 方块 + 方块物品注册
├── ModCreativeTabs.java    # 创造标签页「工装灯具」
├── ModTags.java            # worklight:wrenches
├── LampBlock.java          # 朝向/颜色/模式/点亮/含水 + 交互 + 红石 + 旋转映射
├── LampKind.java           # 4 种外形与碰撞箱（标准朝上，按 facing 旋转）
├── LampMode.java           # ALWAYS_ON / ALWAYS_OFF / SIGNAL
└── LampColors.java         # 16 色调色板（熄灭压暗到 0.28）

src/main/resources/
├── META-INF/neoforge.mods.toml
├── pack.mcmeta
├── assets/worklight/
│   ├── blockstates/*.json   # 每方块 1152 变体 = 6 朝向 × 16 色 × 3 模式 × 2 点亮 × 2 含水
│   ├── models/block/*.json  # 玻璃面 tintindex 0 → 单贴图染色；*_off 为熄灭模型
│   ├── models/item/*.json
│   ├── textures/block/{metal,lens}.png
│   └── lang/{en_us,zh_cn}.json
└── data/
    ├── worklight/recipe/*.json
    ├── worklight/loot_table/blocks/*.json
    ├── worklight/tags/item/wrenches.json
    └── minecraft/tags/block/mineable/pickaxe.json
```

## 常用命令

```powershell
.\gradlew build      # 输出 build\libs\worklight-1.0.0.jar
.\gradlew runClient  # 带 mod 启动开发客户端
.\gradlew runServer  # 开发服务端
```

## 装进游戏

把 `build\libs\worklight-1.0.0.jar` 放到：

```
F:\GTNH-2.9.0-Beta2\.minecraft\versions\Create_Industry_and_Pastoral\mods\
```

## 环境

- JDK 21：`D:\Java\jdk-21`（必须，别用系统 JDK 25）
- Gradle：`D:\Gradle\gradle-8.14.2`，缓存 `D:\MC mode\.gradle`
- IDEA：`D:\JetBrains\IntelliJ IDEA Community 2025.3`
- `gradle.properties` 里配了 `127.0.0.1:7897` 代理（海外 Maven 直连只有 ~0.15MB/s）

## 改名清单

`gradle.properties`（mod_id / mod_name / mod_group_id）、`settings.gradle`、包名目录、
`Worklight.MOD_ID`、`neoforge.mods.toml` 的 modId、`assets/<modid>`、`data/<modid>`、
以及各 JSON 里的 `worklight:` 命名空间与 lang 的 key 前缀。
