# 饺子玩法迁移（Forge 1.20.1）

以 [KubeJS 大迁移前的 c586cdf](https://github.com/RIA-AED/kubejs-for-FST/tree/c586cdf) 为基准，对照 [包制与烹饪脚本](https://github.com/RIA-AED/kubejs-for-FST/blob/c586cdf/server_scripts/feature/dumpling_making.js) 和 [配方脚本](https://github.com/RIA-AED/kubejs-for-FST/blob/c586cdf/server_scripts/recipes/dumplings.js)。本分支使用农夫乐事 1.2.4，不包含森罗厨房汤锅、锅盖或转换配方。

## 整合包切换

部署新版模组时，客户端和服务端应同步更新。KubeJS 远端 main 的 `9ee096f` 仍有下列旧逻辑。若整合包沿用这版脚本，需一并停用，避免重复处理和冲突提示。

- 停用 `server_scripts/feature/dumpling_making.js`。模组接手厨锅右键和熟盘放置，包馅改用手持长按。若继续加载旧脚本，砧板包馅和汤锅交互仍会生效。
- 从 `client_scripts/tooltips.js` 移除 `tothesky:dumpling_wrapper`、`tothesky:raw_dumpling`、`tothesky:raw_dumpling_plate` 三项提示，保留其余物品。
- 若仍使用大迁移前的脚本，还需去掉 `server_scripts/recipes/dumplings.js` 和 `startup_scripts/springFestival.js` 中的饺子注册。后者还有其他节日内容。

## 玩法

1. 在农夫乐事砧板上放一份 `forge:dough` 面团，用木棍右键得到 8 张饺子皮。
2. 主手拿饺子皮，副手拿馅料，对空长按右键 16 tick（0.8 秒）。第一人称使用机械动力的砂纸打磨动作，无需砂纸。生存模式下完成时消耗一张皮和一份馅料，提前松手不消耗材料。生熟饺子和两种饺子盘均不能当馅料。
3. 单只生饺子可以直接下锅。也可以将 8 只分别放入工作台的 8 格，剩下一格放碗，无序合成一盘。按从左到右、从上到下的顺序记录每份馅料和厨师，跳过碗。
4. 手持生饺子或生饺子盘右键加热中的厨锅。原有食材会弹出，容器和成品保留。单只和整盘均固定耗时 400 tick（正常 20 TPS 下为 20 秒）。入锅提示预计秒数，完成后播放两声提示并产生粒子。
5. 放下熟饺子盘，主手右键依次取出 8 只，再右键一次收回碗。手持另一盘熟饺子时可以正常放置。
6. 食用时，可食用馅料执行其自身的食用逻辑，容器退回背包。TNT 馅点燃后会伤害实体，不破坏方块。其余不可食用的馅料原样返还。

## 厨锅与存档

`DumplingInteractions` 只在安装农夫乐事时接管对应右键。`DumplingCookingPotMixin` 为这次下锅提供临时配方，厨锅自身处理进度条、消耗和出餐。丢失热源、取走或替换原料都会终止本次烹饪。撤火后可取出生饺子重新下锅。区块重载时按厨锅保存的进度和第 0 槽原料恢复配方。输出槽中若有不同馅料或厨师的饺子，下一份会留在展示槽等候，取走上一份后再移出。

单只沿用根标签 `filling` 和 `author`，整盘使用两个按位置对应的列表。读取旧脚本的 `{id, tag}` 馅料时补齐数量 1，也兼容过渡版 `dumpling_*` 键。整盘名称根据馅料列表选取其中一只的颜色、前缀和评语，单只出锅与从盘中取出共用命名逻辑。
