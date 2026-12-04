# Entity List — Meteor Client 独立附加模组

一个独立的 Meteor Client addon：在 HUD 中分两段显示

1. **玩家**：`名字 HP 距离`
2. **掉落物 + 实体**：混合排列，按名称显示，格式 `名字 [x数量]`

掉落物按实际物品聚合总数量，实体按类型聚合数量。

## 演示

![Entity List HUD 演示](docs/demo.gif)

## 兼容性

- **1.3.0 同时提供 26.x 与 1.21.x 构建**：26.1.2、26.2、26.3，以及 1.21.4、1.21.5、1.21.6、1.21.7、1.21.8、1.21.10、1.21.11。
- 根目录源码面向 26.x；`1.21.x/` 是独立的 Yarn 工程。
- 请使用与你的 Minecraft 版本对应的 Meteor Client、Fabric Loader 和 Java 运行环境；具体支持版本以 Meteor Client 官方发布为准。
- 构建和版本适配通过 `gradle.properties` 管理，不需要修改本 README。README 只描述功能与使用方式，只有新增功能或设置项时才需要更新。

## 版本保留策略

- 每个版本使用独立 tag / Release；旧 tag、旧 Release 和旧附件不会被删除或覆盖。
- 每次发布新版本时，旧版本的 jar、校验文件和 Release 继续保留。
- 1.3.0 Release 同时包含 1.21.x 和 26.x 资产；旧版本的资产继续保留。

## 构建

```bash
./gradlew build
```

产物：`build/libs/meteor-entity-list-<模组版本>-fabric-<MC版本>.jar`

1.21.x 子工程独立构建：

```bash
cd 1.21.x
./gradlew build
```

> 根目录工程与 Meteor 源码一致，使用 Loom 的非混淆模式（Mojang 命名，无 remap 步骤）；`1.21.x/` 使用标准 Yarn 映射。
> Gradle wrapper 默认指向华为云镜像；如网络可直连 Gradle 官网，可自行调整 wrapper 配置。

## 安装

把 `meteor-entity-list-<模组版本>-fabric-<MC版本>.jar`（或 `meteor-entity-list-*.jar`）放进 `mods/` 目录，与 `meteor-client` 的 jar 并存即可。

## 使用

1. 进入游戏，打开 Meteor 的 HUD 编辑器（顶部 HUD → Edit）。
2. 右击空白处 → **Add Hud element**。
3. 在 **Meteor** 分组下选择 **Entity List**。
4. 拖动放置后，点击元素可进入设置。

### 设置项

**General**

| 设置 | 说明 |
|---|---|
| `show-players` | 显示玩家区（默认开） |
| `show-items` | 显示掉落物（默认开） |
| `show-entities` | 显示实体（默认开） |
| `max-lines` | 第 2 区（掉落物 + 实体）最多显示多少行，默认 30 |
| `shadow` | 文字阴影 |
| `alignment` | 水平对齐（Auto / Left / Center / Right） |
| `border` | 四周留白 |

**Colors**

| 设置 | 说明 |
|---|---|
| `color-coded` | 颜色分类总开关；关闭后所有文字变为白色 |
| `monster-color` | 怪物分类颜色，默认红色 |
| `animal-color` | 动物分类颜色，默认绿色 |
| `water-animal-color` | 水生动物分类颜色，默认蓝色 |
| `ambient-color` | 环境生物分类颜色，默认绿色 |
| `misc-color` | 杂项分类颜色，默认灰色 |
| `drops-color` | 掉落物颜色，默认黄色 |
| `player-color` | 玩家名字颜色，默认白色 |

数量格式里的 `[`、`]` 固定灰色，`x10` 固定白色；距离固定灰色。这些不随分类颜色变化。关闭 `color-coded` 后，包括方括号、数量、距离和玩家血量在内的所有文字都变为白色。

**Players**

| 设置 | 说明 |
|---|---|
| `health` | 显示玩家血量 |
| `distance` | 显示与玩家的距离（米） |
| `max-players` | 最多显示多少个玩家 |

**Items（掉落物）**

| 设置 | 说明 |
|---|---|
| `item-filter-mode` | `Blacklist`：勾选的物品不显示；`Whitelist`：只显示勾选的物品 |
| `items` | 打开物品多选界面（带搜索），逐个勾选要显示/隐藏的物品 |
| `item-distance` | 是否显示该物品最近掉落物的距离（默认关） |

**Entities**

| 设置 | 说明 |
|---|---|
| `filter-mode` | `Blacklist`：勾选的类型不显示；`Whitelist`：只显示勾选的类型 |
| `entities` | 实体类型多选（带搜索）；玩家和掉落物已排除 |

**Animation**

| 设置 | 说明 |
|---|---|
| `animate` | 行出现/消失时水平滑动 + 淡入淡出（默认开） |
| `animation-duration` | 动画时长，默认 250ms |
| `slide-distance` | 水平滑动距离，默认 16px（按 1x 文字缩放） |

**Scale / Background**

- `custom-scale` + `scale`：独立缩放
- `background` + `background-color`：背景板

## 行为说明

### 两段结构

- **第 1 区：玩家**。按距离近 → 远排序，排除自己；血量保留一位小数，距离取整带 `m`。
- **第 2 区：掉落物 + 实体混合**。不再分物品区和实体区。
- 第 2 区强制按**名字显示宽度**从长到短排序；宽度相同按名称字母序，再按类型 ID。排序不可更改。
- 第 2 区上限由 `max-lines` 控制；超过上限的行直接不显示，不再有“新类型超出上限也强制显示”的特殊逻辑。

### 分类与颜色

分类直接使用 Meteor / Minecraft 的实体刷怪分类 `EntityType.getCategory()`：

| 分类 | 默认颜色 |
|---|---|
| Monsters | 红色 |
| Animals | 绿色 |
| Water Animals | 蓝色 |
| Ambient | 绿色 |
| Misc | 灰色 |
| 掉落物 | 黄色 |
| 玩家 | 白色 |

- 每个分类的颜色都可以在 **Colors** 组里调整。
- `color-coded` 关闭后全部文字白色。
- 颜色按实体**类型**分类，不按当前状态。例如怪物分类的末影人、僵尸猪灵会显示红色；动物分类的狼、蜜蜂、北极熊会显示绿色。
- `Misc` 包含村民、铁傀儡、雪傀儡、盔甲架、人偶、掉落物、船、矿车、箭、TNT 等。掉落物和玩家会覆盖为黄色/白色；其余 `Misc` 统一使用 `misc-color`，默认灰色。若想改变村民/傀儡等 `Misc` 活体的颜色，只能整体调整 `misc-color`。

### 数量格式

第 2 区统一为：

```text
名字 [x10]
```

- `[` 和 `]`：灰色，固定
- `x10`：白色，固定
- 名字：对应分类颜色
- 掉落物距离：灰色，固定
- 玩家没有 `[xN]`，仍然是 `名字 HP 距离`。玩家名使用 `player-color`，HP 按血量比例显示绿/黄/红，距离灰色；`color-coded` 关闭时这三段全部白色。

### 出现 / 消失

- **掉落物/实体真实归零**时，该行先变为 `名字 [x0]`，然后水平滑出并淡出。
- `x0` 行不显示掉落物距离。
- 因筛选、`show-items` / `show-entities` 开关或 `max-lines` 被隐藏的行，不是数量归零，不会显示 `[x0]`，直接移除。
- 玩家默认不做出现/消失动画，也没有 `[x0]`。
- 退场行在动画结束前会占住原来的行，下面的行不会顶上来；动画结束后下方行瞬间上移。没有垂直收紧动画。
- 入场行从第一帧就占住自己的行，不会和其他行重叠。
- 水平滑动可能短暂越出 HUD 框；不做逐行裁剪。

### 高亮

1.3.0 移除了 `highlight-new` / `highlight-color` 和整套新类型高亮逻辑。新出现的类型不再变黄；掉落物本身使用黄色的 `drops-color`。

### 数据来源

- **掉落物**：遍历 `ItemEntity`，按“物品 + 显示名称”聚合，数量为所有掉落堆叠的总个数。例如地上两堆各 32 个钻石 → `钻石 [x64]`。
- **实体**：来自 `mc.level.entitiesForRendering()`，按实体类型聚合，使用客户端本地化名称。
- **玩家**：来自 `mc.level.players()`，单独显示，不计入实体数量。
- 设置保存在 Meteor 的 HUD 配置里，退出重进仍然保留。

[MIT License](LICENSE)
