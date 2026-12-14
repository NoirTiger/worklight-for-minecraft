# Worklights（工装灯具）

[![Build](https://github.com/NoirTiger/worklight-for-minecraft/actions/workflows/build.yml/badge.svg)](https://github.com/NoirTiger/worklight-for-minecraft/actions/workflows/build.yml)
[![License](https://img.shields.io/badge/license-MIT-blue.svg)](LICENSE)
[![Minecraft](https://img.shields.io/badge/Minecraft-1.21.1-green.svg)](https://www.minecraft.net/)
[![NeoForge](https://img.shields.io/badge/NeoForge-21.1.x-orange.svg)](https://neoforged.net/)

针对 **Minecraft 1.21.1 / NeoForge 21.1.x** 的工装风装饰灯具模组：
4 种灯具 × 16 色染色 × 5 种模式（含 RGB 动画）× 红石控制 + 含水支持。

![In-game room with lamps](docs/screenshot-room.jpg)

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

![RGB rainbow flow along a row of tubes](docs/screenshot-rgb-flow.jpg)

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
2. 把 [`worklight-1.0.0.jar`](https://github.com/NoirTiger/worklight-for-minecraft/releases)（或自行构建的 jar）放进 `mods/` 目录

## 从源码构建

需要 **JDK 21**，Gradle 使用仓库自带的 wrapper：

```bash
./gradlew build        # 产物: build/libs/worklight-1.0.0.jar
./gradlew runClient    # 开发客户端
./gradlew runServer    # 开发服务端
```

> 如果网络需要代理，把代理写在本机的 `~/.gradle/gradle.properties` 里（不要改仓库里的 `gradle.properties`）。

## 与光影的兼容（BSL 彩色方块光）

原版光照没有颜色。本模组在 **BSL v10 系列光影（配合 Colorwheel）** 下可以把染色灯具的光变成对应颜色：

- 彩色光通过 `shaders/block.properties` 的 `block.150xx` 条目实现；条目**不含** `lit` 过滤，因此方块状态把亮灭编码进 `color`（`0–15` = 点亮，`16–31` = 熄灭），熄灭的灯不会命中，不会被当成发光体。
- BSL 默认关闭 `MULTICOLORED_BLOCKLIGHT`，需要启用（补丁脚本会一并处理）。
- 局限：彩色光按方块状态**静态取色**，RGB1/RGB2 动画无法驱动彩色光（它们发白光），RGB3 发染色颜色。

`patch_worklights_shaders.ps1`（Windows PowerShell）可以自动给 shaderpacks 目录下的 BSL 系列光影打补丁并启用选项：

```powershell
powershell -File patch_worklights_shaders.ps1 -ShaderpacksDir "你的整合包\.minecraft\shaderpacks"
```

## 项目结构

```
src/main/java/com/example/worklight/   模组源码（方块、模式、扳手、BER 渲染器…）
src/main/resources/                    资源与数据（blockstates / models / textures / recipes / lang …）
docs/                                  README 用截图
```

## 许可证

[MIT](LICENSE) © 2026 NoirTiger
