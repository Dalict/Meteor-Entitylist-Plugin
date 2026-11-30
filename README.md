# Entity List — Meteor Client 独立附加模组

一个独立的 Meteor Client addon：在 HUD 中分三段显示

1. **玩家**：`名字 HP 距离`
2. **掉落物**：按物品聚合，显示总数量，例如 `钻石 x64`
3. **生物 / 其他实体**：按实体类型聚合，例如 `僵尸 x5`

## 兼容性

本插件跟随 Meteor Client 的版本适配。请使用与你的 Minecraft 版本对应的 Meteor Client、Fabric Loader 和 Java 运行环境；具体支持版本以 Meteor Client 官方发布为准。

构建和版本适配通过 `gradle.properties` 或 `tools/version_manager.py` 管理，不需要修改本 README。README 只描述功能与使用方式，只有新增功能或设置项时才需要更新。

## 版本保留策略

- 每个版本使用独立 tag / Release；旧 tag、旧 Release 和旧附件不会被删除或覆盖。
- 发布新版本时，旧版本的 jar、校验文件和对应版本的版本管理工具继续保留。
- 本地构建会自动归档到 `dist/`；同名但内容不同会追加时间戳，不覆盖旧文件。
- 版本管理工具会自动在 `dist/tools/` 保留副本；源码也始终保存在 Git 历史中。

## 构建

```bash
./gradlew build
```

产物：`build/libs/meteor-entity-list-<模组版本>-fabric-<MC版本>.jar`

> 本工程与 Meteor 源码一致，使用 Loom 的非混淆模式（Mojang 命名，无 remap 步骤）。
> Gradle wrapper 默认指向华为云镜像；如网络可直连 Gradle 官网，可自行调整 wrapper 配置。

## 版本管理工具

`tools/version_manager.py` 提供一个 Tkinter GUI，用于在 MC / Fabric / Meteor 更新后快速适配版本：

```bash
python tools/version_manager.py
```

Windows 下也可以用 `pythonw tools/version_manager.py` 启动，不显示控制台窗口。

- 自动更新 `gradle.properties` 和 `fabric.mod.json` 中的版本信息；版本适配不再修改 README。
- “获取最新适配版本”会查询 Meteor Maven 和 Fabric Meta，自动填入最新的 MC / Loader / Meteor build。
- “应用并构建”会先写入配置，再执行 Gradle，产物命名为
  `meteor-entity-list-<模组版本>-fabric-<MC版本>.jar`。
- 构建成功后自动归档 jar 到 `dist/`，并保留工具副本到 `dist/tools/`，不会覆盖旧版本。
- HTTP 代理默认读取 Windows 系统代理，也可以手动填写。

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
| `show-items` | 显示掉落物区（默认开） |
| `show-entities` | 显示生物 / 其他实体区（默认开） |
| `highlight-new` | 新增物品类型 / 生物类型行高亮（默认开） |
| `highlight-color` | 高亮颜色，默认黄色，可自由调整 |
| `shadow` | 文字阴影 |
| `primary-color` | 名称颜色 |
| `secondary-color` | 数量 / 距离颜色 |
| `alignment` | 水平对齐（Auto / Left / Center / Right） |
| `border` | 四周留白 |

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
| `item-sort` | `Count`（总数量降序）/ `Distance`（最近距离）/ `Name`（名称） |
| `item-distance` | 是否显示该物品最近掉落物的距离（默认关） |
| `max-items` | 常规物品行上限；新高亮类型可能临时追加若干行 |

**Entities**

| 设置 | 说明 |
|---|---|
| `filter-mode` | `Blacklist`：勾选的类型不显示；`Whitelist`：只显示勾选的类型 |
| `entities` | 实体类型多选（带搜索）；玩家和掉落物已排除，走各自分区 |
| `sort` | `Count` / `Distance` / `Name` |
| `max-entities` | 常规实体行上限；新高亮类型可能临时追加若干行 |

**Scale / Background**

- `custom-scale` + `scale`：独立缩放
- `background` + `background-color`：背景板

## 行为说明

- **掉落物**：遍历 `ItemEntity`，读取 `ItemStack`，按“物品 + 显示名称”聚合，数量为所有掉落堆叠的**总个数**。
  例如地上两堆各 32 个钻石 → `钻石 x64`；药水、自定义命名物品会按名称区分。
- **掉落物不再出现在生物列表**：`ItemEntity` 被从普通实体统计中剔除，不会出现无意义的 `Item x12`。
- **新类型提示**：加载范围内出现**新的物品类型**或**新的生物类型**（列表里新增一行）时，该行以
  `highlight-color`（默认黄色）显示。已有的同种物品数量变化（例如又掉了一个钻石、又刷了一只僵尸）
  不会触发高亮。高亮会保留到下一批新类型出现；届时旧行恢复原色，新行变黄。玩家区不参与高亮。
- **新类型保证显示**：正常情况下每区只显示前 `max-items` / `max-entities` 行；如果新出现的类型排序后
  落在上限之外，会追加到该区末尾显示（旧行不会被顶掉），区段会临时变长。
  关闭 `highlight-new` 时不追加，也不高亮。
- **排序**：掉落物区按 `item-sort` 正常排序，不做新物品置顶；生物区按 `sort` 排序。
- **玩家**：不计入实体计数，单独一行，排除自己；血量保留一位小数并按比例变色，距离取整带 `m`。
- **生物**：来自 `mc.level.entitiesForRendering()`，按实体类型聚合，使用客户端本地化名称。
- 设置保存在 Meteor 的 HUD 配置里，退出重进仍然保留。

## 许可证

本项目采用 **MIT License**，版权归 Dalict 所有（Copyright © 2026 Dalict）。

完整许可文本见 [LICENSE](LICENSE)，构建时会一并打包进 jar（`LICENSE_entity-list`）。
