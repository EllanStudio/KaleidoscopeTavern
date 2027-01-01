# Kaleidoscope Tavern — Paper / CraftEngine 重写版

这是 [KaleidoscopeTavern](https://github.com/KaleidoscopeMods/KaleidoscopeTavern) 的 Paper 服务端重写版。插件保留原模组的葡萄种植、酿造、酒馆家具、饮品与特殊酒效，但运行时不需要 Forge。

## 主要内容

- 葡萄种植、野生葡萄藤与棚架玩法
- 压榨、酒桶发酵、调酒器与龙头灌装
- 可饮用、可摆放和可堆叠的酒瓶与杯具
- 桌椅、沙发、吧台、酒柜、灯具、告示板等酒馆装饰
- 自定义饮品效果及可选 HUD
- 可编辑的酒桶和鸡尾酒配方

## 运行要求

| 组件 | 支持版本 |
| --- | --- |
| Minecraft / Paper | **26.3** |
| Java | **25** |
| CraftEngine | **26.12.3**，兼容目标包括 26.9.2 与 26.12.x |
| CustomCrops | **3.6.52** 编译 API，生产版本 3.6.58 |

PlaceholderAPI 与 CustomNameplates 仅在需要外部酒效 HUD 时安装。

## 安装

1. 使用 Java 25 准备 Paper 26.3 测试服。
2. 安装 CraftEngine 26.12.3 与兼容的 CustomCrops。
3. 在停服状态下把 `KaleidoscopeTavern-Paper-0.0.1-ce26.12-gha.jar` 放入 `plugins/`，只保留一个版本。
4. 启动服务端。插件会自动安装 CraftEngine 内容与 CustomCrops 葡萄配置。
5. 按 CraftEngine 的方式部署生成的资源包，让客户端加载。
6. 执行 `/kt status` 检查内容是否正常加载。

插件只管理自己安装的文件，不会清理其他 CraftEngine 项目。若关闭 `pack.install-on-startup`，需要自行将 JAR 内的 `tavern-pack/` 安装到 CraftEngine 资源目录。

## 基本玩法

- 正常使用饮品会直接饮用；潜行使用时会将其摆放为家具。
- 压榨桶可放入原料并通过踩踏榨汁，装满后可用桶取出。
- 酒桶关盖时确定产物和数量，发酵进度按世界游戏刻计算。区块卸载期间仍可累计进度，停服期间暂停。
- 调酒器装入配方原料后可取回手中摇制鸡尾酒。
- 龙头可从水源、部分方块或酒桶取液，并向下方容器灌装。
- CustomCrops 负责葡萄的成长、骨粉、收获、掉落与持久化。

### 酒桶酿造与龙头

按[官方酿造说明](https://www.kaleidoscope.wiki/wiki/tavern/brewing/)和[饮品图鉴](https://www.kaleidoscope.wiki/wiki/tavern/drinks/)操作。以下数量和时间适用于插件自带的 24 个配方。

1. 给酒桶留出 3×3×3 的空间。潜行手持龙头右击酒桶，龙头会安在第二层正面中央，下方留一格放瓶子。
2. 新放置的桶已开盖。桶盖关着时，右击顶层即可打开。在顶部中央倒入 4 桶同种果汁、水或熔岩，共 4000 mB。
3. 满桶后才能在中央投料，最多用 4 个槽，每槽至多 16 份。空手右击中央可取回最近投入的一组。只有清空原料才能加液或用空桶取液。
4. 空手右击顶部边缘关盖。满桶会立即锁定这一批，之后不能再开盖补料。无额外原料的配方产出 16 瓶，其他配方按最少的一组计算，最多 16 瓶。例如 5 个苹果加满桶葡萄汁可得 5 瓶白兰地。**缺料或配错原料默认会酿出 16 瓶醋。**
5. 右击发酵中的酒桶，在快捷栏上方查看产物、余量、品质和倒计时。将酒馆的空瓶摆在龙头正下方或丢入该格，右击龙头，约 1.5 秒后按当时的品质装一瓶。余酒继续发酵，取完后可重新开盖。

| 品质 | 20 TPS 下的累计时间 | 可饮用酒瓶的基础效果 |
| --- | --- | --- |
| 难以下咽 | 关盖时 | 反胃 30 秒 |
| 劣质 | 2 分钟 | 微醺 45 秒 |
| 普通 | 6 分钟 | 微醺 30 秒，开始获得主效果 |
| 优质 | 12 分钟 | 微醺 30 秒，可用于调酒 |
| 精酿 | 20 分钟 | 微醺 20 秒 |
| 典藏 | 30 分钟 | 微醺 10 秒，品质保持不变 |

龙头也能从装水的炼药锅或含水方块给空瓶装水，或把下方空的、未满的水炼药锅加满。蜂巢和蜂箱每瓶消耗 1 级蜂蜜，龙首可取龙息，西瓜可取西瓜汁。这些用途需要摆放空瓶。熔岩炼药锅可用空瓶接取莫洛托夫鸡尾酒，只有启用 `gameplay.infinite-lava-from-tap` 才能灌满下方的空炼药锅。

## 自定义配方

首次启动会生成：

- `plugins/KaleidoscopeTavern/recipes/barrel.yml`
- `plugins/KaleidoscopeTavern/recipes/shaker.yml`

修改后执行 `/kt reload`。无效配置不会替换当前生效的配方，具体错误会写入服务器日志。使用 `/kt recipes <barrel|pressing|shaker>` 可查看当前配置。

## 酒效 HUD

插件默认通过 BossBar 显示持续型酒效：

- `effect-hud.style: corner`：在右上角显示图标。
- `effect-hud.style: line`：在屏幕顶部显示图标、名称与倒计时。
- `effect-hud.mode: auto`：检测到 CustomNameplates 时自动停用内置 HUD。

使用 PlaceholderAPI 与 CustomNameplates 时，可将 JAR 内 `customnameplates/bossbar-tavern-effects.yml` 的 `tavern_effects` 配置合并到 `plugins/CustomNameplates/configs/bossbar.yml`。

可用占位符：

- `%kaleidoscopetavern_effect_hud%`
- `%kaleidoscopetavern_effect_count%`

注意：内置 `corner` 样式会将黄色 BossBar 贴图设为透明，因此其他黄色 BossBar 也可能不可见。

## 命令

- `/kt status`：检查插件内容加载状态。
- `/kt give <物品ID> [数量] [玩家]`：发放物品。
- `/kt recipes <barrel|pressing|shaker>`：查看当前酒类配方。
- `/kt reload`：重载插件配置、配方及相关内容。
- 权限：`kaleidoscopetavern.admin`，默认仅 OP 拥有。

## CraftEngine 兼容性与构建

本分支通过 GitHub Actions 构建。推送到 `update/craftengine-26.12` 时运行两个工作流，均声明了 `workflow_dispatch`。

- `Build plugin` 按 `gradle.properties` 使用 Paper API 26.3.build.175-stable 和 CraftEngine 26.12.2。发布物取自这个工作流的 `KaleidoscopeTavern-Paper-CE26.12`。
- `Build CE 26.12` 复用上述流程，以最初的 26.12 API 验证兼容性。
- 两者都在 Temurin 25 上执行 `clean build`，运行 JUnit、迁移、资源及状态预算校验，另用 Maven 上的 26.9.1 核心执行旧接口测试。生产 26.9.2 与 26.12.3 均需在独立测试服验收。

[CraftEngine 26.12.3](https://github.com/Xiao-MoMi/craft-engine/releases/tag/26.12.3) 使用了新的发包接口。[Maven](https://repo.momirealms.net/releases/net/momirealms/craft-engine-core/maven-metadata.xml) 当前发布到 26.12.2。显示层会在运行时选用单包和批量发包签名。棚架兼容数组和独立参数两种形状接口，家具移动后通过相应版本的变体回调更新位置索引。

`processResources` 先运行 `migrateLegacyContent`，再按顺序合并 `src/paper/pack`、原始及生成的 assets。修改生成资源时请调整迁移器或其输入，使用 Actions 生成的文件同步仓库。CI 会检查生成结果、逐文件核对 jar，并从 jar 导出 `kaleidoscope_tavern-ce-pack.zip`。ZIP 中包含 CE 项目与资源，客户端资源包仍需由 CE 生成。

发布物还包括源码归档、`SHA256SUMS` 与[测试部署说明](DEPLOY-NOTES.txt)。运行报告见 `verification-reports`。生产基线和移植记录见[兼容性核查](docs/craftengine-26.12.md)。

## 存档迁移

升级后，正在发酵的酒桶沿用已存的产物、数量、等级和剩余时间。旧版已关盖且装满但仍在等待配方的酒桶，会在加载时按当前配方开始发酵。请在升级前检查这些桶，需补料的先开盖。更新插件后请重新生成并分发 CraftEngine 资源包。

旧 Forge 世界中的已放置设备无法原地转换为 CraftEngine 对象；旧版 CraftEngine 中已放置的沙发、桌子、吧台、吧台柜和压榨桶也不会自动迁移。

正式服升级前请备份世界，并先在测试服检查关键设备、配方与资源包。

## 许可证与致谢

- 代码：[BSD 3-Clause](LICENSE-CODE)
- 美术资源：[CC BY-NC-SA 4.0](LICENSE-ASSETS)
- 素材来源与修改说明：[ASSET-CREDITS.md](ASSET-CREDITS.md)
- 第三方组件：[THIRD-PARTY-NOTICES.md](THIRD-PARTY-NOTICES.md)

本项目源自 [KaleidoscopeTavern](https://github.com/KaleidoscopeMods/KaleidoscopeTavern)，并依赖 [CraftEngine](https://github.com/Xiao-MoMi/craft-engine) 与 [CustomCrops](https://github.com/Xiao-MoMi/Custom-Crops) 运行。

