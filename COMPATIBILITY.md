# 兼容性说明 · Compatibility

本文件记录「旋转工艺」与其它模组共存时**需要注意的地方**。
（素材来源见 [ASSET_NOTICES.md](ASSET_NOTICES.md)，第三方许可见 [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md)。）


## ⚠️ 修改了原版弩的弹药判定

**本模组修改了原版弩（`minecraft:crossbow`）的弹药判定逻辑**，
让 `#rotation_craft:balls` 标签里的物品也能像箭一样装填进弩。

这意味着**可能与其它同样修改弩的模组存在冲突**。已知的冲突形态：

| 冲突形态 | 表现 |
|---|---|
| 其它模组也改「弩认哪些弹药」 | 有一方的改动可能被顶掉 —— 表现是「球装不进弩」或「对方的弹药装不进弩」 |
| 其它模组对弩的模型做了整体替换 | 装填球时弩的外观可能显示成对方那套，或反过来 |

**技术实现**：`CrossbowItemMixin` 对原版 `CrossbowItem` 做了 7 处 `@Inject`（包含 `RETURN` 改返回值以及装填/连射前后的 `HEAD` + `RETURN` 配对，用于临时调换副手弹药并在 `RETURN` 归还，**不使用 `@Redirect` / `@Overwrite`**）；全模组一共 14 个 Mixin（含 6 个客户端渲染/UI Mixin），每处注入都带 `require = 0` —— 万一原版改了签名导致匹配失败，是**安静跳过**、功能退化，不会崩游戏。

**如果你装了别的弩类模组，出现装不进弹药的情况**，请把两个模组的名字一起反馈，
我会尝试修复。（注：能力有限，兼容性会修的很慢，所以遇到兼容性问题最好最便捷的解决办法是不使用本模组orz）


## 与原版物品的关系

本模组让原版的**雪球**与**末影珍珠**也能被**弩装填**。

**它们的右键行为保持原版 —— 不会进入本模组的蓄力系统**，只是多了一条「可以被弩打出去」。
走蓄力投掷的是**本模组的球**（以及冰球那种完整实心球）；
原版雪球、末影珍珠这类「本来就能右键扔」的物品，右键仍是原版那套动作。


## 第三方依赖的处理方式

**一律不硬依赖**。没装下面这些模组时，模组照常运行：

| 模组 | 关系 | 没装时的表现 |
|---|---|---|
| **JEI** | 集成配方与查询转发 | 配方查询里不对**组合球、流星锤、球堆**做额外点击转发，其它一切正常 |
| **Curios** | 收纳袋挂 `belt` / `back` / `charm`；**磁引手环**挂 `bracelet` / `hands` / `ring` | 收纳袋可在手/背包正常用；**磁引手环仅在副手生效**（放背包不生效） |
| **Jade（玉）** | 实时显示方块 / 生物 / 球三套热量 | 看不到热量的进度条，其它一切正常 |
| **AppleSkin** | 食物提示 | 本模组没有食物，完全无影响 |
| **Inventory Profiles Next（IPN）** | 一键整理与本模组**接力**（延迟 4 刻发包，不抢按键） | 本模组自己的 `R` 键整理照常工作 |
| **Artifacts（奇异饰品）** | 预留了「袖珍活塞」联动接口（**尚未启用**） | 完全无影响 |

技术上按依赖特性分流，确保缺失时不引发类加载崩溃：**JEI / Curios** 走 `compileOnly`（仅开发环境 `localRuntime` 加载）+ `ModList.isLoaded()` 运行时守卫（其中 Curios 的类引用均隔离在独立类中懒加载）；**IPN** 走纯反射探测；**AppleSkin** 仅挂 `localRuntime` 测试环境不写死依赖；未启用的 **Artifacts** 预留接口通过字符串 id 与存在性校验兜底。

### 运行时扩展接口：`BallBreakerTier`【破坏王】挖掘力

第三方模组可以在 `FMLCommonSetupEvent` 里注册**高于原版下界合金**的挖掘等级，本模组零改代码即可识别：

```java
BallBreakerTier.registerBallPickaxeTier(myBall, 5);           // 某颗球 → 5 级
BallBreakerTier.registerBallTierResolver(item -> tier);      // 按标签 / 材质动态算
BallBreakerTier.registerTierRule(5, state -> allowed);        // 自定义可破判据
BallBreakerTier.registerTierIncorrectTag(5, myIncorrectTag);  // 用「挖不动」标签
BallBreakerTier.registerTierMaterial(5, myToolMaterial);      // 用 ToolMaterial
```

等级不设上限（原版用到 4）。只注册球等级而没注册同级规则时会自动向下回退到
不超过它的最高已注册等级，不会崩。


## 已知未完成项

（暂无。早先那条「组合球弩贴图静默禁用」已不适用 —— 现在组合球在弩上走特殊渲染器。
下面保留历史记录：）


- ~~装填组合球时的专属弩贴图~~ —— **已解决**：组合球现在在弩上走 special 渲染器，直接按字符串读 PNG 分片，不再依赖那套静态模型。
