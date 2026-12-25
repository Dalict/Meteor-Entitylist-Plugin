<h1 align="center">Entity List</h1>

<p align="center">一个 Meteor Client 附加模组，在 HUD 中显示已加载的玩家、掉落物和实体</p>

---

## 定位和介绍

Entity List 是一个非常轻量的 Meteor Client HUD 附加模组。它把附近已加载的玩家、掉落物和实体压缩成屏幕边缘的紧凑列表：玩家单独显示一行，掉落物和实体混合排列在下方。

掉落物按实际物品聚合总数量，实体按实体类型聚合数量。玩家部分直接采用 Meteor Nametags 的读取逻辑、显示格式和颜色设置，因此可以看到玩家的血量、游戏模式、距离和 Ping 等信息。

## 有哪些特点

- **两段式紧凑布局**：第一段显示玩家，第二段混合显示掉落物和实体；两段都没有行数上限。
- **Nametags 风格玩家信息**：玩家显示设置、格式、读取逻辑和颜色来自 Meteor Nametags，忽略玩家物品栏相关设置。
- **分类着色**：怪物、动物、水生动物、环境生物、杂项和掉落物使用不同的分类颜色，每个分类都可以单独调整。
- **实体列表动画**：与 Entity List HUD 一致，只有真实的条目新增或退场才播放动画；支持幽灵行占位、`x0` 退场、中途重新出现时原路反向恢复；纯水平平移出 HUD 外缘，不做透明度淡化。
- **完全集成在 Meteor 中**：没有独立 HUD 渲染层或额外配置文件，所有设置都在 Meteor 的 HUD 编辑器中完成。

---

## 演示

![Entity List HUD 演示](docs/demo.gif)

---

## 兼容性与版本

- 根目录当前版本为 **2.0.0**，面向 Minecraft **26.3**；`1.21.x/` 子工程仍保留 1.3.0。
- 1.3.0 的构建曾同时覆盖 26.1.2、26.2、26.3 以及 1.21.4–1.21.11；旧版本资产继续保留。
- 根目录源码面向 26.x；`1.21.x/` 是独立的 Yarn 工程。
- 请使用与你的 Minecraft 版本对应的 Meteor Client、Fabric Loader 和 Java 运行环境；具体支持版本以 Meteor Client 官方发布为准。
- 构建和版本适配通过 `gradle.properties` 管理，不需要修改本 README。README 只描述功能与使用方式，只有新增功能或设置项时才需要更新。

## 版本保留策略

- 每个版本使用独立 tag / Release；旧 tag、旧 Release 和旧附件不会被删除或覆盖。
- 每次发布新版本时，旧版本的 jar、校验文件和 Release 继续保留。
- 1.3.0 Release 同时包含 1.21.x 和 26.x 资产；旧版本的资产继续保留。

## 安装

把 `meteor-entity-list-<模组版本>-fabric-<MC版本>.jar`（或 `meteor-entity-list-*.jar`）放进 `mods/` 目录，与 `meteor-client` 的 jar 并存即可。

## 使用

1. 进入游戏，打开 Meteor 的 HUD 编辑器（顶部 HUD → Edit）。
2. 右击空白处 → **Add Hud element**。
3. 在 **Meteor** 分组下选择 **Entity List**。
4. 拖动放置后，点击元素可进入设置。

---

## 配置设置说明

### General

| 设置 | 说明 |
|---|---|
| `show-players` | 显示玩家区（默认开） |
| `show-items` | 显示掉落物（默认开） |
| `show-entities` | 显示实体（默认开） |
| `sort-mode` | 排序模式：`Default`（默认，玩家区在上，长文本在上）或 `Reverse`（长文本在下，玩家区在下） |
| `shadow` | 文字阴影 |
| `alignment` | 水平对齐（Auto / Left / Center / Right）；居中（Center）时完全禁用动画 |
| `border` | 四周留白 |

### Colors

| 设置 | 说明 |
|---|---|
| `color-coded` | 颜色分类总开关；关闭后所有文字变为白色 |
| `monster-color` | 怪物分类颜色，默认红色 |
| `animal-color` | 动物分类颜色，默认绿色 |
| `water-animal-color` | 水生动物分类颜色，默认蓝色 |
| `ambient-color` | 环境生物分类颜色，默认绿色 |
| `misc-color` | 杂项分类颜色，默认灰色 |
| `drops-color` | 掉落物颜色，默认黄色 |
| `name-color` | 玩家名字颜色（来自 Nametags），默认白色；仍会应用好友/队伍颜色 |
| `ping-color` | Ping 颜色（来自 Nametags），默认青色 `(20,170,170)` |
| `gamemode-color` | 游戏模式颜色（来自 Nametags），默认金色 `(232,185,35)` |
| `distance-color-mode` | 玩家距离颜色模式（来自 Nametags）：`Gradient`（默认）或 `Flat` |
| `distance-color` | `Flat` 模式下的玩家距离颜色，默认灰色 `(150,150,150)` |

数量 `xN` 固定白色；掉落物距离固定灰色。关闭 `color-coded` 后，包括数量、距离、玩家血量/Ping/游戏模式/距离在内的所有文字都变为白色。

### Players

玩家显示设置来自 Meteor Nametags，已忽略玩家物品栏相关设置。

| 设置 | 说明 |
|---|---|
| `health` | 显示玩家血量（默认开；按 Nametags 规则显示整数血量，颜色为红/橙/绿） |
| `use-display-name` | 使用服务器显示名称代替账号名（默认关） |
| `gamemode` | 显示玩家游戏模式（默认关） |
| `distance` | 显示与玩家的距离（默认开；Nametags 格式，保留一位小数） |
| `ping` | 显示玩家 Ping（默认开） |

### Items（掉落物）

| 设置 | 说明 |
|---|---|
| `item-filter-mode` | `Blacklist`：勾选的物品不显示；`Whitelist`：只显示勾选的物品 |
| `items` | 打开物品多选界面（带搜索），逐个勾选要显示/隐藏的物品 |
| `item-distance` | 是否显示该物品最近掉落物的距离（默认关） |

### Entities

| 设置 | 说明 |
|---|---|
| `filter-mode` | `Blacklist`：勾选的类型不显示；`Whitelist`：只显示勾选的类型 |
| `entities` | 实体类型多选（带搜索）；玩家和掉落物已排除 |

### Animation

| 设置 | 说明 |
|---|---|
| `animate` | 行出现/消失时水平平移出 HUD 外缘，无透明度淡化（默认开；居中对齐时无动画） |
| `animation-duration` | 动画时长，默认 500ms |

### Scale / Background

- `custom-scale` + `scale`：独立缩放
- `background` + `background-color`：背景板

---

## 行为说明

### 两段结构

- **第 1 区：玩家**。按距离近 → 远排序，排除自己；显示设置、读取逻辑、格式和颜色来自 Meteor Nametags（忽略物品栏相关设置），默认启用血量、距离和 Ping。
- **第 2 区：掉落物 + 实体混合**。不再分物品区和实体区。
- 第 2 区强制按**名字显示宽度**排序：`sort-mode = Default`（默认）时从长到短，`sort-mode = Reverse` 时从短到长（长文本在下）；宽度相同按名称字母序，再按类型 ID。
- `sort-mode = Default` 时玩家区在上，`sort-mode = Reverse` 时玩家区在下。
- 玩家和掉落物/实体都没有行数上限，默认全部显示。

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
名字 x10
```

- `x10`：白色；不再显示方括号
- 名字：对应分类颜色
- 掉落物距离：灰色
- 玩家没有 `xN`，格式为 Nametags 风格的 `[Gamemode] 名字 血量 [Ping] 距离`。玩家名使用 `name-color`（以及好友/队伍颜色），血量按比例显示红/橙/绿，Ping 使用 `ping-color`，游戏模式使用 `gamemode-color`，距离按 `distance-color-mode` 使用渐变或 `distance-color`；`color-coded` 关闭时所有文字变为白色。

### 出现 / 消失

- 动画逻辑与 Entity List HUD 一致：只有真正的行/数量条目新增或退场才播放动画；数量变化、开关或筛选变化不会误触发退场动画。
- 动画只做水平平移，不做透明度淡化。水平平移距离不再由 `slide-distance` 控制，而是整行宽度 + 留白 + 外侧约 2px 的间隙；行先完整移到 HUD 外缘之外，再直接消失。
- **掉落物/实体真实归零或从世界移除**时，该行先变为 `名字 x0`（保留旧宽度槽位），然后水平平移出 HUD 外缘并直接消失。
- 退场到一半的条目重新出现时，会从当前进度沿原路径反向恢复，而不是从零重新开始。
- 玩家行和普通数量行都参与出现/消失动画；新行从 HUD 外缘外侧约 2px 处出现并平移归位；退场行（幽灵行）和存活行按同样的排序混排，并在滑出结束前占住原槽位。
- `x0` 退场行不显示掉落物距离。
- 因筛选、`show-items` / `show-entities` / `show-players` 开关被隐藏但对象仍在世界中的行，不播放退场动画，直接移除；重新显示时立即出现，不播放滑入。
- 退场行在动画结束前会占住原来的槽位，下面的行不会提前顶上来；动画结束后下方行瞬间上移。没有垂直收紧动画。
- 入场行从第一帧就占住自己的行，不会和其他行重叠。
- 居中对齐（`alignment = Center`，或 `Auto` 且锚点在中间）时完全禁用所有动画：没有平移、没有幽灵行，行立即出现或消失；设置面板中的整个 **Animation** 组也会隐藏，切回其他对齐方式后恢复显示。
- 入退场水平平移会短暂移到 HUD 框外；不做逐行裁剪。

### 高亮

1.3.0 移除了 `highlight-new` / `highlight-color` 和整套新类型高亮逻辑。新出现的类型不再变黄；掉落物本身使用黄色的 `drops-color`。

### 数据来源

- **掉落物**：遍历 `ItemEntity`，按“物品 + 显示名称”聚合，数量为所有掉落堆叠的总个数。例如地上两堆各 32 个钻石 → `钻石 x64`。
- **实体**：来自 `mc.level.entitiesForRendering()`，按实体类型聚合，使用客户端本地化名称。
- **玩家**：来自 `mc.level.players()`，单独显示，不计入实体数量；显示内容与 Nametags 一致。
- 设置保存在 Meteor 的 HUD 配置里，退出重进仍然保留。

---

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

---

[MIT License](LICENSE)
