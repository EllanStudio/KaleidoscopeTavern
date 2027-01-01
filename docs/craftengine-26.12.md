# Paper 26.3 与 CraftEngine 26.12 兼容性核查

## 生产基线

三个生产服的 0.0.1 插件均为 2,546,897 字节，MD5 为 `0d26b91db68735ccee3058e06d068c2c`。已安装的三个 CE 内容目录均与生产 jar 的 1,515 个文件逐字节一致，另有一份托管清单。

以 `support-26.3` 的 `a9b6efd2` 为基线。该分支与 `fix/wiki-brewing-parity` 的共同祖先为 `e81825ed`。对比生产 jar 和 10 月 27 日的旧包，文件清单一致，只有下表五个文件有变化。基线源码合并原始及生成的 assets 后，生产内容包中 191 个文本文件只有换行差异，其余文件逐字节相同。

[Actions 基线构建](https://github.com/EllanStudio/KaleidoscopeTavern/actions/runs/53129669240) 已含 wiki 移植，仍使用原 26.9.1 编译依赖。下表对照该构建与生产版本。

| 文件 | 结果 |
| --- | --- |
| `ItemService.class` | SHA-256 相同。保留 `fa96074e` 的雪克杯 `INTERACT_ANIMATION`。 |
| `BottleFurnitureService.class` | 生产版多一个私有合成方法 `ellanSafeBottleItems(BukkitFurniture)`。只由 `onBreak` 调用，读 `bottle_items` 时捕获 `IllegalStateException` 并返回空列表。调用方随后直接返回。`a9b6efd2` 在同一位置直接捕获并返回，保留 CE 自身掉落。正常堆叠仍走原有延迟掉落逻辑。 |
| `plugin.yml` | 展开版本后逐字节相同。保留插件名、主类、依赖、软依赖和 Paper 26.3 声明。 |
| `items.json` | 逐字节相同。雪克杯使用 `minecraft:interact_animation`。 |
| `worldgen.json` | 逐字节相同。使用 26.3 的平铺特征、`minecraft:simple` 和 `state.id`。 |

四个成就事件仍位于 `com.github.ysbbbbbb.kaleidoscopetavern.paper.api.event`。它们均继承 `PlayerEvent.getPlayer()`。压榨、摇制及取酒事件提供 `location()`、`recipeId()` 和 `product()`，饮用事件提供 `drink()`。生产事件没有 `getAmount()` 或 `amount()`。保留原有触发点以及 `%kaleidoscopetavern_effect_hud%` 和 `%kaleidoscopetavern_effect_count%`。

## 移植记录

四个提交均按原顺序移植，保留 Paper 26.3 的物品、世界生成与酒瓶修复。

| 原提交 | 内容 |
| --- | --- |
| `f3bd096e` | 还原饮具镂空模型和贴图、酒桶配料展示，更新迁移器、校验器和美术来源。 |
| `d22d6389` | 同步 Actions 生成的 CE 配置及模型，移除已废弃的不透明纹理。 |
| `b5b5e09c` | 满桶关盖锁定批次，按世界刻计时，取酒完成时确定品质，修复缺料回退、容器误投、熔岩开关和劣质朗姆效果。 |
| `d604497f` | 同步效果目录、迁移报告及酿造和存档升级说明。 |

## API 与内容包

- [BlockShape](https://github.com/Xiao-MoMi/craft-engine/blob/611f0bf1/core/src/main/java/net/momirealms/craftengine/core/block/BlockShape.java) 的选取与碰撞查询改用 5 个参数，支撑查询改用 4 个参数。保留 26.9 的数组签名，未知状态转给原始委托。
- [家具控制器](https://github.com/Xiao-MoMi/craft-engine/blob/611f0bf1/core/src/main/java/net/momirealms/craftengine/core/entity/furniture/behavior/FurnitureController.java) 的新回调为 `onVariantLoad()`。它与原 `onVariantChange(FurnitureVariant)` 共用位置重建逻辑。展示槽反射使用的 `savedItem` 和 `saveDisplayItem(Item)` 仍存在。
- [26.12.3 的 NetWorkUser](https://github.com/Xiao-MoMi/craft-engine/blob/611f0bf1/core/src/main/java/net/momirealms/craftengine/core/plugin/network/NetWorkUser.java) 移除了带布尔参数的发包方法。展示层按运行时签名缓存方法句柄，使用 `sendPacket(Object)` 和 `sendBundlePacket(List)`，旧版沿用 `sendPacket(Object, false)` 和 `sendPackets(List, false)`。
- 对照 [26.12.3 官方资源](https://github.com/Xiao-MoMi/craft-engine/tree/611f0bf1/common-files/src/main/resources/resources) 及对应解析器，保留 `pack.yml` 的 `namespace: kaleidoscope_tavern` 和项目版本 `2.0.0`。解析器仍接受 `state(s)`、`appearances`、`variants`、`model.path`、`client_bound_data.components`、家具 `elements` / `hitboxes` 及世界生成 `dimensions`。共 157 个公共物品、4 个原版物品扩展、414 个渲染物品、44 个方块、116 个家具和 114 个标准配方。
- Maven 三个 CE 模块均发布到 26.12.2。Paper 未发布 `26.3.build.13-stable`，选用元数据中最接近的稳定版 `26.3.build.175-stable`。CustomCrops 3.6.58 未发布到该仓库，使用 3.6.52 API。PlaceholderAPI 2.11.6 从 ExtendedClip 的 releases 端点获取。

编译、JUnit 和静态接口核查无法覆盖 Paper 实际加载、NMS 代理注入、世界存档和客户端显示。后续验收步骤见 [DEPLOY-NOTES.txt](../DEPLOY-NOTES.txt)。
