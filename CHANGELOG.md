# 变更记录（26.3 线）

> **这是「旋转工艺」的 26.3 版本线，当前主线。**
> 本线由 26.2 线的 1.2.2.43 全量迁移而来（MC 26.3 / NeoForge 26.3.0.x）；
> 26.2 线已冻结，只在必要时同步。
> 26.2 线的历史见 `[26.2旋转工艺]_Rotation_Craft\CHANGELOG.md`。

## 2.0.1.22 —— 【滋养】改为瞬间治疗 I（2026-12-27）

- `BallExtraTraits.nurture` 改为原版 `applyInstantaneousEffect` 施加瞬间治疗 I（即时回复 4 点 / 2 颗心），不再施加 3 秒生命恢复状态。
- Tooltip 改为显示“获得瞬间治疗”（无时长后缀）；`nurtureTicks` 保留为历史兼容配置项并更新注释；同步更新 BallReturnHelper 注释与双目录 Wiki。

## 2.0.1.21 —— 紫水晶球伤害 3 与智慧发光特攻按次数扣耐久（2026-12-27）

- 紫水晶球基础伤害由 5 改为 3。
- 【智慧x】对发光目标成功特攻时按消耗的追踪次数补扣耐久（总消耗 = 消耗次数）；无敌帧未命中不扣，永久坚固/不坚固由原逻辑放行；onHit 的多个实体分支增加碎裂后立即返回，避免二次扣耐久。
- 流星锤耐久扣减重构为 `consumeToughness(cause, amount, throttle)` 并覆写多点 `consumeDurability`，兼容紫水晶/智慧组合球流星锤；补充单测与 Wiki。

## 2.0.1.20 —— 【沉重】反向回收严格按落地顺序依次拖拽（2026-12-26）

- 新增严格单调落地序号 `heavyLandOrder`（NBT `rc_heavy_land_order`，重载同步序号下限）；落地顶面、落定与普通沉重球回归时盖章，锤头重新发射清零。
- 新增 `ServerTickEvent.Post` 每主人每刻唯一胜出者调度器：手动流星锤优先，其次按最早落地序号，再按 UUID 稳定决胜；普通回归、磁引手环与锤头收链统一提交请求，交付/收锤释放胜出者。
- 磁引手环选球改为优先最早落地的沉重球，按同一调度器拖拽；补充优先级排序与源码契约测试，更新 Wiki。

## 2.0.1.19 —— 【沉重】反向回收改为服务端强制拖拽（2026-12-26）

- `pullEntityTowardHeavyTarget` 改为服务端 `ServerPlayer.connection.teleport(PositionMoveRotation, Relative.ROTATION)` / 非玩家直接 setPos 的步进强制拖拽，允许穿墙且保持 `noPhysics=false`。
- 移除旧免摔伤保护与 `onLivingFall`；向下拖拽累计 `fallDistance`，调用 `applyEffectsFromBlocks` 触发沿途危险方块，沿眼睛高度采样窒息方块并 `hurtServer(inWall)`。
- 保留锤头砸地原版重锤同款 `applyMaceLikeFallMitigation`；补充强制步进源码与数学单元测试。

## 2.0.1.18 —— 沉重球添加【穿透20】（2026-12-26）

- `BallBehavior` 的沉重球注册链追加 `.withPenetration(20)`，手掷/弩射/流星锤/球筒与组合球均分、Tooltip 自动兼容。
- 补充沉重球穿透 20 与半/四分之一组合均分（10 / 5）单元测试，并同步双目录 Wiki 词条表。

## 2.0.1.17 —— 【践踏】半倍重锤坠落增伤与锤头砸地重锤式摔落减伤（2026-12-26）

- `BallTrampleHelper` 新增原版重锤分段的一半增伤公式（`trampleMaceDamageRatio` 默认 0.5）；追踪球与主人最大有效下落距离，直接命中实体与落地冲击波均追加增伤，坠落超过 5 格触发重砸音效。
- 【践踏】撞地触发从死代码 `onHitBlock` 移入 `BallPhysicsCore.onHit` 的 BLOCK 分支（顶部命中、非静止/滚动，减速与反弹前以瞬时冲击伤害触发），`setSettled(true)` 保留兜底。
- 锤头砸地且主人坠落 > 1.5 格时按原版重锤流程刹停 Y 速度、设置忽略当前冲量摔伤、同步速度与额外落地粒子并重置摔落距离；移除所有球无条件免摔伤的旧逻辑。
- 补充坠落增伤分段、下落距离与源码契约单元测试。

## 2.0.1.16 —— 修复践踏空中初始蓄力入口并翻倍沉重反向回收速度（2026-12-26）

- 【践踏】初始蓄力缓存按客户端/服务端隔离并处理玩家离线清理；扫描改用无碰撞形状（不被草/花/火把/地毯截断）；补齐球堆、流星锤与单球入口，FlailItem.use 双端捕获。
- 首次撞击方块顶面时以瞬时冲击伤害触发践踏并记录已触发，粘附判定也联动触发；使用结束兜底清理残留蓄力缓存。
- 沉重反向回收速度统一乘 2.0（新配置 `heavyPullSpeedMultiplier`），`heavyPullMaxSpeed` 默认由 1.8 提至 3.6，测试服旧 TOML 同步更新。

## 2.0.1.15 —— 修复【沉重】牵引速度同步（syncVelocity）与抬升/锤头重力（2026-12-26）

- `BallTrampleHelper` 新增统一 `pullEntityTowardHeavyTarget` 与纯向量 `computeHeavyPullVelocity`：方向改为脚底指向目标、离地/撞墙时抬升、写入 `Entity.syncVelocity = true` 与 `needsSync = true`；【践踏】击飞同步补上 `syncVelocity`。
- 沉重锤头收链改用统一牵引并同步线长，同时补回 RETURNING 分支的自身重力、空气阻力、方块碰撞与落地阻尼。
- 磁引手环改用统一牵引并在贴近时交付；普通沉重球回归反转移到 `homingBack` 之前，保持球本体正常重力/碰撞并保留扣耐久、速度缩放与超时逻辑。
- 补充牵引向量单元测试与源码契约断言。

## 2.0.1.14 —— 新增沉重球（践踏/沉重）与流星锤绳长基础数值化（2026-12-26）

- 新增 `rotation_craft:heavy_ball`：伤害 5、耐久 600、重量 7、弹性 0、蓄力 20、稀有度 0、流星锤绳长 60；【践踏】滞空每 4 格空气增加 1 级初始蓄力，落地范围伤害/击飞/地表粒子/重砸音效；【沉重】为唯一特性，不继承组合球。
- 球自动回归、磁引手环主动吸引、流星锤收链对【沉重】方向反转（改为牵引玩家），并加 5 秒免摔伤保护。
- 流星锤绳长纳入 `BallProfile` 基础数值与组合球均值向上取整（30/45/38/53/60）；修复锤头搜索半径、登录清理半径、客户端同步绳长、读档持久化与尖啸阈值 3 处超 30 格暗雷。
- 同步双目录 Wiki 与沉重球资源/模型/标签/配方。

## 2.0.1.12 —— 修复流星锤与联装球筒合成表拒绝堆叠材料（2026-12-26）

- `FlailRecipe` 的 `ballOrNull` 与 `chainOrNull` 去掉 `stack.getCount() != 1` 限制：堆叠的铁链或满耐久球放入合成格均可合成，工作台每次仍只消耗 1 个。
- `BallTubeUpgradeRecipe.matchPattern` 去掉 `stack.getCount() != 1` 限制：联装球筒升级时 5 号位堆叠拴绳（`minecraft:lead`）也可合成，单次与 Shift 批量合成均安全。
- 新增 `StackedRecipeInputContractTest` 源码契约断言。

## 2.0.1.11 —— 修复组合球流星锤 3D 锤头实体与物品图标渲染异常（2026-12-25）

- `Ball3DModels` 新增共享 `comboQuadrantKeys`（含 `COMBO_SOURCES` 兜底），`BallRenderer` 改为复用。
- `FlailHeadRenderState`/`FlailHeadRenderer` 接入组合球四象限 3D 两趟渲染（实心→半透明），无可用模型时才退回原版 2D；【潮涌】水纹与 3D 锁链照常提交。
- 新增 `FlailComboSpecialRenderer`：把组合球四象限合成后按 10×10 球头区域重采样并叠铁链层，提供值语义渲染键、LRU 动态纹理缓存与资源重载清理；`RotationCraftClient` 注册 `rotation_craft:flail_combo`，`items/flail.json` 在 bare 与普通分支补充 `combo_ball` 特例。
- 新增 `FlailComboRenderTest` 覆盖 26 球象限模型/铁链资源、像素映射边界与源码契约测试。

## 2.0.1.10 —— 彻底修复【封印】对生物压制失效（2026-12-25）

- `BallExtraTraits` 扩展封印清除：清 `setLastHurtByMob`、攻击态、拉弓/拉弩等使用物品、中立怒气、苦力怕膨胀、烈焰人蓄火与 Brain `ATTACK_TARGET`/`ANGRY_AT`；新增 `EntityTickEvent.Pre`、`LivingChangeTargetEvent`、`LivingIncomingDamageEvent` 三道拦截，`EntityTickEvent.Post` 去掉 `Enemy` 限制。
- `BlazeAttackGoalMixin` 在攻击 tick 开头检查封印，强制熄火并取消攻击；`BasaltSmokeManager.onMobDamaged` 对被封印生物早退，不再恢复仇恨。
- `BallPhysicsCore.traitFired` 增加服务端懒触发 `rollTraitsOnce`，防止第 0 刻即时命中漏掷词条。

## 2.0.1.9 —— 组合球数值类基础与数值类特性词条合成改为向上取整（2026-12-25）

- `BallFragments` 新增 `ceilValue`（带 1e-9 浮点容差）；二合一/四合一中伤害、重量、弹性、蓄力、不精确度、坚固、感应、磁吸、智慧、电击、穿透、破坏王、招蜂引蝶、滚雪球、狱火全部由向下取整改为向上取整；点金、滋养、粘附与阈值类/布尔类/唯一特性保持原规则，半成品碎片仍保留小数。
- `comboProfileRaw` 与 `toughAfterCombine` 同步改用 `ceilValue`，清除组合球取整用 `Math.floor`；同步 Wiki `球与词条.md` 说明与示例。

## 2.0.1.8 —— 修复切石机中间列表球切片预览与实际放入球对不上（2026-12-25）

- `BallCuttingRecipe` 新增 `shouldKeepCuttingOption` / `previewOptionCount`：不可切球隐藏切片条目，组合球仅保留四分之一条目且预览数量为 1，普通球保留 2/4。
- `StonecutterMenuMixin` 动态同步配方列表：读取球堆内真实球体 `BallClusterItem.asBall`，按 `sourceIndexFor` 重写预览 `FRAGMENT_SOURCE`、数量与显示栈；对球堆/组合球同 ID 换组件强制刷新 `setupRecipeList`；过滤耐久不足/唤魔书/未知来源与组合球半球条目，原版其他配方不动。
- 新增 `StonecutterBallPreviewTest`：纯逻辑、26 颗碎片资源对齐与源码契约测试。

## 2.0.1.7 —— 主防球筒【快速装填】自动装弹（CD 条/饰品栏）+ 主防狗坐下加速/空弹坐下/15% 起身回传（2026-12-25）

- 主防球筒支持【快速装填】（附魔台/附魔书），玩家背包与 Curios 饰品栏内按 `100/80/60` 刻周期自动补 1 组弹药；开始装弹即扣料并记入 `ActiveDefenseAutoReloadState`，到点安全写入，放不下则退回；球种白名单取当前槽内球种、装弹中球种与最近 2 种记忆球种。
- 客户端主防球筒叠加从底向上的半透明白色 CD 条（背包/容器/Curios/快捷栏），弹药数字压在其上；装弹/拦截改组件不触发换手晃动。
- 主防狗装弹按快速装填等级提速（站立 I/II/III=2.5/2.0/1.5 秒），坐下再翻倍（1.25/1.0/0.75 秒）；打空最后一组自动坐下，玩家可右键叫起；自动坐下的狗装填至 `max(2, ceil(15% 总弹药))` 时起身并安全传送至主人附近。
- 新增自动装弹状态组件/附件/4 项配置；补充 `WolfArmorLoadoutTest` 纯逻辑与源码契约测试。

## 2.0.1.6 —— 修复普通/空爆球筒狗不捡球 + 主防球筒狼铠中排 3 格均可放弹药（2026-12-25）

- `ModAttachments` 新增 `DOG_RELOAD_FORCED_SIT`；`WolfTubeAI` 装填前检查狼铠火药并记录强坐标记，缺火药不再坐下 10 秒；装填中补满/取空火药可提前取消，换筒/摘筒仅站起被强制坐下的狗，不误动玩家手动坐下。
- `WolfArmorLoadout` 新增 `hasAnyGunpowder`、`shouldStartTubeReload`、`shouldStandUpAfterReloadCancel`、`canManuallyPlaceBallInSlot`；主防补弹取弹顺序改为中排 1→2→3 从左到右。
- `WolfArmorMenu` 在主防球筒时允许中排三格手动/Shift 快速放入任意球或非空球堆；切回普通/空爆仍只允许主槽放入，已存在副槽球可正常取出消耗；`resetTubeTimers` 恢复强制坐下的狗；`WolfArmorHandler` 装填期主副手均禁止叫起。
- `DogBallBehavior` 捡球目标改为稀有度优先、同稀有度最近、等距实体 ID 稳定决胜，并扩展扫描覆盖狗自身周围（限制主人距离避免跟随瞬移）。

## 2.0.1.5 —— 【头皮屑】仇恨机制平衡（仅起烟瞬间掉仇恨，攻击可重新激怒）（2026-12-25）

- `BasaltSmokeManager` 新增 `clearInitialAggroForCloud`：烟幕生成瞬间一次性清除烟内及视线被遮挡怪物的当前目标、Brain 攻击目标、中立怒气与 `lastHurtByMob`；删除 `onServerTick` 每 5 刻持续清空仇恨的循环。
- 新增 `shouldBlockTargetChange` 与 `PROVOKED_TARGETS` 豁免表：烟幕存续期间仍阻断主动视线索敌，但受到玩家/生物主动攻击后立刻恢复对攻击者的仇恨，并在 20 秒（400 刻）内允许反击；`clearAggro` 补充清空 `lastHurtByMob`。
- `NetherSmokeAndGlowTest` 新增纯判定四组合与源码契约测试；同步本地双目录 Wiki（未推送）。

## 2.0.1.4 —— 修复主防白色拦截轨迹缺失 + 根治超音速拍球秒杀（2026-12-25）

- `ProjectileDamageLogic` 新增 10 参双保护中心重载：主防拦截时把被撞弹射物速度钳制到 `max(原速, 1.2)`、拦截球钳制到 `max(被撞球原速, 2.0)`，并依次避让狗与主人中心，夹缝叠加向上分量并清除水平危险分量。
- `ActiveDefenseSystem` 新增 `spawnInterceptTrail`（每 0.35 格一颗强制可见 CLOUD，8~28 颗），即时与飞行扫掠分支均画白烟；拦截球飞行途中每刻由 `BallPhysicsCore.tick()` 续画，碰撞点前再补最后一段；配置携带者/保护者 UUID 并传双中心。
- `BallPhysicsCore` 球撞球主防分支改走限速双中心偏转，不再走未限速 1D 弹性碰撞；球撞非球弹射物分支与即时拦截同步传双中心；保留 2 参/4 参旧重载。
- `ActiveDefenseAndDeflectionTest` 新增速度钳制、双中心避让与源码契约测试。

## 2.0.1.3 —— 空爆近炸多目标顶点分配（2026-12-25）

- `BallTubeLogic` 新增 `AirburstAssignedSlot` 与 `assignAirburstTargets`：主目标固定第 0 号锚点顶点，其余合法目标按距离由近到远依次占用点积最大的未占用顶点；多余弹药继续随机填充未占用顶点，`targetIndex = -1` 表示自由散射。
- `BallPhysicsCore` 近炸改为收集半径内全部合法存活生物并按包围盒距离升序；`triggerAirburst` 改为目标列表版，逐个给子球绑定 `airburstAimTargetId`，`RELEASE` 阶段沿用既有实时弹道解算分别瞄准各自目标。自然空爆 `FUSE_TIMEOUT` 与 1 参重载保持不变。
- `BallTubeTest` 新增 6 项多目标分配断言（1/3/7/20 数量、重复方向、源码契约）。

## 2.0.1.2 —— 空爆展开棱长改 1 格 + 生物近炸检测范围改 4 格（2026-12-25）

- 空爆子球正十二面体默认棱长 `2.0` → `1.0` 格（理论外接半径约 `1.4013` 格）；`airburstDodecahedronEdgeLength` 范围保持 `0.5 ~ 16.0`。
- 生物近炸默认检测半径 `3.0` → `4.0` 格；`airburstProximityRadius` 范围保持 `0.5 ~ 16.0`。
- 同步测试实例 `rotation_craft-startup.toml` 的已落盘旧值，防止旧配置覆盖新默认值；补充 `BallTubeTest` 默认值与外接半径断言；同步本地双目录 Wiki `球筒.md` / `配置项.md`。

## 2.0.1.1 —— 下界合金球合成配方材料调整（远古残骸 → 下界合金锭）（2026-12-25）

- `netherite_ball.json` 的 `8/4/6/2` 位材料由 `minecraft:ancient_debris`（远古残骸）调整为 `minecraft:netherite_ingot`（下界合金锭）；中心 `5` 位仍为下界合金升级锻造模板，产出 `count: 1` 不变。
- `BallShatterDrops` 按工作台配方反查原料，无需额外 Java 改动；新增 `NetherSmokeAndGlowTest` 配方材料断言。
- 同步本地双目录 Wiki `球与词条.md` 的下界合金球配方描述（两目录逐字一致，未推送）。

## 2.0.1.0 —— 狼铠球筒挂载系统 + 主动防御球筒【多重射击】容量翻三倍（2026-12-25）

- 主动防御球筒（含联装）适用【多重射击】，每格容量 `computeSlotCap(base, true)` = base×3，封顶 64；菜单 5 处上限统一走 `ActiveDefenseBallTubeItem.maxSlotStackOf`。
- 新增 `WolfArmorLoadout`（7 格：球筒 / 主弹药 / 2 副弹药 / 3 火药）、狼铠挂载菜单与 3 行原版风格界面、`WolfArmorHandler`（Shift+右键打开、装填期禁站立、狼铠打碎掉落内部物品）、实体附件与狼铠数据组件。
- 新增 `WolfTubeAI`：普通/空爆球筒远程轮射、坐下 10 秒装火药、装填失败放弃复位；主动防御球筒绕主人不捡球、5 秒补一组弹药、以狗为中心调用 `ActiveDefenseSystem.tickActiveDefenseForEntity` 拦截。
- 狗装备球筒狼铠时 `tierOf` 强制 `Tier.LOW`；捡回同种球优先并入狼铠三格；球筒/空爆装填锁定期间不捡球不开火。
- 新增 `WolfArmorLoadoutTest`（轮射 CD / 副槽门禁 / 多重容量与 UI 贴图 / 源码契约）并更新 `ActiveDefenseAndDeflectionTest`。

## 2.0.0.50 —— 完善空爆球筒：自然空爆底顶点对齐与生物触发弹道必中（2026-12-25）

- `BallTubeLogic` 新增 `AIRBURST_DOWN_ANCHOR` 与 `rotateIcosahedronToAnchor(anchorDir)`（Rodrigues 刚体旋转，保持 20 个顶点与 30 条等长棱）；`pickAirburstDirections` 新增 3 参锚点重载，固定保留第 0 号锚点方向；新增 `solveBallisticAimDirection`，按 MC 离散推进顺序（位移→阻力→重力）扫描并二分求最小正根，超射程取最优兜底，保证不返回零向量或 NaN。
- `BallPhysicsCore` 新增 `AirburstTriggerReason`（`FUSE_TIMEOUT` / `PROXIMITY_ENTITY` / `DEFAULT`）与 `airburstAimTargetId`（NBT `rc_airburst_aim_target`）；近炸优先于定时引信，按包围盒距离选最近合法存活生物，无目标时满 1 秒引信触发正下方对齐空爆。
- 保留 1 参 `triggerAirburst(ServerLevel)`；3 参实现按原因选取锚点：自然空爆对准正下方并固定第 0 子球为底顶点，近炸按「爆心 → 目标中心」对齐并给第 0 子球记录目标 UUID。
- 子球 RELEASE 阶段在停顿结束、真正发射前按目标实时位置/速度（过滤站地残留负重力）、真实初速、重力与阻力精确解算弹道；瞬发【尖啸】直瞄目标中心；保留原 `this.triggerAirburst(shriekLevel);` 协同。
- 新增 `BallTubeTest` 三组测试：正下方几何不变量、五种离散弹道命中/重叠、源码契约；离线测试构建并部署 `2.0.0.50`。

## 2.0.0.49 —— 修复部分球投掷 0 消耗耐久并增加每趟保底扣 1 点护栏（2026-12-25）

- `ProjectileDamageLogic` 新增 `shouldApplyMinimumThrowCost`：仅有限坚固、本趟未扣过、未空爆沉默、非虚影、非锤头时要求保底扣 1 点。
- `BallPhysicsCore` 新增并同步 NBT 字段 `durabilityConsumedThisThrow`；两处 `consumeDurability`、拦截即时结算与 `triggerAirburst` 扣耐久后均置位。
- 修补显性漏扣：`shriekLand` 弹性 0/无面时清零速度后补 `consumeDurability("尖啸")`；`bounceOffEntity` 末尾补 `consumeDurability("反弹")`。
- 新增 `ensureMinimumThrowDurabilityCost()`，并在 `enterSettledState`、`giveTo`、`hurtServer` 隐藏血量归零掉落前调用；`BallReturnHelper.deliverToOwner` 交付前同样调用，碎裂则直接 return 不再交付/掉落完整球。
- `ActiveDefenseSystem` 非 `BallPhysicsCore` 弹药回退构造 `BallProjectile` 时补齐 damage/weight/toughness/bounce。
- 新增 `BallThrowDurabilityCostTest`；离线全量测试通过；部署 `2.0.0.49.jar` 并移除 `2.0.0.48.jar`。

## 2.0.0.48 —— 支持球堆装填主动防御球筒（2026-12-25）

- `ActiveDefenseTubeContents` 新增 `ballCountInSlot`：球堆按内部球列长度计数，普通球按堆叠数计数；`ammoPairs` 按实际球数计算；`consumeOnePair` 识别球堆并逐颗取出最低耐久的一颗，剩余球重新封装为球堆（空则清空），普通球保持原逻辑，同时扣 1 个火药。
- `ActiveDefenseTubeMenu` 新增 `computeClusterInsertCount` 与 `tryInsertFromClusterIntoSlot`：上行球槽允许放入不超过每格上限的球堆，右键拆入 1 颗、左键/Shift 批量拆入至上限，按空槽/已有球堆/普通球三种情形合并或转普通堆叠，并从来源球堆扣减；重写 `clicked` 拦截球堆点击，升级 `quickMoveStack` 支持球堆批量分流，阻止大球堆被原版点击硬塞。
- 新增拆入数量全分支与源码契约单测；离线全量测试通过；部署 `2.0.0.48.jar` 并移除 `2.0.0.47.jar`。

## 2.0.0.47 —— 拦截碰撞即时扣除耐久、不坚固球即时碎裂与完整命中效果（2026-12-25）

- `ProjectileDamageLogic` 新增 `InterceptDurabilityResult` 与 `computeInterceptDurability`：永久坚固 `-1` 不扣不碎，不坚固 `<=0` 碰撞即碎，有限坚固扣除 `1 + max(0, extraCost)`，归零即碎。
- `BallPhysicsCore` 新增 `tryTriggerHellfireOnceAt(level, hitPos)`，原 `tryTriggerHellfireOnce` 委托到球当前位置；重写 `handleActiveDefenseIntercept`：先补掷骰并同步位置，补全【狱火】【脉冲】【尖刺】【尖啸】【引雷】【粘附】、本球材质命中音与拦截音；按上述判定即时扣除耐久/碎裂，碎裂时发送 `ParticleTypes.ITEM` 粒子并调用 `burst()`，未碎裂的【头皮屑】启动标准 5 秒喷烟，移除旧的 `tryAnchorStickSmoke` 与 `consumeDurability` 调用。
- 即时拦截与其它弹射物偏转现在同时设置 `hasImpulse`（26.3 以反射兼容字段，实际以 `setDeltaMovement` + `needsSync` 为保证）、`needsSync`，并对被拦敌方【智慧】球清零 `wisdomLockedTargetId` / `wisdomLockedTicks`。
- 新增拦截耐久全分支与源码契约单测；离线全量测试通过；部署 `2.0.0.47.jar` 并移除 `2.0.0.46.jar`。

## 2.0.0.46 —— 修复主动防御球筒计数显示与解析预判即时拦截（2026-12-25）

- **计数显示/同步**：`ActiveDefenseTubeDecorator.DECORATION_HEIGHT` 由 24 改为 18，新增 `isWithinViewport`，快捷栏槽位恢复显示；颜色显式 `0xFFFFFFFF` / `0xFFAAAAAA`。`ActiveDefenseTubeContents` 紧凑构造对非空 ItemStack 做 `.copy()`，并按槽位长度与 `ItemStack.isSameItemSameComponents` + count 重写 `equals/hashCode`。`ActiveDefenseTubeMenu` 容器维护 `liveSlots` 镜像，get/remove/set/setChanged/clear 全部即时 `syncToStack()` 并 `playerInventory.setChanged()`，修复 Shift 合并堆叠时不写回组件的问题。
- **拦截重构**：`ActiveDefenseSystem` 新增解析预判 `solveIntercept` 与 `InterceptSolution`，移除 `scale(2.0D)` 硬编码；单弹射物按 UUID 永久只尝试一次（200 刻清理超过 1200 刻旧记录）；完整过滤静止箭、已落定/空爆/拦截球、钓鱼钩、经验瓶、友方弹射物与受保护的玩家弹射物；原版弹药回退 `new BallProjectile`；计算交汇点，`timeTicks <= 1.25` 时撒 5 颗 CLOUD 轨迹粒子并立即结算偏转/词条/额外 50 点耐久，否则交给无节流连续扫掠；同一刻允许多个目标逐一拦截。
- **碰撞扫掠**：`BallPhysicsCore` 新增 `resolveImmediateActiveDefenseIntercept`，在交汇点即刻令拦截球与目标弹射物偏转并触发拦截结算；`tick` 对未结算主防拦截球或速度平方 > 4 的球解除 4 刻碰撞节流；球与其它弹射物查询框改为 `new AABB(from, this.position()).inflate(contact + 1.0D)` 整段胶囊，主防拦截球接触半径放宽至 0.9D 并跳过球间 id 顺序限制。
- **测试**：新增 `isWithinViewport`、内容值相等/防御性拷贝、`solveIntercept` 迎面/侧飞/静态靶以及源码契约断言；离线全量测试通过；部署 `2.0.0.46.jar` 并移除 `2.0.0.45.jar`。

## 2.0.0.45 —— 修复主动防御球筒 UI 错位与原版空槽轮廓（2026-12-24）

- 修复 `ActiveDefenseTubeScreen` 直接整张 `generic_54.png` 顶部拼接导致的玩家背包框错位：改为标题栏+2 行箱子（0..53）与原版玩家背包（v=126、高 96）两段拼接，GUI 高度 150。
- 修正 `ActiveDefenseTubeMenu` 四个 Y 常量（18 / 36 / 67 / 125），新增 `slotLeftX(int barrels)` 按原版整格公式水平居中（9 联→8 … 1 联→80），并用它替换旧的 `left` 计算。
- 联装数不足 9 时先用原版灰底抹掉多余凹槽，再逐格贴回居中有效的 18×18 原版单槽贴图；空槽轮廓按 `slot.x, slot.y` 原位绘制（不再减 1）；删除重写的 `extractLabels`，消除标题重影。
- 空槽轮廓图已由猫猫替换为 MC 26.3 原版雪球/火药单色轮廓，本版未修改这两张图。
- 新增 `activeDefenseTubeLayout` 布局单测（4 个 Y 常量、5 个槽位 X、源码契约）。

## 2.0.0.44 —— 狱火修复 + 尖啸 PVP + 球/弹射物碰撞 + 主动防御球筒（2026-12-24）

- **狱火修复**：`ProjectileDamageLogic` 新增 `effectiveVolleyAge`；`BallPhysicsCore` 新增 `airburstReleaseTick`/`airburstVolleyId` 并同步 NBT，空爆子球同批免撞改用释放龄与批次 ID；命中实体与方块时把精确撞击点传给狱火溅射。`BallHeatHelper` 新增 4 参重载，方块加热前只对中心位置做一次 `ServerProtectionGuard.canPlaceOrModifyBlock` 检查，批量写热量后统一 `markDirty()`；`ProspectingHeatData` 条目上限扩容至 16384 并新增不标脏的 `addHeatRaw`。
- **尖啸 PVP**：`BallExtraTraits.shouldSkipShriekTargetByPvp` 接入 `shriekSegment`、`shriekImpactOnly`、`shriekPathOnly` 三处生物循环，玩家目标受 PVP 保护拦截。
- **球 ↔ 弹射物碰撞**：`ProjectileDamageLogic` 新增 `computeProjectileDeflection` 沿法线一维弹性解算并保证被保护方向翻转外推；`BallPhysicsCore.collideWithNearbyBalls` 统一同批免撞与主防拦截球旁路，新增与非 `BallProjectile` 的其它 `Projectile` 连续线段碰撞、速度偏转与穿透防护；主动防御拦截成功时结算狱火/脉冲/尖刺/尖啸/头皮屑并按配置扣除 50 点耐久。
- **主动防御球筒**：新增 `ActiveDefenseTubeContents`（Cod​​ec/StreamCodec 注册为 `ModComponents.ACTIVE_DEFENSE_TUBE_CONTENTS`）、`ActiveDefenseBallTubeItem`、`ActiveDefenseTubeMenu`、`ActiveDefenseTubeScreen`、`ActiveDefenseTubeDecorator`、`ActiveDefenseCurioAccess`、`ActiveDefenseSystem`；注册 1/3/5/7/9 联装物品与创造栏、模型/语言/Curios 三槽标签；新增主防配方（7139 铁锭 + 46 活塞 + 2 侦测器）与 4 张联装升级配方；`BallTubeUpgradeRecipe` 合并内容与 500 基础耐久；界面空槽绘制猫猫新绘 7 张贴图中的两张槽位轮廓，右下角装饰器显示弹药组数并做 16×24 越界保护。
- **配置**：新增 `activeDefenseRadius=5.0`、`activeDefenseSpeedMultiplier=10.0`、`activeDefenseInterceptToughnessCost=50`、`activeDefenseMaxSlotStack=2`。
- **测试与部署**：新增 `BallAirburstHellfireBlockHeatTest`、`ActiveDefenseAndDeflectionTest`；离线全量测试构建通过；部署 `2.0.0.44.jar` 并移除 `2.0.0.43.jar`（未修改猫猫已落盘 7 张贴图）。

## 2.0.0.43 —— 【照明】与【荧光】区域融合批量扫描及动态光源网格优化（2026-12-24）

- **【照明】区域融合**：`BallIlluminate.tick` 改为 O(1) 登记进按维度缓冲 `PENDING_BY_DIM`，新增 `LevelTickEvent.Post` 统一处理；同刻按 `(体素键, owner UUID)` 去重并用 `groundCache` 缓存 48 格地面射线；新增 `sampleVoxelKey`、`clusterIntersectingBounds`、`unionBounds` 纯逻辑，按 4 格 pad 将相交区域融合为连通簇，每簇仅 1 次大 AABB 实体查询，`illuminatedThisTick` 去重后每只生物仅施加一次发光效果/刷新到期/变色同步/2 颗阵营粒子。
- **【荧光】动态光源网格融合**：`BallLightManager` 新增 `LIGHT_CELL_SIZE=3`、`LIGHT_HOLD_TICKS=4`、`MAX_LIGHT_UPDATES_PER_TICK=24`、`lightCellKey`、`shouldExpireLightCell`；`tickFluorescence` 改为按维度缓冲登记；`LevelTickEvent.Post` 按 3×3×3 粗网格共享 15 级光源，已有光源仅刷新活跃刻，失覆盖滞留 4 刻后回收，单维度单刻最多 24 次放置/拆除，所有 `setBlock` 使用 flag 2；发光扫描每 5 刻按区域聚类并去重，同批生物仅施加一次。
- **缓存与拖尾限频**：`BallIlluminate`/`BallLightManager` 提供 `clearRuntimeCaches` 并接入 `BallPhysicsCore.clearRuntimeCaches`；`redstoneTrailTick` 对 `isMultishotSide` 子球拖尾间隔由 2 刻降为 6 刻（主球仍为 2 刻）。
- **测试与部署**：新增 `BallLightClusterOptimizationTest` 覆盖聚类/并集、粗网格负坐标与过期判定、全部源码契约；离线全量 285 例通过；部署 `2.0.0.43.jar` 并移除 `2.0.0.42.jar`。

## 2.0.0.42 —— 球筒贴图方向调整（2026-12-24）

- 所有球筒、联装球筒与空爆球筒贴图已逆时针旋转 90°，炮口统一朝向物品栏左上（仅资源贴图调整，未改动 Java 源码）。

## 2.0.0.41 —— 词条联动与 MC 26.3 `damageCooldownTime` 全面修复（2026-12-24）

- **【尖啸】全面联动**：`BallPhysicsCore` 新增 `tryTriggerHellfireOnce(ServerLevel)` 跨包入口；`BallExtraTraits` 新增 `shouldTriggerAncientOnShriekHurt`、`shouldAvoidSameSideByKindness`、`isProtectedByKindness` 与 `shriekHurtWithTraits`，让尖啸路径/落点伤害接入【远古 N】【狱火 X】【唤魔】【电击 N】【熔融】【魔法】【敛财】【封印】【金光闪闪】【招蜂引蝶 N】【尖刺】；路径/落点每次仅首个触发实体允许生成类词条（`pathSpawnUsed/impactSpawnUsed`），粘附冲击波与虚影路径不额外生成实体，并在唤魔移除球后立即中止；尖啸三条生物循环补【善良】同阵营避友。
- **MC 26.3 无敌帧统一**：`shriekHurt` 改为返回 `boolean`，普通与末影龙部件分支在结算前后清零 `damageCooldownTime` 与 `invulnerableTime`（虚影通道同步保存/恢复龙冷却，普通虚影通道走 `hurtWithContext` 返回值）；`BallShockChain` 保存/清零/失败还原 `damageCooldownTime`；`AncientExecutionTracker` 补处决前清零并新增 `onAncientHit(level, ancientThreshold, killer, victim)` 重载；`MobBallSpecials` 改用 `BallWisdomHelper.isInInvulnerableFrame(victim)` 并在 `onDamagePost` 补接【远古 N】。
- **范围词条【善良】避友**：`BallThunder` 的 `release` 范围/单体伤害与 `collect` 候选过滤均跳过同阵营目标；`BallHeatHelper.triggerHellfireSplash` 对同阵营生物跳过热量注入。
- **【滚雪球】合并补齐**：`BallSnowballHelper` 新增 `hasMergeableSpecialTraits`、`mergeHellfire`、`mergeAncientThreshold`；`mergedProfile` 早退改用新判断（覆盖引雷/熔融/狱火/远古等），并合并狱火与远古阈值。
- **【粘附】三缺口修复**：`BallStickHelper` 命中支持 `EnderDragonPart`（原子龙部件清零冷却后还原速度并继续词条）、普通/虚影通道统一走各自无敌帧处理；【封印】补玩家安全门，【敛财】兼容无 LivingEntity 主人的发射器来源。
- **测试与部署**：新建 `BallTraitSynergyRegressionTest` 覆盖纯逻辑全分支与全部源码契约；离线全量 282 例通过；部署 `2.0.0.41.jar` 并移除 `2.0.0.40.jar`。

## 2.0.0.40 —— 修复【智慧】卡在怪碰撞箱内 0 伤害抽搐（2026-12-24）

- **统一可命中门控**：`BallPhysicsCore` 新增 `isPiercingIgnored(Entity)` 与 `canWisdomHitTarget(Entity)`（目标为 null、已在 `piercingIgnoreEntityIds` 或 `canHitEntity` 返回 false 时一律拒绝），并将 `markEntityHitCooldown` 改为包内可见；新增 `wisdomOverlapTicks` 并在 `clearWisdomOrbitState()`、`onHitEntity()` 清锁处归零。
- **全链路接入**：`BallWisdomHelper` 的 `tryWisdomLock`（怪物主人目标分支与主扫描）、`findHigherTierTarget`、`tickOrbit` 的 `switchTarget` 扫描、`steerLockedTarget` 开头有效性检查全部接入 `!ball.canWisdomHitTarget(...)`，避免锁定穿透免疫/不可命中的目标导致每刻 180° 抽搐且 0 伤害。
- **重叠脱离兜底**：`BallWisdomHelper` 新增 `WISDOM_OVERLAP_STALL_LIMIT=3`、`canWisdomLockCandidate`、`shouldReleaseOverlapStall`；`steerLockedTarget` 在制导转向前检测球与目标碰撞箱 `inflate(0.1)` 重叠，连续 3 刻仍重叠则释放锁、`markEntityHitCooldown(target)`、沿远离目标方向以不低于 0.6 的速度弹开并同步；离开重叠则重置计数；`releaseLock`、`lockOnto`、`launchOrbitStrike` 均清零重叠计数。
- **测试与部署**：`BallWisdomIFrameHoverTest` 新增 `canWisdomLockCandidate` 全分支、`shouldReleaseOverlapStall` 阈值与源码契约断言；离线全量 278 例通过；部署 `2.0.0.40.jar` 并移除旧 `2.0.0.39.jar`。

## 2.0.0.39 —— 【智慧】重锁再武装【尖啸】+ 空爆防钻方块 + 粒子清晰度优化（2026-12-24）

- **尖啸重武装**：`BallWisdomHelper` 新增 `WISDOM_SHRIEK_REARM_COOLDOWN_TICKS=4` 与纯函数 `canRearmShriekOnWisdomLock`；`lockOnto` 末尾及 `launchOrbitStrike` 的 free 分支末尾调用 `ball.tryRearmShriekFromWisdom`。`BallPhysicsCore` 新增 `wisdomShriekRearmCount`、`lastShriekTriggerTick` 与 `tryRearmShriekFromWisdom(ServerLevel)`：首次尖啸空放后记录触发刻并清除普通追踪锁，之后被【智慧】重新锁定/转向时在冷却与总次数（封顶 `profile().wisdom()`、含尖啸/非沉默/非展开/非粘附/非喷烟/非回归门禁）校验通过后重置 `shriekFired/shriekDone` 重新武装，避免一次放空永久退化。
- **空爆防钻方块**：`BallTubeLogic` 新增 `AIRBURST_WALL_MARGIN=0.35`、`AIRBURST_MIN_EXPAND_RADIUS=0.25` 与 `clampedAirburstRadius`；`triggerAirburst` 对每个子球方向用 `ClipContext` 探测到方块距离，按墙面安全余量钳制正十二面体展开半径（极近墙保底 0.25 格）；`tick()` 的 `RELEASE` 分支落位前加入 `noCollision` 自由空气兜底（沿 `-releaseDir` 最多退 4 步、每步 0.35 格，仍碰撞回退 `airburstStageOrigin`），防止解除沉默瞬间卡入方块导致尖啸 0 格截断。
- **粒子与测距**：`BallExtraTraits.shriekSegment` 的 `multishotSide` 短段音波粒子密度改为 `Math.max(3, (int) (from.distanceTo(end) / 1.5D))`；`BallWisdomHelper.findShriekWisdomTarget` 统一使用 `candidate.getBoundingBox().getCenter()` 作为测距中心（`isShriekCandidateInRange(point, candCenter, wisdomRadius)` 与距离排序一致）。
- **测试与部署**：`BallShriekWisdomRefractTest` 新增 `canRearmShriekOnWisdomLock` 全分支及源码契约；`BallTubeTest` 新增 `clampedAirburstRadius` 无墙/靠墙/极近保底断言与源码契约；离线全量 276 例通过；部署 `2.0.0.39.jar` 并移除 `2.0.0.38.jar`。

## 2.0.0.38 —— 空爆子球三阶段改造：沉默展开正十二面体 → 顶点停顿 → 原速齐射（2026-12-24）

- **正十二面体几何与阶段纯逻辑**：`BallTubeLogic` 新增 `dodecahedronCircumradius(edgeLength)`（R = a·√3·φ/2，a=2 时约 2.8025 格，20 个顶点恰好 30 条棱长 2.0）、`AirburstStagePhase{EXPANDING,PAUSING,RELEASE}`、`AirburstStageStep` 与 `computeAirburstStageStep`（匀速直线到顶点 → 顶点精确停顿 → RELEASE）。
- **配置**：`Config.ball_tube` 新增 `airburstDodecahedronEdgeLength=2.0`（0.5..16.0）、`airburstExpandTicks=8`（1..100）、`airburstPauseTicks=6`（0..100）及 getter。
- **核心状态机**：`BallPhysicsCore` 新增同步字段 `DATA_AIRBURST_STAGING` 与 `isAirburstStaging/setAirburstStaging`、服务端阶段字段（origin/dir/speed/radius/ticks/expand/pause）与 `startAirburstStaging`；`triggerAirburst` 改为让每颗子球从母球位置沿分配方向启动沉默展开（保留 `multishotSide`、初始耐久及全部属性继承）。
- **tick 三阶段**：紧接 replay 检查后先驱动空爆阶段——客户端按同步速度推进位置并保持无重力/无碰撞；服务端逐刻按 `computeAirburstStageStep` 展开、顶点停顿，RELEASE 时解除沉默/恢复物理重力、清空阶段字段并调用 `shoot` 原速齐射，本刻穿透执行常规 tick 让【尖啸】/【智慧】等词条正常爆发。
- **全链路沉默防护**：`canHitEntity`（自身与对方）、`hitTargetOrDeflectSelf`、`onHit`、`onHitEntity`、`collideWithNearbyBalls`、`canEnterSettledState`、`getAirDrag` 均对 staging 状态生效；实体 NBT 持久化 `rc_airburst_staging` 及 origin/dir/speed/radius/ticks/expand/pause，读档缺 origin/dir 时安全解除沉默。
- **测试与部署**：`BallTubeTest` 新增正十二面体顶点/30 棱几何验证、三阶段步进（8 刻展开 + 6 刻停顿 + RELEASE）与源码契约断言；离线全量 273 例通过；部署 `2.0.0.38.jar` 并移除旧 `2.0.0.37.jar`。

## 2.0.0.37 —— 【尖啸】未被阻挡时射程上限调整为 64 格（2026-12-24）

- `Config.shriek.maxRange` 默认值由 `256.0` 改为 `64.0`（保持可配置范围 `8.0..4096.0`）；`BallExtraTraits.SHRIEK_MAX_RANGE` 常量及注释同步为 `64.0D`，并更新 `FlailHeadEntity` 相关说明，明确未被方块阻挡时沿射线最多 64 格收尾，撞墙仍按实际碰撞点结算与反射。
- 同步测试客户端旧配置 `rotation_craft-startup.toml` 的 `maxRange = 256.0 → 64.0`，避免 NeoForge 保留旧值覆盖新默认值。
- `BallShriekWisdomRefractTest` 增加默认 64 格断言；离线全量 270 例通过。

## 2.0.0.36 —— 修复【尖啸】+【智慧】追踪与折射失效（2026-12-24）

- **远距候选与视线**：`BallWisdomHelper` 新增纯函数 `isShriekCandidateInRange`（严格以当前射线点 `point` 为圆心判断智慧半径）与 `findShriekWisdomTarget`，移除原 `steerToward` 的 64 格发射点距离门，补上从当前射线点到候选包围盒中心的方块视线 `ClipContext` 检测（仅 MISS 可选），保留排除集与 `isBetterCandidate` 优先级排序；`steerToward` 直接委托 `findShriekWisdomTarget` 并返回指向目标胸口中心的单位向量。
- **统一接口**：`BallPhysicsCore` 新增 `public int getWisdomRemainingForShriek()`（未初始化 -1 按 profile 智慧次数计算，最低 0），供尖啸读取本趟智慧折射额度。
- **撞墙反射顺序**：`BallExtraTraits` 新增 `computeShriekPostBounceDir(incomingDir, faceNormal, steeredDir)` 与 `projectOntoSegment`；撞墙时先按入射方向做镜面反射得到离墙起点，再以 `steerPathWithExclude` 判断追踪方向，只有追踪方向确实朝向墙外（dot > 0.05）才采用，否则回退镜面反射，修复先转向后反射导致射回地下/墙内的问题。
- **空中追踪与连锁折射**：重构 `shriek()` 射线循环，维护 `shriekVisited`、`wisdomRefractLeft`、`wisdomRefractTotal = max(SHRIEK_WISDOM_MIN_SEGMENTS, getWisdomRemainingForShriek())`、`maxSteps = maxBounces + total*2 + 2`，每步先检索智慧：
  - 分支 A：当前射线点半径内有未访问目标则直接朝目标胸口夹取并折跃命中、记入 visited、扣折射额度；未撞墙且仍有射程与穿透额度时消耗穿透并推进到目标中心继续连锁下一只；
  - 分支 B：沿当前段胶囊扫描中途进入智慧半径的目标（`projectOntoSegment` 取最小 t、垂直距离 ≤ wisdomRadius、拐点到目标无遮挡），段截断到拐点并以 `triggerImpact=false` 只铺音波路径与路径伤害，下一轮由分支 A 折向贯穿，实现怪群间连锁折射。
- **空中不误爆**：`shriekSegment` 新增 `triggerImpact` 参数，仅 true 时结算落点 10 格范围伤害、debuff、`WARDEN_SONIC_BOOM` 音效与 `shriekBurst` 球壳粒子；空中折射拐点传 false。
- **测试与部署**：新建 `BallShriekWisdomRefractTest` 覆盖反射方向优先级、投影、远距候选范围与源码契约；离线全量 270 例通过；部署 `2.0.0.36.jar` 并移除 `2.0.0.35.jar`。

## 2.0.0.35 —— 粘附、尖刺与逆流虚影独立无敌帧同步适配 MC 26.3 `damageCooldownTime`（2026-12-24）

- **全仓补齐**：同步修复 4 处仍仅操作旧 `Entity#invulnerableTime` 的无敌帧逻辑，全面兼容 MC 26.3 `LivingEntity#damageCooldownTime`：
  - `BallStickHelper.stickStrikeInner`：伤害前同步清零 `living.damageCooldownTime = 0`。
  - `BallStickDamageGuard.onIncomingDamage`：伤害前同步清零 `event.getEntity().damageCooldownTime = 0`。
  - `DripstoneShard`：判断 `living.damageCooldownTime > 0 || living.getInvulnerableTime() > 0`，并保存/清零/失败恢复 `damageCooldownTime`。
  - `PhantomIFrameTracker.hurtWithIndependentIFrames`：在 `try/finally` 前后同步保存/清零/恢复 `target.damageCooldownTime`。
- **测试**：`BallWisdomIFrameHoverTest` 新增 `mc263DamageCooldownContracts` 覆盖上述 4 处源码契约。

## 2.0.0.34 —— 修复 MC 26.3 无敌帧字段迁移导致【智慧】球壳环绕第 0 刻退出的致命问题（2026-12-24）

- **根因定位**：反编译 MC 26.3 `LivingEntity` 字节码确认，原版受伤无敌帧已从 `Entity#invulnerableTime` 迁移至 `LivingEntity#damageCooldownTime`（受伤时置 `20`，`> 10` 拦截伤害）；`Entity#getInvulnerableTime()` 受伤后恒为 `0`，导致 `BallWisdomHelper.tickOrbit` 在进入环绕的第 0 刻就误判无敌帧已结束、立刻退出环绕重击，`BallPhysicsCore.onHitEntity` 的 `targetWasInIFrame` 也恒为 `false`。
- **修复**：`BallWisdomHelper` 新增 `effectiveInvulnerableTicks(damageCooldownTime, entityInvulnerableTime)`、`invulnerableTicksOf(LivingEntity)` 与 `isInInvulnerableFrame(LivingEntity)`，统一取 `Math.max(entity.damageCooldownTime, entity.getInvulnerableTime())`；`BallPhysicsCore.onHitEntity` 改调 `BallWisdomHelper.isInInvulnerableFrame(iFrameCheck)`。
- **测试**：`BallWisdomIFrameHoverTest` 补充 `effectiveInvulnerableTicks` 与 `damageCooldownTime` 源码契约断言。

## 2.0.0.33 —— 【智慧】球壳环绕 3D 散开、丝滑步进与防擦地精修（2026-12-24）

- **平射叉积散开修复**：`BallWisdomHelper.computeOrbitAxis(rel, bounce, seed)` 在叉积退化或接近纯水平（`|cross.normalize().y| < 0.15`）时统一启用 `seed`（黄金角方位角 + 6.3°~18° 倾角 + 奇偶正反旋向）散开，并把最大轨道倾角从 25° 收紧到 18°（`MIN_ORBIT_AXIS_Y=cos(18°)`），彻底避免多球平射时挤在同一条擦地平面。
- **丝滑角步进与防擦地钳位**：新增 `ORBIT_MAX_THETA_PER_TICK=0.135π`（约 24.3°/刻）、`ORBIT_MIN_THETA_PER_TICK=0.18`（约 10.3°/刻），`computeOrbitNextPos` 新增 6 参重载支持 `minY` 底部安全高度钳位（保持 3D 球壳半径严格等于 2.0）；`tickOrbit` 传入 `target.getY() + 0.35D`，并在目标失效/死亡/卸载时同步清理 `clearOrbitStrikeReservation`。
- **环绕免除空气阻力**：`BallPhysicsCore.getAirDrag()` 对 `this.isWisdomOrbiting()` 返回 `1.0F`，消除原版 `applyInertia()` 的 `0.99` 减速导致的客户端/服务端位置偏移与微抖。
- **测试**：更新 `BallWisdomIFrameHoverTest`（18° 倾角、6 个不同 `seed` 的平射轴互不相同、丝滑角速度区间、`minY` 钳位恒定 2.0 半径、近距平滑扩张与新源码契约）。

## 2.0.0.32 —— 【智慧】多球环绕随机轮流突袭 + 3D 散开 + 防互撞（2026-12-24）

- **单目标随机轮流突袭**：`BallWisdomHelper` 新增 `ORBIT_STRIKE_RESERVATION_TICKS=10`、`WISDOM_ORBIT_MAX_TICKS=240`、`selectRandomOrbitStrikerIndex`、`isOrbitStrikerReservationActive` 与按维度隔离的 `ORBIT_STRIKE_RESERVATIONS`（WeakHashMap）预约表；`tickOrbit` 保留 2 格内其他目标转火为最优先，在目标无敌帧结束时从当前环绕该目标的候选球中随机仅派 1 颗 `launchOrbitStrike` 俯冲，其余继续留在 2 格球壳等待下一轮，突袭预约 10 刻内防止重复派球。
- **3D 立体散开**：`computeOrbitAxis` 新增 `seed` 三参重载（两参兼容委托 seed 0），共线退化时按实体 ID 生成倾角约 6°~25°、正反旋向交替的分散轴；`enterOrbit` 使用 `ball.getId()` 计算轴，避免多球同向齐射叠成一颗。
- **禁止环绕球互撞**：`BallPhysicsCore.canHitEntity` 对 `BallPhysicsCore` 分支增加 `this.isWisdomOrbiting() || otherBall.isWisdomOrbiting()` 直接屏蔽；`ballTickPost` 在环绕时跳过 `collideBallsTick()`；`collideWithNearbyBalls` 遍历其他球时跳过任一方处于环绕态的碰撞。
- **命中清理预约**：`onHitEntity` 在 `hurt == true` 且命中 `LivingEntity victim` 时调用 `BallWisdomHelper.clearOrbitStrikeReservation(serverLevel, victim.getUUID())`，让后续目标未被命中时不再被残留预约阻塞。
- **测试**：`BallWisdomIFrameHoverTest` 新增随机索引边界、预约有效期、三参轴分散/正反旋向与源码契约断言；全量 265 例通过。

## 2.0.0.31 —— 修复【智慧】半径 2 格球壳环绕未生效（2026-12-24）

- **智慧次数懒初始化**：`BallPhysicsCore` 新增 `ensureWisdomUsesInitialized()`，在 `rollTraitsOnce()`、`onHitEntity()` 伤害/环绕判定前及 `ballTickPost()` 初始化位置调用；修复首次直击时 `wisdomUsesLeft == -1` 导致 `shouldEnterOrbitAfterHit` 的“仍可追踪”判定恒为 false、无法进入环绕及影响发光倍率的问题。
- **环绕轴倾角钳制**：`BallWisdomHelper.computeOrbitAxis` 在叉积退化时直接返回竖直轴 `(0,1,0)`；并对一般轴把 `|y|` 钳制到 `MIN_ORBIT_AXIS_Y=cos(25°)` 以上，确保轨道平面相对水平面倾角 ≤25°、半径 2 格最低点仅低于目标中心约 0.845 格，杜绝钻地。
- **球壳步进平滑**：`computeOrbitNextPos` 增加径向平滑扩张（`curDist + max(speed, 0.85)` 渐进到半径，最多 1~2 步）并把单刻角步进钳制到 `0.12..0.24π`，保留原始弹开速度存储于 `wisdomOrbitSpeed`，修复无敌帧窗口内大折线/径向瞬移。
- **环绕方块保护与客户端同步**：新增同步字段 `DATA_WISDOM_ORBIT_TARGET_ID`（默认 -1）及 `get/setWisdomOrbitTargetEntityId`、`isWisdomOrbiting`，在 `clearWisdomOrbitState`/`enterOrbit`/`clearOrbit` 维护双端 ID；`shouldIgnoreOrbitCenterCollision` 同时匹配服务端 UUID 与客户端同步 ID；`onHit` BLOCK 分支在 `isSettled()` 之后保护环绕态（翻转环绕轴、安全退墙、清速后 `return`，不触发 bounceOff/扣耐久）；`canEnterSettledState()` 对环绕态返回 false；`ModEntities.BALL` 的 `updateInterval(10)` 改为 `2`。
- **测试**：更新 `BallWisdomIFrameHoverTest`（轴倾角 ≤25°、球壳 2.0 多步稳定、高速单步 ≤0.25π、近距 0.4 格 1~2 步扩张、源码契约）；全量 261 例通过。

## 2.0.0.30 —— 【智慧】升级为「半径 2 格 3D 球壳轨道环绕」机制（2026-12-24）

- **Config.wisdom**：新增 `orbitRadius`（默认 `2.0`，范围 0.5..8.0）与 `orbitSwitchRadius`（默认 `2.0`，范围 0.5..10.0）及 getter `wisdomOrbitRadius()` / `wisdomOrbitSwitchRadius()`。
- **BallPhysicsCore**：新增球壳环绕状态字段 `wisdomOrbitTargetId / wisdomOrbitSpeed / wisdomOrbitAxis / wisdomOrbitTicks / wisdomOrbitFreeReattack / pendingWisdomOrbitTarget / pendingWisdomOrbitFreeReattack`，在 `setSettled(true)` 与 `resetThrowTraitFlags()` 清零；新增 `clearEntityRehitCooldown(Entity)`；三处碰撞门由 2.0.0.29 的无敌帧拦截改为 `shouldIgnoreOrbitCenterCollision`（仅环绕态屏蔽环绕中心，非环绕态正常撞击原版无敌帧高伤叠加）。
- **命中结算**：`onHitEntity` 记录 `targetWasInIFrame`，发光目标倍率延后清零（仅 `hurt == true` 才清 `wisdomUsesLeft/wisdomTargetGlowing`，否则恢复 `wisdomHitMultiplier=1`），命中后按 `shouldEnterOrbitAfterHit` 登记环绕目标（`hurt` 且仍可追踪，或 `!hurt && iFrame` 免费再攻）；反弹路径在 `bounceBack()` 取得真实速度后调用 `enterOrbit`，`friendlyBounced` / 穿透继续 / 破碎分支清空 pending。
- **BallWisdomHelper**：撤除 2.0.0.29 在 `lockOnto` / `steerLockedTarget` 的无敌帧提前 return；新增 `shouldEnterOrbitAfterHit`、`shouldIgnoreOrbitCenterCollision`、`computeOrbitAxis`、`computeOrbitNextPos`、`enterOrbit`、`tickOrbit`、`clearOrbit`；环绕半径 2 格、保留弹开速度且无重力，2 格内近距转火（排除中心/主人/载具/无敌帧/冷却并检查遮挡），无敌帧结束退出环绕并清防粘连冷却后以不低于原速再次锁定攻击（免费再攻分支不额外扣次数）；`stillTracking` 纳入环绕目标。
- **测试与配置**：`BallWisdomIFrameHoverTest` 更新为 2.0.0.30（纯函数分支、球壳半径与步进、源码契约）；全量 261 例通过。测试客户端 TOML 本版无新增配置项需同步。

## 2.0.0.29 —— 优化【智慧】：锁定目标处于无敌帧时保持无重力惯性漂浮、免碰撞伤害（2026-12-24）

- `BallWisdomHelper` 新增纯函数 `isInInvulnerableFrame(int)`（`invulnerableTime > 10`）与 `shouldBlockHitOnLockedIFrame(hasWisdom, isLockedTarget, targetInIFrame, isPhantomReplay)`，以及实体判定 `shouldIgnoreLockedIFrameCollision(ball, target)`（仅带【智慧】、锁定同一目标、目标处于无敌帧且非虚影回放时生效）。
- `BallPhysicsCore` 在 `canHitEntity`、`onHit`（实体碰撞）、`onHitEntity` 三处碰撞入口接入该护栏：无敌帧期间碰撞零伤害、不反弹、不扣耐久、不消耗发光倍率、不解除锁定。
- `lockOnto`：完成锁定记录与成就后，若目标处于无敌帧且非虚影回放，仅开启并保持 `setNoGravity(true)` 后直接 return，不清零/不改速度；`steerLockedTarget`：通过全部存活/加载/视线/超时校验后、转向计算前插入同样的无敌帧分支，仅 `setNoGravity(true)`、`wisdomNoTargetTicks=0`、`wisdomHitGrace=max(...,2)` 后 return，保持无重力惯性漂浮；无敌帧结束后恢复原有制导。转向时若球心与目标胸口 `aim` 几乎重合（`direction.lengthSqr() <= 1e-6`），用兜底单位方向 `(0,-1,0) * speed` 并 `needsSync=true` 确保立刻恢复命中。
- 新建 `BallWisdomIFrameHoverTest`：覆盖无敌帧阈值 11..20/0..10、`shouldBlockHitOnLockedIFrame` 全分支，以及三处碰撞入口、`lockOnto`/`steerLockedTarget` 无敌帧分支无 `Vec3.ZERO` 的源码契约；全量 258 例通过。

## 2.0.0.28 —— 修复联装/空爆球筒发射回响球丢失本体 + 空爆与尖啸协同 + 退墙 bug 修复（2026-12-24）

- **强加载票据与配额**：`BallPhysicsCore` 强加载票据申请改为 `this.returnToOwner && !this.multishotSide`，禁止多重射击/空爆的侧翼分身抢占玩家配额；`Config` 默认 `maxForcedChunksPerPlayer=12`、`maxForcedChunksPerLevel=64`。
- **尖啸射线模拟距离护栏**：`BallExtraTraits.clipToLoadedOnly` 沿途优先要求 `level.isPositionEntityTicking(p)`，起始 16 格内退回 `level.isLoaded(p)` 防误截，避免回响球尖啸把本体送入边缘休眠区块导致丢失。
- **空爆与【尖啸】/【忠诚】协同**：常规空气爆检测增加 `!homingBack && !shriekDone` 防回归途中误爆；`ballTickPre` 尖啸门禁增加 `!airburstSilenced`；尖啸算完 `shriekDone=true` 后若仍处于 `airburstArmed` 且未沉默/未移除/未粘附则立即在落点调用 `triggerAirburst`；`triggerAirburst` 非销毁分支清理 `homingBack=false`、`noPhysics=false`、`setNoGravity(false)`，保留扣除 20 耐久后的剩余耐久供【忠诚】/【空气动力球】沉默本体正常回收。
- **分身回响球粒子降载**：`shriekSegment` 对 `isMultishotSide` 球将 SONIC_BOOM 粒子间隔放宽为每约 2.5 格一颗；`shriekBurst` 新增 `lightweight` 重载，分身球 `points=8`、普通球保持 24；伤害/击飞/效果逻辑不变。
- **退墙修复**：`resolveSafeContactPos` 去掉 `noCollision` 的错误取反，改为返回第一个真正无碰撞的安全候选点。
- **测试与配置**：`BallTubeTest` 新增 2.0.0.28 源码防线断言；全量 255 例通过；同步更新测试客户端 `rotation_craft-startup.toml` 的 `maxForcedChunksPerPlayer=12`、`maxForcedChunksPerLevel=64`。

## 2.0.0.27 —— 空爆延时改为 1 秒 + 同步测试客户端旧配置（2026-12-24）

- `Config.ball_tube.airburstFuseTicks` 默认值由 `80`（4 秒）改为 `20`（1 秒）；`BallTubeTest` 增加默认值 20 的源码断言，并确认 `spreadDegrees` 默认 `10.0D`。
- 同步测试客户端旧配置 `D:\Minecraft\.minecraft\versions\26.3-NeoForge测试\config\rotation_craft-startup.toml`：`spreadDegrees = 15.0 → 10.0`、`airburstFuseTicks = 80 → 20`，防止 NeoForge 保留旧值覆盖新默认值。
- 全量 254 例测试通过。

## 2.0.0.26 —— 空爆子球初速调整为 1 倍基础初速（2026-12-24）

- `Config.ball_tube` 新增 `airburstChildVelocityMultiplier`（double，默认 `1.0`，范围 `0.1..20.0`，注释「空爆子球相对球基础物理初速的倍率」）及 getter `airburstChildVelocityMultiplier()`。
- `BallTubeItem`：母球出膛速度保持 `物理初速 × ballTubeVelocityMultiplier(3.0) × 极速倍率`；空爆子球 `armAirburst` 的重发射初速改为独立按 `profile.physicalVelocity() × airburstChildVelocityMultiplier(1.0) × swiftnessMul` 计算，不再沿用母球的 3 倍初速。
- `BallTubeTest` 补充断言：Config 存在该配置项且默认 `1.0D`；`BallTubeItem` 使用 `Config.airburstChildVelocityMultiplier()` 传入 `armAirburst(ball.getToughness(), airburstChildSpeed)` 且母球仍用 `Config.ballTubeVelocityMultiplier()`；全量 254 例通过。

## 2.0.0.25 —— 移除十一联装、偏转角改回 10°、修复联装配方拴绳漏判 + 新增「空爆球筒」系列（1/3/5/7/9 联装）（2026-12-24）

- **部分 A**：移除 `ball_tube_11` 的物品注册、物品/模型/配方 JSON、附魔标签、创造页与中英文本地化（对应 png 已由美术侧删除）；`Config.ball_tube.spreadDegrees` 默认改回 `10.0`；`BallTubeUpgradeRecipe` 修复 3×2 中 5 号拴绳格 `ry==0&&rx==1` 被误判为空导致联装无法匹配的 bug，并新增 `side` 字段（Codec/StreamCodec）复用同一序列化器支持普通/空爆两套联装配方；现有 4 份普通联装 JSON 补 `"side":"rotation_craft:ball_tube"`；JEI 扩展改为按 `side()/center()/result()` 动态渲染。
- **空爆球筒**：新增 5 件物品 `airburst_ball_tube / _3 / _5 / _7 / _9`（`new BallTubeItem(props..., barrels, true)`，不可堆叠、800 耐久、铁锭修复、UseEffects 免减速），`BATTLE` 创造页按 1/3/5/7/9 展示；`Config.ball_tube` 新增 `airburstChargeCapMultiplier=4`、`airburstChargeCostMultiplier=20`、`airburstFuseTicks=80`、`airburstProximityRadius=3.0`、`airburstToughnessCost=20`。
- **空爆逻辑**：`BallTubeItem` 扩展 `airburst` 字段/三参构造/isAirburst；装药上限 `base*4`（1/3/5/7/9 默认 4096/12288/20480/28672/36864）、单球消耗 `×20` 且仍吃【轻盈】；Tooltip 保持单行装药；空爆球筒生成 `BallPhysicsCore`（含多重射击侧翼球）时调用 `armAirburst(ball.getToughness(), baseSpeed)`（baseSpeed = 物理初速×3×极速），普通球筒不调用。`BallTubeLogic` 新增正二十面体 20 面心单位方向（8 立方顶点 + 12 矩形方向、中心对称）、`AirburstPlan`、`computeAirburstPlan`、`pickAirburstDirections`、`maxCharge`/4 参 `ballWeightCost`。
- **母球空爆机制（BallPhysicsCore）**：持久化字段 `rc_airburst_{armed,silenced,ticks,init_tough,speed}`；`armAirburst`；服务端 tick 引信计数（80 刻）与 3 格近炸扫描（排除主人/旁观/死亡）触发 `triggerAirburst`：按计划生成 1~20 颗 `BallProjectile` 分身子球（`setMultishotSide(true)`、不二次空爆、耐久≤初始、继承伤害/重量/弹性/强弩倍率/穿透/弩源、沿 20 面心方向以 3 倍初速 `shoot` 并加入世界），播放 `BALL_AIRBURST` 音效；永久坚固母球不扣耐久，普通母球扣 20 点（余 0 则 `discard()` 静默销毁，否则清速准备下落进入静止）；`airburstSilenced` 母球在 `canHitEntity`/`onHitEntity`/`onHit`/`consumeDurability`/`burst` 全线拦截（方块碰撞归零速度、不结算伤害/词条/掉落）。
- **资源**：`ModSounds.BALL_AIRBURST` + sounds.json `ball_airburst`（4 条 explode 音量 0.2）；空爆单管 shaped 配方（`I I / ICI / IDI`，C=iron_chain、D=dispenser）与 4 份 airburst 联装升级配方（side=airburst_ball_tube）；3 份附魔标签覆盖普通5件+空爆5件并清除 11 联装；20 份物品/模型 JSON；zh_cn/en_us 增加 5 个空爆名称与 `ball_airburst` 字幕；未改动任何 PNG。
- **测试**：`BallTubeTest` 更新为 10° 角度期望、断言 `ball_tube_11` 彻底清除、验证 `side/center/result` 配方与 5 号拴绳槽修复、空爆 4× 上限/20× 消耗（含轻盈）、正二十面体 20 方向、`computeAirburstPlan` 全分支、`pickAirburstDirections` 无放回，以及 10 贴图/20 模型/10 配方/音效/标签/本地化资源完整性；全量 254 例通过。

## 2.0.0.24 —— 头皮屑收尾清理 + 新武器系列「球筒」与「x 联装球筒（3/5/7/9/11）」（2026-12-24）

- **部分 A 头皮屑收尾**：`BallPhysicsCore.canHitEntity` 对球目标同时跳过 `isDandruffSpraying() || isStickActive()`；彻底移除死字段 `dandruffStickEndTick` 与全部引用，`tryAnchorStickSmoke` 仅保留 `shouldLaunchStickSmoke(dandruffStickStacks, isDandruffSpraying, isPhantomReplay)` 主路径（不满足直接 false）；`BallExtraTraits.shriek` 路径扫描同时过滤正在喷烟/正在粘附的球；`BallStickHelper.stickStrikeInner` 唤魔窃取成功时按 `FLAG_DANDRUFF` 释放攒层并 `startStickSpray` 一次性喷烟；`BasaltSmokeManager` 删除已无调用的 `onStick`、`shouldAnchorStickSmoke`、`syncEmitterPos`，`sprayCountForBurst` 注释修正为最多 120；基础烟幕半径 7~11 保持正常随机。
- **部分 B 球筒系列**：`ModComponents` 新增 `ball_tube_charge`（Codec.INT + VAR_INT）；`ModItems` 注册 `ball_tube / _3 / _5 / _7 / _9 / _11`（均 `stacksTo(1).durability(800).enchantable(1).repairable(IRON_INGOT)`，显式 `UseEffects(true,true,1.0)` 免拉弓减速）；`ModCreativeTabs.BATTLE` 按 1/3/5/7/9/11 展示；`Config` 新增 `ball_tube` 节（chargePerGunpowder=64、maxChargePerBarrel=1024、velocityMultiplier=3.0、cooldownTicks=10、spreadDegrees=15）。
- **BallTubeLogic**（纯逻辑）：火药一次灌满（缺口向上取整）、轻盈重量消耗、15° 中心优先/偶数右偏/多重射击最外侧±不重叠角度表、绕 up 右手旋转 3D 方向（正交化保证任意俯仰精确夹角）、CD 乘算下限 1、联装加权平均耐久。
- **BallTubeItem**：背包火药右键一次灌满 + `BUNDLE_INSERT` 音效（满药拦截）；单行装药 tooltip；右键即射（无上膛）：生存逐颗按重量校验装药，从副手球/球堆与收纳袋选中弹药补齐（不足即停、不白扣弹），写回装药、扣 1 耐久（走 `hurtAndBreak` 吃耐久附魔）、播放 `ModSounds.BALL_TUBE_FIRE`、施加乘算冷却与统计；创造不耗球/药/耐久齐射 `barrels` 颗；出膛位置前推 0.15，多重射击追加最外侧 2 颗 `isMultishotSide=true` 分身球（以第 1 颗真球副本为模板，发成就/不回收/落定碎/正常词条）；初速 = 球物理初速 × 3 × 极速，多发射击分身正确的强弩倍率不重复乘；【诸葛连弩】时 `startUsingItem` + `onUseTick` 冷却结束自动连发，弹药/火药耗尽 stopUsingItem。
- **联动**：`BallAmmo` 新增 5 参 `createProjectile(..., forceMultishotSide)`（4 参委托 `claimSideProjectile()` 零破坏）；`BallAmmoAutoLoader` 新增 `isBallLauncher` 放行球筒自动供弹与切走回收（`CrossbowItem.isCharged` 仅弩判定，LivingGetProjectileEvent 仅弩）；`BallPouchHud` 识别球筒显示弹药 HUD。
- **资源**：`ModSounds.BALL_TUBE_FIRE` + sounds.json 4 条 explode 音量 0.2；单管 shaped 配方 + 5 份 `BallTubeUpgradeRecipe` 自定义升级配方（3×2 摆法、耐久加权均值、装药求和封顶、复制中心附魔/修理成本）+ JEI `ICraftingCategoryExtension` 展示；`enchantable/crossbow`（新建）、`durability`、`vanishing` 全 6 件；12 份物品/模型 JSON；zh_cn/en_us 全部名称、tooltip、字幕；未改动任何 PNG。
- **测试**：新建 `BallTubeTest` 覆盖灌装/重量/角度/3D旋转/CD/耐久/资源标签完整性；`NetherSmokeAndGlowTest` 清理旧断言并加 2.0.0.24 部分 A 防线校验；全量 251 例通过。

## 2.0.0.23 —— 根治 super.tick() 触发 beginStick 后同刻掉进 ballTickPost() 误判落定截胡【粘附】（2026-12-24）

- **P0 根因修复**：`BallPhysicsCore.tick()` 在 `super.tick()` 后立即检查 `BasaltSmokeManager.shouldSkipPostTick(stickActive, isDandruffSpraying, isRemoved)`，任一为真即 return，不再让同刻刚 `beginStick()` 清零速度的球被 `ballTickPost()` 误判落定截胡；尖啸 `shriekExtraSteps` 多步循环同样在循环头与每次 `super.tick()` 后加拦截；`ballTickPost()` 入口再双保险拦截。
- **同类防线补齐**：`enterSettledState` 顶部 `if (this.stickActive) return;`；`tickNoGravityStall` 的 `hovering` 补 `&& !this.stickActive && !this.isDandruffSpraying()`；`collideWithNearbyBalls` 入口跳过 `stickActive`、遍历跳过 `other.isStickActive()`（与既有喷烟保护并列）；`BallExtraTraits.shriek` 路径实体扫描过滤正在喷烟球与同射手 5 刻内齐射球（`sameVolleyGraceBlocksHit`），防尖啸+粘附多重射击出膛即粘兄弟球。
- **BasaltSmokeManager**：新增纯函数 `shouldSkipPostTick`；`startStickSpray` 重排为先用 `SmokeCloud` + 循环 `applyStickBoost` 算出最终增强半径/强度，再播音效、执行云团上限淘汰、以最终大半径 `deflectCloud` 推旧云并发 `BasaltSmokePushPayload`，最后加入列表。
- **测试**：`NetherSmokeAndGlowTest` 新增 `skipPostTickAndP0Defenses`（8 种组合真值表、三处 shouldSkipPostTick 防线、enterSettled/悬空/碰撞/尖啸扫描源码校验、startStickSpray 顺序校验）；全量 243 例通过。

## 2.0.0.22 —— 修复多重射击齐射内讧导致烟幕大小不一 + 彻底拆清【粘附】→【头皮屑】两段式（2026-12-24）

- **齐射保护**：`ProjectileDamageLogic` 新增 `SAME_VOLLEY_GRACE_TICKS=5` 与 `sameVolleyGraceBlocksHit(selfTickCount, otherTickCount, sameOwner)`；同射手刚出膛齐射球前 5 刻互免碰撞/粘附，异射手/超时正常运行；`BallPhysicsCore.canHitEntity` 与 `collideWithNearbyBalls` 均接入该保护，并禁止命中/碰撞正在 `isDandruffSpraying()` 的球（自身喷射时 `collideWithNearbyBalls` 直接返回）。
- **两段式拆分**：`BallStickHelper.stickStrikeInner` 的【头皮屑】分支改为纯攒层 `ball.dandruffTriggered=true; ball.dandruffStickStacks++;`（不再提前 `onStick` 开喷）；`BallPhysicsCore` 新增 `dandruffStickStacks` 字段并在重置/喷射结束清零；`tryAnchorStickSmoke` 优先检查 `BasaltSmokeManager.shouldLaunchStickSmoke`，粘附彻底结束后以攒层数调用 `startStickSpray` 一次性从锚点喷满 5 秒，再置喷射态/锚点/结束刻并按需 pendingBurst；保留外部 `dandruffStickEndTick` 兜底兼容。
- **BasaltSmokeManager**：新增 `shouldLaunchStickSmoke(stickStacks, alreadySpraying, phantomReplay)` 与 `startStickSpray(level, anchorPos, owner, sourceBallId, stacks)`（按 stacks 循环 `applyStickBoost`）；`onStick` 等既有签名保留。
- **onHit 兜底**：`onHit` 顶部喷射早退后立即 `rollTraitsOnce()`（服务端），确保贴脸或第 0 刻碰撞时 `stickTriggered`/`FIRED_TRAITS` 已就绪。
- **测试**：`NetherSmokeAndGlowTest` 新增 `sameVolleyGraceAndStickStacks`（齐射 5 刻边界、异射手、shouldLaunchStickSmoke 各分支、源码接线）并更新旧 onStick 断言；全量 242 例通过。

## 2.0.0.21 —— 统一【粘附】+【头皮屑】触发顺序（方案 A）（2026-12-23）

- **方案 A 顺序**：首次碰撞先进入【粘附】（0.5 秒等待 → 逐刻判定并叠加烟幕），记录云团权威 `sprayEndTick` 到 `dandruffStickEndTick`；粘附结束（次数用完/目标消失/耐久耗尽）时若本趟叠过烟且未到期，球就地锚定（零速度、无重力、不可拾取、同步云团原点）把剩余烟幕喷完；喷完若需破碎（耐久耗尽/多重射击子球/`shatterOnSettle`）再真正 `burst()`，否则粘附沉默球轻弹恢复重力落地；0.5 秒等待内目标消失则 `stickSilenced=true`，此后 `enterSettledState`/`burst` 的普通【头皮屑】4 参判定恒 false 不再复活触发。
- **BasaltSmokeManager**：`shouldStartDandruffSpray` 保留 3 参并委托新增 4 参（含 `stickSilenced`）；新增 `shouldAnchorStickSmoke`、`shouldDetachAfterSpray`、`syncEmitterPos`；`onStick` 改为返回 `SmokeCloud`。
- **BallStickHelper**：从 `detachFromStick` 抽出 `finishStickForSmokeAnchor` 与 `applyStickDetachImpulse`；`detachFromStick` 顶部优先 `tryAnchorStickSmoke`；`stickTick` 扣耐久后增加 `ball.isDandruffSpraying()` 早退；`stickStrikeInner` 头皮屑分支记录 `max(dandruffStickEndTick, cloud.sprayEndTick)`；保留荧光/透镜/养育/尖啸/熔融等其余粘附词条。
- **BallPhysicsCore**：新增 `dandruffStickEndTick` 字段与复位；新增 `tryAnchorStickSmoke(level, forceBurst)`（含 `pendingBurst = forceBurst || multishotSide || shatterOnSettle`、同步发射原点）；喷射到期分支按 `shouldDetachAfterSpray` 轻弹或进入静止；`enterSettledState` 与 `burst` 改用 4 参并加粘附锚定拦截。
- **测试**：`NetherSmokeAndGlowTest` 新增 `stickSmokeOrderingAndSilenceGate`（4 参沉默拦截、3 参委托、锚定/脱离纯逻辑、源码接线校验）；全量 241 例通过。

## 2.0.0.20 —— 根治【头皮屑】粒子上限失效、原版 12288 拒收幽灵泄漏与多球并发哑火（2026-12-23）

- **三层根因**：MC 26.3 `ParticleGroup` 在 SINGLE_QUADS 队列 12288 起按平方概率静默拒收新粒子且不调用 `remove()`；被拒收/被 `clearParticles()` 清掉的粒子永久滞留 `ACTIVE_PARTICLES` 形成幽灵泄漏并反顶活粒子；2.0.0.19 放行多重射击后 3~9 球并发叠加原版粒子更易冲破 12288。
- **服务端层（BasaltSmokeManager）**：新增 `MAX_BURST_PARTICLES_PER_TICK=240`、`MIN_BURST_PARTICLES_PER_CLOUD=12`；`sprayCountForBurst` 精简为 `clamp(round(radius*5.0*intensityScale),32,120)`（半径 9/强度 1 每 2 刻 45 颗，50 波 2250 颗）；新增纯函数 `scaleBurstCounts(demands,tickBudget,minPerCloud)`；`onServerTick` 先收集本刻满足 `now <= sprayEndTick && (now-sprayStartTick)%2==0` 的云团与需求，统一预算公平分配后发送 S2C 包，保证多球并发每团有烟且单刻总量受控；新增 `isStaleClientParticle` 心跳判定。
- **客户端层（BasaltAshParticle）**：`MAX_ACTIVE_PARTICLES=6000`（距原版 12288 保留 6288+ 余量）、`MAX_SPAWN_PER_CLIENT_TICK=360`；新增 `spawnClientTick/lastTickClientTick/tickedOnce` 心跳字段与 `pruneStaleParticles`（2 刻未 tick 判拒收幽灵、3 刻停滞判残留，暂停 nowTick 不增不误杀，回收时置 `removed=true` 并移出集合）；`spawnBurst` 先清理幽灵、按客户端刻限流 360，逐粒子 FIFO 淘汰最老粒子；保持 0.28~0.44 尺寸、4 帧贴图、随机旋转、lifetime 2400、虚空清理、末 20 刻淡出与推开逻辑不变。
- **测试**：`NetherSmokeAndGlowTest` 新增 `burstBudgetScaleAndStaleHeartbeat`（scaleBurstCounts 空/负/单球/3球零削减/9球比例/32球保底与总量、isStaleClientParticle 各分支含暂停、常量源码校验）并同步旧数值断言；全量 240 例通过。

## 2.0.0.19 —— 修复多重射击子球无法触发【头皮屑】与【唤魔】（2026-12-23）

- **【头皮屑】放行多重射击子球**：`BallPhysicsCore.burst()` 破碎前拦截条件移除 `&& !this.multishotSide`（保留 `&& !this.isPhantomReplay()`），多重射击射出的玄武岩/含头皮屑组合子球同样先锚定原地喷满 5 秒烟幕再碎裂；喷射期不可拾取、破碎时 `!this.multishotSide` 仍阻止掉材料与变形，零刷球漏洞。
- **【唤魔】放行多重射击子球**：`BallPhysicsCore` 命中窃取附魔条件与 `BallStickHelper` 粘附判定均移除 `multishotSide` 限制（保留 phantom 拦截）；新增纯逻辑 `BallEvocation.canAttemptEvocation(hasEvocation, multishotSide, phantomReplay)` 并接入两处调用，多项测试可验证。
- **其余下界新球**：狱火、下界合金【远古】、荧石【照明】+【荧光】本就不拦截 multishotSide，核查确认保持现状。
- **测试**：`NetherSmokeAndGlowTest` 新增 `multishotAllowsDandruffAndEvocation`（多发射击放行/虚影回放拦截的纯逻辑与源码条件校验）；全量 239 例通过。

## 2.0.0.18 —— 【头皮屑】精简单球喷烟量 + FIFO 淘汰防新球哑火（2026-12-23）

- **精简单波喷射量**：`BasaltSmokeManager` 新增纯函数 `sprayCountForBurst(radius, intensityScale) = clamp(round(max(0,radius)*7.5*max(0,intensityScale)), 48, 180)`；`onServerTick` 改为每 2 刻发 1 波（`(now - cloud.sprayStartTick) % 2 == 0`），普通半径 7~11 每波 52~82 颗，粘附增幅后视觉更猛且单波封顶 180，避免单球瞬间占满粒子池导致新球哑火。
- **FIFO 淘汰**：`BasaltAshParticle.ACTIVE_PARTICLES` 由 IdentityHashMap 集合改为 `LinkedHashSet`（严格插入顺序、add/remove/队头淘汰 O(1)）；`MAX_ACTIVE_PARTICLES` 设为 10000；`spawnBurst` 达上限时 `while (size >= MAX) ACTIVE_PARTICLES.iterator().next().remove()` 淘汰最老粒子，保证新球 100% 流畅喷烟；尺寸微调为 `0.28F + random*0.16F`（0.28~0.44 格）。
- **测试**：`NetherSmokeAndGlowTest` 新增 `sprayCountPerWaveSimplifiedAndFifo`（半径9/强度1→68 在 60~75 且 50 波远低于 10000、增幅更高且封顶 180、下限 48、LinkedHashSet/FIFO/0.28 尺寸/每 2 刻发包源码校验）并更新旧断言；全量 238 例通过。

## 2.0.0.17 —— 【头皮屑】修复粒子半空消失（落地再消 + 防原版队列驱逐）（2026-12-23）

- **粒子寿命与淡出**：`BasaltAshParticle` 寿命由 300 刻提升至 2400 刻（2 分钟安全兜底），任何高度（含粘附 32 格大烟幕）都能完整落到地面；阶段二增加虚空防泄漏 `if (y < level.getMinY() - 8) remove()`；移除半空 `progress > 0.85F` 淡出，改为仅寿命最后 20 刻（`age > lifetime - 20`）线性淡出。
- **防粒子池驱逐**：`MAX_ACTIVE_PARTICLES` 提升为 12000；`spawnBurst` 达上限改为硬拦截 `break`，不再概率降采样，避免冲破 MC 原版 16384 粒子池把半空老粒子挤掉。
- **服务端烟幕尾时长**：`BasaltSmokeManager` 新增纯函数 `tailTicksForRadius(radius) = min(2400, max(400, ceil(radius*2/FALL_PER_TICK)+60))`；`SmokeCloud` 构造、`applyStickBoost`、`deflectCloud`（半径增大时）统一使用 `sprayEndTick + tailTicksForRadius(radius)` 更新 `expireTick`，遮挡轮廓陪伴最上方粒子降落到底。
- **测试**：`NetherSmokeAndGlowTest` 新增 `tailTicksForRadiusMatchesRadius`（11 半径≥660、32 半径在 1920~2400、0/-5→400、超大→2400，粒子寿命/上限/虚空/末 20 刻淡出/硬拦截源码校验）并更新旧断言；全量 237 例通过。

## 2.0.0.16 —— 修复【粘附】对【头皮屑】增幅未生效 + 粒子尺寸回调（2026-12-23）

- **粘附增幅修复**：`BasaltSmokeManager.MAX_CLOUD_RADIUS` 放宽至 `32.0D`，新增 `STICK_RADIUS_STEP=2.5D`、`STICK_INTENSITY_STEP=0.30D`、`MAX_INTENSITY_SCALE=2.5D`；`SmokeCloud` 新增 `intensityScale=1.0D`，`emitterPos` 去掉 final（仅 `onStick` 跟随粘附球位置更新，`deflectCloud` 新烟推旧烟仍严禁修改）；新增 `applyStickBoost(cloud, ballPos, now, sprayTicks)`，同步扩半径/强度并更新 emitterPos/cloudCenter/sprayEndTick/topY/expireTick/lastTick；`onStick` 已有同源活跃云团直接增幅，首次粘附 `startSpray` 后紧接再 `applyStickBoost` 一次；喷射计数改为 `clamp(round(radius*26*intensityScale), 180, 520)`，使增幅可见。
- **粒子尺寸回调**：`BasaltAshParticle` 尺寸从 `0.48~0.84` 回调为 `0.26F + random*0.16F`（0.26~0.42 格），保留 4 帧不规则贴图、随机初始旋转、Y 极轴等面积均匀采样与 1.5 秒/格缓降。
- **测试**：`NetherSmokeAndGlowTest` 新增 `stickBoostAccumulatesToCap`（首次粘附 +2.5 半径/+0.30 强度并同步发射原点、连续 50 次累加至 32/2.5 封顶、`deflectCloud` 不改 emitterPos/sprayEndTick/topY）；全量 236 例通过。

## 2.0.0.15 —— 【头皮屑】4 帧不规则火山灰烟雾贴图 + 消除水平过密带（2026-12-23）

- **4 帧贴图切换**：`particles/basalt_ash.json` 改为 `rotation_craft:basalt_ash_0..3`（设计侧新绘 4 张 16×16 不规则烟絮，旧 basalt_ash.png 已删）；生成粒子随机 `sprites.get(random.nextInt(4), 3)`；构造时赋予随机初始旋转 `roll = oRoll = random*2π`，消除视觉重复规律。
- **消除水平过密带**：阶段一撞到地面或实心方块立即终止喷射（`spraying=false` 且速度全部归零），随后进入阶段二缓降/落地消失，不再贴地水平滑行堆积；`spawnBurst` 改以 Y 为极轴的标准等面积三维球面采样（`dy ∈ [-1,1]`、`horiz=sqrt(1-dy²)`、`dx=horiz cosθ`、`dz=horiz sinθ`），`targetDist=radius*random^0.42`，上/下/侧面/内部均匀饱满。
- **密度微调**：`BasaltSmokeManager` 每刻计数改为 `Mth.clamp(round(radius*26), 180, 300)`。
- **测试**：`NetherSmokeAndGlowTest` 新增 `fourFrameTextureAndUniformSphere`（4 帧全部存在且无 generic_0/big_smoke、Y 极轴采样 20 万样本上下半球/赤道带/高纬带比例均衡、源码旋转/采样/撞地终止/密度断言）并更新旧断言；全量 235 例通过。

## 2.0.0.14 —— 【头皮屑】粒子边长×3 + 恢复完整球体喷射 + 消除推开球壳感（2026-12-23）

- **粒子边长×3**：`BasaltAshParticle` 尺寸改为 `0.48F + random*0.36F`（0.48~0.84 格），仍用纯 `minecraft:generic_0` 与原版银灰白雪配色。
- **恢复完整 3D 球体喷射**：`spawnBurst` 移除贴地 `dy<0` 折返逻辑/`nearGround` 检测；阶段一向下粒子碰到地面或竖直受阻时仅 `yd=0` 保留水平速度贴地扩散（水平受阻分量归零），不再提前切阶段二，直至速度衰减完毕或喷满 18 刻后转入 1.5 秒/格缓降。
- **消除推开球壳感**：`BasaltSmokeManager.onServerTick` 删除前 20 刻每 5 刻重复发送 `BasaltSmokePushPayload`，仅保留 `startSpray` 新建烟幕时 1 次推开包；新增纯函数 `softPushShift(dist, affectRadius, baseRand01)`（近处 1.5~3.7 格、远处 0.3~1.0 格、半径外 0，falloff 下限 0.15）；`BasaltAshParticle.pushParticles` 对 `age>=6` 旧粒子按 `shift` 用 `sprayInitialSpeed(shift, DRAG)` 赋初速并切入阶段一，方向在径向归一化基础上叠加 3D ±0.28 随机湍流后重新归一化，不瞬移/不重置寿命。
- **测试**：`NetherSmokeAndGlowTest` 新增 `softPushShiftNoShell`（近多远少、半径外 0、随机钳制、非递增、内圈最小推力>外圈最大推力、源码无 nearGround/sinceStart 校验）并更新旧断言；全量 234 例通过。

## 2.0.0.13 —— 【头皮屑】纯放大火山灰粒子填满区域 + 下降速度改 1.5 秒/格（2026-12-23）

- **粒子贴图回归纯单帧**：`particles/basalt_ash.json` 仅保留 `"minecraft:generic_0"`（移除 big_smoke_0/3/6/9）。
- **纯放大火山灰粒子**：`BasaltAshParticle` 100% 使用 `sprites.first()`；尺寸 `0.16F + random*0.12F`（0.16~0.28 格）；颜色恢复原版玄武岩三角洲银灰雪系（80% `0xB8B0C0~0xDCD7E2`、20% `0x8A8490~0xA29BA8`）；`baseAlpha=0.88~1.0`；保留贴地折返、球心高速喷射、O(1) 活粒子集合、9500 软上限与新球风源放射推开旧粒子逻辑。
- **下降速度双端 1.5 秒/格**：`BasaltSmokeManager.FALL_PER_TICK` 改为 `public static final double = 1.0D / 30.0D`；`BasaltAshParticle` 阶段二 `yd = -1.0D/30.0D`，撞地检测阈值改为 `Math.abs(y-y0) < 1.0D/60.0D`。
- **喷射量**：`BasaltSmokeManager` 每刻喷射计数改为 `Mth.clamp(round(radius*22), 160, 260)`。
- **测试**：`NetherSmokeAndGlowTest` 新增 `smokePureAshAndFallSpeed`（json 仅 generic_0 且不含 big_smoke、FALL_PER_TICK 精确 1/30、粒子源码尺寸/颜色/速度校验）并更新旧 big_smoke 断言；全量 233 例通过。

## 2.0.0.12 —— 【头皮屑】浓烟幕视觉升级 + 彻底解耦喷射原点与空气粒子推开（2026-12-23）

- **烟幕状态解耦**：`SmokeCloud` 拆分固定 `emitterPos`（喷射原点，绝不被新球移动/重置/打断）、`cloudCenter`（遮挡判定中心）、`sprayStartTick`；`startSpray` 对新旧重叠旧烟仅调用 `deflectCloud` 轻推 `cloudCenter` 并小幅扩大 `radius`（上限 24），绝不改 `emitterPos`/`sprayEndTick`/`topY`；`DeflectCloud` 为纯逻辑供单测。
- **风源与脉冲**：推开包改为 `BasaltSmokePushPayload(freshPos, 0,0,0, fresh.radius+4)` 以新球喷射点为风源；新球喷射前 20 刻内每 5 刻额外发轻推脉冲；喷射包一律从 `emitterPos` 发射，密度提升为 `clamp(round(radius*18),130,220)`。
- **浓烟幕双层粒子**：`basalt_ash.json` 改为 5 帧组合（`generic_0` + `big_smoke_0/3/6/9`）；`BasaltAshParticle` 65% 浓密柔雾团（`big_smoke_*`，0.48~0.82 格，`0x9C95A6~0xC6BECF`，baseAlpha 0.56~0.78）、35% 细腻火山灰雪花（`generic_0`，0.08~0.14 格，`0xD0C8D8~0xECE6F2`，baseAlpha 0.90~1.0）；阶段二严格 `yd=-1/60` 摇曳缓降、落地即消、寿命 300、末 15% 基于 baseAlpha 淡出；`spawnBurst` 贴地检测（下方 0.6 格非空气时把向下 dy 折返压平重归一化）。
- **性能与推开**：`ACTIVE_PARTICLES` 改 `Collections.newSetFromMap(new IdentityHashMap<>())`；活粒子软上限 `9500`（超限按比例跳过）；`pushParticles` 以新球风源为原点、跳过 `age<6` 粒子、对半径内旧粒子沿径向施加约 3~5.5 格漂移的脉冲并短暂回阶段一（不瞬移/不重置寿命）。
- **测试**：`NetherSmokeAndGlowTest` 新增 `smokeDeflectPreservesEmitter`（emitterPos/sprayEndTick/topY 不变、仅 cloudCenter/radius 变化、贴图 generic_0+big_smoke、粒子性能护栏源码校验）；全量 232 例通过。

## 2.0.0.11 —— 【头皮屑】火山灰烟幕粒子与喷射动力学全面重做（2026-12-23）

- **贴图改原版火山灰**：`particles/basalt_ash.json` 改为 `"minecraft:generic_0"`（与原版 white_ash/ash 一致），不再使用旧 mod 贴图（本次未改任何 png）。
- **轻量 S2C 网络包**：新增 `network/BasaltSmokeSprayPayload`（x,y,z,radius,count）与 `network/BasaltSmokePushPayload`（旧中心→推动向量+affectRadius），在 `ModNetwork` 注册 `playToClient`；客户端处理经 `client/BasaltSmokeClientBridge`（`@OnlyIn(Dist.CLIENT)`）隔离，专用服务端零客户端类加载。
- **粒子外观与动力学重做**：`BasaltAshParticle` 尺寸 `0.055~0.10`；颜色 80% 柔和银灰白雪 `0xB8B0C0~0xDCD7E2`、20% 柔和浅灰 `0x8A8490~0xA29BA8`；生成于球心 0.2 格微球内、等面积球面方向、`targetDist=radius*cbrt(rand)`；阶段一初速 `sprayInitialSpeed(targetDist,0.84)`、每刻阻尼 0.84、`hasPhysics=true`、速度²<0.015² 或满 18 刻或碰撞切阶段二；阶段二严格 `yd=-1/60`（3 秒/格）+ `xd/zd` 摇曳 0.008、落地/受阻移除、寿命 300 刻末 15% 淡出；维护 `ACTIVE_PARTICLES`，`remove()`/切换维度清理；`pushParticles` 对旧烟幕范围内活粒子施加向外脉冲并短暂切回喷射态；提供 `spawnBurst` 静态入口并缓存 SpriteSet。
- **服务端烟幕升级**：`BasaltSmokeManager.sprayInitialSpeed` 纯逻辑；喷射期间每刻用 `PacketDistributor.sendToPlayersNear(...,64,...)` 发送喷射包（`count=clamp(round(radius*8),50,110)`）替代旧 `sendParticles`；喷射开始及每 10 刻播放 `FIRE_EXTINGUISH`（音量 0.12F、音调 1.6F）；新烟推开旧烟时发送 `BasaltSmokePushPayload`。
- **测试**：`NetherSmokeAndGlowTest` 新增 `smokeSpraySpeedAndTexture`（drag=0.84 等比级数总行程=targetDist 误差<1e-4、`minecraft:generic_0`、payload 注册与客户端桥接校验）；全量 231 例通过。

## 2.0.0.10 —— 修复 hasTrait 漏映射【头皮屑】【荧光】+ 同步喷射状态 + 荧石球明黄色拖尾（2026-12-23）

- **根因修复**：`BallPhysicsCore.hasTrait(...)` 补全 `TRAIT_DANDRUFF → FLAG_DANDRUFF`、`TRAIT_FLUORESCENCE → FLAG_FLUORESCENCE`，并将映射逻辑抽到纯逻辑类 `BallTraitMapping`（`BallPhysicsCore.hasTrait` 改为 `public static` 委托），`ownedTraits()`/`traitFired` 不再永远扫不到这两条，【头皮屑】破碎/静止前拦截与【荧光】正常激活。
- **喷射状态同步**：`BallPhysicsCore` 新增同步数据 `DANDRUFF_SPRAYING`（`defineSynchedData` 默认 false），提供 `isDandruffSpraying()/setDandruffSpraying(boolean)`，所有启动/结束喷射处改为同步写入；客户端喷射期间使用同步状态冻结、不走客户端 `onHit`/拾取判断。
- **荧石球拖尾**：`redstoneTrailTick()` 增加静止即停发（`if (this.isSettled()) return;`）；新增 `illuminateTrailColor(boolean hasFluorescence, int tint)` 纯逻辑（Core 保留 public static 委托至 `BallIlluminate`）：带【荧光】的球/组合球为明黄色系 `0xFFEE22/0xFFF244/0xFFE010`，其余红石保持红色系 `0xFF2020/0xFF4020/0xE01010`。
- **防漏测试**：`NetherSmokeAndGlowTest` 新增 `hasTraitMapping`（【头皮屑】【荧光】与既有 LOOSE/EVOCATION/ILLUMINATE/MONEY 映射回归 + Core public static 委托校验）与 `illuminateTrailColors`（明黄/红两套颜色与越界 tint），并修正 2.0.0.9 状态机测试的同步字段名；全量 230 例通过。

## 2.0.0.9 —— 【头皮屑】喷射烟幕统一设在静止与破碎前（状态机改造）（2026-12-23）

- **状态字段**：`BallPhysicsCore` 新增 `dandruffPendingBurst`（false=喷完静止 / true=喷完真正破碎）与 `dandruffAnchorPos`（喷射锚定位置），`resetThrowTraitFlags` 同步重置。
- **破碎前拦截**：`burst()` 顶部（尖刺/音效/掉落/discard 之前）：喷射中且未到结束刻直接 return；首次触发 `FLAG_DANDRUFF && TRAIT_DANDRUFF && !isPhantomReplay && !multishotSide` 时置 `dandruffTriggered/dandruffSpraying/dandruffPendingBurst=true`、记录锚点与 `sprayEndTick`、清零速度/滚动、`setNoGravity(true)`、启动烟幕并 return 暂缓破碎。
- **静止前拦截**：`enterSettledState` 对称启动喷射（`dandruffPendingBurst=false`、记录锚点、`setNoGravity(true)`），暂缓 `setSettled(true)`。
- **喷射期间锚定物理**：`tick()` 顶部（`super.tick()` 前）以 `BasaltSmokeManager.sprayAction` 纯状态机驱动：喷射中持续 `setPos(anchor)`、速度归零、`tickCount++`、维持荧光光源并直接 return（不执行常规物理/碰撞）；到期后清空喷射/锚点、恢复重力，`pendingBurst` 为真则立即 `burst()`，否则 `enterSettledState(null)` 正式静止。
- **防重复碰撞与拾取**：`onHit` 顶部、`interact` 右键捡起与 `playerTouch` 在 `dandruffSpraying` 期间直接返回，喷射破碎前 5 秒无法被碰撞触发或白嫖拾取。
- **纯逻辑与测试**：`BasaltSmokeManager` 新增 `SprayAction`（NONE/HOLD/SETTLE/BURST）、`sprayAction(...)` 与 `shouldStartDandruffSpray(...)`；`NetherSmokeAndGlowTest` 新增 `dandruffStateMachine` 验证静止前/破碎前拦截、喷满 5 秒转移与单趟仅触发一次；全量 228 例通过。

## 2.0.0.8 —— 补齐玄武岩球与荧石球的球标签 + 防漏单测护栏（2026-12-23）

- **标签补齐**：`data/rotation_craft/tags/item/balls.json` 与 `balls/solid.json` 末尾追加 `rotation_craft:basalt_ball`、`rotation_craft:glowstone_ball`（2.0.0.7 实际漏写），被 `cuttable.json` 引用后切石机与 JEI 自动识别。
- **测试护栏**：`NetherSmokeAndGlowTest` 新增 `ballTagsCoverNewBalls`，直接读取两份标签并断言 `hellfire_ball`、`magic_quartz_ball`、`netherite_ball`、`basalt_ball`、`glowstone_ball` 全部同时存在。
- **结果**：全量 227 例通过，构建部署 2.0.0.8。

## 2.0.0.7 —— 魔法石英附魔去重 + 数值调整 + 照明静止失效 + 玄武岩球【头皮屑】& 荧石球【荧光】（2026-12-23）

- **附魔书 Tooltip 去重**：`BallEvocation.appendBookTooltip` 删除手动遍历 `STORED_ENCHANTMENTS` 的循环，仅保留 `evocation.book_hint` 提示行（原版 `ItemStack.addDetailsToTooltip` 已自动渲染储存附魔）；组合球继承 `BallItem` 同享去重。
- **数值与狱火球**：圆石5 / 铁6 / 钻石8 / 下界合金11 / 铜6 / 滴水石4 / 回响25；狱火球移除 `FLAG_LOOSE`（去【松散】）。
- **照明静止失效与染色到期**：`BallPhysicsCore` 主 tick 的【照明】条件增加 `&& !this.isSettled()`；新增 `ModAttachments.ILLUMINATE_EXPIRE_TICK`（long，服务端内部），`BallIlluminate.tick` 每刻在区域内记录 `gameTime + illuminateGlowTicks()`；`onEntityTickPost` 通过纯函数 `shouldClearIlluminateColor` 在未发光或到期（即使 `GLOWING` 仍存在）时把 `ILLUMINATE_COLOR` 归零；效果移除/到期也清到期刻。
- **新球与特性**：`ModItems` 新增 `BASALT_BALL` / `GLOWSTONE_BALL`；`BallBehavior` 新增 `FLAG_DANDRUFF = 1<<16`、`FLAG_FLUORESCENCE = 1<<17` 及 `hasDandruff()/hasFluorescence()`，玄武岩球（伤害4/重量6/弹性3/蓄力5/稀有14/无坚固【头皮屑】/BASALT 音）、荧石球（伤害1/坚固20/重量5/弹性3/蓄力3/稀有10/【照明】【荧光】/GLASS 音）；`BallChanceTrait` 新增 `DANDRUFF`/`FLUORESCENCE`（1<<24/25）并纳入 `PER_THROW`；`BallPhysicsCore` 新增 `TRAIT_DANDRUFF`/`TRAIT_FLUORESCENCE` 映射；切球索引追加 24 玄武岩 / 25 荧石，`BallFragments` 与 `Ball3DModels.KEYS` 同步；`BallTooltip` 头皮屑三参（带 desc.dandruff）、荧光两参（无 Shift 描述）。
- **全链路资源**：新增两颗球的配方（十字 `45682`：玄武岩/荧石粉各 4 边+1 中心）、`balls` 与 `balls/solid` 标签、物品/模型/3D(q1-q4)/弩/流星锤/半球/四分片/组合分片 `24..25` 全部 JSON；`ball_half/ball_quarter/combo_ball`（8 处分发）追加 24/25，`flail.json` 与 `crossbow.json` 追加 basalt/glowstone；中英语言新增 4 个名称键 + 头皮屑/荧光词条键（无 desc.fluorescence）。所有贴图沿用设计侧已落盘 png，未改动任何 png。
- **【头皮屑】火山灰烟幕**：新增 `ModParticles.BASALT_ASH` + `particles/basalt_ash.json` + 客户端 `BasaltAshParticle`（3 秒/格匀速下降 `-1/60`、无重力、水平快速阻尼、实体碰撞立即移除、寿命300、末20%淡出）；`RotationCraftClientModBus` 注册 provider；新增 `BasaltSmokeManager`：烟幕半径 7~11 随机、喷射 100 刻、顶部遮挡面喷射后按 1/60 下降、重叠推开/扩半径（上限 24、单维上限 32 团）、每刻 24~40 颗粒子、纯几何 `isBlockedByCloud`；监听 `LivingChangeTargetEvent` 阻断被烟幕挡住的仇恨变更，每 5 刻扫描烟幕内/视线被挡的 `Mob` 清除 `getTarget`/`ATTACK_TARGET`/`NeutralMob` 愤怒；`BallPhysicsCore` 在 `enterSettledState` 首次触发原地喷射并悬停至喷射结束才静止，`burst()` 未触发时原地起独立烟幕；`BallStickHelper` 每次粘附叠加喷射/半径/延时。
- **【荧光】动态光源 + 持续普通发光**：新增 `BallLightManager`：仅替换空气或静态水源为 15 级 `Blocks.LIGHT`（绝不覆盖实体方块），球移动/破碎/拾取/移除/维度卸载立即还原旧状态，每 10 刻兜底清理；`BallPhysicsCore.tick()` 在 `!isTough()` 早退前调用，每 5 刻对半径 `fluorescenceGlowRadius=5` 内活体（排除 owner）施加 `GLOWING`（`fluorescenceGlowTicks=100`），不触碰 `ILLUMINATE_COLOR`；`BallStickHelper` 粘附时同样刷新光源与发光。
- **配置**：`Config` 新增 `basaltSmokeMinRadius=7.0`、`basaltSmokeMaxRadius=11.0`、`basaltSmokeSprayTicks=100`、`fluorescenceGlowRadius=5.0`、`fluorescenceGlowTicks=100`。
- **测试**：新增 `NetherSmokeAndGlowTest`（烟幕几何遮挡/7 球伤害与新球属性/特性与 Tooltip/照明到期/接入与配置校验）并适配旧索引测试，全量 226 例通过。

## 2.0.0.6 —— 【融化】上限单独放行 + 方块火焰粒子修复 + 重写【远古】斩杀消散粒子（2026-12-23）

- **【融化】上限放行**：`BallHeatHelper.ballMaxHeat/clampBallHeat` 新增 4 参 meltThreshold 重载（旧 3 参委托 meltThreshold=0）：带【狱火X】仍优先锁死 X；其他球基础上限 `heatLivingMax`，带【融化】阈值（如冰球【融化500】）单独放行至 `max(实体上限, meltThreshold)`；`BallPhysicsCore.maxHeat()` 传入 `p.meltThreshold()`。
- **方块火焰粒子修复**：粒子调度与传导步长 dt 解耦（每 5 刻独立执行）；预算改为 48 包；轮转起点 `(gameTime/5) % total`；火焰优先两趟环形扫描（先 `heat >= heatScalding` 火焰，再用 `5.0F <= heat < heatScalding` 烟雾补位），仅真正发送时计预算、跳过地下/低温不占额度；上方遮挡判定改为 `!isSolidRender()`（草/花/雪片/铁轨下方可正常冒火）。
- **【远古】斩杀消散粒子重写**：新增双端安全 `ModParticles` 注册 `ANCIENT_PIXEL`（`SimpleParticleType(false)`）并在 `RotationCraft` 构造注册；新增 `assets/rotation_craft/particles/ancient_pixel.json` 与客户端 `AncientPixelParticle`（SingleQuadParticle，1 像素 0.032 / 2 像素 0.058 锐利方块、真实取色、hasPhysics=false、gravity=0、向上加速 0.014 上限 0.42、水平阻尼 0.96、寿命 14~26、前 60% 不透明后 40% 淡出缩小、低亮下限）；`RotationCraftClientModBus` 通过 `RegisterParticleProvidersEvent.registerSpriteSet` 注册 provider。
- **`AncientExecutionClientFx` 重写**：移除 DustParticleOptions；全图遍历贴图（alpha<=128 过滤，ARGB.red/green/blue 取色）缓存 `PALETTE_CACHE`，读不到资源时回退 `DynamicTexture.getPixels()`；资源包重载在 `RotationCraftClient` 清空色板缓存；每刻按碰撞箱体积生成 10~28（普通人型约 14）个彩色像素粒子；维护上一刻处决实体快照，死亡/移除时额外爆发 60~90 个冲天消散粒子。
- **测试**：`HeatConductionTest` 新增融化上限用例（冰球 500 可累积到 500、普通球 200、狱火+冰球锁 50、负值归零、兼容重载），全量 221 例通过。

## 2.0.0.5 —— 球热量上限锁定（狱火球锁 X / 其他球与实体同上限）（2026-12-23）

- **纯逻辑上限**：`BallHeatHelper.ballMaxHeat(hasHellfire, hellfireValue, entityMaxHeat)` 与 `clampBallHeat(...)` —— 带【狱火X】的球上限锁死 X（完整狱火球【狱火50】=50.0F），其他球上限 = `Config.heatLivingMax()`（默认 200.0F），负值钳制回 0。
- **全部写入口封顶**：`BallPhysicsCore` 新增 `maxHeat()`；`setHeatValue` 用 `min(heat, maxHeat())` 并保持 ≥0；`addHeat`/`addConductedHeat` 用 `Math.min(maxHeat(), heat + amount)`；`resetThrowTraitFlags`、`setItem`、`readAdditionalSaveData`（含旧存档 `rc_heat`）在保底 `hellfireInitialHeat` 后同样经 `maxHeat()` 封顶，狱火球精准锁死在 X，普通球无法突破 200。
- **测试**：`HeatConductionTest` 新增上限锁定用例（狱火50、组合【狱火25】、普通200、负值归零、叠加不超限），全量 220 例通过。

## 2.0.0.4 —— 热量传导系统性能优化 + 狱火球长期恒温热源（2026-12-23）

- **方块热循环零实体查询**：`BallHeatHandler.onServerTick` 改为纯方块 6 邻居传导快路径（预创建 `MutableBlockPos`、`Long2FloatOpenHashMap` blockDeltas、6 元素原始数组、`level.isRaining()` 不下雨短路、5 参 `heatMediumOf` 重载、`clearCache` 同步清 `CONDUCT_MEDIUM_CACHE`）；删除 `scaldPlayersStandingOnHotBlocks` 全热方块实体查询，烫脚与方块→实体导热反转到 `onEntityTick`/`conductBallHeat` 的实体侧，按 `isNearHotChunk` O(1) 索引决定是否进入。
- **热区块索引与防雪崩**：`ProspectingHeatData` 维护 `Long2IntOpenHashMap chunkCounts`（新增/移除/反序列化重建，`isNearHotChunk` 查 3×3 区块），`MAX_ENTRIES` 降至 2048；`setHeatAndClean`/`addConductedHeat`/`applyConductedDeltaRaw` 满表拒绝新建，仅 `addHeat` 允许直接遍历 `entries` 淘汰最旧（移除全表 HashMap 拷贝）；`BallHeatConduction` 新增 `MIN_LIVE_HEAT=0.5`、`MIN_SPREAD_SOURCE_HEAT=2.0`、`MIN_SPREAD_DIFF=1.0`、低热归零、向 0 热冷邻居扩散门槛、封闭同温石头兜底冷却、`blockStepTicks`（≤256→2、≤1024→4、否则 10）与 `computeBlockSixFaceStep` 零分配快路径。
- **弹性步长**：方块按活跃数自适应 dt（仅 `gameTime % dt == 0` 步进、速率按 dt 放大）；实体与球固定 dt=4（`tickCount % 4 == 0`），每秒散热速率与 dt=1 一致；实体邻居紧贴查询合并为单次 `getEntities(self, bb.inflate(SHELL), ...)` 并按中心相对位置归面。
- **粒子预算**：方块粒子仅 `heat >= 5.0`、仅上方一格为空气时发射、每 5 刻、`MAX_BLOCK_PARTICLES_PER_BURST=32` 按步长抽样硬上限。
- **狱火球恒温热源**：`BallPhysicsCore.setItem`/`resetThrowTraitFlags` 按 `hellfireInitialHeat` 保底为 `hellfireThreshold`（完整狱火球 50.0F、组合球【狱火X】为 X），`addAdditionalSaveData`/`readAdditionalSaveData` 持久化 `rc_heat`（读取后同样保底）；`BallHeatConduction` 新增 5 参 `computeSixFaceStep(..., preserveSelfHeat, faces)`（环境散失全 0、自身热量不因导热减少但照常向更冷目标输热）；`conductBallHeat` 对 `hasHellfire()` 启用 preserveSelfHeat，仅非恒温球写回扣减自身热量；外部 `setHeatValue`/`tryClearHeat` 仍可用。
- **测试**：`HeatConductionTest` 新增 6 例（dt=1/2/4/10 每秒同速率与守恒收敛、MIN 常量与防雪崩门槛、地下封闭冷却、blockStepTicks 分档、preserveSelfHeat 恒温 50 与目标单调收敛不反超、初始热量 50/X），全量 219 例通过。

## 2.0.0.3 —— 狱火球合并 + 热量传导系统重写（2026-12-23）

- **狱火球合并**：移除 `netherrack_ball` / `magma_ball`，新增 `hellfire_ball`（伤害5/坚固20/重量6/弹性2/蓄力3/稀有16/【松散】/【狱火50】/SoundType.STONE）；配方改为 `["MNM","NMN","MNM"]`（岩浆块 M + 下界岩 N，产出 1）；切球索引前移至 24 颗（21 狱火 / 22 魔法石英 / 23 下界合金），`BallFragments.sources/SHORT_NAME/SHORT_ID`、`Ball3DModels.KEYS` 同步，删除 24 号切片/组合分片与全部 netherrack/magma JSON，重建 hellfire 整套物品/模型/3D/弩/流星锤/分片/组合分发与语言；移除 `FLAG_HIGH_HEAT`、`hasHighHeat`、`BallChanceTrait.HIGH_HEAT`、`TRAIT_HIGH_HEAT` 及全部高热分支与旧配置 `highHeatTransferAmount`。
- **【狱火X】数值类词条**：`Fragment.scaled` 均分、`plus` 相加、`floor` 向下取整、`withThresholds` 保留 out.hellfire、`combineQuad` 份数≥1 取 floor 和、`comboProfileRaw` 写回；命中实体/方块每趟一次 `shouldTriggerHellfireOnHit` → 置 `hellfireIgnited = true` 后 `triggerHellfireSplash(level, ball, X)` 向半径 5 格球形内全实体与非空气方块注入 X 热量（球/生物/其它实体与方块保护检查齐全）+ 熔岩泼洒粒子（LAVA/FALLING_LAVA/FLAME）与 BLAZE_SHOOT；删除旧“热量满阈值/静止满阈值”触发与 `igniteHellfire`；`Config` 删除 `hellfireHeatTransferAmount` 只留 `hellfireIgniteRadius=5.0`；【狱火】不再阻止外部导热/引雷清零（`tryClearHeat` 去拦截），仅在球自身 `canNaturalDecay=false` 时禁止空气/水/雨自然散失。
- **热量系统重写**：新增纯逻辑 `BallHeatConduction`（介质倍率 AIR1/RAIN5/WATER20/DIRT5/STONE10/METAL50/OTHER2；实体导热 5+5×金属甲件数；热量只能从高到低；能量守恒；加热钳制；多步单调收敛；0 热量不开启散热）；`ProspectingHeatData` 新增 `isEmpty/snapshot/addConductedHeat/setHeatAndClean/contains/lastHeatedTickAt/heaterAt`；`BallProspecting` 新增 `countMetalArmorOnly/heatMediumOf`（独立缓存）；`BallHeatHandler` 重写为每刻六面薄壳（0.05 格）传导：玩家/生物/非生物实体、球实体（`ballHeatTick` 经 `conductBallHeat`）、世界方块（双缓冲写回、方块上限、矿石爆破、粒子与烫脚保留），移除旧 1 秒宽限后 0.2 衰减与 5 刻 settle 逻辑；`BallPhysicsCore` 新增 `lastHeatedTick`、`addConductedHeat`（不刷新宽限期），`addHeat` 刷新，`setHeatValue` 钳制>=0并复位引雷边沿，`tryClearHeat` 直接清零复位边沿；`BallHeatHelper.checkExternalHeatThresholds` 供传导/爆发即时结算融化/引雷（不触旧静止狱火）。
- **测试**：更新 `NetherBallsLogicTest`、新增 `HeatConductionTest`（7 例覆盖空气/雨/介质/实体倍率/高到低/守恒收敛/狱火不自然散失/0 热量），全量 213 例通过。

## 2.0.0.2 —— 【狱火100】热量爆发改版 + 5 条下界词条粘附适配与非生物/球实体粘附修复（2026-12-23）

- **【狱火】爆发改版**：狱岩球 `.withHellfire(100)`（Tooltip 自动显示【狱火100】）；保留「热量永不降低」守卫（`canApplyHeatChange` / `tryClearHeat`）与单次触发逻辑。`Config` 移除 `hellfireIgniteTicks`，新增 `hellfireHeatTransferAmount`（默认 150.0，0~1000），`hellfireIgniteRadius` 保持 5.0 并更新注释。`BallHeatHelper.igniteHellfire` 重写：半径 5 格球形范围内所有实体（球实体 `addHeat(150)` + 立即 `checkExternalHeatThresholds`、生物遵守 PVP 保护、其它非生物实体同样加 `PROSPECTING_HEAT`/`LAST_HEATED_TICK`/点燃）与非空气方块（球形筛选 + 区块加载 + 保护检查后 `ProspectingHeatData.addHeat(..., 150, ...)`）注入 150 热量，保留 FLAME/LAVA 粒子与火焰音效；所有调用点先置 `hellfireIgnited = true` 防多球链式递归。
- **粘附修复**：`BallStickHelper.stickTick` 允许非生物实体/球实体目标存活时持续贴附（仅判 `target == null || !isAlive || isRemoved`）。
- **5 条下界词条粘附适配**：`stickStrikeInner` 生物分支新增【远古N】（伤害命中后 `AncientExecutionTracker.onAncientHit`）、【高热】（无视落地条件加 50 热 + 点燃）、【唤魔】（`BallEvocation.tryStealEnchantment` 成功即 return）；非生物/球实体目标新增【高热】传热（球走 `addHeat` + 阈值结算，其它加附件热量）；方块粘附新增【高热】方块加热（保护检查 + `ProspectingHeatData`）；C 段新增【狱火】每刻强制 `igniteHellfire`（先置位防递归）；【耐热】被动生效注释标注。
- **测试**：`NetherBallsLogicTest` 新增 2.0.0.2 断言（狱火100/旧50清理/配置150/守卫保留/链式先置位/粘附存活判定/5 词条适配），全量 211 例通过。

## 2.0.0.1 —— Tooltip 精简与【远古】局部染红、【高热】全实体传热、组合球分片模型补齐（2026-12-23）

- **Tooltip 清理**：【狱火】【高热】【唤魔】不再显示多余 Shift 说明（仅保留常显词条行）；【耐热】保留 `真（合）金不怕火炼` Shift 描述；【远古】改为单行文本，仅 `远古（0:15）` 由 `effectWithDuration` 局部染红，删除拆行 warningLine、整行 RED 与额外 detailLine；中英语言删除 5 个不再使用的键并改写 `entry.ancient` 为 `%1$s / %2$s` 单行格式。
- **【高热】全实体传热**：`BallHeatHelper.checkExternalHeatThresholds` 供外部热源加热球后立刻结算融化/引雷/狱火阈值（静止球亦可触发）；`BallPhysicsCore.onHitEntity` 在 hurtServer 之前对任意实体传热 —— 命中球实体走 `addHeat` + 立即阈值结算，命中生物保留 PVP 保护，命中非生物实体（矿车/船/盔甲架等）同样写入 PROSPECTING_HEAT + LAST_HEATED_TICK 并超过点燃阈值续燃。
- **组合球切片模型**：新增 16 个 `combo_piece_21..24_{1..4}.json`（分别映射 netherrack/magma/magic_quartz/netherite 的 quarter 贴图）；`items/combo_ball.json` 的 gui 与 fallback 共 8 处 combo_slot select 全部补齐 when 21..24 分发。
- **测试**：`NetherBallsLogicTest` 新增外部热源阈值结算（含耐热免疫融化/狱火单次引雷）；`BallTooltipTest` 新增 Tooltip 规则/语言键与组合球分片模型/8 处下发覆盖测试；全量 210 例通过。

## 2.0.0.0 —— 下界维度篇：4 颗新球、5 条新词条、【远古】药水与处决、【引雷】边沿单次触发（2026-12-23）

- **新球（4 颗）**：狱岩球【松散】【狱火50】、熔岩球【松散】【高热】、魔法石英球【魔法】【唤魔】、下界合金球（fireResistant）【穿甲】【耐热】【远古50】；物品注册、配方、切球来源（下标 21..24）、短名/半成品/弩/流星锤/3D 模型、标签与双语语言全部接入；创造栏与 JEI 自动展示。
- **词条模型**：BallProfile 新增 `FLAG_HIGH_HEAT / FLAG_EVOCATION / FLAG_HEAT_RESISTANT` 与 `hellfireThreshold / ancientThreshold` 字段及 helper；BallFragments 全链路透传（阈值切开不缩放、组合取最高；耐热通过 flags 组合 100% 生效且不进 PER_THROW）；BallChanceTrait 新增 HIGH_HEAT / EVOCATION；BallTooltip 补齐 5 条新词条常显与 Shift 描述。
- **【狱火】+【引雷】改造**：BallPhysicsCore 统一 addHeat/tryClearHeat/setHeatValue，带【狱火】拒绝任何降热（含引雷清零）；引雷改为 `shouldTriggerThunder` 满热边沿单次触发，无狱火清零后可再劈、有狱火整趟只劈一次；【狱火】满热冒火焰粒子，命中实体/方块或静止时单次点燃半径 5 格（豁免投掷者、遵守 PVP 保护）。
- **【高热】**：未落地命中实体/方块直接传递 50 热量（实体受 heatLivingMax 封顶，方块经 ProspectingHeatData 加热）；触地那一刻（dir==UP / onGround / settled）仍先加温再置 hasTouchedGround；熔岩粒子持续散发。
- **【唤魔】**：新增 BallEvocation —— 附魔书态判定、`BallAmmo.isBall` 首行拦截（不可手扔/弩/球堆/切石机/流星锤/发射器），BallItem.isFoil 与附魔书 tooltip，命中概率窃取 1 条附魔并生成附魔书态掉落物；BallAnvilHandler 新增附魔书态按原版规则合并（canEnchant、互斥、同级未满 +1）。
- **【耐热】+【远古】**：火/岩浆伤害免疫（球实体 fireImmune + hurtServer、BallHeatHelper 跳过融化、ItemEntity 掉落物经 EntityInvulnerabilityCheckEvent 防火）；ModEffects 注册 AncientEffect（负面，伤害最终 +level%），新增自定义伤害类型 ancient_execution 及其 bypass 标签与中英死亡文本；AncientExecutionTracker 命中赋予/升级【远古】，达到阈值触发永久每秒流失 10% 初始最大生命值处决（附件持久化 + 唯一属性修饰符 + 最后一滴血真伤斩杀/兜底死亡，死亡与重生清理）；客户端 AncientExecutionClientFx 生成纹理取样消散尘埃粒子。
- **配置**：hellfireIgniteRadius=5.0 / hellfireIgniteTicks=100 / highHeatTransferAmount=50.0 / evocationStealChance=0.02 / ancientDurationTicks=300 / ancientDrainPercentPerSec=0.10。
- **测试**：新增 NetherBallsLogicTest（狱火/引雷/高热/唤魔/耐热/远古/碎片透传），全量 207 例通过。

## 2.0.1.21 —— 紫水晶球伤害 3 与智慧发光特攻按次数扣耐久（2026-12-27）

- 紫水晶球基础伤害由 5 改为 3。
- 【智慧x】对发光目标成功特攻时按消耗的追踪次数补扣耐久（总消耗 = 消耗次数）；无敌帧未命中不扣，永久坚固/不坚固由原逻辑放行；onHit 的多个实体分支增加碎裂后立即返回，避免二次扣耐久。
- 流星锤耐久扣减重构为 `consumeToughness(cause, amount, throttle)` 并覆写多点 `consumeDurability`，兼容紫水晶/智慧组合球流星锤；补充单测与 Wiki。

## 2.0.1.20 —— 【沉重】反向回收严格按落地顺序依次拖拽（2026-12-26）

- 新增严格单调落地序号 `heavyLandOrder`（NBT `rc_heavy_land_order`，重载同步序号下限）；落地顶面、落定与普通沉重球回归时盖章，锤头重新发射清零。
- 新增 `ServerTickEvent.Post` 每主人每刻唯一胜出者调度器：手动流星锤优先，其次按最早落地序号，再按 UUID 稳定决胜；普通回归、磁引手环与锤头收链统一提交请求，交付/收锤释放胜出者。
- 磁引手环选球改为优先最早落地的沉重球，按同一调度器拖拽；补充优先级排序与源码契约测试，更新 Wiki。

## 2.0.1.19 —— 【沉重】反向回收改为服务端强制拖拽（2026-12-26）

- `pullEntityTowardHeavyTarget` 改为服务端 `ServerPlayer.connection.teleport(PositionMoveRotation, Relative.ROTATION)` / 非玩家直接 setPos 的步进强制拖拽，允许穿墙且保持 `noPhysics=false`。
- 移除旧免摔伤保护与 `onLivingFall`；向下拖拽累计 `fallDistance`，调用 `applyEffectsFromBlocks` 触发沿途危险方块，沿眼睛高度采样窒息方块并 `hurtServer(inWall)`。
- 保留锤头砸地原版重锤同款 `applyMaceLikeFallMitigation`；补充强制步进源码与数学单元测试。

## 2.0.1.18 —— 沉重球添加【穿透20】（2026-12-26）

- `BallBehavior` 的沉重球注册链追加 `.withPenetration(20)`，手掷/弩射/流星锤/球筒与组合球均分、Tooltip 自动兼容。
- 补充沉重球穿透 20 与半/四分之一组合均分（10 / 5）单元测试，并同步双目录 Wiki 词条表。

## 2.0.1.17 —— 【践踏】半倍重锤坠落增伤与锤头砸地重锤式摔落减伤（2026-12-26）

- `BallTrampleHelper` 新增原版重锤分段的一半增伤公式（`trampleMaceDamageRatio` 默认 0.5）；追踪球与主人最大有效下落距离，直接命中实体与落地冲击波均追加增伤，坠落超过 5 格触发重砸音效。
- 【践踏】撞地触发从死代码 `onHitBlock` 移入 `BallPhysicsCore.onHit` 的 BLOCK 分支（顶部命中、非静止/滚动，减速与反弹前以瞬时冲击伤害触发），`setSettled(true)` 保留兜底。
- 锤头砸地且主人坠落 > 1.5 格时按原版重锤流程刹停 Y 速度、设置忽略当前冲量摔伤、同步速度与额外落地粒子并重置摔落距离；移除所有球无条件免摔伤的旧逻辑。
- 补充坠落增伤分段、下落距离与源码契约单元测试。

## 2.0.1.16 —— 修复践踏空中初始蓄力入口并翻倍沉重反向回收速度（2026-12-26）

- 【践踏】初始蓄力缓存按客户端/服务端隔离并处理玩家离线清理；扫描改用无碰撞形状（不被草/花/火把/地毯截断）；补齐球堆、流星锤与单球入口，FlailItem.use 双端捕获。
- 首次撞击方块顶面时以瞬时冲击伤害触发践踏并记录已触发，粘附判定也联动触发；使用结束兜底清理残留蓄力缓存。
- 沉重反向回收速度统一乘 2.0（新配置 `heavyPullSpeedMultiplier`），`heavyPullMaxSpeed` 默认由 1.8 提至 3.6，测试服旧 TOML 同步更新。

## 2.0.1.15 —— 修复【沉重】牵引速度同步（syncVelocity）与抬升/锤头重力（2026-12-26）

- `BallTrampleHelper` 新增统一 `pullEntityTowardHeavyTarget` 与纯向量 `computeHeavyPullVelocity`：方向改为脚底指向目标、离地/撞墙时抬升、写入 `Entity.syncVelocity = true` 与 `needsSync = true`；【践踏】击飞同步补上 `syncVelocity`。
- 沉重锤头收链改用统一牵引并同步线长，同时补回 RETURNING 分支的自身重力、空气阻力、方块碰撞与落地阻尼。
- 磁引手环改用统一牵引并在贴近时交付；普通沉重球回归反转移到 `homingBack` 之前，保持球本体正常重力/碰撞并保留扣耐久、速度缩放与超时逻辑。
- 补充牵引向量单元测试与源码契约断言。

## 2.0.1.14 —— 新增沉重球（践踏/沉重）与流星锤绳长基础数值化（2026-12-26）

- 新增 `rotation_craft:heavy_ball`：伤害 5、耐久 600、重量 7、弹性 0、蓄力 20、稀有度 0、流星锤绳长 60；【践踏】滞空每 4 格空气增加 1 级初始蓄力，落地范围伤害/击飞/地表粒子/重砸音效；【沉重】为唯一特性，不继承组合球。
- 球自动回归、磁引手环主动吸引、流星锤收链对【沉重】方向反转（改为牵引玩家），并加 5 秒免摔伤保护。
- 流星锤绳长纳入 `BallProfile` 基础数值与组合球均值向上取整（30/45/38/53/60）；修复锤头搜索半径、登录清理半径、客户端同步绳长、读档持久化与尖啸阈值 3 处超 30 格暗雷。
- 同步双目录 Wiki 与沉重球资源/模型/标签/配方。

## 2.0.1.12 —— 修复流星锤与联装球筒合成表拒绝堆叠材料（2026-12-26）

- `FlailRecipe` 的 `ballOrNull` 与 `chainOrNull` 去掉 `stack.getCount() != 1` 限制：堆叠的铁链或满耐久球放入合成格均可合成，工作台每次仍只消耗 1 个。
- `BallTubeUpgradeRecipe.matchPattern` 去掉 `stack.getCount() != 1` 限制：联装球筒升级时 5 号位堆叠拴绳（`minecraft:lead`）也可合成，单次与 Shift 批量合成均安全。
- 新增 `StackedRecipeInputContractTest` 源码契约断言。

## 2.0.1.11 —— 修复组合球流星锤 3D 锤头实体与物品图标渲染异常（2026-12-25）

- `Ball3DModels` 新增共享 `comboQuadrantKeys`（含 `COMBO_SOURCES` 兜底），`BallRenderer` 改为复用。
- `FlailHeadRenderState`/`FlailHeadRenderer` 接入组合球四象限 3D 两趟渲染（实心→半透明），无可用模型时才退回原版 2D；【潮涌】水纹与 3D 锁链照常提交。
- 新增 `FlailComboSpecialRenderer`：把组合球四象限合成后按 10×10 球头区域重采样并叠铁链层，提供值语义渲染键、LRU 动态纹理缓存与资源重载清理；`RotationCraftClient` 注册 `rotation_craft:flail_combo`，`items/flail.json` 在 bare 与普通分支补充 `combo_ball` 特例。
- 新增 `FlailComboRenderTest` 覆盖 26 球象限模型/铁链资源、像素映射边界与源码契约测试。

## 2.0.1.10 —— 彻底修复【封印】对生物压制失效（2026-12-25）

- `BallExtraTraits` 扩展封印清除：清 `setLastHurtByMob`、攻击态、拉弓/拉弩等使用物品、中立怒气、苦力怕膨胀、烈焰人蓄火与 Brain `ATTACK_TARGET`/`ANGRY_AT`；新增 `EntityTickEvent.Pre`、`LivingChangeTargetEvent`、`LivingIncomingDamageEvent` 三道拦截，`EntityTickEvent.Post` 去掉 `Enemy` 限制。
- `BlazeAttackGoalMixin` 在攻击 tick 开头检查封印，强制熄火并取消攻击；`BasaltSmokeManager.onMobDamaged` 对被封印生物早退，不再恢复仇恨。
- `BallPhysicsCore.traitFired` 增加服务端懒触发 `rollTraitsOnce`，防止第 0 刻即时命中漏掷词条。

## 2.0.1.9 —— 组合球数值类基础与数值类特性词条合成改为向上取整（2026-12-25）

- `BallFragments` 新增 `ceilValue`（带 1e-9 浮点容差）；二合一/四合一中伤害、重量、弹性、蓄力、不精确度、坚固、感应、磁吸、智慧、电击、穿透、破坏王、招蜂引蝶、滚雪球、狱火全部由向下取整改为向上取整；点金、滋养、粘附与阈值类/布尔类/唯一特性保持原规则，半成品碎片仍保留小数。
- `comboProfileRaw` 与 `toughAfterCombine` 同步改用 `ceilValue`，清除组合球取整用 `Math.floor`；同步 Wiki `球与词条.md` 说明与示例。

## 2.0.1.8 —— 修复切石机中间列表球切片预览与实际放入球对不上（2026-12-25）

- `BallCuttingRecipe` 新增 `shouldKeepCuttingOption` / `previewOptionCount`：不可切球隐藏切片条目，组合球仅保留四分之一条目且预览数量为 1，普通球保留 2/4。
- `StonecutterMenuMixin` 动态同步配方列表：读取球堆内真实球体 `BallClusterItem.asBall`，按 `sourceIndexFor` 重写预览 `FRAGMENT_SOURCE`、数量与显示栈；对球堆/组合球同 ID 换组件强制刷新 `setupRecipeList`；过滤耐久不足/唤魔书/未知来源与组合球半球条目，原版其他配方不动。
- 新增 `StonecutterBallPreviewTest`：纯逻辑、26 颗碎片资源对齐与源码契约测试。

## 2.0.1.7 —— 主防球筒【快速装填】自动装弹（CD 条/饰品栏）+ 主防狗坐下加速/空弹坐下/15% 起身回传（2026-12-25）

- 主防球筒支持【快速装填】（附魔台/附魔书），玩家背包与 Curios 饰品栏内按 `100/80/60` 刻周期自动补 1 组弹药；开始装弹即扣料并记入 `ActiveDefenseAutoReloadState`，到点安全写入，放不下则退回；球种白名单取当前槽内球种、装弹中球种与最近 2 种记忆球种。
- 客户端主防球筒叠加从底向上的半透明白色 CD 条（背包/容器/Curios/快捷栏），弹药数字压在其上；装弹/拦截改组件不触发换手晃动。
- 主防狗装弹按快速装填等级提速（站立 I/II/III=2.5/2.0/1.5 秒），坐下再翻倍（1.25/1.0/0.75 秒）；打空最后一组自动坐下，玩家可右键叫起；自动坐下的狗装填至 `max(2, ceil(15% 总弹药))` 时起身并安全传送至主人附近。
- 新增自动装弹状态组件/附件/4 项配置；补充 `WolfArmorLoadoutTest` 纯逻辑与源码契约测试。

## 2.0.1.6 —— 修复普通/空爆球筒狗不捡球 + 主防球筒狼铠中排 3 格均可放弹药（2026-12-25）

- `ModAttachments` 新增 `DOG_RELOAD_FORCED_SIT`；`WolfTubeAI` 装填前检查狼铠火药并记录强坐标记，缺火药不再坐下 10 秒；装填中补满/取空火药可提前取消，换筒/摘筒仅站起被强制坐下的狗，不误动玩家手动坐下。
- `WolfArmorLoadout` 新增 `hasAnyGunpowder`、`shouldStartTubeReload`、`shouldStandUpAfterReloadCancel`、`canManuallyPlaceBallInSlot`；主防补弹取弹顺序改为中排 1→2→3 从左到右。
- `WolfArmorMenu` 在主防球筒时允许中排三格手动/Shift 快速放入任意球或非空球堆；切回普通/空爆仍只允许主槽放入，已存在副槽球可正常取出消耗；`resetTubeTimers` 恢复强制坐下的狗；`WolfArmorHandler` 装填期主副手均禁止叫起。
- `DogBallBehavior` 捡球目标改为稀有度优先、同稀有度最近、等距实体 ID 稳定决胜，并扩展扫描覆盖狗自身周围（限制主人距离避免跟随瞬移）。

## 2.0.1.5 —— 【头皮屑】仇恨机制平衡（仅起烟瞬间掉仇恨，攻击可重新激怒）（2026-12-25）

- `BasaltSmokeManager` 新增 `clearInitialAggroForCloud`：烟幕生成瞬间一次性清除烟内及视线被遮挡怪物的当前目标、Brain 攻击目标、中立怒气与 `lastHurtByMob`；删除 `onServerTick` 每 5 刻持续清空仇恨的循环。
- 新增 `shouldBlockTargetChange` 与 `PROVOKED_TARGETS` 豁免表：烟幕存续期间仍阻断主动视线索敌，但受到玩家/生物主动攻击后立刻恢复对攻击者的仇恨，并在 20 秒（400 刻）内允许反击；`clearAggro` 补充清空 `lastHurtByMob`。
- `NetherSmokeAndGlowTest` 新增纯判定四组合与源码契约测试；同步本地双目录 Wiki（未推送）。

## 2.0.1.4 —— 修复主防白色拦截轨迹缺失 + 根治超音速拍球秒杀（2026-12-25）

- `ProjectileDamageLogic` 新增 10 参双保护中心重载：主防拦截时把被撞弹射物速度钳制到 `max(原速, 1.2)`、拦截球钳制到 `max(被撞球原速, 2.0)`，并依次避让狗与主人中心，夹缝叠加向上分量并清除水平危险分量。
- `ActiveDefenseSystem` 新增 `spawnInterceptTrail`（每 0.35 格一颗强制可见 CLOUD，8~28 颗），即时与飞行扫掠分支均画白烟；拦截球飞行途中每刻由 `BallPhysicsCore.tick()` 续画，碰撞点前再补最后一段；配置携带者/保护者 UUID 并传双中心。
- `BallPhysicsCore` 球撞球主防分支改走限速双中心偏转，不再走未限速 1D 弹性碰撞；球撞非球弹射物分支与即时拦截同步传双中心；保留 2 参/4 参旧重载。
- `ActiveDefenseAndDeflectionTest` 新增速度钳制、双中心避让与源码契约测试。

## 2.0.1.3 —— 空爆近炸多目标顶点分配（2026-12-25）

- `BallTubeLogic` 新增 `AirburstAssignedSlot` 与 `assignAirburstTargets`：主目标固定第 0 号锚点顶点，其余合法目标按距离由近到远依次占用点积最大的未占用顶点；多余弹药继续随机填充未占用顶点，`targetIndex = -1` 表示自由散射。
- `BallPhysicsCore` 近炸改为收集半径内全部合法存活生物并按包围盒距离升序；`triggerAirburst` 改为目标列表版，逐个给子球绑定 `airburstAimTargetId`，`RELEASE` 阶段沿用既有实时弹道解算分别瞄准各自目标。自然空爆 `FUSE_TIMEOUT` 与 1 参重载保持不变。
- `BallTubeTest` 新增 6 项多目标分配断言（1/3/7/20 数量、重复方向、源码契约）。

## 2.0.1.2 —— 空爆展开棱长改 1 格 + 生物近炸检测范围改 4 格（2026-12-25）

- 空爆子球正十二面体默认棱长 `2.0` → `1.0` 格（理论外接半径约 `1.4013` 格）；`airburstDodecahedronEdgeLength` 范围保持 `0.5 ~ 16.0`。
- 生物近炸默认检测半径 `3.0` → `4.0` 格；`airburstProximityRadius` 范围保持 `0.5 ~ 16.0`。
- 同步测试实例 `rotation_craft-startup.toml` 的已落盘旧值，防止旧配置覆盖新默认值；补充 `BallTubeTest` 默认值与外接半径断言；同步本地双目录 Wiki `球筒.md` / `配置项.md`。

## 2.0.1.1 —— 下界合金球合成配方材料调整（远古残骸 → 下界合金锭）（2026-12-25）

- `netherite_ball.json` 的 `8/4/6/2` 位材料由 `minecraft:ancient_debris`（远古残骸）调整为 `minecraft:netherite_ingot`（下界合金锭）；中心 `5` 位仍为下界合金升级锻造模板，产出 `count: 1` 不变。
- `BallShatterDrops` 按工作台配方反查原料，无需额外 Java 改动；新增 `NetherSmokeAndGlowTest` 配方材料断言。
- 同步本地双目录 Wiki `球与词条.md` 的下界合金球配方描述（两目录逐字一致，未推送）。

## 2.0.1.0 —— 狼铠球筒挂载系统 + 主动防御球筒【多重射击】容量翻三倍（2026-12-25）

- 主动防御球筒（含联装）适用【多重射击】，每格容量 `computeSlotCap(base, true)` = base×3，封顶 64；菜单 5 处上限统一走 `ActiveDefenseBallTubeItem.maxSlotStackOf`。
- 新增 `WolfArmorLoadout`（7 格：球筒 / 主弹药 / 2 副弹药 / 3 火药）、狼铠挂载菜单与 3 行原版风格界面、`WolfArmorHandler`（Shift+右键打开、装填期禁站立、狼铠打碎掉落内部物品）、实体附件与狼铠数据组件。
- 新增 `WolfTubeAI`：普通/空爆球筒远程轮射、坐下 10 秒装火药、装填失败放弃复位；主动防御球筒绕主人不捡球、5 秒补一组弹药、以狗为中心调用 `ActiveDefenseSystem.tickActiveDefenseForEntity` 拦截。
- 狗装备球筒狼铠时 `tierOf` 强制 `Tier.LOW`；捡回同种球优先并入狼铠三格；球筒/空爆装填锁定期间不捡球不开火。
- 新增 `WolfArmorLoadoutTest`（轮射 CD / 副槽门禁 / 多重容量与 UI 贴图 / 源码契约）并更新 `ActiveDefenseAndDeflectionTest`。

## 2.0.0.50 —— 完善空爆球筒：自然空爆底顶点对齐与生物触发弹道必中（2026-12-25）

- `BallTubeLogic` 新增 `AIRBURST_DOWN_ANCHOR` 与 `rotateIcosahedronToAnchor(anchorDir)`（Rodrigues 刚体旋转，保持 20 个顶点与 30 条等长棱）；`pickAirburstDirections` 新增 3 参锚点重载，固定保留第 0 号锚点方向；新增 `solveBallisticAimDirection`，按 MC 离散推进顺序（位移→阻力→重力）扫描并二分求最小正根，超射程取最优兜底，保证不返回零向量或 NaN。
- `BallPhysicsCore` 新增 `AirburstTriggerReason`（`FUSE_TIMEOUT` / `PROXIMITY_ENTITY` / `DEFAULT`）与 `airburstAimTargetId`（NBT `rc_airburst_aim_target`）；近炸优先于定时引信，按包围盒距离选最近合法存活生物，无目标时满 1 秒引信触发正下方对齐空爆。
- 保留 1 参 `triggerAirburst(ServerLevel)`；3 参实现按原因选取锚点：自然空爆对准正下方并固定第 0 子球为底顶点，近炸按「爆心 → 目标中心」对齐并给第 0 子球记录目标 UUID。
- 子球 RELEASE 阶段在停顿结束、真正发射前按目标实时位置/速度（过滤站地残留负重力）、真实初速、重力与阻力精确解算弹道；瞬发【尖啸】直瞄目标中心；保留原 `this.triggerAirburst(shriekLevel);` 协同。
- 新增 `BallTubeTest` 三组测试：正下方几何不变量、五种离散弹道命中/重叠、源码契约；离线测试构建并部署 `2.0.0.50`。

## 2.0.0.49 —— 修复部分球投掷 0 消耗耐久并增加每趟保底扣 1 点护栏（2026-12-25）

- `ProjectileDamageLogic` 新增 `shouldApplyMinimumThrowCost`：仅有限坚固、本趟未扣过、未空爆沉默、非虚影、非锤头时要求保底扣 1 点。
- `BallPhysicsCore` 新增并同步 NBT 字段 `durabilityConsumedThisThrow`；两处 `consumeDurability`、拦截即时结算与 `triggerAirburst` 扣耐久后均置位。
- 修补显性漏扣：`shriekLand` 弹性 0/无面时清零速度后补 `consumeDurability("尖啸")`；`bounceOffEntity` 末尾补 `consumeDurability("反弹")`。
- 新增 `ensureMinimumThrowDurabilityCost()`，并在 `enterSettledState`、`giveTo`、`hurtServer` 隐藏血量归零掉落前调用；`BallReturnHelper.deliverToOwner` 交付前同样调用，碎裂则直接 return 不再交付/掉落完整球。
- `ActiveDefenseSystem` 非 `BallPhysicsCore` 弹药回退构造 `BallProjectile` 时补齐 damage/weight/toughness/bounce。
- 新增 `BallThrowDurabilityCostTest`；离线全量测试通过；部署 `2.0.0.49.jar` 并移除 `2.0.0.48.jar`。

## 2.0.0.48 —— 支持球堆装填主动防御球筒（2026-12-25）

- `ActiveDefenseTubeContents` 新增 `ballCountInSlot`：球堆按内部球列长度计数，普通球按堆叠数计数；`ammoPairs` 按实际球数计算；`consumeOnePair` 识别球堆并逐颗取出最低耐久的一颗，剩余球重新封装为球堆（空则清空），普通球保持原逻辑，同时扣 1 个火药。
- `ActiveDefenseTubeMenu` 新增 `computeClusterInsertCount` 与 `tryInsertFromClusterIntoSlot`：上行球槽允许放入不超过每格上限的球堆，右键拆入 1 颗、左键/Shift 批量拆入至上限，按空槽/已有球堆/普通球三种情形合并或转普通堆叠，并从来源球堆扣减；重写 `clicked` 拦截球堆点击，升级 `quickMoveStack` 支持球堆批量分流，阻止大球堆被原版点击硬塞。
- 新增拆入数量全分支与源码契约单测；离线全量测试通过；部署 `2.0.0.48.jar` 并移除 `2.0.0.47.jar`。

## 2.0.0.47 —— 拦截碰撞即时扣除耐久、不坚固球即时碎裂与完整命中效果（2026-12-25）

- `ProjectileDamageLogic` 新增 `InterceptDurabilityResult` 与 `computeInterceptDurability`：永久坚固 `-1` 不扣不碎，不坚固 `<=0` 碰撞即碎，有限坚固扣除 `1 + max(0, extraCost)`，归零即碎。
- `BallPhysicsCore` 新增 `tryTriggerHellfireOnceAt(level, hitPos)`，原 `tryTriggerHellfireOnce` 委托到球当前位置；重写 `handleActiveDefenseIntercept`：先补掷骰并同步位置，补全【狱火】【脉冲】【尖刺】【尖啸】【引雷】【粘附】、本球材质命中音与拦截音；按上述判定即时扣除耐久/碎裂，碎裂时发送 `ParticleTypes.ITEM` 粒子并调用 `burst()`，未碎裂的【头皮屑】启动标准 5 秒喷烟，移除旧的 `tryAnchorStickSmoke` 与 `consumeDurability` 调用。
- 即时拦截与其它弹射物偏转现在同时设置 `hasImpulse`（26.3 以反射兼容字段，实际以 `setDeltaMovement` + `needsSync` 为保证）、`needsSync`，并对被拦敌方【智慧】球清零 `wisdomLockedTargetId` / `wisdomLockedTicks`。
- 新增拦截耐久全分支与源码契约单测；离线全量测试通过；部署 `2.0.0.47.jar` 并移除 `2.0.0.46.jar`。

## 2.0.0.46 —— 修复主动防御球筒计数显示与解析预判即时拦截（2026-12-25）

- **计数显示/同步**：`ActiveDefenseTubeDecorator.DECORATION_HEIGHT` 由 24 改为 18，新增 `isWithinViewport`，快捷栏槽位恢复显示；颜色显式 `0xFFFFFFFF` / `0xFFAAAAAA`。`ActiveDefenseTubeContents` 紧凑构造对非空 ItemStack 做 `.copy()`，并按槽位长度与 `ItemStack.isSameItemSameComponents` + count 重写 `equals/hashCode`。`ActiveDefenseTubeMenu` 容器维护 `liveSlots` 镜像，get/remove/set/setChanged/clear 全部即时 `syncToStack()` 并 `playerInventory.setChanged()`，修复 Shift 合并堆叠时不写回组件的问题。
- **拦截重构**：`ActiveDefenseSystem` 新增解析预判 `solveIntercept` 与 `InterceptSolution`，移除 `scale(2.0D)` 硬编码；单弹射物按 UUID 永久只尝试一次（200 刻清理超过 1200 刻旧记录）；完整过滤静止箭、已落定/空爆/拦截球、钓鱼钩、经验瓶、友方弹射物与受保护的玩家弹射物；原版弹药回退 `new BallProjectile`；计算交汇点，`timeTicks <= 1.25` 时撒 5 颗 CLOUD 轨迹粒子并立即结算偏转/词条/额外 50 点耐久，否则交给无节流连续扫掠；同一刻允许多个目标逐一拦截。
- **碰撞扫掠**：`BallPhysicsCore` 新增 `resolveImmediateActiveDefenseIntercept`，在交汇点即刻令拦截球与目标弹射物偏转并触发拦截结算；`tick` 对未结算主防拦截球或速度平方 > 4 的球解除 4 刻碰撞节流；球与其它弹射物查询框改为 `new AABB(from, this.position()).inflate(contact + 1.0D)` 整段胶囊，主防拦截球接触半径放宽至 0.9D 并跳过球间 id 顺序限制。
- **测试**：新增 `isWithinViewport`、内容值相等/防御性拷贝、`solveIntercept` 迎面/侧飞/静态靶以及源码契约断言；离线全量测试通过；部署 `2.0.0.46.jar` 并移除 `2.0.0.45.jar`。

## 2.0.0.45 —— 修复主动防御球筒 UI 错位与原版空槽轮廓（2026-12-24）

- 修复 `ActiveDefenseTubeScreen` 直接整张 `generic_54.png` 顶部拼接导致的玩家背包框错位：改为标题栏+2 行箱子（0..53）与原版玩家背包（v=126、高 96）两段拼接，GUI 高度 150。
- 修正 `ActiveDefenseTubeMenu` 四个 Y 常量（18 / 36 / 67 / 125），新增 `slotLeftX(int barrels)` 按原版整格公式水平居中（9 联→8 … 1 联→80），并用它替换旧的 `left` 计算。
- 联装数不足 9 时先用原版灰底抹掉多余凹槽，再逐格贴回居中有效的 18×18 原版单槽贴图；空槽轮廓按 `slot.x, slot.y` 原位绘制（不再减 1）；删除重写的 `extractLabels`，消除标题重影。
- 空槽轮廓图已由猫猫替换为 MC 26.3 原版雪球/火药单色轮廓，本版未修改这两张图。
- 新增 `activeDefenseTubeLayout` 布局单测（4 个 Y 常量、5 个槽位 X、源码契约）。

## 2.0.0.44 —— 狱火修复 + 尖啸 PVP + 球/弹射物碰撞 + 主动防御球筒（2026-12-24）

- **狱火修复**：`ProjectileDamageLogic` 新增 `effectiveVolleyAge`；`BallPhysicsCore` 新增 `airburstReleaseTick`/`airburstVolleyId` 并同步 NBT，空爆子球同批免撞改用释放龄与批次 ID；命中实体与方块时把精确撞击点传给狱火溅射。`BallHeatHelper` 新增 4 参重载，方块加热前只对中心位置做一次 `ServerProtectionGuard.canPlaceOrModifyBlock` 检查，批量写热量后统一 `markDirty()`；`ProspectingHeatData` 条目上限扩容至 16384 并新增不标脏的 `addHeatRaw`。
- **尖啸 PVP**：`BallExtraTraits.shouldSkipShriekTargetByPvp` 接入 `shriekSegment`、`shriekImpactOnly`、`shriekPathOnly` 三处生物循环，玩家目标受 PVP 保护拦截。
- **球 ↔ 弹射物碰撞**：`ProjectileDamageLogic` 新增 `computeProjectileDeflection` 沿法线一维弹性解算并保证被保护方向翻转外推；`BallPhysicsCore.collideWithNearbyBalls` 统一同批免撞与主防拦截球旁路，新增与非 `BallProjectile` 的其它 `Projectile` 连续线段碰撞、速度偏转与穿透防护；主动防御拦截成功时结算狱火/脉冲/尖刺/尖啸/头皮屑并按配置扣除 50 点耐久。
- **主动防御球筒**：新增 `ActiveDefenseTubeContents`（Cod​​ec/StreamCodec 注册为 `ModComponents.ACTIVE_DEFENSE_TUBE_CONTENTS`）、`ActiveDefenseBallTubeItem`、`ActiveDefenseTubeMenu`、`ActiveDefenseTubeScreen`、`ActiveDefenseTubeDecorator`、`ActiveDefenseCurioAccess`、`ActiveDefenseSystem`；注册 1/3/5/7/9 联装物品与创造栏、模型/语言/Curios 三槽标签；新增主防配方（7139 铁锭 + 46 活塞 + 2 侦测器）与 4 张联装升级配方；`BallTubeUpgradeRecipe` 合并内容与 500 基础耐久；界面空槽绘制猫猫新绘 7 张贴图中的两张槽位轮廓，右下角装饰器显示弹药组数并做 16×24 越界保护。
- **配置**：新增 `activeDefenseRadius=5.0`、`activeDefenseSpeedMultiplier=10.0`、`activeDefenseInterceptToughnessCost=50`、`activeDefenseMaxSlotStack=2`。
- **测试与部署**：新增 `BallAirburstHellfireBlockHeatTest`、`ActiveDefenseAndDeflectionTest`；离线全量测试构建通过；部署 `2.0.0.44.jar` 并移除 `2.0.0.43.jar`（未修改猫猫已落盘 7 张贴图）。

## 2.0.0.43 —— 【照明】与【荧光】区域融合批量扫描及动态光源网格优化（2026-12-24）

- **【照明】区域融合**：`BallIlluminate.tick` 改为 O(1) 登记进按维度缓冲 `PENDING_BY_DIM`，新增 `LevelTickEvent.Post` 统一处理；同刻按 `(体素键, owner UUID)` 去重并用 `groundCache` 缓存 48 格地面射线；新增 `sampleVoxelKey`、`clusterIntersectingBounds`、`unionBounds` 纯逻辑，按 4 格 pad 将相交区域融合为连通簇，每簇仅 1 次大 AABB 实体查询，`illuminatedThisTick` 去重后每只生物仅施加一次发光效果/刷新到期/变色同步/2 颗阵营粒子。
- **【荧光】动态光源网格融合**：`BallLightManager` 新增 `LIGHT_CELL_SIZE=3`、`LIGHT_HOLD_TICKS=4`、`MAX_LIGHT_UPDATES_PER_TICK=24`、`lightCellKey`、`shouldExpireLightCell`；`tickFluorescence` 改为按维度缓冲登记；`LevelTickEvent.Post` 按 3×3×3 粗网格共享 15 级光源，已有光源仅刷新活跃刻，失覆盖滞留 4 刻后回收，单维度单刻最多 24 次放置/拆除，所有 `setBlock` 使用 flag 2；发光扫描每 5 刻按区域聚类并去重，同批生物仅施加一次。
- **缓存与拖尾限频**：`BallIlluminate`/`BallLightManager` 提供 `clearRuntimeCaches` 并接入 `BallPhysicsCore.clearRuntimeCaches`；`redstoneTrailTick` 对 `isMultishotSide` 子球拖尾间隔由 2 刻降为 6 刻（主球仍为 2 刻）。
- **测试与部署**：新增 `BallLightClusterOptimizationTest` 覆盖聚类/并集、粗网格负坐标与过期判定、全部源码契约；离线全量 285 例通过；部署 `2.0.0.43.jar` 并移除 `2.0.0.42.jar`。

## 2.0.0.42 —— 球筒贴图方向调整（2026-12-24）

- 所有球筒、联装球筒与空爆球筒贴图已逆时针旋转 90°，炮口统一朝向物品栏左上（仅资源贴图调整，未改动 Java 源码）。

## 2.0.0.41 —— 词条联动与 MC 26.3 `damageCooldownTime` 全面修复（2026-12-24）

- **【尖啸】全面联动**：`BallPhysicsCore` 新增 `tryTriggerHellfireOnce(ServerLevel)` 跨包入口；`BallExtraTraits` 新增 `shouldTriggerAncientOnShriekHurt`、`shouldAvoidSameSideByKindness`、`isProtectedByKindness` 与 `shriekHurtWithTraits`，让尖啸路径/落点伤害接入【远古 N】【狱火 X】【唤魔】【电击 N】【熔融】【魔法】【敛财】【封印】【金光闪闪】【招蜂引蝶 N】【尖刺】；路径/落点每次仅首个触发实体允许生成类词条（`pathSpawnUsed/impactSpawnUsed`），粘附冲击波与虚影路径不额外生成实体，并在唤魔移除球后立即中止；尖啸三条生物循环补【善良】同阵营避友。
- **MC 26.3 无敌帧统一**：`shriekHurt` 改为返回 `boolean`，普通与末影龙部件分支在结算前后清零 `damageCooldownTime` 与 `invulnerableTime`（虚影通道同步保存/恢复龙冷却，普通虚影通道走 `hurtWithContext` 返回值）；`BallShockChain` 保存/清零/失败还原 `damageCooldownTime`；`AncientExecutionTracker` 补处决前清零并新增 `onAncientHit(level, ancientThreshold, killer, victim)` 重载；`MobBallSpecials` 改用 `BallWisdomHelper.isInInvulnerableFrame(victim)` 并在 `onDamagePost` 补接【远古 N】。
- **范围词条【善良】避友**：`BallThunder` 的 `release` 范围/单体伤害与 `collect` 候选过滤均跳过同阵营目标；`BallHeatHelper.triggerHellfireSplash` 对同阵营生物跳过热量注入。
- **【滚雪球】合并补齐**：`BallSnowballHelper` 新增 `hasMergeableSpecialTraits`、`mergeHellfire`、`mergeAncientThreshold`；`mergedProfile` 早退改用新判断（覆盖引雷/熔融/狱火/远古等），并合并狱火与远古阈值。
- **【粘附】三缺口修复**：`BallStickHelper` 命中支持 `EnderDragonPart`（原子龙部件清零冷却后还原速度并继续词条）、普通/虚影通道统一走各自无敌帧处理；【封印】补玩家安全门，【敛财】兼容无 LivingEntity 主人的发射器来源。
- **测试与部署**：新建 `BallTraitSynergyRegressionTest` 覆盖纯逻辑全分支与全部源码契约；离线全量 282 例通过；部署 `2.0.0.41.jar` 并移除 `2.0.0.40.jar`。

## 2.0.0.40 —— 修复【智慧】卡在怪碰撞箱内 0 伤害抽搐（2026-12-24）

- **统一可命中门控**：`BallPhysicsCore` 新增 `isPiercingIgnored(Entity)` 与 `canWisdomHitTarget(Entity)`（目标为 null、已在 `piercingIgnoreEntityIds` 或 `canHitEntity` 返回 false 时一律拒绝），并将 `markEntityHitCooldown` 改为包内可见；新增 `wisdomOverlapTicks` 并在 `clearWisdomOrbitState()`、`onHitEntity()` 清锁处归零。
- **全链路接入**：`BallWisdomHelper` 的 `tryWisdomLock`（怪物主人目标分支与主扫描）、`findHigherTierTarget`、`tickOrbit` 的 `switchTarget` 扫描、`steerLockedTarget` 开头有效性检查全部接入 `!ball.canWisdomHitTarget(...)`，避免锁定穿透免疫/不可命中的目标导致每刻 180° 抽搐且 0 伤害。
- **重叠脱离兜底**：`BallWisdomHelper` 新增 `WISDOM_OVERLAP_STALL_LIMIT=3`、`canWisdomLockCandidate`、`shouldReleaseOverlapStall`；`steerLockedTarget` 在制导转向前检测球与目标碰撞箱 `inflate(0.1)` 重叠，连续 3 刻仍重叠则释放锁、`markEntityHitCooldown(target)`、沿远离目标方向以不低于 0.6 的速度弹开并同步；离开重叠则重置计数；`releaseLock`、`lockOnto`、`launchOrbitStrike` 均清零重叠计数。
- **测试与部署**：`BallWisdomIFrameHoverTest` 新增 `canWisdomLockCandidate` 全分支、`shouldReleaseOverlapStall` 阈值与源码契约断言；离线全量 278 例通过；部署 `2.0.0.40.jar` 并移除旧 `2.0.0.39.jar`。

## 2.0.0.39 —— 【智慧】重锁再武装【尖啸】+ 空爆防钻方块 + 粒子清晰度优化（2026-12-24）

- **尖啸重武装**：`BallWisdomHelper` 新增 `WISDOM_SHRIEK_REARM_COOLDOWN_TICKS=4` 与纯函数 `canRearmShriekOnWisdomLock`；`lockOnto` 末尾及 `launchOrbitStrike` 的 free 分支末尾调用 `ball.tryRearmShriekFromWisdom`。`BallPhysicsCore` 新增 `wisdomShriekRearmCount`、`lastShriekTriggerTick` 与 `tryRearmShriekFromWisdom(ServerLevel)`：首次尖啸空放后记录触发刻并清除普通追踪锁，之后被【智慧】重新锁定/转向时在冷却与总次数（封顶 `profile().wisdom()`、含尖啸/非沉默/非展开/非粘附/非喷烟/非回归门禁）校验通过后重置 `shriekFired/shriekDone` 重新武装，避免一次放空永久退化。
- **空爆防钻方块**：`BallTubeLogic` 新增 `AIRBURST_WALL_MARGIN=0.35`、`AIRBURST_MIN_EXPAND_RADIUS=0.25` 与 `clampedAirburstRadius`；`triggerAirburst` 对每个子球方向用 `ClipContext` 探测到方块距离，按墙面安全余量钳制正十二面体展开半径（极近墙保底 0.25 格）；`tick()` 的 `RELEASE` 分支落位前加入 `noCollision` 自由空气兜底（沿 `-releaseDir` 最多退 4 步、每步 0.35 格，仍碰撞回退 `airburstStageOrigin`），防止解除沉默瞬间卡入方块导致尖啸 0 格截断。
- **粒子与测距**：`BallExtraTraits.shriekSegment` 的 `multishotSide` 短段音波粒子密度改为 `Math.max(3, (int) (from.distanceTo(end) / 1.5D))`；`BallWisdomHelper.findShriekWisdomTarget` 统一使用 `candidate.getBoundingBox().getCenter()` 作为测距中心（`isShriekCandidateInRange(point, candCenter, wisdomRadius)` 与距离排序一致）。
- **测试与部署**：`BallShriekWisdomRefractTest` 新增 `canRearmShriekOnWisdomLock` 全分支及源码契约；`BallTubeTest` 新增 `clampedAirburstRadius` 无墙/靠墙/极近保底断言与源码契约；离线全量 276 例通过；部署 `2.0.0.39.jar` 并移除 `2.0.0.38.jar`。

## 2.0.0.38 —— 空爆子球三阶段改造：沉默展开正十二面体 → 顶点停顿 → 原速齐射（2026-12-24）

- **正十二面体几何与阶段纯逻辑**：`BallTubeLogic` 新增 `dodecahedronCircumradius(edgeLength)`（R = a·√3·φ/2，a=2 时约 2.8025 格，20 个顶点恰好 30 条棱长 2.0）、`AirburstStagePhase{EXPANDING,PAUSING,RELEASE}`、`AirburstStageStep` 与 `computeAirburstStageStep`（匀速直线到顶点 → 顶点精确停顿 → RELEASE）。
- **配置**：`Config.ball_tube` 新增 `airburstDodecahedronEdgeLength=2.0`（0.5..16.0）、`airburstExpandTicks=8`（1..100）、`airburstPauseTicks=6`（0..100）及 getter。
- **核心状态机**：`BallPhysicsCore` 新增同步字段 `DATA_AIRBURST_STAGING` 与 `isAirburstStaging/setAirburstStaging`、服务端阶段字段（origin/dir/speed/radius/ticks/expand/pause）与 `startAirburstStaging`；`triggerAirburst` 改为让每颗子球从母球位置沿分配方向启动沉默展开（保留 `multishotSide`、初始耐久及全部属性继承）。
- **tick 三阶段**：紧接 replay 检查后先驱动空爆阶段——客户端按同步速度推进位置并保持无重力/无碰撞；服务端逐刻按 `computeAirburstStageStep` 展开、顶点停顿，RELEASE 时解除沉默/恢复物理重力、清空阶段字段并调用 `shoot` 原速齐射，本刻穿透执行常规 tick 让【尖啸】/【智慧】等词条正常爆发。
- **全链路沉默防护**：`canHitEntity`（自身与对方）、`hitTargetOrDeflectSelf`、`onHit`、`onHitEntity`、`collideWithNearbyBalls`、`canEnterSettledState`、`getAirDrag` 均对 staging 状态生效；实体 NBT 持久化 `rc_airburst_staging` 及 origin/dir/speed/radius/ticks/expand/pause，读档缺 origin/dir 时安全解除沉默。
- **测试与部署**：`BallTubeTest` 新增正十二面体顶点/30 棱几何验证、三阶段步进（8 刻展开 + 6 刻停顿 + RELEASE）与源码契约断言；离线全量 273 例通过；部署 `2.0.0.38.jar` 并移除旧 `2.0.0.37.jar`。

## 2.0.0.37 —— 【尖啸】未被阻挡时射程上限调整为 64 格（2026-12-24）

- `Config.shriek.maxRange` 默认值由 `256.0` 改为 `64.0`（保持可配置范围 `8.0..4096.0`）；`BallExtraTraits.SHRIEK_MAX_RANGE` 常量及注释同步为 `64.0D`，并更新 `FlailHeadEntity` 相关说明，明确未被方块阻挡时沿射线最多 64 格收尾，撞墙仍按实际碰撞点结算与反射。
- 同步测试客户端旧配置 `rotation_craft-startup.toml` 的 `maxRange = 256.0 → 64.0`，避免 NeoForge 保留旧值覆盖新默认值。
- `BallShriekWisdomRefractTest` 增加默认 64 格断言；离线全量 270 例通过。

## 2.0.0.36 —— 修复【尖啸】+【智慧】追踪与折射失效（2026-12-24）

- **远距候选与视线**：`BallWisdomHelper` 新增纯函数 `isShriekCandidateInRange`（严格以当前射线点 `point` 为圆心判断智慧半径）与 `findShriekWisdomTarget`，移除原 `steerToward` 的 64 格发射点距离门，补上从当前射线点到候选包围盒中心的方块视线 `ClipContext` 检测（仅 MISS 可选），保留排除集与 `isBetterCandidate` 优先级排序；`steerToward` 直接委托 `findShriekWisdomTarget` 并返回指向目标胸口中心的单位向量。
- **统一接口**：`BallPhysicsCore` 新增 `public int getWisdomRemainingForShriek()`（未初始化 -1 按 profile 智慧次数计算，最低 0），供尖啸读取本趟智慧折射额度。
- **撞墙反射顺序**：`BallExtraTraits` 新增 `computeShriekPostBounceDir(incomingDir, faceNormal, steeredDir)` 与 `projectOntoSegment`；撞墙时先按入射方向做镜面反射得到离墙起点，再以 `steerPathWithExclude` 判断追踪方向，只有追踪方向确实朝向墙外（dot > 0.05）才采用，否则回退镜面反射，修复先转向后反射导致射回地下/墙内的问题。
- **空中追踪与连锁折射**：重构 `shriek()` 射线循环，维护 `shriekVisited`、`wisdomRefractLeft`、`wisdomRefractTotal = max(SHRIEK_WISDOM_MIN_SEGMENTS, getWisdomRemainingForShriek())`、`maxSteps = maxBounces + total*2 + 2`，每步先检索智慧：
  - 分支 A：当前射线点半径内有未访问目标则直接朝目标胸口夹取并折跃命中、记入 visited、扣折射额度；未撞墙且仍有射程与穿透额度时消耗穿透并推进到目标中心继续连锁下一只；
  - 分支 B：沿当前段胶囊扫描中途进入智慧半径的目标（`projectOntoSegment` 取最小 t、垂直距离 ≤ wisdomRadius、拐点到目标无遮挡），段截断到拐点并以 `triggerImpact=false` 只铺音波路径与路径伤害，下一轮由分支 A 折向贯穿，实现怪群间连锁折射。
- **空中不误爆**：`shriekSegment` 新增 `triggerImpact` 参数，仅 true 时结算落点 10 格范围伤害、debuff、`WARDEN_SONIC_BOOM` 音效与 `shriekBurst` 球壳粒子；空中折射拐点传 false。
- **测试与部署**：新建 `BallShriekWisdomRefractTest` 覆盖反射方向优先级、投影、远距候选范围与源码契约；离线全量 270 例通过；部署 `2.0.0.36.jar` 并移除 `2.0.0.35.jar`。

## 2.0.0.35 —— 粘附、尖刺与逆流虚影独立无敌帧同步适配 MC 26.3 `damageCooldownTime`（2026-12-24）

- **全仓补齐**：同步修复 4 处仍仅操作旧 `Entity#invulnerableTime` 的无敌帧逻辑，全面兼容 MC 26.3 `LivingEntity#damageCooldownTime`：
  - `BallStickHelper.stickStrikeInner`：伤害前同步清零 `living.damageCooldownTime = 0`。
  - `BallStickDamageGuard.onIncomingDamage`：伤害前同步清零 `event.getEntity().damageCooldownTime = 0`。
  - `DripstoneShard`：判断 `living.damageCooldownTime > 0 || living.getInvulnerableTime() > 0`，并保存/清零/失败恢复 `damageCooldownTime`。
  - `PhantomIFrameTracker.hurtWithIndependentIFrames`：在 `try/finally` 前后同步保存/清零/恢复 `target.damageCooldownTime`。
- **测试**：`BallWisdomIFrameHoverTest` 新增 `mc263DamageCooldownContracts` 覆盖上述 4 处源码契约。

## 2.0.0.34 —— 修复 MC 26.3 无敌帧字段迁移导致【智慧】球壳环绕第 0 刻退出的致命问题（2026-12-24）

- **根因定位**：反编译 MC 26.3 `LivingEntity` 字节码确认，原版受伤无敌帧已从 `Entity#invulnerableTime` 迁移至 `LivingEntity#damageCooldownTime`（受伤时置 `20`，`> 10` 拦截伤害）；`Entity#getInvulnerableTime()` 受伤后恒为 `0`，导致 `BallWisdomHelper.tickOrbit` 在进入环绕的第 0 刻就误判无敌帧已结束、立刻退出环绕重击，`BallPhysicsCore.onHitEntity` 的 `targetWasInIFrame` 也恒为 `false`。
- **修复**：`BallWisdomHelper` 新增 `effectiveInvulnerableTicks(damageCooldownTime, entityInvulnerableTime)`、`invulnerableTicksOf(LivingEntity)` 与 `isInInvulnerableFrame(LivingEntity)`，统一取 `Math.max(entity.damageCooldownTime, entity.getInvulnerableTime())`；`BallPhysicsCore.onHitEntity` 改调 `BallWisdomHelper.isInInvulnerableFrame(iFrameCheck)`。
- **测试**：`BallWisdomIFrameHoverTest` 补充 `effectiveInvulnerableTicks` 与 `damageCooldownTime` 源码契约断言。

## 2.0.0.33 —— 【智慧】球壳环绕 3D 散开、丝滑步进与防擦地精修（2026-12-24）

- **平射叉积散开修复**：`BallWisdomHelper.computeOrbitAxis(rel, bounce, seed)` 在叉积退化或接近纯水平（`|cross.normalize().y| < 0.15`）时统一启用 `seed`（黄金角方位角 + 6.3°~18° 倾角 + 奇偶正反旋向）散开，并把最大轨道倾角从 25° 收紧到 18°（`MIN_ORBIT_AXIS_Y=cos(18°)`），彻底避免多球平射时挤在同一条擦地平面。
- **丝滑角步进与防擦地钳位**：新增 `ORBIT_MAX_THETA_PER_TICK=0.135π`（约 24.3°/刻）、`ORBIT_MIN_THETA_PER_TICK=0.18`（约 10.3°/刻），`computeOrbitNextPos` 新增 6 参重载支持 `minY` 底部安全高度钳位（保持 3D 球壳半径严格等于 2.0）；`tickOrbit` 传入 `target.getY() + 0.35D`，并在目标失效/死亡/卸载时同步清理 `clearOrbitStrikeReservation`。
- **环绕免除空气阻力**：`BallPhysicsCore.getAirDrag()` 对 `this.isWisdomOrbiting()` 返回 `1.0F`，消除原版 `applyInertia()` 的 `0.99` 减速导致的客户端/服务端位置偏移与微抖。
- **测试**：更新 `BallWisdomIFrameHoverTest`（18° 倾角、6 个不同 `seed` 的平射轴互不相同、丝滑角速度区间、`minY` 钳位恒定 2.0 半径、近距平滑扩张与新源码契约）。

## 2.0.0.32 —— 【智慧】多球环绕随机轮流突袭 + 3D 散开 + 防互撞（2026-12-24）

- **单目标随机轮流突袭**：`BallWisdomHelper` 新增 `ORBIT_STRIKE_RESERVATION_TICKS=10`、`WISDOM_ORBIT_MAX_TICKS=240`、`selectRandomOrbitStrikerIndex`、`isOrbitStrikerReservationActive` 与按维度隔离的 `ORBIT_STRIKE_RESERVATIONS`（WeakHashMap）预约表；`tickOrbit` 保留 2 格内其他目标转火为最优先，在目标无敌帧结束时从当前环绕该目标的候选球中随机仅派 1 颗 `launchOrbitStrike` 俯冲，其余继续留在 2 格球壳等待下一轮，突袭预约 10 刻内防止重复派球。
- **3D 立体散开**：`computeOrbitAxis` 新增 `seed` 三参重载（两参兼容委托 seed 0），共线退化时按实体 ID 生成倾角约 6°~25°、正反旋向交替的分散轴；`enterOrbit` 使用 `ball.getId()` 计算轴，避免多球同向齐射叠成一颗。
- **禁止环绕球互撞**：`BallPhysicsCore.canHitEntity` 对 `BallPhysicsCore` 分支增加 `this.isWisdomOrbiting() || otherBall.isWisdomOrbiting()` 直接屏蔽；`ballTickPost` 在环绕时跳过 `collideBallsTick()`；`collideWithNearbyBalls` 遍历其他球时跳过任一方处于环绕态的碰撞。
- **命中清理预约**：`onHitEntity` 在 `hurt == true` 且命中 `LivingEntity victim` 时调用 `BallWisdomHelper.clearOrbitStrikeReservation(serverLevel, victim.getUUID())`，让后续目标未被命中时不再被残留预约阻塞。
- **测试**：`BallWisdomIFrameHoverTest` 新增随机索引边界、预约有效期、三参轴分散/正反旋向与源码契约断言；全量 265 例通过。

## 2.0.0.31 —— 修复【智慧】半径 2 格球壳环绕未生效（2026-12-24）

- **智慧次数懒初始化**：`BallPhysicsCore` 新增 `ensureWisdomUsesInitialized()`，在 `rollTraitsOnce()`、`onHitEntity()` 伤害/环绕判定前及 `ballTickPost()` 初始化位置调用；修复首次直击时 `wisdomUsesLeft == -1` 导致 `shouldEnterOrbitAfterHit` 的“仍可追踪”判定恒为 false、无法进入环绕及影响发光倍率的问题。
- **环绕轴倾角钳制**：`BallWisdomHelper.computeOrbitAxis` 在叉积退化时直接返回竖直轴 `(0,1,0)`；并对一般轴把 `|y|` 钳制到 `MIN_ORBIT_AXIS_Y=cos(25°)` 以上，确保轨道平面相对水平面倾角 ≤25°、半径 2 格最低点仅低于目标中心约 0.845 格，杜绝钻地。
- **球壳步进平滑**：`computeOrbitNextPos` 增加径向平滑扩张（`curDist + max(speed, 0.85)` 渐进到半径，最多 1~2 步）并把单刻角步进钳制到 `0.12..0.24π`，保留原始弹开速度存储于 `wisdomOrbitSpeed`，修复无敌帧窗口内大折线/径向瞬移。
- **环绕方块保护与客户端同步**：新增同步字段 `DATA_WISDOM_ORBIT_TARGET_ID`（默认 -1）及 `get/setWisdomOrbitTargetEntityId`、`isWisdomOrbiting`，在 `clearWisdomOrbitState`/`enterOrbit`/`clearOrbit` 维护双端 ID；`shouldIgnoreOrbitCenterCollision` 同时匹配服务端 UUID 与客户端同步 ID；`onHit` BLOCK 分支在 `isSettled()` 之后保护环绕态（翻转环绕轴、安全退墙、清速后 `return`，不触发 bounceOff/扣耐久）；`canEnterSettledState()` 对环绕态返回 false；`ModEntities.BALL` 的 `updateInterval(10)` 改为 `2`。
- **测试**：更新 `BallWisdomIFrameHoverTest`（轴倾角 ≤25°、球壳 2.0 多步稳定、高速单步 ≤0.25π、近距 0.4 格 1~2 步扩张、源码契约）；全量 261 例通过。

## 2.0.0.30 —— 【智慧】升级为「半径 2 格 3D 球壳轨道环绕」机制（2026-12-24）

- **Config.wisdom**：新增 `orbitRadius`（默认 `2.0`，范围 0.5..8.0）与 `orbitSwitchRadius`（默认 `2.0`，范围 0.5..10.0）及 getter `wisdomOrbitRadius()` / `wisdomOrbitSwitchRadius()`。
- **BallPhysicsCore**：新增球壳环绕状态字段 `wisdomOrbitTargetId / wisdomOrbitSpeed / wisdomOrbitAxis / wisdomOrbitTicks / wisdomOrbitFreeReattack / pendingWisdomOrbitTarget / pendingWisdomOrbitFreeReattack`，在 `setSettled(true)` 与 `resetThrowTraitFlags()` 清零；新增 `clearEntityRehitCooldown(Entity)`；三处碰撞门由 2.0.0.29 的无敌帧拦截改为 `shouldIgnoreOrbitCenterCollision`（仅环绕态屏蔽环绕中心，非环绕态正常撞击原版无敌帧高伤叠加）。
- **命中结算**：`onHitEntity` 记录 `targetWasInIFrame`，发光目标倍率延后清零（仅 `hurt == true` 才清 `wisdomUsesLeft/wisdomTargetGlowing`，否则恢复 `wisdomHitMultiplier=1`），命中后按 `shouldEnterOrbitAfterHit` 登记环绕目标（`hurt` 且仍可追踪，或 `!hurt && iFrame` 免费再攻）；反弹路径在 `bounceBack()` 取得真实速度后调用 `enterOrbit`，`friendlyBounced` / 穿透继续 / 破碎分支清空 pending。
- **BallWisdomHelper**：撤除 2.0.0.29 在 `lockOnto` / `steerLockedTarget` 的无敌帧提前 return；新增 `shouldEnterOrbitAfterHit`、`shouldIgnoreOrbitCenterCollision`、`computeOrbitAxis`、`computeOrbitNextPos`、`enterOrbit`、`tickOrbit`、`clearOrbit`；环绕半径 2 格、保留弹开速度且无重力，2 格内近距转火（排除中心/主人/载具/无敌帧/冷却并检查遮挡），无敌帧结束退出环绕并清防粘连冷却后以不低于原速再次锁定攻击（免费再攻分支不额外扣次数）；`stillTracking` 纳入环绕目标。
- **测试与配置**：`BallWisdomIFrameHoverTest` 更新为 2.0.0.30（纯函数分支、球壳半径与步进、源码契约）；全量 261 例通过。测试客户端 TOML 本版无新增配置项需同步。

## 2.0.0.29 —— 优化【智慧】：锁定目标处于无敌帧时保持无重力惯性漂浮、免碰撞伤害（2026-12-24）

- `BallWisdomHelper` 新增纯函数 `isInInvulnerableFrame(int)`（`invulnerableTime > 10`）与 `shouldBlockHitOnLockedIFrame(hasWisdom, isLockedTarget, targetInIFrame, isPhantomReplay)`，以及实体判定 `shouldIgnoreLockedIFrameCollision(ball, target)`（仅带【智慧】、锁定同一目标、目标处于无敌帧且非虚影回放时生效）。
- `BallPhysicsCore` 在 `canHitEntity`、`onHit`（实体碰撞）、`onHitEntity` 三处碰撞入口接入该护栏：无敌帧期间碰撞零伤害、不反弹、不扣耐久、不消耗发光倍率、不解除锁定。
- `lockOnto`：完成锁定记录与成就后，若目标处于无敌帧且非虚影回放，仅开启并保持 `setNoGravity(true)` 后直接 return，不清零/不改速度；`steerLockedTarget`：通过全部存活/加载/视线/超时校验后、转向计算前插入同样的无敌帧分支，仅 `setNoGravity(true)`、`wisdomNoTargetTicks=0`、`wisdomHitGrace=max(...,2)` 后 return，保持无重力惯性漂浮；无敌帧结束后恢复原有制导。转向时若球心与目标胸口 `aim` 几乎重合（`direction.lengthSqr() <= 1e-6`），用兜底单位方向 `(0,-1,0) * speed` 并 `needsSync=true` 确保立刻恢复命中。
- 新建 `BallWisdomIFrameHoverTest`：覆盖无敌帧阈值 11..20/0..10、`shouldBlockHitOnLockedIFrame` 全分支，以及三处碰撞入口、`lockOnto`/`steerLockedTarget` 无敌帧分支无 `Vec3.ZERO` 的源码契约；全量 258 例通过。

## 2.0.0.28 —— 修复联装/空爆球筒发射回响球丢失本体 + 空爆与尖啸协同 + 退墙 bug 修复（2026-12-24）

- **强加载票据与配额**：`BallPhysicsCore` 强加载票据申请改为 `this.returnToOwner && !this.multishotSide`，禁止多重射击/空爆的侧翼分身抢占玩家配额；`Config` 默认 `maxForcedChunksPerPlayer=12`、`maxForcedChunksPerLevel=64`。
- **尖啸射线模拟距离护栏**：`BallExtraTraits.clipToLoadedOnly` 沿途优先要求 `level.isPositionEntityTicking(p)`，起始 16 格内退回 `level.isLoaded(p)` 防误截，避免回响球尖啸把本体送入边缘休眠区块导致丢失。
- **空爆与【尖啸】/【忠诚】协同**：常规空气爆检测增加 `!homingBack && !shriekDone` 防回归途中误爆；`ballTickPre` 尖啸门禁增加 `!airburstSilenced`；尖啸算完 `shriekDone=true` 后若仍处于 `airburstArmed` 且未沉默/未移除/未粘附则立即在落点调用 `triggerAirburst`；`triggerAirburst` 非销毁分支清理 `homingBack=false`、`noPhysics=false`、`setNoGravity(false)`，保留扣除 20 耐久后的剩余耐久供【忠诚】/【空气动力球】沉默本体正常回收。
- **分身回响球粒子降载**：`shriekSegment` 对 `isMultishotSide` 球将 SONIC_BOOM 粒子间隔放宽为每约 2.5 格一颗；`shriekBurst` 新增 `lightweight` 重载，分身球 `points=8`、普通球保持 24；伤害/击飞/效果逻辑不变。
- **退墙修复**：`resolveSafeContactPos` 去掉 `noCollision` 的错误取反，改为返回第一个真正无碰撞的安全候选点。
- **测试与配置**：`BallTubeTest` 新增 2.0.0.28 源码防线断言；全量 255 例通过；同步更新测试客户端 `rotation_craft-startup.toml` 的 `maxForcedChunksPerPlayer=12`、`maxForcedChunksPerLevel=64`。

## 2.0.0.27 —— 空爆延时改为 1 秒 + 同步测试客户端旧配置（2026-12-24）

- `Config.ball_tube.airburstFuseTicks` 默认值由 `80`（4 秒）改为 `20`（1 秒）；`BallTubeTest` 增加默认值 20 的源码断言，并确认 `spreadDegrees` 默认 `10.0D`。
- 同步测试客户端旧配置 `D:\Minecraft\.minecraft\versions\26.3-NeoForge测试\config\rotation_craft-startup.toml`：`spreadDegrees = 15.0 → 10.0`、`airburstFuseTicks = 80 → 20`，防止 NeoForge 保留旧值覆盖新默认值。
- 全量 254 例测试通过。

## 2.0.0.26 —— 空爆子球初速调整为 1 倍基础初速（2026-12-24）

- `Config.ball_tube` 新增 `airburstChildVelocityMultiplier`（double，默认 `1.0`，范围 `0.1..20.0`，注释「空爆子球相对球基础物理初速的倍率」）及 getter `airburstChildVelocityMultiplier()`。
- `BallTubeItem`：母球出膛速度保持 `物理初速 × ballTubeVelocityMultiplier(3.0) × 极速倍率`；空爆子球 `armAirburst` 的重发射初速改为独立按 `profile.physicalVelocity() × airburstChildVelocityMultiplier(1.0) × swiftnessMul` 计算，不再沿用母球的 3 倍初速。
- `BallTubeTest` 补充断言：Config 存在该配置项且默认 `1.0D`；`BallTubeItem` 使用 `Config.airburstChildVelocityMultiplier()` 传入 `armAirburst(ball.getToughness(), airburstChildSpeed)` 且母球仍用 `Config.ballTubeVelocityMultiplier()`；全量 254 例通过。

## 2.0.0.25 —— 移除十一联装、偏转角改回 10°、修复联装配方拴绳漏判 + 新增「空爆球筒」系列（1/3/5/7/9 联装）（2026-12-24）

- **部分 A**：移除 `ball_tube_11` 的物品注册、物品/模型/配方 JSON、附魔标签、创造页与中英文本地化（对应 png 已由美术侧删除）；`Config.ball_tube.spreadDegrees` 默认改回 `10.0`；`BallTubeUpgradeRecipe` 修复 3×2 中 5 号拴绳格 `ry==0&&rx==1` 被误判为空导致联装无法匹配的 bug，并新增 `side` 字段（Codec/StreamCodec）复用同一序列化器支持普通/空爆两套联装配方；现有 4 份普通联装 JSON 补 `"side":"rotation_craft:ball_tube"`；JEI 扩展改为按 `side()/center()/result()` 动态渲染。
- **空爆球筒**：新增 5 件物品 `airburst_ball_tube / _3 / _5 / _7 / _9`（`new BallTubeItem(props..., barrels, true)`，不可堆叠、800 耐久、铁锭修复、UseEffects 免减速），`BATTLE` 创造页按 1/3/5/7/9 展示；`Config.ball_tube` 新增 `airburstChargeCapMultiplier=4`、`airburstChargeCostMultiplier=20`、`airburstFuseTicks=80`、`airburstProximityRadius=3.0`、`airburstToughnessCost=20`。
- **空爆逻辑**：`BallTubeItem` 扩展 `airburst` 字段/三参构造/isAirburst；装药上限 `base*4`（1/3/5/7/9 默认 4096/12288/20480/28672/36864）、单球消耗 `×20` 且仍吃【轻盈】；Tooltip 保持单行装药；空爆球筒生成 `BallPhysicsCore`（含多重射击侧翼球）时调用 `armAirburst(ball.getToughness(), baseSpeed)`（baseSpeed = 物理初速×3×极速），普通球筒不调用。`BallTubeLogic` 新增正二十面体 20 面心单位方向（8 立方顶点 + 12 矩形方向、中心对称）、`AirburstPlan`、`computeAirburstPlan`、`pickAirburstDirections`、`maxCharge`/4 参 `ballWeightCost`。
- **母球空爆机制（BallPhysicsCore）**：持久化字段 `rc_airburst_{armed,silenced,ticks,init_tough,speed}`；`armAirburst`；服务端 tick 引信计数（80 刻）与 3 格近炸扫描（排除主人/旁观/死亡）触发 `triggerAirburst`：按计划生成 1~20 颗 `BallProjectile` 分身子球（`setMultishotSide(true)`、不二次空爆、耐久≤初始、继承伤害/重量/弹性/强弩倍率/穿透/弩源、沿 20 面心方向以 3 倍初速 `shoot` 并加入世界），播放 `BALL_AIRBURST` 音效；永久坚固母球不扣耐久，普通母球扣 20 点（余 0 则 `discard()` 静默销毁，否则清速准备下落进入静止）；`airburstSilenced` 母球在 `canHitEntity`/`onHitEntity`/`onHit`/`consumeDurability`/`burst` 全线拦截（方块碰撞归零速度、不结算伤害/词条/掉落）。
- **资源**：`ModSounds.BALL_AIRBURST` + sounds.json `ball_airburst`（4 条 explode 音量 0.2）；空爆单管 shaped 配方（`I I / ICI / IDI`，C=iron_chain、D=dispenser）与 4 份 airburst 联装升级配方（side=airburst_ball_tube）；3 份附魔标签覆盖普通5件+空爆5件并清除 11 联装；20 份物品/模型 JSON；zh_cn/en_us 增加 5 个空爆名称与 `ball_airburst` 字幕；未改动任何 PNG。
- **测试**：`BallTubeTest` 更新为 10° 角度期望、断言 `ball_tube_11` 彻底清除、验证 `side/center/result` 配方与 5 号拴绳槽修复、空爆 4× 上限/20× 消耗（含轻盈）、正二十面体 20 方向、`computeAirburstPlan` 全分支、`pickAirburstDirections` 无放回，以及 10 贴图/20 模型/10 配方/音效/标签/本地化资源完整性；全量 254 例通过。

## 2.0.0.24 —— 头皮屑收尾清理 + 新武器系列「球筒」与「x 联装球筒（3/5/7/9/11）」（2026-12-24）

- **部分 A 头皮屑收尾**：`BallPhysicsCore.canHitEntity` 对球目标同时跳过 `isDandruffSpraying() || isStickActive()`；彻底移除死字段 `dandruffStickEndTick` 与全部引用，`tryAnchorStickSmoke` 仅保留 `shouldLaunchStickSmoke(dandruffStickStacks, isDandruffSpraying, isPhantomReplay)` 主路径（不满足直接 false）；`BallExtraTraits.shriek` 路径扫描同时过滤正在喷烟/正在粘附的球；`BallStickHelper.stickStrikeInner` 唤魔窃取成功时按 `FLAG_DANDRUFF` 释放攒层并 `startStickSpray` 一次性喷烟；`BasaltSmokeManager` 删除已无调用的 `onStick`、`shouldAnchorStickSmoke`、`syncEmitterPos`，`sprayCountForBurst` 注释修正为最多 120；基础烟幕半径 7~11 保持正常随机。
- **部分 B 球筒系列**：`ModComponents` 新增 `ball_tube_charge`（Codec.INT + VAR_INT）；`ModItems` 注册 `ball_tube / _3 / _5 / _7 / _9 / _11`（均 `stacksTo(1).durability(800).enchantable(1).repairable(IRON_INGOT)`，显式 `UseEffects(true,true,1.0)` 免拉弓减速）；`ModCreativeTabs.BATTLE` 按 1/3/5/7/9/11 展示；`Config` 新增 `ball_tube` 节（chargePerGunpowder=64、maxChargePerBarrel=1024、velocityMultiplier=3.0、cooldownTicks=10、spreadDegrees=15）。
- **BallTubeLogic**（纯逻辑）：火药一次灌满（缺口向上取整）、轻盈重量消耗、15° 中心优先/偶数右偏/多重射击最外侧±不重叠角度表、绕 up 右手旋转 3D 方向（正交化保证任意俯仰精确夹角）、CD 乘算下限 1、联装加权平均耐久。
- **BallTubeItem**：背包火药右键一次灌满 + `BUNDLE_INSERT` 音效（满药拦截）；单行装药 tooltip；右键即射（无上膛）：生存逐颗按重量校验装药，从副手球/球堆与收纳袋选中弹药补齐（不足即停、不白扣弹），写回装药、扣 1 耐久（走 `hurtAndBreak` 吃耐久附魔）、播放 `ModSounds.BALL_TUBE_FIRE`、施加乘算冷却与统计；创造不耗球/药/耐久齐射 `barrels` 颗；出膛位置前推 0.15，多重射击追加最外侧 2 颗 `isMultishotSide=true` 分身球（以第 1 颗真球副本为模板，发成就/不回收/落定碎/正常词条）；初速 = 球物理初速 × 3 × 极速，多发射击分身正确的强弩倍率不重复乘；【诸葛连弩】时 `startUsingItem` + `onUseTick` 冷却结束自动连发，弹药/火药耗尽 stopUsingItem。
- **联动**：`BallAmmo` 新增 5 参 `createProjectile(..., forceMultishotSide)`（4 参委托 `claimSideProjectile()` 零破坏）；`BallAmmoAutoLoader` 新增 `isBallLauncher` 放行球筒自动供弹与切走回收（`CrossbowItem.isCharged` 仅弩判定，LivingGetProjectileEvent 仅弩）；`BallPouchHud` 识别球筒显示弹药 HUD。
- **资源**：`ModSounds.BALL_TUBE_FIRE` + sounds.json 4 条 explode 音量 0.2；单管 shaped 配方 + 5 份 `BallTubeUpgradeRecipe` 自定义升级配方（3×2 摆法、耐久加权均值、装药求和封顶、复制中心附魔/修理成本）+ JEI `ICraftingCategoryExtension` 展示；`enchantable/crossbow`（新建）、`durability`、`vanishing` 全 6 件；12 份物品/模型 JSON；zh_cn/en_us 全部名称、tooltip、字幕；未改动任何 PNG。
- **测试**：新建 `BallTubeTest` 覆盖灌装/重量/角度/3D旋转/CD/耐久/资源标签完整性；`NetherSmokeAndGlowTest` 清理旧断言并加 2.0.0.24 部分 A 防线校验；全量 251 例通过。

## 2.0.0.23 —— 根治 super.tick() 触发 beginStick 后同刻掉进 ballTickPost() 误判落定截胡【粘附】（2026-12-24）

- **P0 根因修复**：`BallPhysicsCore.tick()` 在 `super.tick()` 后立即检查 `BasaltSmokeManager.shouldSkipPostTick(stickActive, isDandruffSpraying, isRemoved)`，任一为真即 return，不再让同刻刚 `beginStick()` 清零速度的球被 `ballTickPost()` 误判落定截胡；尖啸 `shriekExtraSteps` 多步循环同样在循环头与每次 `super.tick()` 后加拦截；`ballTickPost()` 入口再双保险拦截。
- **同类防线补齐**：`enterSettledState` 顶部 `if (this.stickActive) return;`；`tickNoGravityStall` 的 `hovering` 补 `&& !this.stickActive && !this.isDandruffSpraying()`；`collideWithNearbyBalls` 入口跳过 `stickActive`、遍历跳过 `other.isStickActive()`（与既有喷烟保护并列）；`BallExtraTraits.shriek` 路径实体扫描过滤正在喷烟球与同射手 5 刻内齐射球（`sameVolleyGraceBlocksHit`），防尖啸+粘附多重射击出膛即粘兄弟球。
- **BasaltSmokeManager**：新增纯函数 `shouldSkipPostTick`；`startStickSpray` 重排为先用 `SmokeCloud` + 循环 `applyStickBoost` 算出最终增强半径/强度，再播音效、执行云团上限淘汰、以最终大半径 `deflectCloud` 推旧云并发 `BasaltSmokePushPayload`，最后加入列表。
- **测试**：`NetherSmokeAndGlowTest` 新增 `skipPostTickAndP0Defenses`（8 种组合真值表、三处 shouldSkipPostTick 防线、enterSettled/悬空/碰撞/尖啸扫描源码校验、startStickSpray 顺序校验）；全量 243 例通过。

## 2.0.0.22 —— 修复多重射击齐射内讧导致烟幕大小不一 + 彻底拆清【粘附】→【头皮屑】两段式（2026-12-24）

- **齐射保护**：`ProjectileDamageLogic` 新增 `SAME_VOLLEY_GRACE_TICKS=5` 与 `sameVolleyGraceBlocksHit(selfTickCount, otherTickCount, sameOwner)`；同射手刚出膛齐射球前 5 刻互免碰撞/粘附，异射手/超时正常运行；`BallPhysicsCore.canHitEntity` 与 `collideWithNearbyBalls` 均接入该保护，并禁止命中/碰撞正在 `isDandruffSpraying()` 的球（自身喷射时 `collideWithNearbyBalls` 直接返回）。
- **两段式拆分**：`BallStickHelper.stickStrikeInner` 的【头皮屑】分支改为纯攒层 `ball.dandruffTriggered=true; ball.dandruffStickStacks++;`（不再提前 `onStick` 开喷）；`BallPhysicsCore` 新增 `dandruffStickStacks` 字段并在重置/喷射结束清零；`tryAnchorStickSmoke` 优先检查 `BasaltSmokeManager.shouldLaunchStickSmoke`，粘附彻底结束后以攒层数调用 `startStickSpray` 一次性从锚点喷满 5 秒，再置喷射态/锚点/结束刻并按需 pendingBurst；保留外部 `dandruffStickEndTick` 兜底兼容。
- **BasaltSmokeManager**：新增 `shouldLaunchStickSmoke(stickStacks, alreadySpraying, phantomReplay)` 与 `startStickSpray(level, anchorPos, owner, sourceBallId, stacks)`（按 stacks 循环 `applyStickBoost`）；`onStick` 等既有签名保留。
- **onHit 兜底**：`onHit` 顶部喷射早退后立即 `rollTraitsOnce()`（服务端），确保贴脸或第 0 刻碰撞时 `stickTriggered`/`FIRED_TRAITS` 已就绪。
- **测试**：`NetherSmokeAndGlowTest` 新增 `sameVolleyGraceAndStickStacks`（齐射 5 刻边界、异射手、shouldLaunchStickSmoke 各分支、源码接线）并更新旧 onStick 断言；全量 242 例通过。

## 2.0.0.21 —— 统一【粘附】+【头皮屑】触发顺序（方案 A）（2026-12-23）

- **方案 A 顺序**：首次碰撞先进入【粘附】（0.5 秒等待 → 逐刻判定并叠加烟幕），记录云团权威 `sprayEndTick` 到 `dandruffStickEndTick`；粘附结束（次数用完/目标消失/耐久耗尽）时若本趟叠过烟且未到期，球就地锚定（零速度、无重力、不可拾取、同步云团原点）把剩余烟幕喷完；喷完若需破碎（耐久耗尽/多重射击子球/`shatterOnSettle`）再真正 `burst()`，否则粘附沉默球轻弹恢复重力落地；0.5 秒等待内目标消失则 `stickSilenced=true`，此后 `enterSettledState`/`burst` 的普通【头皮屑】4 参判定恒 false 不再复活触发。
- **BasaltSmokeManager**：`shouldStartDandruffSpray` 保留 3 参并委托新增 4 参（含 `stickSilenced`）；新增 `shouldAnchorStickSmoke`、`shouldDetachAfterSpray`、`syncEmitterPos`；`onStick` 改为返回 `SmokeCloud`。
- **BallStickHelper**：从 `detachFromStick` 抽出 `finishStickForSmokeAnchor` 与 `applyStickDetachImpulse`；`detachFromStick` 顶部优先 `tryAnchorStickSmoke`；`stickTick` 扣耐久后增加 `ball.isDandruffSpraying()` 早退；`stickStrikeInner` 头皮屑分支记录 `max(dandruffStickEndTick, cloud.sprayEndTick)`；保留荧光/透镜/养育/尖啸/熔融等其余粘附词条。
- **BallPhysicsCore**：新增 `dandruffStickEndTick` 字段与复位；新增 `tryAnchorStickSmoke(level, forceBurst)`（含 `pendingBurst = forceBurst || multishotSide || shatterOnSettle`、同步发射原点）；喷射到期分支按 `shouldDetachAfterSpray` 轻弹或进入静止；`enterSettledState` 与 `burst` 改用 4 参并加粘附锚定拦截。
- **测试**：`NetherSmokeAndGlowTest` 新增 `stickSmokeOrderingAndSilenceGate`（4 参沉默拦截、3 参委托、锚定/脱离纯逻辑、源码接线校验）；全量 241 例通过。

## 2.0.0.20 —— 根治【头皮屑】粒子上限失效、原版 12288 拒收幽灵泄漏与多球并发哑火（2026-12-23）

- **三层根因**：MC 26.3 `ParticleGroup` 在 SINGLE_QUADS 队列 12288 起按平方概率静默拒收新粒子且不调用 `remove()`；被拒收/被 `clearParticles()` 清掉的粒子永久滞留 `ACTIVE_PARTICLES` 形成幽灵泄漏并反顶活粒子；2.0.0.19 放行多重射击后 3~9 球并发叠加原版粒子更易冲破 12288。
- **服务端层（BasaltSmokeManager）**：新增 `MAX_BURST_PARTICLES_PER_TICK=240`、`MIN_BURST_PARTICLES_PER_CLOUD=12`；`sprayCountForBurst` 精简为 `clamp(round(radius*5.0*intensityScale),32,120)`（半径 9/强度 1 每 2 刻 45 颗，50 波 2250 颗）；新增纯函数 `scaleBurstCounts(demands,tickBudget,minPerCloud)`；`onServerTick` 先收集本刻满足 `now <= sprayEndTick && (now-sprayStartTick)%2==0` 的云团与需求，统一预算公平分配后发送 S2C 包，保证多球并发每团有烟且单刻总量受控；新增 `isStaleClientParticle` 心跳判定。
- **客户端层（BasaltAshParticle）**：`MAX_ACTIVE_PARTICLES=6000`（距原版 12288 保留 6288+ 余量）、`MAX_SPAWN_PER_CLIENT_TICK=360`；新增 `spawnClientTick/lastTickClientTick/tickedOnce` 心跳字段与 `pruneStaleParticles`（2 刻未 tick 判拒收幽灵、3 刻停滞判残留，暂停 nowTick 不增不误杀，回收时置 `removed=true` 并移出集合）；`spawnBurst` 先清理幽灵、按客户端刻限流 360，逐粒子 FIFO 淘汰最老粒子；保持 0.28~0.44 尺寸、4 帧贴图、随机旋转、lifetime 2400、虚空清理、末 20 刻淡出与推开逻辑不变。
- **测试**：`NetherSmokeAndGlowTest` 新增 `burstBudgetScaleAndStaleHeartbeat`（scaleBurstCounts 空/负/单球/3球零削减/9球比例/32球保底与总量、isStaleClientParticle 各分支含暂停、常量源码校验）并同步旧数值断言；全量 240 例通过。

## 2.0.0.19 —— 修复多重射击子球无法触发【头皮屑】与【唤魔】（2026-12-23）

- **【头皮屑】放行多重射击子球**：`BallPhysicsCore.burst()` 破碎前拦截条件移除 `&& !this.multishotSide`（保留 `&& !this.isPhantomReplay()`），多重射击射出的玄武岩/含头皮屑组合子球同样先锚定原地喷满 5 秒烟幕再碎裂；喷射期不可拾取、破碎时 `!this.multishotSide` 仍阻止掉材料与变形，零刷球漏洞。
- **【唤魔】放行多重射击子球**：`BallPhysicsCore` 命中窃取附魔条件与 `BallStickHelper` 粘附判定均移除 `multishotSide` 限制（保留 phantom 拦截）；新增纯逻辑 `BallEvocation.canAttemptEvocation(hasEvocation, multishotSide, phantomReplay)` 并接入两处调用，多项测试可验证。
- **其余下界新球**：狱火、下界合金【远古】、荧石【照明】+【荧光】本就不拦截 multishotSide，核查确认保持现状。
- **测试**：`NetherSmokeAndGlowTest` 新增 `multishotAllowsDandruffAndEvocation`（多发射击放行/虚影回放拦截的纯逻辑与源码条件校验）；全量 239 例通过。

## 2.0.0.18 —— 【头皮屑】精简单球喷烟量 + FIFO 淘汰防新球哑火（2026-12-23）

- **精简单波喷射量**：`BasaltSmokeManager` 新增纯函数 `sprayCountForBurst(radius, intensityScale) = clamp(round(max(0,radius)*7.5*max(0,intensityScale)), 48, 180)`；`onServerTick` 改为每 2 刻发 1 波（`(now - cloud.sprayStartTick) % 2 == 0`），普通半径 7~11 每波 52~82 颗，粘附增幅后视觉更猛且单波封顶 180，避免单球瞬间占满粒子池导致新球哑火。
- **FIFO 淘汰**：`BasaltAshParticle.ACTIVE_PARTICLES` 由 IdentityHashMap 集合改为 `LinkedHashSet`（严格插入顺序、add/remove/队头淘汰 O(1)）；`MAX_ACTIVE_PARTICLES` 设为 10000；`spawnBurst` 达上限时 `while (size >= MAX) ACTIVE_PARTICLES.iterator().next().remove()` 淘汰最老粒子，保证新球 100% 流畅喷烟；尺寸微调为 `0.28F + random*0.16F`（0.28~0.44 格）。
- **测试**：`NetherSmokeAndGlowTest` 新增 `sprayCountPerWaveSimplifiedAndFifo`（半径9/强度1→68 在 60~75 且 50 波远低于 10000、增幅更高且封顶 180、下限 48、LinkedHashSet/FIFO/0.28 尺寸/每 2 刻发包源码校验）并更新旧断言；全量 238 例通过。

## 2.0.0.17 —— 【头皮屑】修复粒子半空消失（落地再消 + 防原版队列驱逐）（2026-12-23）

- **粒子寿命与淡出**：`BasaltAshParticle` 寿命由 300 刻提升至 2400 刻（2 分钟安全兜底），任何高度（含粘附 32 格大烟幕）都能完整落到地面；阶段二增加虚空防泄漏 `if (y < level.getMinY() - 8) remove()`；移除半空 `progress > 0.85F` 淡出，改为仅寿命最后 20 刻（`age > lifetime - 20`）线性淡出。
- **防粒子池驱逐**：`MAX_ACTIVE_PARTICLES` 提升为 12000；`spawnBurst` 达上限改为硬拦截 `break`，不再概率降采样，避免冲破 MC 原版 16384 粒子池把半空老粒子挤掉。
- **服务端烟幕尾时长**：`BasaltSmokeManager` 新增纯函数 `tailTicksForRadius(radius) = min(2400, max(400, ceil(radius*2/FALL_PER_TICK)+60))`；`SmokeCloud` 构造、`applyStickBoost`、`deflectCloud`（半径增大时）统一使用 `sprayEndTick + tailTicksForRadius(radius)` 更新 `expireTick`，遮挡轮廓陪伴最上方粒子降落到底。
- **测试**：`NetherSmokeAndGlowTest` 新增 `tailTicksForRadiusMatchesRadius`（11 半径≥660、32 半径在 1920~2400、0/-5→400、超大→2400，粒子寿命/上限/虚空/末 20 刻淡出/硬拦截源码校验）并更新旧断言；全量 237 例通过。

## 2.0.0.16 —— 修复【粘附】对【头皮屑】增幅未生效 + 粒子尺寸回调（2026-12-23）

- **粘附增幅修复**：`BasaltSmokeManager.MAX_CLOUD_RADIUS` 放宽至 `32.0D`，新增 `STICK_RADIUS_STEP=2.5D`、`STICK_INTENSITY_STEP=0.30D`、`MAX_INTENSITY_SCALE=2.5D`；`SmokeCloud` 新增 `intensityScale=1.0D`，`emitterPos` 去掉 final（仅 `onStick` 跟随粘附球位置更新，`deflectCloud` 新烟推旧烟仍严禁修改）；新增 `applyStickBoost(cloud, ballPos, now, sprayTicks)`，同步扩半径/强度并更新 emitterPos/cloudCenter/sprayEndTick/topY/expireTick/lastTick；`onStick` 已有同源活跃云团直接增幅，首次粘附 `startSpray` 后紧接再 `applyStickBoost` 一次；喷射计数改为 `clamp(round(radius*26*intensityScale), 180, 520)`，使增幅可见。
- **粒子尺寸回调**：`BasaltAshParticle` 尺寸从 `0.48~0.84` 回调为 `0.26F + random*0.16F`（0.26~0.42 格），保留 4 帧不规则贴图、随机初始旋转、Y 极轴等面积均匀采样与 1.5 秒/格缓降。
- **测试**：`NetherSmokeAndGlowTest` 新增 `stickBoostAccumulatesToCap`（首次粘附 +2.5 半径/+0.30 强度并同步发射原点、连续 50 次累加至 32/2.5 封顶、`deflectCloud` 不改 emitterPos/sprayEndTick/topY）；全量 236 例通过。

## 2.0.0.15 —— 【头皮屑】4 帧不规则火山灰烟雾贴图 + 消除水平过密带（2026-12-23）

- **4 帧贴图切换**：`particles/basalt_ash.json` 改为 `rotation_craft:basalt_ash_0..3`（设计侧新绘 4 张 16×16 不规则烟絮，旧 basalt_ash.png 已删）；生成粒子随机 `sprites.get(random.nextInt(4), 3)`；构造时赋予随机初始旋转 `roll = oRoll = random*2π`，消除视觉重复规律。
- **消除水平过密带**：阶段一撞到地面或实心方块立即终止喷射（`spraying=false` 且速度全部归零），随后进入阶段二缓降/落地消失，不再贴地水平滑行堆积；`spawnBurst` 改以 Y 为极轴的标准等面积三维球面采样（`dy ∈ [-1,1]`、`horiz=sqrt(1-dy²)`、`dx=horiz cosθ`、`dz=horiz sinθ`），`targetDist=radius*random^0.42`，上/下/侧面/内部均匀饱满。
- **密度微调**：`BasaltSmokeManager` 每刻计数改为 `Mth.clamp(round(radius*26), 180, 300)`。
- **测试**：`NetherSmokeAndGlowTest` 新增 `fourFrameTextureAndUniformSphere`（4 帧全部存在且无 generic_0/big_smoke、Y 极轴采样 20 万样本上下半球/赤道带/高纬带比例均衡、源码旋转/采样/撞地终止/密度断言）并更新旧断言；全量 235 例通过。

## 2.0.0.14 —— 【头皮屑】粒子边长×3 + 恢复完整球体喷射 + 消除推开球壳感（2026-12-23）

- **粒子边长×3**：`BasaltAshParticle` 尺寸改为 `0.48F + random*0.36F`（0.48~0.84 格），仍用纯 `minecraft:generic_0` 与原版银灰白雪配色。
- **恢复完整 3D 球体喷射**：`spawnBurst` 移除贴地 `dy<0` 折返逻辑/`nearGround` 检测；阶段一向下粒子碰到地面或竖直受阻时仅 `yd=0` 保留水平速度贴地扩散（水平受阻分量归零），不再提前切阶段二，直至速度衰减完毕或喷满 18 刻后转入 1.5 秒/格缓降。
- **消除推开球壳感**：`BasaltSmokeManager.onServerTick` 删除前 20 刻每 5 刻重复发送 `BasaltSmokePushPayload`，仅保留 `startSpray` 新建烟幕时 1 次推开包；新增纯函数 `softPushShift(dist, affectRadius, baseRand01)`（近处 1.5~3.7 格、远处 0.3~1.0 格、半径外 0，falloff 下限 0.15）；`BasaltAshParticle.pushParticles` 对 `age>=6` 旧粒子按 `shift` 用 `sprayInitialSpeed(shift, DRAG)` 赋初速并切入阶段一，方向在径向归一化基础上叠加 3D ±0.28 随机湍流后重新归一化，不瞬移/不重置寿命。
- **测试**：`NetherSmokeAndGlowTest` 新增 `softPushShiftNoShell`（近多远少、半径外 0、随机钳制、非递增、内圈最小推力>外圈最大推力、源码无 nearGround/sinceStart 校验）并更新旧断言；全量 234 例通过。

## 2.0.0.13 —— 【头皮屑】纯放大火山灰粒子填满区域 + 下降速度改 1.5 秒/格（2026-12-23）

- **粒子贴图回归纯单帧**：`particles/basalt_ash.json` 仅保留 `"minecraft:generic_0"`（移除 big_smoke_0/3/6/9）。
- **纯放大火山灰粒子**：`BasaltAshParticle` 100% 使用 `sprites.first()`；尺寸 `0.16F + random*0.12F`（0.16~0.28 格）；颜色恢复原版玄武岩三角洲银灰雪系（80% `0xB8B0C0~0xDCD7E2`、20% `0x8A8490~0xA29BA8`）；`baseAlpha=0.88~1.0`；保留贴地折返、球心高速喷射、O(1) 活粒子集合、9500 软上限与新球风源放射推开旧粒子逻辑。
- **下降速度双端 1.5 秒/格**：`BasaltSmokeManager.FALL_PER_TICK` 改为 `public static final double = 1.0D / 30.0D`；`BasaltAshParticle` 阶段二 `yd = -1.0D/30.0D`，撞地检测阈值改为 `Math.abs(y-y0) < 1.0D/60.0D`。
- **喷射量**：`BasaltSmokeManager` 每刻喷射计数改为 `Mth.clamp(round(radius*22), 160, 260)`。
- **测试**：`NetherSmokeAndGlowTest` 新增 `smokePureAshAndFallSpeed`（json 仅 generic_0 且不含 big_smoke、FALL_PER_TICK 精确 1/30、粒子源码尺寸/颜色/速度校验）并更新旧 big_smoke 断言；全量 233 例通过。

## 2.0.0.12 —— 【头皮屑】浓烟幕视觉升级 + 彻底解耦喷射原点与空气粒子推开（2026-12-23）

- **烟幕状态解耦**：`SmokeCloud` 拆分固定 `emitterPos`（喷射原点，绝不被新球移动/重置/打断）、`cloudCenter`（遮挡判定中心）、`sprayStartTick`；`startSpray` 对新旧重叠旧烟仅调用 `deflectCloud` 轻推 `cloudCenter` 并小幅扩大 `radius`（上限 24），绝不改 `emitterPos`/`sprayEndTick`/`topY`；`DeflectCloud` 为纯逻辑供单测。
- **风源与脉冲**：推开包改为 `BasaltSmokePushPayload(freshPos, 0,0,0, fresh.radius+4)` 以新球喷射点为风源；新球喷射前 20 刻内每 5 刻额外发轻推脉冲；喷射包一律从 `emitterPos` 发射，密度提升为 `clamp(round(radius*18),130,220)`。
- **浓烟幕双层粒子**：`basalt_ash.json` 改为 5 帧组合（`generic_0` + `big_smoke_0/3/6/9`）；`BasaltAshParticle` 65% 浓密柔雾团（`big_smoke_*`，0.48~0.82 格，`0x9C95A6~0xC6BECF`，baseAlpha 0.56~0.78）、35% 细腻火山灰雪花（`generic_0`，0.08~0.14 格，`0xD0C8D8~0xECE6F2`，baseAlpha 0.90~1.0）；阶段二严格 `yd=-1/60` 摇曳缓降、落地即消、寿命 300、末 15% 基于 baseAlpha 淡出；`spawnBurst` 贴地检测（下方 0.6 格非空气时把向下 dy 折返压平重归一化）。
- **性能与推开**：`ACTIVE_PARTICLES` 改 `Collections.newSetFromMap(new IdentityHashMap<>())`；活粒子软上限 `9500`（超限按比例跳过）；`pushParticles` 以新球风源为原点、跳过 `age<6` 粒子、对半径内旧粒子沿径向施加约 3~5.5 格漂移的脉冲并短暂回阶段一（不瞬移/不重置寿命）。
- **测试**：`NetherSmokeAndGlowTest` 新增 `smokeDeflectPreservesEmitter`（emitterPos/sprayEndTick/topY 不变、仅 cloudCenter/radius 变化、贴图 generic_0+big_smoke、粒子性能护栏源码校验）；全量 232 例通过。

## 2.0.0.11 —— 【头皮屑】火山灰烟幕粒子与喷射动力学全面重做（2026-12-23）

- **贴图改原版火山灰**：`particles/basalt_ash.json` 改为 `"minecraft:generic_0"`（与原版 white_ash/ash 一致），不再使用旧 mod 贴图（本次未改任何 png）。
- **轻量 S2C 网络包**：新增 `network/BasaltSmokeSprayPayload`（x,y,z,radius,count）与 `network/BasaltSmokePushPayload`（旧中心→推动向量+affectRadius），在 `ModNetwork` 注册 `playToClient`；客户端处理经 `client/BasaltSmokeClientBridge`（`@OnlyIn(Dist.CLIENT)`）隔离，专用服务端零客户端类加载。
- **粒子外观与动力学重做**：`BasaltAshParticle` 尺寸 `0.055~0.10`；颜色 80% 柔和银灰白雪 `0xB8B0C0~0xDCD7E2`、20% 柔和浅灰 `0x8A8490~0xA29BA8`；生成于球心 0.2 格微球内、等面积球面方向、`targetDist=radius*cbrt(rand)`；阶段一初速 `sprayInitialSpeed(targetDist,0.84)`、每刻阻尼 0.84、`hasPhysics=true`、速度²<0.015² 或满 18 刻或碰撞切阶段二；阶段二严格 `yd=-1/60`（3 秒/格）+ `xd/zd` 摇曳 0.008、落地/受阻移除、寿命 300 刻末 15% 淡出；维护 `ACTIVE_PARTICLES`，`remove()`/切换维度清理；`pushParticles` 对旧烟幕范围内活粒子施加向外脉冲并短暂切回喷射态；提供 `spawnBurst` 静态入口并缓存 SpriteSet。
- **服务端烟幕升级**：`BasaltSmokeManager.sprayInitialSpeed` 纯逻辑；喷射期间每刻用 `PacketDistributor.sendToPlayersNear(...,64,...)` 发送喷射包（`count=clamp(round(radius*8),50,110)`）替代旧 `sendParticles`；喷射开始及每 10 刻播放 `FIRE_EXTINGUISH`（音量 0.12F、音调 1.6F）；新烟推开旧烟时发送 `BasaltSmokePushPayload`。
- **测试**：`NetherSmokeAndGlowTest` 新增 `smokeSpraySpeedAndTexture`（drag=0.84 等比级数总行程=targetDist 误差<1e-4、`minecraft:generic_0`、payload 注册与客户端桥接校验）；全量 231 例通过。

## 2.0.0.10 —— 修复 hasTrait 漏映射【头皮屑】【荧光】+ 同步喷射状态 + 荧石球明黄色拖尾（2026-12-23）

- **根因修复**：`BallPhysicsCore.hasTrait(...)` 补全 `TRAIT_DANDRUFF → FLAG_DANDRUFF`、`TRAIT_FLUORESCENCE → FLAG_FLUORESCENCE`，并将映射逻辑抽到纯逻辑类 `BallTraitMapping`（`BallPhysicsCore.hasTrait` 改为 `public static` 委托），`ownedTraits()`/`traitFired` 不再永远扫不到这两条，【头皮屑】破碎/静止前拦截与【荧光】正常激活。
- **喷射状态同步**：`BallPhysicsCore` 新增同步数据 `DANDRUFF_SPRAYING`（`defineSynchedData` 默认 false），提供 `isDandruffSpraying()/setDandruffSpraying(boolean)`，所有启动/结束喷射处改为同步写入；客户端喷射期间使用同步状态冻结、不走客户端 `onHit`/拾取判断。
- **荧石球拖尾**：`redstoneTrailTick()` 增加静止即停发（`if (this.isSettled()) return;`）；新增 `illuminateTrailColor(boolean hasFluorescence, int tint)` 纯逻辑（Core 保留 public static 委托至 `BallIlluminate`）：带【荧光】的球/组合球为明黄色系 `0xFFEE22/0xFFF244/0xFFE010`，其余红石保持红色系 `0xFF2020/0xFF4020/0xE01010`。
- **防漏测试**：`NetherSmokeAndGlowTest` 新增 `hasTraitMapping`（【头皮屑】【荧光】与既有 LOOSE/EVOCATION/ILLUMINATE/MONEY 映射回归 + Core public static 委托校验）与 `illuminateTrailColors`（明黄/红两套颜色与越界 tint），并修正 2.0.0.9 状态机测试的同步字段名；全量 230 例通过。

## 2.0.0.9 —— 【头皮屑】喷射烟幕统一设在静止与破碎前（状态机改造）（2026-12-23）

- **状态字段**：`BallPhysicsCore` 新增 `dandruffPendingBurst`（false=喷完静止 / true=喷完真正破碎）与 `dandruffAnchorPos`（喷射锚定位置），`resetThrowTraitFlags` 同步重置。
- **破碎前拦截**：`burst()` 顶部（尖刺/音效/掉落/discard 之前）：喷射中且未到结束刻直接 return；首次触发 `FLAG_DANDRUFF && TRAIT_DANDRUFF && !isPhantomReplay && !multishotSide` 时置 `dandruffTriggered/dandruffSpraying/dandruffPendingBurst=true`、记录锚点与 `sprayEndTick`、清零速度/滚动、`setNoGravity(true)`、启动烟幕并 return 暂缓破碎。
- **静止前拦截**：`enterSettledState` 对称启动喷射（`dandruffPendingBurst=false`、记录锚点、`setNoGravity(true)`），暂缓 `setSettled(true)`。
- **喷射期间锚定物理**：`tick()` 顶部（`super.tick()` 前）以 `BasaltSmokeManager.sprayAction` 纯状态机驱动：喷射中持续 `setPos(anchor)`、速度归零、`tickCount++`、维持荧光光源并直接 return（不执行常规物理/碰撞）；到期后清空喷射/锚点、恢复重力，`pendingBurst` 为真则立即 `burst()`，否则 `enterSettledState(null)` 正式静止。
- **防重复碰撞与拾取**：`onHit` 顶部、`interact` 右键捡起与 `playerTouch` 在 `dandruffSpraying` 期间直接返回，喷射破碎前 5 秒无法被碰撞触发或白嫖拾取。
- **纯逻辑与测试**：`BasaltSmokeManager` 新增 `SprayAction`（NONE/HOLD/SETTLE/BURST）、`sprayAction(...)` 与 `shouldStartDandruffSpray(...)`；`NetherSmokeAndGlowTest` 新增 `dandruffStateMachine` 验证静止前/破碎前拦截、喷满 5 秒转移与单趟仅触发一次；全量 228 例通过。

## 2.0.0.8 —— 补齐玄武岩球与荧石球的球标签 + 防漏单测护栏（2026-12-23）

- **标签补齐**：`data/rotation_craft/tags/item/balls.json` 与 `balls/solid.json` 末尾追加 `rotation_craft:basalt_ball`、`rotation_craft:glowstone_ball`（2.0.0.7 实际漏写），被 `cuttable.json` 引用后切石机与 JEI 自动识别。
- **测试护栏**：`NetherSmokeAndGlowTest` 新增 `ballTagsCoverNewBalls`，直接读取两份标签并断言 `hellfire_ball`、`magic_quartz_ball`、`netherite_ball`、`basalt_ball`、`glowstone_ball` 全部同时存在。
- **结果**：全量 227 例通过，构建部署 2.0.0.8。

## 2.0.0.7 —— 魔法石英附魔去重 + 数值调整 + 照明静止失效 + 玄武岩球【头皮屑】& 荧石球【荧光】（2026-12-23）

- **附魔书 Tooltip 去重**：`BallEvocation.appendBookTooltip` 删除手动遍历 `STORED_ENCHANTMENTS` 的循环，仅保留 `evocation.book_hint` 提示行（原版 `ItemStack.addDetailsToTooltip` 已自动渲染储存附魔）；组合球继承 `BallItem` 同享去重。
- **数值与狱火球**：圆石5 / 铁6 / 钻石8 / 下界合金11 / 铜6 / 滴水石4 / 回响25；狱火球移除 `FLAG_LOOSE`（去【松散】）。
- **照明静止失效与染色到期**：`BallPhysicsCore` 主 tick 的【照明】条件增加 `&& !this.isSettled()`；新增 `ModAttachments.ILLUMINATE_EXPIRE_TICK`（long，服务端内部），`BallIlluminate.tick` 每刻在区域内记录 `gameTime + illuminateGlowTicks()`；`onEntityTickPost` 通过纯函数 `shouldClearIlluminateColor` 在未发光或到期（即使 `GLOWING` 仍存在）时把 `ILLUMINATE_COLOR` 归零；效果移除/到期也清到期刻。
- **新球与特性**：`ModItems` 新增 `BASALT_BALL` / `GLOWSTONE_BALL`；`BallBehavior` 新增 `FLAG_DANDRUFF = 1<<16`、`FLAG_FLUORESCENCE = 1<<17` 及 `hasDandruff()/hasFluorescence()`，玄武岩球（伤害4/重量6/弹性3/蓄力5/稀有14/无坚固【头皮屑】/BASALT 音）、荧石球（伤害1/坚固20/重量5/弹性3/蓄力3/稀有10/【照明】【荧光】/GLASS 音）；`BallChanceTrait` 新增 `DANDRUFF`/`FLUORESCENCE`（1<<24/25）并纳入 `PER_THROW`；`BallPhysicsCore` 新增 `TRAIT_DANDRUFF`/`TRAIT_FLUORESCENCE` 映射；切球索引追加 24 玄武岩 / 25 荧石，`BallFragments` 与 `Ball3DModels.KEYS` 同步；`BallTooltip` 头皮屑三参（带 desc.dandruff）、荧光两参（无 Shift 描述）。
- **全链路资源**：新增两颗球的配方（十字 `45682`：玄武岩/荧石粉各 4 边+1 中心）、`balls` 与 `balls/solid` 标签、物品/模型/3D(q1-q4)/弩/流星锤/半球/四分片/组合分片 `24..25` 全部 JSON；`ball_half/ball_quarter/combo_ball`（8 处分发）追加 24/25，`flail.json` 与 `crossbow.json` 追加 basalt/glowstone；中英语言新增 4 个名称键 + 头皮屑/荧光词条键（无 desc.fluorescence）。所有贴图沿用设计侧已落盘 png，未改动任何 png。
- **【头皮屑】火山灰烟幕**：新增 `ModParticles.BASALT_ASH` + `particles/basalt_ash.json` + 客户端 `BasaltAshParticle`（3 秒/格匀速下降 `-1/60`、无重力、水平快速阻尼、实体碰撞立即移除、寿命300、末20%淡出）；`RotationCraftClientModBus` 注册 provider；新增 `BasaltSmokeManager`：烟幕半径 7~11 随机、喷射 100 刻、顶部遮挡面喷射后按 1/60 下降、重叠推开/扩半径（上限 24、单维上限 32 团）、每刻 24~40 颗粒子、纯几何 `isBlockedByCloud`；监听 `LivingChangeTargetEvent` 阻断被烟幕挡住的仇恨变更，每 5 刻扫描烟幕内/视线被挡的 `Mob` 清除 `getTarget`/`ATTACK_TARGET`/`NeutralMob` 愤怒；`BallPhysicsCore` 在 `enterSettledState` 首次触发原地喷射并悬停至喷射结束才静止，`burst()` 未触发时原地起独立烟幕；`BallStickHelper` 每次粘附叠加喷射/半径/延时。
- **【荧光】动态光源 + 持续普通发光**：新增 `BallLightManager`：仅替换空气或静态水源为 15 级 `Blocks.LIGHT`（绝不覆盖实体方块），球移动/破碎/拾取/移除/维度卸载立即还原旧状态，每 10 刻兜底清理；`BallPhysicsCore.tick()` 在 `!isTough()` 早退前调用，每 5 刻对半径 `fluorescenceGlowRadius=5` 内活体（排除 owner）施加 `GLOWING`（`fluorescenceGlowTicks=100`），不触碰 `ILLUMINATE_COLOR`；`BallStickHelper` 粘附时同样刷新光源与发光。
- **配置**：`Config` 新增 `basaltSmokeMinRadius=7.0`、`basaltSmokeMaxRadius=11.0`、`basaltSmokeSprayTicks=100`、`fluorescenceGlowRadius=5.0`、`fluorescenceGlowTicks=100`。
- **测试**：新增 `NetherSmokeAndGlowTest`（烟幕几何遮挡/7 球伤害与新球属性/特性与 Tooltip/照明到期/接入与配置校验）并适配旧索引测试，全量 226 例通过。

## 2.0.0.6 —— 【融化】上限单独放行 + 方块火焰粒子修复 + 重写【远古】斩杀消散粒子（2026-12-23）

- **【融化】上限放行**：`BallHeatHelper.ballMaxHeat/clampBallHeat` 新增 4 参 meltThreshold 重载（旧 3 参委托 meltThreshold=0）：带【狱火X】仍优先锁死 X；其他球基础上限 `heatLivingMax`，带【融化】阈值（如冰球【融化500】）单独放行至 `max(实体上限, meltThreshold)`；`BallPhysicsCore.maxHeat()` 传入 `p.meltThreshold()`。
- **方块火焰粒子修复**：粒子调度与传导步长 dt 解耦（每 5 刻独立执行）；预算改为 48 包；轮转起点 `(gameTime/5) % total`；火焰优先两趟环形扫描（先 `heat >= heatScalding` 火焰，再用 `5.0F <= heat < heatScalding` 烟雾补位），仅真正发送时计预算、跳过地下/低温不占额度；上方遮挡判定改为 `!isSolidRender()`（草/花/雪片/铁轨下方可正常冒火）。
- **【远古】斩杀消散粒子重写**：新增双端安全 `ModParticles` 注册 `ANCIENT_PIXEL`（`SimpleParticleType(false)`）并在 `RotationCraft` 构造注册；新增 `assets/rotation_craft/particles/ancient_pixel.json` 与客户端 `AncientPixelParticle`（SingleQuadParticle，1 像素 0.032 / 2 像素 0.058 锐利方块、真实取色、hasPhysics=false、gravity=0、向上加速 0.014 上限 0.42、水平阻尼 0.96、寿命 14~26、前 60% 不透明后 40% 淡出缩小、低亮下限）；`RotationCraftClientModBus` 通过 `RegisterParticleProvidersEvent.registerSpriteSet` 注册 provider。
- **`AncientExecutionClientFx` 重写**：移除 DustParticleOptions；全图遍历贴图（alpha<=128 过滤，ARGB.red/green/blue 取色）缓存 `PALETTE_CACHE`，读不到资源时回退 `DynamicTexture.getPixels()`；资源包重载在 `RotationCraftClient` 清空色板缓存；每刻按碰撞箱体积生成 10~28（普通人型约 14）个彩色像素粒子；维护上一刻处决实体快照，死亡/移除时额外爆发 60~90 个冲天消散粒子。
- **测试**：`HeatConductionTest` 新增融化上限用例（冰球 500 可累积到 500、普通球 200、狱火+冰球锁 50、负值归零、兼容重载），全量 221 例通过。

## 2.0.0.5 —— 球热量上限锁定（狱火球锁 X / 其他球与实体同上限）（2026-12-23）

- **纯逻辑上限**：`BallHeatHelper.ballMaxHeat(hasHellfire, hellfireValue, entityMaxHeat)` 与 `clampBallHeat(...)` —— 带【狱火X】的球上限锁死 X（完整狱火球【狱火50】=50.0F），其他球上限 = `Config.heatLivingMax()`（默认 200.0F），负值钳制回 0。
- **全部写入口封顶**：`BallPhysicsCore` 新增 `maxHeat()`；`setHeatValue` 用 `min(heat, maxHeat())` 并保持 ≥0；`addHeat`/`addConductedHeat` 用 `Math.min(maxHeat(), heat + amount)`；`resetThrowTraitFlags`、`setItem`、`readAdditionalSaveData`（含旧存档 `rc_heat`）在保底 `hellfireInitialHeat` 后同样经 `maxHeat()` 封顶，狱火球精准锁死在 X，普通球无法突破 200。
- **测试**：`HeatConductionTest` 新增上限锁定用例（狱火50、组合【狱火25】、普通200、负值归零、叠加不超限），全量 220 例通过。

## 2.0.0.4 —— 热量传导系统性能优化 + 狱火球长期恒温热源（2026-12-23）

- **方块热循环零实体查询**：`BallHeatHandler.onServerTick` 改为纯方块 6 邻居传导快路径（预创建 `MutableBlockPos`、`Long2FloatOpenHashMap` blockDeltas、6 元素原始数组、`level.isRaining()` 不下雨短路、5 参 `heatMediumOf` 重载、`clearCache` 同步清 `CONDUCT_MEDIUM_CACHE`）；删除 `scaldPlayersStandingOnHotBlocks` 全热方块实体查询，烫脚与方块→实体导热反转到 `onEntityTick`/`conductBallHeat` 的实体侧，按 `isNearHotChunk` O(1) 索引决定是否进入。
- **热区块索引与防雪崩**：`ProspectingHeatData` 维护 `Long2IntOpenHashMap chunkCounts`（新增/移除/反序列化重建，`isNearHotChunk` 查 3×3 区块），`MAX_ENTRIES` 降至 2048；`setHeatAndClean`/`addConductedHeat`/`applyConductedDeltaRaw` 满表拒绝新建，仅 `addHeat` 允许直接遍历 `entries` 淘汰最旧（移除全表 HashMap 拷贝）；`BallHeatConduction` 新增 `MIN_LIVE_HEAT=0.5`、`MIN_SPREAD_SOURCE_HEAT=2.0`、`MIN_SPREAD_DIFF=1.0`、低热归零、向 0 热冷邻居扩散门槛、封闭同温石头兜底冷却、`blockStepTicks`（≤256→2、≤1024→4、否则 10）与 `computeBlockSixFaceStep` 零分配快路径。
- **弹性步长**：方块按活跃数自适应 dt（仅 `gameTime % dt == 0` 步进、速率按 dt 放大）；实体与球固定 dt=4（`tickCount % 4 == 0`），每秒散热速率与 dt=1 一致；实体邻居紧贴查询合并为单次 `getEntities(self, bb.inflate(SHELL), ...)` 并按中心相对位置归面。
- **粒子预算**：方块粒子仅 `heat >= 5.0`、仅上方一格为空气时发射、每 5 刻、`MAX_BLOCK_PARTICLES_PER_BURST=32` 按步长抽样硬上限。
- **狱火球恒温热源**：`BallPhysicsCore.setItem`/`resetThrowTraitFlags` 按 `hellfireInitialHeat` 保底为 `hellfireThreshold`（完整狱火球 50.0F、组合球【狱火X】为 X），`addAdditionalSaveData`/`readAdditionalSaveData` 持久化 `rc_heat`（读取后同样保底）；`BallHeatConduction` 新增 5 参 `computeSixFaceStep(..., preserveSelfHeat, faces)`（环境散失全 0、自身热量不因导热减少但照常向更冷目标输热）；`conductBallHeat` 对 `hasHellfire()` 启用 preserveSelfHeat，仅非恒温球写回扣减自身热量；外部 `setHeatValue`/`tryClearHeat` 仍可用。
- **测试**：`HeatConductionTest` 新增 6 例（dt=1/2/4/10 每秒同速率与守恒收敛、MIN 常量与防雪崩门槛、地下封闭冷却、blockStepTicks 分档、preserveSelfHeat 恒温 50 与目标单调收敛不反超、初始热量 50/X），全量 219 例通过。

## 2.0.0.3 —— 狱火球合并 + 热量传导系统重写（2026-12-23）

- **狱火球合并**：移除 `netherrack_ball` / `magma_ball`，新增 `hellfire_ball`（伤害5/坚固20/重量6/弹性2/蓄力3/稀有16/【松散】/【狱火50】/SoundType.STONE）；配方改为 `["MNM","NMN","MNM"]`（岩浆块 M + 下界岩 N，产出 1）；切球索引前移至 24 颗（21 狱火 / 22 魔法石英 / 23 下界合金），`BallFragments.sources/SHORT_NAME/SHORT_ID`、`Ball3DModels.KEYS` 同步，删除 24 号切片/组合分片与全部 netherrack/magma JSON，重建 hellfire 整套物品/模型/3D/弩/流星锤/分片/组合分发与语言；移除 `FLAG_HIGH_HEAT`、`hasHighHeat`、`BallChanceTrait.HIGH_HEAT`、`TRAIT_HIGH_HEAT` 及全部高热分支与旧配置 `highHeatTransferAmount`。
- **【狱火X】数值类词条**：`Fragment.scaled` 均分、`plus` 相加、`floor` 向下取整、`withThresholds` 保留 out.hellfire、`combineQuad` 份数≥1 取 floor 和、`comboProfileRaw` 写回；命中实体/方块每趟一次 `shouldTriggerHellfireOnHit` → 置 `hellfireIgnited = true` 后 `triggerHellfireSplash(level, ball, X)` 向半径 5 格球形内全实体与非空气方块注入 X 热量（球/生物/其它实体与方块保护检查齐全）+ 熔岩泼洒粒子（LAVA/FALLING_LAVA/FLAME）与 BLAZE_SHOOT；删除旧“热量满阈值/静止满阈值”触发与 `igniteHellfire`；`Config` 删除 `hellfireHeatTransferAmount` 只留 `hellfireIgniteRadius=5.0`；【狱火】不再阻止外部导热/引雷清零（`tryClearHeat` 去拦截），仅在球自身 `canNaturalDecay=false` 时禁止空气/水/雨自然散失。
- **热量系统重写**：新增纯逻辑 `BallHeatConduction`（介质倍率 AIR1/RAIN5/WATER20/DIRT5/STONE10/METAL50/OTHER2；实体导热 5+5×金属甲件数；热量只能从高到低；能量守恒；加热钳制；多步单调收敛；0 热量不开启散热）；`ProspectingHeatData` 新增 `isEmpty/snapshot/addConductedHeat/setHeatAndClean/contains/lastHeatedTickAt/heaterAt`；`BallProspecting` 新增 `countMetalArmorOnly/heatMediumOf`（独立缓存）；`BallHeatHandler` 重写为每刻六面薄壳（0.05 格）传导：玩家/生物/非生物实体、球实体（`ballHeatTick` 经 `conductBallHeat`）、世界方块（双缓冲写回、方块上限、矿石爆破、粒子与烫脚保留），移除旧 1 秒宽限后 0.2 衰减与 5 刻 settle 逻辑；`BallPhysicsCore` 新增 `lastHeatedTick`、`addConductedHeat`（不刷新宽限期），`addHeat` 刷新，`setHeatValue` 钳制>=0并复位引雷边沿，`tryClearHeat` 直接清零复位边沿；`BallHeatHelper.checkExternalHeatThresholds` 供传导/爆发即时结算融化/引雷（不触旧静止狱火）。
- **测试**：更新 `NetherBallsLogicTest`、新增 `HeatConductionTest`（7 例覆盖空气/雨/介质/实体倍率/高到低/守恒收敛/狱火不自然散失/0 热量），全量 213 例通过。

## 2.0.0.2 —— 【狱火100】热量爆发改版 + 5 条下界词条粘附适配与非生物/球实体粘附修复（2026-12-23）

- **【狱火】爆发改版**：狱岩球 `.withHellfire(100)`（Tooltip 自动显示【狱火100】）；保留「热量永不降低」守卫（`canApplyHeatChange` / `tryClearHeat`）与单次触发逻辑。`Config` 移除 `hellfireIgniteTicks`，新增 `hellfireHeatTransferAmount`（默认 150.0，0~1000），`hellfireIgniteRadius` 保持 5.0 并更新注释。`BallHeatHelper.igniteHellfire` 重写：半径 5 格球形范围内所有实体（球实体 `addHeat(150)` + 立即 `checkExternalHeatThresholds`、生物遵守 PVP 保护、其它非生物实体同样加 `PROSPECTING_HEAT`/`LAST_HEATED_TICK`/点燃）与非空气方块（球形筛选 + 区块加载 + 保护检查后 `ProspectingHeatData.addHeat(..., 150, ...)`）注入 150 热量，保留 FLAME/LAVA 粒子与火焰音效；所有调用点先置 `hellfireIgnited = true` 防多球链式递归。
- **粘附修复**：`BallStickHelper.stickTick` 允许非生物实体/球实体目标存活时持续贴附（仅判 `target == null || !isAlive || isRemoved`）。
- **5 条下界词条粘附适配**：`stickStrikeInner` 生物分支新增【远古N】（伤害命中后 `AncientExecutionTracker.onAncientHit`）、【高热】（无视落地条件加 50 热 + 点燃）、【唤魔】（`BallEvocation.tryStealEnchantment` 成功即 return）；非生物/球实体目标新增【高热】传热（球走 `addHeat` + 阈值结算，其它加附件热量）；方块粘附新增【高热】方块加热（保护检查 + `ProspectingHeatData`）；C 段新增【狱火】每刻强制 `igniteHellfire`（先置位防递归）；【耐热】被动生效注释标注。
- **测试**：`NetherBallsLogicTest` 新增 2.0.0.2 断言（狱火100/旧50清理/配置150/守卫保留/链式先置位/粘附存活判定/5 词条适配），全量 211 例通过。

## 2.0.0.1 —— Tooltip 精简与【远古】局部染红、【高热】全实体传热、组合球分片模型补齐（2026-12-23）

- **Tooltip 清理**：【狱火】【高热】【唤魔】不再显示多余 Shift 说明（仅保留常显词条行）；【耐热】保留 `真（合）金不怕火炼` Shift 描述；【远古】改为单行文本，仅 `远古（0:15）` 由 `effectWithDuration` 局部染红，删除拆行 warningLine、整行 RED 与额外 detailLine；中英语言删除 5 个不再使用的键并改写 `entry.ancient` 为 `%1$s / %2$s` 单行格式。
- **【高热】全实体传热**：`BallHeatHelper.checkExternalHeatThresholds` 供外部热源加热球后立刻结算融化/引雷/狱火阈值（静止球亦可触发）；`BallPhysicsCore.onHitEntity` 在 hurtServer 之前对任意实体传热 —— 命中球实体走 `addHeat` + 立即阈值结算，命中生物保留 PVP 保护，命中非生物实体（矿车/船/盔甲架等）同样写入 PROSPECTING_HEAT + LAST_HEATED_TICK 并超过点燃阈值续燃。
- **组合球切片模型**：新增 16 个 `combo_piece_21..24_{1..4}.json`（分别映射 netherrack/magma/magic_quartz/netherite 的 quarter 贴图）；`items/combo_ball.json` 的 gui 与 fallback 共 8 处 combo_slot select 全部补齐 when 21..24 分发。
- **测试**：`NetherBallsLogicTest` 新增外部热源阈值结算（含耐热免疫融化/狱火单次引雷）；`BallTooltipTest` 新增 Tooltip 规则/语言键与组合球分片模型/8 处下发覆盖测试；全量 210 例通过。

## 2.0.0.0 —— 下界维度篇：4 颗新球、5 条新词条、【远古】药水与处决、【引雷】边沿单次触发（2026-12-23）

- **新球（4 颗）**：狱岩球【松散】【狱火50】、熔岩球【松散】【高热】、魔法石英球【魔法】【唤魔】、下界合金球（fireResistant）【穿甲】【耐热】【远古50】；物品注册、配方、切球来源（下标 21..24）、短名/半成品/弩/流星锤/3D 模型、标签与双语语言全部接入；创造栏与 JEI 自动展示。
- **词条模型**：BallProfile 新增 `FLAG_HIGH_HEAT / FLAG_EVOCATION / FLAG_HEAT_RESISTANT` 与 `hellfireThreshold / ancientThreshold` 字段及 helper；BallFragments 全链路透传（阈值切开不缩放、组合取最高；耐热通过 flags 组合 100% 生效且不进 PER_THROW）；BallChanceTrait 新增 HIGH_HEAT / EVOCATION；BallTooltip 补齐 5 条新词条常显与 Shift 描述。
- **【狱火】+【引雷】改造**：BallPhysicsCore 统一 addHeat/tryClearHeat/setHeatValue，带【狱火】拒绝任何降热（含引雷清零）；引雷改为 `shouldTriggerThunder` 满热边沿单次触发，无狱火清零后可再劈、有狱火整趟只劈一次；【狱火】满热冒火焰粒子，命中实体/方块或静止时单次点燃半径 5 格（豁免投掷者、遵守 PVP 保护）。
- **【高热】**：未落地命中实体/方块直接传递 50 热量（实体受 heatLivingMax 封顶，方块经 ProspectingHeatData 加热）；触地那一刻（dir==UP / onGround / settled）仍先加温再置 hasTouchedGround；熔岩粒子持续散发。
- **【唤魔】**：新增 BallEvocation —— 附魔书态判定、`BallAmmo.isBall` 首行拦截（不可手扔/弩/球堆/切石机/流星锤/发射器），BallItem.isFoil 与附魔书 tooltip，命中概率窃取 1 条附魔并生成附魔书态掉落物；BallAnvilHandler 新增附魔书态按原版规则合并（canEnchant、互斥、同级未满 +1）。
- **【耐热】+【远古】**：火/岩浆伤害免疫（球实体 fireImmune + hurtServer、BallHeatHelper 跳过融化、ItemEntity 掉落物经 EntityInvulnerabilityCheckEvent 防火）；ModEffects 注册 AncientEffect（负面，伤害最终 +level%），新增自定义伤害类型 ancient_execution 及其 bypass 标签与中英死亡文本；AncientExecutionTracker 命中赋予/升级【远古】，达到阈值触发永久每秒流失 10% 初始最大生命值处决（附件持久化 + 唯一属性修饰符 + 最后一滴血真伤斩杀/兜底死亡，死亡与重生清理）；客户端 AncientExecutionClientFx 生成纹理取样消散尘埃粒子。
- **配置**：hellfireIgniteRadius=5.0 / hellfireIgniteTicks=100 / highHeatTransferAmount=50.0 / evocationStealChance=0.02 / ancientDurationTicks=300 / ancientDrainPercentPerSec=0.10。
- **测试**：新增 NetherBallsLogicTest（狱火/引雷/高热/唤魔/耐热/远古/碎片透传），全量 207 例通过。

## 2.0.1.20 —— 【沉重】反向回收严格按落地顺序依次拖拽（2026-12-26）

- 新增严格单调落地序号 `heavyLandOrder`（NBT `rc_heavy_land_order`，重载同步序号下限）；落地顶面、落定与普通沉重球回归时盖章，锤头重新发射清零。
- 新增 `ServerTickEvent.Post` 每主人每刻唯一胜出者调度器：手动流星锤优先，其次按最早落地序号，再按 UUID 稳定决胜；普通回归、磁引手环与锤头收链统一提交请求，交付/收锤释放胜出者。
- 磁引手环选球改为优先最早落地的沉重球，按同一调度器拖拽；补充优先级排序与源码契约测试，更新 Wiki。

## 2.0.1.19 —— 【沉重】反向回收改为服务端强制拖拽（2026-12-26）

- `pullEntityTowardHeavyTarget` 改为服务端 `ServerPlayer.connection.teleport(PositionMoveRotation, Relative.ROTATION)` / 非玩家直接 setPos 的步进强制拖拽，允许穿墙且保持 `noPhysics=false`。
- 移除旧免摔伤保护与 `onLivingFall`；向下拖拽累计 `fallDistance`，调用 `applyEffectsFromBlocks` 触发沿途危险方块，沿眼睛高度采样窒息方块并 `hurtServer(inWall)`。
- 保留锤头砸地原版重锤同款 `applyMaceLikeFallMitigation`；补充强制步进源码与数学单元测试。

## 2.0.1.18 —— 沉重球添加【穿透20】（2026-12-26）

- `BallBehavior` 的沉重球注册链追加 `.withPenetration(20)`，手掷/弩射/流星锤/球筒与组合球均分、Tooltip 自动兼容。
- 补充沉重球穿透 20 与半/四分之一组合均分（10 / 5）单元测试，并同步双目录 Wiki 词条表。

## 2.0.1.17 —— 【践踏】半倍重锤坠落增伤与锤头砸地重锤式摔落减伤（2026-12-26）

- `BallTrampleHelper` 新增原版重锤分段的一半增伤公式（`trampleMaceDamageRatio` 默认 0.5）；追踪球与主人最大有效下落距离，直接命中实体与落地冲击波均追加增伤，坠落超过 5 格触发重砸音效。
- 【践踏】撞地触发从死代码 `onHitBlock` 移入 `BallPhysicsCore.onHit` 的 BLOCK 分支（顶部命中、非静止/滚动，减速与反弹前以瞬时冲击伤害触发），`setSettled(true)` 保留兜底。
- 锤头砸地且主人坠落 > 1.5 格时按原版重锤流程刹停 Y 速度、设置忽略当前冲量摔伤、同步速度与额外落地粒子并重置摔落距离；移除所有球无条件免摔伤的旧逻辑。
- 补充坠落增伤分段、下落距离与源码契约单元测试。

## 2.0.1.16 —— 修复践踏空中初始蓄力入口并翻倍沉重反向回收速度（2026-12-26）

- 【践踏】初始蓄力缓存按客户端/服务端隔离并处理玩家离线清理；扫描改用无碰撞形状（不被草/花/火把/地毯截断）；补齐球堆、流星锤与单球入口，FlailItem.use 双端捕获。
- 首次撞击方块顶面时以瞬时冲击伤害触发践踏并记录已触发，粘附判定也联动触发；使用结束兜底清理残留蓄力缓存。
- 沉重反向回收速度统一乘 2.0（新配置 `heavyPullSpeedMultiplier`），`heavyPullMaxSpeed` 默认由 1.8 提至 3.6，测试服旧 TOML 同步更新。

## 2.0.1.15 —— 修复【沉重】牵引速度同步（syncVelocity）与抬升/锤头重力（2026-12-26）

- `BallTrampleHelper` 新增统一 `pullEntityTowardHeavyTarget` 与纯向量 `computeHeavyPullVelocity`：方向改为脚底指向目标、离地/撞墙时抬升、写入 `Entity.syncVelocity = true` 与 `needsSync = true`；【践踏】击飞同步补上 `syncVelocity`。
- 沉重锤头收链改用统一牵引并同步线长，同时补回 RETURNING 分支的自身重力、空气阻力、方块碰撞与落地阻尼。
- 磁引手环改用统一牵引并在贴近时交付；普通沉重球回归反转移到 `homingBack` 之前，保持球本体正常重力/碰撞并保留扣耐久、速度缩放与超时逻辑。
- 补充牵引向量单元测试与源码契约断言。

## 2.0.1.14 —— 新增沉重球（践踏/沉重）与流星锤绳长基础数值化（2026-12-26）

- 新增 `rotation_craft:heavy_ball`：伤害 5、耐久 600、重量 7、弹性 0、蓄力 20、稀有度 0、流星锤绳长 60；【践踏】滞空每 4 格空气增加 1 级初始蓄力，落地范围伤害/击飞/地表粒子/重砸音效；【沉重】为唯一特性，不继承组合球。
- 球自动回归、磁引手环主动吸引、流星锤收链对【沉重】方向反转（改为牵引玩家），并加 5 秒免摔伤保护。
- 流星锤绳长纳入 `BallProfile` 基础数值与组合球均值向上取整（30/45/38/53/60）；修复锤头搜索半径、登录清理半径、客户端同步绳长、读档持久化与尖啸阈值 3 处超 30 格暗雷。
- 同步双目录 Wiki 与沉重球资源/模型/标签/配方。

## 2.0.1.12 —— 修复流星锤与联装球筒合成表拒绝堆叠材料（2026-12-26）

- `FlailRecipe` 的 `ballOrNull` 与 `chainOrNull` 去掉 `stack.getCount() != 1` 限制：堆叠的铁链或满耐久球放入合成格均可合成，工作台每次仍只消耗 1 个。
- `BallTubeUpgradeRecipe.matchPattern` 去掉 `stack.getCount() != 1` 限制：联装球筒升级时 5 号位堆叠拴绳（`minecraft:lead`）也可合成，单次与 Shift 批量合成均安全。
- 新增 `StackedRecipeInputContractTest` 源码契约断言。

## 2.0.1.11 —— 修复组合球流星锤 3D 锤头实体与物品图标渲染异常（2026-12-25）

- `Ball3DModels` 新增共享 `comboQuadrantKeys`（含 `COMBO_SOURCES` 兜底），`BallRenderer` 改为复用。
- `FlailHeadRenderState`/`FlailHeadRenderer` 接入组合球四象限 3D 两趟渲染（实心→半透明），无可用模型时才退回原版 2D；【潮涌】水纹与 3D 锁链照常提交。
- 新增 `FlailComboSpecialRenderer`：把组合球四象限合成后按 10×10 球头区域重采样并叠铁链层，提供值语义渲染键、LRU 动态纹理缓存与资源重载清理；`RotationCraftClient` 注册 `rotation_craft:flail_combo`，`items/flail.json` 在 bare 与普通分支补充 `combo_ball` 特例。
- 新增 `FlailComboRenderTest` 覆盖 26 球象限模型/铁链资源、像素映射边界与源码契约测试。

## 2.0.1.10 —— 彻底修复【封印】对生物压制失效（2026-12-25）

- `BallExtraTraits` 扩展封印清除：清 `setLastHurtByMob`、攻击态、拉弓/拉弩等使用物品、中立怒气、苦力怕膨胀、烈焰人蓄火与 Brain `ATTACK_TARGET`/`ANGRY_AT`；新增 `EntityTickEvent.Pre`、`LivingChangeTargetEvent`、`LivingIncomingDamageEvent` 三道拦截，`EntityTickEvent.Post` 去掉 `Enemy` 限制。
- `BlazeAttackGoalMixin` 在攻击 tick 开头检查封印，强制熄火并取消攻击；`BasaltSmokeManager.onMobDamaged` 对被封印生物早退，不再恢复仇恨。
- `BallPhysicsCore.traitFired` 增加服务端懒触发 `rollTraitsOnce`，防止第 0 刻即时命中漏掷词条。

## 2.0.1.9 —— 组合球数值类基础与数值类特性词条合成改为向上取整（2026-12-25）

- `BallFragments` 新增 `ceilValue`（带 1e-9 浮点容差）；二合一/四合一中伤害、重量、弹性、蓄力、不精确度、坚固、感应、磁吸、智慧、电击、穿透、破坏王、招蜂引蝶、滚雪球、狱火全部由向下取整改为向上取整；点金、滋养、粘附与阈值类/布尔类/唯一特性保持原规则，半成品碎片仍保留小数。
- `comboProfileRaw` 与 `toughAfterCombine` 同步改用 `ceilValue`，清除组合球取整用 `Math.floor`；同步 Wiki `球与词条.md` 说明与示例。

## 2.0.1.8 —— 修复切石机中间列表球切片预览与实际放入球对不上（2026-12-25）

- `BallCuttingRecipe` 新增 `shouldKeepCuttingOption` / `previewOptionCount`：不可切球隐藏切片条目，组合球仅保留四分之一条目且预览数量为 1，普通球保留 2/4。
- `StonecutterMenuMixin` 动态同步配方列表：读取球堆内真实球体 `BallClusterItem.asBall`，按 `sourceIndexFor` 重写预览 `FRAGMENT_SOURCE`、数量与显示栈；对球堆/组合球同 ID 换组件强制刷新 `setupRecipeList`；过滤耐久不足/唤魔书/未知来源与组合球半球条目，原版其他配方不动。
- 新增 `StonecutterBallPreviewTest`：纯逻辑、26 颗碎片资源对齐与源码契约测试。

## 2.0.1.7 —— 主防球筒【快速装填】自动装弹（CD 条/饰品栏）+ 主防狗坐下加速/空弹坐下/15% 起身回传（2026-12-25）

- 主防球筒支持【快速装填】（附魔台/附魔书），玩家背包与 Curios 饰品栏内按 `100/80/60` 刻周期自动补 1 组弹药；开始装弹即扣料并记入 `ActiveDefenseAutoReloadState`，到点安全写入，放不下则退回；球种白名单取当前槽内球种、装弹中球种与最近 2 种记忆球种。
- 客户端主防球筒叠加从底向上的半透明白色 CD 条（背包/容器/Curios/快捷栏），弹药数字压在其上；装弹/拦截改组件不触发换手晃动。
- 主防狗装弹按快速装填等级提速（站立 I/II/III=2.5/2.0/1.5 秒），坐下再翻倍（1.25/1.0/0.75 秒）；打空最后一组自动坐下，玩家可右键叫起；自动坐下的狗装填至 `max(2, ceil(15% 总弹药))` 时起身并安全传送至主人附近。
- 新增自动装弹状态组件/附件/4 项配置；补充 `WolfArmorLoadoutTest` 纯逻辑与源码契约测试。

## 2.0.1.6 —— 修复普通/空爆球筒狗不捡球 + 主防球筒狼铠中排 3 格均可放弹药（2026-12-25）

- `ModAttachments` 新增 `DOG_RELOAD_FORCED_SIT`；`WolfTubeAI` 装填前检查狼铠火药并记录强坐标记，缺火药不再坐下 10 秒；装填中补满/取空火药可提前取消，换筒/摘筒仅站起被强制坐下的狗，不误动玩家手动坐下。
- `WolfArmorLoadout` 新增 `hasAnyGunpowder`、`shouldStartTubeReload`、`shouldStandUpAfterReloadCancel`、`canManuallyPlaceBallInSlot`；主防补弹取弹顺序改为中排 1→2→3 从左到右。
- `WolfArmorMenu` 在主防球筒时允许中排三格手动/Shift 快速放入任意球或非空球堆；切回普通/空爆仍只允许主槽放入，已存在副槽球可正常取出消耗；`resetTubeTimers` 恢复强制坐下的狗；`WolfArmorHandler` 装填期主副手均禁止叫起。
- `DogBallBehavior` 捡球目标改为稀有度优先、同稀有度最近、等距实体 ID 稳定决胜，并扩展扫描覆盖狗自身周围（限制主人距离避免跟随瞬移）。

## 2.0.1.5 —— 【头皮屑】仇恨机制平衡（仅起烟瞬间掉仇恨，攻击可重新激怒）（2026-12-25）

- `BasaltSmokeManager` 新增 `clearInitialAggroForCloud`：烟幕生成瞬间一次性清除烟内及视线被遮挡怪物的当前目标、Brain 攻击目标、中立怒气与 `lastHurtByMob`；删除 `onServerTick` 每 5 刻持续清空仇恨的循环。
- 新增 `shouldBlockTargetChange` 与 `PROVOKED_TARGETS` 豁免表：烟幕存续期间仍阻断主动视线索敌，但受到玩家/生物主动攻击后立刻恢复对攻击者的仇恨，并在 20 秒（400 刻）内允许反击；`clearAggro` 补充清空 `lastHurtByMob`。
- `NetherSmokeAndGlowTest` 新增纯判定四组合与源码契约测试；同步本地双目录 Wiki（未推送）。

## 2.0.1.4 —— 修复主防白色拦截轨迹缺失 + 根治超音速拍球秒杀（2026-12-25）

- `ProjectileDamageLogic` 新增 10 参双保护中心重载：主防拦截时把被撞弹射物速度钳制到 `max(原速, 1.2)`、拦截球钳制到 `max(被撞球原速, 2.0)`，并依次避让狗与主人中心，夹缝叠加向上分量并清除水平危险分量。
- `ActiveDefenseSystem` 新增 `spawnInterceptTrail`（每 0.35 格一颗强制可见 CLOUD，8~28 颗），即时与飞行扫掠分支均画白烟；拦截球飞行途中每刻由 `BallPhysicsCore.tick()` 续画，碰撞点前再补最后一段；配置携带者/保护者 UUID 并传双中心。
- `BallPhysicsCore` 球撞球主防分支改走限速双中心偏转，不再走未限速 1D 弹性碰撞；球撞非球弹射物分支与即时拦截同步传双中心；保留 2 参/4 参旧重载。
- `ActiveDefenseAndDeflectionTest` 新增速度钳制、双中心避让与源码契约测试。

## 2.0.1.3 —— 空爆近炸多目标顶点分配（2026-12-25）

- `BallTubeLogic` 新增 `AirburstAssignedSlot` 与 `assignAirburstTargets`：主目标固定第 0 号锚点顶点，其余合法目标按距离由近到远依次占用点积最大的未占用顶点；多余弹药继续随机填充未占用顶点，`targetIndex = -1` 表示自由散射。
- `BallPhysicsCore` 近炸改为收集半径内全部合法存活生物并按包围盒距离升序；`triggerAirburst` 改为目标列表版，逐个给子球绑定 `airburstAimTargetId`，`RELEASE` 阶段沿用既有实时弹道解算分别瞄准各自目标。自然空爆 `FUSE_TIMEOUT` 与 1 参重载保持不变。
- `BallTubeTest` 新增 6 项多目标分配断言（1/3/7/20 数量、重复方向、源码契约）。

## 2.0.1.2 —— 空爆展开棱长改 1 格 + 生物近炸检测范围改 4 格（2026-12-25）

- 空爆子球正十二面体默认棱长 `2.0` → `1.0` 格（理论外接半径约 `1.4013` 格）；`airburstDodecahedronEdgeLength` 范围保持 `0.5 ~ 16.0`。
- 生物近炸默认检测半径 `3.0` → `4.0` 格；`airburstProximityRadius` 范围保持 `0.5 ~ 16.0`。
- 同步测试实例 `rotation_craft-startup.toml` 的已落盘旧值，防止旧配置覆盖新默认值；补充 `BallTubeTest` 默认值与外接半径断言；同步本地双目录 Wiki `球筒.md` / `配置项.md`。

## 2.0.1.1 —— 下界合金球合成配方材料调整（远古残骸 → 下界合金锭）（2026-12-25）

- `netherite_ball.json` 的 `8/4/6/2` 位材料由 `minecraft:ancient_debris`（远古残骸）调整为 `minecraft:netherite_ingot`（下界合金锭）；中心 `5` 位仍为下界合金升级锻造模板，产出 `count: 1` 不变。
- `BallShatterDrops` 按工作台配方反查原料，无需额外 Java 改动；新增 `NetherSmokeAndGlowTest` 配方材料断言。
- 同步本地双目录 Wiki `球与词条.md` 的下界合金球配方描述（两目录逐字一致，未推送）。

## 2.0.1.0 —— 狼铠球筒挂载系统 + 主动防御球筒【多重射击】容量翻三倍（2026-12-25）

- 主动防御球筒（含联装）适用【多重射击】，每格容量 `computeSlotCap(base, true)` = base×3，封顶 64；菜单 5 处上限统一走 `ActiveDefenseBallTubeItem.maxSlotStackOf`。
- 新增 `WolfArmorLoadout`（7 格：球筒 / 主弹药 / 2 副弹药 / 3 火药）、狼铠挂载菜单与 3 行原版风格界面、`WolfArmorHandler`（Shift+右键打开、装填期禁站立、狼铠打碎掉落内部物品）、实体附件与狼铠数据组件。
- 新增 `WolfTubeAI`：普通/空爆球筒远程轮射、坐下 10 秒装火药、装填失败放弃复位；主动防御球筒绕主人不捡球、5 秒补一组弹药、以狗为中心调用 `ActiveDefenseSystem.tickActiveDefenseForEntity` 拦截。
- 狗装备球筒狼铠时 `tierOf` 强制 `Tier.LOW`；捡回同种球优先并入狼铠三格；球筒/空爆装填锁定期间不捡球不开火。
- 新增 `WolfArmorLoadoutTest`（轮射 CD / 副槽门禁 / 多重容量与 UI 贴图 / 源码契约）并更新 `ActiveDefenseAndDeflectionTest`。

## 2.0.0.50 —— 完善空爆球筒：自然空爆底顶点对齐与生物触发弹道必中（2026-12-25）

- `BallTubeLogic` 新增 `AIRBURST_DOWN_ANCHOR` 与 `rotateIcosahedronToAnchor(anchorDir)`（Rodrigues 刚体旋转，保持 20 个顶点与 30 条等长棱）；`pickAirburstDirections` 新增 3 参锚点重载，固定保留第 0 号锚点方向；新增 `solveBallisticAimDirection`，按 MC 离散推进顺序（位移→阻力→重力）扫描并二分求最小正根，超射程取最优兜底，保证不返回零向量或 NaN。
- `BallPhysicsCore` 新增 `AirburstTriggerReason`（`FUSE_TIMEOUT` / `PROXIMITY_ENTITY` / `DEFAULT`）与 `airburstAimTargetId`（NBT `rc_airburst_aim_target`）；近炸优先于定时引信，按包围盒距离选最近合法存活生物，无目标时满 1 秒引信触发正下方对齐空爆。
- 保留 1 参 `triggerAirburst(ServerLevel)`；3 参实现按原因选取锚点：自然空爆对准正下方并固定第 0 子球为底顶点，近炸按「爆心 → 目标中心」对齐并给第 0 子球记录目标 UUID。
- 子球 RELEASE 阶段在停顿结束、真正发射前按目标实时位置/速度（过滤站地残留负重力）、真实初速、重力与阻力精确解算弹道；瞬发【尖啸】直瞄目标中心；保留原 `this.triggerAirburst(shriekLevel);` 协同。
- 新增 `BallTubeTest` 三组测试：正下方几何不变量、五种离散弹道命中/重叠、源码契约；离线测试构建并部署 `2.0.0.50`。

## 2.0.0.49 —— 修复部分球投掷 0 消耗耐久并增加每趟保底扣 1 点护栏（2026-12-25）

- `ProjectileDamageLogic` 新增 `shouldApplyMinimumThrowCost`：仅有限坚固、本趟未扣过、未空爆沉默、非虚影、非锤头时要求保底扣 1 点。
- `BallPhysicsCore` 新增并同步 NBT 字段 `durabilityConsumedThisThrow`；两处 `consumeDurability`、拦截即时结算与 `triggerAirburst` 扣耐久后均置位。
- 修补显性漏扣：`shriekLand` 弹性 0/无面时清零速度后补 `consumeDurability("尖啸")`；`bounceOffEntity` 末尾补 `consumeDurability("反弹")`。
- 新增 `ensureMinimumThrowDurabilityCost()`，并在 `enterSettledState`、`giveTo`、`hurtServer` 隐藏血量归零掉落前调用；`BallReturnHelper.deliverToOwner` 交付前同样调用，碎裂则直接 return 不再交付/掉落完整球。
- `ActiveDefenseSystem` 非 `BallPhysicsCore` 弹药回退构造 `BallProjectile` 时补齐 damage/weight/toughness/bounce。
- 新增 `BallThrowDurabilityCostTest`；离线全量测试通过；部署 `2.0.0.49.jar` 并移除 `2.0.0.48.jar`。

## 2.0.0.48 —— 支持球堆装填主动防御球筒（2026-12-25）

- `ActiveDefenseTubeContents` 新增 `ballCountInSlot`：球堆按内部球列长度计数，普通球按堆叠数计数；`ammoPairs` 按实际球数计算；`consumeOnePair` 识别球堆并逐颗取出最低耐久的一颗，剩余球重新封装为球堆（空则清空），普通球保持原逻辑，同时扣 1 个火药。
- `ActiveDefenseTubeMenu` 新增 `computeClusterInsertCount` 与 `tryInsertFromClusterIntoSlot`：上行球槽允许放入不超过每格上限的球堆，右键拆入 1 颗、左键/Shift 批量拆入至上限，按空槽/已有球堆/普通球三种情形合并或转普通堆叠，并从来源球堆扣减；重写 `clicked` 拦截球堆点击，升级 `quickMoveStack` 支持球堆批量分流，阻止大球堆被原版点击硬塞。
- 新增拆入数量全分支与源码契约单测；离线全量测试通过；部署 `2.0.0.48.jar` 并移除 `2.0.0.47.jar`。

## 2.0.0.47 —— 拦截碰撞即时扣除耐久、不坚固球即时碎裂与完整命中效果（2026-12-25）

- `ProjectileDamageLogic` 新增 `InterceptDurabilityResult` 与 `computeInterceptDurability`：永久坚固 `-1` 不扣不碎，不坚固 `<=0` 碰撞即碎，有限坚固扣除 `1 + max(0, extraCost)`，归零即碎。
- `BallPhysicsCore` 新增 `tryTriggerHellfireOnceAt(level, hitPos)`，原 `tryTriggerHellfireOnce` 委托到球当前位置；重写 `handleActiveDefenseIntercept`：先补掷骰并同步位置，补全【狱火】【脉冲】【尖刺】【尖啸】【引雷】【粘附】、本球材质命中音与拦截音；按上述判定即时扣除耐久/碎裂，碎裂时发送 `ParticleTypes.ITEM` 粒子并调用 `burst()`，未碎裂的【头皮屑】启动标准 5 秒喷烟，移除旧的 `tryAnchorStickSmoke` 与 `consumeDurability` 调用。
- 即时拦截与其它弹射物偏转现在同时设置 `hasImpulse`（26.3 以反射兼容字段，实际以 `setDeltaMovement` + `needsSync` 为保证）、`needsSync`，并对被拦敌方【智慧】球清零 `wisdomLockedTargetId` / `wisdomLockedTicks`。
- 新增拦截耐久全分支与源码契约单测；离线全量测试通过；部署 `2.0.0.47.jar` 并移除 `2.0.0.46.jar`。

## 2.0.0.46 —— 修复主动防御球筒计数显示与解析预判即时拦截（2026-12-25）

- **计数显示/同步**：`ActiveDefenseTubeDecorator.DECORATION_HEIGHT` 由 24 改为 18，新增 `isWithinViewport`，快捷栏槽位恢复显示；颜色显式 `0xFFFFFFFF` / `0xFFAAAAAA`。`ActiveDefenseTubeContents` 紧凑构造对非空 ItemStack 做 `.copy()`，并按槽位长度与 `ItemStack.isSameItemSameComponents` + count 重写 `equals/hashCode`。`ActiveDefenseTubeMenu` 容器维护 `liveSlots` 镜像，get/remove/set/setChanged/clear 全部即时 `syncToStack()` 并 `playerInventory.setChanged()`，修复 Shift 合并堆叠时不写回组件的问题。
- **拦截重构**：`ActiveDefenseSystem` 新增解析预判 `solveIntercept` 与 `InterceptSolution`，移除 `scale(2.0D)` 硬编码；单弹射物按 UUID 永久只尝试一次（200 刻清理超过 1200 刻旧记录）；完整过滤静止箭、已落定/空爆/拦截球、钓鱼钩、经验瓶、友方弹射物与受保护的玩家弹射物；原版弹药回退 `new BallProjectile`；计算交汇点，`timeTicks <= 1.25` 时撒 5 颗 CLOUD 轨迹粒子并立即结算偏转/词条/额外 50 点耐久，否则交给无节流连续扫掠；同一刻允许多个目标逐一拦截。
- **碰撞扫掠**：`BallPhysicsCore` 新增 `resolveImmediateActiveDefenseIntercept`，在交汇点即刻令拦截球与目标弹射物偏转并触发拦截结算；`tick` 对未结算主防拦截球或速度平方 > 4 的球解除 4 刻碰撞节流；球与其它弹射物查询框改为 `new AABB(from, this.position()).inflate(contact + 1.0D)` 整段胶囊，主防拦截球接触半径放宽至 0.9D 并跳过球间 id 顺序限制。
- **测试**：新增 `isWithinViewport`、内容值相等/防御性拷贝、`solveIntercept` 迎面/侧飞/静态靶以及源码契约断言；离线全量测试通过；部署 `2.0.0.46.jar` 并移除 `2.0.0.45.jar`。

## 2.0.0.45 —— 修复主动防御球筒 UI 错位与原版空槽轮廓（2026-12-24）

- 修复 `ActiveDefenseTubeScreen` 直接整张 `generic_54.png` 顶部拼接导致的玩家背包框错位：改为标题栏+2 行箱子（0..53）与原版玩家背包（v=126、高 96）两段拼接，GUI 高度 150。
- 修正 `ActiveDefenseTubeMenu` 四个 Y 常量（18 / 36 / 67 / 125），新增 `slotLeftX(int barrels)` 按原版整格公式水平居中（9 联→8 … 1 联→80），并用它替换旧的 `left` 计算。
- 联装数不足 9 时先用原版灰底抹掉多余凹槽，再逐格贴回居中有效的 18×18 原版单槽贴图；空槽轮廓按 `slot.x, slot.y` 原位绘制（不再减 1）；删除重写的 `extractLabels`，消除标题重影。
- 空槽轮廓图已由猫猫替换为 MC 26.3 原版雪球/火药单色轮廓，本版未修改这两张图。
- 新增 `activeDefenseTubeLayout` 布局单测（4 个 Y 常量、5 个槽位 X、源码契约）。

## 2.0.0.44 —— 狱火修复 + 尖啸 PVP + 球/弹射物碰撞 + 主动防御球筒（2026-12-24）

- **狱火修复**：`ProjectileDamageLogic` 新增 `effectiveVolleyAge`；`BallPhysicsCore` 新增 `airburstReleaseTick`/`airburstVolleyId` 并同步 NBT，空爆子球同批免撞改用释放龄与批次 ID；命中实体与方块时把精确撞击点传给狱火溅射。`BallHeatHelper` 新增 4 参重载，方块加热前只对中心位置做一次 `ServerProtectionGuard.canPlaceOrModifyBlock` 检查，批量写热量后统一 `markDirty()`；`ProspectingHeatData` 条目上限扩容至 16384 并新增不标脏的 `addHeatRaw`。
- **尖啸 PVP**：`BallExtraTraits.shouldSkipShriekTargetByPvp` 接入 `shriekSegment`、`shriekImpactOnly`、`shriekPathOnly` 三处生物循环，玩家目标受 PVP 保护拦截。
- **球 ↔ 弹射物碰撞**：`ProjectileDamageLogic` 新增 `computeProjectileDeflection` 沿法线一维弹性解算并保证被保护方向翻转外推；`BallPhysicsCore.collideWithNearbyBalls` 统一同批免撞与主防拦截球旁路，新增与非 `BallProjectile` 的其它 `Projectile` 连续线段碰撞、速度偏转与穿透防护；主动防御拦截成功时结算狱火/脉冲/尖刺/尖啸/头皮屑并按配置扣除 50 点耐久。
- **主动防御球筒**：新增 `ActiveDefenseTubeContents`（Cod​​ec/StreamCodec 注册为 `ModComponents.ACTIVE_DEFENSE_TUBE_CONTENTS`）、`ActiveDefenseBallTubeItem`、`ActiveDefenseTubeMenu`、`ActiveDefenseTubeScreen`、`ActiveDefenseTubeDecorator`、`ActiveDefenseCurioAccess`、`ActiveDefenseSystem`；注册 1/3/5/7/9 联装物品与创造栏、模型/语言/Curios 三槽标签；新增主防配方（7139 铁锭 + 46 活塞 + 2 侦测器）与 4 张联装升级配方；`BallTubeUpgradeRecipe` 合并内容与 500 基础耐久；界面空槽绘制猫猫新绘 7 张贴图中的两张槽位轮廓，右下角装饰器显示弹药组数并做 16×24 越界保护。
- **配置**：新增 `activeDefenseRadius=5.0`、`activeDefenseSpeedMultiplier=10.0`、`activeDefenseInterceptToughnessCost=50`、`activeDefenseMaxSlotStack=2`。
- **测试与部署**：新增 `BallAirburstHellfireBlockHeatTest`、`ActiveDefenseAndDeflectionTest`；离线全量测试构建通过；部署 `2.0.0.44.jar` 并移除 `2.0.0.43.jar`（未修改猫猫已落盘 7 张贴图）。

## 2.0.0.43 —— 【照明】与【荧光】区域融合批量扫描及动态光源网格优化（2026-12-24）

- **【照明】区域融合**：`BallIlluminate.tick` 改为 O(1) 登记进按维度缓冲 `PENDING_BY_DIM`，新增 `LevelTickEvent.Post` 统一处理；同刻按 `(体素键, owner UUID)` 去重并用 `groundCache` 缓存 48 格地面射线；新增 `sampleVoxelKey`、`clusterIntersectingBounds`、`unionBounds` 纯逻辑，按 4 格 pad 将相交区域融合为连通簇，每簇仅 1 次大 AABB 实体查询，`illuminatedThisTick` 去重后每只生物仅施加一次发光效果/刷新到期/变色同步/2 颗阵营粒子。
- **【荧光】动态光源网格融合**：`BallLightManager` 新增 `LIGHT_CELL_SIZE=3`、`LIGHT_HOLD_TICKS=4`、`MAX_LIGHT_UPDATES_PER_TICK=24`、`lightCellKey`、`shouldExpireLightCell`；`tickFluorescence` 改为按维度缓冲登记；`LevelTickEvent.Post` 按 3×3×3 粗网格共享 15 级光源，已有光源仅刷新活跃刻，失覆盖滞留 4 刻后回收，单维度单刻最多 24 次放置/拆除，所有 `setBlock` 使用 flag 2；发光扫描每 5 刻按区域聚类并去重，同批生物仅施加一次。
- **缓存与拖尾限频**：`BallIlluminate`/`BallLightManager` 提供 `clearRuntimeCaches` 并接入 `BallPhysicsCore.clearRuntimeCaches`；`redstoneTrailTick` 对 `isMultishotSide` 子球拖尾间隔由 2 刻降为 6 刻（主球仍为 2 刻）。
- **测试与部署**：新增 `BallLightClusterOptimizationTest` 覆盖聚类/并集、粗网格负坐标与过期判定、全部源码契约；离线全量 285 例通过；部署 `2.0.0.43.jar` 并移除 `2.0.0.42.jar`。

## 2.0.0.42 —— 球筒贴图方向调整（2026-12-24）

- 所有球筒、联装球筒与空爆球筒贴图已逆时针旋转 90°，炮口统一朝向物品栏左上（仅资源贴图调整，未改动 Java 源码）。

## 2.0.0.41 —— 词条联动与 MC 26.3 `damageCooldownTime` 全面修复（2026-12-24）

- **【尖啸】全面联动**：`BallPhysicsCore` 新增 `tryTriggerHellfireOnce(ServerLevel)` 跨包入口；`BallExtraTraits` 新增 `shouldTriggerAncientOnShriekHurt`、`shouldAvoidSameSideByKindness`、`isProtectedByKindness` 与 `shriekHurtWithTraits`，让尖啸路径/落点伤害接入【远古 N】【狱火 X】【唤魔】【电击 N】【熔融】【魔法】【敛财】【封印】【金光闪闪】【招蜂引蝶 N】【尖刺】；路径/落点每次仅首个触发实体允许生成类词条（`pathSpawnUsed/impactSpawnUsed`），粘附冲击波与虚影路径不额外生成实体，并在唤魔移除球后立即中止；尖啸三条生物循环补【善良】同阵营避友。
- **MC 26.3 无敌帧统一**：`shriekHurt` 改为返回 `boolean`，普通与末影龙部件分支在结算前后清零 `damageCooldownTime` 与 `invulnerableTime`（虚影通道同步保存/恢复龙冷却，普通虚影通道走 `hurtWithContext` 返回值）；`BallShockChain` 保存/清零/失败还原 `damageCooldownTime`；`AncientExecutionTracker` 补处决前清零并新增 `onAncientHit(level, ancientThreshold, killer, victim)` 重载；`MobBallSpecials` 改用 `BallWisdomHelper.isInInvulnerableFrame(victim)` 并在 `onDamagePost` 补接【远古 N】。
- **范围词条【善良】避友**：`BallThunder` 的 `release` 范围/单体伤害与 `collect` 候选过滤均跳过同阵营目标；`BallHeatHelper.triggerHellfireSplash` 对同阵营生物跳过热量注入。
- **【滚雪球】合并补齐**：`BallSnowballHelper` 新增 `hasMergeableSpecialTraits`、`mergeHellfire`、`mergeAncientThreshold`；`mergedProfile` 早退改用新判断（覆盖引雷/熔融/狱火/远古等），并合并狱火与远古阈值。
- **【粘附】三缺口修复**：`BallStickHelper` 命中支持 `EnderDragonPart`（原子龙部件清零冷却后还原速度并继续词条）、普通/虚影通道统一走各自无敌帧处理；【封印】补玩家安全门，【敛财】兼容无 LivingEntity 主人的发射器来源。
- **测试与部署**：新建 `BallTraitSynergyRegressionTest` 覆盖纯逻辑全分支与全部源码契约；离线全量 282 例通过；部署 `2.0.0.41.jar` 并移除 `2.0.0.40.jar`。

## 2.0.0.40 —— 修复【智慧】卡在怪碰撞箱内 0 伤害抽搐（2026-12-24）

- **统一可命中门控**：`BallPhysicsCore` 新增 `isPiercingIgnored(Entity)` 与 `canWisdomHitTarget(Entity)`（目标为 null、已在 `piercingIgnoreEntityIds` 或 `canHitEntity` 返回 false 时一律拒绝），并将 `markEntityHitCooldown` 改为包内可见；新增 `wisdomOverlapTicks` 并在 `clearWisdomOrbitState()`、`onHitEntity()` 清锁处归零。
- **全链路接入**：`BallWisdomHelper` 的 `tryWisdomLock`（怪物主人目标分支与主扫描）、`findHigherTierTarget`、`tickOrbit` 的 `switchTarget` 扫描、`steerLockedTarget` 开头有效性检查全部接入 `!ball.canWisdomHitTarget(...)`，避免锁定穿透免疫/不可命中的目标导致每刻 180° 抽搐且 0 伤害。
- **重叠脱离兜底**：`BallWisdomHelper` 新增 `WISDOM_OVERLAP_STALL_LIMIT=3`、`canWisdomLockCandidate`、`shouldReleaseOverlapStall`；`steerLockedTarget` 在制导转向前检测球与目标碰撞箱 `inflate(0.1)` 重叠，连续 3 刻仍重叠则释放锁、`markEntityHitCooldown(target)`、沿远离目标方向以不低于 0.6 的速度弹开并同步；离开重叠则重置计数；`releaseLock`、`lockOnto`、`launchOrbitStrike` 均清零重叠计数。
- **测试与部署**：`BallWisdomIFrameHoverTest` 新增 `canWisdomLockCandidate` 全分支、`shouldReleaseOverlapStall` 阈值与源码契约断言；离线全量 278 例通过；部署 `2.0.0.40.jar` 并移除旧 `2.0.0.39.jar`。

## 2.0.0.39 —— 【智慧】重锁再武装【尖啸】+ 空爆防钻方块 + 粒子清晰度优化（2026-12-24）

- **尖啸重武装**：`BallWisdomHelper` 新增 `WISDOM_SHRIEK_REARM_COOLDOWN_TICKS=4` 与纯函数 `canRearmShriekOnWisdomLock`；`lockOnto` 末尾及 `launchOrbitStrike` 的 free 分支末尾调用 `ball.tryRearmShriekFromWisdom`。`BallPhysicsCore` 新增 `wisdomShriekRearmCount`、`lastShriekTriggerTick` 与 `tryRearmShriekFromWisdom(ServerLevel)`：首次尖啸空放后记录触发刻并清除普通追踪锁，之后被【智慧】重新锁定/转向时在冷却与总次数（封顶 `profile().wisdom()`、含尖啸/非沉默/非展开/非粘附/非喷烟/非回归门禁）校验通过后重置 `shriekFired/shriekDone` 重新武装，避免一次放空永久退化。
- **空爆防钻方块**：`BallTubeLogic` 新增 `AIRBURST_WALL_MARGIN=0.35`、`AIRBURST_MIN_EXPAND_RADIUS=0.25` 与 `clampedAirburstRadius`；`triggerAirburst` 对每个子球方向用 `ClipContext` 探测到方块距离，按墙面安全余量钳制正十二面体展开半径（极近墙保底 0.25 格）；`tick()` 的 `RELEASE` 分支落位前加入 `noCollision` 自由空气兜底（沿 `-releaseDir` 最多退 4 步、每步 0.35 格，仍碰撞回退 `airburstStageOrigin`），防止解除沉默瞬间卡入方块导致尖啸 0 格截断。
- **粒子与测距**：`BallExtraTraits.shriekSegment` 的 `multishotSide` 短段音波粒子密度改为 `Math.max(3, (int) (from.distanceTo(end) / 1.5D))`；`BallWisdomHelper.findShriekWisdomTarget` 统一使用 `candidate.getBoundingBox().getCenter()` 作为测距中心（`isShriekCandidateInRange(point, candCenter, wisdomRadius)` 与距离排序一致）。
- **测试与部署**：`BallShriekWisdomRefractTest` 新增 `canRearmShriekOnWisdomLock` 全分支及源码契约；`BallTubeTest` 新增 `clampedAirburstRadius` 无墙/靠墙/极近保底断言与源码契约；离线全量 276 例通过；部署 `2.0.0.39.jar` 并移除 `2.0.0.38.jar`。

## 2.0.0.38 —— 空爆子球三阶段改造：沉默展开正十二面体 → 顶点停顿 → 原速齐射（2026-12-24）

- **正十二面体几何与阶段纯逻辑**：`BallTubeLogic` 新增 `dodecahedronCircumradius(edgeLength)`（R = a·√3·φ/2，a=2 时约 2.8025 格，20 个顶点恰好 30 条棱长 2.0）、`AirburstStagePhase{EXPANDING,PAUSING,RELEASE}`、`AirburstStageStep` 与 `computeAirburstStageStep`（匀速直线到顶点 → 顶点精确停顿 → RELEASE）。
- **配置**：`Config.ball_tube` 新增 `airburstDodecahedronEdgeLength=2.0`（0.5..16.0）、`airburstExpandTicks=8`（1..100）、`airburstPauseTicks=6`（0..100）及 getter。
- **核心状态机**：`BallPhysicsCore` 新增同步字段 `DATA_AIRBURST_STAGING` 与 `isAirburstStaging/setAirburstStaging`、服务端阶段字段（origin/dir/speed/radius/ticks/expand/pause）与 `startAirburstStaging`；`triggerAirburst` 改为让每颗子球从母球位置沿分配方向启动沉默展开（保留 `multishotSide`、初始耐久及全部属性继承）。
- **tick 三阶段**：紧接 replay 检查后先驱动空爆阶段——客户端按同步速度推进位置并保持无重力/无碰撞；服务端逐刻按 `computeAirburstStageStep` 展开、顶点停顿，RELEASE 时解除沉默/恢复物理重力、清空阶段字段并调用 `shoot` 原速齐射，本刻穿透执行常规 tick 让【尖啸】/【智慧】等词条正常爆发。
- **全链路沉默防护**：`canHitEntity`（自身与对方）、`hitTargetOrDeflectSelf`、`onHit`、`onHitEntity`、`collideWithNearbyBalls`、`canEnterSettledState`、`getAirDrag` 均对 staging 状态生效；实体 NBT 持久化 `rc_airburst_staging` 及 origin/dir/speed/radius/ticks/expand/pause，读档缺 origin/dir 时安全解除沉默。
- **测试与部署**：`BallTubeTest` 新增正十二面体顶点/30 棱几何验证、三阶段步进（8 刻展开 + 6 刻停顿 + RELEASE）与源码契约断言；离线全量 273 例通过；部署 `2.0.0.38.jar` 并移除旧 `2.0.0.37.jar`。

## 2.0.0.37 —— 【尖啸】未被阻挡时射程上限调整为 64 格（2026-12-24）

- `Config.shriek.maxRange` 默认值由 `256.0` 改为 `64.0`（保持可配置范围 `8.0..4096.0`）；`BallExtraTraits.SHRIEK_MAX_RANGE` 常量及注释同步为 `64.0D`，并更新 `FlailHeadEntity` 相关说明，明确未被方块阻挡时沿射线最多 64 格收尾，撞墙仍按实际碰撞点结算与反射。
- 同步测试客户端旧配置 `rotation_craft-startup.toml` 的 `maxRange = 256.0 → 64.0`，避免 NeoForge 保留旧值覆盖新默认值。
- `BallShriekWisdomRefractTest` 增加默认 64 格断言；离线全量 270 例通过。

## 2.0.0.36 —— 修复【尖啸】+【智慧】追踪与折射失效（2026-12-24）

- **远距候选与视线**：`BallWisdomHelper` 新增纯函数 `isShriekCandidateInRange`（严格以当前射线点 `point` 为圆心判断智慧半径）与 `findShriekWisdomTarget`，移除原 `steerToward` 的 64 格发射点距离门，补上从当前射线点到候选包围盒中心的方块视线 `ClipContext` 检测（仅 MISS 可选），保留排除集与 `isBetterCandidate` 优先级排序；`steerToward` 直接委托 `findShriekWisdomTarget` 并返回指向目标胸口中心的单位向量。
- **统一接口**：`BallPhysicsCore` 新增 `public int getWisdomRemainingForShriek()`（未初始化 -1 按 profile 智慧次数计算，最低 0），供尖啸读取本趟智慧折射额度。
- **撞墙反射顺序**：`BallExtraTraits` 新增 `computeShriekPostBounceDir(incomingDir, faceNormal, steeredDir)` 与 `projectOntoSegment`；撞墙时先按入射方向做镜面反射得到离墙起点，再以 `steerPathWithExclude` 判断追踪方向，只有追踪方向确实朝向墙外（dot > 0.05）才采用，否则回退镜面反射，修复先转向后反射导致射回地下/墙内的问题。
- **空中追踪与连锁折射**：重构 `shriek()` 射线循环，维护 `shriekVisited`、`wisdomRefractLeft`、`wisdomRefractTotal = max(SHRIEK_WISDOM_MIN_SEGMENTS, getWisdomRemainingForShriek())`、`maxSteps = maxBounces + total*2 + 2`，每步先检索智慧：
  - 分支 A：当前射线点半径内有未访问目标则直接朝目标胸口夹取并折跃命中、记入 visited、扣折射额度；未撞墙且仍有射程与穿透额度时消耗穿透并推进到目标中心继续连锁下一只；
  - 分支 B：沿当前段胶囊扫描中途进入智慧半径的目标（`projectOntoSegment` 取最小 t、垂直距离 ≤ wisdomRadius、拐点到目标无遮挡），段截断到拐点并以 `triggerImpact=false` 只铺音波路径与路径伤害，下一轮由分支 A 折向贯穿，实现怪群间连锁折射。
- **空中不误爆**：`shriekSegment` 新增 `triggerImpact` 参数，仅 true 时结算落点 10 格范围伤害、debuff、`WARDEN_SONIC_BOOM` 音效与 `shriekBurst` 球壳粒子；空中折射拐点传 false。
- **测试与部署**：新建 `BallShriekWisdomRefractTest` 覆盖反射方向优先级、投影、远距候选范围与源码契约；离线全量 270 例通过；部署 `2.0.0.36.jar` 并移除 `2.0.0.35.jar`。

## 2.0.0.35 —— 粘附、尖刺与逆流虚影独立无敌帧同步适配 MC 26.3 `damageCooldownTime`（2026-12-24）

- **全仓补齐**：同步修复 4 处仍仅操作旧 `Entity#invulnerableTime` 的无敌帧逻辑，全面兼容 MC 26.3 `LivingEntity#damageCooldownTime`：
  - `BallStickHelper.stickStrikeInner`：伤害前同步清零 `living.damageCooldownTime = 0`。
  - `BallStickDamageGuard.onIncomingDamage`：伤害前同步清零 `event.getEntity().damageCooldownTime = 0`。
  - `DripstoneShard`：判断 `living.damageCooldownTime > 0 || living.getInvulnerableTime() > 0`，并保存/清零/失败恢复 `damageCooldownTime`。
  - `PhantomIFrameTracker.hurtWithIndependentIFrames`：在 `try/finally` 前后同步保存/清零/恢复 `target.damageCooldownTime`。
- **测试**：`BallWisdomIFrameHoverTest` 新增 `mc263DamageCooldownContracts` 覆盖上述 4 处源码契约。

## 2.0.0.34 —— 修复 MC 26.3 无敌帧字段迁移导致【智慧】球壳环绕第 0 刻退出的致命问题（2026-12-24）

- **根因定位**：反编译 MC 26.3 `LivingEntity` 字节码确认，原版受伤无敌帧已从 `Entity#invulnerableTime` 迁移至 `LivingEntity#damageCooldownTime`（受伤时置 `20`，`> 10` 拦截伤害）；`Entity#getInvulnerableTime()` 受伤后恒为 `0`，导致 `BallWisdomHelper.tickOrbit` 在进入环绕的第 0 刻就误判无敌帧已结束、立刻退出环绕重击，`BallPhysicsCore.onHitEntity` 的 `targetWasInIFrame` 也恒为 `false`。
- **修复**：`BallWisdomHelper` 新增 `effectiveInvulnerableTicks(damageCooldownTime, entityInvulnerableTime)`、`invulnerableTicksOf(LivingEntity)` 与 `isInInvulnerableFrame(LivingEntity)`，统一取 `Math.max(entity.damageCooldownTime, entity.getInvulnerableTime())`；`BallPhysicsCore.onHitEntity` 改调 `BallWisdomHelper.isInInvulnerableFrame(iFrameCheck)`。
- **测试**：`BallWisdomIFrameHoverTest` 补充 `effectiveInvulnerableTicks` 与 `damageCooldownTime` 源码契约断言。

## 2.0.0.33 —— 【智慧】球壳环绕 3D 散开、丝滑步进与防擦地精修（2026-12-24）

- **平射叉积散开修复**：`BallWisdomHelper.computeOrbitAxis(rel, bounce, seed)` 在叉积退化或接近纯水平（`|cross.normalize().y| < 0.15`）时统一启用 `seed`（黄金角方位角 + 6.3°~18° 倾角 + 奇偶正反旋向）散开，并把最大轨道倾角从 25° 收紧到 18°（`MIN_ORBIT_AXIS_Y=cos(18°)`），彻底避免多球平射时挤在同一条擦地平面。
- **丝滑角步进与防擦地钳位**：新增 `ORBIT_MAX_THETA_PER_TICK=0.135π`（约 24.3°/刻）、`ORBIT_MIN_THETA_PER_TICK=0.18`（约 10.3°/刻），`computeOrbitNextPos` 新增 6 参重载支持 `minY` 底部安全高度钳位（保持 3D 球壳半径严格等于 2.0）；`tickOrbit` 传入 `target.getY() + 0.35D`，并在目标失效/死亡/卸载时同步清理 `clearOrbitStrikeReservation`。
- **环绕免除空气阻力**：`BallPhysicsCore.getAirDrag()` 对 `this.isWisdomOrbiting()` 返回 `1.0F`，消除原版 `applyInertia()` 的 `0.99` 减速导致的客户端/服务端位置偏移与微抖。
- **测试**：更新 `BallWisdomIFrameHoverTest`（18° 倾角、6 个不同 `seed` 的平射轴互不相同、丝滑角速度区间、`minY` 钳位恒定 2.0 半径、近距平滑扩张与新源码契约）。

## 2.0.0.32 —— 【智慧】多球环绕随机轮流突袭 + 3D 散开 + 防互撞（2026-12-24）

- **单目标随机轮流突袭**：`BallWisdomHelper` 新增 `ORBIT_STRIKE_RESERVATION_TICKS=10`、`WISDOM_ORBIT_MAX_TICKS=240`、`selectRandomOrbitStrikerIndex`、`isOrbitStrikerReservationActive` 与按维度隔离的 `ORBIT_STRIKE_RESERVATIONS`（WeakHashMap）预约表；`tickOrbit` 保留 2 格内其他目标转火为最优先，在目标无敌帧结束时从当前环绕该目标的候选球中随机仅派 1 颗 `launchOrbitStrike` 俯冲，其余继续留在 2 格球壳等待下一轮，突袭预约 10 刻内防止重复派球。
- **3D 立体散开**：`computeOrbitAxis` 新增 `seed` 三参重载（两参兼容委托 seed 0），共线退化时按实体 ID 生成倾角约 6°~25°、正反旋向交替的分散轴；`enterOrbit` 使用 `ball.getId()` 计算轴，避免多球同向齐射叠成一颗。
- **禁止环绕球互撞**：`BallPhysicsCore.canHitEntity` 对 `BallPhysicsCore` 分支增加 `this.isWisdomOrbiting() || otherBall.isWisdomOrbiting()` 直接屏蔽；`ballTickPost` 在环绕时跳过 `collideBallsTick()`；`collideWithNearbyBalls` 遍历其他球时跳过任一方处于环绕态的碰撞。
- **命中清理预约**：`onHitEntity` 在 `hurt == true` 且命中 `LivingEntity victim` 时调用 `BallWisdomHelper.clearOrbitStrikeReservation(serverLevel, victim.getUUID())`，让后续目标未被命中时不再被残留预约阻塞。
- **测试**：`BallWisdomIFrameHoverTest` 新增随机索引边界、预约有效期、三参轴分散/正反旋向与源码契约断言；全量 265 例通过。

## 2.0.0.31 —— 修复【智慧】半径 2 格球壳环绕未生效（2026-12-24）

- **智慧次数懒初始化**：`BallPhysicsCore` 新增 `ensureWisdomUsesInitialized()`，在 `rollTraitsOnce()`、`onHitEntity()` 伤害/环绕判定前及 `ballTickPost()` 初始化位置调用；修复首次直击时 `wisdomUsesLeft == -1` 导致 `shouldEnterOrbitAfterHit` 的“仍可追踪”判定恒为 false、无法进入环绕及影响发光倍率的问题。
- **环绕轴倾角钳制**：`BallWisdomHelper.computeOrbitAxis` 在叉积退化时直接返回竖直轴 `(0,1,0)`；并对一般轴把 `|y|` 钳制到 `MIN_ORBIT_AXIS_Y=cos(25°)` 以上，确保轨道平面相对水平面倾角 ≤25°、半径 2 格最低点仅低于目标中心约 0.845 格，杜绝钻地。
- **球壳步进平滑**：`computeOrbitNextPos` 增加径向平滑扩张（`curDist + max(speed, 0.85)` 渐进到半径，最多 1~2 步）并把单刻角步进钳制到 `0.12..0.24π`，保留原始弹开速度存储于 `wisdomOrbitSpeed`，修复无敌帧窗口内大折线/径向瞬移。
- **环绕方块保护与客户端同步**：新增同步字段 `DATA_WISDOM_ORBIT_TARGET_ID`（默认 -1）及 `get/setWisdomOrbitTargetEntityId`、`isWisdomOrbiting`，在 `clearWisdomOrbitState`/`enterOrbit`/`clearOrbit` 维护双端 ID；`shouldIgnoreOrbitCenterCollision` 同时匹配服务端 UUID 与客户端同步 ID；`onHit` BLOCK 分支在 `isSettled()` 之后保护环绕态（翻转环绕轴、安全退墙、清速后 `return`，不触发 bounceOff/扣耐久）；`canEnterSettledState()` 对环绕态返回 false；`ModEntities.BALL` 的 `updateInterval(10)` 改为 `2`。
- **测试**：更新 `BallWisdomIFrameHoverTest`（轴倾角 ≤25°、球壳 2.0 多步稳定、高速单步 ≤0.25π、近距 0.4 格 1~2 步扩张、源码契约）；全量 261 例通过。

## 2.0.0.30 —— 【智慧】升级为「半径 2 格 3D 球壳轨道环绕」机制（2026-12-24）

- **Config.wisdom**：新增 `orbitRadius`（默认 `2.0`，范围 0.5..8.0）与 `orbitSwitchRadius`（默认 `2.0`，范围 0.5..10.0）及 getter `wisdomOrbitRadius()` / `wisdomOrbitSwitchRadius()`。
- **BallPhysicsCore**：新增球壳环绕状态字段 `wisdomOrbitTargetId / wisdomOrbitSpeed / wisdomOrbitAxis / wisdomOrbitTicks / wisdomOrbitFreeReattack / pendingWisdomOrbitTarget / pendingWisdomOrbitFreeReattack`，在 `setSettled(true)` 与 `resetThrowTraitFlags()` 清零；新增 `clearEntityRehitCooldown(Entity)`；三处碰撞门由 2.0.0.29 的无敌帧拦截改为 `shouldIgnoreOrbitCenterCollision`（仅环绕态屏蔽环绕中心，非环绕态正常撞击原版无敌帧高伤叠加）。
- **命中结算**：`onHitEntity` 记录 `targetWasInIFrame`，发光目标倍率延后清零（仅 `hurt == true` 才清 `wisdomUsesLeft/wisdomTargetGlowing`，否则恢复 `wisdomHitMultiplier=1`），命中后按 `shouldEnterOrbitAfterHit` 登记环绕目标（`hurt` 且仍可追踪，或 `!hurt && iFrame` 免费再攻）；反弹路径在 `bounceBack()` 取得真实速度后调用 `enterOrbit`，`friendlyBounced` / 穿透继续 / 破碎分支清空 pending。
- **BallWisdomHelper**：撤除 2.0.0.29 在 `lockOnto` / `steerLockedTarget` 的无敌帧提前 return；新增 `shouldEnterOrbitAfterHit`、`shouldIgnoreOrbitCenterCollision`、`computeOrbitAxis`、`computeOrbitNextPos`、`enterOrbit`、`tickOrbit`、`clearOrbit`；环绕半径 2 格、保留弹开速度且无重力，2 格内近距转火（排除中心/主人/载具/无敌帧/冷却并检查遮挡），无敌帧结束退出环绕并清防粘连冷却后以不低于原速再次锁定攻击（免费再攻分支不额外扣次数）；`stillTracking` 纳入环绕目标。
- **测试与配置**：`BallWisdomIFrameHoverTest` 更新为 2.0.0.30（纯函数分支、球壳半径与步进、源码契约）；全量 261 例通过。测试客户端 TOML 本版无新增配置项需同步。

## 2.0.0.29 —— 优化【智慧】：锁定目标处于无敌帧时保持无重力惯性漂浮、免碰撞伤害（2026-12-24）

- `BallWisdomHelper` 新增纯函数 `isInInvulnerableFrame(int)`（`invulnerableTime > 10`）与 `shouldBlockHitOnLockedIFrame(hasWisdom, isLockedTarget, targetInIFrame, isPhantomReplay)`，以及实体判定 `shouldIgnoreLockedIFrameCollision(ball, target)`（仅带【智慧】、锁定同一目标、目标处于无敌帧且非虚影回放时生效）。
- `BallPhysicsCore` 在 `canHitEntity`、`onHit`（实体碰撞）、`onHitEntity` 三处碰撞入口接入该护栏：无敌帧期间碰撞零伤害、不反弹、不扣耐久、不消耗发光倍率、不解除锁定。
- `lockOnto`：完成锁定记录与成就后，若目标处于无敌帧且非虚影回放，仅开启并保持 `setNoGravity(true)` 后直接 return，不清零/不改速度；`steerLockedTarget`：通过全部存活/加载/视线/超时校验后、转向计算前插入同样的无敌帧分支，仅 `setNoGravity(true)`、`wisdomNoTargetTicks=0`、`wisdomHitGrace=max(...,2)` 后 return，保持无重力惯性漂浮；无敌帧结束后恢复原有制导。转向时若球心与目标胸口 `aim` 几乎重合（`direction.lengthSqr() <= 1e-6`），用兜底单位方向 `(0,-1,0) * speed` 并 `needsSync=true` 确保立刻恢复命中。
- 新建 `BallWisdomIFrameHoverTest`：覆盖无敌帧阈值 11..20/0..10、`shouldBlockHitOnLockedIFrame` 全分支，以及三处碰撞入口、`lockOnto`/`steerLockedTarget` 无敌帧分支无 `Vec3.ZERO` 的源码契约；全量 258 例通过。

## 2.0.0.28 —— 修复联装/空爆球筒发射回响球丢失本体 + 空爆与尖啸协同 + 退墙 bug 修复（2026-12-24）

- **强加载票据与配额**：`BallPhysicsCore` 强加载票据申请改为 `this.returnToOwner && !this.multishotSide`，禁止多重射击/空爆的侧翼分身抢占玩家配额；`Config` 默认 `maxForcedChunksPerPlayer=12`、`maxForcedChunksPerLevel=64`。
- **尖啸射线模拟距离护栏**：`BallExtraTraits.clipToLoadedOnly` 沿途优先要求 `level.isPositionEntityTicking(p)`，起始 16 格内退回 `level.isLoaded(p)` 防误截，避免回响球尖啸把本体送入边缘休眠区块导致丢失。
- **空爆与【尖啸】/【忠诚】协同**：常规空气爆检测增加 `!homingBack && !shriekDone` 防回归途中误爆；`ballTickPre` 尖啸门禁增加 `!airburstSilenced`；尖啸算完 `shriekDone=true` 后若仍处于 `airburstArmed` 且未沉默/未移除/未粘附则立即在落点调用 `triggerAirburst`；`triggerAirburst` 非销毁分支清理 `homingBack=false`、`noPhysics=false`、`setNoGravity(false)`，保留扣除 20 耐久后的剩余耐久供【忠诚】/【空气动力球】沉默本体正常回收。
- **分身回响球粒子降载**：`shriekSegment` 对 `isMultishotSide` 球将 SONIC_BOOM 粒子间隔放宽为每约 2.5 格一颗；`shriekBurst` 新增 `lightweight` 重载，分身球 `points=8`、普通球保持 24；伤害/击飞/效果逻辑不变。
- **退墙修复**：`resolveSafeContactPos` 去掉 `noCollision` 的错误取反，改为返回第一个真正无碰撞的安全候选点。
- **测试与配置**：`BallTubeTest` 新增 2.0.0.28 源码防线断言；全量 255 例通过；同步更新测试客户端 `rotation_craft-startup.toml` 的 `maxForcedChunksPerPlayer=12`、`maxForcedChunksPerLevel=64`。

## 2.0.0.27 —— 空爆延时改为 1 秒 + 同步测试客户端旧配置（2026-12-24）

- `Config.ball_tube.airburstFuseTicks` 默认值由 `80`（4 秒）改为 `20`（1 秒）；`BallTubeTest` 增加默认值 20 的源码断言，并确认 `spreadDegrees` 默认 `10.0D`。
- 同步测试客户端旧配置 `D:\Minecraft\.minecraft\versions\26.3-NeoForge测试\config\rotation_craft-startup.toml`：`spreadDegrees = 15.0 → 10.0`、`airburstFuseTicks = 80 → 20`，防止 NeoForge 保留旧值覆盖新默认值。
- 全量 254 例测试通过。

## 2.0.0.26 —— 空爆子球初速调整为 1 倍基础初速（2026-12-24）

- `Config.ball_tube` 新增 `airburstChildVelocityMultiplier`（double，默认 `1.0`，范围 `0.1..20.0`，注释「空爆子球相对球基础物理初速的倍率」）及 getter `airburstChildVelocityMultiplier()`。
- `BallTubeItem`：母球出膛速度保持 `物理初速 × ballTubeVelocityMultiplier(3.0) × 极速倍率`；空爆子球 `armAirburst` 的重发射初速改为独立按 `profile.physicalVelocity() × airburstChildVelocityMultiplier(1.0) × swiftnessMul` 计算，不再沿用母球的 3 倍初速。
- `BallTubeTest` 补充断言：Config 存在该配置项且默认 `1.0D`；`BallTubeItem` 使用 `Config.airburstChildVelocityMultiplier()` 传入 `armAirburst(ball.getToughness(), airburstChildSpeed)` 且母球仍用 `Config.ballTubeVelocityMultiplier()`；全量 254 例通过。

## 2.0.0.25 —— 移除十一联装、偏转角改回 10°、修复联装配方拴绳漏判 + 新增「空爆球筒」系列（1/3/5/7/9 联装）（2026-12-24）

- **部分 A**：移除 `ball_tube_11` 的物品注册、物品/模型/配方 JSON、附魔标签、创造页与中英文本地化（对应 png 已由美术侧删除）；`Config.ball_tube.spreadDegrees` 默认改回 `10.0`；`BallTubeUpgradeRecipe` 修复 3×2 中 5 号拴绳格 `ry==0&&rx==1` 被误判为空导致联装无法匹配的 bug，并新增 `side` 字段（Codec/StreamCodec）复用同一序列化器支持普通/空爆两套联装配方；现有 4 份普通联装 JSON 补 `"side":"rotation_craft:ball_tube"`；JEI 扩展改为按 `side()/center()/result()` 动态渲染。
- **空爆球筒**：新增 5 件物品 `airburst_ball_tube / _3 / _5 / _7 / _9`（`new BallTubeItem(props..., barrels, true)`，不可堆叠、800 耐久、铁锭修复、UseEffects 免减速），`BATTLE` 创造页按 1/3/5/7/9 展示；`Config.ball_tube` 新增 `airburstChargeCapMultiplier=4`、`airburstChargeCostMultiplier=20`、`airburstFuseTicks=80`、`airburstProximityRadius=3.0`、`airburstToughnessCost=20`。
- **空爆逻辑**：`BallTubeItem` 扩展 `airburst` 字段/三参构造/isAirburst；装药上限 `base*4`（1/3/5/7/9 默认 4096/12288/20480/28672/36864）、单球消耗 `×20` 且仍吃【轻盈】；Tooltip 保持单行装药；空爆球筒生成 `BallPhysicsCore`（含多重射击侧翼球）时调用 `armAirburst(ball.getToughness(), baseSpeed)`（baseSpeed = 物理初速×3×极速），普通球筒不调用。`BallTubeLogic` 新增正二十面体 20 面心单位方向（8 立方顶点 + 12 矩形方向、中心对称）、`AirburstPlan`、`computeAirburstPlan`、`pickAirburstDirections`、`maxCharge`/4 参 `ballWeightCost`。
- **母球空爆机制（BallPhysicsCore）**：持久化字段 `rc_airburst_{armed,silenced,ticks,init_tough,speed}`；`armAirburst`；服务端 tick 引信计数（80 刻）与 3 格近炸扫描（排除主人/旁观/死亡）触发 `triggerAirburst`：按计划生成 1~20 颗 `BallProjectile` 分身子球（`setMultishotSide(true)`、不二次空爆、耐久≤初始、继承伤害/重量/弹性/强弩倍率/穿透/弩源、沿 20 面心方向以 3 倍初速 `shoot` 并加入世界），播放 `BALL_AIRBURST` 音效；永久坚固母球不扣耐久，普通母球扣 20 点（余 0 则 `discard()` 静默销毁，否则清速准备下落进入静止）；`airburstSilenced` 母球在 `canHitEntity`/`onHitEntity`/`onHit`/`consumeDurability`/`burst` 全线拦截（方块碰撞归零速度、不结算伤害/词条/掉落）。
- **资源**：`ModSounds.BALL_AIRBURST` + sounds.json `ball_airburst`（4 条 explode 音量 0.2）；空爆单管 shaped 配方（`I I / ICI / IDI`，C=iron_chain、D=dispenser）与 4 份 airburst 联装升级配方（side=airburst_ball_tube）；3 份附魔标签覆盖普通5件+空爆5件并清除 11 联装；20 份物品/模型 JSON；zh_cn/en_us 增加 5 个空爆名称与 `ball_airburst` 字幕；未改动任何 PNG。
- **测试**：`BallTubeTest` 更新为 10° 角度期望、断言 `ball_tube_11` 彻底清除、验证 `side/center/result` 配方与 5 号拴绳槽修复、空爆 4× 上限/20× 消耗（含轻盈）、正二十面体 20 方向、`computeAirburstPlan` 全分支、`pickAirburstDirections` 无放回，以及 10 贴图/20 模型/10 配方/音效/标签/本地化资源完整性；全量 254 例通过。

## 2.0.0.24 —— 头皮屑收尾清理 + 新武器系列「球筒」与「x 联装球筒（3/5/7/9/11）」（2026-12-24）

- **部分 A 头皮屑收尾**：`BallPhysicsCore.canHitEntity` 对球目标同时跳过 `isDandruffSpraying() || isStickActive()`；彻底移除死字段 `dandruffStickEndTick` 与全部引用，`tryAnchorStickSmoke` 仅保留 `shouldLaunchStickSmoke(dandruffStickStacks, isDandruffSpraying, isPhantomReplay)` 主路径（不满足直接 false）；`BallExtraTraits.shriek` 路径扫描同时过滤正在喷烟/正在粘附的球；`BallStickHelper.stickStrikeInner` 唤魔窃取成功时按 `FLAG_DANDRUFF` 释放攒层并 `startStickSpray` 一次性喷烟；`BasaltSmokeManager` 删除已无调用的 `onStick`、`shouldAnchorStickSmoke`、`syncEmitterPos`，`sprayCountForBurst` 注释修正为最多 120；基础烟幕半径 7~11 保持正常随机。
- **部分 B 球筒系列**：`ModComponents` 新增 `ball_tube_charge`（Codec.INT + VAR_INT）；`ModItems` 注册 `ball_tube / _3 / _5 / _7 / _9 / _11`（均 `stacksTo(1).durability(800).enchantable(1).repairable(IRON_INGOT)`，显式 `UseEffects(true,true,1.0)` 免拉弓减速）；`ModCreativeTabs.BATTLE` 按 1/3/5/7/9/11 展示；`Config` 新增 `ball_tube` 节（chargePerGunpowder=64、maxChargePerBarrel=1024、velocityMultiplier=3.0、cooldownTicks=10、spreadDegrees=15）。
- **BallTubeLogic**（纯逻辑）：火药一次灌满（缺口向上取整）、轻盈重量消耗、15° 中心优先/偶数右偏/多重射击最外侧±不重叠角度表、绕 up 右手旋转 3D 方向（正交化保证任意俯仰精确夹角）、CD 乘算下限 1、联装加权平均耐久。
- **BallTubeItem**：背包火药右键一次灌满 + `BUNDLE_INSERT` 音效（满药拦截）；单行装药 tooltip；右键即射（无上膛）：生存逐颗按重量校验装药，从副手球/球堆与收纳袋选中弹药补齐（不足即停、不白扣弹），写回装药、扣 1 耐久（走 `hurtAndBreak` 吃耐久附魔）、播放 `ModSounds.BALL_TUBE_FIRE`、施加乘算冷却与统计；创造不耗球/药/耐久齐射 `barrels` 颗；出膛位置前推 0.15，多重射击追加最外侧 2 颗 `isMultishotSide=true` 分身球（以第 1 颗真球副本为模板，发成就/不回收/落定碎/正常词条）；初速 = 球物理初速 × 3 × 极速，多发射击分身正确的强弩倍率不重复乘；【诸葛连弩】时 `startUsingItem` + `onUseTick` 冷却结束自动连发，弹药/火药耗尽 stopUsingItem。
- **联动**：`BallAmmo` 新增 5 参 `createProjectile(..., forceMultishotSide)`（4 参委托 `claimSideProjectile()` 零破坏）；`BallAmmoAutoLoader` 新增 `isBallLauncher` 放行球筒自动供弹与切走回收（`CrossbowItem.isCharged` 仅弩判定，LivingGetProjectileEvent 仅弩）；`BallPouchHud` 识别球筒显示弹药 HUD。
- **资源**：`ModSounds.BALL_TUBE_FIRE` + sounds.json 4 条 explode 音量 0.2；单管 shaped 配方 + 5 份 `BallTubeUpgradeRecipe` 自定义升级配方（3×2 摆法、耐久加权均值、装药求和封顶、复制中心附魔/修理成本）+ JEI `ICraftingCategoryExtension` 展示；`enchantable/crossbow`（新建）、`durability`、`vanishing` 全 6 件；12 份物品/模型 JSON；zh_cn/en_us 全部名称、tooltip、字幕；未改动任何 PNG。
- **测试**：新建 `BallTubeTest` 覆盖灌装/重量/角度/3D旋转/CD/耐久/资源标签完整性；`NetherSmokeAndGlowTest` 清理旧断言并加 2.0.0.24 部分 A 防线校验；全量 251 例通过。

## 2.0.0.23 —— 根治 super.tick() 触发 beginStick 后同刻掉进 ballTickPost() 误判落定截胡【粘附】（2026-12-24）

- **P0 根因修复**：`BallPhysicsCore.tick()` 在 `super.tick()` 后立即检查 `BasaltSmokeManager.shouldSkipPostTick(stickActive, isDandruffSpraying, isRemoved)`，任一为真即 return，不再让同刻刚 `beginStick()` 清零速度的球被 `ballTickPost()` 误判落定截胡；尖啸 `shriekExtraSteps` 多步循环同样在循环头与每次 `super.tick()` 后加拦截；`ballTickPost()` 入口再双保险拦截。
- **同类防线补齐**：`enterSettledState` 顶部 `if (this.stickActive) return;`；`tickNoGravityStall` 的 `hovering` 补 `&& !this.stickActive && !this.isDandruffSpraying()`；`collideWithNearbyBalls` 入口跳过 `stickActive`、遍历跳过 `other.isStickActive()`（与既有喷烟保护并列）；`BallExtraTraits.shriek` 路径实体扫描过滤正在喷烟球与同射手 5 刻内齐射球（`sameVolleyGraceBlocksHit`），防尖啸+粘附多重射击出膛即粘兄弟球。
- **BasaltSmokeManager**：新增纯函数 `shouldSkipPostTick`；`startStickSpray` 重排为先用 `SmokeCloud` + 循环 `applyStickBoost` 算出最终增强半径/强度，再播音效、执行云团上限淘汰、以最终大半径 `deflectCloud` 推旧云并发 `BasaltSmokePushPayload`，最后加入列表。
- **测试**：`NetherSmokeAndGlowTest` 新增 `skipPostTickAndP0Defenses`（8 种组合真值表、三处 shouldSkipPostTick 防线、enterSettled/悬空/碰撞/尖啸扫描源码校验、startStickSpray 顺序校验）；全量 243 例通过。

## 2.0.0.22 —— 修复多重射击齐射内讧导致烟幕大小不一 + 彻底拆清【粘附】→【头皮屑】两段式（2026-12-24）

- **齐射保护**：`ProjectileDamageLogic` 新增 `SAME_VOLLEY_GRACE_TICKS=5` 与 `sameVolleyGraceBlocksHit(selfTickCount, otherTickCount, sameOwner)`；同射手刚出膛齐射球前 5 刻互免碰撞/粘附，异射手/超时正常运行；`BallPhysicsCore.canHitEntity` 与 `collideWithNearbyBalls` 均接入该保护，并禁止命中/碰撞正在 `isDandruffSpraying()` 的球（自身喷射时 `collideWithNearbyBalls` 直接返回）。
- **两段式拆分**：`BallStickHelper.stickStrikeInner` 的【头皮屑】分支改为纯攒层 `ball.dandruffTriggered=true; ball.dandruffStickStacks++;`（不再提前 `onStick` 开喷）；`BallPhysicsCore` 新增 `dandruffStickStacks` 字段并在重置/喷射结束清零；`tryAnchorStickSmoke` 优先检查 `BasaltSmokeManager.shouldLaunchStickSmoke`，粘附彻底结束后以攒层数调用 `startStickSpray` 一次性从锚点喷满 5 秒，再置喷射态/锚点/结束刻并按需 pendingBurst；保留外部 `dandruffStickEndTick` 兜底兼容。
- **BasaltSmokeManager**：新增 `shouldLaunchStickSmoke(stickStacks, alreadySpraying, phantomReplay)` 与 `startStickSpray(level, anchorPos, owner, sourceBallId, stacks)`（按 stacks 循环 `applyStickBoost`）；`onStick` 等既有签名保留。
- **onHit 兜底**：`onHit` 顶部喷射早退后立即 `rollTraitsOnce()`（服务端），确保贴脸或第 0 刻碰撞时 `stickTriggered`/`FIRED_TRAITS` 已就绪。
- **测试**：`NetherSmokeAndGlowTest` 新增 `sameVolleyGraceAndStickStacks`（齐射 5 刻边界、异射手、shouldLaunchStickSmoke 各分支、源码接线）并更新旧 onStick 断言；全量 242 例通过。

## 2.0.0.21 —— 统一【粘附】+【头皮屑】触发顺序（方案 A）（2026-12-23）

- **方案 A 顺序**：首次碰撞先进入【粘附】（0.5 秒等待 → 逐刻判定并叠加烟幕），记录云团权威 `sprayEndTick` 到 `dandruffStickEndTick`；粘附结束（次数用完/目标消失/耐久耗尽）时若本趟叠过烟且未到期，球就地锚定（零速度、无重力、不可拾取、同步云团原点）把剩余烟幕喷完；喷完若需破碎（耐久耗尽/多重射击子球/`shatterOnSettle`）再真正 `burst()`，否则粘附沉默球轻弹恢复重力落地；0.5 秒等待内目标消失则 `stickSilenced=true`，此后 `enterSettledState`/`burst` 的普通【头皮屑】4 参判定恒 false 不再复活触发。
- **BasaltSmokeManager**：`shouldStartDandruffSpray` 保留 3 参并委托新增 4 参（含 `stickSilenced`）；新增 `shouldAnchorStickSmoke`、`shouldDetachAfterSpray`、`syncEmitterPos`；`onStick` 改为返回 `SmokeCloud`。
- **BallStickHelper**：从 `detachFromStick` 抽出 `finishStickForSmokeAnchor` 与 `applyStickDetachImpulse`；`detachFromStick` 顶部优先 `tryAnchorStickSmoke`；`stickTick` 扣耐久后增加 `ball.isDandruffSpraying()` 早退；`stickStrikeInner` 头皮屑分支记录 `max(dandruffStickEndTick, cloud.sprayEndTick)`；保留荧光/透镜/养育/尖啸/熔融等其余粘附词条。
- **BallPhysicsCore**：新增 `dandruffStickEndTick` 字段与复位；新增 `tryAnchorStickSmoke(level, forceBurst)`（含 `pendingBurst = forceBurst || multishotSide || shatterOnSettle`、同步发射原点）；喷射到期分支按 `shouldDetachAfterSpray` 轻弹或进入静止；`enterSettledState` 与 `burst` 改用 4 参并加粘附锚定拦截。
- **测试**：`NetherSmokeAndGlowTest` 新增 `stickSmokeOrderingAndSilenceGate`（4 参沉默拦截、3 参委托、锚定/脱离纯逻辑、源码接线校验）；全量 241 例通过。

## 2.0.0.20 —— 根治【头皮屑】粒子上限失效、原版 12288 拒收幽灵泄漏与多球并发哑火（2026-12-23）

- **三层根因**：MC 26.3 `ParticleGroup` 在 SINGLE_QUADS 队列 12288 起按平方概率静默拒收新粒子且不调用 `remove()`；被拒收/被 `clearParticles()` 清掉的粒子永久滞留 `ACTIVE_PARTICLES` 形成幽灵泄漏并反顶活粒子；2.0.0.19 放行多重射击后 3~9 球并发叠加原版粒子更易冲破 12288。
- **服务端层（BasaltSmokeManager）**：新增 `MAX_BURST_PARTICLES_PER_TICK=240`、`MIN_BURST_PARTICLES_PER_CLOUD=12`；`sprayCountForBurst` 精简为 `clamp(round(radius*5.0*intensityScale),32,120)`（半径 9/强度 1 每 2 刻 45 颗，50 波 2250 颗）；新增纯函数 `scaleBurstCounts(demands,tickBudget,minPerCloud)`；`onServerTick` 先收集本刻满足 `now <= sprayEndTick && (now-sprayStartTick)%2==0` 的云团与需求，统一预算公平分配后发送 S2C 包，保证多球并发每团有烟且单刻总量受控；新增 `isStaleClientParticle` 心跳判定。
- **客户端层（BasaltAshParticle）**：`MAX_ACTIVE_PARTICLES=6000`（距原版 12288 保留 6288+ 余量）、`MAX_SPAWN_PER_CLIENT_TICK=360`；新增 `spawnClientTick/lastTickClientTick/tickedOnce` 心跳字段与 `pruneStaleParticles`（2 刻未 tick 判拒收幽灵、3 刻停滞判残留，暂停 nowTick 不增不误杀，回收时置 `removed=true` 并移出集合）；`spawnBurst` 先清理幽灵、按客户端刻限流 360，逐粒子 FIFO 淘汰最老粒子；保持 0.28~0.44 尺寸、4 帧贴图、随机旋转、lifetime 2400、虚空清理、末 20 刻淡出与推开逻辑不变。
- **测试**：`NetherSmokeAndGlowTest` 新增 `burstBudgetScaleAndStaleHeartbeat`（scaleBurstCounts 空/负/单球/3球零削减/9球比例/32球保底与总量、isStaleClientParticle 各分支含暂停、常量源码校验）并同步旧数值断言；全量 240 例通过。

## 2.0.0.19 —— 修复多重射击子球无法触发【头皮屑】与【唤魔】（2026-12-23）

- **【头皮屑】放行多重射击子球**：`BallPhysicsCore.burst()` 破碎前拦截条件移除 `&& !this.multishotSide`（保留 `&& !this.isPhantomReplay()`），多重射击射出的玄武岩/含头皮屑组合子球同样先锚定原地喷满 5 秒烟幕再碎裂；喷射期不可拾取、破碎时 `!this.multishotSide` 仍阻止掉材料与变形，零刷球漏洞。
- **【唤魔】放行多重射击子球**：`BallPhysicsCore` 命中窃取附魔条件与 `BallStickHelper` 粘附判定均移除 `multishotSide` 限制（保留 phantom 拦截）；新增纯逻辑 `BallEvocation.canAttemptEvocation(hasEvocation, multishotSide, phantomReplay)` 并接入两处调用，多项测试可验证。
- **其余下界新球**：狱火、下界合金【远古】、荧石【照明】+【荧光】本就不拦截 multishotSide，核查确认保持现状。
- **测试**：`NetherSmokeAndGlowTest` 新增 `multishotAllowsDandruffAndEvocation`（多发射击放行/虚影回放拦截的纯逻辑与源码条件校验）；全量 239 例通过。

## 2.0.0.18 —— 【头皮屑】精简单球喷烟量 + FIFO 淘汰防新球哑火（2026-12-23）

- **精简单波喷射量**：`BasaltSmokeManager` 新增纯函数 `sprayCountForBurst(radius, intensityScale) = clamp(round(max(0,radius)*7.5*max(0,intensityScale)), 48, 180)`；`onServerTick` 改为每 2 刻发 1 波（`(now - cloud.sprayStartTick) % 2 == 0`），普通半径 7~11 每波 52~82 颗，粘附增幅后视觉更猛且单波封顶 180，避免单球瞬间占满粒子池导致新球哑火。
- **FIFO 淘汰**：`BasaltAshParticle.ACTIVE_PARTICLES` 由 IdentityHashMap 集合改为 `LinkedHashSet`（严格插入顺序、add/remove/队头淘汰 O(1)）；`MAX_ACTIVE_PARTICLES` 设为 10000；`spawnBurst` 达上限时 `while (size >= MAX) ACTIVE_PARTICLES.iterator().next().remove()` 淘汰最老粒子，保证新球 100% 流畅喷烟；尺寸微调为 `0.28F + random*0.16F`（0.28~0.44 格）。
- **测试**：`NetherSmokeAndGlowTest` 新增 `sprayCountPerWaveSimplifiedAndFifo`（半径9/强度1→68 在 60~75 且 50 波远低于 10000、增幅更高且封顶 180、下限 48、LinkedHashSet/FIFO/0.28 尺寸/每 2 刻发包源码校验）并更新旧断言；全量 238 例通过。

## 2.0.0.17 —— 【头皮屑】修复粒子半空消失（落地再消 + 防原版队列驱逐）（2026-12-23）

- **粒子寿命与淡出**：`BasaltAshParticle` 寿命由 300 刻提升至 2400 刻（2 分钟安全兜底），任何高度（含粘附 32 格大烟幕）都能完整落到地面；阶段二增加虚空防泄漏 `if (y < level.getMinY() - 8) remove()`；移除半空 `progress > 0.85F` 淡出，改为仅寿命最后 20 刻（`age > lifetime - 20`）线性淡出。
- **防粒子池驱逐**：`MAX_ACTIVE_PARTICLES` 提升为 12000；`spawnBurst` 达上限改为硬拦截 `break`，不再概率降采样，避免冲破 MC 原版 16384 粒子池把半空老粒子挤掉。
- **服务端烟幕尾时长**：`BasaltSmokeManager` 新增纯函数 `tailTicksForRadius(radius) = min(2400, max(400, ceil(radius*2/FALL_PER_TICK)+60))`；`SmokeCloud` 构造、`applyStickBoost`、`deflectCloud`（半径增大时）统一使用 `sprayEndTick + tailTicksForRadius(radius)` 更新 `expireTick`，遮挡轮廓陪伴最上方粒子降落到底。
- **测试**：`NetherSmokeAndGlowTest` 新增 `tailTicksForRadiusMatchesRadius`（11 半径≥660、32 半径在 1920~2400、0/-5→400、超大→2400，粒子寿命/上限/虚空/末 20 刻淡出/硬拦截源码校验）并更新旧断言；全量 237 例通过。

## 2.0.0.16 —— 修复【粘附】对【头皮屑】增幅未生效 + 粒子尺寸回调（2026-12-23）

- **粘附增幅修复**：`BasaltSmokeManager.MAX_CLOUD_RADIUS` 放宽至 `32.0D`，新增 `STICK_RADIUS_STEP=2.5D`、`STICK_INTENSITY_STEP=0.30D`、`MAX_INTENSITY_SCALE=2.5D`；`SmokeCloud` 新增 `intensityScale=1.0D`，`emitterPos` 去掉 final（仅 `onStick` 跟随粘附球位置更新，`deflectCloud` 新烟推旧烟仍严禁修改）；新增 `applyStickBoost(cloud, ballPos, now, sprayTicks)`，同步扩半径/强度并更新 emitterPos/cloudCenter/sprayEndTick/topY/expireTick/lastTick；`onStick` 已有同源活跃云团直接增幅，首次粘附 `startSpray` 后紧接再 `applyStickBoost` 一次；喷射计数改为 `clamp(round(radius*26*intensityScale), 180, 520)`，使增幅可见。
- **粒子尺寸回调**：`BasaltAshParticle` 尺寸从 `0.48~0.84` 回调为 `0.26F + random*0.16F`（0.26~0.42 格），保留 4 帧不规则贴图、随机初始旋转、Y 极轴等面积均匀采样与 1.5 秒/格缓降。
- **测试**：`NetherSmokeAndGlowTest` 新增 `stickBoostAccumulatesToCap`（首次粘附 +2.5 半径/+0.30 强度并同步发射原点、连续 50 次累加至 32/2.5 封顶、`deflectCloud` 不改 emitterPos/sprayEndTick/topY）；全量 236 例通过。

## 2.0.0.15 —— 【头皮屑】4 帧不规则火山灰烟雾贴图 + 消除水平过密带（2026-12-23）

- **4 帧贴图切换**：`particles/basalt_ash.json` 改为 `rotation_craft:basalt_ash_0..3`（设计侧新绘 4 张 16×16 不规则烟絮，旧 basalt_ash.png 已删）；生成粒子随机 `sprites.get(random.nextInt(4), 3)`；构造时赋予随机初始旋转 `roll = oRoll = random*2π`，消除视觉重复规律。
- **消除水平过密带**：阶段一撞到地面或实心方块立即终止喷射（`spraying=false` 且速度全部归零），随后进入阶段二缓降/落地消失，不再贴地水平滑行堆积；`spawnBurst` 改以 Y 为极轴的标准等面积三维球面采样（`dy ∈ [-1,1]`、`horiz=sqrt(1-dy²)`、`dx=horiz cosθ`、`dz=horiz sinθ`），`targetDist=radius*random^0.42`，上/下/侧面/内部均匀饱满。
- **密度微调**：`BasaltSmokeManager` 每刻计数改为 `Mth.clamp(round(radius*26), 180, 300)`。
- **测试**：`NetherSmokeAndGlowTest` 新增 `fourFrameTextureAndUniformSphere`（4 帧全部存在且无 generic_0/big_smoke、Y 极轴采样 20 万样本上下半球/赤道带/高纬带比例均衡、源码旋转/采样/撞地终止/密度断言）并更新旧断言；全量 235 例通过。

## 2.0.0.14 —— 【头皮屑】粒子边长×3 + 恢复完整球体喷射 + 消除推开球壳感（2026-12-23）

- **粒子边长×3**：`BasaltAshParticle` 尺寸改为 `0.48F + random*0.36F`（0.48~0.84 格），仍用纯 `minecraft:generic_0` 与原版银灰白雪配色。
- **恢复完整 3D 球体喷射**：`spawnBurst` 移除贴地 `dy<0` 折返逻辑/`nearGround` 检测；阶段一向下粒子碰到地面或竖直受阻时仅 `yd=0` 保留水平速度贴地扩散（水平受阻分量归零），不再提前切阶段二，直至速度衰减完毕或喷满 18 刻后转入 1.5 秒/格缓降。
- **消除推开球壳感**：`BasaltSmokeManager.onServerTick` 删除前 20 刻每 5 刻重复发送 `BasaltSmokePushPayload`，仅保留 `startSpray` 新建烟幕时 1 次推开包；新增纯函数 `softPushShift(dist, affectRadius, baseRand01)`（近处 1.5~3.7 格、远处 0.3~1.0 格、半径外 0，falloff 下限 0.15）；`BasaltAshParticle.pushParticles` 对 `age>=6` 旧粒子按 `shift` 用 `sprayInitialSpeed(shift, DRAG)` 赋初速并切入阶段一，方向在径向归一化基础上叠加 3D ±0.28 随机湍流后重新归一化，不瞬移/不重置寿命。
- **测试**：`NetherSmokeAndGlowTest` 新增 `softPushShiftNoShell`（近多远少、半径外 0、随机钳制、非递增、内圈最小推力>外圈最大推力、源码无 nearGround/sinceStart 校验）并更新旧断言；全量 234 例通过。

## 2.0.0.13 —— 【头皮屑】纯放大火山灰粒子填满区域 + 下降速度改 1.5 秒/格（2026-12-23）

- **粒子贴图回归纯单帧**：`particles/basalt_ash.json` 仅保留 `"minecraft:generic_0"`（移除 big_smoke_0/3/6/9）。
- **纯放大火山灰粒子**：`BasaltAshParticle` 100% 使用 `sprites.first()`；尺寸 `0.16F + random*0.12F`（0.16~0.28 格）；颜色恢复原版玄武岩三角洲银灰雪系（80% `0xB8B0C0~0xDCD7E2`、20% `0x8A8490~0xA29BA8`）；`baseAlpha=0.88~1.0`；保留贴地折返、球心高速喷射、O(1) 活粒子集合、9500 软上限与新球风源放射推开旧粒子逻辑。
- **下降速度双端 1.5 秒/格**：`BasaltSmokeManager.FALL_PER_TICK` 改为 `public static final double = 1.0D / 30.0D`；`BasaltAshParticle` 阶段二 `yd = -1.0D/30.0D`，撞地检测阈值改为 `Math.abs(y-y0) < 1.0D/60.0D`。
- **喷射量**：`BasaltSmokeManager` 每刻喷射计数改为 `Mth.clamp(round(radius*22), 160, 260)`。
- **测试**：`NetherSmokeAndGlowTest` 新增 `smokePureAshAndFallSpeed`（json 仅 generic_0 且不含 big_smoke、FALL_PER_TICK 精确 1/30、粒子源码尺寸/颜色/速度校验）并更新旧 big_smoke 断言；全量 233 例通过。

## 2.0.0.12 —— 【头皮屑】浓烟幕视觉升级 + 彻底解耦喷射原点与空气粒子推开（2026-12-23）

- **烟幕状态解耦**：`SmokeCloud` 拆分固定 `emitterPos`（喷射原点，绝不被新球移动/重置/打断）、`cloudCenter`（遮挡判定中心）、`sprayStartTick`；`startSpray` 对新旧重叠旧烟仅调用 `deflectCloud` 轻推 `cloudCenter` 并小幅扩大 `radius`（上限 24），绝不改 `emitterPos`/`sprayEndTick`/`topY`；`DeflectCloud` 为纯逻辑供单测。
- **风源与脉冲**：推开包改为 `BasaltSmokePushPayload(freshPos, 0,0,0, fresh.radius+4)` 以新球喷射点为风源；新球喷射前 20 刻内每 5 刻额外发轻推脉冲；喷射包一律从 `emitterPos` 发射，密度提升为 `clamp(round(radius*18),130,220)`。
- **浓烟幕双层粒子**：`basalt_ash.json` 改为 5 帧组合（`generic_0` + `big_smoke_0/3/6/9`）；`BasaltAshParticle` 65% 浓密柔雾团（`big_smoke_*`，0.48~0.82 格，`0x9C95A6~0xC6BECF`，baseAlpha 0.56~0.78）、35% 细腻火山灰雪花（`generic_0`，0.08~0.14 格，`0xD0C8D8~0xECE6F2`，baseAlpha 0.90~1.0）；阶段二严格 `yd=-1/60` 摇曳缓降、落地即消、寿命 300、末 15% 基于 baseAlpha 淡出；`spawnBurst` 贴地检测（下方 0.6 格非空气时把向下 dy 折返压平重归一化）。
- **性能与推开**：`ACTIVE_PARTICLES` 改 `Collections.newSetFromMap(new IdentityHashMap<>())`；活粒子软上限 `9500`（超限按比例跳过）；`pushParticles` 以新球风源为原点、跳过 `age<6` 粒子、对半径内旧粒子沿径向施加约 3~5.5 格漂移的脉冲并短暂回阶段一（不瞬移/不重置寿命）。
- **测试**：`NetherSmokeAndGlowTest` 新增 `smokeDeflectPreservesEmitter`（emitterPos/sprayEndTick/topY 不变、仅 cloudCenter/radius 变化、贴图 generic_0+big_smoke、粒子性能护栏源码校验）；全量 232 例通过。

## 2.0.0.11 —— 【头皮屑】火山灰烟幕粒子与喷射动力学全面重做（2026-12-23）

- **贴图改原版火山灰**：`particles/basalt_ash.json` 改为 `"minecraft:generic_0"`（与原版 white_ash/ash 一致），不再使用旧 mod 贴图（本次未改任何 png）。
- **轻量 S2C 网络包**：新增 `network/BasaltSmokeSprayPayload`（x,y,z,radius,count）与 `network/BasaltSmokePushPayload`（旧中心→推动向量+affectRadius），在 `ModNetwork` 注册 `playToClient`；客户端处理经 `client/BasaltSmokeClientBridge`（`@OnlyIn(Dist.CLIENT)`）隔离，专用服务端零客户端类加载。
- **粒子外观与动力学重做**：`BasaltAshParticle` 尺寸 `0.055~0.10`；颜色 80% 柔和银灰白雪 `0xB8B0C0~0xDCD7E2`、20% 柔和浅灰 `0x8A8490~0xA29BA8`；生成于球心 0.2 格微球内、等面积球面方向、`targetDist=radius*cbrt(rand)`；阶段一初速 `sprayInitialSpeed(targetDist,0.84)`、每刻阻尼 0.84、`hasPhysics=true`、速度²<0.015² 或满 18 刻或碰撞切阶段二；阶段二严格 `yd=-1/60`（3 秒/格）+ `xd/zd` 摇曳 0.008、落地/受阻移除、寿命 300 刻末 15% 淡出；维护 `ACTIVE_PARTICLES`，`remove()`/切换维度清理；`pushParticles` 对旧烟幕范围内活粒子施加向外脉冲并短暂切回喷射态；提供 `spawnBurst` 静态入口并缓存 SpriteSet。
- **服务端烟幕升级**：`BasaltSmokeManager.sprayInitialSpeed` 纯逻辑；喷射期间每刻用 `PacketDistributor.sendToPlayersNear(...,64,...)` 发送喷射包（`count=clamp(round(radius*8),50,110)`）替代旧 `sendParticles`；喷射开始及每 10 刻播放 `FIRE_EXTINGUISH`（音量 0.12F、音调 1.6F）；新烟推开旧烟时发送 `BasaltSmokePushPayload`。
- **测试**：`NetherSmokeAndGlowTest` 新增 `smokeSpraySpeedAndTexture`（drag=0.84 等比级数总行程=targetDist 误差<1e-4、`minecraft:generic_0`、payload 注册与客户端桥接校验）；全量 231 例通过。

## 2.0.0.10 —— 修复 hasTrait 漏映射【头皮屑】【荧光】+ 同步喷射状态 + 荧石球明黄色拖尾（2026-12-23）

- **根因修复**：`BallPhysicsCore.hasTrait(...)` 补全 `TRAIT_DANDRUFF → FLAG_DANDRUFF`、`TRAIT_FLUORESCENCE → FLAG_FLUORESCENCE`，并将映射逻辑抽到纯逻辑类 `BallTraitMapping`（`BallPhysicsCore.hasTrait` 改为 `public static` 委托），`ownedTraits()`/`traitFired` 不再永远扫不到这两条，【头皮屑】破碎/静止前拦截与【荧光】正常激活。
- **喷射状态同步**：`BallPhysicsCore` 新增同步数据 `DANDRUFF_SPRAYING`（`defineSynchedData` 默认 false），提供 `isDandruffSpraying()/setDandruffSpraying(boolean)`，所有启动/结束喷射处改为同步写入；客户端喷射期间使用同步状态冻结、不走客户端 `onHit`/拾取判断。
- **荧石球拖尾**：`redstoneTrailTick()` 增加静止即停发（`if (this.isSettled()) return;`）；新增 `illuminateTrailColor(boolean hasFluorescence, int tint)` 纯逻辑（Core 保留 public static 委托至 `BallIlluminate`）：带【荧光】的球/组合球为明黄色系 `0xFFEE22/0xFFF244/0xFFE010`，其余红石保持红色系 `0xFF2020/0xFF4020/0xE01010`。
- **防漏测试**：`NetherSmokeAndGlowTest` 新增 `hasTraitMapping`（【头皮屑】【荧光】与既有 LOOSE/EVOCATION/ILLUMINATE/MONEY 映射回归 + Core public static 委托校验）与 `illuminateTrailColors`（明黄/红两套颜色与越界 tint），并修正 2.0.0.9 状态机测试的同步字段名；全量 230 例通过。

## 2.0.0.9 —— 【头皮屑】喷射烟幕统一设在静止与破碎前（状态机改造）（2026-12-23）

- **状态字段**：`BallPhysicsCore` 新增 `dandruffPendingBurst`（false=喷完静止 / true=喷完真正破碎）与 `dandruffAnchorPos`（喷射锚定位置），`resetThrowTraitFlags` 同步重置。
- **破碎前拦截**：`burst()` 顶部（尖刺/音效/掉落/discard 之前）：喷射中且未到结束刻直接 return；首次触发 `FLAG_DANDRUFF && TRAIT_DANDRUFF && !isPhantomReplay && !multishotSide` 时置 `dandruffTriggered/dandruffSpraying/dandruffPendingBurst=true`、记录锚点与 `sprayEndTick`、清零速度/滚动、`setNoGravity(true)`、启动烟幕并 return 暂缓破碎。
- **静止前拦截**：`enterSettledState` 对称启动喷射（`dandruffPendingBurst=false`、记录锚点、`setNoGravity(true)`），暂缓 `setSettled(true)`。
- **喷射期间锚定物理**：`tick()` 顶部（`super.tick()` 前）以 `BasaltSmokeManager.sprayAction` 纯状态机驱动：喷射中持续 `setPos(anchor)`、速度归零、`tickCount++`、维持荧光光源并直接 return（不执行常规物理/碰撞）；到期后清空喷射/锚点、恢复重力，`pendingBurst` 为真则立即 `burst()`，否则 `enterSettledState(null)` 正式静止。
- **防重复碰撞与拾取**：`onHit` 顶部、`interact` 右键捡起与 `playerTouch` 在 `dandruffSpraying` 期间直接返回，喷射破碎前 5 秒无法被碰撞触发或白嫖拾取。
- **纯逻辑与测试**：`BasaltSmokeManager` 新增 `SprayAction`（NONE/HOLD/SETTLE/BURST）、`sprayAction(...)` 与 `shouldStartDandruffSpray(...)`；`NetherSmokeAndGlowTest` 新增 `dandruffStateMachine` 验证静止前/破碎前拦截、喷满 5 秒转移与单趟仅触发一次；全量 228 例通过。

## 2.0.0.8 —— 补齐玄武岩球与荧石球的球标签 + 防漏单测护栏（2026-12-23）

- **标签补齐**：`data/rotation_craft/tags/item/balls.json` 与 `balls/solid.json` 末尾追加 `rotation_craft:basalt_ball`、`rotation_craft:glowstone_ball`（2.0.0.7 实际漏写），被 `cuttable.json` 引用后切石机与 JEI 自动识别。
- **测试护栏**：`NetherSmokeAndGlowTest` 新增 `ballTagsCoverNewBalls`，直接读取两份标签并断言 `hellfire_ball`、`magic_quartz_ball`、`netherite_ball`、`basalt_ball`、`glowstone_ball` 全部同时存在。
- **结果**：全量 227 例通过，构建部署 2.0.0.8。

## 2.0.0.7 —— 魔法石英附魔去重 + 数值调整 + 照明静止失效 + 玄武岩球【头皮屑】& 荧石球【荧光】（2026-12-23）

- **附魔书 Tooltip 去重**：`BallEvocation.appendBookTooltip` 删除手动遍历 `STORED_ENCHANTMENTS` 的循环，仅保留 `evocation.book_hint` 提示行（原版 `ItemStack.addDetailsToTooltip` 已自动渲染储存附魔）；组合球继承 `BallItem` 同享去重。
- **数值与狱火球**：圆石5 / 铁6 / 钻石8 / 下界合金11 / 铜6 / 滴水石4 / 回响25；狱火球移除 `FLAG_LOOSE`（去【松散】）。
- **照明静止失效与染色到期**：`BallPhysicsCore` 主 tick 的【照明】条件增加 `&& !this.isSettled()`；新增 `ModAttachments.ILLUMINATE_EXPIRE_TICK`（long，服务端内部），`BallIlluminate.tick` 每刻在区域内记录 `gameTime + illuminateGlowTicks()`；`onEntityTickPost` 通过纯函数 `shouldClearIlluminateColor` 在未发光或到期（即使 `GLOWING` 仍存在）时把 `ILLUMINATE_COLOR` 归零；效果移除/到期也清到期刻。
- **新球与特性**：`ModItems` 新增 `BASALT_BALL` / `GLOWSTONE_BALL`；`BallBehavior` 新增 `FLAG_DANDRUFF = 1<<16`、`FLAG_FLUORESCENCE = 1<<17` 及 `hasDandruff()/hasFluorescence()`，玄武岩球（伤害4/重量6/弹性3/蓄力5/稀有14/无坚固【头皮屑】/BASALT 音）、荧石球（伤害1/坚固20/重量5/弹性3/蓄力3/稀有10/【照明】【荧光】/GLASS 音）；`BallChanceTrait` 新增 `DANDRUFF`/`FLUORESCENCE`（1<<24/25）并纳入 `PER_THROW`；`BallPhysicsCore` 新增 `TRAIT_DANDRUFF`/`TRAIT_FLUORESCENCE` 映射；切球索引追加 24 玄武岩 / 25 荧石，`BallFragments` 与 `Ball3DModels.KEYS` 同步；`BallTooltip` 头皮屑三参（带 desc.dandruff）、荧光两参（无 Shift 描述）。
- **全链路资源**：新增两颗球的配方（十字 `45682`：玄武岩/荧石粉各 4 边+1 中心）、`balls` 与 `balls/solid` 标签、物品/模型/3D(q1-q4)/弩/流星锤/半球/四分片/组合分片 `24..25` 全部 JSON；`ball_half/ball_quarter/combo_ball`（8 处分发）追加 24/25，`flail.json` 与 `crossbow.json` 追加 basalt/glowstone；中英语言新增 4 个名称键 + 头皮屑/荧光词条键（无 desc.fluorescence）。所有贴图沿用设计侧已落盘 png，未改动任何 png。
- **【头皮屑】火山灰烟幕**：新增 `ModParticles.BASALT_ASH` + `particles/basalt_ash.json` + 客户端 `BasaltAshParticle`（3 秒/格匀速下降 `-1/60`、无重力、水平快速阻尼、实体碰撞立即移除、寿命300、末20%淡出）；`RotationCraftClientModBus` 注册 provider；新增 `BasaltSmokeManager`：烟幕半径 7~11 随机、喷射 100 刻、顶部遮挡面喷射后按 1/60 下降、重叠推开/扩半径（上限 24、单维上限 32 团）、每刻 24~40 颗粒子、纯几何 `isBlockedByCloud`；监听 `LivingChangeTargetEvent` 阻断被烟幕挡住的仇恨变更，每 5 刻扫描烟幕内/视线被挡的 `Mob` 清除 `getTarget`/`ATTACK_TARGET`/`NeutralMob` 愤怒；`BallPhysicsCore` 在 `enterSettledState` 首次触发原地喷射并悬停至喷射结束才静止，`burst()` 未触发时原地起独立烟幕；`BallStickHelper` 每次粘附叠加喷射/半径/延时。
- **【荧光】动态光源 + 持续普通发光**：新增 `BallLightManager`：仅替换空气或静态水源为 15 级 `Blocks.LIGHT`（绝不覆盖实体方块），球移动/破碎/拾取/移除/维度卸载立即还原旧状态，每 10 刻兜底清理；`BallPhysicsCore.tick()` 在 `!isTough()` 早退前调用，每 5 刻对半径 `fluorescenceGlowRadius=5` 内活体（排除 owner）施加 `GLOWING`（`fluorescenceGlowTicks=100`），不触碰 `ILLUMINATE_COLOR`；`BallStickHelper` 粘附时同样刷新光源与发光。
- **配置**：`Config` 新增 `basaltSmokeMinRadius=7.0`、`basaltSmokeMaxRadius=11.0`、`basaltSmokeSprayTicks=100`、`fluorescenceGlowRadius=5.0`、`fluorescenceGlowTicks=100`。
- **测试**：新增 `NetherSmokeAndGlowTest`（烟幕几何遮挡/7 球伤害与新球属性/特性与 Tooltip/照明到期/接入与配置校验）并适配旧索引测试，全量 226 例通过。

## 2.0.0.6 —— 【融化】上限单独放行 + 方块火焰粒子修复 + 重写【远古】斩杀消散粒子（2026-12-23）

- **【融化】上限放行**：`BallHeatHelper.ballMaxHeat/clampBallHeat` 新增 4 参 meltThreshold 重载（旧 3 参委托 meltThreshold=0）：带【狱火X】仍优先锁死 X；其他球基础上限 `heatLivingMax`，带【融化】阈值（如冰球【融化500】）单独放行至 `max(实体上限, meltThreshold)`；`BallPhysicsCore.maxHeat()` 传入 `p.meltThreshold()`。
- **方块火焰粒子修复**：粒子调度与传导步长 dt 解耦（每 5 刻独立执行）；预算改为 48 包；轮转起点 `(gameTime/5) % total`；火焰优先两趟环形扫描（先 `heat >= heatScalding` 火焰，再用 `5.0F <= heat < heatScalding` 烟雾补位），仅真正发送时计预算、跳过地下/低温不占额度；上方遮挡判定改为 `!isSolidRender()`（草/花/雪片/铁轨下方可正常冒火）。
- **【远古】斩杀消散粒子重写**：新增双端安全 `ModParticles` 注册 `ANCIENT_PIXEL`（`SimpleParticleType(false)`）并在 `RotationCraft` 构造注册；新增 `assets/rotation_craft/particles/ancient_pixel.json` 与客户端 `AncientPixelParticle`（SingleQuadParticle，1 像素 0.032 / 2 像素 0.058 锐利方块、真实取色、hasPhysics=false、gravity=0、向上加速 0.014 上限 0.42、水平阻尼 0.96、寿命 14~26、前 60% 不透明后 40% 淡出缩小、低亮下限）；`RotationCraftClientModBus` 通过 `RegisterParticleProvidersEvent.registerSpriteSet` 注册 provider。
- **`AncientExecutionClientFx` 重写**：移除 DustParticleOptions；全图遍历贴图（alpha<=128 过滤，ARGB.red/green/blue 取色）缓存 `PALETTE_CACHE`，读不到资源时回退 `DynamicTexture.getPixels()`；资源包重载在 `RotationCraftClient` 清空色板缓存；每刻按碰撞箱体积生成 10~28（普通人型约 14）个彩色像素粒子；维护上一刻处决实体快照，死亡/移除时额外爆发 60~90 个冲天消散粒子。
- **测试**：`HeatConductionTest` 新增融化上限用例（冰球 500 可累积到 500、普通球 200、狱火+冰球锁 50、负值归零、兼容重载），全量 221 例通过。

## 2.0.0.5 —— 球热量上限锁定（狱火球锁 X / 其他球与实体同上限）（2026-12-23）

- **纯逻辑上限**：`BallHeatHelper.ballMaxHeat(hasHellfire, hellfireValue, entityMaxHeat)` 与 `clampBallHeat(...)` —— 带【狱火X】的球上限锁死 X（完整狱火球【狱火50】=50.0F），其他球上限 = `Config.heatLivingMax()`（默认 200.0F），负值钳制回 0。
- **全部写入口封顶**：`BallPhysicsCore` 新增 `maxHeat()`；`setHeatValue` 用 `min(heat, maxHeat())` 并保持 ≥0；`addHeat`/`addConductedHeat` 用 `Math.min(maxHeat(), heat + amount)`；`resetThrowTraitFlags`、`setItem`、`readAdditionalSaveData`（含旧存档 `rc_heat`）在保底 `hellfireInitialHeat` 后同样经 `maxHeat()` 封顶，狱火球精准锁死在 X，普通球无法突破 200。
- **测试**：`HeatConductionTest` 新增上限锁定用例（狱火50、组合【狱火25】、普通200、负值归零、叠加不超限），全量 220 例通过。

## 2.0.0.4 —— 热量传导系统性能优化 + 狱火球长期恒温热源（2026-12-23）

- **方块热循环零实体查询**：`BallHeatHandler.onServerTick` 改为纯方块 6 邻居传导快路径（预创建 `MutableBlockPos`、`Long2FloatOpenHashMap` blockDeltas、6 元素原始数组、`level.isRaining()` 不下雨短路、5 参 `heatMediumOf` 重载、`clearCache` 同步清 `CONDUCT_MEDIUM_CACHE`）；删除 `scaldPlayersStandingOnHotBlocks` 全热方块实体查询，烫脚与方块→实体导热反转到 `onEntityTick`/`conductBallHeat` 的实体侧，按 `isNearHotChunk` O(1) 索引决定是否进入。
- **热区块索引与防雪崩**：`ProspectingHeatData` 维护 `Long2IntOpenHashMap chunkCounts`（新增/移除/反序列化重建，`isNearHotChunk` 查 3×3 区块），`MAX_ENTRIES` 降至 2048；`setHeatAndClean`/`addConductedHeat`/`applyConductedDeltaRaw` 满表拒绝新建，仅 `addHeat` 允许直接遍历 `entries` 淘汰最旧（移除全表 HashMap 拷贝）；`BallHeatConduction` 新增 `MIN_LIVE_HEAT=0.5`、`MIN_SPREAD_SOURCE_HEAT=2.0`、`MIN_SPREAD_DIFF=1.0`、低热归零、向 0 热冷邻居扩散门槛、封闭同温石头兜底冷却、`blockStepTicks`（≤256→2、≤1024→4、否则 10）与 `computeBlockSixFaceStep` 零分配快路径。
- **弹性步长**：方块按活跃数自适应 dt（仅 `gameTime % dt == 0` 步进、速率按 dt 放大）；实体与球固定 dt=4（`tickCount % 4 == 0`），每秒散热速率与 dt=1 一致；实体邻居紧贴查询合并为单次 `getEntities(self, bb.inflate(SHELL), ...)` 并按中心相对位置归面。
- **粒子预算**：方块粒子仅 `heat >= 5.0`、仅上方一格为空气时发射、每 5 刻、`MAX_BLOCK_PARTICLES_PER_BURST=32` 按步长抽样硬上限。
- **狱火球恒温热源**：`BallPhysicsCore.setItem`/`resetThrowTraitFlags` 按 `hellfireInitialHeat` 保底为 `hellfireThreshold`（完整狱火球 50.0F、组合球【狱火X】为 X），`addAdditionalSaveData`/`readAdditionalSaveData` 持久化 `rc_heat`（读取后同样保底）；`BallHeatConduction` 新增 5 参 `computeSixFaceStep(..., preserveSelfHeat, faces)`（环境散失全 0、自身热量不因导热减少但照常向更冷目标输热）；`conductBallHeat` 对 `hasHellfire()` 启用 preserveSelfHeat，仅非恒温球写回扣减自身热量；外部 `setHeatValue`/`tryClearHeat` 仍可用。
- **测试**：`HeatConductionTest` 新增 6 例（dt=1/2/4/10 每秒同速率与守恒收敛、MIN 常量与防雪崩门槛、地下封闭冷却、blockStepTicks 分档、preserveSelfHeat 恒温 50 与目标单调收敛不反超、初始热量 50/X），全量 219 例通过。

## 2.0.0.3 —— 狱火球合并 + 热量传导系统重写（2026-12-23）

- **狱火球合并**：移除 `netherrack_ball` / `magma_ball`，新增 `hellfire_ball`（伤害5/坚固20/重量6/弹性2/蓄力3/稀有16/【松散】/【狱火50】/SoundType.STONE）；配方改为 `["MNM","NMN","MNM"]`（岩浆块 M + 下界岩 N，产出 1）；切球索引前移至 24 颗（21 狱火 / 22 魔法石英 / 23 下界合金），`BallFragments.sources/SHORT_NAME/SHORT_ID`、`Ball3DModels.KEYS` 同步，删除 24 号切片/组合分片与全部 netherrack/magma JSON，重建 hellfire 整套物品/模型/3D/弩/流星锤/分片/组合分发与语言；移除 `FLAG_HIGH_HEAT`、`hasHighHeat`、`BallChanceTrait.HIGH_HEAT`、`TRAIT_HIGH_HEAT` 及全部高热分支与旧配置 `highHeatTransferAmount`。
- **【狱火X】数值类词条**：`Fragment.scaled` 均分、`plus` 相加、`floor` 向下取整、`withThresholds` 保留 out.hellfire、`combineQuad` 份数≥1 取 floor 和、`comboProfileRaw` 写回；命中实体/方块每趟一次 `shouldTriggerHellfireOnHit` → 置 `hellfireIgnited = true` 后 `triggerHellfireSplash(level, ball, X)` 向半径 5 格球形内全实体与非空气方块注入 X 热量（球/生物/其它实体与方块保护检查齐全）+ 熔岩泼洒粒子（LAVA/FALLING_LAVA/FLAME）与 BLAZE_SHOOT；删除旧“热量满阈值/静止满阈值”触发与 `igniteHellfire`；`Config` 删除 `hellfireHeatTransferAmount` 只留 `hellfireIgniteRadius=5.0`；【狱火】不再阻止外部导热/引雷清零（`tryClearHeat` 去拦截），仅在球自身 `canNaturalDecay=false` 时禁止空气/水/雨自然散失。
- **热量系统重写**：新增纯逻辑 `BallHeatConduction`（介质倍率 AIR1/RAIN5/WATER20/DIRT5/STONE10/METAL50/OTHER2；实体导热 5+5×金属甲件数；热量只能从高到低；能量守恒；加热钳制；多步单调收敛；0 热量不开启散热）；`ProspectingHeatData` 新增 `isEmpty/snapshot/addConductedHeat/setHeatAndClean/contains/lastHeatedTickAt/heaterAt`；`BallProspecting` 新增 `countMetalArmorOnly/heatMediumOf`（独立缓存）；`BallHeatHandler` 重写为每刻六面薄壳（0.05 格）传导：玩家/生物/非生物实体、球实体（`ballHeatTick` 经 `conductBallHeat`）、世界方块（双缓冲写回、方块上限、矿石爆破、粒子与烫脚保留），移除旧 1 秒宽限后 0.2 衰减与 5 刻 settle 逻辑；`BallPhysicsCore` 新增 `lastHeatedTick`、`addConductedHeat`（不刷新宽限期），`addHeat` 刷新，`setHeatValue` 钳制>=0并复位引雷边沿，`tryClearHeat` 直接清零复位边沿；`BallHeatHelper.checkExternalHeatThresholds` 供传导/爆发即时结算融化/引雷（不触旧静止狱火）。
- **测试**：更新 `NetherBallsLogicTest`、新增 `HeatConductionTest`（7 例覆盖空气/雨/介质/实体倍率/高到低/守恒收敛/狱火不自然散失/0 热量），全量 213 例通过。

## 2.0.0.2 —— 【狱火100】热量爆发改版 + 5 条下界词条粘附适配与非生物/球实体粘附修复（2026-12-23）

- **【狱火】爆发改版**：狱岩球 `.withHellfire(100)`（Tooltip 自动显示【狱火100】）；保留「热量永不降低」守卫（`canApplyHeatChange` / `tryClearHeat`）与单次触发逻辑。`Config` 移除 `hellfireIgniteTicks`，新增 `hellfireHeatTransferAmount`（默认 150.0，0~1000），`hellfireIgniteRadius` 保持 5.0 并更新注释。`BallHeatHelper.igniteHellfire` 重写：半径 5 格球形范围内所有实体（球实体 `addHeat(150)` + 立即 `checkExternalHeatThresholds`、生物遵守 PVP 保护、其它非生物实体同样加 `PROSPECTING_HEAT`/`LAST_HEATED_TICK`/点燃）与非空气方块（球形筛选 + 区块加载 + 保护检查后 `ProspectingHeatData.addHeat(..., 150, ...)`）注入 150 热量，保留 FLAME/LAVA 粒子与火焰音效；所有调用点先置 `hellfireIgnited = true` 防多球链式递归。
- **粘附修复**：`BallStickHelper.stickTick` 允许非生物实体/球实体目标存活时持续贴附（仅判 `target == null || !isAlive || isRemoved`）。
- **5 条下界词条粘附适配**：`stickStrikeInner` 生物分支新增【远古N】（伤害命中后 `AncientExecutionTracker.onAncientHit`）、【高热】（无视落地条件加 50 热 + 点燃）、【唤魔】（`BallEvocation.tryStealEnchantment` 成功即 return）；非生物/球实体目标新增【高热】传热（球走 `addHeat` + 阈值结算，其它加附件热量）；方块粘附新增【高热】方块加热（保护检查 + `ProspectingHeatData`）；C 段新增【狱火】每刻强制 `igniteHellfire`（先置位防递归）；【耐热】被动生效注释标注。
- **测试**：`NetherBallsLogicTest` 新增 2.0.0.2 断言（狱火100/旧50清理/配置150/守卫保留/链式先置位/粘附存活判定/5 词条适配），全量 211 例通过。

## 2.0.0.1 —— Tooltip 精简与【远古】局部染红、【高热】全实体传热、组合球分片模型补齐（2026-12-23）

- **Tooltip 清理**：【狱火】【高热】【唤魔】不再显示多余 Shift 说明（仅保留常显词条行）；【耐热】保留 `真（合）金不怕火炼` Shift 描述；【远古】改为单行文本，仅 `远古（0:15）` 由 `effectWithDuration` 局部染红，删除拆行 warningLine、整行 RED 与额外 detailLine；中英语言删除 5 个不再使用的键并改写 `entry.ancient` 为 `%1$s / %2$s` 单行格式。
- **【高热】全实体传热**：`BallHeatHelper.checkExternalHeatThresholds` 供外部热源加热球后立刻结算融化/引雷/狱火阈值（静止球亦可触发）；`BallPhysicsCore.onHitEntity` 在 hurtServer 之前对任意实体传热 —— 命中球实体走 `addHeat` + 立即阈值结算，命中生物保留 PVP 保护，命中非生物实体（矿车/船/盔甲架等）同样写入 PROSPECTING_HEAT + LAST_HEATED_TICK 并超过点燃阈值续燃。
- **组合球切片模型**：新增 16 个 `combo_piece_21..24_{1..4}.json`（分别映射 netherrack/magma/magic_quartz/netherite 的 quarter 贴图）；`items/combo_ball.json` 的 gui 与 fallback 共 8 处 combo_slot select 全部补齐 when 21..24 分发。
- **测试**：`NetherBallsLogicTest` 新增外部热源阈值结算（含耐热免疫融化/狱火单次引雷）；`BallTooltipTest` 新增 Tooltip 规则/语言键与组合球分片模型/8 处下发覆盖测试；全量 210 例通过。

## 2.0.0.0 —— 下界维度篇：4 颗新球、5 条新词条、【远古】药水与处决、【引雷】边沿单次触发（2026-12-23）

- **新球（4 颗）**：狱岩球【松散】【狱火50】、熔岩球【松散】【高热】、魔法石英球【魔法】【唤魔】、下界合金球（fireResistant）【穿甲】【耐热】【远古50】；物品注册、配方、切球来源（下标 21..24）、短名/半成品/弩/流星锤/3D 模型、标签与双语语言全部接入；创造栏与 JEI 自动展示。
- **词条模型**：BallProfile 新增 `FLAG_HIGH_HEAT / FLAG_EVOCATION / FLAG_HEAT_RESISTANT` 与 `hellfireThreshold / ancientThreshold` 字段及 helper；BallFragments 全链路透传（阈值切开不缩放、组合取最高；耐热通过 flags 组合 100% 生效且不进 PER_THROW）；BallChanceTrait 新增 HIGH_HEAT / EVOCATION；BallTooltip 补齐 5 条新词条常显与 Shift 描述。
- **【狱火】+【引雷】改造**：BallPhysicsCore 统一 addHeat/tryClearHeat/setHeatValue，带【狱火】拒绝任何降热（含引雷清零）；引雷改为 `shouldTriggerThunder` 满热边沿单次触发，无狱火清零后可再劈、有狱火整趟只劈一次；【狱火】满热冒火焰粒子，命中实体/方块或静止时单次点燃半径 5 格（豁免投掷者、遵守 PVP 保护）。
- **【高热】**：未落地命中实体/方块直接传递 50 热量（实体受 heatLivingMax 封顶，方块经 ProspectingHeatData 加热）；触地那一刻（dir==UP / onGround / settled）仍先加温再置 hasTouchedGround；熔岩粒子持续散发。
- **【唤魔】**：新增 BallEvocation —— 附魔书态判定、`BallAmmo.isBall` 首行拦截（不可手扔/弩/球堆/切石机/流星锤/发射器），BallItem.isFoil 与附魔书 tooltip，命中概率窃取 1 条附魔并生成附魔书态掉落物；BallAnvilHandler 新增附魔书态按原版规则合并（canEnchant、互斥、同级未满 +1）。
- **【耐热】+【远古】**：火/岩浆伤害免疫（球实体 fireImmune + hurtServer、BallHeatHelper 跳过融化、ItemEntity 掉落物经 EntityInvulnerabilityCheckEvent 防火）；ModEffects 注册 AncientEffect（负面，伤害最终 +level%），新增自定义伤害类型 ancient_execution 及其 bypass 标签与中英死亡文本；AncientExecutionTracker 命中赋予/升级【远古】，达到阈值触发永久每秒流失 10% 初始最大生命值处决（附件持久化 + 唯一属性修饰符 + 最后一滴血真伤斩杀/兜底死亡，死亡与重生清理）；客户端 AncientExecutionClientFx 生成纹理取样消散尘埃粒子。
- **配置**：hellfireIgniteRadius=5.0 / hellfireIgniteTicks=100 / highHeatTransferAmount=50.0 / evocationStealChance=0.02 / ancientDurationTicks=300 / ancientDrainPercentPerSec=0.10。
- **测试**：新增 NetherBallsLogicTest（狱火/引雷/高热/唤魔/耐热/远古/碎片透传），全量 207 例通过。

## 2.0.1.19 —— 【沉重】反向回收改为服务端强制拖拽（2026-12-26）

- `pullEntityTowardHeavyTarget` 改为服务端 `ServerPlayer.connection.teleport(PositionMoveRotation, Relative.ROTATION)` / 非玩家直接 setPos 的步进强制拖拽，允许穿墙且保持 `noPhysics=false`。
- 移除旧免摔伤保护与 `onLivingFall`；向下拖拽累计 `fallDistance`，调用 `applyEffectsFromBlocks` 触发沿途危险方块，沿眼睛高度采样窒息方块并 `hurtServer(inWall)`。
- 保留锤头砸地原版重锤同款 `applyMaceLikeFallMitigation`；补充强制步进源码与数学单元测试。

## 2.0.1.18 —— 沉重球添加【穿透20】（2026-12-26）

- `BallBehavior` 的沉重球注册链追加 `.withPenetration(20)`，手掷/弩射/流星锤/球筒与组合球均分、Tooltip 自动兼容。
- 补充沉重球穿透 20 与半/四分之一组合均分（10 / 5）单元测试，并同步双目录 Wiki 词条表。

## 2.0.1.17 —— 【践踏】半倍重锤坠落增伤与锤头砸地重锤式摔落减伤（2026-12-26）

- `BallTrampleHelper` 新增原版重锤分段的一半增伤公式（`trampleMaceDamageRatio` 默认 0.5）；追踪球与主人最大有效下落距离，直接命中实体与落地冲击波均追加增伤，坠落超过 5 格触发重砸音效。
- 【践踏】撞地触发从死代码 `onHitBlock` 移入 `BallPhysicsCore.onHit` 的 BLOCK 分支（顶部命中、非静止/滚动，减速与反弹前以瞬时冲击伤害触发），`setSettled(true)` 保留兜底。
- 锤头砸地且主人坠落 > 1.5 格时按原版重锤流程刹停 Y 速度、设置忽略当前冲量摔伤、同步速度与额外落地粒子并重置摔落距离；移除所有球无条件免摔伤的旧逻辑。
- 补充坠落增伤分段、下落距离与源码契约单元测试。

## 2.0.1.16 —— 修复践踏空中初始蓄力入口并翻倍沉重反向回收速度（2026-12-26）

- 【践踏】初始蓄力缓存按客户端/服务端隔离并处理玩家离线清理；扫描改用无碰撞形状（不被草/花/火把/地毯截断）；补齐球堆、流星锤与单球入口，FlailItem.use 双端捕获。
- 首次撞击方块顶面时以瞬时冲击伤害触发践踏并记录已触发，粘附判定也联动触发；使用结束兜底清理残留蓄力缓存。
- 沉重反向回收速度统一乘 2.0（新配置 `heavyPullSpeedMultiplier`），`heavyPullMaxSpeed` 默认由 1.8 提至 3.6，测试服旧 TOML 同步更新。

## 2.0.1.15 —— 修复【沉重】牵引速度同步（syncVelocity）与抬升/锤头重力（2026-12-26）

- `BallTrampleHelper` 新增统一 `pullEntityTowardHeavyTarget` 与纯向量 `computeHeavyPullVelocity`：方向改为脚底指向目标、离地/撞墙时抬升、写入 `Entity.syncVelocity = true` 与 `needsSync = true`；【践踏】击飞同步补上 `syncVelocity`。
- 沉重锤头收链改用统一牵引并同步线长，同时补回 RETURNING 分支的自身重力、空气阻力、方块碰撞与落地阻尼。
- 磁引手环改用统一牵引并在贴近时交付；普通沉重球回归反转移到 `homingBack` 之前，保持球本体正常重力/碰撞并保留扣耐久、速度缩放与超时逻辑。
- 补充牵引向量单元测试与源码契约断言。

## 2.0.1.14 —— 新增沉重球（践踏/沉重）与流星锤绳长基础数值化（2026-12-26）

- 新增 `rotation_craft:heavy_ball`：伤害 5、耐久 600、重量 7、弹性 0、蓄力 20、稀有度 0、流星锤绳长 60；【践踏】滞空每 4 格空气增加 1 级初始蓄力，落地范围伤害/击飞/地表粒子/重砸音效；【沉重】为唯一特性，不继承组合球。
- 球自动回归、磁引手环主动吸引、流星锤收链对【沉重】方向反转（改为牵引玩家），并加 5 秒免摔伤保护。
- 流星锤绳长纳入 `BallProfile` 基础数值与组合球均值向上取整（30/45/38/53/60）；修复锤头搜索半径、登录清理半径、客户端同步绳长、读档持久化与尖啸阈值 3 处超 30 格暗雷。
- 同步双目录 Wiki 与沉重球资源/模型/标签/配方。

## 2.0.1.12 —— 修复流星锤与联装球筒合成表拒绝堆叠材料（2026-12-26）

- `FlailRecipe` 的 `ballOrNull` 与 `chainOrNull` 去掉 `stack.getCount() != 1` 限制：堆叠的铁链或满耐久球放入合成格均可合成，工作台每次仍只消耗 1 个。
- `BallTubeUpgradeRecipe.matchPattern` 去掉 `stack.getCount() != 1` 限制：联装球筒升级时 5 号位堆叠拴绳（`minecraft:lead`）也可合成，单次与 Shift 批量合成均安全。
- 新增 `StackedRecipeInputContractTest` 源码契约断言。

## 2.0.1.11 —— 修复组合球流星锤 3D 锤头实体与物品图标渲染异常（2026-12-25）

- `Ball3DModels` 新增共享 `comboQuadrantKeys`（含 `COMBO_SOURCES` 兜底），`BallRenderer` 改为复用。
- `FlailHeadRenderState`/`FlailHeadRenderer` 接入组合球四象限 3D 两趟渲染（实心→半透明），无可用模型时才退回原版 2D；【潮涌】水纹与 3D 锁链照常提交。
- 新增 `FlailComboSpecialRenderer`：把组合球四象限合成后按 10×10 球头区域重采样并叠铁链层，提供值语义渲染键、LRU 动态纹理缓存与资源重载清理；`RotationCraftClient` 注册 `rotation_craft:flail_combo`，`items/flail.json` 在 bare 与普通分支补充 `combo_ball` 特例。
- 新增 `FlailComboRenderTest` 覆盖 26 球象限模型/铁链资源、像素映射边界与源码契约测试。

## 2.0.1.10 —— 彻底修复【封印】对生物压制失效（2026-12-25）

- `BallExtraTraits` 扩展封印清除：清 `setLastHurtByMob`、攻击态、拉弓/拉弩等使用物品、中立怒气、苦力怕膨胀、烈焰人蓄火与 Brain `ATTACK_TARGET`/`ANGRY_AT`；新增 `EntityTickEvent.Pre`、`LivingChangeTargetEvent`、`LivingIncomingDamageEvent` 三道拦截，`EntityTickEvent.Post` 去掉 `Enemy` 限制。
- `BlazeAttackGoalMixin` 在攻击 tick 开头检查封印，强制熄火并取消攻击；`BasaltSmokeManager.onMobDamaged` 对被封印生物早退，不再恢复仇恨。
- `BallPhysicsCore.traitFired` 增加服务端懒触发 `rollTraitsOnce`，防止第 0 刻即时命中漏掷词条。

## 2.0.1.9 —— 组合球数值类基础与数值类特性词条合成改为向上取整（2026-12-25）

- `BallFragments` 新增 `ceilValue`（带 1e-9 浮点容差）；二合一/四合一中伤害、重量、弹性、蓄力、不精确度、坚固、感应、磁吸、智慧、电击、穿透、破坏王、招蜂引蝶、滚雪球、狱火全部由向下取整改为向上取整；点金、滋养、粘附与阈值类/布尔类/唯一特性保持原规则，半成品碎片仍保留小数。
- `comboProfileRaw` 与 `toughAfterCombine` 同步改用 `ceilValue`，清除组合球取整用 `Math.floor`；同步 Wiki `球与词条.md` 说明与示例。

## 2.0.1.8 —— 修复切石机中间列表球切片预览与实际放入球对不上（2026-12-25）

- `BallCuttingRecipe` 新增 `shouldKeepCuttingOption` / `previewOptionCount`：不可切球隐藏切片条目，组合球仅保留四分之一条目且预览数量为 1，普通球保留 2/4。
- `StonecutterMenuMixin` 动态同步配方列表：读取球堆内真实球体 `BallClusterItem.asBall`，按 `sourceIndexFor` 重写预览 `FRAGMENT_SOURCE`、数量与显示栈；对球堆/组合球同 ID 换组件强制刷新 `setupRecipeList`；过滤耐久不足/唤魔书/未知来源与组合球半球条目，原版其他配方不动。
- 新增 `StonecutterBallPreviewTest`：纯逻辑、26 颗碎片资源对齐与源码契约测试。

## 2.0.1.7 —— 主防球筒【快速装填】自动装弹（CD 条/饰品栏）+ 主防狗坐下加速/空弹坐下/15% 起身回传（2026-12-25）

- 主防球筒支持【快速装填】（附魔台/附魔书），玩家背包与 Curios 饰品栏内按 `100/80/60` 刻周期自动补 1 组弹药；开始装弹即扣料并记入 `ActiveDefenseAutoReloadState`，到点安全写入，放不下则退回；球种白名单取当前槽内球种、装弹中球种与最近 2 种记忆球种。
- 客户端主防球筒叠加从底向上的半透明白色 CD 条（背包/容器/Curios/快捷栏），弹药数字压在其上；装弹/拦截改组件不触发换手晃动。
- 主防狗装弹按快速装填等级提速（站立 I/II/III=2.5/2.0/1.5 秒），坐下再翻倍（1.25/1.0/0.75 秒）；打空最后一组自动坐下，玩家可右键叫起；自动坐下的狗装填至 `max(2, ceil(15% 总弹药))` 时起身并安全传送至主人附近。
- 新增自动装弹状态组件/附件/4 项配置；补充 `WolfArmorLoadoutTest` 纯逻辑与源码契约测试。

## 2.0.1.6 —— 修复普通/空爆球筒狗不捡球 + 主防球筒狼铠中排 3 格均可放弹药（2026-12-25）

- `ModAttachments` 新增 `DOG_RELOAD_FORCED_SIT`；`WolfTubeAI` 装填前检查狼铠火药并记录强坐标记，缺火药不再坐下 10 秒；装填中补满/取空火药可提前取消，换筒/摘筒仅站起被强制坐下的狗，不误动玩家手动坐下。
- `WolfArmorLoadout` 新增 `hasAnyGunpowder`、`shouldStartTubeReload`、`shouldStandUpAfterReloadCancel`、`canManuallyPlaceBallInSlot`；主防补弹取弹顺序改为中排 1→2→3 从左到右。
- `WolfArmorMenu` 在主防球筒时允许中排三格手动/Shift 快速放入任意球或非空球堆；切回普通/空爆仍只允许主槽放入，已存在副槽球可正常取出消耗；`resetTubeTimers` 恢复强制坐下的狗；`WolfArmorHandler` 装填期主副手均禁止叫起。
- `DogBallBehavior` 捡球目标改为稀有度优先、同稀有度最近、等距实体 ID 稳定决胜，并扩展扫描覆盖狗自身周围（限制主人距离避免跟随瞬移）。

## 2.0.1.5 —— 【头皮屑】仇恨机制平衡（仅起烟瞬间掉仇恨，攻击可重新激怒）（2026-12-25）

- `BasaltSmokeManager` 新增 `clearInitialAggroForCloud`：烟幕生成瞬间一次性清除烟内及视线被遮挡怪物的当前目标、Brain 攻击目标、中立怒气与 `lastHurtByMob`；删除 `onServerTick` 每 5 刻持续清空仇恨的循环。
- 新增 `shouldBlockTargetChange` 与 `PROVOKED_TARGETS` 豁免表：烟幕存续期间仍阻断主动视线索敌，但受到玩家/生物主动攻击后立刻恢复对攻击者的仇恨，并在 20 秒（400 刻）内允许反击；`clearAggro` 补充清空 `lastHurtByMob`。
- `NetherSmokeAndGlowTest` 新增纯判定四组合与源码契约测试；同步本地双目录 Wiki（未推送）。

## 2.0.1.4 —— 修复主防白色拦截轨迹缺失 + 根治超音速拍球秒杀（2026-12-25）

- `ProjectileDamageLogic` 新增 10 参双保护中心重载：主防拦截时把被撞弹射物速度钳制到 `max(原速, 1.2)`、拦截球钳制到 `max(被撞球原速, 2.0)`，并依次避让狗与主人中心，夹缝叠加向上分量并清除水平危险分量。
- `ActiveDefenseSystem` 新增 `spawnInterceptTrail`（每 0.35 格一颗强制可见 CLOUD，8~28 颗），即时与飞行扫掠分支均画白烟；拦截球飞行途中每刻由 `BallPhysicsCore.tick()` 续画，碰撞点前再补最后一段；配置携带者/保护者 UUID 并传双中心。
- `BallPhysicsCore` 球撞球主防分支改走限速双中心偏转，不再走未限速 1D 弹性碰撞；球撞非球弹射物分支与即时拦截同步传双中心；保留 2 参/4 参旧重载。
- `ActiveDefenseAndDeflectionTest` 新增速度钳制、双中心避让与源码契约测试。

## 2.0.1.3 —— 空爆近炸多目标顶点分配（2026-12-25）

- `BallTubeLogic` 新增 `AirburstAssignedSlot` 与 `assignAirburstTargets`：主目标固定第 0 号锚点顶点，其余合法目标按距离由近到远依次占用点积最大的未占用顶点；多余弹药继续随机填充未占用顶点，`targetIndex = -1` 表示自由散射。
- `BallPhysicsCore` 近炸改为收集半径内全部合法存活生物并按包围盒距离升序；`triggerAirburst` 改为目标列表版，逐个给子球绑定 `airburstAimTargetId`，`RELEASE` 阶段沿用既有实时弹道解算分别瞄准各自目标。自然空爆 `FUSE_TIMEOUT` 与 1 参重载保持不变。
- `BallTubeTest` 新增 6 项多目标分配断言（1/3/7/20 数量、重复方向、源码契约）。

## 2.0.1.2 —— 空爆展开棱长改 1 格 + 生物近炸检测范围改 4 格（2026-12-25）

- 空爆子球正十二面体默认棱长 `2.0` → `1.0` 格（理论外接半径约 `1.4013` 格）；`airburstDodecahedronEdgeLength` 范围保持 `0.5 ~ 16.0`。
- 生物近炸默认检测半径 `3.0` → `4.0` 格；`airburstProximityRadius` 范围保持 `0.5 ~ 16.0`。
- 同步测试实例 `rotation_craft-startup.toml` 的已落盘旧值，防止旧配置覆盖新默认值；补充 `BallTubeTest` 默认值与外接半径断言；同步本地双目录 Wiki `球筒.md` / `配置项.md`。

## 2.0.1.1 —— 下界合金球合成配方材料调整（远古残骸 → 下界合金锭）（2026-12-25）

- `netherite_ball.json` 的 `8/4/6/2` 位材料由 `minecraft:ancient_debris`（远古残骸）调整为 `minecraft:netherite_ingot`（下界合金锭）；中心 `5` 位仍为下界合金升级锻造模板，产出 `count: 1` 不变。
- `BallShatterDrops` 按工作台配方反查原料，无需额外 Java 改动；新增 `NetherSmokeAndGlowTest` 配方材料断言。
- 同步本地双目录 Wiki `球与词条.md` 的下界合金球配方描述（两目录逐字一致，未推送）。

## 2.0.1.0 —— 狼铠球筒挂载系统 + 主动防御球筒【多重射击】容量翻三倍（2026-12-25）

- 主动防御球筒（含联装）适用【多重射击】，每格容量 `computeSlotCap(base, true)` = base×3，封顶 64；菜单 5 处上限统一走 `ActiveDefenseBallTubeItem.maxSlotStackOf`。
- 新增 `WolfArmorLoadout`（7 格：球筒 / 主弹药 / 2 副弹药 / 3 火药）、狼铠挂载菜单与 3 行原版风格界面、`WolfArmorHandler`（Shift+右键打开、装填期禁站立、狼铠打碎掉落内部物品）、实体附件与狼铠数据组件。
- 新增 `WolfTubeAI`：普通/空爆球筒远程轮射、坐下 10 秒装火药、装填失败放弃复位；主动防御球筒绕主人不捡球、5 秒补一组弹药、以狗为中心调用 `ActiveDefenseSystem.tickActiveDefenseForEntity` 拦截。
- 狗装备球筒狼铠时 `tierOf` 强制 `Tier.LOW`；捡回同种球优先并入狼铠三格；球筒/空爆装填锁定期间不捡球不开火。
- 新增 `WolfArmorLoadoutTest`（轮射 CD / 副槽门禁 / 多重容量与 UI 贴图 / 源码契约）并更新 `ActiveDefenseAndDeflectionTest`。

## 2.0.0.50 —— 完善空爆球筒：自然空爆底顶点对齐与生物触发弹道必中（2026-12-25）

- `BallTubeLogic` 新增 `AIRBURST_DOWN_ANCHOR` 与 `rotateIcosahedronToAnchor(anchorDir)`（Rodrigues 刚体旋转，保持 20 个顶点与 30 条等长棱）；`pickAirburstDirections` 新增 3 参锚点重载，固定保留第 0 号锚点方向；新增 `solveBallisticAimDirection`，按 MC 离散推进顺序（位移→阻力→重力）扫描并二分求最小正根，超射程取最优兜底，保证不返回零向量或 NaN。
- `BallPhysicsCore` 新增 `AirburstTriggerReason`（`FUSE_TIMEOUT` / `PROXIMITY_ENTITY` / `DEFAULT`）与 `airburstAimTargetId`（NBT `rc_airburst_aim_target`）；近炸优先于定时引信，按包围盒距离选最近合法存活生物，无目标时满 1 秒引信触发正下方对齐空爆。
- 保留 1 参 `triggerAirburst(ServerLevel)`；3 参实现按原因选取锚点：自然空爆对准正下方并固定第 0 子球为底顶点，近炸按「爆心 → 目标中心」对齐并给第 0 子球记录目标 UUID。
- 子球 RELEASE 阶段在停顿结束、真正发射前按目标实时位置/速度（过滤站地残留负重力）、真实初速、重力与阻力精确解算弹道；瞬发【尖啸】直瞄目标中心；保留原 `this.triggerAirburst(shriekLevel);` 协同。
- 新增 `BallTubeTest` 三组测试：正下方几何不变量、五种离散弹道命中/重叠、源码契约；离线测试构建并部署 `2.0.0.50`。

## 2.0.0.49 —— 修复部分球投掷 0 消耗耐久并增加每趟保底扣 1 点护栏（2026-12-25）

- `ProjectileDamageLogic` 新增 `shouldApplyMinimumThrowCost`：仅有限坚固、本趟未扣过、未空爆沉默、非虚影、非锤头时要求保底扣 1 点。
- `BallPhysicsCore` 新增并同步 NBT 字段 `durabilityConsumedThisThrow`；两处 `consumeDurability`、拦截即时结算与 `triggerAirburst` 扣耐久后均置位。
- 修补显性漏扣：`shriekLand` 弹性 0/无面时清零速度后补 `consumeDurability("尖啸")`；`bounceOffEntity` 末尾补 `consumeDurability("反弹")`。
- 新增 `ensureMinimumThrowDurabilityCost()`，并在 `enterSettledState`、`giveTo`、`hurtServer` 隐藏血量归零掉落前调用；`BallReturnHelper.deliverToOwner` 交付前同样调用，碎裂则直接 return 不再交付/掉落完整球。
- `ActiveDefenseSystem` 非 `BallPhysicsCore` 弹药回退构造 `BallProjectile` 时补齐 damage/weight/toughness/bounce。
- 新增 `BallThrowDurabilityCostTest`；离线全量测试通过；部署 `2.0.0.49.jar` 并移除 `2.0.0.48.jar`。

## 2.0.0.48 —— 支持球堆装填主动防御球筒（2026-12-25）

- `ActiveDefenseTubeContents` 新增 `ballCountInSlot`：球堆按内部球列长度计数，普通球按堆叠数计数；`ammoPairs` 按实际球数计算；`consumeOnePair` 识别球堆并逐颗取出最低耐久的一颗，剩余球重新封装为球堆（空则清空），普通球保持原逻辑，同时扣 1 个火药。
- `ActiveDefenseTubeMenu` 新增 `computeClusterInsertCount` 与 `tryInsertFromClusterIntoSlot`：上行球槽允许放入不超过每格上限的球堆，右键拆入 1 颗、左键/Shift 批量拆入至上限，按空槽/已有球堆/普通球三种情形合并或转普通堆叠，并从来源球堆扣减；重写 `clicked` 拦截球堆点击，升级 `quickMoveStack` 支持球堆批量分流，阻止大球堆被原版点击硬塞。
- 新增拆入数量全分支与源码契约单测；离线全量测试通过；部署 `2.0.0.48.jar` 并移除 `2.0.0.47.jar`。

## 2.0.0.47 —— 拦截碰撞即时扣除耐久、不坚固球即时碎裂与完整命中效果（2026-12-25）

- `ProjectileDamageLogic` 新增 `InterceptDurabilityResult` 与 `computeInterceptDurability`：永久坚固 `-1` 不扣不碎，不坚固 `<=0` 碰撞即碎，有限坚固扣除 `1 + max(0, extraCost)`，归零即碎。
- `BallPhysicsCore` 新增 `tryTriggerHellfireOnceAt(level, hitPos)`，原 `tryTriggerHellfireOnce` 委托到球当前位置；重写 `handleActiveDefenseIntercept`：先补掷骰并同步位置，补全【狱火】【脉冲】【尖刺】【尖啸】【引雷】【粘附】、本球材质命中音与拦截音；按上述判定即时扣除耐久/碎裂，碎裂时发送 `ParticleTypes.ITEM` 粒子并调用 `burst()`，未碎裂的【头皮屑】启动标准 5 秒喷烟，移除旧的 `tryAnchorStickSmoke` 与 `consumeDurability` 调用。
- 即时拦截与其它弹射物偏转现在同时设置 `hasImpulse`（26.3 以反射兼容字段，实际以 `setDeltaMovement` + `needsSync` 为保证）、`needsSync`，并对被拦敌方【智慧】球清零 `wisdomLockedTargetId` / `wisdomLockedTicks`。
- 新增拦截耐久全分支与源码契约单测；离线全量测试通过；部署 `2.0.0.47.jar` 并移除 `2.0.0.46.jar`。

## 2.0.0.46 —— 修复主动防御球筒计数显示与解析预判即时拦截（2026-12-25）

- **计数显示/同步**：`ActiveDefenseTubeDecorator.DECORATION_HEIGHT` 由 24 改为 18，新增 `isWithinViewport`，快捷栏槽位恢复显示；颜色显式 `0xFFFFFFFF` / `0xFFAAAAAA`。`ActiveDefenseTubeContents` 紧凑构造对非空 ItemStack 做 `.copy()`，并按槽位长度与 `ItemStack.isSameItemSameComponents` + count 重写 `equals/hashCode`。`ActiveDefenseTubeMenu` 容器维护 `liveSlots` 镜像，get/remove/set/setChanged/clear 全部即时 `syncToStack()` 并 `playerInventory.setChanged()`，修复 Shift 合并堆叠时不写回组件的问题。
- **拦截重构**：`ActiveDefenseSystem` 新增解析预判 `solveIntercept` 与 `InterceptSolution`，移除 `scale(2.0D)` 硬编码；单弹射物按 UUID 永久只尝试一次（200 刻清理超过 1200 刻旧记录）；完整过滤静止箭、已落定/空爆/拦截球、钓鱼钩、经验瓶、友方弹射物与受保护的玩家弹射物；原版弹药回退 `new BallProjectile`；计算交汇点，`timeTicks <= 1.25` 时撒 5 颗 CLOUD 轨迹粒子并立即结算偏转/词条/额外 50 点耐久，否则交给无节流连续扫掠；同一刻允许多个目标逐一拦截。
- **碰撞扫掠**：`BallPhysicsCore` 新增 `resolveImmediateActiveDefenseIntercept`，在交汇点即刻令拦截球与目标弹射物偏转并触发拦截结算；`tick` 对未结算主防拦截球或速度平方 > 4 的球解除 4 刻碰撞节流；球与其它弹射物查询框改为 `new AABB(from, this.position()).inflate(contact + 1.0D)` 整段胶囊，主防拦截球接触半径放宽至 0.9D 并跳过球间 id 顺序限制。
- **测试**：新增 `isWithinViewport`、内容值相等/防御性拷贝、`solveIntercept` 迎面/侧飞/静态靶以及源码契约断言；离线全量测试通过；部署 `2.0.0.46.jar` 并移除 `2.0.0.45.jar`。

## 2.0.0.45 —— 修复主动防御球筒 UI 错位与原版空槽轮廓（2026-12-24）

- 修复 `ActiveDefenseTubeScreen` 直接整张 `generic_54.png` 顶部拼接导致的玩家背包框错位：改为标题栏+2 行箱子（0..53）与原版玩家背包（v=126、高 96）两段拼接，GUI 高度 150。
- 修正 `ActiveDefenseTubeMenu` 四个 Y 常量（18 / 36 / 67 / 125），新增 `slotLeftX(int barrels)` 按原版整格公式水平居中（9 联→8 … 1 联→80），并用它替换旧的 `left` 计算。
- 联装数不足 9 时先用原版灰底抹掉多余凹槽，再逐格贴回居中有效的 18×18 原版单槽贴图；空槽轮廓按 `slot.x, slot.y` 原位绘制（不再减 1）；删除重写的 `extractLabels`，消除标题重影。
- 空槽轮廓图已由猫猫替换为 MC 26.3 原版雪球/火药单色轮廓，本版未修改这两张图。
- 新增 `activeDefenseTubeLayout` 布局单测（4 个 Y 常量、5 个槽位 X、源码契约）。

## 2.0.0.44 —— 狱火修复 + 尖啸 PVP + 球/弹射物碰撞 + 主动防御球筒（2026-12-24）

- **狱火修复**：`ProjectileDamageLogic` 新增 `effectiveVolleyAge`；`BallPhysicsCore` 新增 `airburstReleaseTick`/`airburstVolleyId` 并同步 NBT，空爆子球同批免撞改用释放龄与批次 ID；命中实体与方块时把精确撞击点传给狱火溅射。`BallHeatHelper` 新增 4 参重载，方块加热前只对中心位置做一次 `ServerProtectionGuard.canPlaceOrModifyBlock` 检查，批量写热量后统一 `markDirty()`；`ProspectingHeatData` 条目上限扩容至 16384 并新增不标脏的 `addHeatRaw`。
- **尖啸 PVP**：`BallExtraTraits.shouldSkipShriekTargetByPvp` 接入 `shriekSegment`、`shriekImpactOnly`、`shriekPathOnly` 三处生物循环，玩家目标受 PVP 保护拦截。
- **球 ↔ 弹射物碰撞**：`ProjectileDamageLogic` 新增 `computeProjectileDeflection` 沿法线一维弹性解算并保证被保护方向翻转外推；`BallPhysicsCore.collideWithNearbyBalls` 统一同批免撞与主防拦截球旁路，新增与非 `BallProjectile` 的其它 `Projectile` 连续线段碰撞、速度偏转与穿透防护；主动防御拦截成功时结算狱火/脉冲/尖刺/尖啸/头皮屑并按配置扣除 50 点耐久。
- **主动防御球筒**：新增 `ActiveDefenseTubeContents`（Cod​​ec/StreamCodec 注册为 `ModComponents.ACTIVE_DEFENSE_TUBE_CONTENTS`）、`ActiveDefenseBallTubeItem`、`ActiveDefenseTubeMenu`、`ActiveDefenseTubeScreen`、`ActiveDefenseTubeDecorator`、`ActiveDefenseCurioAccess`、`ActiveDefenseSystem`；注册 1/3/5/7/9 联装物品与创造栏、模型/语言/Curios 三槽标签；新增主防配方（7139 铁锭 + 46 活塞 + 2 侦测器）与 4 张联装升级配方；`BallTubeUpgradeRecipe` 合并内容与 500 基础耐久；界面空槽绘制猫猫新绘 7 张贴图中的两张槽位轮廓，右下角装饰器显示弹药组数并做 16×24 越界保护。
- **配置**：新增 `activeDefenseRadius=5.0`、`activeDefenseSpeedMultiplier=10.0`、`activeDefenseInterceptToughnessCost=50`、`activeDefenseMaxSlotStack=2`。
- **测试与部署**：新增 `BallAirburstHellfireBlockHeatTest`、`ActiveDefenseAndDeflectionTest`；离线全量测试构建通过；部署 `2.0.0.44.jar` 并移除 `2.0.0.43.jar`（未修改猫猫已落盘 7 张贴图）。

## 2.0.0.43 —— 【照明】与【荧光】区域融合批量扫描及动态光源网格优化（2026-12-24）

- **【照明】区域融合**：`BallIlluminate.tick` 改为 O(1) 登记进按维度缓冲 `PENDING_BY_DIM`，新增 `LevelTickEvent.Post` 统一处理；同刻按 `(体素键, owner UUID)` 去重并用 `groundCache` 缓存 48 格地面射线；新增 `sampleVoxelKey`、`clusterIntersectingBounds`、`unionBounds` 纯逻辑，按 4 格 pad 将相交区域融合为连通簇，每簇仅 1 次大 AABB 实体查询，`illuminatedThisTick` 去重后每只生物仅施加一次发光效果/刷新到期/变色同步/2 颗阵营粒子。
- **【荧光】动态光源网格融合**：`BallLightManager` 新增 `LIGHT_CELL_SIZE=3`、`LIGHT_HOLD_TICKS=4`、`MAX_LIGHT_UPDATES_PER_TICK=24`、`lightCellKey`、`shouldExpireLightCell`；`tickFluorescence` 改为按维度缓冲登记；`LevelTickEvent.Post` 按 3×3×3 粗网格共享 15 级光源，已有光源仅刷新活跃刻，失覆盖滞留 4 刻后回收，单维度单刻最多 24 次放置/拆除，所有 `setBlock` 使用 flag 2；发光扫描每 5 刻按区域聚类并去重，同批生物仅施加一次。
- **缓存与拖尾限频**：`BallIlluminate`/`BallLightManager` 提供 `clearRuntimeCaches` 并接入 `BallPhysicsCore.clearRuntimeCaches`；`redstoneTrailTick` 对 `isMultishotSide` 子球拖尾间隔由 2 刻降为 6 刻（主球仍为 2 刻）。
- **测试与部署**：新增 `BallLightClusterOptimizationTest` 覆盖聚类/并集、粗网格负坐标与过期判定、全部源码契约；离线全量 285 例通过；部署 `2.0.0.43.jar` 并移除 `2.0.0.42.jar`。

## 2.0.0.42 —— 球筒贴图方向调整（2026-12-24）

- 所有球筒、联装球筒与空爆球筒贴图已逆时针旋转 90°，炮口统一朝向物品栏左上（仅资源贴图调整，未改动 Java 源码）。

## 2.0.0.41 —— 词条联动与 MC 26.3 `damageCooldownTime` 全面修复（2026-12-24）

- **【尖啸】全面联动**：`BallPhysicsCore` 新增 `tryTriggerHellfireOnce(ServerLevel)` 跨包入口；`BallExtraTraits` 新增 `shouldTriggerAncientOnShriekHurt`、`shouldAvoidSameSideByKindness`、`isProtectedByKindness` 与 `shriekHurtWithTraits`，让尖啸路径/落点伤害接入【远古 N】【狱火 X】【唤魔】【电击 N】【熔融】【魔法】【敛财】【封印】【金光闪闪】【招蜂引蝶 N】【尖刺】；路径/落点每次仅首个触发实体允许生成类词条（`pathSpawnUsed/impactSpawnUsed`），粘附冲击波与虚影路径不额外生成实体，并在唤魔移除球后立即中止；尖啸三条生物循环补【善良】同阵营避友。
- **MC 26.3 无敌帧统一**：`shriekHurt` 改为返回 `boolean`，普通与末影龙部件分支在结算前后清零 `damageCooldownTime` 与 `invulnerableTime`（虚影通道同步保存/恢复龙冷却，普通虚影通道走 `hurtWithContext` 返回值）；`BallShockChain` 保存/清零/失败还原 `damageCooldownTime`；`AncientExecutionTracker` 补处决前清零并新增 `onAncientHit(level, ancientThreshold, killer, victim)` 重载；`MobBallSpecials` 改用 `BallWisdomHelper.isInInvulnerableFrame(victim)` 并在 `onDamagePost` 补接【远古 N】。
- **范围词条【善良】避友**：`BallThunder` 的 `release` 范围/单体伤害与 `collect` 候选过滤均跳过同阵营目标；`BallHeatHelper.triggerHellfireSplash` 对同阵营生物跳过热量注入。
- **【滚雪球】合并补齐**：`BallSnowballHelper` 新增 `hasMergeableSpecialTraits`、`mergeHellfire`、`mergeAncientThreshold`；`mergedProfile` 早退改用新判断（覆盖引雷/熔融/狱火/远古等），并合并狱火与远古阈值。
- **【粘附】三缺口修复**：`BallStickHelper` 命中支持 `EnderDragonPart`（原子龙部件清零冷却后还原速度并继续词条）、普通/虚影通道统一走各自无敌帧处理；【封印】补玩家安全门，【敛财】兼容无 LivingEntity 主人的发射器来源。
- **测试与部署**：新建 `BallTraitSynergyRegressionTest` 覆盖纯逻辑全分支与全部源码契约；离线全量 282 例通过；部署 `2.0.0.41.jar` 并移除 `2.0.0.40.jar`。

## 2.0.0.40 —— 修复【智慧】卡在怪碰撞箱内 0 伤害抽搐（2026-12-24）

- **统一可命中门控**：`BallPhysicsCore` 新增 `isPiercingIgnored(Entity)` 与 `canWisdomHitTarget(Entity)`（目标为 null、已在 `piercingIgnoreEntityIds` 或 `canHitEntity` 返回 false 时一律拒绝），并将 `markEntityHitCooldown` 改为包内可见；新增 `wisdomOverlapTicks` 并在 `clearWisdomOrbitState()`、`onHitEntity()` 清锁处归零。
- **全链路接入**：`BallWisdomHelper` 的 `tryWisdomLock`（怪物主人目标分支与主扫描）、`findHigherTierTarget`、`tickOrbit` 的 `switchTarget` 扫描、`steerLockedTarget` 开头有效性检查全部接入 `!ball.canWisdomHitTarget(...)`，避免锁定穿透免疫/不可命中的目标导致每刻 180° 抽搐且 0 伤害。
- **重叠脱离兜底**：`BallWisdomHelper` 新增 `WISDOM_OVERLAP_STALL_LIMIT=3`、`canWisdomLockCandidate`、`shouldReleaseOverlapStall`；`steerLockedTarget` 在制导转向前检测球与目标碰撞箱 `inflate(0.1)` 重叠，连续 3 刻仍重叠则释放锁、`markEntityHitCooldown(target)`、沿远离目标方向以不低于 0.6 的速度弹开并同步；离开重叠则重置计数；`releaseLock`、`lockOnto`、`launchOrbitStrike` 均清零重叠计数。
- **测试与部署**：`BallWisdomIFrameHoverTest` 新增 `canWisdomLockCandidate` 全分支、`shouldReleaseOverlapStall` 阈值与源码契约断言；离线全量 278 例通过；部署 `2.0.0.40.jar` 并移除旧 `2.0.0.39.jar`。

## 2.0.0.39 —— 【智慧】重锁再武装【尖啸】+ 空爆防钻方块 + 粒子清晰度优化（2026-12-24）

- **尖啸重武装**：`BallWisdomHelper` 新增 `WISDOM_SHRIEK_REARM_COOLDOWN_TICKS=4` 与纯函数 `canRearmShriekOnWisdomLock`；`lockOnto` 末尾及 `launchOrbitStrike` 的 free 分支末尾调用 `ball.tryRearmShriekFromWisdom`。`BallPhysicsCore` 新增 `wisdomShriekRearmCount`、`lastShriekTriggerTick` 与 `tryRearmShriekFromWisdom(ServerLevel)`：首次尖啸空放后记录触发刻并清除普通追踪锁，之后被【智慧】重新锁定/转向时在冷却与总次数（封顶 `profile().wisdom()`、含尖啸/非沉默/非展开/非粘附/非喷烟/非回归门禁）校验通过后重置 `shriekFired/shriekDone` 重新武装，避免一次放空永久退化。
- **空爆防钻方块**：`BallTubeLogic` 新增 `AIRBURST_WALL_MARGIN=0.35`、`AIRBURST_MIN_EXPAND_RADIUS=0.25` 与 `clampedAirburstRadius`；`triggerAirburst` 对每个子球方向用 `ClipContext` 探测到方块距离，按墙面安全余量钳制正十二面体展开半径（极近墙保底 0.25 格）；`tick()` 的 `RELEASE` 分支落位前加入 `noCollision` 自由空气兜底（沿 `-releaseDir` 最多退 4 步、每步 0.35 格，仍碰撞回退 `airburstStageOrigin`），防止解除沉默瞬间卡入方块导致尖啸 0 格截断。
- **粒子与测距**：`BallExtraTraits.shriekSegment` 的 `multishotSide` 短段音波粒子密度改为 `Math.max(3, (int) (from.distanceTo(end) / 1.5D))`；`BallWisdomHelper.findShriekWisdomTarget` 统一使用 `candidate.getBoundingBox().getCenter()` 作为测距中心（`isShriekCandidateInRange(point, candCenter, wisdomRadius)` 与距离排序一致）。
- **测试与部署**：`BallShriekWisdomRefractTest` 新增 `canRearmShriekOnWisdomLock` 全分支及源码契约；`BallTubeTest` 新增 `clampedAirburstRadius` 无墙/靠墙/极近保底断言与源码契约；离线全量 276 例通过；部署 `2.0.0.39.jar` 并移除 `2.0.0.38.jar`。

## 2.0.0.38 —— 空爆子球三阶段改造：沉默展开正十二面体 → 顶点停顿 → 原速齐射（2026-12-24）

- **正十二面体几何与阶段纯逻辑**：`BallTubeLogic` 新增 `dodecahedronCircumradius(edgeLength)`（R = a·√3·φ/2，a=2 时约 2.8025 格，20 个顶点恰好 30 条棱长 2.0）、`AirburstStagePhase{EXPANDING,PAUSING,RELEASE}`、`AirburstStageStep` 与 `computeAirburstStageStep`（匀速直线到顶点 → 顶点精确停顿 → RELEASE）。
- **配置**：`Config.ball_tube` 新增 `airburstDodecahedronEdgeLength=2.0`（0.5..16.0）、`airburstExpandTicks=8`（1..100）、`airburstPauseTicks=6`（0..100）及 getter。
- **核心状态机**：`BallPhysicsCore` 新增同步字段 `DATA_AIRBURST_STAGING` 与 `isAirburstStaging/setAirburstStaging`、服务端阶段字段（origin/dir/speed/radius/ticks/expand/pause）与 `startAirburstStaging`；`triggerAirburst` 改为让每颗子球从母球位置沿分配方向启动沉默展开（保留 `multishotSide`、初始耐久及全部属性继承）。
- **tick 三阶段**：紧接 replay 检查后先驱动空爆阶段——客户端按同步速度推进位置并保持无重力/无碰撞；服务端逐刻按 `computeAirburstStageStep` 展开、顶点停顿，RELEASE 时解除沉默/恢复物理重力、清空阶段字段并调用 `shoot` 原速齐射，本刻穿透执行常规 tick 让【尖啸】/【智慧】等词条正常爆发。
- **全链路沉默防护**：`canHitEntity`（自身与对方）、`hitTargetOrDeflectSelf`、`onHit`、`onHitEntity`、`collideWithNearbyBalls`、`canEnterSettledState`、`getAirDrag` 均对 staging 状态生效；实体 NBT 持久化 `rc_airburst_staging` 及 origin/dir/speed/radius/ticks/expand/pause，读档缺 origin/dir 时安全解除沉默。
- **测试与部署**：`BallTubeTest` 新增正十二面体顶点/30 棱几何验证、三阶段步进（8 刻展开 + 6 刻停顿 + RELEASE）与源码契约断言；离线全量 273 例通过；部署 `2.0.0.38.jar` 并移除旧 `2.0.0.37.jar`。

## 2.0.0.37 —— 【尖啸】未被阻挡时射程上限调整为 64 格（2026-12-24）

- `Config.shriek.maxRange` 默认值由 `256.0` 改为 `64.0`（保持可配置范围 `8.0..4096.0`）；`BallExtraTraits.SHRIEK_MAX_RANGE` 常量及注释同步为 `64.0D`，并更新 `FlailHeadEntity` 相关说明，明确未被方块阻挡时沿射线最多 64 格收尾，撞墙仍按实际碰撞点结算与反射。
- 同步测试客户端旧配置 `rotation_craft-startup.toml` 的 `maxRange = 256.0 → 64.0`，避免 NeoForge 保留旧值覆盖新默认值。
- `BallShriekWisdomRefractTest` 增加默认 64 格断言；离线全量 270 例通过。

## 2.0.0.36 —— 修复【尖啸】+【智慧】追踪与折射失效（2026-12-24）

- **远距候选与视线**：`BallWisdomHelper` 新增纯函数 `isShriekCandidateInRange`（严格以当前射线点 `point` 为圆心判断智慧半径）与 `findShriekWisdomTarget`，移除原 `steerToward` 的 64 格发射点距离门，补上从当前射线点到候选包围盒中心的方块视线 `ClipContext` 检测（仅 MISS 可选），保留排除集与 `isBetterCandidate` 优先级排序；`steerToward` 直接委托 `findShriekWisdomTarget` 并返回指向目标胸口中心的单位向量。
- **统一接口**：`BallPhysicsCore` 新增 `public int getWisdomRemainingForShriek()`（未初始化 -1 按 profile 智慧次数计算，最低 0），供尖啸读取本趟智慧折射额度。
- **撞墙反射顺序**：`BallExtraTraits` 新增 `computeShriekPostBounceDir(incomingDir, faceNormal, steeredDir)` 与 `projectOntoSegment`；撞墙时先按入射方向做镜面反射得到离墙起点，再以 `steerPathWithExclude` 判断追踪方向，只有追踪方向确实朝向墙外（dot > 0.05）才采用，否则回退镜面反射，修复先转向后反射导致射回地下/墙内的问题。
- **空中追踪与连锁折射**：重构 `shriek()` 射线循环，维护 `shriekVisited`、`wisdomRefractLeft`、`wisdomRefractTotal = max(SHRIEK_WISDOM_MIN_SEGMENTS, getWisdomRemainingForShriek())`、`maxSteps = maxBounces + total*2 + 2`，每步先检索智慧：
  - 分支 A：当前射线点半径内有未访问目标则直接朝目标胸口夹取并折跃命中、记入 visited、扣折射额度；未撞墙且仍有射程与穿透额度时消耗穿透并推进到目标中心继续连锁下一只；
  - 分支 B：沿当前段胶囊扫描中途进入智慧半径的目标（`projectOntoSegment` 取最小 t、垂直距离 ≤ wisdomRadius、拐点到目标无遮挡），段截断到拐点并以 `triggerImpact=false` 只铺音波路径与路径伤害，下一轮由分支 A 折向贯穿，实现怪群间连锁折射。
- **空中不误爆**：`shriekSegment` 新增 `triggerImpact` 参数，仅 true 时结算落点 10 格范围伤害、debuff、`WARDEN_SONIC_BOOM` 音效与 `shriekBurst` 球壳粒子；空中折射拐点传 false。
- **测试与部署**：新建 `BallShriekWisdomRefractTest` 覆盖反射方向优先级、投影、远距候选范围与源码契约；离线全量 270 例通过；部署 `2.0.0.36.jar` 并移除 `2.0.0.35.jar`。

## 2.0.0.35 —— 粘附、尖刺与逆流虚影独立无敌帧同步适配 MC 26.3 `damageCooldownTime`（2026-12-24）

- **全仓补齐**：同步修复 4 处仍仅操作旧 `Entity#invulnerableTime` 的无敌帧逻辑，全面兼容 MC 26.3 `LivingEntity#damageCooldownTime`：
  - `BallStickHelper.stickStrikeInner`：伤害前同步清零 `living.damageCooldownTime = 0`。
  - `BallStickDamageGuard.onIncomingDamage`：伤害前同步清零 `event.getEntity().damageCooldownTime = 0`。
  - `DripstoneShard`：判断 `living.damageCooldownTime > 0 || living.getInvulnerableTime() > 0`，并保存/清零/失败恢复 `damageCooldownTime`。
  - `PhantomIFrameTracker.hurtWithIndependentIFrames`：在 `try/finally` 前后同步保存/清零/恢复 `target.damageCooldownTime`。
- **测试**：`BallWisdomIFrameHoverTest` 新增 `mc263DamageCooldownContracts` 覆盖上述 4 处源码契约。

## 2.0.0.34 —— 修复 MC 26.3 无敌帧字段迁移导致【智慧】球壳环绕第 0 刻退出的致命问题（2026-12-24）

- **根因定位**：反编译 MC 26.3 `LivingEntity` 字节码确认，原版受伤无敌帧已从 `Entity#invulnerableTime` 迁移至 `LivingEntity#damageCooldownTime`（受伤时置 `20`，`> 10` 拦截伤害）；`Entity#getInvulnerableTime()` 受伤后恒为 `0`，导致 `BallWisdomHelper.tickOrbit` 在进入环绕的第 0 刻就误判无敌帧已结束、立刻退出环绕重击，`BallPhysicsCore.onHitEntity` 的 `targetWasInIFrame` 也恒为 `false`。
- **修复**：`BallWisdomHelper` 新增 `effectiveInvulnerableTicks(damageCooldownTime, entityInvulnerableTime)`、`invulnerableTicksOf(LivingEntity)` 与 `isInInvulnerableFrame(LivingEntity)`，统一取 `Math.max(entity.damageCooldownTime, entity.getInvulnerableTime())`；`BallPhysicsCore.onHitEntity` 改调 `BallWisdomHelper.isInInvulnerableFrame(iFrameCheck)`。
- **测试**：`BallWisdomIFrameHoverTest` 补充 `effectiveInvulnerableTicks` 与 `damageCooldownTime` 源码契约断言。

## 2.0.0.33 —— 【智慧】球壳环绕 3D 散开、丝滑步进与防擦地精修（2026-12-24）

- **平射叉积散开修复**：`BallWisdomHelper.computeOrbitAxis(rel, bounce, seed)` 在叉积退化或接近纯水平（`|cross.normalize().y| < 0.15`）时统一启用 `seed`（黄金角方位角 + 6.3°~18° 倾角 + 奇偶正反旋向）散开，并把最大轨道倾角从 25° 收紧到 18°（`MIN_ORBIT_AXIS_Y=cos(18°)`），彻底避免多球平射时挤在同一条擦地平面。
- **丝滑角步进与防擦地钳位**：新增 `ORBIT_MAX_THETA_PER_TICK=0.135π`（约 24.3°/刻）、`ORBIT_MIN_THETA_PER_TICK=0.18`（约 10.3°/刻），`computeOrbitNextPos` 新增 6 参重载支持 `minY` 底部安全高度钳位（保持 3D 球壳半径严格等于 2.0）；`tickOrbit` 传入 `target.getY() + 0.35D`，并在目标失效/死亡/卸载时同步清理 `clearOrbitStrikeReservation`。
- **环绕免除空气阻力**：`BallPhysicsCore.getAirDrag()` 对 `this.isWisdomOrbiting()` 返回 `1.0F`，消除原版 `applyInertia()` 的 `0.99` 减速导致的客户端/服务端位置偏移与微抖。
- **测试**：更新 `BallWisdomIFrameHoverTest`（18° 倾角、6 个不同 `seed` 的平射轴互不相同、丝滑角速度区间、`minY` 钳位恒定 2.0 半径、近距平滑扩张与新源码契约）。

## 2.0.0.32 —— 【智慧】多球环绕随机轮流突袭 + 3D 散开 + 防互撞（2026-12-24）

- **单目标随机轮流突袭**：`BallWisdomHelper` 新增 `ORBIT_STRIKE_RESERVATION_TICKS=10`、`WISDOM_ORBIT_MAX_TICKS=240`、`selectRandomOrbitStrikerIndex`、`isOrbitStrikerReservationActive` 与按维度隔离的 `ORBIT_STRIKE_RESERVATIONS`（WeakHashMap）预约表；`tickOrbit` 保留 2 格内其他目标转火为最优先，在目标无敌帧结束时从当前环绕该目标的候选球中随机仅派 1 颗 `launchOrbitStrike` 俯冲，其余继续留在 2 格球壳等待下一轮，突袭预约 10 刻内防止重复派球。
- **3D 立体散开**：`computeOrbitAxis` 新增 `seed` 三参重载（两参兼容委托 seed 0），共线退化时按实体 ID 生成倾角约 6°~25°、正反旋向交替的分散轴；`enterOrbit` 使用 `ball.getId()` 计算轴，避免多球同向齐射叠成一颗。
- **禁止环绕球互撞**：`BallPhysicsCore.canHitEntity` 对 `BallPhysicsCore` 分支增加 `this.isWisdomOrbiting() || otherBall.isWisdomOrbiting()` 直接屏蔽；`ballTickPost` 在环绕时跳过 `collideBallsTick()`；`collideWithNearbyBalls` 遍历其他球时跳过任一方处于环绕态的碰撞。
- **命中清理预约**：`onHitEntity` 在 `hurt == true` 且命中 `LivingEntity victim` 时调用 `BallWisdomHelper.clearOrbitStrikeReservation(serverLevel, victim.getUUID())`，让后续目标未被命中时不再被残留预约阻塞。
- **测试**：`BallWisdomIFrameHoverTest` 新增随机索引边界、预约有效期、三参轴分散/正反旋向与源码契约断言；全量 265 例通过。

## 2.0.0.31 —— 修复【智慧】半径 2 格球壳环绕未生效（2026-12-24）

- **智慧次数懒初始化**：`BallPhysicsCore` 新增 `ensureWisdomUsesInitialized()`，在 `rollTraitsOnce()`、`onHitEntity()` 伤害/环绕判定前及 `ballTickPost()` 初始化位置调用；修复首次直击时 `wisdomUsesLeft == -1` 导致 `shouldEnterOrbitAfterHit` 的“仍可追踪”判定恒为 false、无法进入环绕及影响发光倍率的问题。
- **环绕轴倾角钳制**：`BallWisdomHelper.computeOrbitAxis` 在叉积退化时直接返回竖直轴 `(0,1,0)`；并对一般轴把 `|y|` 钳制到 `MIN_ORBIT_AXIS_Y=cos(25°)` 以上，确保轨道平面相对水平面倾角 ≤25°、半径 2 格最低点仅低于目标中心约 0.845 格，杜绝钻地。
- **球壳步进平滑**：`computeOrbitNextPos` 增加径向平滑扩张（`curDist + max(speed, 0.85)` 渐进到半径，最多 1~2 步）并把单刻角步进钳制到 `0.12..0.24π`，保留原始弹开速度存储于 `wisdomOrbitSpeed`，修复无敌帧窗口内大折线/径向瞬移。
- **环绕方块保护与客户端同步**：新增同步字段 `DATA_WISDOM_ORBIT_TARGET_ID`（默认 -1）及 `get/setWisdomOrbitTargetEntityId`、`isWisdomOrbiting`，在 `clearWisdomOrbitState`/`enterOrbit`/`clearOrbit` 维护双端 ID；`shouldIgnoreOrbitCenterCollision` 同时匹配服务端 UUID 与客户端同步 ID；`onHit` BLOCK 分支在 `isSettled()` 之后保护环绕态（翻转环绕轴、安全退墙、清速后 `return`，不触发 bounceOff/扣耐久）；`canEnterSettledState()` 对环绕态返回 false；`ModEntities.BALL` 的 `updateInterval(10)` 改为 `2`。
- **测试**：更新 `BallWisdomIFrameHoverTest`（轴倾角 ≤25°、球壳 2.0 多步稳定、高速单步 ≤0.25π、近距 0.4 格 1~2 步扩张、源码契约）；全量 261 例通过。

## 2.0.0.30 —— 【智慧】升级为「半径 2 格 3D 球壳轨道环绕」机制（2026-12-24）

- **Config.wisdom**：新增 `orbitRadius`（默认 `2.0`，范围 0.5..8.0）与 `orbitSwitchRadius`（默认 `2.0`，范围 0.5..10.0）及 getter `wisdomOrbitRadius()` / `wisdomOrbitSwitchRadius()`。
- **BallPhysicsCore**：新增球壳环绕状态字段 `wisdomOrbitTargetId / wisdomOrbitSpeed / wisdomOrbitAxis / wisdomOrbitTicks / wisdomOrbitFreeReattack / pendingWisdomOrbitTarget / pendingWisdomOrbitFreeReattack`，在 `setSettled(true)` 与 `resetThrowTraitFlags()` 清零；新增 `clearEntityRehitCooldown(Entity)`；三处碰撞门由 2.0.0.29 的无敌帧拦截改为 `shouldIgnoreOrbitCenterCollision`（仅环绕态屏蔽环绕中心，非环绕态正常撞击原版无敌帧高伤叠加）。
- **命中结算**：`onHitEntity` 记录 `targetWasInIFrame`，发光目标倍率延后清零（仅 `hurt == true` 才清 `wisdomUsesLeft/wisdomTargetGlowing`，否则恢复 `wisdomHitMultiplier=1`），命中后按 `shouldEnterOrbitAfterHit` 登记环绕目标（`hurt` 且仍可追踪，或 `!hurt && iFrame` 免费再攻）；反弹路径在 `bounceBack()` 取得真实速度后调用 `enterOrbit`，`friendlyBounced` / 穿透继续 / 破碎分支清空 pending。
- **BallWisdomHelper**：撤除 2.0.0.29 在 `lockOnto` / `steerLockedTarget` 的无敌帧提前 return；新增 `shouldEnterOrbitAfterHit`、`shouldIgnoreOrbitCenterCollision`、`computeOrbitAxis`、`computeOrbitNextPos`、`enterOrbit`、`tickOrbit`、`clearOrbit`；环绕半径 2 格、保留弹开速度且无重力，2 格内近距转火（排除中心/主人/载具/无敌帧/冷却并检查遮挡），无敌帧结束退出环绕并清防粘连冷却后以不低于原速再次锁定攻击（免费再攻分支不额外扣次数）；`stillTracking` 纳入环绕目标。
- **测试与配置**：`BallWisdomIFrameHoverTest` 更新为 2.0.0.30（纯函数分支、球壳半径与步进、源码契约）；全量 261 例通过。测试客户端 TOML 本版无新增配置项需同步。

## 2.0.0.29 —— 优化【智慧】：锁定目标处于无敌帧时保持无重力惯性漂浮、免碰撞伤害（2026-12-24）

- `BallWisdomHelper` 新增纯函数 `isInInvulnerableFrame(int)`（`invulnerableTime > 10`）与 `shouldBlockHitOnLockedIFrame(hasWisdom, isLockedTarget, targetInIFrame, isPhantomReplay)`，以及实体判定 `shouldIgnoreLockedIFrameCollision(ball, target)`（仅带【智慧】、锁定同一目标、目标处于无敌帧且非虚影回放时生效）。
- `BallPhysicsCore` 在 `canHitEntity`、`onHit`（实体碰撞）、`onHitEntity` 三处碰撞入口接入该护栏：无敌帧期间碰撞零伤害、不反弹、不扣耐久、不消耗发光倍率、不解除锁定。
- `lockOnto`：完成锁定记录与成就后，若目标处于无敌帧且非虚影回放，仅开启并保持 `setNoGravity(true)` 后直接 return，不清零/不改速度；`steerLockedTarget`：通过全部存活/加载/视线/超时校验后、转向计算前插入同样的无敌帧分支，仅 `setNoGravity(true)`、`wisdomNoTargetTicks=0`、`wisdomHitGrace=max(...,2)` 后 return，保持无重力惯性漂浮；无敌帧结束后恢复原有制导。转向时若球心与目标胸口 `aim` 几乎重合（`direction.lengthSqr() <= 1e-6`），用兜底单位方向 `(0,-1,0) * speed` 并 `needsSync=true` 确保立刻恢复命中。
- 新建 `BallWisdomIFrameHoverTest`：覆盖无敌帧阈值 11..20/0..10、`shouldBlockHitOnLockedIFrame` 全分支，以及三处碰撞入口、`lockOnto`/`steerLockedTarget` 无敌帧分支无 `Vec3.ZERO` 的源码契约；全量 258 例通过。

## 2.0.0.28 —— 修复联装/空爆球筒发射回响球丢失本体 + 空爆与尖啸协同 + 退墙 bug 修复（2026-12-24）

- **强加载票据与配额**：`BallPhysicsCore` 强加载票据申请改为 `this.returnToOwner && !this.multishotSide`，禁止多重射击/空爆的侧翼分身抢占玩家配额；`Config` 默认 `maxForcedChunksPerPlayer=12`、`maxForcedChunksPerLevel=64`。
- **尖啸射线模拟距离护栏**：`BallExtraTraits.clipToLoadedOnly` 沿途优先要求 `level.isPositionEntityTicking(p)`，起始 16 格内退回 `level.isLoaded(p)` 防误截，避免回响球尖啸把本体送入边缘休眠区块导致丢失。
- **空爆与【尖啸】/【忠诚】协同**：常规空气爆检测增加 `!homingBack && !shriekDone` 防回归途中误爆；`ballTickPre` 尖啸门禁增加 `!airburstSilenced`；尖啸算完 `shriekDone=true` 后若仍处于 `airburstArmed` 且未沉默/未移除/未粘附则立即在落点调用 `triggerAirburst`；`triggerAirburst` 非销毁分支清理 `homingBack=false`、`noPhysics=false`、`setNoGravity(false)`，保留扣除 20 耐久后的剩余耐久供【忠诚】/【空气动力球】沉默本体正常回收。
- **分身回响球粒子降载**：`shriekSegment` 对 `isMultishotSide` 球将 SONIC_BOOM 粒子间隔放宽为每约 2.5 格一颗；`shriekBurst` 新增 `lightweight` 重载，分身球 `points=8`、普通球保持 24；伤害/击飞/效果逻辑不变。
- **退墙修复**：`resolveSafeContactPos` 去掉 `noCollision` 的错误取反，改为返回第一个真正无碰撞的安全候选点。
- **测试与配置**：`BallTubeTest` 新增 2.0.0.28 源码防线断言；全量 255 例通过；同步更新测试客户端 `rotation_craft-startup.toml` 的 `maxForcedChunksPerPlayer=12`、`maxForcedChunksPerLevel=64`。

## 2.0.0.27 —— 空爆延时改为 1 秒 + 同步测试客户端旧配置（2026-12-24）

- `Config.ball_tube.airburstFuseTicks` 默认值由 `80`（4 秒）改为 `20`（1 秒）；`BallTubeTest` 增加默认值 20 的源码断言，并确认 `spreadDegrees` 默认 `10.0D`。
- 同步测试客户端旧配置 `D:\Minecraft\.minecraft\versions\26.3-NeoForge测试\config\rotation_craft-startup.toml`：`spreadDegrees = 15.0 → 10.0`、`airburstFuseTicks = 80 → 20`，防止 NeoForge 保留旧值覆盖新默认值。
- 全量 254 例测试通过。

## 2.0.0.26 —— 空爆子球初速调整为 1 倍基础初速（2026-12-24）

- `Config.ball_tube` 新增 `airburstChildVelocityMultiplier`（double，默认 `1.0`，范围 `0.1..20.0`，注释「空爆子球相对球基础物理初速的倍率」）及 getter `airburstChildVelocityMultiplier()`。
- `BallTubeItem`：母球出膛速度保持 `物理初速 × ballTubeVelocityMultiplier(3.0) × 极速倍率`；空爆子球 `armAirburst` 的重发射初速改为独立按 `profile.physicalVelocity() × airburstChildVelocityMultiplier(1.0) × swiftnessMul` 计算，不再沿用母球的 3 倍初速。
- `BallTubeTest` 补充断言：Config 存在该配置项且默认 `1.0D`；`BallTubeItem` 使用 `Config.airburstChildVelocityMultiplier()` 传入 `armAirburst(ball.getToughness(), airburstChildSpeed)` 且母球仍用 `Config.ballTubeVelocityMultiplier()`；全量 254 例通过。

## 2.0.0.25 —— 移除十一联装、偏转角改回 10°、修复联装配方拴绳漏判 + 新增「空爆球筒」系列（1/3/5/7/9 联装）（2026-12-24）

- **部分 A**：移除 `ball_tube_11` 的物品注册、物品/模型/配方 JSON、附魔标签、创造页与中英文本地化（对应 png 已由美术侧删除）；`Config.ball_tube.spreadDegrees` 默认改回 `10.0`；`BallTubeUpgradeRecipe` 修复 3×2 中 5 号拴绳格 `ry==0&&rx==1` 被误判为空导致联装无法匹配的 bug，并新增 `side` 字段（Codec/StreamCodec）复用同一序列化器支持普通/空爆两套联装配方；现有 4 份普通联装 JSON 补 `"side":"rotation_craft:ball_tube"`；JEI 扩展改为按 `side()/center()/result()` 动态渲染。
- **空爆球筒**：新增 5 件物品 `airburst_ball_tube / _3 / _5 / _7 / _9`（`new BallTubeItem(props..., barrels, true)`，不可堆叠、800 耐久、铁锭修复、UseEffects 免减速），`BATTLE` 创造页按 1/3/5/7/9 展示；`Config.ball_tube` 新增 `airburstChargeCapMultiplier=4`、`airburstChargeCostMultiplier=20`、`airburstFuseTicks=80`、`airburstProximityRadius=3.0`、`airburstToughnessCost=20`。
- **空爆逻辑**：`BallTubeItem` 扩展 `airburst` 字段/三参构造/isAirburst；装药上限 `base*4`（1/3/5/7/9 默认 4096/12288/20480/28672/36864）、单球消耗 `×20` 且仍吃【轻盈】；Tooltip 保持单行装药；空爆球筒生成 `BallPhysicsCore`（含多重射击侧翼球）时调用 `armAirburst(ball.getToughness(), baseSpeed)`（baseSpeed = 物理初速×3×极速），普通球筒不调用。`BallTubeLogic` 新增正二十面体 20 面心单位方向（8 立方顶点 + 12 矩形方向、中心对称）、`AirburstPlan`、`computeAirburstPlan`、`pickAirburstDirections`、`maxCharge`/4 参 `ballWeightCost`。
- **母球空爆机制（BallPhysicsCore）**：持久化字段 `rc_airburst_{armed,silenced,ticks,init_tough,speed}`；`armAirburst`；服务端 tick 引信计数（80 刻）与 3 格近炸扫描（排除主人/旁观/死亡）触发 `triggerAirburst`：按计划生成 1~20 颗 `BallProjectile` 分身子球（`setMultishotSide(true)`、不二次空爆、耐久≤初始、继承伤害/重量/弹性/强弩倍率/穿透/弩源、沿 20 面心方向以 3 倍初速 `shoot` 并加入世界），播放 `BALL_AIRBURST` 音效；永久坚固母球不扣耐久，普通母球扣 20 点（余 0 则 `discard()` 静默销毁，否则清速准备下落进入静止）；`airburstSilenced` 母球在 `canHitEntity`/`onHitEntity`/`onHit`/`consumeDurability`/`burst` 全线拦截（方块碰撞归零速度、不结算伤害/词条/掉落）。
- **资源**：`ModSounds.BALL_AIRBURST` + sounds.json `ball_airburst`（4 条 explode 音量 0.2）；空爆单管 shaped 配方（`I I / ICI / IDI`，C=iron_chain、D=dispenser）与 4 份 airburst 联装升级配方（side=airburst_ball_tube）；3 份附魔标签覆盖普通5件+空爆5件并清除 11 联装；20 份物品/模型 JSON；zh_cn/en_us 增加 5 个空爆名称与 `ball_airburst` 字幕；未改动任何 PNG。
- **测试**：`BallTubeTest` 更新为 10° 角度期望、断言 `ball_tube_11` 彻底清除、验证 `side/center/result` 配方与 5 号拴绳槽修复、空爆 4× 上限/20× 消耗（含轻盈）、正二十面体 20 方向、`computeAirburstPlan` 全分支、`pickAirburstDirections` 无放回，以及 10 贴图/20 模型/10 配方/音效/标签/本地化资源完整性；全量 254 例通过。

## 2.0.0.24 —— 头皮屑收尾清理 + 新武器系列「球筒」与「x 联装球筒（3/5/7/9/11）」（2026-12-24）

- **部分 A 头皮屑收尾**：`BallPhysicsCore.canHitEntity` 对球目标同时跳过 `isDandruffSpraying() || isStickActive()`；彻底移除死字段 `dandruffStickEndTick` 与全部引用，`tryAnchorStickSmoke` 仅保留 `shouldLaunchStickSmoke(dandruffStickStacks, isDandruffSpraying, isPhantomReplay)` 主路径（不满足直接 false）；`BallExtraTraits.shriek` 路径扫描同时过滤正在喷烟/正在粘附的球；`BallStickHelper.stickStrikeInner` 唤魔窃取成功时按 `FLAG_DANDRUFF` 释放攒层并 `startStickSpray` 一次性喷烟；`BasaltSmokeManager` 删除已无调用的 `onStick`、`shouldAnchorStickSmoke`、`syncEmitterPos`，`sprayCountForBurst` 注释修正为最多 120；基础烟幕半径 7~11 保持正常随机。
- **部分 B 球筒系列**：`ModComponents` 新增 `ball_tube_charge`（Codec.INT + VAR_INT）；`ModItems` 注册 `ball_tube / _3 / _5 / _7 / _9 / _11`（均 `stacksTo(1).durability(800).enchantable(1).repairable(IRON_INGOT)`，显式 `UseEffects(true,true,1.0)` 免拉弓减速）；`ModCreativeTabs.BATTLE` 按 1/3/5/7/9/11 展示；`Config` 新增 `ball_tube` 节（chargePerGunpowder=64、maxChargePerBarrel=1024、velocityMultiplier=3.0、cooldownTicks=10、spreadDegrees=15）。
- **BallTubeLogic**（纯逻辑）：火药一次灌满（缺口向上取整）、轻盈重量消耗、15° 中心优先/偶数右偏/多重射击最外侧±不重叠角度表、绕 up 右手旋转 3D 方向（正交化保证任意俯仰精确夹角）、CD 乘算下限 1、联装加权平均耐久。
- **BallTubeItem**：背包火药右键一次灌满 + `BUNDLE_INSERT` 音效（满药拦截）；单行装药 tooltip；右键即射（无上膛）：生存逐颗按重量校验装药，从副手球/球堆与收纳袋选中弹药补齐（不足即停、不白扣弹），写回装药、扣 1 耐久（走 `hurtAndBreak` 吃耐久附魔）、播放 `ModSounds.BALL_TUBE_FIRE`、施加乘算冷却与统计；创造不耗球/药/耐久齐射 `barrels` 颗；出膛位置前推 0.15，多重射击追加最外侧 2 颗 `isMultishotSide=true` 分身球（以第 1 颗真球副本为模板，发成就/不回收/落定碎/正常词条）；初速 = 球物理初速 × 3 × 极速，多发射击分身正确的强弩倍率不重复乘；【诸葛连弩】时 `startUsingItem` + `onUseTick` 冷却结束自动连发，弹药/火药耗尽 stopUsingItem。
- **联动**：`BallAmmo` 新增 5 参 `createProjectile(..., forceMultishotSide)`（4 参委托 `claimSideProjectile()` 零破坏）；`BallAmmoAutoLoader` 新增 `isBallLauncher` 放行球筒自动供弹与切走回收（`CrossbowItem.isCharged` 仅弩判定，LivingGetProjectileEvent 仅弩）；`BallPouchHud` 识别球筒显示弹药 HUD。
- **资源**：`ModSounds.BALL_TUBE_FIRE` + sounds.json 4 条 explode 音量 0.2；单管 shaped 配方 + 5 份 `BallTubeUpgradeRecipe` 自定义升级配方（3×2 摆法、耐久加权均值、装药求和封顶、复制中心附魔/修理成本）+ JEI `ICraftingCategoryExtension` 展示；`enchantable/crossbow`（新建）、`durability`、`vanishing` 全 6 件；12 份物品/模型 JSON；zh_cn/en_us 全部名称、tooltip、字幕；未改动任何 PNG。
- **测试**：新建 `BallTubeTest` 覆盖灌装/重量/角度/3D旋转/CD/耐久/资源标签完整性；`NetherSmokeAndGlowTest` 清理旧断言并加 2.0.0.24 部分 A 防线校验；全量 251 例通过。

## 2.0.0.23 —— 根治 super.tick() 触发 beginStick 后同刻掉进 ballTickPost() 误判落定截胡【粘附】（2026-12-24）

- **P0 根因修复**：`BallPhysicsCore.tick()` 在 `super.tick()` 后立即检查 `BasaltSmokeManager.shouldSkipPostTick(stickActive, isDandruffSpraying, isRemoved)`，任一为真即 return，不再让同刻刚 `beginStick()` 清零速度的球被 `ballTickPost()` 误判落定截胡；尖啸 `shriekExtraSteps` 多步循环同样在循环头与每次 `super.tick()` 后加拦截；`ballTickPost()` 入口再双保险拦截。
- **同类防线补齐**：`enterSettledState` 顶部 `if (this.stickActive) return;`；`tickNoGravityStall` 的 `hovering` 补 `&& !this.stickActive && !this.isDandruffSpraying()`；`collideWithNearbyBalls` 入口跳过 `stickActive`、遍历跳过 `other.isStickActive()`（与既有喷烟保护并列）；`BallExtraTraits.shriek` 路径实体扫描过滤正在喷烟球与同射手 5 刻内齐射球（`sameVolleyGraceBlocksHit`），防尖啸+粘附多重射击出膛即粘兄弟球。
- **BasaltSmokeManager**：新增纯函数 `shouldSkipPostTick`；`startStickSpray` 重排为先用 `SmokeCloud` + 循环 `applyStickBoost` 算出最终增强半径/强度，再播音效、执行云团上限淘汰、以最终大半径 `deflectCloud` 推旧云并发 `BasaltSmokePushPayload`，最后加入列表。
- **测试**：`NetherSmokeAndGlowTest` 新增 `skipPostTickAndP0Defenses`（8 种组合真值表、三处 shouldSkipPostTick 防线、enterSettled/悬空/碰撞/尖啸扫描源码校验、startStickSpray 顺序校验）；全量 243 例通过。

## 2.0.0.22 —— 修复多重射击齐射内讧导致烟幕大小不一 + 彻底拆清【粘附】→【头皮屑】两段式（2026-12-24）

- **齐射保护**：`ProjectileDamageLogic` 新增 `SAME_VOLLEY_GRACE_TICKS=5` 与 `sameVolleyGraceBlocksHit(selfTickCount, otherTickCount, sameOwner)`；同射手刚出膛齐射球前 5 刻互免碰撞/粘附，异射手/超时正常运行；`BallPhysicsCore.canHitEntity` 与 `collideWithNearbyBalls` 均接入该保护，并禁止命中/碰撞正在 `isDandruffSpraying()` 的球（自身喷射时 `collideWithNearbyBalls` 直接返回）。
- **两段式拆分**：`BallStickHelper.stickStrikeInner` 的【头皮屑】分支改为纯攒层 `ball.dandruffTriggered=true; ball.dandruffStickStacks++;`（不再提前 `onStick` 开喷）；`BallPhysicsCore` 新增 `dandruffStickStacks` 字段并在重置/喷射结束清零；`tryAnchorStickSmoke` 优先检查 `BasaltSmokeManager.shouldLaunchStickSmoke`，粘附彻底结束后以攒层数调用 `startStickSpray` 一次性从锚点喷满 5 秒，再置喷射态/锚点/结束刻并按需 pendingBurst；保留外部 `dandruffStickEndTick` 兜底兼容。
- **BasaltSmokeManager**：新增 `shouldLaunchStickSmoke(stickStacks, alreadySpraying, phantomReplay)` 与 `startStickSpray(level, anchorPos, owner, sourceBallId, stacks)`（按 stacks 循环 `applyStickBoost`）；`onStick` 等既有签名保留。
- **onHit 兜底**：`onHit` 顶部喷射早退后立即 `rollTraitsOnce()`（服务端），确保贴脸或第 0 刻碰撞时 `stickTriggered`/`FIRED_TRAITS` 已就绪。
- **测试**：`NetherSmokeAndGlowTest` 新增 `sameVolleyGraceAndStickStacks`（齐射 5 刻边界、异射手、shouldLaunchStickSmoke 各分支、源码接线）并更新旧 onStick 断言；全量 242 例通过。

## 2.0.0.21 —— 统一【粘附】+【头皮屑】触发顺序（方案 A）（2026-12-23）

- **方案 A 顺序**：首次碰撞先进入【粘附】（0.5 秒等待 → 逐刻判定并叠加烟幕），记录云团权威 `sprayEndTick` 到 `dandruffStickEndTick`；粘附结束（次数用完/目标消失/耐久耗尽）时若本趟叠过烟且未到期，球就地锚定（零速度、无重力、不可拾取、同步云团原点）把剩余烟幕喷完；喷完若需破碎（耐久耗尽/多重射击子球/`shatterOnSettle`）再真正 `burst()`，否则粘附沉默球轻弹恢复重力落地；0.5 秒等待内目标消失则 `stickSilenced=true`，此后 `enterSettledState`/`burst` 的普通【头皮屑】4 参判定恒 false 不再复活触发。
- **BasaltSmokeManager**：`shouldStartDandruffSpray` 保留 3 参并委托新增 4 参（含 `stickSilenced`）；新增 `shouldAnchorStickSmoke`、`shouldDetachAfterSpray`、`syncEmitterPos`；`onStick` 改为返回 `SmokeCloud`。
- **BallStickHelper**：从 `detachFromStick` 抽出 `finishStickForSmokeAnchor` 与 `applyStickDetachImpulse`；`detachFromStick` 顶部优先 `tryAnchorStickSmoke`；`stickTick` 扣耐久后增加 `ball.isDandruffSpraying()` 早退；`stickStrikeInner` 头皮屑分支记录 `max(dandruffStickEndTick, cloud.sprayEndTick)`；保留荧光/透镜/养育/尖啸/熔融等其余粘附词条。
- **BallPhysicsCore**：新增 `dandruffStickEndTick` 字段与复位；新增 `tryAnchorStickSmoke(level, forceBurst)`（含 `pendingBurst = forceBurst || multishotSide || shatterOnSettle`、同步发射原点）；喷射到期分支按 `shouldDetachAfterSpray` 轻弹或进入静止；`enterSettledState` 与 `burst` 改用 4 参并加粘附锚定拦截。
- **测试**：`NetherSmokeAndGlowTest` 新增 `stickSmokeOrderingAndSilenceGate`（4 参沉默拦截、3 参委托、锚定/脱离纯逻辑、源码接线校验）；全量 241 例通过。

## 2.0.0.20 —— 根治【头皮屑】粒子上限失效、原版 12288 拒收幽灵泄漏与多球并发哑火（2026-12-23）

- **三层根因**：MC 26.3 `ParticleGroup` 在 SINGLE_QUADS 队列 12288 起按平方概率静默拒收新粒子且不调用 `remove()`；被拒收/被 `clearParticles()` 清掉的粒子永久滞留 `ACTIVE_PARTICLES` 形成幽灵泄漏并反顶活粒子；2.0.0.19 放行多重射击后 3~9 球并发叠加原版粒子更易冲破 12288。
- **服务端层（BasaltSmokeManager）**：新增 `MAX_BURST_PARTICLES_PER_TICK=240`、`MIN_BURST_PARTICLES_PER_CLOUD=12`；`sprayCountForBurst` 精简为 `clamp(round(radius*5.0*intensityScale),32,120)`（半径 9/强度 1 每 2 刻 45 颗，50 波 2250 颗）；新增纯函数 `scaleBurstCounts(demands,tickBudget,minPerCloud)`；`onServerTick` 先收集本刻满足 `now <= sprayEndTick && (now-sprayStartTick)%2==0` 的云团与需求，统一预算公平分配后发送 S2C 包，保证多球并发每团有烟且单刻总量受控；新增 `isStaleClientParticle` 心跳判定。
- **客户端层（BasaltAshParticle）**：`MAX_ACTIVE_PARTICLES=6000`（距原版 12288 保留 6288+ 余量）、`MAX_SPAWN_PER_CLIENT_TICK=360`；新增 `spawnClientTick/lastTickClientTick/tickedOnce` 心跳字段与 `pruneStaleParticles`（2 刻未 tick 判拒收幽灵、3 刻停滞判残留，暂停 nowTick 不增不误杀，回收时置 `removed=true` 并移出集合）；`spawnBurst` 先清理幽灵、按客户端刻限流 360，逐粒子 FIFO 淘汰最老粒子；保持 0.28~0.44 尺寸、4 帧贴图、随机旋转、lifetime 2400、虚空清理、末 20 刻淡出与推开逻辑不变。
- **测试**：`NetherSmokeAndGlowTest` 新增 `burstBudgetScaleAndStaleHeartbeat`（scaleBurstCounts 空/负/单球/3球零削减/9球比例/32球保底与总量、isStaleClientParticle 各分支含暂停、常量源码校验）并同步旧数值断言；全量 240 例通过。

## 2.0.0.19 —— 修复多重射击子球无法触发【头皮屑】与【唤魔】（2026-12-23）

- **【头皮屑】放行多重射击子球**：`BallPhysicsCore.burst()` 破碎前拦截条件移除 `&& !this.multishotSide`（保留 `&& !this.isPhantomReplay()`），多重射击射出的玄武岩/含头皮屑组合子球同样先锚定原地喷满 5 秒烟幕再碎裂；喷射期不可拾取、破碎时 `!this.multishotSide` 仍阻止掉材料与变形，零刷球漏洞。
- **【唤魔】放行多重射击子球**：`BallPhysicsCore` 命中窃取附魔条件与 `BallStickHelper` 粘附判定均移除 `multishotSide` 限制（保留 phantom 拦截）；新增纯逻辑 `BallEvocation.canAttemptEvocation(hasEvocation, multishotSide, phantomReplay)` 并接入两处调用，多项测试可验证。
- **其余下界新球**：狱火、下界合金【远古】、荧石【照明】+【荧光】本就不拦截 multishotSide，核查确认保持现状。
- **测试**：`NetherSmokeAndGlowTest` 新增 `multishotAllowsDandruffAndEvocation`（多发射击放行/虚影回放拦截的纯逻辑与源码条件校验）；全量 239 例通过。

## 2.0.0.18 —— 【头皮屑】精简单球喷烟量 + FIFO 淘汰防新球哑火（2026-12-23）

- **精简单波喷射量**：`BasaltSmokeManager` 新增纯函数 `sprayCountForBurst(radius, intensityScale) = clamp(round(max(0,radius)*7.5*max(0,intensityScale)), 48, 180)`；`onServerTick` 改为每 2 刻发 1 波（`(now - cloud.sprayStartTick) % 2 == 0`），普通半径 7~11 每波 52~82 颗，粘附增幅后视觉更猛且单波封顶 180，避免单球瞬间占满粒子池导致新球哑火。
- **FIFO 淘汰**：`BasaltAshParticle.ACTIVE_PARTICLES` 由 IdentityHashMap 集合改为 `LinkedHashSet`（严格插入顺序、add/remove/队头淘汰 O(1)）；`MAX_ACTIVE_PARTICLES` 设为 10000；`spawnBurst` 达上限时 `while (size >= MAX) ACTIVE_PARTICLES.iterator().next().remove()` 淘汰最老粒子，保证新球 100% 流畅喷烟；尺寸微调为 `0.28F + random*0.16F`（0.28~0.44 格）。
- **测试**：`NetherSmokeAndGlowTest` 新增 `sprayCountPerWaveSimplifiedAndFifo`（半径9/强度1→68 在 60~75 且 50 波远低于 10000、增幅更高且封顶 180、下限 48、LinkedHashSet/FIFO/0.28 尺寸/每 2 刻发包源码校验）并更新旧断言；全量 238 例通过。

## 2.0.0.17 —— 【头皮屑】修复粒子半空消失（落地再消 + 防原版队列驱逐）（2026-12-23）

- **粒子寿命与淡出**：`BasaltAshParticle` 寿命由 300 刻提升至 2400 刻（2 分钟安全兜底），任何高度（含粘附 32 格大烟幕）都能完整落到地面；阶段二增加虚空防泄漏 `if (y < level.getMinY() - 8) remove()`；移除半空 `progress > 0.85F` 淡出，改为仅寿命最后 20 刻（`age > lifetime - 20`）线性淡出。
- **防粒子池驱逐**：`MAX_ACTIVE_PARTICLES` 提升为 12000；`spawnBurst` 达上限改为硬拦截 `break`，不再概率降采样，避免冲破 MC 原版 16384 粒子池把半空老粒子挤掉。
- **服务端烟幕尾时长**：`BasaltSmokeManager` 新增纯函数 `tailTicksForRadius(radius) = min(2400, max(400, ceil(radius*2/FALL_PER_TICK)+60))`；`SmokeCloud` 构造、`applyStickBoost`、`deflectCloud`（半径增大时）统一使用 `sprayEndTick + tailTicksForRadius(radius)` 更新 `expireTick`，遮挡轮廓陪伴最上方粒子降落到底。
- **测试**：`NetherSmokeAndGlowTest` 新增 `tailTicksForRadiusMatchesRadius`（11 半径≥660、32 半径在 1920~2400、0/-5→400、超大→2400，粒子寿命/上限/虚空/末 20 刻淡出/硬拦截源码校验）并更新旧断言；全量 237 例通过。

## 2.0.0.16 —— 修复【粘附】对【头皮屑】增幅未生效 + 粒子尺寸回调（2026-12-23）

- **粘附增幅修复**：`BasaltSmokeManager.MAX_CLOUD_RADIUS` 放宽至 `32.0D`，新增 `STICK_RADIUS_STEP=2.5D`、`STICK_INTENSITY_STEP=0.30D`、`MAX_INTENSITY_SCALE=2.5D`；`SmokeCloud` 新增 `intensityScale=1.0D`，`emitterPos` 去掉 final（仅 `onStick` 跟随粘附球位置更新，`deflectCloud` 新烟推旧烟仍严禁修改）；新增 `applyStickBoost(cloud, ballPos, now, sprayTicks)`，同步扩半径/强度并更新 emitterPos/cloudCenter/sprayEndTick/topY/expireTick/lastTick；`onStick` 已有同源活跃云团直接增幅，首次粘附 `startSpray` 后紧接再 `applyStickBoost` 一次；喷射计数改为 `clamp(round(radius*26*intensityScale), 180, 520)`，使增幅可见。
- **粒子尺寸回调**：`BasaltAshParticle` 尺寸从 `0.48~0.84` 回调为 `0.26F + random*0.16F`（0.26~0.42 格），保留 4 帧不规则贴图、随机初始旋转、Y 极轴等面积均匀采样与 1.5 秒/格缓降。
- **测试**：`NetherSmokeAndGlowTest` 新增 `stickBoostAccumulatesToCap`（首次粘附 +2.5 半径/+0.30 强度并同步发射原点、连续 50 次累加至 32/2.5 封顶、`deflectCloud` 不改 emitterPos/sprayEndTick/topY）；全量 236 例通过。

## 2.0.0.15 —— 【头皮屑】4 帧不规则火山灰烟雾贴图 + 消除水平过密带（2026-12-23）

- **4 帧贴图切换**：`particles/basalt_ash.json` 改为 `rotation_craft:basalt_ash_0..3`（设计侧新绘 4 张 16×16 不规则烟絮，旧 basalt_ash.png 已删）；生成粒子随机 `sprites.get(random.nextInt(4), 3)`；构造时赋予随机初始旋转 `roll = oRoll = random*2π`，消除视觉重复规律。
- **消除水平过密带**：阶段一撞到地面或实心方块立即终止喷射（`spraying=false` 且速度全部归零），随后进入阶段二缓降/落地消失，不再贴地水平滑行堆积；`spawnBurst` 改以 Y 为极轴的标准等面积三维球面采样（`dy ∈ [-1,1]`、`horiz=sqrt(1-dy²)`、`dx=horiz cosθ`、`dz=horiz sinθ`），`targetDist=radius*random^0.42`，上/下/侧面/内部均匀饱满。
- **密度微调**：`BasaltSmokeManager` 每刻计数改为 `Mth.clamp(round(radius*26), 180, 300)`。
- **测试**：`NetherSmokeAndGlowTest` 新增 `fourFrameTextureAndUniformSphere`（4 帧全部存在且无 generic_0/big_smoke、Y 极轴采样 20 万样本上下半球/赤道带/高纬带比例均衡、源码旋转/采样/撞地终止/密度断言）并更新旧断言；全量 235 例通过。

## 2.0.0.14 —— 【头皮屑】粒子边长×3 + 恢复完整球体喷射 + 消除推开球壳感（2026-12-23）

- **粒子边长×3**：`BasaltAshParticle` 尺寸改为 `0.48F + random*0.36F`（0.48~0.84 格），仍用纯 `minecraft:generic_0` 与原版银灰白雪配色。
- **恢复完整 3D 球体喷射**：`spawnBurst` 移除贴地 `dy<0` 折返逻辑/`nearGround` 检测；阶段一向下粒子碰到地面或竖直受阻时仅 `yd=0` 保留水平速度贴地扩散（水平受阻分量归零），不再提前切阶段二，直至速度衰减完毕或喷满 18 刻后转入 1.5 秒/格缓降。
- **消除推开球壳感**：`BasaltSmokeManager.onServerTick` 删除前 20 刻每 5 刻重复发送 `BasaltSmokePushPayload`，仅保留 `startSpray` 新建烟幕时 1 次推开包；新增纯函数 `softPushShift(dist, affectRadius, baseRand01)`（近处 1.5~3.7 格、远处 0.3~1.0 格、半径外 0，falloff 下限 0.15）；`BasaltAshParticle.pushParticles` 对 `age>=6` 旧粒子按 `shift` 用 `sprayInitialSpeed(shift, DRAG)` 赋初速并切入阶段一，方向在径向归一化基础上叠加 3D ±0.28 随机湍流后重新归一化，不瞬移/不重置寿命。
- **测试**：`NetherSmokeAndGlowTest` 新增 `softPushShiftNoShell`（近多远少、半径外 0、随机钳制、非递增、内圈最小推力>外圈最大推力、源码无 nearGround/sinceStart 校验）并更新旧断言；全量 234 例通过。

## 2.0.0.13 —— 【头皮屑】纯放大火山灰粒子填满区域 + 下降速度改 1.5 秒/格（2026-12-23）

- **粒子贴图回归纯单帧**：`particles/basalt_ash.json` 仅保留 `"minecraft:generic_0"`（移除 big_smoke_0/3/6/9）。
- **纯放大火山灰粒子**：`BasaltAshParticle` 100% 使用 `sprites.first()`；尺寸 `0.16F + random*0.12F`（0.16~0.28 格）；颜色恢复原版玄武岩三角洲银灰雪系（80% `0xB8B0C0~0xDCD7E2`、20% `0x8A8490~0xA29BA8`）；`baseAlpha=0.88~1.0`；保留贴地折返、球心高速喷射、O(1) 活粒子集合、9500 软上限与新球风源放射推开旧粒子逻辑。
- **下降速度双端 1.5 秒/格**：`BasaltSmokeManager.FALL_PER_TICK` 改为 `public static final double = 1.0D / 30.0D`；`BasaltAshParticle` 阶段二 `yd = -1.0D/30.0D`，撞地检测阈值改为 `Math.abs(y-y0) < 1.0D/60.0D`。
- **喷射量**：`BasaltSmokeManager` 每刻喷射计数改为 `Mth.clamp(round(radius*22), 160, 260)`。
- **测试**：`NetherSmokeAndGlowTest` 新增 `smokePureAshAndFallSpeed`（json 仅 generic_0 且不含 big_smoke、FALL_PER_TICK 精确 1/30、粒子源码尺寸/颜色/速度校验）并更新旧 big_smoke 断言；全量 233 例通过。

## 2.0.0.12 —— 【头皮屑】浓烟幕视觉升级 + 彻底解耦喷射原点与空气粒子推开（2026-12-23）

- **烟幕状态解耦**：`SmokeCloud` 拆分固定 `emitterPos`（喷射原点，绝不被新球移动/重置/打断）、`cloudCenter`（遮挡判定中心）、`sprayStartTick`；`startSpray` 对新旧重叠旧烟仅调用 `deflectCloud` 轻推 `cloudCenter` 并小幅扩大 `radius`（上限 24），绝不改 `emitterPos`/`sprayEndTick`/`topY`；`DeflectCloud` 为纯逻辑供单测。
- **风源与脉冲**：推开包改为 `BasaltSmokePushPayload(freshPos, 0,0,0, fresh.radius+4)` 以新球喷射点为风源；新球喷射前 20 刻内每 5 刻额外发轻推脉冲；喷射包一律从 `emitterPos` 发射，密度提升为 `clamp(round(radius*18),130,220)`。
- **浓烟幕双层粒子**：`basalt_ash.json` 改为 5 帧组合（`generic_0` + `big_smoke_0/3/6/9`）；`BasaltAshParticle` 65% 浓密柔雾团（`big_smoke_*`，0.48~0.82 格，`0x9C95A6~0xC6BECF`，baseAlpha 0.56~0.78）、35% 细腻火山灰雪花（`generic_0`，0.08~0.14 格，`0xD0C8D8~0xECE6F2`，baseAlpha 0.90~1.0）；阶段二严格 `yd=-1/60` 摇曳缓降、落地即消、寿命 300、末 15% 基于 baseAlpha 淡出；`spawnBurst` 贴地检测（下方 0.6 格非空气时把向下 dy 折返压平重归一化）。
- **性能与推开**：`ACTIVE_PARTICLES` 改 `Collections.newSetFromMap(new IdentityHashMap<>())`；活粒子软上限 `9500`（超限按比例跳过）；`pushParticles` 以新球风源为原点、跳过 `age<6` 粒子、对半径内旧粒子沿径向施加约 3~5.5 格漂移的脉冲并短暂回阶段一（不瞬移/不重置寿命）。
- **测试**：`NetherSmokeAndGlowTest` 新增 `smokeDeflectPreservesEmitter`（emitterPos/sprayEndTick/topY 不变、仅 cloudCenter/radius 变化、贴图 generic_0+big_smoke、粒子性能护栏源码校验）；全量 232 例通过。

## 2.0.0.11 —— 【头皮屑】火山灰烟幕粒子与喷射动力学全面重做（2026-12-23）

- **贴图改原版火山灰**：`particles/basalt_ash.json` 改为 `"minecraft:generic_0"`（与原版 white_ash/ash 一致），不再使用旧 mod 贴图（本次未改任何 png）。
- **轻量 S2C 网络包**：新增 `network/BasaltSmokeSprayPayload`（x,y,z,radius,count）与 `network/BasaltSmokePushPayload`（旧中心→推动向量+affectRadius），在 `ModNetwork` 注册 `playToClient`；客户端处理经 `client/BasaltSmokeClientBridge`（`@OnlyIn(Dist.CLIENT)`）隔离，专用服务端零客户端类加载。
- **粒子外观与动力学重做**：`BasaltAshParticle` 尺寸 `0.055~0.10`；颜色 80% 柔和银灰白雪 `0xB8B0C0~0xDCD7E2`、20% 柔和浅灰 `0x8A8490~0xA29BA8`；生成于球心 0.2 格微球内、等面积球面方向、`targetDist=radius*cbrt(rand)`；阶段一初速 `sprayInitialSpeed(targetDist,0.84)`、每刻阻尼 0.84、`hasPhysics=true`、速度²<0.015² 或满 18 刻或碰撞切阶段二；阶段二严格 `yd=-1/60`（3 秒/格）+ `xd/zd` 摇曳 0.008、落地/受阻移除、寿命 300 刻末 15% 淡出；维护 `ACTIVE_PARTICLES`，`remove()`/切换维度清理；`pushParticles` 对旧烟幕范围内活粒子施加向外脉冲并短暂切回喷射态；提供 `spawnBurst` 静态入口并缓存 SpriteSet。
- **服务端烟幕升级**：`BasaltSmokeManager.sprayInitialSpeed` 纯逻辑；喷射期间每刻用 `PacketDistributor.sendToPlayersNear(...,64,...)` 发送喷射包（`count=clamp(round(radius*8),50,110)`）替代旧 `sendParticles`；喷射开始及每 10 刻播放 `FIRE_EXTINGUISH`（音量 0.12F、音调 1.6F）；新烟推开旧烟时发送 `BasaltSmokePushPayload`。
- **测试**：`NetherSmokeAndGlowTest` 新增 `smokeSpraySpeedAndTexture`（drag=0.84 等比级数总行程=targetDist 误差<1e-4、`minecraft:generic_0`、payload 注册与客户端桥接校验）；全量 231 例通过。

## 2.0.0.10 —— 修复 hasTrait 漏映射【头皮屑】【荧光】+ 同步喷射状态 + 荧石球明黄色拖尾（2026-12-23）

- **根因修复**：`BallPhysicsCore.hasTrait(...)` 补全 `TRAIT_DANDRUFF → FLAG_DANDRUFF`、`TRAIT_FLUORESCENCE → FLAG_FLUORESCENCE`，并将映射逻辑抽到纯逻辑类 `BallTraitMapping`（`BallPhysicsCore.hasTrait` 改为 `public static` 委托），`ownedTraits()`/`traitFired` 不再永远扫不到这两条，【头皮屑】破碎/静止前拦截与【荧光】正常激活。
- **喷射状态同步**：`BallPhysicsCore` 新增同步数据 `DANDRUFF_SPRAYING`（`defineSynchedData` 默认 false），提供 `isDandruffSpraying()/setDandruffSpraying(boolean)`，所有启动/结束喷射处改为同步写入；客户端喷射期间使用同步状态冻结、不走客户端 `onHit`/拾取判断。
- **荧石球拖尾**：`redstoneTrailTick()` 增加静止即停发（`if (this.isSettled()) return;`）；新增 `illuminateTrailColor(boolean hasFluorescence, int tint)` 纯逻辑（Core 保留 public static 委托至 `BallIlluminate`）：带【荧光】的球/组合球为明黄色系 `0xFFEE22/0xFFF244/0xFFE010`，其余红石保持红色系 `0xFF2020/0xFF4020/0xE01010`。
- **防漏测试**：`NetherSmokeAndGlowTest` 新增 `hasTraitMapping`（【头皮屑】【荧光】与既有 LOOSE/EVOCATION/ILLUMINATE/MONEY 映射回归 + Core public static 委托校验）与 `illuminateTrailColors`（明黄/红两套颜色与越界 tint），并修正 2.0.0.9 状态机测试的同步字段名；全量 230 例通过。

## 2.0.0.9 —— 【头皮屑】喷射烟幕统一设在静止与破碎前（状态机改造）（2026-12-23）

- **状态字段**：`BallPhysicsCore` 新增 `dandruffPendingBurst`（false=喷完静止 / true=喷完真正破碎）与 `dandruffAnchorPos`（喷射锚定位置），`resetThrowTraitFlags` 同步重置。
- **破碎前拦截**：`burst()` 顶部（尖刺/音效/掉落/discard 之前）：喷射中且未到结束刻直接 return；首次触发 `FLAG_DANDRUFF && TRAIT_DANDRUFF && !isPhantomReplay && !multishotSide` 时置 `dandruffTriggered/dandruffSpraying/dandruffPendingBurst=true`、记录锚点与 `sprayEndTick`、清零速度/滚动、`setNoGravity(true)`、启动烟幕并 return 暂缓破碎。
- **静止前拦截**：`enterSettledState` 对称启动喷射（`dandruffPendingBurst=false`、记录锚点、`setNoGravity(true)`），暂缓 `setSettled(true)`。
- **喷射期间锚定物理**：`tick()` 顶部（`super.tick()` 前）以 `BasaltSmokeManager.sprayAction` 纯状态机驱动：喷射中持续 `setPos(anchor)`、速度归零、`tickCount++`、维持荧光光源并直接 return（不执行常规物理/碰撞）；到期后清空喷射/锚点、恢复重力，`pendingBurst` 为真则立即 `burst()`，否则 `enterSettledState(null)` 正式静止。
- **防重复碰撞与拾取**：`onHit` 顶部、`interact` 右键捡起与 `playerTouch` 在 `dandruffSpraying` 期间直接返回，喷射破碎前 5 秒无法被碰撞触发或白嫖拾取。
- **纯逻辑与测试**：`BasaltSmokeManager` 新增 `SprayAction`（NONE/HOLD/SETTLE/BURST）、`sprayAction(...)` 与 `shouldStartDandruffSpray(...)`；`NetherSmokeAndGlowTest` 新增 `dandruffStateMachine` 验证静止前/破碎前拦截、喷满 5 秒转移与单趟仅触发一次；全量 228 例通过。

## 2.0.0.8 —— 补齐玄武岩球与荧石球的球标签 + 防漏单测护栏（2026-12-23）

- **标签补齐**：`data/rotation_craft/tags/item/balls.json` 与 `balls/solid.json` 末尾追加 `rotation_craft:basalt_ball`、`rotation_craft:glowstone_ball`（2.0.0.7 实际漏写），被 `cuttable.json` 引用后切石机与 JEI 自动识别。
- **测试护栏**：`NetherSmokeAndGlowTest` 新增 `ballTagsCoverNewBalls`，直接读取两份标签并断言 `hellfire_ball`、`magic_quartz_ball`、`netherite_ball`、`basalt_ball`、`glowstone_ball` 全部同时存在。
- **结果**：全量 227 例通过，构建部署 2.0.0.8。

## 2.0.0.7 —— 魔法石英附魔去重 + 数值调整 + 照明静止失效 + 玄武岩球【头皮屑】& 荧石球【荧光】（2026-12-23）

- **附魔书 Tooltip 去重**：`BallEvocation.appendBookTooltip` 删除手动遍历 `STORED_ENCHANTMENTS` 的循环，仅保留 `evocation.book_hint` 提示行（原版 `ItemStack.addDetailsToTooltip` 已自动渲染储存附魔）；组合球继承 `BallItem` 同享去重。
- **数值与狱火球**：圆石5 / 铁6 / 钻石8 / 下界合金11 / 铜6 / 滴水石4 / 回响25；狱火球移除 `FLAG_LOOSE`（去【松散】）。
- **照明静止失效与染色到期**：`BallPhysicsCore` 主 tick 的【照明】条件增加 `&& !this.isSettled()`；新增 `ModAttachments.ILLUMINATE_EXPIRE_TICK`（long，服务端内部），`BallIlluminate.tick` 每刻在区域内记录 `gameTime + illuminateGlowTicks()`；`onEntityTickPost` 通过纯函数 `shouldClearIlluminateColor` 在未发光或到期（即使 `GLOWING` 仍存在）时把 `ILLUMINATE_COLOR` 归零；效果移除/到期也清到期刻。
- **新球与特性**：`ModItems` 新增 `BASALT_BALL` / `GLOWSTONE_BALL`；`BallBehavior` 新增 `FLAG_DANDRUFF = 1<<16`、`FLAG_FLUORESCENCE = 1<<17` 及 `hasDandruff()/hasFluorescence()`，玄武岩球（伤害4/重量6/弹性3/蓄力5/稀有14/无坚固【头皮屑】/BASALT 音）、荧石球（伤害1/坚固20/重量5/弹性3/蓄力3/稀有10/【照明】【荧光】/GLASS 音）；`BallChanceTrait` 新增 `DANDRUFF`/`FLUORESCENCE`（1<<24/25）并纳入 `PER_THROW`；`BallPhysicsCore` 新增 `TRAIT_DANDRUFF`/`TRAIT_FLUORESCENCE` 映射；切球索引追加 24 玄武岩 / 25 荧石，`BallFragments` 与 `Ball3DModels.KEYS` 同步；`BallTooltip` 头皮屑三参（带 desc.dandruff）、荧光两参（无 Shift 描述）。
- **全链路资源**：新增两颗球的配方（十字 `45682`：玄武岩/荧石粉各 4 边+1 中心）、`balls` 与 `balls/solid` 标签、物品/模型/3D(q1-q4)/弩/流星锤/半球/四分片/组合分片 `24..25` 全部 JSON；`ball_half/ball_quarter/combo_ball`（8 处分发）追加 24/25，`flail.json` 与 `crossbow.json` 追加 basalt/glowstone；中英语言新增 4 个名称键 + 头皮屑/荧光词条键（无 desc.fluorescence）。所有贴图沿用设计侧已落盘 png，未改动任何 png。
- **【头皮屑】火山灰烟幕**：新增 `ModParticles.BASALT_ASH` + `particles/basalt_ash.json` + 客户端 `BasaltAshParticle`（3 秒/格匀速下降 `-1/60`、无重力、水平快速阻尼、实体碰撞立即移除、寿命300、末20%淡出）；`RotationCraftClientModBus` 注册 provider；新增 `BasaltSmokeManager`：烟幕半径 7~11 随机、喷射 100 刻、顶部遮挡面喷射后按 1/60 下降、重叠推开/扩半径（上限 24、单维上限 32 团）、每刻 24~40 颗粒子、纯几何 `isBlockedByCloud`；监听 `LivingChangeTargetEvent` 阻断被烟幕挡住的仇恨变更，每 5 刻扫描烟幕内/视线被挡的 `Mob` 清除 `getTarget`/`ATTACK_TARGET`/`NeutralMob` 愤怒；`BallPhysicsCore` 在 `enterSettledState` 首次触发原地喷射并悬停至喷射结束才静止，`burst()` 未触发时原地起独立烟幕；`BallStickHelper` 每次粘附叠加喷射/半径/延时。
- **【荧光】动态光源 + 持续普通发光**：新增 `BallLightManager`：仅替换空气或静态水源为 15 级 `Blocks.LIGHT`（绝不覆盖实体方块），球移动/破碎/拾取/移除/维度卸载立即还原旧状态，每 10 刻兜底清理；`BallPhysicsCore.tick()` 在 `!isTough()` 早退前调用，每 5 刻对半径 `fluorescenceGlowRadius=5` 内活体（排除 owner）施加 `GLOWING`（`fluorescenceGlowTicks=100`），不触碰 `ILLUMINATE_COLOR`；`BallStickHelper` 粘附时同样刷新光源与发光。
- **配置**：`Config` 新增 `basaltSmokeMinRadius=7.0`、`basaltSmokeMaxRadius=11.0`、`basaltSmokeSprayTicks=100`、`fluorescenceGlowRadius=5.0`、`fluorescenceGlowTicks=100`。
- **测试**：新增 `NetherSmokeAndGlowTest`（烟幕几何遮挡/7 球伤害与新球属性/特性与 Tooltip/照明到期/接入与配置校验）并适配旧索引测试，全量 226 例通过。

## 2.0.0.6 —— 【融化】上限单独放行 + 方块火焰粒子修复 + 重写【远古】斩杀消散粒子（2026-12-23）

- **【融化】上限放行**：`BallHeatHelper.ballMaxHeat/clampBallHeat` 新增 4 参 meltThreshold 重载（旧 3 参委托 meltThreshold=0）：带【狱火X】仍优先锁死 X；其他球基础上限 `heatLivingMax`，带【融化】阈值（如冰球【融化500】）单独放行至 `max(实体上限, meltThreshold)`；`BallPhysicsCore.maxHeat()` 传入 `p.meltThreshold()`。
- **方块火焰粒子修复**：粒子调度与传导步长 dt 解耦（每 5 刻独立执行）；预算改为 48 包；轮转起点 `(gameTime/5) % total`；火焰优先两趟环形扫描（先 `heat >= heatScalding` 火焰，再用 `5.0F <= heat < heatScalding` 烟雾补位），仅真正发送时计预算、跳过地下/低温不占额度；上方遮挡判定改为 `!isSolidRender()`（草/花/雪片/铁轨下方可正常冒火）。
- **【远古】斩杀消散粒子重写**：新增双端安全 `ModParticles` 注册 `ANCIENT_PIXEL`（`SimpleParticleType(false)`）并在 `RotationCraft` 构造注册；新增 `assets/rotation_craft/particles/ancient_pixel.json` 与客户端 `AncientPixelParticle`（SingleQuadParticle，1 像素 0.032 / 2 像素 0.058 锐利方块、真实取色、hasPhysics=false、gravity=0、向上加速 0.014 上限 0.42、水平阻尼 0.96、寿命 14~26、前 60% 不透明后 40% 淡出缩小、低亮下限）；`RotationCraftClientModBus` 通过 `RegisterParticleProvidersEvent.registerSpriteSet` 注册 provider。
- **`AncientExecutionClientFx` 重写**：移除 DustParticleOptions；全图遍历贴图（alpha<=128 过滤，ARGB.red/green/blue 取色）缓存 `PALETTE_CACHE`，读不到资源时回退 `DynamicTexture.getPixels()`；资源包重载在 `RotationCraftClient` 清空色板缓存；每刻按碰撞箱体积生成 10~28（普通人型约 14）个彩色像素粒子；维护上一刻处决实体快照，死亡/移除时额外爆发 60~90 个冲天消散粒子。
- **测试**：`HeatConductionTest` 新增融化上限用例（冰球 500 可累积到 500、普通球 200、狱火+冰球锁 50、负值归零、兼容重载），全量 221 例通过。

## 2.0.0.5 —— 球热量上限锁定（狱火球锁 X / 其他球与实体同上限）（2026-12-23）

- **纯逻辑上限**：`BallHeatHelper.ballMaxHeat(hasHellfire, hellfireValue, entityMaxHeat)` 与 `clampBallHeat(...)` —— 带【狱火X】的球上限锁死 X（完整狱火球【狱火50】=50.0F），其他球上限 = `Config.heatLivingMax()`（默认 200.0F），负值钳制回 0。
- **全部写入口封顶**：`BallPhysicsCore` 新增 `maxHeat()`；`setHeatValue` 用 `min(heat, maxHeat())` 并保持 ≥0；`addHeat`/`addConductedHeat` 用 `Math.min(maxHeat(), heat + amount)`；`resetThrowTraitFlags`、`setItem`、`readAdditionalSaveData`（含旧存档 `rc_heat`）在保底 `hellfireInitialHeat` 后同样经 `maxHeat()` 封顶，狱火球精准锁死在 X，普通球无法突破 200。
- **测试**：`HeatConductionTest` 新增上限锁定用例（狱火50、组合【狱火25】、普通200、负值归零、叠加不超限），全量 220 例通过。

## 2.0.0.4 —— 热量传导系统性能优化 + 狱火球长期恒温热源（2026-12-23）

- **方块热循环零实体查询**：`BallHeatHandler.onServerTick` 改为纯方块 6 邻居传导快路径（预创建 `MutableBlockPos`、`Long2FloatOpenHashMap` blockDeltas、6 元素原始数组、`level.isRaining()` 不下雨短路、5 参 `heatMediumOf` 重载、`clearCache` 同步清 `CONDUCT_MEDIUM_CACHE`）；删除 `scaldPlayersStandingOnHotBlocks` 全热方块实体查询，烫脚与方块→实体导热反转到 `onEntityTick`/`conductBallHeat` 的实体侧，按 `isNearHotChunk` O(1) 索引决定是否进入。
- **热区块索引与防雪崩**：`ProspectingHeatData` 维护 `Long2IntOpenHashMap chunkCounts`（新增/移除/反序列化重建，`isNearHotChunk` 查 3×3 区块），`MAX_ENTRIES` 降至 2048；`setHeatAndClean`/`addConductedHeat`/`applyConductedDeltaRaw` 满表拒绝新建，仅 `addHeat` 允许直接遍历 `entries` 淘汰最旧（移除全表 HashMap 拷贝）；`BallHeatConduction` 新增 `MIN_LIVE_HEAT=0.5`、`MIN_SPREAD_SOURCE_HEAT=2.0`、`MIN_SPREAD_DIFF=1.0`、低热归零、向 0 热冷邻居扩散门槛、封闭同温石头兜底冷却、`blockStepTicks`（≤256→2、≤1024→4、否则 10）与 `computeBlockSixFaceStep` 零分配快路径。
- **弹性步长**：方块按活跃数自适应 dt（仅 `gameTime % dt == 0` 步进、速率按 dt 放大）；实体与球固定 dt=4（`tickCount % 4 == 0`），每秒散热速率与 dt=1 一致；实体邻居紧贴查询合并为单次 `getEntities(self, bb.inflate(SHELL), ...)` 并按中心相对位置归面。
- **粒子预算**：方块粒子仅 `heat >= 5.0`、仅上方一格为空气时发射、每 5 刻、`MAX_BLOCK_PARTICLES_PER_BURST=32` 按步长抽样硬上限。
- **狱火球恒温热源**：`BallPhysicsCore.setItem`/`resetThrowTraitFlags` 按 `hellfireInitialHeat` 保底为 `hellfireThreshold`（完整狱火球 50.0F、组合球【狱火X】为 X），`addAdditionalSaveData`/`readAdditionalSaveData` 持久化 `rc_heat`（读取后同样保底）；`BallHeatConduction` 新增 5 参 `computeSixFaceStep(..., preserveSelfHeat, faces)`（环境散失全 0、自身热量不因导热减少但照常向更冷目标输热）；`conductBallHeat` 对 `hasHellfire()` 启用 preserveSelfHeat，仅非恒温球写回扣减自身热量；外部 `setHeatValue`/`tryClearHeat` 仍可用。
- **测试**：`HeatConductionTest` 新增 6 例（dt=1/2/4/10 每秒同速率与守恒收敛、MIN 常量与防雪崩门槛、地下封闭冷却、blockStepTicks 分档、preserveSelfHeat 恒温 50 与目标单调收敛不反超、初始热量 50/X），全量 219 例通过。

## 2.0.0.3 —— 狱火球合并 + 热量传导系统重写（2026-12-23）

- **狱火球合并**：移除 `netherrack_ball` / `magma_ball`，新增 `hellfire_ball`（伤害5/坚固20/重量6/弹性2/蓄力3/稀有16/【松散】/【狱火50】/SoundType.STONE）；配方改为 `["MNM","NMN","MNM"]`（岩浆块 M + 下界岩 N，产出 1）；切球索引前移至 24 颗（21 狱火 / 22 魔法石英 / 23 下界合金），`BallFragments.sources/SHORT_NAME/SHORT_ID`、`Ball3DModels.KEYS` 同步，删除 24 号切片/组合分片与全部 netherrack/magma JSON，重建 hellfire 整套物品/模型/3D/弩/流星锤/分片/组合分发与语言；移除 `FLAG_HIGH_HEAT`、`hasHighHeat`、`BallChanceTrait.HIGH_HEAT`、`TRAIT_HIGH_HEAT` 及全部高热分支与旧配置 `highHeatTransferAmount`。
- **【狱火X】数值类词条**：`Fragment.scaled` 均分、`plus` 相加、`floor` 向下取整、`withThresholds` 保留 out.hellfire、`combineQuad` 份数≥1 取 floor 和、`comboProfileRaw` 写回；命中实体/方块每趟一次 `shouldTriggerHellfireOnHit` → 置 `hellfireIgnited = true` 后 `triggerHellfireSplash(level, ball, X)` 向半径 5 格球形内全实体与非空气方块注入 X 热量（球/生物/其它实体与方块保护检查齐全）+ 熔岩泼洒粒子（LAVA/FALLING_LAVA/FLAME）与 BLAZE_SHOOT；删除旧“热量满阈值/静止满阈值”触发与 `igniteHellfire`；`Config` 删除 `hellfireHeatTransferAmount` 只留 `hellfireIgniteRadius=5.0`；【狱火】不再阻止外部导热/引雷清零（`tryClearHeat` 去拦截），仅在球自身 `canNaturalDecay=false` 时禁止空气/水/雨自然散失。
- **热量系统重写**：新增纯逻辑 `BallHeatConduction`（介质倍率 AIR1/RAIN5/WATER20/DIRT5/STONE10/METAL50/OTHER2；实体导热 5+5×金属甲件数；热量只能从高到低；能量守恒；加热钳制；多步单调收敛；0 热量不开启散热）；`ProspectingHeatData` 新增 `isEmpty/snapshot/addConductedHeat/setHeatAndClean/contains/lastHeatedTickAt/heaterAt`；`BallProspecting` 新增 `countMetalArmorOnly/heatMediumOf`（独立缓存）；`BallHeatHandler` 重写为每刻六面薄壳（0.05 格）传导：玩家/生物/非生物实体、球实体（`ballHeatTick` 经 `conductBallHeat`）、世界方块（双缓冲写回、方块上限、矿石爆破、粒子与烫脚保留），移除旧 1 秒宽限后 0.2 衰减与 5 刻 settle 逻辑；`BallPhysicsCore` 新增 `lastHeatedTick`、`addConductedHeat`（不刷新宽限期），`addHeat` 刷新，`setHeatValue` 钳制>=0并复位引雷边沿，`tryClearHeat` 直接清零复位边沿；`BallHeatHelper.checkExternalHeatThresholds` 供传导/爆发即时结算融化/引雷（不触旧静止狱火）。
- **测试**：更新 `NetherBallsLogicTest`、新增 `HeatConductionTest`（7 例覆盖空气/雨/介质/实体倍率/高到低/守恒收敛/狱火不自然散失/0 热量），全量 213 例通过。

## 2.0.0.2 —— 【狱火100】热量爆发改版 + 5 条下界词条粘附适配与非生物/球实体粘附修复（2026-12-23）

- **【狱火】爆发改版**：狱岩球 `.withHellfire(100)`（Tooltip 自动显示【狱火100】）；保留「热量永不降低」守卫（`canApplyHeatChange` / `tryClearHeat`）与单次触发逻辑。`Config` 移除 `hellfireIgniteTicks`，新增 `hellfireHeatTransferAmount`（默认 150.0，0~1000），`hellfireIgniteRadius` 保持 5.0 并更新注释。`BallHeatHelper.igniteHellfire` 重写：半径 5 格球形范围内所有实体（球实体 `addHeat(150)` + 立即 `checkExternalHeatThresholds`、生物遵守 PVP 保护、其它非生物实体同样加 `PROSPECTING_HEAT`/`LAST_HEATED_TICK`/点燃）与非空气方块（球形筛选 + 区块加载 + 保护检查后 `ProspectingHeatData.addHeat(..., 150, ...)`）注入 150 热量，保留 FLAME/LAVA 粒子与火焰音效；所有调用点先置 `hellfireIgnited = true` 防多球链式递归。
- **粘附修复**：`BallStickHelper.stickTick` 允许非生物实体/球实体目标存活时持续贴附（仅判 `target == null || !isAlive || isRemoved`）。
- **5 条下界词条粘附适配**：`stickStrikeInner` 生物分支新增【远古N】（伤害命中后 `AncientExecutionTracker.onAncientHit`）、【高热】（无视落地条件加 50 热 + 点燃）、【唤魔】（`BallEvocation.tryStealEnchantment` 成功即 return）；非生物/球实体目标新增【高热】传热（球走 `addHeat` + 阈值结算，其它加附件热量）；方块粘附新增【高热】方块加热（保护检查 + `ProspectingHeatData`）；C 段新增【狱火】每刻强制 `igniteHellfire`（先置位防递归）；【耐热】被动生效注释标注。
- **测试**：`NetherBallsLogicTest` 新增 2.0.0.2 断言（狱火100/旧50清理/配置150/守卫保留/链式先置位/粘附存活判定/5 词条适配），全量 211 例通过。

## 2.0.0.1 —— Tooltip 精简与【远古】局部染红、【高热】全实体传热、组合球分片模型补齐（2026-12-23）

- **Tooltip 清理**：【狱火】【高热】【唤魔】不再显示多余 Shift 说明（仅保留常显词条行）；【耐热】保留 `真（合）金不怕火炼` Shift 描述；【远古】改为单行文本，仅 `远古（0:15）` 由 `effectWithDuration` 局部染红，删除拆行 warningLine、整行 RED 与额外 detailLine；中英语言删除 5 个不再使用的键并改写 `entry.ancient` 为 `%1$s / %2$s` 单行格式。
- **【高热】全实体传热**：`BallHeatHelper.checkExternalHeatThresholds` 供外部热源加热球后立刻结算融化/引雷/狱火阈值（静止球亦可触发）；`BallPhysicsCore.onHitEntity` 在 hurtServer 之前对任意实体传热 —— 命中球实体走 `addHeat` + 立即阈值结算，命中生物保留 PVP 保护，命中非生物实体（矿车/船/盔甲架等）同样写入 PROSPECTING_HEAT + LAST_HEATED_TICK 并超过点燃阈值续燃。
- **组合球切片模型**：新增 16 个 `combo_piece_21..24_{1..4}.json`（分别映射 netherrack/magma/magic_quartz/netherite 的 quarter 贴图）；`items/combo_ball.json` 的 gui 与 fallback 共 8 处 combo_slot select 全部补齐 when 21..24 分发。
- **测试**：`NetherBallsLogicTest` 新增外部热源阈值结算（含耐热免疫融化/狱火单次引雷）；`BallTooltipTest` 新增 Tooltip 规则/语言键与组合球分片模型/8 处下发覆盖测试；全量 210 例通过。

## 2.0.0.0 —— 下界维度篇：4 颗新球、5 条新词条、【远古】药水与处决、【引雷】边沿单次触发（2026-12-23）

- **新球（4 颗）**：狱岩球【松散】【狱火50】、熔岩球【松散】【高热】、魔法石英球【魔法】【唤魔】、下界合金球（fireResistant）【穿甲】【耐热】【远古50】；物品注册、配方、切球来源（下标 21..24）、短名/半成品/弩/流星锤/3D 模型、标签与双语语言全部接入；创造栏与 JEI 自动展示。
- **词条模型**：BallProfile 新增 `FLAG_HIGH_HEAT / FLAG_EVOCATION / FLAG_HEAT_RESISTANT` 与 `hellfireThreshold / ancientThreshold` 字段及 helper；BallFragments 全链路透传（阈值切开不缩放、组合取最高；耐热通过 flags 组合 100% 生效且不进 PER_THROW）；BallChanceTrait 新增 HIGH_HEAT / EVOCATION；BallTooltip 补齐 5 条新词条常显与 Shift 描述。
- **【狱火】+【引雷】改造**：BallPhysicsCore 统一 addHeat/tryClearHeat/setHeatValue，带【狱火】拒绝任何降热（含引雷清零）；引雷改为 `shouldTriggerThunder` 满热边沿单次触发，无狱火清零后可再劈、有狱火整趟只劈一次；【狱火】满热冒火焰粒子，命中实体/方块或静止时单次点燃半径 5 格（豁免投掷者、遵守 PVP 保护）。
- **【高热】**：未落地命中实体/方块直接传递 50 热量（实体受 heatLivingMax 封顶，方块经 ProspectingHeatData 加热）；触地那一刻（dir==UP / onGround / settled）仍先加温再置 hasTouchedGround；熔岩粒子持续散发。
- **【唤魔】**：新增 BallEvocation —— 附魔书态判定、`BallAmmo.isBall` 首行拦截（不可手扔/弩/球堆/切石机/流星锤/发射器），BallItem.isFoil 与附魔书 tooltip，命中概率窃取 1 条附魔并生成附魔书态掉落物；BallAnvilHandler 新增附魔书态按原版规则合并（canEnchant、互斥、同级未满 +1）。
- **【耐热】+【远古】**：火/岩浆伤害免疫（球实体 fireImmune + hurtServer、BallHeatHelper 跳过融化、ItemEntity 掉落物经 EntityInvulnerabilityCheckEvent 防火）；ModEffects 注册 AncientEffect（负面，伤害最终 +level%），新增自定义伤害类型 ancient_execution 及其 bypass 标签与中英死亡文本；AncientExecutionTracker 命中赋予/升级【远古】，达到阈值触发永久每秒流失 10% 初始最大生命值处决（附件持久化 + 唯一属性修饰符 + 最后一滴血真伤斩杀/兜底死亡，死亡与重生清理）；客户端 AncientExecutionClientFx 生成纹理取样消散尘埃粒子。
- **配置**：hellfireIgniteRadius=5.0 / hellfireIgniteTicks=100 / highHeatTransferAmount=50.0 / evocationStealChance=0.02 / ancientDurationTicks=300 / ancientDrainPercentPerSec=0.10。
- **测试**：新增 NetherBallsLogicTest（狱火/引雷/高热/唤魔/耐热/远古/碎片透传），全量 207 例通过。

## 2.0.1.18 —— 沉重球添加【穿透20】（2026-12-26）

- `BallBehavior` 的沉重球注册链追加 `.withPenetration(20)`，手掷/弩射/流星锤/球筒与组合球均分、Tooltip 自动兼容。
- 补充沉重球穿透 20 与半/四分之一组合均分（10 / 5）单元测试，并同步双目录 Wiki 词条表。

## 2.0.1.17 —— 【践踏】半倍重锤坠落增伤与锤头砸地重锤式摔落减伤（2026-12-26）

- `BallTrampleHelper` 新增原版重锤分段的一半增伤公式（`trampleMaceDamageRatio` 默认 0.5）；追踪球与主人最大有效下落距离，直接命中实体与落地冲击波均追加增伤，坠落超过 5 格触发重砸音效。
- 【践踏】撞地触发从死代码 `onHitBlock` 移入 `BallPhysicsCore.onHit` 的 BLOCK 分支（顶部命中、非静止/滚动，减速与反弹前以瞬时冲击伤害触发），`setSettled(true)` 保留兜底。
- 锤头砸地且主人坠落 > 1.5 格时按原版重锤流程刹停 Y 速度、设置忽略当前冲量摔伤、同步速度与额外落地粒子并重置摔落距离；移除所有球无条件免摔伤的旧逻辑。
- 补充坠落增伤分段、下落距离与源码契约单元测试。

## 2.0.1.16 —— 修复践踏空中初始蓄力入口并翻倍沉重反向回收速度（2026-12-26）

- 【践踏】初始蓄力缓存按客户端/服务端隔离并处理玩家离线清理；扫描改用无碰撞形状（不被草/花/火把/地毯截断）；补齐球堆、流星锤与单球入口，FlailItem.use 双端捕获。
- 首次撞击方块顶面时以瞬时冲击伤害触发践踏并记录已触发，粘附判定也联动触发；使用结束兜底清理残留蓄力缓存。
- 沉重反向回收速度统一乘 2.0（新配置 `heavyPullSpeedMultiplier`），`heavyPullMaxSpeed` 默认由 1.8 提至 3.6，测试服旧 TOML 同步更新。

## 2.0.1.15 —— 修复【沉重】牵引速度同步（syncVelocity）与抬升/锤头重力（2026-12-26）

- `BallTrampleHelper` 新增统一 `pullEntityTowardHeavyTarget` 与纯向量 `computeHeavyPullVelocity`：方向改为脚底指向目标、离地/撞墙时抬升、写入 `Entity.syncVelocity = true` 与 `needsSync = true`；【践踏】击飞同步补上 `syncVelocity`。
- 沉重锤头收链改用统一牵引并同步线长，同时补回 RETURNING 分支的自身重力、空气阻力、方块碰撞与落地阻尼。
- 磁引手环改用统一牵引并在贴近时交付；普通沉重球回归反转移到 `homingBack` 之前，保持球本体正常重力/碰撞并保留扣耐久、速度缩放与超时逻辑。
- 补充牵引向量单元测试与源码契约断言。

## 2.0.1.14 —— 新增沉重球（践踏/沉重）与流星锤绳长基础数值化（2026-12-26）

- 新增 `rotation_craft:heavy_ball`：伤害 5、耐久 600、重量 7、弹性 0、蓄力 20、稀有度 0、流星锤绳长 60；【践踏】滞空每 4 格空气增加 1 级初始蓄力，落地范围伤害/击飞/地表粒子/重砸音效；【沉重】为唯一特性，不继承组合球。
- 球自动回归、磁引手环主动吸引、流星锤收链对【沉重】方向反转（改为牵引玩家），并加 5 秒免摔伤保护。
- 流星锤绳长纳入 `BallProfile` 基础数值与组合球均值向上取整（30/45/38/53/60）；修复锤头搜索半径、登录清理半径、客户端同步绳长、读档持久化与尖啸阈值 3 处超 30 格暗雷。
- 同步双目录 Wiki 与沉重球资源/模型/标签/配方。

## 2.0.1.12 —— 修复流星锤与联装球筒合成表拒绝堆叠材料（2026-12-26）

- `FlailRecipe` 的 `ballOrNull` 与 `chainOrNull` 去掉 `stack.getCount() != 1` 限制：堆叠的铁链或满耐久球放入合成格均可合成，工作台每次仍只消耗 1 个。
- `BallTubeUpgradeRecipe.matchPattern` 去掉 `stack.getCount() != 1` 限制：联装球筒升级时 5 号位堆叠拴绳（`minecraft:lead`）也可合成，单次与 Shift 批量合成均安全。
- 新增 `StackedRecipeInputContractTest` 源码契约断言。

## 2.0.1.11 —— 修复组合球流星锤 3D 锤头实体与物品图标渲染异常（2026-12-25）

- `Ball3DModels` 新增共享 `comboQuadrantKeys`（含 `COMBO_SOURCES` 兜底），`BallRenderer` 改为复用。
- `FlailHeadRenderState`/`FlailHeadRenderer` 接入组合球四象限 3D 两趟渲染（实心→半透明），无可用模型时才退回原版 2D；【潮涌】水纹与 3D 锁链照常提交。
- 新增 `FlailComboSpecialRenderer`：把组合球四象限合成后按 10×10 球头区域重采样并叠铁链层，提供值语义渲染键、LRU 动态纹理缓存与资源重载清理；`RotationCraftClient` 注册 `rotation_craft:flail_combo`，`items/flail.json` 在 bare 与普通分支补充 `combo_ball` 特例。
- 新增 `FlailComboRenderTest` 覆盖 26 球象限模型/铁链资源、像素映射边界与源码契约测试。

## 2.0.1.10 —— 彻底修复【封印】对生物压制失效（2026-12-25）

- `BallExtraTraits` 扩展封印清除：清 `setLastHurtByMob`、攻击态、拉弓/拉弩等使用物品、中立怒气、苦力怕膨胀、烈焰人蓄火与 Brain `ATTACK_TARGET`/`ANGRY_AT`；新增 `EntityTickEvent.Pre`、`LivingChangeTargetEvent`、`LivingIncomingDamageEvent` 三道拦截，`EntityTickEvent.Post` 去掉 `Enemy` 限制。
- `BlazeAttackGoalMixin` 在攻击 tick 开头检查封印，强制熄火并取消攻击；`BasaltSmokeManager.onMobDamaged` 对被封印生物早退，不再恢复仇恨。
- `BallPhysicsCore.traitFired` 增加服务端懒触发 `rollTraitsOnce`，防止第 0 刻即时命中漏掷词条。

## 2.0.1.9 —— 组合球数值类基础与数值类特性词条合成改为向上取整（2026-12-25）

- `BallFragments` 新增 `ceilValue`（带 1e-9 浮点容差）；二合一/四合一中伤害、重量、弹性、蓄力、不精确度、坚固、感应、磁吸、智慧、电击、穿透、破坏王、招蜂引蝶、滚雪球、狱火全部由向下取整改为向上取整；点金、滋养、粘附与阈值类/布尔类/唯一特性保持原规则，半成品碎片仍保留小数。
- `comboProfileRaw` 与 `toughAfterCombine` 同步改用 `ceilValue`，清除组合球取整用 `Math.floor`；同步 Wiki `球与词条.md` 说明与示例。

## 2.0.1.8 —— 修复切石机中间列表球切片预览与实际放入球对不上（2026-12-25）

- `BallCuttingRecipe` 新增 `shouldKeepCuttingOption` / `previewOptionCount`：不可切球隐藏切片条目，组合球仅保留四分之一条目且预览数量为 1，普通球保留 2/4。
- `StonecutterMenuMixin` 动态同步配方列表：读取球堆内真实球体 `BallClusterItem.asBall`，按 `sourceIndexFor` 重写预览 `FRAGMENT_SOURCE`、数量与显示栈；对球堆/组合球同 ID 换组件强制刷新 `setupRecipeList`；过滤耐久不足/唤魔书/未知来源与组合球半球条目，原版其他配方不动。
- 新增 `StonecutterBallPreviewTest`：纯逻辑、26 颗碎片资源对齐与源码契约测试。

## 2.0.1.7 —— 主防球筒【快速装填】自动装弹（CD 条/饰品栏）+ 主防狗坐下加速/空弹坐下/15% 起身回传（2026-12-25）

- 主防球筒支持【快速装填】（附魔台/附魔书），玩家背包与 Curios 饰品栏内按 `100/80/60` 刻周期自动补 1 组弹药；开始装弹即扣料并记入 `ActiveDefenseAutoReloadState`，到点安全写入，放不下则退回；球种白名单取当前槽内球种、装弹中球种与最近 2 种记忆球种。
- 客户端主防球筒叠加从底向上的半透明白色 CD 条（背包/容器/Curios/快捷栏），弹药数字压在其上；装弹/拦截改组件不触发换手晃动。
- 主防狗装弹按快速装填等级提速（站立 I/II/III=2.5/2.0/1.5 秒），坐下再翻倍（1.25/1.0/0.75 秒）；打空最后一组自动坐下，玩家可右键叫起；自动坐下的狗装填至 `max(2, ceil(15% 总弹药))` 时起身并安全传送至主人附近。
- 新增自动装弹状态组件/附件/4 项配置；补充 `WolfArmorLoadoutTest` 纯逻辑与源码契约测试。

## 2.0.1.6 —— 修复普通/空爆球筒狗不捡球 + 主防球筒狼铠中排 3 格均可放弹药（2026-12-25）

- `ModAttachments` 新增 `DOG_RELOAD_FORCED_SIT`；`WolfTubeAI` 装填前检查狼铠火药并记录强坐标记，缺火药不再坐下 10 秒；装填中补满/取空火药可提前取消，换筒/摘筒仅站起被强制坐下的狗，不误动玩家手动坐下。
- `WolfArmorLoadout` 新增 `hasAnyGunpowder`、`shouldStartTubeReload`、`shouldStandUpAfterReloadCancel`、`canManuallyPlaceBallInSlot`；主防补弹取弹顺序改为中排 1→2→3 从左到右。
- `WolfArmorMenu` 在主防球筒时允许中排三格手动/Shift 快速放入任意球或非空球堆；切回普通/空爆仍只允许主槽放入，已存在副槽球可正常取出消耗；`resetTubeTimers` 恢复强制坐下的狗；`WolfArmorHandler` 装填期主副手均禁止叫起。
- `DogBallBehavior` 捡球目标改为稀有度优先、同稀有度最近、等距实体 ID 稳定决胜，并扩展扫描覆盖狗自身周围（限制主人距离避免跟随瞬移）。

## 2.0.1.5 —— 【头皮屑】仇恨机制平衡（仅起烟瞬间掉仇恨，攻击可重新激怒）（2026-12-25）

- `BasaltSmokeManager` 新增 `clearInitialAggroForCloud`：烟幕生成瞬间一次性清除烟内及视线被遮挡怪物的当前目标、Brain 攻击目标、中立怒气与 `lastHurtByMob`；删除 `onServerTick` 每 5 刻持续清空仇恨的循环。
- 新增 `shouldBlockTargetChange` 与 `PROVOKED_TARGETS` 豁免表：烟幕存续期间仍阻断主动视线索敌，但受到玩家/生物主动攻击后立刻恢复对攻击者的仇恨，并在 20 秒（400 刻）内允许反击；`clearAggro` 补充清空 `lastHurtByMob`。
- `NetherSmokeAndGlowTest` 新增纯判定四组合与源码契约测试；同步本地双目录 Wiki（未推送）。

## 2.0.1.4 —— 修复主防白色拦截轨迹缺失 + 根治超音速拍球秒杀（2026-12-25）

- `ProjectileDamageLogic` 新增 10 参双保护中心重载：主防拦截时把被撞弹射物速度钳制到 `max(原速, 1.2)`、拦截球钳制到 `max(被撞球原速, 2.0)`，并依次避让狗与主人中心，夹缝叠加向上分量并清除水平危险分量。
- `ActiveDefenseSystem` 新增 `spawnInterceptTrail`（每 0.35 格一颗强制可见 CLOUD，8~28 颗），即时与飞行扫掠分支均画白烟；拦截球飞行途中每刻由 `BallPhysicsCore.tick()` 续画，碰撞点前再补最后一段；配置携带者/保护者 UUID 并传双中心。
- `BallPhysicsCore` 球撞球主防分支改走限速双中心偏转，不再走未限速 1D 弹性碰撞；球撞非球弹射物分支与即时拦截同步传双中心；保留 2 参/4 参旧重载。
- `ActiveDefenseAndDeflectionTest` 新增速度钳制、双中心避让与源码契约测试。

## 2.0.1.3 —— 空爆近炸多目标顶点分配（2026-12-25）

- `BallTubeLogic` 新增 `AirburstAssignedSlot` 与 `assignAirburstTargets`：主目标固定第 0 号锚点顶点，其余合法目标按距离由近到远依次占用点积最大的未占用顶点；多余弹药继续随机填充未占用顶点，`targetIndex = -1` 表示自由散射。
- `BallPhysicsCore` 近炸改为收集半径内全部合法存活生物并按包围盒距离升序；`triggerAirburst` 改为目标列表版，逐个给子球绑定 `airburstAimTargetId`，`RELEASE` 阶段沿用既有实时弹道解算分别瞄准各自目标。自然空爆 `FUSE_TIMEOUT` 与 1 参重载保持不变。
- `BallTubeTest` 新增 6 项多目标分配断言（1/3/7/20 数量、重复方向、源码契约）。

## 2.0.1.2 —— 空爆展开棱长改 1 格 + 生物近炸检测范围改 4 格（2026-12-25）

- 空爆子球正十二面体默认棱长 `2.0` → `1.0` 格（理论外接半径约 `1.4013` 格）；`airburstDodecahedronEdgeLength` 范围保持 `0.5 ~ 16.0`。
- 生物近炸默认检测半径 `3.0` → `4.0` 格；`airburstProximityRadius` 范围保持 `0.5 ~ 16.0`。
- 同步测试实例 `rotation_craft-startup.toml` 的已落盘旧值，防止旧配置覆盖新默认值；补充 `BallTubeTest` 默认值与外接半径断言；同步本地双目录 Wiki `球筒.md` / `配置项.md`。

## 2.0.1.1 —— 下界合金球合成配方材料调整（远古残骸 → 下界合金锭）（2026-12-25）

- `netherite_ball.json` 的 `8/4/6/2` 位材料由 `minecraft:ancient_debris`（远古残骸）调整为 `minecraft:netherite_ingot`（下界合金锭）；中心 `5` 位仍为下界合金升级锻造模板，产出 `count: 1` 不变。
- `BallShatterDrops` 按工作台配方反查原料，无需额外 Java 改动；新增 `NetherSmokeAndGlowTest` 配方材料断言。
- 同步本地双目录 Wiki `球与词条.md` 的下界合金球配方描述（两目录逐字一致，未推送）。

## 2.0.1.0 —— 狼铠球筒挂载系统 + 主动防御球筒【多重射击】容量翻三倍（2026-12-25）

- 主动防御球筒（含联装）适用【多重射击】，每格容量 `computeSlotCap(base, true)` = base×3，封顶 64；菜单 5 处上限统一走 `ActiveDefenseBallTubeItem.maxSlotStackOf`。
- 新增 `WolfArmorLoadout`（7 格：球筒 / 主弹药 / 2 副弹药 / 3 火药）、狼铠挂载菜单与 3 行原版风格界面、`WolfArmorHandler`（Shift+右键打开、装填期禁站立、狼铠打碎掉落内部物品）、实体附件与狼铠数据组件。
- 新增 `WolfTubeAI`：普通/空爆球筒远程轮射、坐下 10 秒装火药、装填失败放弃复位；主动防御球筒绕主人不捡球、5 秒补一组弹药、以狗为中心调用 `ActiveDefenseSystem.tickActiveDefenseForEntity` 拦截。
- 狗装备球筒狼铠时 `tierOf` 强制 `Tier.LOW`；捡回同种球优先并入狼铠三格；球筒/空爆装填锁定期间不捡球不开火。
- 新增 `WolfArmorLoadoutTest`（轮射 CD / 副槽门禁 / 多重容量与 UI 贴图 / 源码契约）并更新 `ActiveDefenseAndDeflectionTest`。

## 2.0.0.50 —— 完善空爆球筒：自然空爆底顶点对齐与生物触发弹道必中（2026-12-25）

- `BallTubeLogic` 新增 `AIRBURST_DOWN_ANCHOR` 与 `rotateIcosahedronToAnchor(anchorDir)`（Rodrigues 刚体旋转，保持 20 个顶点与 30 条等长棱）；`pickAirburstDirections` 新增 3 参锚点重载，固定保留第 0 号锚点方向；新增 `solveBallisticAimDirection`，按 MC 离散推进顺序（位移→阻力→重力）扫描并二分求最小正根，超射程取最优兜底，保证不返回零向量或 NaN。
- `BallPhysicsCore` 新增 `AirburstTriggerReason`（`FUSE_TIMEOUT` / `PROXIMITY_ENTITY` / `DEFAULT`）与 `airburstAimTargetId`（NBT `rc_airburst_aim_target`）；近炸优先于定时引信，按包围盒距离选最近合法存活生物，无目标时满 1 秒引信触发正下方对齐空爆。
- 保留 1 参 `triggerAirburst(ServerLevel)`；3 参实现按原因选取锚点：自然空爆对准正下方并固定第 0 子球为底顶点，近炸按「爆心 → 目标中心」对齐并给第 0 子球记录目标 UUID。
- 子球 RELEASE 阶段在停顿结束、真正发射前按目标实时位置/速度（过滤站地残留负重力）、真实初速、重力与阻力精确解算弹道；瞬发【尖啸】直瞄目标中心；保留原 `this.triggerAirburst(shriekLevel);` 协同。
- 新增 `BallTubeTest` 三组测试：正下方几何不变量、五种离散弹道命中/重叠、源码契约；离线测试构建并部署 `2.0.0.50`。

## 2.0.0.49 —— 修复部分球投掷 0 消耗耐久并增加每趟保底扣 1 点护栏（2026-12-25）

- `ProjectileDamageLogic` 新增 `shouldApplyMinimumThrowCost`：仅有限坚固、本趟未扣过、未空爆沉默、非虚影、非锤头时要求保底扣 1 点。
- `BallPhysicsCore` 新增并同步 NBT 字段 `durabilityConsumedThisThrow`；两处 `consumeDurability`、拦截即时结算与 `triggerAirburst` 扣耐久后均置位。
- 修补显性漏扣：`shriekLand` 弹性 0/无面时清零速度后补 `consumeDurability("尖啸")`；`bounceOffEntity` 末尾补 `consumeDurability("反弹")`。
- 新增 `ensureMinimumThrowDurabilityCost()`，并在 `enterSettledState`、`giveTo`、`hurtServer` 隐藏血量归零掉落前调用；`BallReturnHelper.deliverToOwner` 交付前同样调用，碎裂则直接 return 不再交付/掉落完整球。
- `ActiveDefenseSystem` 非 `BallPhysicsCore` 弹药回退构造 `BallProjectile` 时补齐 damage/weight/toughness/bounce。
- 新增 `BallThrowDurabilityCostTest`；离线全量测试通过；部署 `2.0.0.49.jar` 并移除 `2.0.0.48.jar`。

## 2.0.0.48 —— 支持球堆装填主动防御球筒（2026-12-25）

- `ActiveDefenseTubeContents` 新增 `ballCountInSlot`：球堆按内部球列长度计数，普通球按堆叠数计数；`ammoPairs` 按实际球数计算；`consumeOnePair` 识别球堆并逐颗取出最低耐久的一颗，剩余球重新封装为球堆（空则清空），普通球保持原逻辑，同时扣 1 个火药。
- `ActiveDefenseTubeMenu` 新增 `computeClusterInsertCount` 与 `tryInsertFromClusterIntoSlot`：上行球槽允许放入不超过每格上限的球堆，右键拆入 1 颗、左键/Shift 批量拆入至上限，按空槽/已有球堆/普通球三种情形合并或转普通堆叠，并从来源球堆扣减；重写 `clicked` 拦截球堆点击，升级 `quickMoveStack` 支持球堆批量分流，阻止大球堆被原版点击硬塞。
- 新增拆入数量全分支与源码契约单测；离线全量测试通过；部署 `2.0.0.48.jar` 并移除 `2.0.0.47.jar`。

## 2.0.0.47 —— 拦截碰撞即时扣除耐久、不坚固球即时碎裂与完整命中效果（2026-12-25）

- `ProjectileDamageLogic` 新增 `InterceptDurabilityResult` 与 `computeInterceptDurability`：永久坚固 `-1` 不扣不碎，不坚固 `<=0` 碰撞即碎，有限坚固扣除 `1 + max(0, extraCost)`，归零即碎。
- `BallPhysicsCore` 新增 `tryTriggerHellfireOnceAt(level, hitPos)`，原 `tryTriggerHellfireOnce` 委托到球当前位置；重写 `handleActiveDefenseIntercept`：先补掷骰并同步位置，补全【狱火】【脉冲】【尖刺】【尖啸】【引雷】【粘附】、本球材质命中音与拦截音；按上述判定即时扣除耐久/碎裂，碎裂时发送 `ParticleTypes.ITEM` 粒子并调用 `burst()`，未碎裂的【头皮屑】启动标准 5 秒喷烟，移除旧的 `tryAnchorStickSmoke` 与 `consumeDurability` 调用。
- 即时拦截与其它弹射物偏转现在同时设置 `hasImpulse`（26.3 以反射兼容字段，实际以 `setDeltaMovement` + `needsSync` 为保证）、`needsSync`，并对被拦敌方【智慧】球清零 `wisdomLockedTargetId` / `wisdomLockedTicks`。
- 新增拦截耐久全分支与源码契约单测；离线全量测试通过；部署 `2.0.0.47.jar` 并移除 `2.0.0.46.jar`。

## 2.0.0.46 —— 修复主动防御球筒计数显示与解析预判即时拦截（2026-12-25）

- **计数显示/同步**：`ActiveDefenseTubeDecorator.DECORATION_HEIGHT` 由 24 改为 18，新增 `isWithinViewport`，快捷栏槽位恢复显示；颜色显式 `0xFFFFFFFF` / `0xFFAAAAAA`。`ActiveDefenseTubeContents` 紧凑构造对非空 ItemStack 做 `.copy()`，并按槽位长度与 `ItemStack.isSameItemSameComponents` + count 重写 `equals/hashCode`。`ActiveDefenseTubeMenu` 容器维护 `liveSlots` 镜像，get/remove/set/setChanged/clear 全部即时 `syncToStack()` 并 `playerInventory.setChanged()`，修复 Shift 合并堆叠时不写回组件的问题。
- **拦截重构**：`ActiveDefenseSystem` 新增解析预判 `solveIntercept` 与 `InterceptSolution`，移除 `scale(2.0D)` 硬编码；单弹射物按 UUID 永久只尝试一次（200 刻清理超过 1200 刻旧记录）；完整过滤静止箭、已落定/空爆/拦截球、钓鱼钩、经验瓶、友方弹射物与受保护的玩家弹射物；原版弹药回退 `new BallProjectile`；计算交汇点，`timeTicks <= 1.25` 时撒 5 颗 CLOUD 轨迹粒子并立即结算偏转/词条/额外 50 点耐久，否则交给无节流连续扫掠；同一刻允许多个目标逐一拦截。
- **碰撞扫掠**：`BallPhysicsCore` 新增 `resolveImmediateActiveDefenseIntercept`，在交汇点即刻令拦截球与目标弹射物偏转并触发拦截结算；`tick` 对未结算主防拦截球或速度平方 > 4 的球解除 4 刻碰撞节流；球与其它弹射物查询框改为 `new AABB(from, this.position()).inflate(contact + 1.0D)` 整段胶囊，主防拦截球接触半径放宽至 0.9D 并跳过球间 id 顺序限制。
- **测试**：新增 `isWithinViewport`、内容值相等/防御性拷贝、`solveIntercept` 迎面/侧飞/静态靶以及源码契约断言；离线全量测试通过；部署 `2.0.0.46.jar` 并移除 `2.0.0.45.jar`。

## 2.0.0.45 —— 修复主动防御球筒 UI 错位与原版空槽轮廓（2026-12-24）

- 修复 `ActiveDefenseTubeScreen` 直接整张 `generic_54.png` 顶部拼接导致的玩家背包框错位：改为标题栏+2 行箱子（0..53）与原版玩家背包（v=126、高 96）两段拼接，GUI 高度 150。
- 修正 `ActiveDefenseTubeMenu` 四个 Y 常量（18 / 36 / 67 / 125），新增 `slotLeftX(int barrels)` 按原版整格公式水平居中（9 联→8 … 1 联→80），并用它替换旧的 `left` 计算。
- 联装数不足 9 时先用原版灰底抹掉多余凹槽，再逐格贴回居中有效的 18×18 原版单槽贴图；空槽轮廓按 `slot.x, slot.y` 原位绘制（不再减 1）；删除重写的 `extractLabels`，消除标题重影。
- 空槽轮廓图已由猫猫替换为 MC 26.3 原版雪球/火药单色轮廓，本版未修改这两张图。
- 新增 `activeDefenseTubeLayout` 布局单测（4 个 Y 常量、5 个槽位 X、源码契约）。

## 2.0.0.44 —— 狱火修复 + 尖啸 PVP + 球/弹射物碰撞 + 主动防御球筒（2026-12-24）

- **狱火修复**：`ProjectileDamageLogic` 新增 `effectiveVolleyAge`；`BallPhysicsCore` 新增 `airburstReleaseTick`/`airburstVolleyId` 并同步 NBT，空爆子球同批免撞改用释放龄与批次 ID；命中实体与方块时把精确撞击点传给狱火溅射。`BallHeatHelper` 新增 4 参重载，方块加热前只对中心位置做一次 `ServerProtectionGuard.canPlaceOrModifyBlock` 检查，批量写热量后统一 `markDirty()`；`ProspectingHeatData` 条目上限扩容至 16384 并新增不标脏的 `addHeatRaw`。
- **尖啸 PVP**：`BallExtraTraits.shouldSkipShriekTargetByPvp` 接入 `shriekSegment`、`shriekImpactOnly`、`shriekPathOnly` 三处生物循环，玩家目标受 PVP 保护拦截。
- **球 ↔ 弹射物碰撞**：`ProjectileDamageLogic` 新增 `computeProjectileDeflection` 沿法线一维弹性解算并保证被保护方向翻转外推；`BallPhysicsCore.collideWithNearbyBalls` 统一同批免撞与主防拦截球旁路，新增与非 `BallProjectile` 的其它 `Projectile` 连续线段碰撞、速度偏转与穿透防护；主动防御拦截成功时结算狱火/脉冲/尖刺/尖啸/头皮屑并按配置扣除 50 点耐久。
- **主动防御球筒**：新增 `ActiveDefenseTubeContents`（Cod​​ec/StreamCodec 注册为 `ModComponents.ACTIVE_DEFENSE_TUBE_CONTENTS`）、`ActiveDefenseBallTubeItem`、`ActiveDefenseTubeMenu`、`ActiveDefenseTubeScreen`、`ActiveDefenseTubeDecorator`、`ActiveDefenseCurioAccess`、`ActiveDefenseSystem`；注册 1/3/5/7/9 联装物品与创造栏、模型/语言/Curios 三槽标签；新增主防配方（7139 铁锭 + 46 活塞 + 2 侦测器）与 4 张联装升级配方；`BallTubeUpgradeRecipe` 合并内容与 500 基础耐久；界面空槽绘制猫猫新绘 7 张贴图中的两张槽位轮廓，右下角装饰器显示弹药组数并做 16×24 越界保护。
- **配置**：新增 `activeDefenseRadius=5.0`、`activeDefenseSpeedMultiplier=10.0`、`activeDefenseInterceptToughnessCost=50`、`activeDefenseMaxSlotStack=2`。
- **测试与部署**：新增 `BallAirburstHellfireBlockHeatTest`、`ActiveDefenseAndDeflectionTest`；离线全量测试构建通过；部署 `2.0.0.44.jar` 并移除 `2.0.0.43.jar`（未修改猫猫已落盘 7 张贴图）。

## 2.0.0.43 —— 【照明】与【荧光】区域融合批量扫描及动态光源网格优化（2026-12-24）

- **【照明】区域融合**：`BallIlluminate.tick` 改为 O(1) 登记进按维度缓冲 `PENDING_BY_DIM`，新增 `LevelTickEvent.Post` 统一处理；同刻按 `(体素键, owner UUID)` 去重并用 `groundCache` 缓存 48 格地面射线；新增 `sampleVoxelKey`、`clusterIntersectingBounds`、`unionBounds` 纯逻辑，按 4 格 pad 将相交区域融合为连通簇，每簇仅 1 次大 AABB 实体查询，`illuminatedThisTick` 去重后每只生物仅施加一次发光效果/刷新到期/变色同步/2 颗阵营粒子。
- **【荧光】动态光源网格融合**：`BallLightManager` 新增 `LIGHT_CELL_SIZE=3`、`LIGHT_HOLD_TICKS=4`、`MAX_LIGHT_UPDATES_PER_TICK=24`、`lightCellKey`、`shouldExpireLightCell`；`tickFluorescence` 改为按维度缓冲登记；`LevelTickEvent.Post` 按 3×3×3 粗网格共享 15 级光源，已有光源仅刷新活跃刻，失覆盖滞留 4 刻后回收，单维度单刻最多 24 次放置/拆除，所有 `setBlock` 使用 flag 2；发光扫描每 5 刻按区域聚类并去重，同批生物仅施加一次。
- **缓存与拖尾限频**：`BallIlluminate`/`BallLightManager` 提供 `clearRuntimeCaches` 并接入 `BallPhysicsCore.clearRuntimeCaches`；`redstoneTrailTick` 对 `isMultishotSide` 子球拖尾间隔由 2 刻降为 6 刻（主球仍为 2 刻）。
- **测试与部署**：新增 `BallLightClusterOptimizationTest` 覆盖聚类/并集、粗网格负坐标与过期判定、全部源码契约；离线全量 285 例通过；部署 `2.0.0.43.jar` 并移除 `2.0.0.42.jar`。

## 2.0.0.42 —— 球筒贴图方向调整（2026-12-24）

- 所有球筒、联装球筒与空爆球筒贴图已逆时针旋转 90°，炮口统一朝向物品栏左上（仅资源贴图调整，未改动 Java 源码）。

## 2.0.0.41 —— 词条联动与 MC 26.3 `damageCooldownTime` 全面修复（2026-12-24）

- **【尖啸】全面联动**：`BallPhysicsCore` 新增 `tryTriggerHellfireOnce(ServerLevel)` 跨包入口；`BallExtraTraits` 新增 `shouldTriggerAncientOnShriekHurt`、`shouldAvoidSameSideByKindness`、`isProtectedByKindness` 与 `shriekHurtWithTraits`，让尖啸路径/落点伤害接入【远古 N】【狱火 X】【唤魔】【电击 N】【熔融】【魔法】【敛财】【封印】【金光闪闪】【招蜂引蝶 N】【尖刺】；路径/落点每次仅首个触发实体允许生成类词条（`pathSpawnUsed/impactSpawnUsed`），粘附冲击波与虚影路径不额外生成实体，并在唤魔移除球后立即中止；尖啸三条生物循环补【善良】同阵营避友。
- **MC 26.3 无敌帧统一**：`shriekHurt` 改为返回 `boolean`，普通与末影龙部件分支在结算前后清零 `damageCooldownTime` 与 `invulnerableTime`（虚影通道同步保存/恢复龙冷却，普通虚影通道走 `hurtWithContext` 返回值）；`BallShockChain` 保存/清零/失败还原 `damageCooldownTime`；`AncientExecutionTracker` 补处决前清零并新增 `onAncientHit(level, ancientThreshold, killer, victim)` 重载；`MobBallSpecials` 改用 `BallWisdomHelper.isInInvulnerableFrame(victim)` 并在 `onDamagePost` 补接【远古 N】。
- **范围词条【善良】避友**：`BallThunder` 的 `release` 范围/单体伤害与 `collect` 候选过滤均跳过同阵营目标；`BallHeatHelper.triggerHellfireSplash` 对同阵营生物跳过热量注入。
- **【滚雪球】合并补齐**：`BallSnowballHelper` 新增 `hasMergeableSpecialTraits`、`mergeHellfire`、`mergeAncientThreshold`；`mergedProfile` 早退改用新判断（覆盖引雷/熔融/狱火/远古等），并合并狱火与远古阈值。
- **【粘附】三缺口修复**：`BallStickHelper` 命中支持 `EnderDragonPart`（原子龙部件清零冷却后还原速度并继续词条）、普通/虚影通道统一走各自无敌帧处理；【封印】补玩家安全门，【敛财】兼容无 LivingEntity 主人的发射器来源。
- **测试与部署**：新建 `BallTraitSynergyRegressionTest` 覆盖纯逻辑全分支与全部源码契约；离线全量 282 例通过；部署 `2.0.0.41.jar` 并移除 `2.0.0.40.jar`。

## 2.0.0.40 —— 修复【智慧】卡在怪碰撞箱内 0 伤害抽搐（2026-12-24）

- **统一可命中门控**：`BallPhysicsCore` 新增 `isPiercingIgnored(Entity)` 与 `canWisdomHitTarget(Entity)`（目标为 null、已在 `piercingIgnoreEntityIds` 或 `canHitEntity` 返回 false 时一律拒绝），并将 `markEntityHitCooldown` 改为包内可见；新增 `wisdomOverlapTicks` 并在 `clearWisdomOrbitState()`、`onHitEntity()` 清锁处归零。
- **全链路接入**：`BallWisdomHelper` 的 `tryWisdomLock`（怪物主人目标分支与主扫描）、`findHigherTierTarget`、`tickOrbit` 的 `switchTarget` 扫描、`steerLockedTarget` 开头有效性检查全部接入 `!ball.canWisdomHitTarget(...)`，避免锁定穿透免疫/不可命中的目标导致每刻 180° 抽搐且 0 伤害。
- **重叠脱离兜底**：`BallWisdomHelper` 新增 `WISDOM_OVERLAP_STALL_LIMIT=3`、`canWisdomLockCandidate`、`shouldReleaseOverlapStall`；`steerLockedTarget` 在制导转向前检测球与目标碰撞箱 `inflate(0.1)` 重叠，连续 3 刻仍重叠则释放锁、`markEntityHitCooldown(target)`、沿远离目标方向以不低于 0.6 的速度弹开并同步；离开重叠则重置计数；`releaseLock`、`lockOnto`、`launchOrbitStrike` 均清零重叠计数。
- **测试与部署**：`BallWisdomIFrameHoverTest` 新增 `canWisdomLockCandidate` 全分支、`shouldReleaseOverlapStall` 阈值与源码契约断言；离线全量 278 例通过；部署 `2.0.0.40.jar` 并移除旧 `2.0.0.39.jar`。

## 2.0.0.39 —— 【智慧】重锁再武装【尖啸】+ 空爆防钻方块 + 粒子清晰度优化（2026-12-24）

- **尖啸重武装**：`BallWisdomHelper` 新增 `WISDOM_SHRIEK_REARM_COOLDOWN_TICKS=4` 与纯函数 `canRearmShriekOnWisdomLock`；`lockOnto` 末尾及 `launchOrbitStrike` 的 free 分支末尾调用 `ball.tryRearmShriekFromWisdom`。`BallPhysicsCore` 新增 `wisdomShriekRearmCount`、`lastShriekTriggerTick` 与 `tryRearmShriekFromWisdom(ServerLevel)`：首次尖啸空放后记录触发刻并清除普通追踪锁，之后被【智慧】重新锁定/转向时在冷却与总次数（封顶 `profile().wisdom()`、含尖啸/非沉默/非展开/非粘附/非喷烟/非回归门禁）校验通过后重置 `shriekFired/shriekDone` 重新武装，避免一次放空永久退化。
- **空爆防钻方块**：`BallTubeLogic` 新增 `AIRBURST_WALL_MARGIN=0.35`、`AIRBURST_MIN_EXPAND_RADIUS=0.25` 与 `clampedAirburstRadius`；`triggerAirburst` 对每个子球方向用 `ClipContext` 探测到方块距离，按墙面安全余量钳制正十二面体展开半径（极近墙保底 0.25 格）；`tick()` 的 `RELEASE` 分支落位前加入 `noCollision` 自由空气兜底（沿 `-releaseDir` 最多退 4 步、每步 0.35 格，仍碰撞回退 `airburstStageOrigin`），防止解除沉默瞬间卡入方块导致尖啸 0 格截断。
- **粒子与测距**：`BallExtraTraits.shriekSegment` 的 `multishotSide` 短段音波粒子密度改为 `Math.max(3, (int) (from.distanceTo(end) / 1.5D))`；`BallWisdomHelper.findShriekWisdomTarget` 统一使用 `candidate.getBoundingBox().getCenter()` 作为测距中心（`isShriekCandidateInRange(point, candCenter, wisdomRadius)` 与距离排序一致）。
- **测试与部署**：`BallShriekWisdomRefractTest` 新增 `canRearmShriekOnWisdomLock` 全分支及源码契约；`BallTubeTest` 新增 `clampedAirburstRadius` 无墙/靠墙/极近保底断言与源码契约；离线全量 276 例通过；部署 `2.0.0.39.jar` 并移除 `2.0.0.38.jar`。

## 2.0.0.38 —— 空爆子球三阶段改造：沉默展开正十二面体 → 顶点停顿 → 原速齐射（2026-12-24）

- **正十二面体几何与阶段纯逻辑**：`BallTubeLogic` 新增 `dodecahedronCircumradius(edgeLength)`（R = a·√3·φ/2，a=2 时约 2.8025 格，20 个顶点恰好 30 条棱长 2.0）、`AirburstStagePhase{EXPANDING,PAUSING,RELEASE}`、`AirburstStageStep` 与 `computeAirburstStageStep`（匀速直线到顶点 → 顶点精确停顿 → RELEASE）。
- **配置**：`Config.ball_tube` 新增 `airburstDodecahedronEdgeLength=2.0`（0.5..16.0）、`airburstExpandTicks=8`（1..100）、`airburstPauseTicks=6`（0..100）及 getter。
- **核心状态机**：`BallPhysicsCore` 新增同步字段 `DATA_AIRBURST_STAGING` 与 `isAirburstStaging/setAirburstStaging`、服务端阶段字段（origin/dir/speed/radius/ticks/expand/pause）与 `startAirburstStaging`；`triggerAirburst` 改为让每颗子球从母球位置沿分配方向启动沉默展开（保留 `multishotSide`、初始耐久及全部属性继承）。
- **tick 三阶段**：紧接 replay 检查后先驱动空爆阶段——客户端按同步速度推进位置并保持无重力/无碰撞；服务端逐刻按 `computeAirburstStageStep` 展开、顶点停顿，RELEASE 时解除沉默/恢复物理重力、清空阶段字段并调用 `shoot` 原速齐射，本刻穿透执行常规 tick 让【尖啸】/【智慧】等词条正常爆发。
- **全链路沉默防护**：`canHitEntity`（自身与对方）、`hitTargetOrDeflectSelf`、`onHit`、`onHitEntity`、`collideWithNearbyBalls`、`canEnterSettledState`、`getAirDrag` 均对 staging 状态生效；实体 NBT 持久化 `rc_airburst_staging` 及 origin/dir/speed/radius/ticks/expand/pause，读档缺 origin/dir 时安全解除沉默。
- **测试与部署**：`BallTubeTest` 新增正十二面体顶点/30 棱几何验证、三阶段步进（8 刻展开 + 6 刻停顿 + RELEASE）与源码契约断言；离线全量 273 例通过；部署 `2.0.0.38.jar` 并移除旧 `2.0.0.37.jar`。

## 2.0.0.37 —— 【尖啸】未被阻挡时射程上限调整为 64 格（2026-12-24）

- `Config.shriek.maxRange` 默认值由 `256.0` 改为 `64.0`（保持可配置范围 `8.0..4096.0`）；`BallExtraTraits.SHRIEK_MAX_RANGE` 常量及注释同步为 `64.0D`，并更新 `FlailHeadEntity` 相关说明，明确未被方块阻挡时沿射线最多 64 格收尾，撞墙仍按实际碰撞点结算与反射。
- 同步测试客户端旧配置 `rotation_craft-startup.toml` 的 `maxRange = 256.0 → 64.0`，避免 NeoForge 保留旧值覆盖新默认值。
- `BallShriekWisdomRefractTest` 增加默认 64 格断言；离线全量 270 例通过。

## 2.0.0.36 —— 修复【尖啸】+【智慧】追踪与折射失效（2026-12-24）

- **远距候选与视线**：`BallWisdomHelper` 新增纯函数 `isShriekCandidateInRange`（严格以当前射线点 `point` 为圆心判断智慧半径）与 `findShriekWisdomTarget`，移除原 `steerToward` 的 64 格发射点距离门，补上从当前射线点到候选包围盒中心的方块视线 `ClipContext` 检测（仅 MISS 可选），保留排除集与 `isBetterCandidate` 优先级排序；`steerToward` 直接委托 `findShriekWisdomTarget` 并返回指向目标胸口中心的单位向量。
- **统一接口**：`BallPhysicsCore` 新增 `public int getWisdomRemainingForShriek()`（未初始化 -1 按 profile 智慧次数计算，最低 0），供尖啸读取本趟智慧折射额度。
- **撞墙反射顺序**：`BallExtraTraits` 新增 `computeShriekPostBounceDir(incomingDir, faceNormal, steeredDir)` 与 `projectOntoSegment`；撞墙时先按入射方向做镜面反射得到离墙起点，再以 `steerPathWithExclude` 判断追踪方向，只有追踪方向确实朝向墙外（dot > 0.05）才采用，否则回退镜面反射，修复先转向后反射导致射回地下/墙内的问题。
- **空中追踪与连锁折射**：重构 `shriek()` 射线循环，维护 `shriekVisited`、`wisdomRefractLeft`、`wisdomRefractTotal = max(SHRIEK_WISDOM_MIN_SEGMENTS, getWisdomRemainingForShriek())`、`maxSteps = maxBounces + total*2 + 2`，每步先检索智慧：
  - 分支 A：当前射线点半径内有未访问目标则直接朝目标胸口夹取并折跃命中、记入 visited、扣折射额度；未撞墙且仍有射程与穿透额度时消耗穿透并推进到目标中心继续连锁下一只；
  - 分支 B：沿当前段胶囊扫描中途进入智慧半径的目标（`projectOntoSegment` 取最小 t、垂直距离 ≤ wisdomRadius、拐点到目标无遮挡），段截断到拐点并以 `triggerImpact=false` 只铺音波路径与路径伤害，下一轮由分支 A 折向贯穿，实现怪群间连锁折射。
- **空中不误爆**：`shriekSegment` 新增 `triggerImpact` 参数，仅 true 时结算落点 10 格范围伤害、debuff、`WARDEN_SONIC_BOOM` 音效与 `shriekBurst` 球壳粒子；空中折射拐点传 false。
- **测试与部署**：新建 `BallShriekWisdomRefractTest` 覆盖反射方向优先级、投影、远距候选范围与源码契约；离线全量 270 例通过；部署 `2.0.0.36.jar` 并移除 `2.0.0.35.jar`。

## 2.0.0.35 —— 粘附、尖刺与逆流虚影独立无敌帧同步适配 MC 26.3 `damageCooldownTime`（2026-12-24）

- **全仓补齐**：同步修复 4 处仍仅操作旧 `Entity#invulnerableTime` 的无敌帧逻辑，全面兼容 MC 26.3 `LivingEntity#damageCooldownTime`：
  - `BallStickHelper.stickStrikeInner`：伤害前同步清零 `living.damageCooldownTime = 0`。
  - `BallStickDamageGuard.onIncomingDamage`：伤害前同步清零 `event.getEntity().damageCooldownTime = 0`。
  - `DripstoneShard`：判断 `living.damageCooldownTime > 0 || living.getInvulnerableTime() > 0`，并保存/清零/失败恢复 `damageCooldownTime`。
  - `PhantomIFrameTracker.hurtWithIndependentIFrames`：在 `try/finally` 前后同步保存/清零/恢复 `target.damageCooldownTime`。
- **测试**：`BallWisdomIFrameHoverTest` 新增 `mc263DamageCooldownContracts` 覆盖上述 4 处源码契约。

## 2.0.0.34 —— 修复 MC 26.3 无敌帧字段迁移导致【智慧】球壳环绕第 0 刻退出的致命问题（2026-12-24）

- **根因定位**：反编译 MC 26.3 `LivingEntity` 字节码确认，原版受伤无敌帧已从 `Entity#invulnerableTime` 迁移至 `LivingEntity#damageCooldownTime`（受伤时置 `20`，`> 10` 拦截伤害）；`Entity#getInvulnerableTime()` 受伤后恒为 `0`，导致 `BallWisdomHelper.tickOrbit` 在进入环绕的第 0 刻就误判无敌帧已结束、立刻退出环绕重击，`BallPhysicsCore.onHitEntity` 的 `targetWasInIFrame` 也恒为 `false`。
- **修复**：`BallWisdomHelper` 新增 `effectiveInvulnerableTicks(damageCooldownTime, entityInvulnerableTime)`、`invulnerableTicksOf(LivingEntity)` 与 `isInInvulnerableFrame(LivingEntity)`，统一取 `Math.max(entity.damageCooldownTime, entity.getInvulnerableTime())`；`BallPhysicsCore.onHitEntity` 改调 `BallWisdomHelper.isInInvulnerableFrame(iFrameCheck)`。
- **测试**：`BallWisdomIFrameHoverTest` 补充 `effectiveInvulnerableTicks` 与 `damageCooldownTime` 源码契约断言。

## 2.0.0.33 —— 【智慧】球壳环绕 3D 散开、丝滑步进与防擦地精修（2026-12-24）

- **平射叉积散开修复**：`BallWisdomHelper.computeOrbitAxis(rel, bounce, seed)` 在叉积退化或接近纯水平（`|cross.normalize().y| < 0.15`）时统一启用 `seed`（黄金角方位角 + 6.3°~18° 倾角 + 奇偶正反旋向）散开，并把最大轨道倾角从 25° 收紧到 18°（`MIN_ORBIT_AXIS_Y=cos(18°)`），彻底避免多球平射时挤在同一条擦地平面。
- **丝滑角步进与防擦地钳位**：新增 `ORBIT_MAX_THETA_PER_TICK=0.135π`（约 24.3°/刻）、`ORBIT_MIN_THETA_PER_TICK=0.18`（约 10.3°/刻），`computeOrbitNextPos` 新增 6 参重载支持 `minY` 底部安全高度钳位（保持 3D 球壳半径严格等于 2.0）；`tickOrbit` 传入 `target.getY() + 0.35D`，并在目标失效/死亡/卸载时同步清理 `clearOrbitStrikeReservation`。
- **环绕免除空气阻力**：`BallPhysicsCore.getAirDrag()` 对 `this.isWisdomOrbiting()` 返回 `1.0F`，消除原版 `applyInertia()` 的 `0.99` 减速导致的客户端/服务端位置偏移与微抖。
- **测试**：更新 `BallWisdomIFrameHoverTest`（18° 倾角、6 个不同 `seed` 的平射轴互不相同、丝滑角速度区间、`minY` 钳位恒定 2.0 半径、近距平滑扩张与新源码契约）。

## 2.0.0.32 —— 【智慧】多球环绕随机轮流突袭 + 3D 散开 + 防互撞（2026-12-24）

- **单目标随机轮流突袭**：`BallWisdomHelper` 新增 `ORBIT_STRIKE_RESERVATION_TICKS=10`、`WISDOM_ORBIT_MAX_TICKS=240`、`selectRandomOrbitStrikerIndex`、`isOrbitStrikerReservationActive` 与按维度隔离的 `ORBIT_STRIKE_RESERVATIONS`（WeakHashMap）预约表；`tickOrbit` 保留 2 格内其他目标转火为最优先，在目标无敌帧结束时从当前环绕该目标的候选球中随机仅派 1 颗 `launchOrbitStrike` 俯冲，其余继续留在 2 格球壳等待下一轮，突袭预约 10 刻内防止重复派球。
- **3D 立体散开**：`computeOrbitAxis` 新增 `seed` 三参重载（两参兼容委托 seed 0），共线退化时按实体 ID 生成倾角约 6°~25°、正反旋向交替的分散轴；`enterOrbit` 使用 `ball.getId()` 计算轴，避免多球同向齐射叠成一颗。
- **禁止环绕球互撞**：`BallPhysicsCore.canHitEntity` 对 `BallPhysicsCore` 分支增加 `this.isWisdomOrbiting() || otherBall.isWisdomOrbiting()` 直接屏蔽；`ballTickPost` 在环绕时跳过 `collideBallsTick()`；`collideWithNearbyBalls` 遍历其他球时跳过任一方处于环绕态的碰撞。
- **命中清理预约**：`onHitEntity` 在 `hurt == true` 且命中 `LivingEntity victim` 时调用 `BallWisdomHelper.clearOrbitStrikeReservation(serverLevel, victim.getUUID())`，让后续目标未被命中时不再被残留预约阻塞。
- **测试**：`BallWisdomIFrameHoverTest` 新增随机索引边界、预约有效期、三参轴分散/正反旋向与源码契约断言；全量 265 例通过。

## 2.0.0.31 —— 修复【智慧】半径 2 格球壳环绕未生效（2026-12-24）

- **智慧次数懒初始化**：`BallPhysicsCore` 新增 `ensureWisdomUsesInitialized()`，在 `rollTraitsOnce()`、`onHitEntity()` 伤害/环绕判定前及 `ballTickPost()` 初始化位置调用；修复首次直击时 `wisdomUsesLeft == -1` 导致 `shouldEnterOrbitAfterHit` 的“仍可追踪”判定恒为 false、无法进入环绕及影响发光倍率的问题。
- **环绕轴倾角钳制**：`BallWisdomHelper.computeOrbitAxis` 在叉积退化时直接返回竖直轴 `(0,1,0)`；并对一般轴把 `|y|` 钳制到 `MIN_ORBIT_AXIS_Y=cos(25°)` 以上，确保轨道平面相对水平面倾角 ≤25°、半径 2 格最低点仅低于目标中心约 0.845 格，杜绝钻地。
- **球壳步进平滑**：`computeOrbitNextPos` 增加径向平滑扩张（`curDist + max(speed, 0.85)` 渐进到半径，最多 1~2 步）并把单刻角步进钳制到 `0.12..0.24π`，保留原始弹开速度存储于 `wisdomOrbitSpeed`，修复无敌帧窗口内大折线/径向瞬移。
- **环绕方块保护与客户端同步**：新增同步字段 `DATA_WISDOM_ORBIT_TARGET_ID`（默认 -1）及 `get/setWisdomOrbitTargetEntityId`、`isWisdomOrbiting`，在 `clearWisdomOrbitState`/`enterOrbit`/`clearOrbit` 维护双端 ID；`shouldIgnoreOrbitCenterCollision` 同时匹配服务端 UUID 与客户端同步 ID；`onHit` BLOCK 分支在 `isSettled()` 之后保护环绕态（翻转环绕轴、安全退墙、清速后 `return`，不触发 bounceOff/扣耐久）；`canEnterSettledState()` 对环绕态返回 false；`ModEntities.BALL` 的 `updateInterval(10)` 改为 `2`。
- **测试**：更新 `BallWisdomIFrameHoverTest`（轴倾角 ≤25°、球壳 2.0 多步稳定、高速单步 ≤0.25π、近距 0.4 格 1~2 步扩张、源码契约）；全量 261 例通过。

## 2.0.0.30 —— 【智慧】升级为「半径 2 格 3D 球壳轨道环绕」机制（2026-12-24）

- **Config.wisdom**：新增 `orbitRadius`（默认 `2.0`，范围 0.5..8.0）与 `orbitSwitchRadius`（默认 `2.0`，范围 0.5..10.0）及 getter `wisdomOrbitRadius()` / `wisdomOrbitSwitchRadius()`。
- **BallPhysicsCore**：新增球壳环绕状态字段 `wisdomOrbitTargetId / wisdomOrbitSpeed / wisdomOrbitAxis / wisdomOrbitTicks / wisdomOrbitFreeReattack / pendingWisdomOrbitTarget / pendingWisdomOrbitFreeReattack`，在 `setSettled(true)` 与 `resetThrowTraitFlags()` 清零；新增 `clearEntityRehitCooldown(Entity)`；三处碰撞门由 2.0.0.29 的无敌帧拦截改为 `shouldIgnoreOrbitCenterCollision`（仅环绕态屏蔽环绕中心，非环绕态正常撞击原版无敌帧高伤叠加）。
- **命中结算**：`onHitEntity` 记录 `targetWasInIFrame`，发光目标倍率延后清零（仅 `hurt == true` 才清 `wisdomUsesLeft/wisdomTargetGlowing`，否则恢复 `wisdomHitMultiplier=1`），命中后按 `shouldEnterOrbitAfterHit` 登记环绕目标（`hurt` 且仍可追踪，或 `!hurt && iFrame` 免费再攻）；反弹路径在 `bounceBack()` 取得真实速度后调用 `enterOrbit`，`friendlyBounced` / 穿透继续 / 破碎分支清空 pending。
- **BallWisdomHelper**：撤除 2.0.0.29 在 `lockOnto` / `steerLockedTarget` 的无敌帧提前 return；新增 `shouldEnterOrbitAfterHit`、`shouldIgnoreOrbitCenterCollision`、`computeOrbitAxis`、`computeOrbitNextPos`、`enterOrbit`、`tickOrbit`、`clearOrbit`；环绕半径 2 格、保留弹开速度且无重力，2 格内近距转火（排除中心/主人/载具/无敌帧/冷却并检查遮挡），无敌帧结束退出环绕并清防粘连冷却后以不低于原速再次锁定攻击（免费再攻分支不额外扣次数）；`stillTracking` 纳入环绕目标。
- **测试与配置**：`BallWisdomIFrameHoverTest` 更新为 2.0.0.30（纯函数分支、球壳半径与步进、源码契约）；全量 261 例通过。测试客户端 TOML 本版无新增配置项需同步。

## 2.0.0.29 —— 优化【智慧】：锁定目标处于无敌帧时保持无重力惯性漂浮、免碰撞伤害（2026-12-24）

- `BallWisdomHelper` 新增纯函数 `isInInvulnerableFrame(int)`（`invulnerableTime > 10`）与 `shouldBlockHitOnLockedIFrame(hasWisdom, isLockedTarget, targetInIFrame, isPhantomReplay)`，以及实体判定 `shouldIgnoreLockedIFrameCollision(ball, target)`（仅带【智慧】、锁定同一目标、目标处于无敌帧且非虚影回放时生效）。
- `BallPhysicsCore` 在 `canHitEntity`、`onHit`（实体碰撞）、`onHitEntity` 三处碰撞入口接入该护栏：无敌帧期间碰撞零伤害、不反弹、不扣耐久、不消耗发光倍率、不解除锁定。
- `lockOnto`：完成锁定记录与成就后，若目标处于无敌帧且非虚影回放，仅开启并保持 `setNoGravity(true)` 后直接 return，不清零/不改速度；`steerLockedTarget`：通过全部存活/加载/视线/超时校验后、转向计算前插入同样的无敌帧分支，仅 `setNoGravity(true)`、`wisdomNoTargetTicks=0`、`wisdomHitGrace=max(...,2)` 后 return，保持无重力惯性漂浮；无敌帧结束后恢复原有制导。转向时若球心与目标胸口 `aim` 几乎重合（`direction.lengthSqr() <= 1e-6`），用兜底单位方向 `(0,-1,0) * speed` 并 `needsSync=true` 确保立刻恢复命中。
- 新建 `BallWisdomIFrameHoverTest`：覆盖无敌帧阈值 11..20/0..10、`shouldBlockHitOnLockedIFrame` 全分支，以及三处碰撞入口、`lockOnto`/`steerLockedTarget` 无敌帧分支无 `Vec3.ZERO` 的源码契约；全量 258 例通过。

## 2.0.0.28 —— 修复联装/空爆球筒发射回响球丢失本体 + 空爆与尖啸协同 + 退墙 bug 修复（2026-12-24）

- **强加载票据与配额**：`BallPhysicsCore` 强加载票据申请改为 `this.returnToOwner && !this.multishotSide`，禁止多重射击/空爆的侧翼分身抢占玩家配额；`Config` 默认 `maxForcedChunksPerPlayer=12`、`maxForcedChunksPerLevel=64`。
- **尖啸射线模拟距离护栏**：`BallExtraTraits.clipToLoadedOnly` 沿途优先要求 `level.isPositionEntityTicking(p)`，起始 16 格内退回 `level.isLoaded(p)` 防误截，避免回响球尖啸把本体送入边缘休眠区块导致丢失。
- **空爆与【尖啸】/【忠诚】协同**：常规空气爆检测增加 `!homingBack && !shriekDone` 防回归途中误爆；`ballTickPre` 尖啸门禁增加 `!airburstSilenced`；尖啸算完 `shriekDone=true` 后若仍处于 `airburstArmed` 且未沉默/未移除/未粘附则立即在落点调用 `triggerAirburst`；`triggerAirburst` 非销毁分支清理 `homingBack=false`、`noPhysics=false`、`setNoGravity(false)`，保留扣除 20 耐久后的剩余耐久供【忠诚】/【空气动力球】沉默本体正常回收。
- **分身回响球粒子降载**：`shriekSegment` 对 `isMultishotSide` 球将 SONIC_BOOM 粒子间隔放宽为每约 2.5 格一颗；`shriekBurst` 新增 `lightweight` 重载，分身球 `points=8`、普通球保持 24；伤害/击飞/效果逻辑不变。
- **退墙修复**：`resolveSafeContactPos` 去掉 `noCollision` 的错误取反，改为返回第一个真正无碰撞的安全候选点。
- **测试与配置**：`BallTubeTest` 新增 2.0.0.28 源码防线断言；全量 255 例通过；同步更新测试客户端 `rotation_craft-startup.toml` 的 `maxForcedChunksPerPlayer=12`、`maxForcedChunksPerLevel=64`。

## 2.0.0.27 —— 空爆延时改为 1 秒 + 同步测试客户端旧配置（2026-12-24）

- `Config.ball_tube.airburstFuseTicks` 默认值由 `80`（4 秒）改为 `20`（1 秒）；`BallTubeTest` 增加默认值 20 的源码断言，并确认 `spreadDegrees` 默认 `10.0D`。
- 同步测试客户端旧配置 `D:\Minecraft\.minecraft\versions\26.3-NeoForge测试\config\rotation_craft-startup.toml`：`spreadDegrees = 15.0 → 10.0`、`airburstFuseTicks = 80 → 20`，防止 NeoForge 保留旧值覆盖新默认值。
- 全量 254 例测试通过。

## 2.0.0.26 —— 空爆子球初速调整为 1 倍基础初速（2026-12-24）

- `Config.ball_tube` 新增 `airburstChildVelocityMultiplier`（double，默认 `1.0`，范围 `0.1..20.0`，注释「空爆子球相对球基础物理初速的倍率」）及 getter `airburstChildVelocityMultiplier()`。
- `BallTubeItem`：母球出膛速度保持 `物理初速 × ballTubeVelocityMultiplier(3.0) × 极速倍率`；空爆子球 `armAirburst` 的重发射初速改为独立按 `profile.physicalVelocity() × airburstChildVelocityMultiplier(1.0) × swiftnessMul` 计算，不再沿用母球的 3 倍初速。
- `BallTubeTest` 补充断言：Config 存在该配置项且默认 `1.0D`；`BallTubeItem` 使用 `Config.airburstChildVelocityMultiplier()` 传入 `armAirburst(ball.getToughness(), airburstChildSpeed)` 且母球仍用 `Config.ballTubeVelocityMultiplier()`；全量 254 例通过。

## 2.0.0.25 —— 移除十一联装、偏转角改回 10°、修复联装配方拴绳漏判 + 新增「空爆球筒」系列（1/3/5/7/9 联装）（2026-12-24）

- **部分 A**：移除 `ball_tube_11` 的物品注册、物品/模型/配方 JSON、附魔标签、创造页与中英文本地化（对应 png 已由美术侧删除）；`Config.ball_tube.spreadDegrees` 默认改回 `10.0`；`BallTubeUpgradeRecipe` 修复 3×2 中 5 号拴绳格 `ry==0&&rx==1` 被误判为空导致联装无法匹配的 bug，并新增 `side` 字段（Codec/StreamCodec）复用同一序列化器支持普通/空爆两套联装配方；现有 4 份普通联装 JSON 补 `"side":"rotation_craft:ball_tube"`；JEI 扩展改为按 `side()/center()/result()` 动态渲染。
- **空爆球筒**：新增 5 件物品 `airburst_ball_tube / _3 / _5 / _7 / _9`（`new BallTubeItem(props..., barrels, true)`，不可堆叠、800 耐久、铁锭修复、UseEffects 免减速），`BATTLE` 创造页按 1/3/5/7/9 展示；`Config.ball_tube` 新增 `airburstChargeCapMultiplier=4`、`airburstChargeCostMultiplier=20`、`airburstFuseTicks=80`、`airburstProximityRadius=3.0`、`airburstToughnessCost=20`。
- **空爆逻辑**：`BallTubeItem` 扩展 `airburst` 字段/三参构造/isAirburst；装药上限 `base*4`（1/3/5/7/9 默认 4096/12288/20480/28672/36864）、单球消耗 `×20` 且仍吃【轻盈】；Tooltip 保持单行装药；空爆球筒生成 `BallPhysicsCore`（含多重射击侧翼球）时调用 `armAirburst(ball.getToughness(), baseSpeed)`（baseSpeed = 物理初速×3×极速），普通球筒不调用。`BallTubeLogic` 新增正二十面体 20 面心单位方向（8 立方顶点 + 12 矩形方向、中心对称）、`AirburstPlan`、`computeAirburstPlan`、`pickAirburstDirections`、`maxCharge`/4 参 `ballWeightCost`。
- **母球空爆机制（BallPhysicsCore）**：持久化字段 `rc_airburst_{armed,silenced,ticks,init_tough,speed}`；`armAirburst`；服务端 tick 引信计数（80 刻）与 3 格近炸扫描（排除主人/旁观/死亡）触发 `triggerAirburst`：按计划生成 1~20 颗 `BallProjectile` 分身子球（`setMultishotSide(true)`、不二次空爆、耐久≤初始、继承伤害/重量/弹性/强弩倍率/穿透/弩源、沿 20 面心方向以 3 倍初速 `shoot` 并加入世界），播放 `BALL_AIRBURST` 音效；永久坚固母球不扣耐久，普通母球扣 20 点（余 0 则 `discard()` 静默销毁，否则清速准备下落进入静止）；`airburstSilenced` 母球在 `canHitEntity`/`onHitEntity`/`onHit`/`consumeDurability`/`burst` 全线拦截（方块碰撞归零速度、不结算伤害/词条/掉落）。
- **资源**：`ModSounds.BALL_AIRBURST` + sounds.json `ball_airburst`（4 条 explode 音量 0.2）；空爆单管 shaped 配方（`I I / ICI / IDI`，C=iron_chain、D=dispenser）与 4 份 airburst 联装升级配方（side=airburst_ball_tube）；3 份附魔标签覆盖普通5件+空爆5件并清除 11 联装；20 份物品/模型 JSON；zh_cn/en_us 增加 5 个空爆名称与 `ball_airburst` 字幕；未改动任何 PNG。
- **测试**：`BallTubeTest` 更新为 10° 角度期望、断言 `ball_tube_11` 彻底清除、验证 `side/center/result` 配方与 5 号拴绳槽修复、空爆 4× 上限/20× 消耗（含轻盈）、正二十面体 20 方向、`computeAirburstPlan` 全分支、`pickAirburstDirections` 无放回，以及 10 贴图/20 模型/10 配方/音效/标签/本地化资源完整性；全量 254 例通过。

## 2.0.0.24 —— 头皮屑收尾清理 + 新武器系列「球筒」与「x 联装球筒（3/5/7/9/11）」（2026-12-24）

- **部分 A 头皮屑收尾**：`BallPhysicsCore.canHitEntity` 对球目标同时跳过 `isDandruffSpraying() || isStickActive()`；彻底移除死字段 `dandruffStickEndTick` 与全部引用，`tryAnchorStickSmoke` 仅保留 `shouldLaunchStickSmoke(dandruffStickStacks, isDandruffSpraying, isPhantomReplay)` 主路径（不满足直接 false）；`BallExtraTraits.shriek` 路径扫描同时过滤正在喷烟/正在粘附的球；`BallStickHelper.stickStrikeInner` 唤魔窃取成功时按 `FLAG_DANDRUFF` 释放攒层并 `startStickSpray` 一次性喷烟；`BasaltSmokeManager` 删除已无调用的 `onStick`、`shouldAnchorStickSmoke`、`syncEmitterPos`，`sprayCountForBurst` 注释修正为最多 120；基础烟幕半径 7~11 保持正常随机。
- **部分 B 球筒系列**：`ModComponents` 新增 `ball_tube_charge`（Codec.INT + VAR_INT）；`ModItems` 注册 `ball_tube / _3 / _5 / _7 / _9 / _11`（均 `stacksTo(1).durability(800).enchantable(1).repairable(IRON_INGOT)`，显式 `UseEffects(true,true,1.0)` 免拉弓减速）；`ModCreativeTabs.BATTLE` 按 1/3/5/7/9/11 展示；`Config` 新增 `ball_tube` 节（chargePerGunpowder=64、maxChargePerBarrel=1024、velocityMultiplier=3.0、cooldownTicks=10、spreadDegrees=15）。
- **BallTubeLogic**（纯逻辑）：火药一次灌满（缺口向上取整）、轻盈重量消耗、15° 中心优先/偶数右偏/多重射击最外侧±不重叠角度表、绕 up 右手旋转 3D 方向（正交化保证任意俯仰精确夹角）、CD 乘算下限 1、联装加权平均耐久。
- **BallTubeItem**：背包火药右键一次灌满 + `BUNDLE_INSERT` 音效（满药拦截）；单行装药 tooltip；右键即射（无上膛）：生存逐颗按重量校验装药，从副手球/球堆与收纳袋选中弹药补齐（不足即停、不白扣弹），写回装药、扣 1 耐久（走 `hurtAndBreak` 吃耐久附魔）、播放 `ModSounds.BALL_TUBE_FIRE`、施加乘算冷却与统计；创造不耗球/药/耐久齐射 `barrels` 颗；出膛位置前推 0.15，多重射击追加最外侧 2 颗 `isMultishotSide=true` 分身球（以第 1 颗真球副本为模板，发成就/不回收/落定碎/正常词条）；初速 = 球物理初速 × 3 × 极速，多发射击分身正确的强弩倍率不重复乘；【诸葛连弩】时 `startUsingItem` + `onUseTick` 冷却结束自动连发，弹药/火药耗尽 stopUsingItem。
- **联动**：`BallAmmo` 新增 5 参 `createProjectile(..., forceMultishotSide)`（4 参委托 `claimSideProjectile()` 零破坏）；`BallAmmoAutoLoader` 新增 `isBallLauncher` 放行球筒自动供弹与切走回收（`CrossbowItem.isCharged` 仅弩判定，LivingGetProjectileEvent 仅弩）；`BallPouchHud` 识别球筒显示弹药 HUD。
- **资源**：`ModSounds.BALL_TUBE_FIRE` + sounds.json 4 条 explode 音量 0.2；单管 shaped 配方 + 5 份 `BallTubeUpgradeRecipe` 自定义升级配方（3×2 摆法、耐久加权均值、装药求和封顶、复制中心附魔/修理成本）+ JEI `ICraftingCategoryExtension` 展示；`enchantable/crossbow`（新建）、`durability`、`vanishing` 全 6 件；12 份物品/模型 JSON；zh_cn/en_us 全部名称、tooltip、字幕；未改动任何 PNG。
- **测试**：新建 `BallTubeTest` 覆盖灌装/重量/角度/3D旋转/CD/耐久/资源标签完整性；`NetherSmokeAndGlowTest` 清理旧断言并加 2.0.0.24 部分 A 防线校验；全量 251 例通过。

## 2.0.0.23 —— 根治 super.tick() 触发 beginStick 后同刻掉进 ballTickPost() 误判落定截胡【粘附】（2026-12-24）

- **P0 根因修复**：`BallPhysicsCore.tick()` 在 `super.tick()` 后立即检查 `BasaltSmokeManager.shouldSkipPostTick(stickActive, isDandruffSpraying, isRemoved)`，任一为真即 return，不再让同刻刚 `beginStick()` 清零速度的球被 `ballTickPost()` 误判落定截胡；尖啸 `shriekExtraSteps` 多步循环同样在循环头与每次 `super.tick()` 后加拦截；`ballTickPost()` 入口再双保险拦截。
- **同类防线补齐**：`enterSettledState` 顶部 `if (this.stickActive) return;`；`tickNoGravityStall` 的 `hovering` 补 `&& !this.stickActive && !this.isDandruffSpraying()`；`collideWithNearbyBalls` 入口跳过 `stickActive`、遍历跳过 `other.isStickActive()`（与既有喷烟保护并列）；`BallExtraTraits.shriek` 路径实体扫描过滤正在喷烟球与同射手 5 刻内齐射球（`sameVolleyGraceBlocksHit`），防尖啸+粘附多重射击出膛即粘兄弟球。
- **BasaltSmokeManager**：新增纯函数 `shouldSkipPostTick`；`startStickSpray` 重排为先用 `SmokeCloud` + 循环 `applyStickBoost` 算出最终增强半径/强度，再播音效、执行云团上限淘汰、以最终大半径 `deflectCloud` 推旧云并发 `BasaltSmokePushPayload`，最后加入列表。
- **测试**：`NetherSmokeAndGlowTest` 新增 `skipPostTickAndP0Defenses`（8 种组合真值表、三处 shouldSkipPostTick 防线、enterSettled/悬空/碰撞/尖啸扫描源码校验、startStickSpray 顺序校验）；全量 243 例通过。

## 2.0.0.22 —— 修复多重射击齐射内讧导致烟幕大小不一 + 彻底拆清【粘附】→【头皮屑】两段式（2026-12-24）

- **齐射保护**：`ProjectileDamageLogic` 新增 `SAME_VOLLEY_GRACE_TICKS=5` 与 `sameVolleyGraceBlocksHit(selfTickCount, otherTickCount, sameOwner)`；同射手刚出膛齐射球前 5 刻互免碰撞/粘附，异射手/超时正常运行；`BallPhysicsCore.canHitEntity` 与 `collideWithNearbyBalls` 均接入该保护，并禁止命中/碰撞正在 `isDandruffSpraying()` 的球（自身喷射时 `collideWithNearbyBalls` 直接返回）。
- **两段式拆分**：`BallStickHelper.stickStrikeInner` 的【头皮屑】分支改为纯攒层 `ball.dandruffTriggered=true; ball.dandruffStickStacks++;`（不再提前 `onStick` 开喷）；`BallPhysicsCore` 新增 `dandruffStickStacks` 字段并在重置/喷射结束清零；`tryAnchorStickSmoke` 优先检查 `BasaltSmokeManager.shouldLaunchStickSmoke`，粘附彻底结束后以攒层数调用 `startStickSpray` 一次性从锚点喷满 5 秒，再置喷射态/锚点/结束刻并按需 pendingBurst；保留外部 `dandruffStickEndTick` 兜底兼容。
- **BasaltSmokeManager**：新增 `shouldLaunchStickSmoke(stickStacks, alreadySpraying, phantomReplay)` 与 `startStickSpray(level, anchorPos, owner, sourceBallId, stacks)`（按 stacks 循环 `applyStickBoost`）；`onStick` 等既有签名保留。
- **onHit 兜底**：`onHit` 顶部喷射早退后立即 `rollTraitsOnce()`（服务端），确保贴脸或第 0 刻碰撞时 `stickTriggered`/`FIRED_TRAITS` 已就绪。
- **测试**：`NetherSmokeAndGlowTest` 新增 `sameVolleyGraceAndStickStacks`（齐射 5 刻边界、异射手、shouldLaunchStickSmoke 各分支、源码接线）并更新旧 onStick 断言；全量 242 例通过。

## 2.0.0.21 —— 统一【粘附】+【头皮屑】触发顺序（方案 A）（2026-12-23）

- **方案 A 顺序**：首次碰撞先进入【粘附】（0.5 秒等待 → 逐刻判定并叠加烟幕），记录云团权威 `sprayEndTick` 到 `dandruffStickEndTick`；粘附结束（次数用完/目标消失/耐久耗尽）时若本趟叠过烟且未到期，球就地锚定（零速度、无重力、不可拾取、同步云团原点）把剩余烟幕喷完；喷完若需破碎（耐久耗尽/多重射击子球/`shatterOnSettle`）再真正 `burst()`，否则粘附沉默球轻弹恢复重力落地；0.5 秒等待内目标消失则 `stickSilenced=true`，此后 `enterSettledState`/`burst` 的普通【头皮屑】4 参判定恒 false 不再复活触发。
- **BasaltSmokeManager**：`shouldStartDandruffSpray` 保留 3 参并委托新增 4 参（含 `stickSilenced`）；新增 `shouldAnchorStickSmoke`、`shouldDetachAfterSpray`、`syncEmitterPos`；`onStick` 改为返回 `SmokeCloud`。
- **BallStickHelper**：从 `detachFromStick` 抽出 `finishStickForSmokeAnchor` 与 `applyStickDetachImpulse`；`detachFromStick` 顶部优先 `tryAnchorStickSmoke`；`stickTick` 扣耐久后增加 `ball.isDandruffSpraying()` 早退；`stickStrikeInner` 头皮屑分支记录 `max(dandruffStickEndTick, cloud.sprayEndTick)`；保留荧光/透镜/养育/尖啸/熔融等其余粘附词条。
- **BallPhysicsCore**：新增 `dandruffStickEndTick` 字段与复位；新增 `tryAnchorStickSmoke(level, forceBurst)`（含 `pendingBurst = forceBurst || multishotSide || shatterOnSettle`、同步发射原点）；喷射到期分支按 `shouldDetachAfterSpray` 轻弹或进入静止；`enterSettledState` 与 `burst` 改用 4 参并加粘附锚定拦截。
- **测试**：`NetherSmokeAndGlowTest` 新增 `stickSmokeOrderingAndSilenceGate`（4 参沉默拦截、3 参委托、锚定/脱离纯逻辑、源码接线校验）；全量 241 例通过。

## 2.0.0.20 —— 根治【头皮屑】粒子上限失效、原版 12288 拒收幽灵泄漏与多球并发哑火（2026-12-23）

- **三层根因**：MC 26.3 `ParticleGroup` 在 SINGLE_QUADS 队列 12288 起按平方概率静默拒收新粒子且不调用 `remove()`；被拒收/被 `clearParticles()` 清掉的粒子永久滞留 `ACTIVE_PARTICLES` 形成幽灵泄漏并反顶活粒子；2.0.0.19 放行多重射击后 3~9 球并发叠加原版粒子更易冲破 12288。
- **服务端层（BasaltSmokeManager）**：新增 `MAX_BURST_PARTICLES_PER_TICK=240`、`MIN_BURST_PARTICLES_PER_CLOUD=12`；`sprayCountForBurst` 精简为 `clamp(round(radius*5.0*intensityScale),32,120)`（半径 9/强度 1 每 2 刻 45 颗，50 波 2250 颗）；新增纯函数 `scaleBurstCounts(demands,tickBudget,minPerCloud)`；`onServerTick` 先收集本刻满足 `now <= sprayEndTick && (now-sprayStartTick)%2==0` 的云团与需求，统一预算公平分配后发送 S2C 包，保证多球并发每团有烟且单刻总量受控；新增 `isStaleClientParticle` 心跳判定。
- **客户端层（BasaltAshParticle）**：`MAX_ACTIVE_PARTICLES=6000`（距原版 12288 保留 6288+ 余量）、`MAX_SPAWN_PER_CLIENT_TICK=360`；新增 `spawnClientTick/lastTickClientTick/tickedOnce` 心跳字段与 `pruneStaleParticles`（2 刻未 tick 判拒收幽灵、3 刻停滞判残留，暂停 nowTick 不增不误杀，回收时置 `removed=true` 并移出集合）；`spawnBurst` 先清理幽灵、按客户端刻限流 360，逐粒子 FIFO 淘汰最老粒子；保持 0.28~0.44 尺寸、4 帧贴图、随机旋转、lifetime 2400、虚空清理、末 20 刻淡出与推开逻辑不变。
- **测试**：`NetherSmokeAndGlowTest` 新增 `burstBudgetScaleAndStaleHeartbeat`（scaleBurstCounts 空/负/单球/3球零削减/9球比例/32球保底与总量、isStaleClientParticle 各分支含暂停、常量源码校验）并同步旧数值断言；全量 240 例通过。

## 2.0.0.19 —— 修复多重射击子球无法触发【头皮屑】与【唤魔】（2026-12-23）

- **【头皮屑】放行多重射击子球**：`BallPhysicsCore.burst()` 破碎前拦截条件移除 `&& !this.multishotSide`（保留 `&& !this.isPhantomReplay()`），多重射击射出的玄武岩/含头皮屑组合子球同样先锚定原地喷满 5 秒烟幕再碎裂；喷射期不可拾取、破碎时 `!this.multishotSide` 仍阻止掉材料与变形，零刷球漏洞。
- **【唤魔】放行多重射击子球**：`BallPhysicsCore` 命中窃取附魔条件与 `BallStickHelper` 粘附判定均移除 `multishotSide` 限制（保留 phantom 拦截）；新增纯逻辑 `BallEvocation.canAttemptEvocation(hasEvocation, multishotSide, phantomReplay)` 并接入两处调用，多项测试可验证。
- **其余下界新球**：狱火、下界合金【远古】、荧石【照明】+【荧光】本就不拦截 multishotSide，核查确认保持现状。
- **测试**：`NetherSmokeAndGlowTest` 新增 `multishotAllowsDandruffAndEvocation`（多发射击放行/虚影回放拦截的纯逻辑与源码条件校验）；全量 239 例通过。

## 2.0.0.18 —— 【头皮屑】精简单球喷烟量 + FIFO 淘汰防新球哑火（2026-12-23）

- **精简单波喷射量**：`BasaltSmokeManager` 新增纯函数 `sprayCountForBurst(radius, intensityScale) = clamp(round(max(0,radius)*7.5*max(0,intensityScale)), 48, 180)`；`onServerTick` 改为每 2 刻发 1 波（`(now - cloud.sprayStartTick) % 2 == 0`），普通半径 7~11 每波 52~82 颗，粘附增幅后视觉更猛且单波封顶 180，避免单球瞬间占满粒子池导致新球哑火。
- **FIFO 淘汰**：`BasaltAshParticle.ACTIVE_PARTICLES` 由 IdentityHashMap 集合改为 `LinkedHashSet`（严格插入顺序、add/remove/队头淘汰 O(1)）；`MAX_ACTIVE_PARTICLES` 设为 10000；`spawnBurst` 达上限时 `while (size >= MAX) ACTIVE_PARTICLES.iterator().next().remove()` 淘汰最老粒子，保证新球 100% 流畅喷烟；尺寸微调为 `0.28F + random*0.16F`（0.28~0.44 格）。
- **测试**：`NetherSmokeAndGlowTest` 新增 `sprayCountPerWaveSimplifiedAndFifo`（半径9/强度1→68 在 60~75 且 50 波远低于 10000、增幅更高且封顶 180、下限 48、LinkedHashSet/FIFO/0.28 尺寸/每 2 刻发包源码校验）并更新旧断言；全量 238 例通过。

## 2.0.0.17 —— 【头皮屑】修复粒子半空消失（落地再消 + 防原版队列驱逐）（2026-12-23）

- **粒子寿命与淡出**：`BasaltAshParticle` 寿命由 300 刻提升至 2400 刻（2 分钟安全兜底），任何高度（含粘附 32 格大烟幕）都能完整落到地面；阶段二增加虚空防泄漏 `if (y < level.getMinY() - 8) remove()`；移除半空 `progress > 0.85F` 淡出，改为仅寿命最后 20 刻（`age > lifetime - 20`）线性淡出。
- **防粒子池驱逐**：`MAX_ACTIVE_PARTICLES` 提升为 12000；`spawnBurst` 达上限改为硬拦截 `break`，不再概率降采样，避免冲破 MC 原版 16384 粒子池把半空老粒子挤掉。
- **服务端烟幕尾时长**：`BasaltSmokeManager` 新增纯函数 `tailTicksForRadius(radius) = min(2400, max(400, ceil(radius*2/FALL_PER_TICK)+60))`；`SmokeCloud` 构造、`applyStickBoost`、`deflectCloud`（半径增大时）统一使用 `sprayEndTick + tailTicksForRadius(radius)` 更新 `expireTick`，遮挡轮廓陪伴最上方粒子降落到底。
- **测试**：`NetherSmokeAndGlowTest` 新增 `tailTicksForRadiusMatchesRadius`（11 半径≥660、32 半径在 1920~2400、0/-5→400、超大→2400，粒子寿命/上限/虚空/末 20 刻淡出/硬拦截源码校验）并更新旧断言；全量 237 例通过。

## 2.0.0.16 —— 修复【粘附】对【头皮屑】增幅未生效 + 粒子尺寸回调（2026-12-23）

- **粘附增幅修复**：`BasaltSmokeManager.MAX_CLOUD_RADIUS` 放宽至 `32.0D`，新增 `STICK_RADIUS_STEP=2.5D`、`STICK_INTENSITY_STEP=0.30D`、`MAX_INTENSITY_SCALE=2.5D`；`SmokeCloud` 新增 `intensityScale=1.0D`，`emitterPos` 去掉 final（仅 `onStick` 跟随粘附球位置更新，`deflectCloud` 新烟推旧烟仍严禁修改）；新增 `applyStickBoost(cloud, ballPos, now, sprayTicks)`，同步扩半径/强度并更新 emitterPos/cloudCenter/sprayEndTick/topY/expireTick/lastTick；`onStick` 已有同源活跃云团直接增幅，首次粘附 `startSpray` 后紧接再 `applyStickBoost` 一次；喷射计数改为 `clamp(round(radius*26*intensityScale), 180, 520)`，使增幅可见。
- **粒子尺寸回调**：`BasaltAshParticle` 尺寸从 `0.48~0.84` 回调为 `0.26F + random*0.16F`（0.26~0.42 格），保留 4 帧不规则贴图、随机初始旋转、Y 极轴等面积均匀采样与 1.5 秒/格缓降。
- **测试**：`NetherSmokeAndGlowTest` 新增 `stickBoostAccumulatesToCap`（首次粘附 +2.5 半径/+0.30 强度并同步发射原点、连续 50 次累加至 32/2.5 封顶、`deflectCloud` 不改 emitterPos/sprayEndTick/topY）；全量 236 例通过。

## 2.0.0.15 —— 【头皮屑】4 帧不规则火山灰烟雾贴图 + 消除水平过密带（2026-12-23）

- **4 帧贴图切换**：`particles/basalt_ash.json` 改为 `rotation_craft:basalt_ash_0..3`（设计侧新绘 4 张 16×16 不规则烟絮，旧 basalt_ash.png 已删）；生成粒子随机 `sprites.get(random.nextInt(4), 3)`；构造时赋予随机初始旋转 `roll = oRoll = random*2π`，消除视觉重复规律。
- **消除水平过密带**：阶段一撞到地面或实心方块立即终止喷射（`spraying=false` 且速度全部归零），随后进入阶段二缓降/落地消失，不再贴地水平滑行堆积；`spawnBurst` 改以 Y 为极轴的标准等面积三维球面采样（`dy ∈ [-1,1]`、`horiz=sqrt(1-dy²)`、`dx=horiz cosθ`、`dz=horiz sinθ`），`targetDist=radius*random^0.42`，上/下/侧面/内部均匀饱满。
- **密度微调**：`BasaltSmokeManager` 每刻计数改为 `Mth.clamp(round(radius*26), 180, 300)`。
- **测试**：`NetherSmokeAndGlowTest` 新增 `fourFrameTextureAndUniformSphere`（4 帧全部存在且无 generic_0/big_smoke、Y 极轴采样 20 万样本上下半球/赤道带/高纬带比例均衡、源码旋转/采样/撞地终止/密度断言）并更新旧断言；全量 235 例通过。

## 2.0.0.14 —— 【头皮屑】粒子边长×3 + 恢复完整球体喷射 + 消除推开球壳感（2026-12-23）

- **粒子边长×3**：`BasaltAshParticle` 尺寸改为 `0.48F + random*0.36F`（0.48~0.84 格），仍用纯 `minecraft:generic_0` 与原版银灰白雪配色。
- **恢复完整 3D 球体喷射**：`spawnBurst` 移除贴地 `dy<0` 折返逻辑/`nearGround` 检测；阶段一向下粒子碰到地面或竖直受阻时仅 `yd=0` 保留水平速度贴地扩散（水平受阻分量归零），不再提前切阶段二，直至速度衰减完毕或喷满 18 刻后转入 1.5 秒/格缓降。
- **消除推开球壳感**：`BasaltSmokeManager.onServerTick` 删除前 20 刻每 5 刻重复发送 `BasaltSmokePushPayload`，仅保留 `startSpray` 新建烟幕时 1 次推开包；新增纯函数 `softPushShift(dist, affectRadius, baseRand01)`（近处 1.5~3.7 格、远处 0.3~1.0 格、半径外 0，falloff 下限 0.15）；`BasaltAshParticle.pushParticles` 对 `age>=6` 旧粒子按 `shift` 用 `sprayInitialSpeed(shift, DRAG)` 赋初速并切入阶段一，方向在径向归一化基础上叠加 3D ±0.28 随机湍流后重新归一化，不瞬移/不重置寿命。
- **测试**：`NetherSmokeAndGlowTest` 新增 `softPushShiftNoShell`（近多远少、半径外 0、随机钳制、非递增、内圈最小推力>外圈最大推力、源码无 nearGround/sinceStart 校验）并更新旧断言；全量 234 例通过。

## 2.0.0.13 —— 【头皮屑】纯放大火山灰粒子填满区域 + 下降速度改 1.5 秒/格（2026-12-23）

- **粒子贴图回归纯单帧**：`particles/basalt_ash.json` 仅保留 `"minecraft:generic_0"`（移除 big_smoke_0/3/6/9）。
- **纯放大火山灰粒子**：`BasaltAshParticle` 100% 使用 `sprites.first()`；尺寸 `0.16F + random*0.12F`（0.16~0.28 格）；颜色恢复原版玄武岩三角洲银灰雪系（80% `0xB8B0C0~0xDCD7E2`、20% `0x8A8490~0xA29BA8`）；`baseAlpha=0.88~1.0`；保留贴地折返、球心高速喷射、O(1) 活粒子集合、9500 软上限与新球风源放射推开旧粒子逻辑。
- **下降速度双端 1.5 秒/格**：`BasaltSmokeManager.FALL_PER_TICK` 改为 `public static final double = 1.0D / 30.0D`；`BasaltAshParticle` 阶段二 `yd = -1.0D/30.0D`，撞地检测阈值改为 `Math.abs(y-y0) < 1.0D/60.0D`。
- **喷射量**：`BasaltSmokeManager` 每刻喷射计数改为 `Mth.clamp(round(radius*22), 160, 260)`。
- **测试**：`NetherSmokeAndGlowTest` 新增 `smokePureAshAndFallSpeed`（json 仅 generic_0 且不含 big_smoke、FALL_PER_TICK 精确 1/30、粒子源码尺寸/颜色/速度校验）并更新旧 big_smoke 断言；全量 233 例通过。

## 2.0.0.12 —— 【头皮屑】浓烟幕视觉升级 + 彻底解耦喷射原点与空气粒子推开（2026-12-23）

- **烟幕状态解耦**：`SmokeCloud` 拆分固定 `emitterPos`（喷射原点，绝不被新球移动/重置/打断）、`cloudCenter`（遮挡判定中心）、`sprayStartTick`；`startSpray` 对新旧重叠旧烟仅调用 `deflectCloud` 轻推 `cloudCenter` 并小幅扩大 `radius`（上限 24），绝不改 `emitterPos`/`sprayEndTick`/`topY`；`DeflectCloud` 为纯逻辑供单测。
- **风源与脉冲**：推开包改为 `BasaltSmokePushPayload(freshPos, 0,0,0, fresh.radius+4)` 以新球喷射点为风源；新球喷射前 20 刻内每 5 刻额外发轻推脉冲；喷射包一律从 `emitterPos` 发射，密度提升为 `clamp(round(radius*18),130,220)`。
- **浓烟幕双层粒子**：`basalt_ash.json` 改为 5 帧组合（`generic_0` + `big_smoke_0/3/6/9`）；`BasaltAshParticle` 65% 浓密柔雾团（`big_smoke_*`，0.48~0.82 格，`0x9C95A6~0xC6BECF`，baseAlpha 0.56~0.78）、35% 细腻火山灰雪花（`generic_0`，0.08~0.14 格，`0xD0C8D8~0xECE6F2`，baseAlpha 0.90~1.0）；阶段二严格 `yd=-1/60` 摇曳缓降、落地即消、寿命 300、末 15% 基于 baseAlpha 淡出；`spawnBurst` 贴地检测（下方 0.6 格非空气时把向下 dy 折返压平重归一化）。
- **性能与推开**：`ACTIVE_PARTICLES` 改 `Collections.newSetFromMap(new IdentityHashMap<>())`；活粒子软上限 `9500`（超限按比例跳过）；`pushParticles` 以新球风源为原点、跳过 `age<6` 粒子、对半径内旧粒子沿径向施加约 3~5.5 格漂移的脉冲并短暂回阶段一（不瞬移/不重置寿命）。
- **测试**：`NetherSmokeAndGlowTest` 新增 `smokeDeflectPreservesEmitter`（emitterPos/sprayEndTick/topY 不变、仅 cloudCenter/radius 变化、贴图 generic_0+big_smoke、粒子性能护栏源码校验）；全量 232 例通过。

## 2.0.0.11 —— 【头皮屑】火山灰烟幕粒子与喷射动力学全面重做（2026-12-23）

- **贴图改原版火山灰**：`particles/basalt_ash.json` 改为 `"minecraft:generic_0"`（与原版 white_ash/ash 一致），不再使用旧 mod 贴图（本次未改任何 png）。
- **轻量 S2C 网络包**：新增 `network/BasaltSmokeSprayPayload`（x,y,z,radius,count）与 `network/BasaltSmokePushPayload`（旧中心→推动向量+affectRadius），在 `ModNetwork` 注册 `playToClient`；客户端处理经 `client/BasaltSmokeClientBridge`（`@OnlyIn(Dist.CLIENT)`）隔离，专用服务端零客户端类加载。
- **粒子外观与动力学重做**：`BasaltAshParticle` 尺寸 `0.055~0.10`；颜色 80% 柔和银灰白雪 `0xB8B0C0~0xDCD7E2`、20% 柔和浅灰 `0x8A8490~0xA29BA8`；生成于球心 0.2 格微球内、等面积球面方向、`targetDist=radius*cbrt(rand)`；阶段一初速 `sprayInitialSpeed(targetDist,0.84)`、每刻阻尼 0.84、`hasPhysics=true`、速度²<0.015² 或满 18 刻或碰撞切阶段二；阶段二严格 `yd=-1/60`（3 秒/格）+ `xd/zd` 摇曳 0.008、落地/受阻移除、寿命 300 刻末 15% 淡出；维护 `ACTIVE_PARTICLES`，`remove()`/切换维度清理；`pushParticles` 对旧烟幕范围内活粒子施加向外脉冲并短暂切回喷射态；提供 `spawnBurst` 静态入口并缓存 SpriteSet。
- **服务端烟幕升级**：`BasaltSmokeManager.sprayInitialSpeed` 纯逻辑；喷射期间每刻用 `PacketDistributor.sendToPlayersNear(...,64,...)` 发送喷射包（`count=clamp(round(radius*8),50,110)`）替代旧 `sendParticles`；喷射开始及每 10 刻播放 `FIRE_EXTINGUISH`（音量 0.12F、音调 1.6F）；新烟推开旧烟时发送 `BasaltSmokePushPayload`。
- **测试**：`NetherSmokeAndGlowTest` 新增 `smokeSpraySpeedAndTexture`（drag=0.84 等比级数总行程=targetDist 误差<1e-4、`minecraft:generic_0`、payload 注册与客户端桥接校验）；全量 231 例通过。

## 2.0.0.10 —— 修复 hasTrait 漏映射【头皮屑】【荧光】+ 同步喷射状态 + 荧石球明黄色拖尾（2026-12-23）

- **根因修复**：`BallPhysicsCore.hasTrait(...)` 补全 `TRAIT_DANDRUFF → FLAG_DANDRUFF`、`TRAIT_FLUORESCENCE → FLAG_FLUORESCENCE`，并将映射逻辑抽到纯逻辑类 `BallTraitMapping`（`BallPhysicsCore.hasTrait` 改为 `public static` 委托），`ownedTraits()`/`traitFired` 不再永远扫不到这两条，【头皮屑】破碎/静止前拦截与【荧光】正常激活。
- **喷射状态同步**：`BallPhysicsCore` 新增同步数据 `DANDRUFF_SPRAYING`（`defineSynchedData` 默认 false），提供 `isDandruffSpraying()/setDandruffSpraying(boolean)`，所有启动/结束喷射处改为同步写入；客户端喷射期间使用同步状态冻结、不走客户端 `onHit`/拾取判断。
- **荧石球拖尾**：`redstoneTrailTick()` 增加静止即停发（`if (this.isSettled()) return;`）；新增 `illuminateTrailColor(boolean hasFluorescence, int tint)` 纯逻辑（Core 保留 public static 委托至 `BallIlluminate`）：带【荧光】的球/组合球为明黄色系 `0xFFEE22/0xFFF244/0xFFE010`，其余红石保持红色系 `0xFF2020/0xFF4020/0xE01010`。
- **防漏测试**：`NetherSmokeAndGlowTest` 新增 `hasTraitMapping`（【头皮屑】【荧光】与既有 LOOSE/EVOCATION/ILLUMINATE/MONEY 映射回归 + Core public static 委托校验）与 `illuminateTrailColors`（明黄/红两套颜色与越界 tint），并修正 2.0.0.9 状态机测试的同步字段名；全量 230 例通过。

## 2.0.0.9 —— 【头皮屑】喷射烟幕统一设在静止与破碎前（状态机改造）（2026-12-23）

- **状态字段**：`BallPhysicsCore` 新增 `dandruffPendingBurst`（false=喷完静止 / true=喷完真正破碎）与 `dandruffAnchorPos`（喷射锚定位置），`resetThrowTraitFlags` 同步重置。
- **破碎前拦截**：`burst()` 顶部（尖刺/音效/掉落/discard 之前）：喷射中且未到结束刻直接 return；首次触发 `FLAG_DANDRUFF && TRAIT_DANDRUFF && !isPhantomReplay && !multishotSide` 时置 `dandruffTriggered/dandruffSpraying/dandruffPendingBurst=true`、记录锚点与 `sprayEndTick`、清零速度/滚动、`setNoGravity(true)`、启动烟幕并 return 暂缓破碎。
- **静止前拦截**：`enterSettledState` 对称启动喷射（`dandruffPendingBurst=false`、记录锚点、`setNoGravity(true)`），暂缓 `setSettled(true)`。
- **喷射期间锚定物理**：`tick()` 顶部（`super.tick()` 前）以 `BasaltSmokeManager.sprayAction` 纯状态机驱动：喷射中持续 `setPos(anchor)`、速度归零、`tickCount++`、维持荧光光源并直接 return（不执行常规物理/碰撞）；到期后清空喷射/锚点、恢复重力，`pendingBurst` 为真则立即 `burst()`，否则 `enterSettledState(null)` 正式静止。
- **防重复碰撞与拾取**：`onHit` 顶部、`interact` 右键捡起与 `playerTouch` 在 `dandruffSpraying` 期间直接返回，喷射破碎前 5 秒无法被碰撞触发或白嫖拾取。
- **纯逻辑与测试**：`BasaltSmokeManager` 新增 `SprayAction`（NONE/HOLD/SETTLE/BURST）、`sprayAction(...)` 与 `shouldStartDandruffSpray(...)`；`NetherSmokeAndGlowTest` 新增 `dandruffStateMachine` 验证静止前/破碎前拦截、喷满 5 秒转移与单趟仅触发一次；全量 228 例通过。

## 2.0.0.8 —— 补齐玄武岩球与荧石球的球标签 + 防漏单测护栏（2026-12-23）

- **标签补齐**：`data/rotation_craft/tags/item/balls.json` 与 `balls/solid.json` 末尾追加 `rotation_craft:basalt_ball`、`rotation_craft:glowstone_ball`（2.0.0.7 实际漏写），被 `cuttable.json` 引用后切石机与 JEI 自动识别。
- **测试护栏**：`NetherSmokeAndGlowTest` 新增 `ballTagsCoverNewBalls`，直接读取两份标签并断言 `hellfire_ball`、`magic_quartz_ball`、`netherite_ball`、`basalt_ball`、`glowstone_ball` 全部同时存在。
- **结果**：全量 227 例通过，构建部署 2.0.0.8。

## 2.0.0.7 —— 魔法石英附魔去重 + 数值调整 + 照明静止失效 + 玄武岩球【头皮屑】& 荧石球【荧光】（2026-12-23）

- **附魔书 Tooltip 去重**：`BallEvocation.appendBookTooltip` 删除手动遍历 `STORED_ENCHANTMENTS` 的循环，仅保留 `evocation.book_hint` 提示行（原版 `ItemStack.addDetailsToTooltip` 已自动渲染储存附魔）；组合球继承 `BallItem` 同享去重。
- **数值与狱火球**：圆石5 / 铁6 / 钻石8 / 下界合金11 / 铜6 / 滴水石4 / 回响25；狱火球移除 `FLAG_LOOSE`（去【松散】）。
- **照明静止失效与染色到期**：`BallPhysicsCore` 主 tick 的【照明】条件增加 `&& !this.isSettled()`；新增 `ModAttachments.ILLUMINATE_EXPIRE_TICK`（long，服务端内部），`BallIlluminate.tick` 每刻在区域内记录 `gameTime + illuminateGlowTicks()`；`onEntityTickPost` 通过纯函数 `shouldClearIlluminateColor` 在未发光或到期（即使 `GLOWING` 仍存在）时把 `ILLUMINATE_COLOR` 归零；效果移除/到期也清到期刻。
- **新球与特性**：`ModItems` 新增 `BASALT_BALL` / `GLOWSTONE_BALL`；`BallBehavior` 新增 `FLAG_DANDRUFF = 1<<16`、`FLAG_FLUORESCENCE = 1<<17` 及 `hasDandruff()/hasFluorescence()`，玄武岩球（伤害4/重量6/弹性3/蓄力5/稀有14/无坚固【头皮屑】/BASALT 音）、荧石球（伤害1/坚固20/重量5/弹性3/蓄力3/稀有10/【照明】【荧光】/GLASS 音）；`BallChanceTrait` 新增 `DANDRUFF`/`FLUORESCENCE`（1<<24/25）并纳入 `PER_THROW`；`BallPhysicsCore` 新增 `TRAIT_DANDRUFF`/`TRAIT_FLUORESCENCE` 映射；切球索引追加 24 玄武岩 / 25 荧石，`BallFragments` 与 `Ball3DModels.KEYS` 同步；`BallTooltip` 头皮屑三参（带 desc.dandruff）、荧光两参（无 Shift 描述）。
- **全链路资源**：新增两颗球的配方（十字 `45682`：玄武岩/荧石粉各 4 边+1 中心）、`balls` 与 `balls/solid` 标签、物品/模型/3D(q1-q4)/弩/流星锤/半球/四分片/组合分片 `24..25` 全部 JSON；`ball_half/ball_quarter/combo_ball`（8 处分发）追加 24/25，`flail.json` 与 `crossbow.json` 追加 basalt/glowstone；中英语言新增 4 个名称键 + 头皮屑/荧光词条键（无 desc.fluorescence）。所有贴图沿用设计侧已落盘 png，未改动任何 png。
- **【头皮屑】火山灰烟幕**：新增 `ModParticles.BASALT_ASH` + `particles/basalt_ash.json` + 客户端 `BasaltAshParticle`（3 秒/格匀速下降 `-1/60`、无重力、水平快速阻尼、实体碰撞立即移除、寿命300、末20%淡出）；`RotationCraftClientModBus` 注册 provider；新增 `BasaltSmokeManager`：烟幕半径 7~11 随机、喷射 100 刻、顶部遮挡面喷射后按 1/60 下降、重叠推开/扩半径（上限 24、单维上限 32 团）、每刻 24~40 颗粒子、纯几何 `isBlockedByCloud`；监听 `LivingChangeTargetEvent` 阻断被烟幕挡住的仇恨变更，每 5 刻扫描烟幕内/视线被挡的 `Mob` 清除 `getTarget`/`ATTACK_TARGET`/`NeutralMob` 愤怒；`BallPhysicsCore` 在 `enterSettledState` 首次触发原地喷射并悬停至喷射结束才静止，`burst()` 未触发时原地起独立烟幕；`BallStickHelper` 每次粘附叠加喷射/半径/延时。
- **【荧光】动态光源 + 持续普通发光**：新增 `BallLightManager`：仅替换空气或静态水源为 15 级 `Blocks.LIGHT`（绝不覆盖实体方块），球移动/破碎/拾取/移除/维度卸载立即还原旧状态，每 10 刻兜底清理；`BallPhysicsCore.tick()` 在 `!isTough()` 早退前调用，每 5 刻对半径 `fluorescenceGlowRadius=5` 内活体（排除 owner）施加 `GLOWING`（`fluorescenceGlowTicks=100`），不触碰 `ILLUMINATE_COLOR`；`BallStickHelper` 粘附时同样刷新光源与发光。
- **配置**：`Config` 新增 `basaltSmokeMinRadius=7.0`、`basaltSmokeMaxRadius=11.0`、`basaltSmokeSprayTicks=100`、`fluorescenceGlowRadius=5.0`、`fluorescenceGlowTicks=100`。
- **测试**：新增 `NetherSmokeAndGlowTest`（烟幕几何遮挡/7 球伤害与新球属性/特性与 Tooltip/照明到期/接入与配置校验）并适配旧索引测试，全量 226 例通过。

## 2.0.0.6 —— 【融化】上限单独放行 + 方块火焰粒子修复 + 重写【远古】斩杀消散粒子（2026-12-23）

- **【融化】上限放行**：`BallHeatHelper.ballMaxHeat/clampBallHeat` 新增 4 参 meltThreshold 重载（旧 3 参委托 meltThreshold=0）：带【狱火X】仍优先锁死 X；其他球基础上限 `heatLivingMax`，带【融化】阈值（如冰球【融化500】）单独放行至 `max(实体上限, meltThreshold)`；`BallPhysicsCore.maxHeat()` 传入 `p.meltThreshold()`。
- **方块火焰粒子修复**：粒子调度与传导步长 dt 解耦（每 5 刻独立执行）；预算改为 48 包；轮转起点 `(gameTime/5) % total`；火焰优先两趟环形扫描（先 `heat >= heatScalding` 火焰，再用 `5.0F <= heat < heatScalding` 烟雾补位），仅真正发送时计预算、跳过地下/低温不占额度；上方遮挡判定改为 `!isSolidRender()`（草/花/雪片/铁轨下方可正常冒火）。
- **【远古】斩杀消散粒子重写**：新增双端安全 `ModParticles` 注册 `ANCIENT_PIXEL`（`SimpleParticleType(false)`）并在 `RotationCraft` 构造注册；新增 `assets/rotation_craft/particles/ancient_pixel.json` 与客户端 `AncientPixelParticle`（SingleQuadParticle，1 像素 0.032 / 2 像素 0.058 锐利方块、真实取色、hasPhysics=false、gravity=0、向上加速 0.014 上限 0.42、水平阻尼 0.96、寿命 14~26、前 60% 不透明后 40% 淡出缩小、低亮下限）；`RotationCraftClientModBus` 通过 `RegisterParticleProvidersEvent.registerSpriteSet` 注册 provider。
- **`AncientExecutionClientFx` 重写**：移除 DustParticleOptions；全图遍历贴图（alpha<=128 过滤，ARGB.red/green/blue 取色）缓存 `PALETTE_CACHE`，读不到资源时回退 `DynamicTexture.getPixels()`；资源包重载在 `RotationCraftClient` 清空色板缓存；每刻按碰撞箱体积生成 10~28（普通人型约 14）个彩色像素粒子；维护上一刻处决实体快照，死亡/移除时额外爆发 60~90 个冲天消散粒子。
- **测试**：`HeatConductionTest` 新增融化上限用例（冰球 500 可累积到 500、普通球 200、狱火+冰球锁 50、负值归零、兼容重载），全量 221 例通过。

## 2.0.0.5 —— 球热量上限锁定（狱火球锁 X / 其他球与实体同上限）（2026-12-23）

- **纯逻辑上限**：`BallHeatHelper.ballMaxHeat(hasHellfire, hellfireValue, entityMaxHeat)` 与 `clampBallHeat(...)` —— 带【狱火X】的球上限锁死 X（完整狱火球【狱火50】=50.0F），其他球上限 = `Config.heatLivingMax()`（默认 200.0F），负值钳制回 0。
- **全部写入口封顶**：`BallPhysicsCore` 新增 `maxHeat()`；`setHeatValue` 用 `min(heat, maxHeat())` 并保持 ≥0；`addHeat`/`addConductedHeat` 用 `Math.min(maxHeat(), heat + amount)`；`resetThrowTraitFlags`、`setItem`、`readAdditionalSaveData`（含旧存档 `rc_heat`）在保底 `hellfireInitialHeat` 后同样经 `maxHeat()` 封顶，狱火球精准锁死在 X，普通球无法突破 200。
- **测试**：`HeatConductionTest` 新增上限锁定用例（狱火50、组合【狱火25】、普通200、负值归零、叠加不超限），全量 220 例通过。

## 2.0.0.4 —— 热量传导系统性能优化 + 狱火球长期恒温热源（2026-12-23）

- **方块热循环零实体查询**：`BallHeatHandler.onServerTick` 改为纯方块 6 邻居传导快路径（预创建 `MutableBlockPos`、`Long2FloatOpenHashMap` blockDeltas、6 元素原始数组、`level.isRaining()` 不下雨短路、5 参 `heatMediumOf` 重载、`clearCache` 同步清 `CONDUCT_MEDIUM_CACHE`）；删除 `scaldPlayersStandingOnHotBlocks` 全热方块实体查询，烫脚与方块→实体导热反转到 `onEntityTick`/`conductBallHeat` 的实体侧，按 `isNearHotChunk` O(1) 索引决定是否进入。
- **热区块索引与防雪崩**：`ProspectingHeatData` 维护 `Long2IntOpenHashMap chunkCounts`（新增/移除/反序列化重建，`isNearHotChunk` 查 3×3 区块），`MAX_ENTRIES` 降至 2048；`setHeatAndClean`/`addConductedHeat`/`applyConductedDeltaRaw` 满表拒绝新建，仅 `addHeat` 允许直接遍历 `entries` 淘汰最旧（移除全表 HashMap 拷贝）；`BallHeatConduction` 新增 `MIN_LIVE_HEAT=0.5`、`MIN_SPREAD_SOURCE_HEAT=2.0`、`MIN_SPREAD_DIFF=1.0`、低热归零、向 0 热冷邻居扩散门槛、封闭同温石头兜底冷却、`blockStepTicks`（≤256→2、≤1024→4、否则 10）与 `computeBlockSixFaceStep` 零分配快路径。
- **弹性步长**：方块按活跃数自适应 dt（仅 `gameTime % dt == 0` 步进、速率按 dt 放大）；实体与球固定 dt=4（`tickCount % 4 == 0`），每秒散热速率与 dt=1 一致；实体邻居紧贴查询合并为单次 `getEntities(self, bb.inflate(SHELL), ...)` 并按中心相对位置归面。
- **粒子预算**：方块粒子仅 `heat >= 5.0`、仅上方一格为空气时发射、每 5 刻、`MAX_BLOCK_PARTICLES_PER_BURST=32` 按步长抽样硬上限。
- **狱火球恒温热源**：`BallPhysicsCore.setItem`/`resetThrowTraitFlags` 按 `hellfireInitialHeat` 保底为 `hellfireThreshold`（完整狱火球 50.0F、组合球【狱火X】为 X），`addAdditionalSaveData`/`readAdditionalSaveData` 持久化 `rc_heat`（读取后同样保底）；`BallHeatConduction` 新增 5 参 `computeSixFaceStep(..., preserveSelfHeat, faces)`（环境散失全 0、自身热量不因导热减少但照常向更冷目标输热）；`conductBallHeat` 对 `hasHellfire()` 启用 preserveSelfHeat，仅非恒温球写回扣减自身热量；外部 `setHeatValue`/`tryClearHeat` 仍可用。
- **测试**：`HeatConductionTest` 新增 6 例（dt=1/2/4/10 每秒同速率与守恒收敛、MIN 常量与防雪崩门槛、地下封闭冷却、blockStepTicks 分档、preserveSelfHeat 恒温 50 与目标单调收敛不反超、初始热量 50/X），全量 219 例通过。

## 2.0.0.3 —— 狱火球合并 + 热量传导系统重写（2026-12-23）

- **狱火球合并**：移除 `netherrack_ball` / `magma_ball`，新增 `hellfire_ball`（伤害5/坚固20/重量6/弹性2/蓄力3/稀有16/【松散】/【狱火50】/SoundType.STONE）；配方改为 `["MNM","NMN","MNM"]`（岩浆块 M + 下界岩 N，产出 1）；切球索引前移至 24 颗（21 狱火 / 22 魔法石英 / 23 下界合金），`BallFragments.sources/SHORT_NAME/SHORT_ID`、`Ball3DModels.KEYS` 同步，删除 24 号切片/组合分片与全部 netherrack/magma JSON，重建 hellfire 整套物品/模型/3D/弩/流星锤/分片/组合分发与语言；移除 `FLAG_HIGH_HEAT`、`hasHighHeat`、`BallChanceTrait.HIGH_HEAT`、`TRAIT_HIGH_HEAT` 及全部高热分支与旧配置 `highHeatTransferAmount`。
- **【狱火X】数值类词条**：`Fragment.scaled` 均分、`plus` 相加、`floor` 向下取整、`withThresholds` 保留 out.hellfire、`combineQuad` 份数≥1 取 floor 和、`comboProfileRaw` 写回；命中实体/方块每趟一次 `shouldTriggerHellfireOnHit` → 置 `hellfireIgnited = true` 后 `triggerHellfireSplash(level, ball, X)` 向半径 5 格球形内全实体与非空气方块注入 X 热量（球/生物/其它实体与方块保护检查齐全）+ 熔岩泼洒粒子（LAVA/FALLING_LAVA/FLAME）与 BLAZE_SHOOT；删除旧“热量满阈值/静止满阈值”触发与 `igniteHellfire`；`Config` 删除 `hellfireHeatTransferAmount` 只留 `hellfireIgniteRadius=5.0`；【狱火】不再阻止外部导热/引雷清零（`tryClearHeat` 去拦截），仅在球自身 `canNaturalDecay=false` 时禁止空气/水/雨自然散失。
- **热量系统重写**：新增纯逻辑 `BallHeatConduction`（介质倍率 AIR1/RAIN5/WATER20/DIRT5/STONE10/METAL50/OTHER2；实体导热 5+5×金属甲件数；热量只能从高到低；能量守恒；加热钳制；多步单调收敛；0 热量不开启散热）；`ProspectingHeatData` 新增 `isEmpty/snapshot/addConductedHeat/setHeatAndClean/contains/lastHeatedTickAt/heaterAt`；`BallProspecting` 新增 `countMetalArmorOnly/heatMediumOf`（独立缓存）；`BallHeatHandler` 重写为每刻六面薄壳（0.05 格）传导：玩家/生物/非生物实体、球实体（`ballHeatTick` 经 `conductBallHeat`）、世界方块（双缓冲写回、方块上限、矿石爆破、粒子与烫脚保留），移除旧 1 秒宽限后 0.2 衰减与 5 刻 settle 逻辑；`BallPhysicsCore` 新增 `lastHeatedTick`、`addConductedHeat`（不刷新宽限期），`addHeat` 刷新，`setHeatValue` 钳制>=0并复位引雷边沿，`tryClearHeat` 直接清零复位边沿；`BallHeatHelper.checkExternalHeatThresholds` 供传导/爆发即时结算融化/引雷（不触旧静止狱火）。
- **测试**：更新 `NetherBallsLogicTest`、新增 `HeatConductionTest`（7 例覆盖空气/雨/介质/实体倍率/高到低/守恒收敛/狱火不自然散失/0 热量），全量 213 例通过。

## 2.0.0.2 —— 【狱火100】热量爆发改版 + 5 条下界词条粘附适配与非生物/球实体粘附修复（2026-12-23）

- **【狱火】爆发改版**：狱岩球 `.withHellfire(100)`（Tooltip 自动显示【狱火100】）；保留「热量永不降低」守卫（`canApplyHeatChange` / `tryClearHeat`）与单次触发逻辑。`Config` 移除 `hellfireIgniteTicks`，新增 `hellfireHeatTransferAmount`（默认 150.0，0~1000），`hellfireIgniteRadius` 保持 5.0 并更新注释。`BallHeatHelper.igniteHellfire` 重写：半径 5 格球形范围内所有实体（球实体 `addHeat(150)` + 立即 `checkExternalHeatThresholds`、生物遵守 PVP 保护、其它非生物实体同样加 `PROSPECTING_HEAT`/`LAST_HEATED_TICK`/点燃）与非空气方块（球形筛选 + 区块加载 + 保护检查后 `ProspectingHeatData.addHeat(..., 150, ...)`）注入 150 热量，保留 FLAME/LAVA 粒子与火焰音效；所有调用点先置 `hellfireIgnited = true` 防多球链式递归。
- **粘附修复**：`BallStickHelper.stickTick` 允许非生物实体/球实体目标存活时持续贴附（仅判 `target == null || !isAlive || isRemoved`）。
- **5 条下界词条粘附适配**：`stickStrikeInner` 生物分支新增【远古N】（伤害命中后 `AncientExecutionTracker.onAncientHit`）、【高热】（无视落地条件加 50 热 + 点燃）、【唤魔】（`BallEvocation.tryStealEnchantment` 成功即 return）；非生物/球实体目标新增【高热】传热（球走 `addHeat` + 阈值结算，其它加附件热量）；方块粘附新增【高热】方块加热（保护检查 + `ProspectingHeatData`）；C 段新增【狱火】每刻强制 `igniteHellfire`（先置位防递归）；【耐热】被动生效注释标注。
- **测试**：`NetherBallsLogicTest` 新增 2.0.0.2 断言（狱火100/旧50清理/配置150/守卫保留/链式先置位/粘附存活判定/5 词条适配），全量 211 例通过。

## 2.0.0.1 —— Tooltip 精简与【远古】局部染红、【高热】全实体传热、组合球分片模型补齐（2026-12-23）

- **Tooltip 清理**：【狱火】【高热】【唤魔】不再显示多余 Shift 说明（仅保留常显词条行）；【耐热】保留 `真（合）金不怕火炼` Shift 描述；【远古】改为单行文本，仅 `远古（0:15）` 由 `effectWithDuration` 局部染红，删除拆行 warningLine、整行 RED 与额外 detailLine；中英语言删除 5 个不再使用的键并改写 `entry.ancient` 为 `%1$s / %2$s` 单行格式。
- **【高热】全实体传热**：`BallHeatHelper.checkExternalHeatThresholds` 供外部热源加热球后立刻结算融化/引雷/狱火阈值（静止球亦可触发）；`BallPhysicsCore.onHitEntity` 在 hurtServer 之前对任意实体传热 —— 命中球实体走 `addHeat` + 立即阈值结算，命中生物保留 PVP 保护，命中非生物实体（矿车/船/盔甲架等）同样写入 PROSPECTING_HEAT + LAST_HEATED_TICK 并超过点燃阈值续燃。
- **组合球切片模型**：新增 16 个 `combo_piece_21..24_{1..4}.json`（分别映射 netherrack/magma/magic_quartz/netherite 的 quarter 贴图）；`items/combo_ball.json` 的 gui 与 fallback 共 8 处 combo_slot select 全部补齐 when 21..24 分发。
- **测试**：`NetherBallsLogicTest` 新增外部热源阈值结算（含耐热免疫融化/狱火单次引雷）；`BallTooltipTest` 新增 Tooltip 规则/语言键与组合球分片模型/8 处下发覆盖测试；全量 210 例通过。

## 2.0.0.0 —— 下界维度篇：4 颗新球、5 条新词条、【远古】药水与处决、【引雷】边沿单次触发（2026-12-23）

- **新球（4 颗）**：狱岩球【松散】【狱火50】、熔岩球【松散】【高热】、魔法石英球【魔法】【唤魔】、下界合金球（fireResistant）【穿甲】【耐热】【远古50】；物品注册、配方、切球来源（下标 21..24）、短名/半成品/弩/流星锤/3D 模型、标签与双语语言全部接入；创造栏与 JEI 自动展示。
- **词条模型**：BallProfile 新增 `FLAG_HIGH_HEAT / FLAG_EVOCATION / FLAG_HEAT_RESISTANT` 与 `hellfireThreshold / ancientThreshold` 字段及 helper；BallFragments 全链路透传（阈值切开不缩放、组合取最高；耐热通过 flags 组合 100% 生效且不进 PER_THROW）；BallChanceTrait 新增 HIGH_HEAT / EVOCATION；BallTooltip 补齐 5 条新词条常显与 Shift 描述。
- **【狱火】+【引雷】改造**：BallPhysicsCore 统一 addHeat/tryClearHeat/setHeatValue，带【狱火】拒绝任何降热（含引雷清零）；引雷改为 `shouldTriggerThunder` 满热边沿单次触发，无狱火清零后可再劈、有狱火整趟只劈一次；【狱火】满热冒火焰粒子，命中实体/方块或静止时单次点燃半径 5 格（豁免投掷者、遵守 PVP 保护）。
- **【高热】**：未落地命中实体/方块直接传递 50 热量（实体受 heatLivingMax 封顶，方块经 ProspectingHeatData 加热）；触地那一刻（dir==UP / onGround / settled）仍先加温再置 hasTouchedGround；熔岩粒子持续散发。
- **【唤魔】**：新增 BallEvocation —— 附魔书态判定、`BallAmmo.isBall` 首行拦截（不可手扔/弩/球堆/切石机/流星锤/发射器），BallItem.isFoil 与附魔书 tooltip，命中概率窃取 1 条附魔并生成附魔书态掉落物；BallAnvilHandler 新增附魔书态按原版规则合并（canEnchant、互斥、同级未满 +1）。
- **【耐热】+【远古】**：火/岩浆伤害免疫（球实体 fireImmune + hurtServer、BallHeatHelper 跳过融化、ItemEntity 掉落物经 EntityInvulnerabilityCheckEvent 防火）；ModEffects 注册 AncientEffect（负面，伤害最终 +level%），新增自定义伤害类型 ancient_execution 及其 bypass 标签与中英死亡文本；AncientExecutionTracker 命中赋予/升级【远古】，达到阈值触发永久每秒流失 10% 初始最大生命值处决（附件持久化 + 唯一属性修饰符 + 最后一滴血真伤斩杀/兜底死亡，死亡与重生清理）；客户端 AncientExecutionClientFx 生成纹理取样消散尘埃粒子。
- **配置**：hellfireIgniteRadius=5.0 / hellfireIgniteTicks=100 / highHeatTransferAmount=50.0 / evocationStealChance=0.02 / ancientDurationTicks=300 / ancientDrainPercentPerSec=0.10。
- **测试**：新增 NetherBallsLogicTest（狱火/引雷/高热/唤魔/耐热/远古/碎片透传），全量 207 例通过。

## 2.0.1.17 —— 【践踏】半倍重锤坠落增伤与锤头砸地重锤式摔落减伤（2026-12-26）

- `BallTrampleHelper` 新增原版重锤分段的一半增伤公式（`trampleMaceDamageRatio` 默认 0.5）；追踪球与主人最大有效下落距离，直接命中实体与落地冲击波均追加增伤，坠落超过 5 格触发重砸音效。
- 【践踏】撞地触发从死代码 `onHitBlock` 移入 `BallPhysicsCore.onHit` 的 BLOCK 分支（顶部命中、非静止/滚动，减速与反弹前以瞬时冲击伤害触发），`setSettled(true)` 保留兜底。
- 锤头砸地且主人坠落 > 1.5 格时按原版重锤流程刹停 Y 速度、设置忽略当前冲量摔伤、同步速度与额外落地粒子并重置摔落距离；移除所有球无条件免摔伤的旧逻辑。
- 补充坠落增伤分段、下落距离与源码契约单元测试。

## 2.0.1.16 —— 修复践踏空中初始蓄力入口并翻倍沉重反向回收速度（2026-12-26）

- 【践踏】初始蓄力缓存按客户端/服务端隔离并处理玩家离线清理；扫描改用无碰撞形状（不被草/花/火把/地毯截断）；补齐球堆、流星锤与单球入口，FlailItem.use 双端捕获。
- 首次撞击方块顶面时以瞬时冲击伤害触发践踏并记录已触发，粘附判定也联动触发；使用结束兜底清理残留蓄力缓存。
- 沉重反向回收速度统一乘 2.0（新配置 `heavyPullSpeedMultiplier`），`heavyPullMaxSpeed` 默认由 1.8 提至 3.6，测试服旧 TOML 同步更新。

## 2.0.1.15 —— 修复【沉重】牵引速度同步（syncVelocity）与抬升/锤头重力（2026-12-26）

- `BallTrampleHelper` 新增统一 `pullEntityTowardHeavyTarget` 与纯向量 `computeHeavyPullVelocity`：方向改为脚底指向目标、离地/撞墙时抬升、写入 `Entity.syncVelocity = true` 与 `needsSync = true`；【践踏】击飞同步补上 `syncVelocity`。
- 沉重锤头收链改用统一牵引并同步线长，同时补回 RETURNING 分支的自身重力、空气阻力、方块碰撞与落地阻尼。
- 磁引手环改用统一牵引并在贴近时交付；普通沉重球回归反转移到 `homingBack` 之前，保持球本体正常重力/碰撞并保留扣耐久、速度缩放与超时逻辑。
- 补充牵引向量单元测试与源码契约断言。

## 2.0.1.14 —— 新增沉重球（践踏/沉重）与流星锤绳长基础数值化（2026-12-26）

- 新增 `rotation_craft:heavy_ball`：伤害 5、耐久 600、重量 7、弹性 0、蓄力 20、稀有度 0、流星锤绳长 60；【践踏】滞空每 4 格空气增加 1 级初始蓄力，落地范围伤害/击飞/地表粒子/重砸音效；【沉重】为唯一特性，不继承组合球。
- 球自动回归、磁引手环主动吸引、流星锤收链对【沉重】方向反转（改为牵引玩家），并加 5 秒免摔伤保护。
- 流星锤绳长纳入 `BallProfile` 基础数值与组合球均值向上取整（30/45/38/53/60）；修复锤头搜索半径、登录清理半径、客户端同步绳长、读档持久化与尖啸阈值 3 处超 30 格暗雷。
- 同步双目录 Wiki 与沉重球资源/模型/标签/配方。

## 2.0.1.12 —— 修复流星锤与联装球筒合成表拒绝堆叠材料（2026-12-26）

- `FlailRecipe` 的 `ballOrNull` 与 `chainOrNull` 去掉 `stack.getCount() != 1` 限制：堆叠的铁链或满耐久球放入合成格均可合成，工作台每次仍只消耗 1 个。
- `BallTubeUpgradeRecipe.matchPattern` 去掉 `stack.getCount() != 1` 限制：联装球筒升级时 5 号位堆叠拴绳（`minecraft:lead`）也可合成，单次与 Shift 批量合成均安全。
- 新增 `StackedRecipeInputContractTest` 源码契约断言。

## 2.0.1.11 —— 修复组合球流星锤 3D 锤头实体与物品图标渲染异常（2026-12-25）

- `Ball3DModels` 新增共享 `comboQuadrantKeys`（含 `COMBO_SOURCES` 兜底），`BallRenderer` 改为复用。
- `FlailHeadRenderState`/`FlailHeadRenderer` 接入组合球四象限 3D 两趟渲染（实心→半透明），无可用模型时才退回原版 2D；【潮涌】水纹与 3D 锁链照常提交。
- 新增 `FlailComboSpecialRenderer`：把组合球四象限合成后按 10×10 球头区域重采样并叠铁链层，提供值语义渲染键、LRU 动态纹理缓存与资源重载清理；`RotationCraftClient` 注册 `rotation_craft:flail_combo`，`items/flail.json` 在 bare 与普通分支补充 `combo_ball` 特例。
- 新增 `FlailComboRenderTest` 覆盖 26 球象限模型/铁链资源、像素映射边界与源码契约测试。

## 2.0.1.10 —— 彻底修复【封印】对生物压制失效（2026-12-25）

- `BallExtraTraits` 扩展封印清除：清 `setLastHurtByMob`、攻击态、拉弓/拉弩等使用物品、中立怒气、苦力怕膨胀、烈焰人蓄火与 Brain `ATTACK_TARGET`/`ANGRY_AT`；新增 `EntityTickEvent.Pre`、`LivingChangeTargetEvent`、`LivingIncomingDamageEvent` 三道拦截，`EntityTickEvent.Post` 去掉 `Enemy` 限制。
- `BlazeAttackGoalMixin` 在攻击 tick 开头检查封印，强制熄火并取消攻击；`BasaltSmokeManager.onMobDamaged` 对被封印生物早退，不再恢复仇恨。
- `BallPhysicsCore.traitFired` 增加服务端懒触发 `rollTraitsOnce`，防止第 0 刻即时命中漏掷词条。

## 2.0.1.9 —— 组合球数值类基础与数值类特性词条合成改为向上取整（2026-12-25）

- `BallFragments` 新增 `ceilValue`（带 1e-9 浮点容差）；二合一/四合一中伤害、重量、弹性、蓄力、不精确度、坚固、感应、磁吸、智慧、电击、穿透、破坏王、招蜂引蝶、滚雪球、狱火全部由向下取整改为向上取整；点金、滋养、粘附与阈值类/布尔类/唯一特性保持原规则，半成品碎片仍保留小数。
- `comboProfileRaw` 与 `toughAfterCombine` 同步改用 `ceilValue`，清除组合球取整用 `Math.floor`；同步 Wiki `球与词条.md` 说明与示例。

## 2.0.1.8 —— 修复切石机中间列表球切片预览与实际放入球对不上（2026-12-25）

- `BallCuttingRecipe` 新增 `shouldKeepCuttingOption` / `previewOptionCount`：不可切球隐藏切片条目，组合球仅保留四分之一条目且预览数量为 1，普通球保留 2/4。
- `StonecutterMenuMixin` 动态同步配方列表：读取球堆内真实球体 `BallClusterItem.asBall`，按 `sourceIndexFor` 重写预览 `FRAGMENT_SOURCE`、数量与显示栈；对球堆/组合球同 ID 换组件强制刷新 `setupRecipeList`；过滤耐久不足/唤魔书/未知来源与组合球半球条目，原版其他配方不动。
- 新增 `StonecutterBallPreviewTest`：纯逻辑、26 颗碎片资源对齐与源码契约测试。

## 2.0.1.7 —— 主防球筒【快速装填】自动装弹（CD 条/饰品栏）+ 主防狗坐下加速/空弹坐下/15% 起身回传（2026-12-25）

- 主防球筒支持【快速装填】（附魔台/附魔书），玩家背包与 Curios 饰品栏内按 `100/80/60` 刻周期自动补 1 组弹药；开始装弹即扣料并记入 `ActiveDefenseAutoReloadState`，到点安全写入，放不下则退回；球种白名单取当前槽内球种、装弹中球种与最近 2 种记忆球种。
- 客户端主防球筒叠加从底向上的半透明白色 CD 条（背包/容器/Curios/快捷栏），弹药数字压在其上；装弹/拦截改组件不触发换手晃动。
- 主防狗装弹按快速装填等级提速（站立 I/II/III=2.5/2.0/1.5 秒），坐下再翻倍（1.25/1.0/0.75 秒）；打空最后一组自动坐下，玩家可右键叫起；自动坐下的狗装填至 `max(2, ceil(15% 总弹药))` 时起身并安全传送至主人附近。
- 新增自动装弹状态组件/附件/4 项配置；补充 `WolfArmorLoadoutTest` 纯逻辑与源码契约测试。

## 2.0.1.6 —— 修复普通/空爆球筒狗不捡球 + 主防球筒狼铠中排 3 格均可放弹药（2026-12-25）

- `ModAttachments` 新增 `DOG_RELOAD_FORCED_SIT`；`WolfTubeAI` 装填前检查狼铠火药并记录强坐标记，缺火药不再坐下 10 秒；装填中补满/取空火药可提前取消，换筒/摘筒仅站起被强制坐下的狗，不误动玩家手动坐下。
- `WolfArmorLoadout` 新增 `hasAnyGunpowder`、`shouldStartTubeReload`、`shouldStandUpAfterReloadCancel`、`canManuallyPlaceBallInSlot`；主防补弹取弹顺序改为中排 1→2→3 从左到右。
- `WolfArmorMenu` 在主防球筒时允许中排三格手动/Shift 快速放入任意球或非空球堆；切回普通/空爆仍只允许主槽放入，已存在副槽球可正常取出消耗；`resetTubeTimers` 恢复强制坐下的狗；`WolfArmorHandler` 装填期主副手均禁止叫起。
- `DogBallBehavior` 捡球目标改为稀有度优先、同稀有度最近、等距实体 ID 稳定决胜，并扩展扫描覆盖狗自身周围（限制主人距离避免跟随瞬移）。

## 2.0.1.5 —— 【头皮屑】仇恨机制平衡（仅起烟瞬间掉仇恨，攻击可重新激怒）（2026-12-25）

- `BasaltSmokeManager` 新增 `clearInitialAggroForCloud`：烟幕生成瞬间一次性清除烟内及视线被遮挡怪物的当前目标、Brain 攻击目标、中立怒气与 `lastHurtByMob`；删除 `onServerTick` 每 5 刻持续清空仇恨的循环。
- 新增 `shouldBlockTargetChange` 与 `PROVOKED_TARGETS` 豁免表：烟幕存续期间仍阻断主动视线索敌，但受到玩家/生物主动攻击后立刻恢复对攻击者的仇恨，并在 20 秒（400 刻）内允许反击；`clearAggro` 补充清空 `lastHurtByMob`。
- `NetherSmokeAndGlowTest` 新增纯判定四组合与源码契约测试；同步本地双目录 Wiki（未推送）。

## 2.0.1.4 —— 修复主防白色拦截轨迹缺失 + 根治超音速拍球秒杀（2026-12-25）

- `ProjectileDamageLogic` 新增 10 参双保护中心重载：主防拦截时把被撞弹射物速度钳制到 `max(原速, 1.2)`、拦截球钳制到 `max(被撞球原速, 2.0)`，并依次避让狗与主人中心，夹缝叠加向上分量并清除水平危险分量。
- `ActiveDefenseSystem` 新增 `spawnInterceptTrail`（每 0.35 格一颗强制可见 CLOUD，8~28 颗），即时与飞行扫掠分支均画白烟；拦截球飞行途中每刻由 `BallPhysicsCore.tick()` 续画，碰撞点前再补最后一段；配置携带者/保护者 UUID 并传双中心。
- `BallPhysicsCore` 球撞球主防分支改走限速双中心偏转，不再走未限速 1D 弹性碰撞；球撞非球弹射物分支与即时拦截同步传双中心；保留 2 参/4 参旧重载。
- `ActiveDefenseAndDeflectionTest` 新增速度钳制、双中心避让与源码契约测试。

## 2.0.1.3 —— 空爆近炸多目标顶点分配（2026-12-25）

- `BallTubeLogic` 新增 `AirburstAssignedSlot` 与 `assignAirburstTargets`：主目标固定第 0 号锚点顶点，其余合法目标按距离由近到远依次占用点积最大的未占用顶点；多余弹药继续随机填充未占用顶点，`targetIndex = -1` 表示自由散射。
- `BallPhysicsCore` 近炸改为收集半径内全部合法存活生物并按包围盒距离升序；`triggerAirburst` 改为目标列表版，逐个给子球绑定 `airburstAimTargetId`，`RELEASE` 阶段沿用既有实时弹道解算分别瞄准各自目标。自然空爆 `FUSE_TIMEOUT` 与 1 参重载保持不变。
- `BallTubeTest` 新增 6 项多目标分配断言（1/3/7/20 数量、重复方向、源码契约）。

## 2.0.1.2 —— 空爆展开棱长改 1 格 + 生物近炸检测范围改 4 格（2026-12-25）

- 空爆子球正十二面体默认棱长 `2.0` → `1.0` 格（理论外接半径约 `1.4013` 格）；`airburstDodecahedronEdgeLength` 范围保持 `0.5 ~ 16.0`。
- 生物近炸默认检测半径 `3.0` → `4.0` 格；`airburstProximityRadius` 范围保持 `0.5 ~ 16.0`。
- 同步测试实例 `rotation_craft-startup.toml` 的已落盘旧值，防止旧配置覆盖新默认值；补充 `BallTubeTest` 默认值与外接半径断言；同步本地双目录 Wiki `球筒.md` / `配置项.md`。

## 2.0.1.1 —— 下界合金球合成配方材料调整（远古残骸 → 下界合金锭）（2026-12-25）

- `netherite_ball.json` 的 `8/4/6/2` 位材料由 `minecraft:ancient_debris`（远古残骸）调整为 `minecraft:netherite_ingot`（下界合金锭）；中心 `5` 位仍为下界合金升级锻造模板，产出 `count: 1` 不变。
- `BallShatterDrops` 按工作台配方反查原料，无需额外 Java 改动；新增 `NetherSmokeAndGlowTest` 配方材料断言。
- 同步本地双目录 Wiki `球与词条.md` 的下界合金球配方描述（两目录逐字一致，未推送）。

## 2.0.1.0 —— 狼铠球筒挂载系统 + 主动防御球筒【多重射击】容量翻三倍（2026-12-25）

- 主动防御球筒（含联装）适用【多重射击】，每格容量 `computeSlotCap(base, true)` = base×3，封顶 64；菜单 5 处上限统一走 `ActiveDefenseBallTubeItem.maxSlotStackOf`。
- 新增 `WolfArmorLoadout`（7 格：球筒 / 主弹药 / 2 副弹药 / 3 火药）、狼铠挂载菜单与 3 行原版风格界面、`WolfArmorHandler`（Shift+右键打开、装填期禁站立、狼铠打碎掉落内部物品）、实体附件与狼铠数据组件。
- 新增 `WolfTubeAI`：普通/空爆球筒远程轮射、坐下 10 秒装火药、装填失败放弃复位；主动防御球筒绕主人不捡球、5 秒补一组弹药、以狗为中心调用 `ActiveDefenseSystem.tickActiveDefenseForEntity` 拦截。
- 狗装备球筒狼铠时 `tierOf` 强制 `Tier.LOW`；捡回同种球优先并入狼铠三格；球筒/空爆装填锁定期间不捡球不开火。
- 新增 `WolfArmorLoadoutTest`（轮射 CD / 副槽门禁 / 多重容量与 UI 贴图 / 源码契约）并更新 `ActiveDefenseAndDeflectionTest`。

## 2.0.0.50 —— 完善空爆球筒：自然空爆底顶点对齐与生物触发弹道必中（2026-12-25）

- `BallTubeLogic` 新增 `AIRBURST_DOWN_ANCHOR` 与 `rotateIcosahedronToAnchor(anchorDir)`（Rodrigues 刚体旋转，保持 20 个顶点与 30 条等长棱）；`pickAirburstDirections` 新增 3 参锚点重载，固定保留第 0 号锚点方向；新增 `solveBallisticAimDirection`，按 MC 离散推进顺序（位移→阻力→重力）扫描并二分求最小正根，超射程取最优兜底，保证不返回零向量或 NaN。
- `BallPhysicsCore` 新增 `AirburstTriggerReason`（`FUSE_TIMEOUT` / `PROXIMITY_ENTITY` / `DEFAULT`）与 `airburstAimTargetId`（NBT `rc_airburst_aim_target`）；近炸优先于定时引信，按包围盒距离选最近合法存活生物，无目标时满 1 秒引信触发正下方对齐空爆。
- 保留 1 参 `triggerAirburst(ServerLevel)`；3 参实现按原因选取锚点：自然空爆对准正下方并固定第 0 子球为底顶点，近炸按「爆心 → 目标中心」对齐并给第 0 子球记录目标 UUID。
- 子球 RELEASE 阶段在停顿结束、真正发射前按目标实时位置/速度（过滤站地残留负重力）、真实初速、重力与阻力精确解算弹道；瞬发【尖啸】直瞄目标中心；保留原 `this.triggerAirburst(shriekLevel);` 协同。
- 新增 `BallTubeTest` 三组测试：正下方几何不变量、五种离散弹道命中/重叠、源码契约；离线测试构建并部署 `2.0.0.50`。

## 2.0.0.49 —— 修复部分球投掷 0 消耗耐久并增加每趟保底扣 1 点护栏（2026-12-25）

- `ProjectileDamageLogic` 新增 `shouldApplyMinimumThrowCost`：仅有限坚固、本趟未扣过、未空爆沉默、非虚影、非锤头时要求保底扣 1 点。
- `BallPhysicsCore` 新增并同步 NBT 字段 `durabilityConsumedThisThrow`；两处 `consumeDurability`、拦截即时结算与 `triggerAirburst` 扣耐久后均置位。
- 修补显性漏扣：`shriekLand` 弹性 0/无面时清零速度后补 `consumeDurability("尖啸")`；`bounceOffEntity` 末尾补 `consumeDurability("反弹")`。
- 新增 `ensureMinimumThrowDurabilityCost()`，并在 `enterSettledState`、`giveTo`、`hurtServer` 隐藏血量归零掉落前调用；`BallReturnHelper.deliverToOwner` 交付前同样调用，碎裂则直接 return 不再交付/掉落完整球。
- `ActiveDefenseSystem` 非 `BallPhysicsCore` 弹药回退构造 `BallProjectile` 时补齐 damage/weight/toughness/bounce。
- 新增 `BallThrowDurabilityCostTest`；离线全量测试通过；部署 `2.0.0.49.jar` 并移除 `2.0.0.48.jar`。

## 2.0.0.48 —— 支持球堆装填主动防御球筒（2026-12-25）

- `ActiveDefenseTubeContents` 新增 `ballCountInSlot`：球堆按内部球列长度计数，普通球按堆叠数计数；`ammoPairs` 按实际球数计算；`consumeOnePair` 识别球堆并逐颗取出最低耐久的一颗，剩余球重新封装为球堆（空则清空），普通球保持原逻辑，同时扣 1 个火药。
- `ActiveDefenseTubeMenu` 新增 `computeClusterInsertCount` 与 `tryInsertFromClusterIntoSlot`：上行球槽允许放入不超过每格上限的球堆，右键拆入 1 颗、左键/Shift 批量拆入至上限，按空槽/已有球堆/普通球三种情形合并或转普通堆叠，并从来源球堆扣减；重写 `clicked` 拦截球堆点击，升级 `quickMoveStack` 支持球堆批量分流，阻止大球堆被原版点击硬塞。
- 新增拆入数量全分支与源码契约单测；离线全量测试通过；部署 `2.0.0.48.jar` 并移除 `2.0.0.47.jar`。

## 2.0.0.47 —— 拦截碰撞即时扣除耐久、不坚固球即时碎裂与完整命中效果（2026-12-25）

- `ProjectileDamageLogic` 新增 `InterceptDurabilityResult` 与 `computeInterceptDurability`：永久坚固 `-1` 不扣不碎，不坚固 `<=0` 碰撞即碎，有限坚固扣除 `1 + max(0, extraCost)`，归零即碎。
- `BallPhysicsCore` 新增 `tryTriggerHellfireOnceAt(level, hitPos)`，原 `tryTriggerHellfireOnce` 委托到球当前位置；重写 `handleActiveDefenseIntercept`：先补掷骰并同步位置，补全【狱火】【脉冲】【尖刺】【尖啸】【引雷】【粘附】、本球材质命中音与拦截音；按上述判定即时扣除耐久/碎裂，碎裂时发送 `ParticleTypes.ITEM` 粒子并调用 `burst()`，未碎裂的【头皮屑】启动标准 5 秒喷烟，移除旧的 `tryAnchorStickSmoke` 与 `consumeDurability` 调用。
- 即时拦截与其它弹射物偏转现在同时设置 `hasImpulse`（26.3 以反射兼容字段，实际以 `setDeltaMovement` + `needsSync` 为保证）、`needsSync`，并对被拦敌方【智慧】球清零 `wisdomLockedTargetId` / `wisdomLockedTicks`。
- 新增拦截耐久全分支与源码契约单测；离线全量测试通过；部署 `2.0.0.47.jar` 并移除 `2.0.0.46.jar`。

## 2.0.0.46 —— 修复主动防御球筒计数显示与解析预判即时拦截（2026-12-25）

- **计数显示/同步**：`ActiveDefenseTubeDecorator.DECORATION_HEIGHT` 由 24 改为 18，新增 `isWithinViewport`，快捷栏槽位恢复显示；颜色显式 `0xFFFFFFFF` / `0xFFAAAAAA`。`ActiveDefenseTubeContents` 紧凑构造对非空 ItemStack 做 `.copy()`，并按槽位长度与 `ItemStack.isSameItemSameComponents` + count 重写 `equals/hashCode`。`ActiveDefenseTubeMenu` 容器维护 `liveSlots` 镜像，get/remove/set/setChanged/clear 全部即时 `syncToStack()` 并 `playerInventory.setChanged()`，修复 Shift 合并堆叠时不写回组件的问题。
- **拦截重构**：`ActiveDefenseSystem` 新增解析预判 `solveIntercept` 与 `InterceptSolution`，移除 `scale(2.0D)` 硬编码；单弹射物按 UUID 永久只尝试一次（200 刻清理超过 1200 刻旧记录）；完整过滤静止箭、已落定/空爆/拦截球、钓鱼钩、经验瓶、友方弹射物与受保护的玩家弹射物；原版弹药回退 `new BallProjectile`；计算交汇点，`timeTicks <= 1.25` 时撒 5 颗 CLOUD 轨迹粒子并立即结算偏转/词条/额外 50 点耐久，否则交给无节流连续扫掠；同一刻允许多个目标逐一拦截。
- **碰撞扫掠**：`BallPhysicsCore` 新增 `resolveImmediateActiveDefenseIntercept`，在交汇点即刻令拦截球与目标弹射物偏转并触发拦截结算；`tick` 对未结算主防拦截球或速度平方 > 4 的球解除 4 刻碰撞节流；球与其它弹射物查询框改为 `new AABB(from, this.position()).inflate(contact + 1.0D)` 整段胶囊，主防拦截球接触半径放宽至 0.9D 并跳过球间 id 顺序限制。
- **测试**：新增 `isWithinViewport`、内容值相等/防御性拷贝、`solveIntercept` 迎面/侧飞/静态靶以及源码契约断言；离线全量测试通过；部署 `2.0.0.46.jar` 并移除 `2.0.0.45.jar`。

## 2.0.0.45 —— 修复主动防御球筒 UI 错位与原版空槽轮廓（2026-12-24）

- 修复 `ActiveDefenseTubeScreen` 直接整张 `generic_54.png` 顶部拼接导致的玩家背包框错位：改为标题栏+2 行箱子（0..53）与原版玩家背包（v=126、高 96）两段拼接，GUI 高度 150。
- 修正 `ActiveDefenseTubeMenu` 四个 Y 常量（18 / 36 / 67 / 125），新增 `slotLeftX(int barrels)` 按原版整格公式水平居中（9 联→8 … 1 联→80），并用它替换旧的 `left` 计算。
- 联装数不足 9 时先用原版灰底抹掉多余凹槽，再逐格贴回居中有效的 18×18 原版单槽贴图；空槽轮廓按 `slot.x, slot.y` 原位绘制（不再减 1）；删除重写的 `extractLabels`，消除标题重影。
- 空槽轮廓图已由猫猫替换为 MC 26.3 原版雪球/火药单色轮廓，本版未修改这两张图。
- 新增 `activeDefenseTubeLayout` 布局单测（4 个 Y 常量、5 个槽位 X、源码契约）。

## 2.0.0.44 —— 狱火修复 + 尖啸 PVP + 球/弹射物碰撞 + 主动防御球筒（2026-12-24）

- **狱火修复**：`ProjectileDamageLogic` 新增 `effectiveVolleyAge`；`BallPhysicsCore` 新增 `airburstReleaseTick`/`airburstVolleyId` 并同步 NBT，空爆子球同批免撞改用释放龄与批次 ID；命中实体与方块时把精确撞击点传给狱火溅射。`BallHeatHelper` 新增 4 参重载，方块加热前只对中心位置做一次 `ServerProtectionGuard.canPlaceOrModifyBlock` 检查，批量写热量后统一 `markDirty()`；`ProspectingHeatData` 条目上限扩容至 16384 并新增不标脏的 `addHeatRaw`。
- **尖啸 PVP**：`BallExtraTraits.shouldSkipShriekTargetByPvp` 接入 `shriekSegment`、`shriekImpactOnly`、`shriekPathOnly` 三处生物循环，玩家目标受 PVP 保护拦截。
- **球 ↔ 弹射物碰撞**：`ProjectileDamageLogic` 新增 `computeProjectileDeflection` 沿法线一维弹性解算并保证被保护方向翻转外推；`BallPhysicsCore.collideWithNearbyBalls` 统一同批免撞与主防拦截球旁路，新增与非 `BallProjectile` 的其它 `Projectile` 连续线段碰撞、速度偏转与穿透防护；主动防御拦截成功时结算狱火/脉冲/尖刺/尖啸/头皮屑并按配置扣除 50 点耐久。
- **主动防御球筒**：新增 `ActiveDefenseTubeContents`（Cod​​ec/StreamCodec 注册为 `ModComponents.ACTIVE_DEFENSE_TUBE_CONTENTS`）、`ActiveDefenseBallTubeItem`、`ActiveDefenseTubeMenu`、`ActiveDefenseTubeScreen`、`ActiveDefenseTubeDecorator`、`ActiveDefenseCurioAccess`、`ActiveDefenseSystem`；注册 1/3/5/7/9 联装物品与创造栏、模型/语言/Curios 三槽标签；新增主防配方（7139 铁锭 + 46 活塞 + 2 侦测器）与 4 张联装升级配方；`BallTubeUpgradeRecipe` 合并内容与 500 基础耐久；界面空槽绘制猫猫新绘 7 张贴图中的两张槽位轮廓，右下角装饰器显示弹药组数并做 16×24 越界保护。
- **配置**：新增 `activeDefenseRadius=5.0`、`activeDefenseSpeedMultiplier=10.0`、`activeDefenseInterceptToughnessCost=50`、`activeDefenseMaxSlotStack=2`。
- **测试与部署**：新增 `BallAirburstHellfireBlockHeatTest`、`ActiveDefenseAndDeflectionTest`；离线全量测试构建通过；部署 `2.0.0.44.jar` 并移除 `2.0.0.43.jar`（未修改猫猫已落盘 7 张贴图）。

## 2.0.0.43 —— 【照明】与【荧光】区域融合批量扫描及动态光源网格优化（2026-12-24）

- **【照明】区域融合**：`BallIlluminate.tick` 改为 O(1) 登记进按维度缓冲 `PENDING_BY_DIM`，新增 `LevelTickEvent.Post` 统一处理；同刻按 `(体素键, owner UUID)` 去重并用 `groundCache` 缓存 48 格地面射线；新增 `sampleVoxelKey`、`clusterIntersectingBounds`、`unionBounds` 纯逻辑，按 4 格 pad 将相交区域融合为连通簇，每簇仅 1 次大 AABB 实体查询，`illuminatedThisTick` 去重后每只生物仅施加一次发光效果/刷新到期/变色同步/2 颗阵营粒子。
- **【荧光】动态光源网格融合**：`BallLightManager` 新增 `LIGHT_CELL_SIZE=3`、`LIGHT_HOLD_TICKS=4`、`MAX_LIGHT_UPDATES_PER_TICK=24`、`lightCellKey`、`shouldExpireLightCell`；`tickFluorescence` 改为按维度缓冲登记；`LevelTickEvent.Post` 按 3×3×3 粗网格共享 15 级光源，已有光源仅刷新活跃刻，失覆盖滞留 4 刻后回收，单维度单刻最多 24 次放置/拆除，所有 `setBlock` 使用 flag 2；发光扫描每 5 刻按区域聚类并去重，同批生物仅施加一次。
- **缓存与拖尾限频**：`BallIlluminate`/`BallLightManager` 提供 `clearRuntimeCaches` 并接入 `BallPhysicsCore.clearRuntimeCaches`；`redstoneTrailTick` 对 `isMultishotSide` 子球拖尾间隔由 2 刻降为 6 刻（主球仍为 2 刻）。
- **测试与部署**：新增 `BallLightClusterOptimizationTest` 覆盖聚类/并集、粗网格负坐标与过期判定、全部源码契约；离线全量 285 例通过；部署 `2.0.0.43.jar` 并移除 `2.0.0.42.jar`。

## 2.0.0.42 —— 球筒贴图方向调整（2026-12-24）

- 所有球筒、联装球筒与空爆球筒贴图已逆时针旋转 90°，炮口统一朝向物品栏左上（仅资源贴图调整，未改动 Java 源码）。

## 2.0.0.41 —— 词条联动与 MC 26.3 `damageCooldownTime` 全面修复（2026-12-24）

- **【尖啸】全面联动**：`BallPhysicsCore` 新增 `tryTriggerHellfireOnce(ServerLevel)` 跨包入口；`BallExtraTraits` 新增 `shouldTriggerAncientOnShriekHurt`、`shouldAvoidSameSideByKindness`、`isProtectedByKindness` 与 `shriekHurtWithTraits`，让尖啸路径/落点伤害接入【远古 N】【狱火 X】【唤魔】【电击 N】【熔融】【魔法】【敛财】【封印】【金光闪闪】【招蜂引蝶 N】【尖刺】；路径/落点每次仅首个触发实体允许生成类词条（`pathSpawnUsed/impactSpawnUsed`），粘附冲击波与虚影路径不额外生成实体，并在唤魔移除球后立即中止；尖啸三条生物循环补【善良】同阵营避友。
- **MC 26.3 无敌帧统一**：`shriekHurt` 改为返回 `boolean`，普通与末影龙部件分支在结算前后清零 `damageCooldownTime` 与 `invulnerableTime`（虚影通道同步保存/恢复龙冷却，普通虚影通道走 `hurtWithContext` 返回值）；`BallShockChain` 保存/清零/失败还原 `damageCooldownTime`；`AncientExecutionTracker` 补处决前清零并新增 `onAncientHit(level, ancientThreshold, killer, victim)` 重载；`MobBallSpecials` 改用 `BallWisdomHelper.isInInvulnerableFrame(victim)` 并在 `onDamagePost` 补接【远古 N】。
- **范围词条【善良】避友**：`BallThunder` 的 `release` 范围/单体伤害与 `collect` 候选过滤均跳过同阵营目标；`BallHeatHelper.triggerHellfireSplash` 对同阵营生物跳过热量注入。
- **【滚雪球】合并补齐**：`BallSnowballHelper` 新增 `hasMergeableSpecialTraits`、`mergeHellfire`、`mergeAncientThreshold`；`mergedProfile` 早退改用新判断（覆盖引雷/熔融/狱火/远古等），并合并狱火与远古阈值。
- **【粘附】三缺口修复**：`BallStickHelper` 命中支持 `EnderDragonPart`（原子龙部件清零冷却后还原速度并继续词条）、普通/虚影通道统一走各自无敌帧处理；【封印】补玩家安全门，【敛财】兼容无 LivingEntity 主人的发射器来源。
- **测试与部署**：新建 `BallTraitSynergyRegressionTest` 覆盖纯逻辑全分支与全部源码契约；离线全量 282 例通过；部署 `2.0.0.41.jar` 并移除 `2.0.0.40.jar`。

## 2.0.0.40 —— 修复【智慧】卡在怪碰撞箱内 0 伤害抽搐（2026-12-24）

- **统一可命中门控**：`BallPhysicsCore` 新增 `isPiercingIgnored(Entity)` 与 `canWisdomHitTarget(Entity)`（目标为 null、已在 `piercingIgnoreEntityIds` 或 `canHitEntity` 返回 false 时一律拒绝），并将 `markEntityHitCooldown` 改为包内可见；新增 `wisdomOverlapTicks` 并在 `clearWisdomOrbitState()`、`onHitEntity()` 清锁处归零。
- **全链路接入**：`BallWisdomHelper` 的 `tryWisdomLock`（怪物主人目标分支与主扫描）、`findHigherTierTarget`、`tickOrbit` 的 `switchTarget` 扫描、`steerLockedTarget` 开头有效性检查全部接入 `!ball.canWisdomHitTarget(...)`，避免锁定穿透免疫/不可命中的目标导致每刻 180° 抽搐且 0 伤害。
- **重叠脱离兜底**：`BallWisdomHelper` 新增 `WISDOM_OVERLAP_STALL_LIMIT=3`、`canWisdomLockCandidate`、`shouldReleaseOverlapStall`；`steerLockedTarget` 在制导转向前检测球与目标碰撞箱 `inflate(0.1)` 重叠，连续 3 刻仍重叠则释放锁、`markEntityHitCooldown(target)`、沿远离目标方向以不低于 0.6 的速度弹开并同步；离开重叠则重置计数；`releaseLock`、`lockOnto`、`launchOrbitStrike` 均清零重叠计数。
- **测试与部署**：`BallWisdomIFrameHoverTest` 新增 `canWisdomLockCandidate` 全分支、`shouldReleaseOverlapStall` 阈值与源码契约断言；离线全量 278 例通过；部署 `2.0.0.40.jar` 并移除旧 `2.0.0.39.jar`。

## 2.0.0.39 —— 【智慧】重锁再武装【尖啸】+ 空爆防钻方块 + 粒子清晰度优化（2026-12-24）

- **尖啸重武装**：`BallWisdomHelper` 新增 `WISDOM_SHRIEK_REARM_COOLDOWN_TICKS=4` 与纯函数 `canRearmShriekOnWisdomLock`；`lockOnto` 末尾及 `launchOrbitStrike` 的 free 分支末尾调用 `ball.tryRearmShriekFromWisdom`。`BallPhysicsCore` 新增 `wisdomShriekRearmCount`、`lastShriekTriggerTick` 与 `tryRearmShriekFromWisdom(ServerLevel)`：首次尖啸空放后记录触发刻并清除普通追踪锁，之后被【智慧】重新锁定/转向时在冷却与总次数（封顶 `profile().wisdom()`、含尖啸/非沉默/非展开/非粘附/非喷烟/非回归门禁）校验通过后重置 `shriekFired/shriekDone` 重新武装，避免一次放空永久退化。
- **空爆防钻方块**：`BallTubeLogic` 新增 `AIRBURST_WALL_MARGIN=0.35`、`AIRBURST_MIN_EXPAND_RADIUS=0.25` 与 `clampedAirburstRadius`；`triggerAirburst` 对每个子球方向用 `ClipContext` 探测到方块距离，按墙面安全余量钳制正十二面体展开半径（极近墙保底 0.25 格）；`tick()` 的 `RELEASE` 分支落位前加入 `noCollision` 自由空气兜底（沿 `-releaseDir` 最多退 4 步、每步 0.35 格，仍碰撞回退 `airburstStageOrigin`），防止解除沉默瞬间卡入方块导致尖啸 0 格截断。
- **粒子与测距**：`BallExtraTraits.shriekSegment` 的 `multishotSide` 短段音波粒子密度改为 `Math.max(3, (int) (from.distanceTo(end) / 1.5D))`；`BallWisdomHelper.findShriekWisdomTarget` 统一使用 `candidate.getBoundingBox().getCenter()` 作为测距中心（`isShriekCandidateInRange(point, candCenter, wisdomRadius)` 与距离排序一致）。
- **测试与部署**：`BallShriekWisdomRefractTest` 新增 `canRearmShriekOnWisdomLock` 全分支及源码契约；`BallTubeTest` 新增 `clampedAirburstRadius` 无墙/靠墙/极近保底断言与源码契约；离线全量 276 例通过；部署 `2.0.0.39.jar` 并移除 `2.0.0.38.jar`。

## 2.0.0.38 —— 空爆子球三阶段改造：沉默展开正十二面体 → 顶点停顿 → 原速齐射（2026-12-24）

- **正十二面体几何与阶段纯逻辑**：`BallTubeLogic` 新增 `dodecahedronCircumradius(edgeLength)`（R = a·√3·φ/2，a=2 时约 2.8025 格，20 个顶点恰好 30 条棱长 2.0）、`AirburstStagePhase{EXPANDING,PAUSING,RELEASE}`、`AirburstStageStep` 与 `computeAirburstStageStep`（匀速直线到顶点 → 顶点精确停顿 → RELEASE）。
- **配置**：`Config.ball_tube` 新增 `airburstDodecahedronEdgeLength=2.0`（0.5..16.0）、`airburstExpandTicks=8`（1..100）、`airburstPauseTicks=6`（0..100）及 getter。
- **核心状态机**：`BallPhysicsCore` 新增同步字段 `DATA_AIRBURST_STAGING` 与 `isAirburstStaging/setAirburstStaging`、服务端阶段字段（origin/dir/speed/radius/ticks/expand/pause）与 `startAirburstStaging`；`triggerAirburst` 改为让每颗子球从母球位置沿分配方向启动沉默展开（保留 `multishotSide`、初始耐久及全部属性继承）。
- **tick 三阶段**：紧接 replay 检查后先驱动空爆阶段——客户端按同步速度推进位置并保持无重力/无碰撞；服务端逐刻按 `computeAirburstStageStep` 展开、顶点停顿，RELEASE 时解除沉默/恢复物理重力、清空阶段字段并调用 `shoot` 原速齐射，本刻穿透执行常规 tick 让【尖啸】/【智慧】等词条正常爆发。
- **全链路沉默防护**：`canHitEntity`（自身与对方）、`hitTargetOrDeflectSelf`、`onHit`、`onHitEntity`、`collideWithNearbyBalls`、`canEnterSettledState`、`getAirDrag` 均对 staging 状态生效；实体 NBT 持久化 `rc_airburst_staging` 及 origin/dir/speed/radius/ticks/expand/pause，读档缺 origin/dir 时安全解除沉默。
- **测试与部署**：`BallTubeTest` 新增正十二面体顶点/30 棱几何验证、三阶段步进（8 刻展开 + 6 刻停顿 + RELEASE）与源码契约断言；离线全量 273 例通过；部署 `2.0.0.38.jar` 并移除旧 `2.0.0.37.jar`。

## 2.0.0.37 —— 【尖啸】未被阻挡时射程上限调整为 64 格（2026-12-24）

- `Config.shriek.maxRange` 默认值由 `256.0` 改为 `64.0`（保持可配置范围 `8.0..4096.0`）；`BallExtraTraits.SHRIEK_MAX_RANGE` 常量及注释同步为 `64.0D`，并更新 `FlailHeadEntity` 相关说明，明确未被方块阻挡时沿射线最多 64 格收尾，撞墙仍按实际碰撞点结算与反射。
- 同步测试客户端旧配置 `rotation_craft-startup.toml` 的 `maxRange = 256.0 → 64.0`，避免 NeoForge 保留旧值覆盖新默认值。
- `BallShriekWisdomRefractTest` 增加默认 64 格断言；离线全量 270 例通过。

## 2.0.0.36 —— 修复【尖啸】+【智慧】追踪与折射失效（2026-12-24）

- **远距候选与视线**：`BallWisdomHelper` 新增纯函数 `isShriekCandidateInRange`（严格以当前射线点 `point` 为圆心判断智慧半径）与 `findShriekWisdomTarget`，移除原 `steerToward` 的 64 格发射点距离门，补上从当前射线点到候选包围盒中心的方块视线 `ClipContext` 检测（仅 MISS 可选），保留排除集与 `isBetterCandidate` 优先级排序；`steerToward` 直接委托 `findShriekWisdomTarget` 并返回指向目标胸口中心的单位向量。
- **统一接口**：`BallPhysicsCore` 新增 `public int getWisdomRemainingForShriek()`（未初始化 -1 按 profile 智慧次数计算，最低 0），供尖啸读取本趟智慧折射额度。
- **撞墙反射顺序**：`BallExtraTraits` 新增 `computeShriekPostBounceDir(incomingDir, faceNormal, steeredDir)` 与 `projectOntoSegment`；撞墙时先按入射方向做镜面反射得到离墙起点，再以 `steerPathWithExclude` 判断追踪方向，只有追踪方向确实朝向墙外（dot > 0.05）才采用，否则回退镜面反射，修复先转向后反射导致射回地下/墙内的问题。
- **空中追踪与连锁折射**：重构 `shriek()` 射线循环，维护 `shriekVisited`、`wisdomRefractLeft`、`wisdomRefractTotal = max(SHRIEK_WISDOM_MIN_SEGMENTS, getWisdomRemainingForShriek())`、`maxSteps = maxBounces + total*2 + 2`，每步先检索智慧：
  - 分支 A：当前射线点半径内有未访问目标则直接朝目标胸口夹取并折跃命中、记入 visited、扣折射额度；未撞墙且仍有射程与穿透额度时消耗穿透并推进到目标中心继续连锁下一只；
  - 分支 B：沿当前段胶囊扫描中途进入智慧半径的目标（`projectOntoSegment` 取最小 t、垂直距离 ≤ wisdomRadius、拐点到目标无遮挡），段截断到拐点并以 `triggerImpact=false` 只铺音波路径与路径伤害，下一轮由分支 A 折向贯穿，实现怪群间连锁折射。
- **空中不误爆**：`shriekSegment` 新增 `triggerImpact` 参数，仅 true 时结算落点 10 格范围伤害、debuff、`WARDEN_SONIC_BOOM` 音效与 `shriekBurst` 球壳粒子；空中折射拐点传 false。
- **测试与部署**：新建 `BallShriekWisdomRefractTest` 覆盖反射方向优先级、投影、远距候选范围与源码契约；离线全量 270 例通过；部署 `2.0.0.36.jar` 并移除 `2.0.0.35.jar`。

## 2.0.0.35 —— 粘附、尖刺与逆流虚影独立无敌帧同步适配 MC 26.3 `damageCooldownTime`（2026-12-24）

- **全仓补齐**：同步修复 4 处仍仅操作旧 `Entity#invulnerableTime` 的无敌帧逻辑，全面兼容 MC 26.3 `LivingEntity#damageCooldownTime`：
  - `BallStickHelper.stickStrikeInner`：伤害前同步清零 `living.damageCooldownTime = 0`。
  - `BallStickDamageGuard.onIncomingDamage`：伤害前同步清零 `event.getEntity().damageCooldownTime = 0`。
  - `DripstoneShard`：判断 `living.damageCooldownTime > 0 || living.getInvulnerableTime() > 0`，并保存/清零/失败恢复 `damageCooldownTime`。
  - `PhantomIFrameTracker.hurtWithIndependentIFrames`：在 `try/finally` 前后同步保存/清零/恢复 `target.damageCooldownTime`。
- **测试**：`BallWisdomIFrameHoverTest` 新增 `mc263DamageCooldownContracts` 覆盖上述 4 处源码契约。

## 2.0.0.34 —— 修复 MC 26.3 无敌帧字段迁移导致【智慧】球壳环绕第 0 刻退出的致命问题（2026-12-24）

- **根因定位**：反编译 MC 26.3 `LivingEntity` 字节码确认，原版受伤无敌帧已从 `Entity#invulnerableTime` 迁移至 `LivingEntity#damageCooldownTime`（受伤时置 `20`，`> 10` 拦截伤害）；`Entity#getInvulnerableTime()` 受伤后恒为 `0`，导致 `BallWisdomHelper.tickOrbit` 在进入环绕的第 0 刻就误判无敌帧已结束、立刻退出环绕重击，`BallPhysicsCore.onHitEntity` 的 `targetWasInIFrame` 也恒为 `false`。
- **修复**：`BallWisdomHelper` 新增 `effectiveInvulnerableTicks(damageCooldownTime, entityInvulnerableTime)`、`invulnerableTicksOf(LivingEntity)` 与 `isInInvulnerableFrame(LivingEntity)`，统一取 `Math.max(entity.damageCooldownTime, entity.getInvulnerableTime())`；`BallPhysicsCore.onHitEntity` 改调 `BallWisdomHelper.isInInvulnerableFrame(iFrameCheck)`。
- **测试**：`BallWisdomIFrameHoverTest` 补充 `effectiveInvulnerableTicks` 与 `damageCooldownTime` 源码契约断言。

## 2.0.0.33 —— 【智慧】球壳环绕 3D 散开、丝滑步进与防擦地精修（2026-12-24）

- **平射叉积散开修复**：`BallWisdomHelper.computeOrbitAxis(rel, bounce, seed)` 在叉积退化或接近纯水平（`|cross.normalize().y| < 0.15`）时统一启用 `seed`（黄金角方位角 + 6.3°~18° 倾角 + 奇偶正反旋向）散开，并把最大轨道倾角从 25° 收紧到 18°（`MIN_ORBIT_AXIS_Y=cos(18°)`），彻底避免多球平射时挤在同一条擦地平面。
- **丝滑角步进与防擦地钳位**：新增 `ORBIT_MAX_THETA_PER_TICK=0.135π`（约 24.3°/刻）、`ORBIT_MIN_THETA_PER_TICK=0.18`（约 10.3°/刻），`computeOrbitNextPos` 新增 6 参重载支持 `minY` 底部安全高度钳位（保持 3D 球壳半径严格等于 2.0）；`tickOrbit` 传入 `target.getY() + 0.35D`，并在目标失效/死亡/卸载时同步清理 `clearOrbitStrikeReservation`。
- **环绕免除空气阻力**：`BallPhysicsCore.getAirDrag()` 对 `this.isWisdomOrbiting()` 返回 `1.0F`，消除原版 `applyInertia()` 的 `0.99` 减速导致的客户端/服务端位置偏移与微抖。
- **测试**：更新 `BallWisdomIFrameHoverTest`（18° 倾角、6 个不同 `seed` 的平射轴互不相同、丝滑角速度区间、`minY` 钳位恒定 2.0 半径、近距平滑扩张与新源码契约）。

## 2.0.0.32 —— 【智慧】多球环绕随机轮流突袭 + 3D 散开 + 防互撞（2026-12-24）

- **单目标随机轮流突袭**：`BallWisdomHelper` 新增 `ORBIT_STRIKE_RESERVATION_TICKS=10`、`WISDOM_ORBIT_MAX_TICKS=240`、`selectRandomOrbitStrikerIndex`、`isOrbitStrikerReservationActive` 与按维度隔离的 `ORBIT_STRIKE_RESERVATIONS`（WeakHashMap）预约表；`tickOrbit` 保留 2 格内其他目标转火为最优先，在目标无敌帧结束时从当前环绕该目标的候选球中随机仅派 1 颗 `launchOrbitStrike` 俯冲，其余继续留在 2 格球壳等待下一轮，突袭预约 10 刻内防止重复派球。
- **3D 立体散开**：`computeOrbitAxis` 新增 `seed` 三参重载（两参兼容委托 seed 0），共线退化时按实体 ID 生成倾角约 6°~25°、正反旋向交替的分散轴；`enterOrbit` 使用 `ball.getId()` 计算轴，避免多球同向齐射叠成一颗。
- **禁止环绕球互撞**：`BallPhysicsCore.canHitEntity` 对 `BallPhysicsCore` 分支增加 `this.isWisdomOrbiting() || otherBall.isWisdomOrbiting()` 直接屏蔽；`ballTickPost` 在环绕时跳过 `collideBallsTick()`；`collideWithNearbyBalls` 遍历其他球时跳过任一方处于环绕态的碰撞。
- **命中清理预约**：`onHitEntity` 在 `hurt == true` 且命中 `LivingEntity victim` 时调用 `BallWisdomHelper.clearOrbitStrikeReservation(serverLevel, victim.getUUID())`，让后续目标未被命中时不再被残留预约阻塞。
- **测试**：`BallWisdomIFrameHoverTest` 新增随机索引边界、预约有效期、三参轴分散/正反旋向与源码契约断言；全量 265 例通过。

## 2.0.0.31 —— 修复【智慧】半径 2 格球壳环绕未生效（2026-12-24）

- **智慧次数懒初始化**：`BallPhysicsCore` 新增 `ensureWisdomUsesInitialized()`，在 `rollTraitsOnce()`、`onHitEntity()` 伤害/环绕判定前及 `ballTickPost()` 初始化位置调用；修复首次直击时 `wisdomUsesLeft == -1` 导致 `shouldEnterOrbitAfterHit` 的“仍可追踪”判定恒为 false、无法进入环绕及影响发光倍率的问题。
- **环绕轴倾角钳制**：`BallWisdomHelper.computeOrbitAxis` 在叉积退化时直接返回竖直轴 `(0,1,0)`；并对一般轴把 `|y|` 钳制到 `MIN_ORBIT_AXIS_Y=cos(25°)` 以上，确保轨道平面相对水平面倾角 ≤25°、半径 2 格最低点仅低于目标中心约 0.845 格，杜绝钻地。
- **球壳步进平滑**：`computeOrbitNextPos` 增加径向平滑扩张（`curDist + max(speed, 0.85)` 渐进到半径，最多 1~2 步）并把单刻角步进钳制到 `0.12..0.24π`，保留原始弹开速度存储于 `wisdomOrbitSpeed`，修复无敌帧窗口内大折线/径向瞬移。
- **环绕方块保护与客户端同步**：新增同步字段 `DATA_WISDOM_ORBIT_TARGET_ID`（默认 -1）及 `get/setWisdomOrbitTargetEntityId`、`isWisdomOrbiting`，在 `clearWisdomOrbitState`/`enterOrbit`/`clearOrbit` 维护双端 ID；`shouldIgnoreOrbitCenterCollision` 同时匹配服务端 UUID 与客户端同步 ID；`onHit` BLOCK 分支在 `isSettled()` 之后保护环绕态（翻转环绕轴、安全退墙、清速后 `return`，不触发 bounceOff/扣耐久）；`canEnterSettledState()` 对环绕态返回 false；`ModEntities.BALL` 的 `updateInterval(10)` 改为 `2`。
- **测试**：更新 `BallWisdomIFrameHoverTest`（轴倾角 ≤25°、球壳 2.0 多步稳定、高速单步 ≤0.25π、近距 0.4 格 1~2 步扩张、源码契约）；全量 261 例通过。

## 2.0.0.30 —— 【智慧】升级为「半径 2 格 3D 球壳轨道环绕」机制（2026-12-24）

- **Config.wisdom**：新增 `orbitRadius`（默认 `2.0`，范围 0.5..8.0）与 `orbitSwitchRadius`（默认 `2.0`，范围 0.5..10.0）及 getter `wisdomOrbitRadius()` / `wisdomOrbitSwitchRadius()`。
- **BallPhysicsCore**：新增球壳环绕状态字段 `wisdomOrbitTargetId / wisdomOrbitSpeed / wisdomOrbitAxis / wisdomOrbitTicks / wisdomOrbitFreeReattack / pendingWisdomOrbitTarget / pendingWisdomOrbitFreeReattack`，在 `setSettled(true)` 与 `resetThrowTraitFlags()` 清零；新增 `clearEntityRehitCooldown(Entity)`；三处碰撞门由 2.0.0.29 的无敌帧拦截改为 `shouldIgnoreOrbitCenterCollision`（仅环绕态屏蔽环绕中心，非环绕态正常撞击原版无敌帧高伤叠加）。
- **命中结算**：`onHitEntity` 记录 `targetWasInIFrame`，发光目标倍率延后清零（仅 `hurt == true` 才清 `wisdomUsesLeft/wisdomTargetGlowing`，否则恢复 `wisdomHitMultiplier=1`），命中后按 `shouldEnterOrbitAfterHit` 登记环绕目标（`hurt` 且仍可追踪，或 `!hurt && iFrame` 免费再攻）；反弹路径在 `bounceBack()` 取得真实速度后调用 `enterOrbit`，`friendlyBounced` / 穿透继续 / 破碎分支清空 pending。
- **BallWisdomHelper**：撤除 2.0.0.29 在 `lockOnto` / `steerLockedTarget` 的无敌帧提前 return；新增 `shouldEnterOrbitAfterHit`、`shouldIgnoreOrbitCenterCollision`、`computeOrbitAxis`、`computeOrbitNextPos`、`enterOrbit`、`tickOrbit`、`clearOrbit`；环绕半径 2 格、保留弹开速度且无重力，2 格内近距转火（排除中心/主人/载具/无敌帧/冷却并检查遮挡），无敌帧结束退出环绕并清防粘连冷却后以不低于原速再次锁定攻击（免费再攻分支不额外扣次数）；`stillTracking` 纳入环绕目标。
- **测试与配置**：`BallWisdomIFrameHoverTest` 更新为 2.0.0.30（纯函数分支、球壳半径与步进、源码契约）；全量 261 例通过。测试客户端 TOML 本版无新增配置项需同步。

## 2.0.0.29 —— 优化【智慧】：锁定目标处于无敌帧时保持无重力惯性漂浮、免碰撞伤害（2026-12-24）

- `BallWisdomHelper` 新增纯函数 `isInInvulnerableFrame(int)`（`invulnerableTime > 10`）与 `shouldBlockHitOnLockedIFrame(hasWisdom, isLockedTarget, targetInIFrame, isPhantomReplay)`，以及实体判定 `shouldIgnoreLockedIFrameCollision(ball, target)`（仅带【智慧】、锁定同一目标、目标处于无敌帧且非虚影回放时生效）。
- `BallPhysicsCore` 在 `canHitEntity`、`onHit`（实体碰撞）、`onHitEntity` 三处碰撞入口接入该护栏：无敌帧期间碰撞零伤害、不反弹、不扣耐久、不消耗发光倍率、不解除锁定。
- `lockOnto`：完成锁定记录与成就后，若目标处于无敌帧且非虚影回放，仅开启并保持 `setNoGravity(true)` 后直接 return，不清零/不改速度；`steerLockedTarget`：通过全部存活/加载/视线/超时校验后、转向计算前插入同样的无敌帧分支，仅 `setNoGravity(true)`、`wisdomNoTargetTicks=0`、`wisdomHitGrace=max(...,2)` 后 return，保持无重力惯性漂浮；无敌帧结束后恢复原有制导。转向时若球心与目标胸口 `aim` 几乎重合（`direction.lengthSqr() <= 1e-6`），用兜底单位方向 `(0,-1,0) * speed` 并 `needsSync=true` 确保立刻恢复命中。
- 新建 `BallWisdomIFrameHoverTest`：覆盖无敌帧阈值 11..20/0..10、`shouldBlockHitOnLockedIFrame` 全分支，以及三处碰撞入口、`lockOnto`/`steerLockedTarget` 无敌帧分支无 `Vec3.ZERO` 的源码契约；全量 258 例通过。

## 2.0.0.28 —— 修复联装/空爆球筒发射回响球丢失本体 + 空爆与尖啸协同 + 退墙 bug 修复（2026-12-24）

- **强加载票据与配额**：`BallPhysicsCore` 强加载票据申请改为 `this.returnToOwner && !this.multishotSide`，禁止多重射击/空爆的侧翼分身抢占玩家配额；`Config` 默认 `maxForcedChunksPerPlayer=12`、`maxForcedChunksPerLevel=64`。
- **尖啸射线模拟距离护栏**：`BallExtraTraits.clipToLoadedOnly` 沿途优先要求 `level.isPositionEntityTicking(p)`，起始 16 格内退回 `level.isLoaded(p)` 防误截，避免回响球尖啸把本体送入边缘休眠区块导致丢失。
- **空爆与【尖啸】/【忠诚】协同**：常规空气爆检测增加 `!homingBack && !shriekDone` 防回归途中误爆；`ballTickPre` 尖啸门禁增加 `!airburstSilenced`；尖啸算完 `shriekDone=true` 后若仍处于 `airburstArmed` 且未沉默/未移除/未粘附则立即在落点调用 `triggerAirburst`；`triggerAirburst` 非销毁分支清理 `homingBack=false`、`noPhysics=false`、`setNoGravity(false)`，保留扣除 20 耐久后的剩余耐久供【忠诚】/【空气动力球】沉默本体正常回收。
- **分身回响球粒子降载**：`shriekSegment` 对 `isMultishotSide` 球将 SONIC_BOOM 粒子间隔放宽为每约 2.5 格一颗；`shriekBurst` 新增 `lightweight` 重载，分身球 `points=8`、普通球保持 24；伤害/击飞/效果逻辑不变。
- **退墙修复**：`resolveSafeContactPos` 去掉 `noCollision` 的错误取反，改为返回第一个真正无碰撞的安全候选点。
- **测试与配置**：`BallTubeTest` 新增 2.0.0.28 源码防线断言；全量 255 例通过；同步更新测试客户端 `rotation_craft-startup.toml` 的 `maxForcedChunksPerPlayer=12`、`maxForcedChunksPerLevel=64`。

## 2.0.0.27 —— 空爆延时改为 1 秒 + 同步测试客户端旧配置（2026-12-24）

- `Config.ball_tube.airburstFuseTicks` 默认值由 `80`（4 秒）改为 `20`（1 秒）；`BallTubeTest` 增加默认值 20 的源码断言，并确认 `spreadDegrees` 默认 `10.0D`。
- 同步测试客户端旧配置 `D:\Minecraft\.minecraft\versions\26.3-NeoForge测试\config\rotation_craft-startup.toml`：`spreadDegrees = 15.0 → 10.0`、`airburstFuseTicks = 80 → 20`，防止 NeoForge 保留旧值覆盖新默认值。
- 全量 254 例测试通过。

## 2.0.0.26 —— 空爆子球初速调整为 1 倍基础初速（2026-12-24）

- `Config.ball_tube` 新增 `airburstChildVelocityMultiplier`（double，默认 `1.0`，范围 `0.1..20.0`，注释「空爆子球相对球基础物理初速的倍率」）及 getter `airburstChildVelocityMultiplier()`。
- `BallTubeItem`：母球出膛速度保持 `物理初速 × ballTubeVelocityMultiplier(3.0) × 极速倍率`；空爆子球 `armAirburst` 的重发射初速改为独立按 `profile.physicalVelocity() × airburstChildVelocityMultiplier(1.0) × swiftnessMul` 计算，不再沿用母球的 3 倍初速。
- `BallTubeTest` 补充断言：Config 存在该配置项且默认 `1.0D`；`BallTubeItem` 使用 `Config.airburstChildVelocityMultiplier()` 传入 `armAirburst(ball.getToughness(), airburstChildSpeed)` 且母球仍用 `Config.ballTubeVelocityMultiplier()`；全量 254 例通过。

## 2.0.0.25 —— 移除十一联装、偏转角改回 10°、修复联装配方拴绳漏判 + 新增「空爆球筒」系列（1/3/5/7/9 联装）（2026-12-24）

- **部分 A**：移除 `ball_tube_11` 的物品注册、物品/模型/配方 JSON、附魔标签、创造页与中英文本地化（对应 png 已由美术侧删除）；`Config.ball_tube.spreadDegrees` 默认改回 `10.0`；`BallTubeUpgradeRecipe` 修复 3×2 中 5 号拴绳格 `ry==0&&rx==1` 被误判为空导致联装无法匹配的 bug，并新增 `side` 字段（Codec/StreamCodec）复用同一序列化器支持普通/空爆两套联装配方；现有 4 份普通联装 JSON 补 `"side":"rotation_craft:ball_tube"`；JEI 扩展改为按 `side()/center()/result()` 动态渲染。
- **空爆球筒**：新增 5 件物品 `airburst_ball_tube / _3 / _5 / _7 / _9`（`new BallTubeItem(props..., barrels, true)`，不可堆叠、800 耐久、铁锭修复、UseEffects 免减速），`BATTLE` 创造页按 1/3/5/7/9 展示；`Config.ball_tube` 新增 `airburstChargeCapMultiplier=4`、`airburstChargeCostMultiplier=20`、`airburstFuseTicks=80`、`airburstProximityRadius=3.0`、`airburstToughnessCost=20`。
- **空爆逻辑**：`BallTubeItem` 扩展 `airburst` 字段/三参构造/isAirburst；装药上限 `base*4`（1/3/5/7/9 默认 4096/12288/20480/28672/36864）、单球消耗 `×20` 且仍吃【轻盈】；Tooltip 保持单行装药；空爆球筒生成 `BallPhysicsCore`（含多重射击侧翼球）时调用 `armAirburst(ball.getToughness(), baseSpeed)`（baseSpeed = 物理初速×3×极速），普通球筒不调用。`BallTubeLogic` 新增正二十面体 20 面心单位方向（8 立方顶点 + 12 矩形方向、中心对称）、`AirburstPlan`、`computeAirburstPlan`、`pickAirburstDirections`、`maxCharge`/4 参 `ballWeightCost`。
- **母球空爆机制（BallPhysicsCore）**：持久化字段 `rc_airburst_{armed,silenced,ticks,init_tough,speed}`；`armAirburst`；服务端 tick 引信计数（80 刻）与 3 格近炸扫描（排除主人/旁观/死亡）触发 `triggerAirburst`：按计划生成 1~20 颗 `BallProjectile` 分身子球（`setMultishotSide(true)`、不二次空爆、耐久≤初始、继承伤害/重量/弹性/强弩倍率/穿透/弩源、沿 20 面心方向以 3 倍初速 `shoot` 并加入世界），播放 `BALL_AIRBURST` 音效；永久坚固母球不扣耐久，普通母球扣 20 点（余 0 则 `discard()` 静默销毁，否则清速准备下落进入静止）；`airburstSilenced` 母球在 `canHitEntity`/`onHitEntity`/`onHit`/`consumeDurability`/`burst` 全线拦截（方块碰撞归零速度、不结算伤害/词条/掉落）。
- **资源**：`ModSounds.BALL_AIRBURST` + sounds.json `ball_airburst`（4 条 explode 音量 0.2）；空爆单管 shaped 配方（`I I / ICI / IDI`，C=iron_chain、D=dispenser）与 4 份 airburst 联装升级配方（side=airburst_ball_tube）；3 份附魔标签覆盖普通5件+空爆5件并清除 11 联装；20 份物品/模型 JSON；zh_cn/en_us 增加 5 个空爆名称与 `ball_airburst` 字幕；未改动任何 PNG。
- **测试**：`BallTubeTest` 更新为 10° 角度期望、断言 `ball_tube_11` 彻底清除、验证 `side/center/result` 配方与 5 号拴绳槽修复、空爆 4× 上限/20× 消耗（含轻盈）、正二十面体 20 方向、`computeAirburstPlan` 全分支、`pickAirburstDirections` 无放回，以及 10 贴图/20 模型/10 配方/音效/标签/本地化资源完整性；全量 254 例通过。

## 2.0.0.24 —— 头皮屑收尾清理 + 新武器系列「球筒」与「x 联装球筒（3/5/7/9/11）」（2026-12-24）

- **部分 A 头皮屑收尾**：`BallPhysicsCore.canHitEntity` 对球目标同时跳过 `isDandruffSpraying() || isStickActive()`；彻底移除死字段 `dandruffStickEndTick` 与全部引用，`tryAnchorStickSmoke` 仅保留 `shouldLaunchStickSmoke(dandruffStickStacks, isDandruffSpraying, isPhantomReplay)` 主路径（不满足直接 false）；`BallExtraTraits.shriek` 路径扫描同时过滤正在喷烟/正在粘附的球；`BallStickHelper.stickStrikeInner` 唤魔窃取成功时按 `FLAG_DANDRUFF` 释放攒层并 `startStickSpray` 一次性喷烟；`BasaltSmokeManager` 删除已无调用的 `onStick`、`shouldAnchorStickSmoke`、`syncEmitterPos`，`sprayCountForBurst` 注释修正为最多 120；基础烟幕半径 7~11 保持正常随机。
- **部分 B 球筒系列**：`ModComponents` 新增 `ball_tube_charge`（Codec.INT + VAR_INT）；`ModItems` 注册 `ball_tube / _3 / _5 / _7 / _9 / _11`（均 `stacksTo(1).durability(800).enchantable(1).repairable(IRON_INGOT)`，显式 `UseEffects(true,true,1.0)` 免拉弓减速）；`ModCreativeTabs.BATTLE` 按 1/3/5/7/9/11 展示；`Config` 新增 `ball_tube` 节（chargePerGunpowder=64、maxChargePerBarrel=1024、velocityMultiplier=3.0、cooldownTicks=10、spreadDegrees=15）。
- **BallTubeLogic**（纯逻辑）：火药一次灌满（缺口向上取整）、轻盈重量消耗、15° 中心优先/偶数右偏/多重射击最外侧±不重叠角度表、绕 up 右手旋转 3D 方向（正交化保证任意俯仰精确夹角）、CD 乘算下限 1、联装加权平均耐久。
- **BallTubeItem**：背包火药右键一次灌满 + `BUNDLE_INSERT` 音效（满药拦截）；单行装药 tooltip；右键即射（无上膛）：生存逐颗按重量校验装药，从副手球/球堆与收纳袋选中弹药补齐（不足即停、不白扣弹），写回装药、扣 1 耐久（走 `hurtAndBreak` 吃耐久附魔）、播放 `ModSounds.BALL_TUBE_FIRE`、施加乘算冷却与统计；创造不耗球/药/耐久齐射 `barrels` 颗；出膛位置前推 0.15，多重射击追加最外侧 2 颗 `isMultishotSide=true` 分身球（以第 1 颗真球副本为模板，发成就/不回收/落定碎/正常词条）；初速 = 球物理初速 × 3 × 极速，多发射击分身正确的强弩倍率不重复乘；【诸葛连弩】时 `startUsingItem` + `onUseTick` 冷却结束自动连发，弹药/火药耗尽 stopUsingItem。
- **联动**：`BallAmmo` 新增 5 参 `createProjectile(..., forceMultishotSide)`（4 参委托 `claimSideProjectile()` 零破坏）；`BallAmmoAutoLoader` 新增 `isBallLauncher` 放行球筒自动供弹与切走回收（`CrossbowItem.isCharged` 仅弩判定，LivingGetProjectileEvent 仅弩）；`BallPouchHud` 识别球筒显示弹药 HUD。
- **资源**：`ModSounds.BALL_TUBE_FIRE` + sounds.json 4 条 explode 音量 0.2；单管 shaped 配方 + 5 份 `BallTubeUpgradeRecipe` 自定义升级配方（3×2 摆法、耐久加权均值、装药求和封顶、复制中心附魔/修理成本）+ JEI `ICraftingCategoryExtension` 展示；`enchantable/crossbow`（新建）、`durability`、`vanishing` 全 6 件；12 份物品/模型 JSON；zh_cn/en_us 全部名称、tooltip、字幕；未改动任何 PNG。
- **测试**：新建 `BallTubeTest` 覆盖灌装/重量/角度/3D旋转/CD/耐久/资源标签完整性；`NetherSmokeAndGlowTest` 清理旧断言并加 2.0.0.24 部分 A 防线校验；全量 251 例通过。

## 2.0.0.23 —— 根治 super.tick() 触发 beginStick 后同刻掉进 ballTickPost() 误判落定截胡【粘附】（2026-12-24）

- **P0 根因修复**：`BallPhysicsCore.tick()` 在 `super.tick()` 后立即检查 `BasaltSmokeManager.shouldSkipPostTick(stickActive, isDandruffSpraying, isRemoved)`，任一为真即 return，不再让同刻刚 `beginStick()` 清零速度的球被 `ballTickPost()` 误判落定截胡；尖啸 `shriekExtraSteps` 多步循环同样在循环头与每次 `super.tick()` 后加拦截；`ballTickPost()` 入口再双保险拦截。
- **同类防线补齐**：`enterSettledState` 顶部 `if (this.stickActive) return;`；`tickNoGravityStall` 的 `hovering` 补 `&& !this.stickActive && !this.isDandruffSpraying()`；`collideWithNearbyBalls` 入口跳过 `stickActive`、遍历跳过 `other.isStickActive()`（与既有喷烟保护并列）；`BallExtraTraits.shriek` 路径实体扫描过滤正在喷烟球与同射手 5 刻内齐射球（`sameVolleyGraceBlocksHit`），防尖啸+粘附多重射击出膛即粘兄弟球。
- **BasaltSmokeManager**：新增纯函数 `shouldSkipPostTick`；`startStickSpray` 重排为先用 `SmokeCloud` + 循环 `applyStickBoost` 算出最终增强半径/强度，再播音效、执行云团上限淘汰、以最终大半径 `deflectCloud` 推旧云并发 `BasaltSmokePushPayload`，最后加入列表。
- **测试**：`NetherSmokeAndGlowTest` 新增 `skipPostTickAndP0Defenses`（8 种组合真值表、三处 shouldSkipPostTick 防线、enterSettled/悬空/碰撞/尖啸扫描源码校验、startStickSpray 顺序校验）；全量 243 例通过。

## 2.0.0.22 —— 修复多重射击齐射内讧导致烟幕大小不一 + 彻底拆清【粘附】→【头皮屑】两段式（2026-12-24）

- **齐射保护**：`ProjectileDamageLogic` 新增 `SAME_VOLLEY_GRACE_TICKS=5` 与 `sameVolleyGraceBlocksHit(selfTickCount, otherTickCount, sameOwner)`；同射手刚出膛齐射球前 5 刻互免碰撞/粘附，异射手/超时正常运行；`BallPhysicsCore.canHitEntity` 与 `collideWithNearbyBalls` 均接入该保护，并禁止命中/碰撞正在 `isDandruffSpraying()` 的球（自身喷射时 `collideWithNearbyBalls` 直接返回）。
- **两段式拆分**：`BallStickHelper.stickStrikeInner` 的【头皮屑】分支改为纯攒层 `ball.dandruffTriggered=true; ball.dandruffStickStacks++;`（不再提前 `onStick` 开喷）；`BallPhysicsCore` 新增 `dandruffStickStacks` 字段并在重置/喷射结束清零；`tryAnchorStickSmoke` 优先检查 `BasaltSmokeManager.shouldLaunchStickSmoke`，粘附彻底结束后以攒层数调用 `startStickSpray` 一次性从锚点喷满 5 秒，再置喷射态/锚点/结束刻并按需 pendingBurst；保留外部 `dandruffStickEndTick` 兜底兼容。
- **BasaltSmokeManager**：新增 `shouldLaunchStickSmoke(stickStacks, alreadySpraying, phantomReplay)` 与 `startStickSpray(level, anchorPos, owner, sourceBallId, stacks)`（按 stacks 循环 `applyStickBoost`）；`onStick` 等既有签名保留。
- **onHit 兜底**：`onHit` 顶部喷射早退后立即 `rollTraitsOnce()`（服务端），确保贴脸或第 0 刻碰撞时 `stickTriggered`/`FIRED_TRAITS` 已就绪。
- **测试**：`NetherSmokeAndGlowTest` 新增 `sameVolleyGraceAndStickStacks`（齐射 5 刻边界、异射手、shouldLaunchStickSmoke 各分支、源码接线）并更新旧 onStick 断言；全量 242 例通过。

## 2.0.0.21 —— 统一【粘附】+【头皮屑】触发顺序（方案 A）（2026-12-23）

- **方案 A 顺序**：首次碰撞先进入【粘附】（0.5 秒等待 → 逐刻判定并叠加烟幕），记录云团权威 `sprayEndTick` 到 `dandruffStickEndTick`；粘附结束（次数用完/目标消失/耐久耗尽）时若本趟叠过烟且未到期，球就地锚定（零速度、无重力、不可拾取、同步云团原点）把剩余烟幕喷完；喷完若需破碎（耐久耗尽/多重射击子球/`shatterOnSettle`）再真正 `burst()`，否则粘附沉默球轻弹恢复重力落地；0.5 秒等待内目标消失则 `stickSilenced=true`，此后 `enterSettledState`/`burst` 的普通【头皮屑】4 参判定恒 false 不再复活触发。
- **BasaltSmokeManager**：`shouldStartDandruffSpray` 保留 3 参并委托新增 4 参（含 `stickSilenced`）；新增 `shouldAnchorStickSmoke`、`shouldDetachAfterSpray`、`syncEmitterPos`；`onStick` 改为返回 `SmokeCloud`。
- **BallStickHelper**：从 `detachFromStick` 抽出 `finishStickForSmokeAnchor` 与 `applyStickDetachImpulse`；`detachFromStick` 顶部优先 `tryAnchorStickSmoke`；`stickTick` 扣耐久后增加 `ball.isDandruffSpraying()` 早退；`stickStrikeInner` 头皮屑分支记录 `max(dandruffStickEndTick, cloud.sprayEndTick)`；保留荧光/透镜/养育/尖啸/熔融等其余粘附词条。
- **BallPhysicsCore**：新增 `dandruffStickEndTick` 字段与复位；新增 `tryAnchorStickSmoke(level, forceBurst)`（含 `pendingBurst = forceBurst || multishotSide || shatterOnSettle`、同步发射原点）；喷射到期分支按 `shouldDetachAfterSpray` 轻弹或进入静止；`enterSettledState` 与 `burst` 改用 4 参并加粘附锚定拦截。
- **测试**：`NetherSmokeAndGlowTest` 新增 `stickSmokeOrderingAndSilenceGate`（4 参沉默拦截、3 参委托、锚定/脱离纯逻辑、源码接线校验）；全量 241 例通过。

## 2.0.0.20 —— 根治【头皮屑】粒子上限失效、原版 12288 拒收幽灵泄漏与多球并发哑火（2026-12-23）

- **三层根因**：MC 26.3 `ParticleGroup` 在 SINGLE_QUADS 队列 12288 起按平方概率静默拒收新粒子且不调用 `remove()`；被拒收/被 `clearParticles()` 清掉的粒子永久滞留 `ACTIVE_PARTICLES` 形成幽灵泄漏并反顶活粒子；2.0.0.19 放行多重射击后 3~9 球并发叠加原版粒子更易冲破 12288。
- **服务端层（BasaltSmokeManager）**：新增 `MAX_BURST_PARTICLES_PER_TICK=240`、`MIN_BURST_PARTICLES_PER_CLOUD=12`；`sprayCountForBurst` 精简为 `clamp(round(radius*5.0*intensityScale),32,120)`（半径 9/强度 1 每 2 刻 45 颗，50 波 2250 颗）；新增纯函数 `scaleBurstCounts(demands,tickBudget,minPerCloud)`；`onServerTick` 先收集本刻满足 `now <= sprayEndTick && (now-sprayStartTick)%2==0` 的云团与需求，统一预算公平分配后发送 S2C 包，保证多球并发每团有烟且单刻总量受控；新增 `isStaleClientParticle` 心跳判定。
- **客户端层（BasaltAshParticle）**：`MAX_ACTIVE_PARTICLES=6000`（距原版 12288 保留 6288+ 余量）、`MAX_SPAWN_PER_CLIENT_TICK=360`；新增 `spawnClientTick/lastTickClientTick/tickedOnce` 心跳字段与 `pruneStaleParticles`（2 刻未 tick 判拒收幽灵、3 刻停滞判残留，暂停 nowTick 不增不误杀，回收时置 `removed=true` 并移出集合）；`spawnBurst` 先清理幽灵、按客户端刻限流 360，逐粒子 FIFO 淘汰最老粒子；保持 0.28~0.44 尺寸、4 帧贴图、随机旋转、lifetime 2400、虚空清理、末 20 刻淡出与推开逻辑不变。
- **测试**：`NetherSmokeAndGlowTest` 新增 `burstBudgetScaleAndStaleHeartbeat`（scaleBurstCounts 空/负/单球/3球零削减/9球比例/32球保底与总量、isStaleClientParticle 各分支含暂停、常量源码校验）并同步旧数值断言；全量 240 例通过。

## 2.0.0.19 —— 修复多重射击子球无法触发【头皮屑】与【唤魔】（2026-12-23）

- **【头皮屑】放行多重射击子球**：`BallPhysicsCore.burst()` 破碎前拦截条件移除 `&& !this.multishotSide`（保留 `&& !this.isPhantomReplay()`），多重射击射出的玄武岩/含头皮屑组合子球同样先锚定原地喷满 5 秒烟幕再碎裂；喷射期不可拾取、破碎时 `!this.multishotSide` 仍阻止掉材料与变形，零刷球漏洞。
- **【唤魔】放行多重射击子球**：`BallPhysicsCore` 命中窃取附魔条件与 `BallStickHelper` 粘附判定均移除 `multishotSide` 限制（保留 phantom 拦截）；新增纯逻辑 `BallEvocation.canAttemptEvocation(hasEvocation, multishotSide, phantomReplay)` 并接入两处调用，多项测试可验证。
- **其余下界新球**：狱火、下界合金【远古】、荧石【照明】+【荧光】本就不拦截 multishotSide，核查确认保持现状。
- **测试**：`NetherSmokeAndGlowTest` 新增 `multishotAllowsDandruffAndEvocation`（多发射击放行/虚影回放拦截的纯逻辑与源码条件校验）；全量 239 例通过。

## 2.0.0.18 —— 【头皮屑】精简单球喷烟量 + FIFO 淘汰防新球哑火（2026-12-23）

- **精简单波喷射量**：`BasaltSmokeManager` 新增纯函数 `sprayCountForBurst(radius, intensityScale) = clamp(round(max(0,radius)*7.5*max(0,intensityScale)), 48, 180)`；`onServerTick` 改为每 2 刻发 1 波（`(now - cloud.sprayStartTick) % 2 == 0`），普通半径 7~11 每波 52~82 颗，粘附增幅后视觉更猛且单波封顶 180，避免单球瞬间占满粒子池导致新球哑火。
- **FIFO 淘汰**：`BasaltAshParticle.ACTIVE_PARTICLES` 由 IdentityHashMap 集合改为 `LinkedHashSet`（严格插入顺序、add/remove/队头淘汰 O(1)）；`MAX_ACTIVE_PARTICLES` 设为 10000；`spawnBurst` 达上限时 `while (size >= MAX) ACTIVE_PARTICLES.iterator().next().remove()` 淘汰最老粒子，保证新球 100% 流畅喷烟；尺寸微调为 `0.28F + random*0.16F`（0.28~0.44 格）。
- **测试**：`NetherSmokeAndGlowTest` 新增 `sprayCountPerWaveSimplifiedAndFifo`（半径9/强度1→68 在 60~75 且 50 波远低于 10000、增幅更高且封顶 180、下限 48、LinkedHashSet/FIFO/0.28 尺寸/每 2 刻发包源码校验）并更新旧断言；全量 238 例通过。

## 2.0.0.17 —— 【头皮屑】修复粒子半空消失（落地再消 + 防原版队列驱逐）（2026-12-23）

- **粒子寿命与淡出**：`BasaltAshParticle` 寿命由 300 刻提升至 2400 刻（2 分钟安全兜底），任何高度（含粘附 32 格大烟幕）都能完整落到地面；阶段二增加虚空防泄漏 `if (y < level.getMinY() - 8) remove()`；移除半空 `progress > 0.85F` 淡出，改为仅寿命最后 20 刻（`age > lifetime - 20`）线性淡出。
- **防粒子池驱逐**：`MAX_ACTIVE_PARTICLES` 提升为 12000；`spawnBurst` 达上限改为硬拦截 `break`，不再概率降采样，避免冲破 MC 原版 16384 粒子池把半空老粒子挤掉。
- **服务端烟幕尾时长**：`BasaltSmokeManager` 新增纯函数 `tailTicksForRadius(radius) = min(2400, max(400, ceil(radius*2/FALL_PER_TICK)+60))`；`SmokeCloud` 构造、`applyStickBoost`、`deflectCloud`（半径增大时）统一使用 `sprayEndTick + tailTicksForRadius(radius)` 更新 `expireTick`，遮挡轮廓陪伴最上方粒子降落到底。
- **测试**：`NetherSmokeAndGlowTest` 新增 `tailTicksForRadiusMatchesRadius`（11 半径≥660、32 半径在 1920~2400、0/-5→400、超大→2400，粒子寿命/上限/虚空/末 20 刻淡出/硬拦截源码校验）并更新旧断言；全量 237 例通过。

## 2.0.0.16 —— 修复【粘附】对【头皮屑】增幅未生效 + 粒子尺寸回调（2026-12-23）

- **粘附增幅修复**：`BasaltSmokeManager.MAX_CLOUD_RADIUS` 放宽至 `32.0D`，新增 `STICK_RADIUS_STEP=2.5D`、`STICK_INTENSITY_STEP=0.30D`、`MAX_INTENSITY_SCALE=2.5D`；`SmokeCloud` 新增 `intensityScale=1.0D`，`emitterPos` 去掉 final（仅 `onStick` 跟随粘附球位置更新，`deflectCloud` 新烟推旧烟仍严禁修改）；新增 `applyStickBoost(cloud, ballPos, now, sprayTicks)`，同步扩半径/强度并更新 emitterPos/cloudCenter/sprayEndTick/topY/expireTick/lastTick；`onStick` 已有同源活跃云团直接增幅，首次粘附 `startSpray` 后紧接再 `applyStickBoost` 一次；喷射计数改为 `clamp(round(radius*26*intensityScale), 180, 520)`，使增幅可见。
- **粒子尺寸回调**：`BasaltAshParticle` 尺寸从 `0.48~0.84` 回调为 `0.26F + random*0.16F`（0.26~0.42 格），保留 4 帧不规则贴图、随机初始旋转、Y 极轴等面积均匀采样与 1.5 秒/格缓降。
- **测试**：`NetherSmokeAndGlowTest` 新增 `stickBoostAccumulatesToCap`（首次粘附 +2.5 半径/+0.30 强度并同步发射原点、连续 50 次累加至 32/2.5 封顶、`deflectCloud` 不改 emitterPos/sprayEndTick/topY）；全量 236 例通过。

## 2.0.0.15 —— 【头皮屑】4 帧不规则火山灰烟雾贴图 + 消除水平过密带（2026-12-23）

- **4 帧贴图切换**：`particles/basalt_ash.json` 改为 `rotation_craft:basalt_ash_0..3`（设计侧新绘 4 张 16×16 不规则烟絮，旧 basalt_ash.png 已删）；生成粒子随机 `sprites.get(random.nextInt(4), 3)`；构造时赋予随机初始旋转 `roll = oRoll = random*2π`，消除视觉重复规律。
- **消除水平过密带**：阶段一撞到地面或实心方块立即终止喷射（`spraying=false` 且速度全部归零），随后进入阶段二缓降/落地消失，不再贴地水平滑行堆积；`spawnBurst` 改以 Y 为极轴的标准等面积三维球面采样（`dy ∈ [-1,1]`、`horiz=sqrt(1-dy²)`、`dx=horiz cosθ`、`dz=horiz sinθ`），`targetDist=radius*random^0.42`，上/下/侧面/内部均匀饱满。
- **密度微调**：`BasaltSmokeManager` 每刻计数改为 `Mth.clamp(round(radius*26), 180, 300)`。
- **测试**：`NetherSmokeAndGlowTest` 新增 `fourFrameTextureAndUniformSphere`（4 帧全部存在且无 generic_0/big_smoke、Y 极轴采样 20 万样本上下半球/赤道带/高纬带比例均衡、源码旋转/采样/撞地终止/密度断言）并更新旧断言；全量 235 例通过。

## 2.0.0.14 —— 【头皮屑】粒子边长×3 + 恢复完整球体喷射 + 消除推开球壳感（2026-12-23）

- **粒子边长×3**：`BasaltAshParticle` 尺寸改为 `0.48F + random*0.36F`（0.48~0.84 格），仍用纯 `minecraft:generic_0` 与原版银灰白雪配色。
- **恢复完整 3D 球体喷射**：`spawnBurst` 移除贴地 `dy<0` 折返逻辑/`nearGround` 检测；阶段一向下粒子碰到地面或竖直受阻时仅 `yd=0` 保留水平速度贴地扩散（水平受阻分量归零），不再提前切阶段二，直至速度衰减完毕或喷满 18 刻后转入 1.5 秒/格缓降。
- **消除推开球壳感**：`BasaltSmokeManager.onServerTick` 删除前 20 刻每 5 刻重复发送 `BasaltSmokePushPayload`，仅保留 `startSpray` 新建烟幕时 1 次推开包；新增纯函数 `softPushShift(dist, affectRadius, baseRand01)`（近处 1.5~3.7 格、远处 0.3~1.0 格、半径外 0，falloff 下限 0.15）；`BasaltAshParticle.pushParticles` 对 `age>=6` 旧粒子按 `shift` 用 `sprayInitialSpeed(shift, DRAG)` 赋初速并切入阶段一，方向在径向归一化基础上叠加 3D ±0.28 随机湍流后重新归一化，不瞬移/不重置寿命。
- **测试**：`NetherSmokeAndGlowTest` 新增 `softPushShiftNoShell`（近多远少、半径外 0、随机钳制、非递增、内圈最小推力>外圈最大推力、源码无 nearGround/sinceStart 校验）并更新旧断言；全量 234 例通过。

## 2.0.0.13 —— 【头皮屑】纯放大火山灰粒子填满区域 + 下降速度改 1.5 秒/格（2026-12-23）

- **粒子贴图回归纯单帧**：`particles/basalt_ash.json` 仅保留 `"minecraft:generic_0"`（移除 big_smoke_0/3/6/9）。
- **纯放大火山灰粒子**：`BasaltAshParticle` 100% 使用 `sprites.first()`；尺寸 `0.16F + random*0.12F`（0.16~0.28 格）；颜色恢复原版玄武岩三角洲银灰雪系（80% `0xB8B0C0~0xDCD7E2`、20% `0x8A8490~0xA29BA8`）；`baseAlpha=0.88~1.0`；保留贴地折返、球心高速喷射、O(1) 活粒子集合、9500 软上限与新球风源放射推开旧粒子逻辑。
- **下降速度双端 1.5 秒/格**：`BasaltSmokeManager.FALL_PER_TICK` 改为 `public static final double = 1.0D / 30.0D`；`BasaltAshParticle` 阶段二 `yd = -1.0D/30.0D`，撞地检测阈值改为 `Math.abs(y-y0) < 1.0D/60.0D`。
- **喷射量**：`BasaltSmokeManager` 每刻喷射计数改为 `Mth.clamp(round(radius*22), 160, 260)`。
- **测试**：`NetherSmokeAndGlowTest` 新增 `smokePureAshAndFallSpeed`（json 仅 generic_0 且不含 big_smoke、FALL_PER_TICK 精确 1/30、粒子源码尺寸/颜色/速度校验）并更新旧 big_smoke 断言；全量 233 例通过。

## 2.0.0.12 —— 【头皮屑】浓烟幕视觉升级 + 彻底解耦喷射原点与空气粒子推开（2026-12-23）

- **烟幕状态解耦**：`SmokeCloud` 拆分固定 `emitterPos`（喷射原点，绝不被新球移动/重置/打断）、`cloudCenter`（遮挡判定中心）、`sprayStartTick`；`startSpray` 对新旧重叠旧烟仅调用 `deflectCloud` 轻推 `cloudCenter` 并小幅扩大 `radius`（上限 24），绝不改 `emitterPos`/`sprayEndTick`/`topY`；`DeflectCloud` 为纯逻辑供单测。
- **风源与脉冲**：推开包改为 `BasaltSmokePushPayload(freshPos, 0,0,0, fresh.radius+4)` 以新球喷射点为风源；新球喷射前 20 刻内每 5 刻额外发轻推脉冲；喷射包一律从 `emitterPos` 发射，密度提升为 `clamp(round(radius*18),130,220)`。
- **浓烟幕双层粒子**：`basalt_ash.json` 改为 5 帧组合（`generic_0` + `big_smoke_0/3/6/9`）；`BasaltAshParticle` 65% 浓密柔雾团（`big_smoke_*`，0.48~0.82 格，`0x9C95A6~0xC6BECF`，baseAlpha 0.56~0.78）、35% 细腻火山灰雪花（`generic_0`，0.08~0.14 格，`0xD0C8D8~0xECE6F2`，baseAlpha 0.90~1.0）；阶段二严格 `yd=-1/60` 摇曳缓降、落地即消、寿命 300、末 15% 基于 baseAlpha 淡出；`spawnBurst` 贴地检测（下方 0.6 格非空气时把向下 dy 折返压平重归一化）。
- **性能与推开**：`ACTIVE_PARTICLES` 改 `Collections.newSetFromMap(new IdentityHashMap<>())`；活粒子软上限 `9500`（超限按比例跳过）；`pushParticles` 以新球风源为原点、跳过 `age<6` 粒子、对半径内旧粒子沿径向施加约 3~5.5 格漂移的脉冲并短暂回阶段一（不瞬移/不重置寿命）。
- **测试**：`NetherSmokeAndGlowTest` 新增 `smokeDeflectPreservesEmitter`（emitterPos/sprayEndTick/topY 不变、仅 cloudCenter/radius 变化、贴图 generic_0+big_smoke、粒子性能护栏源码校验）；全量 232 例通过。

## 2.0.0.11 —— 【头皮屑】火山灰烟幕粒子与喷射动力学全面重做（2026-12-23）

- **贴图改原版火山灰**：`particles/basalt_ash.json` 改为 `"minecraft:generic_0"`（与原版 white_ash/ash 一致），不再使用旧 mod 贴图（本次未改任何 png）。
- **轻量 S2C 网络包**：新增 `network/BasaltSmokeSprayPayload`（x,y,z,radius,count）与 `network/BasaltSmokePushPayload`（旧中心→推动向量+affectRadius），在 `ModNetwork` 注册 `playToClient`；客户端处理经 `client/BasaltSmokeClientBridge`（`@OnlyIn(Dist.CLIENT)`）隔离，专用服务端零客户端类加载。
- **粒子外观与动力学重做**：`BasaltAshParticle` 尺寸 `0.055~0.10`；颜色 80% 柔和银灰白雪 `0xB8B0C0~0xDCD7E2`、20% 柔和浅灰 `0x8A8490~0xA29BA8`；生成于球心 0.2 格微球内、等面积球面方向、`targetDist=radius*cbrt(rand)`；阶段一初速 `sprayInitialSpeed(targetDist,0.84)`、每刻阻尼 0.84、`hasPhysics=true`、速度²<0.015² 或满 18 刻或碰撞切阶段二；阶段二严格 `yd=-1/60`（3 秒/格）+ `xd/zd` 摇曳 0.008、落地/受阻移除、寿命 300 刻末 15% 淡出；维护 `ACTIVE_PARTICLES`，`remove()`/切换维度清理；`pushParticles` 对旧烟幕范围内活粒子施加向外脉冲并短暂切回喷射态；提供 `spawnBurst` 静态入口并缓存 SpriteSet。
- **服务端烟幕升级**：`BasaltSmokeManager.sprayInitialSpeed` 纯逻辑；喷射期间每刻用 `PacketDistributor.sendToPlayersNear(...,64,...)` 发送喷射包（`count=clamp(round(radius*8),50,110)`）替代旧 `sendParticles`；喷射开始及每 10 刻播放 `FIRE_EXTINGUISH`（音量 0.12F、音调 1.6F）；新烟推开旧烟时发送 `BasaltSmokePushPayload`。
- **测试**：`NetherSmokeAndGlowTest` 新增 `smokeSpraySpeedAndTexture`（drag=0.84 等比级数总行程=targetDist 误差<1e-4、`minecraft:generic_0`、payload 注册与客户端桥接校验）；全量 231 例通过。

## 2.0.0.10 —— 修复 hasTrait 漏映射【头皮屑】【荧光】+ 同步喷射状态 + 荧石球明黄色拖尾（2026-12-23）

- **根因修复**：`BallPhysicsCore.hasTrait(...)` 补全 `TRAIT_DANDRUFF → FLAG_DANDRUFF`、`TRAIT_FLUORESCENCE → FLAG_FLUORESCENCE`，并将映射逻辑抽到纯逻辑类 `BallTraitMapping`（`BallPhysicsCore.hasTrait` 改为 `public static` 委托），`ownedTraits()`/`traitFired` 不再永远扫不到这两条，【头皮屑】破碎/静止前拦截与【荧光】正常激活。
- **喷射状态同步**：`BallPhysicsCore` 新增同步数据 `DANDRUFF_SPRAYING`（`defineSynchedData` 默认 false），提供 `isDandruffSpraying()/setDandruffSpraying(boolean)`，所有启动/结束喷射处改为同步写入；客户端喷射期间使用同步状态冻结、不走客户端 `onHit`/拾取判断。
- **荧石球拖尾**：`redstoneTrailTick()` 增加静止即停发（`if (this.isSettled()) return;`）；新增 `illuminateTrailColor(boolean hasFluorescence, int tint)` 纯逻辑（Core 保留 public static 委托至 `BallIlluminate`）：带【荧光】的球/组合球为明黄色系 `0xFFEE22/0xFFF244/0xFFE010`，其余红石保持红色系 `0xFF2020/0xFF4020/0xE01010`。
- **防漏测试**：`NetherSmokeAndGlowTest` 新增 `hasTraitMapping`（【头皮屑】【荧光】与既有 LOOSE/EVOCATION/ILLUMINATE/MONEY 映射回归 + Core public static 委托校验）与 `illuminateTrailColors`（明黄/红两套颜色与越界 tint），并修正 2.0.0.9 状态机测试的同步字段名；全量 230 例通过。

## 2.0.0.9 —— 【头皮屑】喷射烟幕统一设在静止与破碎前（状态机改造）（2026-12-23）

- **状态字段**：`BallPhysicsCore` 新增 `dandruffPendingBurst`（false=喷完静止 / true=喷完真正破碎）与 `dandruffAnchorPos`（喷射锚定位置），`resetThrowTraitFlags` 同步重置。
- **破碎前拦截**：`burst()` 顶部（尖刺/音效/掉落/discard 之前）：喷射中且未到结束刻直接 return；首次触发 `FLAG_DANDRUFF && TRAIT_DANDRUFF && !isPhantomReplay && !multishotSide` 时置 `dandruffTriggered/dandruffSpraying/dandruffPendingBurst=true`、记录锚点与 `sprayEndTick`、清零速度/滚动、`setNoGravity(true)`、启动烟幕并 return 暂缓破碎。
- **静止前拦截**：`enterSettledState` 对称启动喷射（`dandruffPendingBurst=false`、记录锚点、`setNoGravity(true)`），暂缓 `setSettled(true)`。
- **喷射期间锚定物理**：`tick()` 顶部（`super.tick()` 前）以 `BasaltSmokeManager.sprayAction` 纯状态机驱动：喷射中持续 `setPos(anchor)`、速度归零、`tickCount++`、维持荧光光源并直接 return（不执行常规物理/碰撞）；到期后清空喷射/锚点、恢复重力，`pendingBurst` 为真则立即 `burst()`，否则 `enterSettledState(null)` 正式静止。
- **防重复碰撞与拾取**：`onHit` 顶部、`interact` 右键捡起与 `playerTouch` 在 `dandruffSpraying` 期间直接返回，喷射破碎前 5 秒无法被碰撞触发或白嫖拾取。
- **纯逻辑与测试**：`BasaltSmokeManager` 新增 `SprayAction`（NONE/HOLD/SETTLE/BURST）、`sprayAction(...)` 与 `shouldStartDandruffSpray(...)`；`NetherSmokeAndGlowTest` 新增 `dandruffStateMachine` 验证静止前/破碎前拦截、喷满 5 秒转移与单趟仅触发一次；全量 228 例通过。

## 2.0.0.8 —— 补齐玄武岩球与荧石球的球标签 + 防漏单测护栏（2026-12-23）

- **标签补齐**：`data/rotation_craft/tags/item/balls.json` 与 `balls/solid.json` 末尾追加 `rotation_craft:basalt_ball`、`rotation_craft:glowstone_ball`（2.0.0.7 实际漏写），被 `cuttable.json` 引用后切石机与 JEI 自动识别。
- **测试护栏**：`NetherSmokeAndGlowTest` 新增 `ballTagsCoverNewBalls`，直接读取两份标签并断言 `hellfire_ball`、`magic_quartz_ball`、`netherite_ball`、`basalt_ball`、`glowstone_ball` 全部同时存在。
- **结果**：全量 227 例通过，构建部署 2.0.0.8。

## 2.0.0.7 —— 魔法石英附魔去重 + 数值调整 + 照明静止失效 + 玄武岩球【头皮屑】& 荧石球【荧光】（2026-12-23）

- **附魔书 Tooltip 去重**：`BallEvocation.appendBookTooltip` 删除手动遍历 `STORED_ENCHANTMENTS` 的循环，仅保留 `evocation.book_hint` 提示行（原版 `ItemStack.addDetailsToTooltip` 已自动渲染储存附魔）；组合球继承 `BallItem` 同享去重。
- **数值与狱火球**：圆石5 / 铁6 / 钻石8 / 下界合金11 / 铜6 / 滴水石4 / 回响25；狱火球移除 `FLAG_LOOSE`（去【松散】）。
- **照明静止失效与染色到期**：`BallPhysicsCore` 主 tick 的【照明】条件增加 `&& !this.isSettled()`；新增 `ModAttachments.ILLUMINATE_EXPIRE_TICK`（long，服务端内部），`BallIlluminate.tick` 每刻在区域内记录 `gameTime + illuminateGlowTicks()`；`onEntityTickPost` 通过纯函数 `shouldClearIlluminateColor` 在未发光或到期（即使 `GLOWING` 仍存在）时把 `ILLUMINATE_COLOR` 归零；效果移除/到期也清到期刻。
- **新球与特性**：`ModItems` 新增 `BASALT_BALL` / `GLOWSTONE_BALL`；`BallBehavior` 新增 `FLAG_DANDRUFF = 1<<16`、`FLAG_FLUORESCENCE = 1<<17` 及 `hasDandruff()/hasFluorescence()`，玄武岩球（伤害4/重量6/弹性3/蓄力5/稀有14/无坚固【头皮屑】/BASALT 音）、荧石球（伤害1/坚固20/重量5/弹性3/蓄力3/稀有10/【照明】【荧光】/GLASS 音）；`BallChanceTrait` 新增 `DANDRUFF`/`FLUORESCENCE`（1<<24/25）并纳入 `PER_THROW`；`BallPhysicsCore` 新增 `TRAIT_DANDRUFF`/`TRAIT_FLUORESCENCE` 映射；切球索引追加 24 玄武岩 / 25 荧石，`BallFragments` 与 `Ball3DModels.KEYS` 同步；`BallTooltip` 头皮屑三参（带 desc.dandruff）、荧光两参（无 Shift 描述）。
- **全链路资源**：新增两颗球的配方（十字 `45682`：玄武岩/荧石粉各 4 边+1 中心）、`balls` 与 `balls/solid` 标签、物品/模型/3D(q1-q4)/弩/流星锤/半球/四分片/组合分片 `24..25` 全部 JSON；`ball_half/ball_quarter/combo_ball`（8 处分发）追加 24/25，`flail.json` 与 `crossbow.json` 追加 basalt/glowstone；中英语言新增 4 个名称键 + 头皮屑/荧光词条键（无 desc.fluorescence）。所有贴图沿用设计侧已落盘 png，未改动任何 png。
- **【头皮屑】火山灰烟幕**：新增 `ModParticles.BASALT_ASH` + `particles/basalt_ash.json` + 客户端 `BasaltAshParticle`（3 秒/格匀速下降 `-1/60`、无重力、水平快速阻尼、实体碰撞立即移除、寿命300、末20%淡出）；`RotationCraftClientModBus` 注册 provider；新增 `BasaltSmokeManager`：烟幕半径 7~11 随机、喷射 100 刻、顶部遮挡面喷射后按 1/60 下降、重叠推开/扩半径（上限 24、单维上限 32 团）、每刻 24~40 颗粒子、纯几何 `isBlockedByCloud`；监听 `LivingChangeTargetEvent` 阻断被烟幕挡住的仇恨变更，每 5 刻扫描烟幕内/视线被挡的 `Mob` 清除 `getTarget`/`ATTACK_TARGET`/`NeutralMob` 愤怒；`BallPhysicsCore` 在 `enterSettledState` 首次触发原地喷射并悬停至喷射结束才静止，`burst()` 未触发时原地起独立烟幕；`BallStickHelper` 每次粘附叠加喷射/半径/延时。
- **【荧光】动态光源 + 持续普通发光**：新增 `BallLightManager`：仅替换空气或静态水源为 15 级 `Blocks.LIGHT`（绝不覆盖实体方块），球移动/破碎/拾取/移除/维度卸载立即还原旧状态，每 10 刻兜底清理；`BallPhysicsCore.tick()` 在 `!isTough()` 早退前调用，每 5 刻对半径 `fluorescenceGlowRadius=5` 内活体（排除 owner）施加 `GLOWING`（`fluorescenceGlowTicks=100`），不触碰 `ILLUMINATE_COLOR`；`BallStickHelper` 粘附时同样刷新光源与发光。
- **配置**：`Config` 新增 `basaltSmokeMinRadius=7.0`、`basaltSmokeMaxRadius=11.0`、`basaltSmokeSprayTicks=100`、`fluorescenceGlowRadius=5.0`、`fluorescenceGlowTicks=100`。
- **测试**：新增 `NetherSmokeAndGlowTest`（烟幕几何遮挡/7 球伤害与新球属性/特性与 Tooltip/照明到期/接入与配置校验）并适配旧索引测试，全量 226 例通过。

## 2.0.0.6 —— 【融化】上限单独放行 + 方块火焰粒子修复 + 重写【远古】斩杀消散粒子（2026-12-23）

- **【融化】上限放行**：`BallHeatHelper.ballMaxHeat/clampBallHeat` 新增 4 参 meltThreshold 重载（旧 3 参委托 meltThreshold=0）：带【狱火X】仍优先锁死 X；其他球基础上限 `heatLivingMax`，带【融化】阈值（如冰球【融化500】）单独放行至 `max(实体上限, meltThreshold)`；`BallPhysicsCore.maxHeat()` 传入 `p.meltThreshold()`。
- **方块火焰粒子修复**：粒子调度与传导步长 dt 解耦（每 5 刻独立执行）；预算改为 48 包；轮转起点 `(gameTime/5) % total`；火焰优先两趟环形扫描（先 `heat >= heatScalding` 火焰，再用 `5.0F <= heat < heatScalding` 烟雾补位），仅真正发送时计预算、跳过地下/低温不占额度；上方遮挡判定改为 `!isSolidRender()`（草/花/雪片/铁轨下方可正常冒火）。
- **【远古】斩杀消散粒子重写**：新增双端安全 `ModParticles` 注册 `ANCIENT_PIXEL`（`SimpleParticleType(false)`）并在 `RotationCraft` 构造注册；新增 `assets/rotation_craft/particles/ancient_pixel.json` 与客户端 `AncientPixelParticle`（SingleQuadParticle，1 像素 0.032 / 2 像素 0.058 锐利方块、真实取色、hasPhysics=false、gravity=0、向上加速 0.014 上限 0.42、水平阻尼 0.96、寿命 14~26、前 60% 不透明后 40% 淡出缩小、低亮下限）；`RotationCraftClientModBus` 通过 `RegisterParticleProvidersEvent.registerSpriteSet` 注册 provider。
- **`AncientExecutionClientFx` 重写**：移除 DustParticleOptions；全图遍历贴图（alpha<=128 过滤，ARGB.red/green/blue 取色）缓存 `PALETTE_CACHE`，读不到资源时回退 `DynamicTexture.getPixels()`；资源包重载在 `RotationCraftClient` 清空色板缓存；每刻按碰撞箱体积生成 10~28（普通人型约 14）个彩色像素粒子；维护上一刻处决实体快照，死亡/移除时额外爆发 60~90 个冲天消散粒子。
- **测试**：`HeatConductionTest` 新增融化上限用例（冰球 500 可累积到 500、普通球 200、狱火+冰球锁 50、负值归零、兼容重载），全量 221 例通过。

## 2.0.0.5 —— 球热量上限锁定（狱火球锁 X / 其他球与实体同上限）（2026-12-23）

- **纯逻辑上限**：`BallHeatHelper.ballMaxHeat(hasHellfire, hellfireValue, entityMaxHeat)` 与 `clampBallHeat(...)` —— 带【狱火X】的球上限锁死 X（完整狱火球【狱火50】=50.0F），其他球上限 = `Config.heatLivingMax()`（默认 200.0F），负值钳制回 0。
- **全部写入口封顶**：`BallPhysicsCore` 新增 `maxHeat()`；`setHeatValue` 用 `min(heat, maxHeat())` 并保持 ≥0；`addHeat`/`addConductedHeat` 用 `Math.min(maxHeat(), heat + amount)`；`resetThrowTraitFlags`、`setItem`、`readAdditionalSaveData`（含旧存档 `rc_heat`）在保底 `hellfireInitialHeat` 后同样经 `maxHeat()` 封顶，狱火球精准锁死在 X，普通球无法突破 200。
- **测试**：`HeatConductionTest` 新增上限锁定用例（狱火50、组合【狱火25】、普通200、负值归零、叠加不超限），全量 220 例通过。

## 2.0.0.4 —— 热量传导系统性能优化 + 狱火球长期恒温热源（2026-12-23）

- **方块热循环零实体查询**：`BallHeatHandler.onServerTick` 改为纯方块 6 邻居传导快路径（预创建 `MutableBlockPos`、`Long2FloatOpenHashMap` blockDeltas、6 元素原始数组、`level.isRaining()` 不下雨短路、5 参 `heatMediumOf` 重载、`clearCache` 同步清 `CONDUCT_MEDIUM_CACHE`）；删除 `scaldPlayersStandingOnHotBlocks` 全热方块实体查询，烫脚与方块→实体导热反转到 `onEntityTick`/`conductBallHeat` 的实体侧，按 `isNearHotChunk` O(1) 索引决定是否进入。
- **热区块索引与防雪崩**：`ProspectingHeatData` 维护 `Long2IntOpenHashMap chunkCounts`（新增/移除/反序列化重建，`isNearHotChunk` 查 3×3 区块），`MAX_ENTRIES` 降至 2048；`setHeatAndClean`/`addConductedHeat`/`applyConductedDeltaRaw` 满表拒绝新建，仅 `addHeat` 允许直接遍历 `entries` 淘汰最旧（移除全表 HashMap 拷贝）；`BallHeatConduction` 新增 `MIN_LIVE_HEAT=0.5`、`MIN_SPREAD_SOURCE_HEAT=2.0`、`MIN_SPREAD_DIFF=1.0`、低热归零、向 0 热冷邻居扩散门槛、封闭同温石头兜底冷却、`blockStepTicks`（≤256→2、≤1024→4、否则 10）与 `computeBlockSixFaceStep` 零分配快路径。
- **弹性步长**：方块按活跃数自适应 dt（仅 `gameTime % dt == 0` 步进、速率按 dt 放大）；实体与球固定 dt=4（`tickCount % 4 == 0`），每秒散热速率与 dt=1 一致；实体邻居紧贴查询合并为单次 `getEntities(self, bb.inflate(SHELL), ...)` 并按中心相对位置归面。
- **粒子预算**：方块粒子仅 `heat >= 5.0`、仅上方一格为空气时发射、每 5 刻、`MAX_BLOCK_PARTICLES_PER_BURST=32` 按步长抽样硬上限。
- **狱火球恒温热源**：`BallPhysicsCore.setItem`/`resetThrowTraitFlags` 按 `hellfireInitialHeat` 保底为 `hellfireThreshold`（完整狱火球 50.0F、组合球【狱火X】为 X），`addAdditionalSaveData`/`readAdditionalSaveData` 持久化 `rc_heat`（读取后同样保底）；`BallHeatConduction` 新增 5 参 `computeSixFaceStep(..., preserveSelfHeat, faces)`（环境散失全 0、自身热量不因导热减少但照常向更冷目标输热）；`conductBallHeat` 对 `hasHellfire()` 启用 preserveSelfHeat，仅非恒温球写回扣减自身热量；外部 `setHeatValue`/`tryClearHeat` 仍可用。
- **测试**：`HeatConductionTest` 新增 6 例（dt=1/2/4/10 每秒同速率与守恒收敛、MIN 常量与防雪崩门槛、地下封闭冷却、blockStepTicks 分档、preserveSelfHeat 恒温 50 与目标单调收敛不反超、初始热量 50/X），全量 219 例通过。

## 2.0.0.3 —— 狱火球合并 + 热量传导系统重写（2026-12-23）

- **狱火球合并**：移除 `netherrack_ball` / `magma_ball`，新增 `hellfire_ball`（伤害5/坚固20/重量6/弹性2/蓄力3/稀有16/【松散】/【狱火50】/SoundType.STONE）；配方改为 `["MNM","NMN","MNM"]`（岩浆块 M + 下界岩 N，产出 1）；切球索引前移至 24 颗（21 狱火 / 22 魔法石英 / 23 下界合金），`BallFragments.sources/SHORT_NAME/SHORT_ID`、`Ball3DModels.KEYS` 同步，删除 24 号切片/组合分片与全部 netherrack/magma JSON，重建 hellfire 整套物品/模型/3D/弩/流星锤/分片/组合分发与语言；移除 `FLAG_HIGH_HEAT`、`hasHighHeat`、`BallChanceTrait.HIGH_HEAT`、`TRAIT_HIGH_HEAT` 及全部高热分支与旧配置 `highHeatTransferAmount`。
- **【狱火X】数值类词条**：`Fragment.scaled` 均分、`plus` 相加、`floor` 向下取整、`withThresholds` 保留 out.hellfire、`combineQuad` 份数≥1 取 floor 和、`comboProfileRaw` 写回；命中实体/方块每趟一次 `shouldTriggerHellfireOnHit` → 置 `hellfireIgnited = true` 后 `triggerHellfireSplash(level, ball, X)` 向半径 5 格球形内全实体与非空气方块注入 X 热量（球/生物/其它实体与方块保护检查齐全）+ 熔岩泼洒粒子（LAVA/FALLING_LAVA/FLAME）与 BLAZE_SHOOT；删除旧“热量满阈值/静止满阈值”触发与 `igniteHellfire`；`Config` 删除 `hellfireHeatTransferAmount` 只留 `hellfireIgniteRadius=5.0`；【狱火】不再阻止外部导热/引雷清零（`tryClearHeat` 去拦截），仅在球自身 `canNaturalDecay=false` 时禁止空气/水/雨自然散失。
- **热量系统重写**：新增纯逻辑 `BallHeatConduction`（介质倍率 AIR1/RAIN5/WATER20/DIRT5/STONE10/METAL50/OTHER2；实体导热 5+5×金属甲件数；热量只能从高到低；能量守恒；加热钳制；多步单调收敛；0 热量不开启散热）；`ProspectingHeatData` 新增 `isEmpty/snapshot/addConductedHeat/setHeatAndClean/contains/lastHeatedTickAt/heaterAt`；`BallProspecting` 新增 `countMetalArmorOnly/heatMediumOf`（独立缓存）；`BallHeatHandler` 重写为每刻六面薄壳（0.05 格）传导：玩家/生物/非生物实体、球实体（`ballHeatTick` 经 `conductBallHeat`）、世界方块（双缓冲写回、方块上限、矿石爆破、粒子与烫脚保留），移除旧 1 秒宽限后 0.2 衰减与 5 刻 settle 逻辑；`BallPhysicsCore` 新增 `lastHeatedTick`、`addConductedHeat`（不刷新宽限期），`addHeat` 刷新，`setHeatValue` 钳制>=0并复位引雷边沿，`tryClearHeat` 直接清零复位边沿；`BallHeatHelper.checkExternalHeatThresholds` 供传导/爆发即时结算融化/引雷（不触旧静止狱火）。
- **测试**：更新 `NetherBallsLogicTest`、新增 `HeatConductionTest`（7 例覆盖空气/雨/介质/实体倍率/高到低/守恒收敛/狱火不自然散失/0 热量），全量 213 例通过。

## 2.0.0.2 —— 【狱火100】热量爆发改版 + 5 条下界词条粘附适配与非生物/球实体粘附修复（2026-12-23）

- **【狱火】爆发改版**：狱岩球 `.withHellfire(100)`（Tooltip 自动显示【狱火100】）；保留「热量永不降低」守卫（`canApplyHeatChange` / `tryClearHeat`）与单次触发逻辑。`Config` 移除 `hellfireIgniteTicks`，新增 `hellfireHeatTransferAmount`（默认 150.0，0~1000），`hellfireIgniteRadius` 保持 5.0 并更新注释。`BallHeatHelper.igniteHellfire` 重写：半径 5 格球形范围内所有实体（球实体 `addHeat(150)` + 立即 `checkExternalHeatThresholds`、生物遵守 PVP 保护、其它非生物实体同样加 `PROSPECTING_HEAT`/`LAST_HEATED_TICK`/点燃）与非空气方块（球形筛选 + 区块加载 + 保护检查后 `ProspectingHeatData.addHeat(..., 150, ...)`）注入 150 热量，保留 FLAME/LAVA 粒子与火焰音效；所有调用点先置 `hellfireIgnited = true` 防多球链式递归。
- **粘附修复**：`BallStickHelper.stickTick` 允许非生物实体/球实体目标存活时持续贴附（仅判 `target == null || !isAlive || isRemoved`）。
- **5 条下界词条粘附适配**：`stickStrikeInner` 生物分支新增【远古N】（伤害命中后 `AncientExecutionTracker.onAncientHit`）、【高热】（无视落地条件加 50 热 + 点燃）、【唤魔】（`BallEvocation.tryStealEnchantment` 成功即 return）；非生物/球实体目标新增【高热】传热（球走 `addHeat` + 阈值结算，其它加附件热量）；方块粘附新增【高热】方块加热（保护检查 + `ProspectingHeatData`）；C 段新增【狱火】每刻强制 `igniteHellfire`（先置位防递归）；【耐热】被动生效注释标注。
- **测试**：`NetherBallsLogicTest` 新增 2.0.0.2 断言（狱火100/旧50清理/配置150/守卫保留/链式先置位/粘附存活判定/5 词条适配），全量 211 例通过。

## 2.0.0.1 —— Tooltip 精简与【远古】局部染红、【高热】全实体传热、组合球分片模型补齐（2026-12-23）

- **Tooltip 清理**：【狱火】【高热】【唤魔】不再显示多余 Shift 说明（仅保留常显词条行）；【耐热】保留 `真（合）金不怕火炼` Shift 描述；【远古】改为单行文本，仅 `远古（0:15）` 由 `effectWithDuration` 局部染红，删除拆行 warningLine、整行 RED 与额外 detailLine；中英语言删除 5 个不再使用的键并改写 `entry.ancient` 为 `%1$s / %2$s` 单行格式。
- **【高热】全实体传热**：`BallHeatHelper.checkExternalHeatThresholds` 供外部热源加热球后立刻结算融化/引雷/狱火阈值（静止球亦可触发）；`BallPhysicsCore.onHitEntity` 在 hurtServer 之前对任意实体传热 —— 命中球实体走 `addHeat` + 立即阈值结算，命中生物保留 PVP 保护，命中非生物实体（矿车/船/盔甲架等）同样写入 PROSPECTING_HEAT + LAST_HEATED_TICK 并超过点燃阈值续燃。
- **组合球切片模型**：新增 16 个 `combo_piece_21..24_{1..4}.json`（分别映射 netherrack/magma/magic_quartz/netherite 的 quarter 贴图）；`items/combo_ball.json` 的 gui 与 fallback 共 8 处 combo_slot select 全部补齐 when 21..24 分发。
- **测试**：`NetherBallsLogicTest` 新增外部热源阈值结算（含耐热免疫融化/狱火单次引雷）；`BallTooltipTest` 新增 Tooltip 规则/语言键与组合球分片模型/8 处下发覆盖测试；全量 210 例通过。

## 2.0.0.0 —— 下界维度篇：4 颗新球、5 条新词条、【远古】药水与处决、【引雷】边沿单次触发（2026-12-23）

- **新球（4 颗）**：狱岩球【松散】【狱火50】、熔岩球【松散】【高热】、魔法石英球【魔法】【唤魔】、下界合金球（fireResistant）【穿甲】【耐热】【远古50】；物品注册、配方、切球来源（下标 21..24）、短名/半成品/弩/流星锤/3D 模型、标签与双语语言全部接入；创造栏与 JEI 自动展示。
- **词条模型**：BallProfile 新增 `FLAG_HIGH_HEAT / FLAG_EVOCATION / FLAG_HEAT_RESISTANT` 与 `hellfireThreshold / ancientThreshold` 字段及 helper；BallFragments 全链路透传（阈值切开不缩放、组合取最高；耐热通过 flags 组合 100% 生效且不进 PER_THROW）；BallChanceTrait 新增 HIGH_HEAT / EVOCATION；BallTooltip 补齐 5 条新词条常显与 Shift 描述。
- **【狱火】+【引雷】改造**：BallPhysicsCore 统一 addHeat/tryClearHeat/setHeatValue，带【狱火】拒绝任何降热（含引雷清零）；引雷改为 `shouldTriggerThunder` 满热边沿单次触发，无狱火清零后可再劈、有狱火整趟只劈一次；【狱火】满热冒火焰粒子，命中实体/方块或静止时单次点燃半径 5 格（豁免投掷者、遵守 PVP 保护）。
- **【高热】**：未落地命中实体/方块直接传递 50 热量（实体受 heatLivingMax 封顶，方块经 ProspectingHeatData 加热）；触地那一刻（dir==UP / onGround / settled）仍先加温再置 hasTouchedGround；熔岩粒子持续散发。
- **【唤魔】**：新增 BallEvocation —— 附魔书态判定、`BallAmmo.isBall` 首行拦截（不可手扔/弩/球堆/切石机/流星锤/发射器），BallItem.isFoil 与附魔书 tooltip，命中概率窃取 1 条附魔并生成附魔书态掉落物；BallAnvilHandler 新增附魔书态按原版规则合并（canEnchant、互斥、同级未满 +1）。
- **【耐热】+【远古】**：火/岩浆伤害免疫（球实体 fireImmune + hurtServer、BallHeatHelper 跳过融化、ItemEntity 掉落物经 EntityInvulnerabilityCheckEvent 防火）；ModEffects 注册 AncientEffect（负面，伤害最终 +level%），新增自定义伤害类型 ancient_execution 及其 bypass 标签与中英死亡文本；AncientExecutionTracker 命中赋予/升级【远古】，达到阈值触发永久每秒流失 10% 初始最大生命值处决（附件持久化 + 唯一属性修饰符 + 最后一滴血真伤斩杀/兜底死亡，死亡与重生清理）；客户端 AncientExecutionClientFx 生成纹理取样消散尘埃粒子。
- **配置**：hellfireIgniteRadius=5.0 / hellfireIgniteTicks=100 / highHeatTransferAmount=50.0 / evocationStealChance=0.02 / ancientDurationTicks=300 / ancientDrainPercentPerSec=0.10。
- **测试**：新增 NetherBallsLogicTest（狱火/引雷/高热/唤魔/耐热/远古/碎片透传），全量 207 例通过。

## 2.0.1.16 —— 修复践踏空中初始蓄力入口并翻倍沉重反向回收速度（2026-12-26）

- 【践踏】初始蓄力缓存按客户端/服务端隔离并处理玩家离线清理；扫描改用无碰撞形状（不被草/花/火把/地毯截断）；补齐球堆、流星锤与单球入口，FlailItem.use 双端捕获。
- 首次撞击方块顶面时以瞬时冲击伤害触发践踏并记录已触发，粘附判定也联动触发；使用结束兜底清理残留蓄力缓存。
- 沉重反向回收速度统一乘 2.0（新配置 `heavyPullSpeedMultiplier`），`heavyPullMaxSpeed` 默认由 1.8 提至 3.6，测试服旧 TOML 同步更新。

## 2.0.1.15 —— 修复【沉重】牵引速度同步（syncVelocity）与抬升/锤头重力（2026-12-26）

- `BallTrampleHelper` 新增统一 `pullEntityTowardHeavyTarget` 与纯向量 `computeHeavyPullVelocity`：方向改为脚底指向目标、离地/撞墙时抬升、写入 `Entity.syncVelocity = true` 与 `needsSync = true`；【践踏】击飞同步补上 `syncVelocity`。
- 沉重锤头收链改用统一牵引并同步线长，同时补回 RETURNING 分支的自身重力、空气阻力、方块碰撞与落地阻尼。
- 磁引手环改用统一牵引并在贴近时交付；普通沉重球回归反转移到 `homingBack` 之前，保持球本体正常重力/碰撞并保留扣耐久、速度缩放与超时逻辑。
- 补充牵引向量单元测试与源码契约断言。

## 2.0.1.14 —— 新增沉重球（践踏/沉重）与流星锤绳长基础数值化（2026-12-26）

- 新增 `rotation_craft:heavy_ball`：伤害 5、耐久 600、重量 7、弹性 0、蓄力 20、稀有度 0、流星锤绳长 60；【践踏】滞空每 4 格空气增加 1 级初始蓄力，落地范围伤害/击飞/地表粒子/重砸音效；【沉重】为唯一特性，不继承组合球。
- 球自动回归、磁引手环主动吸引、流星锤收链对【沉重】方向反转（改为牵引玩家），并加 5 秒免摔伤保护。
- 流星锤绳长纳入 `BallProfile` 基础数值与组合球均值向上取整（30/45/38/53/60）；修复锤头搜索半径、登录清理半径、客户端同步绳长、读档持久化与尖啸阈值 3 处超 30 格暗雷。
- 同步双目录 Wiki 与沉重球资源/模型/标签/配方。

## 2.0.1.12 —— 修复流星锤与联装球筒合成表拒绝堆叠材料（2026-12-26）

- `FlailRecipe` 的 `ballOrNull` 与 `chainOrNull` 去掉 `stack.getCount() != 1` 限制：堆叠的铁链或满耐久球放入合成格均可合成，工作台每次仍只消耗 1 个。
- `BallTubeUpgradeRecipe.matchPattern` 去掉 `stack.getCount() != 1` 限制：联装球筒升级时 5 号位堆叠拴绳（`minecraft:lead`）也可合成，单次与 Shift 批量合成均安全。
- 新增 `StackedRecipeInputContractTest` 源码契约断言。

## 2.0.1.11 —— 修复组合球流星锤 3D 锤头实体与物品图标渲染异常（2026-12-25）

- `Ball3DModels` 新增共享 `comboQuadrantKeys`（含 `COMBO_SOURCES` 兜底），`BallRenderer` 改为复用。
- `FlailHeadRenderState`/`FlailHeadRenderer` 接入组合球四象限 3D 两趟渲染（实心→半透明），无可用模型时才退回原版 2D；【潮涌】水纹与 3D 锁链照常提交。
- 新增 `FlailComboSpecialRenderer`：把组合球四象限合成后按 10×10 球头区域重采样并叠铁链层，提供值语义渲染键、LRU 动态纹理缓存与资源重载清理；`RotationCraftClient` 注册 `rotation_craft:flail_combo`，`items/flail.json` 在 bare 与普通分支补充 `combo_ball` 特例。
- 新增 `FlailComboRenderTest` 覆盖 26 球象限模型/铁链资源、像素映射边界与源码契约测试。

## 2.0.1.10 —— 彻底修复【封印】对生物压制失效（2026-12-25）

- `BallExtraTraits` 扩展封印清除：清 `setLastHurtByMob`、攻击态、拉弓/拉弩等使用物品、中立怒气、苦力怕膨胀、烈焰人蓄火与 Brain `ATTACK_TARGET`/`ANGRY_AT`；新增 `EntityTickEvent.Pre`、`LivingChangeTargetEvent`、`LivingIncomingDamageEvent` 三道拦截，`EntityTickEvent.Post` 去掉 `Enemy` 限制。
- `BlazeAttackGoalMixin` 在攻击 tick 开头检查封印，强制熄火并取消攻击；`BasaltSmokeManager.onMobDamaged` 对被封印生物早退，不再恢复仇恨。
- `BallPhysicsCore.traitFired` 增加服务端懒触发 `rollTraitsOnce`，防止第 0 刻即时命中漏掷词条。

## 2.0.1.9 —— 组合球数值类基础与数值类特性词条合成改为向上取整（2026-12-25）

- `BallFragments` 新增 `ceilValue`（带 1e-9 浮点容差）；二合一/四合一中伤害、重量、弹性、蓄力、不精确度、坚固、感应、磁吸、智慧、电击、穿透、破坏王、招蜂引蝶、滚雪球、狱火全部由向下取整改为向上取整；点金、滋养、粘附与阈值类/布尔类/唯一特性保持原规则，半成品碎片仍保留小数。
- `comboProfileRaw` 与 `toughAfterCombine` 同步改用 `ceilValue`，清除组合球取整用 `Math.floor`；同步 Wiki `球与词条.md` 说明与示例。

## 2.0.1.8 —— 修复切石机中间列表球切片预览与实际放入球对不上（2026-12-25）

- `BallCuttingRecipe` 新增 `shouldKeepCuttingOption` / `previewOptionCount`：不可切球隐藏切片条目，组合球仅保留四分之一条目且预览数量为 1，普通球保留 2/4。
- `StonecutterMenuMixin` 动态同步配方列表：读取球堆内真实球体 `BallClusterItem.asBall`，按 `sourceIndexFor` 重写预览 `FRAGMENT_SOURCE`、数量与显示栈；对球堆/组合球同 ID 换组件强制刷新 `setupRecipeList`；过滤耐久不足/唤魔书/未知来源与组合球半球条目，原版其他配方不动。
- 新增 `StonecutterBallPreviewTest`：纯逻辑、26 颗碎片资源对齐与源码契约测试。

## 2.0.1.7 —— 主防球筒【快速装填】自动装弹（CD 条/饰品栏）+ 主防狗坐下加速/空弹坐下/15% 起身回传（2026-12-25）

- 主防球筒支持【快速装填】（附魔台/附魔书），玩家背包与 Curios 饰品栏内按 `100/80/60` 刻周期自动补 1 组弹药；开始装弹即扣料并记入 `ActiveDefenseAutoReloadState`，到点安全写入，放不下则退回；球种白名单取当前槽内球种、装弹中球种与最近 2 种记忆球种。
- 客户端主防球筒叠加从底向上的半透明白色 CD 条（背包/容器/Curios/快捷栏），弹药数字压在其上；装弹/拦截改组件不触发换手晃动。
- 主防狗装弹按快速装填等级提速（站立 I/II/III=2.5/2.0/1.5 秒），坐下再翻倍（1.25/1.0/0.75 秒）；打空最后一组自动坐下，玩家可右键叫起；自动坐下的狗装填至 `max(2, ceil(15% 总弹药))` 时起身并安全传送至主人附近。
- 新增自动装弹状态组件/附件/4 项配置；补充 `WolfArmorLoadoutTest` 纯逻辑与源码契约测试。

## 2.0.1.6 —— 修复普通/空爆球筒狗不捡球 + 主防球筒狼铠中排 3 格均可放弹药（2026-12-25）

- `ModAttachments` 新增 `DOG_RELOAD_FORCED_SIT`；`WolfTubeAI` 装填前检查狼铠火药并记录强坐标记，缺火药不再坐下 10 秒；装填中补满/取空火药可提前取消，换筒/摘筒仅站起被强制坐下的狗，不误动玩家手动坐下。
- `WolfArmorLoadout` 新增 `hasAnyGunpowder`、`shouldStartTubeReload`、`shouldStandUpAfterReloadCancel`、`canManuallyPlaceBallInSlot`；主防补弹取弹顺序改为中排 1→2→3 从左到右。
- `WolfArmorMenu` 在主防球筒时允许中排三格手动/Shift 快速放入任意球或非空球堆；切回普通/空爆仍只允许主槽放入，已存在副槽球可正常取出消耗；`resetTubeTimers` 恢复强制坐下的狗；`WolfArmorHandler` 装填期主副手均禁止叫起。
- `DogBallBehavior` 捡球目标改为稀有度优先、同稀有度最近、等距实体 ID 稳定决胜，并扩展扫描覆盖狗自身周围（限制主人距离避免跟随瞬移）。

## 2.0.1.5 —— 【头皮屑】仇恨机制平衡（仅起烟瞬间掉仇恨，攻击可重新激怒）（2026-12-25）

- `BasaltSmokeManager` 新增 `clearInitialAggroForCloud`：烟幕生成瞬间一次性清除烟内及视线被遮挡怪物的当前目标、Brain 攻击目标、中立怒气与 `lastHurtByMob`；删除 `onServerTick` 每 5 刻持续清空仇恨的循环。
- 新增 `shouldBlockTargetChange` 与 `PROVOKED_TARGETS` 豁免表：烟幕存续期间仍阻断主动视线索敌，但受到玩家/生物主动攻击后立刻恢复对攻击者的仇恨，并在 20 秒（400 刻）内允许反击；`clearAggro` 补充清空 `lastHurtByMob`。
- `NetherSmokeAndGlowTest` 新增纯判定四组合与源码契约测试；同步本地双目录 Wiki（未推送）。

## 2.0.1.4 —— 修复主防白色拦截轨迹缺失 + 根治超音速拍球秒杀（2026-12-25）

- `ProjectileDamageLogic` 新增 10 参双保护中心重载：主防拦截时把被撞弹射物速度钳制到 `max(原速, 1.2)`、拦截球钳制到 `max(被撞球原速, 2.0)`，并依次避让狗与主人中心，夹缝叠加向上分量并清除水平危险分量。
- `ActiveDefenseSystem` 新增 `spawnInterceptTrail`（每 0.35 格一颗强制可见 CLOUD，8~28 颗），即时与飞行扫掠分支均画白烟；拦截球飞行途中每刻由 `BallPhysicsCore.tick()` 续画，碰撞点前再补最后一段；配置携带者/保护者 UUID 并传双中心。
- `BallPhysicsCore` 球撞球主防分支改走限速双中心偏转，不再走未限速 1D 弹性碰撞；球撞非球弹射物分支与即时拦截同步传双中心；保留 2 参/4 参旧重载。
- `ActiveDefenseAndDeflectionTest` 新增速度钳制、双中心避让与源码契约测试。

## 2.0.1.3 —— 空爆近炸多目标顶点分配（2026-12-25）

- `BallTubeLogic` 新增 `AirburstAssignedSlot` 与 `assignAirburstTargets`：主目标固定第 0 号锚点顶点，其余合法目标按距离由近到远依次占用点积最大的未占用顶点；多余弹药继续随机填充未占用顶点，`targetIndex = -1` 表示自由散射。
- `BallPhysicsCore` 近炸改为收集半径内全部合法存活生物并按包围盒距离升序；`triggerAirburst` 改为目标列表版，逐个给子球绑定 `airburstAimTargetId`，`RELEASE` 阶段沿用既有实时弹道解算分别瞄准各自目标。自然空爆 `FUSE_TIMEOUT` 与 1 参重载保持不变。
- `BallTubeTest` 新增 6 项多目标分配断言（1/3/7/20 数量、重复方向、源码契约）。

## 2.0.1.2 —— 空爆展开棱长改 1 格 + 生物近炸检测范围改 4 格（2026-12-25）

- 空爆子球正十二面体默认棱长 `2.0` → `1.0` 格（理论外接半径约 `1.4013` 格）；`airburstDodecahedronEdgeLength` 范围保持 `0.5 ~ 16.0`。
- 生物近炸默认检测半径 `3.0` → `4.0` 格；`airburstProximityRadius` 范围保持 `0.5 ~ 16.0`。
- 同步测试实例 `rotation_craft-startup.toml` 的已落盘旧值，防止旧配置覆盖新默认值；补充 `BallTubeTest` 默认值与外接半径断言；同步本地双目录 Wiki `球筒.md` / `配置项.md`。

## 2.0.1.1 —— 下界合金球合成配方材料调整（远古残骸 → 下界合金锭）（2026-12-25）

- `netherite_ball.json` 的 `8/4/6/2` 位材料由 `minecraft:ancient_debris`（远古残骸）调整为 `minecraft:netherite_ingot`（下界合金锭）；中心 `5` 位仍为下界合金升级锻造模板，产出 `count: 1` 不变。
- `BallShatterDrops` 按工作台配方反查原料，无需额外 Java 改动；新增 `NetherSmokeAndGlowTest` 配方材料断言。
- 同步本地双目录 Wiki `球与词条.md` 的下界合金球配方描述（两目录逐字一致，未推送）。

## 2.0.1.0 —— 狼铠球筒挂载系统 + 主动防御球筒【多重射击】容量翻三倍（2026-12-25）

- 主动防御球筒（含联装）适用【多重射击】，每格容量 `computeSlotCap(base, true)` = base×3，封顶 64；菜单 5 处上限统一走 `ActiveDefenseBallTubeItem.maxSlotStackOf`。
- 新增 `WolfArmorLoadout`（7 格：球筒 / 主弹药 / 2 副弹药 / 3 火药）、狼铠挂载菜单与 3 行原版风格界面、`WolfArmorHandler`（Shift+右键打开、装填期禁站立、狼铠打碎掉落内部物品）、实体附件与狼铠数据组件。
- 新增 `WolfTubeAI`：普通/空爆球筒远程轮射、坐下 10 秒装火药、装填失败放弃复位；主动防御球筒绕主人不捡球、5 秒补一组弹药、以狗为中心调用 `ActiveDefenseSystem.tickActiveDefenseForEntity` 拦截。
- 狗装备球筒狼铠时 `tierOf` 强制 `Tier.LOW`；捡回同种球优先并入狼铠三格；球筒/空爆装填锁定期间不捡球不开火。
- 新增 `WolfArmorLoadoutTest`（轮射 CD / 副槽门禁 / 多重容量与 UI 贴图 / 源码契约）并更新 `ActiveDefenseAndDeflectionTest`。

## 2.0.0.50 —— 完善空爆球筒：自然空爆底顶点对齐与生物触发弹道必中（2026-12-25）

- `BallTubeLogic` 新增 `AIRBURST_DOWN_ANCHOR` 与 `rotateIcosahedronToAnchor(anchorDir)`（Rodrigues 刚体旋转，保持 20 个顶点与 30 条等长棱）；`pickAirburstDirections` 新增 3 参锚点重载，固定保留第 0 号锚点方向；新增 `solveBallisticAimDirection`，按 MC 离散推进顺序（位移→阻力→重力）扫描并二分求最小正根，超射程取最优兜底，保证不返回零向量或 NaN。
- `BallPhysicsCore` 新增 `AirburstTriggerReason`（`FUSE_TIMEOUT` / `PROXIMITY_ENTITY` / `DEFAULT`）与 `airburstAimTargetId`（NBT `rc_airburst_aim_target`）；近炸优先于定时引信，按包围盒距离选最近合法存活生物，无目标时满 1 秒引信触发正下方对齐空爆。
- 保留 1 参 `triggerAirburst(ServerLevel)`；3 参实现按原因选取锚点：自然空爆对准正下方并固定第 0 子球为底顶点，近炸按「爆心 → 目标中心」对齐并给第 0 子球记录目标 UUID。
- 子球 RELEASE 阶段在停顿结束、真正发射前按目标实时位置/速度（过滤站地残留负重力）、真实初速、重力与阻力精确解算弹道；瞬发【尖啸】直瞄目标中心；保留原 `this.triggerAirburst(shriekLevel);` 协同。
- 新增 `BallTubeTest` 三组测试：正下方几何不变量、五种离散弹道命中/重叠、源码契约；离线测试构建并部署 `2.0.0.50`。

## 2.0.0.49 —— 修复部分球投掷 0 消耗耐久并增加每趟保底扣 1 点护栏（2026-12-25）

- `ProjectileDamageLogic` 新增 `shouldApplyMinimumThrowCost`：仅有限坚固、本趟未扣过、未空爆沉默、非虚影、非锤头时要求保底扣 1 点。
- `BallPhysicsCore` 新增并同步 NBT 字段 `durabilityConsumedThisThrow`；两处 `consumeDurability`、拦截即时结算与 `triggerAirburst` 扣耐久后均置位。
- 修补显性漏扣：`shriekLand` 弹性 0/无面时清零速度后补 `consumeDurability("尖啸")`；`bounceOffEntity` 末尾补 `consumeDurability("反弹")`。
- 新增 `ensureMinimumThrowDurabilityCost()`，并在 `enterSettledState`、`giveTo`、`hurtServer` 隐藏血量归零掉落前调用；`BallReturnHelper.deliverToOwner` 交付前同样调用，碎裂则直接 return 不再交付/掉落完整球。
- `ActiveDefenseSystem` 非 `BallPhysicsCore` 弹药回退构造 `BallProjectile` 时补齐 damage/weight/toughness/bounce。
- 新增 `BallThrowDurabilityCostTest`；离线全量测试通过；部署 `2.0.0.49.jar` 并移除 `2.0.0.48.jar`。

## 2.0.0.48 —— 支持球堆装填主动防御球筒（2026-12-25）

- `ActiveDefenseTubeContents` 新增 `ballCountInSlot`：球堆按内部球列长度计数，普通球按堆叠数计数；`ammoPairs` 按实际球数计算；`consumeOnePair` 识别球堆并逐颗取出最低耐久的一颗，剩余球重新封装为球堆（空则清空），普通球保持原逻辑，同时扣 1 个火药。
- `ActiveDefenseTubeMenu` 新增 `computeClusterInsertCount` 与 `tryInsertFromClusterIntoSlot`：上行球槽允许放入不超过每格上限的球堆，右键拆入 1 颗、左键/Shift 批量拆入至上限，按空槽/已有球堆/普通球三种情形合并或转普通堆叠，并从来源球堆扣减；重写 `clicked` 拦截球堆点击，升级 `quickMoveStack` 支持球堆批量分流，阻止大球堆被原版点击硬塞。
- 新增拆入数量全分支与源码契约单测；离线全量测试通过；部署 `2.0.0.48.jar` 并移除 `2.0.0.47.jar`。

## 2.0.0.47 —— 拦截碰撞即时扣除耐久、不坚固球即时碎裂与完整命中效果（2026-12-25）

- `ProjectileDamageLogic` 新增 `InterceptDurabilityResult` 与 `computeInterceptDurability`：永久坚固 `-1` 不扣不碎，不坚固 `<=0` 碰撞即碎，有限坚固扣除 `1 + max(0, extraCost)`，归零即碎。
- `BallPhysicsCore` 新增 `tryTriggerHellfireOnceAt(level, hitPos)`，原 `tryTriggerHellfireOnce` 委托到球当前位置；重写 `handleActiveDefenseIntercept`：先补掷骰并同步位置，补全【狱火】【脉冲】【尖刺】【尖啸】【引雷】【粘附】、本球材质命中音与拦截音；按上述判定即时扣除耐久/碎裂，碎裂时发送 `ParticleTypes.ITEM` 粒子并调用 `burst()`，未碎裂的【头皮屑】启动标准 5 秒喷烟，移除旧的 `tryAnchorStickSmoke` 与 `consumeDurability` 调用。
- 即时拦截与其它弹射物偏转现在同时设置 `hasImpulse`（26.3 以反射兼容字段，实际以 `setDeltaMovement` + `needsSync` 为保证）、`needsSync`，并对被拦敌方【智慧】球清零 `wisdomLockedTargetId` / `wisdomLockedTicks`。
- 新增拦截耐久全分支与源码契约单测；离线全量测试通过；部署 `2.0.0.47.jar` 并移除 `2.0.0.46.jar`。

## 2.0.0.46 —— 修复主动防御球筒计数显示与解析预判即时拦截（2026-12-25）

- **计数显示/同步**：`ActiveDefenseTubeDecorator.DECORATION_HEIGHT` 由 24 改为 18，新增 `isWithinViewport`，快捷栏槽位恢复显示；颜色显式 `0xFFFFFFFF` / `0xFFAAAAAA`。`ActiveDefenseTubeContents` 紧凑构造对非空 ItemStack 做 `.copy()`，并按槽位长度与 `ItemStack.isSameItemSameComponents` + count 重写 `equals/hashCode`。`ActiveDefenseTubeMenu` 容器维护 `liveSlots` 镜像，get/remove/set/setChanged/clear 全部即时 `syncToStack()` 并 `playerInventory.setChanged()`，修复 Shift 合并堆叠时不写回组件的问题。
- **拦截重构**：`ActiveDefenseSystem` 新增解析预判 `solveIntercept` 与 `InterceptSolution`，移除 `scale(2.0D)` 硬编码；单弹射物按 UUID 永久只尝试一次（200 刻清理超过 1200 刻旧记录）；完整过滤静止箭、已落定/空爆/拦截球、钓鱼钩、经验瓶、友方弹射物与受保护的玩家弹射物；原版弹药回退 `new BallProjectile`；计算交汇点，`timeTicks <= 1.25` 时撒 5 颗 CLOUD 轨迹粒子并立即结算偏转/词条/额外 50 点耐久，否则交给无节流连续扫掠；同一刻允许多个目标逐一拦截。
- **碰撞扫掠**：`BallPhysicsCore` 新增 `resolveImmediateActiveDefenseIntercept`，在交汇点即刻令拦截球与目标弹射物偏转并触发拦截结算；`tick` 对未结算主防拦截球或速度平方 > 4 的球解除 4 刻碰撞节流；球与其它弹射物查询框改为 `new AABB(from, this.position()).inflate(contact + 1.0D)` 整段胶囊，主防拦截球接触半径放宽至 0.9D 并跳过球间 id 顺序限制。
- **测试**：新增 `isWithinViewport`、内容值相等/防御性拷贝、`solveIntercept` 迎面/侧飞/静态靶以及源码契约断言；离线全量测试通过；部署 `2.0.0.46.jar` 并移除 `2.0.0.45.jar`。

## 2.0.0.45 —— 修复主动防御球筒 UI 错位与原版空槽轮廓（2026-12-24）

- 修复 `ActiveDefenseTubeScreen` 直接整张 `generic_54.png` 顶部拼接导致的玩家背包框错位：改为标题栏+2 行箱子（0..53）与原版玩家背包（v=126、高 96）两段拼接，GUI 高度 150。
- 修正 `ActiveDefenseTubeMenu` 四个 Y 常量（18 / 36 / 67 / 125），新增 `slotLeftX(int barrels)` 按原版整格公式水平居中（9 联→8 … 1 联→80），并用它替换旧的 `left` 计算。
- 联装数不足 9 时先用原版灰底抹掉多余凹槽，再逐格贴回居中有效的 18×18 原版单槽贴图；空槽轮廓按 `slot.x, slot.y` 原位绘制（不再减 1）；删除重写的 `extractLabels`，消除标题重影。
- 空槽轮廓图已由猫猫替换为 MC 26.3 原版雪球/火药单色轮廓，本版未修改这两张图。
- 新增 `activeDefenseTubeLayout` 布局单测（4 个 Y 常量、5 个槽位 X、源码契约）。

## 2.0.0.44 —— 狱火修复 + 尖啸 PVP + 球/弹射物碰撞 + 主动防御球筒（2026-12-24）

- **狱火修复**：`ProjectileDamageLogic` 新增 `effectiveVolleyAge`；`BallPhysicsCore` 新增 `airburstReleaseTick`/`airburstVolleyId` 并同步 NBT，空爆子球同批免撞改用释放龄与批次 ID；命中实体与方块时把精确撞击点传给狱火溅射。`BallHeatHelper` 新增 4 参重载，方块加热前只对中心位置做一次 `ServerProtectionGuard.canPlaceOrModifyBlock` 检查，批量写热量后统一 `markDirty()`；`ProspectingHeatData` 条目上限扩容至 16384 并新增不标脏的 `addHeatRaw`。
- **尖啸 PVP**：`BallExtraTraits.shouldSkipShriekTargetByPvp` 接入 `shriekSegment`、`shriekImpactOnly`、`shriekPathOnly` 三处生物循环，玩家目标受 PVP 保护拦截。
- **球 ↔ 弹射物碰撞**：`ProjectileDamageLogic` 新增 `computeProjectileDeflection` 沿法线一维弹性解算并保证被保护方向翻转外推；`BallPhysicsCore.collideWithNearbyBalls` 统一同批免撞与主防拦截球旁路，新增与非 `BallProjectile` 的其它 `Projectile` 连续线段碰撞、速度偏转与穿透防护；主动防御拦截成功时结算狱火/脉冲/尖刺/尖啸/头皮屑并按配置扣除 50 点耐久。
- **主动防御球筒**：新增 `ActiveDefenseTubeContents`（Cod​​ec/StreamCodec 注册为 `ModComponents.ACTIVE_DEFENSE_TUBE_CONTENTS`）、`ActiveDefenseBallTubeItem`、`ActiveDefenseTubeMenu`、`ActiveDefenseTubeScreen`、`ActiveDefenseTubeDecorator`、`ActiveDefenseCurioAccess`、`ActiveDefenseSystem`；注册 1/3/5/7/9 联装物品与创造栏、模型/语言/Curios 三槽标签；新增主防配方（7139 铁锭 + 46 活塞 + 2 侦测器）与 4 张联装升级配方；`BallTubeUpgradeRecipe` 合并内容与 500 基础耐久；界面空槽绘制猫猫新绘 7 张贴图中的两张槽位轮廓，右下角装饰器显示弹药组数并做 16×24 越界保护。
- **配置**：新增 `activeDefenseRadius=5.0`、`activeDefenseSpeedMultiplier=10.0`、`activeDefenseInterceptToughnessCost=50`、`activeDefenseMaxSlotStack=2`。
- **测试与部署**：新增 `BallAirburstHellfireBlockHeatTest`、`ActiveDefenseAndDeflectionTest`；离线全量测试构建通过；部署 `2.0.0.44.jar` 并移除 `2.0.0.43.jar`（未修改猫猫已落盘 7 张贴图）。

## 2.0.0.43 —— 【照明】与【荧光】区域融合批量扫描及动态光源网格优化（2026-12-24）

- **【照明】区域融合**：`BallIlluminate.tick` 改为 O(1) 登记进按维度缓冲 `PENDING_BY_DIM`，新增 `LevelTickEvent.Post` 统一处理；同刻按 `(体素键, owner UUID)` 去重并用 `groundCache` 缓存 48 格地面射线；新增 `sampleVoxelKey`、`clusterIntersectingBounds`、`unionBounds` 纯逻辑，按 4 格 pad 将相交区域融合为连通簇，每簇仅 1 次大 AABB 实体查询，`illuminatedThisTick` 去重后每只生物仅施加一次发光效果/刷新到期/变色同步/2 颗阵营粒子。
- **【荧光】动态光源网格融合**：`BallLightManager` 新增 `LIGHT_CELL_SIZE=3`、`LIGHT_HOLD_TICKS=4`、`MAX_LIGHT_UPDATES_PER_TICK=24`、`lightCellKey`、`shouldExpireLightCell`；`tickFluorescence` 改为按维度缓冲登记；`LevelTickEvent.Post` 按 3×3×3 粗网格共享 15 级光源，已有光源仅刷新活跃刻，失覆盖滞留 4 刻后回收，单维度单刻最多 24 次放置/拆除，所有 `setBlock` 使用 flag 2；发光扫描每 5 刻按区域聚类并去重，同批生物仅施加一次。
- **缓存与拖尾限频**：`BallIlluminate`/`BallLightManager` 提供 `clearRuntimeCaches` 并接入 `BallPhysicsCore.clearRuntimeCaches`；`redstoneTrailTick` 对 `isMultishotSide` 子球拖尾间隔由 2 刻降为 6 刻（主球仍为 2 刻）。
- **测试与部署**：新增 `BallLightClusterOptimizationTest` 覆盖聚类/并集、粗网格负坐标与过期判定、全部源码契约；离线全量 285 例通过；部署 `2.0.0.43.jar` 并移除 `2.0.0.42.jar`。

## 2.0.0.42 —— 球筒贴图方向调整（2026-12-24）

- 所有球筒、联装球筒与空爆球筒贴图已逆时针旋转 90°，炮口统一朝向物品栏左上（仅资源贴图调整，未改动 Java 源码）。

## 2.0.0.41 —— 词条联动与 MC 26.3 `damageCooldownTime` 全面修复（2026-12-24）

- **【尖啸】全面联动**：`BallPhysicsCore` 新增 `tryTriggerHellfireOnce(ServerLevel)` 跨包入口；`BallExtraTraits` 新增 `shouldTriggerAncientOnShriekHurt`、`shouldAvoidSameSideByKindness`、`isProtectedByKindness` 与 `shriekHurtWithTraits`，让尖啸路径/落点伤害接入【远古 N】【狱火 X】【唤魔】【电击 N】【熔融】【魔法】【敛财】【封印】【金光闪闪】【招蜂引蝶 N】【尖刺】；路径/落点每次仅首个触发实体允许生成类词条（`pathSpawnUsed/impactSpawnUsed`），粘附冲击波与虚影路径不额外生成实体，并在唤魔移除球后立即中止；尖啸三条生物循环补【善良】同阵营避友。
- **MC 26.3 无敌帧统一**：`shriekHurt` 改为返回 `boolean`，普通与末影龙部件分支在结算前后清零 `damageCooldownTime` 与 `invulnerableTime`（虚影通道同步保存/恢复龙冷却，普通虚影通道走 `hurtWithContext` 返回值）；`BallShockChain` 保存/清零/失败还原 `damageCooldownTime`；`AncientExecutionTracker` 补处决前清零并新增 `onAncientHit(level, ancientThreshold, killer, victim)` 重载；`MobBallSpecials` 改用 `BallWisdomHelper.isInInvulnerableFrame(victim)` 并在 `onDamagePost` 补接【远古 N】。
- **范围词条【善良】避友**：`BallThunder` 的 `release` 范围/单体伤害与 `collect` 候选过滤均跳过同阵营目标；`BallHeatHelper.triggerHellfireSplash` 对同阵营生物跳过热量注入。
- **【滚雪球】合并补齐**：`BallSnowballHelper` 新增 `hasMergeableSpecialTraits`、`mergeHellfire`、`mergeAncientThreshold`；`mergedProfile` 早退改用新判断（覆盖引雷/熔融/狱火/远古等），并合并狱火与远古阈值。
- **【粘附】三缺口修复**：`BallStickHelper` 命中支持 `EnderDragonPart`（原子龙部件清零冷却后还原速度并继续词条）、普通/虚影通道统一走各自无敌帧处理；【封印】补玩家安全门，【敛财】兼容无 LivingEntity 主人的发射器来源。
- **测试与部署**：新建 `BallTraitSynergyRegressionTest` 覆盖纯逻辑全分支与全部源码契约；离线全量 282 例通过；部署 `2.0.0.41.jar` 并移除 `2.0.0.40.jar`。

## 2.0.0.40 —— 修复【智慧】卡在怪碰撞箱内 0 伤害抽搐（2026-12-24）

- **统一可命中门控**：`BallPhysicsCore` 新增 `isPiercingIgnored(Entity)` 与 `canWisdomHitTarget(Entity)`（目标为 null、已在 `piercingIgnoreEntityIds` 或 `canHitEntity` 返回 false 时一律拒绝），并将 `markEntityHitCooldown` 改为包内可见；新增 `wisdomOverlapTicks` 并在 `clearWisdomOrbitState()`、`onHitEntity()` 清锁处归零。
- **全链路接入**：`BallWisdomHelper` 的 `tryWisdomLock`（怪物主人目标分支与主扫描）、`findHigherTierTarget`、`tickOrbit` 的 `switchTarget` 扫描、`steerLockedTarget` 开头有效性检查全部接入 `!ball.canWisdomHitTarget(...)`，避免锁定穿透免疫/不可命中的目标导致每刻 180° 抽搐且 0 伤害。
- **重叠脱离兜底**：`BallWisdomHelper` 新增 `WISDOM_OVERLAP_STALL_LIMIT=3`、`canWisdomLockCandidate`、`shouldReleaseOverlapStall`；`steerLockedTarget` 在制导转向前检测球与目标碰撞箱 `inflate(0.1)` 重叠，连续 3 刻仍重叠则释放锁、`markEntityHitCooldown(target)`、沿远离目标方向以不低于 0.6 的速度弹开并同步；离开重叠则重置计数；`releaseLock`、`lockOnto`、`launchOrbitStrike` 均清零重叠计数。
- **测试与部署**：`BallWisdomIFrameHoverTest` 新增 `canWisdomLockCandidate` 全分支、`shouldReleaseOverlapStall` 阈值与源码契约断言；离线全量 278 例通过；部署 `2.0.0.40.jar` 并移除旧 `2.0.0.39.jar`。

## 2.0.0.39 —— 【智慧】重锁再武装【尖啸】+ 空爆防钻方块 + 粒子清晰度优化（2026-12-24）

- **尖啸重武装**：`BallWisdomHelper` 新增 `WISDOM_SHRIEK_REARM_COOLDOWN_TICKS=4` 与纯函数 `canRearmShriekOnWisdomLock`；`lockOnto` 末尾及 `launchOrbitStrike` 的 free 分支末尾调用 `ball.tryRearmShriekFromWisdom`。`BallPhysicsCore` 新增 `wisdomShriekRearmCount`、`lastShriekTriggerTick` 与 `tryRearmShriekFromWisdom(ServerLevel)`：首次尖啸空放后记录触发刻并清除普通追踪锁，之后被【智慧】重新锁定/转向时在冷却与总次数（封顶 `profile().wisdom()`、含尖啸/非沉默/非展开/非粘附/非喷烟/非回归门禁）校验通过后重置 `shriekFired/shriekDone` 重新武装，避免一次放空永久退化。
- **空爆防钻方块**：`BallTubeLogic` 新增 `AIRBURST_WALL_MARGIN=0.35`、`AIRBURST_MIN_EXPAND_RADIUS=0.25` 与 `clampedAirburstRadius`；`triggerAirburst` 对每个子球方向用 `ClipContext` 探测到方块距离，按墙面安全余量钳制正十二面体展开半径（极近墙保底 0.25 格）；`tick()` 的 `RELEASE` 分支落位前加入 `noCollision` 自由空气兜底（沿 `-releaseDir` 最多退 4 步、每步 0.35 格，仍碰撞回退 `airburstStageOrigin`），防止解除沉默瞬间卡入方块导致尖啸 0 格截断。
- **粒子与测距**：`BallExtraTraits.shriekSegment` 的 `multishotSide` 短段音波粒子密度改为 `Math.max(3, (int) (from.distanceTo(end) / 1.5D))`；`BallWisdomHelper.findShriekWisdomTarget` 统一使用 `candidate.getBoundingBox().getCenter()` 作为测距中心（`isShriekCandidateInRange(point, candCenter, wisdomRadius)` 与距离排序一致）。
- **测试与部署**：`BallShriekWisdomRefractTest` 新增 `canRearmShriekOnWisdomLock` 全分支及源码契约；`BallTubeTest` 新增 `clampedAirburstRadius` 无墙/靠墙/极近保底断言与源码契约；离线全量 276 例通过；部署 `2.0.0.39.jar` 并移除 `2.0.0.38.jar`。

## 2.0.0.38 —— 空爆子球三阶段改造：沉默展开正十二面体 → 顶点停顿 → 原速齐射（2026-12-24）

- **正十二面体几何与阶段纯逻辑**：`BallTubeLogic` 新增 `dodecahedronCircumradius(edgeLength)`（R = a·√3·φ/2，a=2 时约 2.8025 格，20 个顶点恰好 30 条棱长 2.0）、`AirburstStagePhase{EXPANDING,PAUSING,RELEASE}`、`AirburstStageStep` 与 `computeAirburstStageStep`（匀速直线到顶点 → 顶点精确停顿 → RELEASE）。
- **配置**：`Config.ball_tube` 新增 `airburstDodecahedronEdgeLength=2.0`（0.5..16.0）、`airburstExpandTicks=8`（1..100）、`airburstPauseTicks=6`（0..100）及 getter。
- **核心状态机**：`BallPhysicsCore` 新增同步字段 `DATA_AIRBURST_STAGING` 与 `isAirburstStaging/setAirburstStaging`、服务端阶段字段（origin/dir/speed/radius/ticks/expand/pause）与 `startAirburstStaging`；`triggerAirburst` 改为让每颗子球从母球位置沿分配方向启动沉默展开（保留 `multishotSide`、初始耐久及全部属性继承）。
- **tick 三阶段**：紧接 replay 检查后先驱动空爆阶段——客户端按同步速度推进位置并保持无重力/无碰撞；服务端逐刻按 `computeAirburstStageStep` 展开、顶点停顿，RELEASE 时解除沉默/恢复物理重力、清空阶段字段并调用 `shoot` 原速齐射，本刻穿透执行常规 tick 让【尖啸】/【智慧】等词条正常爆发。
- **全链路沉默防护**：`canHitEntity`（自身与对方）、`hitTargetOrDeflectSelf`、`onHit`、`onHitEntity`、`collideWithNearbyBalls`、`canEnterSettledState`、`getAirDrag` 均对 staging 状态生效；实体 NBT 持久化 `rc_airburst_staging` 及 origin/dir/speed/radius/ticks/expand/pause，读档缺 origin/dir 时安全解除沉默。
- **测试与部署**：`BallTubeTest` 新增正十二面体顶点/30 棱几何验证、三阶段步进（8 刻展开 + 6 刻停顿 + RELEASE）与源码契约断言；离线全量 273 例通过；部署 `2.0.0.38.jar` 并移除旧 `2.0.0.37.jar`。

## 2.0.0.37 —— 【尖啸】未被阻挡时射程上限调整为 64 格（2026-12-24）

- `Config.shriek.maxRange` 默认值由 `256.0` 改为 `64.0`（保持可配置范围 `8.0..4096.0`）；`BallExtraTraits.SHRIEK_MAX_RANGE` 常量及注释同步为 `64.0D`，并更新 `FlailHeadEntity` 相关说明，明确未被方块阻挡时沿射线最多 64 格收尾，撞墙仍按实际碰撞点结算与反射。
- 同步测试客户端旧配置 `rotation_craft-startup.toml` 的 `maxRange = 256.0 → 64.0`，避免 NeoForge 保留旧值覆盖新默认值。
- `BallShriekWisdomRefractTest` 增加默认 64 格断言；离线全量 270 例通过。

## 2.0.0.36 —— 修复【尖啸】+【智慧】追踪与折射失效（2026-12-24）

- **远距候选与视线**：`BallWisdomHelper` 新增纯函数 `isShriekCandidateInRange`（严格以当前射线点 `point` 为圆心判断智慧半径）与 `findShriekWisdomTarget`，移除原 `steerToward` 的 64 格发射点距离门，补上从当前射线点到候选包围盒中心的方块视线 `ClipContext` 检测（仅 MISS 可选），保留排除集与 `isBetterCandidate` 优先级排序；`steerToward` 直接委托 `findShriekWisdomTarget` 并返回指向目标胸口中心的单位向量。
- **统一接口**：`BallPhysicsCore` 新增 `public int getWisdomRemainingForShriek()`（未初始化 -1 按 profile 智慧次数计算，最低 0），供尖啸读取本趟智慧折射额度。
- **撞墙反射顺序**：`BallExtraTraits` 新增 `computeShriekPostBounceDir(incomingDir, faceNormal, steeredDir)` 与 `projectOntoSegment`；撞墙时先按入射方向做镜面反射得到离墙起点，再以 `steerPathWithExclude` 判断追踪方向，只有追踪方向确实朝向墙外（dot > 0.05）才采用，否则回退镜面反射，修复先转向后反射导致射回地下/墙内的问题。
- **空中追踪与连锁折射**：重构 `shriek()` 射线循环，维护 `shriekVisited`、`wisdomRefractLeft`、`wisdomRefractTotal = max(SHRIEK_WISDOM_MIN_SEGMENTS, getWisdomRemainingForShriek())`、`maxSteps = maxBounces + total*2 + 2`，每步先检索智慧：
  - 分支 A：当前射线点半径内有未访问目标则直接朝目标胸口夹取并折跃命中、记入 visited、扣折射额度；未撞墙且仍有射程与穿透额度时消耗穿透并推进到目标中心继续连锁下一只；
  - 分支 B：沿当前段胶囊扫描中途进入智慧半径的目标（`projectOntoSegment` 取最小 t、垂直距离 ≤ wisdomRadius、拐点到目标无遮挡），段截断到拐点并以 `triggerImpact=false` 只铺音波路径与路径伤害，下一轮由分支 A 折向贯穿，实现怪群间连锁折射。
- **空中不误爆**：`shriekSegment` 新增 `triggerImpact` 参数，仅 true 时结算落点 10 格范围伤害、debuff、`WARDEN_SONIC_BOOM` 音效与 `shriekBurst` 球壳粒子；空中折射拐点传 false。
- **测试与部署**：新建 `BallShriekWisdomRefractTest` 覆盖反射方向优先级、投影、远距候选范围与源码契约；离线全量 270 例通过；部署 `2.0.0.36.jar` 并移除 `2.0.0.35.jar`。

## 2.0.0.35 —— 粘附、尖刺与逆流虚影独立无敌帧同步适配 MC 26.3 `damageCooldownTime`（2026-12-24）

- **全仓补齐**：同步修复 4 处仍仅操作旧 `Entity#invulnerableTime` 的无敌帧逻辑，全面兼容 MC 26.3 `LivingEntity#damageCooldownTime`：
  - `BallStickHelper.stickStrikeInner`：伤害前同步清零 `living.damageCooldownTime = 0`。
  - `BallStickDamageGuard.onIncomingDamage`：伤害前同步清零 `event.getEntity().damageCooldownTime = 0`。
  - `DripstoneShard`：判断 `living.damageCooldownTime > 0 || living.getInvulnerableTime() > 0`，并保存/清零/失败恢复 `damageCooldownTime`。
  - `PhantomIFrameTracker.hurtWithIndependentIFrames`：在 `try/finally` 前后同步保存/清零/恢复 `target.damageCooldownTime`。
- **测试**：`BallWisdomIFrameHoverTest` 新增 `mc263DamageCooldownContracts` 覆盖上述 4 处源码契约。

## 2.0.0.34 —— 修复 MC 26.3 无敌帧字段迁移导致【智慧】球壳环绕第 0 刻退出的致命问题（2026-12-24）

- **根因定位**：反编译 MC 26.3 `LivingEntity` 字节码确认，原版受伤无敌帧已从 `Entity#invulnerableTime` 迁移至 `LivingEntity#damageCooldownTime`（受伤时置 `20`，`> 10` 拦截伤害）；`Entity#getInvulnerableTime()` 受伤后恒为 `0`，导致 `BallWisdomHelper.tickOrbit` 在进入环绕的第 0 刻就误判无敌帧已结束、立刻退出环绕重击，`BallPhysicsCore.onHitEntity` 的 `targetWasInIFrame` 也恒为 `false`。
- **修复**：`BallWisdomHelper` 新增 `effectiveInvulnerableTicks(damageCooldownTime, entityInvulnerableTime)`、`invulnerableTicksOf(LivingEntity)` 与 `isInInvulnerableFrame(LivingEntity)`，统一取 `Math.max(entity.damageCooldownTime, entity.getInvulnerableTime())`；`BallPhysicsCore.onHitEntity` 改调 `BallWisdomHelper.isInInvulnerableFrame(iFrameCheck)`。
- **测试**：`BallWisdomIFrameHoverTest` 补充 `effectiveInvulnerableTicks` 与 `damageCooldownTime` 源码契约断言。

## 2.0.0.33 —— 【智慧】球壳环绕 3D 散开、丝滑步进与防擦地精修（2026-12-24）

- **平射叉积散开修复**：`BallWisdomHelper.computeOrbitAxis(rel, bounce, seed)` 在叉积退化或接近纯水平（`|cross.normalize().y| < 0.15`）时统一启用 `seed`（黄金角方位角 + 6.3°~18° 倾角 + 奇偶正反旋向）散开，并把最大轨道倾角从 25° 收紧到 18°（`MIN_ORBIT_AXIS_Y=cos(18°)`），彻底避免多球平射时挤在同一条擦地平面。
- **丝滑角步进与防擦地钳位**：新增 `ORBIT_MAX_THETA_PER_TICK=0.135π`（约 24.3°/刻）、`ORBIT_MIN_THETA_PER_TICK=0.18`（约 10.3°/刻），`computeOrbitNextPos` 新增 6 参重载支持 `minY` 底部安全高度钳位（保持 3D 球壳半径严格等于 2.0）；`tickOrbit` 传入 `target.getY() + 0.35D`，并在目标失效/死亡/卸载时同步清理 `clearOrbitStrikeReservation`。
- **环绕免除空气阻力**：`BallPhysicsCore.getAirDrag()` 对 `this.isWisdomOrbiting()` 返回 `1.0F`，消除原版 `applyInertia()` 的 `0.99` 减速导致的客户端/服务端位置偏移与微抖。
- **测试**：更新 `BallWisdomIFrameHoverTest`（18° 倾角、6 个不同 `seed` 的平射轴互不相同、丝滑角速度区间、`minY` 钳位恒定 2.0 半径、近距平滑扩张与新源码契约）。

## 2.0.0.32 —— 【智慧】多球环绕随机轮流突袭 + 3D 散开 + 防互撞（2026-12-24）

- **单目标随机轮流突袭**：`BallWisdomHelper` 新增 `ORBIT_STRIKE_RESERVATION_TICKS=10`、`WISDOM_ORBIT_MAX_TICKS=240`、`selectRandomOrbitStrikerIndex`、`isOrbitStrikerReservationActive` 与按维度隔离的 `ORBIT_STRIKE_RESERVATIONS`（WeakHashMap）预约表；`tickOrbit` 保留 2 格内其他目标转火为最优先，在目标无敌帧结束时从当前环绕该目标的候选球中随机仅派 1 颗 `launchOrbitStrike` 俯冲，其余继续留在 2 格球壳等待下一轮，突袭预约 10 刻内防止重复派球。
- **3D 立体散开**：`computeOrbitAxis` 新增 `seed` 三参重载（两参兼容委托 seed 0），共线退化时按实体 ID 生成倾角约 6°~25°、正反旋向交替的分散轴；`enterOrbit` 使用 `ball.getId()` 计算轴，避免多球同向齐射叠成一颗。
- **禁止环绕球互撞**：`BallPhysicsCore.canHitEntity` 对 `BallPhysicsCore` 分支增加 `this.isWisdomOrbiting() || otherBall.isWisdomOrbiting()` 直接屏蔽；`ballTickPost` 在环绕时跳过 `collideBallsTick()`；`collideWithNearbyBalls` 遍历其他球时跳过任一方处于环绕态的碰撞。
- **命中清理预约**：`onHitEntity` 在 `hurt == true` 且命中 `LivingEntity victim` 时调用 `BallWisdomHelper.clearOrbitStrikeReservation(serverLevel, victim.getUUID())`，让后续目标未被命中时不再被残留预约阻塞。
- **测试**：`BallWisdomIFrameHoverTest` 新增随机索引边界、预约有效期、三参轴分散/正反旋向与源码契约断言；全量 265 例通过。

## 2.0.0.31 —— 修复【智慧】半径 2 格球壳环绕未生效（2026-12-24）

- **智慧次数懒初始化**：`BallPhysicsCore` 新增 `ensureWisdomUsesInitialized()`，在 `rollTraitsOnce()`、`onHitEntity()` 伤害/环绕判定前及 `ballTickPost()` 初始化位置调用；修复首次直击时 `wisdomUsesLeft == -1` 导致 `shouldEnterOrbitAfterHit` 的“仍可追踪”判定恒为 false、无法进入环绕及影响发光倍率的问题。
- **环绕轴倾角钳制**：`BallWisdomHelper.computeOrbitAxis` 在叉积退化时直接返回竖直轴 `(0,1,0)`；并对一般轴把 `|y|` 钳制到 `MIN_ORBIT_AXIS_Y=cos(25°)` 以上，确保轨道平面相对水平面倾角 ≤25°、半径 2 格最低点仅低于目标中心约 0.845 格，杜绝钻地。
- **球壳步进平滑**：`computeOrbitNextPos` 增加径向平滑扩张（`curDist + max(speed, 0.85)` 渐进到半径，最多 1~2 步）并把单刻角步进钳制到 `0.12..0.24π`，保留原始弹开速度存储于 `wisdomOrbitSpeed`，修复无敌帧窗口内大折线/径向瞬移。
- **环绕方块保护与客户端同步**：新增同步字段 `DATA_WISDOM_ORBIT_TARGET_ID`（默认 -1）及 `get/setWisdomOrbitTargetEntityId`、`isWisdomOrbiting`，在 `clearWisdomOrbitState`/`enterOrbit`/`clearOrbit` 维护双端 ID；`shouldIgnoreOrbitCenterCollision` 同时匹配服务端 UUID 与客户端同步 ID；`onHit` BLOCK 分支在 `isSettled()` 之后保护环绕态（翻转环绕轴、安全退墙、清速后 `return`，不触发 bounceOff/扣耐久）；`canEnterSettledState()` 对环绕态返回 false；`ModEntities.BALL` 的 `updateInterval(10)` 改为 `2`。
- **测试**：更新 `BallWisdomIFrameHoverTest`（轴倾角 ≤25°、球壳 2.0 多步稳定、高速单步 ≤0.25π、近距 0.4 格 1~2 步扩张、源码契约）；全量 261 例通过。

## 2.0.0.30 —— 【智慧】升级为「半径 2 格 3D 球壳轨道环绕」机制（2026-12-24）

- **Config.wisdom**：新增 `orbitRadius`（默认 `2.0`，范围 0.5..8.0）与 `orbitSwitchRadius`（默认 `2.0`，范围 0.5..10.0）及 getter `wisdomOrbitRadius()` / `wisdomOrbitSwitchRadius()`。
- **BallPhysicsCore**：新增球壳环绕状态字段 `wisdomOrbitTargetId / wisdomOrbitSpeed / wisdomOrbitAxis / wisdomOrbitTicks / wisdomOrbitFreeReattack / pendingWisdomOrbitTarget / pendingWisdomOrbitFreeReattack`，在 `setSettled(true)` 与 `resetThrowTraitFlags()` 清零；新增 `clearEntityRehitCooldown(Entity)`；三处碰撞门由 2.0.0.29 的无敌帧拦截改为 `shouldIgnoreOrbitCenterCollision`（仅环绕态屏蔽环绕中心，非环绕态正常撞击原版无敌帧高伤叠加）。
- **命中结算**：`onHitEntity` 记录 `targetWasInIFrame`，发光目标倍率延后清零（仅 `hurt == true` 才清 `wisdomUsesLeft/wisdomTargetGlowing`，否则恢复 `wisdomHitMultiplier=1`），命中后按 `shouldEnterOrbitAfterHit` 登记环绕目标（`hurt` 且仍可追踪，或 `!hurt && iFrame` 免费再攻）；反弹路径在 `bounceBack()` 取得真实速度后调用 `enterOrbit`，`friendlyBounced` / 穿透继续 / 破碎分支清空 pending。
- **BallWisdomHelper**：撤除 2.0.0.29 在 `lockOnto` / `steerLockedTarget` 的无敌帧提前 return；新增 `shouldEnterOrbitAfterHit`、`shouldIgnoreOrbitCenterCollision`、`computeOrbitAxis`、`computeOrbitNextPos`、`enterOrbit`、`tickOrbit`、`clearOrbit`；环绕半径 2 格、保留弹开速度且无重力，2 格内近距转火（排除中心/主人/载具/无敌帧/冷却并检查遮挡），无敌帧结束退出环绕并清防粘连冷却后以不低于原速再次锁定攻击（免费再攻分支不额外扣次数）；`stillTracking` 纳入环绕目标。
- **测试与配置**：`BallWisdomIFrameHoverTest` 更新为 2.0.0.30（纯函数分支、球壳半径与步进、源码契约）；全量 261 例通过。测试客户端 TOML 本版无新增配置项需同步。

## 2.0.0.29 —— 优化【智慧】：锁定目标处于无敌帧时保持无重力惯性漂浮、免碰撞伤害（2026-12-24）

- `BallWisdomHelper` 新增纯函数 `isInInvulnerableFrame(int)`（`invulnerableTime > 10`）与 `shouldBlockHitOnLockedIFrame(hasWisdom, isLockedTarget, targetInIFrame, isPhantomReplay)`，以及实体判定 `shouldIgnoreLockedIFrameCollision(ball, target)`（仅带【智慧】、锁定同一目标、目标处于无敌帧且非虚影回放时生效）。
- `BallPhysicsCore` 在 `canHitEntity`、`onHit`（实体碰撞）、`onHitEntity` 三处碰撞入口接入该护栏：无敌帧期间碰撞零伤害、不反弹、不扣耐久、不消耗发光倍率、不解除锁定。
- `lockOnto`：完成锁定记录与成就后，若目标处于无敌帧且非虚影回放，仅开启并保持 `setNoGravity(true)` 后直接 return，不清零/不改速度；`steerLockedTarget`：通过全部存活/加载/视线/超时校验后、转向计算前插入同样的无敌帧分支，仅 `setNoGravity(true)`、`wisdomNoTargetTicks=0`、`wisdomHitGrace=max(...,2)` 后 return，保持无重力惯性漂浮；无敌帧结束后恢复原有制导。转向时若球心与目标胸口 `aim` 几乎重合（`direction.lengthSqr() <= 1e-6`），用兜底单位方向 `(0,-1,0) * speed` 并 `needsSync=true` 确保立刻恢复命中。
- 新建 `BallWisdomIFrameHoverTest`：覆盖无敌帧阈值 11..20/0..10、`shouldBlockHitOnLockedIFrame` 全分支，以及三处碰撞入口、`lockOnto`/`steerLockedTarget` 无敌帧分支无 `Vec3.ZERO` 的源码契约；全量 258 例通过。

## 2.0.0.28 —— 修复联装/空爆球筒发射回响球丢失本体 + 空爆与尖啸协同 + 退墙 bug 修复（2026-12-24）

- **强加载票据与配额**：`BallPhysicsCore` 强加载票据申请改为 `this.returnToOwner && !this.multishotSide`，禁止多重射击/空爆的侧翼分身抢占玩家配额；`Config` 默认 `maxForcedChunksPerPlayer=12`、`maxForcedChunksPerLevel=64`。
- **尖啸射线模拟距离护栏**：`BallExtraTraits.clipToLoadedOnly` 沿途优先要求 `level.isPositionEntityTicking(p)`，起始 16 格内退回 `level.isLoaded(p)` 防误截，避免回响球尖啸把本体送入边缘休眠区块导致丢失。
- **空爆与【尖啸】/【忠诚】协同**：常规空气爆检测增加 `!homingBack && !shriekDone` 防回归途中误爆；`ballTickPre` 尖啸门禁增加 `!airburstSilenced`；尖啸算完 `shriekDone=true` 后若仍处于 `airburstArmed` 且未沉默/未移除/未粘附则立即在落点调用 `triggerAirburst`；`triggerAirburst` 非销毁分支清理 `homingBack=false`、`noPhysics=false`、`setNoGravity(false)`，保留扣除 20 耐久后的剩余耐久供【忠诚】/【空气动力球】沉默本体正常回收。
- **分身回响球粒子降载**：`shriekSegment` 对 `isMultishotSide` 球将 SONIC_BOOM 粒子间隔放宽为每约 2.5 格一颗；`shriekBurst` 新增 `lightweight` 重载，分身球 `points=8`、普通球保持 24；伤害/击飞/效果逻辑不变。
- **退墙修复**：`resolveSafeContactPos` 去掉 `noCollision` 的错误取反，改为返回第一个真正无碰撞的安全候选点。
- **测试与配置**：`BallTubeTest` 新增 2.0.0.28 源码防线断言；全量 255 例通过；同步更新测试客户端 `rotation_craft-startup.toml` 的 `maxForcedChunksPerPlayer=12`、`maxForcedChunksPerLevel=64`。

## 2.0.0.27 —— 空爆延时改为 1 秒 + 同步测试客户端旧配置（2026-12-24）

- `Config.ball_tube.airburstFuseTicks` 默认值由 `80`（4 秒）改为 `20`（1 秒）；`BallTubeTest` 增加默认值 20 的源码断言，并确认 `spreadDegrees` 默认 `10.0D`。
- 同步测试客户端旧配置 `D:\Minecraft\.minecraft\versions\26.3-NeoForge测试\config\rotation_craft-startup.toml`：`spreadDegrees = 15.0 → 10.0`、`airburstFuseTicks = 80 → 20`，防止 NeoForge 保留旧值覆盖新默认值。
- 全量 254 例测试通过。

## 2.0.0.26 —— 空爆子球初速调整为 1 倍基础初速（2026-12-24）

- `Config.ball_tube` 新增 `airburstChildVelocityMultiplier`（double，默认 `1.0`，范围 `0.1..20.0`，注释「空爆子球相对球基础物理初速的倍率」）及 getter `airburstChildVelocityMultiplier()`。
- `BallTubeItem`：母球出膛速度保持 `物理初速 × ballTubeVelocityMultiplier(3.0) × 极速倍率`；空爆子球 `armAirburst` 的重发射初速改为独立按 `profile.physicalVelocity() × airburstChildVelocityMultiplier(1.0) × swiftnessMul` 计算，不再沿用母球的 3 倍初速。
- `BallTubeTest` 补充断言：Config 存在该配置项且默认 `1.0D`；`BallTubeItem` 使用 `Config.airburstChildVelocityMultiplier()` 传入 `armAirburst(ball.getToughness(), airburstChildSpeed)` 且母球仍用 `Config.ballTubeVelocityMultiplier()`；全量 254 例通过。

## 2.0.0.25 —— 移除十一联装、偏转角改回 10°、修复联装配方拴绳漏判 + 新增「空爆球筒」系列（1/3/5/7/9 联装）（2026-12-24）

- **部分 A**：移除 `ball_tube_11` 的物品注册、物品/模型/配方 JSON、附魔标签、创造页与中英文本地化（对应 png 已由美术侧删除）；`Config.ball_tube.spreadDegrees` 默认改回 `10.0`；`BallTubeUpgradeRecipe` 修复 3×2 中 5 号拴绳格 `ry==0&&rx==1` 被误判为空导致联装无法匹配的 bug，并新增 `side` 字段（Codec/StreamCodec）复用同一序列化器支持普通/空爆两套联装配方；现有 4 份普通联装 JSON 补 `"side":"rotation_craft:ball_tube"`；JEI 扩展改为按 `side()/center()/result()` 动态渲染。
- **空爆球筒**：新增 5 件物品 `airburst_ball_tube / _3 / _5 / _7 / _9`（`new BallTubeItem(props..., barrels, true)`，不可堆叠、800 耐久、铁锭修复、UseEffects 免减速），`BATTLE` 创造页按 1/3/5/7/9 展示；`Config.ball_tube` 新增 `airburstChargeCapMultiplier=4`、`airburstChargeCostMultiplier=20`、`airburstFuseTicks=80`、`airburstProximityRadius=3.0`、`airburstToughnessCost=20`。
- **空爆逻辑**：`BallTubeItem` 扩展 `airburst` 字段/三参构造/isAirburst；装药上限 `base*4`（1/3/5/7/9 默认 4096/12288/20480/28672/36864）、单球消耗 `×20` 且仍吃【轻盈】；Tooltip 保持单行装药；空爆球筒生成 `BallPhysicsCore`（含多重射击侧翼球）时调用 `armAirburst(ball.getToughness(), baseSpeed)`（baseSpeed = 物理初速×3×极速），普通球筒不调用。`BallTubeLogic` 新增正二十面体 20 面心单位方向（8 立方顶点 + 12 矩形方向、中心对称）、`AirburstPlan`、`computeAirburstPlan`、`pickAirburstDirections`、`maxCharge`/4 参 `ballWeightCost`。
- **母球空爆机制（BallPhysicsCore）**：持久化字段 `rc_airburst_{armed,silenced,ticks,init_tough,speed}`；`armAirburst`；服务端 tick 引信计数（80 刻）与 3 格近炸扫描（排除主人/旁观/死亡）触发 `triggerAirburst`：按计划生成 1~20 颗 `BallProjectile` 分身子球（`setMultishotSide(true)`、不二次空爆、耐久≤初始、继承伤害/重量/弹性/强弩倍率/穿透/弩源、沿 20 面心方向以 3 倍初速 `shoot` 并加入世界），播放 `BALL_AIRBURST` 音效；永久坚固母球不扣耐久，普通母球扣 20 点（余 0 则 `discard()` 静默销毁，否则清速准备下落进入静止）；`airburstSilenced` 母球在 `canHitEntity`/`onHitEntity`/`onHit`/`consumeDurability`/`burst` 全线拦截（方块碰撞归零速度、不结算伤害/词条/掉落）。
- **资源**：`ModSounds.BALL_AIRBURST` + sounds.json `ball_airburst`（4 条 explode 音量 0.2）；空爆单管 shaped 配方（`I I / ICI / IDI`，C=iron_chain、D=dispenser）与 4 份 airburst 联装升级配方（side=airburst_ball_tube）；3 份附魔标签覆盖普通5件+空爆5件并清除 11 联装；20 份物品/模型 JSON；zh_cn/en_us 增加 5 个空爆名称与 `ball_airburst` 字幕；未改动任何 PNG。
- **测试**：`BallTubeTest` 更新为 10° 角度期望、断言 `ball_tube_11` 彻底清除、验证 `side/center/result` 配方与 5 号拴绳槽修复、空爆 4× 上限/20× 消耗（含轻盈）、正二十面体 20 方向、`computeAirburstPlan` 全分支、`pickAirburstDirections` 无放回，以及 10 贴图/20 模型/10 配方/音效/标签/本地化资源完整性；全量 254 例通过。

## 2.0.0.24 —— 头皮屑收尾清理 + 新武器系列「球筒」与「x 联装球筒（3/5/7/9/11）」（2026-12-24）

- **部分 A 头皮屑收尾**：`BallPhysicsCore.canHitEntity` 对球目标同时跳过 `isDandruffSpraying() || isStickActive()`；彻底移除死字段 `dandruffStickEndTick` 与全部引用，`tryAnchorStickSmoke` 仅保留 `shouldLaunchStickSmoke(dandruffStickStacks, isDandruffSpraying, isPhantomReplay)` 主路径（不满足直接 false）；`BallExtraTraits.shriek` 路径扫描同时过滤正在喷烟/正在粘附的球；`BallStickHelper.stickStrikeInner` 唤魔窃取成功时按 `FLAG_DANDRUFF` 释放攒层并 `startStickSpray` 一次性喷烟；`BasaltSmokeManager` 删除已无调用的 `onStick`、`shouldAnchorStickSmoke`、`syncEmitterPos`，`sprayCountForBurst` 注释修正为最多 120；基础烟幕半径 7~11 保持正常随机。
- **部分 B 球筒系列**：`ModComponents` 新增 `ball_tube_charge`（Codec.INT + VAR_INT）；`ModItems` 注册 `ball_tube / _3 / _5 / _7 / _9 / _11`（均 `stacksTo(1).durability(800).enchantable(1).repairable(IRON_INGOT)`，显式 `UseEffects(true,true,1.0)` 免拉弓减速）；`ModCreativeTabs.BATTLE` 按 1/3/5/7/9/11 展示；`Config` 新增 `ball_tube` 节（chargePerGunpowder=64、maxChargePerBarrel=1024、velocityMultiplier=3.0、cooldownTicks=10、spreadDegrees=15）。
- **BallTubeLogic**（纯逻辑）：火药一次灌满（缺口向上取整）、轻盈重量消耗、15° 中心优先/偶数右偏/多重射击最外侧±不重叠角度表、绕 up 右手旋转 3D 方向（正交化保证任意俯仰精确夹角）、CD 乘算下限 1、联装加权平均耐久。
- **BallTubeItem**：背包火药右键一次灌满 + `BUNDLE_INSERT` 音效（满药拦截）；单行装药 tooltip；右键即射（无上膛）：生存逐颗按重量校验装药，从副手球/球堆与收纳袋选中弹药补齐（不足即停、不白扣弹），写回装药、扣 1 耐久（走 `hurtAndBreak` 吃耐久附魔）、播放 `ModSounds.BALL_TUBE_FIRE`、施加乘算冷却与统计；创造不耗球/药/耐久齐射 `barrels` 颗；出膛位置前推 0.15，多重射击追加最外侧 2 颗 `isMultishotSide=true` 分身球（以第 1 颗真球副本为模板，发成就/不回收/落定碎/正常词条）；初速 = 球物理初速 × 3 × 极速，多发射击分身正确的强弩倍率不重复乘；【诸葛连弩】时 `startUsingItem` + `onUseTick` 冷却结束自动连发，弹药/火药耗尽 stopUsingItem。
- **联动**：`BallAmmo` 新增 5 参 `createProjectile(..., forceMultishotSide)`（4 参委托 `claimSideProjectile()` 零破坏）；`BallAmmoAutoLoader` 新增 `isBallLauncher` 放行球筒自动供弹与切走回收（`CrossbowItem.isCharged` 仅弩判定，LivingGetProjectileEvent 仅弩）；`BallPouchHud` 识别球筒显示弹药 HUD。
- **资源**：`ModSounds.BALL_TUBE_FIRE` + sounds.json 4 条 explode 音量 0.2；单管 shaped 配方 + 5 份 `BallTubeUpgradeRecipe` 自定义升级配方（3×2 摆法、耐久加权均值、装药求和封顶、复制中心附魔/修理成本）+ JEI `ICraftingCategoryExtension` 展示；`enchantable/crossbow`（新建）、`durability`、`vanishing` 全 6 件；12 份物品/模型 JSON；zh_cn/en_us 全部名称、tooltip、字幕；未改动任何 PNG。
- **测试**：新建 `BallTubeTest` 覆盖灌装/重量/角度/3D旋转/CD/耐久/资源标签完整性；`NetherSmokeAndGlowTest` 清理旧断言并加 2.0.0.24 部分 A 防线校验；全量 251 例通过。

## 2.0.0.23 —— 根治 super.tick() 触发 beginStick 后同刻掉进 ballTickPost() 误判落定截胡【粘附】（2026-12-24）

- **P0 根因修复**：`BallPhysicsCore.tick()` 在 `super.tick()` 后立即检查 `BasaltSmokeManager.shouldSkipPostTick(stickActive, isDandruffSpraying, isRemoved)`，任一为真即 return，不再让同刻刚 `beginStick()` 清零速度的球被 `ballTickPost()` 误判落定截胡；尖啸 `shriekExtraSteps` 多步循环同样在循环头与每次 `super.tick()` 后加拦截；`ballTickPost()` 入口再双保险拦截。
- **同类防线补齐**：`enterSettledState` 顶部 `if (this.stickActive) return;`；`tickNoGravityStall` 的 `hovering` 补 `&& !this.stickActive && !this.isDandruffSpraying()`；`collideWithNearbyBalls` 入口跳过 `stickActive`、遍历跳过 `other.isStickActive()`（与既有喷烟保护并列）；`BallExtraTraits.shriek` 路径实体扫描过滤正在喷烟球与同射手 5 刻内齐射球（`sameVolleyGraceBlocksHit`），防尖啸+粘附多重射击出膛即粘兄弟球。
- **BasaltSmokeManager**：新增纯函数 `shouldSkipPostTick`；`startStickSpray` 重排为先用 `SmokeCloud` + 循环 `applyStickBoost` 算出最终增强半径/强度，再播音效、执行云团上限淘汰、以最终大半径 `deflectCloud` 推旧云并发 `BasaltSmokePushPayload`，最后加入列表。
- **测试**：`NetherSmokeAndGlowTest` 新增 `skipPostTickAndP0Defenses`（8 种组合真值表、三处 shouldSkipPostTick 防线、enterSettled/悬空/碰撞/尖啸扫描源码校验、startStickSpray 顺序校验）；全量 243 例通过。

## 2.0.0.22 —— 修复多重射击齐射内讧导致烟幕大小不一 + 彻底拆清【粘附】→【头皮屑】两段式（2026-12-24）

- **齐射保护**：`ProjectileDamageLogic` 新增 `SAME_VOLLEY_GRACE_TICKS=5` 与 `sameVolleyGraceBlocksHit(selfTickCount, otherTickCount, sameOwner)`；同射手刚出膛齐射球前 5 刻互免碰撞/粘附，异射手/超时正常运行；`BallPhysicsCore.canHitEntity` 与 `collideWithNearbyBalls` 均接入该保护，并禁止命中/碰撞正在 `isDandruffSpraying()` 的球（自身喷射时 `collideWithNearbyBalls` 直接返回）。
- **两段式拆分**：`BallStickHelper.stickStrikeInner` 的【头皮屑】分支改为纯攒层 `ball.dandruffTriggered=true; ball.dandruffStickStacks++;`（不再提前 `onStick` 开喷）；`BallPhysicsCore` 新增 `dandruffStickStacks` 字段并在重置/喷射结束清零；`tryAnchorStickSmoke` 优先检查 `BasaltSmokeManager.shouldLaunchStickSmoke`，粘附彻底结束后以攒层数调用 `startStickSpray` 一次性从锚点喷满 5 秒，再置喷射态/锚点/结束刻并按需 pendingBurst；保留外部 `dandruffStickEndTick` 兜底兼容。
- **BasaltSmokeManager**：新增 `shouldLaunchStickSmoke(stickStacks, alreadySpraying, phantomReplay)` 与 `startStickSpray(level, anchorPos, owner, sourceBallId, stacks)`（按 stacks 循环 `applyStickBoost`）；`onStick` 等既有签名保留。
- **onHit 兜底**：`onHit` 顶部喷射早退后立即 `rollTraitsOnce()`（服务端），确保贴脸或第 0 刻碰撞时 `stickTriggered`/`FIRED_TRAITS` 已就绪。
- **测试**：`NetherSmokeAndGlowTest` 新增 `sameVolleyGraceAndStickStacks`（齐射 5 刻边界、异射手、shouldLaunchStickSmoke 各分支、源码接线）并更新旧 onStick 断言；全量 242 例通过。

## 2.0.0.21 —— 统一【粘附】+【头皮屑】触发顺序（方案 A）（2026-12-23）

- **方案 A 顺序**：首次碰撞先进入【粘附】（0.5 秒等待 → 逐刻判定并叠加烟幕），记录云团权威 `sprayEndTick` 到 `dandruffStickEndTick`；粘附结束（次数用完/目标消失/耐久耗尽）时若本趟叠过烟且未到期，球就地锚定（零速度、无重力、不可拾取、同步云团原点）把剩余烟幕喷完；喷完若需破碎（耐久耗尽/多重射击子球/`shatterOnSettle`）再真正 `burst()`，否则粘附沉默球轻弹恢复重力落地；0.5 秒等待内目标消失则 `stickSilenced=true`，此后 `enterSettledState`/`burst` 的普通【头皮屑】4 参判定恒 false 不再复活触发。
- **BasaltSmokeManager**：`shouldStartDandruffSpray` 保留 3 参并委托新增 4 参（含 `stickSilenced`）；新增 `shouldAnchorStickSmoke`、`shouldDetachAfterSpray`、`syncEmitterPos`；`onStick` 改为返回 `SmokeCloud`。
- **BallStickHelper**：从 `detachFromStick` 抽出 `finishStickForSmokeAnchor` 与 `applyStickDetachImpulse`；`detachFromStick` 顶部优先 `tryAnchorStickSmoke`；`stickTick` 扣耐久后增加 `ball.isDandruffSpraying()` 早退；`stickStrikeInner` 头皮屑分支记录 `max(dandruffStickEndTick, cloud.sprayEndTick)`；保留荧光/透镜/养育/尖啸/熔融等其余粘附词条。
- **BallPhysicsCore**：新增 `dandruffStickEndTick` 字段与复位；新增 `tryAnchorStickSmoke(level, forceBurst)`（含 `pendingBurst = forceBurst || multishotSide || shatterOnSettle`、同步发射原点）；喷射到期分支按 `shouldDetachAfterSpray` 轻弹或进入静止；`enterSettledState` 与 `burst` 改用 4 参并加粘附锚定拦截。
- **测试**：`NetherSmokeAndGlowTest` 新增 `stickSmokeOrderingAndSilenceGate`（4 参沉默拦截、3 参委托、锚定/脱离纯逻辑、源码接线校验）；全量 241 例通过。

## 2.0.0.20 —— 根治【头皮屑】粒子上限失效、原版 12288 拒收幽灵泄漏与多球并发哑火（2026-12-23）

- **三层根因**：MC 26.3 `ParticleGroup` 在 SINGLE_QUADS 队列 12288 起按平方概率静默拒收新粒子且不调用 `remove()`；被拒收/被 `clearParticles()` 清掉的粒子永久滞留 `ACTIVE_PARTICLES` 形成幽灵泄漏并反顶活粒子；2.0.0.19 放行多重射击后 3~9 球并发叠加原版粒子更易冲破 12288。
- **服务端层（BasaltSmokeManager）**：新增 `MAX_BURST_PARTICLES_PER_TICK=240`、`MIN_BURST_PARTICLES_PER_CLOUD=12`；`sprayCountForBurst` 精简为 `clamp(round(radius*5.0*intensityScale),32,120)`（半径 9/强度 1 每 2 刻 45 颗，50 波 2250 颗）；新增纯函数 `scaleBurstCounts(demands,tickBudget,minPerCloud)`；`onServerTick` 先收集本刻满足 `now <= sprayEndTick && (now-sprayStartTick)%2==0` 的云团与需求，统一预算公平分配后发送 S2C 包，保证多球并发每团有烟且单刻总量受控；新增 `isStaleClientParticle` 心跳判定。
- **客户端层（BasaltAshParticle）**：`MAX_ACTIVE_PARTICLES=6000`（距原版 12288 保留 6288+ 余量）、`MAX_SPAWN_PER_CLIENT_TICK=360`；新增 `spawnClientTick/lastTickClientTick/tickedOnce` 心跳字段与 `pruneStaleParticles`（2 刻未 tick 判拒收幽灵、3 刻停滞判残留，暂停 nowTick 不增不误杀，回收时置 `removed=true` 并移出集合）；`spawnBurst` 先清理幽灵、按客户端刻限流 360，逐粒子 FIFO 淘汰最老粒子；保持 0.28~0.44 尺寸、4 帧贴图、随机旋转、lifetime 2400、虚空清理、末 20 刻淡出与推开逻辑不变。
- **测试**：`NetherSmokeAndGlowTest` 新增 `burstBudgetScaleAndStaleHeartbeat`（scaleBurstCounts 空/负/单球/3球零削减/9球比例/32球保底与总量、isStaleClientParticle 各分支含暂停、常量源码校验）并同步旧数值断言；全量 240 例通过。

## 2.0.0.19 —— 修复多重射击子球无法触发【头皮屑】与【唤魔】（2026-12-23）

- **【头皮屑】放行多重射击子球**：`BallPhysicsCore.burst()` 破碎前拦截条件移除 `&& !this.multishotSide`（保留 `&& !this.isPhantomReplay()`），多重射击射出的玄武岩/含头皮屑组合子球同样先锚定原地喷满 5 秒烟幕再碎裂；喷射期不可拾取、破碎时 `!this.multishotSide` 仍阻止掉材料与变形，零刷球漏洞。
- **【唤魔】放行多重射击子球**：`BallPhysicsCore` 命中窃取附魔条件与 `BallStickHelper` 粘附判定均移除 `multishotSide` 限制（保留 phantom 拦截）；新增纯逻辑 `BallEvocation.canAttemptEvocation(hasEvocation, multishotSide, phantomReplay)` 并接入两处调用，多项测试可验证。
- **其余下界新球**：狱火、下界合金【远古】、荧石【照明】+【荧光】本就不拦截 multishotSide，核查确认保持现状。
- **测试**：`NetherSmokeAndGlowTest` 新增 `multishotAllowsDandruffAndEvocation`（多发射击放行/虚影回放拦截的纯逻辑与源码条件校验）；全量 239 例通过。

## 2.0.0.18 —— 【头皮屑】精简单球喷烟量 + FIFO 淘汰防新球哑火（2026-12-23）

- **精简单波喷射量**：`BasaltSmokeManager` 新增纯函数 `sprayCountForBurst(radius, intensityScale) = clamp(round(max(0,radius)*7.5*max(0,intensityScale)), 48, 180)`；`onServerTick` 改为每 2 刻发 1 波（`(now - cloud.sprayStartTick) % 2 == 0`），普通半径 7~11 每波 52~82 颗，粘附增幅后视觉更猛且单波封顶 180，避免单球瞬间占满粒子池导致新球哑火。
- **FIFO 淘汰**：`BasaltAshParticle.ACTIVE_PARTICLES` 由 IdentityHashMap 集合改为 `LinkedHashSet`（严格插入顺序、add/remove/队头淘汰 O(1)）；`MAX_ACTIVE_PARTICLES` 设为 10000；`spawnBurst` 达上限时 `while (size >= MAX) ACTIVE_PARTICLES.iterator().next().remove()` 淘汰最老粒子，保证新球 100% 流畅喷烟；尺寸微调为 `0.28F + random*0.16F`（0.28~0.44 格）。
- **测试**：`NetherSmokeAndGlowTest` 新增 `sprayCountPerWaveSimplifiedAndFifo`（半径9/强度1→68 在 60~75 且 50 波远低于 10000、增幅更高且封顶 180、下限 48、LinkedHashSet/FIFO/0.28 尺寸/每 2 刻发包源码校验）并更新旧断言；全量 238 例通过。

## 2.0.0.17 —— 【头皮屑】修复粒子半空消失（落地再消 + 防原版队列驱逐）（2026-12-23）

- **粒子寿命与淡出**：`BasaltAshParticle` 寿命由 300 刻提升至 2400 刻（2 分钟安全兜底），任何高度（含粘附 32 格大烟幕）都能完整落到地面；阶段二增加虚空防泄漏 `if (y < level.getMinY() - 8) remove()`；移除半空 `progress > 0.85F` 淡出，改为仅寿命最后 20 刻（`age > lifetime - 20`）线性淡出。
- **防粒子池驱逐**：`MAX_ACTIVE_PARTICLES` 提升为 12000；`spawnBurst` 达上限改为硬拦截 `break`，不再概率降采样，避免冲破 MC 原版 16384 粒子池把半空老粒子挤掉。
- **服务端烟幕尾时长**：`BasaltSmokeManager` 新增纯函数 `tailTicksForRadius(radius) = min(2400, max(400, ceil(radius*2/FALL_PER_TICK)+60))`；`SmokeCloud` 构造、`applyStickBoost`、`deflectCloud`（半径增大时）统一使用 `sprayEndTick + tailTicksForRadius(radius)` 更新 `expireTick`，遮挡轮廓陪伴最上方粒子降落到底。
- **测试**：`NetherSmokeAndGlowTest` 新增 `tailTicksForRadiusMatchesRadius`（11 半径≥660、32 半径在 1920~2400、0/-5→400、超大→2400，粒子寿命/上限/虚空/末 20 刻淡出/硬拦截源码校验）并更新旧断言；全量 237 例通过。

## 2.0.0.16 —— 修复【粘附】对【头皮屑】增幅未生效 + 粒子尺寸回调（2026-12-23）

- **粘附增幅修复**：`BasaltSmokeManager.MAX_CLOUD_RADIUS` 放宽至 `32.0D`，新增 `STICK_RADIUS_STEP=2.5D`、`STICK_INTENSITY_STEP=0.30D`、`MAX_INTENSITY_SCALE=2.5D`；`SmokeCloud` 新增 `intensityScale=1.0D`，`emitterPos` 去掉 final（仅 `onStick` 跟随粘附球位置更新，`deflectCloud` 新烟推旧烟仍严禁修改）；新增 `applyStickBoost(cloud, ballPos, now, sprayTicks)`，同步扩半径/强度并更新 emitterPos/cloudCenter/sprayEndTick/topY/expireTick/lastTick；`onStick` 已有同源活跃云团直接增幅，首次粘附 `startSpray` 后紧接再 `applyStickBoost` 一次；喷射计数改为 `clamp(round(radius*26*intensityScale), 180, 520)`，使增幅可见。
- **粒子尺寸回调**：`BasaltAshParticle` 尺寸从 `0.48~0.84` 回调为 `0.26F + random*0.16F`（0.26~0.42 格），保留 4 帧不规则贴图、随机初始旋转、Y 极轴等面积均匀采样与 1.5 秒/格缓降。
- **测试**：`NetherSmokeAndGlowTest` 新增 `stickBoostAccumulatesToCap`（首次粘附 +2.5 半径/+0.30 强度并同步发射原点、连续 50 次累加至 32/2.5 封顶、`deflectCloud` 不改 emitterPos/sprayEndTick/topY）；全量 236 例通过。

## 2.0.0.15 —— 【头皮屑】4 帧不规则火山灰烟雾贴图 + 消除水平过密带（2026-12-23）

- **4 帧贴图切换**：`particles/basalt_ash.json` 改为 `rotation_craft:basalt_ash_0..3`（设计侧新绘 4 张 16×16 不规则烟絮，旧 basalt_ash.png 已删）；生成粒子随机 `sprites.get(random.nextInt(4), 3)`；构造时赋予随机初始旋转 `roll = oRoll = random*2π`，消除视觉重复规律。
- **消除水平过密带**：阶段一撞到地面或实心方块立即终止喷射（`spraying=false` 且速度全部归零），随后进入阶段二缓降/落地消失，不再贴地水平滑行堆积；`spawnBurst` 改以 Y 为极轴的标准等面积三维球面采样（`dy ∈ [-1,1]`、`horiz=sqrt(1-dy²)`、`dx=horiz cosθ`、`dz=horiz sinθ`），`targetDist=radius*random^0.42`，上/下/侧面/内部均匀饱满。
- **密度微调**：`BasaltSmokeManager` 每刻计数改为 `Mth.clamp(round(radius*26), 180, 300)`。
- **测试**：`NetherSmokeAndGlowTest` 新增 `fourFrameTextureAndUniformSphere`（4 帧全部存在且无 generic_0/big_smoke、Y 极轴采样 20 万样本上下半球/赤道带/高纬带比例均衡、源码旋转/采样/撞地终止/密度断言）并更新旧断言；全量 235 例通过。

## 2.0.0.14 —— 【头皮屑】粒子边长×3 + 恢复完整球体喷射 + 消除推开球壳感（2026-12-23）

- **粒子边长×3**：`BasaltAshParticle` 尺寸改为 `0.48F + random*0.36F`（0.48~0.84 格），仍用纯 `minecraft:generic_0` 与原版银灰白雪配色。
- **恢复完整 3D 球体喷射**：`spawnBurst` 移除贴地 `dy<0` 折返逻辑/`nearGround` 检测；阶段一向下粒子碰到地面或竖直受阻时仅 `yd=0` 保留水平速度贴地扩散（水平受阻分量归零），不再提前切阶段二，直至速度衰减完毕或喷满 18 刻后转入 1.5 秒/格缓降。
- **消除推开球壳感**：`BasaltSmokeManager.onServerTick` 删除前 20 刻每 5 刻重复发送 `BasaltSmokePushPayload`，仅保留 `startSpray` 新建烟幕时 1 次推开包；新增纯函数 `softPushShift(dist, affectRadius, baseRand01)`（近处 1.5~3.7 格、远处 0.3~1.0 格、半径外 0，falloff 下限 0.15）；`BasaltAshParticle.pushParticles` 对 `age>=6` 旧粒子按 `shift` 用 `sprayInitialSpeed(shift, DRAG)` 赋初速并切入阶段一，方向在径向归一化基础上叠加 3D ±0.28 随机湍流后重新归一化，不瞬移/不重置寿命。
- **测试**：`NetherSmokeAndGlowTest` 新增 `softPushShiftNoShell`（近多远少、半径外 0、随机钳制、非递增、内圈最小推力>外圈最大推力、源码无 nearGround/sinceStart 校验）并更新旧断言；全量 234 例通过。

## 2.0.0.13 —— 【头皮屑】纯放大火山灰粒子填满区域 + 下降速度改 1.5 秒/格（2026-12-23）

- **粒子贴图回归纯单帧**：`particles/basalt_ash.json` 仅保留 `"minecraft:generic_0"`（移除 big_smoke_0/3/6/9）。
- **纯放大火山灰粒子**：`BasaltAshParticle` 100% 使用 `sprites.first()`；尺寸 `0.16F + random*0.12F`（0.16~0.28 格）；颜色恢复原版玄武岩三角洲银灰雪系（80% `0xB8B0C0~0xDCD7E2`、20% `0x8A8490~0xA29BA8`）；`baseAlpha=0.88~1.0`；保留贴地折返、球心高速喷射、O(1) 活粒子集合、9500 软上限与新球风源放射推开旧粒子逻辑。
- **下降速度双端 1.5 秒/格**：`BasaltSmokeManager.FALL_PER_TICK` 改为 `public static final double = 1.0D / 30.0D`；`BasaltAshParticle` 阶段二 `yd = -1.0D/30.0D`，撞地检测阈值改为 `Math.abs(y-y0) < 1.0D/60.0D`。
- **喷射量**：`BasaltSmokeManager` 每刻喷射计数改为 `Mth.clamp(round(radius*22), 160, 260)`。
- **测试**：`NetherSmokeAndGlowTest` 新增 `smokePureAshAndFallSpeed`（json 仅 generic_0 且不含 big_smoke、FALL_PER_TICK 精确 1/30、粒子源码尺寸/颜色/速度校验）并更新旧 big_smoke 断言；全量 233 例通过。

## 2.0.0.12 —— 【头皮屑】浓烟幕视觉升级 + 彻底解耦喷射原点与空气粒子推开（2026-12-23）

- **烟幕状态解耦**：`SmokeCloud` 拆分固定 `emitterPos`（喷射原点，绝不被新球移动/重置/打断）、`cloudCenter`（遮挡判定中心）、`sprayStartTick`；`startSpray` 对新旧重叠旧烟仅调用 `deflectCloud` 轻推 `cloudCenter` 并小幅扩大 `radius`（上限 24），绝不改 `emitterPos`/`sprayEndTick`/`topY`；`DeflectCloud` 为纯逻辑供单测。
- **风源与脉冲**：推开包改为 `BasaltSmokePushPayload(freshPos, 0,0,0, fresh.radius+4)` 以新球喷射点为风源；新球喷射前 20 刻内每 5 刻额外发轻推脉冲；喷射包一律从 `emitterPos` 发射，密度提升为 `clamp(round(radius*18),130,220)`。
- **浓烟幕双层粒子**：`basalt_ash.json` 改为 5 帧组合（`generic_0` + `big_smoke_0/3/6/9`）；`BasaltAshParticle` 65% 浓密柔雾团（`big_smoke_*`，0.48~0.82 格，`0x9C95A6~0xC6BECF`，baseAlpha 0.56~0.78）、35% 细腻火山灰雪花（`generic_0`，0.08~0.14 格，`0xD0C8D8~0xECE6F2`，baseAlpha 0.90~1.0）；阶段二严格 `yd=-1/60` 摇曳缓降、落地即消、寿命 300、末 15% 基于 baseAlpha 淡出；`spawnBurst` 贴地检测（下方 0.6 格非空气时把向下 dy 折返压平重归一化）。
- **性能与推开**：`ACTIVE_PARTICLES` 改 `Collections.newSetFromMap(new IdentityHashMap<>())`；活粒子软上限 `9500`（超限按比例跳过）；`pushParticles` 以新球风源为原点、跳过 `age<6` 粒子、对半径内旧粒子沿径向施加约 3~5.5 格漂移的脉冲并短暂回阶段一（不瞬移/不重置寿命）。
- **测试**：`NetherSmokeAndGlowTest` 新增 `smokeDeflectPreservesEmitter`（emitterPos/sprayEndTick/topY 不变、仅 cloudCenter/radius 变化、贴图 generic_0+big_smoke、粒子性能护栏源码校验）；全量 232 例通过。

## 2.0.0.11 —— 【头皮屑】火山灰烟幕粒子与喷射动力学全面重做（2026-12-23）

- **贴图改原版火山灰**：`particles/basalt_ash.json` 改为 `"minecraft:generic_0"`（与原版 white_ash/ash 一致），不再使用旧 mod 贴图（本次未改任何 png）。
- **轻量 S2C 网络包**：新增 `network/BasaltSmokeSprayPayload`（x,y,z,radius,count）与 `network/BasaltSmokePushPayload`（旧中心→推动向量+affectRadius），在 `ModNetwork` 注册 `playToClient`；客户端处理经 `client/BasaltSmokeClientBridge`（`@OnlyIn(Dist.CLIENT)`）隔离，专用服务端零客户端类加载。
- **粒子外观与动力学重做**：`BasaltAshParticle` 尺寸 `0.055~0.10`；颜色 80% 柔和银灰白雪 `0xB8B0C0~0xDCD7E2`、20% 柔和浅灰 `0x8A8490~0xA29BA8`；生成于球心 0.2 格微球内、等面积球面方向、`targetDist=radius*cbrt(rand)`；阶段一初速 `sprayInitialSpeed(targetDist,0.84)`、每刻阻尼 0.84、`hasPhysics=true`、速度²<0.015² 或满 18 刻或碰撞切阶段二；阶段二严格 `yd=-1/60`（3 秒/格）+ `xd/zd` 摇曳 0.008、落地/受阻移除、寿命 300 刻末 15% 淡出；维护 `ACTIVE_PARTICLES`，`remove()`/切换维度清理；`pushParticles` 对旧烟幕范围内活粒子施加向外脉冲并短暂切回喷射态；提供 `spawnBurst` 静态入口并缓存 SpriteSet。
- **服务端烟幕升级**：`BasaltSmokeManager.sprayInitialSpeed` 纯逻辑；喷射期间每刻用 `PacketDistributor.sendToPlayersNear(...,64,...)` 发送喷射包（`count=clamp(round(radius*8),50,110)`）替代旧 `sendParticles`；喷射开始及每 10 刻播放 `FIRE_EXTINGUISH`（音量 0.12F、音调 1.6F）；新烟推开旧烟时发送 `BasaltSmokePushPayload`。
- **测试**：`NetherSmokeAndGlowTest` 新增 `smokeSpraySpeedAndTexture`（drag=0.84 等比级数总行程=targetDist 误差<1e-4、`minecraft:generic_0`、payload 注册与客户端桥接校验）；全量 231 例通过。

## 2.0.0.10 —— 修复 hasTrait 漏映射【头皮屑】【荧光】+ 同步喷射状态 + 荧石球明黄色拖尾（2026-12-23）

- **根因修复**：`BallPhysicsCore.hasTrait(...)` 补全 `TRAIT_DANDRUFF → FLAG_DANDRUFF`、`TRAIT_FLUORESCENCE → FLAG_FLUORESCENCE`，并将映射逻辑抽到纯逻辑类 `BallTraitMapping`（`BallPhysicsCore.hasTrait` 改为 `public static` 委托），`ownedTraits()`/`traitFired` 不再永远扫不到这两条，【头皮屑】破碎/静止前拦截与【荧光】正常激活。
- **喷射状态同步**：`BallPhysicsCore` 新增同步数据 `DANDRUFF_SPRAYING`（`defineSynchedData` 默认 false），提供 `isDandruffSpraying()/setDandruffSpraying(boolean)`，所有启动/结束喷射处改为同步写入；客户端喷射期间使用同步状态冻结、不走客户端 `onHit`/拾取判断。
- **荧石球拖尾**：`redstoneTrailTick()` 增加静止即停发（`if (this.isSettled()) return;`）；新增 `illuminateTrailColor(boolean hasFluorescence, int tint)` 纯逻辑（Core 保留 public static 委托至 `BallIlluminate`）：带【荧光】的球/组合球为明黄色系 `0xFFEE22/0xFFF244/0xFFE010`，其余红石保持红色系 `0xFF2020/0xFF4020/0xE01010`。
- **防漏测试**：`NetherSmokeAndGlowTest` 新增 `hasTraitMapping`（【头皮屑】【荧光】与既有 LOOSE/EVOCATION/ILLUMINATE/MONEY 映射回归 + Core public static 委托校验）与 `illuminateTrailColors`（明黄/红两套颜色与越界 tint），并修正 2.0.0.9 状态机测试的同步字段名；全量 230 例通过。

## 2.0.0.9 —— 【头皮屑】喷射烟幕统一设在静止与破碎前（状态机改造）（2026-12-23）

- **状态字段**：`BallPhysicsCore` 新增 `dandruffPendingBurst`（false=喷完静止 / true=喷完真正破碎）与 `dandruffAnchorPos`（喷射锚定位置），`resetThrowTraitFlags` 同步重置。
- **破碎前拦截**：`burst()` 顶部（尖刺/音效/掉落/discard 之前）：喷射中且未到结束刻直接 return；首次触发 `FLAG_DANDRUFF && TRAIT_DANDRUFF && !isPhantomReplay && !multishotSide` 时置 `dandruffTriggered/dandruffSpraying/dandruffPendingBurst=true`、记录锚点与 `sprayEndTick`、清零速度/滚动、`setNoGravity(true)`、启动烟幕并 return 暂缓破碎。
- **静止前拦截**：`enterSettledState` 对称启动喷射（`dandruffPendingBurst=false`、记录锚点、`setNoGravity(true)`），暂缓 `setSettled(true)`。
- **喷射期间锚定物理**：`tick()` 顶部（`super.tick()` 前）以 `BasaltSmokeManager.sprayAction` 纯状态机驱动：喷射中持续 `setPos(anchor)`、速度归零、`tickCount++`、维持荧光光源并直接 return（不执行常规物理/碰撞）；到期后清空喷射/锚点、恢复重力，`pendingBurst` 为真则立即 `burst()`，否则 `enterSettledState(null)` 正式静止。
- **防重复碰撞与拾取**：`onHit` 顶部、`interact` 右键捡起与 `playerTouch` 在 `dandruffSpraying` 期间直接返回，喷射破碎前 5 秒无法被碰撞触发或白嫖拾取。
- **纯逻辑与测试**：`BasaltSmokeManager` 新增 `SprayAction`（NONE/HOLD/SETTLE/BURST）、`sprayAction(...)` 与 `shouldStartDandruffSpray(...)`；`NetherSmokeAndGlowTest` 新增 `dandruffStateMachine` 验证静止前/破碎前拦截、喷满 5 秒转移与单趟仅触发一次；全量 228 例通过。

## 2.0.0.8 —— 补齐玄武岩球与荧石球的球标签 + 防漏单测护栏（2026-12-23）

- **标签补齐**：`data/rotation_craft/tags/item/balls.json` 与 `balls/solid.json` 末尾追加 `rotation_craft:basalt_ball`、`rotation_craft:glowstone_ball`（2.0.0.7 实际漏写），被 `cuttable.json` 引用后切石机与 JEI 自动识别。
- **测试护栏**：`NetherSmokeAndGlowTest` 新增 `ballTagsCoverNewBalls`，直接读取两份标签并断言 `hellfire_ball`、`magic_quartz_ball`、`netherite_ball`、`basalt_ball`、`glowstone_ball` 全部同时存在。
- **结果**：全量 227 例通过，构建部署 2.0.0.8。

## 2.0.0.7 —— 魔法石英附魔去重 + 数值调整 + 照明静止失效 + 玄武岩球【头皮屑】& 荧石球【荧光】（2026-12-23）

- **附魔书 Tooltip 去重**：`BallEvocation.appendBookTooltip` 删除手动遍历 `STORED_ENCHANTMENTS` 的循环，仅保留 `evocation.book_hint` 提示行（原版 `ItemStack.addDetailsToTooltip` 已自动渲染储存附魔）；组合球继承 `BallItem` 同享去重。
- **数值与狱火球**：圆石5 / 铁6 / 钻石8 / 下界合金11 / 铜6 / 滴水石4 / 回响25；狱火球移除 `FLAG_LOOSE`（去【松散】）。
- **照明静止失效与染色到期**：`BallPhysicsCore` 主 tick 的【照明】条件增加 `&& !this.isSettled()`；新增 `ModAttachments.ILLUMINATE_EXPIRE_TICK`（long，服务端内部），`BallIlluminate.tick` 每刻在区域内记录 `gameTime + illuminateGlowTicks()`；`onEntityTickPost` 通过纯函数 `shouldClearIlluminateColor` 在未发光或到期（即使 `GLOWING` 仍存在）时把 `ILLUMINATE_COLOR` 归零；效果移除/到期也清到期刻。
- **新球与特性**：`ModItems` 新增 `BASALT_BALL` / `GLOWSTONE_BALL`；`BallBehavior` 新增 `FLAG_DANDRUFF = 1<<16`、`FLAG_FLUORESCENCE = 1<<17` 及 `hasDandruff()/hasFluorescence()`，玄武岩球（伤害4/重量6/弹性3/蓄力5/稀有14/无坚固【头皮屑】/BASALT 音）、荧石球（伤害1/坚固20/重量5/弹性3/蓄力3/稀有10/【照明】【荧光】/GLASS 音）；`BallChanceTrait` 新增 `DANDRUFF`/`FLUORESCENCE`（1<<24/25）并纳入 `PER_THROW`；`BallPhysicsCore` 新增 `TRAIT_DANDRUFF`/`TRAIT_FLUORESCENCE` 映射；切球索引追加 24 玄武岩 / 25 荧石，`BallFragments` 与 `Ball3DModels.KEYS` 同步；`BallTooltip` 头皮屑三参（带 desc.dandruff）、荧光两参（无 Shift 描述）。
- **全链路资源**：新增两颗球的配方（十字 `45682`：玄武岩/荧石粉各 4 边+1 中心）、`balls` 与 `balls/solid` 标签、物品/模型/3D(q1-q4)/弩/流星锤/半球/四分片/组合分片 `24..25` 全部 JSON；`ball_half/ball_quarter/combo_ball`（8 处分发）追加 24/25，`flail.json` 与 `crossbow.json` 追加 basalt/glowstone；中英语言新增 4 个名称键 + 头皮屑/荧光词条键（无 desc.fluorescence）。所有贴图沿用设计侧已落盘 png，未改动任何 png。
- **【头皮屑】火山灰烟幕**：新增 `ModParticles.BASALT_ASH` + `particles/basalt_ash.json` + 客户端 `BasaltAshParticle`（3 秒/格匀速下降 `-1/60`、无重力、水平快速阻尼、实体碰撞立即移除、寿命300、末20%淡出）；`RotationCraftClientModBus` 注册 provider；新增 `BasaltSmokeManager`：烟幕半径 7~11 随机、喷射 100 刻、顶部遮挡面喷射后按 1/60 下降、重叠推开/扩半径（上限 24、单维上限 32 团）、每刻 24~40 颗粒子、纯几何 `isBlockedByCloud`；监听 `LivingChangeTargetEvent` 阻断被烟幕挡住的仇恨变更，每 5 刻扫描烟幕内/视线被挡的 `Mob` 清除 `getTarget`/`ATTACK_TARGET`/`NeutralMob` 愤怒；`BallPhysicsCore` 在 `enterSettledState` 首次触发原地喷射并悬停至喷射结束才静止，`burst()` 未触发时原地起独立烟幕；`BallStickHelper` 每次粘附叠加喷射/半径/延时。
- **【荧光】动态光源 + 持续普通发光**：新增 `BallLightManager`：仅替换空气或静态水源为 15 级 `Blocks.LIGHT`（绝不覆盖实体方块），球移动/破碎/拾取/移除/维度卸载立即还原旧状态，每 10 刻兜底清理；`BallPhysicsCore.tick()` 在 `!isTough()` 早退前调用，每 5 刻对半径 `fluorescenceGlowRadius=5` 内活体（排除 owner）施加 `GLOWING`（`fluorescenceGlowTicks=100`），不触碰 `ILLUMINATE_COLOR`；`BallStickHelper` 粘附时同样刷新光源与发光。
- **配置**：`Config` 新增 `basaltSmokeMinRadius=7.0`、`basaltSmokeMaxRadius=11.0`、`basaltSmokeSprayTicks=100`、`fluorescenceGlowRadius=5.0`、`fluorescenceGlowTicks=100`。
- **测试**：新增 `NetherSmokeAndGlowTest`（烟幕几何遮挡/7 球伤害与新球属性/特性与 Tooltip/照明到期/接入与配置校验）并适配旧索引测试，全量 226 例通过。

## 2.0.0.6 —— 【融化】上限单独放行 + 方块火焰粒子修复 + 重写【远古】斩杀消散粒子（2026-12-23）

- **【融化】上限放行**：`BallHeatHelper.ballMaxHeat/clampBallHeat` 新增 4 参 meltThreshold 重载（旧 3 参委托 meltThreshold=0）：带【狱火X】仍优先锁死 X；其他球基础上限 `heatLivingMax`，带【融化】阈值（如冰球【融化500】）单独放行至 `max(实体上限, meltThreshold)`；`BallPhysicsCore.maxHeat()` 传入 `p.meltThreshold()`。
- **方块火焰粒子修复**：粒子调度与传导步长 dt 解耦（每 5 刻独立执行）；预算改为 48 包；轮转起点 `(gameTime/5) % total`；火焰优先两趟环形扫描（先 `heat >= heatScalding` 火焰，再用 `5.0F <= heat < heatScalding` 烟雾补位），仅真正发送时计预算、跳过地下/低温不占额度；上方遮挡判定改为 `!isSolidRender()`（草/花/雪片/铁轨下方可正常冒火）。
- **【远古】斩杀消散粒子重写**：新增双端安全 `ModParticles` 注册 `ANCIENT_PIXEL`（`SimpleParticleType(false)`）并在 `RotationCraft` 构造注册；新增 `assets/rotation_craft/particles/ancient_pixel.json` 与客户端 `AncientPixelParticle`（SingleQuadParticle，1 像素 0.032 / 2 像素 0.058 锐利方块、真实取色、hasPhysics=false、gravity=0、向上加速 0.014 上限 0.42、水平阻尼 0.96、寿命 14~26、前 60% 不透明后 40% 淡出缩小、低亮下限）；`RotationCraftClientModBus` 通过 `RegisterParticleProvidersEvent.registerSpriteSet` 注册 provider。
- **`AncientExecutionClientFx` 重写**：移除 DustParticleOptions；全图遍历贴图（alpha<=128 过滤，ARGB.red/green/blue 取色）缓存 `PALETTE_CACHE`，读不到资源时回退 `DynamicTexture.getPixels()`；资源包重载在 `RotationCraftClient` 清空色板缓存；每刻按碰撞箱体积生成 10~28（普通人型约 14）个彩色像素粒子；维护上一刻处决实体快照，死亡/移除时额外爆发 60~90 个冲天消散粒子。
- **测试**：`HeatConductionTest` 新增融化上限用例（冰球 500 可累积到 500、普通球 200、狱火+冰球锁 50、负值归零、兼容重载），全量 221 例通过。

## 2.0.0.5 —— 球热量上限锁定（狱火球锁 X / 其他球与实体同上限）（2026-12-23）

- **纯逻辑上限**：`BallHeatHelper.ballMaxHeat(hasHellfire, hellfireValue, entityMaxHeat)` 与 `clampBallHeat(...)` —— 带【狱火X】的球上限锁死 X（完整狱火球【狱火50】=50.0F），其他球上限 = `Config.heatLivingMax()`（默认 200.0F），负值钳制回 0。
- **全部写入口封顶**：`BallPhysicsCore` 新增 `maxHeat()`；`setHeatValue` 用 `min(heat, maxHeat())` 并保持 ≥0；`addHeat`/`addConductedHeat` 用 `Math.min(maxHeat(), heat + amount)`；`resetThrowTraitFlags`、`setItem`、`readAdditionalSaveData`（含旧存档 `rc_heat`）在保底 `hellfireInitialHeat` 后同样经 `maxHeat()` 封顶，狱火球精准锁死在 X，普通球无法突破 200。
- **测试**：`HeatConductionTest` 新增上限锁定用例（狱火50、组合【狱火25】、普通200、负值归零、叠加不超限），全量 220 例通过。

## 2.0.0.4 —— 热量传导系统性能优化 + 狱火球长期恒温热源（2026-12-23）

- **方块热循环零实体查询**：`BallHeatHandler.onServerTick` 改为纯方块 6 邻居传导快路径（预创建 `MutableBlockPos`、`Long2FloatOpenHashMap` blockDeltas、6 元素原始数组、`level.isRaining()` 不下雨短路、5 参 `heatMediumOf` 重载、`clearCache` 同步清 `CONDUCT_MEDIUM_CACHE`）；删除 `scaldPlayersStandingOnHotBlocks` 全热方块实体查询，烫脚与方块→实体导热反转到 `onEntityTick`/`conductBallHeat` 的实体侧，按 `isNearHotChunk` O(1) 索引决定是否进入。
- **热区块索引与防雪崩**：`ProspectingHeatData` 维护 `Long2IntOpenHashMap chunkCounts`（新增/移除/反序列化重建，`isNearHotChunk` 查 3×3 区块），`MAX_ENTRIES` 降至 2048；`setHeatAndClean`/`addConductedHeat`/`applyConductedDeltaRaw` 满表拒绝新建，仅 `addHeat` 允许直接遍历 `entries` 淘汰最旧（移除全表 HashMap 拷贝）；`BallHeatConduction` 新增 `MIN_LIVE_HEAT=0.5`、`MIN_SPREAD_SOURCE_HEAT=2.0`、`MIN_SPREAD_DIFF=1.0`、低热归零、向 0 热冷邻居扩散门槛、封闭同温石头兜底冷却、`blockStepTicks`（≤256→2、≤1024→4、否则 10）与 `computeBlockSixFaceStep` 零分配快路径。
- **弹性步长**：方块按活跃数自适应 dt（仅 `gameTime % dt == 0` 步进、速率按 dt 放大）；实体与球固定 dt=4（`tickCount % 4 == 0`），每秒散热速率与 dt=1 一致；实体邻居紧贴查询合并为单次 `getEntities(self, bb.inflate(SHELL), ...)` 并按中心相对位置归面。
- **粒子预算**：方块粒子仅 `heat >= 5.0`、仅上方一格为空气时发射、每 5 刻、`MAX_BLOCK_PARTICLES_PER_BURST=32` 按步长抽样硬上限。
- **狱火球恒温热源**：`BallPhysicsCore.setItem`/`resetThrowTraitFlags` 按 `hellfireInitialHeat` 保底为 `hellfireThreshold`（完整狱火球 50.0F、组合球【狱火X】为 X），`addAdditionalSaveData`/`readAdditionalSaveData` 持久化 `rc_heat`（读取后同样保底）；`BallHeatConduction` 新增 5 参 `computeSixFaceStep(..., preserveSelfHeat, faces)`（环境散失全 0、自身热量不因导热减少但照常向更冷目标输热）；`conductBallHeat` 对 `hasHellfire()` 启用 preserveSelfHeat，仅非恒温球写回扣减自身热量；外部 `setHeatValue`/`tryClearHeat` 仍可用。
- **测试**：`HeatConductionTest` 新增 6 例（dt=1/2/4/10 每秒同速率与守恒收敛、MIN 常量与防雪崩门槛、地下封闭冷却、blockStepTicks 分档、preserveSelfHeat 恒温 50 与目标单调收敛不反超、初始热量 50/X），全量 219 例通过。

## 2.0.0.3 —— 狱火球合并 + 热量传导系统重写（2026-12-23）

- **狱火球合并**：移除 `netherrack_ball` / `magma_ball`，新增 `hellfire_ball`（伤害5/坚固20/重量6/弹性2/蓄力3/稀有16/【松散】/【狱火50】/SoundType.STONE）；配方改为 `["MNM","NMN","MNM"]`（岩浆块 M + 下界岩 N，产出 1）；切球索引前移至 24 颗（21 狱火 / 22 魔法石英 / 23 下界合金），`BallFragments.sources/SHORT_NAME/SHORT_ID`、`Ball3DModels.KEYS` 同步，删除 24 号切片/组合分片与全部 netherrack/magma JSON，重建 hellfire 整套物品/模型/3D/弩/流星锤/分片/组合分发与语言；移除 `FLAG_HIGH_HEAT`、`hasHighHeat`、`BallChanceTrait.HIGH_HEAT`、`TRAIT_HIGH_HEAT` 及全部高热分支与旧配置 `highHeatTransferAmount`。
- **【狱火X】数值类词条**：`Fragment.scaled` 均分、`plus` 相加、`floor` 向下取整、`withThresholds` 保留 out.hellfire、`combineQuad` 份数≥1 取 floor 和、`comboProfileRaw` 写回；命中实体/方块每趟一次 `shouldTriggerHellfireOnHit` → 置 `hellfireIgnited = true` 后 `triggerHellfireSplash(level, ball, X)` 向半径 5 格球形内全实体与非空气方块注入 X 热量（球/生物/其它实体与方块保护检查齐全）+ 熔岩泼洒粒子（LAVA/FALLING_LAVA/FLAME）与 BLAZE_SHOOT；删除旧“热量满阈值/静止满阈值”触发与 `igniteHellfire`；`Config` 删除 `hellfireHeatTransferAmount` 只留 `hellfireIgniteRadius=5.0`；【狱火】不再阻止外部导热/引雷清零（`tryClearHeat` 去拦截），仅在球自身 `canNaturalDecay=false` 时禁止空气/水/雨自然散失。
- **热量系统重写**：新增纯逻辑 `BallHeatConduction`（介质倍率 AIR1/RAIN5/WATER20/DIRT5/STONE10/METAL50/OTHER2；实体导热 5+5×金属甲件数；热量只能从高到低；能量守恒；加热钳制；多步单调收敛；0 热量不开启散热）；`ProspectingHeatData` 新增 `isEmpty/snapshot/addConductedHeat/setHeatAndClean/contains/lastHeatedTickAt/heaterAt`；`BallProspecting` 新增 `countMetalArmorOnly/heatMediumOf`（独立缓存）；`BallHeatHandler` 重写为每刻六面薄壳（0.05 格）传导：玩家/生物/非生物实体、球实体（`ballHeatTick` 经 `conductBallHeat`）、世界方块（双缓冲写回、方块上限、矿石爆破、粒子与烫脚保留），移除旧 1 秒宽限后 0.2 衰减与 5 刻 settle 逻辑；`BallPhysicsCore` 新增 `lastHeatedTick`、`addConductedHeat`（不刷新宽限期），`addHeat` 刷新，`setHeatValue` 钳制>=0并复位引雷边沿，`tryClearHeat` 直接清零复位边沿；`BallHeatHelper.checkExternalHeatThresholds` 供传导/爆发即时结算融化/引雷（不触旧静止狱火）。
- **测试**：更新 `NetherBallsLogicTest`、新增 `HeatConductionTest`（7 例覆盖空气/雨/介质/实体倍率/高到低/守恒收敛/狱火不自然散失/0 热量），全量 213 例通过。

## 2.0.0.2 —— 【狱火100】热量爆发改版 + 5 条下界词条粘附适配与非生物/球实体粘附修复（2026-12-23）

- **【狱火】爆发改版**：狱岩球 `.withHellfire(100)`（Tooltip 自动显示【狱火100】）；保留「热量永不降低」守卫（`canApplyHeatChange` / `tryClearHeat`）与单次触发逻辑。`Config` 移除 `hellfireIgniteTicks`，新增 `hellfireHeatTransferAmount`（默认 150.0，0~1000），`hellfireIgniteRadius` 保持 5.0 并更新注释。`BallHeatHelper.igniteHellfire` 重写：半径 5 格球形范围内所有实体（球实体 `addHeat(150)` + 立即 `checkExternalHeatThresholds`、生物遵守 PVP 保护、其它非生物实体同样加 `PROSPECTING_HEAT`/`LAST_HEATED_TICK`/点燃）与非空气方块（球形筛选 + 区块加载 + 保护检查后 `ProspectingHeatData.addHeat(..., 150, ...)`）注入 150 热量，保留 FLAME/LAVA 粒子与火焰音效；所有调用点先置 `hellfireIgnited = true` 防多球链式递归。
- **粘附修复**：`BallStickHelper.stickTick` 允许非生物实体/球实体目标存活时持续贴附（仅判 `target == null || !isAlive || isRemoved`）。
- **5 条下界词条粘附适配**：`stickStrikeInner` 生物分支新增【远古N】（伤害命中后 `AncientExecutionTracker.onAncientHit`）、【高热】（无视落地条件加 50 热 + 点燃）、【唤魔】（`BallEvocation.tryStealEnchantment` 成功即 return）；非生物/球实体目标新增【高热】传热（球走 `addHeat` + 阈值结算，其它加附件热量）；方块粘附新增【高热】方块加热（保护检查 + `ProspectingHeatData`）；C 段新增【狱火】每刻强制 `igniteHellfire`（先置位防递归）；【耐热】被动生效注释标注。
- **测试**：`NetherBallsLogicTest` 新增 2.0.0.2 断言（狱火100/旧50清理/配置150/守卫保留/链式先置位/粘附存活判定/5 词条适配），全量 211 例通过。

## 2.0.0.1 —— Tooltip 精简与【远古】局部染红、【高热】全实体传热、组合球分片模型补齐（2026-12-23）

- **Tooltip 清理**：【狱火】【高热】【唤魔】不再显示多余 Shift 说明（仅保留常显词条行）；【耐热】保留 `真（合）金不怕火炼` Shift 描述；【远古】改为单行文本，仅 `远古（0:15）` 由 `effectWithDuration` 局部染红，删除拆行 warningLine、整行 RED 与额外 detailLine；中英语言删除 5 个不再使用的键并改写 `entry.ancient` 为 `%1$s / %2$s` 单行格式。
- **【高热】全实体传热**：`BallHeatHelper.checkExternalHeatThresholds` 供外部热源加热球后立刻结算融化/引雷/狱火阈值（静止球亦可触发）；`BallPhysicsCore.onHitEntity` 在 hurtServer 之前对任意实体传热 —— 命中球实体走 `addHeat` + 立即阈值结算，命中生物保留 PVP 保护，命中非生物实体（矿车/船/盔甲架等）同样写入 PROSPECTING_HEAT + LAST_HEATED_TICK 并超过点燃阈值续燃。
- **组合球切片模型**：新增 16 个 `combo_piece_21..24_{1..4}.json`（分别映射 netherrack/magma/magic_quartz/netherite 的 quarter 贴图）；`items/combo_ball.json` 的 gui 与 fallback 共 8 处 combo_slot select 全部补齐 when 21..24 分发。
- **测试**：`NetherBallsLogicTest` 新增外部热源阈值结算（含耐热免疫融化/狱火单次引雷）；`BallTooltipTest` 新增 Tooltip 规则/语言键与组合球分片模型/8 处下发覆盖测试；全量 210 例通过。

## 2.0.0.0 —— 下界维度篇：4 颗新球、5 条新词条、【远古】药水与处决、【引雷】边沿单次触发（2026-12-23）

- **新球（4 颗）**：狱岩球【松散】【狱火50】、熔岩球【松散】【高热】、魔法石英球【魔法】【唤魔】、下界合金球（fireResistant）【穿甲】【耐热】【远古50】；物品注册、配方、切球来源（下标 21..24）、短名/半成品/弩/流星锤/3D 模型、标签与双语语言全部接入；创造栏与 JEI 自动展示。
- **词条模型**：BallProfile 新增 `FLAG_HIGH_HEAT / FLAG_EVOCATION / FLAG_HEAT_RESISTANT` 与 `hellfireThreshold / ancientThreshold` 字段及 helper；BallFragments 全链路透传（阈值切开不缩放、组合取最高；耐热通过 flags 组合 100% 生效且不进 PER_THROW）；BallChanceTrait 新增 HIGH_HEAT / EVOCATION；BallTooltip 补齐 5 条新词条常显与 Shift 描述。
- **【狱火】+【引雷】改造**：BallPhysicsCore 统一 addHeat/tryClearHeat/setHeatValue，带【狱火】拒绝任何降热（含引雷清零）；引雷改为 `shouldTriggerThunder` 满热边沿单次触发，无狱火清零后可再劈、有狱火整趟只劈一次；【狱火】满热冒火焰粒子，命中实体/方块或静止时单次点燃半径 5 格（豁免投掷者、遵守 PVP 保护）。
- **【高热】**：未落地命中实体/方块直接传递 50 热量（实体受 heatLivingMax 封顶，方块经 ProspectingHeatData 加热）；触地那一刻（dir==UP / onGround / settled）仍先加温再置 hasTouchedGround；熔岩粒子持续散发。
- **【唤魔】**：新增 BallEvocation —— 附魔书态判定、`BallAmmo.isBall` 首行拦截（不可手扔/弩/球堆/切石机/流星锤/发射器），BallItem.isFoil 与附魔书 tooltip，命中概率窃取 1 条附魔并生成附魔书态掉落物；BallAnvilHandler 新增附魔书态按原版规则合并（canEnchant、互斥、同级未满 +1）。
- **【耐热】+【远古】**：火/岩浆伤害免疫（球实体 fireImmune + hurtServer、BallHeatHelper 跳过融化、ItemEntity 掉落物经 EntityInvulnerabilityCheckEvent 防火）；ModEffects 注册 AncientEffect（负面，伤害最终 +level%），新增自定义伤害类型 ancient_execution 及其 bypass 标签与中英死亡文本；AncientExecutionTracker 命中赋予/升级【远古】，达到阈值触发永久每秒流失 10% 初始最大生命值处决（附件持久化 + 唯一属性修饰符 + 最后一滴血真伤斩杀/兜底死亡，死亡与重生清理）；客户端 AncientExecutionClientFx 生成纹理取样消散尘埃粒子。
- **配置**：hellfireIgniteRadius=5.0 / hellfireIgniteTicks=100 / highHeatTransferAmount=50.0 / evocationStealChance=0.02 / ancientDurationTicks=300 / ancientDrainPercentPerSec=0.10。
- **测试**：新增 NetherBallsLogicTest（狱火/引雷/高热/唤魔/耐热/远古/碎片透传），全量 207 例通过。

## 2.0.1.15 —— 修复【沉重】牵引速度同步（syncVelocity）与抬升/锤头重力（2026-12-26）

- `BallTrampleHelper` 新增统一 `pullEntityTowardHeavyTarget` 与纯向量 `computeHeavyPullVelocity`：方向改为脚底指向目标、离地/撞墙时抬升、写入 `Entity.syncVelocity = true` 与 `needsSync = true`；【践踏】击飞同步补上 `syncVelocity`。
- 沉重锤头收链改用统一牵引并同步线长，同时补回 RETURNING 分支的自身重力、空气阻力、方块碰撞与落地阻尼。
- 磁引手环改用统一牵引并在贴近时交付；普通沉重球回归反转移到 `homingBack` 之前，保持球本体正常重力/碰撞并保留扣耐久、速度缩放与超时逻辑。
- 补充牵引向量单元测试与源码契约断言。

## 2.0.1.14 —— 新增沉重球（践踏/沉重）与流星锤绳长基础数值化（2026-12-26）

- 新增 `rotation_craft:heavy_ball`：伤害 5、耐久 600、重量 7、弹性 0、蓄力 20、稀有度 0、流星锤绳长 60；【践踏】滞空每 4 格空气增加 1 级初始蓄力，落地范围伤害/击飞/地表粒子/重砸音效；【沉重】为唯一特性，不继承组合球。
- 球自动回归、磁引手环主动吸引、流星锤收链对【沉重】方向反转（改为牵引玩家），并加 5 秒免摔伤保护。
- 流星锤绳长纳入 `BallProfile` 基础数值与组合球均值向上取整（30/45/38/53/60）；修复锤头搜索半径、登录清理半径、客户端同步绳长、读档持久化与尖啸阈值 3 处超 30 格暗雷。
- 同步双目录 Wiki 与沉重球资源/模型/标签/配方。

## 2.0.1.12 —— 修复流星锤与联装球筒合成表拒绝堆叠材料（2026-12-26）

- `FlailRecipe` 的 `ballOrNull` 与 `chainOrNull` 去掉 `stack.getCount() != 1` 限制：堆叠的铁链或满耐久球放入合成格均可合成，工作台每次仍只消耗 1 个。
- `BallTubeUpgradeRecipe.matchPattern` 去掉 `stack.getCount() != 1` 限制：联装球筒升级时 5 号位堆叠拴绳（`minecraft:lead`）也可合成，单次与 Shift 批量合成均安全。
- 新增 `StackedRecipeInputContractTest` 源码契约断言。

## 2.0.1.11 —— 修复组合球流星锤 3D 锤头实体与物品图标渲染异常（2026-12-25）

- `Ball3DModels` 新增共享 `comboQuadrantKeys`（含 `COMBO_SOURCES` 兜底），`BallRenderer` 改为复用。
- `FlailHeadRenderState`/`FlailHeadRenderer` 接入组合球四象限 3D 两趟渲染（实心→半透明），无可用模型时才退回原版 2D；【潮涌】水纹与 3D 锁链照常提交。
- 新增 `FlailComboSpecialRenderer`：把组合球四象限合成后按 10×10 球头区域重采样并叠铁链层，提供值语义渲染键、LRU 动态纹理缓存与资源重载清理；`RotationCraftClient` 注册 `rotation_craft:flail_combo`，`items/flail.json` 在 bare 与普通分支补充 `combo_ball` 特例。
- 新增 `FlailComboRenderTest` 覆盖 26 球象限模型/铁链资源、像素映射边界与源码契约测试。

## 2.0.1.10 —— 彻底修复【封印】对生物压制失效（2026-12-25）

- `BallExtraTraits` 扩展封印清除：清 `setLastHurtByMob`、攻击态、拉弓/拉弩等使用物品、中立怒气、苦力怕膨胀、烈焰人蓄火与 Brain `ATTACK_TARGET`/`ANGRY_AT`；新增 `EntityTickEvent.Pre`、`LivingChangeTargetEvent`、`LivingIncomingDamageEvent` 三道拦截，`EntityTickEvent.Post` 去掉 `Enemy` 限制。
- `BlazeAttackGoalMixin` 在攻击 tick 开头检查封印，强制熄火并取消攻击；`BasaltSmokeManager.onMobDamaged` 对被封印生物早退，不再恢复仇恨。
- `BallPhysicsCore.traitFired` 增加服务端懒触发 `rollTraitsOnce`，防止第 0 刻即时命中漏掷词条。

## 2.0.1.9 —— 组合球数值类基础与数值类特性词条合成改为向上取整（2026-12-25）

- `BallFragments` 新增 `ceilValue`（带 1e-9 浮点容差）；二合一/四合一中伤害、重量、弹性、蓄力、不精确度、坚固、感应、磁吸、智慧、电击、穿透、破坏王、招蜂引蝶、滚雪球、狱火全部由向下取整改为向上取整；点金、滋养、粘附与阈值类/布尔类/唯一特性保持原规则，半成品碎片仍保留小数。
- `comboProfileRaw` 与 `toughAfterCombine` 同步改用 `ceilValue`，清除组合球取整用 `Math.floor`；同步 Wiki `球与词条.md` 说明与示例。

## 2.0.1.8 —— 修复切石机中间列表球切片预览与实际放入球对不上（2026-12-25）

- `BallCuttingRecipe` 新增 `shouldKeepCuttingOption` / `previewOptionCount`：不可切球隐藏切片条目，组合球仅保留四分之一条目且预览数量为 1，普通球保留 2/4。
- `StonecutterMenuMixin` 动态同步配方列表：读取球堆内真实球体 `BallClusterItem.asBall`，按 `sourceIndexFor` 重写预览 `FRAGMENT_SOURCE`、数量与显示栈；对球堆/组合球同 ID 换组件强制刷新 `setupRecipeList`；过滤耐久不足/唤魔书/未知来源与组合球半球条目，原版其他配方不动。
- 新增 `StonecutterBallPreviewTest`：纯逻辑、26 颗碎片资源对齐与源码契约测试。

## 2.0.1.7 —— 主防球筒【快速装填】自动装弹（CD 条/饰品栏）+ 主防狗坐下加速/空弹坐下/15% 起身回传（2026-12-25）

- 主防球筒支持【快速装填】（附魔台/附魔书），玩家背包与 Curios 饰品栏内按 `100/80/60` 刻周期自动补 1 组弹药；开始装弹即扣料并记入 `ActiveDefenseAutoReloadState`，到点安全写入，放不下则退回；球种白名单取当前槽内球种、装弹中球种与最近 2 种记忆球种。
- 客户端主防球筒叠加从底向上的半透明白色 CD 条（背包/容器/Curios/快捷栏），弹药数字压在其上；装弹/拦截改组件不触发换手晃动。
- 主防狗装弹按快速装填等级提速（站立 I/II/III=2.5/2.0/1.5 秒），坐下再翻倍（1.25/1.0/0.75 秒）；打空最后一组自动坐下，玩家可右键叫起；自动坐下的狗装填至 `max(2, ceil(15% 总弹药))` 时起身并安全传送至主人附近。
- 新增自动装弹状态组件/附件/4 项配置；补充 `WolfArmorLoadoutTest` 纯逻辑与源码契约测试。

## 2.0.1.6 —— 修复普通/空爆球筒狗不捡球 + 主防球筒狼铠中排 3 格均可放弹药（2026-12-25）

- `ModAttachments` 新增 `DOG_RELOAD_FORCED_SIT`；`WolfTubeAI` 装填前检查狼铠火药并记录强坐标记，缺火药不再坐下 10 秒；装填中补满/取空火药可提前取消，换筒/摘筒仅站起被强制坐下的狗，不误动玩家手动坐下。
- `WolfArmorLoadout` 新增 `hasAnyGunpowder`、`shouldStartTubeReload`、`shouldStandUpAfterReloadCancel`、`canManuallyPlaceBallInSlot`；主防补弹取弹顺序改为中排 1→2→3 从左到右。
- `WolfArmorMenu` 在主防球筒时允许中排三格手动/Shift 快速放入任意球或非空球堆；切回普通/空爆仍只允许主槽放入，已存在副槽球可正常取出消耗；`resetTubeTimers` 恢复强制坐下的狗；`WolfArmorHandler` 装填期主副手均禁止叫起。
- `DogBallBehavior` 捡球目标改为稀有度优先、同稀有度最近、等距实体 ID 稳定决胜，并扩展扫描覆盖狗自身周围（限制主人距离避免跟随瞬移）。

## 2.0.1.5 —— 【头皮屑】仇恨机制平衡（仅起烟瞬间掉仇恨，攻击可重新激怒）（2026-12-25）

- `BasaltSmokeManager` 新增 `clearInitialAggroForCloud`：烟幕生成瞬间一次性清除烟内及视线被遮挡怪物的当前目标、Brain 攻击目标、中立怒气与 `lastHurtByMob`；删除 `onServerTick` 每 5 刻持续清空仇恨的循环。
- 新增 `shouldBlockTargetChange` 与 `PROVOKED_TARGETS` 豁免表：烟幕存续期间仍阻断主动视线索敌，但受到玩家/生物主动攻击后立刻恢复对攻击者的仇恨，并在 20 秒（400 刻）内允许反击；`clearAggro` 补充清空 `lastHurtByMob`。
- `NetherSmokeAndGlowTest` 新增纯判定四组合与源码契约测试；同步本地双目录 Wiki（未推送）。

## 2.0.1.4 —— 修复主防白色拦截轨迹缺失 + 根治超音速拍球秒杀（2026-12-25）

- `ProjectileDamageLogic` 新增 10 参双保护中心重载：主防拦截时把被撞弹射物速度钳制到 `max(原速, 1.2)`、拦截球钳制到 `max(被撞球原速, 2.0)`，并依次避让狗与主人中心，夹缝叠加向上分量并清除水平危险分量。
- `ActiveDefenseSystem` 新增 `spawnInterceptTrail`（每 0.35 格一颗强制可见 CLOUD，8~28 颗），即时与飞行扫掠分支均画白烟；拦截球飞行途中每刻由 `BallPhysicsCore.tick()` 续画，碰撞点前再补最后一段；配置携带者/保护者 UUID 并传双中心。
- `BallPhysicsCore` 球撞球主防分支改走限速双中心偏转，不再走未限速 1D 弹性碰撞；球撞非球弹射物分支与即时拦截同步传双中心；保留 2 参/4 参旧重载。
- `ActiveDefenseAndDeflectionTest` 新增速度钳制、双中心避让与源码契约测试。

## 2.0.1.3 —— 空爆近炸多目标顶点分配（2026-12-25）

- `BallTubeLogic` 新增 `AirburstAssignedSlot` 与 `assignAirburstTargets`：主目标固定第 0 号锚点顶点，其余合法目标按距离由近到远依次占用点积最大的未占用顶点；多余弹药继续随机填充未占用顶点，`targetIndex = -1` 表示自由散射。
- `BallPhysicsCore` 近炸改为收集半径内全部合法存活生物并按包围盒距离升序；`triggerAirburst` 改为目标列表版，逐个给子球绑定 `airburstAimTargetId`，`RELEASE` 阶段沿用既有实时弹道解算分别瞄准各自目标。自然空爆 `FUSE_TIMEOUT` 与 1 参重载保持不变。
- `BallTubeTest` 新增 6 项多目标分配断言（1/3/7/20 数量、重复方向、源码契约）。

## 2.0.1.2 —— 空爆展开棱长改 1 格 + 生物近炸检测范围改 4 格（2026-12-25）

- 空爆子球正十二面体默认棱长 `2.0` → `1.0` 格（理论外接半径约 `1.4013` 格）；`airburstDodecahedronEdgeLength` 范围保持 `0.5 ~ 16.0`。
- 生物近炸默认检测半径 `3.0` → `4.0` 格；`airburstProximityRadius` 范围保持 `0.5 ~ 16.0`。
- 同步测试实例 `rotation_craft-startup.toml` 的已落盘旧值，防止旧配置覆盖新默认值；补充 `BallTubeTest` 默认值与外接半径断言；同步本地双目录 Wiki `球筒.md` / `配置项.md`。

## 2.0.1.1 —— 下界合金球合成配方材料调整（远古残骸 → 下界合金锭）（2026-12-25）

- `netherite_ball.json` 的 `8/4/6/2` 位材料由 `minecraft:ancient_debris`（远古残骸）调整为 `minecraft:netherite_ingot`（下界合金锭）；中心 `5` 位仍为下界合金升级锻造模板，产出 `count: 1` 不变。
- `BallShatterDrops` 按工作台配方反查原料，无需额外 Java 改动；新增 `NetherSmokeAndGlowTest` 配方材料断言。
- 同步本地双目录 Wiki `球与词条.md` 的下界合金球配方描述（两目录逐字一致，未推送）。

## 2.0.1.0 —— 狼铠球筒挂载系统 + 主动防御球筒【多重射击】容量翻三倍（2026-12-25）

- 主动防御球筒（含联装）适用【多重射击】，每格容量 `computeSlotCap(base, true)` = base×3，封顶 64；菜单 5 处上限统一走 `ActiveDefenseBallTubeItem.maxSlotStackOf`。
- 新增 `WolfArmorLoadout`（7 格：球筒 / 主弹药 / 2 副弹药 / 3 火药）、狼铠挂载菜单与 3 行原版风格界面、`WolfArmorHandler`（Shift+右键打开、装填期禁站立、狼铠打碎掉落内部物品）、实体附件与狼铠数据组件。
- 新增 `WolfTubeAI`：普通/空爆球筒远程轮射、坐下 10 秒装火药、装填失败放弃复位；主动防御球筒绕主人不捡球、5 秒补一组弹药、以狗为中心调用 `ActiveDefenseSystem.tickActiveDefenseForEntity` 拦截。
- 狗装备球筒狼铠时 `tierOf` 强制 `Tier.LOW`；捡回同种球优先并入狼铠三格；球筒/空爆装填锁定期间不捡球不开火。
- 新增 `WolfArmorLoadoutTest`（轮射 CD / 副槽门禁 / 多重容量与 UI 贴图 / 源码契约）并更新 `ActiveDefenseAndDeflectionTest`。

## 2.0.0.50 —— 完善空爆球筒：自然空爆底顶点对齐与生物触发弹道必中（2026-12-25）

- `BallTubeLogic` 新增 `AIRBURST_DOWN_ANCHOR` 与 `rotateIcosahedronToAnchor(anchorDir)`（Rodrigues 刚体旋转，保持 20 个顶点与 30 条等长棱）；`pickAirburstDirections` 新增 3 参锚点重载，固定保留第 0 号锚点方向；新增 `solveBallisticAimDirection`，按 MC 离散推进顺序（位移→阻力→重力）扫描并二分求最小正根，超射程取最优兜底，保证不返回零向量或 NaN。
- `BallPhysicsCore` 新增 `AirburstTriggerReason`（`FUSE_TIMEOUT` / `PROXIMITY_ENTITY` / `DEFAULT`）与 `airburstAimTargetId`（NBT `rc_airburst_aim_target`）；近炸优先于定时引信，按包围盒距离选最近合法存活生物，无目标时满 1 秒引信触发正下方对齐空爆。
- 保留 1 参 `triggerAirburst(ServerLevel)`；3 参实现按原因选取锚点：自然空爆对准正下方并固定第 0 子球为底顶点，近炸按「爆心 → 目标中心」对齐并给第 0 子球记录目标 UUID。
- 子球 RELEASE 阶段在停顿结束、真正发射前按目标实时位置/速度（过滤站地残留负重力）、真实初速、重力与阻力精确解算弹道；瞬发【尖啸】直瞄目标中心；保留原 `this.triggerAirburst(shriekLevel);` 协同。
- 新增 `BallTubeTest` 三组测试：正下方几何不变量、五种离散弹道命中/重叠、源码契约；离线测试构建并部署 `2.0.0.50`。

## 2.0.0.49 —— 修复部分球投掷 0 消耗耐久并增加每趟保底扣 1 点护栏（2026-12-25）

- `ProjectileDamageLogic` 新增 `shouldApplyMinimumThrowCost`：仅有限坚固、本趟未扣过、未空爆沉默、非虚影、非锤头时要求保底扣 1 点。
- `BallPhysicsCore` 新增并同步 NBT 字段 `durabilityConsumedThisThrow`；两处 `consumeDurability`、拦截即时结算与 `triggerAirburst` 扣耐久后均置位。
- 修补显性漏扣：`shriekLand` 弹性 0/无面时清零速度后补 `consumeDurability("尖啸")`；`bounceOffEntity` 末尾补 `consumeDurability("反弹")`。
- 新增 `ensureMinimumThrowDurabilityCost()`，并在 `enterSettledState`、`giveTo`、`hurtServer` 隐藏血量归零掉落前调用；`BallReturnHelper.deliverToOwner` 交付前同样调用，碎裂则直接 return 不再交付/掉落完整球。
- `ActiveDefenseSystem` 非 `BallPhysicsCore` 弹药回退构造 `BallProjectile` 时补齐 damage/weight/toughness/bounce。
- 新增 `BallThrowDurabilityCostTest`；离线全量测试通过；部署 `2.0.0.49.jar` 并移除 `2.0.0.48.jar`。

## 2.0.0.48 —— 支持球堆装填主动防御球筒（2026-12-25）

- `ActiveDefenseTubeContents` 新增 `ballCountInSlot`：球堆按内部球列长度计数，普通球按堆叠数计数；`ammoPairs` 按实际球数计算；`consumeOnePair` 识别球堆并逐颗取出最低耐久的一颗，剩余球重新封装为球堆（空则清空），普通球保持原逻辑，同时扣 1 个火药。
- `ActiveDefenseTubeMenu` 新增 `computeClusterInsertCount` 与 `tryInsertFromClusterIntoSlot`：上行球槽允许放入不超过每格上限的球堆，右键拆入 1 颗、左键/Shift 批量拆入至上限，按空槽/已有球堆/普通球三种情形合并或转普通堆叠，并从来源球堆扣减；重写 `clicked` 拦截球堆点击，升级 `quickMoveStack` 支持球堆批量分流，阻止大球堆被原版点击硬塞。
- 新增拆入数量全分支与源码契约单测；离线全量测试通过；部署 `2.0.0.48.jar` 并移除 `2.0.0.47.jar`。

## 2.0.0.47 —— 拦截碰撞即时扣除耐久、不坚固球即时碎裂与完整命中效果（2026-12-25）

- `ProjectileDamageLogic` 新增 `InterceptDurabilityResult` 与 `computeInterceptDurability`：永久坚固 `-1` 不扣不碎，不坚固 `<=0` 碰撞即碎，有限坚固扣除 `1 + max(0, extraCost)`，归零即碎。
- `BallPhysicsCore` 新增 `tryTriggerHellfireOnceAt(level, hitPos)`，原 `tryTriggerHellfireOnce` 委托到球当前位置；重写 `handleActiveDefenseIntercept`：先补掷骰并同步位置，补全【狱火】【脉冲】【尖刺】【尖啸】【引雷】【粘附】、本球材质命中音与拦截音；按上述判定即时扣除耐久/碎裂，碎裂时发送 `ParticleTypes.ITEM` 粒子并调用 `burst()`，未碎裂的【头皮屑】启动标准 5 秒喷烟，移除旧的 `tryAnchorStickSmoke` 与 `consumeDurability` 调用。
- 即时拦截与其它弹射物偏转现在同时设置 `hasImpulse`（26.3 以反射兼容字段，实际以 `setDeltaMovement` + `needsSync` 为保证）、`needsSync`，并对被拦敌方【智慧】球清零 `wisdomLockedTargetId` / `wisdomLockedTicks`。
- 新增拦截耐久全分支与源码契约单测；离线全量测试通过；部署 `2.0.0.47.jar` 并移除 `2.0.0.46.jar`。

## 2.0.0.46 —— 修复主动防御球筒计数显示与解析预判即时拦截（2026-12-25）

- **计数显示/同步**：`ActiveDefenseTubeDecorator.DECORATION_HEIGHT` 由 24 改为 18，新增 `isWithinViewport`，快捷栏槽位恢复显示；颜色显式 `0xFFFFFFFF` / `0xFFAAAAAA`。`ActiveDefenseTubeContents` 紧凑构造对非空 ItemStack 做 `.copy()`，并按槽位长度与 `ItemStack.isSameItemSameComponents` + count 重写 `equals/hashCode`。`ActiveDefenseTubeMenu` 容器维护 `liveSlots` 镜像，get/remove/set/setChanged/clear 全部即时 `syncToStack()` 并 `playerInventory.setChanged()`，修复 Shift 合并堆叠时不写回组件的问题。
- **拦截重构**：`ActiveDefenseSystem` 新增解析预判 `solveIntercept` 与 `InterceptSolution`，移除 `scale(2.0D)` 硬编码；单弹射物按 UUID 永久只尝试一次（200 刻清理超过 1200 刻旧记录）；完整过滤静止箭、已落定/空爆/拦截球、钓鱼钩、经验瓶、友方弹射物与受保护的玩家弹射物；原版弹药回退 `new BallProjectile`；计算交汇点，`timeTicks <= 1.25` 时撒 5 颗 CLOUD 轨迹粒子并立即结算偏转/词条/额外 50 点耐久，否则交给无节流连续扫掠；同一刻允许多个目标逐一拦截。
- **碰撞扫掠**：`BallPhysicsCore` 新增 `resolveImmediateActiveDefenseIntercept`，在交汇点即刻令拦截球与目标弹射物偏转并触发拦截结算；`tick` 对未结算主防拦截球或速度平方 > 4 的球解除 4 刻碰撞节流；球与其它弹射物查询框改为 `new AABB(from, this.position()).inflate(contact + 1.0D)` 整段胶囊，主防拦截球接触半径放宽至 0.9D 并跳过球间 id 顺序限制。
- **测试**：新增 `isWithinViewport`、内容值相等/防御性拷贝、`solveIntercept` 迎面/侧飞/静态靶以及源码契约断言；离线全量测试通过；部署 `2.0.0.46.jar` 并移除 `2.0.0.45.jar`。

## 2.0.0.45 —— 修复主动防御球筒 UI 错位与原版空槽轮廓（2026-12-24）

- 修复 `ActiveDefenseTubeScreen` 直接整张 `generic_54.png` 顶部拼接导致的玩家背包框错位：改为标题栏+2 行箱子（0..53）与原版玩家背包（v=126、高 96）两段拼接，GUI 高度 150。
- 修正 `ActiveDefenseTubeMenu` 四个 Y 常量（18 / 36 / 67 / 125），新增 `slotLeftX(int barrels)` 按原版整格公式水平居中（9 联→8 … 1 联→80），并用它替换旧的 `left` 计算。
- 联装数不足 9 时先用原版灰底抹掉多余凹槽，再逐格贴回居中有效的 18×18 原版单槽贴图；空槽轮廓按 `slot.x, slot.y` 原位绘制（不再减 1）；删除重写的 `extractLabels`，消除标题重影。
- 空槽轮廓图已由猫猫替换为 MC 26.3 原版雪球/火药单色轮廓，本版未修改这两张图。
- 新增 `activeDefenseTubeLayout` 布局单测（4 个 Y 常量、5 个槽位 X、源码契约）。

## 2.0.0.44 —— 狱火修复 + 尖啸 PVP + 球/弹射物碰撞 + 主动防御球筒（2026-12-24）

- **狱火修复**：`ProjectileDamageLogic` 新增 `effectiveVolleyAge`；`BallPhysicsCore` 新增 `airburstReleaseTick`/`airburstVolleyId` 并同步 NBT，空爆子球同批免撞改用释放龄与批次 ID；命中实体与方块时把精确撞击点传给狱火溅射。`BallHeatHelper` 新增 4 参重载，方块加热前只对中心位置做一次 `ServerProtectionGuard.canPlaceOrModifyBlock` 检查，批量写热量后统一 `markDirty()`；`ProspectingHeatData` 条目上限扩容至 16384 并新增不标脏的 `addHeatRaw`。
- **尖啸 PVP**：`BallExtraTraits.shouldSkipShriekTargetByPvp` 接入 `shriekSegment`、`shriekImpactOnly`、`shriekPathOnly` 三处生物循环，玩家目标受 PVP 保护拦截。
- **球 ↔ 弹射物碰撞**：`ProjectileDamageLogic` 新增 `computeProjectileDeflection` 沿法线一维弹性解算并保证被保护方向翻转外推；`BallPhysicsCore.collideWithNearbyBalls` 统一同批免撞与主防拦截球旁路，新增与非 `BallProjectile` 的其它 `Projectile` 连续线段碰撞、速度偏转与穿透防护；主动防御拦截成功时结算狱火/脉冲/尖刺/尖啸/头皮屑并按配置扣除 50 点耐久。
- **主动防御球筒**：新增 `ActiveDefenseTubeContents`（Cod​​ec/StreamCodec 注册为 `ModComponents.ACTIVE_DEFENSE_TUBE_CONTENTS`）、`ActiveDefenseBallTubeItem`、`ActiveDefenseTubeMenu`、`ActiveDefenseTubeScreen`、`ActiveDefenseTubeDecorator`、`ActiveDefenseCurioAccess`、`ActiveDefenseSystem`；注册 1/3/5/7/9 联装物品与创造栏、模型/语言/Curios 三槽标签；新增主防配方（7139 铁锭 + 46 活塞 + 2 侦测器）与 4 张联装升级配方；`BallTubeUpgradeRecipe` 合并内容与 500 基础耐久；界面空槽绘制猫猫新绘 7 张贴图中的两张槽位轮廓，右下角装饰器显示弹药组数并做 16×24 越界保护。
- **配置**：新增 `activeDefenseRadius=5.0`、`activeDefenseSpeedMultiplier=10.0`、`activeDefenseInterceptToughnessCost=50`、`activeDefenseMaxSlotStack=2`。
- **测试与部署**：新增 `BallAirburstHellfireBlockHeatTest`、`ActiveDefenseAndDeflectionTest`；离线全量测试构建通过；部署 `2.0.0.44.jar` 并移除 `2.0.0.43.jar`（未修改猫猫已落盘 7 张贴图）。

## 2.0.0.43 —— 【照明】与【荧光】区域融合批量扫描及动态光源网格优化（2026-12-24）

- **【照明】区域融合**：`BallIlluminate.tick` 改为 O(1) 登记进按维度缓冲 `PENDING_BY_DIM`，新增 `LevelTickEvent.Post` 统一处理；同刻按 `(体素键, owner UUID)` 去重并用 `groundCache` 缓存 48 格地面射线；新增 `sampleVoxelKey`、`clusterIntersectingBounds`、`unionBounds` 纯逻辑，按 4 格 pad 将相交区域融合为连通簇，每簇仅 1 次大 AABB 实体查询，`illuminatedThisTick` 去重后每只生物仅施加一次发光效果/刷新到期/变色同步/2 颗阵营粒子。
- **【荧光】动态光源网格融合**：`BallLightManager` 新增 `LIGHT_CELL_SIZE=3`、`LIGHT_HOLD_TICKS=4`、`MAX_LIGHT_UPDATES_PER_TICK=24`、`lightCellKey`、`shouldExpireLightCell`；`tickFluorescence` 改为按维度缓冲登记；`LevelTickEvent.Post` 按 3×3×3 粗网格共享 15 级光源，已有光源仅刷新活跃刻，失覆盖滞留 4 刻后回收，单维度单刻最多 24 次放置/拆除，所有 `setBlock` 使用 flag 2；发光扫描每 5 刻按区域聚类并去重，同批生物仅施加一次。
- **缓存与拖尾限频**：`BallIlluminate`/`BallLightManager` 提供 `clearRuntimeCaches` 并接入 `BallPhysicsCore.clearRuntimeCaches`；`redstoneTrailTick` 对 `isMultishotSide` 子球拖尾间隔由 2 刻降为 6 刻（主球仍为 2 刻）。
- **测试与部署**：新增 `BallLightClusterOptimizationTest` 覆盖聚类/并集、粗网格负坐标与过期判定、全部源码契约；离线全量 285 例通过；部署 `2.0.0.43.jar` 并移除 `2.0.0.42.jar`。

## 2.0.0.42 —— 球筒贴图方向调整（2026-12-24）

- 所有球筒、联装球筒与空爆球筒贴图已逆时针旋转 90°，炮口统一朝向物品栏左上（仅资源贴图调整，未改动 Java 源码）。

## 2.0.0.41 —— 词条联动与 MC 26.3 `damageCooldownTime` 全面修复（2026-12-24）

- **【尖啸】全面联动**：`BallPhysicsCore` 新增 `tryTriggerHellfireOnce(ServerLevel)` 跨包入口；`BallExtraTraits` 新增 `shouldTriggerAncientOnShriekHurt`、`shouldAvoidSameSideByKindness`、`isProtectedByKindness` 与 `shriekHurtWithTraits`，让尖啸路径/落点伤害接入【远古 N】【狱火 X】【唤魔】【电击 N】【熔融】【魔法】【敛财】【封印】【金光闪闪】【招蜂引蝶 N】【尖刺】；路径/落点每次仅首个触发实体允许生成类词条（`pathSpawnUsed/impactSpawnUsed`），粘附冲击波与虚影路径不额外生成实体，并在唤魔移除球后立即中止；尖啸三条生物循环补【善良】同阵营避友。
- **MC 26.3 无敌帧统一**：`shriekHurt` 改为返回 `boolean`，普通与末影龙部件分支在结算前后清零 `damageCooldownTime` 与 `invulnerableTime`（虚影通道同步保存/恢复龙冷却，普通虚影通道走 `hurtWithContext` 返回值）；`BallShockChain` 保存/清零/失败还原 `damageCooldownTime`；`AncientExecutionTracker` 补处决前清零并新增 `onAncientHit(level, ancientThreshold, killer, victim)` 重载；`MobBallSpecials` 改用 `BallWisdomHelper.isInInvulnerableFrame(victim)` 并在 `onDamagePost` 补接【远古 N】。
- **范围词条【善良】避友**：`BallThunder` 的 `release` 范围/单体伤害与 `collect` 候选过滤均跳过同阵营目标；`BallHeatHelper.triggerHellfireSplash` 对同阵营生物跳过热量注入。
- **【滚雪球】合并补齐**：`BallSnowballHelper` 新增 `hasMergeableSpecialTraits`、`mergeHellfire`、`mergeAncientThreshold`；`mergedProfile` 早退改用新判断（覆盖引雷/熔融/狱火/远古等），并合并狱火与远古阈值。
- **【粘附】三缺口修复**：`BallStickHelper` 命中支持 `EnderDragonPart`（原子龙部件清零冷却后还原速度并继续词条）、普通/虚影通道统一走各自无敌帧处理；【封印】补玩家安全门，【敛财】兼容无 LivingEntity 主人的发射器来源。
- **测试与部署**：新建 `BallTraitSynergyRegressionTest` 覆盖纯逻辑全分支与全部源码契约；离线全量 282 例通过；部署 `2.0.0.41.jar` 并移除 `2.0.0.40.jar`。

## 2.0.0.40 —— 修复【智慧】卡在怪碰撞箱内 0 伤害抽搐（2026-12-24）

- **统一可命中门控**：`BallPhysicsCore` 新增 `isPiercingIgnored(Entity)` 与 `canWisdomHitTarget(Entity)`（目标为 null、已在 `piercingIgnoreEntityIds` 或 `canHitEntity` 返回 false 时一律拒绝），并将 `markEntityHitCooldown` 改为包内可见；新增 `wisdomOverlapTicks` 并在 `clearWisdomOrbitState()`、`onHitEntity()` 清锁处归零。
- **全链路接入**：`BallWisdomHelper` 的 `tryWisdomLock`（怪物主人目标分支与主扫描）、`findHigherTierTarget`、`tickOrbit` 的 `switchTarget` 扫描、`steerLockedTarget` 开头有效性检查全部接入 `!ball.canWisdomHitTarget(...)`，避免锁定穿透免疫/不可命中的目标导致每刻 180° 抽搐且 0 伤害。
- **重叠脱离兜底**：`BallWisdomHelper` 新增 `WISDOM_OVERLAP_STALL_LIMIT=3`、`canWisdomLockCandidate`、`shouldReleaseOverlapStall`；`steerLockedTarget` 在制导转向前检测球与目标碰撞箱 `inflate(0.1)` 重叠，连续 3 刻仍重叠则释放锁、`markEntityHitCooldown(target)`、沿远离目标方向以不低于 0.6 的速度弹开并同步；离开重叠则重置计数；`releaseLock`、`lockOnto`、`launchOrbitStrike` 均清零重叠计数。
- **测试与部署**：`BallWisdomIFrameHoverTest` 新增 `canWisdomLockCandidate` 全分支、`shouldReleaseOverlapStall` 阈值与源码契约断言；离线全量 278 例通过；部署 `2.0.0.40.jar` 并移除旧 `2.0.0.39.jar`。

## 2.0.0.39 —— 【智慧】重锁再武装【尖啸】+ 空爆防钻方块 + 粒子清晰度优化（2026-12-24）

- **尖啸重武装**：`BallWisdomHelper` 新增 `WISDOM_SHRIEK_REARM_COOLDOWN_TICKS=4` 与纯函数 `canRearmShriekOnWisdomLock`；`lockOnto` 末尾及 `launchOrbitStrike` 的 free 分支末尾调用 `ball.tryRearmShriekFromWisdom`。`BallPhysicsCore` 新增 `wisdomShriekRearmCount`、`lastShriekTriggerTick` 与 `tryRearmShriekFromWisdom(ServerLevel)`：首次尖啸空放后记录触发刻并清除普通追踪锁，之后被【智慧】重新锁定/转向时在冷却与总次数（封顶 `profile().wisdom()`、含尖啸/非沉默/非展开/非粘附/非喷烟/非回归门禁）校验通过后重置 `shriekFired/shriekDone` 重新武装，避免一次放空永久退化。
- **空爆防钻方块**：`BallTubeLogic` 新增 `AIRBURST_WALL_MARGIN=0.35`、`AIRBURST_MIN_EXPAND_RADIUS=0.25` 与 `clampedAirburstRadius`；`triggerAirburst` 对每个子球方向用 `ClipContext` 探测到方块距离，按墙面安全余量钳制正十二面体展开半径（极近墙保底 0.25 格）；`tick()` 的 `RELEASE` 分支落位前加入 `noCollision` 自由空气兜底（沿 `-releaseDir` 最多退 4 步、每步 0.35 格，仍碰撞回退 `airburstStageOrigin`），防止解除沉默瞬间卡入方块导致尖啸 0 格截断。
- **粒子与测距**：`BallExtraTraits.shriekSegment` 的 `multishotSide` 短段音波粒子密度改为 `Math.max(3, (int) (from.distanceTo(end) / 1.5D))`；`BallWisdomHelper.findShriekWisdomTarget` 统一使用 `candidate.getBoundingBox().getCenter()` 作为测距中心（`isShriekCandidateInRange(point, candCenter, wisdomRadius)` 与距离排序一致）。
- **测试与部署**：`BallShriekWisdomRefractTest` 新增 `canRearmShriekOnWisdomLock` 全分支及源码契约；`BallTubeTest` 新增 `clampedAirburstRadius` 无墙/靠墙/极近保底断言与源码契约；离线全量 276 例通过；部署 `2.0.0.39.jar` 并移除 `2.0.0.38.jar`。

## 2.0.0.38 —— 空爆子球三阶段改造：沉默展开正十二面体 → 顶点停顿 → 原速齐射（2026-12-24）

- **正十二面体几何与阶段纯逻辑**：`BallTubeLogic` 新增 `dodecahedronCircumradius(edgeLength)`（R = a·√3·φ/2，a=2 时约 2.8025 格，20 个顶点恰好 30 条棱长 2.0）、`AirburstStagePhase{EXPANDING,PAUSING,RELEASE}`、`AirburstStageStep` 与 `computeAirburstStageStep`（匀速直线到顶点 → 顶点精确停顿 → RELEASE）。
- **配置**：`Config.ball_tube` 新增 `airburstDodecahedronEdgeLength=2.0`（0.5..16.0）、`airburstExpandTicks=8`（1..100）、`airburstPauseTicks=6`（0..100）及 getter。
- **核心状态机**：`BallPhysicsCore` 新增同步字段 `DATA_AIRBURST_STAGING` 与 `isAirburstStaging/setAirburstStaging`、服务端阶段字段（origin/dir/speed/radius/ticks/expand/pause）与 `startAirburstStaging`；`triggerAirburst` 改为让每颗子球从母球位置沿分配方向启动沉默展开（保留 `multishotSide`、初始耐久及全部属性继承）。
- **tick 三阶段**：紧接 replay 检查后先驱动空爆阶段——客户端按同步速度推进位置并保持无重力/无碰撞；服务端逐刻按 `computeAirburstStageStep` 展开、顶点停顿，RELEASE 时解除沉默/恢复物理重力、清空阶段字段并调用 `shoot` 原速齐射，本刻穿透执行常规 tick 让【尖啸】/【智慧】等词条正常爆发。
- **全链路沉默防护**：`canHitEntity`（自身与对方）、`hitTargetOrDeflectSelf`、`onHit`、`onHitEntity`、`collideWithNearbyBalls`、`canEnterSettledState`、`getAirDrag` 均对 staging 状态生效；实体 NBT 持久化 `rc_airburst_staging` 及 origin/dir/speed/radius/ticks/expand/pause，读档缺 origin/dir 时安全解除沉默。
- **测试与部署**：`BallTubeTest` 新增正十二面体顶点/30 棱几何验证、三阶段步进（8 刻展开 + 6 刻停顿 + RELEASE）与源码契约断言；离线全量 273 例通过；部署 `2.0.0.38.jar` 并移除旧 `2.0.0.37.jar`。

## 2.0.0.37 —— 【尖啸】未被阻挡时射程上限调整为 64 格（2026-12-24）

- `Config.shriek.maxRange` 默认值由 `256.0` 改为 `64.0`（保持可配置范围 `8.0..4096.0`）；`BallExtraTraits.SHRIEK_MAX_RANGE` 常量及注释同步为 `64.0D`，并更新 `FlailHeadEntity` 相关说明，明确未被方块阻挡时沿射线最多 64 格收尾，撞墙仍按实际碰撞点结算与反射。
- 同步测试客户端旧配置 `rotation_craft-startup.toml` 的 `maxRange = 256.0 → 64.0`，避免 NeoForge 保留旧值覆盖新默认值。
- `BallShriekWisdomRefractTest` 增加默认 64 格断言；离线全量 270 例通过。

## 2.0.0.36 —— 修复【尖啸】+【智慧】追踪与折射失效（2026-12-24）

- **远距候选与视线**：`BallWisdomHelper` 新增纯函数 `isShriekCandidateInRange`（严格以当前射线点 `point` 为圆心判断智慧半径）与 `findShriekWisdomTarget`，移除原 `steerToward` 的 64 格发射点距离门，补上从当前射线点到候选包围盒中心的方块视线 `ClipContext` 检测（仅 MISS 可选），保留排除集与 `isBetterCandidate` 优先级排序；`steerToward` 直接委托 `findShriekWisdomTarget` 并返回指向目标胸口中心的单位向量。
- **统一接口**：`BallPhysicsCore` 新增 `public int getWisdomRemainingForShriek()`（未初始化 -1 按 profile 智慧次数计算，最低 0），供尖啸读取本趟智慧折射额度。
- **撞墙反射顺序**：`BallExtraTraits` 新增 `computeShriekPostBounceDir(incomingDir, faceNormal, steeredDir)` 与 `projectOntoSegment`；撞墙时先按入射方向做镜面反射得到离墙起点，再以 `steerPathWithExclude` 判断追踪方向，只有追踪方向确实朝向墙外（dot > 0.05）才采用，否则回退镜面反射，修复先转向后反射导致射回地下/墙内的问题。
- **空中追踪与连锁折射**：重构 `shriek()` 射线循环，维护 `shriekVisited`、`wisdomRefractLeft`、`wisdomRefractTotal = max(SHRIEK_WISDOM_MIN_SEGMENTS, getWisdomRemainingForShriek())`、`maxSteps = maxBounces + total*2 + 2`，每步先检索智慧：
  - 分支 A：当前射线点半径内有未访问目标则直接朝目标胸口夹取并折跃命中、记入 visited、扣折射额度；未撞墙且仍有射程与穿透额度时消耗穿透并推进到目标中心继续连锁下一只；
  - 分支 B：沿当前段胶囊扫描中途进入智慧半径的目标（`projectOntoSegment` 取最小 t、垂直距离 ≤ wisdomRadius、拐点到目标无遮挡），段截断到拐点并以 `triggerImpact=false` 只铺音波路径与路径伤害，下一轮由分支 A 折向贯穿，实现怪群间连锁折射。
- **空中不误爆**：`shriekSegment` 新增 `triggerImpact` 参数，仅 true 时结算落点 10 格范围伤害、debuff、`WARDEN_SONIC_BOOM` 音效与 `shriekBurst` 球壳粒子；空中折射拐点传 false。
- **测试与部署**：新建 `BallShriekWisdomRefractTest` 覆盖反射方向优先级、投影、远距候选范围与源码契约；离线全量 270 例通过；部署 `2.0.0.36.jar` 并移除 `2.0.0.35.jar`。

## 2.0.0.35 —— 粘附、尖刺与逆流虚影独立无敌帧同步适配 MC 26.3 `damageCooldownTime`（2026-12-24）

- **全仓补齐**：同步修复 4 处仍仅操作旧 `Entity#invulnerableTime` 的无敌帧逻辑，全面兼容 MC 26.3 `LivingEntity#damageCooldownTime`：
  - `BallStickHelper.stickStrikeInner`：伤害前同步清零 `living.damageCooldownTime = 0`。
  - `BallStickDamageGuard.onIncomingDamage`：伤害前同步清零 `event.getEntity().damageCooldownTime = 0`。
  - `DripstoneShard`：判断 `living.damageCooldownTime > 0 || living.getInvulnerableTime() > 0`，并保存/清零/失败恢复 `damageCooldownTime`。
  - `PhantomIFrameTracker.hurtWithIndependentIFrames`：在 `try/finally` 前后同步保存/清零/恢复 `target.damageCooldownTime`。
- **测试**：`BallWisdomIFrameHoverTest` 新增 `mc263DamageCooldownContracts` 覆盖上述 4 处源码契约。

## 2.0.0.34 —— 修复 MC 26.3 无敌帧字段迁移导致【智慧】球壳环绕第 0 刻退出的致命问题（2026-12-24）

- **根因定位**：反编译 MC 26.3 `LivingEntity` 字节码确认，原版受伤无敌帧已从 `Entity#invulnerableTime` 迁移至 `LivingEntity#damageCooldownTime`（受伤时置 `20`，`> 10` 拦截伤害）；`Entity#getInvulnerableTime()` 受伤后恒为 `0`，导致 `BallWisdomHelper.tickOrbit` 在进入环绕的第 0 刻就误判无敌帧已结束、立刻退出环绕重击，`BallPhysicsCore.onHitEntity` 的 `targetWasInIFrame` 也恒为 `false`。
- **修复**：`BallWisdomHelper` 新增 `effectiveInvulnerableTicks(damageCooldownTime, entityInvulnerableTime)`、`invulnerableTicksOf(LivingEntity)` 与 `isInInvulnerableFrame(LivingEntity)`，统一取 `Math.max(entity.damageCooldownTime, entity.getInvulnerableTime())`；`BallPhysicsCore.onHitEntity` 改调 `BallWisdomHelper.isInInvulnerableFrame(iFrameCheck)`。
- **测试**：`BallWisdomIFrameHoverTest` 补充 `effectiveInvulnerableTicks` 与 `damageCooldownTime` 源码契约断言。

## 2.0.0.33 —— 【智慧】球壳环绕 3D 散开、丝滑步进与防擦地精修（2026-12-24）

- **平射叉积散开修复**：`BallWisdomHelper.computeOrbitAxis(rel, bounce, seed)` 在叉积退化或接近纯水平（`|cross.normalize().y| < 0.15`）时统一启用 `seed`（黄金角方位角 + 6.3°~18° 倾角 + 奇偶正反旋向）散开，并把最大轨道倾角从 25° 收紧到 18°（`MIN_ORBIT_AXIS_Y=cos(18°)`），彻底避免多球平射时挤在同一条擦地平面。
- **丝滑角步进与防擦地钳位**：新增 `ORBIT_MAX_THETA_PER_TICK=0.135π`（约 24.3°/刻）、`ORBIT_MIN_THETA_PER_TICK=0.18`（约 10.3°/刻），`computeOrbitNextPos` 新增 6 参重载支持 `minY` 底部安全高度钳位（保持 3D 球壳半径严格等于 2.0）；`tickOrbit` 传入 `target.getY() + 0.35D`，并在目标失效/死亡/卸载时同步清理 `clearOrbitStrikeReservation`。
- **环绕免除空气阻力**：`BallPhysicsCore.getAirDrag()` 对 `this.isWisdomOrbiting()` 返回 `1.0F`，消除原版 `applyInertia()` 的 `0.99` 减速导致的客户端/服务端位置偏移与微抖。
- **测试**：更新 `BallWisdomIFrameHoverTest`（18° 倾角、6 个不同 `seed` 的平射轴互不相同、丝滑角速度区间、`minY` 钳位恒定 2.0 半径、近距平滑扩张与新源码契约）。

## 2.0.0.32 —— 【智慧】多球环绕随机轮流突袭 + 3D 散开 + 防互撞（2026-12-24）

- **单目标随机轮流突袭**：`BallWisdomHelper` 新增 `ORBIT_STRIKE_RESERVATION_TICKS=10`、`WISDOM_ORBIT_MAX_TICKS=240`、`selectRandomOrbitStrikerIndex`、`isOrbitStrikerReservationActive` 与按维度隔离的 `ORBIT_STRIKE_RESERVATIONS`（WeakHashMap）预约表；`tickOrbit` 保留 2 格内其他目标转火为最优先，在目标无敌帧结束时从当前环绕该目标的候选球中随机仅派 1 颗 `launchOrbitStrike` 俯冲，其余继续留在 2 格球壳等待下一轮，突袭预约 10 刻内防止重复派球。
- **3D 立体散开**：`computeOrbitAxis` 新增 `seed` 三参重载（两参兼容委托 seed 0），共线退化时按实体 ID 生成倾角约 6°~25°、正反旋向交替的分散轴；`enterOrbit` 使用 `ball.getId()` 计算轴，避免多球同向齐射叠成一颗。
- **禁止环绕球互撞**：`BallPhysicsCore.canHitEntity` 对 `BallPhysicsCore` 分支增加 `this.isWisdomOrbiting() || otherBall.isWisdomOrbiting()` 直接屏蔽；`ballTickPost` 在环绕时跳过 `collideBallsTick()`；`collideWithNearbyBalls` 遍历其他球时跳过任一方处于环绕态的碰撞。
- **命中清理预约**：`onHitEntity` 在 `hurt == true` 且命中 `LivingEntity victim` 时调用 `BallWisdomHelper.clearOrbitStrikeReservation(serverLevel, victim.getUUID())`，让后续目标未被命中时不再被残留预约阻塞。
- **测试**：`BallWisdomIFrameHoverTest` 新增随机索引边界、预约有效期、三参轴分散/正反旋向与源码契约断言；全量 265 例通过。

## 2.0.0.31 —— 修复【智慧】半径 2 格球壳环绕未生效（2026-12-24）

- **智慧次数懒初始化**：`BallPhysicsCore` 新增 `ensureWisdomUsesInitialized()`，在 `rollTraitsOnce()`、`onHitEntity()` 伤害/环绕判定前及 `ballTickPost()` 初始化位置调用；修复首次直击时 `wisdomUsesLeft == -1` 导致 `shouldEnterOrbitAfterHit` 的“仍可追踪”判定恒为 false、无法进入环绕及影响发光倍率的问题。
- **环绕轴倾角钳制**：`BallWisdomHelper.computeOrbitAxis` 在叉积退化时直接返回竖直轴 `(0,1,0)`；并对一般轴把 `|y|` 钳制到 `MIN_ORBIT_AXIS_Y=cos(25°)` 以上，确保轨道平面相对水平面倾角 ≤25°、半径 2 格最低点仅低于目标中心约 0.845 格，杜绝钻地。
- **球壳步进平滑**：`computeOrbitNextPos` 增加径向平滑扩张（`curDist + max(speed, 0.85)` 渐进到半径，最多 1~2 步）并把单刻角步进钳制到 `0.12..0.24π`，保留原始弹开速度存储于 `wisdomOrbitSpeed`，修复无敌帧窗口内大折线/径向瞬移。
- **环绕方块保护与客户端同步**：新增同步字段 `DATA_WISDOM_ORBIT_TARGET_ID`（默认 -1）及 `get/setWisdomOrbitTargetEntityId`、`isWisdomOrbiting`，在 `clearWisdomOrbitState`/`enterOrbit`/`clearOrbit` 维护双端 ID；`shouldIgnoreOrbitCenterCollision` 同时匹配服务端 UUID 与客户端同步 ID；`onHit` BLOCK 分支在 `isSettled()` 之后保护环绕态（翻转环绕轴、安全退墙、清速后 `return`，不触发 bounceOff/扣耐久）；`canEnterSettledState()` 对环绕态返回 false；`ModEntities.BALL` 的 `updateInterval(10)` 改为 `2`。
- **测试**：更新 `BallWisdomIFrameHoverTest`（轴倾角 ≤25°、球壳 2.0 多步稳定、高速单步 ≤0.25π、近距 0.4 格 1~2 步扩张、源码契约）；全量 261 例通过。

## 2.0.0.30 —— 【智慧】升级为「半径 2 格 3D 球壳轨道环绕」机制（2026-12-24）

- **Config.wisdom**：新增 `orbitRadius`（默认 `2.0`，范围 0.5..8.0）与 `orbitSwitchRadius`（默认 `2.0`，范围 0.5..10.0）及 getter `wisdomOrbitRadius()` / `wisdomOrbitSwitchRadius()`。
- **BallPhysicsCore**：新增球壳环绕状态字段 `wisdomOrbitTargetId / wisdomOrbitSpeed / wisdomOrbitAxis / wisdomOrbitTicks / wisdomOrbitFreeReattack / pendingWisdomOrbitTarget / pendingWisdomOrbitFreeReattack`，在 `setSettled(true)` 与 `resetThrowTraitFlags()` 清零；新增 `clearEntityRehitCooldown(Entity)`；三处碰撞门由 2.0.0.29 的无敌帧拦截改为 `shouldIgnoreOrbitCenterCollision`（仅环绕态屏蔽环绕中心，非环绕态正常撞击原版无敌帧高伤叠加）。
- **命中结算**：`onHitEntity` 记录 `targetWasInIFrame`，发光目标倍率延后清零（仅 `hurt == true` 才清 `wisdomUsesLeft/wisdomTargetGlowing`，否则恢复 `wisdomHitMultiplier=1`），命中后按 `shouldEnterOrbitAfterHit` 登记环绕目标（`hurt` 且仍可追踪，或 `!hurt && iFrame` 免费再攻）；反弹路径在 `bounceBack()` 取得真实速度后调用 `enterOrbit`，`friendlyBounced` / 穿透继续 / 破碎分支清空 pending。
- **BallWisdomHelper**：撤除 2.0.0.29 在 `lockOnto` / `steerLockedTarget` 的无敌帧提前 return；新增 `shouldEnterOrbitAfterHit`、`shouldIgnoreOrbitCenterCollision`、`computeOrbitAxis`、`computeOrbitNextPos`、`enterOrbit`、`tickOrbit`、`clearOrbit`；环绕半径 2 格、保留弹开速度且无重力，2 格内近距转火（排除中心/主人/载具/无敌帧/冷却并检查遮挡），无敌帧结束退出环绕并清防粘连冷却后以不低于原速再次锁定攻击（免费再攻分支不额外扣次数）；`stillTracking` 纳入环绕目标。
- **测试与配置**：`BallWisdomIFrameHoverTest` 更新为 2.0.0.30（纯函数分支、球壳半径与步进、源码契约）；全量 261 例通过。测试客户端 TOML 本版无新增配置项需同步。

## 2.0.0.29 —— 优化【智慧】：锁定目标处于无敌帧时保持无重力惯性漂浮、免碰撞伤害（2026-12-24）

- `BallWisdomHelper` 新增纯函数 `isInInvulnerableFrame(int)`（`invulnerableTime > 10`）与 `shouldBlockHitOnLockedIFrame(hasWisdom, isLockedTarget, targetInIFrame, isPhantomReplay)`，以及实体判定 `shouldIgnoreLockedIFrameCollision(ball, target)`（仅带【智慧】、锁定同一目标、目标处于无敌帧且非虚影回放时生效）。
- `BallPhysicsCore` 在 `canHitEntity`、`onHit`（实体碰撞）、`onHitEntity` 三处碰撞入口接入该护栏：无敌帧期间碰撞零伤害、不反弹、不扣耐久、不消耗发光倍率、不解除锁定。
- `lockOnto`：完成锁定记录与成就后，若目标处于无敌帧且非虚影回放，仅开启并保持 `setNoGravity(true)` 后直接 return，不清零/不改速度；`steerLockedTarget`：通过全部存活/加载/视线/超时校验后、转向计算前插入同样的无敌帧分支，仅 `setNoGravity(true)`、`wisdomNoTargetTicks=0`、`wisdomHitGrace=max(...,2)` 后 return，保持无重力惯性漂浮；无敌帧结束后恢复原有制导。转向时若球心与目标胸口 `aim` 几乎重合（`direction.lengthSqr() <= 1e-6`），用兜底单位方向 `(0,-1,0) * speed` 并 `needsSync=true` 确保立刻恢复命中。
- 新建 `BallWisdomIFrameHoverTest`：覆盖无敌帧阈值 11..20/0..10、`shouldBlockHitOnLockedIFrame` 全分支，以及三处碰撞入口、`lockOnto`/`steerLockedTarget` 无敌帧分支无 `Vec3.ZERO` 的源码契约；全量 258 例通过。

## 2.0.0.28 —— 修复联装/空爆球筒发射回响球丢失本体 + 空爆与尖啸协同 + 退墙 bug 修复（2026-12-24）

- **强加载票据与配额**：`BallPhysicsCore` 强加载票据申请改为 `this.returnToOwner && !this.multishotSide`，禁止多重射击/空爆的侧翼分身抢占玩家配额；`Config` 默认 `maxForcedChunksPerPlayer=12`、`maxForcedChunksPerLevel=64`。
- **尖啸射线模拟距离护栏**：`BallExtraTraits.clipToLoadedOnly` 沿途优先要求 `level.isPositionEntityTicking(p)`，起始 16 格内退回 `level.isLoaded(p)` 防误截，避免回响球尖啸把本体送入边缘休眠区块导致丢失。
- **空爆与【尖啸】/【忠诚】协同**：常规空气爆检测增加 `!homingBack && !shriekDone` 防回归途中误爆；`ballTickPre` 尖啸门禁增加 `!airburstSilenced`；尖啸算完 `shriekDone=true` 后若仍处于 `airburstArmed` 且未沉默/未移除/未粘附则立即在落点调用 `triggerAirburst`；`triggerAirburst` 非销毁分支清理 `homingBack=false`、`noPhysics=false`、`setNoGravity(false)`，保留扣除 20 耐久后的剩余耐久供【忠诚】/【空气动力球】沉默本体正常回收。
- **分身回响球粒子降载**：`shriekSegment` 对 `isMultishotSide` 球将 SONIC_BOOM 粒子间隔放宽为每约 2.5 格一颗；`shriekBurst` 新增 `lightweight` 重载，分身球 `points=8`、普通球保持 24；伤害/击飞/效果逻辑不变。
- **退墙修复**：`resolveSafeContactPos` 去掉 `noCollision` 的错误取反，改为返回第一个真正无碰撞的安全候选点。
- **测试与配置**：`BallTubeTest` 新增 2.0.0.28 源码防线断言；全量 255 例通过；同步更新测试客户端 `rotation_craft-startup.toml` 的 `maxForcedChunksPerPlayer=12`、`maxForcedChunksPerLevel=64`。

## 2.0.0.27 —— 空爆延时改为 1 秒 + 同步测试客户端旧配置（2026-12-24）

- `Config.ball_tube.airburstFuseTicks` 默认值由 `80`（4 秒）改为 `20`（1 秒）；`BallTubeTest` 增加默认值 20 的源码断言，并确认 `spreadDegrees` 默认 `10.0D`。
- 同步测试客户端旧配置 `D:\Minecraft\.minecraft\versions\26.3-NeoForge测试\config\rotation_craft-startup.toml`：`spreadDegrees = 15.0 → 10.0`、`airburstFuseTicks = 80 → 20`，防止 NeoForge 保留旧值覆盖新默认值。
- 全量 254 例测试通过。

## 2.0.0.26 —— 空爆子球初速调整为 1 倍基础初速（2026-12-24）

- `Config.ball_tube` 新增 `airburstChildVelocityMultiplier`（double，默认 `1.0`，范围 `0.1..20.0`，注释「空爆子球相对球基础物理初速的倍率」）及 getter `airburstChildVelocityMultiplier()`。
- `BallTubeItem`：母球出膛速度保持 `物理初速 × ballTubeVelocityMultiplier(3.0) × 极速倍率`；空爆子球 `armAirburst` 的重发射初速改为独立按 `profile.physicalVelocity() × airburstChildVelocityMultiplier(1.0) × swiftnessMul` 计算，不再沿用母球的 3 倍初速。
- `BallTubeTest` 补充断言：Config 存在该配置项且默认 `1.0D`；`BallTubeItem` 使用 `Config.airburstChildVelocityMultiplier()` 传入 `armAirburst(ball.getToughness(), airburstChildSpeed)` 且母球仍用 `Config.ballTubeVelocityMultiplier()`；全量 254 例通过。

## 2.0.0.25 —— 移除十一联装、偏转角改回 10°、修复联装配方拴绳漏判 + 新增「空爆球筒」系列（1/3/5/7/9 联装）（2026-12-24）

- **部分 A**：移除 `ball_tube_11` 的物品注册、物品/模型/配方 JSON、附魔标签、创造页与中英文本地化（对应 png 已由美术侧删除）；`Config.ball_tube.spreadDegrees` 默认改回 `10.0`；`BallTubeUpgradeRecipe` 修复 3×2 中 5 号拴绳格 `ry==0&&rx==1` 被误判为空导致联装无法匹配的 bug，并新增 `side` 字段（Codec/StreamCodec）复用同一序列化器支持普通/空爆两套联装配方；现有 4 份普通联装 JSON 补 `"side":"rotation_craft:ball_tube"`；JEI 扩展改为按 `side()/center()/result()` 动态渲染。
- **空爆球筒**：新增 5 件物品 `airburst_ball_tube / _3 / _5 / _7 / _9`（`new BallTubeItem(props..., barrels, true)`，不可堆叠、800 耐久、铁锭修复、UseEffects 免减速），`BATTLE` 创造页按 1/3/5/7/9 展示；`Config.ball_tube` 新增 `airburstChargeCapMultiplier=4`、`airburstChargeCostMultiplier=20`、`airburstFuseTicks=80`、`airburstProximityRadius=3.0`、`airburstToughnessCost=20`。
- **空爆逻辑**：`BallTubeItem` 扩展 `airburst` 字段/三参构造/isAirburst；装药上限 `base*4`（1/3/5/7/9 默认 4096/12288/20480/28672/36864）、单球消耗 `×20` 且仍吃【轻盈】；Tooltip 保持单行装药；空爆球筒生成 `BallPhysicsCore`（含多重射击侧翼球）时调用 `armAirburst(ball.getToughness(), baseSpeed)`（baseSpeed = 物理初速×3×极速），普通球筒不调用。`BallTubeLogic` 新增正二十面体 20 面心单位方向（8 立方顶点 + 12 矩形方向、中心对称）、`AirburstPlan`、`computeAirburstPlan`、`pickAirburstDirections`、`maxCharge`/4 参 `ballWeightCost`。
- **母球空爆机制（BallPhysicsCore）**：持久化字段 `rc_airburst_{armed,silenced,ticks,init_tough,speed}`；`armAirburst`；服务端 tick 引信计数（80 刻）与 3 格近炸扫描（排除主人/旁观/死亡）触发 `triggerAirburst`：按计划生成 1~20 颗 `BallProjectile` 分身子球（`setMultishotSide(true)`、不二次空爆、耐久≤初始、继承伤害/重量/弹性/强弩倍率/穿透/弩源、沿 20 面心方向以 3 倍初速 `shoot` 并加入世界），播放 `BALL_AIRBURST` 音效；永久坚固母球不扣耐久，普通母球扣 20 点（余 0 则 `discard()` 静默销毁，否则清速准备下落进入静止）；`airburstSilenced` 母球在 `canHitEntity`/`onHitEntity`/`onHit`/`consumeDurability`/`burst` 全线拦截（方块碰撞归零速度、不结算伤害/词条/掉落）。
- **资源**：`ModSounds.BALL_AIRBURST` + sounds.json `ball_airburst`（4 条 explode 音量 0.2）；空爆单管 shaped 配方（`I I / ICI / IDI`，C=iron_chain、D=dispenser）与 4 份 airburst 联装升级配方（side=airburst_ball_tube）；3 份附魔标签覆盖普通5件+空爆5件并清除 11 联装；20 份物品/模型 JSON；zh_cn/en_us 增加 5 个空爆名称与 `ball_airburst` 字幕；未改动任何 PNG。
- **测试**：`BallTubeTest` 更新为 10° 角度期望、断言 `ball_tube_11` 彻底清除、验证 `side/center/result` 配方与 5 号拴绳槽修复、空爆 4× 上限/20× 消耗（含轻盈）、正二十面体 20 方向、`computeAirburstPlan` 全分支、`pickAirburstDirections` 无放回，以及 10 贴图/20 模型/10 配方/音效/标签/本地化资源完整性；全量 254 例通过。

## 2.0.0.24 —— 头皮屑收尾清理 + 新武器系列「球筒」与「x 联装球筒（3/5/7/9/11）」（2026-12-24）

- **部分 A 头皮屑收尾**：`BallPhysicsCore.canHitEntity` 对球目标同时跳过 `isDandruffSpraying() || isStickActive()`；彻底移除死字段 `dandruffStickEndTick` 与全部引用，`tryAnchorStickSmoke` 仅保留 `shouldLaunchStickSmoke(dandruffStickStacks, isDandruffSpraying, isPhantomReplay)` 主路径（不满足直接 false）；`BallExtraTraits.shriek` 路径扫描同时过滤正在喷烟/正在粘附的球；`BallStickHelper.stickStrikeInner` 唤魔窃取成功时按 `FLAG_DANDRUFF` 释放攒层并 `startStickSpray` 一次性喷烟；`BasaltSmokeManager` 删除已无调用的 `onStick`、`shouldAnchorStickSmoke`、`syncEmitterPos`，`sprayCountForBurst` 注释修正为最多 120；基础烟幕半径 7~11 保持正常随机。
- **部分 B 球筒系列**：`ModComponents` 新增 `ball_tube_charge`（Codec.INT + VAR_INT）；`ModItems` 注册 `ball_tube / _3 / _5 / _7 / _9 / _11`（均 `stacksTo(1).durability(800).enchantable(1).repairable(IRON_INGOT)`，显式 `UseEffects(true,true,1.0)` 免拉弓减速）；`ModCreativeTabs.BATTLE` 按 1/3/5/7/9/11 展示；`Config` 新增 `ball_tube` 节（chargePerGunpowder=64、maxChargePerBarrel=1024、velocityMultiplier=3.0、cooldownTicks=10、spreadDegrees=15）。
- **BallTubeLogic**（纯逻辑）：火药一次灌满（缺口向上取整）、轻盈重量消耗、15° 中心优先/偶数右偏/多重射击最外侧±不重叠角度表、绕 up 右手旋转 3D 方向（正交化保证任意俯仰精确夹角）、CD 乘算下限 1、联装加权平均耐久。
- **BallTubeItem**：背包火药右键一次灌满 + `BUNDLE_INSERT` 音效（满药拦截）；单行装药 tooltip；右键即射（无上膛）：生存逐颗按重量校验装药，从副手球/球堆与收纳袋选中弹药补齐（不足即停、不白扣弹），写回装药、扣 1 耐久（走 `hurtAndBreak` 吃耐久附魔）、播放 `ModSounds.BALL_TUBE_FIRE`、施加乘算冷却与统计；创造不耗球/药/耐久齐射 `barrels` 颗；出膛位置前推 0.15，多重射击追加最外侧 2 颗 `isMultishotSide=true` 分身球（以第 1 颗真球副本为模板，发成就/不回收/落定碎/正常词条）；初速 = 球物理初速 × 3 × 极速，多发射击分身正确的强弩倍率不重复乘；【诸葛连弩】时 `startUsingItem` + `onUseTick` 冷却结束自动连发，弹药/火药耗尽 stopUsingItem。
- **联动**：`BallAmmo` 新增 5 参 `createProjectile(..., forceMultishotSide)`（4 参委托 `claimSideProjectile()` 零破坏）；`BallAmmoAutoLoader` 新增 `isBallLauncher` 放行球筒自动供弹与切走回收（`CrossbowItem.isCharged` 仅弩判定，LivingGetProjectileEvent 仅弩）；`BallPouchHud` 识别球筒显示弹药 HUD。
- **资源**：`ModSounds.BALL_TUBE_FIRE` + sounds.json 4 条 explode 音量 0.2；单管 shaped 配方 + 5 份 `BallTubeUpgradeRecipe` 自定义升级配方（3×2 摆法、耐久加权均值、装药求和封顶、复制中心附魔/修理成本）+ JEI `ICraftingCategoryExtension` 展示；`enchantable/crossbow`（新建）、`durability`、`vanishing` 全 6 件；12 份物品/模型 JSON；zh_cn/en_us 全部名称、tooltip、字幕；未改动任何 PNG。
- **测试**：新建 `BallTubeTest` 覆盖灌装/重量/角度/3D旋转/CD/耐久/资源标签完整性；`NetherSmokeAndGlowTest` 清理旧断言并加 2.0.0.24 部分 A 防线校验；全量 251 例通过。

## 2.0.0.23 —— 根治 super.tick() 触发 beginStick 后同刻掉进 ballTickPost() 误判落定截胡【粘附】（2026-12-24）

- **P0 根因修复**：`BallPhysicsCore.tick()` 在 `super.tick()` 后立即检查 `BasaltSmokeManager.shouldSkipPostTick(stickActive, isDandruffSpraying, isRemoved)`，任一为真即 return，不再让同刻刚 `beginStick()` 清零速度的球被 `ballTickPost()` 误判落定截胡；尖啸 `shriekExtraSteps` 多步循环同样在循环头与每次 `super.tick()` 后加拦截；`ballTickPost()` 入口再双保险拦截。
- **同类防线补齐**：`enterSettledState` 顶部 `if (this.stickActive) return;`；`tickNoGravityStall` 的 `hovering` 补 `&& !this.stickActive && !this.isDandruffSpraying()`；`collideWithNearbyBalls` 入口跳过 `stickActive`、遍历跳过 `other.isStickActive()`（与既有喷烟保护并列）；`BallExtraTraits.shriek` 路径实体扫描过滤正在喷烟球与同射手 5 刻内齐射球（`sameVolleyGraceBlocksHit`），防尖啸+粘附多重射击出膛即粘兄弟球。
- **BasaltSmokeManager**：新增纯函数 `shouldSkipPostTick`；`startStickSpray` 重排为先用 `SmokeCloud` + 循环 `applyStickBoost` 算出最终增强半径/强度，再播音效、执行云团上限淘汰、以最终大半径 `deflectCloud` 推旧云并发 `BasaltSmokePushPayload`，最后加入列表。
- **测试**：`NetherSmokeAndGlowTest` 新增 `skipPostTickAndP0Defenses`（8 种组合真值表、三处 shouldSkipPostTick 防线、enterSettled/悬空/碰撞/尖啸扫描源码校验、startStickSpray 顺序校验）；全量 243 例通过。

## 2.0.0.22 —— 修复多重射击齐射内讧导致烟幕大小不一 + 彻底拆清【粘附】→【头皮屑】两段式（2026-12-24）

- **齐射保护**：`ProjectileDamageLogic` 新增 `SAME_VOLLEY_GRACE_TICKS=5` 与 `sameVolleyGraceBlocksHit(selfTickCount, otherTickCount, sameOwner)`；同射手刚出膛齐射球前 5 刻互免碰撞/粘附，异射手/超时正常运行；`BallPhysicsCore.canHitEntity` 与 `collideWithNearbyBalls` 均接入该保护，并禁止命中/碰撞正在 `isDandruffSpraying()` 的球（自身喷射时 `collideWithNearbyBalls` 直接返回）。
- **两段式拆分**：`BallStickHelper.stickStrikeInner` 的【头皮屑】分支改为纯攒层 `ball.dandruffTriggered=true; ball.dandruffStickStacks++;`（不再提前 `onStick` 开喷）；`BallPhysicsCore` 新增 `dandruffStickStacks` 字段并在重置/喷射结束清零；`tryAnchorStickSmoke` 优先检查 `BasaltSmokeManager.shouldLaunchStickSmoke`，粘附彻底结束后以攒层数调用 `startStickSpray` 一次性从锚点喷满 5 秒，再置喷射态/锚点/结束刻并按需 pendingBurst；保留外部 `dandruffStickEndTick` 兜底兼容。
- **BasaltSmokeManager**：新增 `shouldLaunchStickSmoke(stickStacks, alreadySpraying, phantomReplay)` 与 `startStickSpray(level, anchorPos, owner, sourceBallId, stacks)`（按 stacks 循环 `applyStickBoost`）；`onStick` 等既有签名保留。
- **onHit 兜底**：`onHit` 顶部喷射早退后立即 `rollTraitsOnce()`（服务端），确保贴脸或第 0 刻碰撞时 `stickTriggered`/`FIRED_TRAITS` 已就绪。
- **测试**：`NetherSmokeAndGlowTest` 新增 `sameVolleyGraceAndStickStacks`（齐射 5 刻边界、异射手、shouldLaunchStickSmoke 各分支、源码接线）并更新旧 onStick 断言；全量 242 例通过。

## 2.0.0.21 —— 统一【粘附】+【头皮屑】触发顺序（方案 A）（2026-12-23）

- **方案 A 顺序**：首次碰撞先进入【粘附】（0.5 秒等待 → 逐刻判定并叠加烟幕），记录云团权威 `sprayEndTick` 到 `dandruffStickEndTick`；粘附结束（次数用完/目标消失/耐久耗尽）时若本趟叠过烟且未到期，球就地锚定（零速度、无重力、不可拾取、同步云团原点）把剩余烟幕喷完；喷完若需破碎（耐久耗尽/多重射击子球/`shatterOnSettle`）再真正 `burst()`，否则粘附沉默球轻弹恢复重力落地；0.5 秒等待内目标消失则 `stickSilenced=true`，此后 `enterSettledState`/`burst` 的普通【头皮屑】4 参判定恒 false 不再复活触发。
- **BasaltSmokeManager**：`shouldStartDandruffSpray` 保留 3 参并委托新增 4 参（含 `stickSilenced`）；新增 `shouldAnchorStickSmoke`、`shouldDetachAfterSpray`、`syncEmitterPos`；`onStick` 改为返回 `SmokeCloud`。
- **BallStickHelper**：从 `detachFromStick` 抽出 `finishStickForSmokeAnchor` 与 `applyStickDetachImpulse`；`detachFromStick` 顶部优先 `tryAnchorStickSmoke`；`stickTick` 扣耐久后增加 `ball.isDandruffSpraying()` 早退；`stickStrikeInner` 头皮屑分支记录 `max(dandruffStickEndTick, cloud.sprayEndTick)`；保留荧光/透镜/养育/尖啸/熔融等其余粘附词条。
- **BallPhysicsCore**：新增 `dandruffStickEndTick` 字段与复位；新增 `tryAnchorStickSmoke(level, forceBurst)`（含 `pendingBurst = forceBurst || multishotSide || shatterOnSettle`、同步发射原点）；喷射到期分支按 `shouldDetachAfterSpray` 轻弹或进入静止；`enterSettledState` 与 `burst` 改用 4 参并加粘附锚定拦截。
- **测试**：`NetherSmokeAndGlowTest` 新增 `stickSmokeOrderingAndSilenceGate`（4 参沉默拦截、3 参委托、锚定/脱离纯逻辑、源码接线校验）；全量 241 例通过。

## 2.0.0.20 —— 根治【头皮屑】粒子上限失效、原版 12288 拒收幽灵泄漏与多球并发哑火（2026-12-23）

- **三层根因**：MC 26.3 `ParticleGroup` 在 SINGLE_QUADS 队列 12288 起按平方概率静默拒收新粒子且不调用 `remove()`；被拒收/被 `clearParticles()` 清掉的粒子永久滞留 `ACTIVE_PARTICLES` 形成幽灵泄漏并反顶活粒子；2.0.0.19 放行多重射击后 3~9 球并发叠加原版粒子更易冲破 12288。
- **服务端层（BasaltSmokeManager）**：新增 `MAX_BURST_PARTICLES_PER_TICK=240`、`MIN_BURST_PARTICLES_PER_CLOUD=12`；`sprayCountForBurst` 精简为 `clamp(round(radius*5.0*intensityScale),32,120)`（半径 9/强度 1 每 2 刻 45 颗，50 波 2250 颗）；新增纯函数 `scaleBurstCounts(demands,tickBudget,minPerCloud)`；`onServerTick` 先收集本刻满足 `now <= sprayEndTick && (now-sprayStartTick)%2==0` 的云团与需求，统一预算公平分配后发送 S2C 包，保证多球并发每团有烟且单刻总量受控；新增 `isStaleClientParticle` 心跳判定。
- **客户端层（BasaltAshParticle）**：`MAX_ACTIVE_PARTICLES=6000`（距原版 12288 保留 6288+ 余量）、`MAX_SPAWN_PER_CLIENT_TICK=360`；新增 `spawnClientTick/lastTickClientTick/tickedOnce` 心跳字段与 `pruneStaleParticles`（2 刻未 tick 判拒收幽灵、3 刻停滞判残留，暂停 nowTick 不增不误杀，回收时置 `removed=true` 并移出集合）；`spawnBurst` 先清理幽灵、按客户端刻限流 360，逐粒子 FIFO 淘汰最老粒子；保持 0.28~0.44 尺寸、4 帧贴图、随机旋转、lifetime 2400、虚空清理、末 20 刻淡出与推开逻辑不变。
- **测试**：`NetherSmokeAndGlowTest` 新增 `burstBudgetScaleAndStaleHeartbeat`（scaleBurstCounts 空/负/单球/3球零削减/9球比例/32球保底与总量、isStaleClientParticle 各分支含暂停、常量源码校验）并同步旧数值断言；全量 240 例通过。

## 2.0.0.19 —— 修复多重射击子球无法触发【头皮屑】与【唤魔】（2026-12-23）

- **【头皮屑】放行多重射击子球**：`BallPhysicsCore.burst()` 破碎前拦截条件移除 `&& !this.multishotSide`（保留 `&& !this.isPhantomReplay()`），多重射击射出的玄武岩/含头皮屑组合子球同样先锚定原地喷满 5 秒烟幕再碎裂；喷射期不可拾取、破碎时 `!this.multishotSide` 仍阻止掉材料与变形，零刷球漏洞。
- **【唤魔】放行多重射击子球**：`BallPhysicsCore` 命中窃取附魔条件与 `BallStickHelper` 粘附判定均移除 `multishotSide` 限制（保留 phantom 拦截）；新增纯逻辑 `BallEvocation.canAttemptEvocation(hasEvocation, multishotSide, phantomReplay)` 并接入两处调用，多项测试可验证。
- **其余下界新球**：狱火、下界合金【远古】、荧石【照明】+【荧光】本就不拦截 multishotSide，核查确认保持现状。
- **测试**：`NetherSmokeAndGlowTest` 新增 `multishotAllowsDandruffAndEvocation`（多发射击放行/虚影回放拦截的纯逻辑与源码条件校验）；全量 239 例通过。

## 2.0.0.18 —— 【头皮屑】精简单球喷烟量 + FIFO 淘汰防新球哑火（2026-12-23）

- **精简单波喷射量**：`BasaltSmokeManager` 新增纯函数 `sprayCountForBurst(radius, intensityScale) = clamp(round(max(0,radius)*7.5*max(0,intensityScale)), 48, 180)`；`onServerTick` 改为每 2 刻发 1 波（`(now - cloud.sprayStartTick) % 2 == 0`），普通半径 7~11 每波 52~82 颗，粘附增幅后视觉更猛且单波封顶 180，避免单球瞬间占满粒子池导致新球哑火。
- **FIFO 淘汰**：`BasaltAshParticle.ACTIVE_PARTICLES` 由 IdentityHashMap 集合改为 `LinkedHashSet`（严格插入顺序、add/remove/队头淘汰 O(1)）；`MAX_ACTIVE_PARTICLES` 设为 10000；`spawnBurst` 达上限时 `while (size >= MAX) ACTIVE_PARTICLES.iterator().next().remove()` 淘汰最老粒子，保证新球 100% 流畅喷烟；尺寸微调为 `0.28F + random*0.16F`（0.28~0.44 格）。
- **测试**：`NetherSmokeAndGlowTest` 新增 `sprayCountPerWaveSimplifiedAndFifo`（半径9/强度1→68 在 60~75 且 50 波远低于 10000、增幅更高且封顶 180、下限 48、LinkedHashSet/FIFO/0.28 尺寸/每 2 刻发包源码校验）并更新旧断言；全量 238 例通过。

## 2.0.0.17 —— 【头皮屑】修复粒子半空消失（落地再消 + 防原版队列驱逐）（2026-12-23）

- **粒子寿命与淡出**：`BasaltAshParticle` 寿命由 300 刻提升至 2400 刻（2 分钟安全兜底），任何高度（含粘附 32 格大烟幕）都能完整落到地面；阶段二增加虚空防泄漏 `if (y < level.getMinY() - 8) remove()`；移除半空 `progress > 0.85F` 淡出，改为仅寿命最后 20 刻（`age > lifetime - 20`）线性淡出。
- **防粒子池驱逐**：`MAX_ACTIVE_PARTICLES` 提升为 12000；`spawnBurst` 达上限改为硬拦截 `break`，不再概率降采样，避免冲破 MC 原版 16384 粒子池把半空老粒子挤掉。
- **服务端烟幕尾时长**：`BasaltSmokeManager` 新增纯函数 `tailTicksForRadius(radius) = min(2400, max(400, ceil(radius*2/FALL_PER_TICK)+60))`；`SmokeCloud` 构造、`applyStickBoost`、`deflectCloud`（半径增大时）统一使用 `sprayEndTick + tailTicksForRadius(radius)` 更新 `expireTick`，遮挡轮廓陪伴最上方粒子降落到底。
- **测试**：`NetherSmokeAndGlowTest` 新增 `tailTicksForRadiusMatchesRadius`（11 半径≥660、32 半径在 1920~2400、0/-5→400、超大→2400，粒子寿命/上限/虚空/末 20 刻淡出/硬拦截源码校验）并更新旧断言；全量 237 例通过。

## 2.0.0.16 —— 修复【粘附】对【头皮屑】增幅未生效 + 粒子尺寸回调（2026-12-23）

- **粘附增幅修复**：`BasaltSmokeManager.MAX_CLOUD_RADIUS` 放宽至 `32.0D`，新增 `STICK_RADIUS_STEP=2.5D`、`STICK_INTENSITY_STEP=0.30D`、`MAX_INTENSITY_SCALE=2.5D`；`SmokeCloud` 新增 `intensityScale=1.0D`，`emitterPos` 去掉 final（仅 `onStick` 跟随粘附球位置更新，`deflectCloud` 新烟推旧烟仍严禁修改）；新增 `applyStickBoost(cloud, ballPos, now, sprayTicks)`，同步扩半径/强度并更新 emitterPos/cloudCenter/sprayEndTick/topY/expireTick/lastTick；`onStick` 已有同源活跃云团直接增幅，首次粘附 `startSpray` 后紧接再 `applyStickBoost` 一次；喷射计数改为 `clamp(round(radius*26*intensityScale), 180, 520)`，使增幅可见。
- **粒子尺寸回调**：`BasaltAshParticle` 尺寸从 `0.48~0.84` 回调为 `0.26F + random*0.16F`（0.26~0.42 格），保留 4 帧不规则贴图、随机初始旋转、Y 极轴等面积均匀采样与 1.5 秒/格缓降。
- **测试**：`NetherSmokeAndGlowTest` 新增 `stickBoostAccumulatesToCap`（首次粘附 +2.5 半径/+0.30 强度并同步发射原点、连续 50 次累加至 32/2.5 封顶、`deflectCloud` 不改 emitterPos/sprayEndTick/topY）；全量 236 例通过。

## 2.0.0.15 —— 【头皮屑】4 帧不规则火山灰烟雾贴图 + 消除水平过密带（2026-12-23）

- **4 帧贴图切换**：`particles/basalt_ash.json` 改为 `rotation_craft:basalt_ash_0..3`（设计侧新绘 4 张 16×16 不规则烟絮，旧 basalt_ash.png 已删）；生成粒子随机 `sprites.get(random.nextInt(4), 3)`；构造时赋予随机初始旋转 `roll = oRoll = random*2π`，消除视觉重复规律。
- **消除水平过密带**：阶段一撞到地面或实心方块立即终止喷射（`spraying=false` 且速度全部归零），随后进入阶段二缓降/落地消失，不再贴地水平滑行堆积；`spawnBurst` 改以 Y 为极轴的标准等面积三维球面采样（`dy ∈ [-1,1]`、`horiz=sqrt(1-dy²)`、`dx=horiz cosθ`、`dz=horiz sinθ`），`targetDist=radius*random^0.42`，上/下/侧面/内部均匀饱满。
- **密度微调**：`BasaltSmokeManager` 每刻计数改为 `Mth.clamp(round(radius*26), 180, 300)`。
- **测试**：`NetherSmokeAndGlowTest` 新增 `fourFrameTextureAndUniformSphere`（4 帧全部存在且无 generic_0/big_smoke、Y 极轴采样 20 万样本上下半球/赤道带/高纬带比例均衡、源码旋转/采样/撞地终止/密度断言）并更新旧断言；全量 235 例通过。

## 2.0.0.14 —— 【头皮屑】粒子边长×3 + 恢复完整球体喷射 + 消除推开球壳感（2026-12-23）

- **粒子边长×3**：`BasaltAshParticle` 尺寸改为 `0.48F + random*0.36F`（0.48~0.84 格），仍用纯 `minecraft:generic_0` 与原版银灰白雪配色。
- **恢复完整 3D 球体喷射**：`spawnBurst` 移除贴地 `dy<0` 折返逻辑/`nearGround` 检测；阶段一向下粒子碰到地面或竖直受阻时仅 `yd=0` 保留水平速度贴地扩散（水平受阻分量归零），不再提前切阶段二，直至速度衰减完毕或喷满 18 刻后转入 1.5 秒/格缓降。
- **消除推开球壳感**：`BasaltSmokeManager.onServerTick` 删除前 20 刻每 5 刻重复发送 `BasaltSmokePushPayload`，仅保留 `startSpray` 新建烟幕时 1 次推开包；新增纯函数 `softPushShift(dist, affectRadius, baseRand01)`（近处 1.5~3.7 格、远处 0.3~1.0 格、半径外 0，falloff 下限 0.15）；`BasaltAshParticle.pushParticles` 对 `age>=6` 旧粒子按 `shift` 用 `sprayInitialSpeed(shift, DRAG)` 赋初速并切入阶段一，方向在径向归一化基础上叠加 3D ±0.28 随机湍流后重新归一化，不瞬移/不重置寿命。
- **测试**：`NetherSmokeAndGlowTest` 新增 `softPushShiftNoShell`（近多远少、半径外 0、随机钳制、非递增、内圈最小推力>外圈最大推力、源码无 nearGround/sinceStart 校验）并更新旧断言；全量 234 例通过。

## 2.0.0.13 —— 【头皮屑】纯放大火山灰粒子填满区域 + 下降速度改 1.5 秒/格（2026-12-23）

- **粒子贴图回归纯单帧**：`particles/basalt_ash.json` 仅保留 `"minecraft:generic_0"`（移除 big_smoke_0/3/6/9）。
- **纯放大火山灰粒子**：`BasaltAshParticle` 100% 使用 `sprites.first()`；尺寸 `0.16F + random*0.12F`（0.16~0.28 格）；颜色恢复原版玄武岩三角洲银灰雪系（80% `0xB8B0C0~0xDCD7E2`、20% `0x8A8490~0xA29BA8`）；`baseAlpha=0.88~1.0`；保留贴地折返、球心高速喷射、O(1) 活粒子集合、9500 软上限与新球风源放射推开旧粒子逻辑。
- **下降速度双端 1.5 秒/格**：`BasaltSmokeManager.FALL_PER_TICK` 改为 `public static final double = 1.0D / 30.0D`；`BasaltAshParticle` 阶段二 `yd = -1.0D/30.0D`，撞地检测阈值改为 `Math.abs(y-y0) < 1.0D/60.0D`。
- **喷射量**：`BasaltSmokeManager` 每刻喷射计数改为 `Mth.clamp(round(radius*22), 160, 260)`。
- **测试**：`NetherSmokeAndGlowTest` 新增 `smokePureAshAndFallSpeed`（json 仅 generic_0 且不含 big_smoke、FALL_PER_TICK 精确 1/30、粒子源码尺寸/颜色/速度校验）并更新旧 big_smoke 断言；全量 233 例通过。

## 2.0.0.12 —— 【头皮屑】浓烟幕视觉升级 + 彻底解耦喷射原点与空气粒子推开（2026-12-23）

- **烟幕状态解耦**：`SmokeCloud` 拆分固定 `emitterPos`（喷射原点，绝不被新球移动/重置/打断）、`cloudCenter`（遮挡判定中心）、`sprayStartTick`；`startSpray` 对新旧重叠旧烟仅调用 `deflectCloud` 轻推 `cloudCenter` 并小幅扩大 `radius`（上限 24），绝不改 `emitterPos`/`sprayEndTick`/`topY`；`DeflectCloud` 为纯逻辑供单测。
- **风源与脉冲**：推开包改为 `BasaltSmokePushPayload(freshPos, 0,0,0, fresh.radius+4)` 以新球喷射点为风源；新球喷射前 20 刻内每 5 刻额外发轻推脉冲；喷射包一律从 `emitterPos` 发射，密度提升为 `clamp(round(radius*18),130,220)`。
- **浓烟幕双层粒子**：`basalt_ash.json` 改为 5 帧组合（`generic_0` + `big_smoke_0/3/6/9`）；`BasaltAshParticle` 65% 浓密柔雾团（`big_smoke_*`，0.48~0.82 格，`0x9C95A6~0xC6BECF`，baseAlpha 0.56~0.78）、35% 细腻火山灰雪花（`generic_0`，0.08~0.14 格，`0xD0C8D8~0xECE6F2`，baseAlpha 0.90~1.0）；阶段二严格 `yd=-1/60` 摇曳缓降、落地即消、寿命 300、末 15% 基于 baseAlpha 淡出；`spawnBurst` 贴地检测（下方 0.6 格非空气时把向下 dy 折返压平重归一化）。
- **性能与推开**：`ACTIVE_PARTICLES` 改 `Collections.newSetFromMap(new IdentityHashMap<>())`；活粒子软上限 `9500`（超限按比例跳过）；`pushParticles` 以新球风源为原点、跳过 `age<6` 粒子、对半径内旧粒子沿径向施加约 3~5.5 格漂移的脉冲并短暂回阶段一（不瞬移/不重置寿命）。
- **测试**：`NetherSmokeAndGlowTest` 新增 `smokeDeflectPreservesEmitter`（emitterPos/sprayEndTick/topY 不变、仅 cloudCenter/radius 变化、贴图 generic_0+big_smoke、粒子性能护栏源码校验）；全量 232 例通过。

## 2.0.0.11 —— 【头皮屑】火山灰烟幕粒子与喷射动力学全面重做（2026-12-23）

- **贴图改原版火山灰**：`particles/basalt_ash.json` 改为 `"minecraft:generic_0"`（与原版 white_ash/ash 一致），不再使用旧 mod 贴图（本次未改任何 png）。
- **轻量 S2C 网络包**：新增 `network/BasaltSmokeSprayPayload`（x,y,z,radius,count）与 `network/BasaltSmokePushPayload`（旧中心→推动向量+affectRadius），在 `ModNetwork` 注册 `playToClient`；客户端处理经 `client/BasaltSmokeClientBridge`（`@OnlyIn(Dist.CLIENT)`）隔离，专用服务端零客户端类加载。
- **粒子外观与动力学重做**：`BasaltAshParticle` 尺寸 `0.055~0.10`；颜色 80% 柔和银灰白雪 `0xB8B0C0~0xDCD7E2`、20% 柔和浅灰 `0x8A8490~0xA29BA8`；生成于球心 0.2 格微球内、等面积球面方向、`targetDist=radius*cbrt(rand)`；阶段一初速 `sprayInitialSpeed(targetDist,0.84)`、每刻阻尼 0.84、`hasPhysics=true`、速度²<0.015² 或满 18 刻或碰撞切阶段二；阶段二严格 `yd=-1/60`（3 秒/格）+ `xd/zd` 摇曳 0.008、落地/受阻移除、寿命 300 刻末 15% 淡出；维护 `ACTIVE_PARTICLES`，`remove()`/切换维度清理；`pushParticles` 对旧烟幕范围内活粒子施加向外脉冲并短暂切回喷射态；提供 `spawnBurst` 静态入口并缓存 SpriteSet。
- **服务端烟幕升级**：`BasaltSmokeManager.sprayInitialSpeed` 纯逻辑；喷射期间每刻用 `PacketDistributor.sendToPlayersNear(...,64,...)` 发送喷射包（`count=clamp(round(radius*8),50,110)`）替代旧 `sendParticles`；喷射开始及每 10 刻播放 `FIRE_EXTINGUISH`（音量 0.12F、音调 1.6F）；新烟推开旧烟时发送 `BasaltSmokePushPayload`。
- **测试**：`NetherSmokeAndGlowTest` 新增 `smokeSpraySpeedAndTexture`（drag=0.84 等比级数总行程=targetDist 误差<1e-4、`minecraft:generic_0`、payload 注册与客户端桥接校验）；全量 231 例通过。

## 2.0.0.10 —— 修复 hasTrait 漏映射【头皮屑】【荧光】+ 同步喷射状态 + 荧石球明黄色拖尾（2026-12-23）

- **根因修复**：`BallPhysicsCore.hasTrait(...)` 补全 `TRAIT_DANDRUFF → FLAG_DANDRUFF`、`TRAIT_FLUORESCENCE → FLAG_FLUORESCENCE`，并将映射逻辑抽到纯逻辑类 `BallTraitMapping`（`BallPhysicsCore.hasTrait` 改为 `public static` 委托），`ownedTraits()`/`traitFired` 不再永远扫不到这两条，【头皮屑】破碎/静止前拦截与【荧光】正常激活。
- **喷射状态同步**：`BallPhysicsCore` 新增同步数据 `DANDRUFF_SPRAYING`（`defineSynchedData` 默认 false），提供 `isDandruffSpraying()/setDandruffSpraying(boolean)`，所有启动/结束喷射处改为同步写入；客户端喷射期间使用同步状态冻结、不走客户端 `onHit`/拾取判断。
- **荧石球拖尾**：`redstoneTrailTick()` 增加静止即停发（`if (this.isSettled()) return;`）；新增 `illuminateTrailColor(boolean hasFluorescence, int tint)` 纯逻辑（Core 保留 public static 委托至 `BallIlluminate`）：带【荧光】的球/组合球为明黄色系 `0xFFEE22/0xFFF244/0xFFE010`，其余红石保持红色系 `0xFF2020/0xFF4020/0xE01010`。
- **防漏测试**：`NetherSmokeAndGlowTest` 新增 `hasTraitMapping`（【头皮屑】【荧光】与既有 LOOSE/EVOCATION/ILLUMINATE/MONEY 映射回归 + Core public static 委托校验）与 `illuminateTrailColors`（明黄/红两套颜色与越界 tint），并修正 2.0.0.9 状态机测试的同步字段名；全量 230 例通过。

## 2.0.0.9 —— 【头皮屑】喷射烟幕统一设在静止与破碎前（状态机改造）（2026-12-23）

- **状态字段**：`BallPhysicsCore` 新增 `dandruffPendingBurst`（false=喷完静止 / true=喷完真正破碎）与 `dandruffAnchorPos`（喷射锚定位置），`resetThrowTraitFlags` 同步重置。
- **破碎前拦截**：`burst()` 顶部（尖刺/音效/掉落/discard 之前）：喷射中且未到结束刻直接 return；首次触发 `FLAG_DANDRUFF && TRAIT_DANDRUFF && !isPhantomReplay && !multishotSide` 时置 `dandruffTriggered/dandruffSpraying/dandruffPendingBurst=true`、记录锚点与 `sprayEndTick`、清零速度/滚动、`setNoGravity(true)`、启动烟幕并 return 暂缓破碎。
- **静止前拦截**：`enterSettledState` 对称启动喷射（`dandruffPendingBurst=false`、记录锚点、`setNoGravity(true)`），暂缓 `setSettled(true)`。
- **喷射期间锚定物理**：`tick()` 顶部（`super.tick()` 前）以 `BasaltSmokeManager.sprayAction` 纯状态机驱动：喷射中持续 `setPos(anchor)`、速度归零、`tickCount++`、维持荧光光源并直接 return（不执行常规物理/碰撞）；到期后清空喷射/锚点、恢复重力，`pendingBurst` 为真则立即 `burst()`，否则 `enterSettledState(null)` 正式静止。
- **防重复碰撞与拾取**：`onHit` 顶部、`interact` 右键捡起与 `playerTouch` 在 `dandruffSpraying` 期间直接返回，喷射破碎前 5 秒无法被碰撞触发或白嫖拾取。
- **纯逻辑与测试**：`BasaltSmokeManager` 新增 `SprayAction`（NONE/HOLD/SETTLE/BURST）、`sprayAction(...)` 与 `shouldStartDandruffSpray(...)`；`NetherSmokeAndGlowTest` 新增 `dandruffStateMachine` 验证静止前/破碎前拦截、喷满 5 秒转移与单趟仅触发一次；全量 228 例通过。

## 2.0.0.8 —— 补齐玄武岩球与荧石球的球标签 + 防漏单测护栏（2026-12-23）

- **标签补齐**：`data/rotation_craft/tags/item/balls.json` 与 `balls/solid.json` 末尾追加 `rotation_craft:basalt_ball`、`rotation_craft:glowstone_ball`（2.0.0.7 实际漏写），被 `cuttable.json` 引用后切石机与 JEI 自动识别。
- **测试护栏**：`NetherSmokeAndGlowTest` 新增 `ballTagsCoverNewBalls`，直接读取两份标签并断言 `hellfire_ball`、`magic_quartz_ball`、`netherite_ball`、`basalt_ball`、`glowstone_ball` 全部同时存在。
- **结果**：全量 227 例通过，构建部署 2.0.0.8。

## 2.0.0.7 —— 魔法石英附魔去重 + 数值调整 + 照明静止失效 + 玄武岩球【头皮屑】& 荧石球【荧光】（2026-12-23）

- **附魔书 Tooltip 去重**：`BallEvocation.appendBookTooltip` 删除手动遍历 `STORED_ENCHANTMENTS` 的循环，仅保留 `evocation.book_hint` 提示行（原版 `ItemStack.addDetailsToTooltip` 已自动渲染储存附魔）；组合球继承 `BallItem` 同享去重。
- **数值与狱火球**：圆石5 / 铁6 / 钻石8 / 下界合金11 / 铜6 / 滴水石4 / 回响25；狱火球移除 `FLAG_LOOSE`（去【松散】）。
- **照明静止失效与染色到期**：`BallPhysicsCore` 主 tick 的【照明】条件增加 `&& !this.isSettled()`；新增 `ModAttachments.ILLUMINATE_EXPIRE_TICK`（long，服务端内部），`BallIlluminate.tick` 每刻在区域内记录 `gameTime + illuminateGlowTicks()`；`onEntityTickPost` 通过纯函数 `shouldClearIlluminateColor` 在未发光或到期（即使 `GLOWING` 仍存在）时把 `ILLUMINATE_COLOR` 归零；效果移除/到期也清到期刻。
- **新球与特性**：`ModItems` 新增 `BASALT_BALL` / `GLOWSTONE_BALL`；`BallBehavior` 新增 `FLAG_DANDRUFF = 1<<16`、`FLAG_FLUORESCENCE = 1<<17` 及 `hasDandruff()/hasFluorescence()`，玄武岩球（伤害4/重量6/弹性3/蓄力5/稀有14/无坚固【头皮屑】/BASALT 音）、荧石球（伤害1/坚固20/重量5/弹性3/蓄力3/稀有10/【照明】【荧光】/GLASS 音）；`BallChanceTrait` 新增 `DANDRUFF`/`FLUORESCENCE`（1<<24/25）并纳入 `PER_THROW`；`BallPhysicsCore` 新增 `TRAIT_DANDRUFF`/`TRAIT_FLUORESCENCE` 映射；切球索引追加 24 玄武岩 / 25 荧石，`BallFragments` 与 `Ball3DModels.KEYS` 同步；`BallTooltip` 头皮屑三参（带 desc.dandruff）、荧光两参（无 Shift 描述）。
- **全链路资源**：新增两颗球的配方（十字 `45682`：玄武岩/荧石粉各 4 边+1 中心）、`balls` 与 `balls/solid` 标签、物品/模型/3D(q1-q4)/弩/流星锤/半球/四分片/组合分片 `24..25` 全部 JSON；`ball_half/ball_quarter/combo_ball`（8 处分发）追加 24/25，`flail.json` 与 `crossbow.json` 追加 basalt/glowstone；中英语言新增 4 个名称键 + 头皮屑/荧光词条键（无 desc.fluorescence）。所有贴图沿用设计侧已落盘 png，未改动任何 png。
- **【头皮屑】火山灰烟幕**：新增 `ModParticles.BASALT_ASH` + `particles/basalt_ash.json` + 客户端 `BasaltAshParticle`（3 秒/格匀速下降 `-1/60`、无重力、水平快速阻尼、实体碰撞立即移除、寿命300、末20%淡出）；`RotationCraftClientModBus` 注册 provider；新增 `BasaltSmokeManager`：烟幕半径 7~11 随机、喷射 100 刻、顶部遮挡面喷射后按 1/60 下降、重叠推开/扩半径（上限 24、单维上限 32 团）、每刻 24~40 颗粒子、纯几何 `isBlockedByCloud`；监听 `LivingChangeTargetEvent` 阻断被烟幕挡住的仇恨变更，每 5 刻扫描烟幕内/视线被挡的 `Mob` 清除 `getTarget`/`ATTACK_TARGET`/`NeutralMob` 愤怒；`BallPhysicsCore` 在 `enterSettledState` 首次触发原地喷射并悬停至喷射结束才静止，`burst()` 未触发时原地起独立烟幕；`BallStickHelper` 每次粘附叠加喷射/半径/延时。
- **【荧光】动态光源 + 持续普通发光**：新增 `BallLightManager`：仅替换空气或静态水源为 15 级 `Blocks.LIGHT`（绝不覆盖实体方块），球移动/破碎/拾取/移除/维度卸载立即还原旧状态，每 10 刻兜底清理；`BallPhysicsCore.tick()` 在 `!isTough()` 早退前调用，每 5 刻对半径 `fluorescenceGlowRadius=5` 内活体（排除 owner）施加 `GLOWING`（`fluorescenceGlowTicks=100`），不触碰 `ILLUMINATE_COLOR`；`BallStickHelper` 粘附时同样刷新光源与发光。
- **配置**：`Config` 新增 `basaltSmokeMinRadius=7.0`、`basaltSmokeMaxRadius=11.0`、`basaltSmokeSprayTicks=100`、`fluorescenceGlowRadius=5.0`、`fluorescenceGlowTicks=100`。
- **测试**：新增 `NetherSmokeAndGlowTest`（烟幕几何遮挡/7 球伤害与新球属性/特性与 Tooltip/照明到期/接入与配置校验）并适配旧索引测试，全量 226 例通过。

## 2.0.0.6 —— 【融化】上限单独放行 + 方块火焰粒子修复 + 重写【远古】斩杀消散粒子（2026-12-23）

- **【融化】上限放行**：`BallHeatHelper.ballMaxHeat/clampBallHeat` 新增 4 参 meltThreshold 重载（旧 3 参委托 meltThreshold=0）：带【狱火X】仍优先锁死 X；其他球基础上限 `heatLivingMax`，带【融化】阈值（如冰球【融化500】）单独放行至 `max(实体上限, meltThreshold)`；`BallPhysicsCore.maxHeat()` 传入 `p.meltThreshold()`。
- **方块火焰粒子修复**：粒子调度与传导步长 dt 解耦（每 5 刻独立执行）；预算改为 48 包；轮转起点 `(gameTime/5) % total`；火焰优先两趟环形扫描（先 `heat >= heatScalding` 火焰，再用 `5.0F <= heat < heatScalding` 烟雾补位），仅真正发送时计预算、跳过地下/低温不占额度；上方遮挡判定改为 `!isSolidRender()`（草/花/雪片/铁轨下方可正常冒火）。
- **【远古】斩杀消散粒子重写**：新增双端安全 `ModParticles` 注册 `ANCIENT_PIXEL`（`SimpleParticleType(false)`）并在 `RotationCraft` 构造注册；新增 `assets/rotation_craft/particles/ancient_pixel.json` 与客户端 `AncientPixelParticle`（SingleQuadParticle，1 像素 0.032 / 2 像素 0.058 锐利方块、真实取色、hasPhysics=false、gravity=0、向上加速 0.014 上限 0.42、水平阻尼 0.96、寿命 14~26、前 60% 不透明后 40% 淡出缩小、低亮下限）；`RotationCraftClientModBus` 通过 `RegisterParticleProvidersEvent.registerSpriteSet` 注册 provider。
- **`AncientExecutionClientFx` 重写**：移除 DustParticleOptions；全图遍历贴图（alpha<=128 过滤，ARGB.red/green/blue 取色）缓存 `PALETTE_CACHE`，读不到资源时回退 `DynamicTexture.getPixels()`；资源包重载在 `RotationCraftClient` 清空色板缓存；每刻按碰撞箱体积生成 10~28（普通人型约 14）个彩色像素粒子；维护上一刻处决实体快照，死亡/移除时额外爆发 60~90 个冲天消散粒子。
- **测试**：`HeatConductionTest` 新增融化上限用例（冰球 500 可累积到 500、普通球 200、狱火+冰球锁 50、负值归零、兼容重载），全量 221 例通过。

## 2.0.0.5 —— 球热量上限锁定（狱火球锁 X / 其他球与实体同上限）（2026-12-23）

- **纯逻辑上限**：`BallHeatHelper.ballMaxHeat(hasHellfire, hellfireValue, entityMaxHeat)` 与 `clampBallHeat(...)` —— 带【狱火X】的球上限锁死 X（完整狱火球【狱火50】=50.0F），其他球上限 = `Config.heatLivingMax()`（默认 200.0F），负值钳制回 0。
- **全部写入口封顶**：`BallPhysicsCore` 新增 `maxHeat()`；`setHeatValue` 用 `min(heat, maxHeat())` 并保持 ≥0；`addHeat`/`addConductedHeat` 用 `Math.min(maxHeat(), heat + amount)`；`resetThrowTraitFlags`、`setItem`、`readAdditionalSaveData`（含旧存档 `rc_heat`）在保底 `hellfireInitialHeat` 后同样经 `maxHeat()` 封顶，狱火球精准锁死在 X，普通球无法突破 200。
- **测试**：`HeatConductionTest` 新增上限锁定用例（狱火50、组合【狱火25】、普通200、负值归零、叠加不超限），全量 220 例通过。

## 2.0.0.4 —— 热量传导系统性能优化 + 狱火球长期恒温热源（2026-12-23）

- **方块热循环零实体查询**：`BallHeatHandler.onServerTick` 改为纯方块 6 邻居传导快路径（预创建 `MutableBlockPos`、`Long2FloatOpenHashMap` blockDeltas、6 元素原始数组、`level.isRaining()` 不下雨短路、5 参 `heatMediumOf` 重载、`clearCache` 同步清 `CONDUCT_MEDIUM_CACHE`）；删除 `scaldPlayersStandingOnHotBlocks` 全热方块实体查询，烫脚与方块→实体导热反转到 `onEntityTick`/`conductBallHeat` 的实体侧，按 `isNearHotChunk` O(1) 索引决定是否进入。
- **热区块索引与防雪崩**：`ProspectingHeatData` 维护 `Long2IntOpenHashMap chunkCounts`（新增/移除/反序列化重建，`isNearHotChunk` 查 3×3 区块），`MAX_ENTRIES` 降至 2048；`setHeatAndClean`/`addConductedHeat`/`applyConductedDeltaRaw` 满表拒绝新建，仅 `addHeat` 允许直接遍历 `entries` 淘汰最旧（移除全表 HashMap 拷贝）；`BallHeatConduction` 新增 `MIN_LIVE_HEAT=0.5`、`MIN_SPREAD_SOURCE_HEAT=2.0`、`MIN_SPREAD_DIFF=1.0`、低热归零、向 0 热冷邻居扩散门槛、封闭同温石头兜底冷却、`blockStepTicks`（≤256→2、≤1024→4、否则 10）与 `computeBlockSixFaceStep` 零分配快路径。
- **弹性步长**：方块按活跃数自适应 dt（仅 `gameTime % dt == 0` 步进、速率按 dt 放大）；实体与球固定 dt=4（`tickCount % 4 == 0`），每秒散热速率与 dt=1 一致；实体邻居紧贴查询合并为单次 `getEntities(self, bb.inflate(SHELL), ...)` 并按中心相对位置归面。
- **粒子预算**：方块粒子仅 `heat >= 5.0`、仅上方一格为空气时发射、每 5 刻、`MAX_BLOCK_PARTICLES_PER_BURST=32` 按步长抽样硬上限。
- **狱火球恒温热源**：`BallPhysicsCore.setItem`/`resetThrowTraitFlags` 按 `hellfireInitialHeat` 保底为 `hellfireThreshold`（完整狱火球 50.0F、组合球【狱火X】为 X），`addAdditionalSaveData`/`readAdditionalSaveData` 持久化 `rc_heat`（读取后同样保底）；`BallHeatConduction` 新增 5 参 `computeSixFaceStep(..., preserveSelfHeat, faces)`（环境散失全 0、自身热量不因导热减少但照常向更冷目标输热）；`conductBallHeat` 对 `hasHellfire()` 启用 preserveSelfHeat，仅非恒温球写回扣减自身热量；外部 `setHeatValue`/`tryClearHeat` 仍可用。
- **测试**：`HeatConductionTest` 新增 6 例（dt=1/2/4/10 每秒同速率与守恒收敛、MIN 常量与防雪崩门槛、地下封闭冷却、blockStepTicks 分档、preserveSelfHeat 恒温 50 与目标单调收敛不反超、初始热量 50/X），全量 219 例通过。

## 2.0.0.3 —— 狱火球合并 + 热量传导系统重写（2026-12-23）

- **狱火球合并**：移除 `netherrack_ball` / `magma_ball`，新增 `hellfire_ball`（伤害5/坚固20/重量6/弹性2/蓄力3/稀有16/【松散】/【狱火50】/SoundType.STONE）；配方改为 `["MNM","NMN","MNM"]`（岩浆块 M + 下界岩 N，产出 1）；切球索引前移至 24 颗（21 狱火 / 22 魔法石英 / 23 下界合金），`BallFragments.sources/SHORT_NAME/SHORT_ID`、`Ball3DModels.KEYS` 同步，删除 24 号切片/组合分片与全部 netherrack/magma JSON，重建 hellfire 整套物品/模型/3D/弩/流星锤/分片/组合分发与语言；移除 `FLAG_HIGH_HEAT`、`hasHighHeat`、`BallChanceTrait.HIGH_HEAT`、`TRAIT_HIGH_HEAT` 及全部高热分支与旧配置 `highHeatTransferAmount`。
- **【狱火X】数值类词条**：`Fragment.scaled` 均分、`plus` 相加、`floor` 向下取整、`withThresholds` 保留 out.hellfire、`combineQuad` 份数≥1 取 floor 和、`comboProfileRaw` 写回；命中实体/方块每趟一次 `shouldTriggerHellfireOnHit` → 置 `hellfireIgnited = true` 后 `triggerHellfireSplash(level, ball, X)` 向半径 5 格球形内全实体与非空气方块注入 X 热量（球/生物/其它实体与方块保护检查齐全）+ 熔岩泼洒粒子（LAVA/FALLING_LAVA/FLAME）与 BLAZE_SHOOT；删除旧“热量满阈值/静止满阈值”触发与 `igniteHellfire`；`Config` 删除 `hellfireHeatTransferAmount` 只留 `hellfireIgniteRadius=5.0`；【狱火】不再阻止外部导热/引雷清零（`tryClearHeat` 去拦截），仅在球自身 `canNaturalDecay=false` 时禁止空气/水/雨自然散失。
- **热量系统重写**：新增纯逻辑 `BallHeatConduction`（介质倍率 AIR1/RAIN5/WATER20/DIRT5/STONE10/METAL50/OTHER2；实体导热 5+5×金属甲件数；热量只能从高到低；能量守恒；加热钳制；多步单调收敛；0 热量不开启散热）；`ProspectingHeatData` 新增 `isEmpty/snapshot/addConductedHeat/setHeatAndClean/contains/lastHeatedTickAt/heaterAt`；`BallProspecting` 新增 `countMetalArmorOnly/heatMediumOf`（独立缓存）；`BallHeatHandler` 重写为每刻六面薄壳（0.05 格）传导：玩家/生物/非生物实体、球实体（`ballHeatTick` 经 `conductBallHeat`）、世界方块（双缓冲写回、方块上限、矿石爆破、粒子与烫脚保留），移除旧 1 秒宽限后 0.2 衰减与 5 刻 settle 逻辑；`BallPhysicsCore` 新增 `lastHeatedTick`、`addConductedHeat`（不刷新宽限期），`addHeat` 刷新，`setHeatValue` 钳制>=0并复位引雷边沿，`tryClearHeat` 直接清零复位边沿；`BallHeatHelper.checkExternalHeatThresholds` 供传导/爆发即时结算融化/引雷（不触旧静止狱火）。
- **测试**：更新 `NetherBallsLogicTest`、新增 `HeatConductionTest`（7 例覆盖空气/雨/介质/实体倍率/高到低/守恒收敛/狱火不自然散失/0 热量），全量 213 例通过。

## 2.0.0.2 —— 【狱火100】热量爆发改版 + 5 条下界词条粘附适配与非生物/球实体粘附修复（2026-12-23）

- **【狱火】爆发改版**：狱岩球 `.withHellfire(100)`（Tooltip 自动显示【狱火100】）；保留「热量永不降低」守卫（`canApplyHeatChange` / `tryClearHeat`）与单次触发逻辑。`Config` 移除 `hellfireIgniteTicks`，新增 `hellfireHeatTransferAmount`（默认 150.0，0~1000），`hellfireIgniteRadius` 保持 5.0 并更新注释。`BallHeatHelper.igniteHellfire` 重写：半径 5 格球形范围内所有实体（球实体 `addHeat(150)` + 立即 `checkExternalHeatThresholds`、生物遵守 PVP 保护、其它非生物实体同样加 `PROSPECTING_HEAT`/`LAST_HEATED_TICK`/点燃）与非空气方块（球形筛选 + 区块加载 + 保护检查后 `ProspectingHeatData.addHeat(..., 150, ...)`）注入 150 热量，保留 FLAME/LAVA 粒子与火焰音效；所有调用点先置 `hellfireIgnited = true` 防多球链式递归。
- **粘附修复**：`BallStickHelper.stickTick` 允许非生物实体/球实体目标存活时持续贴附（仅判 `target == null || !isAlive || isRemoved`）。
- **5 条下界词条粘附适配**：`stickStrikeInner` 生物分支新增【远古N】（伤害命中后 `AncientExecutionTracker.onAncientHit`）、【高热】（无视落地条件加 50 热 + 点燃）、【唤魔】（`BallEvocation.tryStealEnchantment` 成功即 return）；非生物/球实体目标新增【高热】传热（球走 `addHeat` + 阈值结算，其它加附件热量）；方块粘附新增【高热】方块加热（保护检查 + `ProspectingHeatData`）；C 段新增【狱火】每刻强制 `igniteHellfire`（先置位防递归）；【耐热】被动生效注释标注。
- **测试**：`NetherBallsLogicTest` 新增 2.0.0.2 断言（狱火100/旧50清理/配置150/守卫保留/链式先置位/粘附存活判定/5 词条适配），全量 211 例通过。

## 2.0.0.1 —— Tooltip 精简与【远古】局部染红、【高热】全实体传热、组合球分片模型补齐（2026-12-23）

- **Tooltip 清理**：【狱火】【高热】【唤魔】不再显示多余 Shift 说明（仅保留常显词条行）；【耐热】保留 `真（合）金不怕火炼` Shift 描述；【远古】改为单行文本，仅 `远古（0:15）` 由 `effectWithDuration` 局部染红，删除拆行 warningLine、整行 RED 与额外 detailLine；中英语言删除 5 个不再使用的键并改写 `entry.ancient` 为 `%1$s / %2$s` 单行格式。
- **【高热】全实体传热**：`BallHeatHelper.checkExternalHeatThresholds` 供外部热源加热球后立刻结算融化/引雷/狱火阈值（静止球亦可触发）；`BallPhysicsCore.onHitEntity` 在 hurtServer 之前对任意实体传热 —— 命中球实体走 `addHeat` + 立即阈值结算，命中生物保留 PVP 保护，命中非生物实体（矿车/船/盔甲架等）同样写入 PROSPECTING_HEAT + LAST_HEATED_TICK 并超过点燃阈值续燃。
- **组合球切片模型**：新增 16 个 `combo_piece_21..24_{1..4}.json`（分别映射 netherrack/magma/magic_quartz/netherite 的 quarter 贴图）；`items/combo_ball.json` 的 gui 与 fallback 共 8 处 combo_slot select 全部补齐 when 21..24 分发。
- **测试**：`NetherBallsLogicTest` 新增外部热源阈值结算（含耐热免疫融化/狱火单次引雷）；`BallTooltipTest` 新增 Tooltip 规则/语言键与组合球分片模型/8 处下发覆盖测试；全量 210 例通过。

## 2.0.0.0 —— 下界维度篇：4 颗新球、5 条新词条、【远古】药水与处决、【引雷】边沿单次触发（2026-12-23）

- **新球（4 颗）**：狱岩球【松散】【狱火50】、熔岩球【松散】【高热】、魔法石英球【魔法】【唤魔】、下界合金球（fireResistant）【穿甲】【耐热】【远古50】；物品注册、配方、切球来源（下标 21..24）、短名/半成品/弩/流星锤/3D 模型、标签与双语语言全部接入；创造栏与 JEI 自动展示。
- **词条模型**：BallProfile 新增 `FLAG_HIGH_HEAT / FLAG_EVOCATION / FLAG_HEAT_RESISTANT` 与 `hellfireThreshold / ancientThreshold` 字段及 helper；BallFragments 全链路透传（阈值切开不缩放、组合取最高；耐热通过 flags 组合 100% 生效且不进 PER_THROW）；BallChanceTrait 新增 HIGH_HEAT / EVOCATION；BallTooltip 补齐 5 条新词条常显与 Shift 描述。
- **【狱火】+【引雷】改造**：BallPhysicsCore 统一 addHeat/tryClearHeat/setHeatValue，带【狱火】拒绝任何降热（含引雷清零）；引雷改为 `shouldTriggerThunder` 满热边沿单次触发，无狱火清零后可再劈、有狱火整趟只劈一次；【狱火】满热冒火焰粒子，命中实体/方块或静止时单次点燃半径 5 格（豁免投掷者、遵守 PVP 保护）。
- **【高热】**：未落地命中实体/方块直接传递 50 热量（实体受 heatLivingMax 封顶，方块经 ProspectingHeatData 加热）；触地那一刻（dir==UP / onGround / settled）仍先加温再置 hasTouchedGround；熔岩粒子持续散发。
- **【唤魔】**：新增 BallEvocation —— 附魔书态判定、`BallAmmo.isBall` 首行拦截（不可手扔/弩/球堆/切石机/流星锤/发射器），BallItem.isFoil 与附魔书 tooltip，命中概率窃取 1 条附魔并生成附魔书态掉落物；BallAnvilHandler 新增附魔书态按原版规则合并（canEnchant、互斥、同级未满 +1）。
- **【耐热】+【远古】**：火/岩浆伤害免疫（球实体 fireImmune + hurtServer、BallHeatHelper 跳过融化、ItemEntity 掉落物经 EntityInvulnerabilityCheckEvent 防火）；ModEffects 注册 AncientEffect（负面，伤害最终 +level%），新增自定义伤害类型 ancient_execution 及其 bypass 标签与中英死亡文本；AncientExecutionTracker 命中赋予/升级【远古】，达到阈值触发永久每秒流失 10% 初始最大生命值处决（附件持久化 + 唯一属性修饰符 + 最后一滴血真伤斩杀/兜底死亡，死亡与重生清理）；客户端 AncientExecutionClientFx 生成纹理取样消散尘埃粒子。
- **配置**：hellfireIgniteRadius=5.0 / hellfireIgniteTicks=100 / highHeatTransferAmount=50.0 / evocationStealChance=0.02 / ancientDurationTicks=300 / ancientDrainPercentPerSec=0.10。
- **测试**：新增 NetherBallsLogicTest（狱火/引雷/高热/唤魔/耐热/远古/碎片透传），全量 207 例通过。

## 2.0.1.14 —— 新增沉重球（践踏/沉重）与流星锤绳长基础数值化（2026-12-26）

- 新增 `rotation_craft:heavy_ball`：伤害 5、耐久 600、重量 7、弹性 0、蓄力 20、稀有度 0、流星锤绳长 60；【践踏】滞空每 4 格空气增加 1 级初始蓄力，落地范围伤害/击飞/地表粒子/重砸音效；【沉重】为唯一特性，不继承组合球。
- 球自动回归、磁引手环主动吸引、流星锤收链对【沉重】方向反转（改为牵引玩家），并加 5 秒免摔伤保护。
- 流星锤绳长纳入 `BallProfile` 基础数值与组合球均值向上取整（30/45/38/53/60）；修复锤头搜索半径、登录清理半径、客户端同步绳长、读档持久化与尖啸阈值 3 处超 30 格暗雷。
- 同步双目录 Wiki 与沉重球资源/模型/标签/配方。

## 2.0.1.12 —— 修复流星锤与联装球筒合成表拒绝堆叠材料（2026-12-26）

- `FlailRecipe` 的 `ballOrNull` 与 `chainOrNull` 去掉 `stack.getCount() != 1` 限制：堆叠的铁链或满耐久球放入合成格均可合成，工作台每次仍只消耗 1 个。
- `BallTubeUpgradeRecipe.matchPattern` 去掉 `stack.getCount() != 1` 限制：联装球筒升级时 5 号位堆叠拴绳（`minecraft:lead`）也可合成，单次与 Shift 批量合成均安全。
- 新增 `StackedRecipeInputContractTest` 源码契约断言。

## 2.0.1.11 —— 修复组合球流星锤 3D 锤头实体与物品图标渲染异常（2026-12-25）

- `Ball3DModels` 新增共享 `comboQuadrantKeys`（含 `COMBO_SOURCES` 兜底），`BallRenderer` 改为复用。
- `FlailHeadRenderState`/`FlailHeadRenderer` 接入组合球四象限 3D 两趟渲染（实心→半透明），无可用模型时才退回原版 2D；【潮涌】水纹与 3D 锁链照常提交。
- 新增 `FlailComboSpecialRenderer`：把组合球四象限合成后按 10×10 球头区域重采样并叠铁链层，提供值语义渲染键、LRU 动态纹理缓存与资源重载清理；`RotationCraftClient` 注册 `rotation_craft:flail_combo`，`items/flail.json` 在 bare 与普通分支补充 `combo_ball` 特例。
- 新增 `FlailComboRenderTest` 覆盖 26 球象限模型/铁链资源、像素映射边界与源码契约测试。

## 2.0.1.10 —— 彻底修复【封印】对生物压制失效（2026-12-25）

- `BallExtraTraits` 扩展封印清除：清 `setLastHurtByMob`、攻击态、拉弓/拉弩等使用物品、中立怒气、苦力怕膨胀、烈焰人蓄火与 Brain `ATTACK_TARGET`/`ANGRY_AT`；新增 `EntityTickEvent.Pre`、`LivingChangeTargetEvent`、`LivingIncomingDamageEvent` 三道拦截，`EntityTickEvent.Post` 去掉 `Enemy` 限制。
- `BlazeAttackGoalMixin` 在攻击 tick 开头检查封印，强制熄火并取消攻击；`BasaltSmokeManager.onMobDamaged` 对被封印生物早退，不再恢复仇恨。
- `BallPhysicsCore.traitFired` 增加服务端懒触发 `rollTraitsOnce`，防止第 0 刻即时命中漏掷词条。

## 2.0.1.9 —— 组合球数值类基础与数值类特性词条合成改为向上取整（2026-12-25）

- `BallFragments` 新增 `ceilValue`（带 1e-9 浮点容差）；二合一/四合一中伤害、重量、弹性、蓄力、不精确度、坚固、感应、磁吸、智慧、电击、穿透、破坏王、招蜂引蝶、滚雪球、狱火全部由向下取整改为向上取整；点金、滋养、粘附与阈值类/布尔类/唯一特性保持原规则，半成品碎片仍保留小数。
- `comboProfileRaw` 与 `toughAfterCombine` 同步改用 `ceilValue`，清除组合球取整用 `Math.floor`；同步 Wiki `球与词条.md` 说明与示例。

## 2.0.1.8 —— 修复切石机中间列表球切片预览与实际放入球对不上（2026-12-25）

- `BallCuttingRecipe` 新增 `shouldKeepCuttingOption` / `previewOptionCount`：不可切球隐藏切片条目，组合球仅保留四分之一条目且预览数量为 1，普通球保留 2/4。
- `StonecutterMenuMixin` 动态同步配方列表：读取球堆内真实球体 `BallClusterItem.asBall`，按 `sourceIndexFor` 重写预览 `FRAGMENT_SOURCE`、数量与显示栈；对球堆/组合球同 ID 换组件强制刷新 `setupRecipeList`；过滤耐久不足/唤魔书/未知来源与组合球半球条目，原版其他配方不动。
- 新增 `StonecutterBallPreviewTest`：纯逻辑、26 颗碎片资源对齐与源码契约测试。

## 2.0.1.7 —— 主防球筒【快速装填】自动装弹（CD 条/饰品栏）+ 主防狗坐下加速/空弹坐下/15% 起身回传（2026-12-25）

- 主防球筒支持【快速装填】（附魔台/附魔书），玩家背包与 Curios 饰品栏内按 `100/80/60` 刻周期自动补 1 组弹药；开始装弹即扣料并记入 `ActiveDefenseAutoReloadState`，到点安全写入，放不下则退回；球种白名单取当前槽内球种、装弹中球种与最近 2 种记忆球种。
- 客户端主防球筒叠加从底向上的半透明白色 CD 条（背包/容器/Curios/快捷栏），弹药数字压在其上；装弹/拦截改组件不触发换手晃动。
- 主防狗装弹按快速装填等级提速（站立 I/II/III=2.5/2.0/1.5 秒），坐下再翻倍（1.25/1.0/0.75 秒）；打空最后一组自动坐下，玩家可右键叫起；自动坐下的狗装填至 `max(2, ceil(15% 总弹药))` 时起身并安全传送至主人附近。
- 新增自动装弹状态组件/附件/4 项配置；补充 `WolfArmorLoadoutTest` 纯逻辑与源码契约测试。

## 2.0.1.6 —— 修复普通/空爆球筒狗不捡球 + 主防球筒狼铠中排 3 格均可放弹药（2026-12-25）

- `ModAttachments` 新增 `DOG_RELOAD_FORCED_SIT`；`WolfTubeAI` 装填前检查狼铠火药并记录强坐标记，缺火药不再坐下 10 秒；装填中补满/取空火药可提前取消，换筒/摘筒仅站起被强制坐下的狗，不误动玩家手动坐下。
- `WolfArmorLoadout` 新增 `hasAnyGunpowder`、`shouldStartTubeReload`、`shouldStandUpAfterReloadCancel`、`canManuallyPlaceBallInSlot`；主防补弹取弹顺序改为中排 1→2→3 从左到右。
- `WolfArmorMenu` 在主防球筒时允许中排三格手动/Shift 快速放入任意球或非空球堆；切回普通/空爆仍只允许主槽放入，已存在副槽球可正常取出消耗；`resetTubeTimers` 恢复强制坐下的狗；`WolfArmorHandler` 装填期主副手均禁止叫起。
- `DogBallBehavior` 捡球目标改为稀有度优先、同稀有度最近、等距实体 ID 稳定决胜，并扩展扫描覆盖狗自身周围（限制主人距离避免跟随瞬移）。

## 2.0.1.5 —— 【头皮屑】仇恨机制平衡（仅起烟瞬间掉仇恨，攻击可重新激怒）（2026-12-25）

- `BasaltSmokeManager` 新增 `clearInitialAggroForCloud`：烟幕生成瞬间一次性清除烟内及视线被遮挡怪物的当前目标、Brain 攻击目标、中立怒气与 `lastHurtByMob`；删除 `onServerTick` 每 5 刻持续清空仇恨的循环。
- 新增 `shouldBlockTargetChange` 与 `PROVOKED_TARGETS` 豁免表：烟幕存续期间仍阻断主动视线索敌，但受到玩家/生物主动攻击后立刻恢复对攻击者的仇恨，并在 20 秒（400 刻）内允许反击；`clearAggro` 补充清空 `lastHurtByMob`。
- `NetherSmokeAndGlowTest` 新增纯判定四组合与源码契约测试；同步本地双目录 Wiki（未推送）。

## 2.0.1.4 —— 修复主防白色拦截轨迹缺失 + 根治超音速拍球秒杀（2026-12-25）

- `ProjectileDamageLogic` 新增 10 参双保护中心重载：主防拦截时把被撞弹射物速度钳制到 `max(原速, 1.2)`、拦截球钳制到 `max(被撞球原速, 2.0)`，并依次避让狗与主人中心，夹缝叠加向上分量并清除水平危险分量。
- `ActiveDefenseSystem` 新增 `spawnInterceptTrail`（每 0.35 格一颗强制可见 CLOUD，8~28 颗），即时与飞行扫掠分支均画白烟；拦截球飞行途中每刻由 `BallPhysicsCore.tick()` 续画，碰撞点前再补最后一段；配置携带者/保护者 UUID 并传双中心。
- `BallPhysicsCore` 球撞球主防分支改走限速双中心偏转，不再走未限速 1D 弹性碰撞；球撞非球弹射物分支与即时拦截同步传双中心；保留 2 参/4 参旧重载。
- `ActiveDefenseAndDeflectionTest` 新增速度钳制、双中心避让与源码契约测试。

## 2.0.1.3 —— 空爆近炸多目标顶点分配（2026-12-25）

- `BallTubeLogic` 新增 `AirburstAssignedSlot` 与 `assignAirburstTargets`：主目标固定第 0 号锚点顶点，其余合法目标按距离由近到远依次占用点积最大的未占用顶点；多余弹药继续随机填充未占用顶点，`targetIndex = -1` 表示自由散射。
- `BallPhysicsCore` 近炸改为收集半径内全部合法存活生物并按包围盒距离升序；`triggerAirburst` 改为目标列表版，逐个给子球绑定 `airburstAimTargetId`，`RELEASE` 阶段沿用既有实时弹道解算分别瞄准各自目标。自然空爆 `FUSE_TIMEOUT` 与 1 参重载保持不变。
- `BallTubeTest` 新增 6 项多目标分配断言（1/3/7/20 数量、重复方向、源码契约）。

## 2.0.1.2 —— 空爆展开棱长改 1 格 + 生物近炸检测范围改 4 格（2026-12-25）

- 空爆子球正十二面体默认棱长 `2.0` → `1.0` 格（理论外接半径约 `1.4013` 格）；`airburstDodecahedronEdgeLength` 范围保持 `0.5 ~ 16.0`。
- 生物近炸默认检测半径 `3.0` → `4.0` 格；`airburstProximityRadius` 范围保持 `0.5 ~ 16.0`。
- 同步测试实例 `rotation_craft-startup.toml` 的已落盘旧值，防止旧配置覆盖新默认值；补充 `BallTubeTest` 默认值与外接半径断言；同步本地双目录 Wiki `球筒.md` / `配置项.md`。

## 2.0.1.1 —— 下界合金球合成配方材料调整（远古残骸 → 下界合金锭）（2026-12-25）

- `netherite_ball.json` 的 `8/4/6/2` 位材料由 `minecraft:ancient_debris`（远古残骸）调整为 `minecraft:netherite_ingot`（下界合金锭）；中心 `5` 位仍为下界合金升级锻造模板，产出 `count: 1` 不变。
- `BallShatterDrops` 按工作台配方反查原料，无需额外 Java 改动；新增 `NetherSmokeAndGlowTest` 配方材料断言。
- 同步本地双目录 Wiki `球与词条.md` 的下界合金球配方描述（两目录逐字一致，未推送）。

## 2.0.1.0 —— 狼铠球筒挂载系统 + 主动防御球筒【多重射击】容量翻三倍（2026-12-25）

- 主动防御球筒（含联装）适用【多重射击】，每格容量 `computeSlotCap(base, true)` = base×3，封顶 64；菜单 5 处上限统一走 `ActiveDefenseBallTubeItem.maxSlotStackOf`。
- 新增 `WolfArmorLoadout`（7 格：球筒 / 主弹药 / 2 副弹药 / 3 火药）、狼铠挂载菜单与 3 行原版风格界面、`WolfArmorHandler`（Shift+右键打开、装填期禁站立、狼铠打碎掉落内部物品）、实体附件与狼铠数据组件。
- 新增 `WolfTubeAI`：普通/空爆球筒远程轮射、坐下 10 秒装火药、装填失败放弃复位；主动防御球筒绕主人不捡球、5 秒补一组弹药、以狗为中心调用 `ActiveDefenseSystem.tickActiveDefenseForEntity` 拦截。
- 狗装备球筒狼铠时 `tierOf` 强制 `Tier.LOW`；捡回同种球优先并入狼铠三格；球筒/空爆装填锁定期间不捡球不开火。
- 新增 `WolfArmorLoadoutTest`（轮射 CD / 副槽门禁 / 多重容量与 UI 贴图 / 源码契约）并更新 `ActiveDefenseAndDeflectionTest`。

## 2.0.0.50 —— 完善空爆球筒：自然空爆底顶点对齐与生物触发弹道必中（2026-12-25）

- `BallTubeLogic` 新增 `AIRBURST_DOWN_ANCHOR` 与 `rotateIcosahedronToAnchor(anchorDir)`（Rodrigues 刚体旋转，保持 20 个顶点与 30 条等长棱）；`pickAirburstDirections` 新增 3 参锚点重载，固定保留第 0 号锚点方向；新增 `solveBallisticAimDirection`，按 MC 离散推进顺序（位移→阻力→重力）扫描并二分求最小正根，超射程取最优兜底，保证不返回零向量或 NaN。
- `BallPhysicsCore` 新增 `AirburstTriggerReason`（`FUSE_TIMEOUT` / `PROXIMITY_ENTITY` / `DEFAULT`）与 `airburstAimTargetId`（NBT `rc_airburst_aim_target`）；近炸优先于定时引信，按包围盒距离选最近合法存活生物，无目标时满 1 秒引信触发正下方对齐空爆。
- 保留 1 参 `triggerAirburst(ServerLevel)`；3 参实现按原因选取锚点：自然空爆对准正下方并固定第 0 子球为底顶点，近炸按「爆心 → 目标中心」对齐并给第 0 子球记录目标 UUID。
- 子球 RELEASE 阶段在停顿结束、真正发射前按目标实时位置/速度（过滤站地残留负重力）、真实初速、重力与阻力精确解算弹道；瞬发【尖啸】直瞄目标中心；保留原 `this.triggerAirburst(shriekLevel);` 协同。
- 新增 `BallTubeTest` 三组测试：正下方几何不变量、五种离散弹道命中/重叠、源码契约；离线测试构建并部署 `2.0.0.50`。

## 2.0.0.49 —— 修复部分球投掷 0 消耗耐久并增加每趟保底扣 1 点护栏（2026-12-25）

- `ProjectileDamageLogic` 新增 `shouldApplyMinimumThrowCost`：仅有限坚固、本趟未扣过、未空爆沉默、非虚影、非锤头时要求保底扣 1 点。
- `BallPhysicsCore` 新增并同步 NBT 字段 `durabilityConsumedThisThrow`；两处 `consumeDurability`、拦截即时结算与 `triggerAirburst` 扣耐久后均置位。
- 修补显性漏扣：`shriekLand` 弹性 0/无面时清零速度后补 `consumeDurability("尖啸")`；`bounceOffEntity` 末尾补 `consumeDurability("反弹")`。
- 新增 `ensureMinimumThrowDurabilityCost()`，并在 `enterSettledState`、`giveTo`、`hurtServer` 隐藏血量归零掉落前调用；`BallReturnHelper.deliverToOwner` 交付前同样调用，碎裂则直接 return 不再交付/掉落完整球。
- `ActiveDefenseSystem` 非 `BallPhysicsCore` 弹药回退构造 `BallProjectile` 时补齐 damage/weight/toughness/bounce。
- 新增 `BallThrowDurabilityCostTest`；离线全量测试通过；部署 `2.0.0.49.jar` 并移除 `2.0.0.48.jar`。

## 2.0.0.48 —— 支持球堆装填主动防御球筒（2026-12-25）

- `ActiveDefenseTubeContents` 新增 `ballCountInSlot`：球堆按内部球列长度计数，普通球按堆叠数计数；`ammoPairs` 按实际球数计算；`consumeOnePair` 识别球堆并逐颗取出最低耐久的一颗，剩余球重新封装为球堆（空则清空），普通球保持原逻辑，同时扣 1 个火药。
- `ActiveDefenseTubeMenu` 新增 `computeClusterInsertCount` 与 `tryInsertFromClusterIntoSlot`：上行球槽允许放入不超过每格上限的球堆，右键拆入 1 颗、左键/Shift 批量拆入至上限，按空槽/已有球堆/普通球三种情形合并或转普通堆叠，并从来源球堆扣减；重写 `clicked` 拦截球堆点击，升级 `quickMoveStack` 支持球堆批量分流，阻止大球堆被原版点击硬塞。
- 新增拆入数量全分支与源码契约单测；离线全量测试通过；部署 `2.0.0.48.jar` 并移除 `2.0.0.47.jar`。

## 2.0.0.47 —— 拦截碰撞即时扣除耐久、不坚固球即时碎裂与完整命中效果（2026-12-25）

- `ProjectileDamageLogic` 新增 `InterceptDurabilityResult` 与 `computeInterceptDurability`：永久坚固 `-1` 不扣不碎，不坚固 `<=0` 碰撞即碎，有限坚固扣除 `1 + max(0, extraCost)`，归零即碎。
- `BallPhysicsCore` 新增 `tryTriggerHellfireOnceAt(level, hitPos)`，原 `tryTriggerHellfireOnce` 委托到球当前位置；重写 `handleActiveDefenseIntercept`：先补掷骰并同步位置，补全【狱火】【脉冲】【尖刺】【尖啸】【引雷】【粘附】、本球材质命中音与拦截音；按上述判定即时扣除耐久/碎裂，碎裂时发送 `ParticleTypes.ITEM` 粒子并调用 `burst()`，未碎裂的【头皮屑】启动标准 5 秒喷烟，移除旧的 `tryAnchorStickSmoke` 与 `consumeDurability` 调用。
- 即时拦截与其它弹射物偏转现在同时设置 `hasImpulse`（26.3 以反射兼容字段，实际以 `setDeltaMovement` + `needsSync` 为保证）、`needsSync`，并对被拦敌方【智慧】球清零 `wisdomLockedTargetId` / `wisdomLockedTicks`。
- 新增拦截耐久全分支与源码契约单测；离线全量测试通过；部署 `2.0.0.47.jar` 并移除 `2.0.0.46.jar`。

## 2.0.0.46 —— 修复主动防御球筒计数显示与解析预判即时拦截（2026-12-25）

- **计数显示/同步**：`ActiveDefenseTubeDecorator.DECORATION_HEIGHT` 由 24 改为 18，新增 `isWithinViewport`，快捷栏槽位恢复显示；颜色显式 `0xFFFFFFFF` / `0xFFAAAAAA`。`ActiveDefenseTubeContents` 紧凑构造对非空 ItemStack 做 `.copy()`，并按槽位长度与 `ItemStack.isSameItemSameComponents` + count 重写 `equals/hashCode`。`ActiveDefenseTubeMenu` 容器维护 `liveSlots` 镜像，get/remove/set/setChanged/clear 全部即时 `syncToStack()` 并 `playerInventory.setChanged()`，修复 Shift 合并堆叠时不写回组件的问题。
- **拦截重构**：`ActiveDefenseSystem` 新增解析预判 `solveIntercept` 与 `InterceptSolution`，移除 `scale(2.0D)` 硬编码；单弹射物按 UUID 永久只尝试一次（200 刻清理超过 1200 刻旧记录）；完整过滤静止箭、已落定/空爆/拦截球、钓鱼钩、经验瓶、友方弹射物与受保护的玩家弹射物；原版弹药回退 `new BallProjectile`；计算交汇点，`timeTicks <= 1.25` 时撒 5 颗 CLOUD 轨迹粒子并立即结算偏转/词条/额外 50 点耐久，否则交给无节流连续扫掠；同一刻允许多个目标逐一拦截。
- **碰撞扫掠**：`BallPhysicsCore` 新增 `resolveImmediateActiveDefenseIntercept`，在交汇点即刻令拦截球与目标弹射物偏转并触发拦截结算；`tick` 对未结算主防拦截球或速度平方 > 4 的球解除 4 刻碰撞节流；球与其它弹射物查询框改为 `new AABB(from, this.position()).inflate(contact + 1.0D)` 整段胶囊，主防拦截球接触半径放宽至 0.9D 并跳过球间 id 顺序限制。
- **测试**：新增 `isWithinViewport`、内容值相等/防御性拷贝、`solveIntercept` 迎面/侧飞/静态靶以及源码契约断言；离线全量测试通过；部署 `2.0.0.46.jar` 并移除 `2.0.0.45.jar`。

## 2.0.0.45 —— 修复主动防御球筒 UI 错位与原版空槽轮廓（2026-12-24）

- 修复 `ActiveDefenseTubeScreen` 直接整张 `generic_54.png` 顶部拼接导致的玩家背包框错位：改为标题栏+2 行箱子（0..53）与原版玩家背包（v=126、高 96）两段拼接，GUI 高度 150。
- 修正 `ActiveDefenseTubeMenu` 四个 Y 常量（18 / 36 / 67 / 125），新增 `slotLeftX(int barrels)` 按原版整格公式水平居中（9 联→8 … 1 联→80），并用它替换旧的 `left` 计算。
- 联装数不足 9 时先用原版灰底抹掉多余凹槽，再逐格贴回居中有效的 18×18 原版单槽贴图；空槽轮廓按 `slot.x, slot.y` 原位绘制（不再减 1）；删除重写的 `extractLabels`，消除标题重影。
- 空槽轮廓图已由猫猫替换为 MC 26.3 原版雪球/火药单色轮廓，本版未修改这两张图。
- 新增 `activeDefenseTubeLayout` 布局单测（4 个 Y 常量、5 个槽位 X、源码契约）。

## 2.0.0.44 —— 狱火修复 + 尖啸 PVP + 球/弹射物碰撞 + 主动防御球筒（2026-12-24）

- **狱火修复**：`ProjectileDamageLogic` 新增 `effectiveVolleyAge`；`BallPhysicsCore` 新增 `airburstReleaseTick`/`airburstVolleyId` 并同步 NBT，空爆子球同批免撞改用释放龄与批次 ID；命中实体与方块时把精确撞击点传给狱火溅射。`BallHeatHelper` 新增 4 参重载，方块加热前只对中心位置做一次 `ServerProtectionGuard.canPlaceOrModifyBlock` 检查，批量写热量后统一 `markDirty()`；`ProspectingHeatData` 条目上限扩容至 16384 并新增不标脏的 `addHeatRaw`。
- **尖啸 PVP**：`BallExtraTraits.shouldSkipShriekTargetByPvp` 接入 `shriekSegment`、`shriekImpactOnly`、`shriekPathOnly` 三处生物循环，玩家目标受 PVP 保护拦截。
- **球 ↔ 弹射物碰撞**：`ProjectileDamageLogic` 新增 `computeProjectileDeflection` 沿法线一维弹性解算并保证被保护方向翻转外推；`BallPhysicsCore.collideWithNearbyBalls` 统一同批免撞与主防拦截球旁路，新增与非 `BallProjectile` 的其它 `Projectile` 连续线段碰撞、速度偏转与穿透防护；主动防御拦截成功时结算狱火/脉冲/尖刺/尖啸/头皮屑并按配置扣除 50 点耐久。
- **主动防御球筒**：新增 `ActiveDefenseTubeContents`（Cod​​ec/StreamCodec 注册为 `ModComponents.ACTIVE_DEFENSE_TUBE_CONTENTS`）、`ActiveDefenseBallTubeItem`、`ActiveDefenseTubeMenu`、`ActiveDefenseTubeScreen`、`ActiveDefenseTubeDecorator`、`ActiveDefenseCurioAccess`、`ActiveDefenseSystem`；注册 1/3/5/7/9 联装物品与创造栏、模型/语言/Curios 三槽标签；新增主防配方（7139 铁锭 + 46 活塞 + 2 侦测器）与 4 张联装升级配方；`BallTubeUpgradeRecipe` 合并内容与 500 基础耐久；界面空槽绘制猫猫新绘 7 张贴图中的两张槽位轮廓，右下角装饰器显示弹药组数并做 16×24 越界保护。
- **配置**：新增 `activeDefenseRadius=5.0`、`activeDefenseSpeedMultiplier=10.0`、`activeDefenseInterceptToughnessCost=50`、`activeDefenseMaxSlotStack=2`。
- **测试与部署**：新增 `BallAirburstHellfireBlockHeatTest`、`ActiveDefenseAndDeflectionTest`；离线全量测试构建通过；部署 `2.0.0.44.jar` 并移除 `2.0.0.43.jar`（未修改猫猫已落盘 7 张贴图）。

## 2.0.0.43 —— 【照明】与【荧光】区域融合批量扫描及动态光源网格优化（2026-12-24）

- **【照明】区域融合**：`BallIlluminate.tick` 改为 O(1) 登记进按维度缓冲 `PENDING_BY_DIM`，新增 `LevelTickEvent.Post` 统一处理；同刻按 `(体素键, owner UUID)` 去重并用 `groundCache` 缓存 48 格地面射线；新增 `sampleVoxelKey`、`clusterIntersectingBounds`、`unionBounds` 纯逻辑，按 4 格 pad 将相交区域融合为连通簇，每簇仅 1 次大 AABB 实体查询，`illuminatedThisTick` 去重后每只生物仅施加一次发光效果/刷新到期/变色同步/2 颗阵营粒子。
- **【荧光】动态光源网格融合**：`BallLightManager` 新增 `LIGHT_CELL_SIZE=3`、`LIGHT_HOLD_TICKS=4`、`MAX_LIGHT_UPDATES_PER_TICK=24`、`lightCellKey`、`shouldExpireLightCell`；`tickFluorescence` 改为按维度缓冲登记；`LevelTickEvent.Post` 按 3×3×3 粗网格共享 15 级光源，已有光源仅刷新活跃刻，失覆盖滞留 4 刻后回收，单维度单刻最多 24 次放置/拆除，所有 `setBlock` 使用 flag 2；发光扫描每 5 刻按区域聚类并去重，同批生物仅施加一次。
- **缓存与拖尾限频**：`BallIlluminate`/`BallLightManager` 提供 `clearRuntimeCaches` 并接入 `BallPhysicsCore.clearRuntimeCaches`；`redstoneTrailTick` 对 `isMultishotSide` 子球拖尾间隔由 2 刻降为 6 刻（主球仍为 2 刻）。
- **测试与部署**：新增 `BallLightClusterOptimizationTest` 覆盖聚类/并集、粗网格负坐标与过期判定、全部源码契约；离线全量 285 例通过；部署 `2.0.0.43.jar` 并移除 `2.0.0.42.jar`。

## 2.0.0.42 —— 球筒贴图方向调整（2026-12-24）

- 所有球筒、联装球筒与空爆球筒贴图已逆时针旋转 90°，炮口统一朝向物品栏左上（仅资源贴图调整，未改动 Java 源码）。

## 2.0.0.41 —— 词条联动与 MC 26.3 `damageCooldownTime` 全面修复（2026-12-24）

- **【尖啸】全面联动**：`BallPhysicsCore` 新增 `tryTriggerHellfireOnce(ServerLevel)` 跨包入口；`BallExtraTraits` 新增 `shouldTriggerAncientOnShriekHurt`、`shouldAvoidSameSideByKindness`、`isProtectedByKindness` 与 `shriekHurtWithTraits`，让尖啸路径/落点伤害接入【远古 N】【狱火 X】【唤魔】【电击 N】【熔融】【魔法】【敛财】【封印】【金光闪闪】【招蜂引蝶 N】【尖刺】；路径/落点每次仅首个触发实体允许生成类词条（`pathSpawnUsed/impactSpawnUsed`），粘附冲击波与虚影路径不额外生成实体，并在唤魔移除球后立即中止；尖啸三条生物循环补【善良】同阵营避友。
- **MC 26.3 无敌帧统一**：`shriekHurt` 改为返回 `boolean`，普通与末影龙部件分支在结算前后清零 `damageCooldownTime` 与 `invulnerableTime`（虚影通道同步保存/恢复龙冷却，普通虚影通道走 `hurtWithContext` 返回值）；`BallShockChain` 保存/清零/失败还原 `damageCooldownTime`；`AncientExecutionTracker` 补处决前清零并新增 `onAncientHit(level, ancientThreshold, killer, victim)` 重载；`MobBallSpecials` 改用 `BallWisdomHelper.isInInvulnerableFrame(victim)` 并在 `onDamagePost` 补接【远古 N】。
- **范围词条【善良】避友**：`BallThunder` 的 `release` 范围/单体伤害与 `collect` 候选过滤均跳过同阵营目标；`BallHeatHelper.triggerHellfireSplash` 对同阵营生物跳过热量注入。
- **【滚雪球】合并补齐**：`BallSnowballHelper` 新增 `hasMergeableSpecialTraits`、`mergeHellfire`、`mergeAncientThreshold`；`mergedProfile` 早退改用新判断（覆盖引雷/熔融/狱火/远古等），并合并狱火与远古阈值。
- **【粘附】三缺口修复**：`BallStickHelper` 命中支持 `EnderDragonPart`（原子龙部件清零冷却后还原速度并继续词条）、普通/虚影通道统一走各自无敌帧处理；【封印】补玩家安全门，【敛财】兼容无 LivingEntity 主人的发射器来源。
- **测试与部署**：新建 `BallTraitSynergyRegressionTest` 覆盖纯逻辑全分支与全部源码契约；离线全量 282 例通过；部署 `2.0.0.41.jar` 并移除 `2.0.0.40.jar`。

## 2.0.0.40 —— 修复【智慧】卡在怪碰撞箱内 0 伤害抽搐（2026-12-24）

- **统一可命中门控**：`BallPhysicsCore` 新增 `isPiercingIgnored(Entity)` 与 `canWisdomHitTarget(Entity)`（目标为 null、已在 `piercingIgnoreEntityIds` 或 `canHitEntity` 返回 false 时一律拒绝），并将 `markEntityHitCooldown` 改为包内可见；新增 `wisdomOverlapTicks` 并在 `clearWisdomOrbitState()`、`onHitEntity()` 清锁处归零。
- **全链路接入**：`BallWisdomHelper` 的 `tryWisdomLock`（怪物主人目标分支与主扫描）、`findHigherTierTarget`、`tickOrbit` 的 `switchTarget` 扫描、`steerLockedTarget` 开头有效性检查全部接入 `!ball.canWisdomHitTarget(...)`，避免锁定穿透免疫/不可命中的目标导致每刻 180° 抽搐且 0 伤害。
- **重叠脱离兜底**：`BallWisdomHelper` 新增 `WISDOM_OVERLAP_STALL_LIMIT=3`、`canWisdomLockCandidate`、`shouldReleaseOverlapStall`；`steerLockedTarget` 在制导转向前检测球与目标碰撞箱 `inflate(0.1)` 重叠，连续 3 刻仍重叠则释放锁、`markEntityHitCooldown(target)`、沿远离目标方向以不低于 0.6 的速度弹开并同步；离开重叠则重置计数；`releaseLock`、`lockOnto`、`launchOrbitStrike` 均清零重叠计数。
- **测试与部署**：`BallWisdomIFrameHoverTest` 新增 `canWisdomLockCandidate` 全分支、`shouldReleaseOverlapStall` 阈值与源码契约断言；离线全量 278 例通过；部署 `2.0.0.40.jar` 并移除旧 `2.0.0.39.jar`。

## 2.0.0.39 —— 【智慧】重锁再武装【尖啸】+ 空爆防钻方块 + 粒子清晰度优化（2026-12-24）

- **尖啸重武装**：`BallWisdomHelper` 新增 `WISDOM_SHRIEK_REARM_COOLDOWN_TICKS=4` 与纯函数 `canRearmShriekOnWisdomLock`；`lockOnto` 末尾及 `launchOrbitStrike` 的 free 分支末尾调用 `ball.tryRearmShriekFromWisdom`。`BallPhysicsCore` 新增 `wisdomShriekRearmCount`、`lastShriekTriggerTick` 与 `tryRearmShriekFromWisdom(ServerLevel)`：首次尖啸空放后记录触发刻并清除普通追踪锁，之后被【智慧】重新锁定/转向时在冷却与总次数（封顶 `profile().wisdom()`、含尖啸/非沉默/非展开/非粘附/非喷烟/非回归门禁）校验通过后重置 `shriekFired/shriekDone` 重新武装，避免一次放空永久退化。
- **空爆防钻方块**：`BallTubeLogic` 新增 `AIRBURST_WALL_MARGIN=0.35`、`AIRBURST_MIN_EXPAND_RADIUS=0.25` 与 `clampedAirburstRadius`；`triggerAirburst` 对每个子球方向用 `ClipContext` 探测到方块距离，按墙面安全余量钳制正十二面体展开半径（极近墙保底 0.25 格）；`tick()` 的 `RELEASE` 分支落位前加入 `noCollision` 自由空气兜底（沿 `-releaseDir` 最多退 4 步、每步 0.35 格，仍碰撞回退 `airburstStageOrigin`），防止解除沉默瞬间卡入方块导致尖啸 0 格截断。
- **粒子与测距**：`BallExtraTraits.shriekSegment` 的 `multishotSide` 短段音波粒子密度改为 `Math.max(3, (int) (from.distanceTo(end) / 1.5D))`；`BallWisdomHelper.findShriekWisdomTarget` 统一使用 `candidate.getBoundingBox().getCenter()` 作为测距中心（`isShriekCandidateInRange(point, candCenter, wisdomRadius)` 与距离排序一致）。
- **测试与部署**：`BallShriekWisdomRefractTest` 新增 `canRearmShriekOnWisdomLock` 全分支及源码契约；`BallTubeTest` 新增 `clampedAirburstRadius` 无墙/靠墙/极近保底断言与源码契约；离线全量 276 例通过；部署 `2.0.0.39.jar` 并移除 `2.0.0.38.jar`。

## 2.0.0.38 —— 空爆子球三阶段改造：沉默展开正十二面体 → 顶点停顿 → 原速齐射（2026-12-24）

- **正十二面体几何与阶段纯逻辑**：`BallTubeLogic` 新增 `dodecahedronCircumradius(edgeLength)`（R = a·√3·φ/2，a=2 时约 2.8025 格，20 个顶点恰好 30 条棱长 2.0）、`AirburstStagePhase{EXPANDING,PAUSING,RELEASE}`、`AirburstStageStep` 与 `computeAirburstStageStep`（匀速直线到顶点 → 顶点精确停顿 → RELEASE）。
- **配置**：`Config.ball_tube` 新增 `airburstDodecahedronEdgeLength=2.0`（0.5..16.0）、`airburstExpandTicks=8`（1..100）、`airburstPauseTicks=6`（0..100）及 getter。
- **核心状态机**：`BallPhysicsCore` 新增同步字段 `DATA_AIRBURST_STAGING` 与 `isAirburstStaging/setAirburstStaging`、服务端阶段字段（origin/dir/speed/radius/ticks/expand/pause）与 `startAirburstStaging`；`triggerAirburst` 改为让每颗子球从母球位置沿分配方向启动沉默展开（保留 `multishotSide`、初始耐久及全部属性继承）。
- **tick 三阶段**：紧接 replay 检查后先驱动空爆阶段——客户端按同步速度推进位置并保持无重力/无碰撞；服务端逐刻按 `computeAirburstStageStep` 展开、顶点停顿，RELEASE 时解除沉默/恢复物理重力、清空阶段字段并调用 `shoot` 原速齐射，本刻穿透执行常规 tick 让【尖啸】/【智慧】等词条正常爆发。
- **全链路沉默防护**：`canHitEntity`（自身与对方）、`hitTargetOrDeflectSelf`、`onHit`、`onHitEntity`、`collideWithNearbyBalls`、`canEnterSettledState`、`getAirDrag` 均对 staging 状态生效；实体 NBT 持久化 `rc_airburst_staging` 及 origin/dir/speed/radius/ticks/expand/pause，读档缺 origin/dir 时安全解除沉默。
- **测试与部署**：`BallTubeTest` 新增正十二面体顶点/30 棱几何验证、三阶段步进（8 刻展开 + 6 刻停顿 + RELEASE）与源码契约断言；离线全量 273 例通过；部署 `2.0.0.38.jar` 并移除旧 `2.0.0.37.jar`。

## 2.0.0.37 —— 【尖啸】未被阻挡时射程上限调整为 64 格（2026-12-24）

- `Config.shriek.maxRange` 默认值由 `256.0` 改为 `64.0`（保持可配置范围 `8.0..4096.0`）；`BallExtraTraits.SHRIEK_MAX_RANGE` 常量及注释同步为 `64.0D`，并更新 `FlailHeadEntity` 相关说明，明确未被方块阻挡时沿射线最多 64 格收尾，撞墙仍按实际碰撞点结算与反射。
- 同步测试客户端旧配置 `rotation_craft-startup.toml` 的 `maxRange = 256.0 → 64.0`，避免 NeoForge 保留旧值覆盖新默认值。
- `BallShriekWisdomRefractTest` 增加默认 64 格断言；离线全量 270 例通过。

## 2.0.0.36 —— 修复【尖啸】+【智慧】追踪与折射失效（2026-12-24）

- **远距候选与视线**：`BallWisdomHelper` 新增纯函数 `isShriekCandidateInRange`（严格以当前射线点 `point` 为圆心判断智慧半径）与 `findShriekWisdomTarget`，移除原 `steerToward` 的 64 格发射点距离门，补上从当前射线点到候选包围盒中心的方块视线 `ClipContext` 检测（仅 MISS 可选），保留排除集与 `isBetterCandidate` 优先级排序；`steerToward` 直接委托 `findShriekWisdomTarget` 并返回指向目标胸口中心的单位向量。
- **统一接口**：`BallPhysicsCore` 新增 `public int getWisdomRemainingForShriek()`（未初始化 -1 按 profile 智慧次数计算，最低 0），供尖啸读取本趟智慧折射额度。
- **撞墙反射顺序**：`BallExtraTraits` 新增 `computeShriekPostBounceDir(incomingDir, faceNormal, steeredDir)` 与 `projectOntoSegment`；撞墙时先按入射方向做镜面反射得到离墙起点，再以 `steerPathWithExclude` 判断追踪方向，只有追踪方向确实朝向墙外（dot > 0.05）才采用，否则回退镜面反射，修复先转向后反射导致射回地下/墙内的问题。
- **空中追踪与连锁折射**：重构 `shriek()` 射线循环，维护 `shriekVisited`、`wisdomRefractLeft`、`wisdomRefractTotal = max(SHRIEK_WISDOM_MIN_SEGMENTS, getWisdomRemainingForShriek())`、`maxSteps = maxBounces + total*2 + 2`，每步先检索智慧：
  - 分支 A：当前射线点半径内有未访问目标则直接朝目标胸口夹取并折跃命中、记入 visited、扣折射额度；未撞墙且仍有射程与穿透额度时消耗穿透并推进到目标中心继续连锁下一只；
  - 分支 B：沿当前段胶囊扫描中途进入智慧半径的目标（`projectOntoSegment` 取最小 t、垂直距离 ≤ wisdomRadius、拐点到目标无遮挡），段截断到拐点并以 `triggerImpact=false` 只铺音波路径与路径伤害，下一轮由分支 A 折向贯穿，实现怪群间连锁折射。
- **空中不误爆**：`shriekSegment` 新增 `triggerImpact` 参数，仅 true 时结算落点 10 格范围伤害、debuff、`WARDEN_SONIC_BOOM` 音效与 `shriekBurst` 球壳粒子；空中折射拐点传 false。
- **测试与部署**：新建 `BallShriekWisdomRefractTest` 覆盖反射方向优先级、投影、远距候选范围与源码契约；离线全量 270 例通过；部署 `2.0.0.36.jar` 并移除 `2.0.0.35.jar`。

## 2.0.0.35 —— 粘附、尖刺与逆流虚影独立无敌帧同步适配 MC 26.3 `damageCooldownTime`（2026-12-24）

- **全仓补齐**：同步修复 4 处仍仅操作旧 `Entity#invulnerableTime` 的无敌帧逻辑，全面兼容 MC 26.3 `LivingEntity#damageCooldownTime`：
  - `BallStickHelper.stickStrikeInner`：伤害前同步清零 `living.damageCooldownTime = 0`。
  - `BallStickDamageGuard.onIncomingDamage`：伤害前同步清零 `event.getEntity().damageCooldownTime = 0`。
  - `DripstoneShard`：判断 `living.damageCooldownTime > 0 || living.getInvulnerableTime() > 0`，并保存/清零/失败恢复 `damageCooldownTime`。
  - `PhantomIFrameTracker.hurtWithIndependentIFrames`：在 `try/finally` 前后同步保存/清零/恢复 `target.damageCooldownTime`。
- **测试**：`BallWisdomIFrameHoverTest` 新增 `mc263DamageCooldownContracts` 覆盖上述 4 处源码契约。

## 2.0.0.34 —— 修复 MC 26.3 无敌帧字段迁移导致【智慧】球壳环绕第 0 刻退出的致命问题（2026-12-24）

- **根因定位**：反编译 MC 26.3 `LivingEntity` 字节码确认，原版受伤无敌帧已从 `Entity#invulnerableTime` 迁移至 `LivingEntity#damageCooldownTime`（受伤时置 `20`，`> 10` 拦截伤害）；`Entity#getInvulnerableTime()` 受伤后恒为 `0`，导致 `BallWisdomHelper.tickOrbit` 在进入环绕的第 0 刻就误判无敌帧已结束、立刻退出环绕重击，`BallPhysicsCore.onHitEntity` 的 `targetWasInIFrame` 也恒为 `false`。
- **修复**：`BallWisdomHelper` 新增 `effectiveInvulnerableTicks(damageCooldownTime, entityInvulnerableTime)`、`invulnerableTicksOf(LivingEntity)` 与 `isInInvulnerableFrame(LivingEntity)`，统一取 `Math.max(entity.damageCooldownTime, entity.getInvulnerableTime())`；`BallPhysicsCore.onHitEntity` 改调 `BallWisdomHelper.isInInvulnerableFrame(iFrameCheck)`。
- **测试**：`BallWisdomIFrameHoverTest` 补充 `effectiveInvulnerableTicks` 与 `damageCooldownTime` 源码契约断言。

## 2.0.0.33 —— 【智慧】球壳环绕 3D 散开、丝滑步进与防擦地精修（2026-12-24）

- **平射叉积散开修复**：`BallWisdomHelper.computeOrbitAxis(rel, bounce, seed)` 在叉积退化或接近纯水平（`|cross.normalize().y| < 0.15`）时统一启用 `seed`（黄金角方位角 + 6.3°~18° 倾角 + 奇偶正反旋向）散开，并把最大轨道倾角从 25° 收紧到 18°（`MIN_ORBIT_AXIS_Y=cos(18°)`），彻底避免多球平射时挤在同一条擦地平面。
- **丝滑角步进与防擦地钳位**：新增 `ORBIT_MAX_THETA_PER_TICK=0.135π`（约 24.3°/刻）、`ORBIT_MIN_THETA_PER_TICK=0.18`（约 10.3°/刻），`computeOrbitNextPos` 新增 6 参重载支持 `minY` 底部安全高度钳位（保持 3D 球壳半径严格等于 2.0）；`tickOrbit` 传入 `target.getY() + 0.35D`，并在目标失效/死亡/卸载时同步清理 `clearOrbitStrikeReservation`。
- **环绕免除空气阻力**：`BallPhysicsCore.getAirDrag()` 对 `this.isWisdomOrbiting()` 返回 `1.0F`，消除原版 `applyInertia()` 的 `0.99` 减速导致的客户端/服务端位置偏移与微抖。
- **测试**：更新 `BallWisdomIFrameHoverTest`（18° 倾角、6 个不同 `seed` 的平射轴互不相同、丝滑角速度区间、`minY` 钳位恒定 2.0 半径、近距平滑扩张与新源码契约）。

## 2.0.0.32 —— 【智慧】多球环绕随机轮流突袭 + 3D 散开 + 防互撞（2026-12-24）

- **单目标随机轮流突袭**：`BallWisdomHelper` 新增 `ORBIT_STRIKE_RESERVATION_TICKS=10`、`WISDOM_ORBIT_MAX_TICKS=240`、`selectRandomOrbitStrikerIndex`、`isOrbitStrikerReservationActive` 与按维度隔离的 `ORBIT_STRIKE_RESERVATIONS`（WeakHashMap）预约表；`tickOrbit` 保留 2 格内其他目标转火为最优先，在目标无敌帧结束时从当前环绕该目标的候选球中随机仅派 1 颗 `launchOrbitStrike` 俯冲，其余继续留在 2 格球壳等待下一轮，突袭预约 10 刻内防止重复派球。
- **3D 立体散开**：`computeOrbitAxis` 新增 `seed` 三参重载（两参兼容委托 seed 0），共线退化时按实体 ID 生成倾角约 6°~25°、正反旋向交替的分散轴；`enterOrbit` 使用 `ball.getId()` 计算轴，避免多球同向齐射叠成一颗。
- **禁止环绕球互撞**：`BallPhysicsCore.canHitEntity` 对 `BallPhysicsCore` 分支增加 `this.isWisdomOrbiting() || otherBall.isWisdomOrbiting()` 直接屏蔽；`ballTickPost` 在环绕时跳过 `collideBallsTick()`；`collideWithNearbyBalls` 遍历其他球时跳过任一方处于环绕态的碰撞。
- **命中清理预约**：`onHitEntity` 在 `hurt == true` 且命中 `LivingEntity victim` 时调用 `BallWisdomHelper.clearOrbitStrikeReservation(serverLevel, victim.getUUID())`，让后续目标未被命中时不再被残留预约阻塞。
- **测试**：`BallWisdomIFrameHoverTest` 新增随机索引边界、预约有效期、三参轴分散/正反旋向与源码契约断言；全量 265 例通过。

## 2.0.0.31 —— 修复【智慧】半径 2 格球壳环绕未生效（2026-12-24）

- **智慧次数懒初始化**：`BallPhysicsCore` 新增 `ensureWisdomUsesInitialized()`，在 `rollTraitsOnce()`、`onHitEntity()` 伤害/环绕判定前及 `ballTickPost()` 初始化位置调用；修复首次直击时 `wisdomUsesLeft == -1` 导致 `shouldEnterOrbitAfterHit` 的“仍可追踪”判定恒为 false、无法进入环绕及影响发光倍率的问题。
- **环绕轴倾角钳制**：`BallWisdomHelper.computeOrbitAxis` 在叉积退化时直接返回竖直轴 `(0,1,0)`；并对一般轴把 `|y|` 钳制到 `MIN_ORBIT_AXIS_Y=cos(25°)` 以上，确保轨道平面相对水平面倾角 ≤25°、半径 2 格最低点仅低于目标中心约 0.845 格，杜绝钻地。
- **球壳步进平滑**：`computeOrbitNextPos` 增加径向平滑扩张（`curDist + max(speed, 0.85)` 渐进到半径，最多 1~2 步）并把单刻角步进钳制到 `0.12..0.24π`，保留原始弹开速度存储于 `wisdomOrbitSpeed`，修复无敌帧窗口内大折线/径向瞬移。
- **环绕方块保护与客户端同步**：新增同步字段 `DATA_WISDOM_ORBIT_TARGET_ID`（默认 -1）及 `get/setWisdomOrbitTargetEntityId`、`isWisdomOrbiting`，在 `clearWisdomOrbitState`/`enterOrbit`/`clearOrbit` 维护双端 ID；`shouldIgnoreOrbitCenterCollision` 同时匹配服务端 UUID 与客户端同步 ID；`onHit` BLOCK 分支在 `isSettled()` 之后保护环绕态（翻转环绕轴、安全退墙、清速后 `return`，不触发 bounceOff/扣耐久）；`canEnterSettledState()` 对环绕态返回 false；`ModEntities.BALL` 的 `updateInterval(10)` 改为 `2`。
- **测试**：更新 `BallWisdomIFrameHoverTest`（轴倾角 ≤25°、球壳 2.0 多步稳定、高速单步 ≤0.25π、近距 0.4 格 1~2 步扩张、源码契约）；全量 261 例通过。

## 2.0.0.30 —— 【智慧】升级为「半径 2 格 3D 球壳轨道环绕」机制（2026-12-24）

- **Config.wisdom**：新增 `orbitRadius`（默认 `2.0`，范围 0.5..8.0）与 `orbitSwitchRadius`（默认 `2.0`，范围 0.5..10.0）及 getter `wisdomOrbitRadius()` / `wisdomOrbitSwitchRadius()`。
- **BallPhysicsCore**：新增球壳环绕状态字段 `wisdomOrbitTargetId / wisdomOrbitSpeed / wisdomOrbitAxis / wisdomOrbitTicks / wisdomOrbitFreeReattack / pendingWisdomOrbitTarget / pendingWisdomOrbitFreeReattack`，在 `setSettled(true)` 与 `resetThrowTraitFlags()` 清零；新增 `clearEntityRehitCooldown(Entity)`；三处碰撞门由 2.0.0.29 的无敌帧拦截改为 `shouldIgnoreOrbitCenterCollision`（仅环绕态屏蔽环绕中心，非环绕态正常撞击原版无敌帧高伤叠加）。
- **命中结算**：`onHitEntity` 记录 `targetWasInIFrame`，发光目标倍率延后清零（仅 `hurt == true` 才清 `wisdomUsesLeft/wisdomTargetGlowing`，否则恢复 `wisdomHitMultiplier=1`），命中后按 `shouldEnterOrbitAfterHit` 登记环绕目标（`hurt` 且仍可追踪，或 `!hurt && iFrame` 免费再攻）；反弹路径在 `bounceBack()` 取得真实速度后调用 `enterOrbit`，`friendlyBounced` / 穿透继续 / 破碎分支清空 pending。
- **BallWisdomHelper**：撤除 2.0.0.29 在 `lockOnto` / `steerLockedTarget` 的无敌帧提前 return；新增 `shouldEnterOrbitAfterHit`、`shouldIgnoreOrbitCenterCollision`、`computeOrbitAxis`、`computeOrbitNextPos`、`enterOrbit`、`tickOrbit`、`clearOrbit`；环绕半径 2 格、保留弹开速度且无重力，2 格内近距转火（排除中心/主人/载具/无敌帧/冷却并检查遮挡），无敌帧结束退出环绕并清防粘连冷却后以不低于原速再次锁定攻击（免费再攻分支不额外扣次数）；`stillTracking` 纳入环绕目标。
- **测试与配置**：`BallWisdomIFrameHoverTest` 更新为 2.0.0.30（纯函数分支、球壳半径与步进、源码契约）；全量 261 例通过。测试客户端 TOML 本版无新增配置项需同步。

## 2.0.0.29 —— 优化【智慧】：锁定目标处于无敌帧时保持无重力惯性漂浮、免碰撞伤害（2026-12-24）

- `BallWisdomHelper` 新增纯函数 `isInInvulnerableFrame(int)`（`invulnerableTime > 10`）与 `shouldBlockHitOnLockedIFrame(hasWisdom, isLockedTarget, targetInIFrame, isPhantomReplay)`，以及实体判定 `shouldIgnoreLockedIFrameCollision(ball, target)`（仅带【智慧】、锁定同一目标、目标处于无敌帧且非虚影回放时生效）。
- `BallPhysicsCore` 在 `canHitEntity`、`onHit`（实体碰撞）、`onHitEntity` 三处碰撞入口接入该护栏：无敌帧期间碰撞零伤害、不反弹、不扣耐久、不消耗发光倍率、不解除锁定。
- `lockOnto`：完成锁定记录与成就后，若目标处于无敌帧且非虚影回放，仅开启并保持 `setNoGravity(true)` 后直接 return，不清零/不改速度；`steerLockedTarget`：通过全部存活/加载/视线/超时校验后、转向计算前插入同样的无敌帧分支，仅 `setNoGravity(true)`、`wisdomNoTargetTicks=0`、`wisdomHitGrace=max(...,2)` 后 return，保持无重力惯性漂浮；无敌帧结束后恢复原有制导。转向时若球心与目标胸口 `aim` 几乎重合（`direction.lengthSqr() <= 1e-6`），用兜底单位方向 `(0,-1,0) * speed` 并 `needsSync=true` 确保立刻恢复命中。
- 新建 `BallWisdomIFrameHoverTest`：覆盖无敌帧阈值 11..20/0..10、`shouldBlockHitOnLockedIFrame` 全分支，以及三处碰撞入口、`lockOnto`/`steerLockedTarget` 无敌帧分支无 `Vec3.ZERO` 的源码契约；全量 258 例通过。

## 2.0.0.28 —— 修复联装/空爆球筒发射回响球丢失本体 + 空爆与尖啸协同 + 退墙 bug 修复（2026-12-24）

- **强加载票据与配额**：`BallPhysicsCore` 强加载票据申请改为 `this.returnToOwner && !this.multishotSide`，禁止多重射击/空爆的侧翼分身抢占玩家配额；`Config` 默认 `maxForcedChunksPerPlayer=12`、`maxForcedChunksPerLevel=64`。
- **尖啸射线模拟距离护栏**：`BallExtraTraits.clipToLoadedOnly` 沿途优先要求 `level.isPositionEntityTicking(p)`，起始 16 格内退回 `level.isLoaded(p)` 防误截，避免回响球尖啸把本体送入边缘休眠区块导致丢失。
- **空爆与【尖啸】/【忠诚】协同**：常规空气爆检测增加 `!homingBack && !shriekDone` 防回归途中误爆；`ballTickPre` 尖啸门禁增加 `!airburstSilenced`；尖啸算完 `shriekDone=true` 后若仍处于 `airburstArmed` 且未沉默/未移除/未粘附则立即在落点调用 `triggerAirburst`；`triggerAirburst` 非销毁分支清理 `homingBack=false`、`noPhysics=false`、`setNoGravity(false)`，保留扣除 20 耐久后的剩余耐久供【忠诚】/【空气动力球】沉默本体正常回收。
- **分身回响球粒子降载**：`shriekSegment` 对 `isMultishotSide` 球将 SONIC_BOOM 粒子间隔放宽为每约 2.5 格一颗；`shriekBurst` 新增 `lightweight` 重载，分身球 `points=8`、普通球保持 24；伤害/击飞/效果逻辑不变。
- **退墙修复**：`resolveSafeContactPos` 去掉 `noCollision` 的错误取反，改为返回第一个真正无碰撞的安全候选点。
- **测试与配置**：`BallTubeTest` 新增 2.0.0.28 源码防线断言；全量 255 例通过；同步更新测试客户端 `rotation_craft-startup.toml` 的 `maxForcedChunksPerPlayer=12`、`maxForcedChunksPerLevel=64`。

## 2.0.0.27 —— 空爆延时改为 1 秒 + 同步测试客户端旧配置（2026-12-24）

- `Config.ball_tube.airburstFuseTicks` 默认值由 `80`（4 秒）改为 `20`（1 秒）；`BallTubeTest` 增加默认值 20 的源码断言，并确认 `spreadDegrees` 默认 `10.0D`。
- 同步测试客户端旧配置 `D:\Minecraft\.minecraft\versions\26.3-NeoForge测试\config\rotation_craft-startup.toml`：`spreadDegrees = 15.0 → 10.0`、`airburstFuseTicks = 80 → 20`，防止 NeoForge 保留旧值覆盖新默认值。
- 全量 254 例测试通过。

## 2.0.0.26 —— 空爆子球初速调整为 1 倍基础初速（2026-12-24）

- `Config.ball_tube` 新增 `airburstChildVelocityMultiplier`（double，默认 `1.0`，范围 `0.1..20.0`，注释「空爆子球相对球基础物理初速的倍率」）及 getter `airburstChildVelocityMultiplier()`。
- `BallTubeItem`：母球出膛速度保持 `物理初速 × ballTubeVelocityMultiplier(3.0) × 极速倍率`；空爆子球 `armAirburst` 的重发射初速改为独立按 `profile.physicalVelocity() × airburstChildVelocityMultiplier(1.0) × swiftnessMul` 计算，不再沿用母球的 3 倍初速。
- `BallTubeTest` 补充断言：Config 存在该配置项且默认 `1.0D`；`BallTubeItem` 使用 `Config.airburstChildVelocityMultiplier()` 传入 `armAirburst(ball.getToughness(), airburstChildSpeed)` 且母球仍用 `Config.ballTubeVelocityMultiplier()`；全量 254 例通过。

## 2.0.0.25 —— 移除十一联装、偏转角改回 10°、修复联装配方拴绳漏判 + 新增「空爆球筒」系列（1/3/5/7/9 联装）（2026-12-24）

- **部分 A**：移除 `ball_tube_11` 的物品注册、物品/模型/配方 JSON、附魔标签、创造页与中英文本地化（对应 png 已由美术侧删除）；`Config.ball_tube.spreadDegrees` 默认改回 `10.0`；`BallTubeUpgradeRecipe` 修复 3×2 中 5 号拴绳格 `ry==0&&rx==1` 被误判为空导致联装无法匹配的 bug，并新增 `side` 字段（Codec/StreamCodec）复用同一序列化器支持普通/空爆两套联装配方；现有 4 份普通联装 JSON 补 `"side":"rotation_craft:ball_tube"`；JEI 扩展改为按 `side()/center()/result()` 动态渲染。
- **空爆球筒**：新增 5 件物品 `airburst_ball_tube / _3 / _5 / _7 / _9`（`new BallTubeItem(props..., barrels, true)`，不可堆叠、800 耐久、铁锭修复、UseEffects 免减速），`BATTLE` 创造页按 1/3/5/7/9 展示；`Config.ball_tube` 新增 `airburstChargeCapMultiplier=4`、`airburstChargeCostMultiplier=20`、`airburstFuseTicks=80`、`airburstProximityRadius=3.0`、`airburstToughnessCost=20`。
- **空爆逻辑**：`BallTubeItem` 扩展 `airburst` 字段/三参构造/isAirburst；装药上限 `base*4`（1/3/5/7/9 默认 4096/12288/20480/28672/36864）、单球消耗 `×20` 且仍吃【轻盈】；Tooltip 保持单行装药；空爆球筒生成 `BallPhysicsCore`（含多重射击侧翼球）时调用 `armAirburst(ball.getToughness(), baseSpeed)`（baseSpeed = 物理初速×3×极速），普通球筒不调用。`BallTubeLogic` 新增正二十面体 20 面心单位方向（8 立方顶点 + 12 矩形方向、中心对称）、`AirburstPlan`、`computeAirburstPlan`、`pickAirburstDirections`、`maxCharge`/4 参 `ballWeightCost`。
- **母球空爆机制（BallPhysicsCore）**：持久化字段 `rc_airburst_{armed,silenced,ticks,init_tough,speed}`；`armAirburst`；服务端 tick 引信计数（80 刻）与 3 格近炸扫描（排除主人/旁观/死亡）触发 `triggerAirburst`：按计划生成 1~20 颗 `BallProjectile` 分身子球（`setMultishotSide(true)`、不二次空爆、耐久≤初始、继承伤害/重量/弹性/强弩倍率/穿透/弩源、沿 20 面心方向以 3 倍初速 `shoot` 并加入世界），播放 `BALL_AIRBURST` 音效；永久坚固母球不扣耐久，普通母球扣 20 点（余 0 则 `discard()` 静默销毁，否则清速准备下落进入静止）；`airburstSilenced` 母球在 `canHitEntity`/`onHitEntity`/`onHit`/`consumeDurability`/`burst` 全线拦截（方块碰撞归零速度、不结算伤害/词条/掉落）。
- **资源**：`ModSounds.BALL_AIRBURST` + sounds.json `ball_airburst`（4 条 explode 音量 0.2）；空爆单管 shaped 配方（`I I / ICI / IDI`，C=iron_chain、D=dispenser）与 4 份 airburst 联装升级配方（side=airburst_ball_tube）；3 份附魔标签覆盖普通5件+空爆5件并清除 11 联装；20 份物品/模型 JSON；zh_cn/en_us 增加 5 个空爆名称与 `ball_airburst` 字幕；未改动任何 PNG。
- **测试**：`BallTubeTest` 更新为 10° 角度期望、断言 `ball_tube_11` 彻底清除、验证 `side/center/result` 配方与 5 号拴绳槽修复、空爆 4× 上限/20× 消耗（含轻盈）、正二十面体 20 方向、`computeAirburstPlan` 全分支、`pickAirburstDirections` 无放回，以及 10 贴图/20 模型/10 配方/音效/标签/本地化资源完整性；全量 254 例通过。

## 2.0.0.24 —— 头皮屑收尾清理 + 新武器系列「球筒」与「x 联装球筒（3/5/7/9/11）」（2026-12-24）

- **部分 A 头皮屑收尾**：`BallPhysicsCore.canHitEntity` 对球目标同时跳过 `isDandruffSpraying() || isStickActive()`；彻底移除死字段 `dandruffStickEndTick` 与全部引用，`tryAnchorStickSmoke` 仅保留 `shouldLaunchStickSmoke(dandruffStickStacks, isDandruffSpraying, isPhantomReplay)` 主路径（不满足直接 false）；`BallExtraTraits.shriek` 路径扫描同时过滤正在喷烟/正在粘附的球；`BallStickHelper.stickStrikeInner` 唤魔窃取成功时按 `FLAG_DANDRUFF` 释放攒层并 `startStickSpray` 一次性喷烟；`BasaltSmokeManager` 删除已无调用的 `onStick`、`shouldAnchorStickSmoke`、`syncEmitterPos`，`sprayCountForBurst` 注释修正为最多 120；基础烟幕半径 7~11 保持正常随机。
- **部分 B 球筒系列**：`ModComponents` 新增 `ball_tube_charge`（Codec.INT + VAR_INT）；`ModItems` 注册 `ball_tube / _3 / _5 / _7 / _9 / _11`（均 `stacksTo(1).durability(800).enchantable(1).repairable(IRON_INGOT)`，显式 `UseEffects(true,true,1.0)` 免拉弓减速）；`ModCreativeTabs.BATTLE` 按 1/3/5/7/9/11 展示；`Config` 新增 `ball_tube` 节（chargePerGunpowder=64、maxChargePerBarrel=1024、velocityMultiplier=3.0、cooldownTicks=10、spreadDegrees=15）。
- **BallTubeLogic**（纯逻辑）：火药一次灌满（缺口向上取整）、轻盈重量消耗、15° 中心优先/偶数右偏/多重射击最外侧±不重叠角度表、绕 up 右手旋转 3D 方向（正交化保证任意俯仰精确夹角）、CD 乘算下限 1、联装加权平均耐久。
- **BallTubeItem**：背包火药右键一次灌满 + `BUNDLE_INSERT` 音效（满药拦截）；单行装药 tooltip；右键即射（无上膛）：生存逐颗按重量校验装药，从副手球/球堆与收纳袋选中弹药补齐（不足即停、不白扣弹），写回装药、扣 1 耐久（走 `hurtAndBreak` 吃耐久附魔）、播放 `ModSounds.BALL_TUBE_FIRE`、施加乘算冷却与统计；创造不耗球/药/耐久齐射 `barrels` 颗；出膛位置前推 0.15，多重射击追加最外侧 2 颗 `isMultishotSide=true` 分身球（以第 1 颗真球副本为模板，发成就/不回收/落定碎/正常词条）；初速 = 球物理初速 × 3 × 极速，多发射击分身正确的强弩倍率不重复乘；【诸葛连弩】时 `startUsingItem` + `onUseTick` 冷却结束自动连发，弹药/火药耗尽 stopUsingItem。
- **联动**：`BallAmmo` 新增 5 参 `createProjectile(..., forceMultishotSide)`（4 参委托 `claimSideProjectile()` 零破坏）；`BallAmmoAutoLoader` 新增 `isBallLauncher` 放行球筒自动供弹与切走回收（`CrossbowItem.isCharged` 仅弩判定，LivingGetProjectileEvent 仅弩）；`BallPouchHud` 识别球筒显示弹药 HUD。
- **资源**：`ModSounds.BALL_TUBE_FIRE` + sounds.json 4 条 explode 音量 0.2；单管 shaped 配方 + 5 份 `BallTubeUpgradeRecipe` 自定义升级配方（3×2 摆法、耐久加权均值、装药求和封顶、复制中心附魔/修理成本）+ JEI `ICraftingCategoryExtension` 展示；`enchantable/crossbow`（新建）、`durability`、`vanishing` 全 6 件；12 份物品/模型 JSON；zh_cn/en_us 全部名称、tooltip、字幕；未改动任何 PNG。
- **测试**：新建 `BallTubeTest` 覆盖灌装/重量/角度/3D旋转/CD/耐久/资源标签完整性；`NetherSmokeAndGlowTest` 清理旧断言并加 2.0.0.24 部分 A 防线校验；全量 251 例通过。

## 2.0.0.23 —— 根治 super.tick() 触发 beginStick 后同刻掉进 ballTickPost() 误判落定截胡【粘附】（2026-12-24）

- **P0 根因修复**：`BallPhysicsCore.tick()` 在 `super.tick()` 后立即检查 `BasaltSmokeManager.shouldSkipPostTick(stickActive, isDandruffSpraying, isRemoved)`，任一为真即 return，不再让同刻刚 `beginStick()` 清零速度的球被 `ballTickPost()` 误判落定截胡；尖啸 `shriekExtraSteps` 多步循环同样在循环头与每次 `super.tick()` 后加拦截；`ballTickPost()` 入口再双保险拦截。
- **同类防线补齐**：`enterSettledState` 顶部 `if (this.stickActive) return;`；`tickNoGravityStall` 的 `hovering` 补 `&& !this.stickActive && !this.isDandruffSpraying()`；`collideWithNearbyBalls` 入口跳过 `stickActive`、遍历跳过 `other.isStickActive()`（与既有喷烟保护并列）；`BallExtraTraits.shriek` 路径实体扫描过滤正在喷烟球与同射手 5 刻内齐射球（`sameVolleyGraceBlocksHit`），防尖啸+粘附多重射击出膛即粘兄弟球。
- **BasaltSmokeManager**：新增纯函数 `shouldSkipPostTick`；`startStickSpray` 重排为先用 `SmokeCloud` + 循环 `applyStickBoost` 算出最终增强半径/强度，再播音效、执行云团上限淘汰、以最终大半径 `deflectCloud` 推旧云并发 `BasaltSmokePushPayload`，最后加入列表。
- **测试**：`NetherSmokeAndGlowTest` 新增 `skipPostTickAndP0Defenses`（8 种组合真值表、三处 shouldSkipPostTick 防线、enterSettled/悬空/碰撞/尖啸扫描源码校验、startStickSpray 顺序校验）；全量 243 例通过。

## 2.0.0.22 —— 修复多重射击齐射内讧导致烟幕大小不一 + 彻底拆清【粘附】→【头皮屑】两段式（2026-12-24）

- **齐射保护**：`ProjectileDamageLogic` 新增 `SAME_VOLLEY_GRACE_TICKS=5` 与 `sameVolleyGraceBlocksHit(selfTickCount, otherTickCount, sameOwner)`；同射手刚出膛齐射球前 5 刻互免碰撞/粘附，异射手/超时正常运行；`BallPhysicsCore.canHitEntity` 与 `collideWithNearbyBalls` 均接入该保护，并禁止命中/碰撞正在 `isDandruffSpraying()` 的球（自身喷射时 `collideWithNearbyBalls` 直接返回）。
- **两段式拆分**：`BallStickHelper.stickStrikeInner` 的【头皮屑】分支改为纯攒层 `ball.dandruffTriggered=true; ball.dandruffStickStacks++;`（不再提前 `onStick` 开喷）；`BallPhysicsCore` 新增 `dandruffStickStacks` 字段并在重置/喷射结束清零；`tryAnchorStickSmoke` 优先检查 `BasaltSmokeManager.shouldLaunchStickSmoke`，粘附彻底结束后以攒层数调用 `startStickSpray` 一次性从锚点喷满 5 秒，再置喷射态/锚点/结束刻并按需 pendingBurst；保留外部 `dandruffStickEndTick` 兜底兼容。
- **BasaltSmokeManager**：新增 `shouldLaunchStickSmoke(stickStacks, alreadySpraying, phantomReplay)` 与 `startStickSpray(level, anchorPos, owner, sourceBallId, stacks)`（按 stacks 循环 `applyStickBoost`）；`onStick` 等既有签名保留。
- **onHit 兜底**：`onHit` 顶部喷射早退后立即 `rollTraitsOnce()`（服务端），确保贴脸或第 0 刻碰撞时 `stickTriggered`/`FIRED_TRAITS` 已就绪。
- **测试**：`NetherSmokeAndGlowTest` 新增 `sameVolleyGraceAndStickStacks`（齐射 5 刻边界、异射手、shouldLaunchStickSmoke 各分支、源码接线）并更新旧 onStick 断言；全量 242 例通过。

## 2.0.0.21 —— 统一【粘附】+【头皮屑】触发顺序（方案 A）（2026-12-23）

- **方案 A 顺序**：首次碰撞先进入【粘附】（0.5 秒等待 → 逐刻判定并叠加烟幕），记录云团权威 `sprayEndTick` 到 `dandruffStickEndTick`；粘附结束（次数用完/目标消失/耐久耗尽）时若本趟叠过烟且未到期，球就地锚定（零速度、无重力、不可拾取、同步云团原点）把剩余烟幕喷完；喷完若需破碎（耐久耗尽/多重射击子球/`shatterOnSettle`）再真正 `burst()`，否则粘附沉默球轻弹恢复重力落地；0.5 秒等待内目标消失则 `stickSilenced=true`，此后 `enterSettledState`/`burst` 的普通【头皮屑】4 参判定恒 false 不再复活触发。
- **BasaltSmokeManager**：`shouldStartDandruffSpray` 保留 3 参并委托新增 4 参（含 `stickSilenced`）；新增 `shouldAnchorStickSmoke`、`shouldDetachAfterSpray`、`syncEmitterPos`；`onStick` 改为返回 `SmokeCloud`。
- **BallStickHelper**：从 `detachFromStick` 抽出 `finishStickForSmokeAnchor` 与 `applyStickDetachImpulse`；`detachFromStick` 顶部优先 `tryAnchorStickSmoke`；`stickTick` 扣耐久后增加 `ball.isDandruffSpraying()` 早退；`stickStrikeInner` 头皮屑分支记录 `max(dandruffStickEndTick, cloud.sprayEndTick)`；保留荧光/透镜/养育/尖啸/熔融等其余粘附词条。
- **BallPhysicsCore**：新增 `dandruffStickEndTick` 字段与复位；新增 `tryAnchorStickSmoke(level, forceBurst)`（含 `pendingBurst = forceBurst || multishotSide || shatterOnSettle`、同步发射原点）；喷射到期分支按 `shouldDetachAfterSpray` 轻弹或进入静止；`enterSettledState` 与 `burst` 改用 4 参并加粘附锚定拦截。
- **测试**：`NetherSmokeAndGlowTest` 新增 `stickSmokeOrderingAndSilenceGate`（4 参沉默拦截、3 参委托、锚定/脱离纯逻辑、源码接线校验）；全量 241 例通过。

## 2.0.0.20 —— 根治【头皮屑】粒子上限失效、原版 12288 拒收幽灵泄漏与多球并发哑火（2026-12-23）

- **三层根因**：MC 26.3 `ParticleGroup` 在 SINGLE_QUADS 队列 12288 起按平方概率静默拒收新粒子且不调用 `remove()`；被拒收/被 `clearParticles()` 清掉的粒子永久滞留 `ACTIVE_PARTICLES` 形成幽灵泄漏并反顶活粒子；2.0.0.19 放行多重射击后 3~9 球并发叠加原版粒子更易冲破 12288。
- **服务端层（BasaltSmokeManager）**：新增 `MAX_BURST_PARTICLES_PER_TICK=240`、`MIN_BURST_PARTICLES_PER_CLOUD=12`；`sprayCountForBurst` 精简为 `clamp(round(radius*5.0*intensityScale),32,120)`（半径 9/强度 1 每 2 刻 45 颗，50 波 2250 颗）；新增纯函数 `scaleBurstCounts(demands,tickBudget,minPerCloud)`；`onServerTick` 先收集本刻满足 `now <= sprayEndTick && (now-sprayStartTick)%2==0` 的云团与需求，统一预算公平分配后发送 S2C 包，保证多球并发每团有烟且单刻总量受控；新增 `isStaleClientParticle` 心跳判定。
- **客户端层（BasaltAshParticle）**：`MAX_ACTIVE_PARTICLES=6000`（距原版 12288 保留 6288+ 余量）、`MAX_SPAWN_PER_CLIENT_TICK=360`；新增 `spawnClientTick/lastTickClientTick/tickedOnce` 心跳字段与 `pruneStaleParticles`（2 刻未 tick 判拒收幽灵、3 刻停滞判残留，暂停 nowTick 不增不误杀，回收时置 `removed=true` 并移出集合）；`spawnBurst` 先清理幽灵、按客户端刻限流 360，逐粒子 FIFO 淘汰最老粒子；保持 0.28~0.44 尺寸、4 帧贴图、随机旋转、lifetime 2400、虚空清理、末 20 刻淡出与推开逻辑不变。
- **测试**：`NetherSmokeAndGlowTest` 新增 `burstBudgetScaleAndStaleHeartbeat`（scaleBurstCounts 空/负/单球/3球零削减/9球比例/32球保底与总量、isStaleClientParticle 各分支含暂停、常量源码校验）并同步旧数值断言；全量 240 例通过。

## 2.0.0.19 —— 修复多重射击子球无法触发【头皮屑】与【唤魔】（2026-12-23）

- **【头皮屑】放行多重射击子球**：`BallPhysicsCore.burst()` 破碎前拦截条件移除 `&& !this.multishotSide`（保留 `&& !this.isPhantomReplay()`），多重射击射出的玄武岩/含头皮屑组合子球同样先锚定原地喷满 5 秒烟幕再碎裂；喷射期不可拾取、破碎时 `!this.multishotSide` 仍阻止掉材料与变形，零刷球漏洞。
- **【唤魔】放行多重射击子球**：`BallPhysicsCore` 命中窃取附魔条件与 `BallStickHelper` 粘附判定均移除 `multishotSide` 限制（保留 phantom 拦截）；新增纯逻辑 `BallEvocation.canAttemptEvocation(hasEvocation, multishotSide, phantomReplay)` 并接入两处调用，多项测试可验证。
- **其余下界新球**：狱火、下界合金【远古】、荧石【照明】+【荧光】本就不拦截 multishotSide，核查确认保持现状。
- **测试**：`NetherSmokeAndGlowTest` 新增 `multishotAllowsDandruffAndEvocation`（多发射击放行/虚影回放拦截的纯逻辑与源码条件校验）；全量 239 例通过。

## 2.0.0.18 —— 【头皮屑】精简单球喷烟量 + FIFO 淘汰防新球哑火（2026-12-23）

- **精简单波喷射量**：`BasaltSmokeManager` 新增纯函数 `sprayCountForBurst(radius, intensityScale) = clamp(round(max(0,radius)*7.5*max(0,intensityScale)), 48, 180)`；`onServerTick` 改为每 2 刻发 1 波（`(now - cloud.sprayStartTick) % 2 == 0`），普通半径 7~11 每波 52~82 颗，粘附增幅后视觉更猛且单波封顶 180，避免单球瞬间占满粒子池导致新球哑火。
- **FIFO 淘汰**：`BasaltAshParticle.ACTIVE_PARTICLES` 由 IdentityHashMap 集合改为 `LinkedHashSet`（严格插入顺序、add/remove/队头淘汰 O(1)）；`MAX_ACTIVE_PARTICLES` 设为 10000；`spawnBurst` 达上限时 `while (size >= MAX) ACTIVE_PARTICLES.iterator().next().remove()` 淘汰最老粒子，保证新球 100% 流畅喷烟；尺寸微调为 `0.28F + random*0.16F`（0.28~0.44 格）。
- **测试**：`NetherSmokeAndGlowTest` 新增 `sprayCountPerWaveSimplifiedAndFifo`（半径9/强度1→68 在 60~75 且 50 波远低于 10000、增幅更高且封顶 180、下限 48、LinkedHashSet/FIFO/0.28 尺寸/每 2 刻发包源码校验）并更新旧断言；全量 238 例通过。

## 2.0.0.17 —— 【头皮屑】修复粒子半空消失（落地再消 + 防原版队列驱逐）（2026-12-23）

- **粒子寿命与淡出**：`BasaltAshParticle` 寿命由 300 刻提升至 2400 刻（2 分钟安全兜底），任何高度（含粘附 32 格大烟幕）都能完整落到地面；阶段二增加虚空防泄漏 `if (y < level.getMinY() - 8) remove()`；移除半空 `progress > 0.85F` 淡出，改为仅寿命最后 20 刻（`age > lifetime - 20`）线性淡出。
- **防粒子池驱逐**：`MAX_ACTIVE_PARTICLES` 提升为 12000；`spawnBurst` 达上限改为硬拦截 `break`，不再概率降采样，避免冲破 MC 原版 16384 粒子池把半空老粒子挤掉。
- **服务端烟幕尾时长**：`BasaltSmokeManager` 新增纯函数 `tailTicksForRadius(radius) = min(2400, max(400, ceil(radius*2/FALL_PER_TICK)+60))`；`SmokeCloud` 构造、`applyStickBoost`、`deflectCloud`（半径增大时）统一使用 `sprayEndTick + tailTicksForRadius(radius)` 更新 `expireTick`，遮挡轮廓陪伴最上方粒子降落到底。
- **测试**：`NetherSmokeAndGlowTest` 新增 `tailTicksForRadiusMatchesRadius`（11 半径≥660、32 半径在 1920~2400、0/-5→400、超大→2400，粒子寿命/上限/虚空/末 20 刻淡出/硬拦截源码校验）并更新旧断言；全量 237 例通过。

## 2.0.0.16 —— 修复【粘附】对【头皮屑】增幅未生效 + 粒子尺寸回调（2026-12-23）

- **粘附增幅修复**：`BasaltSmokeManager.MAX_CLOUD_RADIUS` 放宽至 `32.0D`，新增 `STICK_RADIUS_STEP=2.5D`、`STICK_INTENSITY_STEP=0.30D`、`MAX_INTENSITY_SCALE=2.5D`；`SmokeCloud` 新增 `intensityScale=1.0D`，`emitterPos` 去掉 final（仅 `onStick` 跟随粘附球位置更新，`deflectCloud` 新烟推旧烟仍严禁修改）；新增 `applyStickBoost(cloud, ballPos, now, sprayTicks)`，同步扩半径/强度并更新 emitterPos/cloudCenter/sprayEndTick/topY/expireTick/lastTick；`onStick` 已有同源活跃云团直接增幅，首次粘附 `startSpray` 后紧接再 `applyStickBoost` 一次；喷射计数改为 `clamp(round(radius*26*intensityScale), 180, 520)`，使增幅可见。
- **粒子尺寸回调**：`BasaltAshParticle` 尺寸从 `0.48~0.84` 回调为 `0.26F + random*0.16F`（0.26~0.42 格），保留 4 帧不规则贴图、随机初始旋转、Y 极轴等面积均匀采样与 1.5 秒/格缓降。
- **测试**：`NetherSmokeAndGlowTest` 新增 `stickBoostAccumulatesToCap`（首次粘附 +2.5 半径/+0.30 强度并同步发射原点、连续 50 次累加至 32/2.5 封顶、`deflectCloud` 不改 emitterPos/sprayEndTick/topY）；全量 236 例通过。

## 2.0.0.15 —— 【头皮屑】4 帧不规则火山灰烟雾贴图 + 消除水平过密带（2026-12-23）

- **4 帧贴图切换**：`particles/basalt_ash.json` 改为 `rotation_craft:basalt_ash_0..3`（设计侧新绘 4 张 16×16 不规则烟絮，旧 basalt_ash.png 已删）；生成粒子随机 `sprites.get(random.nextInt(4), 3)`；构造时赋予随机初始旋转 `roll = oRoll = random*2π`，消除视觉重复规律。
- **消除水平过密带**：阶段一撞到地面或实心方块立即终止喷射（`spraying=false` 且速度全部归零），随后进入阶段二缓降/落地消失，不再贴地水平滑行堆积；`spawnBurst` 改以 Y 为极轴的标准等面积三维球面采样（`dy ∈ [-1,1]`、`horiz=sqrt(1-dy²)`、`dx=horiz cosθ`、`dz=horiz sinθ`），`targetDist=radius*random^0.42`，上/下/侧面/内部均匀饱满。
- **密度微调**：`BasaltSmokeManager` 每刻计数改为 `Mth.clamp(round(radius*26), 180, 300)`。
- **测试**：`NetherSmokeAndGlowTest` 新增 `fourFrameTextureAndUniformSphere`（4 帧全部存在且无 generic_0/big_smoke、Y 极轴采样 20 万样本上下半球/赤道带/高纬带比例均衡、源码旋转/采样/撞地终止/密度断言）并更新旧断言；全量 235 例通过。

## 2.0.0.14 —— 【头皮屑】粒子边长×3 + 恢复完整球体喷射 + 消除推开球壳感（2026-12-23）

- **粒子边长×3**：`BasaltAshParticle` 尺寸改为 `0.48F + random*0.36F`（0.48~0.84 格），仍用纯 `minecraft:generic_0` 与原版银灰白雪配色。
- **恢复完整 3D 球体喷射**：`spawnBurst` 移除贴地 `dy<0` 折返逻辑/`nearGround` 检测；阶段一向下粒子碰到地面或竖直受阻时仅 `yd=0` 保留水平速度贴地扩散（水平受阻分量归零），不再提前切阶段二，直至速度衰减完毕或喷满 18 刻后转入 1.5 秒/格缓降。
- **消除推开球壳感**：`BasaltSmokeManager.onServerTick` 删除前 20 刻每 5 刻重复发送 `BasaltSmokePushPayload`，仅保留 `startSpray` 新建烟幕时 1 次推开包；新增纯函数 `softPushShift(dist, affectRadius, baseRand01)`（近处 1.5~3.7 格、远处 0.3~1.0 格、半径外 0，falloff 下限 0.15）；`BasaltAshParticle.pushParticles` 对 `age>=6` 旧粒子按 `shift` 用 `sprayInitialSpeed(shift, DRAG)` 赋初速并切入阶段一，方向在径向归一化基础上叠加 3D ±0.28 随机湍流后重新归一化，不瞬移/不重置寿命。
- **测试**：`NetherSmokeAndGlowTest` 新增 `softPushShiftNoShell`（近多远少、半径外 0、随机钳制、非递增、内圈最小推力>外圈最大推力、源码无 nearGround/sinceStart 校验）并更新旧断言；全量 234 例通过。

## 2.0.0.13 —— 【头皮屑】纯放大火山灰粒子填满区域 + 下降速度改 1.5 秒/格（2026-12-23）

- **粒子贴图回归纯单帧**：`particles/basalt_ash.json` 仅保留 `"minecraft:generic_0"`（移除 big_smoke_0/3/6/9）。
- **纯放大火山灰粒子**：`BasaltAshParticle` 100% 使用 `sprites.first()`；尺寸 `0.16F + random*0.12F`（0.16~0.28 格）；颜色恢复原版玄武岩三角洲银灰雪系（80% `0xB8B0C0~0xDCD7E2`、20% `0x8A8490~0xA29BA8`）；`baseAlpha=0.88~1.0`；保留贴地折返、球心高速喷射、O(1) 活粒子集合、9500 软上限与新球风源放射推开旧粒子逻辑。
- **下降速度双端 1.5 秒/格**：`BasaltSmokeManager.FALL_PER_TICK` 改为 `public static final double = 1.0D / 30.0D`；`BasaltAshParticle` 阶段二 `yd = -1.0D/30.0D`，撞地检测阈值改为 `Math.abs(y-y0) < 1.0D/60.0D`。
- **喷射量**：`BasaltSmokeManager` 每刻喷射计数改为 `Mth.clamp(round(radius*22), 160, 260)`。
- **测试**：`NetherSmokeAndGlowTest` 新增 `smokePureAshAndFallSpeed`（json 仅 generic_0 且不含 big_smoke、FALL_PER_TICK 精确 1/30、粒子源码尺寸/颜色/速度校验）并更新旧 big_smoke 断言；全量 233 例通过。

## 2.0.0.12 —— 【头皮屑】浓烟幕视觉升级 + 彻底解耦喷射原点与空气粒子推开（2026-12-23）

- **烟幕状态解耦**：`SmokeCloud` 拆分固定 `emitterPos`（喷射原点，绝不被新球移动/重置/打断）、`cloudCenter`（遮挡判定中心）、`sprayStartTick`；`startSpray` 对新旧重叠旧烟仅调用 `deflectCloud` 轻推 `cloudCenter` 并小幅扩大 `radius`（上限 24），绝不改 `emitterPos`/`sprayEndTick`/`topY`；`DeflectCloud` 为纯逻辑供单测。
- **风源与脉冲**：推开包改为 `BasaltSmokePushPayload(freshPos, 0,0,0, fresh.radius+4)` 以新球喷射点为风源；新球喷射前 20 刻内每 5 刻额外发轻推脉冲；喷射包一律从 `emitterPos` 发射，密度提升为 `clamp(round(radius*18),130,220)`。
- **浓烟幕双层粒子**：`basalt_ash.json` 改为 5 帧组合（`generic_0` + `big_smoke_0/3/6/9`）；`BasaltAshParticle` 65% 浓密柔雾团（`big_smoke_*`，0.48~0.82 格，`0x9C95A6~0xC6BECF`，baseAlpha 0.56~0.78）、35% 细腻火山灰雪花（`generic_0`，0.08~0.14 格，`0xD0C8D8~0xECE6F2`，baseAlpha 0.90~1.0）；阶段二严格 `yd=-1/60` 摇曳缓降、落地即消、寿命 300、末 15% 基于 baseAlpha 淡出；`spawnBurst` 贴地检测（下方 0.6 格非空气时把向下 dy 折返压平重归一化）。
- **性能与推开**：`ACTIVE_PARTICLES` 改 `Collections.newSetFromMap(new IdentityHashMap<>())`；活粒子软上限 `9500`（超限按比例跳过）；`pushParticles` 以新球风源为原点、跳过 `age<6` 粒子、对半径内旧粒子沿径向施加约 3~5.5 格漂移的脉冲并短暂回阶段一（不瞬移/不重置寿命）。
- **测试**：`NetherSmokeAndGlowTest` 新增 `smokeDeflectPreservesEmitter`（emitterPos/sprayEndTick/topY 不变、仅 cloudCenter/radius 变化、贴图 generic_0+big_smoke、粒子性能护栏源码校验）；全量 232 例通过。

## 2.0.0.11 —— 【头皮屑】火山灰烟幕粒子与喷射动力学全面重做（2026-12-23）

- **贴图改原版火山灰**：`particles/basalt_ash.json` 改为 `"minecraft:generic_0"`（与原版 white_ash/ash 一致），不再使用旧 mod 贴图（本次未改任何 png）。
- **轻量 S2C 网络包**：新增 `network/BasaltSmokeSprayPayload`（x,y,z,radius,count）与 `network/BasaltSmokePushPayload`（旧中心→推动向量+affectRadius），在 `ModNetwork` 注册 `playToClient`；客户端处理经 `client/BasaltSmokeClientBridge`（`@OnlyIn(Dist.CLIENT)`）隔离，专用服务端零客户端类加载。
- **粒子外观与动力学重做**：`BasaltAshParticle` 尺寸 `0.055~0.10`；颜色 80% 柔和银灰白雪 `0xB8B0C0~0xDCD7E2`、20% 柔和浅灰 `0x8A8490~0xA29BA8`；生成于球心 0.2 格微球内、等面积球面方向、`targetDist=radius*cbrt(rand)`；阶段一初速 `sprayInitialSpeed(targetDist,0.84)`、每刻阻尼 0.84、`hasPhysics=true`、速度²<0.015² 或满 18 刻或碰撞切阶段二；阶段二严格 `yd=-1/60`（3 秒/格）+ `xd/zd` 摇曳 0.008、落地/受阻移除、寿命 300 刻末 15% 淡出；维护 `ACTIVE_PARTICLES`，`remove()`/切换维度清理；`pushParticles` 对旧烟幕范围内活粒子施加向外脉冲并短暂切回喷射态；提供 `spawnBurst` 静态入口并缓存 SpriteSet。
- **服务端烟幕升级**：`BasaltSmokeManager.sprayInitialSpeed` 纯逻辑；喷射期间每刻用 `PacketDistributor.sendToPlayersNear(...,64,...)` 发送喷射包（`count=clamp(round(radius*8),50,110)`）替代旧 `sendParticles`；喷射开始及每 10 刻播放 `FIRE_EXTINGUISH`（音量 0.12F、音调 1.6F）；新烟推开旧烟时发送 `BasaltSmokePushPayload`。
- **测试**：`NetherSmokeAndGlowTest` 新增 `smokeSpraySpeedAndTexture`（drag=0.84 等比级数总行程=targetDist 误差<1e-4、`minecraft:generic_0`、payload 注册与客户端桥接校验）；全量 231 例通过。

## 2.0.0.10 —— 修复 hasTrait 漏映射【头皮屑】【荧光】+ 同步喷射状态 + 荧石球明黄色拖尾（2026-12-23）

- **根因修复**：`BallPhysicsCore.hasTrait(...)` 补全 `TRAIT_DANDRUFF → FLAG_DANDRUFF`、`TRAIT_FLUORESCENCE → FLAG_FLUORESCENCE`，并将映射逻辑抽到纯逻辑类 `BallTraitMapping`（`BallPhysicsCore.hasTrait` 改为 `public static` 委托），`ownedTraits()`/`traitFired` 不再永远扫不到这两条，【头皮屑】破碎/静止前拦截与【荧光】正常激活。
- **喷射状态同步**：`BallPhysicsCore` 新增同步数据 `DANDRUFF_SPRAYING`（`defineSynchedData` 默认 false），提供 `isDandruffSpraying()/setDandruffSpraying(boolean)`，所有启动/结束喷射处改为同步写入；客户端喷射期间使用同步状态冻结、不走客户端 `onHit`/拾取判断。
- **荧石球拖尾**：`redstoneTrailTick()` 增加静止即停发（`if (this.isSettled()) return;`）；新增 `illuminateTrailColor(boolean hasFluorescence, int tint)` 纯逻辑（Core 保留 public static 委托至 `BallIlluminate`）：带【荧光】的球/组合球为明黄色系 `0xFFEE22/0xFFF244/0xFFE010`，其余红石保持红色系 `0xFF2020/0xFF4020/0xE01010`。
- **防漏测试**：`NetherSmokeAndGlowTest` 新增 `hasTraitMapping`（【头皮屑】【荧光】与既有 LOOSE/EVOCATION/ILLUMINATE/MONEY 映射回归 + Core public static 委托校验）与 `illuminateTrailColors`（明黄/红两套颜色与越界 tint），并修正 2.0.0.9 状态机测试的同步字段名；全量 230 例通过。

## 2.0.0.9 —— 【头皮屑】喷射烟幕统一设在静止与破碎前（状态机改造）（2026-12-23）

- **状态字段**：`BallPhysicsCore` 新增 `dandruffPendingBurst`（false=喷完静止 / true=喷完真正破碎）与 `dandruffAnchorPos`（喷射锚定位置），`resetThrowTraitFlags` 同步重置。
- **破碎前拦截**：`burst()` 顶部（尖刺/音效/掉落/discard 之前）：喷射中且未到结束刻直接 return；首次触发 `FLAG_DANDRUFF && TRAIT_DANDRUFF && !isPhantomReplay && !multishotSide` 时置 `dandruffTriggered/dandruffSpraying/dandruffPendingBurst=true`、记录锚点与 `sprayEndTick`、清零速度/滚动、`setNoGravity(true)`、启动烟幕并 return 暂缓破碎。
- **静止前拦截**：`enterSettledState` 对称启动喷射（`dandruffPendingBurst=false`、记录锚点、`setNoGravity(true)`），暂缓 `setSettled(true)`。
- **喷射期间锚定物理**：`tick()` 顶部（`super.tick()` 前）以 `BasaltSmokeManager.sprayAction` 纯状态机驱动：喷射中持续 `setPos(anchor)`、速度归零、`tickCount++`、维持荧光光源并直接 return（不执行常规物理/碰撞）；到期后清空喷射/锚点、恢复重力，`pendingBurst` 为真则立即 `burst()`，否则 `enterSettledState(null)` 正式静止。
- **防重复碰撞与拾取**：`onHit` 顶部、`interact` 右键捡起与 `playerTouch` 在 `dandruffSpraying` 期间直接返回，喷射破碎前 5 秒无法被碰撞触发或白嫖拾取。
- **纯逻辑与测试**：`BasaltSmokeManager` 新增 `SprayAction`（NONE/HOLD/SETTLE/BURST）、`sprayAction(...)` 与 `shouldStartDandruffSpray(...)`；`NetherSmokeAndGlowTest` 新增 `dandruffStateMachine` 验证静止前/破碎前拦截、喷满 5 秒转移与单趟仅触发一次；全量 228 例通过。

## 2.0.0.8 —— 补齐玄武岩球与荧石球的球标签 + 防漏单测护栏（2026-12-23）

- **标签补齐**：`data/rotation_craft/tags/item/balls.json` 与 `balls/solid.json` 末尾追加 `rotation_craft:basalt_ball`、`rotation_craft:glowstone_ball`（2.0.0.7 实际漏写），被 `cuttable.json` 引用后切石机与 JEI 自动识别。
- **测试护栏**：`NetherSmokeAndGlowTest` 新增 `ballTagsCoverNewBalls`，直接读取两份标签并断言 `hellfire_ball`、`magic_quartz_ball`、`netherite_ball`、`basalt_ball`、`glowstone_ball` 全部同时存在。
- **结果**：全量 227 例通过，构建部署 2.0.0.8。

## 2.0.0.7 —— 魔法石英附魔去重 + 数值调整 + 照明静止失效 + 玄武岩球【头皮屑】& 荧石球【荧光】（2026-12-23）

- **附魔书 Tooltip 去重**：`BallEvocation.appendBookTooltip` 删除手动遍历 `STORED_ENCHANTMENTS` 的循环，仅保留 `evocation.book_hint` 提示行（原版 `ItemStack.addDetailsToTooltip` 已自动渲染储存附魔）；组合球继承 `BallItem` 同享去重。
- **数值与狱火球**：圆石5 / 铁6 / 钻石8 / 下界合金11 / 铜6 / 滴水石4 / 回响25；狱火球移除 `FLAG_LOOSE`（去【松散】）。
- **照明静止失效与染色到期**：`BallPhysicsCore` 主 tick 的【照明】条件增加 `&& !this.isSettled()`；新增 `ModAttachments.ILLUMINATE_EXPIRE_TICK`（long，服务端内部），`BallIlluminate.tick` 每刻在区域内记录 `gameTime + illuminateGlowTicks()`；`onEntityTickPost` 通过纯函数 `shouldClearIlluminateColor` 在未发光或到期（即使 `GLOWING` 仍存在）时把 `ILLUMINATE_COLOR` 归零；效果移除/到期也清到期刻。
- **新球与特性**：`ModItems` 新增 `BASALT_BALL` / `GLOWSTONE_BALL`；`BallBehavior` 新增 `FLAG_DANDRUFF = 1<<16`、`FLAG_FLUORESCENCE = 1<<17` 及 `hasDandruff()/hasFluorescence()`，玄武岩球（伤害4/重量6/弹性3/蓄力5/稀有14/无坚固【头皮屑】/BASALT 音）、荧石球（伤害1/坚固20/重量5/弹性3/蓄力3/稀有10/【照明】【荧光】/GLASS 音）；`BallChanceTrait` 新增 `DANDRUFF`/`FLUORESCENCE`（1<<24/25）并纳入 `PER_THROW`；`BallPhysicsCore` 新增 `TRAIT_DANDRUFF`/`TRAIT_FLUORESCENCE` 映射；切球索引追加 24 玄武岩 / 25 荧石，`BallFragments` 与 `Ball3DModels.KEYS` 同步；`BallTooltip` 头皮屑三参（带 desc.dandruff）、荧光两参（无 Shift 描述）。
- **全链路资源**：新增两颗球的配方（十字 `45682`：玄武岩/荧石粉各 4 边+1 中心）、`balls` 与 `balls/solid` 标签、物品/模型/3D(q1-q4)/弩/流星锤/半球/四分片/组合分片 `24..25` 全部 JSON；`ball_half/ball_quarter/combo_ball`（8 处分发）追加 24/25，`flail.json` 与 `crossbow.json` 追加 basalt/glowstone；中英语言新增 4 个名称键 + 头皮屑/荧光词条键（无 desc.fluorescence）。所有贴图沿用设计侧已落盘 png，未改动任何 png。
- **【头皮屑】火山灰烟幕**：新增 `ModParticles.BASALT_ASH` + `particles/basalt_ash.json` + 客户端 `BasaltAshParticle`（3 秒/格匀速下降 `-1/60`、无重力、水平快速阻尼、实体碰撞立即移除、寿命300、末20%淡出）；`RotationCraftClientModBus` 注册 provider；新增 `BasaltSmokeManager`：烟幕半径 7~11 随机、喷射 100 刻、顶部遮挡面喷射后按 1/60 下降、重叠推开/扩半径（上限 24、单维上限 32 团）、每刻 24~40 颗粒子、纯几何 `isBlockedByCloud`；监听 `LivingChangeTargetEvent` 阻断被烟幕挡住的仇恨变更，每 5 刻扫描烟幕内/视线被挡的 `Mob` 清除 `getTarget`/`ATTACK_TARGET`/`NeutralMob` 愤怒；`BallPhysicsCore` 在 `enterSettledState` 首次触发原地喷射并悬停至喷射结束才静止，`burst()` 未触发时原地起独立烟幕；`BallStickHelper` 每次粘附叠加喷射/半径/延时。
- **【荧光】动态光源 + 持续普通发光**：新增 `BallLightManager`：仅替换空气或静态水源为 15 级 `Blocks.LIGHT`（绝不覆盖实体方块），球移动/破碎/拾取/移除/维度卸载立即还原旧状态，每 10 刻兜底清理；`BallPhysicsCore.tick()` 在 `!isTough()` 早退前调用，每 5 刻对半径 `fluorescenceGlowRadius=5` 内活体（排除 owner）施加 `GLOWING`（`fluorescenceGlowTicks=100`），不触碰 `ILLUMINATE_COLOR`；`BallStickHelper` 粘附时同样刷新光源与发光。
- **配置**：`Config` 新增 `basaltSmokeMinRadius=7.0`、`basaltSmokeMaxRadius=11.0`、`basaltSmokeSprayTicks=100`、`fluorescenceGlowRadius=5.0`、`fluorescenceGlowTicks=100`。
- **测试**：新增 `NetherSmokeAndGlowTest`（烟幕几何遮挡/7 球伤害与新球属性/特性与 Tooltip/照明到期/接入与配置校验）并适配旧索引测试，全量 226 例通过。

## 2.0.0.6 —— 【融化】上限单独放行 + 方块火焰粒子修复 + 重写【远古】斩杀消散粒子（2026-12-23）

- **【融化】上限放行**：`BallHeatHelper.ballMaxHeat/clampBallHeat` 新增 4 参 meltThreshold 重载（旧 3 参委托 meltThreshold=0）：带【狱火X】仍优先锁死 X；其他球基础上限 `heatLivingMax`，带【融化】阈值（如冰球【融化500】）单独放行至 `max(实体上限, meltThreshold)`；`BallPhysicsCore.maxHeat()` 传入 `p.meltThreshold()`。
- **方块火焰粒子修复**：粒子调度与传导步长 dt 解耦（每 5 刻独立执行）；预算改为 48 包；轮转起点 `(gameTime/5) % total`；火焰优先两趟环形扫描（先 `heat >= heatScalding` 火焰，再用 `5.0F <= heat < heatScalding` 烟雾补位），仅真正发送时计预算、跳过地下/低温不占额度；上方遮挡判定改为 `!isSolidRender()`（草/花/雪片/铁轨下方可正常冒火）。
- **【远古】斩杀消散粒子重写**：新增双端安全 `ModParticles` 注册 `ANCIENT_PIXEL`（`SimpleParticleType(false)`）并在 `RotationCraft` 构造注册；新增 `assets/rotation_craft/particles/ancient_pixel.json` 与客户端 `AncientPixelParticle`（SingleQuadParticle，1 像素 0.032 / 2 像素 0.058 锐利方块、真实取色、hasPhysics=false、gravity=0、向上加速 0.014 上限 0.42、水平阻尼 0.96、寿命 14~26、前 60% 不透明后 40% 淡出缩小、低亮下限）；`RotationCraftClientModBus` 通过 `RegisterParticleProvidersEvent.registerSpriteSet` 注册 provider。
- **`AncientExecutionClientFx` 重写**：移除 DustParticleOptions；全图遍历贴图（alpha<=128 过滤，ARGB.red/green/blue 取色）缓存 `PALETTE_CACHE`，读不到资源时回退 `DynamicTexture.getPixels()`；资源包重载在 `RotationCraftClient` 清空色板缓存；每刻按碰撞箱体积生成 10~28（普通人型约 14）个彩色像素粒子；维护上一刻处决实体快照，死亡/移除时额外爆发 60~90 个冲天消散粒子。
- **测试**：`HeatConductionTest` 新增融化上限用例（冰球 500 可累积到 500、普通球 200、狱火+冰球锁 50、负值归零、兼容重载），全量 221 例通过。

## 2.0.0.5 —— 球热量上限锁定（狱火球锁 X / 其他球与实体同上限）（2026-12-23）

- **纯逻辑上限**：`BallHeatHelper.ballMaxHeat(hasHellfire, hellfireValue, entityMaxHeat)` 与 `clampBallHeat(...)` —— 带【狱火X】的球上限锁死 X（完整狱火球【狱火50】=50.0F），其他球上限 = `Config.heatLivingMax()`（默认 200.0F），负值钳制回 0。
- **全部写入口封顶**：`BallPhysicsCore` 新增 `maxHeat()`；`setHeatValue` 用 `min(heat, maxHeat())` 并保持 ≥0；`addHeat`/`addConductedHeat` 用 `Math.min(maxHeat(), heat + amount)`；`resetThrowTraitFlags`、`setItem`、`readAdditionalSaveData`（含旧存档 `rc_heat`）在保底 `hellfireInitialHeat` 后同样经 `maxHeat()` 封顶，狱火球精准锁死在 X，普通球无法突破 200。
- **测试**：`HeatConductionTest` 新增上限锁定用例（狱火50、组合【狱火25】、普通200、负值归零、叠加不超限），全量 220 例通过。

## 2.0.0.4 —— 热量传导系统性能优化 + 狱火球长期恒温热源（2026-12-23）

- **方块热循环零实体查询**：`BallHeatHandler.onServerTick` 改为纯方块 6 邻居传导快路径（预创建 `MutableBlockPos`、`Long2FloatOpenHashMap` blockDeltas、6 元素原始数组、`level.isRaining()` 不下雨短路、5 参 `heatMediumOf` 重载、`clearCache` 同步清 `CONDUCT_MEDIUM_CACHE`）；删除 `scaldPlayersStandingOnHotBlocks` 全热方块实体查询，烫脚与方块→实体导热反转到 `onEntityTick`/`conductBallHeat` 的实体侧，按 `isNearHotChunk` O(1) 索引决定是否进入。
- **热区块索引与防雪崩**：`ProspectingHeatData` 维护 `Long2IntOpenHashMap chunkCounts`（新增/移除/反序列化重建，`isNearHotChunk` 查 3×3 区块），`MAX_ENTRIES` 降至 2048；`setHeatAndClean`/`addConductedHeat`/`applyConductedDeltaRaw` 满表拒绝新建，仅 `addHeat` 允许直接遍历 `entries` 淘汰最旧（移除全表 HashMap 拷贝）；`BallHeatConduction` 新增 `MIN_LIVE_HEAT=0.5`、`MIN_SPREAD_SOURCE_HEAT=2.0`、`MIN_SPREAD_DIFF=1.0`、低热归零、向 0 热冷邻居扩散门槛、封闭同温石头兜底冷却、`blockStepTicks`（≤256→2、≤1024→4、否则 10）与 `computeBlockSixFaceStep` 零分配快路径。
- **弹性步长**：方块按活跃数自适应 dt（仅 `gameTime % dt == 0` 步进、速率按 dt 放大）；实体与球固定 dt=4（`tickCount % 4 == 0`），每秒散热速率与 dt=1 一致；实体邻居紧贴查询合并为单次 `getEntities(self, bb.inflate(SHELL), ...)` 并按中心相对位置归面。
- **粒子预算**：方块粒子仅 `heat >= 5.0`、仅上方一格为空气时发射、每 5 刻、`MAX_BLOCK_PARTICLES_PER_BURST=32` 按步长抽样硬上限。
- **狱火球恒温热源**：`BallPhysicsCore.setItem`/`resetThrowTraitFlags` 按 `hellfireInitialHeat` 保底为 `hellfireThreshold`（完整狱火球 50.0F、组合球【狱火X】为 X），`addAdditionalSaveData`/`readAdditionalSaveData` 持久化 `rc_heat`（读取后同样保底）；`BallHeatConduction` 新增 5 参 `computeSixFaceStep(..., preserveSelfHeat, faces)`（环境散失全 0、自身热量不因导热减少但照常向更冷目标输热）；`conductBallHeat` 对 `hasHellfire()` 启用 preserveSelfHeat，仅非恒温球写回扣减自身热量；外部 `setHeatValue`/`tryClearHeat` 仍可用。
- **测试**：`HeatConductionTest` 新增 6 例（dt=1/2/4/10 每秒同速率与守恒收敛、MIN 常量与防雪崩门槛、地下封闭冷却、blockStepTicks 分档、preserveSelfHeat 恒温 50 与目标单调收敛不反超、初始热量 50/X），全量 219 例通过。

## 2.0.0.3 —— 狱火球合并 + 热量传导系统重写（2026-12-23）

- **狱火球合并**：移除 `netherrack_ball` / `magma_ball`，新增 `hellfire_ball`（伤害5/坚固20/重量6/弹性2/蓄力3/稀有16/【松散】/【狱火50】/SoundType.STONE）；配方改为 `["MNM","NMN","MNM"]`（岩浆块 M + 下界岩 N，产出 1）；切球索引前移至 24 颗（21 狱火 / 22 魔法石英 / 23 下界合金），`BallFragments.sources/SHORT_NAME/SHORT_ID`、`Ball3DModels.KEYS` 同步，删除 24 号切片/组合分片与全部 netherrack/magma JSON，重建 hellfire 整套物品/模型/3D/弩/流星锤/分片/组合分发与语言；移除 `FLAG_HIGH_HEAT`、`hasHighHeat`、`BallChanceTrait.HIGH_HEAT`、`TRAIT_HIGH_HEAT` 及全部高热分支与旧配置 `highHeatTransferAmount`。
- **【狱火X】数值类词条**：`Fragment.scaled` 均分、`plus` 相加、`floor` 向下取整、`withThresholds` 保留 out.hellfire、`combineQuad` 份数≥1 取 floor 和、`comboProfileRaw` 写回；命中实体/方块每趟一次 `shouldTriggerHellfireOnHit` → 置 `hellfireIgnited = true` 后 `triggerHellfireSplash(level, ball, X)` 向半径 5 格球形内全实体与非空气方块注入 X 热量（球/生物/其它实体与方块保护检查齐全）+ 熔岩泼洒粒子（LAVA/FALLING_LAVA/FLAME）与 BLAZE_SHOOT；删除旧“热量满阈值/静止满阈值”触发与 `igniteHellfire`；`Config` 删除 `hellfireHeatTransferAmount` 只留 `hellfireIgniteRadius=5.0`；【狱火】不再阻止外部导热/引雷清零（`tryClearHeat` 去拦截），仅在球自身 `canNaturalDecay=false` 时禁止空气/水/雨自然散失。
- **热量系统重写**：新增纯逻辑 `BallHeatConduction`（介质倍率 AIR1/RAIN5/WATER20/DIRT5/STONE10/METAL50/OTHER2；实体导热 5+5×金属甲件数；热量只能从高到低；能量守恒；加热钳制；多步单调收敛；0 热量不开启散热）；`ProspectingHeatData` 新增 `isEmpty/snapshot/addConductedHeat/setHeatAndClean/contains/lastHeatedTickAt/heaterAt`；`BallProspecting` 新增 `countMetalArmorOnly/heatMediumOf`（独立缓存）；`BallHeatHandler` 重写为每刻六面薄壳（0.05 格）传导：玩家/生物/非生物实体、球实体（`ballHeatTick` 经 `conductBallHeat`）、世界方块（双缓冲写回、方块上限、矿石爆破、粒子与烫脚保留），移除旧 1 秒宽限后 0.2 衰减与 5 刻 settle 逻辑；`BallPhysicsCore` 新增 `lastHeatedTick`、`addConductedHeat`（不刷新宽限期），`addHeat` 刷新，`setHeatValue` 钳制>=0并复位引雷边沿，`tryClearHeat` 直接清零复位边沿；`BallHeatHelper.checkExternalHeatThresholds` 供传导/爆发即时结算融化/引雷（不触旧静止狱火）。
- **测试**：更新 `NetherBallsLogicTest`、新增 `HeatConductionTest`（7 例覆盖空气/雨/介质/实体倍率/高到低/守恒收敛/狱火不自然散失/0 热量），全量 213 例通过。

## 2.0.0.2 —— 【狱火100】热量爆发改版 + 5 条下界词条粘附适配与非生物/球实体粘附修复（2026-12-23）

- **【狱火】爆发改版**：狱岩球 `.withHellfire(100)`（Tooltip 自动显示【狱火100】）；保留「热量永不降低」守卫（`canApplyHeatChange` / `tryClearHeat`）与单次触发逻辑。`Config` 移除 `hellfireIgniteTicks`，新增 `hellfireHeatTransferAmount`（默认 150.0，0~1000），`hellfireIgniteRadius` 保持 5.0 并更新注释。`BallHeatHelper.igniteHellfire` 重写：半径 5 格球形范围内所有实体（球实体 `addHeat(150)` + 立即 `checkExternalHeatThresholds`、生物遵守 PVP 保护、其它非生物实体同样加 `PROSPECTING_HEAT`/`LAST_HEATED_TICK`/点燃）与非空气方块（球形筛选 + 区块加载 + 保护检查后 `ProspectingHeatData.addHeat(..., 150, ...)`）注入 150 热量，保留 FLAME/LAVA 粒子与火焰音效；所有调用点先置 `hellfireIgnited = true` 防多球链式递归。
- **粘附修复**：`BallStickHelper.stickTick` 允许非生物实体/球实体目标存活时持续贴附（仅判 `target == null || !isAlive || isRemoved`）。
- **5 条下界词条粘附适配**：`stickStrikeInner` 生物分支新增【远古N】（伤害命中后 `AncientExecutionTracker.onAncientHit`）、【高热】（无视落地条件加 50 热 + 点燃）、【唤魔】（`BallEvocation.tryStealEnchantment` 成功即 return）；非生物/球实体目标新增【高热】传热（球走 `addHeat` + 阈值结算，其它加附件热量）；方块粘附新增【高热】方块加热（保护检查 + `ProspectingHeatData`）；C 段新增【狱火】每刻强制 `igniteHellfire`（先置位防递归）；【耐热】被动生效注释标注。
- **测试**：`NetherBallsLogicTest` 新增 2.0.0.2 断言（狱火100/旧50清理/配置150/守卫保留/链式先置位/粘附存活判定/5 词条适配），全量 211 例通过。

## 2.0.0.1 —— Tooltip 精简与【远古】局部染红、【高热】全实体传热、组合球分片模型补齐（2026-12-23）

- **Tooltip 清理**：【狱火】【高热】【唤魔】不再显示多余 Shift 说明（仅保留常显词条行）；【耐热】保留 `真（合）金不怕火炼` Shift 描述；【远古】改为单行文本，仅 `远古（0:15）` 由 `effectWithDuration` 局部染红，删除拆行 warningLine、整行 RED 与额外 detailLine；中英语言删除 5 个不再使用的键并改写 `entry.ancient` 为 `%1$s / %2$s` 单行格式。
- **【高热】全实体传热**：`BallHeatHelper.checkExternalHeatThresholds` 供外部热源加热球后立刻结算融化/引雷/狱火阈值（静止球亦可触发）；`BallPhysicsCore.onHitEntity` 在 hurtServer 之前对任意实体传热 —— 命中球实体走 `addHeat` + 立即阈值结算，命中生物保留 PVP 保护，命中非生物实体（矿车/船/盔甲架等）同样写入 PROSPECTING_HEAT + LAST_HEATED_TICK 并超过点燃阈值续燃。
- **组合球切片模型**：新增 16 个 `combo_piece_21..24_{1..4}.json`（分别映射 netherrack/magma/magic_quartz/netherite 的 quarter 贴图）；`items/combo_ball.json` 的 gui 与 fallback 共 8 处 combo_slot select 全部补齐 when 21..24 分发。
- **测试**：`NetherBallsLogicTest` 新增外部热源阈值结算（含耐热免疫融化/狱火单次引雷）；`BallTooltipTest` 新增 Tooltip 规则/语言键与组合球分片模型/8 处下发覆盖测试；全量 210 例通过。

## 2.0.0.0 —— 下界维度篇：4 颗新球、5 条新词条、【远古】药水与处决、【引雷】边沿单次触发（2026-12-23）

- **新球（4 颗）**：狱岩球【松散】【狱火50】、熔岩球【松散】【高热】、魔法石英球【魔法】【唤魔】、下界合金球（fireResistant）【穿甲】【耐热】【远古50】；物品注册、配方、切球来源（下标 21..24）、短名/半成品/弩/流星锤/3D 模型、标签与双语语言全部接入；创造栏与 JEI 自动展示。
- **词条模型**：BallProfile 新增 `FLAG_HIGH_HEAT / FLAG_EVOCATION / FLAG_HEAT_RESISTANT` 与 `hellfireThreshold / ancientThreshold` 字段及 helper；BallFragments 全链路透传（阈值切开不缩放、组合取最高；耐热通过 flags 组合 100% 生效且不进 PER_THROW）；BallChanceTrait 新增 HIGH_HEAT / EVOCATION；BallTooltip 补齐 5 条新词条常显与 Shift 描述。
- **【狱火】+【引雷】改造**：BallPhysicsCore 统一 addHeat/tryClearHeat/setHeatValue，带【狱火】拒绝任何降热（含引雷清零）；引雷改为 `shouldTriggerThunder` 满热边沿单次触发，无狱火清零后可再劈、有狱火整趟只劈一次；【狱火】满热冒火焰粒子，命中实体/方块或静止时单次点燃半径 5 格（豁免投掷者、遵守 PVP 保护）。
- **【高热】**：未落地命中实体/方块直接传递 50 热量（实体受 heatLivingMax 封顶，方块经 ProspectingHeatData 加热）；触地那一刻（dir==UP / onGround / settled）仍先加温再置 hasTouchedGround；熔岩粒子持续散发。
- **【唤魔】**：新增 BallEvocation —— 附魔书态判定、`BallAmmo.isBall` 首行拦截（不可手扔/弩/球堆/切石机/流星锤/发射器），BallItem.isFoil 与附魔书 tooltip，命中概率窃取 1 条附魔并生成附魔书态掉落物；BallAnvilHandler 新增附魔书态按原版规则合并（canEnchant、互斥、同级未满 +1）。
- **【耐热】+【远古】**：火/岩浆伤害免疫（球实体 fireImmune + hurtServer、BallHeatHelper 跳过融化、ItemEntity 掉落物经 EntityInvulnerabilityCheckEvent 防火）；ModEffects 注册 AncientEffect（负面，伤害最终 +level%），新增自定义伤害类型 ancient_execution 及其 bypass 标签与中英死亡文本；AncientExecutionTracker 命中赋予/升级【远古】，达到阈值触发永久每秒流失 10% 初始最大生命值处决（附件持久化 + 唯一属性修饰符 + 最后一滴血真伤斩杀/兜底死亡，死亡与重生清理）；客户端 AncientExecutionClientFx 生成纹理取样消散尘埃粒子。
- **配置**：hellfireIgniteRadius=5.0 / hellfireIgniteTicks=100 / highHeatTransferAmount=50.0 / evocationStealChance=0.02 / ancientDurationTicks=300 / ancientDrainPercentPerSec=0.10。
- **测试**：新增 NetherBallsLogicTest（狱火/引雷/高热/唤魔/耐热/远古/碎片透传），全量 207 例通过。

## 2.0.1.12 —— 修复流星锤与联装球筒合成表拒绝堆叠材料（2026-12-26）

- `FlailRecipe` 的 `ballOrNull` 与 `chainOrNull` 去掉 `stack.getCount() != 1` 限制：堆叠的铁链或满耐久球放入合成格均可合成，工作台每次仍只消耗 1 个。
- `BallTubeUpgradeRecipe.matchPattern` 去掉 `stack.getCount() != 1` 限制：联装球筒升级时 5 号位堆叠拴绳（`minecraft:lead`）也可合成，单次与 Shift 批量合成均安全。
- 新增 `StackedRecipeInputContractTest` 源码契约断言。

## 2.0.1.11 —— 修复组合球流星锤 3D 锤头实体与物品图标渲染异常（2026-12-25）

- `Ball3DModels` 新增共享 `comboQuadrantKeys`（含 `COMBO_SOURCES` 兜底），`BallRenderer` 改为复用。
- `FlailHeadRenderState`/`FlailHeadRenderer` 接入组合球四象限 3D 两趟渲染（实心→半透明），无可用模型时才退回原版 2D；【潮涌】水纹与 3D 锁链照常提交。
- 新增 `FlailComboSpecialRenderer`：把组合球四象限合成后按 10×10 球头区域重采样并叠铁链层，提供值语义渲染键、LRU 动态纹理缓存与资源重载清理；`RotationCraftClient` 注册 `rotation_craft:flail_combo`，`items/flail.json` 在 bare 与普通分支补充 `combo_ball` 特例。
- 新增 `FlailComboRenderTest` 覆盖 26 球象限模型/铁链资源、像素映射边界与源码契约测试。

## 2.0.1.10 —— 彻底修复【封印】对生物压制失效（2026-12-25）

- `BallExtraTraits` 扩展封印清除：清 `setLastHurtByMob`、攻击态、拉弓/拉弩等使用物品、中立怒气、苦力怕膨胀、烈焰人蓄火与 Brain `ATTACK_TARGET`/`ANGRY_AT`；新增 `EntityTickEvent.Pre`、`LivingChangeTargetEvent`、`LivingIncomingDamageEvent` 三道拦截，`EntityTickEvent.Post` 去掉 `Enemy` 限制。
- `BlazeAttackGoalMixin` 在攻击 tick 开头检查封印，强制熄火并取消攻击；`BasaltSmokeManager.onMobDamaged` 对被封印生物早退，不再恢复仇恨。
- `BallPhysicsCore.traitFired` 增加服务端懒触发 `rollTraitsOnce`，防止第 0 刻即时命中漏掷词条。

## 2.0.1.9 —— 组合球数值类基础与数值类特性词条合成改为向上取整（2026-12-25）

- `BallFragments` 新增 `ceilValue`（带 1e-9 浮点容差）；二合一/四合一中伤害、重量、弹性、蓄力、不精确度、坚固、感应、磁吸、智慧、电击、穿透、破坏王、招蜂引蝶、滚雪球、狱火全部由向下取整改为向上取整；点金、滋养、粘附与阈值类/布尔类/唯一特性保持原规则，半成品碎片仍保留小数。
- `comboProfileRaw` 与 `toughAfterCombine` 同步改用 `ceilValue`，清除组合球取整用 `Math.floor`；同步 Wiki `球与词条.md` 说明与示例。

## 2.0.1.8 —— 修复切石机中间列表球切片预览与实际放入球对不上（2026-12-25）

- `BallCuttingRecipe` 新增 `shouldKeepCuttingOption` / `previewOptionCount`：不可切球隐藏切片条目，组合球仅保留四分之一条目且预览数量为 1，普通球保留 2/4。
- `StonecutterMenuMixin` 动态同步配方列表：读取球堆内真实球体 `BallClusterItem.asBall`，按 `sourceIndexFor` 重写预览 `FRAGMENT_SOURCE`、数量与显示栈；对球堆/组合球同 ID 换组件强制刷新 `setupRecipeList`；过滤耐久不足/唤魔书/未知来源与组合球半球条目，原版其他配方不动。
- 新增 `StonecutterBallPreviewTest`：纯逻辑、26 颗碎片资源对齐与源码契约测试。

## 2.0.1.7 —— 主防球筒【快速装填】自动装弹（CD 条/饰品栏）+ 主防狗坐下加速/空弹坐下/15% 起身回传（2026-12-25）

- 主防球筒支持【快速装填】（附魔台/附魔书），玩家背包与 Curios 饰品栏内按 `100/80/60` 刻周期自动补 1 组弹药；开始装弹即扣料并记入 `ActiveDefenseAutoReloadState`，到点安全写入，放不下则退回；球种白名单取当前槽内球种、装弹中球种与最近 2 种记忆球种。
- 客户端主防球筒叠加从底向上的半透明白色 CD 条（背包/容器/Curios/快捷栏），弹药数字压在其上；装弹/拦截改组件不触发换手晃动。
- 主防狗装弹按快速装填等级提速（站立 I/II/III=2.5/2.0/1.5 秒），坐下再翻倍（1.25/1.0/0.75 秒）；打空最后一组自动坐下，玩家可右键叫起；自动坐下的狗装填至 `max(2, ceil(15% 总弹药))` 时起身并安全传送至主人附近。
- 新增自动装弹状态组件/附件/4 项配置；补充 `WolfArmorLoadoutTest` 纯逻辑与源码契约测试。

## 2.0.1.6 —— 修复普通/空爆球筒狗不捡球 + 主防球筒狼铠中排 3 格均可放弹药（2026-12-25）

- `ModAttachments` 新增 `DOG_RELOAD_FORCED_SIT`；`WolfTubeAI` 装填前检查狼铠火药并记录强坐标记，缺火药不再坐下 10 秒；装填中补满/取空火药可提前取消，换筒/摘筒仅站起被强制坐下的狗，不误动玩家手动坐下。
- `WolfArmorLoadout` 新增 `hasAnyGunpowder`、`shouldStartTubeReload`、`shouldStandUpAfterReloadCancel`、`canManuallyPlaceBallInSlot`；主防补弹取弹顺序改为中排 1→2→3 从左到右。
- `WolfArmorMenu` 在主防球筒时允许中排三格手动/Shift 快速放入任意球或非空球堆；切回普通/空爆仍只允许主槽放入，已存在副槽球可正常取出消耗；`resetTubeTimers` 恢复强制坐下的狗；`WolfArmorHandler` 装填期主副手均禁止叫起。
- `DogBallBehavior` 捡球目标改为稀有度优先、同稀有度最近、等距实体 ID 稳定决胜，并扩展扫描覆盖狗自身周围（限制主人距离避免跟随瞬移）。

## 2.0.1.5 —— 【头皮屑】仇恨机制平衡（仅起烟瞬间掉仇恨，攻击可重新激怒）（2026-12-25）

- `BasaltSmokeManager` 新增 `clearInitialAggroForCloud`：烟幕生成瞬间一次性清除烟内及视线被遮挡怪物的当前目标、Brain 攻击目标、中立怒气与 `lastHurtByMob`；删除 `onServerTick` 每 5 刻持续清空仇恨的循环。
- 新增 `shouldBlockTargetChange` 与 `PROVOKED_TARGETS` 豁免表：烟幕存续期间仍阻断主动视线索敌，但受到玩家/生物主动攻击后立刻恢复对攻击者的仇恨，并在 20 秒（400 刻）内允许反击；`clearAggro` 补充清空 `lastHurtByMob`。
- `NetherSmokeAndGlowTest` 新增纯判定四组合与源码契约测试；同步本地双目录 Wiki（未推送）。

## 2.0.1.4 —— 修复主防白色拦截轨迹缺失 + 根治超音速拍球秒杀（2026-12-25）

- `ProjectileDamageLogic` 新增 10 参双保护中心重载：主防拦截时把被撞弹射物速度钳制到 `max(原速, 1.2)`、拦截球钳制到 `max(被撞球原速, 2.0)`，并依次避让狗与主人中心，夹缝叠加向上分量并清除水平危险分量。
- `ActiveDefenseSystem` 新增 `spawnInterceptTrail`（每 0.35 格一颗强制可见 CLOUD，8~28 颗），即时与飞行扫掠分支均画白烟；拦截球飞行途中每刻由 `BallPhysicsCore.tick()` 续画，碰撞点前再补最后一段；配置携带者/保护者 UUID 并传双中心。
- `BallPhysicsCore` 球撞球主防分支改走限速双中心偏转，不再走未限速 1D 弹性碰撞；球撞非球弹射物分支与即时拦截同步传双中心；保留 2 参/4 参旧重载。
- `ActiveDefenseAndDeflectionTest` 新增速度钳制、双中心避让与源码契约测试。

## 2.0.1.3 —— 空爆近炸多目标顶点分配（2026-12-25）

- `BallTubeLogic` 新增 `AirburstAssignedSlot` 与 `assignAirburstTargets`：主目标固定第 0 号锚点顶点，其余合法目标按距离由近到远依次占用点积最大的未占用顶点；多余弹药继续随机填充未占用顶点，`targetIndex = -1` 表示自由散射。
- `BallPhysicsCore` 近炸改为收集半径内全部合法存活生物并按包围盒距离升序；`triggerAirburst` 改为目标列表版，逐个给子球绑定 `airburstAimTargetId`，`RELEASE` 阶段沿用既有实时弹道解算分别瞄准各自目标。自然空爆 `FUSE_TIMEOUT` 与 1 参重载保持不变。
- `BallTubeTest` 新增 6 项多目标分配断言（1/3/7/20 数量、重复方向、源码契约）。

## 2.0.1.2 —— 空爆展开棱长改 1 格 + 生物近炸检测范围改 4 格（2026-12-25）

- 空爆子球正十二面体默认棱长 `2.0` → `1.0` 格（理论外接半径约 `1.4013` 格）；`airburstDodecahedronEdgeLength` 范围保持 `0.5 ~ 16.0`。
- 生物近炸默认检测半径 `3.0` → `4.0` 格；`airburstProximityRadius` 范围保持 `0.5 ~ 16.0`。
- 同步测试实例 `rotation_craft-startup.toml` 的已落盘旧值，防止旧配置覆盖新默认值；补充 `BallTubeTest` 默认值与外接半径断言；同步本地双目录 Wiki `球筒.md` / `配置项.md`。

## 2.0.1.1 —— 下界合金球合成配方材料调整（远古残骸 → 下界合金锭）（2026-12-25）

- `netherite_ball.json` 的 `8/4/6/2` 位材料由 `minecraft:ancient_debris`（远古残骸）调整为 `minecraft:netherite_ingot`（下界合金锭）；中心 `5` 位仍为下界合金升级锻造模板，产出 `count: 1` 不变。
- `BallShatterDrops` 按工作台配方反查原料，无需额外 Java 改动；新增 `NetherSmokeAndGlowTest` 配方材料断言。
- 同步本地双目录 Wiki `球与词条.md` 的下界合金球配方描述（两目录逐字一致，未推送）。

## 2.0.1.0 —— 狼铠球筒挂载系统 + 主动防御球筒【多重射击】容量翻三倍（2026-12-25）

- 主动防御球筒（含联装）适用【多重射击】，每格容量 `computeSlotCap(base, true)` = base×3，封顶 64；菜单 5 处上限统一走 `ActiveDefenseBallTubeItem.maxSlotStackOf`。
- 新增 `WolfArmorLoadout`（7 格：球筒 / 主弹药 / 2 副弹药 / 3 火药）、狼铠挂载菜单与 3 行原版风格界面、`WolfArmorHandler`（Shift+右键打开、装填期禁站立、狼铠打碎掉落内部物品）、实体附件与狼铠数据组件。
- 新增 `WolfTubeAI`：普通/空爆球筒远程轮射、坐下 10 秒装火药、装填失败放弃复位；主动防御球筒绕主人不捡球、5 秒补一组弹药、以狗为中心调用 `ActiveDefenseSystem.tickActiveDefenseForEntity` 拦截。
- 狗装备球筒狼铠时 `tierOf` 强制 `Tier.LOW`；捡回同种球优先并入狼铠三格；球筒/空爆装填锁定期间不捡球不开火。
- 新增 `WolfArmorLoadoutTest`（轮射 CD / 副槽门禁 / 多重容量与 UI 贴图 / 源码契约）并更新 `ActiveDefenseAndDeflectionTest`。

## 2.0.0.50 —— 完善空爆球筒：自然空爆底顶点对齐与生物触发弹道必中（2026-12-25）

- `BallTubeLogic` 新增 `AIRBURST_DOWN_ANCHOR` 与 `rotateIcosahedronToAnchor(anchorDir)`（Rodrigues 刚体旋转，保持 20 个顶点与 30 条等长棱）；`pickAirburstDirections` 新增 3 参锚点重载，固定保留第 0 号锚点方向；新增 `solveBallisticAimDirection`，按 MC 离散推进顺序（位移→阻力→重力）扫描并二分求最小正根，超射程取最优兜底，保证不返回零向量或 NaN。
- `BallPhysicsCore` 新增 `AirburstTriggerReason`（`FUSE_TIMEOUT` / `PROXIMITY_ENTITY` / `DEFAULT`）与 `airburstAimTargetId`（NBT `rc_airburst_aim_target`）；近炸优先于定时引信，按包围盒距离选最近合法存活生物，无目标时满 1 秒引信触发正下方对齐空爆。
- 保留 1 参 `triggerAirburst(ServerLevel)`；3 参实现按原因选取锚点：自然空爆对准正下方并固定第 0 子球为底顶点，近炸按「爆心 → 目标中心」对齐并给第 0 子球记录目标 UUID。
- 子球 RELEASE 阶段在停顿结束、真正发射前按目标实时位置/速度（过滤站地残留负重力）、真实初速、重力与阻力精确解算弹道；瞬发【尖啸】直瞄目标中心；保留原 `this.triggerAirburst(shriekLevel);` 协同。
- 新增 `BallTubeTest` 三组测试：正下方几何不变量、五种离散弹道命中/重叠、源码契约；离线测试构建并部署 `2.0.0.50`。

## 2.0.0.49 —— 修复部分球投掷 0 消耗耐久并增加每趟保底扣 1 点护栏（2026-12-25）

- `ProjectileDamageLogic` 新增 `shouldApplyMinimumThrowCost`：仅有限坚固、本趟未扣过、未空爆沉默、非虚影、非锤头时要求保底扣 1 点。
- `BallPhysicsCore` 新增并同步 NBT 字段 `durabilityConsumedThisThrow`；两处 `consumeDurability`、拦截即时结算与 `triggerAirburst` 扣耐久后均置位。
- 修补显性漏扣：`shriekLand` 弹性 0/无面时清零速度后补 `consumeDurability("尖啸")`；`bounceOffEntity` 末尾补 `consumeDurability("反弹")`。
- 新增 `ensureMinimumThrowDurabilityCost()`，并在 `enterSettledState`、`giveTo`、`hurtServer` 隐藏血量归零掉落前调用；`BallReturnHelper.deliverToOwner` 交付前同样调用，碎裂则直接 return 不再交付/掉落完整球。
- `ActiveDefenseSystem` 非 `BallPhysicsCore` 弹药回退构造 `BallProjectile` 时补齐 damage/weight/toughness/bounce。
- 新增 `BallThrowDurabilityCostTest`；离线全量测试通过；部署 `2.0.0.49.jar` 并移除 `2.0.0.48.jar`。

## 2.0.0.48 —— 支持球堆装填主动防御球筒（2026-12-25）

- `ActiveDefenseTubeContents` 新增 `ballCountInSlot`：球堆按内部球列长度计数，普通球按堆叠数计数；`ammoPairs` 按实际球数计算；`consumeOnePair` 识别球堆并逐颗取出最低耐久的一颗，剩余球重新封装为球堆（空则清空），普通球保持原逻辑，同时扣 1 个火药。
- `ActiveDefenseTubeMenu` 新增 `computeClusterInsertCount` 与 `tryInsertFromClusterIntoSlot`：上行球槽允许放入不超过每格上限的球堆，右键拆入 1 颗、左键/Shift 批量拆入至上限，按空槽/已有球堆/普通球三种情形合并或转普通堆叠，并从来源球堆扣减；重写 `clicked` 拦截球堆点击，升级 `quickMoveStack` 支持球堆批量分流，阻止大球堆被原版点击硬塞。
- 新增拆入数量全分支与源码契约单测；离线全量测试通过；部署 `2.0.0.48.jar` 并移除 `2.0.0.47.jar`。

## 2.0.0.47 —— 拦截碰撞即时扣除耐久、不坚固球即时碎裂与完整命中效果（2026-12-25）

- `ProjectileDamageLogic` 新增 `InterceptDurabilityResult` 与 `computeInterceptDurability`：永久坚固 `-1` 不扣不碎，不坚固 `<=0` 碰撞即碎，有限坚固扣除 `1 + max(0, extraCost)`，归零即碎。
- `BallPhysicsCore` 新增 `tryTriggerHellfireOnceAt(level, hitPos)`，原 `tryTriggerHellfireOnce` 委托到球当前位置；重写 `handleActiveDefenseIntercept`：先补掷骰并同步位置，补全【狱火】【脉冲】【尖刺】【尖啸】【引雷】【粘附】、本球材质命中音与拦截音；按上述判定即时扣除耐久/碎裂，碎裂时发送 `ParticleTypes.ITEM` 粒子并调用 `burst()`，未碎裂的【头皮屑】启动标准 5 秒喷烟，移除旧的 `tryAnchorStickSmoke` 与 `consumeDurability` 调用。
- 即时拦截与其它弹射物偏转现在同时设置 `hasImpulse`（26.3 以反射兼容字段，实际以 `setDeltaMovement` + `needsSync` 为保证）、`needsSync`，并对被拦敌方【智慧】球清零 `wisdomLockedTargetId` / `wisdomLockedTicks`。
- 新增拦截耐久全分支与源码契约单测；离线全量测试通过；部署 `2.0.0.47.jar` 并移除 `2.0.0.46.jar`。

## 2.0.0.46 —— 修复主动防御球筒计数显示与解析预判即时拦截（2026-12-25）

- **计数显示/同步**：`ActiveDefenseTubeDecorator.DECORATION_HEIGHT` 由 24 改为 18，新增 `isWithinViewport`，快捷栏槽位恢复显示；颜色显式 `0xFFFFFFFF` / `0xFFAAAAAA`。`ActiveDefenseTubeContents` 紧凑构造对非空 ItemStack 做 `.copy()`，并按槽位长度与 `ItemStack.isSameItemSameComponents` + count 重写 `equals/hashCode`。`ActiveDefenseTubeMenu` 容器维护 `liveSlots` 镜像，get/remove/set/setChanged/clear 全部即时 `syncToStack()` 并 `playerInventory.setChanged()`，修复 Shift 合并堆叠时不写回组件的问题。
- **拦截重构**：`ActiveDefenseSystem` 新增解析预判 `solveIntercept` 与 `InterceptSolution`，移除 `scale(2.0D)` 硬编码；单弹射物按 UUID 永久只尝试一次（200 刻清理超过 1200 刻旧记录）；完整过滤静止箭、已落定/空爆/拦截球、钓鱼钩、经验瓶、友方弹射物与受保护的玩家弹射物；原版弹药回退 `new BallProjectile`；计算交汇点，`timeTicks <= 1.25` 时撒 5 颗 CLOUD 轨迹粒子并立即结算偏转/词条/额外 50 点耐久，否则交给无节流连续扫掠；同一刻允许多个目标逐一拦截。
- **碰撞扫掠**：`BallPhysicsCore` 新增 `resolveImmediateActiveDefenseIntercept`，在交汇点即刻令拦截球与目标弹射物偏转并触发拦截结算；`tick` 对未结算主防拦截球或速度平方 > 4 的球解除 4 刻碰撞节流；球与其它弹射物查询框改为 `new AABB(from, this.position()).inflate(contact + 1.0D)` 整段胶囊，主防拦截球接触半径放宽至 0.9D 并跳过球间 id 顺序限制。
- **测试**：新增 `isWithinViewport`、内容值相等/防御性拷贝、`solveIntercept` 迎面/侧飞/静态靶以及源码契约断言；离线全量测试通过；部署 `2.0.0.46.jar` 并移除 `2.0.0.45.jar`。

## 2.0.0.45 —— 修复主动防御球筒 UI 错位与原版空槽轮廓（2026-12-24）

- 修复 `ActiveDefenseTubeScreen` 直接整张 `generic_54.png` 顶部拼接导致的玩家背包框错位：改为标题栏+2 行箱子（0..53）与原版玩家背包（v=126、高 96）两段拼接，GUI 高度 150。
- 修正 `ActiveDefenseTubeMenu` 四个 Y 常量（18 / 36 / 67 / 125），新增 `slotLeftX(int barrels)` 按原版整格公式水平居中（9 联→8 … 1 联→80），并用它替换旧的 `left` 计算。
- 联装数不足 9 时先用原版灰底抹掉多余凹槽，再逐格贴回居中有效的 18×18 原版单槽贴图；空槽轮廓按 `slot.x, slot.y` 原位绘制（不再减 1）；删除重写的 `extractLabels`，消除标题重影。
- 空槽轮廓图已由猫猫替换为 MC 26.3 原版雪球/火药单色轮廓，本版未修改这两张图。
- 新增 `activeDefenseTubeLayout` 布局单测（4 个 Y 常量、5 个槽位 X、源码契约）。

## 2.0.0.44 —— 狱火修复 + 尖啸 PVP + 球/弹射物碰撞 + 主动防御球筒（2026-12-24）

- **狱火修复**：`ProjectileDamageLogic` 新增 `effectiveVolleyAge`；`BallPhysicsCore` 新增 `airburstReleaseTick`/`airburstVolleyId` 并同步 NBT，空爆子球同批免撞改用释放龄与批次 ID；命中实体与方块时把精确撞击点传给狱火溅射。`BallHeatHelper` 新增 4 参重载，方块加热前只对中心位置做一次 `ServerProtectionGuard.canPlaceOrModifyBlock` 检查，批量写热量后统一 `markDirty()`；`ProspectingHeatData` 条目上限扩容至 16384 并新增不标脏的 `addHeatRaw`。
- **尖啸 PVP**：`BallExtraTraits.shouldSkipShriekTargetByPvp` 接入 `shriekSegment`、`shriekImpactOnly`、`shriekPathOnly` 三处生物循环，玩家目标受 PVP 保护拦截。
- **球 ↔ 弹射物碰撞**：`ProjectileDamageLogic` 新增 `computeProjectileDeflection` 沿法线一维弹性解算并保证被保护方向翻转外推；`BallPhysicsCore.collideWithNearbyBalls` 统一同批免撞与主防拦截球旁路，新增与非 `BallProjectile` 的其它 `Projectile` 连续线段碰撞、速度偏转与穿透防护；主动防御拦截成功时结算狱火/脉冲/尖刺/尖啸/头皮屑并按配置扣除 50 点耐久。
- **主动防御球筒**：新增 `ActiveDefenseTubeContents`（Cod​​ec/StreamCodec 注册为 `ModComponents.ACTIVE_DEFENSE_TUBE_CONTENTS`）、`ActiveDefenseBallTubeItem`、`ActiveDefenseTubeMenu`、`ActiveDefenseTubeScreen`、`ActiveDefenseTubeDecorator`、`ActiveDefenseCurioAccess`、`ActiveDefenseSystem`；注册 1/3/5/7/9 联装物品与创造栏、模型/语言/Curios 三槽标签；新增主防配方（7139 铁锭 + 46 活塞 + 2 侦测器）与 4 张联装升级配方；`BallTubeUpgradeRecipe` 合并内容与 500 基础耐久；界面空槽绘制猫猫新绘 7 张贴图中的两张槽位轮廓，右下角装饰器显示弹药组数并做 16×24 越界保护。
- **配置**：新增 `activeDefenseRadius=5.0`、`activeDefenseSpeedMultiplier=10.0`、`activeDefenseInterceptToughnessCost=50`、`activeDefenseMaxSlotStack=2`。
- **测试与部署**：新增 `BallAirburstHellfireBlockHeatTest`、`ActiveDefenseAndDeflectionTest`；离线全量测试构建通过；部署 `2.0.0.44.jar` 并移除 `2.0.0.43.jar`（未修改猫猫已落盘 7 张贴图）。

## 2.0.0.43 —— 【照明】与【荧光】区域融合批量扫描及动态光源网格优化（2026-12-24）

- **【照明】区域融合**：`BallIlluminate.tick` 改为 O(1) 登记进按维度缓冲 `PENDING_BY_DIM`，新增 `LevelTickEvent.Post` 统一处理；同刻按 `(体素键, owner UUID)` 去重并用 `groundCache` 缓存 48 格地面射线；新增 `sampleVoxelKey`、`clusterIntersectingBounds`、`unionBounds` 纯逻辑，按 4 格 pad 将相交区域融合为连通簇，每簇仅 1 次大 AABB 实体查询，`illuminatedThisTick` 去重后每只生物仅施加一次发光效果/刷新到期/变色同步/2 颗阵营粒子。
- **【荧光】动态光源网格融合**：`BallLightManager` 新增 `LIGHT_CELL_SIZE=3`、`LIGHT_HOLD_TICKS=4`、`MAX_LIGHT_UPDATES_PER_TICK=24`、`lightCellKey`、`shouldExpireLightCell`；`tickFluorescence` 改为按维度缓冲登记；`LevelTickEvent.Post` 按 3×3×3 粗网格共享 15 级光源，已有光源仅刷新活跃刻，失覆盖滞留 4 刻后回收，单维度单刻最多 24 次放置/拆除，所有 `setBlock` 使用 flag 2；发光扫描每 5 刻按区域聚类并去重，同批生物仅施加一次。
- **缓存与拖尾限频**：`BallIlluminate`/`BallLightManager` 提供 `clearRuntimeCaches` 并接入 `BallPhysicsCore.clearRuntimeCaches`；`redstoneTrailTick` 对 `isMultishotSide` 子球拖尾间隔由 2 刻降为 6 刻（主球仍为 2 刻）。
- **测试与部署**：新增 `BallLightClusterOptimizationTest` 覆盖聚类/并集、粗网格负坐标与过期判定、全部源码契约；离线全量 285 例通过；部署 `2.0.0.43.jar` 并移除 `2.0.0.42.jar`。

## 2.0.0.42 —— 球筒贴图方向调整（2026-12-24）

- 所有球筒、联装球筒与空爆球筒贴图已逆时针旋转 90°，炮口统一朝向物品栏左上（仅资源贴图调整，未改动 Java 源码）。

## 2.0.0.41 —— 词条联动与 MC 26.3 `damageCooldownTime` 全面修复（2026-12-24）

- **【尖啸】全面联动**：`BallPhysicsCore` 新增 `tryTriggerHellfireOnce(ServerLevel)` 跨包入口；`BallExtraTraits` 新增 `shouldTriggerAncientOnShriekHurt`、`shouldAvoidSameSideByKindness`、`isProtectedByKindness` 与 `shriekHurtWithTraits`，让尖啸路径/落点伤害接入【远古 N】【狱火 X】【唤魔】【电击 N】【熔融】【魔法】【敛财】【封印】【金光闪闪】【招蜂引蝶 N】【尖刺】；路径/落点每次仅首个触发实体允许生成类词条（`pathSpawnUsed/impactSpawnUsed`），粘附冲击波与虚影路径不额外生成实体，并在唤魔移除球后立即中止；尖啸三条生物循环补【善良】同阵营避友。
- **MC 26.3 无敌帧统一**：`shriekHurt` 改为返回 `boolean`，普通与末影龙部件分支在结算前后清零 `damageCooldownTime` 与 `invulnerableTime`（虚影通道同步保存/恢复龙冷却，普通虚影通道走 `hurtWithContext` 返回值）；`BallShockChain` 保存/清零/失败还原 `damageCooldownTime`；`AncientExecutionTracker` 补处决前清零并新增 `onAncientHit(level, ancientThreshold, killer, victim)` 重载；`MobBallSpecials` 改用 `BallWisdomHelper.isInInvulnerableFrame(victim)` 并在 `onDamagePost` 补接【远古 N】。
- **范围词条【善良】避友**：`BallThunder` 的 `release` 范围/单体伤害与 `collect` 候选过滤均跳过同阵营目标；`BallHeatHelper.triggerHellfireSplash` 对同阵营生物跳过热量注入。
- **【滚雪球】合并补齐**：`BallSnowballHelper` 新增 `hasMergeableSpecialTraits`、`mergeHellfire`、`mergeAncientThreshold`；`mergedProfile` 早退改用新判断（覆盖引雷/熔融/狱火/远古等），并合并狱火与远古阈值。
- **【粘附】三缺口修复**：`BallStickHelper` 命中支持 `EnderDragonPart`（原子龙部件清零冷却后还原速度并继续词条）、普通/虚影通道统一走各自无敌帧处理；【封印】补玩家安全门，【敛财】兼容无 LivingEntity 主人的发射器来源。
- **测试与部署**：新建 `BallTraitSynergyRegressionTest` 覆盖纯逻辑全分支与全部源码契约；离线全量 282 例通过；部署 `2.0.0.41.jar` 并移除 `2.0.0.40.jar`。

## 2.0.0.40 —— 修复【智慧】卡在怪碰撞箱内 0 伤害抽搐（2026-12-24）

- **统一可命中门控**：`BallPhysicsCore` 新增 `isPiercingIgnored(Entity)` 与 `canWisdomHitTarget(Entity)`（目标为 null、已在 `piercingIgnoreEntityIds` 或 `canHitEntity` 返回 false 时一律拒绝），并将 `markEntityHitCooldown` 改为包内可见；新增 `wisdomOverlapTicks` 并在 `clearWisdomOrbitState()`、`onHitEntity()` 清锁处归零。
- **全链路接入**：`BallWisdomHelper` 的 `tryWisdomLock`（怪物主人目标分支与主扫描）、`findHigherTierTarget`、`tickOrbit` 的 `switchTarget` 扫描、`steerLockedTarget` 开头有效性检查全部接入 `!ball.canWisdomHitTarget(...)`，避免锁定穿透免疫/不可命中的目标导致每刻 180° 抽搐且 0 伤害。
- **重叠脱离兜底**：`BallWisdomHelper` 新增 `WISDOM_OVERLAP_STALL_LIMIT=3`、`canWisdomLockCandidate`、`shouldReleaseOverlapStall`；`steerLockedTarget` 在制导转向前检测球与目标碰撞箱 `inflate(0.1)` 重叠，连续 3 刻仍重叠则释放锁、`markEntityHitCooldown(target)`、沿远离目标方向以不低于 0.6 的速度弹开并同步；离开重叠则重置计数；`releaseLock`、`lockOnto`、`launchOrbitStrike` 均清零重叠计数。
- **测试与部署**：`BallWisdomIFrameHoverTest` 新增 `canWisdomLockCandidate` 全分支、`shouldReleaseOverlapStall` 阈值与源码契约断言；离线全量 278 例通过；部署 `2.0.0.40.jar` 并移除旧 `2.0.0.39.jar`。

## 2.0.0.39 —— 【智慧】重锁再武装【尖啸】+ 空爆防钻方块 + 粒子清晰度优化（2026-12-24）

- **尖啸重武装**：`BallWisdomHelper` 新增 `WISDOM_SHRIEK_REARM_COOLDOWN_TICKS=4` 与纯函数 `canRearmShriekOnWisdomLock`；`lockOnto` 末尾及 `launchOrbitStrike` 的 free 分支末尾调用 `ball.tryRearmShriekFromWisdom`。`BallPhysicsCore` 新增 `wisdomShriekRearmCount`、`lastShriekTriggerTick` 与 `tryRearmShriekFromWisdom(ServerLevel)`：首次尖啸空放后记录触发刻并清除普通追踪锁，之后被【智慧】重新锁定/转向时在冷却与总次数（封顶 `profile().wisdom()`、含尖啸/非沉默/非展开/非粘附/非喷烟/非回归门禁）校验通过后重置 `shriekFired/shriekDone` 重新武装，避免一次放空永久退化。
- **空爆防钻方块**：`BallTubeLogic` 新增 `AIRBURST_WALL_MARGIN=0.35`、`AIRBURST_MIN_EXPAND_RADIUS=0.25` 与 `clampedAirburstRadius`；`triggerAirburst` 对每个子球方向用 `ClipContext` 探测到方块距离，按墙面安全余量钳制正十二面体展开半径（极近墙保底 0.25 格）；`tick()` 的 `RELEASE` 分支落位前加入 `noCollision` 自由空气兜底（沿 `-releaseDir` 最多退 4 步、每步 0.35 格，仍碰撞回退 `airburstStageOrigin`），防止解除沉默瞬间卡入方块导致尖啸 0 格截断。
- **粒子与测距**：`BallExtraTraits.shriekSegment` 的 `multishotSide` 短段音波粒子密度改为 `Math.max(3, (int) (from.distanceTo(end) / 1.5D))`；`BallWisdomHelper.findShriekWisdomTarget` 统一使用 `candidate.getBoundingBox().getCenter()` 作为测距中心（`isShriekCandidateInRange(point, candCenter, wisdomRadius)` 与距离排序一致）。
- **测试与部署**：`BallShriekWisdomRefractTest` 新增 `canRearmShriekOnWisdomLock` 全分支及源码契约；`BallTubeTest` 新增 `clampedAirburstRadius` 无墙/靠墙/极近保底断言与源码契约；离线全量 276 例通过；部署 `2.0.0.39.jar` 并移除 `2.0.0.38.jar`。

## 2.0.0.38 —— 空爆子球三阶段改造：沉默展开正十二面体 → 顶点停顿 → 原速齐射（2026-12-24）

- **正十二面体几何与阶段纯逻辑**：`BallTubeLogic` 新增 `dodecahedronCircumradius(edgeLength)`（R = a·√3·φ/2，a=2 时约 2.8025 格，20 个顶点恰好 30 条棱长 2.0）、`AirburstStagePhase{EXPANDING,PAUSING,RELEASE}`、`AirburstStageStep` 与 `computeAirburstStageStep`（匀速直线到顶点 → 顶点精确停顿 → RELEASE）。
- **配置**：`Config.ball_tube` 新增 `airburstDodecahedronEdgeLength=2.0`（0.5..16.0）、`airburstExpandTicks=8`（1..100）、`airburstPauseTicks=6`（0..100）及 getter。
- **核心状态机**：`BallPhysicsCore` 新增同步字段 `DATA_AIRBURST_STAGING` 与 `isAirburstStaging/setAirburstStaging`、服务端阶段字段（origin/dir/speed/radius/ticks/expand/pause）与 `startAirburstStaging`；`triggerAirburst` 改为让每颗子球从母球位置沿分配方向启动沉默展开（保留 `multishotSide`、初始耐久及全部属性继承）。
- **tick 三阶段**：紧接 replay 检查后先驱动空爆阶段——客户端按同步速度推进位置并保持无重力/无碰撞；服务端逐刻按 `computeAirburstStageStep` 展开、顶点停顿，RELEASE 时解除沉默/恢复物理重力、清空阶段字段并调用 `shoot` 原速齐射，本刻穿透执行常规 tick 让【尖啸】/【智慧】等词条正常爆发。
- **全链路沉默防护**：`canHitEntity`（自身与对方）、`hitTargetOrDeflectSelf`、`onHit`、`onHitEntity`、`collideWithNearbyBalls`、`canEnterSettledState`、`getAirDrag` 均对 staging 状态生效；实体 NBT 持久化 `rc_airburst_staging` 及 origin/dir/speed/radius/ticks/expand/pause，读档缺 origin/dir 时安全解除沉默。
- **测试与部署**：`BallTubeTest` 新增正十二面体顶点/30 棱几何验证、三阶段步进（8 刻展开 + 6 刻停顿 + RELEASE）与源码契约断言；离线全量 273 例通过；部署 `2.0.0.38.jar` 并移除旧 `2.0.0.37.jar`。

## 2.0.0.37 —— 【尖啸】未被阻挡时射程上限调整为 64 格（2026-12-24）

- `Config.shriek.maxRange` 默认值由 `256.0` 改为 `64.0`（保持可配置范围 `8.0..4096.0`）；`BallExtraTraits.SHRIEK_MAX_RANGE` 常量及注释同步为 `64.0D`，并更新 `FlailHeadEntity` 相关说明，明确未被方块阻挡时沿射线最多 64 格收尾，撞墙仍按实际碰撞点结算与反射。
- 同步测试客户端旧配置 `rotation_craft-startup.toml` 的 `maxRange = 256.0 → 64.0`，避免 NeoForge 保留旧值覆盖新默认值。
- `BallShriekWisdomRefractTest` 增加默认 64 格断言；离线全量 270 例通过。

## 2.0.0.36 —— 修复【尖啸】+【智慧】追踪与折射失效（2026-12-24）

- **远距候选与视线**：`BallWisdomHelper` 新增纯函数 `isShriekCandidateInRange`（严格以当前射线点 `point` 为圆心判断智慧半径）与 `findShriekWisdomTarget`，移除原 `steerToward` 的 64 格发射点距离门，补上从当前射线点到候选包围盒中心的方块视线 `ClipContext` 检测（仅 MISS 可选），保留排除集与 `isBetterCandidate` 优先级排序；`steerToward` 直接委托 `findShriekWisdomTarget` 并返回指向目标胸口中心的单位向量。
- **统一接口**：`BallPhysicsCore` 新增 `public int getWisdomRemainingForShriek()`（未初始化 -1 按 profile 智慧次数计算，最低 0），供尖啸读取本趟智慧折射额度。
- **撞墙反射顺序**：`BallExtraTraits` 新增 `computeShriekPostBounceDir(incomingDir, faceNormal, steeredDir)` 与 `projectOntoSegment`；撞墙时先按入射方向做镜面反射得到离墙起点，再以 `steerPathWithExclude` 判断追踪方向，只有追踪方向确实朝向墙外（dot > 0.05）才采用，否则回退镜面反射，修复先转向后反射导致射回地下/墙内的问题。
- **空中追踪与连锁折射**：重构 `shriek()` 射线循环，维护 `shriekVisited`、`wisdomRefractLeft`、`wisdomRefractTotal = max(SHRIEK_WISDOM_MIN_SEGMENTS, getWisdomRemainingForShriek())`、`maxSteps = maxBounces + total*2 + 2`，每步先检索智慧：
  - 分支 A：当前射线点半径内有未访问目标则直接朝目标胸口夹取并折跃命中、记入 visited、扣折射额度；未撞墙且仍有射程与穿透额度时消耗穿透并推进到目标中心继续连锁下一只；
  - 分支 B：沿当前段胶囊扫描中途进入智慧半径的目标（`projectOntoSegment` 取最小 t、垂直距离 ≤ wisdomRadius、拐点到目标无遮挡），段截断到拐点并以 `triggerImpact=false` 只铺音波路径与路径伤害，下一轮由分支 A 折向贯穿，实现怪群间连锁折射。
- **空中不误爆**：`shriekSegment` 新增 `triggerImpact` 参数，仅 true 时结算落点 10 格范围伤害、debuff、`WARDEN_SONIC_BOOM` 音效与 `shriekBurst` 球壳粒子；空中折射拐点传 false。
- **测试与部署**：新建 `BallShriekWisdomRefractTest` 覆盖反射方向优先级、投影、远距候选范围与源码契约；离线全量 270 例通过；部署 `2.0.0.36.jar` 并移除 `2.0.0.35.jar`。

## 2.0.0.35 —— 粘附、尖刺与逆流虚影独立无敌帧同步适配 MC 26.3 `damageCooldownTime`（2026-12-24）

- **全仓补齐**：同步修复 4 处仍仅操作旧 `Entity#invulnerableTime` 的无敌帧逻辑，全面兼容 MC 26.3 `LivingEntity#damageCooldownTime`：
  - `BallStickHelper.stickStrikeInner`：伤害前同步清零 `living.damageCooldownTime = 0`。
  - `BallStickDamageGuard.onIncomingDamage`：伤害前同步清零 `event.getEntity().damageCooldownTime = 0`。
  - `DripstoneShard`：判断 `living.damageCooldownTime > 0 || living.getInvulnerableTime() > 0`，并保存/清零/失败恢复 `damageCooldownTime`。
  - `PhantomIFrameTracker.hurtWithIndependentIFrames`：在 `try/finally` 前后同步保存/清零/恢复 `target.damageCooldownTime`。
- **测试**：`BallWisdomIFrameHoverTest` 新增 `mc263DamageCooldownContracts` 覆盖上述 4 处源码契约。

## 2.0.0.34 —— 修复 MC 26.3 无敌帧字段迁移导致【智慧】球壳环绕第 0 刻退出的致命问题（2026-12-24）

- **根因定位**：反编译 MC 26.3 `LivingEntity` 字节码确认，原版受伤无敌帧已从 `Entity#invulnerableTime` 迁移至 `LivingEntity#damageCooldownTime`（受伤时置 `20`，`> 10` 拦截伤害）；`Entity#getInvulnerableTime()` 受伤后恒为 `0`，导致 `BallWisdomHelper.tickOrbit` 在进入环绕的第 0 刻就误判无敌帧已结束、立刻退出环绕重击，`BallPhysicsCore.onHitEntity` 的 `targetWasInIFrame` 也恒为 `false`。
- **修复**：`BallWisdomHelper` 新增 `effectiveInvulnerableTicks(damageCooldownTime, entityInvulnerableTime)`、`invulnerableTicksOf(LivingEntity)` 与 `isInInvulnerableFrame(LivingEntity)`，统一取 `Math.max(entity.damageCooldownTime, entity.getInvulnerableTime())`；`BallPhysicsCore.onHitEntity` 改调 `BallWisdomHelper.isInInvulnerableFrame(iFrameCheck)`。
- **测试**：`BallWisdomIFrameHoverTest` 补充 `effectiveInvulnerableTicks` 与 `damageCooldownTime` 源码契约断言。

## 2.0.0.33 —— 【智慧】球壳环绕 3D 散开、丝滑步进与防擦地精修（2026-12-24）

- **平射叉积散开修复**：`BallWisdomHelper.computeOrbitAxis(rel, bounce, seed)` 在叉积退化或接近纯水平（`|cross.normalize().y| < 0.15`）时统一启用 `seed`（黄金角方位角 + 6.3°~18° 倾角 + 奇偶正反旋向）散开，并把最大轨道倾角从 25° 收紧到 18°（`MIN_ORBIT_AXIS_Y=cos(18°)`），彻底避免多球平射时挤在同一条擦地平面。
- **丝滑角步进与防擦地钳位**：新增 `ORBIT_MAX_THETA_PER_TICK=0.135π`（约 24.3°/刻）、`ORBIT_MIN_THETA_PER_TICK=0.18`（约 10.3°/刻），`computeOrbitNextPos` 新增 6 参重载支持 `minY` 底部安全高度钳位（保持 3D 球壳半径严格等于 2.0）；`tickOrbit` 传入 `target.getY() + 0.35D`，并在目标失效/死亡/卸载时同步清理 `clearOrbitStrikeReservation`。
- **环绕免除空气阻力**：`BallPhysicsCore.getAirDrag()` 对 `this.isWisdomOrbiting()` 返回 `1.0F`，消除原版 `applyInertia()` 的 `0.99` 减速导致的客户端/服务端位置偏移与微抖。
- **测试**：更新 `BallWisdomIFrameHoverTest`（18° 倾角、6 个不同 `seed` 的平射轴互不相同、丝滑角速度区间、`minY` 钳位恒定 2.0 半径、近距平滑扩张与新源码契约）。

## 2.0.0.32 —— 【智慧】多球环绕随机轮流突袭 + 3D 散开 + 防互撞（2026-12-24）

- **单目标随机轮流突袭**：`BallWisdomHelper` 新增 `ORBIT_STRIKE_RESERVATION_TICKS=10`、`WISDOM_ORBIT_MAX_TICKS=240`、`selectRandomOrbitStrikerIndex`、`isOrbitStrikerReservationActive` 与按维度隔离的 `ORBIT_STRIKE_RESERVATIONS`（WeakHashMap）预约表；`tickOrbit` 保留 2 格内其他目标转火为最优先，在目标无敌帧结束时从当前环绕该目标的候选球中随机仅派 1 颗 `launchOrbitStrike` 俯冲，其余继续留在 2 格球壳等待下一轮，突袭预约 10 刻内防止重复派球。
- **3D 立体散开**：`computeOrbitAxis` 新增 `seed` 三参重载（两参兼容委托 seed 0），共线退化时按实体 ID 生成倾角约 6°~25°、正反旋向交替的分散轴；`enterOrbit` 使用 `ball.getId()` 计算轴，避免多球同向齐射叠成一颗。
- **禁止环绕球互撞**：`BallPhysicsCore.canHitEntity` 对 `BallPhysicsCore` 分支增加 `this.isWisdomOrbiting() || otherBall.isWisdomOrbiting()` 直接屏蔽；`ballTickPost` 在环绕时跳过 `collideBallsTick()`；`collideWithNearbyBalls` 遍历其他球时跳过任一方处于环绕态的碰撞。
- **命中清理预约**：`onHitEntity` 在 `hurt == true` 且命中 `LivingEntity victim` 时调用 `BallWisdomHelper.clearOrbitStrikeReservation(serverLevel, victim.getUUID())`，让后续目标未被命中时不再被残留预约阻塞。
- **测试**：`BallWisdomIFrameHoverTest` 新增随机索引边界、预约有效期、三参轴分散/正反旋向与源码契约断言；全量 265 例通过。

## 2.0.0.31 —— 修复【智慧】半径 2 格球壳环绕未生效（2026-12-24）

- **智慧次数懒初始化**：`BallPhysicsCore` 新增 `ensureWisdomUsesInitialized()`，在 `rollTraitsOnce()`、`onHitEntity()` 伤害/环绕判定前及 `ballTickPost()` 初始化位置调用；修复首次直击时 `wisdomUsesLeft == -1` 导致 `shouldEnterOrbitAfterHit` 的“仍可追踪”判定恒为 false、无法进入环绕及影响发光倍率的问题。
- **环绕轴倾角钳制**：`BallWisdomHelper.computeOrbitAxis` 在叉积退化时直接返回竖直轴 `(0,1,0)`；并对一般轴把 `|y|` 钳制到 `MIN_ORBIT_AXIS_Y=cos(25°)` 以上，确保轨道平面相对水平面倾角 ≤25°、半径 2 格最低点仅低于目标中心约 0.845 格，杜绝钻地。
- **球壳步进平滑**：`computeOrbitNextPos` 增加径向平滑扩张（`curDist + max(speed, 0.85)` 渐进到半径，最多 1~2 步）并把单刻角步进钳制到 `0.12..0.24π`，保留原始弹开速度存储于 `wisdomOrbitSpeed`，修复无敌帧窗口内大折线/径向瞬移。
- **环绕方块保护与客户端同步**：新增同步字段 `DATA_WISDOM_ORBIT_TARGET_ID`（默认 -1）及 `get/setWisdomOrbitTargetEntityId`、`isWisdomOrbiting`，在 `clearWisdomOrbitState`/`enterOrbit`/`clearOrbit` 维护双端 ID；`shouldIgnoreOrbitCenterCollision` 同时匹配服务端 UUID 与客户端同步 ID；`onHit` BLOCK 分支在 `isSettled()` 之后保护环绕态（翻转环绕轴、安全退墙、清速后 `return`，不触发 bounceOff/扣耐久）；`canEnterSettledState()` 对环绕态返回 false；`ModEntities.BALL` 的 `updateInterval(10)` 改为 `2`。
- **测试**：更新 `BallWisdomIFrameHoverTest`（轴倾角 ≤25°、球壳 2.0 多步稳定、高速单步 ≤0.25π、近距 0.4 格 1~2 步扩张、源码契约）；全量 261 例通过。

## 2.0.0.30 —— 【智慧】升级为「半径 2 格 3D 球壳轨道环绕」机制（2026-12-24）

- **Config.wisdom**：新增 `orbitRadius`（默认 `2.0`，范围 0.5..8.0）与 `orbitSwitchRadius`（默认 `2.0`，范围 0.5..10.0）及 getter `wisdomOrbitRadius()` / `wisdomOrbitSwitchRadius()`。
- **BallPhysicsCore**：新增球壳环绕状态字段 `wisdomOrbitTargetId / wisdomOrbitSpeed / wisdomOrbitAxis / wisdomOrbitTicks / wisdomOrbitFreeReattack / pendingWisdomOrbitTarget / pendingWisdomOrbitFreeReattack`，在 `setSettled(true)` 与 `resetThrowTraitFlags()` 清零；新增 `clearEntityRehitCooldown(Entity)`；三处碰撞门由 2.0.0.29 的无敌帧拦截改为 `shouldIgnoreOrbitCenterCollision`（仅环绕态屏蔽环绕中心，非环绕态正常撞击原版无敌帧高伤叠加）。
- **命中结算**：`onHitEntity` 记录 `targetWasInIFrame`，发光目标倍率延后清零（仅 `hurt == true` 才清 `wisdomUsesLeft/wisdomTargetGlowing`，否则恢复 `wisdomHitMultiplier=1`），命中后按 `shouldEnterOrbitAfterHit` 登记环绕目标（`hurt` 且仍可追踪，或 `!hurt && iFrame` 免费再攻）；反弹路径在 `bounceBack()` 取得真实速度后调用 `enterOrbit`，`friendlyBounced` / 穿透继续 / 破碎分支清空 pending。
- **BallWisdomHelper**：撤除 2.0.0.29 在 `lockOnto` / `steerLockedTarget` 的无敌帧提前 return；新增 `shouldEnterOrbitAfterHit`、`shouldIgnoreOrbitCenterCollision`、`computeOrbitAxis`、`computeOrbitNextPos`、`enterOrbit`、`tickOrbit`、`clearOrbit`；环绕半径 2 格、保留弹开速度且无重力，2 格内近距转火（排除中心/主人/载具/无敌帧/冷却并检查遮挡），无敌帧结束退出环绕并清防粘连冷却后以不低于原速再次锁定攻击（免费再攻分支不额外扣次数）；`stillTracking` 纳入环绕目标。
- **测试与配置**：`BallWisdomIFrameHoverTest` 更新为 2.0.0.30（纯函数分支、球壳半径与步进、源码契约）；全量 261 例通过。测试客户端 TOML 本版无新增配置项需同步。

## 2.0.0.29 —— 优化【智慧】：锁定目标处于无敌帧时保持无重力惯性漂浮、免碰撞伤害（2026-12-24）

- `BallWisdomHelper` 新增纯函数 `isInInvulnerableFrame(int)`（`invulnerableTime > 10`）与 `shouldBlockHitOnLockedIFrame(hasWisdom, isLockedTarget, targetInIFrame, isPhantomReplay)`，以及实体判定 `shouldIgnoreLockedIFrameCollision(ball, target)`（仅带【智慧】、锁定同一目标、目标处于无敌帧且非虚影回放时生效）。
- `BallPhysicsCore` 在 `canHitEntity`、`onHit`（实体碰撞）、`onHitEntity` 三处碰撞入口接入该护栏：无敌帧期间碰撞零伤害、不反弹、不扣耐久、不消耗发光倍率、不解除锁定。
- `lockOnto`：完成锁定记录与成就后，若目标处于无敌帧且非虚影回放，仅开启并保持 `setNoGravity(true)` 后直接 return，不清零/不改速度；`steerLockedTarget`：通过全部存活/加载/视线/超时校验后、转向计算前插入同样的无敌帧分支，仅 `setNoGravity(true)`、`wisdomNoTargetTicks=0`、`wisdomHitGrace=max(...,2)` 后 return，保持无重力惯性漂浮；无敌帧结束后恢复原有制导。转向时若球心与目标胸口 `aim` 几乎重合（`direction.lengthSqr() <= 1e-6`），用兜底单位方向 `(0,-1,0) * speed` 并 `needsSync=true` 确保立刻恢复命中。
- 新建 `BallWisdomIFrameHoverTest`：覆盖无敌帧阈值 11..20/0..10、`shouldBlockHitOnLockedIFrame` 全分支，以及三处碰撞入口、`lockOnto`/`steerLockedTarget` 无敌帧分支无 `Vec3.ZERO` 的源码契约；全量 258 例通过。

## 2.0.0.28 —— 修复联装/空爆球筒发射回响球丢失本体 + 空爆与尖啸协同 + 退墙 bug 修复（2026-12-24）

- **强加载票据与配额**：`BallPhysicsCore` 强加载票据申请改为 `this.returnToOwner && !this.multishotSide`，禁止多重射击/空爆的侧翼分身抢占玩家配额；`Config` 默认 `maxForcedChunksPerPlayer=12`、`maxForcedChunksPerLevel=64`。
- **尖啸射线模拟距离护栏**：`BallExtraTraits.clipToLoadedOnly` 沿途优先要求 `level.isPositionEntityTicking(p)`，起始 16 格内退回 `level.isLoaded(p)` 防误截，避免回响球尖啸把本体送入边缘休眠区块导致丢失。
- **空爆与【尖啸】/【忠诚】协同**：常规空气爆检测增加 `!homingBack && !shriekDone` 防回归途中误爆；`ballTickPre` 尖啸门禁增加 `!airburstSilenced`；尖啸算完 `shriekDone=true` 后若仍处于 `airburstArmed` 且未沉默/未移除/未粘附则立即在落点调用 `triggerAirburst`；`triggerAirburst` 非销毁分支清理 `homingBack=false`、`noPhysics=false`、`setNoGravity(false)`，保留扣除 20 耐久后的剩余耐久供【忠诚】/【空气动力球】沉默本体正常回收。
- **分身回响球粒子降载**：`shriekSegment` 对 `isMultishotSide` 球将 SONIC_BOOM 粒子间隔放宽为每约 2.5 格一颗；`shriekBurst` 新增 `lightweight` 重载，分身球 `points=8`、普通球保持 24；伤害/击飞/效果逻辑不变。
- **退墙修复**：`resolveSafeContactPos` 去掉 `noCollision` 的错误取反，改为返回第一个真正无碰撞的安全候选点。
- **测试与配置**：`BallTubeTest` 新增 2.0.0.28 源码防线断言；全量 255 例通过；同步更新测试客户端 `rotation_craft-startup.toml` 的 `maxForcedChunksPerPlayer=12`、`maxForcedChunksPerLevel=64`。

## 2.0.0.27 —— 空爆延时改为 1 秒 + 同步测试客户端旧配置（2026-12-24）

- `Config.ball_tube.airburstFuseTicks` 默认值由 `80`（4 秒）改为 `20`（1 秒）；`BallTubeTest` 增加默认值 20 的源码断言，并确认 `spreadDegrees` 默认 `10.0D`。
- 同步测试客户端旧配置 `D:\Minecraft\.minecraft\versions\26.3-NeoForge测试\config\rotation_craft-startup.toml`：`spreadDegrees = 15.0 → 10.0`、`airburstFuseTicks = 80 → 20`，防止 NeoForge 保留旧值覆盖新默认值。
- 全量 254 例测试通过。

## 2.0.0.26 —— 空爆子球初速调整为 1 倍基础初速（2026-12-24）

- `Config.ball_tube` 新增 `airburstChildVelocityMultiplier`（double，默认 `1.0`，范围 `0.1..20.0`，注释「空爆子球相对球基础物理初速的倍率」）及 getter `airburstChildVelocityMultiplier()`。
- `BallTubeItem`：母球出膛速度保持 `物理初速 × ballTubeVelocityMultiplier(3.0) × 极速倍率`；空爆子球 `armAirburst` 的重发射初速改为独立按 `profile.physicalVelocity() × airburstChildVelocityMultiplier(1.0) × swiftnessMul` 计算，不再沿用母球的 3 倍初速。
- `BallTubeTest` 补充断言：Config 存在该配置项且默认 `1.0D`；`BallTubeItem` 使用 `Config.airburstChildVelocityMultiplier()` 传入 `armAirburst(ball.getToughness(), airburstChildSpeed)` 且母球仍用 `Config.ballTubeVelocityMultiplier()`；全量 254 例通过。

## 2.0.0.25 —— 移除十一联装、偏转角改回 10°、修复联装配方拴绳漏判 + 新增「空爆球筒」系列（1/3/5/7/9 联装）（2026-12-24）

- **部分 A**：移除 `ball_tube_11` 的物品注册、物品/模型/配方 JSON、附魔标签、创造页与中英文本地化（对应 png 已由美术侧删除）；`Config.ball_tube.spreadDegrees` 默认改回 `10.0`；`BallTubeUpgradeRecipe` 修复 3×2 中 5 号拴绳格 `ry==0&&rx==1` 被误判为空导致联装无法匹配的 bug，并新增 `side` 字段（Codec/StreamCodec）复用同一序列化器支持普通/空爆两套联装配方；现有 4 份普通联装 JSON 补 `"side":"rotation_craft:ball_tube"`；JEI 扩展改为按 `side()/center()/result()` 动态渲染。
- **空爆球筒**：新增 5 件物品 `airburst_ball_tube / _3 / _5 / _7 / _9`（`new BallTubeItem(props..., barrels, true)`，不可堆叠、800 耐久、铁锭修复、UseEffects 免减速），`BATTLE` 创造页按 1/3/5/7/9 展示；`Config.ball_tube` 新增 `airburstChargeCapMultiplier=4`、`airburstChargeCostMultiplier=20`、`airburstFuseTicks=80`、`airburstProximityRadius=3.0`、`airburstToughnessCost=20`。
- **空爆逻辑**：`BallTubeItem` 扩展 `airburst` 字段/三参构造/isAirburst；装药上限 `base*4`（1/3/5/7/9 默认 4096/12288/20480/28672/36864）、单球消耗 `×20` 且仍吃【轻盈】；Tooltip 保持单行装药；空爆球筒生成 `BallPhysicsCore`（含多重射击侧翼球）时调用 `armAirburst(ball.getToughness(), baseSpeed)`（baseSpeed = 物理初速×3×极速），普通球筒不调用。`BallTubeLogic` 新增正二十面体 20 面心单位方向（8 立方顶点 + 12 矩形方向、中心对称）、`AirburstPlan`、`computeAirburstPlan`、`pickAirburstDirections`、`maxCharge`/4 参 `ballWeightCost`。
- **母球空爆机制（BallPhysicsCore）**：持久化字段 `rc_airburst_{armed,silenced,ticks,init_tough,speed}`；`armAirburst`；服务端 tick 引信计数（80 刻）与 3 格近炸扫描（排除主人/旁观/死亡）触发 `triggerAirburst`：按计划生成 1~20 颗 `BallProjectile` 分身子球（`setMultishotSide(true)`、不二次空爆、耐久≤初始、继承伤害/重量/弹性/强弩倍率/穿透/弩源、沿 20 面心方向以 3 倍初速 `shoot` 并加入世界），播放 `BALL_AIRBURST` 音效；永久坚固母球不扣耐久，普通母球扣 20 点（余 0 则 `discard()` 静默销毁，否则清速准备下落进入静止）；`airburstSilenced` 母球在 `canHitEntity`/`onHitEntity`/`onHit`/`consumeDurability`/`burst` 全线拦截（方块碰撞归零速度、不结算伤害/词条/掉落）。
- **资源**：`ModSounds.BALL_AIRBURST` + sounds.json `ball_airburst`（4 条 explode 音量 0.2）；空爆单管 shaped 配方（`I I / ICI / IDI`，C=iron_chain、D=dispenser）与 4 份 airburst 联装升级配方（side=airburst_ball_tube）；3 份附魔标签覆盖普通5件+空爆5件并清除 11 联装；20 份物品/模型 JSON；zh_cn/en_us 增加 5 个空爆名称与 `ball_airburst` 字幕；未改动任何 PNG。
- **测试**：`BallTubeTest` 更新为 10° 角度期望、断言 `ball_tube_11` 彻底清除、验证 `side/center/result` 配方与 5 号拴绳槽修复、空爆 4× 上限/20× 消耗（含轻盈）、正二十面体 20 方向、`computeAirburstPlan` 全分支、`pickAirburstDirections` 无放回，以及 10 贴图/20 模型/10 配方/音效/标签/本地化资源完整性；全量 254 例通过。

## 2.0.0.24 —— 头皮屑收尾清理 + 新武器系列「球筒」与「x 联装球筒（3/5/7/9/11）」（2026-12-24）

- **部分 A 头皮屑收尾**：`BallPhysicsCore.canHitEntity` 对球目标同时跳过 `isDandruffSpraying() || isStickActive()`；彻底移除死字段 `dandruffStickEndTick` 与全部引用，`tryAnchorStickSmoke` 仅保留 `shouldLaunchStickSmoke(dandruffStickStacks, isDandruffSpraying, isPhantomReplay)` 主路径（不满足直接 false）；`BallExtraTraits.shriek` 路径扫描同时过滤正在喷烟/正在粘附的球；`BallStickHelper.stickStrikeInner` 唤魔窃取成功时按 `FLAG_DANDRUFF` 释放攒层并 `startStickSpray` 一次性喷烟；`BasaltSmokeManager` 删除已无调用的 `onStick`、`shouldAnchorStickSmoke`、`syncEmitterPos`，`sprayCountForBurst` 注释修正为最多 120；基础烟幕半径 7~11 保持正常随机。
- **部分 B 球筒系列**：`ModComponents` 新增 `ball_tube_charge`（Codec.INT + VAR_INT）；`ModItems` 注册 `ball_tube / _3 / _5 / _7 / _9 / _11`（均 `stacksTo(1).durability(800).enchantable(1).repairable(IRON_INGOT)`，显式 `UseEffects(true,true,1.0)` 免拉弓减速）；`ModCreativeTabs.BATTLE` 按 1/3/5/7/9/11 展示；`Config` 新增 `ball_tube` 节（chargePerGunpowder=64、maxChargePerBarrel=1024、velocityMultiplier=3.0、cooldownTicks=10、spreadDegrees=15）。
- **BallTubeLogic**（纯逻辑）：火药一次灌满（缺口向上取整）、轻盈重量消耗、15° 中心优先/偶数右偏/多重射击最外侧±不重叠角度表、绕 up 右手旋转 3D 方向（正交化保证任意俯仰精确夹角）、CD 乘算下限 1、联装加权平均耐久。
- **BallTubeItem**：背包火药右键一次灌满 + `BUNDLE_INSERT` 音效（满药拦截）；单行装药 tooltip；右键即射（无上膛）：生存逐颗按重量校验装药，从副手球/球堆与收纳袋选中弹药补齐（不足即停、不白扣弹），写回装药、扣 1 耐久（走 `hurtAndBreak` 吃耐久附魔）、播放 `ModSounds.BALL_TUBE_FIRE`、施加乘算冷却与统计；创造不耗球/药/耐久齐射 `barrels` 颗；出膛位置前推 0.15，多重射击追加最外侧 2 颗 `isMultishotSide=true` 分身球（以第 1 颗真球副本为模板，发成就/不回收/落定碎/正常词条）；初速 = 球物理初速 × 3 × 极速，多发射击分身正确的强弩倍率不重复乘；【诸葛连弩】时 `startUsingItem` + `onUseTick` 冷却结束自动连发，弹药/火药耗尽 stopUsingItem。
- **联动**：`BallAmmo` 新增 5 参 `createProjectile(..., forceMultishotSide)`（4 参委托 `claimSideProjectile()` 零破坏）；`BallAmmoAutoLoader` 新增 `isBallLauncher` 放行球筒自动供弹与切走回收（`CrossbowItem.isCharged` 仅弩判定，LivingGetProjectileEvent 仅弩）；`BallPouchHud` 识别球筒显示弹药 HUD。
- **资源**：`ModSounds.BALL_TUBE_FIRE` + sounds.json 4 条 explode 音量 0.2；单管 shaped 配方 + 5 份 `BallTubeUpgradeRecipe` 自定义升级配方（3×2 摆法、耐久加权均值、装药求和封顶、复制中心附魔/修理成本）+ JEI `ICraftingCategoryExtension` 展示；`enchantable/crossbow`（新建）、`durability`、`vanishing` 全 6 件；12 份物品/模型 JSON；zh_cn/en_us 全部名称、tooltip、字幕；未改动任何 PNG。
- **测试**：新建 `BallTubeTest` 覆盖灌装/重量/角度/3D旋转/CD/耐久/资源标签完整性；`NetherSmokeAndGlowTest` 清理旧断言并加 2.0.0.24 部分 A 防线校验；全量 251 例通过。

## 2.0.0.23 —— 根治 super.tick() 触发 beginStick 后同刻掉进 ballTickPost() 误判落定截胡【粘附】（2026-12-24）

- **P0 根因修复**：`BallPhysicsCore.tick()` 在 `super.tick()` 后立即检查 `BasaltSmokeManager.shouldSkipPostTick(stickActive, isDandruffSpraying, isRemoved)`，任一为真即 return，不再让同刻刚 `beginStick()` 清零速度的球被 `ballTickPost()` 误判落定截胡；尖啸 `shriekExtraSteps` 多步循环同样在循环头与每次 `super.tick()` 后加拦截；`ballTickPost()` 入口再双保险拦截。
- **同类防线补齐**：`enterSettledState` 顶部 `if (this.stickActive) return;`；`tickNoGravityStall` 的 `hovering` 补 `&& !this.stickActive && !this.isDandruffSpraying()`；`collideWithNearbyBalls` 入口跳过 `stickActive`、遍历跳过 `other.isStickActive()`（与既有喷烟保护并列）；`BallExtraTraits.shriek` 路径实体扫描过滤正在喷烟球与同射手 5 刻内齐射球（`sameVolleyGraceBlocksHit`），防尖啸+粘附多重射击出膛即粘兄弟球。
- **BasaltSmokeManager**：新增纯函数 `shouldSkipPostTick`；`startStickSpray` 重排为先用 `SmokeCloud` + 循环 `applyStickBoost` 算出最终增强半径/强度，再播音效、执行云团上限淘汰、以最终大半径 `deflectCloud` 推旧云并发 `BasaltSmokePushPayload`，最后加入列表。
- **测试**：`NetherSmokeAndGlowTest` 新增 `skipPostTickAndP0Defenses`（8 种组合真值表、三处 shouldSkipPostTick 防线、enterSettled/悬空/碰撞/尖啸扫描源码校验、startStickSpray 顺序校验）；全量 243 例通过。

## 2.0.0.22 —— 修复多重射击齐射内讧导致烟幕大小不一 + 彻底拆清【粘附】→【头皮屑】两段式（2026-12-24）

- **齐射保护**：`ProjectileDamageLogic` 新增 `SAME_VOLLEY_GRACE_TICKS=5` 与 `sameVolleyGraceBlocksHit(selfTickCount, otherTickCount, sameOwner)`；同射手刚出膛齐射球前 5 刻互免碰撞/粘附，异射手/超时正常运行；`BallPhysicsCore.canHitEntity` 与 `collideWithNearbyBalls` 均接入该保护，并禁止命中/碰撞正在 `isDandruffSpraying()` 的球（自身喷射时 `collideWithNearbyBalls` 直接返回）。
- **两段式拆分**：`BallStickHelper.stickStrikeInner` 的【头皮屑】分支改为纯攒层 `ball.dandruffTriggered=true; ball.dandruffStickStacks++;`（不再提前 `onStick` 开喷）；`BallPhysicsCore` 新增 `dandruffStickStacks` 字段并在重置/喷射结束清零；`tryAnchorStickSmoke` 优先检查 `BasaltSmokeManager.shouldLaunchStickSmoke`，粘附彻底结束后以攒层数调用 `startStickSpray` 一次性从锚点喷满 5 秒，再置喷射态/锚点/结束刻并按需 pendingBurst；保留外部 `dandruffStickEndTick` 兜底兼容。
- **BasaltSmokeManager**：新增 `shouldLaunchStickSmoke(stickStacks, alreadySpraying, phantomReplay)` 与 `startStickSpray(level, anchorPos, owner, sourceBallId, stacks)`（按 stacks 循环 `applyStickBoost`）；`onStick` 等既有签名保留。
- **onHit 兜底**：`onHit` 顶部喷射早退后立即 `rollTraitsOnce()`（服务端），确保贴脸或第 0 刻碰撞时 `stickTriggered`/`FIRED_TRAITS` 已就绪。
- **测试**：`NetherSmokeAndGlowTest` 新增 `sameVolleyGraceAndStickStacks`（齐射 5 刻边界、异射手、shouldLaunchStickSmoke 各分支、源码接线）并更新旧 onStick 断言；全量 242 例通过。

## 2.0.0.21 —— 统一【粘附】+【头皮屑】触发顺序（方案 A）（2026-12-23）

- **方案 A 顺序**：首次碰撞先进入【粘附】（0.5 秒等待 → 逐刻判定并叠加烟幕），记录云团权威 `sprayEndTick` 到 `dandruffStickEndTick`；粘附结束（次数用完/目标消失/耐久耗尽）时若本趟叠过烟且未到期，球就地锚定（零速度、无重力、不可拾取、同步云团原点）把剩余烟幕喷完；喷完若需破碎（耐久耗尽/多重射击子球/`shatterOnSettle`）再真正 `burst()`，否则粘附沉默球轻弹恢复重力落地；0.5 秒等待内目标消失则 `stickSilenced=true`，此后 `enterSettledState`/`burst` 的普通【头皮屑】4 参判定恒 false 不再复活触发。
- **BasaltSmokeManager**：`shouldStartDandruffSpray` 保留 3 参并委托新增 4 参（含 `stickSilenced`）；新增 `shouldAnchorStickSmoke`、`shouldDetachAfterSpray`、`syncEmitterPos`；`onStick` 改为返回 `SmokeCloud`。
- **BallStickHelper**：从 `detachFromStick` 抽出 `finishStickForSmokeAnchor` 与 `applyStickDetachImpulse`；`detachFromStick` 顶部优先 `tryAnchorStickSmoke`；`stickTick` 扣耐久后增加 `ball.isDandruffSpraying()` 早退；`stickStrikeInner` 头皮屑分支记录 `max(dandruffStickEndTick, cloud.sprayEndTick)`；保留荧光/透镜/养育/尖啸/熔融等其余粘附词条。
- **BallPhysicsCore**：新增 `dandruffStickEndTick` 字段与复位；新增 `tryAnchorStickSmoke(level, forceBurst)`（含 `pendingBurst = forceBurst || multishotSide || shatterOnSettle`、同步发射原点）；喷射到期分支按 `shouldDetachAfterSpray` 轻弹或进入静止；`enterSettledState` 与 `burst` 改用 4 参并加粘附锚定拦截。
- **测试**：`NetherSmokeAndGlowTest` 新增 `stickSmokeOrderingAndSilenceGate`（4 参沉默拦截、3 参委托、锚定/脱离纯逻辑、源码接线校验）；全量 241 例通过。

## 2.0.0.20 —— 根治【头皮屑】粒子上限失效、原版 12288 拒收幽灵泄漏与多球并发哑火（2026-12-23）

- **三层根因**：MC 26.3 `ParticleGroup` 在 SINGLE_QUADS 队列 12288 起按平方概率静默拒收新粒子且不调用 `remove()`；被拒收/被 `clearParticles()` 清掉的粒子永久滞留 `ACTIVE_PARTICLES` 形成幽灵泄漏并反顶活粒子；2.0.0.19 放行多重射击后 3~9 球并发叠加原版粒子更易冲破 12288。
- **服务端层（BasaltSmokeManager）**：新增 `MAX_BURST_PARTICLES_PER_TICK=240`、`MIN_BURST_PARTICLES_PER_CLOUD=12`；`sprayCountForBurst` 精简为 `clamp(round(radius*5.0*intensityScale),32,120)`（半径 9/强度 1 每 2 刻 45 颗，50 波 2250 颗）；新增纯函数 `scaleBurstCounts(demands,tickBudget,minPerCloud)`；`onServerTick` 先收集本刻满足 `now <= sprayEndTick && (now-sprayStartTick)%2==0` 的云团与需求，统一预算公平分配后发送 S2C 包，保证多球并发每团有烟且单刻总量受控；新增 `isStaleClientParticle` 心跳判定。
- **客户端层（BasaltAshParticle）**：`MAX_ACTIVE_PARTICLES=6000`（距原版 12288 保留 6288+ 余量）、`MAX_SPAWN_PER_CLIENT_TICK=360`；新增 `spawnClientTick/lastTickClientTick/tickedOnce` 心跳字段与 `pruneStaleParticles`（2 刻未 tick 判拒收幽灵、3 刻停滞判残留，暂停 nowTick 不增不误杀，回收时置 `removed=true` 并移出集合）；`spawnBurst` 先清理幽灵、按客户端刻限流 360，逐粒子 FIFO 淘汰最老粒子；保持 0.28~0.44 尺寸、4 帧贴图、随机旋转、lifetime 2400、虚空清理、末 20 刻淡出与推开逻辑不变。
- **测试**：`NetherSmokeAndGlowTest` 新增 `burstBudgetScaleAndStaleHeartbeat`（scaleBurstCounts 空/负/单球/3球零削减/9球比例/32球保底与总量、isStaleClientParticle 各分支含暂停、常量源码校验）并同步旧数值断言；全量 240 例通过。

## 2.0.0.19 —— 修复多重射击子球无法触发【头皮屑】与【唤魔】（2026-12-23）

- **【头皮屑】放行多重射击子球**：`BallPhysicsCore.burst()` 破碎前拦截条件移除 `&& !this.multishotSide`（保留 `&& !this.isPhantomReplay()`），多重射击射出的玄武岩/含头皮屑组合子球同样先锚定原地喷满 5 秒烟幕再碎裂；喷射期不可拾取、破碎时 `!this.multishotSide` 仍阻止掉材料与变形，零刷球漏洞。
- **【唤魔】放行多重射击子球**：`BallPhysicsCore` 命中窃取附魔条件与 `BallStickHelper` 粘附判定均移除 `multishotSide` 限制（保留 phantom 拦截）；新增纯逻辑 `BallEvocation.canAttemptEvocation(hasEvocation, multishotSide, phantomReplay)` 并接入两处调用，多项测试可验证。
- **其余下界新球**：狱火、下界合金【远古】、荧石【照明】+【荧光】本就不拦截 multishotSide，核查确认保持现状。
- **测试**：`NetherSmokeAndGlowTest` 新增 `multishotAllowsDandruffAndEvocation`（多发射击放行/虚影回放拦截的纯逻辑与源码条件校验）；全量 239 例通过。

## 2.0.0.18 —— 【头皮屑】精简单球喷烟量 + FIFO 淘汰防新球哑火（2026-12-23）

- **精简单波喷射量**：`BasaltSmokeManager` 新增纯函数 `sprayCountForBurst(radius, intensityScale) = clamp(round(max(0,radius)*7.5*max(0,intensityScale)), 48, 180)`；`onServerTick` 改为每 2 刻发 1 波（`(now - cloud.sprayStartTick) % 2 == 0`），普通半径 7~11 每波 52~82 颗，粘附增幅后视觉更猛且单波封顶 180，避免单球瞬间占满粒子池导致新球哑火。
- **FIFO 淘汰**：`BasaltAshParticle.ACTIVE_PARTICLES` 由 IdentityHashMap 集合改为 `LinkedHashSet`（严格插入顺序、add/remove/队头淘汰 O(1)）；`MAX_ACTIVE_PARTICLES` 设为 10000；`spawnBurst` 达上限时 `while (size >= MAX) ACTIVE_PARTICLES.iterator().next().remove()` 淘汰最老粒子，保证新球 100% 流畅喷烟；尺寸微调为 `0.28F + random*0.16F`（0.28~0.44 格）。
- **测试**：`NetherSmokeAndGlowTest` 新增 `sprayCountPerWaveSimplifiedAndFifo`（半径9/强度1→68 在 60~75 且 50 波远低于 10000、增幅更高且封顶 180、下限 48、LinkedHashSet/FIFO/0.28 尺寸/每 2 刻发包源码校验）并更新旧断言；全量 238 例通过。

## 2.0.0.17 —— 【头皮屑】修复粒子半空消失（落地再消 + 防原版队列驱逐）（2026-12-23）

- **粒子寿命与淡出**：`BasaltAshParticle` 寿命由 300 刻提升至 2400 刻（2 分钟安全兜底），任何高度（含粘附 32 格大烟幕）都能完整落到地面；阶段二增加虚空防泄漏 `if (y < level.getMinY() - 8) remove()`；移除半空 `progress > 0.85F` 淡出，改为仅寿命最后 20 刻（`age > lifetime - 20`）线性淡出。
- **防粒子池驱逐**：`MAX_ACTIVE_PARTICLES` 提升为 12000；`spawnBurst` 达上限改为硬拦截 `break`，不再概率降采样，避免冲破 MC 原版 16384 粒子池把半空老粒子挤掉。
- **服务端烟幕尾时长**：`BasaltSmokeManager` 新增纯函数 `tailTicksForRadius(radius) = min(2400, max(400, ceil(radius*2/FALL_PER_TICK)+60))`；`SmokeCloud` 构造、`applyStickBoost`、`deflectCloud`（半径增大时）统一使用 `sprayEndTick + tailTicksForRadius(radius)` 更新 `expireTick`，遮挡轮廓陪伴最上方粒子降落到底。
- **测试**：`NetherSmokeAndGlowTest` 新增 `tailTicksForRadiusMatchesRadius`（11 半径≥660、32 半径在 1920~2400、0/-5→400、超大→2400，粒子寿命/上限/虚空/末 20 刻淡出/硬拦截源码校验）并更新旧断言；全量 237 例通过。

## 2.0.0.16 —— 修复【粘附】对【头皮屑】增幅未生效 + 粒子尺寸回调（2026-12-23）

- **粘附增幅修复**：`BasaltSmokeManager.MAX_CLOUD_RADIUS` 放宽至 `32.0D`，新增 `STICK_RADIUS_STEP=2.5D`、`STICK_INTENSITY_STEP=0.30D`、`MAX_INTENSITY_SCALE=2.5D`；`SmokeCloud` 新增 `intensityScale=1.0D`，`emitterPos` 去掉 final（仅 `onStick` 跟随粘附球位置更新，`deflectCloud` 新烟推旧烟仍严禁修改）；新增 `applyStickBoost(cloud, ballPos, now, sprayTicks)`，同步扩半径/强度并更新 emitterPos/cloudCenter/sprayEndTick/topY/expireTick/lastTick；`onStick` 已有同源活跃云团直接增幅，首次粘附 `startSpray` 后紧接再 `applyStickBoost` 一次；喷射计数改为 `clamp(round(radius*26*intensityScale), 180, 520)`，使增幅可见。
- **粒子尺寸回调**：`BasaltAshParticle` 尺寸从 `0.48~0.84` 回调为 `0.26F + random*0.16F`（0.26~0.42 格），保留 4 帧不规则贴图、随机初始旋转、Y 极轴等面积均匀采样与 1.5 秒/格缓降。
- **测试**：`NetherSmokeAndGlowTest` 新增 `stickBoostAccumulatesToCap`（首次粘附 +2.5 半径/+0.30 强度并同步发射原点、连续 50 次累加至 32/2.5 封顶、`deflectCloud` 不改 emitterPos/sprayEndTick/topY）；全量 236 例通过。

## 2.0.0.15 —— 【头皮屑】4 帧不规则火山灰烟雾贴图 + 消除水平过密带（2026-12-23）

- **4 帧贴图切换**：`particles/basalt_ash.json` 改为 `rotation_craft:basalt_ash_0..3`（设计侧新绘 4 张 16×16 不规则烟絮，旧 basalt_ash.png 已删）；生成粒子随机 `sprites.get(random.nextInt(4), 3)`；构造时赋予随机初始旋转 `roll = oRoll = random*2π`，消除视觉重复规律。
- **消除水平过密带**：阶段一撞到地面或实心方块立即终止喷射（`spraying=false` 且速度全部归零），随后进入阶段二缓降/落地消失，不再贴地水平滑行堆积；`spawnBurst` 改以 Y 为极轴的标准等面积三维球面采样（`dy ∈ [-1,1]`、`horiz=sqrt(1-dy²)`、`dx=horiz cosθ`、`dz=horiz sinθ`），`targetDist=radius*random^0.42`，上/下/侧面/内部均匀饱满。
- **密度微调**：`BasaltSmokeManager` 每刻计数改为 `Mth.clamp(round(radius*26), 180, 300)`。
- **测试**：`NetherSmokeAndGlowTest` 新增 `fourFrameTextureAndUniformSphere`（4 帧全部存在且无 generic_0/big_smoke、Y 极轴采样 20 万样本上下半球/赤道带/高纬带比例均衡、源码旋转/采样/撞地终止/密度断言）并更新旧断言；全量 235 例通过。

## 2.0.0.14 —— 【头皮屑】粒子边长×3 + 恢复完整球体喷射 + 消除推开球壳感（2026-12-23）

- **粒子边长×3**：`BasaltAshParticle` 尺寸改为 `0.48F + random*0.36F`（0.48~0.84 格），仍用纯 `minecraft:generic_0` 与原版银灰白雪配色。
- **恢复完整 3D 球体喷射**：`spawnBurst` 移除贴地 `dy<0` 折返逻辑/`nearGround` 检测；阶段一向下粒子碰到地面或竖直受阻时仅 `yd=0` 保留水平速度贴地扩散（水平受阻分量归零），不再提前切阶段二，直至速度衰减完毕或喷满 18 刻后转入 1.5 秒/格缓降。
- **消除推开球壳感**：`BasaltSmokeManager.onServerTick` 删除前 20 刻每 5 刻重复发送 `BasaltSmokePushPayload`，仅保留 `startSpray` 新建烟幕时 1 次推开包；新增纯函数 `softPushShift(dist, affectRadius, baseRand01)`（近处 1.5~3.7 格、远处 0.3~1.0 格、半径外 0，falloff 下限 0.15）；`BasaltAshParticle.pushParticles` 对 `age>=6` 旧粒子按 `shift` 用 `sprayInitialSpeed(shift, DRAG)` 赋初速并切入阶段一，方向在径向归一化基础上叠加 3D ±0.28 随机湍流后重新归一化，不瞬移/不重置寿命。
- **测试**：`NetherSmokeAndGlowTest` 新增 `softPushShiftNoShell`（近多远少、半径外 0、随机钳制、非递增、内圈最小推力>外圈最大推力、源码无 nearGround/sinceStart 校验）并更新旧断言；全量 234 例通过。

## 2.0.0.13 —— 【头皮屑】纯放大火山灰粒子填满区域 + 下降速度改 1.5 秒/格（2026-12-23）

- **粒子贴图回归纯单帧**：`particles/basalt_ash.json` 仅保留 `"minecraft:generic_0"`（移除 big_smoke_0/3/6/9）。
- **纯放大火山灰粒子**：`BasaltAshParticle` 100% 使用 `sprites.first()`；尺寸 `0.16F + random*0.12F`（0.16~0.28 格）；颜色恢复原版玄武岩三角洲银灰雪系（80% `0xB8B0C0~0xDCD7E2`、20% `0x8A8490~0xA29BA8`）；`baseAlpha=0.88~1.0`；保留贴地折返、球心高速喷射、O(1) 活粒子集合、9500 软上限与新球风源放射推开旧粒子逻辑。
- **下降速度双端 1.5 秒/格**：`BasaltSmokeManager.FALL_PER_TICK` 改为 `public static final double = 1.0D / 30.0D`；`BasaltAshParticle` 阶段二 `yd = -1.0D/30.0D`，撞地检测阈值改为 `Math.abs(y-y0) < 1.0D/60.0D`。
- **喷射量**：`BasaltSmokeManager` 每刻喷射计数改为 `Mth.clamp(round(radius*22), 160, 260)`。
- **测试**：`NetherSmokeAndGlowTest` 新增 `smokePureAshAndFallSpeed`（json 仅 generic_0 且不含 big_smoke、FALL_PER_TICK 精确 1/30、粒子源码尺寸/颜色/速度校验）并更新旧 big_smoke 断言；全量 233 例通过。

## 2.0.0.12 —— 【头皮屑】浓烟幕视觉升级 + 彻底解耦喷射原点与空气粒子推开（2026-12-23）

- **烟幕状态解耦**：`SmokeCloud` 拆分固定 `emitterPos`（喷射原点，绝不被新球移动/重置/打断）、`cloudCenter`（遮挡判定中心）、`sprayStartTick`；`startSpray` 对新旧重叠旧烟仅调用 `deflectCloud` 轻推 `cloudCenter` 并小幅扩大 `radius`（上限 24），绝不改 `emitterPos`/`sprayEndTick`/`topY`；`DeflectCloud` 为纯逻辑供单测。
- **风源与脉冲**：推开包改为 `BasaltSmokePushPayload(freshPos, 0,0,0, fresh.radius+4)` 以新球喷射点为风源；新球喷射前 20 刻内每 5 刻额外发轻推脉冲；喷射包一律从 `emitterPos` 发射，密度提升为 `clamp(round(radius*18),130,220)`。
- **浓烟幕双层粒子**：`basalt_ash.json` 改为 5 帧组合（`generic_0` + `big_smoke_0/3/6/9`）；`BasaltAshParticle` 65% 浓密柔雾团（`big_smoke_*`，0.48~0.82 格，`0x9C95A6~0xC6BECF`，baseAlpha 0.56~0.78）、35% 细腻火山灰雪花（`generic_0`，0.08~0.14 格，`0xD0C8D8~0xECE6F2`，baseAlpha 0.90~1.0）；阶段二严格 `yd=-1/60` 摇曳缓降、落地即消、寿命 300、末 15% 基于 baseAlpha 淡出；`spawnBurst` 贴地检测（下方 0.6 格非空气时把向下 dy 折返压平重归一化）。
- **性能与推开**：`ACTIVE_PARTICLES` 改 `Collections.newSetFromMap(new IdentityHashMap<>())`；活粒子软上限 `9500`（超限按比例跳过）；`pushParticles` 以新球风源为原点、跳过 `age<6` 粒子、对半径内旧粒子沿径向施加约 3~5.5 格漂移的脉冲并短暂回阶段一（不瞬移/不重置寿命）。
- **测试**：`NetherSmokeAndGlowTest` 新增 `smokeDeflectPreservesEmitter`（emitterPos/sprayEndTick/topY 不变、仅 cloudCenter/radius 变化、贴图 generic_0+big_smoke、粒子性能护栏源码校验）；全量 232 例通过。

## 2.0.0.11 —— 【头皮屑】火山灰烟幕粒子与喷射动力学全面重做（2026-12-23）

- **贴图改原版火山灰**：`particles/basalt_ash.json` 改为 `"minecraft:generic_0"`（与原版 white_ash/ash 一致），不再使用旧 mod 贴图（本次未改任何 png）。
- **轻量 S2C 网络包**：新增 `network/BasaltSmokeSprayPayload`（x,y,z,radius,count）与 `network/BasaltSmokePushPayload`（旧中心→推动向量+affectRadius），在 `ModNetwork` 注册 `playToClient`；客户端处理经 `client/BasaltSmokeClientBridge`（`@OnlyIn(Dist.CLIENT)`）隔离，专用服务端零客户端类加载。
- **粒子外观与动力学重做**：`BasaltAshParticle` 尺寸 `0.055~0.10`；颜色 80% 柔和银灰白雪 `0xB8B0C0~0xDCD7E2`、20% 柔和浅灰 `0x8A8490~0xA29BA8`；生成于球心 0.2 格微球内、等面积球面方向、`targetDist=radius*cbrt(rand)`；阶段一初速 `sprayInitialSpeed(targetDist,0.84)`、每刻阻尼 0.84、`hasPhysics=true`、速度²<0.015² 或满 18 刻或碰撞切阶段二；阶段二严格 `yd=-1/60`（3 秒/格）+ `xd/zd` 摇曳 0.008、落地/受阻移除、寿命 300 刻末 15% 淡出；维护 `ACTIVE_PARTICLES`，`remove()`/切换维度清理；`pushParticles` 对旧烟幕范围内活粒子施加向外脉冲并短暂切回喷射态；提供 `spawnBurst` 静态入口并缓存 SpriteSet。
- **服务端烟幕升级**：`BasaltSmokeManager.sprayInitialSpeed` 纯逻辑；喷射期间每刻用 `PacketDistributor.sendToPlayersNear(...,64,...)` 发送喷射包（`count=clamp(round(radius*8),50,110)`）替代旧 `sendParticles`；喷射开始及每 10 刻播放 `FIRE_EXTINGUISH`（音量 0.12F、音调 1.6F）；新烟推开旧烟时发送 `BasaltSmokePushPayload`。
- **测试**：`NetherSmokeAndGlowTest` 新增 `smokeSpraySpeedAndTexture`（drag=0.84 等比级数总行程=targetDist 误差<1e-4、`minecraft:generic_0`、payload 注册与客户端桥接校验）；全量 231 例通过。

## 2.0.0.10 —— 修复 hasTrait 漏映射【头皮屑】【荧光】+ 同步喷射状态 + 荧石球明黄色拖尾（2026-12-23）

- **根因修复**：`BallPhysicsCore.hasTrait(...)` 补全 `TRAIT_DANDRUFF → FLAG_DANDRUFF`、`TRAIT_FLUORESCENCE → FLAG_FLUORESCENCE`，并将映射逻辑抽到纯逻辑类 `BallTraitMapping`（`BallPhysicsCore.hasTrait` 改为 `public static` 委托），`ownedTraits()`/`traitFired` 不再永远扫不到这两条，【头皮屑】破碎/静止前拦截与【荧光】正常激活。
- **喷射状态同步**：`BallPhysicsCore` 新增同步数据 `DANDRUFF_SPRAYING`（`defineSynchedData` 默认 false），提供 `isDandruffSpraying()/setDandruffSpraying(boolean)`，所有启动/结束喷射处改为同步写入；客户端喷射期间使用同步状态冻结、不走客户端 `onHit`/拾取判断。
- **荧石球拖尾**：`redstoneTrailTick()` 增加静止即停发（`if (this.isSettled()) return;`）；新增 `illuminateTrailColor(boolean hasFluorescence, int tint)` 纯逻辑（Core 保留 public static 委托至 `BallIlluminate`）：带【荧光】的球/组合球为明黄色系 `0xFFEE22/0xFFF244/0xFFE010`，其余红石保持红色系 `0xFF2020/0xFF4020/0xE01010`。
- **防漏测试**：`NetherSmokeAndGlowTest` 新增 `hasTraitMapping`（【头皮屑】【荧光】与既有 LOOSE/EVOCATION/ILLUMINATE/MONEY 映射回归 + Core public static 委托校验）与 `illuminateTrailColors`（明黄/红两套颜色与越界 tint），并修正 2.0.0.9 状态机测试的同步字段名；全量 230 例通过。

## 2.0.0.9 —— 【头皮屑】喷射烟幕统一设在静止与破碎前（状态机改造）（2026-12-23）

- **状态字段**：`BallPhysicsCore` 新增 `dandruffPendingBurst`（false=喷完静止 / true=喷完真正破碎）与 `dandruffAnchorPos`（喷射锚定位置），`resetThrowTraitFlags` 同步重置。
- **破碎前拦截**：`burst()` 顶部（尖刺/音效/掉落/discard 之前）：喷射中且未到结束刻直接 return；首次触发 `FLAG_DANDRUFF && TRAIT_DANDRUFF && !isPhantomReplay && !multishotSide` 时置 `dandruffTriggered/dandruffSpraying/dandruffPendingBurst=true`、记录锚点与 `sprayEndTick`、清零速度/滚动、`setNoGravity(true)`、启动烟幕并 return 暂缓破碎。
- **静止前拦截**：`enterSettledState` 对称启动喷射（`dandruffPendingBurst=false`、记录锚点、`setNoGravity(true)`），暂缓 `setSettled(true)`。
- **喷射期间锚定物理**：`tick()` 顶部（`super.tick()` 前）以 `BasaltSmokeManager.sprayAction` 纯状态机驱动：喷射中持续 `setPos(anchor)`、速度归零、`tickCount++`、维持荧光光源并直接 return（不执行常规物理/碰撞）；到期后清空喷射/锚点、恢复重力，`pendingBurst` 为真则立即 `burst()`，否则 `enterSettledState(null)` 正式静止。
- **防重复碰撞与拾取**：`onHit` 顶部、`interact` 右键捡起与 `playerTouch` 在 `dandruffSpraying` 期间直接返回，喷射破碎前 5 秒无法被碰撞触发或白嫖拾取。
- **纯逻辑与测试**：`BasaltSmokeManager` 新增 `SprayAction`（NONE/HOLD/SETTLE/BURST）、`sprayAction(...)` 与 `shouldStartDandruffSpray(...)`；`NetherSmokeAndGlowTest` 新增 `dandruffStateMachine` 验证静止前/破碎前拦截、喷满 5 秒转移与单趟仅触发一次；全量 228 例通过。

## 2.0.0.8 —— 补齐玄武岩球与荧石球的球标签 + 防漏单测护栏（2026-12-23）

- **标签补齐**：`data/rotation_craft/tags/item/balls.json` 与 `balls/solid.json` 末尾追加 `rotation_craft:basalt_ball`、`rotation_craft:glowstone_ball`（2.0.0.7 实际漏写），被 `cuttable.json` 引用后切石机与 JEI 自动识别。
- **测试护栏**：`NetherSmokeAndGlowTest` 新增 `ballTagsCoverNewBalls`，直接读取两份标签并断言 `hellfire_ball`、`magic_quartz_ball`、`netherite_ball`、`basalt_ball`、`glowstone_ball` 全部同时存在。
- **结果**：全量 227 例通过，构建部署 2.0.0.8。

## 2.0.0.7 —— 魔法石英附魔去重 + 数值调整 + 照明静止失效 + 玄武岩球【头皮屑】& 荧石球【荧光】（2026-12-23）

- **附魔书 Tooltip 去重**：`BallEvocation.appendBookTooltip` 删除手动遍历 `STORED_ENCHANTMENTS` 的循环，仅保留 `evocation.book_hint` 提示行（原版 `ItemStack.addDetailsToTooltip` 已自动渲染储存附魔）；组合球继承 `BallItem` 同享去重。
- **数值与狱火球**：圆石5 / 铁6 / 钻石8 / 下界合金11 / 铜6 / 滴水石4 / 回响25；狱火球移除 `FLAG_LOOSE`（去【松散】）。
- **照明静止失效与染色到期**：`BallPhysicsCore` 主 tick 的【照明】条件增加 `&& !this.isSettled()`；新增 `ModAttachments.ILLUMINATE_EXPIRE_TICK`（long，服务端内部），`BallIlluminate.tick` 每刻在区域内记录 `gameTime + illuminateGlowTicks()`；`onEntityTickPost` 通过纯函数 `shouldClearIlluminateColor` 在未发光或到期（即使 `GLOWING` 仍存在）时把 `ILLUMINATE_COLOR` 归零；效果移除/到期也清到期刻。
- **新球与特性**：`ModItems` 新增 `BASALT_BALL` / `GLOWSTONE_BALL`；`BallBehavior` 新增 `FLAG_DANDRUFF = 1<<16`、`FLAG_FLUORESCENCE = 1<<17` 及 `hasDandruff()/hasFluorescence()`，玄武岩球（伤害4/重量6/弹性3/蓄力5/稀有14/无坚固【头皮屑】/BASALT 音）、荧石球（伤害1/坚固20/重量5/弹性3/蓄力3/稀有10/【照明】【荧光】/GLASS 音）；`BallChanceTrait` 新增 `DANDRUFF`/`FLUORESCENCE`（1<<24/25）并纳入 `PER_THROW`；`BallPhysicsCore` 新增 `TRAIT_DANDRUFF`/`TRAIT_FLUORESCENCE` 映射；切球索引追加 24 玄武岩 / 25 荧石，`BallFragments` 与 `Ball3DModels.KEYS` 同步；`BallTooltip` 头皮屑三参（带 desc.dandruff）、荧光两参（无 Shift 描述）。
- **全链路资源**：新增两颗球的配方（十字 `45682`：玄武岩/荧石粉各 4 边+1 中心）、`balls` 与 `balls/solid` 标签、物品/模型/3D(q1-q4)/弩/流星锤/半球/四分片/组合分片 `24..25` 全部 JSON；`ball_half/ball_quarter/combo_ball`（8 处分发）追加 24/25，`flail.json` 与 `crossbow.json` 追加 basalt/glowstone；中英语言新增 4 个名称键 + 头皮屑/荧光词条键（无 desc.fluorescence）。所有贴图沿用设计侧已落盘 png，未改动任何 png。
- **【头皮屑】火山灰烟幕**：新增 `ModParticles.BASALT_ASH` + `particles/basalt_ash.json` + 客户端 `BasaltAshParticle`（3 秒/格匀速下降 `-1/60`、无重力、水平快速阻尼、实体碰撞立即移除、寿命300、末20%淡出）；`RotationCraftClientModBus` 注册 provider；新增 `BasaltSmokeManager`：烟幕半径 7~11 随机、喷射 100 刻、顶部遮挡面喷射后按 1/60 下降、重叠推开/扩半径（上限 24、单维上限 32 团）、每刻 24~40 颗粒子、纯几何 `isBlockedByCloud`；监听 `LivingChangeTargetEvent` 阻断被烟幕挡住的仇恨变更，每 5 刻扫描烟幕内/视线被挡的 `Mob` 清除 `getTarget`/`ATTACK_TARGET`/`NeutralMob` 愤怒；`BallPhysicsCore` 在 `enterSettledState` 首次触发原地喷射并悬停至喷射结束才静止，`burst()` 未触发时原地起独立烟幕；`BallStickHelper` 每次粘附叠加喷射/半径/延时。
- **【荧光】动态光源 + 持续普通发光**：新增 `BallLightManager`：仅替换空气或静态水源为 15 级 `Blocks.LIGHT`（绝不覆盖实体方块），球移动/破碎/拾取/移除/维度卸载立即还原旧状态，每 10 刻兜底清理；`BallPhysicsCore.tick()` 在 `!isTough()` 早退前调用，每 5 刻对半径 `fluorescenceGlowRadius=5` 内活体（排除 owner）施加 `GLOWING`（`fluorescenceGlowTicks=100`），不触碰 `ILLUMINATE_COLOR`；`BallStickHelper` 粘附时同样刷新光源与发光。
- **配置**：`Config` 新增 `basaltSmokeMinRadius=7.0`、`basaltSmokeMaxRadius=11.0`、`basaltSmokeSprayTicks=100`、`fluorescenceGlowRadius=5.0`、`fluorescenceGlowTicks=100`。
- **测试**：新增 `NetherSmokeAndGlowTest`（烟幕几何遮挡/7 球伤害与新球属性/特性与 Tooltip/照明到期/接入与配置校验）并适配旧索引测试，全量 226 例通过。

## 2.0.0.6 —— 【融化】上限单独放行 + 方块火焰粒子修复 + 重写【远古】斩杀消散粒子（2026-12-23）

- **【融化】上限放行**：`BallHeatHelper.ballMaxHeat/clampBallHeat` 新增 4 参 meltThreshold 重载（旧 3 参委托 meltThreshold=0）：带【狱火X】仍优先锁死 X；其他球基础上限 `heatLivingMax`，带【融化】阈值（如冰球【融化500】）单独放行至 `max(实体上限, meltThreshold)`；`BallPhysicsCore.maxHeat()` 传入 `p.meltThreshold()`。
- **方块火焰粒子修复**：粒子调度与传导步长 dt 解耦（每 5 刻独立执行）；预算改为 48 包；轮转起点 `(gameTime/5) % total`；火焰优先两趟环形扫描（先 `heat >= heatScalding` 火焰，再用 `5.0F <= heat < heatScalding` 烟雾补位），仅真正发送时计预算、跳过地下/低温不占额度；上方遮挡判定改为 `!isSolidRender()`（草/花/雪片/铁轨下方可正常冒火）。
- **【远古】斩杀消散粒子重写**：新增双端安全 `ModParticles` 注册 `ANCIENT_PIXEL`（`SimpleParticleType(false)`）并在 `RotationCraft` 构造注册；新增 `assets/rotation_craft/particles/ancient_pixel.json` 与客户端 `AncientPixelParticle`（SingleQuadParticle，1 像素 0.032 / 2 像素 0.058 锐利方块、真实取色、hasPhysics=false、gravity=0、向上加速 0.014 上限 0.42、水平阻尼 0.96、寿命 14~26、前 60% 不透明后 40% 淡出缩小、低亮下限）；`RotationCraftClientModBus` 通过 `RegisterParticleProvidersEvent.registerSpriteSet` 注册 provider。
- **`AncientExecutionClientFx` 重写**：移除 DustParticleOptions；全图遍历贴图（alpha<=128 过滤，ARGB.red/green/blue 取色）缓存 `PALETTE_CACHE`，读不到资源时回退 `DynamicTexture.getPixels()`；资源包重载在 `RotationCraftClient` 清空色板缓存；每刻按碰撞箱体积生成 10~28（普通人型约 14）个彩色像素粒子；维护上一刻处决实体快照，死亡/移除时额外爆发 60~90 个冲天消散粒子。
- **测试**：`HeatConductionTest` 新增融化上限用例（冰球 500 可累积到 500、普通球 200、狱火+冰球锁 50、负值归零、兼容重载），全量 221 例通过。

## 2.0.0.5 —— 球热量上限锁定（狱火球锁 X / 其他球与实体同上限）（2026-12-23）

- **纯逻辑上限**：`BallHeatHelper.ballMaxHeat(hasHellfire, hellfireValue, entityMaxHeat)` 与 `clampBallHeat(...)` —— 带【狱火X】的球上限锁死 X（完整狱火球【狱火50】=50.0F），其他球上限 = `Config.heatLivingMax()`（默认 200.0F），负值钳制回 0。
- **全部写入口封顶**：`BallPhysicsCore` 新增 `maxHeat()`；`setHeatValue` 用 `min(heat, maxHeat())` 并保持 ≥0；`addHeat`/`addConductedHeat` 用 `Math.min(maxHeat(), heat + amount)`；`resetThrowTraitFlags`、`setItem`、`readAdditionalSaveData`（含旧存档 `rc_heat`）在保底 `hellfireInitialHeat` 后同样经 `maxHeat()` 封顶，狱火球精准锁死在 X，普通球无法突破 200。
- **测试**：`HeatConductionTest` 新增上限锁定用例（狱火50、组合【狱火25】、普通200、负值归零、叠加不超限），全量 220 例通过。

## 2.0.0.4 —— 热量传导系统性能优化 + 狱火球长期恒温热源（2026-12-23）

- **方块热循环零实体查询**：`BallHeatHandler.onServerTick` 改为纯方块 6 邻居传导快路径（预创建 `MutableBlockPos`、`Long2FloatOpenHashMap` blockDeltas、6 元素原始数组、`level.isRaining()` 不下雨短路、5 参 `heatMediumOf` 重载、`clearCache` 同步清 `CONDUCT_MEDIUM_CACHE`）；删除 `scaldPlayersStandingOnHotBlocks` 全热方块实体查询，烫脚与方块→实体导热反转到 `onEntityTick`/`conductBallHeat` 的实体侧，按 `isNearHotChunk` O(1) 索引决定是否进入。
- **热区块索引与防雪崩**：`ProspectingHeatData` 维护 `Long2IntOpenHashMap chunkCounts`（新增/移除/反序列化重建，`isNearHotChunk` 查 3×3 区块），`MAX_ENTRIES` 降至 2048；`setHeatAndClean`/`addConductedHeat`/`applyConductedDeltaRaw` 满表拒绝新建，仅 `addHeat` 允许直接遍历 `entries` 淘汰最旧（移除全表 HashMap 拷贝）；`BallHeatConduction` 新增 `MIN_LIVE_HEAT=0.5`、`MIN_SPREAD_SOURCE_HEAT=2.0`、`MIN_SPREAD_DIFF=1.0`、低热归零、向 0 热冷邻居扩散门槛、封闭同温石头兜底冷却、`blockStepTicks`（≤256→2、≤1024→4、否则 10）与 `computeBlockSixFaceStep` 零分配快路径。
- **弹性步长**：方块按活跃数自适应 dt（仅 `gameTime % dt == 0` 步进、速率按 dt 放大）；实体与球固定 dt=4（`tickCount % 4 == 0`），每秒散热速率与 dt=1 一致；实体邻居紧贴查询合并为单次 `getEntities(self, bb.inflate(SHELL), ...)` 并按中心相对位置归面。
- **粒子预算**：方块粒子仅 `heat >= 5.0`、仅上方一格为空气时发射、每 5 刻、`MAX_BLOCK_PARTICLES_PER_BURST=32` 按步长抽样硬上限。
- **狱火球恒温热源**：`BallPhysicsCore.setItem`/`resetThrowTraitFlags` 按 `hellfireInitialHeat` 保底为 `hellfireThreshold`（完整狱火球 50.0F、组合球【狱火X】为 X），`addAdditionalSaveData`/`readAdditionalSaveData` 持久化 `rc_heat`（读取后同样保底）；`BallHeatConduction` 新增 5 参 `computeSixFaceStep(..., preserveSelfHeat, faces)`（环境散失全 0、自身热量不因导热减少但照常向更冷目标输热）；`conductBallHeat` 对 `hasHellfire()` 启用 preserveSelfHeat，仅非恒温球写回扣减自身热量；外部 `setHeatValue`/`tryClearHeat` 仍可用。
- **测试**：`HeatConductionTest` 新增 6 例（dt=1/2/4/10 每秒同速率与守恒收敛、MIN 常量与防雪崩门槛、地下封闭冷却、blockStepTicks 分档、preserveSelfHeat 恒温 50 与目标单调收敛不反超、初始热量 50/X），全量 219 例通过。

## 2.0.0.3 —— 狱火球合并 + 热量传导系统重写（2026-12-23）

- **狱火球合并**：移除 `netherrack_ball` / `magma_ball`，新增 `hellfire_ball`（伤害5/坚固20/重量6/弹性2/蓄力3/稀有16/【松散】/【狱火50】/SoundType.STONE）；配方改为 `["MNM","NMN","MNM"]`（岩浆块 M + 下界岩 N，产出 1）；切球索引前移至 24 颗（21 狱火 / 22 魔法石英 / 23 下界合金），`BallFragments.sources/SHORT_NAME/SHORT_ID`、`Ball3DModels.KEYS` 同步，删除 24 号切片/组合分片与全部 netherrack/magma JSON，重建 hellfire 整套物品/模型/3D/弩/流星锤/分片/组合分发与语言；移除 `FLAG_HIGH_HEAT`、`hasHighHeat`、`BallChanceTrait.HIGH_HEAT`、`TRAIT_HIGH_HEAT` 及全部高热分支与旧配置 `highHeatTransferAmount`。
- **【狱火X】数值类词条**：`Fragment.scaled` 均分、`plus` 相加、`floor` 向下取整、`withThresholds` 保留 out.hellfire、`combineQuad` 份数≥1 取 floor 和、`comboProfileRaw` 写回；命中实体/方块每趟一次 `shouldTriggerHellfireOnHit` → 置 `hellfireIgnited = true` 后 `triggerHellfireSplash(level, ball, X)` 向半径 5 格球形内全实体与非空气方块注入 X 热量（球/生物/其它实体与方块保护检查齐全）+ 熔岩泼洒粒子（LAVA/FALLING_LAVA/FLAME）与 BLAZE_SHOOT；删除旧“热量满阈值/静止满阈值”触发与 `igniteHellfire`；`Config` 删除 `hellfireHeatTransferAmount` 只留 `hellfireIgniteRadius=5.0`；【狱火】不再阻止外部导热/引雷清零（`tryClearHeat` 去拦截），仅在球自身 `canNaturalDecay=false` 时禁止空气/水/雨自然散失。
- **热量系统重写**：新增纯逻辑 `BallHeatConduction`（介质倍率 AIR1/RAIN5/WATER20/DIRT5/STONE10/METAL50/OTHER2；实体导热 5+5×金属甲件数；热量只能从高到低；能量守恒；加热钳制；多步单调收敛；0 热量不开启散热）；`ProspectingHeatData` 新增 `isEmpty/snapshot/addConductedHeat/setHeatAndClean/contains/lastHeatedTickAt/heaterAt`；`BallProspecting` 新增 `countMetalArmorOnly/heatMediumOf`（独立缓存）；`BallHeatHandler` 重写为每刻六面薄壳（0.05 格）传导：玩家/生物/非生物实体、球实体（`ballHeatTick` 经 `conductBallHeat`）、世界方块（双缓冲写回、方块上限、矿石爆破、粒子与烫脚保留），移除旧 1 秒宽限后 0.2 衰减与 5 刻 settle 逻辑；`BallPhysicsCore` 新增 `lastHeatedTick`、`addConductedHeat`（不刷新宽限期），`addHeat` 刷新，`setHeatValue` 钳制>=0并复位引雷边沿，`tryClearHeat` 直接清零复位边沿；`BallHeatHelper.checkExternalHeatThresholds` 供传导/爆发即时结算融化/引雷（不触旧静止狱火）。
- **测试**：更新 `NetherBallsLogicTest`、新增 `HeatConductionTest`（7 例覆盖空气/雨/介质/实体倍率/高到低/守恒收敛/狱火不自然散失/0 热量），全量 213 例通过。

## 2.0.0.2 —— 【狱火100】热量爆发改版 + 5 条下界词条粘附适配与非生物/球实体粘附修复（2026-12-23）

- **【狱火】爆发改版**：狱岩球 `.withHellfire(100)`（Tooltip 自动显示【狱火100】）；保留「热量永不降低」守卫（`canApplyHeatChange` / `tryClearHeat`）与单次触发逻辑。`Config` 移除 `hellfireIgniteTicks`，新增 `hellfireHeatTransferAmount`（默认 150.0，0~1000），`hellfireIgniteRadius` 保持 5.0 并更新注释。`BallHeatHelper.igniteHellfire` 重写：半径 5 格球形范围内所有实体（球实体 `addHeat(150)` + 立即 `checkExternalHeatThresholds`、生物遵守 PVP 保护、其它非生物实体同样加 `PROSPECTING_HEAT`/`LAST_HEATED_TICK`/点燃）与非空气方块（球形筛选 + 区块加载 + 保护检查后 `ProspectingHeatData.addHeat(..., 150, ...)`）注入 150 热量，保留 FLAME/LAVA 粒子与火焰音效；所有调用点先置 `hellfireIgnited = true` 防多球链式递归。
- **粘附修复**：`BallStickHelper.stickTick` 允许非生物实体/球实体目标存活时持续贴附（仅判 `target == null || !isAlive || isRemoved`）。
- **5 条下界词条粘附适配**：`stickStrikeInner` 生物分支新增【远古N】（伤害命中后 `AncientExecutionTracker.onAncientHit`）、【高热】（无视落地条件加 50 热 + 点燃）、【唤魔】（`BallEvocation.tryStealEnchantment` 成功即 return）；非生物/球实体目标新增【高热】传热（球走 `addHeat` + 阈值结算，其它加附件热量）；方块粘附新增【高热】方块加热（保护检查 + `ProspectingHeatData`）；C 段新增【狱火】每刻强制 `igniteHellfire`（先置位防递归）；【耐热】被动生效注释标注。
- **测试**：`NetherBallsLogicTest` 新增 2.0.0.2 断言（狱火100/旧50清理/配置150/守卫保留/链式先置位/粘附存活判定/5 词条适配），全量 211 例通过。

## 2.0.0.1 —— Tooltip 精简与【远古】局部染红、【高热】全实体传热、组合球分片模型补齐（2026-12-23）

- **Tooltip 清理**：【狱火】【高热】【唤魔】不再显示多余 Shift 说明（仅保留常显词条行）；【耐热】保留 `真（合）金不怕火炼` Shift 描述；【远古】改为单行文本，仅 `远古（0:15）` 由 `effectWithDuration` 局部染红，删除拆行 warningLine、整行 RED 与额外 detailLine；中英语言删除 5 个不再使用的键并改写 `entry.ancient` 为 `%1$s / %2$s` 单行格式。
- **【高热】全实体传热**：`BallHeatHelper.checkExternalHeatThresholds` 供外部热源加热球后立刻结算融化/引雷/狱火阈值（静止球亦可触发）；`BallPhysicsCore.onHitEntity` 在 hurtServer 之前对任意实体传热 —— 命中球实体走 `addHeat` + 立即阈值结算，命中生物保留 PVP 保护，命中非生物实体（矿车/船/盔甲架等）同样写入 PROSPECTING_HEAT + LAST_HEATED_TICK 并超过点燃阈值续燃。
- **组合球切片模型**：新增 16 个 `combo_piece_21..24_{1..4}.json`（分别映射 netherrack/magma/magic_quartz/netherite 的 quarter 贴图）；`items/combo_ball.json` 的 gui 与 fallback 共 8 处 combo_slot select 全部补齐 when 21..24 分发。
- **测试**：`NetherBallsLogicTest` 新增外部热源阈值结算（含耐热免疫融化/狱火单次引雷）；`BallTooltipTest` 新增 Tooltip 规则/语言键与组合球分片模型/8 处下发覆盖测试；全量 210 例通过。

## 2.0.0.0 —— 下界维度篇：4 颗新球、5 条新词条、【远古】药水与处决、【引雷】边沿单次触发（2026-12-23）

- **新球（4 颗）**：狱岩球【松散】【狱火50】、熔岩球【松散】【高热】、魔法石英球【魔法】【唤魔】、下界合金球（fireResistant）【穿甲】【耐热】【远古50】；物品注册、配方、切球来源（下标 21..24）、短名/半成品/弩/流星锤/3D 模型、标签与双语语言全部接入；创造栏与 JEI 自动展示。
- **词条模型**：BallProfile 新增 `FLAG_HIGH_HEAT / FLAG_EVOCATION / FLAG_HEAT_RESISTANT` 与 `hellfireThreshold / ancientThreshold` 字段及 helper；BallFragments 全链路透传（阈值切开不缩放、组合取最高；耐热通过 flags 组合 100% 生效且不进 PER_THROW）；BallChanceTrait 新增 HIGH_HEAT / EVOCATION；BallTooltip 补齐 5 条新词条常显与 Shift 描述。
- **【狱火】+【引雷】改造**：BallPhysicsCore 统一 addHeat/tryClearHeat/setHeatValue，带【狱火】拒绝任何降热（含引雷清零）；引雷改为 `shouldTriggerThunder` 满热边沿单次触发，无狱火清零后可再劈、有狱火整趟只劈一次；【狱火】满热冒火焰粒子，命中实体/方块或静止时单次点燃半径 5 格（豁免投掷者、遵守 PVP 保护）。
- **【高热】**：未落地命中实体/方块直接传递 50 热量（实体受 heatLivingMax 封顶，方块经 ProspectingHeatData 加热）；触地那一刻（dir==UP / onGround / settled）仍先加温再置 hasTouchedGround；熔岩粒子持续散发。
- **【唤魔】**：新增 BallEvocation —— 附魔书态判定、`BallAmmo.isBall` 首行拦截（不可手扔/弩/球堆/切石机/流星锤/发射器），BallItem.isFoil 与附魔书 tooltip，命中概率窃取 1 条附魔并生成附魔书态掉落物；BallAnvilHandler 新增附魔书态按原版规则合并（canEnchant、互斥、同级未满 +1）。
- **【耐热】+【远古】**：火/岩浆伤害免疫（球实体 fireImmune + hurtServer、BallHeatHelper 跳过融化、ItemEntity 掉落物经 EntityInvulnerabilityCheckEvent 防火）；ModEffects 注册 AncientEffect（负面，伤害最终 +level%），新增自定义伤害类型 ancient_execution 及其 bypass 标签与中英死亡文本；AncientExecutionTracker 命中赋予/升级【远古】，达到阈值触发永久每秒流失 10% 初始最大生命值处决（附件持久化 + 唯一属性修饰符 + 最后一滴血真伤斩杀/兜底死亡，死亡与重生清理）；客户端 AncientExecutionClientFx 生成纹理取样消散尘埃粒子。
- **配置**：hellfireIgniteRadius=5.0 / hellfireIgniteTicks=100 / highHeatTransferAmount=50.0 / evocationStealChance=0.02 / ancientDurationTicks=300 / ancientDrainPercentPerSec=0.10。
- **测试**：新增 NetherBallsLogicTest（狱火/引雷/高热/唤魔/耐热/远古/碎片透传），全量 207 例通过。

## 2.0.0.49 —— 修复部分球投掷 0 消耗耐久并增加每趟保底扣 1 点护栏（2026-12-25）

- `ProjectileDamageLogic` 新增 `shouldApplyMinimumThrowCost`：仅有限坚固、本趟未扣过、未空爆沉默、非虚影、非锤头时要求保底扣 1 点。
- `BallPhysicsCore` 新增并同步 NBT 字段 `durabilityConsumedThisThrow`；两处 `consumeDurability`、拦截即时结算与 `triggerAirburst` 扣耐久后均置位。
- 修补显性漏扣：`shriekLand` 弹性 0/无面时清零速度后补 `consumeDurability("尖啸")`；`bounceOffEntity` 末尾补 `consumeDurability("反弹")`。
- 新增 `ensureMinimumThrowDurabilityCost()`，并在 `enterSettledState`、`giveTo`、`hurtServer` 隐藏血量归零掉落前调用；`BallReturnHelper.deliverToOwner` 交付前同样调用，碎裂则直接 return 不再交付/掉落完整球。
- `ActiveDefenseSystem` 非 `BallPhysicsCore` 弹药回退构造 `BallProjectile` 时补齐 damage/weight/toughness/bounce。
- 新增 `BallThrowDurabilityCostTest`；离线全量测试通过；部署 `2.0.0.49.jar` 并移除 `2.0.0.48.jar`。

## 2.0.0.48 —— 支持球堆装填主动防御球筒（2026-12-25）

- `ActiveDefenseTubeContents` 新增 `ballCountInSlot`：球堆按内部球列长度计数，普通球按堆叠数计数；`ammoPairs` 按实际球数计算；`consumeOnePair` 识别球堆并逐颗取出最低耐久的一颗，剩余球重新封装为球堆（空则清空），普通球保持原逻辑，同时扣 1 个火药。
- `ActiveDefenseTubeMenu` 新增 `computeClusterInsertCount` 与 `tryInsertFromClusterIntoSlot`：上行球槽允许放入不超过每格上限的球堆，右键拆入 1 颗、左键/Shift 批量拆入至上限，按空槽/已有球堆/普通球三种情形合并或转普通堆叠，并从来源球堆扣减；重写 `clicked` 拦截球堆点击，升级 `quickMoveStack` 支持球堆批量分流，阻止大球堆被原版点击硬塞。
- 新增拆入数量全分支与源码契约单测；离线全量测试通过；部署 `2.0.0.48.jar` 并移除 `2.0.0.47.jar`。

## 2.0.0.47 —— 拦截碰撞即时扣除耐久、不坚固球即时碎裂与完整命中效果（2026-12-25）

- `ProjectileDamageLogic` 新增 `InterceptDurabilityResult` 与 `computeInterceptDurability`：永久坚固 `-1` 不扣不碎，不坚固 `<=0` 碰撞即碎，有限坚固扣除 `1 + max(0, extraCost)`，归零即碎。
- `BallPhysicsCore` 新增 `tryTriggerHellfireOnceAt(level, hitPos)`，原 `tryTriggerHellfireOnce` 委托到球当前位置；重写 `handleActiveDefenseIntercept`：先补掷骰并同步位置，补全【狱火】【脉冲】【尖刺】【尖啸】【引雷】【粘附】、本球材质命中音与拦截音；按上述判定即时扣除耐久/碎裂，碎裂时发送 `ParticleTypes.ITEM` 粒子并调用 `burst()`，未碎裂的【头皮屑】启动标准 5 秒喷烟，移除旧的 `tryAnchorStickSmoke` 与 `consumeDurability` 调用。
- 即时拦截与其它弹射物偏转现在同时设置 `hasImpulse`（26.3 以反射兼容字段，实际以 `setDeltaMovement` + `needsSync` 为保证）、`needsSync`，并对被拦敌方【智慧】球清零 `wisdomLockedTargetId` / `wisdomLockedTicks`。
- 新增拦截耐久全分支与源码契约单测；离线全量测试通过；部署 `2.0.0.47.jar` 并移除 `2.0.0.46.jar`。

## 2.0.0.46 —— 修复主动防御球筒计数显示与解析预判即时拦截（2026-12-25）

- **计数显示/同步**：`ActiveDefenseTubeDecorator.DECORATION_HEIGHT` 由 24 改为 18，新增 `isWithinViewport`，快捷栏槽位恢复显示；颜色显式 `0xFFFFFFFF` / `0xFFAAAAAA`。`ActiveDefenseTubeContents` 紧凑构造对非空 ItemStack 做 `.copy()`，并按槽位长度与 `ItemStack.isSameItemSameComponents` + count 重写 `equals/hashCode`。`ActiveDefenseTubeMenu` 容器维护 `liveSlots` 镜像，get/remove/set/setChanged/clear 全部即时 `syncToStack()` 并 `playerInventory.setChanged()`，修复 Shift 合并堆叠时不写回组件的问题。
- **拦截重构**：`ActiveDefenseSystem` 新增解析预判 `solveIntercept` 与 `InterceptSolution`，移除 `scale(2.0D)` 硬编码；单弹射物按 UUID 永久只尝试一次（200 刻清理超过 1200 刻旧记录）；完整过滤静止箭、已落定/空爆/拦截球、钓鱼钩、经验瓶、友方弹射物与受保护的玩家弹射物；原版弹药回退 `new BallProjectile`；计算交汇点，`timeTicks <= 1.25` 时撒 5 颗 CLOUD 轨迹粒子并立即结算偏转/词条/额外 50 点耐久，否则交给无节流连续扫掠；同一刻允许多个目标逐一拦截。
- **碰撞扫掠**：`BallPhysicsCore` 新增 `resolveImmediateActiveDefenseIntercept`，在交汇点即刻令拦截球与目标弹射物偏转并触发拦截结算；`tick` 对未结算主防拦截球或速度平方 > 4 的球解除 4 刻碰撞节流；球与其它弹射物查询框改为 `new AABB(from, this.position()).inflate(contact + 1.0D)` 整段胶囊，主防拦截球接触半径放宽至 0.9D 并跳过球间 id 顺序限制。
- **测试**：新增 `isWithinViewport`、内容值相等/防御性拷贝、`solveIntercept` 迎面/侧飞/静态靶以及源码契约断言；离线全量测试通过；部署 `2.0.0.46.jar` 并移除 `2.0.0.45.jar`。

## 2.0.0.45 —— 修复主动防御球筒 UI 错位与原版空槽轮廓（2026-12-24）

- 修复 `ActiveDefenseTubeScreen` 直接整张 `generic_54.png` 顶部拼接导致的玩家背包框错位：改为标题栏+2 行箱子（0..53）与原版玩家背包（v=126、高 96）两段拼接，GUI 高度 150。
- 修正 `ActiveDefenseTubeMenu` 四个 Y 常量（18 / 36 / 67 / 125），新增 `slotLeftX(int barrels)` 按原版整格公式水平居中（9 联→8 … 1 联→80），并用它替换旧的 `left` 计算。
- 联装数不足 9 时先用原版灰底抹掉多余凹槽，再逐格贴回居中有效的 18×18 原版单槽贴图；空槽轮廓按 `slot.x, slot.y` 原位绘制（不再减 1）；删除重写的 `extractLabels`，消除标题重影。
- 空槽轮廓图已由猫猫替换为 MC 26.3 原版雪球/火药单色轮廓，本版未修改这两张图。
- 新增 `activeDefenseTubeLayout` 布局单测（4 个 Y 常量、5 个槽位 X、源码契约）。

## 2.0.0.44 —— 狱火修复 + 尖啸 PVP + 球/弹射物碰撞 + 主动防御球筒（2026-12-24）

- **狱火修复**：`ProjectileDamageLogic` 新增 `effectiveVolleyAge`；`BallPhysicsCore` 新增 `airburstReleaseTick`/`airburstVolleyId` 并同步 NBT，空爆子球同批免撞改用释放龄与批次 ID；命中实体与方块时把精确撞击点传给狱火溅射。`BallHeatHelper` 新增 4 参重载，方块加热前只对中心位置做一次 `ServerProtectionGuard.canPlaceOrModifyBlock` 检查，批量写热量后统一 `markDirty()`；`ProspectingHeatData` 条目上限扩容至 16384 并新增不标脏的 `addHeatRaw`。
- **尖啸 PVP**：`BallExtraTraits.shouldSkipShriekTargetByPvp` 接入 `shriekSegment`、`shriekImpactOnly`、`shriekPathOnly` 三处生物循环，玩家目标受 PVP 保护拦截。
- **球 ↔ 弹射物碰撞**：`ProjectileDamageLogic` 新增 `computeProjectileDeflection` 沿法线一维弹性解算并保证被保护方向翻转外推；`BallPhysicsCore.collideWithNearbyBalls` 统一同批免撞与主防拦截球旁路，新增与非 `BallProjectile` 的其它 `Projectile` 连续线段碰撞、速度偏转与穿透防护；主动防御拦截成功时结算狱火/脉冲/尖刺/尖啸/头皮屑并按配置扣除 50 点耐久。
- **主动防御球筒**：新增 `ActiveDefenseTubeContents`（Cod​​ec/StreamCodec 注册为 `ModComponents.ACTIVE_DEFENSE_TUBE_CONTENTS`）、`ActiveDefenseBallTubeItem`、`ActiveDefenseTubeMenu`、`ActiveDefenseTubeScreen`、`ActiveDefenseTubeDecorator`、`ActiveDefenseCurioAccess`、`ActiveDefenseSystem`；注册 1/3/5/7/9 联装物品与创造栏、模型/语言/Curios 三槽标签；新增主防配方（7139 铁锭 + 46 活塞 + 2 侦测器）与 4 张联装升级配方；`BallTubeUpgradeRecipe` 合并内容与 500 基础耐久；界面空槽绘制猫猫新绘 7 张贴图中的两张槽位轮廓，右下角装饰器显示弹药组数并做 16×24 越界保护。
- **配置**：新增 `activeDefenseRadius=5.0`、`activeDefenseSpeedMultiplier=10.0`、`activeDefenseInterceptToughnessCost=50`、`activeDefenseMaxSlotStack=2`。
- **测试与部署**：新增 `BallAirburstHellfireBlockHeatTest`、`ActiveDefenseAndDeflectionTest`；离线全量测试构建通过；部署 `2.0.0.44.jar` 并移除 `2.0.0.43.jar`（未修改猫猫已落盘 7 张贴图）。

## 2.0.0.43 —— 【照明】与【荧光】区域融合批量扫描及动态光源网格优化（2026-12-24）

- **【照明】区域融合**：`BallIlluminate.tick` 改为 O(1) 登记进按维度缓冲 `PENDING_BY_DIM`，新增 `LevelTickEvent.Post` 统一处理；同刻按 `(体素键, owner UUID)` 去重并用 `groundCache` 缓存 48 格地面射线；新增 `sampleVoxelKey`、`clusterIntersectingBounds`、`unionBounds` 纯逻辑，按 4 格 pad 将相交区域融合为连通簇，每簇仅 1 次大 AABB 实体查询，`illuminatedThisTick` 去重后每只生物仅施加一次发光效果/刷新到期/变色同步/2 颗阵营粒子。
- **【荧光】动态光源网格融合**：`BallLightManager` 新增 `LIGHT_CELL_SIZE=3`、`LIGHT_HOLD_TICKS=4`、`MAX_LIGHT_UPDATES_PER_TICK=24`、`lightCellKey`、`shouldExpireLightCell`；`tickFluorescence` 改为按维度缓冲登记；`LevelTickEvent.Post` 按 3×3×3 粗网格共享 15 级光源，已有光源仅刷新活跃刻，失覆盖滞留 4 刻后回收，单维度单刻最多 24 次放置/拆除，所有 `setBlock` 使用 flag 2；发光扫描每 5 刻按区域聚类并去重，同批生物仅施加一次。
- **缓存与拖尾限频**：`BallIlluminate`/`BallLightManager` 提供 `clearRuntimeCaches` 并接入 `BallPhysicsCore.clearRuntimeCaches`；`redstoneTrailTick` 对 `isMultishotSide` 子球拖尾间隔由 2 刻降为 6 刻（主球仍为 2 刻）。
- **测试与部署**：新增 `BallLightClusterOptimizationTest` 覆盖聚类/并集、粗网格负坐标与过期判定、全部源码契约；离线全量 285 例通过；部署 `2.0.0.43.jar` 并移除 `2.0.0.42.jar`。

## 2.0.0.42 —— 球筒贴图方向调整（2026-12-24）

- 所有球筒、联装球筒与空爆球筒贴图已逆时针旋转 90°，炮口统一朝向物品栏左上（仅资源贴图调整，未改动 Java 源码）。

## 2.0.0.41 —— 词条联动与 MC 26.3 `damageCooldownTime` 全面修复（2026-12-24）

- **【尖啸】全面联动**：`BallPhysicsCore` 新增 `tryTriggerHellfireOnce(ServerLevel)` 跨包入口；`BallExtraTraits` 新增 `shouldTriggerAncientOnShriekHurt`、`shouldAvoidSameSideByKindness`、`isProtectedByKindness` 与 `shriekHurtWithTraits`，让尖啸路径/落点伤害接入【远古 N】【狱火 X】【唤魔】【电击 N】【熔融】【魔法】【敛财】【封印】【金光闪闪】【招蜂引蝶 N】【尖刺】；路径/落点每次仅首个触发实体允许生成类词条（`pathSpawnUsed/impactSpawnUsed`），粘附冲击波与虚影路径不额外生成实体，并在唤魔移除球后立即中止；尖啸三条生物循环补【善良】同阵营避友。
- **MC 26.3 无敌帧统一**：`shriekHurt` 改为返回 `boolean`，普通与末影龙部件分支在结算前后清零 `damageCooldownTime` 与 `invulnerableTime`（虚影通道同步保存/恢复龙冷却，普通虚影通道走 `hurtWithContext` 返回值）；`BallShockChain` 保存/清零/失败还原 `damageCooldownTime`；`AncientExecutionTracker` 补处决前清零并新增 `onAncientHit(level, ancientThreshold, killer, victim)` 重载；`MobBallSpecials` 改用 `BallWisdomHelper.isInInvulnerableFrame(victim)` 并在 `onDamagePost` 补接【远古 N】。
- **范围词条【善良】避友**：`BallThunder` 的 `release` 范围/单体伤害与 `collect` 候选过滤均跳过同阵营目标；`BallHeatHelper.triggerHellfireSplash` 对同阵营生物跳过热量注入。
- **【滚雪球】合并补齐**：`BallSnowballHelper` 新增 `hasMergeableSpecialTraits`、`mergeHellfire`、`mergeAncientThreshold`；`mergedProfile` 早退改用新判断（覆盖引雷/熔融/狱火/远古等），并合并狱火与远古阈值。
- **【粘附】三缺口修复**：`BallStickHelper` 命中支持 `EnderDragonPart`（原子龙部件清零冷却后还原速度并继续词条）、普通/虚影通道统一走各自无敌帧处理；【封印】补玩家安全门，【敛财】兼容无 LivingEntity 主人的发射器来源。
- **测试与部署**：新建 `BallTraitSynergyRegressionTest` 覆盖纯逻辑全分支与全部源码契约；离线全量 282 例通过；部署 `2.0.0.41.jar` 并移除 `2.0.0.40.jar`。

## 2.0.0.40 —— 修复【智慧】卡在怪碰撞箱内 0 伤害抽搐（2026-12-24）

- **统一可命中门控**：`BallPhysicsCore` 新增 `isPiercingIgnored(Entity)` 与 `canWisdomHitTarget(Entity)`（目标为 null、已在 `piercingIgnoreEntityIds` 或 `canHitEntity` 返回 false 时一律拒绝），并将 `markEntityHitCooldown` 改为包内可见；新增 `wisdomOverlapTicks` 并在 `clearWisdomOrbitState()`、`onHitEntity()` 清锁处归零。
- **全链路接入**：`BallWisdomHelper` 的 `tryWisdomLock`（怪物主人目标分支与主扫描）、`findHigherTierTarget`、`tickOrbit` 的 `switchTarget` 扫描、`steerLockedTarget` 开头有效性检查全部接入 `!ball.canWisdomHitTarget(...)`，避免锁定穿透免疫/不可命中的目标导致每刻 180° 抽搐且 0 伤害。
- **重叠脱离兜底**：`BallWisdomHelper` 新增 `WISDOM_OVERLAP_STALL_LIMIT=3`、`canWisdomLockCandidate`、`shouldReleaseOverlapStall`；`steerLockedTarget` 在制导转向前检测球与目标碰撞箱 `inflate(0.1)` 重叠，连续 3 刻仍重叠则释放锁、`markEntityHitCooldown(target)`、沿远离目标方向以不低于 0.6 的速度弹开并同步；离开重叠则重置计数；`releaseLock`、`lockOnto`、`launchOrbitStrike` 均清零重叠计数。
- **测试与部署**：`BallWisdomIFrameHoverTest` 新增 `canWisdomLockCandidate` 全分支、`shouldReleaseOverlapStall` 阈值与源码契约断言；离线全量 278 例通过；部署 `2.0.0.40.jar` 并移除旧 `2.0.0.39.jar`。

## 2.0.0.39 —— 【智慧】重锁再武装【尖啸】+ 空爆防钻方块 + 粒子清晰度优化（2026-12-24）

- **尖啸重武装**：`BallWisdomHelper` 新增 `WISDOM_SHRIEK_REARM_COOLDOWN_TICKS=4` 与纯函数 `canRearmShriekOnWisdomLock`；`lockOnto` 末尾及 `launchOrbitStrike` 的 free 分支末尾调用 `ball.tryRearmShriekFromWisdom`。`BallPhysicsCore` 新增 `wisdomShriekRearmCount`、`lastShriekTriggerTick` 与 `tryRearmShriekFromWisdom(ServerLevel)`：首次尖啸空放后记录触发刻并清除普通追踪锁，之后被【智慧】重新锁定/转向时在冷却与总次数（封顶 `profile().wisdom()`、含尖啸/非沉默/非展开/非粘附/非喷烟/非回归门禁）校验通过后重置 `shriekFired/shriekDone` 重新武装，避免一次放空永久退化。
- **空爆防钻方块**：`BallTubeLogic` 新增 `AIRBURST_WALL_MARGIN=0.35`、`AIRBURST_MIN_EXPAND_RADIUS=0.25` 与 `clampedAirburstRadius`；`triggerAirburst` 对每个子球方向用 `ClipContext` 探测到方块距离，按墙面安全余量钳制正十二面体展开半径（极近墙保底 0.25 格）；`tick()` 的 `RELEASE` 分支落位前加入 `noCollision` 自由空气兜底（沿 `-releaseDir` 最多退 4 步、每步 0.35 格，仍碰撞回退 `airburstStageOrigin`），防止解除沉默瞬间卡入方块导致尖啸 0 格截断。
- **粒子与测距**：`BallExtraTraits.shriekSegment` 的 `multishotSide` 短段音波粒子密度改为 `Math.max(3, (int) (from.distanceTo(end) / 1.5D))`；`BallWisdomHelper.findShriekWisdomTarget` 统一使用 `candidate.getBoundingBox().getCenter()` 作为测距中心（`isShriekCandidateInRange(point, candCenter, wisdomRadius)` 与距离排序一致）。
- **测试与部署**：`BallShriekWisdomRefractTest` 新增 `canRearmShriekOnWisdomLock` 全分支及源码契约；`BallTubeTest` 新增 `clampedAirburstRadius` 无墙/靠墙/极近保底断言与源码契约；离线全量 276 例通过；部署 `2.0.0.39.jar` 并移除 `2.0.0.38.jar`。

## 2.0.0.38 —— 空爆子球三阶段改造：沉默展开正十二面体 → 顶点停顿 → 原速齐射（2026-12-24）

- **正十二面体几何与阶段纯逻辑**：`BallTubeLogic` 新增 `dodecahedronCircumradius(edgeLength)`（R = a·√3·φ/2，a=2 时约 2.8025 格，20 个顶点恰好 30 条棱长 2.0）、`AirburstStagePhase{EXPANDING,PAUSING,RELEASE}`、`AirburstStageStep` 与 `computeAirburstStageStep`（匀速直线到顶点 → 顶点精确停顿 → RELEASE）。
- **配置**：`Config.ball_tube` 新增 `airburstDodecahedronEdgeLength=2.0`（0.5..16.0）、`airburstExpandTicks=8`（1..100）、`airburstPauseTicks=6`（0..100）及 getter。
- **核心状态机**：`BallPhysicsCore` 新增同步字段 `DATA_AIRBURST_STAGING` 与 `isAirburstStaging/setAirburstStaging`、服务端阶段字段（origin/dir/speed/radius/ticks/expand/pause）与 `startAirburstStaging`；`triggerAirburst` 改为让每颗子球从母球位置沿分配方向启动沉默展开（保留 `multishotSide`、初始耐久及全部属性继承）。
- **tick 三阶段**：紧接 replay 检查后先驱动空爆阶段——客户端按同步速度推进位置并保持无重力/无碰撞；服务端逐刻按 `computeAirburstStageStep` 展开、顶点停顿，RELEASE 时解除沉默/恢复物理重力、清空阶段字段并调用 `shoot` 原速齐射，本刻穿透执行常规 tick 让【尖啸】/【智慧】等词条正常爆发。
- **全链路沉默防护**：`canHitEntity`（自身与对方）、`hitTargetOrDeflectSelf`、`onHit`、`onHitEntity`、`collideWithNearbyBalls`、`canEnterSettledState`、`getAirDrag` 均对 staging 状态生效；实体 NBT 持久化 `rc_airburst_staging` 及 origin/dir/speed/radius/ticks/expand/pause，读档缺 origin/dir 时安全解除沉默。
- **测试与部署**：`BallTubeTest` 新增正十二面体顶点/30 棱几何验证、三阶段步进（8 刻展开 + 6 刻停顿 + RELEASE）与源码契约断言；离线全量 273 例通过；部署 `2.0.0.38.jar` 并移除旧 `2.0.0.37.jar`。

## 2.0.0.37 —— 【尖啸】未被阻挡时射程上限调整为 64 格（2026-12-24）

- `Config.shriek.maxRange` 默认值由 `256.0` 改为 `64.0`（保持可配置范围 `8.0..4096.0`）；`BallExtraTraits.SHRIEK_MAX_RANGE` 常量及注释同步为 `64.0D`，并更新 `FlailHeadEntity` 相关说明，明确未被方块阻挡时沿射线最多 64 格收尾，撞墙仍按实际碰撞点结算与反射。
- 同步测试客户端旧配置 `rotation_craft-startup.toml` 的 `maxRange = 256.0 → 64.0`，避免 NeoForge 保留旧值覆盖新默认值。
- `BallShriekWisdomRefractTest` 增加默认 64 格断言；离线全量 270 例通过。

## 2.0.0.36 —— 修复【尖啸】+【智慧】追踪与折射失效（2026-12-24）

- **远距候选与视线**：`BallWisdomHelper` 新增纯函数 `isShriekCandidateInRange`（严格以当前射线点 `point` 为圆心判断智慧半径）与 `findShriekWisdomTarget`，移除原 `steerToward` 的 64 格发射点距离门，补上从当前射线点到候选包围盒中心的方块视线 `ClipContext` 检测（仅 MISS 可选），保留排除集与 `isBetterCandidate` 优先级排序；`steerToward` 直接委托 `findShriekWisdomTarget` 并返回指向目标胸口中心的单位向量。
- **统一接口**：`BallPhysicsCore` 新增 `public int getWisdomRemainingForShriek()`（未初始化 -1 按 profile 智慧次数计算，最低 0），供尖啸读取本趟智慧折射额度。
- **撞墙反射顺序**：`BallExtraTraits` 新增 `computeShriekPostBounceDir(incomingDir, faceNormal, steeredDir)` 与 `projectOntoSegment`；撞墙时先按入射方向做镜面反射得到离墙起点，再以 `steerPathWithExclude` 判断追踪方向，只有追踪方向确实朝向墙外（dot > 0.05）才采用，否则回退镜面反射，修复先转向后反射导致射回地下/墙内的问题。
- **空中追踪与连锁折射**：重构 `shriek()` 射线循环，维护 `shriekVisited`、`wisdomRefractLeft`、`wisdomRefractTotal = max(SHRIEK_WISDOM_MIN_SEGMENTS, getWisdomRemainingForShriek())`、`maxSteps = maxBounces + total*2 + 2`，每步先检索智慧：
  - 分支 A：当前射线点半径内有未访问目标则直接朝目标胸口夹取并折跃命中、记入 visited、扣折射额度；未撞墙且仍有射程与穿透额度时消耗穿透并推进到目标中心继续连锁下一只；
  - 分支 B：沿当前段胶囊扫描中途进入智慧半径的目标（`projectOntoSegment` 取最小 t、垂直距离 ≤ wisdomRadius、拐点到目标无遮挡），段截断到拐点并以 `triggerImpact=false` 只铺音波路径与路径伤害，下一轮由分支 A 折向贯穿，实现怪群间连锁折射。
- **空中不误爆**：`shriekSegment` 新增 `triggerImpact` 参数，仅 true 时结算落点 10 格范围伤害、debuff、`WARDEN_SONIC_BOOM` 音效与 `shriekBurst` 球壳粒子；空中折射拐点传 false。
- **测试与部署**：新建 `BallShriekWisdomRefractTest` 覆盖反射方向优先级、投影、远距候选范围与源码契约；离线全量 270 例通过；部署 `2.0.0.36.jar` 并移除 `2.0.0.35.jar`。

## 2.0.0.35 —— 粘附、尖刺与逆流虚影独立无敌帧同步适配 MC 26.3 `damageCooldownTime`（2026-12-24）

- **全仓补齐**：同步修复 4 处仍仅操作旧 `Entity#invulnerableTime` 的无敌帧逻辑，全面兼容 MC 26.3 `LivingEntity#damageCooldownTime`：
  - `BallStickHelper.stickStrikeInner`：伤害前同步清零 `living.damageCooldownTime = 0`。
  - `BallStickDamageGuard.onIncomingDamage`：伤害前同步清零 `event.getEntity().damageCooldownTime = 0`。
  - `DripstoneShard`：判断 `living.damageCooldownTime > 0 || living.getInvulnerableTime() > 0`，并保存/清零/失败恢复 `damageCooldownTime`。
  - `PhantomIFrameTracker.hurtWithIndependentIFrames`：在 `try/finally` 前后同步保存/清零/恢复 `target.damageCooldownTime`。
- **测试**：`BallWisdomIFrameHoverTest` 新增 `mc263DamageCooldownContracts` 覆盖上述 4 处源码契约。

## 2.0.0.34 —— 修复 MC 26.3 无敌帧字段迁移导致【智慧】球壳环绕第 0 刻退出的致命问题（2026-12-24）

- **根因定位**：反编译 MC 26.3 `LivingEntity` 字节码确认，原版受伤无敌帧已从 `Entity#invulnerableTime` 迁移至 `LivingEntity#damageCooldownTime`（受伤时置 `20`，`> 10` 拦截伤害）；`Entity#getInvulnerableTime()` 受伤后恒为 `0`，导致 `BallWisdomHelper.tickOrbit` 在进入环绕的第 0 刻就误判无敌帧已结束、立刻退出环绕重击，`BallPhysicsCore.onHitEntity` 的 `targetWasInIFrame` 也恒为 `false`。
- **修复**：`BallWisdomHelper` 新增 `effectiveInvulnerableTicks(damageCooldownTime, entityInvulnerableTime)`、`invulnerableTicksOf(LivingEntity)` 与 `isInInvulnerableFrame(LivingEntity)`，统一取 `Math.max(entity.damageCooldownTime, entity.getInvulnerableTime())`；`BallPhysicsCore.onHitEntity` 改调 `BallWisdomHelper.isInInvulnerableFrame(iFrameCheck)`。
- **测试**：`BallWisdomIFrameHoverTest` 补充 `effectiveInvulnerableTicks` 与 `damageCooldownTime` 源码契约断言。

## 2.0.0.33 —— 【智慧】球壳环绕 3D 散开、丝滑步进与防擦地精修（2026-12-24）

- **平射叉积散开修复**：`BallWisdomHelper.computeOrbitAxis(rel, bounce, seed)` 在叉积退化或接近纯水平（`|cross.normalize().y| < 0.15`）时统一启用 `seed`（黄金角方位角 + 6.3°~18° 倾角 + 奇偶正反旋向）散开，并把最大轨道倾角从 25° 收紧到 18°（`MIN_ORBIT_AXIS_Y=cos(18°)`），彻底避免多球平射时挤在同一条擦地平面。
- **丝滑角步进与防擦地钳位**：新增 `ORBIT_MAX_THETA_PER_TICK=0.135π`（约 24.3°/刻）、`ORBIT_MIN_THETA_PER_TICK=0.18`（约 10.3°/刻），`computeOrbitNextPos` 新增 6 参重载支持 `minY` 底部安全高度钳位（保持 3D 球壳半径严格等于 2.0）；`tickOrbit` 传入 `target.getY() + 0.35D`，并在目标失效/死亡/卸载时同步清理 `clearOrbitStrikeReservation`。
- **环绕免除空气阻力**：`BallPhysicsCore.getAirDrag()` 对 `this.isWisdomOrbiting()` 返回 `1.0F`，消除原版 `applyInertia()` 的 `0.99` 减速导致的客户端/服务端位置偏移与微抖。
- **测试**：更新 `BallWisdomIFrameHoverTest`（18° 倾角、6 个不同 `seed` 的平射轴互不相同、丝滑角速度区间、`minY` 钳位恒定 2.0 半径、近距平滑扩张与新源码契约）。

## 2.0.0.32 —— 【智慧】多球环绕随机轮流突袭 + 3D 散开 + 防互撞（2026-12-24）

- **单目标随机轮流突袭**：`BallWisdomHelper` 新增 `ORBIT_STRIKE_RESERVATION_TICKS=10`、`WISDOM_ORBIT_MAX_TICKS=240`、`selectRandomOrbitStrikerIndex`、`isOrbitStrikerReservationActive` 与按维度隔离的 `ORBIT_STRIKE_RESERVATIONS`（WeakHashMap）预约表；`tickOrbit` 保留 2 格内其他目标转火为最优先，在目标无敌帧结束时从当前环绕该目标的候选球中随机仅派 1 颗 `launchOrbitStrike` 俯冲，其余继续留在 2 格球壳等待下一轮，突袭预约 10 刻内防止重复派球。
- **3D 立体散开**：`computeOrbitAxis` 新增 `seed` 三参重载（两参兼容委托 seed 0），共线退化时按实体 ID 生成倾角约 6°~25°、正反旋向交替的分散轴；`enterOrbit` 使用 `ball.getId()` 计算轴，避免多球同向齐射叠成一颗。
- **禁止环绕球互撞**：`BallPhysicsCore.canHitEntity` 对 `BallPhysicsCore` 分支增加 `this.isWisdomOrbiting() || otherBall.isWisdomOrbiting()` 直接屏蔽；`ballTickPost` 在环绕时跳过 `collideBallsTick()`；`collideWithNearbyBalls` 遍历其他球时跳过任一方处于环绕态的碰撞。
- **命中清理预约**：`onHitEntity` 在 `hurt == true` 且命中 `LivingEntity victim` 时调用 `BallWisdomHelper.clearOrbitStrikeReservation(serverLevel, victim.getUUID())`，让后续目标未被命中时不再被残留预约阻塞。
- **测试**：`BallWisdomIFrameHoverTest` 新增随机索引边界、预约有效期、三参轴分散/正反旋向与源码契约断言；全量 265 例通过。

## 2.0.0.31 —— 修复【智慧】半径 2 格球壳环绕未生效（2026-12-24）

- **智慧次数懒初始化**：`BallPhysicsCore` 新增 `ensureWisdomUsesInitialized()`，在 `rollTraitsOnce()`、`onHitEntity()` 伤害/环绕判定前及 `ballTickPost()` 初始化位置调用；修复首次直击时 `wisdomUsesLeft == -1` 导致 `shouldEnterOrbitAfterHit` 的“仍可追踪”判定恒为 false、无法进入环绕及影响发光倍率的问题。
- **环绕轴倾角钳制**：`BallWisdomHelper.computeOrbitAxis` 在叉积退化时直接返回竖直轴 `(0,1,0)`；并对一般轴把 `|y|` 钳制到 `MIN_ORBIT_AXIS_Y=cos(25°)` 以上，确保轨道平面相对水平面倾角 ≤25°、半径 2 格最低点仅低于目标中心约 0.845 格，杜绝钻地。
- **球壳步进平滑**：`computeOrbitNextPos` 增加径向平滑扩张（`curDist + max(speed, 0.85)` 渐进到半径，最多 1~2 步）并把单刻角步进钳制到 `0.12..0.24π`，保留原始弹开速度存储于 `wisdomOrbitSpeed`，修复无敌帧窗口内大折线/径向瞬移。
- **环绕方块保护与客户端同步**：新增同步字段 `DATA_WISDOM_ORBIT_TARGET_ID`（默认 -1）及 `get/setWisdomOrbitTargetEntityId`、`isWisdomOrbiting`，在 `clearWisdomOrbitState`/`enterOrbit`/`clearOrbit` 维护双端 ID；`shouldIgnoreOrbitCenterCollision` 同时匹配服务端 UUID 与客户端同步 ID；`onHit` BLOCK 分支在 `isSettled()` 之后保护环绕态（翻转环绕轴、安全退墙、清速后 `return`，不触发 bounceOff/扣耐久）；`canEnterSettledState()` 对环绕态返回 false；`ModEntities.BALL` 的 `updateInterval(10)` 改为 `2`。
- **测试**：更新 `BallWisdomIFrameHoverTest`（轴倾角 ≤25°、球壳 2.0 多步稳定、高速单步 ≤0.25π、近距 0.4 格 1~2 步扩张、源码契约）；全量 261 例通过。

## 2.0.0.30 —— 【智慧】升级为「半径 2 格 3D 球壳轨道环绕」机制（2026-12-24）

- **Config.wisdom**：新增 `orbitRadius`（默认 `2.0`，范围 0.5..8.0）与 `orbitSwitchRadius`（默认 `2.0`，范围 0.5..10.0）及 getter `wisdomOrbitRadius()` / `wisdomOrbitSwitchRadius()`。
- **BallPhysicsCore**：新增球壳环绕状态字段 `wisdomOrbitTargetId / wisdomOrbitSpeed / wisdomOrbitAxis / wisdomOrbitTicks / wisdomOrbitFreeReattack / pendingWisdomOrbitTarget / pendingWisdomOrbitFreeReattack`，在 `setSettled(true)` 与 `resetThrowTraitFlags()` 清零；新增 `clearEntityRehitCooldown(Entity)`；三处碰撞门由 2.0.0.29 的无敌帧拦截改为 `shouldIgnoreOrbitCenterCollision`（仅环绕态屏蔽环绕中心，非环绕态正常撞击原版无敌帧高伤叠加）。
- **命中结算**：`onHitEntity` 记录 `targetWasInIFrame`，发光目标倍率延后清零（仅 `hurt == true` 才清 `wisdomUsesLeft/wisdomTargetGlowing`，否则恢复 `wisdomHitMultiplier=1`），命中后按 `shouldEnterOrbitAfterHit` 登记环绕目标（`hurt` 且仍可追踪，或 `!hurt && iFrame` 免费再攻）；反弹路径在 `bounceBack()` 取得真实速度后调用 `enterOrbit`，`friendlyBounced` / 穿透继续 / 破碎分支清空 pending。
- **BallWisdomHelper**：撤除 2.0.0.29 在 `lockOnto` / `steerLockedTarget` 的无敌帧提前 return；新增 `shouldEnterOrbitAfterHit`、`shouldIgnoreOrbitCenterCollision`、`computeOrbitAxis`、`computeOrbitNextPos`、`enterOrbit`、`tickOrbit`、`clearOrbit`；环绕半径 2 格、保留弹开速度且无重力，2 格内近距转火（排除中心/主人/载具/无敌帧/冷却并检查遮挡），无敌帧结束退出环绕并清防粘连冷却后以不低于原速再次锁定攻击（免费再攻分支不额外扣次数）；`stillTracking` 纳入环绕目标。
- **测试与配置**：`BallWisdomIFrameHoverTest` 更新为 2.0.0.30（纯函数分支、球壳半径与步进、源码契约）；全量 261 例通过。测试客户端 TOML 本版无新增配置项需同步。

## 2.0.0.29 —— 优化【智慧】：锁定目标处于无敌帧时保持无重力惯性漂浮、免碰撞伤害（2026-12-24）

- `BallWisdomHelper` 新增纯函数 `isInInvulnerableFrame(int)`（`invulnerableTime > 10`）与 `shouldBlockHitOnLockedIFrame(hasWisdom, isLockedTarget, targetInIFrame, isPhantomReplay)`，以及实体判定 `shouldIgnoreLockedIFrameCollision(ball, target)`（仅带【智慧】、锁定同一目标、目标处于无敌帧且非虚影回放时生效）。
- `BallPhysicsCore` 在 `canHitEntity`、`onHit`（实体碰撞）、`onHitEntity` 三处碰撞入口接入该护栏：无敌帧期间碰撞零伤害、不反弹、不扣耐久、不消耗发光倍率、不解除锁定。
- `lockOnto`：完成锁定记录与成就后，若目标处于无敌帧且非虚影回放，仅开启并保持 `setNoGravity(true)` 后直接 return，不清零/不改速度；`steerLockedTarget`：通过全部存活/加载/视线/超时校验后、转向计算前插入同样的无敌帧分支，仅 `setNoGravity(true)`、`wisdomNoTargetTicks=0`、`wisdomHitGrace=max(...,2)` 后 return，保持无重力惯性漂浮；无敌帧结束后恢复原有制导。转向时若球心与目标胸口 `aim` 几乎重合（`direction.lengthSqr() <= 1e-6`），用兜底单位方向 `(0,-1,0) * speed` 并 `needsSync=true` 确保立刻恢复命中。
- 新建 `BallWisdomIFrameHoverTest`：覆盖无敌帧阈值 11..20/0..10、`shouldBlockHitOnLockedIFrame` 全分支，以及三处碰撞入口、`lockOnto`/`steerLockedTarget` 无敌帧分支无 `Vec3.ZERO` 的源码契约；全量 258 例通过。

## 2.0.0.28 —— 修复联装/空爆球筒发射回响球丢失本体 + 空爆与尖啸协同 + 退墙 bug 修复（2026-12-24）

- **强加载票据与配额**：`BallPhysicsCore` 强加载票据申请改为 `this.returnToOwner && !this.multishotSide`，禁止多重射击/空爆的侧翼分身抢占玩家配额；`Config` 默认 `maxForcedChunksPerPlayer=12`、`maxForcedChunksPerLevel=64`。
- **尖啸射线模拟距离护栏**：`BallExtraTraits.clipToLoadedOnly` 沿途优先要求 `level.isPositionEntityTicking(p)`，起始 16 格内退回 `level.isLoaded(p)` 防误截，避免回响球尖啸把本体送入边缘休眠区块导致丢失。
- **空爆与【尖啸】/【忠诚】协同**：常规空气爆检测增加 `!homingBack && !shriekDone` 防回归途中误爆；`ballTickPre` 尖啸门禁增加 `!airburstSilenced`；尖啸算完 `shriekDone=true` 后若仍处于 `airburstArmed` 且未沉默/未移除/未粘附则立即在落点调用 `triggerAirburst`；`triggerAirburst` 非销毁分支清理 `homingBack=false`、`noPhysics=false`、`setNoGravity(false)`，保留扣除 20 耐久后的剩余耐久供【忠诚】/【空气动力球】沉默本体正常回收。
- **分身回响球粒子降载**：`shriekSegment` 对 `isMultishotSide` 球将 SONIC_BOOM 粒子间隔放宽为每约 2.5 格一颗；`shriekBurst` 新增 `lightweight` 重载，分身球 `points=8`、普通球保持 24；伤害/击飞/效果逻辑不变。
- **退墙修复**：`resolveSafeContactPos` 去掉 `noCollision` 的错误取反，改为返回第一个真正无碰撞的安全候选点。
- **测试与配置**：`BallTubeTest` 新增 2.0.0.28 源码防线断言；全量 255 例通过；同步更新测试客户端 `rotation_craft-startup.toml` 的 `maxForcedChunksPerPlayer=12`、`maxForcedChunksPerLevel=64`。

## 2.0.0.27 —— 空爆延时改为 1 秒 + 同步测试客户端旧配置（2026-12-24）

- `Config.ball_tube.airburstFuseTicks` 默认值由 `80`（4 秒）改为 `20`（1 秒）；`BallTubeTest` 增加默认值 20 的源码断言，并确认 `spreadDegrees` 默认 `10.0D`。
- 同步测试客户端旧配置 `D:\Minecraft\.minecraft\versions\26.3-NeoForge测试\config\rotation_craft-startup.toml`：`spreadDegrees = 15.0 → 10.0`、`airburstFuseTicks = 80 → 20`，防止 NeoForge 保留旧值覆盖新默认值。
- 全量 254 例测试通过。

## 2.0.0.26 —— 空爆子球初速调整为 1 倍基础初速（2026-12-24）

- `Config.ball_tube` 新增 `airburstChildVelocityMultiplier`（double，默认 `1.0`，范围 `0.1..20.0`，注释「空爆子球相对球基础物理初速的倍率」）及 getter `airburstChildVelocityMultiplier()`。
- `BallTubeItem`：母球出膛速度保持 `物理初速 × ballTubeVelocityMultiplier(3.0) × 极速倍率`；空爆子球 `armAirburst` 的重发射初速改为独立按 `profile.physicalVelocity() × airburstChildVelocityMultiplier(1.0) × swiftnessMul` 计算，不再沿用母球的 3 倍初速。
- `BallTubeTest` 补充断言：Config 存在该配置项且默认 `1.0D`；`BallTubeItem` 使用 `Config.airburstChildVelocityMultiplier()` 传入 `armAirburst(ball.getToughness(), airburstChildSpeed)` 且母球仍用 `Config.ballTubeVelocityMultiplier()`；全量 254 例通过。

## 2.0.0.25 —— 移除十一联装、偏转角改回 10°、修复联装配方拴绳漏判 + 新增「空爆球筒」系列（1/3/5/7/9 联装）（2026-12-24）

- **部分 A**：移除 `ball_tube_11` 的物品注册、物品/模型/配方 JSON、附魔标签、创造页与中英文本地化（对应 png 已由美术侧删除）；`Config.ball_tube.spreadDegrees` 默认改回 `10.0`；`BallTubeUpgradeRecipe` 修复 3×2 中 5 号拴绳格 `ry==0&&rx==1` 被误判为空导致联装无法匹配的 bug，并新增 `side` 字段（Codec/StreamCodec）复用同一序列化器支持普通/空爆两套联装配方；现有 4 份普通联装 JSON 补 `"side":"rotation_craft:ball_tube"`；JEI 扩展改为按 `side()/center()/result()` 动态渲染。
- **空爆球筒**：新增 5 件物品 `airburst_ball_tube / _3 / _5 / _7 / _9`（`new BallTubeItem(props..., barrels, true)`，不可堆叠、800 耐久、铁锭修复、UseEffects 免减速），`BATTLE` 创造页按 1/3/5/7/9 展示；`Config.ball_tube` 新增 `airburstChargeCapMultiplier=4`、`airburstChargeCostMultiplier=20`、`airburstFuseTicks=80`、`airburstProximityRadius=3.0`、`airburstToughnessCost=20`。
- **空爆逻辑**：`BallTubeItem` 扩展 `airburst` 字段/三参构造/isAirburst；装药上限 `base*4`（1/3/5/7/9 默认 4096/12288/20480/28672/36864）、单球消耗 `×20` 且仍吃【轻盈】；Tooltip 保持单行装药；空爆球筒生成 `BallPhysicsCore`（含多重射击侧翼球）时调用 `armAirburst(ball.getToughness(), baseSpeed)`（baseSpeed = 物理初速×3×极速），普通球筒不调用。`BallTubeLogic` 新增正二十面体 20 面心单位方向（8 立方顶点 + 12 矩形方向、中心对称）、`AirburstPlan`、`computeAirburstPlan`、`pickAirburstDirections`、`maxCharge`/4 参 `ballWeightCost`。
- **母球空爆机制（BallPhysicsCore）**：持久化字段 `rc_airburst_{armed,silenced,ticks,init_tough,speed}`；`armAirburst`；服务端 tick 引信计数（80 刻）与 3 格近炸扫描（排除主人/旁观/死亡）触发 `triggerAirburst`：按计划生成 1~20 颗 `BallProjectile` 分身子球（`setMultishotSide(true)`、不二次空爆、耐久≤初始、继承伤害/重量/弹性/强弩倍率/穿透/弩源、沿 20 面心方向以 3 倍初速 `shoot` 并加入世界），播放 `BALL_AIRBURST` 音效；永久坚固母球不扣耐久，普通母球扣 20 点（余 0 则 `discard()` 静默销毁，否则清速准备下落进入静止）；`airburstSilenced` 母球在 `canHitEntity`/`onHitEntity`/`onHit`/`consumeDurability`/`burst` 全线拦截（方块碰撞归零速度、不结算伤害/词条/掉落）。
- **资源**：`ModSounds.BALL_AIRBURST` + sounds.json `ball_airburst`（4 条 explode 音量 0.2）；空爆单管 shaped 配方（`I I / ICI / IDI`，C=iron_chain、D=dispenser）与 4 份 airburst 联装升级配方（side=airburst_ball_tube）；3 份附魔标签覆盖普通5件+空爆5件并清除 11 联装；20 份物品/模型 JSON；zh_cn/en_us 增加 5 个空爆名称与 `ball_airburst` 字幕；未改动任何 PNG。
- **测试**：`BallTubeTest` 更新为 10° 角度期望、断言 `ball_tube_11` 彻底清除、验证 `side/center/result` 配方与 5 号拴绳槽修复、空爆 4× 上限/20× 消耗（含轻盈）、正二十面体 20 方向、`computeAirburstPlan` 全分支、`pickAirburstDirections` 无放回，以及 10 贴图/20 模型/10 配方/音效/标签/本地化资源完整性；全量 254 例通过。

## 2.0.0.24 —— 头皮屑收尾清理 + 新武器系列「球筒」与「x 联装球筒（3/5/7/9/11）」（2026-12-24）

- **部分 A 头皮屑收尾**：`BallPhysicsCore.canHitEntity` 对球目标同时跳过 `isDandruffSpraying() || isStickActive()`；彻底移除死字段 `dandruffStickEndTick` 与全部引用，`tryAnchorStickSmoke` 仅保留 `shouldLaunchStickSmoke(dandruffStickStacks, isDandruffSpraying, isPhantomReplay)` 主路径（不满足直接 false）；`BallExtraTraits.shriek` 路径扫描同时过滤正在喷烟/正在粘附的球；`BallStickHelper.stickStrikeInner` 唤魔窃取成功时按 `FLAG_DANDRUFF` 释放攒层并 `startStickSpray` 一次性喷烟；`BasaltSmokeManager` 删除已无调用的 `onStick`、`shouldAnchorStickSmoke`、`syncEmitterPos`，`sprayCountForBurst` 注释修正为最多 120；基础烟幕半径 7~11 保持正常随机。
- **部分 B 球筒系列**：`ModComponents` 新增 `ball_tube_charge`（Codec.INT + VAR_INT）；`ModItems` 注册 `ball_tube / _3 / _5 / _7 / _9 / _11`（均 `stacksTo(1).durability(800).enchantable(1).repairable(IRON_INGOT)`，显式 `UseEffects(true,true,1.0)` 免拉弓减速）；`ModCreativeTabs.BATTLE` 按 1/3/5/7/9/11 展示；`Config` 新增 `ball_tube` 节（chargePerGunpowder=64、maxChargePerBarrel=1024、velocityMultiplier=3.0、cooldownTicks=10、spreadDegrees=15）。
- **BallTubeLogic**（纯逻辑）：火药一次灌满（缺口向上取整）、轻盈重量消耗、15° 中心优先/偶数右偏/多重射击最外侧±不重叠角度表、绕 up 右手旋转 3D 方向（正交化保证任意俯仰精确夹角）、CD 乘算下限 1、联装加权平均耐久。
- **BallTubeItem**：背包火药右键一次灌满 + `BUNDLE_INSERT` 音效（满药拦截）；单行装药 tooltip；右键即射（无上膛）：生存逐颗按重量校验装药，从副手球/球堆与收纳袋选中弹药补齐（不足即停、不白扣弹），写回装药、扣 1 耐久（走 `hurtAndBreak` 吃耐久附魔）、播放 `ModSounds.BALL_TUBE_FIRE`、施加乘算冷却与统计；创造不耗球/药/耐久齐射 `barrels` 颗；出膛位置前推 0.15，多重射击追加最外侧 2 颗 `isMultishotSide=true` 分身球（以第 1 颗真球副本为模板，发成就/不回收/落定碎/正常词条）；初速 = 球物理初速 × 3 × 极速，多发射击分身正确的强弩倍率不重复乘；【诸葛连弩】时 `startUsingItem` + `onUseTick` 冷却结束自动连发，弹药/火药耗尽 stopUsingItem。
- **联动**：`BallAmmo` 新增 5 参 `createProjectile(..., forceMultishotSide)`（4 参委托 `claimSideProjectile()` 零破坏）；`BallAmmoAutoLoader` 新增 `isBallLauncher` 放行球筒自动供弹与切走回收（`CrossbowItem.isCharged` 仅弩判定，LivingGetProjectileEvent 仅弩）；`BallPouchHud` 识别球筒显示弹药 HUD。
- **资源**：`ModSounds.BALL_TUBE_FIRE` + sounds.json 4 条 explode 音量 0.2；单管 shaped 配方 + 5 份 `BallTubeUpgradeRecipe` 自定义升级配方（3×2 摆法、耐久加权均值、装药求和封顶、复制中心附魔/修理成本）+ JEI `ICraftingCategoryExtension` 展示；`enchantable/crossbow`（新建）、`durability`、`vanishing` 全 6 件；12 份物品/模型 JSON；zh_cn/en_us 全部名称、tooltip、字幕；未改动任何 PNG。
- **测试**：新建 `BallTubeTest` 覆盖灌装/重量/角度/3D旋转/CD/耐久/资源标签完整性；`NetherSmokeAndGlowTest` 清理旧断言并加 2.0.0.24 部分 A 防线校验；全量 251 例通过。

## 2.0.0.23 —— 根治 super.tick() 触发 beginStick 后同刻掉进 ballTickPost() 误判落定截胡【粘附】（2026-12-24）

- **P0 根因修复**：`BallPhysicsCore.tick()` 在 `super.tick()` 后立即检查 `BasaltSmokeManager.shouldSkipPostTick(stickActive, isDandruffSpraying, isRemoved)`，任一为真即 return，不再让同刻刚 `beginStick()` 清零速度的球被 `ballTickPost()` 误判落定截胡；尖啸 `shriekExtraSteps` 多步循环同样在循环头与每次 `super.tick()` 后加拦截；`ballTickPost()` 入口再双保险拦截。
- **同类防线补齐**：`enterSettledState` 顶部 `if (this.stickActive) return;`；`tickNoGravityStall` 的 `hovering` 补 `&& !this.stickActive && !this.isDandruffSpraying()`；`collideWithNearbyBalls` 入口跳过 `stickActive`、遍历跳过 `other.isStickActive()`（与既有喷烟保护并列）；`BallExtraTraits.shriek` 路径实体扫描过滤正在喷烟球与同射手 5 刻内齐射球（`sameVolleyGraceBlocksHit`），防尖啸+粘附多重射击出膛即粘兄弟球。
- **BasaltSmokeManager**：新增纯函数 `shouldSkipPostTick`；`startStickSpray` 重排为先用 `SmokeCloud` + 循环 `applyStickBoost` 算出最终增强半径/强度，再播音效、执行云团上限淘汰、以最终大半径 `deflectCloud` 推旧云并发 `BasaltSmokePushPayload`，最后加入列表。
- **测试**：`NetherSmokeAndGlowTest` 新增 `skipPostTickAndP0Defenses`（8 种组合真值表、三处 shouldSkipPostTick 防线、enterSettled/悬空/碰撞/尖啸扫描源码校验、startStickSpray 顺序校验）；全量 243 例通过。

## 2.0.0.22 —— 修复多重射击齐射内讧导致烟幕大小不一 + 彻底拆清【粘附】→【头皮屑】两段式（2026-12-24）

- **齐射保护**：`ProjectileDamageLogic` 新增 `SAME_VOLLEY_GRACE_TICKS=5` 与 `sameVolleyGraceBlocksHit(selfTickCount, otherTickCount, sameOwner)`；同射手刚出膛齐射球前 5 刻互免碰撞/粘附，异射手/超时正常运行；`BallPhysicsCore.canHitEntity` 与 `collideWithNearbyBalls` 均接入该保护，并禁止命中/碰撞正在 `isDandruffSpraying()` 的球（自身喷射时 `collideWithNearbyBalls` 直接返回）。
- **两段式拆分**：`BallStickHelper.stickStrikeInner` 的【头皮屑】分支改为纯攒层 `ball.dandruffTriggered=true; ball.dandruffStickStacks++;`（不再提前 `onStick` 开喷）；`BallPhysicsCore` 新增 `dandruffStickStacks` 字段并在重置/喷射结束清零；`tryAnchorStickSmoke` 优先检查 `BasaltSmokeManager.shouldLaunchStickSmoke`，粘附彻底结束后以攒层数调用 `startStickSpray` 一次性从锚点喷满 5 秒，再置喷射态/锚点/结束刻并按需 pendingBurst；保留外部 `dandruffStickEndTick` 兜底兼容。
- **BasaltSmokeManager**：新增 `shouldLaunchStickSmoke(stickStacks, alreadySpraying, phantomReplay)` 与 `startStickSpray(level, anchorPos, owner, sourceBallId, stacks)`（按 stacks 循环 `applyStickBoost`）；`onStick` 等既有签名保留。
- **onHit 兜底**：`onHit` 顶部喷射早退后立即 `rollTraitsOnce()`（服务端），确保贴脸或第 0 刻碰撞时 `stickTriggered`/`FIRED_TRAITS` 已就绪。
- **测试**：`NetherSmokeAndGlowTest` 新增 `sameVolleyGraceAndStickStacks`（齐射 5 刻边界、异射手、shouldLaunchStickSmoke 各分支、源码接线）并更新旧 onStick 断言；全量 242 例通过。

## 2.0.0.21 —— 统一【粘附】+【头皮屑】触发顺序（方案 A）（2026-12-23）

- **方案 A 顺序**：首次碰撞先进入【粘附】（0.5 秒等待 → 逐刻判定并叠加烟幕），记录云团权威 `sprayEndTick` 到 `dandruffStickEndTick`；粘附结束（次数用完/目标消失/耐久耗尽）时若本趟叠过烟且未到期，球就地锚定（零速度、无重力、不可拾取、同步云团原点）把剩余烟幕喷完；喷完若需破碎（耐久耗尽/多重射击子球/`shatterOnSettle`）再真正 `burst()`，否则粘附沉默球轻弹恢复重力落地；0.5 秒等待内目标消失则 `stickSilenced=true`，此后 `enterSettledState`/`burst` 的普通【头皮屑】4 参判定恒 false 不再复活触发。
- **BasaltSmokeManager**：`shouldStartDandruffSpray` 保留 3 参并委托新增 4 参（含 `stickSilenced`）；新增 `shouldAnchorStickSmoke`、`shouldDetachAfterSpray`、`syncEmitterPos`；`onStick` 改为返回 `SmokeCloud`。
- **BallStickHelper**：从 `detachFromStick` 抽出 `finishStickForSmokeAnchor` 与 `applyStickDetachImpulse`；`detachFromStick` 顶部优先 `tryAnchorStickSmoke`；`stickTick` 扣耐久后增加 `ball.isDandruffSpraying()` 早退；`stickStrikeInner` 头皮屑分支记录 `max(dandruffStickEndTick, cloud.sprayEndTick)`；保留荧光/透镜/养育/尖啸/熔融等其余粘附词条。
- **BallPhysicsCore**：新增 `dandruffStickEndTick` 字段与复位；新增 `tryAnchorStickSmoke(level, forceBurst)`（含 `pendingBurst = forceBurst || multishotSide || shatterOnSettle`、同步发射原点）；喷射到期分支按 `shouldDetachAfterSpray` 轻弹或进入静止；`enterSettledState` 与 `burst` 改用 4 参并加粘附锚定拦截。
- **测试**：`NetherSmokeAndGlowTest` 新增 `stickSmokeOrderingAndSilenceGate`（4 参沉默拦截、3 参委托、锚定/脱离纯逻辑、源码接线校验）；全量 241 例通过。

## 2.0.0.20 —— 根治【头皮屑】粒子上限失效、原版 12288 拒收幽灵泄漏与多球并发哑火（2026-12-23）

- **三层根因**：MC 26.3 `ParticleGroup` 在 SINGLE_QUADS 队列 12288 起按平方概率静默拒收新粒子且不调用 `remove()`；被拒收/被 `clearParticles()` 清掉的粒子永久滞留 `ACTIVE_PARTICLES` 形成幽灵泄漏并反顶活粒子；2.0.0.19 放行多重射击后 3~9 球并发叠加原版粒子更易冲破 12288。
- **服务端层（BasaltSmokeManager）**：新增 `MAX_BURST_PARTICLES_PER_TICK=240`、`MIN_BURST_PARTICLES_PER_CLOUD=12`；`sprayCountForBurst` 精简为 `clamp(round(radius*5.0*intensityScale),32,120)`（半径 9/强度 1 每 2 刻 45 颗，50 波 2250 颗）；新增纯函数 `scaleBurstCounts(demands,tickBudget,minPerCloud)`；`onServerTick` 先收集本刻满足 `now <= sprayEndTick && (now-sprayStartTick)%2==0` 的云团与需求，统一预算公平分配后发送 S2C 包，保证多球并发每团有烟且单刻总量受控；新增 `isStaleClientParticle` 心跳判定。
- **客户端层（BasaltAshParticle）**：`MAX_ACTIVE_PARTICLES=6000`（距原版 12288 保留 6288+ 余量）、`MAX_SPAWN_PER_CLIENT_TICK=360`；新增 `spawnClientTick/lastTickClientTick/tickedOnce` 心跳字段与 `pruneStaleParticles`（2 刻未 tick 判拒收幽灵、3 刻停滞判残留，暂停 nowTick 不增不误杀，回收时置 `removed=true` 并移出集合）；`spawnBurst` 先清理幽灵、按客户端刻限流 360，逐粒子 FIFO 淘汰最老粒子；保持 0.28~0.44 尺寸、4 帧贴图、随机旋转、lifetime 2400、虚空清理、末 20 刻淡出与推开逻辑不变。
- **测试**：`NetherSmokeAndGlowTest` 新增 `burstBudgetScaleAndStaleHeartbeat`（scaleBurstCounts 空/负/单球/3球零削减/9球比例/32球保底与总量、isStaleClientParticle 各分支含暂停、常量源码校验）并同步旧数值断言；全量 240 例通过。

## 2.0.0.19 —— 修复多重射击子球无法触发【头皮屑】与【唤魔】（2026-12-23）

- **【头皮屑】放行多重射击子球**：`BallPhysicsCore.burst()` 破碎前拦截条件移除 `&& !this.multishotSide`（保留 `&& !this.isPhantomReplay()`），多重射击射出的玄武岩/含头皮屑组合子球同样先锚定原地喷满 5 秒烟幕再碎裂；喷射期不可拾取、破碎时 `!this.multishotSide` 仍阻止掉材料与变形，零刷球漏洞。
- **【唤魔】放行多重射击子球**：`BallPhysicsCore` 命中窃取附魔条件与 `BallStickHelper` 粘附判定均移除 `multishotSide` 限制（保留 phantom 拦截）；新增纯逻辑 `BallEvocation.canAttemptEvocation(hasEvocation, multishotSide, phantomReplay)` 并接入两处调用，多项测试可验证。
- **其余下界新球**：狱火、下界合金【远古】、荧石【照明】+【荧光】本就不拦截 multishotSide，核查确认保持现状。
- **测试**：`NetherSmokeAndGlowTest` 新增 `multishotAllowsDandruffAndEvocation`（多发射击放行/虚影回放拦截的纯逻辑与源码条件校验）；全量 239 例通过。

## 2.0.0.18 —— 【头皮屑】精简单球喷烟量 + FIFO 淘汰防新球哑火（2026-12-23）

- **精简单波喷射量**：`BasaltSmokeManager` 新增纯函数 `sprayCountForBurst(radius, intensityScale) = clamp(round(max(0,radius)*7.5*max(0,intensityScale)), 48, 180)`；`onServerTick` 改为每 2 刻发 1 波（`(now - cloud.sprayStartTick) % 2 == 0`），普通半径 7~11 每波 52~82 颗，粘附增幅后视觉更猛且单波封顶 180，避免单球瞬间占满粒子池导致新球哑火。
- **FIFO 淘汰**：`BasaltAshParticle.ACTIVE_PARTICLES` 由 IdentityHashMap 集合改为 `LinkedHashSet`（严格插入顺序、add/remove/队头淘汰 O(1)）；`MAX_ACTIVE_PARTICLES` 设为 10000；`spawnBurst` 达上限时 `while (size >= MAX) ACTIVE_PARTICLES.iterator().next().remove()` 淘汰最老粒子，保证新球 100% 流畅喷烟；尺寸微调为 `0.28F + random*0.16F`（0.28~0.44 格）。
- **测试**：`NetherSmokeAndGlowTest` 新增 `sprayCountPerWaveSimplifiedAndFifo`（半径9/强度1→68 在 60~75 且 50 波远低于 10000、增幅更高且封顶 180、下限 48、LinkedHashSet/FIFO/0.28 尺寸/每 2 刻发包源码校验）并更新旧断言；全量 238 例通过。

## 2.0.0.17 —— 【头皮屑】修复粒子半空消失（落地再消 + 防原版队列驱逐）（2026-12-23）

- **粒子寿命与淡出**：`BasaltAshParticle` 寿命由 300 刻提升至 2400 刻（2 分钟安全兜底），任何高度（含粘附 32 格大烟幕）都能完整落到地面；阶段二增加虚空防泄漏 `if (y < level.getMinY() - 8) remove()`；移除半空 `progress > 0.85F` 淡出，改为仅寿命最后 20 刻（`age > lifetime - 20`）线性淡出。
- **防粒子池驱逐**：`MAX_ACTIVE_PARTICLES` 提升为 12000；`spawnBurst` 达上限改为硬拦截 `break`，不再概率降采样，避免冲破 MC 原版 16384 粒子池把半空老粒子挤掉。
- **服务端烟幕尾时长**：`BasaltSmokeManager` 新增纯函数 `tailTicksForRadius(radius) = min(2400, max(400, ceil(radius*2/FALL_PER_TICK)+60))`；`SmokeCloud` 构造、`applyStickBoost`、`deflectCloud`（半径增大时）统一使用 `sprayEndTick + tailTicksForRadius(radius)` 更新 `expireTick`，遮挡轮廓陪伴最上方粒子降落到底。
- **测试**：`NetherSmokeAndGlowTest` 新增 `tailTicksForRadiusMatchesRadius`（11 半径≥660、32 半径在 1920~2400、0/-5→400、超大→2400，粒子寿命/上限/虚空/末 20 刻淡出/硬拦截源码校验）并更新旧断言；全量 237 例通过。

## 2.0.0.16 —— 修复【粘附】对【头皮屑】增幅未生效 + 粒子尺寸回调（2026-12-23）

- **粘附增幅修复**：`BasaltSmokeManager.MAX_CLOUD_RADIUS` 放宽至 `32.0D`，新增 `STICK_RADIUS_STEP=2.5D`、`STICK_INTENSITY_STEP=0.30D`、`MAX_INTENSITY_SCALE=2.5D`；`SmokeCloud` 新增 `intensityScale=1.0D`，`emitterPos` 去掉 final（仅 `onStick` 跟随粘附球位置更新，`deflectCloud` 新烟推旧烟仍严禁修改）；新增 `applyStickBoost(cloud, ballPos, now, sprayTicks)`，同步扩半径/强度并更新 emitterPos/cloudCenter/sprayEndTick/topY/expireTick/lastTick；`onStick` 已有同源活跃云团直接增幅，首次粘附 `startSpray` 后紧接再 `applyStickBoost` 一次；喷射计数改为 `clamp(round(radius*26*intensityScale), 180, 520)`，使增幅可见。
- **粒子尺寸回调**：`BasaltAshParticle` 尺寸从 `0.48~0.84` 回调为 `0.26F + random*0.16F`（0.26~0.42 格），保留 4 帧不规则贴图、随机初始旋转、Y 极轴等面积均匀采样与 1.5 秒/格缓降。
- **测试**：`NetherSmokeAndGlowTest` 新增 `stickBoostAccumulatesToCap`（首次粘附 +2.5 半径/+0.30 强度并同步发射原点、连续 50 次累加至 32/2.5 封顶、`deflectCloud` 不改 emitterPos/sprayEndTick/topY）；全量 236 例通过。

## 2.0.0.15 —— 【头皮屑】4 帧不规则火山灰烟雾贴图 + 消除水平过密带（2026-12-23）

- **4 帧贴图切换**：`particles/basalt_ash.json` 改为 `rotation_craft:basalt_ash_0..3`（设计侧新绘 4 张 16×16 不规则烟絮，旧 basalt_ash.png 已删）；生成粒子随机 `sprites.get(random.nextInt(4), 3)`；构造时赋予随机初始旋转 `roll = oRoll = random*2π`，消除视觉重复规律。
- **消除水平过密带**：阶段一撞到地面或实心方块立即终止喷射（`spraying=false` 且速度全部归零），随后进入阶段二缓降/落地消失，不再贴地水平滑行堆积；`spawnBurst` 改以 Y 为极轴的标准等面积三维球面采样（`dy ∈ [-1,1]`、`horiz=sqrt(1-dy²)`、`dx=horiz cosθ`、`dz=horiz sinθ`），`targetDist=radius*random^0.42`，上/下/侧面/内部均匀饱满。
- **密度微调**：`BasaltSmokeManager` 每刻计数改为 `Mth.clamp(round(radius*26), 180, 300)`。
- **测试**：`NetherSmokeAndGlowTest` 新增 `fourFrameTextureAndUniformSphere`（4 帧全部存在且无 generic_0/big_smoke、Y 极轴采样 20 万样本上下半球/赤道带/高纬带比例均衡、源码旋转/采样/撞地终止/密度断言）并更新旧断言；全量 235 例通过。

## 2.0.0.14 —— 【头皮屑】粒子边长×3 + 恢复完整球体喷射 + 消除推开球壳感（2026-12-23）

- **粒子边长×3**：`BasaltAshParticle` 尺寸改为 `0.48F + random*0.36F`（0.48~0.84 格），仍用纯 `minecraft:generic_0` 与原版银灰白雪配色。
- **恢复完整 3D 球体喷射**：`spawnBurst` 移除贴地 `dy<0` 折返逻辑/`nearGround` 检测；阶段一向下粒子碰到地面或竖直受阻时仅 `yd=0` 保留水平速度贴地扩散（水平受阻分量归零），不再提前切阶段二，直至速度衰减完毕或喷满 18 刻后转入 1.5 秒/格缓降。
- **消除推开球壳感**：`BasaltSmokeManager.onServerTick` 删除前 20 刻每 5 刻重复发送 `BasaltSmokePushPayload`，仅保留 `startSpray` 新建烟幕时 1 次推开包；新增纯函数 `softPushShift(dist, affectRadius, baseRand01)`（近处 1.5~3.7 格、远处 0.3~1.0 格、半径外 0，falloff 下限 0.15）；`BasaltAshParticle.pushParticles` 对 `age>=6` 旧粒子按 `shift` 用 `sprayInitialSpeed(shift, DRAG)` 赋初速并切入阶段一，方向在径向归一化基础上叠加 3D ±0.28 随机湍流后重新归一化，不瞬移/不重置寿命。
- **测试**：`NetherSmokeAndGlowTest` 新增 `softPushShiftNoShell`（近多远少、半径外 0、随机钳制、非递增、内圈最小推力>外圈最大推力、源码无 nearGround/sinceStart 校验）并更新旧断言；全量 234 例通过。

## 2.0.0.13 —— 【头皮屑】纯放大火山灰粒子填满区域 + 下降速度改 1.5 秒/格（2026-12-23）

- **粒子贴图回归纯单帧**：`particles/basalt_ash.json` 仅保留 `"minecraft:generic_0"`（移除 big_smoke_0/3/6/9）。
- **纯放大火山灰粒子**：`BasaltAshParticle` 100% 使用 `sprites.first()`；尺寸 `0.16F + random*0.12F`（0.16~0.28 格）；颜色恢复原版玄武岩三角洲银灰雪系（80% `0xB8B0C0~0xDCD7E2`、20% `0x8A8490~0xA29BA8`）；`baseAlpha=0.88~1.0`；保留贴地折返、球心高速喷射、O(1) 活粒子集合、9500 软上限与新球风源放射推开旧粒子逻辑。
- **下降速度双端 1.5 秒/格**：`BasaltSmokeManager.FALL_PER_TICK` 改为 `public static final double = 1.0D / 30.0D`；`BasaltAshParticle` 阶段二 `yd = -1.0D/30.0D`，撞地检测阈值改为 `Math.abs(y-y0) < 1.0D/60.0D`。
- **喷射量**：`BasaltSmokeManager` 每刻喷射计数改为 `Mth.clamp(round(radius*22), 160, 260)`。
- **测试**：`NetherSmokeAndGlowTest` 新增 `smokePureAshAndFallSpeed`（json 仅 generic_0 且不含 big_smoke、FALL_PER_TICK 精确 1/30、粒子源码尺寸/颜色/速度校验）并更新旧 big_smoke 断言；全量 233 例通过。

## 2.0.0.12 —— 【头皮屑】浓烟幕视觉升级 + 彻底解耦喷射原点与空气粒子推开（2026-12-23）

- **烟幕状态解耦**：`SmokeCloud` 拆分固定 `emitterPos`（喷射原点，绝不被新球移动/重置/打断）、`cloudCenter`（遮挡判定中心）、`sprayStartTick`；`startSpray` 对新旧重叠旧烟仅调用 `deflectCloud` 轻推 `cloudCenter` 并小幅扩大 `radius`（上限 24），绝不改 `emitterPos`/`sprayEndTick`/`topY`；`DeflectCloud` 为纯逻辑供单测。
- **风源与脉冲**：推开包改为 `BasaltSmokePushPayload(freshPos, 0,0,0, fresh.radius+4)` 以新球喷射点为风源；新球喷射前 20 刻内每 5 刻额外发轻推脉冲；喷射包一律从 `emitterPos` 发射，密度提升为 `clamp(round(radius*18),130,220)`。
- **浓烟幕双层粒子**：`basalt_ash.json` 改为 5 帧组合（`generic_0` + `big_smoke_0/3/6/9`）；`BasaltAshParticle` 65% 浓密柔雾团（`big_smoke_*`，0.48~0.82 格，`0x9C95A6~0xC6BECF`，baseAlpha 0.56~0.78）、35% 细腻火山灰雪花（`generic_0`，0.08~0.14 格，`0xD0C8D8~0xECE6F2`，baseAlpha 0.90~1.0）；阶段二严格 `yd=-1/60` 摇曳缓降、落地即消、寿命 300、末 15% 基于 baseAlpha 淡出；`spawnBurst` 贴地检测（下方 0.6 格非空气时把向下 dy 折返压平重归一化）。
- **性能与推开**：`ACTIVE_PARTICLES` 改 `Collections.newSetFromMap(new IdentityHashMap<>())`；活粒子软上限 `9500`（超限按比例跳过）；`pushParticles` 以新球风源为原点、跳过 `age<6` 粒子、对半径内旧粒子沿径向施加约 3~5.5 格漂移的脉冲并短暂回阶段一（不瞬移/不重置寿命）。
- **测试**：`NetherSmokeAndGlowTest` 新增 `smokeDeflectPreservesEmitter`（emitterPos/sprayEndTick/topY 不变、仅 cloudCenter/radius 变化、贴图 generic_0+big_smoke、粒子性能护栏源码校验）；全量 232 例通过。

## 2.0.0.11 —— 【头皮屑】火山灰烟幕粒子与喷射动力学全面重做（2026-12-23）

- **贴图改原版火山灰**：`particles/basalt_ash.json` 改为 `"minecraft:generic_0"`（与原版 white_ash/ash 一致），不再使用旧 mod 贴图（本次未改任何 png）。
- **轻量 S2C 网络包**：新增 `network/BasaltSmokeSprayPayload`（x,y,z,radius,count）与 `network/BasaltSmokePushPayload`（旧中心→推动向量+affectRadius），在 `ModNetwork` 注册 `playToClient`；客户端处理经 `client/BasaltSmokeClientBridge`（`@OnlyIn(Dist.CLIENT)`）隔离，专用服务端零客户端类加载。
- **粒子外观与动力学重做**：`BasaltAshParticle` 尺寸 `0.055~0.10`；颜色 80% 柔和银灰白雪 `0xB8B0C0~0xDCD7E2`、20% 柔和浅灰 `0x8A8490~0xA29BA8`；生成于球心 0.2 格微球内、等面积球面方向、`targetDist=radius*cbrt(rand)`；阶段一初速 `sprayInitialSpeed(targetDist,0.84)`、每刻阻尼 0.84、`hasPhysics=true`、速度²<0.015² 或满 18 刻或碰撞切阶段二；阶段二严格 `yd=-1/60`（3 秒/格）+ `xd/zd` 摇曳 0.008、落地/受阻移除、寿命 300 刻末 15% 淡出；维护 `ACTIVE_PARTICLES`，`remove()`/切换维度清理；`pushParticles` 对旧烟幕范围内活粒子施加向外脉冲并短暂切回喷射态；提供 `spawnBurst` 静态入口并缓存 SpriteSet。
- **服务端烟幕升级**：`BasaltSmokeManager.sprayInitialSpeed` 纯逻辑；喷射期间每刻用 `PacketDistributor.sendToPlayersNear(...,64,...)` 发送喷射包（`count=clamp(round(radius*8),50,110)`）替代旧 `sendParticles`；喷射开始及每 10 刻播放 `FIRE_EXTINGUISH`（音量 0.12F、音调 1.6F）；新烟推开旧烟时发送 `BasaltSmokePushPayload`。
- **测试**：`NetherSmokeAndGlowTest` 新增 `smokeSpraySpeedAndTexture`（drag=0.84 等比级数总行程=targetDist 误差<1e-4、`minecraft:generic_0`、payload 注册与客户端桥接校验）；全量 231 例通过。

## 2.0.0.10 —— 修复 hasTrait 漏映射【头皮屑】【荧光】+ 同步喷射状态 + 荧石球明黄色拖尾（2026-12-23）

- **根因修复**：`BallPhysicsCore.hasTrait(...)` 补全 `TRAIT_DANDRUFF → FLAG_DANDRUFF`、`TRAIT_FLUORESCENCE → FLAG_FLUORESCENCE`，并将映射逻辑抽到纯逻辑类 `BallTraitMapping`（`BallPhysicsCore.hasTrait` 改为 `public static` 委托），`ownedTraits()`/`traitFired` 不再永远扫不到这两条，【头皮屑】破碎/静止前拦截与【荧光】正常激活。
- **喷射状态同步**：`BallPhysicsCore` 新增同步数据 `DANDRUFF_SPRAYING`（`defineSynchedData` 默认 false），提供 `isDandruffSpraying()/setDandruffSpraying(boolean)`，所有启动/结束喷射处改为同步写入；客户端喷射期间使用同步状态冻结、不走客户端 `onHit`/拾取判断。
- **荧石球拖尾**：`redstoneTrailTick()` 增加静止即停发（`if (this.isSettled()) return;`）；新增 `illuminateTrailColor(boolean hasFluorescence, int tint)` 纯逻辑（Core 保留 public static 委托至 `BallIlluminate`）：带【荧光】的球/组合球为明黄色系 `0xFFEE22/0xFFF244/0xFFE010`，其余红石保持红色系 `0xFF2020/0xFF4020/0xE01010`。
- **防漏测试**：`NetherSmokeAndGlowTest` 新增 `hasTraitMapping`（【头皮屑】【荧光】与既有 LOOSE/EVOCATION/ILLUMINATE/MONEY 映射回归 + Core public static 委托校验）与 `illuminateTrailColors`（明黄/红两套颜色与越界 tint），并修正 2.0.0.9 状态机测试的同步字段名；全量 230 例通过。

## 2.0.0.9 —— 【头皮屑】喷射烟幕统一设在静止与破碎前（状态机改造）（2026-12-23）

- **状态字段**：`BallPhysicsCore` 新增 `dandruffPendingBurst`（false=喷完静止 / true=喷完真正破碎）与 `dandruffAnchorPos`（喷射锚定位置），`resetThrowTraitFlags` 同步重置。
- **破碎前拦截**：`burst()` 顶部（尖刺/音效/掉落/discard 之前）：喷射中且未到结束刻直接 return；首次触发 `FLAG_DANDRUFF && TRAIT_DANDRUFF && !isPhantomReplay && !multishotSide` 时置 `dandruffTriggered/dandruffSpraying/dandruffPendingBurst=true`、记录锚点与 `sprayEndTick`、清零速度/滚动、`setNoGravity(true)`、启动烟幕并 return 暂缓破碎。
- **静止前拦截**：`enterSettledState` 对称启动喷射（`dandruffPendingBurst=false`、记录锚点、`setNoGravity(true)`），暂缓 `setSettled(true)`。
- **喷射期间锚定物理**：`tick()` 顶部（`super.tick()` 前）以 `BasaltSmokeManager.sprayAction` 纯状态机驱动：喷射中持续 `setPos(anchor)`、速度归零、`tickCount++`、维持荧光光源并直接 return（不执行常规物理/碰撞）；到期后清空喷射/锚点、恢复重力，`pendingBurst` 为真则立即 `burst()`，否则 `enterSettledState(null)` 正式静止。
- **防重复碰撞与拾取**：`onHit` 顶部、`interact` 右键捡起与 `playerTouch` 在 `dandruffSpraying` 期间直接返回，喷射破碎前 5 秒无法被碰撞触发或白嫖拾取。
- **纯逻辑与测试**：`BasaltSmokeManager` 新增 `SprayAction`（NONE/HOLD/SETTLE/BURST）、`sprayAction(...)` 与 `shouldStartDandruffSpray(...)`；`NetherSmokeAndGlowTest` 新增 `dandruffStateMachine` 验证静止前/破碎前拦截、喷满 5 秒转移与单趟仅触发一次；全量 228 例通过。

## 2.0.0.8 —— 补齐玄武岩球与荧石球的球标签 + 防漏单测护栏（2026-12-23）

- **标签补齐**：`data/rotation_craft/tags/item/balls.json` 与 `balls/solid.json` 末尾追加 `rotation_craft:basalt_ball`、`rotation_craft:glowstone_ball`（2.0.0.7 实际漏写），被 `cuttable.json` 引用后切石机与 JEI 自动识别。
- **测试护栏**：`NetherSmokeAndGlowTest` 新增 `ballTagsCoverNewBalls`，直接读取两份标签并断言 `hellfire_ball`、`magic_quartz_ball`、`netherite_ball`、`basalt_ball`、`glowstone_ball` 全部同时存在。
- **结果**：全量 227 例通过，构建部署 2.0.0.8。

## 2.0.0.7 —— 魔法石英附魔去重 + 数值调整 + 照明静止失效 + 玄武岩球【头皮屑】& 荧石球【荧光】（2026-12-23）

- **附魔书 Tooltip 去重**：`BallEvocation.appendBookTooltip` 删除手动遍历 `STORED_ENCHANTMENTS` 的循环，仅保留 `evocation.book_hint` 提示行（原版 `ItemStack.addDetailsToTooltip` 已自动渲染储存附魔）；组合球继承 `BallItem` 同享去重。
- **数值与狱火球**：圆石5 / 铁6 / 钻石8 / 下界合金11 / 铜6 / 滴水石4 / 回响25；狱火球移除 `FLAG_LOOSE`（去【松散】）。
- **照明静止失效与染色到期**：`BallPhysicsCore` 主 tick 的【照明】条件增加 `&& !this.isSettled()`；新增 `ModAttachments.ILLUMINATE_EXPIRE_TICK`（long，服务端内部），`BallIlluminate.tick` 每刻在区域内记录 `gameTime + illuminateGlowTicks()`；`onEntityTickPost` 通过纯函数 `shouldClearIlluminateColor` 在未发光或到期（即使 `GLOWING` 仍存在）时把 `ILLUMINATE_COLOR` 归零；效果移除/到期也清到期刻。
- **新球与特性**：`ModItems` 新增 `BASALT_BALL` / `GLOWSTONE_BALL`；`BallBehavior` 新增 `FLAG_DANDRUFF = 1<<16`、`FLAG_FLUORESCENCE = 1<<17` 及 `hasDandruff()/hasFluorescence()`，玄武岩球（伤害4/重量6/弹性3/蓄力5/稀有14/无坚固【头皮屑】/BASALT 音）、荧石球（伤害1/坚固20/重量5/弹性3/蓄力3/稀有10/【照明】【荧光】/GLASS 音）；`BallChanceTrait` 新增 `DANDRUFF`/`FLUORESCENCE`（1<<24/25）并纳入 `PER_THROW`；`BallPhysicsCore` 新增 `TRAIT_DANDRUFF`/`TRAIT_FLUORESCENCE` 映射；切球索引追加 24 玄武岩 / 25 荧石，`BallFragments` 与 `Ball3DModels.KEYS` 同步；`BallTooltip` 头皮屑三参（带 desc.dandruff）、荧光两参（无 Shift 描述）。
- **全链路资源**：新增两颗球的配方（十字 `45682`：玄武岩/荧石粉各 4 边+1 中心）、`balls` 与 `balls/solid` 标签、物品/模型/3D(q1-q4)/弩/流星锤/半球/四分片/组合分片 `24..25` 全部 JSON；`ball_half/ball_quarter/combo_ball`（8 处分发）追加 24/25，`flail.json` 与 `crossbow.json` 追加 basalt/glowstone；中英语言新增 4 个名称键 + 头皮屑/荧光词条键（无 desc.fluorescence）。所有贴图沿用设计侧已落盘 png，未改动任何 png。
- **【头皮屑】火山灰烟幕**：新增 `ModParticles.BASALT_ASH` + `particles/basalt_ash.json` + 客户端 `BasaltAshParticle`（3 秒/格匀速下降 `-1/60`、无重力、水平快速阻尼、实体碰撞立即移除、寿命300、末20%淡出）；`RotationCraftClientModBus` 注册 provider；新增 `BasaltSmokeManager`：烟幕半径 7~11 随机、喷射 100 刻、顶部遮挡面喷射后按 1/60 下降、重叠推开/扩半径（上限 24、单维上限 32 团）、每刻 24~40 颗粒子、纯几何 `isBlockedByCloud`；监听 `LivingChangeTargetEvent` 阻断被烟幕挡住的仇恨变更，每 5 刻扫描烟幕内/视线被挡的 `Mob` 清除 `getTarget`/`ATTACK_TARGET`/`NeutralMob` 愤怒；`BallPhysicsCore` 在 `enterSettledState` 首次触发原地喷射并悬停至喷射结束才静止，`burst()` 未触发时原地起独立烟幕；`BallStickHelper` 每次粘附叠加喷射/半径/延时。
- **【荧光】动态光源 + 持续普通发光**：新增 `BallLightManager`：仅替换空气或静态水源为 15 级 `Blocks.LIGHT`（绝不覆盖实体方块），球移动/破碎/拾取/移除/维度卸载立即还原旧状态，每 10 刻兜底清理；`BallPhysicsCore.tick()` 在 `!isTough()` 早退前调用，每 5 刻对半径 `fluorescenceGlowRadius=5` 内活体（排除 owner）施加 `GLOWING`（`fluorescenceGlowTicks=100`），不触碰 `ILLUMINATE_COLOR`；`BallStickHelper` 粘附时同样刷新光源与发光。
- **配置**：`Config` 新增 `basaltSmokeMinRadius=7.0`、`basaltSmokeMaxRadius=11.0`、`basaltSmokeSprayTicks=100`、`fluorescenceGlowRadius=5.0`、`fluorescenceGlowTicks=100`。
- **测试**：新增 `NetherSmokeAndGlowTest`（烟幕几何遮挡/7 球伤害与新球属性/特性与 Tooltip/照明到期/接入与配置校验）并适配旧索引测试，全量 226 例通过。

## 2.0.0.6 —— 【融化】上限单独放行 + 方块火焰粒子修复 + 重写【远古】斩杀消散粒子（2026-12-23）

- **【融化】上限放行**：`BallHeatHelper.ballMaxHeat/clampBallHeat` 新增 4 参 meltThreshold 重载（旧 3 参委托 meltThreshold=0）：带【狱火X】仍优先锁死 X；其他球基础上限 `heatLivingMax`，带【融化】阈值（如冰球【融化500】）单独放行至 `max(实体上限, meltThreshold)`；`BallPhysicsCore.maxHeat()` 传入 `p.meltThreshold()`。
- **方块火焰粒子修复**：粒子调度与传导步长 dt 解耦（每 5 刻独立执行）；预算改为 48 包；轮转起点 `(gameTime/5) % total`；火焰优先两趟环形扫描（先 `heat >= heatScalding` 火焰，再用 `5.0F <= heat < heatScalding` 烟雾补位），仅真正发送时计预算、跳过地下/低温不占额度；上方遮挡判定改为 `!isSolidRender()`（草/花/雪片/铁轨下方可正常冒火）。
- **【远古】斩杀消散粒子重写**：新增双端安全 `ModParticles` 注册 `ANCIENT_PIXEL`（`SimpleParticleType(false)`）并在 `RotationCraft` 构造注册；新增 `assets/rotation_craft/particles/ancient_pixel.json` 与客户端 `AncientPixelParticle`（SingleQuadParticle，1 像素 0.032 / 2 像素 0.058 锐利方块、真实取色、hasPhysics=false、gravity=0、向上加速 0.014 上限 0.42、水平阻尼 0.96、寿命 14~26、前 60% 不透明后 40% 淡出缩小、低亮下限）；`RotationCraftClientModBus` 通过 `RegisterParticleProvidersEvent.registerSpriteSet` 注册 provider。
- **`AncientExecutionClientFx` 重写**：移除 DustParticleOptions；全图遍历贴图（alpha<=128 过滤，ARGB.red/green/blue 取色）缓存 `PALETTE_CACHE`，读不到资源时回退 `DynamicTexture.getPixels()`；资源包重载在 `RotationCraftClient` 清空色板缓存；每刻按碰撞箱体积生成 10~28（普通人型约 14）个彩色像素粒子；维护上一刻处决实体快照，死亡/移除时额外爆发 60~90 个冲天消散粒子。
- **测试**：`HeatConductionTest` 新增融化上限用例（冰球 500 可累积到 500、普通球 200、狱火+冰球锁 50、负值归零、兼容重载），全量 221 例通过。

## 2.0.0.5 —— 球热量上限锁定（狱火球锁 X / 其他球与实体同上限）（2026-12-23）

- **纯逻辑上限**：`BallHeatHelper.ballMaxHeat(hasHellfire, hellfireValue, entityMaxHeat)` 与 `clampBallHeat(...)` —— 带【狱火X】的球上限锁死 X（完整狱火球【狱火50】=50.0F），其他球上限 = `Config.heatLivingMax()`（默认 200.0F），负值钳制回 0。
- **全部写入口封顶**：`BallPhysicsCore` 新增 `maxHeat()`；`setHeatValue` 用 `min(heat, maxHeat())` 并保持 ≥0；`addHeat`/`addConductedHeat` 用 `Math.min(maxHeat(), heat + amount)`；`resetThrowTraitFlags`、`setItem`、`readAdditionalSaveData`（含旧存档 `rc_heat`）在保底 `hellfireInitialHeat` 后同样经 `maxHeat()` 封顶，狱火球精准锁死在 X，普通球无法突破 200。
- **测试**：`HeatConductionTest` 新增上限锁定用例（狱火50、组合【狱火25】、普通200、负值归零、叠加不超限），全量 220 例通过。

## 2.0.0.4 —— 热量传导系统性能优化 + 狱火球长期恒温热源（2026-12-23）

- **方块热循环零实体查询**：`BallHeatHandler.onServerTick` 改为纯方块 6 邻居传导快路径（预创建 `MutableBlockPos`、`Long2FloatOpenHashMap` blockDeltas、6 元素原始数组、`level.isRaining()` 不下雨短路、5 参 `heatMediumOf` 重载、`clearCache` 同步清 `CONDUCT_MEDIUM_CACHE`）；删除 `scaldPlayersStandingOnHotBlocks` 全热方块实体查询，烫脚与方块→实体导热反转到 `onEntityTick`/`conductBallHeat` 的实体侧，按 `isNearHotChunk` O(1) 索引决定是否进入。
- **热区块索引与防雪崩**：`ProspectingHeatData` 维护 `Long2IntOpenHashMap chunkCounts`（新增/移除/反序列化重建，`isNearHotChunk` 查 3×3 区块），`MAX_ENTRIES` 降至 2048；`setHeatAndClean`/`addConductedHeat`/`applyConductedDeltaRaw` 满表拒绝新建，仅 `addHeat` 允许直接遍历 `entries` 淘汰最旧（移除全表 HashMap 拷贝）；`BallHeatConduction` 新增 `MIN_LIVE_HEAT=0.5`、`MIN_SPREAD_SOURCE_HEAT=2.0`、`MIN_SPREAD_DIFF=1.0`、低热归零、向 0 热冷邻居扩散门槛、封闭同温石头兜底冷却、`blockStepTicks`（≤256→2、≤1024→4、否则 10）与 `computeBlockSixFaceStep` 零分配快路径。
- **弹性步长**：方块按活跃数自适应 dt（仅 `gameTime % dt == 0` 步进、速率按 dt 放大）；实体与球固定 dt=4（`tickCount % 4 == 0`），每秒散热速率与 dt=1 一致；实体邻居紧贴查询合并为单次 `getEntities(self, bb.inflate(SHELL), ...)` 并按中心相对位置归面。
- **粒子预算**：方块粒子仅 `heat >= 5.0`、仅上方一格为空气时发射、每 5 刻、`MAX_BLOCK_PARTICLES_PER_BURST=32` 按步长抽样硬上限。
- **狱火球恒温热源**：`BallPhysicsCore.setItem`/`resetThrowTraitFlags` 按 `hellfireInitialHeat` 保底为 `hellfireThreshold`（完整狱火球 50.0F、组合球【狱火X】为 X），`addAdditionalSaveData`/`readAdditionalSaveData` 持久化 `rc_heat`（读取后同样保底）；`BallHeatConduction` 新增 5 参 `computeSixFaceStep(..., preserveSelfHeat, faces)`（环境散失全 0、自身热量不因导热减少但照常向更冷目标输热）；`conductBallHeat` 对 `hasHellfire()` 启用 preserveSelfHeat，仅非恒温球写回扣减自身热量；外部 `setHeatValue`/`tryClearHeat` 仍可用。
- **测试**：`HeatConductionTest` 新增 6 例（dt=1/2/4/10 每秒同速率与守恒收敛、MIN 常量与防雪崩门槛、地下封闭冷却、blockStepTicks 分档、preserveSelfHeat 恒温 50 与目标单调收敛不反超、初始热量 50/X），全量 219 例通过。

## 2.0.0.3 —— 狱火球合并 + 热量传导系统重写（2026-12-23）

- **狱火球合并**：移除 `netherrack_ball` / `magma_ball`，新增 `hellfire_ball`（伤害5/坚固20/重量6/弹性2/蓄力3/稀有16/【松散】/【狱火50】/SoundType.STONE）；配方改为 `["MNM","NMN","MNM"]`（岩浆块 M + 下界岩 N，产出 1）；切球索引前移至 24 颗（21 狱火 / 22 魔法石英 / 23 下界合金），`BallFragments.sources/SHORT_NAME/SHORT_ID`、`Ball3DModels.KEYS` 同步，删除 24 号切片/组合分片与全部 netherrack/magma JSON，重建 hellfire 整套物品/模型/3D/弩/流星锤/分片/组合分发与语言；移除 `FLAG_HIGH_HEAT`、`hasHighHeat`、`BallChanceTrait.HIGH_HEAT`、`TRAIT_HIGH_HEAT` 及全部高热分支与旧配置 `highHeatTransferAmount`。
- **【狱火X】数值类词条**：`Fragment.scaled` 均分、`plus` 相加、`floor` 向下取整、`withThresholds` 保留 out.hellfire、`combineQuad` 份数≥1 取 floor 和、`comboProfileRaw` 写回；命中实体/方块每趟一次 `shouldTriggerHellfireOnHit` → 置 `hellfireIgnited = true` 后 `triggerHellfireSplash(level, ball, X)` 向半径 5 格球形内全实体与非空气方块注入 X 热量（球/生物/其它实体与方块保护检查齐全）+ 熔岩泼洒粒子（LAVA/FALLING_LAVA/FLAME）与 BLAZE_SHOOT；删除旧“热量满阈值/静止满阈值”触发与 `igniteHellfire`；`Config` 删除 `hellfireHeatTransferAmount` 只留 `hellfireIgniteRadius=5.0`；【狱火】不再阻止外部导热/引雷清零（`tryClearHeat` 去拦截），仅在球自身 `canNaturalDecay=false` 时禁止空气/水/雨自然散失。
- **热量系统重写**：新增纯逻辑 `BallHeatConduction`（介质倍率 AIR1/RAIN5/WATER20/DIRT5/STONE10/METAL50/OTHER2；实体导热 5+5×金属甲件数；热量只能从高到低；能量守恒；加热钳制；多步单调收敛；0 热量不开启散热）；`ProspectingHeatData` 新增 `isEmpty/snapshot/addConductedHeat/setHeatAndClean/contains/lastHeatedTickAt/heaterAt`；`BallProspecting` 新增 `countMetalArmorOnly/heatMediumOf`（独立缓存）；`BallHeatHandler` 重写为每刻六面薄壳（0.05 格）传导：玩家/生物/非生物实体、球实体（`ballHeatTick` 经 `conductBallHeat`）、世界方块（双缓冲写回、方块上限、矿石爆破、粒子与烫脚保留），移除旧 1 秒宽限后 0.2 衰减与 5 刻 settle 逻辑；`BallPhysicsCore` 新增 `lastHeatedTick`、`addConductedHeat`（不刷新宽限期），`addHeat` 刷新，`setHeatValue` 钳制>=0并复位引雷边沿，`tryClearHeat` 直接清零复位边沿；`BallHeatHelper.checkExternalHeatThresholds` 供传导/爆发即时结算融化/引雷（不触旧静止狱火）。
- **测试**：更新 `NetherBallsLogicTest`、新增 `HeatConductionTest`（7 例覆盖空气/雨/介质/实体倍率/高到低/守恒收敛/狱火不自然散失/0 热量），全量 213 例通过。

## 2.0.0.2 —— 【狱火100】热量爆发改版 + 5 条下界词条粘附适配与非生物/球实体粘附修复（2026-12-23）

- **【狱火】爆发改版**：狱岩球 `.withHellfire(100)`（Tooltip 自动显示【狱火100】）；保留「热量永不降低」守卫（`canApplyHeatChange` / `tryClearHeat`）与单次触发逻辑。`Config` 移除 `hellfireIgniteTicks`，新增 `hellfireHeatTransferAmount`（默认 150.0，0~1000），`hellfireIgniteRadius` 保持 5.0 并更新注释。`BallHeatHelper.igniteHellfire` 重写：半径 5 格球形范围内所有实体（球实体 `addHeat(150)` + 立即 `checkExternalHeatThresholds`、生物遵守 PVP 保护、其它非生物实体同样加 `PROSPECTING_HEAT`/`LAST_HEATED_TICK`/点燃）与非空气方块（球形筛选 + 区块加载 + 保护检查后 `ProspectingHeatData.addHeat(..., 150, ...)`）注入 150 热量，保留 FLAME/LAVA 粒子与火焰音效；所有调用点先置 `hellfireIgnited = true` 防多球链式递归。
- **粘附修复**：`BallStickHelper.stickTick` 允许非生物实体/球实体目标存活时持续贴附（仅判 `target == null || !isAlive || isRemoved`）。
- **5 条下界词条粘附适配**：`stickStrikeInner` 生物分支新增【远古N】（伤害命中后 `AncientExecutionTracker.onAncientHit`）、【高热】（无视落地条件加 50 热 + 点燃）、【唤魔】（`BallEvocation.tryStealEnchantment` 成功即 return）；非生物/球实体目标新增【高热】传热（球走 `addHeat` + 阈值结算，其它加附件热量）；方块粘附新增【高热】方块加热（保护检查 + `ProspectingHeatData`）；C 段新增【狱火】每刻强制 `igniteHellfire`（先置位防递归）；【耐热】被动生效注释标注。
- **测试**：`NetherBallsLogicTest` 新增 2.0.0.2 断言（狱火100/旧50清理/配置150/守卫保留/链式先置位/粘附存活判定/5 词条适配），全量 211 例通过。

## 2.0.0.1 —— Tooltip 精简与【远古】局部染红、【高热】全实体传热、组合球分片模型补齐（2026-12-23）

- **Tooltip 清理**：【狱火】【高热】【唤魔】不再显示多余 Shift 说明（仅保留常显词条行）；【耐热】保留 `真（合）金不怕火炼` Shift 描述；【远古】改为单行文本，仅 `远古（0:15）` 由 `effectWithDuration` 局部染红，删除拆行 warningLine、整行 RED 与额外 detailLine；中英语言删除 5 个不再使用的键并改写 `entry.ancient` 为 `%1$s / %2$s` 单行格式。
- **【高热】全实体传热**：`BallHeatHelper.checkExternalHeatThresholds` 供外部热源加热球后立刻结算融化/引雷/狱火阈值（静止球亦可触发）；`BallPhysicsCore.onHitEntity` 在 hurtServer 之前对任意实体传热 —— 命中球实体走 `addHeat` + 立即阈值结算，命中生物保留 PVP 保护，命中非生物实体（矿车/船/盔甲架等）同样写入 PROSPECTING_HEAT + LAST_HEATED_TICK 并超过点燃阈值续燃。
- **组合球切片模型**：新增 16 个 `combo_piece_21..24_{1..4}.json`（分别映射 netherrack/magma/magic_quartz/netherite 的 quarter 贴图）；`items/combo_ball.json` 的 gui 与 fallback 共 8 处 combo_slot select 全部补齐 when 21..24 分发。
- **测试**：`NetherBallsLogicTest` 新增外部热源阈值结算（含耐热免疫融化/狱火单次引雷）；`BallTooltipTest` 新增 Tooltip 规则/语言键与组合球分片模型/8 处下发覆盖测试；全量 210 例通过。

## 2.0.0.0 —— 下界维度篇：4 颗新球、5 条新词条、【远古】药水与处决、【引雷】边沿单次触发（2026-12-23）

- **新球（4 颗）**：狱岩球【松散】【狱火50】、熔岩球【松散】【高热】、魔法石英球【魔法】【唤魔】、下界合金球（fireResistant）【穿甲】【耐热】【远古50】；物品注册、配方、切球来源（下标 21..24）、短名/半成品/弩/流星锤/3D 模型、标签与双语语言全部接入；创造栏与 JEI 自动展示。
- **词条模型**：BallProfile 新增 `FLAG_HIGH_HEAT / FLAG_EVOCATION / FLAG_HEAT_RESISTANT` 与 `hellfireThreshold / ancientThreshold` 字段及 helper；BallFragments 全链路透传（阈值切开不缩放、组合取最高；耐热通过 flags 组合 100% 生效且不进 PER_THROW）；BallChanceTrait 新增 HIGH_HEAT / EVOCATION；BallTooltip 补齐 5 条新词条常显与 Shift 描述。
- **【狱火】+【引雷】改造**：BallPhysicsCore 统一 addHeat/tryClearHeat/setHeatValue，带【狱火】拒绝任何降热（含引雷清零）；引雷改为 `shouldTriggerThunder` 满热边沿单次触发，无狱火清零后可再劈、有狱火整趟只劈一次；【狱火】满热冒火焰粒子，命中实体/方块或静止时单次点燃半径 5 格（豁免投掷者、遵守 PVP 保护）。
- **【高热】**：未落地命中实体/方块直接传递 50 热量（实体受 heatLivingMax 封顶，方块经 ProspectingHeatData 加热）；触地那一刻（dir==UP / onGround / settled）仍先加温再置 hasTouchedGround；熔岩粒子持续散发。
- **【唤魔】**：新增 BallEvocation —— 附魔书态判定、`BallAmmo.isBall` 首行拦截（不可手扔/弩/球堆/切石机/流星锤/发射器），BallItem.isFoil 与附魔书 tooltip，命中概率窃取 1 条附魔并生成附魔书态掉落物；BallAnvilHandler 新增附魔书态按原版规则合并（canEnchant、互斥、同级未满 +1）。
- **【耐热】+【远古】**：火/岩浆伤害免疫（球实体 fireImmune + hurtServer、BallHeatHelper 跳过融化、ItemEntity 掉落物经 EntityInvulnerabilityCheckEvent 防火）；ModEffects 注册 AncientEffect（负面，伤害最终 +level%），新增自定义伤害类型 ancient_execution 及其 bypass 标签与中英死亡文本；AncientExecutionTracker 命中赋予/升级【远古】，达到阈值触发永久每秒流失 10% 初始最大生命值处决（附件持久化 + 唯一属性修饰符 + 最后一滴血真伤斩杀/兜底死亡，死亡与重生清理）；客户端 AncientExecutionClientFx 生成纹理取样消散尘埃粒子。
- **配置**：hellfireIgniteRadius=5.0 / hellfireIgniteTicks=100 / highHeatTransferAmount=50.0 / evocationStealChance=0.02 / ancientDurationTicks=300 / ancientDrainPercentPerSec=0.10。
- **测试**：新增 NetherBallsLogicTest（狱火/引雷/高热/唤魔/耐热/远古/碎片透传），全量 207 例通过。

## 1.2.3.84 —— 【逆流】描述改为常显双行（含彩虹色第二行）（2026-12-20）

- `BallTooltip.Entry` 新增常显附加行字段：`Entry(Component text, Kind kind, List<Component> extraLines, List<Component> details)`；保留旧工厂与新增四参工厂；`detail()` 兼容不变。
- `FLAG_INVERT` 分支改为常显主行 `tooltip.rotation_craft.entry.invert`（【逆流】进入逆流时间）+ 常显彩虹第二行 `tooltip.rotation_craft.entry.invert.warning`（%1$s秒之后时空将会错乱，秒数取 `invertDurationTicks()/20`），传入 `extraLines` 而不再放 `details`（Shift 折叠区）；径向菜单 `nameOf(entry.text())` 仍只取【逆流】。
- `BallItem.appendBallTooltip` / `BallClusterItem` 渲染循环：无论是否按住 Shift 先逐行输出 `extraLines()`，仅 Shift 时才缩进输出 `details()`。
- 中英文语言更新 `entry.invert` 文案并新增 `entry.invert.warning`，移除不再引用的 `desc.invert` / `desc.invert.warning`。
- `BallTooltipTest` 新增 `entryExtraLines`（含 nameOf 校验），全量 184 例通过。

## 1.2.3.85 —— 修复【逆流】常显彩虹第二行被注释吞掉不显示（2026-12-22）

- 根因：1.2.3.84 向 `BallItem.appendBallTooltip` 插入 `extraLines()` 循环时，PowerShell 行插入把 `for` 循环拼到了上一行 `// 常显附加行` 注释的同一行，导致整段循环被当作注释；`BallClusterItem` 同样被拼成单行。
- 修复：抽 `BallTooltip.renderLines(Entry, boolean shift)`（词条名 → extraLines → Shift 时缩进 details），`BallItem` 与 `BallClusterItem` 两条渲染路径统一改为调用它；新增 `BallTooltipTest.renderLinesOrder` 覆盖「不按 Shift 也输出常显附加行」。
- 全量 185 例通过。

## 1.2.3.86 —— 四球双层立体 3D 实体建模接入与【逆流】虚影独立无敌帧（2026-12-22）

- **3D 双层管线通用化**：`Ball3DModels` 新增 `CORE_KEYS`（invert/preserve/tidal/echo/talisman）、`TRANSLUCENT_KEYS`（invert/preserve/tidal）、`EMISSIVE_CORE_KEYS`（invert/tidal/echo）与 `CORE_MODELS`；`innerCorePart(key)` / `isTranslucentKey(key)` / 新增 `isCoreEmissive(key)`；`BallRenderer` 与 `FlailHeadRenderer` 内芯光照改为 `coreLight = isCoreEmissive(key) ? LIGHT_FULL : light`。
- **4 颗球 3D 模型**：
  - `preserve`：`ball3d_preserve(.q1..q4).json` 复用中空外球壳几何（贴图 `block/ball3d/preserve`）；`ball3d_preserve_core.json` 9 个元素 —— 3 颗大小错落甜浆果（大/中/小分别映射左上/右上/左下象限 UV）+ 2 颗蜂蜜微气泡（右下 UV）。
  - `tidal`：壳按面朝向映射四分区 UV（up 暖金、east/south 珊瑚、west/north 晶蓝、down 深蓝）；`ball3d_tidal_core.json` 8 个多阶嵌套切面（外淡青 Q1 / 中 Q2,Q3 / 内电青 Q4）。
  - `echo`：壳走 cutout（非半透明），UV 按上下/南北/东西方向映射裂隙镂空；`ball3d_echo_core.json` 半径 2.7 体素外表面球核（54 块合并面，UV [0,0,16,16]）。
  - `talisman`：保留原整球/象限几何；新增 `ball3d_talisman_core.json` 10 个元素 —— 外扩 0.2 的横带四周 + 两组错位竖带 + 符头/符尾薄片（横带 UV [0,0,16,8]、竖带 [0,8,8,16]、薄边 [8,8,16,16]）。
  - 15 张既有像素贴图仅引用未改动。
- **虚影独立无敌帧**：新增 `PhantomIFrameTracker`（`IFRAME_TICKS=10`，按 `(channelId, targetId)` 隔离的表 + 纯逻辑 `decide`；`hurtWithIndependentIFrames` 临时清零 `invulnerableTime`、保存/恢复 `lastHurt`、失败回滚、定期清理过期条目、`clear()`）；新增 `mixin/LivingEntityAccessor`（读写 `lastHurt`）并注册 mixins.json；`TimePhantomEntity` 的 `doAttack`/`doIndirectDamage`/`applyArrowHit`/`applyGenericHit` 与 `BallPhysicsCore` 虚影回放命中伤害全部接入；`TimeInvertManager.onServerStopping` 清空追踪表。
- 新增 `PhantomIFrameTrackerTest`（决策规则/通道隔离/3D 双层判定），全量 188 例通过。

## 1.2.3.87 —— 符箓球 3D 实体外观重做为「书与笔」（2026-12-22）

- 重映射 `ball3d_talisman.json` 与 `ball3d_talisman_q1..q4.json` 的 UV（30 / 12 / 12 / 12 / 12 个元素，全部 UV ∈ [0,16]）：上下精装皮革封面（y>6 或 y<2）→ Q1 `[0,0,8,8]`；-X 侧中间 `west` 书脊面 → Q2 `[8,0,16,8]`；中间层 `north`/`south` 书页 → Q4 `[8,8,16,16]`；`east` 与次级过渡面 → Q3 `[0,8,8,16]`。
- 完全重写 `ball3d_talisman_core.json`（10 元素，删除全部旧十字条带）：-X 书脊 2 条凸楞（Q3）、上/下书皮微凸盖板（Q3）、斜插鹅毛笔（笔尖 Q2 下半 / 羽管 Q2 上半 / 3 层羽片 Q1，单轴 `z` `-22.5°` 合法 rotation）、书口下沿书签角（Q4）；Z-fighting 全部外扩。
- 新贴图 `talisman.png`（32×32）与 `talisman_core.png`（16×16）仅引用未改动；渲染管线保持 talisman 实心球 + 非自发光 core。
- 模型 JSON 语法合法、UV 越界 0、rotation 合规（5 处均为单轴 z -22.5）；全量 188 例测试通过。

## 1.2.3.88 —— 测试假人 mod（damage_tester）假人纳入敌对生物判定（2026-12-22）

- 新建 `BallHostility`：`isDummyHostileId(Identifier)` 按注册表 ID 识别 `damage_tester` 命名空间下的 `damage_tester` / `small_damage_tester` / `hanging_damage_tester` / `minecart_damage_tester`（及任何 `*damage_tester`）；`isHostile(Entity)` = 原版 `Enemy` 或假人 ID。零硬依赖，无任何 `net.star1mp.damagetester.*` import。
- 接入点：`BallWisdomHelper.isSameSide`（【善良】不再弹开假人、电击链可正常弹射假人）、`isTarget`（【智慧】自动锁定假人）、两处同档同距优先判定（改按 `BallHostility.isHostile`）；`BallIlluminate.factionColor`（假人标红光并可触发智慧最高优先级档）；`BallPhysicsCore` 同阵营调试日志。`BallMobAI` 未改动（假人非 Mob）。
- 新增 `BallHostilityTest`（4 种假人 ID + 自定义后缀 true，其它命名空间/普通生物/null false），全量 190 例通过。

## 1.2.3.89 —— 修复紫水晶球（【智慧】）高速飞行丢失锁定（2026-12-22）

- **速度自适应重锁**：`BallWisdomHelper.effectiveRelockInterval(speed, configured, radius)` —— 低速（≤0.6）保持配置值；高速按 `floor(半径×0.4 / 速度)` 缩短并夹在 `[1, 配置值]`；`ballTickPost` 重锁冷却重置改用该函数。
- **线段扫描**：`tryWisdomLock` 搜索盒改为沿本刻路径 `[tickTickStartPos, position]` 构造 `new AABB(start, end).inflate(wisdomRadius)`；距离筛选改用 `pointToSegmentDistanceSqr(candidateCenter, start, end) <= r²` 或包围盒到终点距离 ≤ r²；跳过 `isInEntityRehitCooldown` 目标。
- **解耦首次锁定与持续制导**：`BallPhysicsCore` 新增 `wisdomLockedTargetId / wisdomLockedTicks / wisdomLockedBlockedTicks` 与包级 `isInEntityRehitCooldown(Entity)`；`lockOnto` 记录锁定目标并置 `needsSync = true`；新增 `steerLockedTarget` 每刻运行（合法性/距离/发光 400 刻上限/遮挡累计 >4 刻释放、0.8 身高瞄准 + 0.35 提前量、保持速度大小并 `needsSync`、不重复扣 `wisdomUsesLeft`）；普通目标按自适应间隔检测更高档发光目标抢占。`effectiveChaseRange` 用于已锁定目标追踪保持距离。
- **命中后清理**：`onHitEntity` 命中结算后清空锁定目标，若 `wisdomUsesLeft > 0` 立即把重锁冷却压到 ≤1 刻；进入静止态或次数耗尽同步清空锁定。
- 新增 `BallWisdomHelperTest`（重锁间隔/线段距离/追踪保持距离），全量 193 例通过。

## 1.2.3.90 —— 【智慧x】未击中目标优先 + 【逆流】虚影独立无敌帧完整修复（方案 A）（2026-12-22）

- **【智慧x】未击中优先**：`BallPhysicsCore` 新增 `wisdomHitTargets` / `hasWisdomHit`，真实伤害结算后记录命中目标；`FlailHeadEntity.launch` 清空；`BallWisdomHelper.isBetterCandidate` 统一优先级（未击中 > 三档发光 > 距离 > 敌对），接入 `tryWisdomLock` / `steerToward` / `findHigherTierTarget` 全部索敌循环；`steerLockedTarget` 抢占保护：不会为已击中过的发光目标抢占未击中过的普通目标。
- **虚影独立无敌帧**：彻底删除 `BallPhysicsCore.stepPhantomReplay` 两处残留 `target.setInvulnerableTime(0)`；两处 `onHitEntity + triggerPhantomImpactEffects` 用 `PhantomIFrameTracker.runWithChannel(this.getUUID(), ...)` 包裹；`PhantomIFrameTracker` 新增 `deriveSubChannel` / `ACTIVE_CHANNEL` / `runWithChannel`（嵌套安全）/ `hurtWithContext`；通道细化：近战 = 虚影 UUID、间接伤害 = `indirect` 子通道、箭 = `arrow.getUUID()`、通用弹射物 = `carrier.getUUID()`；`BallShockChain`（shock）、`BallExtraTraits.shriekHurt`（shriek，末影龙部件在上下文内保存/恢复龙本体 invul + lastHurt）、`BallThunder`（thunder）、`DripstoneShard`（dripstone）在虚影上下文下统一走独立子通道。
- **重复 Mixin 清理**：`LivingEntityAccessorMixin` 补 `rotationcraft$setLastHurt`，`PhantomIFrameTracker` 改引用它；删除 `mixin/LivingEntityAccessor.java` 并从 `rotation_craft.mixins.json` 移除。
- 测试：`BallWisdomHelperTest` 增 `candidatePriority`；`PhantomIFrameTrackerTest` 增 `subChannelsAndContextStack`（子通道确定性/隔离、上下文嵌套压栈恢复）；全量 195 例通过。

## 1.2.3.91 —— 修复【智慧x】追踪白扣次数、失重提前失效与追踪力度不足（2026-12-22）

- **锁与寻敌互斥**：`ballTickPost` 寻敌条件改为 `!isSettled() && wisdomUsesLeft > 0 && wisdomLockedTargetId == null`，已锁定目标飞行途中不再重复 `tryWisdomLock` 白扣次数。
- **最后一次锁定不再提前失重/清锁**：删除 `wisdomUsesLeft == 0 && wisdomLockedTargetId != null` 强行清锁块；失重区间改为调用 `BallWisdomHelper.shouldDisableGravity(...)`（最后一次锁定保持失重，命中/失效释放后立刻恢复重力）。
- **空追计时修正**：重锁冷却用局部 `interval`（速度自适应），未锁到时 `wisdomNoTargetTicks += interval`（不再按固定 10 刻虚增）。
- **仍追踪判定**：`stillTracking` 改为 `wisdom() > 0 && (wisdomUsesLeft > 0 || wisdomLockedTargetId != null)`，防止最后一次追踪被【空气动力球】/【忠诚】半路拽回。
- **追踪速度保底**：新增 `effectiveTrackingSpeed`（保底 max(0.85, min(1.25, physicalVelocity×0.85))，高速不压低），`lockOnto` 与 `steerLockedTarget` 统一使用；非发光目标持续追踪上限 40 → 60 刻；清理重复的 `if (better != null)` 嵌套。
- 新增 `BallWisdomHelperTest` 的 `gravityDecision` / `trackingSpeed` 测试，全量 197 例通过。

## 1.2.3.92 —— 【智慧 N】索敌新增「不处于原版无敌帧」优先级（2026-12-23）

- `BallWisdomHelper` 新增 `INVULNERABLE_FRAME_THRESHOLD = 10`、`isNotInInvulnerableFrame(int)` 与实体重载（`invulnerableTime <= 10` 为可正常受伤，口径与 `LivingEntity.hurtServer` / `MobBallSpecials` 一致）。
- `isBetterCandidate` 升级为 10 参主重载，优先级为：不处于无敌帧 > 未击中过 > 三档发光 tier > 距离更近 > 敌对优先；保留旧 8 参重载委托给 10 参（两处 notInIFrame 传 true）向后兼容。
- 4 处目标选择/抢占统一接入 10 参：`steerToward`、`tryWisdomLock`、`findHigherTierTarget`、`steerLockedTarget` 抢占比较（已锁定目标临时进入无敌帧不会直接 `releaseLock`，避免反复解锁重锁白扣次数）。
- `BallWisdomHelperTest` 新增 `invulnerableFrameBoundary` 与 `invulnerableFramePriorityOrder`（四档全序 + 同组 tier/距离/敌对），全量 199 例通过。

### 1.2.3.92 补充 —— 隐藏逆流球与逆流流星锤（同日，版本号不变）

- 创造模式三页（球 / 战斗用品 / 旋转工艺全部）不再展示 `rotation_craft:invert_ball`，战斗页也不再生成逆流流星锤变体。
- JEI 运行期从物品列表移除逆流球；JEI 流星锤配方展示的球/产物探针排除逆流球。
- 物品仍正常注册，仅可通过 `/give @s rotation_craft:invert_ball 1` 获取。

## 1.2.3.81 —— 青金石防自伤 debuff、破坏王保护容器、逆流迷失非踢出模式与双行彩虹描述（2026-12-19）

- **青金石【魔法】防自伤**：`BallMagic` 新增 `shouldApplyVictimEffect(target, owner)` 与三参重载 `applyToVictim(level, target, owner)`（原两参保留委托）；`BallPhysicsCore` / `BallStickHelper` 命中时传入 `this.getOwner()` / `owner`，球反弹击中发射者本人不再施加负面 debuff（物理自伤照旧）。
- **【破坏王】不可破坏容器**：`BallBreakerTier.isProtectedContainer(level, pos, state)` 识别 `Container` 方块实体、末影箱、唱片机及提供 `Capabilities.Item.BLOCK` 的方块；`canBreak` 开头拦截。飞行破坏（`BallBreakerHelper`）与粘附破坏（`BallStickHelper`）两条路径统一禁止；两处保护参数改用 `ball.isFromDispenser()`、粘附破坏路径补 `Config.allowBreaker()` 与 `canBreakBlock(..., owner, isFromDispenser)`。
- **逆流迷失非踢出模式**：`TimeInvertManager` 新增 `lostDismissEnabled`（默认 true）与 `LostPunishment`（60 刻旁观者、每 4 刻随机传送 ±300/±80/±300 并按世界边界与高度裁剪、每秒刷新倒计时副标题、结束传回原维度原点/原朝向并恢复原游戏模式、清空标题）；登出/停服兜底结束惩罚；惩罚期间与 `isPlayerInverting` 均禁止再次触发逆流。新增指令 `/rotation_craft dismissed [true|false]`（LEVEL_GAMEMASTERS）与中英翻译 4 键。
- **【逆流】双行彩虹描述**：`BallTooltip.Entry` 扩展为 `(Component text, Kind kind, List<Component> details)` 并保留旧工厂与 `detail()` 兼容；新增纯 Java `rainbowText(text, millis)`（按码点 HSV→RGB 平滑滚动，不引用客户端类）；`FLAG_INVERT` 分支输出「倒流时间」+彩虹「你只有%1$s秒时间」（秒数取 `invertDurationTicks()/20`）；`BallItem` / `BallClusterItem` 按住 Shift 遍历 `details()` 缩进输出。
- 新增 `BallMagicTest`、`TimeInvertLostPunishTest`、`BallTooltipTest`，全量 179 例通过。

## 1.2.3.82 —— `/rotation_craft dismissed` 改为世界级持久化全局开关（2026-12-19）

- 新增 `LostDismissData`（主世界 `SavedData`，id `rotation_craft:lost_dismiss`）：布尔 `lostDismissEnabled` 默认 true，随存档保存、重启保留，对整张存档所有维度生效。
- `TimeInvertManager.lost()` 改为读取世界数据决定踢出 / 非踢出惩罚；`/rotation_craft dismissed [true|false]` 的查询与切换改为读写世界数据并同步内存镜像；停服不再重置为 true（只重置运行时调试开关）。
- 新增 `TimeInvertLostPunishTest.worldSavedDismissData` 单测，全量 180 例通过。

## 1.2.3.83 —— 隔离逆流冷却组、修复逆流流星锤连坐禁用与无法收回（2026-12-19）

> 版本说明：1.2.3.82 已用于「`/rotation_craft dismissed` 世界级持久化修复」，本清单按避撞规则顺延为 1.2.3.83。

- **冷却组隔离**：`ModComponents.INVERT_ACTIVE_SLOT`（Boolean）；新建 `CooldownGroups`（`invert_active` / `invert_flail` / `invert_combo_ball` / `invert_cluster`）与 `mixin/ItemCooldownsMixin`（`ItemCooldowns.getCooldownGroup` HEAD 注入，已注册 mixins.json）；带标记的物品永远走 `invert_active` 不参与白色 CD；逆流流星锤 / 逆流组合球 / 逆流球堆各自独立组，普通同 ID 物品不受影响。
- **TimeInvertManager**：`findSlot` 补副手 40 判定；`onInvertBallReleased` 先给触发槽位具体物品打 `INVERT_ACTIVE_SLOT`，再给其余未标记逆流物品（背包 + 副手 + 收纳袋）加白色 CD；`clearActiveSlotMarkers` 覆盖背包/副手/光标并在退出逆流、`abortInvertSilently`、登录/登出时调用；`exitInvert` 先剥标记再加白色 CD（含副手）；`clearInvertCooldowns` 显式清四组与逆流球冷却组；`isBlueCdClick` 支持标记与逆流流星锤兜底并公开；新增 `PlayerInteractEvent.EntityInteract` 监听（26.3 无 EntityInteractSpecific）。
- **逆流流星锤收回修复**：`FlailItem.use` 客户端经 `TimeInvertClient.isBlueCdHand` 放行（不进拉绳/蓄力），服务端 `isBlueCdClick` 双保险直接 `exitInvert`；`exitInvert` 空轨迹的流星锤立即 `discardBall` 并清状态；`giveBack` 流星锤分支清 `FLAIL_CASTING/FLAIL_RETRIEVING/FLAIL_RECOVERED/INVERT_ACTIVE_SLOT` 并广播容器变化；`abortInvertSilently` 同样清理；自捡宽限改按 `now - st.startTick` 判定（普通 ≥4 刻、流星锤 ≥10 刻，`TimeInvertLogic.canSelfPickup`）。
- 新增 `CooldownGroupsTest`（冷却组独立性/解析表/自捡宽限），全量 183 例通过。

## 1.2.3.60 —— 修复逆流虚影弹射物无法命中（2026-12-18）

- 新增 `TimeInvertLogic` 纯逻辑：`phantomShouldSweep` / `phantomEffectiveSpeed` / `phantomArrowDamage`。
- `TimeRecordBuffer.RecordedProjectile` 增加 `baseDamage` / `peakSpeed` / `lastImpactPos` / `lastImpactTick`，窗口导出与复制同步携带；录制时持续记录峰值速度，`endRecordTick` 只增不减。
- `TimeInvertManager.trackProjectile` 初始化伤害与峰值速度；新增 `ProjectileImpactEvent` 监听写入真实撞击点（含近距离 1 刻命中的两帧兜底）；护盾事件放行带 `rc_phantom_arrow_backstab` 标签的逆流箭虚影。
- `BallPhysicsCore`：`phantomReplay` 改为同步数据 `PHANTOM_REPLAY`；`tick()` 在虚影回放时仍执行特性掷骰；`effectiveSpeed` 回落峰值/基础物理速度；`stepPhantomReplay` 四参版本加入精确线段-AABB 扫掠与 10 刻命中冷却；【移形换位】/狗/怪物接球/命中成就对虚影球豁免，【善良】对虚影回放不再弹开。
- `TimePhantomEntity`：分裂出的虚影球完整写入面板（伤害/重量/弹射/耐久/穿透/回落速度）；原版箭虚影改走 `stepPhantomArrow`（速度朝向、背刺标签、线段扫掠与伤害结算）；首帧立即执行允许零步进的扫掠。
- 单测 `TimeInvertLogicTest` 新增 3 例（共 142 例通过）。

## 1.2.3.61 —— 虚影红/蓝着色与玩家动作还原（2026-12-18）

- `TimeInvertLogic` 新增 `phantomWalkSpeed` / `phantomActionSwingProgress`。
- `TimeRecordBuffer.Frame` 新增并拷贝 `bodyYaw` / `headYaw` / `swinging` / `swingProgress` / `swingOffhand` / `usingItem` / `useOffhand` / `useTicks` / `swimming`；`TimeInvertManager.captureFrame` 同步录制。
- `TimePhantomEntity`：`POSE_FLAGS` 扩展 8 位（潜行/疾跑/滑翔/游泳/使用物品/副手使用/副手挥手/倒放）；新增同步字段 `BODY_YAW` / `HEAD_YAW` / `SWING_PROGRESS` / `USE_TICKS`；服务端动作（攻击/投掷/破坏/放置/收回弹射物）触发 6 刻挥手进度并同步；客户端每刻平滑步态、朝向、挥手与游泳动画并提供 getter。
- `TimePhantomRenderer`：外层皮肤全开；按 `currentSwing` 播放挥手；用 `ItemModelResolver` 刷新并绘制主副手物品、设置各手臂姿态与使用物品动画；朝向改为头部相对身体偏转与平滑插值；主体改用 `entityTranslucentEmissive` 强红/蓝自发光着色 + 红/蓝轮廓描边，并叠加外层能量光晕。
- 单测 `TimeInvertLogicTest` 新增 2 例（共 144 例通过）。

## 1.2.3.62 —— 虚影近战伤害与击中判定还原（2026-12-18）

- `TimeInvertLogic` 新增 `phantomMeleeDamage` / `phantomMeleeHitsTarget` 纯逻辑。
- `TimeRecordBuffer.Action` 新增 `damage` / `reach` / `critical` / `sprintingAttack` / `targetEntityId`；新增 `updateLatestAttackDamage` 按目标 UUID 与 2 刻窗口回填真实入参伤害。
- `TimeInvertManager.onAttackEntity` 录制武器快照、目标 UUID、交互距离、暴击/疾跑与按属性/附魔/蓄力估算的保底伤害；新增 `LivingIncomingDamageEvent` 监听在护甲减免前回填真实近战入参伤害；`onShieldBlock` 放行逆流倒放的虚影近战。
- `TimePhantomEntity`：新增 `isReversePlaying()`；`clientTickAnim` 朝向差用 `Mth.wrapDegrees` 防跨 ±180° 转身；`doAttack` 改为真实玩家近战语义（伤害源 `player_attack`、武器面板伤害、附魔击退、后置附魔效果、音效、暴击粒子、优先匹配录制目标）。
- 单测 `TimeInvertLogicTest` 新增 2 例（共 146 例通过）。

## 1.2.3.63 —— 撞领域边界/超时迷失后卡逆流状态修复（2026-12-18）

- `TimeInvertClient`：新增 `reset()` 全量清零静态状态；监听 `ClientPlayerNetworkEvent.LoggingIn/LoggingOut` 与 `ClientTickEvent.Post` 兜底（player/level 为 null 时复位）。
- `TimeInvertManager`：新增 `removeAllAnchors`（扫全背包清时空锚）、`clearInvertCooldowns`（清背包与收纳袋逆流球冷却）；`abortInvertSilently` 补齐清 RECORDS/会话/PENDING_SESSIONS/SESSION_PHANTOMS/锚点/冷却/虚影；`lost()` 改为先 `abortInvertSilently` 再 `LOST.add` 再踢出；新增登录强制复位、登出静默清理（不动 LOST）、停服清空全部静态表（防切存档串台）。
- 修复过程中重建了 `TimeInvertManager.java`（脚本写坏为 31 字节后按上下文全量恢复并叠加 1.2.3.60～1.2.3.63 改动）。

## 1.2.3.64 —— 恢复断连「你已迷失」提示 + 扔出/收回防湮灭改为 1 秒（2026-12-18）

- `Config` 中 `phantomCollisionDelayTicks` 默认值 10 → 20（1 秒）；测试端 `rotation_craft-startup.toml` 同步改为 20。
- `TimeInvertLogic` 新增 `isAnnihilationGraceActive`。
- `TimeInvertManager`：新增 `PENDING_LOST_KICK` / `ANNIHILATION_GRACE_UNTIL`；`abortInvertSilently(player, notifyClient)` 拆分，`notifyClient=false` 时绝不向连接发包；迷失改为静默清理 + 发哨兵槽位 `-2` 同步包 + 延迟 2 刻踢出；扔出与退出逆流写入 1 秒玩家级防湮灭宽限；登录/停服清理两表，登出用 `abortInvertSilently(sp, false)`。
- `TimeInvertClient`：新增 `pendingLostUntilMs` 哨兵处理（`blueCdSlot == -2` 时 5 秒内有效）、`consumePendingLost()`、登录时清零；新增 `ClientCommonPacketListenerImplMixin` 在 `createDisconnectScreen` 处把断连原因替换为「你已迷失」并在 mixins.json 注册。
- 单测 `TimeInvertLogicTest` 新增 1 例（共 147 例通过）。

## 1.2.3.65 —— 长矛/重锤虚影伤害 + 反方向先伤后动画 + 虚影装备与发光轮廓（2026-12-18）

- `TimeInvertLogic`：新增伤害类型常量 `DMG_PLAYER_ATTACK/DMG_SPEAR/DMG_MACE_SMASH`、`classifyMeleeDamageKind`、`knockbackDirectionSign`。
- `TimeRecordBuffer`：`Frame` 增加头盔/胸甲/护腿/靴子深拷贝；`Action` 增加 `damageKind`；`updateLatestAttackDamage` 升级为严格按目标 UUID 匹配并返回 boolean（旧 3 参重载保留）。
- `TimeInvertManager`：`captureFrame` 录制 4 件装备；`onAttackEntity` 的 `reach` 取 `entityInteractionRange` 与 `getAttackRangeWith(weapon).effectiveMaxRange` 最大值并标记普通攻击；`onLivingIncomingDamage` 改为按 `PLAYER_ATTACK`/`SPEAR`/`MACE_SMASH` 分类回填（严格目标匹配，未命中则新建动作，覆盖长矛戳刺/冲锋与重锤猛击）。
- `TimePhantomEntity`：发光标记与 `getTeamColor()`；新增装备同步字段与 `pose` 所需状态；`tick()` 改为先结算近战/弹射物副作用再 `applySyncedFrame`；`doAttack` 按 `damageKind` 选择伤害源与音效、同刻同目标去重、倒放击退反向；箭虚影倒放反向击退；装备渲染字段同步。
- `BallPhysicsCore.stepPhantomReplay`：倒放命中后恢复目标原速度并反向击退（`syncVelocity = true` 替代 26.3 不存在的 `hurtMarked`）。
- `TimePhantomRenderer`：`outlineColor` 赋值、装备与鞘翅渲染、按 `SwingAnimation` 类型驱动挥手。
- 单测新增 2 例（共 149 例通过）。

## 1.2.3.66 —— 跨维度/内存泄漏/渲染防崩与边角漏洞加固（2026-12-18）

- `TimeInvertLogic` 新增 `isProjectileExpired(endRecordTick, windowMinTick)`。
- `GhostBlockManager`：`isGhost` / `placeGhost` / `removeGhost` / `replayBreak` 统一先检查 `level.isLoaded(pos)`，避免跨维度/远距离同步强加载区块。
- `TimeRecordBuffer`：新增 `pruneExpiredProjectiles()`（窗口最早刻前 20 刻以上的轨迹剔除，列表上限 64 条），在 `addProjectile`、`advanceProjectiles` 末尾调用。
- `TimeInvertManager`：`State` 记录 `dimension`，每刻检测到跨维度即静默中止逆流；新增 `PlayerChangedDimensionEvent` 监听清理 `RECORDS` 并中止逆流/倒卷；`giveBack` 增加 `Source.FLAIL` 分支：不再 `inv.add` 复制流星锤，只清除 `FLAG_INVERT` 流星锤的投掷态标记（`FlailItem.setCasting(s,false)`）恢复持锤贴图后返回。
- `TimePhantomRenderer`：挥手动画按 `swingOffhand` 取主/副手物品的 `SwingAnimation`，`null` 或 `NONE` 回落 `DEFAULT`，时长 `Math.max(1, duration)`；鞘翅判定兼容 `Items.ELYTRA` 与 `DataComponents.GLIDER`；装备 `renderLayers` 包裹 `try/catch(Throwable)` 防第三方护甲致崩。
- `AbstractContainerMenuMixin`：`ContainerInput.SWAP` 对快捷栏 0..8 与副手 40 中的时空锚同样拦截，防按数字键/F 键换进容器。
- `TimePhantomEntity.doAttack`：`hurtServer` 前记录 `preVel`，倒放（`playDir < 0`）命中后先恢复 `preVel` 再按正向坐标差击退并置 `syncVelocity = true`。
- `BallPhysicsCore.stepPhantomReplay`：反向击退条件补充 `target.isAlive() && !target.isRemoved()`。
- `TimeInvertClient` HUD：蓝色 CD 显示槽位收紧为 `blueCdSlot == 40 || 0..8`。
- 单测新增 1 例（共 150 例通过）。

## 1.2.3.67 —— 湮灭死亡文本、音效与无尸体传送消散（2026-12-19）

- 新增伤害类型 `rotation_craft:annihilation`（`damage_type/annihilation.json`）并加入 `bypasses_armor / no_knockback / no_flinch / bypasses_invulnerability / bypasses_effects / bypasses_enchantments / bypasses_shield` 标签；`BallDamageTypes` 增加 `ANNIHILATION` 与 `annihilation(Level)`。
- 语言文件新增 `death.attack.annihilation(.player)` 与字幕 `subtitles.rotation_craft.player_annihilate`，`message.rotation_craft.annihilated` 改为「%s自我湮灭了」/「%s self-annihilated」。
- 新增 `ModSounds`（`player_annihilate`，sounds.json 引用 `minecraft:mob/wither/death` 且 `volume: 0.2`），在 `RotationCraft` 构造器注册。
- `ModAttachments` 新增同步附件 `ANNIHILATED`（不 copyOnDeath）；`TimeInvertManager.annihilate` 改为置位附件、播放湮灭音效与末影人 PORTAL 粒子、用 `BallDamageTypes.annihilation(level)` 造成致命伤害（不再广播重复死亡消息）；登录与 `PlayerRespawnEvent` 兜底复位。
- 新增 `LivingEntityAnnihilationMixin`（屏蔽 makePoofParticles 与 tickDeath 尸体动画，服务端直接移除）、`client/EntityRendererMixin`（湮灭死亡实体第 0 帧起不渲染），并注册进 mixins.json。
- 单测 150 例通过。

## 1.2.3.68 —— 堵死右键/倒卷期间双倍复制逆流球漏洞（2026-12-19）

- `TimeInvertLogic` 新增 `isInvertBallProtected(inActive, inRecall)`。
- `TimeInvertManager.isActiveInvertBall` 同时检查 `ACTIVE` 与 `RECALLS`（封堵右键、漏斗、收纳袋、狗、怪物等全部二次拿球路径）；新增 `isActiveInvertBallOf(player, ballId)`；`exitInvert` 启动倒卷时把球实体立即 `setSettled(false)` / `noPhysics=true` / `noGravity` / 速度归零。
- `BallPhysicsCore.interact`：只要球处于逆流或倒卷中即吃掉交互（仅主人且仍处 ACTIVE 才触发 `exitInvert`），不再 fallthrough 到 `giveTo`；`giveTo` 入口再加同款防刷守卫。
- `BallReturnHelper.deliverToOwner` 入口加防刷守卫，防止磁引/忠诚/空气动力回归再交付一颗。
- 单测新增 1 例（共 151 例通过）。

## 1.2.3.69 —— 新增 `/rotation_craft debug true|false` 词条 100% 触发指令（2026-12-19）

- 新增 `RotationCraftDebug`（`debugMode` 默认 false、`isDebugMode/setDebugMode/reset`、纯逻辑 `effectiveTraitChance(chance, debug)`）。
- 新增 `RotationCraftCommands`：注册 `/rotation_craft debug [true|false]`（`Commands.hasPermission(Commands.LEVEL_GAMEMASTERS)`），停服自动 `reset()`。
- 接入词条概率入口：`BallTraitPity.roll` 开头用 `effectiveTraitChance` 改写 `chance`（覆盖全部保底词条与组合词条），`BallTransmute`【点金】与 `MoneyEffect`【敛财】在调试模式下跳过随机判定必触发。
- 语言文件补齐 `command.rotation_craft.debug.enabled/disabled/status_on/status_off` 中英文条目。
- 新增 `RotationCraftDebugTest`（2 例，总测试 153 例通过）。

## 1.2.3.70 —— 逆流球堆叠上限改为 1 + 加入可切名单（2026-12-19）

- `INVERT_BALL` 注册改为 `stacksTo(1)`；`BallItem` 覆写 `getMaxStackSize`：带 `FLAG_INVERT` 的球（含组合球）恒为 1。
- `BallFragments.makeComboBall` / `ensureComboSlots` 对含【逆流】的组合球写入 `DataComponents.MAX_STACK_SIZE = 1`（双保险）。
- 球堆隔离：`BallClusterTier.of` 对 `maxStackSize <= 1` 或 `FLAG_INVERT` 返回 `PRISTINE`；`BallClusterItem.clusterize` 与 `BallClusterContents.matches/withAdded` 同样拒绝装箱。
- 可切名单末尾追加下标 20：`sources()` 加 `INVERT_BALL`、`SHORT_NAME` 加「逆流」、`SHORT_ID` 加 `invert`；`BallIntegrationCheck` 移除 `invert_ball` 排除项。
- 标签与模型：`balls/solid.json` 追加 `invert_ball`；`ball_half` / `ball_quarter` / `combo_ball`（8 处）/ `flail`（2 处）/ `crossbow` 的 select 分支追加 when 20 / `invert_ball`；新建 `ball_half_20` / `ball_quarter_20` / `combo_piece_20_1..4` / `crossbow_ball_invert_ball` / `flail_invert` / `flail_bare_invert` 模型 JSON；补齐中英文 `ball.rotation_craft.short.invert`。
- 单测 153 例通过。

## 1.2.3.71 —— 玩家全量行为完整录制 + 双轨全效果回放（2026-12-19）

- 防递归护栏：`TimeInvertManager` 新增 `REPLAY_DEPTH` ThreadLocal、`isReplayingPhantomEffect()`、`runInPhantomReplay(Runnable)`；`TimePhantomEntity.tick()` 服务端逻辑与 `tickRecall(...)` 全程包裹；所有录制监听器（伤害/实体加入/碰撞/破坏/放置/多格放置/攻击）入口统一检查回放中即返回。
- 录制升级：`Frame` 增加 `onFire/invisible`；`Action` 增加 `KIND_INDIRECT_DAMAGE` 与 `damageTypeHolder`；`RecordedProjectile` 增加 `PROJ_*` 种类、`RecordedHit`、`RecordedImpact`、`projKind/firedTraits/peakHeat/recordedMaxDamage/hitEvents/impacts` 并在 `copy()`/窗口导出完整携带；`actions` 窗口裁剪、单弹上限 64/32。
- `onLivingIncomingDamage` 全量捕手：A 直接攻击（含任意伤害类型 Holder）、B 弹射物命中（hitEvents + recordedMaxDamage）、C 间接/AOE/法术伤害（`KIND_INDIRECT_DAMAGE`）。
- `onEntityJoin` 全弹射物兜底：球/箭/三叉戟/药水/风弹/雪球/烟花/流星锤及第三方模组弹射物统一 `itemStack` 提取、去重、分类；`trackProjectile` 增加逆流球防误录守卫。
- `onProjectileImpact` 记录所有碰撞点到 `impacts`（并同步逆流球 trace/impacts）；新增 `onMultiPlaceBlock` 记录多格放置全部快照。
- 倒卷与虚影回放：`exitInvert` 初始化球回放态（`phantomOwned/phantomReplay/resetPhantomReplayState/peakSpeed`，必要时按物品重建球）；`tickRecall` 按 `sampleRecallSegmentPoints` 逐段驱动 `stepPhantomReplay`；`TimeInvertLogic` 新增 `sampleRecallSegmentPoints` / `isTrajectoryCorner`；`onInvertBallReleased` 初始 trace 与 `peakSpeed`。
- `BallPhysicsCore` 新增虚影路径/命中效果：照明、透镜、感应/熔融/磁吸、尖啸路径（`shriekPathOnly`）、潮涌视觉；命中追加金光闪闪/脉冲/尖刺/尖啸音爆；`resetPhantomReplayState`、traits/heat 存取方法；倒放反向击退保持。
- `BallExtraTraits.shriek` 记录尖啸折点；`BallHeatHelper.prospectingTick` 在虚影回放时跳过磁性偏航与融化。
- `TimePhantomEntity`：新增 `doIndirectDamage`；`doAttack` 优先使用录制伤害类型 Holder 并清零无敌帧；全弹射物分流（球/箭/通用载体）回放，命中事件精确回放、碰撞特效回补（风弹气爆/药水效果），所有虚影生成实体附加 `rc_phantom_proj` 标签。
- 单测新增 2 例（共 155 例通过）。

## 1.2.3.72 —— 全局统一时间轴 + 录制修复 + 空间扫掠与实录因果双保险回放（2026-12-19）

- 统一时钟：`TimeRecordBuffer.record` 保留服务端写入的真实 `recordTick`（仅 <=0 时自动递增）；`addAction` 缺省赋 `maxTick()`；`recordAction` 统一写入 `(int) level.getGameTime()`；`advanceProjectiles` 在真实时钟下使用 `level.getGameTime()` 否则回退 `maxTick()`。
- `trackProjectile` 增加 UUID 去重与统一构建逻辑（两分支一致写入 `projKind/firedTraits/peakHeat/baseDamage/peakSpeed=max(速度, profile.physicalVelocity)`）；`advanceProjectiles` 与 `advanceStateProjectiles` 每刻同步 `firedTraits/peakHeat/baseDamage`。
- `onProjectileImpact` 将逆流球自身撞击点记录移出 candidates 循环并改用 `proj.getUUID().equals(st.ballId)`，同步写入 `st.trace`(512) 与 `st.impacts`(32)。
- `onPlayerTick` 录制条件改为 `st == null && holdsInvertBall(player)`，逆流期间不再污染 `RECORDS`。
- `onInvertBallReleased` 增加在途弹射物无缝接力（存活未落地且非当前逆流球的旧弹射物续接进 `st.projectiles`）。
- `TimeInvertLogic` 新增 `isRecordedTargetWithinRange`。
- `BallPhysicsCore.stepPhantomReplay` 升级为 7 参重载（3/4 参委托）：三段式——路径段效果、撞击/拐点/终点段（按 `tickImpacts` 精确坐标触发）、实体命中双保险（放宽容扫掠半径 0.45 + 实录目标 6 格内因果补打，失效目标在原记录点放范围效果）。
- `TimePhantomEntity`：`processProjectiles` 为当前刻筛选 `tickHits/tickImpacts`（倒放首帧含尾帧事件），球/箭/通用弹射物统一接入因果命中；箭与通用弹射物补上 10 刻扫掠冷却；`switchToForward` 清空活动虚影冷却并重置球回放状态。
- `TimeInvertManager`：`Recall` 携带 `impacts` 与已触发记录，`tickRecall` 每段将附近尚未触发的撞击点传入 7 参 `stepPhantomReplay`。
- 单测新增 2 例（共 157 例通过）。

## 1.2.3.73 —— 虚影回放召唤物链式生成与无限穿怪根治（2026-12-19）

- `TimeInvertLogic` 新增 `phantomMaxEntityHits(tough, pierceLevel, recordedHitCount)`：穿透N → max(N+1, 实录命中数)；不坚固无穿透 → max(1, 实录命中数)；坚固无穿透 → max(4, 实录命中数)。
- `BallPhysicsCore` 新增 `isValidPhantomTarget(entity, owner)` 统一合法目标过滤（存活/非移除/非旁观/可攻击/非主人/排除 SummonedBee、TimePhantomEntity、rc_phantom_proj）；新增 `phantomHitsUsed/phantomMaxHits` 与 `setPhantomRecordedHitCount`，`resetPhantomReplayState` 重置命中计数；`stepPhantomReplay` 空间扫掠与实录因果补位全部走统一过滤，按距离排序、严格受 `maxHits` 上限约束并逐次计数。
- `TimePhantomEntity`：`spawnSplitProjectile` 恢复 `ball.setToughness(profile.toughness())`（不再篡改不坚固球）并调用 `setPhantomRecordedHitCount(p.hitEvents.size())`；`doAttack`/`doIndirectDamage`/`stepPhantomArrow`/`stepPhantomGenericProjectile` 全部接入 `BallPhysicsCore.isValidPhantomTarget`。
- `TimeInvertManager.exitInvert` 倒卷球启动时按 `st.impacts` 中实体命中数调用 `setPhantomRecordedHitCount`。
- `BallExtraTraits.summonBees`：新增 `MAX_NEARBY_SUMMONED_BEES = 64`，按受害者 24 格内现有召唤蜜蜂数计算可召唤额度。
- 单测新增 1 例（共 158 例通过）。

## 1.2.3.74 —— 新增【松散】词条、移除碎石与相关成就调整（2026-12-19）

- 新增特殊类特性词条【松散】有概率回收材料：`BallBehavior.BallProfile.FLAG_LOOSE = 1 << 12`（仅圆石球携带）、`BallPhysicsCore.TRAIT_LOOSE = 1 << 21`、`BallChanceTrait.LOOSE`（加入 PER_THROW，享受份数累加/保底/debug 100%）；`BallTooltip` 与中英文语言补齐 `tooltip.rotation_craft.entry.loose`。
- 移除全部球定义上残留的 `.withDrops(...)`（13 处）；`BallPhysicsCore.burst()` 开头调用 `rollTraitsOnce()` 且仅当 `traitFired(TRAIT_LOOSE)` 时才触发 `BallShatterDrops.roll(...)`；`rollTraitsOnce` 改为 protected；`FlailHeadEntity.shatter()` 同样先掷骰并仅在 TRaiT_LOOSE 生效时额外抽材料（必定掉铁链不变）。
- 圆石球碎裂掉落改回圆石：删除 `BallShatterDrops` 中圆石→碎石特例；删除 `ModItems.RUBBLE` 及 4 个碎石资源文件（item/model/texture/advancement rubble.json）；中英文删除 rubble 物品与成就语言条目；`snowball_question` 合成中心材料改为 `minecraft:cobblestone`。
- 删除 `ModAdvancements.RUBBLE`；`snowball_hurt.json` 显式补充 `"frame": "task"`。
- 单测新增 `looseTraitWiring`（共 159 例通过）。

## 1.2.3.75 —— 虚影通用弹射物改 ItemDisplay 载体 + 倒卷球重建完整化（2026-12-19）

- `TimePhantomEntity.spawnSplitProjectile` 通用弹射物（药水/风弹/雪球/烟花/第三方模组弹射物）载体由 `Snowball` 改为 `Display.ItemDisplay`（`EntityTypes.ITEM_DISPLAY`）：`getSlot(0)` 写入展示物品（优先 `p.stack`，空栈按 `projKind` 兜底 WIND_CHARGE / SPLASH_POTION / SNOWBALL）；缩放 0.65，`setGlowingTag(true)`；只加 `rc_phantom_proj` 标签（不加 `MobBallDisplay.TAG`），离开区间/虚影 `remove()` 时由 `discardSplitProjectiles()` 统一清理。
- `TimeInvertManager.exitInvert` 倒卷球丢失重建完整化：从 `rc.item` 提取真实球栈（流星锤用 `FlailItem.ballOfReadOnly`，空栈兜底逆流球），`new BallProjectile(level, player, stack)` 后补齐 `damage/weight/bounce/toughness/penetration`；先设置全部回放状态（`setSettled(false)`、`setPhantomOwned(true)`、`setPhantomReplay(true)`、`setPhantomFallbackSpeed`、`resetPhantomReplayState`、`setPhantomRecordedHitCount`、`addTag("rc_phantom_proj")`、`noPhysics`、`setNoGravity`、零速度、对齐末点）后在 `runInPhantomReplay` 中 `addFreshEntity` 并更新 `rc.ballId`，杜绝半成品实体触发 `onEntityJoin`。
- `snowball_question` 中英文语言名称保持现状未改动。
- 单测 159 例通过。

## 1.2.3.76 —— 修复逆流流星锤物品栏锁死与倒卷/走近抢控制权（2026-12-19）

- `InventoryMixin`：快捷栏遍历由 `FlailItem.isCasting(...)` 改为按物品自身 `FLAG_INVERT` 双端放行（逆流球与含逆流部件组合球流星锤）、非逆流流星锤仍照旧拦截切槽。
- `FlailCastHandler`：进入「已扔出禁止切换物品栏」拨回 origin 的逻辑前，若 `TimeInvertManager.isInverting(player)` 或手持流星锤带 `FLAG_INVERT` 直接返回（不再每刻硬拽槽位）。
- `FlailHeadEntity.tick()`：服务端入口增加 `isPhantomReplay()` 早退分支（`rollTraitsOnce` + 发光 + `tickCount++`），倒卷期间不再把 `noPhysics` 改回 false 或跑 `tickFlying()`；`case FLYING` 走近自动回收条件补充 `!TimeInvertManager.isActiveInvertBall(this.getUUID())`。
- 单测 159 例通过。

## 1.2.3.77 —— 逆流球双层渲染（淡黄空心外球壳 + 中心立体红蓝沙漏内芯）（2026-12-19）

- 新建 `models/item/ball3d_invert_core.json`：11 个精确居中立方体组成中心立体沙漏（顶/底盖、四角立柱、上/下漏斗宽窄层、中心细颈按 4 分区 UV 图集取「青铜边框 / 红沙 / 流沙 / 蓝沙」）。
- 重生成 `ball3d_invert.json` 与 `ball3d_invert_q1..q4.json`：基于 8×8×8 体素球（半径 3.85）提取暴露外表面并贪心合并矩形，每块仅含单一朝向面（整球 162 块、四象限 52/52/53/53 块），彻底消除原实心立方体内部交叉杂面。
- `Ball3DModels`：新增 `INVERT_CORE` standalone key 与注册、`innerCorePart(key)`、`isTranslucentKey(key)`、`quadrantRenderType(key)` 重载；`renderType(key)` 对逆流球改用 `translucentMovingBlock()`。
- `BallRenderer`：整球先以 `cutoutMovingBlock()` + `LIGHT_FULL` 提交内芯再提交半透明外壳（共享滚动/缩放）；组合球四象限改为两趟提交（先实心、后半透明）。
- `FlailHeadRenderer`：3D 锤头分支同步先提交内芯（`cutoutMovingBlock()` + `LIGHT_FULL`）再提交外壳。
- 贴图 `textures/block/ball3d/invert.png` 与 `invert_core.png` 未改动；单测 159 例通过。

## 1.2.3.78 —— 虚影方块动作正/倒放区分与破坏效果补全（2026-12-19）

- `TimeInvertLogic` 新增 `blockReplayShouldPlaceGhost(isBreakAction, reversePlay)`：倒放（挖→放 / 放→挖）、正放（挖→挖 / 放→放）。
- `TimePhantomEntity.applyAction`：`KIND_BREAK` / `KIND_PLACE` 统一设置 `SWING_TICK` 播放挥手，并按 `blockReplayShouldPlaceGhost(..., playDir < 0)` 决定 `placeGhost` 还是 `replayBreak`（修复红虚影切正放后不破坏方块）。
- `GhostBlockManager.placeGhost`：放置成功播放方块 `SoundType.getPlaceSound()`（音量/音高按规范计算）。
- `GhostBlockManager.replayBreak`：非幽灵且 `state.getDestroySpeed(level, pos) < 0.0F` 直接返回（防基岩等不可破坏方块）；破坏幽灵方块前广播 `LevelEvent.PARTICLES_DESTROY_BLOCK` 粒子与音效再清标记设为空气；真实方块仍走 `destroyBlock(pos, true)`。
- `TimeInvertManager`：`onMultiPlaceBlock` 改记录新放置后的真实方块状态 `sp.level().getBlockState(snap.getPos())`；`onBreakBlock` 注解改为 `@SubscribeEvent(priority = EventPriority.LOWEST)`；`onInvertBallReleased` 生成红虚影前与 `exitInvert` 生成蓝虚影前若末帧早于当前刻则先补录一帧，保证同刻动作不丢。
- 单测新增 `blockReplayDirectionTest`（共 160 例通过）。

## 1.2.3.79 —— 服务端保护、专用服隔离与安全漏洞修复第一波（2026-12-19）

- **专用服隔离**：`RotationCraftJadePlugin` 拆出包私有 `RotationCraftJadeClient`，客户端渲染（JadeUI / ProgressView / BoxStyle / tooltip provider）全部迁入；`registerClient` 仅委托 `RotationCraftJadeClient.register`。javap 验证外层类常量池 0 客户端类引用。
- **Config** 新增 `[protection]` 分段共 17 项：respectBlockProtection / respectMobGriefing / respectPvpProtection / dispenserAllowBlockGriefing / dispenserAllowPvp / allowBreaker / allowTransmute / allowMorphBlockPlacement / allowHeatOreBreak / allowLensFire / allowInvertBreakRealBlocks / allowInvertGhostBlocks / allowTransposePlayers / allowSealPlayers / allowMagnetPlayers / allowMobBallInteraction / allowCreeperPearlTeleport，均带静态 getter。
- **ServerProtectionGuard** 新建：纯逻辑 decideBlockPolicy / decidePlacePolicy / decidePvpPolicy；服务端 canBreakBlock / canPlaceOrModifyBlock（isLoaded→发射器策略→respectBlockProtection→出生点保护 mayInteract fireBlockBreak / onBlockPlace / canEntityGrief / mobGriefing 规则）；PVP canHarmOrAffectLiving（攻击者解析 Projectile/SummonedBee/TimePhantomEntity/ownerUuid、队伍友伤、pvp 规则、离线 ownerUuid）；C2S allowC2s 限流。
- **接入保护层**：GhostBlockManager（幽灵放置/破坏/真实破坏开关与保护）、BallBreakerHelper（allowBreaker + 保护）、BallTransmute（allowTransmute + 保护）、BallLens（allowLensFire + 保护）、BallHeatHandler 热量炸矿、BallHeatHelper 磁吸玩家、BallPhysicsCore canHitEntity PVP / 移形换位 / 封印 / 变形、BallMobAI 与 DogBallBehavior allowMobBallInteraction、BallEnderpearl 换位玩家保护。
- **加固**：BallPouchContainer 全量索引越界与上限保护（isValidIndex / isAmmoSlotIndex 等纯逻辑 helper）；SelectAmmo / TidyBalls / OpenPouch / TogglePouchPickup 四个 C2S 包入口接入限流；SummonedBee 提供 getSummonerId。
- 单测新增 `ServerProtectionGuardTest`（方块/放置/PVP/发射器/离线 ownerUuid/收纳袋越界），共 164 例通过。

## 1.2.3.80 —— 区块票据重构、跨维度逆流隔离与 7×24 稳定性加固（2026-12-19）

- **区块强加载**：Config `[protection]` 新增 allowBallChunkLoading / maxForcedChunksPerPlayer(4) / maxForcedChunksPerLevel(32)；新建 `BallChunkTicketManager`，基于 NeoForge `TicketController`（`rotation_craft:ball_return`）实体票据：`validateTickets` 清空存档残留票据、运行期按维度/玩家配额、100 刻巡检失效实体、停服全清、纯逻辑 `QuotaState`；`BallPhysicsCore.updateLoadTicket/releaseLoadTicket` 改为委托，彻底移除 `setChunkForced` 调用；`ballTickPre` 仅主人有效或主球回归时维持票据；`BallReturnHelper` 在主人不在/手环失效/超时放弃时立即释放。
- **防卡服**：`BallExtraTraits` 尖啸射线按未加载区块截断；`BallWisdomHelper` 增加同维度/距离/已加载校验；`BallThunder`、`BallHopperHelper`、`BallBreakerHelper`、`BallPhysicsCore.findSupportSurface`、`BallStickHelper`、`BallLens`、`FlailHeadEntity.liftOutOfBlocks` 全部补 `isLoaded` 守卫。
- **逆流隔离**：`PENDING_SESSIONS` 绑定 `ResourceKey<Level>` 维度并由 `ServerTickEvent.Post` 统一驱动；`onPlayerChangedDimension` 用 `event.getFrom()` 清理旧维度虚影；无逆流球且非逆流/回收时清理 `RECORDS`。
- **防刷球**：`BallPhysicsCore.hurtServer/hurtClient` 对 phantomOwned / phantomReplay / multishotSide / 活跃逆流球直接返回 false；`enforceBallCap` 与 `BallMobAI.tryCatchBall` 豁免活跃逆流球/附属弹/虚影；`TimePhantomEntity.shouldBeSaved()=false`、分裂实体打 `rc_phantom_split`、`BallPhysicsCore.shouldBeSaved` 对虚影/分裂返回 false；孤儿分裂实体在 join 时自动清理；分裂弹改延迟队列在 tick 统一 discard（停服清空）。
- **DoS/TPS**：发射器检查球上限；滴水石碎片与电弧实体局部数量上限（48/32）；感应球热循环降频为每 5 刻 ×5 并对单球单次上限 256 格 + isLoaded；`ProspectingHeatData` MAX_ENTRIES=8192 超限淘汰最久未加热条目。
- **内存泄漏**：MobBallDisplay（IDS/MULTI_IDS）与 CreeperBallBehavior（HEAD_ICON_IDS）LRU 淘汰改为延迟回收孤儿实体（`OrphanDisplayCleanup`，ServerTickEvent.Post 批量 discard、停服清空，LivingDeathEvent 主动 clear）；`RedstonePulseFx` 改存 `ResourceKey<Level>`、活跃上限 64、停服清空；`BallMobAI.PILLAGER_SHOT_CACHE` 改 ConcurrentHashMap。
- 新增 `BallChunkTicketManagerTest`（配额/跨区块切换/幂等释放/停服全清/热量条目淘汰），共 169 例通过。

## 1.2.3.52 —— 球堆整理优先放背包主区自然排序 + 容器取放球堆自动合并（2026-12-18）

### 一、BallClusterTidy 整理优化
- 新增纯逻辑 `tidyTargetSlotOrder(selectedHotbarSlot)`：前 27 位固定 9..35，后 9 位覆盖快捷栏 0..8 且当前主手格排最后；新增 `placeInBackpackFirst(Inventory, ItemStack)`；
- `loose.sort` 改为「物品注册名 → 组合球 4 象限构成（COMBO_SLOTS 0..3，非组合球视作相同）→ `BallClusterTier.of(s).ordinal()`（瑕疵→破损→残缺→将碎）→ 剩余耐久升序」；
- `putIntoSomeShell`：已有同类壳按 `tidyTargetSlotOrder` 顺序遍历并直接 `existing.hasRoom() && existing.matches(ball)`（去掉多余 asBall）；新建壳与最外层兜底都由 `inventory.add` 改为 `placeInBackpackFirst`（不再自动塞快捷栏空位或当前手上，放不下才掉脚下）。

### 二、新增 BallClusterMenuHelper.java + AbstractContainerMenuMixin 接入
- 纯逻辑：`CursorMergePlan / planCursorMerge(carriedSize, targetSize, maxSize, rightClick)`、`QuickMoveStep / QuickMovePlan / planQuickMoveMerges(srcSize, targetSlotIndices, targetRooms)`；
- `handleQuickMoveCluster(menu, slotId, player)`：Shift 快速转移时按方向筛选目标（外部容器→玩家背包主背包 9..35 优先再快捷栏 0..8；背包源→菜单内外部存储槽（正序）；纯背包界面→快捷栏↔主背包），跳过 `!isActive / ResultSlot / !mayPlace`；球堆分支用 `planQuickMoveMerges + withMergedSlice` 合并已有球堆，全并完清源槽并 cancel，未并完写回余数放行原版；受损裸球分支逐槽 `withAdded` 合并，全并完清源槽并 cancel，余数 `setChanged` 放行；
- `handleCursorClusterClick(menu, slotId, button, input, player)`：光标拿球堆 + 左键/右键点击同档位未满球堆，`planCursorMerge` 计算（右键 1 颗、左键尽量全并），`withMergedSlice` 写目标槽、`withoutFirst` 写回光标、广播；
- Mixin：`rotationcraft$cutBalls` 之后新增 QUICK_MOVE 与 PICKUP 两处调用（命中即 cancel return）；②' 分支由「仅右键」放宽为「左键/右键」，右键只塞 1 颗、左键尽量全塞（最多补满 64）。

### 三、验证
- `gradle test` **120 用例全绿**：新增 `BallClusterUxLogicTest` 4 例（tidyTargetSlotOrder 前后 27/9 结构 + selected 排最后；planCursorMerge 左键全并/溢出留余/右键 1 颗/满 64 守恒；planQuickMoveMerges 单堆全吸收/跨多堆留余/无空位守恒）；`gradle build` 零错误。

**未实机核验**（供进服验收）：一键整理球堆进背包主区按球种+档位自然排序且不自动塞手上/快捷栏；Shift+左键箱子/漏斗/收纳袋⇄背包自动先合并已有同档球堆余下进空位；光标拿球堆左键整堆合并（满 64 余数留光标）右键单颗塞入；全链路球数守恒零刷球零吞球。
## 1.2.3.51 —— 球堆内核瘦身换芯（模板 + 升序 int[] 耐久数组）+ 漏斗全链路球堆原子合并（2026-12-18）

### 一、BallClusterContents 重构（老存档零坏档）
- record(icon, balls) → final class「1 份模板球 template + 严格升序 int[] toughness（0..64）」，EMPTY_INTS 共享常量；
- 纯静态 int[] 工具：`insertSorted` / `mergeSorted` / `dropLeading` / `sliceArray` / `leadingGroupSize`；
- `normalizeTemplate`（count 1、剥 TOUGHNESS_LEFT / PIGLIN_IGNORED / intangible，保留物品 ID、COMBO_SLOTS、附魔、改名等全部非耐久组件）+ `materialize(int)`；
- `matches(ItemStack)`：档位一致 + `isSameItemSameComponents(template, normalizeTemplate(ball))`；新增 `matchesCluster(other)`；
- 既有方法全量兼容：`icon()`→template、`size`、`isEmpty`、`hasRoom`、`tier()`（空 PRISTINE，否则 `fromRatio(toughness[0]/max)`）、`lowest`、`lowestN`、`balls()`（兼容）、`lowestGroupSize`、`withoutLowest/withoutFirst`、`withAdded`（原守卫 + matches + insertSorted(count)）；
- 新增零分配/批量：`remainingRoom` / `lowestToughness` / `maxToughness` / `withMergedSlice(source, from, count)` / `slice(from, count)`；值语义 equals/hashCode；
- `CODEC = Codec.either(NEW_CODEC[template,toughness], LEGACY_CODEC[icon,balls])`，读盘兼容旧格式（balls 按 count 展开、上限 64、升序）写盘一律新格式；`STREAM_CODEC` 用 `ItemStack.OPTIONAL_STREAM_CODEC` + `VAR_INT list`。

### 二、热路径微调
- `BallClusterItem.declusterInto`：`balls().get(0).copy()` → `current.lowest()`；
- `BallClusterItem.getMaxDamage/getDamage/isDamaged` 改读 `maxToughness()/lowestToughness()`（零临时 ItemStack）；
- `AbstractContainerMenuMixin` 右键取组：改用 `lowestGroupSize()` + `lowest()` + `copyWithCount(actualGroup)`。

### 三、漏斗全链路球堆原子合并
- `insertBallIntoContainer` 的 `CLUSTER_ADD` 显式 `container.setItem(idx, slot)` 写回；
- 新增纯逻辑 `ClusterDestSlot` / `TransferStepKind` / `TransferStep` / `planAtomicClusterTransfer`（① 未满匹配球堆 → ② 匹配裸受损球 → ③ 空槽；装不下 → null；无任何合并步 → null 交还原版 addItem）；
- 新增 `hasNonFullCluster(container, direction)`、`tryMergeHopperTransfer(source, destination, stack, direction)`（分支 A 球堆 int[] 切片原子转移：MERGE_INTO_CLUSTER / MERGE_WITH_LOOSE / PLACE_NEW_CLUSTER；分支 B 受损裸球逐颗并入/合并/封壳）；面权限校验 `canInsertIntoSlot` 复刻原版 `canPlaceItem + canPlaceItemThroughFace`；MERGE_WITH_LOOSE 在切片档位漂移时用数组归并兜底保证颗数守恒。

### 四、HopperBlockEntityMixin（已注册 rotation_craft.mixins.json）
- `addItem(Container, Container, ItemStack, Direction)` HEAD cancellable → `tryMergeHopperTransfer` 非 null 即 setReturnValue；
- `isFullContainer(Container, Direction)` RETURN → 原版 true 且 `hasNonFullCluster` 时改为 false。

### 五、验证
- `gradle test` **116 用例全绿**：新增 `BallClusterArrayLogicTest` 5 例（insertSorted/mergeSorted/dropLeading+sliceArray/leadingGroupSize/64 次 dropLeading 模拟）；`BallHopperLogicTest` 新增 `planAtomicClusterTransfer` 6 例（单球堆合并 / 跨 2 球堆 62+2（65→62+3）拆分 / 合并+空槽 / 装不下 null / 裸受损球合并 / 纯空槽 null）；`gradle build` 零错误。

**未实机核验**（供进服验收）：老存档箱子/背包旧球堆无感升级（数量、耐久、Alt 预览、图标、名字完好）；连弩高速装填 / 右键连扔 / Shift+右键释放一组流畅无卡、最低优先消耗、只剩 1 颗自动退壳；漏斗→箱子/漏斗链/Q 扔受损球进漏斗全部合进同一个同档球堆、总数 100% 守恒零刷球零吞球；满格箱子含未满球堆仍能继续并入直到 64 颗满堆。
## 1.2.3.50 —— 球体地面支撑/滚动/静止物理历史遗留根治 + 漏斗秒吸与球堆刷球修复（2026-12-17）

### 一、BallGroundLogic（新增纯逻辑类）
- 常量 `GROUND_CLEARANCE=0.002` / `SUPPORT_PROBE_BELOW=0.08` / `SUPPORT_MAX_STEP_UP=0.06` / `HORIZONTAL_INSET=1.0E-4`；
- `Box2DTop`、`findBestSupportTopY`（水平内缩、窗口 [foot-0.08, foot+0.06]、严格相交取最高顶面，无则 NaN）、`isBoxSupporting`（与 BallPhysicsCore 的 forAllBoxes 共用判断）；
- `faceNudge`（UP 只推 +margin；DOWN 推 -(bbHeight+margin)；水平推 ±(bbWidth*0.5+margin)）。

### 二、BallPhysicsCore 物理根治
- 支撑面查询统一：`record SupportSurface(topY,pos,state)` + `findSupportSurface()`（bbox 覆盖格 + MutableBlockPos + forAllBoxes + isBoxSupporting，零分配）；缓存以 `(tick, X, Y, Z, surface)` 为键、位置一动即失效（消灭同 tick 脏缓存）；`hasSupportBelow()` 改调 `findSupportSurface() != null`；删除原 `hasSupportBelow0()`；
- `rollTick()`：改用 `SupportSurface`；无支撑 → `setRolling(false)` 返回；**删掉 +bbHeight*0.5 悬浮坑**，精确 `setPos(x, topY + GROUND_CLEARANCE, z)`；摩擦取 `support.state().getBlock().getFriction()`；滚停 → 速度 ZERO、rolling false、附属弹 burst，否则 `enterSettledState(support.topY())`；
- 新增 `enterSettledState(@Nullable Double supportTopY)`（贴到 topY+clearance、delta ZERO、rolling false、settled true、settledTicks=0）；
- **彻底删除** `SETTLE_DROP_TICKS / SETTLE_DROP_SPEED / settleDropTicks` 与静止态 5 刻 -0.08 下压；严格落定分支先取 `SupportSurface support`，条件 `impulseTicks<=0 && wisdomHitGrace<=0 && support!=null && lengthSqr<SETTLE_SPEED_SQR` → `enterSettledState(support.topY())`；兜底落定分支：homingToOwner 早退、附属弹直接 burst、否则 `enterSettledState(fallback?.topY)`；静止维持分支去掉向下分量、`!delta.equals(ZERO)` 时 setDeltaMovement(ZERO)（`!hasSupportBelow()` 挖支撑同样解除静止）；`onHit` BLOCK 分支 `isSettled()` 直接 return（静止球不反弹不扣耐久不播音）；
- `applyBounce(Vec3, boolean allowRoll)`（仅 allowRoll 且 shouldRoll 才转滚动）；`bounceOff(face)` 传 `face == UP`，撞天花板推离 `-(bbHeight + SURFACE_PUSH)`；`bounceBack()` 传 false；
- 新增 `getSettledTicks()` / `isFullySettled(int minTicks)`；删除 BallPhysicsCore 自身旧常量 `GROUND_CLEARANCE=0.01`（统一用 BallGroundLogic）。

### 三、FlailHeadEntity
- 删除两处 `settleDropTicks = 0`；`onHit` 方块推离改用 `BallGroundLogic.faceNudge(..., bbWidth, bbHeight, 0.02)`（撞地面只推 0.02 不再多抬半个锤高）。

### 四、BallHopperHelper
- `SETTLED_GRACE_TICKS = 5`；`canBeSucked` 在 onlySettled 时改判 `isFullySettled(SETTLED_GRACE_TICKS)`；抽出纯函数 `shouldSuckBySettleState(onlySettled, settled, settledTicks, speedSqr)`；
- **修复 CLUSTER_FROM_LOOSE 刷球**：`clusterize(singleBall.copyWithCount(1))` 已含新球，删除多余的 `withAdded(singleBall)`（合并后数量严格 == 原有 + 1）；其余四个 InsertAction 分支复核净增量均 == 1。

### 五、验证
- `gradle test` **105 用例全绿**：新增 `BallGroundLogicTest` 7 例（完整方块/2 倍金球/矮方块系列/漏斗透吸边界/漏斗多子盒/侧墙不误吸/faceNudge）；`BallHopperLogicTest` 新增静止宽限 5 刻用例；`gradle build` 零错误；
- 残留检查：`settleDropTicks / SETTLE_DROP_* / hasSupportBelow0` 全仓零引用。

**未实机核验**（待进服验收）：普通坚固球 & 金球滚停在完整方块 / 灵魂沙 / 耕地 / 悬空下半砖上视觉贴地不抖动、不扣耐久不播音；挖掉脚下方块立刻下落重新停稳；对着漏斗砸球先正常落进停稳约 0.25 秒再吸；矮方块+漏斗透吸、完整方块+方块漏斗不透吸（漏斗矿车可隔）；漏斗里已有 1 颗受损裸球再吸 1 颗同档 → 球堆数量严格 == 2；流星锤落地贴地不浮空、不连环掉耐久。
## 1.2.3.49 —— 漏斗改「静止后吸附」+ 严格对齐原版灵魂沙透吸范围 + 受损球自动整理成球堆（2026-12-17）

### 一、漏斗吸附条件与透吸范围

- `Config`：`misc.hopper.onlySettled` 默认 `false` → **`true`**，注释改为「是否仅吸入已完全落定静止的实体球（默认 true，防止飞行/弹跳途中被漏斗提前吸走）」；
- `BallHopperHelper.canBeSucked`：默认（onlySettled=true）仅在 `ball.isSettled()` 后判定；`false` 时放宽为 `isSettled() || lengthSqr() <= 0.25D`；保留 enabled / 服务端存活 / 非多重射击附属弹 / 非回归磁吸粘附 / tickCount>=4；
- 方块漏斗扫描下界 Y 改为 `Mth.floor(bb.minY - 1.05D)`（覆盖灵魂沙 +1.875 / 耕地 +1.9375 / 半砖 +1.5 上方的漏斗）；`tryBlockHopper` 去掉 `inflate(0.05)`，严格用原版 `hopper.getSuckAabb()`（完整方块顶部 2.0 不透吸，留给漏斗矿车）；
- 漏斗矿车保持每刻检测与向下 1.60D 搜索盒（受同一静止门控）；
- `BallPhysicsCore.hasSupportBelow0()` 改为 `!this.level().noCollision(this, this.getBoundingBox().move(0.0D, -0.05D, 0.0D))`——矮方块（灵魂沙/泥巴/耕地/半砖/漏斗碗）表面也能正确判定落定。

### 二、受损球自动整理成球堆

- `BallHopperHelper.InsertAction` 新增 `FILL_EMPTY_CLUSTER`；
- `planInsert`（`clustered && mergeCluster`）：**删除先叠裸球的 `GROW_SAME`**，严格三步：① `CLUSTER_ADD`（同球种同档未满球堆 `withAdded`）→ ② `CLUSTER_FROM_LOOSE`（同球种同档裸受损球槽，取消 `count == 1` 限制，`count + 1 <= MAX_BALLS(64)`）→ ③ `FILL_EMPTY_CLUSTER`（空槽直接 `clusterize(singleBall.copyWithCount(1))` 封壳）；
- `insertBallIntoContainer`：`CLUSTER_FROM_LOOSE` 把该槽全部 `count` 颗散球以 `withAdded(slot)`（按 count 拆颗）并入同一球堆再放入新球；`FILL_EMPTY_CLUSTER` 空槽写入 `clusterize(...)` 球堆；
- `mergeCluster == false` 与满耐久/无耐久球保持 `GROW_SAME` → `FILL_EMPTY` 原逻辑（裸球堆叠、兼容 5 格漏斗分类器）。

### 三、验证

- `gradle test` **97 用例全绿**（`BallHopperLogicTest` 重写并新增：受损球进空漏斗走 `FILL_EMPTY_CLUSTER`、两颗精确耐久相同的受损球不再叠成 `count==2` 裸球、槽内 `count==3` 裸受损球全量合并为 `size==4`、不同档分槽/球堆已满/满 64 边界、`mergeCluster=false` 与满耐久球逻辑不受影响）；`gradle build` 零错误；
- 测试端旧 `rotation_craft-startup.toml` 已同步 `onlySettled = true`。

**未实机核验**：投掷/飞过漏斗不被提前吸、静止瞬间被吸；灵魂沙 / 泥巴 / 耕地 / 半砖 / 地毯表面 100% 透吸、完整方块不透吸（漏斗矿车可透）；连续吸入受损球全部自动归入对应档位球堆不散占 5 格。
## 1.2.3.48 —— 漏斗/漏斗矿车收集暴力修缮 + 发射器发射球 + 补齐 8 项遗漏配置（2026-12-17）

### 一、漏斗 / 漏斗矿车收集（`BallHopperHelper` 暴力彻底版）

- `canBeSucked`：移除冗余的 `FlailHeadEntity` 判断；`hopperOnlySettled` 为 false（默认）时**彻底取消速度门槛**（前 4 刻出膛期后进入收集区即瞬吸）；`true` 时才要求 `isSettled()`；
- 方块漏斗：改为遍历球体碰撞箱覆盖格 `BlockPos.betweenClosed(floor(minX), floor(minY-0.25), floor(minZ), floor(maxX), floor(maxY), floor(maxZ))`；`HopperBlock` + `ENABLED` + `HopperBlockEntity`；`bb.move(-pos).intersects(hopper.getSuckAabb().inflate(0.05D))`；
- 漏斗矿车：取消 `(tickCount & 1)` 隔刻；搜索盒改为 `(minX-0.35, minY-1.60, minZ-0.35, maxX+0.35, maxY+0.25, maxZ+0.35)` 向下完整覆盖 1.6 格；`isEnabled()`；`suckBox.inflate(0.05D).intersects(bb) || cart bbox.inflate(0.25D, 0.15D, 0.25D).intersects(bb)`；
- `insertBallIntoContainer` 与纯逻辑 `planInsert` 保持（绝不吞球、5 格分类器兼容、球堆合并）。

### 二、发射器发射球实装

- `BallPhysicsCore`：新增无主人构造器 `(EntityType<? extends BallPhysicsCore>, x, y, z, Level, ItemStack)`；新增 `fromDispenser` 字段（NBT `rc_from_dispenser` 持久化）与 `isFromDispenser()/setFromDispenser()`；新增 `isLoyaltyActive()`（发射器来源一律屏蔽【忠诚】），替换 L2130 / L2485 两处忠诚判定；
- `BallProjectile`：新增受保护的无主人构造器 `(Level, x, y, z, ItemStack)`（`fullyConstructed=true` + `stripIntangible` + `setItem`）；
- `BallMobAI.isLoyal` 改用 `ball.isLoyaltyActive()`；`BallSnowballHelper` 合并 profile 处注明发射器屏蔽由 `isLoyaltyActive()` 统一处理；无主人各词条类（Illuminate/ShockChain/ExtraTraits/Magic/MoltenBurn/RedstonePulse/Thunder/Transmute/Breaker/Stick/Wisdom）经核对均空安全（【移形换位】无发射者安全跳过，【照明】owner 为 null 时按无主口径着色）；
- 新增 `BallDispenserBehavior`（`DefaultDispenseItemBehavior`）：`execute` 支持受损球堆 `takeOneWithDecluster` 取单颗、普通球 shrink 1；`resolveChargeLevel(maxChargeLevels, configuredLevel)`（默认 1 级蓄力）；`velocity = profile.physicalVelocity() * BallCharge.velocityMultiplier(chargeLevel)`；`setDamage/setWeight/setToughness(remainingToughness)/setBounce/setFromCrossbow(false)/setFromDispenser(true)`；`shoot` + `addFreshEntity` + `levelEvent(1002)`；
- `register()` 遍历 `ModItems.ITEMS.getEntries()` 中所有 `BallItem`（普通球/雪球系/组合球 `ComboBallItem extends BallItem`）+ `Items.SLIME_BALL` + `ModItems.BALL_CLUSTER`；`RotationCraft` 的 `FMLCommonSetupEvent` 内 `BallBehavior.init()` 之后 `event.enqueueWork(BallDispenserBehavior::register)`（保留 `Items.SNOWBALL`/`Items.ENDER_PEARL` 原版行为）。

### 三、补齐 8 项遗漏配置（全部 STARTUP）

- `misc.dispenser`：`enabled`(true) / `chargeLevel`(1, 0..20) / `inaccuracy`(0.0D, 0..20.0D) + getters；
- `mob`：`slimeTraitCooldownTicks`(10, 0..200) → `MobBallSpecials`（移除硬编码常量）；`seekMaxTicks`(60,10..600)、`seekFailCooldownTicks`(40,0..600)、`seekMinTargetDistance`(3.5D,0..32.0D) → `MobSeekBallGoal`（退出贴脸阈值 `max(0, seekMinTargetDistance - 0.5)`）；
- `mob.creeper`：`pearlWaitTimeoutTicks`(100,20..600) → `CreeperBallBehavior`（移除硬编码常量）。

### 四、验证

- `gradle test` **94 用例全绿**（新增 `BallDispenserBehavior.resolveChargeLevel` 与 `loyaltyActive` 两个纯逻辑用例；`SlimeAndBruceLogicTest` 冷却闸门改读 `Config.mobSlimeTraitCooldownTicks()` 并通过 `TestConfigBootstrap` 灌默认值）；`gradle build` 零错误。

**未实机核验**：发射器装普通球/粘液球/组合球/受损球堆按 1 级蓄力发射、潮汐球【忠诚】失效、水中【潮涌】；球砸进/滚过漏斗碗、地毯/半砖、水流漏斗阵；矿车隔实心方块回收；激活铁轨/红石锁控；发射器+漏斗+投掷器闭环。
## 1.2.3.47 —— 漏斗与漏斗矿车自动收集实体球（零 Mixin · 生电向 · 2026-12-17）

### 一、新增 `BallHopperHelper`（零 Mixin，实体球主动检测）

- `canBeSucked(ball)`：`Config.hopperEnabled()`；ServerLevel + `isAlive && !isRemoved`；非 `FlailHeadEntity`；`!isMultishotSide()`；`!isHomingBack && !isActiveMagneticPulling && !isStickActive`；`tickCount >= 4`；`hopperOnlySettled ? isSettled() : (isSettled() || getDeltaMovement().lengthSqr() <= 0.16)`；
- `tryCollect(ball)`：2 次 O(1) 查漏斗方块（`blockPosition()` / `below()`；`HopperBlock` + `ENABLED` 为 true；`HopperBlockEntity`；`ball.getBoundingBox().move(-pos).intersects(hopper.getSuckAabb())`）→ 未命中且偶数 tick 每隔 2 刻扫 `inflate(0.25, 1.0, 0.25)` 内的 `MinecartHopper`（`isEnabled()`，`getSuckAabb().move(levelX-0.5, levelY-0.5, levelZ-0.5)` 相交或车身 `inflate(0.25,0,0.25)` 相交）→ 写入容器成功才 `ball.discard()`；
- `insertBallIntoContainer(container, singleBall, mergeCluster)`：标准单颗栈（`copyWithCount(1)` + `stripIntangible` + `applyToughness(ball.getToughness())` + 清 `PIGLIN_IGNORED`）；非受损球：同组件未满槽叠加 → 空槽（`canPlaceItem`）→ false；受损球：`mergeCluster` 时 ① 未满且 `matches` 的球堆 `withAdded` → ② 同组件未满槽 / `count==1` 的 clustered 散球 `clusterize` 后 `matches` 即 `withAdded` 成新球堆 → ③ 空槽；`mergeCluster=false` 只做同组件叠加 → 空槽；全放不下返回 `false`，绝不吞球；
- 插入决策抽成纯逻辑 `SlotView` + `Plan` + `planInsert(List<SlotView>, clustered, mergeCluster)`（`InsertAction`: GROW_SAME / FILL_EMPTY / CLUSTER_ADD / CLUSTER_FROM_LOOSE），供纯单测覆盖。

### 二、接入

- `BallPhysicsCore`：`tick()` 末段调用新钩子 `protected void tickHopperCollect() {}`（默认空实现）；
- `BallProjectile`：覆写 `tickHopperCollect()`（仅服务端）调用 `BallHopperHelper.tryCollect(this)` —— 锤头（`FlailHeadEntity`）不覆写，永不进入此分支；
- `Config`（`misc` → `hopper` 子分组，STARTUP）：`enabled`（默认 true）、`onlySettled`（默认 false）、`mergeCluster`（默认 true）+ getter `hopperEnabled()` / `hopperOnlySettled()` / `hopperMergeCluster()`。

### 三、验证

- `gradle test` **92 用例全绿**（新增 `BallHopperLogicTest` 3 例：满耐久堆叠优先与满/不匹配返回 null、受损球合并成球堆及第 3 颗续塞/不同档分槽/球堆已满分槽、`mergeCluster=false` 不封壳）；`gradle build` 零错误。

**未实机核验**：发射器+漏斗闭环、红石锁控（漏斗/激活铁轨）、漏斗矿车隔方块回收、5 格漏斗分类器与容器满不吞球、防误吸（锤头/多重射击附属弹/回归磁吸粘附/前 4 刻）。
## 1.2.3.46 —— 「布鲁斯修球（每次 +20 耐久）」转正 + 成就【好样的布鲁斯】判定更新（2026-12-17）

- `Config`（`dog` 分组，STARTUP）：新增 `repairAmount`（`DOG_REPAIR_AMOUNT`，`IntValue`，默认 **20**，范围 0~1000，注释「狗叼回球时每次修复的耐久点数（设为 0 关闭修复）」）与 getter `Config.dogRepairAmount()`；
- `DogBallBehavior`：
  - 新增 `computeRepairedToughness(currentToughness, maxToughness, repairAmount)`：`max <= 0` 原样返回；否则 `min(max, max(0, current) + max(0, repairAmount))`；
  - `shouldAwardAttaboyBruce(ItemStack stackBeforeRepair, int currentToughness, int repairAmount)`：非空 / `repairAmount > 0` / 有有限耐久（`max > 0`）/ 扔出时 `BallClusterTier.CRUMBLING` / `computeRepairedToughness(...) >= max` 全部满足才 `true`（纯逻辑重载 `shouldAwardAttaboyBruceFor(current, max, repairAmount, crumbling)`）；
  - 新增 `applyDogRepair(stack, currentToughness, repairAmount)`：`stripIntangible`；`max > 0` → `applyToughness(stack, computeRepairedToughness(...))`（达上限自动移除 `TOUGHNESS_LEFT` 恢复可堆叠）；否则 `applyToughness(stack, max)`；
  - `pickUp(Wolf, Candidate)`：`pick.ball` 取 `ball.getItem().copyWithCount(1)` + `ball.getToughness()`；`pick.drop` 取 `drop.getItem().copyWithCount(1)` + `BallItem.remainingToughness(beforeRepair, max)`；`awardBruce` 先算好，`applyDogRepair` 存 `DOG_HELD_BALL`；`GOOD_DOG` 后若 `awardBruce` 发 `ATTABOY_BRUCE`；
  - `tryIntercept(Wolf, BallProjectile)`：同套（`ball.getItem().copyWithCount(1)` + `ball.getToughness()`）；
  - 旧的 `repairToFull` 与旧 `shouldAwardAttaboyBruce(ItemStack)` / `shouldAwardAttaboyBruceFor(int, boolean)` 已移除。
- 成就资源（1.2.3.45 已建）保持：`ModAdvancements.ATTABOY_BRUCE`、`advancement/attaboy_bruce.json`、`items/advancement/attaboy_bruce.json`、`models/item/advancement/attaboy_bruce.json`、`zh_cn` / `en_us` 文案；作者 PNG 未触碰（478 字节）。
- 验证：`gradle test` **89 用例全绿**（新增 `computeRepairedToughness` 与新版 `shouldAwardAttaboyBruceFor` 两个用例，覆盖 +20 封顶 / 不坚固 / 永久坚固不越界、将碎+修满 true / 99 剩 10 +20 未满 false / 非将碎 false / repairAmount=0 false）；`gradle build` 零错误。

**未实机核验**：狗叼回任意受损球每次 +20（超上限修满并与新球可堆叠）；将碎且 +20 可修满的球（如上限 20 剩 1~3）叼回后立刻修满并弹【好样的布鲁斯】。
## 1.2.3.45 —— 史莱姆持球近战全量接入 + 「布鲁斯修球」转正与【好样的布鲁斯】成就（2026-12-17）

### 一、史莱姆持球近战（【粘附】口径 + 四重防崩溃护栏）

- `BallShockChain`：抽出公共核心 `triggerCore`；新增 `triggerFromLiving(ServerLevel, LivingEntity attacker, LivingEntity primaryTarget, float initialDealt, int chainCount, boolean pierce, boolean avoidSameSide)`（attacker 同时作 owner 与 DamageSource 的 direct/causing）；`findNext` 去掉 `BallPhysicsCore` 依赖（`owner != null` 即可，`BallWisdomHelper.isSameSide` 对史莱姆同样成立）；原 `trigger(…BallPhysicsCore…)` 委托核心，行为不变；
- `MobBallSpecials` 改为**两段式**：
  - `onIncomingDamage(LivingIncomingDamageEvent)` 只做数值叠加与伤害类型切换：`totalDamage = amount + max(0, profile.damage())`；【穿甲】优先于【电击】；无敌帧内且打不穿（`getInvulnerableTime() > 10 && totalDamage <= lastHurt`）直接放行；否则取消原事件并在 `IN_SLIME_REHURT` 标记下用 `BallDamageTypes.truePhysical(level, slime, slime)` 或 `source(DamageTypes.LIGHTNING_BOLT, slime, slime)` 重调 `victim.hurtServer(...)`；普通伤害只 `setAmount(totalDamage)`；
  - `onDamagePost(LivingDamageEvent.Post)` 有效命中后执行**全部 9 项**近战词条（【熔融】【魔法】【电击N】→`triggerFromLiving`【敛财】【招蜂引蝶N】【封印】【尖刺】【脉冲】【移形换位】），整段在 `IN_SLIME_TRAITS` 的 try/finally 中；
  - 四重护栏：两段事件分离、**绝不清 `invulnerableTime`**、两个 `ThreadLocal<Boolean>` 防递归、每只史莱姆 `SLIME_TRAIT_COOLDOWN_TICKS = 10` 的冷却（`SLIME_TRAIT_COOLDOWN`）；`clearRuntimeCaches()` 挂到 `BallIntegrationCheck` 统一清理，并在 `EntityLeaveLevelEvent` / `LivingDeathEvent` 移除 UUID；
  - 为读 `LivingEntity.lastHurt`（protected）新增 `mixin/LivingEntityAccessorMixin`（`@Accessor("lastHurt")`），已注册到 `rotation_craft.mixins.json` 的 `mixins`。

### 二、「布鲁斯修球」转正 + 成就【好样的布鲁斯】

- `DogBallBehavior`：新增 `public static shouldAwardAttaboyBruce(ItemStack)`（耐久上限 ≤ 20 且扔出时为「将碎」CRUMBLING 档，抽纯函数 `shouldAwardAttaboyBruceFor(maxToughness, crumbling)`）与 `public static repairToFull(ItemStack)`（`stripIntangible` + 移除 `TOUGHNESS_LEFT`，其余组件保留）；
- `pickUp(Wolf, Candidate)` 与 `tryIntercept(Wolf, BallProjectile)` 三点入口统一「先记下扔出时球状态 → 一律 `repairToFull` 修满」：`DOG_HELD_BALL` 存修满后的球；`ModAdvancements.award(owner, GOOD_DOG)` 之后，若 `shouldAwardAttaboyBruce(beforeRepair)` 再发 `ATTABOY_BRUCE`；
- `ModAdvancements.ATTABOY_BRUCE = "attaboy_bruce"`；新增 `advancement/attaboy_bruce.json`（parent `good_dog`、`minecraft:impossible`、icon `rotation_craft:iron_ball` + item_model）、`items/advancement/attaboy_bruce.json`、`models/item/advancement/attaboy_bruce.json`、`zh_cn.json` / `en_us.json` 文案；作者已落盘的 PNG 未触碰。

### 三、验证

- `gradle test` **88 用例全绿**（新增 `SlimeAndBruceLogicTest` 3 例：史莱姆 10 刻冷却闸门、`BallShockChain` null 安全、`shouldAwardAttaboyBruceFor` 五分支）；`gradle build` 零错误；全部新增/修改 JSON 校验合法。

**未实机核验**：史莱姆持全词条球贴脸挤压时伤害叠加/词条/冷却/递归护栏表现；狗叼回任意受损球三入口均修满、将碎且上限 ≤ 20 的球触发【好样的布鲁斯】；成就图标显示。
## 1.2.3.44 —— 恢复并优化「末影珍珠苦力怕」专属机制（2026-12-16）

### 一、`BallMobAI` 恢复苦力怕持有原版末影珍珠

- 撤销 1.2.3.43 的「苦力怕拒收原版 `Items.ENDER_PEARL`」排除（`isCollectibleBallEntity` / `isCollectibleDroppedBall` / `tryCatchBall` / `randomBallFor` 与 `creeperRejectsBall` helper 全部移除）；
- 保留「掉落球拆单只取 1 颗、不吞整组」（新增纯函数 `droppedPickSingleCount` 供单测）；带珍珠组件的 `ComboBallItem` 仍走普通持球苦力怕分支。

### 二、`CreeperBallBehavior` 恢复 + 优化末影珍珠分支

- 状态：`PEARL_BLAST_TAG`（等待落地的冻结标记）+ 新 `PEARL_PROJECTILE_TAG`（标记苦力怕扔出的珍珠）+ `PEARL_PENDING`（`ConcurrentHashMap<UUID, PearlPending(pearlUuid, startGameTime)>`，`clearRuntimeCaches()` 清理）+ `PEARL_WAIT_TIMEOUT_TICKS = 100`；
- `onCreeperTick` 顺序：死亡分支加 `cleanupPearlPending` → 最先处理 `PEARL_BLAST_TAG`（`tickFrozenPearlCreeper`：`setNoAi(true)` / 速度清零 / `swellDir = 0` 定格满白光蓄爆态，记录缺失 / 超时 / 珍珠不存在 → `unfreezePearlCreeper`）→ 再判 `isPearlCreeperHold` 走 `pearlCreeperHoldTick`（维持引信 → 头顶图标 → 封顶阈值 `throwPearlOut`）；
- `throwPearlOut`：无目标不扔；`removeHeadIcon`；`eyeY + 0.1` 处生成原版 `ThrownEnderpearl` 瞄目标 2/3 高、`shoot(dx,dy,dz,1.5F,1.0F)`、打 `PEARL_PROJECTILE_TAG`；`hand.shrink(1)`；加 `PEARL_BLAST_TAG` + 写 `PEARL_PENDING` + 立刻冻结（`setNoAi(true)` / 速度清零 / `setSwellDir(0)`）；
- 新增 `ProjectileImpactEvent` 监听：带 `PEARL_PROJECTILE_TAG` 的 `ThrownEnderpearl` 命中（方块/实体）→ 取 `getRayTraceResult().getLocation()` 精准落点 → 清 tag/记录 → 原位置与落点播放 `ENDERMAN_TELEPORT` + `ParticleTypes.PORTAL` → `teleportTo(hitPos)` → `explode(Config.creeperExplosionRadius() * (powered ? 2 : 1), ExplosionInteraction.NONE)` → `creeper.discard()` + 取消事件与 `pearl.discard()`；苦力怕已被提前击杀则只清记录、珍珠自然消失；
- `onExplosionStart`：带 `PEARL_BLAST_TAG` 的苦力怕直接 `setCanceled(true)`，防打火石等提前原地引爆（瞬移前已移除标记，不会误拦真爆炸）；
- 新增纯逻辑：`isPearlCreeperHold` / `pearlWaitExpired`（>100 刻算超时）。

### 三、验证

- `gradle test` **85 用例全绿**（新增 `PearlCreeperLogicTest` 3 例：苦力怕接收原版末影珍珠（拆单 1 颗）、原版珍珠/组合球分流、冻结超时判定（=100 不算、>100 算）；移除旧的 `creeperRejectsBall` 用例）；`gradle build` 零错误。

**未实机核验**：给苦力怕 1 颗原版末影珍珠的完整流程（引信不因远离取消 → 爆炸前 2 刻扔出 → 定格冻结 → 珍珠落地瞬移爆炸不破方块、高压 ×2）；珍珠飞高空/虚空超 5 秒自动解冻；珍珠飞行中玩家打死苦力怕 → 落地不爆炸；带珍珠组件的组合球仍走普通持球分支。
## 1.2.3.43 —— 投射物丢伤害根因修复 + 怪物投球全链路 Bug 专项大修（2026-12-16）

### 一、投射物丢伤害与伤害口径

- `BallPhysicsCore.damageFromOwner()`：电击 / 玩家 / 怪物一律改为三参 `source(key, this, owner)`（穿甲 `truePhysical` 与无主 `thrown(this,null)` 保留）—— `getDirectEntity()` 现在正确是球实体、`getEntity()` 是发射者；幻翼 `onPhantomAttackPlayer` 不再把普通球误判为近战取消；
- `SPAWN_GRACE_TICKS(2)` 只豁免与发射者的碰撞：`canHitEntity` 与 `onHitEntity` 都加 `target == owner` 条件，幻翼俯冲投弹 / 苦力怕贴脸甩球 / 怪物近距投球 / 高初速弩命中从第 1 刻起正常结算；
- 穿透额度耗尽且球不坚固（`!isTough()`）时，`burst()` 前先 `super.onHit(hitResult)` 结算伤害与词条；
- `BallItem.applyToughness`：坚固球（max>0）受损值最低钳到 1（不再写 `TOUGHNESS_LEFT = 0` 被下次投掷当成「不坚固」哨兵）；
- 【粘附】直接伤害：`beginStick` 清速度前把碰撞瞬间速度记进 `BallPhysicsCore.stickImpactSpeed`，`effectiveSpeed()` 在粘附期间用它（退回 `physicalVelocity()`）—— 不再恒 0，同时恢复粘附期间【电击N】闪电链；
- `BallThrowHandler.throwBall`：初始伤害不再预乘速度比（改 `profile.damage()`，与 `BallMobAI.throwBall` / `BallAmmo` 单一速度比口径，由 `impactDamage()` 统一结算）。

### 二、`BallMobAI` 怪物接球 / 捡球 / 投球

- `pickUpDroppedBall` 非烈焰人只拆 1 颗（`copyWithCount(1)` → `equipBall`，`count<=1` 才 discard，否则 `shrink(1)` 留在地上）；
- `tryCatchBall`：删除「主手非空就拒绝」→ 按类型判空位（Blaze 球袋未满 / Pillager 非球弹药且口袋空 / Creeper 空手且拒末影珍珠 / 其余 `!isBall(mainHand)` 持武器可收进暂存）；统一走 `equipBall`（烈焰人进袋、掠夺者进口袋、普通怪暂存武器、幻翼接球后写 `PHANTOM_LAST_PICKUP` + 进爬升阶段）；
- 幻翼：CLIMB/BOMB 每刻 `hurtTime = 0`；失去目标时 RETREAT 与 CLIMB/BOMB 一律回普通（自动 `PhantomLocator.clear` 撤图标）；新增 `EntityLeaveLevelEvent` 清理（Phantom 三表 + `PhantomLocator.clear`；Blaze 清 `BLAZE_OVERLOAD`；Pillager 清射击缓存）；提前量改为 `min(leadTicks, dist / max(0.5, boosted))` 动态计算，并先算好加速后再 `setDeltaMovement`；
- `BALL_CHARGE_END` 越界保护：`end - tickCount > 200` 视为区块重载后的陈旧时间戳并重置为 0（普通怪 / 嘎枝）；
- 掠夺者弩换球：补 `setWeight`；同 tick 内多重射击连发共用缓存球栈副本并标 `setMultishotSide(true)`；原版 `Items.SNOWBALL` 改发原版 `Snowball` 实体（不再按 DEFAULT 3.0F 结算）；
- `fireOneBlazeBall` 不再覆写烈焰人主手；`creakingBallTick` 补 `hasLineOfSight`；
- 不可蓄力球（`chargeLevels<=0`）三处（烈焰人/普通怪/嘎枝）不再 `Math.max(1,…)`，直接 0 级出手；
- `tryPickUpGoldBallOnly` 加 `traitFired(TRAIT_GOLD_SHINY)`；
- `BallExtraTraits.dropBallsFromHands`：掉主手球后 `restoreStashedMainHand(mob)`，并掉落清空 `BLAZE_BALLS` / `PILLAGER_POCKET_BALL`（清 `BLAZE_OVERLOAD`）。

### 三、苦力怕

- 仅拒收原版 `Items.ENDER_PEARL`（组合球不受影响）：`isCollectibleBallEntity` / `isCollectibleDroppedBall` / `tryCatchBall` / `randomBallFor`；`CreeperBallBehavior` 删除末影珍珠苦力怕整套（`pearlCreeperTick` / `throwPearlOut` / `onPearlTick` / `onPearlGone` / `PEARL_BLAST_TAG` / `PEARL_TARGET`），主手硬塞原版末影珍珠直接忽略；
- `CreeperBallBehavior` 其它：死亡分支补 `return`；爆炸半径走 `Config.creeperExplosionRadius() * (powered ? 2 : 1)`；`pushNearbyBalls` 超距 `continue` + 推球前 `ball.setSettled(false)`；`onExplosionStart` 前置 `removeHeadIcon`。`BallPhysicsCore.setSettled` 改 public。

### 四、加固

- `MobSeekBallGoal`：`getEndNode()` 判空防 NPE（迁入纯函数 `isPathUsable`）；`canUse` 暂存 `pendingBall` 给 `start` 复用；`canUse` 补 `isSealed`；`onEntityJoinLevel` 注入 Goal 时排除 `AbstractPiglin`；
- `BlazeAttackGoalMixin` 两个 `@Inject` 加 `require = 0`；`blazeBurstMin() > 3` 时用 `@Unique` 独立计数把 `attackStep` 压回 2 以补足发数（默认 3 行为不变）；
- `MobBallSpecials.onIncomingDamage` 增加 `getDirectEntity() == slime`（仅史莱姆近战本体触发）。

### 五、验证

- `gradle test` **83 用例全绿**（新增 `ProjectileDamageFixTest` 7 例，通过无 MC 依赖的 `ProjectileDamageLogic` 覆盖伤害类型档位 / 出手宽限只豁免 owner / 穿透耗尽分支 / 粘附速度不归零 / 手扔单次速度比 / 苦力怕末影珍珠过滤 / 空节点 Path 不 NPE）；`gradle build` 零错误。

**未实机核验**：幻翼俯冲投 1 耐久球 / 不坚固雪球系稳定掉血且球正常碎裂、俯冲被打不断、丢目标定位栏图标消失；丢一组 64 颗球只捡 1 颗；持武器怪空中接球；【封印】掉球后原武器回到手里；苦力怕无视末影珍珠但收珍珠组合球；粘附组合球持续掉血并触发电击链。
## 1.2.3.42 —— 烈焰人攻击模式重构（兼容铁魔法）+ 怪物球/目标索敌追踪修缮（2026-12-16）

### 一、烈焰人：Mixin 接进原版 `BlazeAttackGoal`（保留原版，不碰铁魔法等模组）

- 新增 `mixin/BlazeMixin`（`@Invoker("setCharged")`）+ `BlazeAccess` 接口；
- 新增 `mixin/BlazeAttackGoalMixin`（`@Mixin(targets = "net.minecraft.world.entity.monster.Blaze$BlazeAttackGoal")`）：
  - `tick()` HEAD 四档分流：只在「射程内 && `attackTime <= 1`」介入；
  - **满 12 球过载瞬发**：`hasBlazeOverload` 且球袋满、目标在射程内 → `consumeBlazeOverload`、`setCharged(true)`、`attackStep = max(1, attackStep)`、`attackTime = 1` 当刻立即发第 1 颗；不在射程保留标志待下次；球袋已不满则清标志；
  - 球袋空 或 `attackStep == 0` → 放行原版（由原版/铁魔法执行烈焰弹与蓄力）；
  - `attackStep >= 1` → `lastSeen = 0`、`fireOneBlazeBall(blaze, target)`、`attackStep++`，按 `blazeBurstContinues(remaining, firedCount, burstMin)` 决定保持亮火 + `attackTime = blazeShotInterval()`，或重置 `attackStep=0`、`attackTime = blazeCooldownTicks()`、`setCharged(false)`；`setLookAt(target, 10, 10)`；`ci.cancel()`（不触发原版 `SmallFireball` 与 1018 空喷火音效）；
  - `tick()` TAIL：`Config.blazeChargeTicks() != 60` 时把刚被原版设为 60 的 `attackTime` 调成配置值；
  - `mixins.json` 的 `mixins` 数组注册 `BlazeMixin`、`BlazeAttackGoalMixin`。
- 删除旧平行状态机：`onBlazeFireball`（不再取消 `SmallFireball`）、`blazeBallTick`、`fireSmallFireballAt`、`onMobTick` 里的 `blazeBallTick` 调用；
- `BLAZE_OVERLOAD` 瞬态集合（`clearRuntimeCaches`、`onMobDeath` 清理）+ `hasBlazeOverload` / `consumeBlazeOverload` / `clearBlazeOverload` / `blazeBagSize` / `fireOneBlazeBall`；
- `blazeAddBall` → `blazeAddBallPartial`（整组可拆分补满 12 颗，跨过上限即 `BLAZE_OVERLOAD.add`）；`pickUpDroppedBall` 对烈焰人拆分拾取，剩余球留在原地不吞；`equipBall` Blaze 分支改走它。

### 二、怪物索敌与追踪修缮

- 新增统一过滤 `isCollectibleBallEntity(mob, ball, forLongRangeSeek)`（活着 / 非锤头 / 非自扔 / 非忠诚 / 非金球锁定；远距寻球额外排除高速球 > 0.35）与 `isCollectibleDroppedBall`；`isPickableBall` 补 `!isLoyal && !isGoldLureLocked`（幻翼不再叼走忠诚球 / 诱饵金球）；
- `tryPickUpBall`：先过滤可捡、取**距离最近**的一颗（实体球与掉落物各自如此）；成年猪灵仍优先最近的合法金球 100% 捡起；删除末尾远距 `moveTo` 段；
- 新增 `MobSeekBallGoal`（优先级 2、`Goal.Flag.MOVE`，`EntityJoinLevelEvent` 注入给 `PathfinderMob + Enemy + canUseBalls`，排除 Blaze/Phantom/Ghast/Shulker/Slime/MagmaCube/Creaking；防重复注入）：启动阈值 `ballDist < targetDist * 0.5`、路径可达校验、60 刻超时、`0.65` 滞后退出、`stop()` 未捡到球 → 40 刻失败冷却；每 5 刻或路径结束后刷新 `moveTo`；
- 普通持球怪蓄力投掷分支：`hasLos` 视线校验（无视线且未蓄力 → `return` 放行原版绕障；已到出手刻无视线 → 重置蓄力状态不隔墙盲扔）；有视线蓄力中距离 `>= 3.0` 先 `navigation.stop()` 再 `setLookAt` + `strafe`；`< 3.0` 不强制停也不横移。

### 三、验证

- `gradle test` **76 用例全绿**（新增 `BlazeAndSeekLogicTest` 9 例：四档流转 0/1/2/3~11/12 球、过载触发、堆叠拆分、寻球过滤与最近候选）；`gradle build` 零错误。

**未实机核验**：烈焰人 0/1/2/5/12 球的实际射击节奏与过载瞬发；僵尸/骷髅追球不抽搐、不撞墙、不追忠诚球；玩家躲墙后不隔墙投球；幻翼不叼忠诚球与诱饵金球。
## 1.2.3.41 —— 幻翼持球 / 俯冲投弹 定位栏方位指示（2026-12-16）

### 一、新增 `PhantomLocator`（双端安全，无 `net.minecraft.client.*`）

- `STYLE_NORMAL` / `STYLE_DIVING`（`ResourceKey.create(WaypointStyleAssets.ROOT_ID, rotation_craft:phantom_head / phantom_head_diving)`）；
- `LOCATOR_RANGE_MODIFIER_ID`（`rotation_craft:phantom_ball_locator`）、`WHITE_COLOR = Optional.of(0xFFFFFFFF)`（纯白，防原版 LocatorBar 按 UUID 哈希随机染色）；
- `isPhantomStyle(ResourceKey<WaypointStyleAsset>)`；
- `clampOffscreenAngle(double)` 纯函数：NaN / 视野内（`-60 < angle <= 60`）→ NaN（跳过），其余钳到 ±60；
- `sync(Phantom, phase)`：非 ServerLevel 返回；`range = Config.phantomLocatorRange()`；`range <= 0` 或 phase 非 CLIMB/BOMB → `clear`；目标样式 BOMB ? DIVING : NORMAL；缺修饰符 / 值变 / icon.style / color 不一致 → `manager.untrackWaypoint` → `icon.style = targetStyle; icon.color = WHITE_COLOR;` → `attr.addOrUpdateTransientModifier(new AttributeModifier(ID, range, ADD_VALUE))` → `isTransmittingWaypoint()` 时 `trackWaypoint`；
- `clear(Phantom)`：untrack → 移除 modifier → icon 重置 `WaypointStyleAssets.DEFAULT` + `Optional.empty()`。

### 二、接入 `BallMobAI` 幻翼状态机

- `setPhantomPhase` 末尾统一 `PhantomLocator.sync(phantom, phase)`；
- `phantomBallTick`：`target == null || !target.isAlive()` 时，若 phase 为 CLIMB/BOMB 且无球 → `setPhantomPhase(NORMAL)`（自动 clear）；phase CLIMB/BOMB 且 `tickCount > 0` 时若缺 `LOCATOR_RANGE_MODIFIER_ID` → 补一次 `sync`；
- `onMobDeath`：`Phantom` 死亡时额外 `PhantomLocator.clear(phantom)`。

### 三、配置 `mob.phantom.phantomLocatorRange`

- `DoubleValue`，默认 **128.0D**，范围 0.0D ~ 512.0D，注释「幻翼持球/俯冲时在定位栏显示方位的最大广播距离（格），设为 0 关闭」；getter `Config.phantomLocatorRange()`。

### 四、客户端 `LocatorBarMixin`（视野外贴最左 / 最右）

- `@Mixin(LocatorBar.class)`，`@Inject(method = "extractRenderState", at = @At("TAIL"))`；
- 只处理 `PhantomLocator.isPhantomStyle(icon.style)` 的点（原版玩家 / 其它模组路径点不碰），跳过自身 UUID；
- `angle = waypoint.yawAngleToCamera(...)` → `clampOffscreenAngle`（NaN 跳过）→ 原版坐标公式 `Mth.ceil((guiWidth - 9)/2) + Mth.floor(clamped * 173 / 2 / 60)`，`blitSprite(GUI_TEXTURED, style.sprite(dist), x, top - 2, 9, 9, color)`；
- 复用原版仰角箭头：`pitchDirectionToCamera(level, gameRenderer, ...)` → `locator_bar_arrow_up` / `down`（`yOffset = ∓6`，`7×5`）；
- `rotation_craft.mixins.json` 的 `client` 数组新增 `"client.LocatorBarMixin"`。

### 五、资源

- 两张 18×18 头像 PNG 已由作者落盘（未覆盖、未重新生成）；
- 新增 `assets/rotation_craft/waypoint_style/phantom_head.json` 与 `phantom_head_diving.json`（`sprites: ["rotation_craft:phantom_head(_diving)"]`）。

### 六、验证

- `gradle test` **67 用例全绿**（新增 `PhantomLocatorTest` 2 例：isPhantomStyle / 视野外钳位 `-170→-60`、`-60→-60`、`+120→+60`、NaN 跳过）；`gradle build` 零错误。

**未实机核验**：幻翼捡球 → 头像出现（高空带向上箭头、无随机染色）→ 俯冲切红描边头像 → 转身背对时贴最左 / 最右端 → 投弹完 / 死亡后立即消失。
## 1.2.3.40 —— 全模组耐久系统统一接入原版耐久接口（2026-12-16）

### 一、`BallItem` / `ComboBallItem` 接入 NeoForge 标准耐久钩子

- 删除手写耐久条：`COLOR_HIGH` / `COLOR_MID` / `COLOR_LOW` / `BAR_FULL_WIDTH` 常量、覆写 `isBarVisible` / `getBarWidth` / `getBarColor`、静态 `isBallBarVisible` / `ballBarWidth` / `ballBarColor`；
- 新增静态工具（供 `Item` 钩子与双端 Mixin 共用）：`ballMaxDamage` / `isBallDamageable`（`!stack.has(UNBREAKABLE)`）/ `ballDamageValue` / `setBallDamageValue`（`count != 1` 直接 return，整组防白嫖）；
- 覆写 NeoForge `Item` 耐久钩子：`getMaxDamage` / `getDamage` / `setDamage` / `isDamaged`；
- 底层仍用 `ModComponents.TOUGHNESS_LEFT`（**不写 `MAX_DAMAGE`**，避开 MC 26.3「可堆叠不可带最大耐久」硬校验）—— 原生 64 堆叠保持。

### 二、`BallClusterItem`（球堆）映射堆内最低耐久那颗球

- 删手写 `isBarVisible` / `getBarWidth` / `getBarColor`；
- 覆写 `getMaxDamage` / `getDamage` / `isDamaged`（取 `contents(stack).lowest()` 的对应值）；`setDamage` 空实现（容器壳不可被外部改写）。

### 三、`ItemStackBarMixin` → 双端 `ItemStackDurabilityMixin`

- 新建 `mixin/ItemStackDurabilityMixin`（`@Mixin(ItemStack.class)`，全部 `require = 0`）：
  - `isDamageableItem` RETURN：`BallItem` → `isBallDamageable`；`Items.SLIME_BALL` → `isBallDamageable`；`BallClusterItem` → `lowest.isDamageableItem()`；
  - 仅 `SLIME_BALL`：`getMaxDamage` / `getDamageValue` / `isDamaged` → `BallItem` 工具；`setDamageValue` HEAD → `setBallDamageValue` + cancel；
  - **删除**原三个 bar 注入；**完整保留** `getUseAnimation` / `getUseDuration`（粘液球拉弓蓄力动画）；
- 删除旧 `mixin/client/ItemStackBarMixin.java`；`rotation_craft.mixins.json`：`client` 移出 `client.ItemStackBarMixin`，`mixins` 数组加入 `ItemStackDurabilityMixin`。

### 四、`BallAnvilHandler` 防呆守卫（`!right.isEmpty()` 时）

- 整组球（`isBall` 或 `SLIME_BALL`）`count > 1` → cancel；
- `BallClusterItem` 出现在左右任一格 → cancel（单放球堆改名仍允许）；
- 左右都是 `ComboBallItem` 且 `!isSameBall` → cancel；
- 保留 1.2.3.39 的异种流星锤拦截与单颗球正常修复。

### 五、核查

- 全仓 `isBarVisible` / `getBarWidth` / `getBarColor` 自绘耐久条 **0 个**（仅注释提及）；`BallItem` / `ComboBallItem` 未加 `.durability(...)`、未写 `MAX_DAMAGE`。

### 验证

- `gradle test` 65 用例全绿；`gradle build` 零错误；新 jar 内仅 `ItemStackDurabilityMixin`，无旧 `ItemStackBarMixin`。

**未实机核验**：原版渐变耐久条 / F3+H、粘液球与球堆、铁砧防呆与正常修复、粘液球拉弓动画、流星锤与磁引手环既有耐久行为。
## 1.2.3.39 —— 根除流星锤掉帧感 + 耐久接回原版（2026-12-16）

### 一、去掉 `Entity.commonTick()` 重复的插值调用（20 FPS 掉帧感根除）

- `FlailHeadEntity.tick()` 客户端分支只保留 `if (this.level().isClientSide()) { return; }` —— 删除重复的 `setOldPosAndRot()` / `tickCount++` / `getInterpolation().interpolate()`（`commonTick()` 已在 `tick()` 之前执行过）；
- `case RETURNING` 同样删除重复的 `setOldPosAndRot()` 与 `tickCount++`；
- `createInterpolationHandler()` 仍返回 `SteppedInterpolationHandler.create(this)`；`FlailHeadRenderer` 用 `entity.getPosition(partialTick)`。

### 二、流星锤全面接入原版耐久（`MAX_DAMAGE` + `DAMAGE`）

- `FlailItem.of()`：`max = flailMaxToughness(out)`；`max>0 && != TOUGH_FOREVER` 时写 `MAX_DAMAGE=max`、`DAMAGE=0`（永久坚固不设）—— 原版耐久条 / F3+H /【耐久】/【经验修补】/ 铁砧修复全部自动生效；
- 新增 `ensureVanillaDurability(ItemStack)`：把旧 `TOUGHNESS_LEFT` 折算成 `DAMAGE = max - left` 并移除旧组件；永久坚固 / 不坚固清理残留；
- `flailRemainingToughness(ItemStack)`（public）：优先 `MAX_DAMAGE - DAMAGE`，回退旧 `TOUGHNESS_LEFT`；`isBroken` 改用统一口径；
- 删除手写 `isBarVisible` / `getBarWidth` / `getBarColor` 与 `BAR_*` 常量 —— 交给原版；`appendHoverText` 改调 `flailRemainingToughness(stack)`；
- 迁移调用点：`FlailItem.use()`、`FlailItem` 建锤头处、`FlailCastHandler.onPlayerTick`、`FlailHeadEntity.consumeOneToughness`；`onHit` 收尾改用 `flailRemainingToughness`；
- `FlailHeadEntity.consumeOneToughness(String, boolean)` 改写：`findLiveFlail()` → `ensureVanillaDurability(live)` → `live.hurtAndBreak(1, serverLevel, serverPlayer, brokenItem -> broken[0] = true)`（自动吃【耐久】、更新 DAMAGE、触发准则）；`broken || live.isEmpty()` → `shatter()`；否则读回剩余 → `setToughness` / `setItem(worldForm)` / `setChanged`+`broadcastChanges`；保留 4 刻 throttle 节流；
- `shatter()`：保持 `if (FlailItem.isFlail(at)) at.shrink(1)` 守卫（`hurtAndBreak` 归零已自行 shrink，此处对空栈 no-op，不误删其他流星锤）；仍掉 1 个 `Items.IRON_CHAIN` + `BallShatterDrops.roll`。

### 三、铁砧：不同材质流星锤不能互相修补

- `BallAnvilHandler.onAnvilUpdate`：左右同为 `FlailItem` 时用 `sameFlailKind`（内嵌球 `isSameBall`：普通球比物品、组合球比多重集）判定 —— 不同种 → `event.setCanceled(true)`；同种 `return` 放行给原版合并修复（保留原版合并附魔 + 修复耐久）。

### 验证

- `gradle test` 65 用例全绿；`gradle build` 零错误。

**未实机核验**：SPIN / FLYING / RETURNING 流畅度；原版耐久条 / F3+H /【耐久】/【经验修补】/ 铁砧同种合并与不同种拦截；旧存档迁移；球类（64 堆叠）不受影响。
## 1.2.3.38 —— 流星锤视觉跳帧卡顿与高频开销优化（2026-12-16）

### 一、接通 MC 26.3 原版 `SteppedInterpolationHandler`（20 FPS 跳帧修复）

- 根因：`Entity.createInterpolationHandler()` 在 26.3 默认返回 `NO_OP`；`FlailHeadEntity` 未覆写、而是自建孤儿字段 `private final InterpolationHandler interpolation = ...` 并让客户端只驱动这个空壳 → 服务端坐标包全走 `NO_OP` 硬瞬移，锁链 120 FPS / 锤头 20 FPS；
- 删除孤儿字段，覆写 `protected InterpolationHandler createInterpolationHandler() { return SteppedInterpolationHandler.create(this); }`；
- 客户端 tick 顺序：`setOldPosAndRot()` → `tickCount++` → **`this.getInterpolation().interpolate()`**；
- `ModEntities.FLAIL_HEAD.updateInterval(1)` 保持不变。

### 二、消除每 tick 冗余同步与高频 `ItemStack.copy()`

- 移除 `tick()` 每 tick 的 `storeAnchor(handAnchor(livingA))`（`ANCHOR_*` 字段 / `anchor()` 定义保留，但不再每 tick 变脏发包；渲染端用 `getRopeHoldPosition(partialTick)`）；
- `setLineLength` 仅当整数厘米值变化才写 `LINE_LENGTH`；删掉 `tickSpinPosition` 里重复的 `getEntityData().set(LINE_LENGTH, ...)`；
- `FlailItem` 新增 `ballOfReadOnly(ItemStack)`（不 copy）；`profileOf` 改用它并加懒加载的默认木球档案（不再每次 `new ItemStack(WOODEN_BALL)`）；`ballOf` 保持 copy 语义；
- `FlailHeadEntity.getItem()` 改用 `ballOfReadOnly` —— `profile()` 走 `profileOf(flailStack())` 彻底 0 拷贝。

### 三、`FlailCastHandler.onPlayerTick` 闲置时不扫 68³

- 只是手持流星锤、无任何活跃状态（`!isCasting && !isRetrieving && !isRecovered && !hasCastingFlag`）时，不再每 tick 调 `FlailItem.findHead` 做 68×68×68 扫描 —— `player.tickCount % 10 != 0` 直接 return（每 10 刻一次兜底）；
- 有任一活跃状态时照旧每 tick 精确维护锁定槽位与状态同步，逻辑零退化。

### 四、`ChainLinkRenderer` 渲染循环零分配

- 新增 `POINT_BUFFERS`（ThreadLocal float[3][49]）复用 px/py/pz 采样点数组（steps ≤ 48）；
- 新增 `AXIS_BUFFERS`（ThreadLocal Vector3f[2]），`uAxis` / `vAxis` 改用 `.set()` 原地更新（原每段两次 `new Vector3f`）；
- 几何、UV 弧长拆段、悬垂弧度与光照插值完全不变。

### 验证

- `gradle test` 65 用例全绿；`gradle build` 零错误。

**未实机核验**：SPIN/FLYING/RETURNING 全阶段平滑度、跑动 + 转视角时锁链衔接、持锤逛街帧率、既有玩法（SPIN 命中 / 方块不扣耐久 / 积热 / 碎铁链）。
## 1.2.3.37 —— 流星锤蓄力绕圈修复 + 【磁吸】金属物品聚拢手感优化（2026-12-16）

### 一、禁止流星锤蓄力绕圈（SPIN）被误判为静止态

- `BallPhysicsCore` 新增 `protected boolean canEnterSettledState()`（默认 true）；`ballTickPost()` 的落定判定（严格条件 / 兜底落定 / 泡水落定）前加守卫，为 false 时直接跳过；
- `FlailHeadEntity` 覆写 `canEnterSettledState()` 返回 `this.stage() != Stage.SPIN`；
- SPIN 分支改为：`noPhysics = true` + `setNoGravity(true)` + 防御性清 settled → **先** `tickSpinPosition()`（spinAngle / setPos / 速度清零 / 线长）→ `super.tick()`（让 rollTraitsOnce / 热量 / 磁吸 / 透镜 / 照明 / 熔融粒子都基于本刻最新位置）→ 最后 `spinScanEntityHits()`；
- `launch()` 里显式重置 `setSettled(false)` / `settleDropTicks = 0` / `spinEntityCooldowns.clear()`。

### 二、SPIN 碰撞生物正常结算（碰方块不扣耐久）

- 新增单实体 8 刻冷却表 `spinEntityCooldowns`（Int2IntOpenHashMap，不写 NBT）防单次擦过连击；
- 新增 `spinScanEntityHits()` 与 `handleSpinEntityHit(LivingEntity)`：早退（客户端 / isRemoved / traitsDisabled / owner / 死亡 / 旁观 / 无敌 / SPAWN_GRACE_TICKS / 冷却）→ 记冷却 → 金球刷新吸引窗口 → 清 friendlyBounced/interceptedByDog → `onHitEntity(new EntityHitResult(target))`（完整伤害、0.5x 击退与全部 onHitEntity 词条）→ 红石球触发 `RedstonePulse.detonate` → 耐久：isRemoved return；friendlyBounced 清零 return；`!isTough()` → `shatter()`；否则 `consumeOneToughness("蓄力命中生物", false)`；
- `consumeOneToughness(String)` 重载出 `(String, boolean throttle)`：单参委托 true 保留方块碰撞的 4 tick 节流；false 跳过（实体侧已按实体限流）；扣完同步 `inventory.setChanged()` + `containerMenu.broadcastChanges()`；
- `onHit` 的 SPIN 分支只处理 `EntityHitResult + LivingEntity` → `handleSpinEntityHit`；`BlockHitResult` 直接 return（绝不扣耐久、不触发方块碰撞效果）。

### 三、【磁吸】金属物品吸附手感优化（路径中心线收束 + 前向尾流）

- `BallPhysicsCore` 磁吸拆两档：金属掉落物（ItemEntity）**每 tick** 调 `BallHeatHelper.magnetItemsTick(this, serverLevel, magnetSweepStart(tickStartPos))`；穿金属生物（LivingEntity）仍每 `MAGNET_SCAN_INTERVAL`（5 刻）一次 `magnetEntitiesTick`；
- 新增 `protected Vec3 magnetSweepStart(Vec3 tickStartPos)`（默认 tickStartPos）；`FlailHeadEntity` 覆写：SPIN 时返回上一刻位置 `spinPrevPos`（`tickSpinPosition` 开始时记）—— SPIN 的 `setPos` 摆放也能拿到真实位移线段；
- `BallHeatHelper.magnetItemsTick`：以「上一刻 → 本刻」位移构造胶囊（半径 `profile.magnetRadius()`）查金属掉落物（`BallProspecting.isMetalEquipment`）；对胶囊内的每个物品：
  - ① 径向向心收束（最近点到线段；0.35 格软核内卸力；falloff = `clamp(1 - dist/radius*0.72, 0.28, 1)`；`radialStrength = min(dist*0.28, clamp(speed*prospectMagnetSpeedRatio()*0.24, 0.05, 0.22)*falloff)`；Y 做柔和压制 `clamp(dy*0.30, -0.08, 0.10)`；地面物品给 0.04 微抬助滑动）；
  - ② 前向尾流 `forwardStrength = clamp(speed*prospectMagnetSpeedRatio()*0.18, 0.03, 0.18)*falloff`，Y 分量×0.25（±0.05/0.06）；
  - ③ 叠加 `cur.scale(0.72) + radialDelta + forwardDelta`，水平限幅 0.45、竖直限幅 [-0.30, 0.20]；
- `magnetEntitiesTick`：其余拉拽逻辑一字不动，速度由 `getDeltaMovement().length()` 改为 `ball.effectiveSpeed()`；
- 保留 `magnetTick` 兼容入口（掉落物 + 生物一起）。

### 四、贴图

- 工作区已重绘的 20 张流星锤弯曲长铁链 2D 物品贴图（`flail_rope_layer.png`、`flail_string_only.png`、`flail/*.png`）原样保留并一并提交（**未回滚**）。

### 验证

- `gradle test` 65 用例全绿；`gradle build` 零错误。

**未实机核验**：SPIN 蓄力积热 / 烤矿 / 熔融 / 引雷 / 磁吸是否恢复；SPIN 扫中怪物伤害、击退、词条、扣耐久与冷却；贴墙 SPIN 不扣耐久；磁吸手感（漏吸 / 乱飞 / 聚拢）。
## 1.2.3.36 —— 锁链连接渲染形态 + 流星锤拴绳/配方/掉落物改铁链（2026-12-16）

### 一、新增可复用 3D 锁链连接渲染器 `ChainLinkRenderer`

- 新文件 `client/ChainLinkRenderer.java`：公开静态 `submit(PoseStack, SubmitNodeCollector, EntityRenderState.LeashState)` —— 与 `collector.submitLeash` 完全互换的入口；
- 用原版铁链贴图 `minecraft:textures/block/iron_chain.png`（`IRON_CHAIN_TEXTURE`），`RenderTypes.entityCutout` + `submitCustomGeometry` 手写几何；
- **悬链线**（与 `LeashFeatureRenderer` 同款的 baseY 公式，另加克制的 `extraSag = min(0.25, len*0.04)*4*t*(1-t)`，`|dy|` 小时的松弛不会塌成直线），`steps = clamp(ceil(len*4), 16, 48)`；
- **平行标架传输**（uAxis 沿曲线去掉切向分量再归一化，退化回退参考轴）—— 十字交叉双平面平滑衔接，不突然翻转 180°；
- **十字截面**：`HALF_WIDTH = 1.5/16`（总宽 3 像素 = 0.1875 格，与 `template_chain.json` 一致）；平面 A u∈[0,3/16]，平面 B u∈[3/16,6/16]；每面正反双面提交；
- **弧长比例 V + 跨 1.0 自动拆段**：每 1.0 格弧长走完 16px 纵向周期，长距离也绝不拉伸；光照沿 t 用 `LightCoordsUtil.pack(Mth.lerp(...))` 在两端采样之间插值（与原版一致）。

### 二、`FlailHeadRenderer` 改走锁链连接

- `collector.submitLeash(poseStack, flailState.flailLeash)` → `ChainLinkRenderer.submit(poseStack, collector, flailState.flailLeash)`；
- `extractRenderState` 里的端点插值、`slack = !isRopeTaut()`、两端方块光 / 天空光采样一律不动；注释同步。

### 三、流星锤配方与掉落物：线 → 原版铁链（`Items.IRON_CHAIN`）

- `FlailRecipe.java`：`Items.STRING` 校验 → `Items.IRON_CHAIN`；`stringOrNull` / `string` / `stringSlot` → `chainOrNull` / `chain` / `chainSlot`，注释同步（对角 2×2：满耐久球 + 1 个铁链）；
- `RotationCraftJeiPlugin.java`：`stringDisplay()` → `chainDisplay()`，`Items.STRING` → `Items.IRON_CHAIN`；
- `FlailItem.java`：耐久耗尽爆掉 → 掉 `Items.IRON_CHAIN`（不再掉线）；
- `FlailHeadEntity.java`：锤头破碎掉落 → `Items.IRON_CHAIN`（`string` 变量 → `chain`），`BallShatterDrops.roll` 额外抽原料保留不变；
- 全仓复查 `Items.STRING` 无残留。

### 验证

- `gradle test` 65 用例全绿；`gradle build` 零错误。

**未实机核验**：锁链观感与任意视角、第一/第三人称及蓄力/飞行/落定/拉回、掉落铁链、JEI 显示。
## 1.2.3.35 —— 附魔【极速】直接作用于弩的全部弹射物（2026-12-16）

### 一、`CrossbowItemMixin` 统一乘入弩发射初速

- 引入 `@ModifyVariable`；新增 `PENDING_SWIFTNESS`（`ThreadLocal<Float>`，初始 1.0F）；
- `rotationcraft$beginShootingRound`（`@Inject performShooting HEAD`）里读 `ModEnchantments.swiftnessLevel(level, weapon)` 并 `PENDING_SWIFTNESS.set(swiftnessMultiplier(...))`；
- `rotationcraft$endShootingRound`（`@Inject performShooting RETURN`）里 `PENDING_SWIFTNESS.remove()`；
- 新增 `@ModifyVariable(method = "shootProjectile(LivingEntity;Projectile;IFFFLivingEntity;)V", at = @At("HEAD"), argsOnly = true, ordinal = 0, require = 0)` 方法 `rotationcraft$applySwiftnessVelocity(float velocity)` —— 把倍率乘到 `shootProjectile` 的第 1 个 float 参数（= `Projectile.shoot` 的 velocity）上。

调用链已用 javap -c 核实：`CrossbowItem.performShooting` → `ProjectileWeaponItem.shoot` → `CrossbowItem.shootProjectile`（字节码 `fload 4` 即 velocity）。

效果：箭 / 光灵箭 / 药箭、烟花火箭、雪球、末影珍珠、本模组球与组合球、多重射击附属弹、其他模组兼容弩弹射物、怪物持弩——**全部**吃到【极速】倍率（5 级 +70%）。

### 二、`BallAmmo.createProjectile` 删除【极速】重复乘法

- 保留【强弩】的 `launchMultiplier` 与 `ball.setLaunchMultiplier(multiplier)`；
- 删掉 `multiplier *= ModEnchantments.swiftnessMultiplier(ModEnchantments.swiftnessLevel(level, weapon));` 两行；
- 总倍率仍为 `velocity * swiftnessMultiplier * strongCrossbowMultiplier`（球在 `BallPhysicsCore.shoot` 时再乘 launchMultiplier），**无双倍叠乘**，【强弩】+【极速】同时附魔仍照常相乘。

### 三、注释同步

- `ModEnchantments.swiftnessMultiplier` 注释补注「2026-12-16 起由 CrossbowItemMixin 在 shootProjectile 统一乘到弩的所有弹射物初速上」；
- 全工程 `swiftnessMultiplier` 调用点复核：仅剩 `CrossbowItemMixin`。

### 验证

- `gradle test` 65 用例全绿；`gradle build` 零错误；javap 已核实 `performShooting → shoot → shootProjectile` 调用链与 `fload 4` = velocity；
- 启动日志无 `CrossbowItemMixin` 注入失败/跳过警告。

**未实机核验**：极速 V 弩射箭矢 / 烟花 / 雪球 / 末影珍珠 / 球是否更快、无附魔弩不受影响、【强弩】+【极速】叠加。
## 1.2.3.34 —— 物品栏 / 收纳袋拖拽卡顿性能优化（2026-12-16）

### 一、`BallClusterSpecialRenderer` 修复 `GuiItemAtlas` 缓存击穿

- 新增不可变值语义 `RenderKey(Identifier texture, int chargeStep)` 作为 `SpecialModelRenderer` 泛型参数；
- `extractArgument(ItemStack)` 不再返回 `ItemStack` 副本（无 `equals/hashCode`），改为返回 `RenderKey`（只读查询，不 `copy()`）；
- `chargeStep` 量化 0..20（`(charge<=0)?0:max(1,min(20,round(charge*20)))`）—— 所有 GUI 槽位（不蓄力）恒为 0，同类球堆共享同一个 `GuiItemAtlas` 缓存槽位；
- `submit(RenderKey, ...)` 用 `key.texture()` + `chargeStep/20F`，保留原有中心缩放 `1 + 0.35*charge`；
- 纹理缓存淘汰/清空时联动 `ComboChargeBallRenderer.invalidateSideFaceCache` / `clearSideFaceCache`。

### 二、`ComboChargeBallRenderer` 修复 `GuiItemAtlas` 缓存击穿 + 侧壁网格预烘焙缓存

- 新增 `ComboSlots(int s0,s1,s2,s3)` record（含 `get(int)`）替代 `int[]`（数组无值语义）作为 `SpecialModelRenderer` 泛型参数；`extractArgument` / `submit` / `composedTexture` / `composedPixels` / `bake` 全部改用 ComboSlots + `cacheKey(ComboSlots)`；
- 新增 `SideQuad` record + `SIDE_QUAD_CACHE`（ConcurrentHashMap<Identifier, SideQuad[]>）与 `invalidateSideFaceCache(@Nullable Identifier)` / `clearSideFaceCache()`；
- `drawSideFaces` 重写：首次烘焙一次（只在那时扫 `NativeImage` 找外露侧壁）→ 之后渲染热路径 **0 次 `NativeImage.getPixel()`**；**删除原逐像素的 `quadXY` 正背提交**（与外层 `drawQuad` 重复且斜切，白白贡献 ~2200 废顶点）；
- COMPOSED LRU 淘汰旧纹理 / `clearCache()` 同时清侧壁缓存。

### 三、`BallClusterContents` / `BallPouchContents` 值语义 `equals` / `hashCode`

- 按原版 `ItemContainerContents` 的做法：用 `ItemStack.matches` / `listMatches` 与 `hashItemAndComponents` / `hashStackList` 重写值语义；
- 解决 record 默认逐字段比较（ItemStack 无 equals）导致 `ItemStack.matches()` 假不等、冗余槽位同步的拖拽卡顿源；
- `withAdded` 失败返回 `this` 的引用语义不变（3 处 `== existing` 判断仍成立）。

### 验证

- `gradle test` 65 用例全绿；`gradle build` 零错误（`ItemStack.listMatches` 出现 deprecated 警告，任务指定用法）。

**未实机核验**：物品栏 / 收纳袋拖拽流畅度、球堆 / 组合球弩贴图与侧壁、资源包重载。
## 1.2.3.33 —— 磁引手环与收纳袋兼容修复 + 清理悬空误判（2026-12-16）

### 一、`BallReturnHelper`：删背包球堆提前截胡 + 到达判定优化

- `deliverToOwner` 里删掉 `if (owner instanceof Player ownerP && BallClusterItem.mergeIntoExisting(ownerP, stack)) { ball.discard(); return; }` 截胡块 —— 根因：`deliverReturned0` 内部本来就先塞收纳袋再考虑背包球堆，提前 `mergeIntoExisting` 让背包里只要有一个同档球堆，磁引手环/空气动力球吸回来的球就会跳过副手收纳袋直接进背包；
- **到达判定放宽**（主动 `tickActiveMagneticPull` 与被动 `homingToOwner0` 同步）：
  `toPuller.length() <= RETURN_ARRIVE_DISTANCE || puller.getBoundingBox().inflate(0.85D).contains(ball.position())` —— 原来只看球到眼睛（+1.62）的斜距，脚边 1 格的球斜距 1.90 > 1.8 会在 0.1× 主动吸引下慢爬半天；
- 主动吸引瞄准点从眼睛下移到**玩家躯干偏上**（`getBoundingBox().getCenter().add(0, 0.25, 0)`）。

### 二、`BallPouchHelper.deliverReturned0`：回归入袋优先装备位

- 不再按 `allPouchStacks` 的「背包 0..35 在前、副手在后」顺序塞球；
- 改为 `pouchInHand`（主手/副手）→ `equippedPouchStacks`（副手/暂存/饰品栏）→ 背包其余收纳袋（用 `containsSameStack` 引用去重跳过已试过的）；
- 效果：副手拿收纳袋 + 主手磁引手环吸球时，背包里有其他备用袋也不截胡；`Delivery.INVENTORY_TRANSIT_FULL` 口径不变。

### 三、收纳袋自动捡球间隔 + 悬空停滞误判

1. `misc.pouchCollectIntervalTicks` 默认值 `10` → **`2`**（0.1 秒，范围仍 1..2000）；注释同步为「默认 2 = 0.1 秒」—— 消除体感上「收纳袋捡球有内置 CD」的顿挫，同时保留节流；`ConfigSanityTest` 无该断言（已查）。
2. `BallPhysicsCore.tickNoGravityStall()` 的 `hovering` 条件加 `&& !this.isActiveMagneticPulling()` —— 0.1× 主动吸引起步速度 `0.045 < 0.05` 不再被误判为悬空停滞而强解无重力。

### 附：启动脚本 `_tools/start-mc-26-3.bat`

`timeout /t 5 >nul` → **`timeout /t 5 /nobreak >nul`**，并追加 `exit /b` 保证批处理立即退出 —— 修「MC 退出后窗口提示 5 秒后关闭却卡在那」。

### 验证

- `gradle test` 65 用例全绿；`gradle build` 零错误；
- 启动脚本已改为 `/nobreak` + `exit /b`（下轮测试会同时结束残留 cmd 窗口）。

**未实机核验**：副手收纳袋 + 磁引手环吸球是否全部优先进袋、脚边 1~2 格的球是否瞬间入袋、走近多颗球是否连贯收入、关闭「拾取入袋」开关后回归球是否仍优先入袋。
## 1.2.3.32 —— 收纳袋供弹装备位收紧（2026-12-16）

**核心口径**：收纳袋只有在**供弹装备位** —— **副手**、**Curios 饰品栏**、以及主手拉弩装填瞬间被临时暂存到隐藏槽（`POUCH_STASH`）的那只副手袋子 —— 才能开弹药轮盘、给弩供弹、显示弹药 HUD 格。放在普通背包 / 快捷栏 / 主手里的收纳袋**不算装备态**。

> 回收 / 拾取入袋、右键打开袋子菜单、一键整理球堆仍然照常对背包里的收纳袋生效。

### 一、`BallPouchHelper` 新增两个口径方法

- 保留原 `allPouchStacks(Player)` 不变（回收 / 菜单 `stillValid` / 一键整理用）；
- 新增 `public static List<ItemStack> equippedPouchStacks(Player player)`：只收集 副手 + `stashedPouches`（去重）+ Curios（去重），**不扫描背包 0..35**；
- 新增 `public static boolean hasEquippedPouch(Player player)`：`player != null && !equippedPouchStacks(player).isEmpty()`。

### 二、轮盘入口与服务端选弹校验

- `BallPouchKeys.tickRadialMenu`：长按 R 达标后先查 `hasEquippedPouch`，不满足则 `radialOpened = true; return;`（本轮不再重复尝试、松手重置）；顶部注释改为「仅副手或饰品栏装备收纳袋时可展开」；诊断日志计数改为装备位袋子数；
- `RadialMenuScreen.tick()`：防滞留 —— `player == null || !hasEquippedPouch(player)` 时立即 `onClose()`；
- `SelectAmmoPayload.handle`：空 ammo 仍放行（清空 + 收回副手球）；选具体弹药前服务端兜底 `if (!hasEquippedPouch(player)) return;`。

### 三、弹药统计 / 自动供弹 / 换旧球全部切到 `equippedPouchStacks`

- `BallAmmoSelection.inventory` 与 `countOf`；
- `BallAmmoAutoLoader.onPlayerTick`：`equippedPouches` 为空时 return，并把 `SELECTED_AMMO_COUNT` 清零（防 HUD 残留）；抽球循环遍历 `equippedPouches`；`borrowFromPouch` 候补名单改 `equippedPouchStacks`；`recallOffhandBall` 改 `if (!hasEquippedPouch(player)) return;`（脱袋后不再擅自收走副手球）；`diagnose` 计数同步；
- `BallAmmo.swapOffhandForOlderInPouch`、`BallPouchItem.lowestToughnessInPouches` 同口径。

### 四、`BallPouchHud` 立刻隐藏 + 装填不闪烁

新增 `wasEquippedForHud` 静态字段：`render` 中在 `ammo` 之后计算 `hasEquipped` 与 `chargingWithBorrowed`（上一帧装备着 && 正在用主手物品 && 副手是球/球堆 —— 覆盖拉弩装填那 ~1 秒副手被借出的球占着、`POUCH_STASH` 又不向客户端同步的窗口）；两者皆否时 `wasEquippedForHud = false; return;`（立刻隐藏），否则保持显示。

### 验证

- `gradle test` 65 用例全绿；`gradle build` 零错误。

**未实机核验**：未装 Curios 时背包/快捷栏/主手袋子长按 R 打不开轮盘、HUD 消失、停供弹；副手/饰品栏正常；移回背包立即失效；装填瞬间 HUD 不闪。
## 1.2.3.31 —— 收纳袋拨动开关修复与精简（2026-12-16）

### 一、修复左键点不动（MC 26.3 鼠标键编号）

- `mouseClicked` 的判据 `local.button() == 0` → **`InputConstants.MOUSE_BUTTON_LEFT`**（26.3 里该常量 = **1**，原版 `isValidClickButton` 也判 1）——
  写死 0 导致左键永远点不到开关。

### 二、开关缩到约 1 个物品格大小（18 × 10）并去掉上下文字

- 布局常量：`SWITCH_W 28 → 18`、`SWITCH_H 14 → 10`、`SWITCH_Y_OFFSET 34 → 35`，`SWITCH_CENTER_X` 251 不变（`SWITCH_X = 242`）、新增 `SWITCH_HIT_PAD = 2`（热区 22×14）；
  删掉 `SWITCH_TITLE_Y_OFFSET` / `SWITCH_STATE_Y_OFFSET` / `SWITCH_HIT_LEFT` / `SWITCH_HIT_RIGHT` / `SWITCH_HIT_TOP_OFFSET` / `SWITCH_HIT_BOTTOM_OFFSET` / `SWITCH_ON_TEXT_COLOR`；
- `isInsidePickupSwitch` 按 18×10 外扩 2px 热区重写；
- `drawPickupPrioritySwitch` 重写：**只画 18×10 原版风格拨动开关**（外框 373737/FFFFFF/8B8B8B；轨道开绿 `68A35A/5B8F4E`、关灰 `888888/7B7B7B`、顶部 1px 凹影；滑块 8×8 开右 `sx+9` 关左 `sx+1`、`E4E4E4/D6D6D6` 底 + 白高光 + 555555 阴影 + B4B4B4 竖向纹理），不再绘制上下文字。

### 三、Tooltip 精简为一行

- `extractTooltip` 删 `descLine` / `noteLine` 与 `import java.util.List`，只保留 `titleLine`（开启绿字 / 关闭灰字），改用 `setTooltipForNextFrame(font, titleLine, mouseX, mouseY)`。

### 四、清理语言条目

- zh/en 各删 5 个不再使用的 key：`gui.rotation_craft.pouch.pickup_priority` / `pickup_on` / `pickup_off`、`tooltip.rotation_craft.pouch.pickup_desc` / `pickup_note`；保留 `pickup_title_on` / `pickup_title_off`（各剩 262 键）。

### 验证

- `gradle test` 65 用例全绿；`gradle build` 零错误；
- 语言 JSON 合法。

**未实机核验**：左键点开关是否响应、开关观感、tooltip 一行显示、关闭后右键拾取优先进背包。
## 1.2.3.29 —— 收纳袋界面自然化精修（2026-12-15）

**布局一个像素都没动** —— 界面宽 284（15 列袋子 + 居中 9 列玩家背包）、总高度、两段标题结构与所有槽位坐标保持不变。只修拼贴穿帮 + 打磨视觉。

### 一、底图 ball_pouch.png 重制（284 × 221 → 284 × 238）

- **顶边缺框**：y=0..3 的中间平灰区改成延展原版顶边框像素（`src.getRGB(8, y)`）—— 黑色外描边 + 白色内高光贯通左右圆角；
- **底边断框**：玩家区最后 4 行两侧留白改成延展原版底边框像素（`src.getRGB(8, SRC_PLAYER_V + y)`）—— 底部阴影 + 黑底线从左下圆角连到右下圆角；
- **新增中段分隔标题条**（v=221..237，17 高）：左右 4px 取原版槽位区的竖直直边框，彻底消除腰部圆角豁口；末行拷贝顶部第 1 行槽位顶边，与中转区首行槽位严丝合缝；
- 生成器 `GenPouchTexture.java` 同步更新。

### 二、BallPouchMenu

- `PLAYER_INSET` 改 `public static final`（供 Screen 复用，不重复硬编码）；
- 所有槽位坐标、guiWidth/guiHeight、交互逻辑一个字节都没动。

### 三、BallPouchScreen

- `TEX_H = 238`、新增 `SECTION_TITLE_V = 221`、删 `TEXTURE_SIZE`；
- `drawTitleBar` 改名 `drawTopTitleBar`（v=0，顶部备用区）；新增 `drawSectionTitleBar`（v=221，中转区）—— 替换第二次 `drawTitleBar` 调用；
- 构造器设 `inventoryLabelX = TITLE_INSET_X + PLAYER_INSET`（= 62）—— 「物品栏」标签左缘与居中后的玩家背包第一格严丝合缝；
- 「中转区」文字从 `extractBackground` 挪到 `extractLabels`；同时新增**格数占用计数**（`ammoUsed/ammoTotal`、`transitUsed/transitTotal`），画在两条标题栏右侧：未满柔和深灰 `0xFF6E6E6E`、满格低饱和暗砖红 `0xFF8B3A3A`，无阴影；
- 未解锁格子的纯平银灰硬盖 → **原版风格低对比浅凹槽**：顶/左 `0xFFB0B0B0`、底/右 `0xFFD4D4D4`、内部 16×16 `0xFFBEBEBE`；
- 新增当前打开的收纳袋所在槽位极淡锁定提示（`0x28000000`，仅引用相等才画，不用 isSameItem 误伤）。

### 验证

- `gradle test` 全绿（65 用例）；`gradle build` 零错误；
- 贴图尺寸实测 284×238，像素抽样确认顶/底/中段边框连续。

**未实机核验**：实机观感（各等级末行交界、计数实时刷新、窗口缩小时不崩）。
## 1.2.3.28 —— 副手收纳袋自动捡球 + 收纳袋交互安全 + 满耐久球回归不堆叠修复（2026-12-15）

### 一、副手收纳袋自动捡球 & 加固过滤

- `BallPouchCurios` 新增 **`PlayerTickEvent.Post` 服务端监听**：副手拿着收纳袋时调 `autoCollect(player, offhand)` —— **不依赖 Curios**，没装 Curios 时副手袋子也能自动捡球；
- `autoCollect` 过滤补上：**多重射击附属弹**（`isMultishotSide`）、**粘附激活中**（`isStickActive`）、**正在自动回归**（`isHomingBack`）、**正被磁引手环主动吸引**（`isActiveMagneticPulling`）；
- 仅当确实**收进至少一颗球**后才调 `BallPouchHelper.syncPouchToClient(player)`（空扫不发同步包）；
- 删死代码：`hasWornBall`、`COLLECT_RADIUS`、`COLLECT_INTERVAL_TICKS`（已全局 grep 确认无外部引用）。

### 二、收纳袋交互安全与同步

- `BallPouchMenu.clicked`：拦截 `ContainerInput.SWAP && button == 40`（F 键换副手）—— 打开收纳袋菜单时按 F 可能把袋子本身换走，造成槽位错乱 / 复制风险；
- `BallPouchMenu.stillValid` 与 `BallPouchContainer.stillValid`：**服务端改用严格对象引用比对**（`stack == this.pouch`），丢掉袋子后不能再靠另一只同级袋子隔空读写；**仅客户端**保留 `ItemStack.isSameItem` 兜底（客户端那份是同步重建对象，引用不可能相同）；
- `BallPouchHelper.findPouch`：补查副手（`Inventory` 的 0..35 不含副手槽）；
- `BallPouchHelper.giveToPlayer`：球成功塞入收纳袋（弹药段 / 中转段）后调 `syncPouchToClient(player)`。

### 三、修复满耐久球回归 / 拾取后不堆叠

- **`BallItem.applyToughness`**：`if (max > 0 && value >= max)` → **`if (max <= 0 || value >= max)`** ——
  原条件对永久坚固球（`-1`）和不坚固球（`0`：末影珍珠 / 蜜饯球 / 符箓球 / 雪球系等）恒为 false，
  导致它们回收时被错误写入 `TOUGHNESS_LEFT = 0`：既无法 `isSameItemSameComponents` 堆叠，又被 `BallPouchItem.isPristine()` 误判为受损球；
- **`BallPouchHelper.deliverReturned0`**：往背包放散球**之前**，非球堆壳（`!BallClusterItem.isCluster`）且可堆叠（`getMaxStackSize() > 1`）的球先遍历 0..35 按 `isSameItemSameComponents` 合并（`grow/shrink`），合并完直接返回成功；
- **`BallPouchHelper.giveToPlayer`**：同样先合并 —— **快捷栏 0..8 优先、再背包 9..35**，完全合并立即返回，有余量再找空格；
- 受损球仍按原逻辑处理（进转运区 / 球堆壳），行为不变。

### 验证

- `gradle test` **65 个用例全绿**；`gradle build` 零错误；
- 未新增单测：`BallItem`/`BallPouchHelper` 的静态方法类初始化要 MC Bootstrap，纯单测调不了（同 `Item.<clinit>` 那套限制）。

**未实机核验**：副手收纳袋自动捡球、F 键拦截、满耐久球回归后自动并堆。
## 1.2.3.27 —— 【磁引手环】耐久 500→800、扣费间隔 20 刻→100 刻并接入配置（2026-12-15）

### 一、耐久 500 → 800

`ModItems.MAGNETIC_BRACELET` 的 `.durability(500)` 改为 **`.durability(800)`**（`.enchantable(14)` 不变）。

### 二、扣费间隔 20 刻（1 秒）→ 100 刻（5 秒），并接进配置

新增配置项 `misc.magneticBraceletDrainIntervalTicks`（默认 **100**，范围 1..20000）：

```
磁引手环吸引球时，每颗球每消耗 1 点耐久的时间间隔（刻，默认 100 = 5 秒；每次吸引第 1 刻立刻扣首点）
```

- `MagneticBraceletDrain.INTERVAL_TICKS` 20 → **100**；
- 新增两参 `shouldDrainAtTick(int pullTick, int intervalTicks)`（`step = Math.max(1, intervalTicks)`，`<=0` 安全兜底）；
  单参版本转发到它，默认口径不变；
- `MagneticBraceletItem.shouldDrainDurabilityAtTick(int)` 改为**读配置后转发**；
- 节奏示例：第 1 刻扣首点，之后每满 100 刻再扣 1 点 ——
  0.1~5.0s 扣 1 点、5.05~10.0s 扣 2 点、10.05~15.0s 扣 3 点。

### 三、同步

- 注释同步：`ModItems` 顶部 `+0.25` → `+0.20` 与 `500` → `800`；`MagneticBraceletItem` 类注释的 500/20 刻示例；
  `BallPhysicsCore` L788 注释「每满 20 刻」→「每满 100 刻」。
- 语言文件与 JEI 信息页**不动**（`jei.rotation_craft.info.magnetic_bracelet` 保持原文）。

### 验证

- `gradle test` **65 个用例全绿**（原 63 + 新增 2 个自定义间隔用例：自定义 10 刻间隔、`interval <= 0` 兜底）；
- `gradle build` 零错误；配置项 **224 → 225**。

**未实机核验**：手环吸球 5 秒才掉第 2 点耐久的体感、800 耐久的实际寿命。
## 1.2.3.26 —— 修主动磁吸被方块阻挡 + 磁引手环描述移入 JEI 信息页（2026-12-15）

### 一、主动磁吸穿墙（补 5 处漏判）

根因：原版 `ThrowableProjectile.tick()` 检测到方块时会无条件把球的位置钉在碰撞表面。
被动回归靠 `homingBack` 在几处做「虚化压设 + 位移回补」，而主动吸引 `isActiveMagneticPulling()` 漏接了这几处。

补上 5 处：

1. `BallPhysicsCore.ballTickPost()` 位移回补：`if (this.homingBack)` → `if (this.homingBack || this.isActiveMagneticPulling())`
2. `BallPhysicsCore.isAffectedByBlocks()`：加 `&& !this.isActiveMagneticPulling()`
3. `BallPhysicsCore.getDefaultGravity()`：加 `|| this.isActiveMagneticPulling()`
4. `BallProjectile.homingPhysicsPre()` / `homingPhysicsPost()`：早退判据 `if (!this.homingBack)` → `if (!this.homingBack && !this.isActiveMagneticPulling())`
5. `BallPhysicsCore.hitTargetOrDeflectSelf()`：加同一豁免 —— 它比 `onHit` **更早**执行，不豁免的话球会被 deflect 回来（清单里没列这处，是同一条穿墙链上的必要一环）

`BallReturnHelper.tickActiveMagneticPull` 里的 `chargeForPhasing` 照常、`stopActivePull` 恢复 `noPhysics = false` 与 `setNoGravity(false)`，无需改动。

### 二、磁引手环描述移入 JEI 信息页

- `MagneticBraceletItem` **删掉 `appendHoverText` 覆写**（连带 `Component` / `Consumer` / `TooltipFlag` / `TooltipDisplay` 四个 import）—— 物品本体不再显示额外说明；
- `compat/RotationCraftJeiPlugin.java` 新增 `registerRecipes(IRecipeRegistration)`，用 JEI 的 `addIngredientInfo(ItemLike, Component...)` 注册**蓝底白感叹号信息页**；所有 JEI 符号仍关在这个类里，没装 JEI 时不受影响；
- 语言 zh/en：删 `tooltip.rotation_craft.magnetic_bracelet.desc` / `.slot`，新增 `jei.rotation_craft.info.magnetic_bracelet`
  （zh「放置在副手或饰品栏中时自动回收球，或按住右键批量回收球。」）。

### 验证

- `gradle test` 全绿（63 用例）；`gradle build` 零错误；
- 语言文件 JSON 合法（各 260 键：261 − 2 + 1）。

**未实机核验**：长按右键时球穿过墙/方块是否顺畅（不撞回、不被 deflect）、JEI 里对着手环按 U 是否出现信息页。
## 1.2.3.25 —— 【磁引手环】耐久 500 + 附魔 + 长按右键主动吸引（2026-12-15）

三块内容：**耐久与附魔**、**被动吸引 0.2 倍并扣耐久**、**长按右键主动吸引半径 32 格（0.1 倍）**。

### 一、基础属性：耐久 500 + 可附魔

- 注册改为 `props.durability(500).enchantable(14)`；
- `data/minecraft/tags/item/enchantable/durability.json` 追加 `rotation_craft:magnetic_bracelet`
  （原版【耐久】与【经验修补】都由这个标签控制，不会串进锋利/效率这类武器工具附魔）；
- 所有扣耐久统一走 `ItemStack.hurtAndBreak` —— 自动享受【耐久】的概率免扣、归零播碎裂音效并销毁。

### 二、被动吸引：回归速度 0.25 → 0.20，并开始扣耐久

- 配置 `misc.magneticBraceletReturnBonus` 默认值改为 **0.20**；
- 扣费节奏（被动 / 主动共用）：**第 1 刻立刻扣首点**（保底至少 1 点，不能白吸），
  之后**每满 20 刻（1 秒）**再扣 1 点。实测序列：0.2 秒扣 1 点、1.0 秒扣 1 点、1.05 秒扣 2 点、2.5 秒扣 3 点；
- 扣的是「生效的那一件」（与 `isWornBy` 同优先级：副手优先，其次 Curios 的 bracelet / hands / ring），
  多件不叠加也不重复扣；
- 手环没了（玩家摘下 / 耐久刚到 0 碎了）→ 收回 `returnSpeedBonus`；球本身不带【忠诚】/【空气动力球】就停止回归自然落地，
  带的话继续按 `baseReturnSpeed` 飞回；
- 交付瞬间若 `braceletPassiveDrainTicks == 0`（球本来就离主人极近、第 1 刻直接进门）→ 补扣首点。

### 三、长按右键主动吸引（半径 32 格，0.1 倍速度）

- 覆写 `use` / `getUseDuration` / `getUseAnimation`（**`ItemUseAnimation.BOW`**，与球类蓄力、流星锤蓄力一致）/ `onUseTick`；
- 扫描半径内的 `BallProjectile`，**排除**：流星锤锤头、死亡的、多重射击附属弹、正在【粘附】的、
  以及「已经在向本玩家以更高速度回归」的（避免把 0.2 倍/1.0 倍拖慢成 0.1 倍，也避免双重扣耐久）；
- 每颗球**各自独立**计时（`refreshActiveMagneticPull` 返回本球本次连续吸引的刻数）——
  吸 3 颗球就是 3 倍消耗；松手 2 刻后标记自动过期；
- 飞行途中：`setSettled(false)` + `noPhysics` + `noGravity`（**没有 0.5 秒落地等待**，长按立刻飘起）、
  方向走 `chooseReturnDirection`、穿墙扣耐久走 `chargeForPhasing`；
- 速度 = `min(RETURN_MAX_SPEED, RETURN_BASE_SPEED + activePullTicks × RETURN_ACCEL) × activePullSpeed`（默认 0.1）；
- 松手 / 玩家下线 / 死亡 / 换维度 / 手里不再是手环 → 立刻恢复重力与碰撞；
- `onHit` 顶部补判 `|| isActiveMagneticPulling()` —— 主动吸引期间同样虚化穿墙，不然一路被墙弹回来；
- 新配置：`misc.magneticBraceletActiveSpeed`（0.10，0~5）、`misc.magneticBraceletActiveRadius`（32.0，1~128）。

### 为可测性做的一处小重构

扣费口径抽到零依赖的 `MagneticBraceletDrain`（`MagneticBraceletItem#shouldDrainDurabilityAtTick` 保留为一行转发）。
原因：`MagneticBraceletItem` 继承 `Item`，**类初始化会触发 `Item.<clinit>` 需要 MC Bootstrap**
（实测 `IllegalArgumentException: Not bootstrapped`，调用点在 `Item.java:116`）—— 纯单测里连静态方法都调不了。

### 验证

- `gradle test` **63 个用例全绿**（原 55 + 新增 8 个 `MagneticBraceletTest`：扣费点、累计、边界）；
- `gradle build` 零错误；
- 配置项 222 → 224。

**未实机核验**：长按右键的手感（拉弓动画、32 格半径、0.1 倍速度）、耐久掉落节奏的实际体感、
以及【耐久】附魔的概率免扣 —— 都要进游戏看。
## 1.2.3.24 —— 紧急热修：【粘附】+【尖啸】每刻无限尖啸（2026-12-09）

### 根因

`shriekDone = true` 原本**只在 `shriekLand()` 里**置位。而【粘附】掷中且被挡住时，
`BallExtraTraits.shriek()` 直接 `return 1` 早退、**不调 `shriekLand()`** ——

于是 `shriekDone` 永远是 false，而 `shriekPathActive() = shriekFired && !shriekDone` **恒为真**：

- 主 tick 每刻都判「尖啸还在生效」⇒ 每刻重算整条几何射线 ⇒ **无限尖啸**；
- `effectiveSpeed()` 一直返回 256 ⇒ 粘附期间**异常增伤**。

### 五处修复（缺一不可）

1. **`ballTickPre()` 里 `shriek()` 返回后无条件置 `this.shriekDone = true;`**
   不论它走的是正常落点 `shriekLand`、还是【粘附】早退 `return 1`、还是无速度早退 `return 0` ——
   几何射线版在一刻内已把整条轨迹算完。`shriek()` 执行期间仍然 `shriekFired == true && shriekDone == false`，
   所以它内部读到的 `effectiveSpeed()` 256 完全生效。
2. **`tick()` 里 `ballTickPre()` 之后加早退**：`if (this.stickActive || this.isRemoved()) return;`
   防止刚吸附成功的那一 tick 还继续跑 `super.tick()` / `ballTickPost()` / `shriekFlightStep()`。
3. **`tryStickAt` 改成接收真实的 `BlockHitResult`**（不再用 `BlockPos.containing(hitPos)` 瞎反推方块外面那格空气）：
   - 吸附生物：先 `ball.setPos(hitPos)` 再 `beginStick` ——
     否则球还留在出手点，`stickEntityOffset` 会被算成十几格，接下来每刻把球吊在半空（「没粘到东西就弹飞」）；
   - 吸附方块：直接用射线给出的精确 `BlockHitResult`（保住真实 `getBlockPos()` 与 `getDirection()`），
     成功后 `ball.setPos(stickAnchorPos)` 贴到表面锚点上。
4. **堵住二次尖啸**：`onHit()` 与 `FlailHeadEntity` 的判据都补上 `&& !shriekDone` ——
   否则尖啸结算完之后，球在后续反弹 / 粘附脱离落地 / 被外力推撞墙时还会再触发一次。
5. **`detachFromStick()` 双保险**：脱离时若 `shriekFired` 则置 `shriekDone = true` 且 `shriekWaveFrames = 0`。

### 为可测性做的一处小重构

判定口径抽到新类 `ShriekState`（零 MC 依赖）。原因：`BallPhysicsCore` 继承 `Entity`
（间接继承 `AttachmentHolder`），**类初始化就要 FML Loader** —— 纯单测里连静态方法都调不了
（实测 `IllegalStateException: There is no current FML Loader`）。抽出来之后这个口径就能被 `gradle test` 钉死。

### 验证

- `gradle test` **55 个用例全绿**（原 50 + 新增 5 个回归用例，覆盖真值表四格 + 「置位后 100 刻不再生效」）；
- `gradle build` 零错误。

**未实机核验**：带【粘附】+【尖啸】的球扔出去是否真的只炸一次、粘附期间伤害是否回到正常值 —— 必须进游戏看。
## 1.2.3.23 —— 【透镜】补齐「露天」遮挡判定（2026-12-20）

原来【透镜】只看「白天 + 晴天」，于是**地洞里、屋里、树荫下**的钻石球照样在烤方块 ——
可透镜是「聚焦阳光」，被遮住了就什么也聚不到。现在补上第四个条件：**露天**。

### 口径 A：只有「完整且不透光」的方块才算遮挡

判据三条同时成立才算挡住：

```
!state.isAir()
&& state.isCollisionShapeFullBlock(level, cursor)
&& !state.propagatesSkylightDown()
```

于是：

- **挡得住**：石头 / 木板 / 泥土 / 遮光玻璃 / 任意完整不透明方块
- **挡不住**：玻璃 / 染色玻璃 / 栏杆 / 台阶 / 栅栏 / 树叶（透光或碰撞箱不完整）

### 两个实现细节

**从 `center.getY()` 往上扫** —— 落地静止的球脚底正好在「地表方块 y + 1」那格空气里，
从球心那格起扫既不会把它**踩着的**方块误当成遮挡，也能正确处理「球陷进实心方块里」的异常位置。

**零开销短路** —— `WORLD_SURFACE` 高度图返回「最高非空气方块的 y + 1」。
球一旦飞在地表之上，`center.getY() >= topY` 立刻成立，直接返回 true，**一个循环都不进**。
只有贴地或被埋住时才真的逐格扫。

### 验证

- `gradle test` 50 用例全绿；`gradle build` 零错误；
- 【透镜】的 tooltip 描述同步为「白天、晴天且露天时」（zh/en 各 261 键）。

**未实机核验**：洞里 / 屋里 / 玻璃屋顶下的钻石球是否真的不再加热、露天的是否照常加热 —— 需要进游戏看。
## 1.2.3.22 —— 【电击x】索敌半径 3.5 → 10 格（2026-12-20）

【电击x】弹射闪电链的索敌半径默认值从 **3.5 格** 调到 **10 格**
（配置键 `traits.shock.chainRadius`，范围仍是 `0.5 ~ 64`，想更近更远直接改配置）。

**为什么**：3.5 格在实际打怪里大概只够弹到「紧挨着的下一个目标」，
怪一散开链就断了；10 格才能把一小群怪串起来。

其余规则一字未动：每跳仍是上一跳造成伤害 × `damageDecay`（默认 0.5）、
两档优先级、首跳不消耗次数、绕无敌帧 —— 全部照旧。

**验证**：`gradle test` 50 用例全绿（半径断言已同步为 10.0）、`gradle build` 零错误。
## 1.2.3.21 —— 【电击】重构为数值类特性【电击x】+ 弹射闪电链（2026-12-20）

### 一、【电击】从「布尔概率」改成「数值类特性」

原来它是个**布尔概率掷骰**词条（每趟掷一次，中不中看运气），现在对齐
【智慧N】【穿透N】【破坏王N】，变成**数值类特性**【电击N】：

- `BallProfile.shockDamage`(boolean) → `shock`(int)，新增 `NOT_SHOCK = 0` 与 `hasShock()`；
- `withShockDamage(boolean)` → `withShock(int)`（内部 `Math.max(0, value)`）；
- **移出概率体系**：`BallChanceTrait` 的 `SHOCK` 常量与 `PER_THROW` 注册已删
  （其余词条位号未动），`BallPhysicsCore.TRAIT_SHOCK` 与 `hasTrait` 的 `case` 一并删除；
- `damageFromOwner()` 从「先掷骰再判」改成直接读 `hasShock()`，仍排在【穿甲】之后；
- 雪球-铜粒现在是 **【电击2】**。

**组合球 / 滚雪球按标准「数值类特性」接入**：`BallFragments.Fragment.shock` 改 `double`
（切开均分、保留小数、合成 ≥1 份激活后相加取整），`BallSnowballHelper` 的跳过判断与合并规则同步。

### 二、弹射闪电链（新类 `BallShockChain`）

【电击2】= **直接命中 1 下 + 最多再弹射 2 次**（首跳不消耗次数）。

| 规则 | 值 |
|---|---|
| 索敌半径 | `traits.shock.chainRadius`，默认 **3.5** 格（按碰撞箱真实距离判球体） |
| 每跳衰减 | 上一跳**造成伤害** × `traits.shock.damageDecay`，默认 **0.5** |
| 终止条件 | 伤害 ≤ 1e-4，或半径内无合法候选 |

**两档优先级选目标**：优先打「本链还没打过」的（取最近）；只有当这类一个都没有时，
才降级打「打过但比当前目标远」的 —— 所以 `A→B→A` 那种回弹允许，但**绝不会**在两个目标间反复横跳。

**排除项**：当前目标自身、掷出者、创造模式玩家、死亡/旁观、超半径；带【善良】时还避开同阵营。

**绕无敌帧**：伤害每跳减半，弹回刚被打过的目标时原版 `hurtServer` 会被 `invulnerableTime` 吞掉。
结算前暂存并清零、失败时还原（与 `DripstoneShard` 同一套写法）。

**触发点两处**：`onHitEntity` 直接命中结算后、`BallStickHelper.stickStrikeInner` 粘附判定后。
撞方块**绝不**触发；被狗拦截 / 被【善良】弹开早退时也不触发。

### 三、半直径闪电视觉实体 `shock_arc`

**不用原版 `LightningBolt`**：它只能垂直下落、直径固定，还会放火 / 变高压苦力怕 / 烧掉落物。

`ShockArcEntity` 是纯视觉实体（`noPhysics`、不可选、不写盘、`hurtServer` 返回 false）：
实体位置 = 起点，同步相对终点偏移与随机种子，寿命 **6 刻**、每 2 刻换种子。

渲染走 `RenderTypes.lightning()`（与原版闪电**完全同一条通道**），但两处不同：
主轴沿「起点 → 终点」连线（自建正交基），**半宽精确取原版一半**
（`0.05 + layer × 0.10` vs 原版 `0.1 + layer × 0.2`），颜色沿用 `(0.45, 0.45, 0.5, 0.3)`。

⚠️ **26.3 的渲染 API 有两处与旧版不同**（这次查证后才写对）：
`submitCustomGeometry` 在父接口 `OrderedSubmitNodeCollector` 上而不是 `SubmitNodeCollector`；
`RenderTypes` 已搬到新包 `net.minecraft.client.renderer.rendertype`。
顶点写法是 `addVertex(Matrix4fc, x, y, z)` + `setColor(r,g,b,a)`。

### 四、文案

- 【电击】entry 改成带参数：「造成闪电伤害，命中后额外弹射衰减闪电链 %1$s 次。」
- 顺手拆开【引雷】两条：entry 收「热量值满后，释放雷电。」、desc 收「左零右火，雷公助我！」
- 新增 `entity.rotation_craft.shock_arc`（中文「电击闪电链」）

### 五、验证

- `gradle test` **50 个用例全绿**（原 35 + 新增 15：衰减序列、两档优先级、切球与合成取整）；
- `gradle build` 零错误；
- 配置项 **220 → 222**（加 `chainRadius` / `damageDecay`）。

**未实机核验**：闪电链的实际观感（弧线粗细、抖动、连接是否清晰）、
【电击2】的弹射距离与手感、以及电弧在夜间的亮度 —— 这些只能进游戏看。
## 1.2.3.20 —— 核心瘦身（BallPhysicsCore 拆 6 个 Helper）+ JUnit 5 纯数学质检（2026-12-20）

**纯结构整理 + 补测试，零玩法改动**：机制、数值、配方、NBT 键名、`EntityDataAccessor`、
客户端渲染、语言文件**一律未动**。

### 一、`BallPhysicsCore` 拆分（5898 → 4761 行）

6 块边界清晰的子系统搬到同包 `com.mcmodworkspace.rotationcraft.entity` 的独立 `final` 工具类：

| Helper | 行数 | 搬了什么 |
|---|---|---|
| `BallBreakerHelper` | 144 | `breakerHit` + `aimAheadOfMotion` + 两个扫描常量 |
| `BallStickHelper` | 366 | 【粘附】11 个方法 + 判定/脱离/强制词条链 |
| `BallSnowballHelper` | 156 | 子球显示、伤害叠加、词条合并与互斥裁剪 |
| `BallWisdomHelper` | 418 | 【智慧】12 个方法（索敌 / 锁定 / 三档优先级 / 发光特待） |
| `BallHeatHelper` | 414 | 【感应 / 热量 / 磁吸】8 个方法 |
| `BallReturnHelper` | 402 | 【回归】6 个方法（含 10 刻落地缓冲、穿墙记账、交付） |

合计搬出 **1900 行**；`BallPhysicsCore` 净减 **1137 行**（差额是保留的方法签名与委托桩）。

**改造方式**：需要跨类读写的字段与辅助方法放开成 **package-private**（没有盲目扩大成 `public`），
`BallPhysicsCore` 里原方法**保留同名同签名**、方法体换成一行委托。**原有注释（含日期与踩坑说明）随代码一并迁走，没有删。**

**覆写契约完好**（已程序化核验）：`FlailHeadEntity` 覆写的
`homingToOwner0` / `deliverToOwner` / `consumeDurability` / `burst` / `shriekAllowed` /
`effectiveSpeed` / `onHitEntity` / `onHit` / `tick` / `setItem` **全部保留**，
且 `BallPhysicsCore` 中 `protected boolean homingToOwner()` /
`protected boolean homingToOwner0()` /
`protected void deliverToOwner(ServerLevel, LivingEntity)` 三个签名原样未变。

⚠️ **一个必须记住的细节**：`homingToOwner0` 里「到家了」那句调的是
`ball.deliverToOwner(level, living)` —— **必须是实例调用**，
因为 `FlailHeadEntity` 覆写了它。写成静态调用会绕过覆写、把流星锤的交付流程整个丢掉。

### 二、JUnit 5 纯数学质检（`gradle test`，35 个用例）

`src/test/java` 下 6 个类：`TestConfigBootstrap` + `ConfigSanityTest` /
`BallShatterDropsTest` / `BallDamageAndChargeTest` / `RepeaterCrossbowDpsTest` / `BallBreakerTierTest`。

同时把 `BallShatterDrops.rollCount` 里算五档概率的纯数学段提成
package-private 的 `static double[] probabilitiesFor(double)`，让测试能零随机误差验证
「概率和恒为 1」「期望精确等于 `min(e, 1.95)`」「严格阶梯 `P(0) > P(2) > P(1) > P(3) >= P(4)`」。

#### 打通 `gradle test` 踩的四个坑（都记在这里，别再踩）

1. **JUnit jar 从 `maven.neoforged.net` 拉会 TLS 握手失败**
   （`Remote host terminated the handshake`）。`mavenCentral()` 移到最前 + `content` 过滤都没用 ——
   `init.gradle` 注入的 neoforged 仓库排在项目仓库之前，约束不到它。
   **改用本地 jar**：`.shared/compat-jars/junit/` 下 7 个 jar + `files()` 依赖，零仓库解析。

2. **`testCompileClasspath` 看不到 MC**：`main.compileClasspath` 有 88 个条目（含
   `minecraft-patched-26.3.0.119.jar`），`sourceSets.test.compileClasspath` 只有 9 个。
   `testImplementation <Configuration>` 被 Gradle 8+ 禁止，`extendsFrom compileOnly` 也拿不到
   （ModDevGradle 用自家 configuration 暴露 MC）。正确做法是 **SourceSet 层叠加**：
   ```groovy
   sourceSets.test.compileClasspath += sourceSets.main.compileClasspath
   sourceSets.test.runtimeClasspath += sourceSets.main.compileClasspath   // 不是 main.runtimeClasspath
   ```
   第二条是关键：`main.runtimeClasspath` 含 `localRuntime` 的完整 JEI（本机没缓存、拉不下来），
   而单测不需要它。

3. **`IConfigSpec.ILoadedConfig` 是 sealed 接口**，唯一 permit 是包内可见的 `LoadedConfig` record，
   匿名类直接编译不过（「匿名类不得扩展密封类」）。改走**反射写 `cachedValue`**：
   `ConfigValue.get()` 的形状是「cachedValue 非空就直接返回，压根不碰 spec」，
   所以按类型名前缀认字段、沿父类链找 `cachedValue` 反射写入即可 ——
   不需要 spec、不需要 `acceptConfig`、不需要任何 MC 上下文。

4. **`Blocks` / `BlockTags` / `ToolMaterial` 在纯单测里会 `ExceptionInInitializerError`**
   （触发 MC 注册表初始化）。`BallBreakerTierTest` 因此完全不碰注册表，只验常量顺序与注册接口可调用性。

### 三、验证

- `gradle build` + `gradle test` **双绿**，**35 个用例 0 失败**；
- `FlailHeadEntity` 的 10 个覆写全部存在，`BallPhysicsCore` 的三个 `protected` 回归签名完好；
- 配置项 **220** 项，调用计数同步更新；
- jar 部署后 MD5 校验一致，旧 1.2.3.19 已清。

**未实机核验**：结构与测试都验证了，但**玩法行为**（粘附/智慧/回归/热量/破坏王/滚雪球在游戏内的实际表现）
只能进游戏看 —— 这次是纯搬家，理论上零差异，但「理论上」不等于实测。
## 1.2.3.19 —— 【照明】发光 4 秒可配置 + 速度增伤统一口径（2026-12-08）

### 一、【照明】发光时长 2 秒 → 4 秒（可配置）

新配置项 `traits.misc_traits.illuminateGlowTicks`（默认 **`80` 刻 = 4 秒**，范围 `1 ~ 200000`）。
硬编码常量 `GLOW_TICKS = 40` 已删，改为读配置。

### 二、速度增伤统一走「击中速度 ÷ 基础物理速度」

**分母从「实际出手速度」改成「基础物理速度」** `profile.physicalVelocity()`
（面板【初速度】换算成格/刻，= `launchSpeed × 0.15`）。这与分子 `effectiveSpeed()` 同量纲，
也和 `heatEfficiency()` 口径一致。

**这一改动让各发射路径不再需要自己预乘伤害** —— 蓄力、弩的 3.15 高初速、
【强弩】【极速】、幻翼俯冲加速，全都通过 `击中速度 / 基础物理速度` **自然结算一次**：

| 路径 | 原来 | 现在 |
|---|---|---|
| 玩家手扔蓄力 | `damage × (velocity / baseVelocity)` 预乘 | 只设 `profile.damage()` |
| 弩弹药 | `damage × 2.0 × 连弩倍率` | `damage × 连弩倍率` |
| 掠夺者弩 | `damage × AMMO_DAMAGE_MULTIPLIER` | `damage` |
| 怪物手扔 | `damage × (velocity / baseVelocity)` | `damage` |
| 幻翼俯冲 | `setDamage(getDamage() × factor)` | 删掉（factor 已乘进球速） |

**如果不删这些预乘，蓄力/俯冲会被算两次。**

同步清理：

- `BallPhysicsCore.launchSpeed` 字段与 `shoot()` 里的赋值已删（**`FlailHeadEntity.launchSpeed` 保留** ——
  流星锤在 `FLYING / RETURNING` 阶段仍要靠它锁定 `effectiveSpeed()` 不随阻力衰减）；
- `Config.crossbow.ammoDamageMultiplier` 与 `BallAmmo.AMMO_DAMAGE_MULTIPLIER` 已删（死配置 / 死常量）；
- `ModEnchantments` 类头那句「强弩与极速只放大射程、不放大伤害」已改正 ——
  现在它们**抬高速度直接放大伤害**；
- `FlailHeadEntity.effectiveSpeed()` 注释更新（逻辑不变，但「ratio 恒为 1」那句话在分母改了之后已过时）。

**流星锤的行为变化值得说明**：分母变成基础物理速度后，满蓄力甩出去的锤头
`ratio` 会 **> 1** —— 满蓄力更疼。这正是「蓄力应该通过速度自然结算」想要的效果，
不再是原来那句「伤害恒为基础伤害」。

### 三、文档与配置

- 配置项 **219 → 220**（加 `illuminateGlowTicks`、删 `ammoDamageMultiplier`）；
- 调用计数同步更新。

### 验证

- `BUILD SUCCESSFUL`，零编译错误；
- `defineInRange` 实际计数 **220**；
- 全工程 `AMMO_DAMAGE_MULTIPLIER` / `ammoDamageMultiplier` 残留 **0**；
- `FlailHeadEntity.launchSpeed` 保留 ✓；
- 11 篇 wiki 与 `GitHub/docs` 逐字节 0 差异；全部 `.md` 控制字符 0；
- jar 部署后 MD5 校验一致，旧 1.2.3.18 已清。

**未实机核验**：手扔不同蓄力等级伤害是否合理递进、弩射球伤害是否与手扔拉平、
幻翼俯冲投弹是否仍然更疼、流星锤满蓄力是否明显更疼 —— 都要进游戏打靶看。
## 1.2.3.18 —— 【破坏王】开放式镐材质挖掘力 + 【照明】半径 5 格球体（2026-12-08）

### 一、【破坏王】：组件里最高镐材质等级 − 1

原来写死成「等同钻石工具」—— 但【破坏王】的额度是**按球本身给的**，
一颗木球凭什么能砸钻石镐砸得动的东西？

现在看球本身：**取所有组件球里最高的镐材质等级，再减 1**。

| 球 | 最高等级 | 实际（−1） | 效果 |
|---|---|---|---|
| 完整钻石球 / 含钻石的组合球 | 3（钻石） | **2** | 铁镐级 —— **砸不动黑曜石、远古残骸** |
| 铁球 / 空心铁球 | 2（铁） | **1** | 石镐级 |
| 圆石球 / 铜球 / 空心铜球 | 1（石） | **0** | 木金镐级 |
| 木球 / 金球 | 0 | **−1** | 空手级 —— 只砸「不要求正确工具」的 |
| 紫水晶 / 红石 / 青金石 / 绿宝石 / 末影珍珠 / 潮汐 / 史莱姆 / 滴水石 / 蜜饯 / 符箓 / 回响 / 冰 / 雪球系 | 无镐材质 | **−1** | 空手级 |

「− 1」是刻意的：**球是砸，不是挖。**

**组合球取组件最大值再减一** —— 「含钻石的组合球」和「完整钻石球」效果一样，
不会因为拼得多就变强。

**【粘附】+【破坏王】也走同一套规则**：原先那条 `destroyBlock` 是**无条件强拆**的，
粘在基岩上也能把基岩拆掉 —— 现在先过 `BallBreakerTier.canBreak` 才拆。

#### 开放式阶梯（不设上限，第三方零改代码接入）

等级就是个整数，原版用到 `4`（下界合金）。三条 API 在 `FMLCommonSetupEvent` 里调一次即可：

```java
BallBreakerTier.registerBallPickaxeTier(myBall, 5);                  // 指定某颗球的等级
BallBreakerTier.registerBallTierResolver(item -> resolveTier(item));   // 按标签/材质动态算
BallBreakerTier.registerTierRule(5, state -> myRule(state));          // 自定义可破判据
BallBreakerTier.registerTierIncorrectTag(5, myIncorrectTag);          // 用「挖不动」标签
BallBreakerTier.registerTierMaterial(5, myToolMaterial);              // 用 ToolMaterial
```

于是「加入 6 级模组材质球 + 注册 5 级规则」就能得到 **5 级（超下界合金）** 的破坏力。

**只注册球等级、没注册同级规则也不会崩**：`canBreak` 用 `floorEntry`
自动向下回退到「不超过它的最高已注册等级」。

**⚠️ 内置球等级一律惰性比对** —— 这个类可能在注册表就绪前被加载，
`static final` 里碰 `DeferredItem` 会直接 `ExceptionInInitializerError`。

### 二、【照明】：判定区新增半径 5 格球体

判定区从「棱锥 + 地下 60 格棱柱」两段，扩成**三段并集**：

1. 倒扣正四棱锥（球心 → 地面）；
2. 地面以下 60 格的正四棱柱；
3. **以球心为中心、半径 `illuminateSphereRadius`（默认 5）格的球体**。

**这一条的真正意义在于「低空也照得到」** —— 旧实现遇到「没有地面」（悬在末地虚空上）
或「球几乎贴地/落地静止」会**直接 return**，于是那两种情况下【照明】完全不工作。
现在只要球体半径 > 0，即使贴地、即使悬空，身边 5 格照样照亮。

⚠️ 粗筛 `AABB` 的 `maxY` 必须含**球上方** R 格 —— 写成 `ballPos.y + 1.0` 会把上半球切掉。

新配置项 `traits.misc_traits.illuminateSphereRadius`（默认 `5.0`，范围 `0 ~ 64`）。

### 三、文档与配置

- 配置项 **219 → 220**，调用计数同步更新；
- `球与词条.md`：【破坏王】改为「最高镐材质 − 1 级」+ 开放接口；【照明】改为三段并集；
- `COMPATIBILITY.md`：扩展接口补 `BallBreakerTier` 运行时高阶挖掘力注册。

### 验证

- `BUILD SUCCESSFUL`，零编译错误；
- `defineInRange` 实际计数 **220**；
- 11 篇 wiki 与 `GitHub/docs` 逐字节 0 差异；全部 `.md` 控制字符 0；
- jar 部署后 MD5 校验一致，旧 1.2.3.17 已清。

**未实机核验**：钻石球砸黑曜石是否真的砸不动、木球是否退回空手级、
以及贴地/悬空时【照明】5 格球体是否真的生效 —— 都要进游戏看。
## 1.2.3.17 —— Jade 热量联动 + 实体球隐藏血量 + 导电免雷 / 透镜免火 + 照明阵营修正（2026-12-08）

### 一、Jade（玉）联动：实时看热量

方块 / 生物 / 球三套热量现在都能在 Jade 信息框里看到实时进度条，**零硬依赖**：

- 全模组只有 `compat/RotationCraftJadePlugin` 一个文件碰 `snownee.jade.*`，
  别处一律不许 import —— 没装 Jade 时 JVM 根本不加载它，**不会有任何 NoClassDefFoundError**；
- `neoforge.mods.toml` 也没有强制依赖；
- `build.gradle` 仿 Curios 的写法挂 `compileOnly` + `localRuntime`，jar 缺失时打一行
  `[compat]` 日志跳过，不影响构建。

三个 Provider 的 UID 会自动变成 Jade 设置里的三个独立开关：
`rotation_craft:block_heat` / `rotation_craft:entity_heat` / `rotation_craft:ball_heat`。

**只显示热量，绝不显示球的隐藏血量。**

服务端每次刷新**现读实时值**（不缓存），热量 `<= 0.05` 时**一个键都不写** ——
冷却归零或本来没热量的目标不会白占一行。

进度条颜色随进度推进：**暖金 `0xFFE8A817` → 橙红 `0xFFFF7A18` → 炽红 `0xFFE6392E`**，
过热（超过该目标的上限）直接顶到炽红。

**球的热量上限**取它自己【融化】【熔融】【引雷】三条阈值里**最小**的那个 `>0` 值 ——
三条都是 0（没这些词条）就只显示数值、不画条。

### 二、实体球 5 点隐藏血量

球现在有 **5 点隐藏血量**（`ball.hiddenMaxHp`，可调 1~100），玩家左键或武器打它一次扣 1 点。

- **不看伤害多少，单次严格只扣 1 点** —— 拿钻石剑砍和空手敲对球来说一样；
- 受击后 **5 刻（0.25 秒）冷却** —— 否则站在火里/岩浆里每刻都吃一段伤害、5 点血 0.25 秒就没了；
  这 5 刻正好保住左键连敲的流畅手感；
- **不可恢复**：活着的时候绝不回血；
- **NBT 字段 `HiddenHp` 持久化**，防止区块重载回满；
- **绝不写进 ItemStack 组件** —— 球一旦脱离实体状态（捡起、吸袋、狗叼、怪捡、回归入包），
  下次扔出的新实体天然满血；
- 血量归零 → **变回掉落物**（保留真实剩余耐久，防止「打成掉落物再捡起来」刷满），
  **不碎裂**（不触发 `BallShatterDrops`）、**不变形**；
- 附带的**左键推力**：沿攻击者 → 球心的水平方向推一小把（`ball.hitPushStrength` 默认 0.20
  格/刻 + 0.08 向上），静止的球会被打醒，并播放轻敲音效；
- **流星锤头完全不参与**这套（它的耐久走自己那套）。

### 三、【导电】免雷 & 【透镜】免火

- **【导电】**激活时：免疫雷电伤害（`IS_LIGHTNING` / `LIGHTNING_BOLT`），
  并覆写 `thunderHit` 直接返回 —— 原版那 5 点伤害 + 8 秒着火都免掉。
  被雷劈时那次「扣 1 点球耐久」照常由 `BallConduction` 触发；
- **【透镜】**激活时：覆写 `fireImmune()` 返回 true（在火/岩浆/烫脚方块里不受伤、
  也不显示着火动画），`hurtServer` 里再补一道 `IS_FIRE` 拦截做双保险。

### 四、【照明】阵营判定重写 + 【智慧】同步

原来只判「实现了 `Enemy`」+「有攻击目标」，于是**锁着僵尸的铁傀儡、帮主人咬怪的驯服狼
全被刷成红光** —— 那是错的：「中立」不是生物自身的属性，是**它和你当前的关系**。

现在 `factionColor` 必须带 `owner`（掷出者）参数，五级判定：

1. **中立型**（`NeutralMob`、河豚、羊驼、山羊、熊猫、狐狸、海豚、鹦鹉螺）：
   **对掷出者有攻击意图 → 红；否则 → 黄**。这一档**必须最先判**，
   否则打怪的铁傀儡会误红；
2. 原生敌对（`Enemy`）→ 红；
3. 其它生物但确实在攻击掷出者 → 红；
4. 友好 → 蓝；
5. 兜底 → 黄。

新增 `isHostileToOwner(level, entity, owner)`：`getTarget()` 是掷出者、
或 `NeutralMob.isAngryAt(owner, level)`、或 `Brain` 的 `ATTACK_TARGET` 记忆是掷出者，
任一成立即算敌意。

**友好判定也补全了**：非河豚鱼类（鳕鱼/鲑鱼/热带鱼）、鱿鱼、蝙蝠、以及其余
`Animal`（猪牛羊鸡兔马龟蛙美西螈嗅探兽炽足兽骆驼……）全归**蓝光友好** ——
会反击的那些已经在「中立型」那档被截住了。

**【智慧】同步**：`isWisdomTarget` 里原来那条 `mob.getTarget() != null` 改成
`BallIlluminate.isHostileToOwner(...)` —— 免得球去锁「正在帮玩家打僵尸的铁傀儡」。

### 五、文档与配置

- `配置项.md` / `Home.md` / `README.md`：新增 `ball.hiddenMaxHp`、`ball.hitPushStrength`，
  配置项 **217 → 219**，调用 **337 → 345**；
- `COMPATIBILITY.md`：可选联动表新增 **Jade（玉）**；
- `热量系统.md`：补 Jade 实时热量联动；
- `球与词条.md`：补隐藏血量、导电免雷、透镜免火、【照明】/【智慧】阵营新规则；
- 双语各 +5 个 Jade 键（共 **260** 键），并给 `desc.conduction` / `desc.lens`
  补上「实体状态免疫雷电/火焰伤害」。

### 验证

- `BUILD SUCCESSFUL`，零编译错误；
- `defineInRange` 实际计数 **219**；`Config.xxx()` 显式调用 **345** 处（42 个文件）；
- 双语 JSON 各 260 键，均通过 `ConvertFrom-Json`；
- 11 篇 wiki 与 `GitHub/docs` 逐字节 0 差异；全部 `.md` 控制字符 0；
- jar 部署后 MD5 校验一致，旧 1.2.3.16 已清。

**未实机核验**：Jade 进度条的实际显示、5 点隐藏血量的手感（尤其站在火里）、
导电球被雷劈是否真的不受伤、以及【照明】三色是否按新规则变化 —— 都要进游戏看。
## 1.2.3.16 —— 真三色【照明】发光轮廓 + 【智慧】三档优先锁红光及两处 Bug（2026-12-08）

### 一、【照明】从「只有白圈」变成真正的三色轮廓

以前【照明】只靠一层**同色粒子**区分阵营 —— 那圈发光描边本身永远是白的，
因为原版 `GLOWING` 效果**只有一种描边颜色**（取的是队伍色，没队伍就是白）。

想让描边分色，只有两条路：

- 给实体加计分板队伍并染色 —— **会改存档里的计分板数据**，和别的用队伍的模组抢，玩家自己加队伍就失效；
- 在客户端「取描边色」的那一刻把颜色换掉 —— **只改渲染，不碰任何数据**。

选了第二条。

**实现**：

- `ModAttachments` 新增 `ILLUMINATE_COLOR`（`.sync(ByteBufCodecs.VAR_INT)`，**刻意不加 `.serialize`** ——
  纯运行时状态，零存档污染）；
- `BallIlluminate` 在给目标挂 `GLOWING`(40 刻) 的同时算 `factionColor()` 写进去，
  **只在颜色变化时才写**（这是个 `.sync` 附件，每刻无条件写会把同步包刷爆）；
  中立怪被打之后从黄变红，那一瞬间就会同步改色；
- 新增客户端 `EntityGlowingColorMixin`，注入 `Entity.getTeamColor()I` 的 `RETURN`，
  着色条件是「`instanceof LivingEntity` + `isCurrentlyGlowing()` + 颜色非 0」。

**注入点是核对过字节码才定的**，不是猜的 —— `javap -c EntityRenderer` 里能看到：

```
774: invokevirtual  Minecraft.shouldEntityAppearGlowing(Entity)Z
786: invokevirtual  Entity.getTeamColor()I          ← 就在这里取色
796: putfield       EntityRenderState.outlineColor:I
```

所以只改 `getTeamColor()` 的返回值，写进 `outlineColor` 的就是阵营色，
不用碰 `EntityRenderer` 也不用碰 `EntityRenderState`。带 `require = 0`：
原版哪天不用这个取色，就安静退回白色，不会让游戏起不来。

**发光结束会归零**：`MobEffectEvent.Expired` / `Remove`（GLOWING）+ `EntityTickEvent.Post` 兜底 ——
否则这只生物之后因为别的原因发光（光灵箭、【尖啸】、别的模组）时会沿用【照明】的颜色。

### 二、【智慧】严格三档优先级

原来发光目标只是一个「距离权重」（`glowWeight` 默认 0.5，10 格算 5 格）——
远一点的白光还是抢不过近处的普通目标，更别说红光。

现在改成**严格三档**：

| 档位 | 目标 |
|---|---|
| **2** | 【照明】标成**敌对 / 有仇恨**的红光 |
| **1** | 其它发光目标（光灵箭、【尖啸】、别的模组的发光） |
| **0** | 普通不发光目标 |

**档位严格优先于距离**：远处一只红光也会压过近处一堆白光。同档才按真实距离比，
同档同距时原生 `Enemy` 优先（比「有仇恨的中立怪」更值得打）。

`tryWisdomLock()` 与 `steerWisdom()` 两处同步改口径 —— 前者管飞行锁定，后者管【尖啸】的轨迹修正。

**统一发光判据**：原来只判 `hasGlowingTag()`，而【照明】走的是 `addEffect`，
刚挂上那一瞬间 tag 还是 false —— 会漏判一整轮。新增 `isWisdomGlowing()`
同时认 `hasGlowingTag()` 与 `hasEffect(GLOWING)`。

**`isWisdomTarget()` 补了一条 `mob.getTarget().isAlive()`** ——
与 `BallIlluminate.factionColor` 口径统一，避免「目标刚死、还没重新索敌」的中立怪
被当成红光档。

**转火**：已锁普通目标时，仍然按 `wisdomRelockInterval`（10 刻）周期全量重扫，
范围内一出现红光/白光就直接转火，**转火不额外扣 `wisdomUsesLeft`**。

### 三、两个 Bug

**Bug 1：发光特攻会白吞次数。**

原逻辑里「清零 `wisdomUsesLeft` + 写 `wisdomHitMultiplier`」这一段在 `onHitEntity` **开头**，
排在**所有早退门之前**。于是：

- 锁着发光怪，但这一下被**狗拦下来**了 → 次数清成 0，伤害没结算；
- 被**怪物接住**了 → 同上；
- 撞到**同阵营**被【善良】弹开 → 同上；
- 甚至**打歪**没碰到 → 不会触发（这一条本来是对的）。

结果就是「球明明只差一次就能秒掉那只发光怪，可次数莫名其妙没了」。

现在这整段**下移**到 `if (level instanceof ServerLevel)` 里、`float dealt = this.impactDamage();`
之前 —— 排在狗拦截、怪接球、【善良】弹开三道门**之后**。
只有真正要结算伤害的那一瞬才消耗全部剩余次数并倍伤。

**Bug 2：第一次出手就锁到发光目标时，无重力追踪开不起来。**

`boolean tracked = this.wisdomUsesLeft < this.profile().wisdom();` ——
这条判据的意思是「已经命中过至少一次」。但首次出手就锁到发光目标时，
`wisdomUsesLeft` 还是满的（没被扣过），于是 `tracked` 恒为 false，
无重力追踪根本进不去。

改成 `this.wisdomTargetGlowing || this.wisdomUsesLeft < this.profile().wisdom();`
—— 仍受 `WISDOM_GLOW_CHASE_MAX_TICKS`（400 刻）硬上限约束，不会无限悬空。

### 四、清理失效配置

`traits.wisdom.glowWeight` 在严格三档下**不再参与任何排序**，已连同 getter 一起删掉
（`Config` 里那份 + `BallPhysicsCore.WISDOM_GLOW_WEIGHT` 常量）。

配置项 **218 → 217**，调用 **340 → 337**。

### 五、【不灭】新图标

`textures/mob_effect/immortal.png` 换成 18×18 定稿：偏上的原版 8×8 骷髅头正视图 +
向头外延伸的金叉 + 下方 1px 纤细金色立体圆环（前缘压在叉号前），周围点缀金色粒子。

### 六、文档

- `球与词条.md`：【照明】补三色描边（非侵入、不动计分板）；【智慧】补三档优先级 + 转火 + 特攻只在实际命中时消耗；
- `药水效果.md`：【不灭】图标描述换成新图；
- `配置项.md` / `Home.md` / `README.md`：删 `glowWeight`、217 项 / 337 处调用；
- `COMPATIBILITY.md`：Mixin 总数 13 → **14**（新增客户端 `EntityGlowingColorMixin`，仅 `RETURN` 改色带 `require = 0`），客户端 Mixin 5 → **6**。

### 验证

- `BUILD SUCCESSFUL`，零编译错误；
- `defineInRange` 实际计数 **217**；`Config.xxx()` 显式调用 **337** 处（41 个文件）；
- `mixins.json` 实际 `client` 7 项（其中带 `client.` 前缀 6 项），合计 **14**；
- `immortal.png` 两处 MD5 一致、18×18；
- 11 篇 wiki 与 `GitHub/docs` 逐字节 0 差异；全部 `.md` 控制字符 0；
- jar 部署后 MD5 校验一致，旧 1.2.3.15 已清。

**未实机核验**：发光轮廓到底是不是蓝/黄/红三色（这只能在客户端肉眼看）、
【智慧】锁红光是否真的优先、以及被狗拦下时次数是否保住 —— 都要进游戏打一遍。
## 1.2.3.15 —— 【引雷】改为落点 1 格范围伤害 + 同刻多雷取单道最高值（2026-12-08）

### 一、范围伤害

以前每道闪电**只打它直接选中的那一个目标**，挨着站的两个怪只有一个会掉血 ——
4–9 道闪电看起来铺了一地，实际命中的往往就一两个。

现在每道闪电都会对**落点半径 `1` 格**内的**所有生物**造成伤害：

- 半径由新配置项 `misc.thunder.damageRadius` 控制（默认 **`1.0`**，范围 `0.0 ~ 64.0`）；
  调成 `0` 就退回原来的「只打直接选中那个」；
- 判定用**碰撞箱最短距离**（`getBoundingBox().distanceToSqr(strikePos)`），
  不是「实体中心到落点」的距离 —— 否则大体型生物（铁傀儡、末影龙）会因为中心偏远而漏判，
  而闪电落在方块中心时又会对贴着的生物过度宽容；
- 粗筛用 `AABB(strikePos, strikePos).inflate(r)`，跳过死亡 / 已移除 / 旁观者。

**落点必须在 `level.addFreshEntity(bolt)` 之后取**：`BallConduction` 的 `onEntityJoin`
可能把这道闪电挪到【导电】生效中的铜球上 —— 在 `addFreshEntity` 之后读 `bolt.position()`，
伤害中心才和玩家看到的落点完全一致。

### 二、同刻多雷不叠加（取单道最高）

范围一开，9 道闪电可能同时覆盖同一个生物。若逐道结算，
一个站在怪堆里的生物会被打 9 次、总伤直接顶到 `9 × per`（可能上百点），
而设计上「一次雷击总伤害 60」是按道数摊的 —— 那样等于凭空翻倍。

所以引入**维度级同 tick 待结算缓冲**：

1. 每道闪电算出它对每个命中生物的**最终伤害**
   （玩家仍按 `playerDamageFactor` 减伤 80%，怪物挨满）；
2. 登记进 `PENDING_BY_DIM`（key 是 `ResourceKey<Level>`，**不强引用 `ServerLevel`**）；
3. 合并规则：**同一生物只保留单道最高值**，绝不累加；
   同值时优先保留「真实物理伤害」那一份（那是带【穿甲】的更强版本）；
4. 在 `LevelTickEvent.Post` 统一结算 —— 每个生物**只挨一次伤害**。

顺带的好处：**无敌帧不再吞掉后续闪电**。原来逐道 `hurtServer` 时，
`LivingEntity` 受伤后有 10 刻无敌时间，第 2 道起基本全被吞掉；
现在同刻只打一次，不存在这个问题。

### 三、其他

- 新增 `BallThunder.clearRuntimeCaches()`，接进 `BallIntegrationCheck` 的服务器停止清理链；
- 【天雷滚滚】成就的判定点跟着搬到统一结算处（仍是「被【引雷】劈死且掷球者是在线玩家」）；
- `per` 的公式**一个字没改**（`min(maxPerBranch, totalDamage / boltCount)`，再用 `minPerBranch` 兜底），
  只是把计算提前到循环之前。

### 四、文档

- `球与词条.md`：【引雷 x】补范围伤害与「多雷取最高」的说明；
- `Home.md` / `配置项.md` / `README.md`：配置项 `217` → **`218`**，调用计数更新为 **`340`**；
  `配置项.md` 的 `misc.thunder` 表补 `damageRadius` 一行。

### 验证

- `BUILD SUCCESSFUL`，零编译错误；
- `defineInRange` 实际计数 **218**，`Config.xxx()` 显式调用 **340** 处（41 个文件）；
- 11 篇 wiki 与 `GitHub/docs` 逐字节 0 差异；全部 `.md` 控制字符 0；
- jar 部署后 MD5 校验一致，旧 1.2.3.14 已清。

**未实机核验**：进游戏用【引雷】球劈一群怪，看是不是「一片一起掉血」、
以及 9 道全砸一处时是否只掉一份血（而不是 9 份）。
## 1.2.3.14 —— 新增挑战成就【子弹我都抓得住！】（2026-12-07）

### 一、成就本体

**挑战类**（`frame: challenge`），前置是 **【重炮手】**（`heavy_gunner`）——
毕竟你得先被苦力怕炸过，才谈得上「反过来接住它」。

**达成条件**：**空手右键接住**一颗**由苦力怕发射、并被它的爆炸加速过**的飞行球，且接住后**存活**。

标题「**子弹我都抓得住！**」/「I Can Even Catch Bullets!」，
描述「**这不是歪↗瓜↘**」/「Not Hax, Pure Skill!」。

**自定义图标**：`textures/item/advancement/catch_creeper_bullet.png`
（16×16 定稿贴图：史蒂夫方块手开缝捏接 + 左侧黄铜子弹 + 撞击接住动效），
经 `models/item/advancement/`、`items/advancement/` 两跳挂上，
成就 json 用 `minecraft:item_model` 组件指向它。

> 这个 `item_model` 组件走的是 **`Identifier`**，不是内嵌物品栈 ——
> 所以不会重演 `flail_ball` 那次「加载成就注册表时物品组件未绑定 → 整个世界进不去」的事故。
> 项目里 `clean_sweep` / `thunder_kill` 等 5 个成就早就在用同一套写法。

### 二、怎么判定「被苦力怕炸过的球」

`BallPhysicsCore` 新增一个布尔标记 `creeperBlastBoosted`：

- **置位**在 `CreeperBallBehavior.pushNearbyBalls` 里，三个条件**缺一不可**：
  1. 不是流星锤锤头（锤头不是「子弹」）；
  2. **球的 owner 就是这只苦力怕** —— 这一条最关键：它把「玩家扔在地上、被爆炸波及的球」
     彻底排除掉，否则玩家自己丢一颗、点燃苦力怕、再接住，就能白拿这条挑战；
  3. `strength > 0`（离爆心太远、力度衰减到 0 的不算「加速」）。
- **清零**在 `setSettled(true)` 里：一旦落定静止就失效，
  避免球停稳之后被活塞/二次爆炸推起来再蹭成就。
- **持久化**进 NBT（`rc_creeper_blast_boosted`），跨维度/存档重载不丢。

**发放位置**也讲究：在 `interact` 的空手接球分支里，
**`hurtServer` 结算完之后、`consumeDurability("接球")` 之前**：

- 放在 `hurtServer` **之后** → 被这一下砸死的玩家不算「接住」；
- 放在 `consumeDurability` **之前** → 低耐久球接住瞬间碎在手里**也算数** ——
  球的破碎不该抹掉「你确实徒手把子弹捏住了」这件事。

### 三、文档同步

- `成就.md`：总数 22 → **23**（1 根 + 22 分支；挑战类 2 → **3**；Java 发放 16 → **17**），
  分支树、明细表、自定义图标小节都补了这条；
- `怪物与球.md`：苦力怕小节补上这条关联挑战成就（以及「扔出去的球砸死人 → 重炮手」的反向玩法）；
- `Home.md` / `README.md`：成就总数同步为 **23**。

### 验证

- `BUILD SUCCESSFUL`，零编译错误；
- 双语 lang 各 255 键，均通过 `ConvertFrom-Json`；
- 三个新建 json 均通过 `ConvertFrom-Json`；
- 11 篇 wiki 与 `GitHub/docs` 逐字节 0 差异；
- jar 部署后 MD5 校验一致，旧 1.2.3.13 已清。

**未实机核验**：进游戏看成就树里图标是否正常显示、
真正空手接住苦力怕炸出的球时是否解锁 —— 只能实际打一遍。
## 1.2.3.13 —— 全面体检：4 项 P0 + 8 项 P1（2026-12-07）

### P0

**1.1 `BallShatterDrops` 往 `ConcurrentHashMap` 存 `null` 必崩**
`ConcurrentHashMap` 的 value 不允许为 null，而「查过但没配方」原来存的就是 null ——
原版雪球、末影珍珠这类没有工作台配方的球一碎就抛 NPE（组合球抽中末影珍珠、
末影珍珠流星锤同理）。改用哨兵 `NONE`，读到它视作「没有配方」。

**1.2 Curios 玩家槽位补齐**
`player_slots.json` 的 slots 从 `back/belt/charm` 补成
`back/belt/charm/bracelet/hands/ring` —— 之前只装 Curios 时磁引手环根本放不进去。

**1.3 组合球互斥裁剪在逻辑层被绕过**
`BallFragments.comboProfileFrom` 里用的是 `comboProfileRaw`，于是
`BallTraitConflicts.resolve` 的裁剪只在 Tooltip（删除线）生效，
**逻辑层拿到的还是未裁剪的 profile —— 互斥词条实际全都生效了**。
改成走 `comboProfile`；展示层继续走 `comboProfileFromRaw`，删除线照旧。

**1.4 `BallPhysicsCore` 补关键运行时状态的 NBT**
覆写 `addAdditionalSaveData(ValueOutput)` / `readAdditionalSaveData(ValueInput)`
（父类 `Projectile` 已实现，先 `super` 再追加）。保存并恢复：
toughness、settled、bounce；`returnToOwner` / `baseReturnSpeed` / `returnSpeedBonus` /
`homingBack` / `homingTicks` / `multishotSide`；`goldLureUntilTick`。

顺带说明这些字段**原本一个都没存**，退出重进之后：手环/空气动力球设的回归速度没了 →
球飞出去不回来；`multishotSide` 丢了 → 附属弹被当成真球；`settled` 丢了 →
已落定的金球重新变「飞行中」，被 `isGoldLureLocked` 判成未落定，猪灵永远捡不起它。

### P1

**2.1 `rollCount` 在 `capExpected` 调低时反向暴涨**
插值公式的分母原来写的是 `cap - LOW_MAX`，而右端点 B 的真实期望**恒为 1.95**。
cap 一调低，`t` 就暴涨，期望不降反升 —— 与配置意图完全相反。
现在：`cap = max(LOW_MAX, min(RIGHT_ANCHOR=1.95, 配置值))`，分母固定
`1.95 - 0.80 = 1.15`。`Config` 里该项范围也从 `0.80~1.99` 收到 `0.80~1.95`。

**2.2 `PIGLIN_IGNORED` 三个边角坑**
- **收纳袋**：`BallPickupHandler` 塞袋前先摘标，否则带组件的末影珍珠在袋里堆不到一起。
- **部分拾取**：`onItemPickupPre` 原来「能装 1 个就摘整堆」—— 玩家背包只剩 1 格、
  地上 3 个金苹果时，摘完只装进 1 个，**剩下 2 个留在地上却已变普通金苹果**，
  旁边猪灵立刻抢走。改成算 `fitCount`：能全装就摘标；只能装一部分就自己动手塞入 +
  `shrink` + `setCanPickup(FALSE)`，地上剩余**仍保留标记**。
- **漏斗纯净**：`dropTradeItem` 改成只对真会抢的物品打标
  （`#minecraft:piglin_loved`、球类含末影珍珠、护甲/武器），
  黑曜石/石英/砂石那些大宗产物不再带组件，漏斗收进去能正常堆叠。
  另外**所有交易产物改成温和抛向最近的玩家**（无玩家则随机微抛）而不是掉脚边，
  并给 40 刻拾取延迟；同时刚交易完的猪灵 **3 秒内不捡任何东西**
  （`PiglinMixin` + `BallMobAI` 都查 `PiglinLure.recentlyTraded`）。

**2.3 忠诚球超时无限抽搐 + `returnGiveUpLimit` 防溢出**
超时放弃回归时补 `homingTicks = 0`（两处），否则下一个 tick 仍判超限、
反复「放弃→重新进入→立刻再放弃」；`returnGiveUpLimit` 封顶 6000 刻，
防止 `magneticBraceletReturnBonus` 调成极小正数时 `600/scale` 整数溢出。

**2.4 金球流星锤的隐形饵漏清 + 双 CDF 缓存**
`onBallGone` 的 `instanceof BallProjectile` 改成 `BallPhysicsCore` ——
`FlailHeadEntity` 继承后者但不是前者，原来那判断把流星锤漏掉了。
`cachedCdf` 拆成 `cachedSpecialCdf` / `cachedHurtCdf` 两槽，
避免特殊交易与砸中交易交替时每次都要重跑二分搜索。

**2.5 手持其他球的成年猪灵僵站不交易**
`onMobTick` 里 `!BallAmmo.isBall(hand)` 那条会把「手上有球」的猪灵直接挡在
捡球分支之外。新增 `tryPickUpGoldBallOnly`：成年猪灵即使拿着球，
每 `mobPickupTryInterval` 刻也检查脚边 2.5 格内已解锁的金球并触发交易
（只认金球，不动主手原有物品）。

**2.6 Config 接入漏洞（14 处）**
- `BallExtraTraits` 召唤蜜蜂先 `setBaseValue(beeHealth)` 再 `setHealth` ——
  否则把 `traits.bees.health` 调高没用（`setHealth` 会被属性上限夹回）。
- `Config.blazeCarryMax()` 仿 `thunderMaxBolts` 取 `max(MAX, MIN)`，防配置反写。
- 6 处绕过 Config 的硬编码改回读配置：`FlailItem` 回收锁与锤头寿命、
  `BallLens` 活体热量上限、`BallTooltip` 的脉冲时长 / 敛财 / 滋养。
- `Config` 顶部 Javadoc 的 `COMMON` → `STARTUP`（实际注册用的就是 STARTUP）。
- `enchant` 段三条语义写反的注释改正（「每级减少的装填时间比例 / 每级降低的伤害比例」）。
- `ModEnchantments` 伤害倍率加 `Math.max(0.0F, ...)`，配置调大也不会变成负伤害。

**2.7 资源重载原生内存泄漏 + 缓存生命周期**
- `BallClusterSpecialRenderer.clearCache` 原来只 `release` 了 Graphics 纹理，
  **`PIXELS` / `COMBO_PIXELS` 两张 `NativeImage` 表从没 close** ——
  每次资源重载漏几十 MB 堆外内存。现在逐个 `close()` 再 clear；
  LRU 淘汰时也同步清对应那张。
- `PiglinLure` / `DogBallBehavior` / `BallClusterDropHandler` / `BallTransmute`
  补 `clearRuntimeCaches()` 并接进 `BallIntegrationCheck.onServerStopped`；
  数据包重载时同步 `BallTransmute.clearPools()`。
- `BallFragments.sourcesCache` 与 `BallTransmute` 四个矿池字段补 `volatile`。
- `ItemStackBarMixin` 的 `getUseDuration` 注入补上 `LivingEntity` 参数
  （26.3 签名是 `getUseDuration(LivingEntity)`，原来那注入静默失效）。

**2.8 双语语言文件**
- `en_us` 补齐 4 个空值（`desc.sense/penetration/pulse/loyalty`）。
- **`entry.thunder` 与 `desc.thunder` 的错位**：核实后发现**颠倒的是 zh_cn**（不是 en_us），
  zh 的 entry 写成了说明、desc 只留俏皮话。两边现在都改成
  「entry = 纯词条名，desc = 说明 + 俏皮话」。
- 双语补 4 键：`item.rotation_craft.ball_cluster`、`entity.rotation_craft.flail_head`、
  `entity.rotation_craft.dripstone_shard`、`death.attack.ballReturn`。
- `cluster.hint_alt` 改成实际行为（Shift+右键是「释放一组到背包」，
  不是「扔出一组」）；`desc.breaker` 删掉属于【透镜】的「白天晴天烤火」半句。
- `BallTooltip.nameOf` / `strikethroughTraitName` 兼容英文方括号 `]`
  （先找 `】`，找不到再找 `]`）—— 英文端径向菜单与删除线之前是失效的。

### 验证

- `BUILD SUCCESSFUL`，零编译错误；
- 双语 JSON 均通过 `ConvertFrom-Json`，各 253 键（249 + 新增 4）；
- jar 部署后 MD5 校验一致，旧 1.2.3.12 已清。

**未实机核验**：这批改动面很宽（P0 的 NBT 持久化、组合球互斥、掉落 NPE；
P1 的漏斗纯净度、部分拾取、渲染内存、英文端 tooltip），
日志只能证明加载无异常。**NBT 那条要退出重进存档才能验证**。
## 1.2.3.12 —— 修金球在空中被猪灵提前截胡（2026-12-07）

### 根因

`isGoldLureLocked` 原来只有一条判据：

```java
return ball.isGoldLuring(ball.level().getGameTime());
```

而 `isGoldLuring(now)` 就是 `getGoldLureUntil() > now`。

金球**刚掷出、还没有任何碰撞**时 `goldLureUntilTick` 还是初始值 `0L` ——
`0L > now` 自然是 `false`，于是被判成「吸引窗口已经结束」，
`tryPickUpBall` 就把它当成一颗普通可捡的球。

叠加 1.2.3.9 给猪灵加的「取球半径 2.5 格 + 金球优先 100% 捡起」，
结果就是：**金球飞进猪灵 2.5 格范围内、还没砸到人，就被凌空捡走并触发特殊交易** ——
砸中该记的 `GOLD_BALL_HURT`、该开的 5 秒吸引窗口、该解锁的成就，全都跳过了。

### 改法

```java
long until = ball.getGoldLureUntil();
return (until == 0L && !ball.isSettled()) || until > ball.level().getGameTime();
```

- **`until == 0L && !isSettled()`** —— 刚扔出还在空中飞、尚未首次碰撞，禁止提前隔空捡走。
  带 `!isSettled()` 是为了兜住一种边界：玩家重进存档后内存里的 `until` 会归 0，
  那时**已经落定在地上**的金球仍然应该能被捡（否则那颗球就永远没人捡了）。
- **`until > now`** —— 碰撞后 5 秒的吸引窗口内，同样禁止捡走。

### 预期效果

- **朝猪灵直扔**：空中飞行期既不触发 `tryCatchBall`（1.2.3.11 已禁）也不触发
  `tryPickUpBall`（本版锁住）→ 金球稳稳砸中 → 记 `GOLD_BALL_HURT` 并开 5 秒吸引窗口
  → 窗口结束后猪灵 100% 捡起 → 砸中版 3~9 次原版交易 + 解锁「对不起……你在听吗？」
- **扔在猪灵附近地上**：首次撞地开 5 秒吸引窗口 → 猪灵围拢 → 窗口结束后 100% 捡起
  → 1~20 次特殊交易并销毁金球

### 验证

- `BUILD SUCCESSFUL`，零编译错误；
- jar 部署后 MD5 校验一致，旧 1.2.3.11 已清。

**未实机核验**：空中飞行期是否真的不再被捡、砸中/落地两条路径是否各自走对分支 ——
只能进游戏看。这两条路径覆盖不到的话，问题就不在这一处判据。
## 1.2.3.11 —— 金球滚动同轴修复 × 禁止猪灵接住飞来的金球（2026-12-07）

### 一、3D 球模型与滚动动画不同轴（金球尤其明显）

**症状**：金球（`entityScale = 2.0`）滚动时看着偏心、还打滑。

**两个原因，都在 `BallRenderer`**：

1. **旋转轴心与滚动半径没乘渲染倍率**。`extractRenderState` 里写的是

   ```java
   ballState.rollPivotY = Ball3DModels.MODEL_HALF_HEIGHT;   // 0.25
   ballState.rollRadius = Ball3DModels.MODEL_HALF_WIDTH;    // 0.25
   ```

   但金球缩放 2 倍之后**几何球心已经跑到 0.50** —— 模型绕着一个低它 0.25 格的点甩，
   就是偏心晃动的来源。滚动半径同理：按 0.25 算，`Δθ = Δs / 0.25` 比应有值快 2 倍，看起来在打滑。

   现在两个值都乘 `ballState.ballScale`：

   ```java
   ballState.rollPivotY = Ball3DModels.MODEL_HALF_HEIGHT * ballState.ballScale;
   ballState.rollRadius = Ball3DModels.MODEL_HALF_WIDTH * ballState.ballScale;
   ```

   金球的旋转中心精确落在 `y = 0.50`——与缩放后的几何球心、物理碰撞箱中心三者完全重合，
   角速度 `Δθ = Δs / 0.50` 也回到了「纯滚动不打滑」的正确值。

2. **多了一句 2D 时代的 Y 平移**。普通 3D 分支里写着

   ```java
   poseStack.translate(0.0F, (scale - 1.0F) * 0.125F, 0.0F);
   ```

   3D 模型底座本来就在 `y = 0`，直接 `scale` 之后 `y ∈ [0, 0.5*scale]`，
   几何中心恰好 `0.25*scale = rollPivotY`，底部严丝合缝贴地。
   那句 `translate` 是 2D 图标时代的残留，它把球心**多抬了 0.125** —— 于是球绕着偏高的点甩。
   **已删除**，只保留 `poseStack.scale(...)`。

   > `part == null` 那条 2D 图标兜底分支里的同样一句 **保留不动** ——
   > 2D 图标确实需要那个偏移，它跟 3D 几何不是一回事。

3. **组合球 3D 分支**同样补了缩放：含金球部件时（`scale != 1.0F`）在
   `rollVisual.applyRoll(...)` 之后执行 `poseStack.scale(scale, scale, scale)`，不加 Y 平移。

### 二、猪灵不能空中接住金球

原来猪灵有机会像别的怪一样「空中把飞来的球拍下来」—— 那等于跳过了整套
「吸引 → 捡起 → 交易」的玩法，玩家只会觉得球被打掉了。

`tryCatchBall` 在「忠诚球不接」之后补了一条：

```java
if (mob instanceof AbstractPiglin && BallBehavior.isGoldShiny(ball.getItem())) {
    return false;
}
```

用 `AbstractPiglin` 而不是 `Piglin`——猪灵蛮兵也是猪灵系，同样不能接。

**顺带修正一处误导注释**：接球概率那行原本写「当前 100% 必触发；以后调这个常量即可」，
实际早就按难度读配置了（简单 0.05 / 普通 0.10 / 困难 0.25，已核实对齐），注释已改。

### 验证

- `BUILD SUCCESSFUL`，零编译错误；
- jar 部署后 MD5 校验一致，旧 1.2.3.10 已清。

**未实机核验**：金球滚动是否不再偏心/打滑、组合球缩放是否正确、猪灵是否真的不再半路接球 ——
这些只能进游戏看。**渲染类的改动尤其需要看实际画面**，我只能保证数学上轴心与几何中心重合。
## 1.2.3.10 —— 修猪灵反手捡起交易产物（2026-12-07）

### 一、交易产出一律打标，不再按物品种类挑

1.2.3.9 只给金苹果 / 附魔金苹果打了 `piglin_ignored`。
实机发现还漏了几个 —— 最要命的是 **`minecraft:ender_pearl`（末影珍珠）**：
它既在原版猪灵交易表里，**又属于我们自己的 `#rotation_craft:balls` 标签**，
于是一吐出来就被旁边的猪灵当「球」捡进主手，玩家还是拿不到。
带灵魂疾行的铁靴等装备同理（属于 `#minecraft:piglin_loved`）。

**改法**：提取唯一出口 `dropTradeItem(level, piglin, stack)`，
**交易吐出来的一律打标** —— 不再按种类分别判断，简单粗暴但不会漏。
所有 7 处 `spawnAtLocation` 全部改为调它（特殊交易 4 档 + 砸中后的纯原版交易）。

玩家捡起时由 `onItemPickupPre` 摘掉标记，拿到手的仍是干净的原版物品，能正常堆叠。

### 二、交易完清掉「正在欣赏物品」

`onPiglinPickedUpGoldBall` 结算完补一句
`piglin.getBrain().eraseMemory(MemoryModuleType.ADMIRING_ITEM)`。

金球已经被销毁，欣赏的对象都没了 —— 这条记忆留着只让它在原地发呆一会儿。

### 三、`BallMobAI` 的球类拾取也要挡

`PiglinMixin` 拦的是 `Piglin.wantsToPickUp`，那管得住「原版捡东西」，
**但管不住我们自己的球类拾取逻辑**（走 `BallAmmo.isBall` 那套判据）——
末影珍珠就是从这里漏进猪灵主手的。

所以在**两个扫球入口**都补显式过滤（`isPiglinIgnoredFor`）：

- `tryPickUpBall` 的近处收集（`droppedNearList`）
- `findDroppedBall` 的寻球扫描（决定要不要走过去）

只对猪灵系（`AbstractPiglin`，含猪灵蛮兵）生效 ——
骷髅、僵尸照旧能捡交易产物，不然「交易完被别的怪抢走」会变成新问题。

### 验证

- `BUILD SUCCESSFUL`，零编译错误；
- `PiglinLure` 里 `spawnAtLocation` 已 0 处（全部走 `dropTradeItem`）；
- jar 部署后 MD5 校验一致，旧 1.2.3.9 已清。

**未实机核验**：猪灵会不会真的把末影珍珠留在原地、玩家捡金苹果能否与普通金苹果堆叠、
交易完猪灵是否立刻恢复行动 —— 只能进游戏看。
## 1.2.3.9 —— 金球猪灵交易闭环（捡起 → 交易 → 销毁 → 战利品免疫猪灵）（2026-12-07）

### 一、吸引结束后 100% 捡起金球

**问题**：1.2.3.8 之后实测「猪灵被金球吸引过来，转两圈又走了」。

**两个原因**：

1. **够不到**。猪灵走到离球 **2 格**（`PiglinLure.LURE_CLOSE_ENOUGH`）就算「到了」，
   而 `mobPickupRadius` 默认只有 **1.5 格** —— 它站在 2 格处摸不到球。
   现在猪灵的取球半径取 `Math.max(Config.mobPickupRadius(), 2.5)`，比到达距离多留半格余量。
2. **还要掷骰**。原来只看 `near.get(0)` 然后过 `pickupChance` 概率，
   于是「被吸引」和「真的捡走」之间隔着一层运气。
   现在**猪灵优先**：先遍历附近的球找一颗满足「金球 + 未锁定 + 非忠诚」的，
   找到就**跳过概率判定直接捡**。幼年猪灵排除（它们不交易）。

### 二、交易完成后立即销毁金球

原来 `equipBall` 是「收武器 → 换主手 → 再交易」，结果猪灵交易完还攥着一颗金球，
看着像它还没办完事。

现在把金球分支**提到「收起来 + 换上主手」之前**，交易完直接 `return true` ——
调用方 `pickUpBall` 收到 true 就会 `ball.discard()`，球当场消失，
而猪灵**根本没动过主手**，它原本的金剑原样留着，不需要先收再放。

猪灵蛮兵（`PiglinBrute`，不是 `Piglin`）与幼年猪灵不走这条分支。

### 三、特殊交易的金苹果免疫猪灵

**问题**：特殊交易里给的金苹果 / 附魔金苹果属于 `#minecraft:piglin_loved` ——
刚丢出来就被旁边的猪灵抢走，玩家一分钱捞不着。

**新增数据组件** `rotation_craft:piglin_ignored`（布尔，持久化 + 网络同步）。

**打标**：只在特殊交易的**金苹果档**与**附魔金苹果档**打标。
原版交易表产物、烈焰粉、烈焰棒、下界合金碎片都不打 —— 那些本来就该被猪灵盯着。

**拦截**：新建 `mixin/PiglinMixin`，`@Inject` 到 `Piglin.wantsToPickUp` 的 HEAD，
带标记就返回 `false`。

> 为什么只拦这一个点就够了：26.3 原版的 `NearestItemSensor.doTick`（「附近有想捡的」）
> 与实际拾取都会先问一次 `wantsToPickUp`，所以拦它同时挡住了「被吸引」和「捡走」。
> 注入用 `require = 0` —— 万一以后原版改名，静默失效而不是崩溃。

**摘标**：`PiglinLure` 监听 `ItemEntityPickupEvent.Pre`。

关键细节：**必须先确认玩家背包真能装下，才摘标记**。
直觉写法是「碰到就摘」，但玩家背包满时原版照样 fire 这个事件 ——
摘完之后装不进去，地上那叠就变成普通金苹果，旁边猪灵立刻抢走。
所以这里用 `Inventory.getFreeSlot()` / `getSlotWithRemainingSpace(cleanProbe)` 先算一遍，
装得下才 `remove(PIGLIN_IGNORED)`。

摘的瞬间它就变回普通金苹果，入包时会被原版合并进已有的那堆 ——
玩家拿到的是干干净净的原版物品，不会出现「两叠金苹果因组件不同堆不到一起」。

另外监听 `ItemEntityPickupEvent.Post` 兜底：入包后若还有残留标记就清掉。

### 验证

- `BUILD SUCCESSFUL`，零编译错误；
- `mixins.json` 注册 `PiglinMixin` 后仍合法（`ConvertFrom-Json` 通过）；
- jar 部署后 MD5 校验一致，旧 1.2.3.8 已清。

**未实机核验**：猪灵是否真的走到球边就捡、交易完金球是否当场消失、
特殊交易掉的金苹果会不会被猪灵抢、玩家捡起后能不能与普通金苹果堆叠 ——
这几项只能进游戏看。**新增了 Mixin，启动日志里若出现 apply 失败会直接崩，要留意。**
## 1.2.3.8 —— 金球猪灵交易重构 × 配置项补全（2026-12-07）

### 一、猪灵交易改读原版战利品表

`PiglinLure` 原来自己维护一份 13 项硬编码的 `tradePool()`，理由是
「`PiglinAi.getBarterResponseItems` 是 private，外部拿不到」。
其实根本不用碰那个方法 —— 直接读原版战利品表就行：

```java
level.getServer().reloadableRegistries()
     .getLootTable(BuiltInLootTables.PIGLIN_BARTERING);
LootParams params = new LootParams.Builder(level)
     .withParameter(LootContextParams.THIS_ENTITY, piglin)
     .create(LootContextParamSets.PIGLIN_BARTER);
lootTable.getRandomItems(params);
```

**手写的 `TRADE_WEIGHTS` 与 `tradePool()` 一并删除。** 好处是自然跟随数据包 ——
整合包改了猪灵交易表、或以后 MC 调整原版权重，这边一行代码都不用动。

> 注：26.3 的常量名是 `BuiltInLootTables.PIGLIN_BARTERING`（带 ING），不是 `PIGLIN_BARTER`。

### 二、交易次数改成截断离散正态分布

原来是 `TRADE_WEIGHTS = {40, 20, 10, 8, 5}` 硬编码的 5 档权重。
现在改成**按目标期望反解 mu 的截断离散正态**，全部走配置。

**关键实现**：不能直接把 `targetMean` 当 mu —— 截断到 `[min, max]` 之后期望会被
往区间中点拉，得对 mu 做**二分搜索**（期望关于 mu 单调递增），收敛到精确解。
见 `buildDiscreteNormalCdf`。

| 场景 | min | max | 期望 | sigma | 峰值 |
|---|---|---|---|---|---|
| 未砸中（特殊交易） | 1 | 20 | 9.0 | 3.2 | 9 次约 12.52% |
| 砸中（原版交易） | 3 | 9 | 5.0 | 1.35 | 5 次约 30.53% |

**⚠️ 绝不能写在 `static final` 里**：`PiglinLure` 挂了 `@EventBusSubscriber`，
FML 在 mod 构造阶段就会加载它，那时配置还没加载，`ConfigValue.get()` 会抛
`IllegalStateException: Cannot get config value before config is loaded`。
所以一律**懒计算**，并用 `volatile CdfCache` 缓存最近一次的四元组（参数没变直接复用）。

**一次性跑完 count 次交易，最后只播一次 `PIGLIN_ADMIRING_ITEM`** —— 逐次播会叠成爆音。

### 三、特殊交易物品池（4 档权重）

默认 `60 + 10 + 5 + 1 = 76`：

| 档 | 默认权重 | 内容 |
|---|---|---|
| 普通共享 | 60 | 内部再按 21 份分：**19/21 原版交易表** + 1/21 烈焰粉(1~3) + 1/21 烈焰棒(1~2) |
| 金苹果 | 10 | 金苹果 1~3 |
| 附魔金苹果 | 5 | 附魔金苹果 1 |
| 下界合金碎片 | 1 | 下界合金碎片 1 |

总权重为 0 时**安全跳过**（不退化成「必掉原版」）。

### 四、砸中猪灵分支 + 成就条件修复

- 砸中（`hurtByThisBall == true`）：不再只给 1 次，而是按配置的分布
  （默认 3~9、期望 5）跑**纯原版**交易，然后清空 `GOLD_BALL_HURT`。
- `awardGoldShiny(ball)` 保持原样。
- **本模组成就「对不起……你在听吗？」补上 `hurtByThisBall` 判定** ——
  这个成就的语义是「先砸它一下、再让它把球捡起来交易」，
  原来的写法只要交易发生就发，没砸中也给，签名对不上。

### 五、`Config` 新增 15 项（全部 `ModConfig.Type.STARTUP`）

| 段 | 配置项 | 默认 | 范围 |
|---|---|---|---|
| `ball.shatter` | `returnRatio` | 0.25 | 0.0 ~ 2.0 |
| | `capExpected` | 1.95 | 0.80 ~ 1.99 |
| | `snowballNuggetMultiplier` | 2.0 | 0.0 ~ 10.0 |
| | `snowballCoreDivisor` | 4.0 | 1.0 ~ 64.0 |
| `traits.piglin` | `specialTradeMin` / `Max` / `Mean` | 1 / 20 / 9.0 | 1~64 / 1~64 / 1.0~64.0 |
| | `hurtTradeMin` / `Max` / `Mean` | 3 / 9 / 5.0 | 1~64 / 1~64 / 1.0~64.0 |
| | `specialWeightCommon` | 60 | 0 ~ 1000 |
| | `specialWeightGoldenApple` | 10 | 0 ~ 1000 |
| | `specialWeightEnchantedGoldenApple` | 5 | 0 ~ 1000 |
| | `specialWeightNetheriteScrap` | 1 | 0 ~ 1000 |
| `misc` | `magneticBraceletReturnBonus` | 0.25 | 0.0 ~ 5.0 |

**接入三处**：

- `BallShatterDrops`：`roll` 与 `rollCount` 全部运行时读配置；
  `capExpected` 做了**除零保护**（`Math.max(LOW_MAX_EXPECTED + 1e-6, cap)`），
  `snowballCoreDivisor` 也夹了一次，配置再极端也不会让概率计算炸掉。
- `MagneticBraceletItem.returnSpeedBonus`：改读 `Config.magneticBraceletReturnBonus()`；
  常量改名 `DEFAULT_RETURN_SPEED_BONUS` 只作默认值参考，**不在 static final 里调 Config**。
- `PiglinLure`：见上。

`Config.java` 类注释里过时的 `ModConfig.Type#COMMON` 改成 `ModConfig.Type#STARTUP`
（1.2.3.2 就已经换成 STARTUP 了，注释一直没跟上）。

### 验证

- `BUILD SUCCESSFUL`，零编译错误；
- 残留检查：`TRADE_WEIGHTS` / `tradePool` / 旧 `rollTradeCount` 均 0 处；
  `BallShatterDrops` 读配置 6 处、`PiglinLure` 读配置 12 处；
- 15 个配置项各 3 处（字段声明 + SPEC + getter）；
- jar 部署后 MD5 校验一致，旧 1.2.3.7 已清。

**未实机核验**：金球砸猪灵与不砸的交易次数手感、特殊交易里金苹果/附魔金苹果/
下界合金碎片的实际出现频率、成就「对不起……你在听吗？」是否只在砸中时发放 ——
这些只能进游戏看。
## 1.2.3.7 —— 红石球/冰球配方改版 × 掉落改「五档 25% 动态概率」（2026-12-07）

### 一、两套配方

**红石球** `recipe/redstone_ball.json`：

| 项 | 旧 | 新 |
|---|---|---|
| 原料 | `minecraft:redstone_block`（红石块） | `minecraft:redstone`（红石粉） |
| 摆法 | `" # ", "# #", " # "`（四角） | `" # ", "###", " # "`（十字 5 格，小键盘 45682） |
| 产出 | 4 | **1** |

**冰球** `recipe/ice_ball.json`：

| 项 | 旧 | 新 |
|---|---|---|
| 原料 | 4 × `minecraft:ice`（四角） | 4 × `minecraft:snowball` + 中心 `minecraft:blue_ice`（小键盘 4682 + 5） |
| 摆法 | `" # ", "# #", " # "` | `" S ", "SBS", " S "` |
| 产出 | 4 | 4（不变） |

**标签未动**：冰球仍留在 `#rotation_craft:balls/solid`，**不进** `balls/snowball` ——
它是完整实心球，只是配方用了雪球当原料。

### 二、掉落改「按配方 25% 期望的五档动态概率」

原来是写死的「2 件 30% / 1 件 20% / 不掉 50%」。问题在于不同球的
「原料数 / 产出数」差得很远（木球 5/4、铁球 1/1、雪球核心 1/4），
固定分布会让某些球回收率离谱。现在改成**按目标期望反解分布**。

#### 基准期望

```
baseExpected = 0.25 × (原料槽位数 / 产出数)
```

除以产出数是关键：一次合成出 8 个球的配方，碎 1 个当然只能回 1/8 的料。

缓存结构也跟着升级为 `RecipeDrops(List<Slot> slots, int outputCount)` ——
原来只存槽位，没法算产出数。

#### 五档分布 `{0,1,2,3,4}`

要求严格 `P(0) > P(2) > P(1) > P(3) >= P(4) >= 0`，且**任意 e ∈ (0, 1.95] 精确命中期望**：

- **低区间** `e <= 0.80`：只用 0/1/2 三档
  `p1 = 0.2e`、`p2 = 0.4e`、`p3 = p4 = 0`、`p0 = 1 - 0.6e`
- **过渡区间** `e > 0.80`：在 `A(0.80) = (0.52, 0.16, 0.32, 0, 0)` 与
  `B(1.95) = (0.215, 0.196, 0.205, 0.192, 0.192)` 之间线性插值
  `t = (e - 0.80) / 1.15`

已用独立脚本逐点验算（0.05 / 0.078125 / 0.3125 / 0.625 / 0.80 / 0.90 / 1.20 / 1.50 / 1.95）：
**期望全部精确等于 e，概率和全部为 1，严格阶梯全部成立。**

**单槽池特判**：池里只有 1 个槽位时 `want >= 2` 会被 `min(want,1)` 截断、期望被系统性拉低，
所以直接以 `min(1, e)` 概率掉 1 件。

#### 雪球类核心掉落

5 种雪球类球（`#rotation_craft:balls/snowball`）的配方都是「4 雪球 + 1 核心」，
若照普通规则抽，抽到雪球的概率是核心的 4 倍 —— 而雪球随处可得，等于白给。所以：

1. **过滤掉纯雪球槽位**，只留核心（`coreSlots`）
2. `toMineralNugget`：铁锭→铁粒、金锭→金粒、铜锭→铜粒，其余 `null`
3. **核心可映射**（`snowball_iron_nugget` / `gold` / `copper`）：
   每个锭槽**展开成 9 个粒槽位**（1 锭 = 9 粒，无放回上限不超 1 锭、又能抽 1~4 粒），
   期望 **× 2**（5 出 4 即 `0.625`）
4. **核心不可映射**（`redstone_snowball` / `snowball_question`）：
   池就是核心本身（单槽，最多 1 个），期望 **÷ 4**（5 出 4 即 `0.078125`，
   触发单槽特判 → `7.8125%` 掉 1 个）

非雪球类（含**新冰球**）走普通路径，并保留两条替换特例：
圆石球抽到圆石 → 碎石；木球 → 橡木木板。

### 验证

- `BUILD SUCCESSFUL`，零编译错误；
- 五档分布独立验算：9 个测试点期望全中、概率和全 1、严格阶梯全成立；
- 两个配方 JSON 通过 `ConvertFrom-Json`，`ice_ball` 仍在 `balls/solid.json`；
- jar 部署后 MD5 校验一致，旧 1.2.3.6 已清。

**未实机核验**：红石球/冰球能否按新配方合成、各球碎裂的实际掉落量手感
（尤其雪球类是不是只掉核心、木球是不是只掉橡木）—— 只能进游戏看。
## 1.2.3.6 —— 木球配方产出减半 × 碎裂掉落统一橡木木板（2026-12-07）

### 一、木球配方产出 8 → 4

`data/rotation_craft/recipe/wooden_ball.json`：原料与摆法一字未动
（十字 5 格 `#minecraft:planks`），只把 `result.count` 从 `8` 改成 `4`。

理由：8 个产出配上「一颗球 = 一块木板」的碎裂掉落，
等于**5 块木板进、8 块木板出**，越碎越多 —— 之前圆石球也是同一类循环
（1.2.3.5 已把圆石球的掉落换成碎石堵掉）。减半后 5 进 4 出，不再正收益。

### 二、木球碎裂掉落统一成橡木木板

`BallShatterDrops.roll(...)` 里，紧跟圆石球特例之后加了一条：

```java
if (source == ModItems.WOODEN_BALL.get()) {
    item = Items.OAK_PLANKS;
}
```

**注意这条是无条件替换**，不像圆石球那条还要先判 `item == COBBLESTONE` ——
因为木球配方用的是标签 `#minecraft:planks`（任意木板），不放回抽取会从那堆候选里
随机挑一种，于是同一颗木球碎了这回掉橡木、下回掉云杉，看着像抽奖。
作者要求统一，所以只要来源是木球就一律换成橡木木板。

**概率与无放回规则完全没动**（仍 2 件 30% / 1 件 20% / 不掉 50%）。

三条路径自动覆盖：普通木球、组合球抽中木球部件、木流星锤 ——
它们最终都走同一个 `roll(...)`，且 `source` 都是 `WOODEN_BALL`。

### 验证

- `BUILD SUCCESSFUL`，零编译错误；
- `wooden_ball.json` 通过 `ConvertFrom-Json`，`result = rotation_craft:wooden_ball × 4`，
  pattern 仍是十字 `# / ### / #`；
- jar 部署后 MD5 校验一致，旧 1.2.3.5 已清。

**未实机核验**：木球配方实际产出是否 4 个、碎裂是否只掉橡木木板
（含组合球抽中木球部件、木流星锤两条路径）—— 只能进游戏看。
## 1.2.3.5 —— 圆石球掉碎石 × 修 JEI 流星锤崩溃 × 清 CHANGELOG 控制字符（2026-12-07）

### 一、圆石球破碎掉落改为碎石（作者新增需求）

`BallShatterDrops` 统一按工作台配方反查原料，圆石球的配方原料就是圆石 ——
于是碎了掉圆石，等于「一颗球换一块圆石」还能无限循环；而碎石 `rotation_craft:rubble`
本来没有任何来源（连带「有点石粒」成就与「雪球？」配方都拿不到料）。

改法：只在 `roll(...)` 抽取原料之后加一条替换 ——

```java
if (item == Items.COBBLESTONE && source == ModItems.COBBLESTONE_BALL.get()) {
    item = ModItems.RUBBLE.get();
}
```

**配方不动**（仍是 4 圆石 → 8 圆石球），**概率不动**（仍 2 件 30% / 1 件 20% / 不掉 50%）。

三条路径自动覆盖：普通圆石球、组合球抽中圆石球部件、圆石流星锤 ——
它们最终都走 `roll(...)`，且 `source` 都是 `COBBLESTONE_BALL`。

### 二、【P1】修 JEI 里 `rotation_craft:flail` 抛 NoSuchElementException

实机日志：

```
Found a broken recipe ... Recipe Id: rotation_craft:flail ...
java.util.NoSuchElementException at List.getFirst / ICraftingCategoryExtension.setRecipe:63
```

**根因**：`ICraftingCategoryExtension.setRecipe` 的默认实现会调
`holder.value().display().getFirst()`，而 `FlailRecipe` 继承 `CustomRecipe`、
**没有自己覆写 `display()`**（默认返回空列表）—— 于是 `getFirst()` 直接抛异常，
JEI 把整条流星锤配方当坏配方丢掉。

同文件的 `comboExtension` 覆写了 `setRecipe` 所以没事，`flailExtension` 没覆写，
这就是差异所在。

**改法**：

1. `flailExtension()` 补上 `setRecipe(...)` 覆写，不再依赖 `display()`：
   ```java
   gridHelper.createAndSetIngredientsFromDisplays(builder, getIngredients(holder), 2, 2);
   gridHelper.createAndSetOutputs(builder, flailResultDisplay());
   ```
2. 新增 `flailBallProbes()` —— 遍历 `BuiltInRegistries.ITEM`，收集所有
   `FlailItem.canBecomeFlail(probe)` 为真的球，**顺序固定**。
3. `anyBallDisplay()` 与新增的 `flailResultDisplay()` 都调 `flailBallProbes()`，
   写成 `SlotDisplay.Composite`：
   - 材料位：每个球一个 `ItemStackTemplate`
   - 产物位：每个球对应的 `FlailItem.of(probe)`，造不出来就退铁球流星锤兜底

**两个 Composite 必须用同一份列表、同一顺序** —— 否则 JEI 轮替「材料 → 产物」时
会对不上（显示木球却给出铁球流星锤）。所以两个方法都调 `flailBallProbes()`，不各写一套遍历。

### 三、【P2】清掉 CHANGELOG 里的 42 个 ASCII 控制字符

**这是我自己上一轮造的 bug。** 当时用 PowerShell 的**双引号** here-string 拼 CHANGELOG 内容，
而双引号 here-string 里反引号是转义符：

| 写进去的 | 被转成 | 后果 |
|---|---|---|
| `` `f `` | `0x0C` 换页 | `fufu.json` → `ufu.json`、`final` → `inal` |
| `` `a `` | `0x07` 响铃 | `assets` → `ssets`、`addCodes` → `ddCodes` |
| `` `b `` | `0x08` 退格 | `ball.grow` → `all.grow`、`break` → `reak` |
| `` `t `` | `0x09` 制表 | `this` → `his`、`takeOne` → `akeOne` |
| `` `v `` | `0x0B` 垂直制表 | `visible` → `isible` |
| `` `0 `` | `0x00` NUL | `0.20` → `.20` |

共 **42 个控制字符 + 17 处 TAB 断字**，整个文件因此被当成二进制文件。

已全部按上下文还原（控制字符 → 对应字母），并给任务点名的 5 行补回反引号包裹：
`fufu.json`、`flail_craft.json`、`flail_key`、`flail_bare`、
`assets/rotation_craft/items/flail.json`。

**逐字节校验：`[\x00-\x08\x0B\x0C\x0E-\x1F]` 命中 0，TAB 命中 0，归档版与 GitHub 版 MD5 一致。**

> **教训**：以后写含反引号的文本一律用**单引号** here-string（`@'...'@`，反引号在里面是字面量），
> 或者干脆用 `[System.IO.File]::WriteAllText` 直接落盘。

### 四、文档旧版本号残留

- `README.md`：`目前模组支持版本为26.2，NeoForge 26.2.0.88及以上。`
  → `26.3，NeoForge 26.3.0.119及以上。`
- `dist/说明.txt`：`NeoForge 26.3.0.51-beta` → `NeoForge 26.3.0.119+`

### 验证

- `BUILD SUCCESSFUL`，零编译错误；
- CHANGELOG 控制字符 0、TAB 0，两份 MD5 一致；
- jar 部署后 MD5 校验一致，旧 1.2.3.4 已清。

**未实机核验**：圆石球碎裂是否真掉碎石、JEI 里流星锤配方能否正常打开并轮替各种球、
「有点石粒」成就与「雪球？」配方是否恢复 —— 这几项只能进游戏看。
**JEI 那条是这次的重点**，请先确认点开流星锤配方不再报 `NoSuchElementException`。
## 1.2.3.4 —— 修复创建世界卡住（成就数据包）×慢速回归提前超时（2026-12-07）

### 一、【P0】修 4 个成就 JSON —— 创建世界卡在准备界面

实机日志 RegistryDataLoader 报 Failed to load registries due to errors，
世界根本进不去。两个独立原因：

**① minecraft:recipe_crafted 的条件字段在 MC 26.3 改名了**

RecipeCraftedTrigger 的 CODEC 里，条件字段由 "recipe_id" 改成 **"recipes"**
（值仍然可以是一个字符串）。我们 4 个成就全在用旧键名，导致**整个成就注册表解析失败**。

| 文件 | 改动 |
|---|---|
| combo_ball.json | 两处 "recipe_id" → "recipes" |
| `fufu.json` | "recipe_id": "rotation_craft:diamond_ball" → "recipes": ... |
| iron_ball_from_blocks.json | "recipe_id": "rotation_craft:iron_ball" → "recipes": ... |
| `flail_craft.json` | "recipe_id": "rotation_craft:flail" → "recipes": ... |

已全局扫过 src/main/resources/data/，**"recipe_id" 残留 0 处**。

**② 成就图标不能用走 ItemStack.CODEC 的组件**

MC 26.3 在**加载成就注册表时，物品的默认组件还没绑定**。
`flail_craft.json` 的图标里塞了
"rotation_craft:flail_ball": { "id": "rotation_craft:iron_ball", "count": 1 } ——
这个组件走 ItemStack.CODEC，那一刻解不出来，于是又一条解析失败。

删掉这一行，只保留 `flail_key` 与 `flail_bare`。
流星锤的物品模型 `assets/rotation_craft/items/flail.json` 本来就只依赖这两个键，
所以成就树里照样显示**铁球流星锤**，观感不变。

> 这条同时说明一件事：**其他写在 display.icon.components 里的组件也要小心** ——
> combo_ball.json 里那几个 combo_sources / combo_slot_N 都是简单类型（字符串 / int），
> 不经过 ItemStack.CODEC，所以没出事。

### 二、【P1】修慢速回归提前超时

1.2.3.3 给 BallPhysicsCore.homingToOwner0() 做了「慢速超时按倍率放宽」
（0.25 倍速 → 2400 刻），但漏了另一处：

`java
// BallProjectile.tickHomingReturn()  L157
boolean giveUp = this.homingTicks > RETURN_GIVE_UP_TICKS;   // 硬编码 600 刻
`

结果 0.25 倍速的球**飞满 30 秒就被提前放弃**，远距离根本回不了家 —— 磁引手环等于白戴。

**改法**：把放宽逻辑提成一个方法，两边统一调用，避免以后再各写一套：

`java
protected int returnGiveUpLimit() {
    double returnScale = this.effectiveReturnSpeed();
    if (returnScale <= 0.0D || returnScale >= 1.0D) {
        return RETURN_GIVE_UP_TICKS;                       // 600 刻
    }
    return (int) Math.round(RETURN_GIVE_UP_TICKS / returnScale);   // 0.25 → 2400 刻
}
`

BallPhysicsCore.homingToOwner0() 与 BallProjectile.tickHomingReturn() 都改成
this.returnGiveUpLimit()。

### 三、CHANGELOG 抬头修正

归档库 CHANGELOG.md 开头 6 行是 26.2 时代的旧抬头，与事实完全对不上
（写着「这是 26.2 版本线，当前主线」「26.3 线已冻结」「历史见 [26.3更多球]_More_Balls」）。
已整段改成 26.3 视角：本线是主线，26.2 已冻结，历史见 [26.2旋转工艺]_Rotation_Craft。

### 验证

- BUILD SUCCESSFUL，零编译错误；
- 4 个成就 JSON 全部通过 ConvertFrom-Json；全局 "recipe_id" 残留 0；
- jar 部署后 MD5 校验一致，旧 1.2.3.3 已清。

**未实机核验**：创建世界能否真的过准备界面、成就树里流星锤图标是否正常显示、
0.25 倍速的球远距离能否真的飞回来 —— 这三项只能进游戏看。
**第一条是这次的重中之重**，请优先确认「创建新世界不再卡住」。
## 1.2.3.3 —— 新物品「磁引手环」+ 回归机制改「速度倍率」体系（2026-12-07）

### 一、新物品：磁引手环（`rotation_craft:magnetic_bracelet`）

16×16 斜 45° 锻铁磁石手环（猫猫画的那张），堆叠上限 1，进本模组创造栏。

**作用**：让玩家投出的球「回家」。给球 **+0.25 回归速度**：

| 球的原本状态 | 有效回归速度 | 表现 |
|---|---|---|
| 不回归（无附魔无忠诚） | `0.25` | **以标准速度的 1/4** 慢慢飘回来 |
| 有【空气动力球】或【忠诚】 | `1.25` | **加速回归** |

**佩戴位置**：副手，或者 Curios 的 **手镯 `bracelet` / 手饰 `hands` / 戒指 `ring`** 三个槽位
（⚠️ 作者明确排除腰带 `belt`）。同时戴多件**不叠加** —— 判定侧只返回一次 0.25。

**零硬依赖**：本物品不 import 任何 `top.theillusivec4.curios.*`；
Curios 符号全关在新类 `MagneticBraceletCurioAccess` 里，
调用前先过 `BallPouchCurios.isLoaded()` —— 没装 Curios 时 JVM 根本不加载那个类，
不会 `NoClassDefFoundError`（与收纳袋同一套隔离架构）。

**配方**（有序，一次 1 个）：

```
I L I      I = 铁锭 (minecraft:iron_ingot)
I   I      L = 磁石 (minecraft:lodestone)
I B I      B = 铁块 (minecraft:iron_block)
```

**资产**：
- `assets/rotation_craft/items/magnetic_bracelet.json`（26.3 的 `items/` 新格式，不是旧的 `models/item` 直连）
- `assets/rotation_craft/models/item/magnetic_bracelet.json`（`minecraft:item/generated`）
- `assets/rotation_craft/textures/item/magnetic_bracelet.png`
- `data/curios/tags/item/{bracelet,hands,ring}.json`（`replace: false`）

中英 lang 各加 3 个键：物品名 + 功能说明 + 槽位提示。

### 二、回归机制重构成「速度倍率」体系

**改之前**：`private boolean returnToOwner` —— 只有「回归 / 不回归」两档。
**改之后**：`baseReturnSpeed` + `returnSpeedBonus` → `effectiveReturnSpeed()`。

数值规格（作者定稿）：

- 标准回归速度 = **`1.0`**；球默认基础回归速度 = **`0.0`（不回归）**
- 【空气动力球】与【忠诚】：`base = Math.max(base, 1.0)`，**两者不叠加**
- 磁引手环：出手瞬间 `bonus += 0.25`

**兼容**：保留 `setReturnToOwner(boolean)` 作为包装（`true` → base 抬到 1.0；`false` → base 与 bonus 一起清零），
`FlailHeadEntity` 等既有调用点一个字都没改。新增 `setBaseReturnSpeed(double)` / `addReturnSpeedBonus(double)`。

**关键实现细节**：

1. `addReturnSpeedBonus` 会自己把 `returnToOwner` 打开 ——
   否则「手环单独存在」时 base 仍是 0，`effectiveReturnSpeed()` 会因为 `returnToOwner == false` 返回 0，
   手环就等于没装。
2. `BallAmmo.createProjectile` 里原来的 `ball.setReturnToOwner(aerodynamic)` 改成
   `if (aerodynamic) ball.setReturnToOwner(true);` ——
   传 `false` 会把 base 与 bonus 一起清零，紧跟着加的手环加成会被吃掉。
3. **区分「真回归」与「附属弹落定兜底」**：
   - 忠诚 → `base = 1.0`
   - `multishotSide` → 只把 `returnToOwner` 置 true（拿区块票据 / 卡住兜底 / 水里替代落定这些回收体系的东西），
     **绝不给回归速度**；「不真的回家」仍由 `homingToOwner0()` 开头那条 `multishotSide` 判据负责，两条互不干扰。
4. **回归飞行速度整体缩放**：
   `Math.min(RETURN_MAX_SPEED, RETURN_BASE_SPEED + homingTicks * RETURN_ACCEL) * effectiveReturnSpeed`
   —— 起步速度、加速度、上限一起按倍率缩放，所以 0.25 就是标准 1/4、1.25 就是更快。
5. **慢速超时放宽**：`0 < eff < 1.0` 时兜底上限按 `round(600 / eff)` 放宽
   （`0.25` → `2400` 刻），避免 1/4 速球远距离飞到一半被误判超时放弃。
   `eff >= 1` 维持原 600 刻。
   > 说明：`RETURN_GIVE_UP_TICKS = 600` 这个常量**原来只定义、从没被用过**，
   > 本版才第一次真正拿它做兜底判断。

**判定时机**：只在**玩家出手那一刻**结算一次并写进球实体
（`BallThrowHandler.throwBall` 手扔 / `BallAmmo.createProjectile` 弩射），
**绝不做每刻全服扫球**。

**滚雪球**：子球带【忠诚】时走的是 `profile().loyalty()`，本版自动跟着新体系生效
（base 置 1.0），不与【空气动力球】叠加、可与手环 +0.25 叠加 —— 没有单独改代码。

### 三、贴图来源清理

`E:\ds用\_shots\for_ds_magnetic_bracelet\` 已整目录删除（含预览图），
贴图本体移进 `assets/rotation_craft/textures/item/magnetic_bracelet.png`（394 B）。

### 验证

- `BUILD SUCCESSFUL`，零编译错误；jar 1045 KB，部署后 MD5 一致（`EE5DAF34...`），旧 1.2.3.2 已清；
- jar 内 9 项新资产全部在包（贴图 / items json / model json / 配方 / 3 个 curios tag / 2 个新 class），条目总数 1158；
- 启动无崩溃，`Rotation_Craft 1.2.3.3` + `NeoForge 26.3.0.119` 正常加载；
- **无数据包解析错误**（新增的 recipe 与 3 个 curios tag 都被正常接受）；
- `rotation_craft` 无 ERROR/FATAL。

**未实机核验**：手环在创造栏里的外观与 tooltip；戴上后手扔 / 弩射的球是否真的回家、
1/4 速与 1.25 速的手感差异；Curios 三个槽位是否能正常放进去；
副手 + 饰品栏同时戴是否真的不叠加。这些只能进游戏看。
## 1.2.3.2 —— 跟进新 26.3 实例（NeoForge 26.3.0.119 / Curios 17.0.2）+ 修配置加载时序崩溃（2026-12-07）

### 一、跟进新测试实例

| 项 | 旧 | 新 |
|---|---|---|
| 测试实例 | `26.3测试` | **`26.3-NeoForge测试`** |
| NeoForge | 26.3.0.51-beta | **26.3.0.119** |
| Curios | 17.0.0-beta+26.3 | **17.0.2+26.3** |

gradle.properties 的 `loader_version` 升到 `26.3.0.119`。

> **jar 内容其实没变**：`build.gradle` 里 `loaderRange` 的算法是「四段式取前三段」，
> `26.3.0.119` 与 `26.3.0.51-beta` 都算成 `26.3.0`，所以展开到 `mods.toml` 的
> `versionRange="[26.3.0,26.4)"` 完全一样，Gradle 判定 up-to-date。
> 已核实 jar 内 `mods.toml`：`neoforge` 的 `versionRange="[26.3.0,26.4)"`、
> `minecraft` 的 `versionRange="[26.3,26.4)"`、`version="1.2.3.1"` —— 对 26.3.0.119 兼容。

### 二、修配置加载时序崩溃（真崩溃，不是我引入的假警报）

新实例上启动直接 FATAL：

```
java.lang.IllegalStateException: Cannot get config value before config is loaded.
  at net.neoforged.neoforge.common.ModConfigSpec.getRaw(ModConfigSpec.java:1244)
  at com.mcmodworkspace.rotationcraft.Config.defaultMeltThreshold(Config.java:844)
  at com.mcmodworkspace.rotationcraft.BallBehavior.init(BallBehavior.java:259)
  at com.mcmodworkspace.rotationcraft.RotationCraft.lambda(RotationCraft.java:56)
[Render thread/FATAL] Failed to wait for future Common setup, 1 errors found
```

**根因**：`RotationCraft` 构造函数里把 `BallBehavior.init()` 挂在 `FMLCommonSetupEvent` 上，
而 `init()` 一进去就要读 **12 处** Config（melt 阈值、雪球冷却、透视磁吸、转化概率、破坏额度…）。
1.2.3.0/1.2.3.1 用的 `ModConfig.Type.SYNCED` 要等服务器/客户端同步才加载，
那时 common setup 早就跑过了。

**修法**：`SYNCED` → **`STARTUP`**。
`STARTUP` 是 NeoForge 专给「注册 / 初始化期就得读」的配置类型，加载最早。

代价：改这些数值要重启才生效 —— 与 26.2 时代的 `COMMON` 行为一致，不是退步。

⚠️ 顺便修了类里那句已经不成立的旧注释（「挂在 COMMON 就永远不会撞上配置尚未加载」）。

**验证**：启动无崩溃、`Cannot get config value before config is loaded` 消失、
`rotation_craft` 无 ERROR/FATAL、`NeoForge 26.3.0.119` 正常加载、
配置文件 `config/rotation_craft-startup.toml`（20819 B）正常生成。

### 三、环境同步

- `C:\mcbuild\.shared\compat-jars\curios-26.3-neoforge.jar` 换成 **17.0.2+26.3**（422 KB）；
  **17.0.2 修好了 17.0.0-beta 那个 `ModConfig COMMON` 的崩溃** —— 启动日志已确认不再出现。
- `E:\ds用\MCmod编辑用\AGENTS.md`：部署目标与版本线表格改成 `26.3-NeoForge测试` / `26.3.0.119`。
- `_tools\deploy-to-game.ps1`：默认 `` 改成 `26.3-NeoForge` + 测试（保持纯 ASCII，CJK 仍走 `[char]` 转义）。
- `_tools\start-mc-26-3.bat`：按新实例 json 的 101 个库重新生成（fancymodloader 12.0.17、JarJar 0.5.3），
  `--version 26.3-NeoForge测试`、`--fml.neoForgeVersion 26.3.0.119`、`--assetIndex 34`；
  并补建了空的 `26.3-NeoForge测试-natives`（lwjgl 会自己往里面解压）。

### 验证

- `BUILD SUCCESSFUL`，零编译错误；
- jar `[旋转工艺] Rotation_Craft-1.2.3.2.jar` 1039 KB，部署后 MD5 一致（`13CB22F6...`），旧 1.2.3.1 已清；
- 启动无崩溃、本模组无 ERROR/FATAL。

**未实机核验**：配置项改了之后的实际游戏表现（STARTUP 类型下要重启才生效）——
这一条只能进游戏改配置、重启、再看数值。
## 1.2.3.1 —— 修双倍掉落刷资源漏洞 + 26.3 按键码取反 + 速度同步标记（2026-12-07）

### 一、修「球破碎双倍掉落」刷资源漏洞

BallPhysicsCore.burst() 里原本是**两套掉落同时生效**：

1. BallShatterDrops.roll(...) —— 从合成表无放回抽原料；
2. 紧跟其后又跑了一遍旧的 DiamondBallDrops.roll(...) 与 BallProfile.drops() 循环。

同一颗球碎了能拿到两份东西（配方原料 + 逐球写死的概率表），**等于刷资源漏洞**。

现在**只保留第 1 套**：破碎只走 BallShatterDrops 的合成表无放回抽取。
旧的 DiamondBallDrops.roll 与 drops() 循环整段移除，DiamondBallDrops 的 import 一并清掉。

保持不变的：

- **组合球**仍然先按等权重抽一个来源部件，再拿那个来源去抽合成表；
- **多重射击附属弹**（multishotSide）依然完全不掉落。

> ⚠️ 这一条推翻了我上一版（1.2.3.0）的判断。当时任务清单里有两条互相冲突的要求
> （「替换掉 drops() 循环」vs「附加掉落不要丢失」），我选择了保留 drops() 作附加，
> 结果就是双倍。现在按作者明确要求**只走一套**。

### 二、修 26.3 按键码取反（整理快捷键失灵）

26.3 的 KeyEvent 是 
ecord(@InputConstants.Value int key, int keycode, int modifiers)：

| 字段 | 含义 |
|---|---|
| key | **物理键码**，就是 InputConstants.Key.getValue() 那一套，与 TIDY_KEY 同源 |
| keycode | 另一套（布局相关） |

1.2.3.0 里写成了 keyCode = keyEvent.keycode()、scanCode = keyEvent.key() —— **取反了**，
导致改键或换键盘布局后整理快捷键直接失灵。现在改成
keyCode = keyEvent.key()、scanCode = keyEvent.keycode()。

### 三、补回速度同步标记

【破坏王】砸碎方块后 setDeltaMovement(scaled) 把速度降了 15%，
速度变了必须立刻同步给客户端。26.2 靠 hurtMarked = true，而 **26.3 把这个字段彻底删了**
（1.2.3.0 迁移时只能删掉那句，于是客户端看不到减速）。

26.3 的替代是 Entity.needsSync（public boolean needsSync，已 javap 核实存在），
现在补回 this.needsSync = true;。

### 四、加固 BallShatterDrops

- CACHE 由 HashMap 改为 **ConcurrentHashMap**（多线程/客户端线程安全）；
  清缓存已挂在 BallPhysicsCore.clearRuntimeCaches() 上（数据包重载 / 服务器切换都会走到）。
- 配方筛选加强：
  - **跳过 
ecipe.isSpecial()** —— 特殊配方没有固定摆法，抽不出可靠的原料槽位；
  - 排序权重改为 **先 
ank（ShapedRecipe 有序成型优先）再「原料槽位最少」**，
    避免未来把半成品 / 快捷配方误当主成型表。

### 五、清理

- 删掉两个误提交的备份文件（工程与 GitHub 各一份）：
  BallProjectile.java.bak-before-core-split、FlailHeadEntity.java.bak-before-extends；
- GitHub/dist/ 里删掉 26.2 遗留：[更多球] More_Balls-1.0.1.11-干净基线.jar、
  本模组适配Java版26.2，NeoForge26.2.0.88.txt；
- gradle.properties 第 4 行注释里的 [More_Balls] 残留改成 [Rotation_Craft]；
- 版本号 1.2.3.0 → **1.2.3.1**。

### 验证

- BUILD SUCCESSFUL，零编译错误；
- jar [旋转工艺] Rotation_Craft-1.2.3.1.jar 1039 KB，
  部署到 26.3测试\mods\ 后 MD5 校验一致（65B5CD72...），旧 1.2.3.0 已清；
- 归档 dist/ 与 GitHub/dist/ 都只留最新版。

**未实机核验**：破碎实际掉落（现在应该只掉配方原料那一份）、
整理快捷键在改键后是否真的生效、破坏王砸方块后客户端是否看到减速 —— 这三项要进游戏看。
## 1.2.3.0 —— 26.3 首个迁移版本（全量从 26.2 的 1.2.2.43 迁到 MC 26.3）

**这不是功能更新，是把整条版本线搬到 Minecraft 26.3 / NeoForge 26.3.0.51-beta。**

### 版本线

| 项 | 值 |
|---|---|
| Minecraft | 26.3 |
| NeoForge | 26.3.0.51-beta |
| Java | 25 |
| Curios | 17.0.0-beta+26.3（可选） |
| JEI | 31.9.0.58 |
| Jade | 26.3.5 |

### 26.2 → 26.3 实际踩到的 API 变化（共 9 类、56 处）

一开始任务清单只预判了 3 处（itemCopies()、InputConstants.Type、ModConfig.Type），
实际编译跑出来 **111 个错误、27 个文件**。逐个 javap 核实后按类修完：

1. **ChargedProjectiles.itemCopies() 返回 List → Stream**（BallAmmo）
   —— 改成 .filter(BallAmmo::isBall).findFirst().orElse(null)。
2. **InputConstants.Type.KEYSYM → Type.KEYBOARD**（5 处）
   —— BallPouchKeys / BallTidyButton ×2 / RadialMenuScreen / IpnSortProvider。
3. **Entity.invulnerableTime 从 public 字段改成私有** —— 18 处
   全部改用官方的 setInvulnerableTime(int) / getInvulnerableTime()。
4. **Player.drop(ItemStack, boolean) → 多了第三参 Prediction** —— 10 处
   —— 服务端权威路径统一传 Prediction.SERVER_ONLY。
5. **PoseStack.mulPose(Quaternionf) 被移除，只留 mulPose(Matrix4fc)** —— 7 处
   —— 改用 
ew Matrix4f().rotation(quat)。
6. **org.lwjgl.glfw.GLFW 从编译 classpath 上消失** —— 4 处
   —— 键盘常量改用 InputConstants.KEY_*；isKeyDown(Window,int) 变一参 isKeyDown(int)；
   鼠标按下改用 MouseHandler.isLeftPressed/isRightPressed/isMiddlePressed。
7. **ScreenEvent.KeyPressed.Pre 没有 getKeyCode()/getScanCode()** —— 4 处
   —— 改从 getKeyEvent() 拿 KeyEvent，用 keycode() / key()。
8. **InterpolationHandler 从类变成接口** —— FlailHeadEntity
   —— 改用 SteppedInterpolationHandler.create(this)；setInterpolationLength 已移除；
   父类的 getInterpolation() 变成 final，覆写删掉。
9. **ModConfig.Type.COMMON 被移除**（RotationCraft）
   —— 26.3 只剩 LOCAL / CLIENT / SYNCED / STARTUP，原 COMMON 对应 **SYNCED**。

另外还有一批零散改动：

- AbstractContainerScreen.getGuiLeft()/getGuiTop() → **getLeftPos()/getTopPos()**；
- LivingEntity.swing(InteractionHand) → **swing(InteractionHand, SwingAnimation, boolean)**；
- Entity.hurtMarked **字段被彻底移除**（3 处赋值删掉）；
- 
et.minecraft.world.entity.monster.EnderMan → **Enderman**（大小写）；
- 掉落数 Provider 拆包：
umber.ConstantValue/UniformGenerator → **
umber.ints.***，
  且 setRolls/setCount 要的是 **Holder<ContextIntProvider>**（用 Holder.direct(...) 包）；
- LootContext.getOptionalParameter → **getOptional**；
- SlotDisplay.TagSlotDisplay **不再接受裸 TagKey**，要绑定好的 HolderSet
  —— 用 BuiltInRegistries.ITEM.getTagOrEmpty + HolderSet.direct 转换；
- OrderedSubmitNodeCollector.submitModel(...) 去掉末位参数；
- EntityRenderer.getBoundingBoxForCulling(T) → **(T, float)**。

### 新增

- _tools/start-mc-26-3.bat：26.3 测试端的启动脚本（按该实例 json 的 100 个库生成）。

### ⚠️ 已知的上游问题（不是本模组）

**Curios 17.0.0-beta+26.3 自身在 26.3 上会崩**：

`
java.lang.NoSuchFieldError: Class net.neoforged.fml.config.ModConfig
    does not have member field 'net.neoforged.fml.config.ModConfig COMMON'
  at top.theillusivec4.curios.CuriosCommonMod.<init>(CuriosCommonMod.java:71)
`

它还在用 26.2 的 ModConfig.Type.COMMON（26.3 已移除，本模组已按上面第 9 条改成 SYNCED）。
本模组的日志里**没有**任何 
otation_craft 的 ERROR/FATAL —— 崩溃源在 Curios。
收纳袋的饰品联动是 compileOnly + ModList.get().isLoaded() 的优雅降级路径，
Curios 崩了不影响本模组本体启动；要进游戏实测请先把 Curios 移出 mods 目录。

### 验证

- BUILD SUCCESSFUL，零编译错误；
- 启动日志：[旋转工艺] Rotation_Craft 1.2.3.0 (rotation_craft) 正常加载；
- [tidy] 的 IPN 兼容日志正常输出；
- 本模组无 ERROR / FATAL。
## 1.2.2.43 —— 破碎掉落改为合成表无放回抽原料 + 清中键配置残留（2026-12-06）

> 猫猫已直接改好的内容**原样保留**：BallTidyButton 的 InventoryMenu.SHIELD_SLOT
> 副手槽判断、OFFHAND_GAP = 4、以及两张 12×12 贴图（239 B / 232 B）。本版没有覆盖它们。

### 一、球破碎掉落：从合成表无放回抽原料

**新建 BallShatterDrops**：不再逐球写死掉落表（原来每颗球一句 .withDrops(...)，
加新球要手工补表，漏了就是「碎了什么都不掉」），改成**反查它自己的工作台配方**。

- 扫服务端 MinecraftServer.getRecipeManager().getRecipes()，
  只认 CraftingRecipe（熔炉 / 切石机不算）；
- 产物怎么认：用每个 Ingredient 的第一个候选拼出合法 CraftingInput.of(3,3,stacks)，
  再 
ecipe.assemble(...) —— 26.2 的 Recipe 接口已经没有 getResultItem，
  这是唯一稳妥的「按产物反查」途径；
- 原料从 
ecipe.placementInfo().ingredients() 拿（26.2 的 PlacementInfo）；
- 标签 / 多选 Ingredient：从 ingredient.items() 的候选里**均匀随机取 1 件**当该槽位产出；
- 同一个球有多个配方时，取**原料槽位最少**的那个当标准成型主配方；
- 无配方 → 安全退化为不掉落（不猜、不抛异常）；
- 结果按产物 Item 缓存，BallPhysicsCore.clearRuntimeCaches() 里一并清（数据包重载后配方可能全变）。

**概率（作者确认的 100% 方案）**：抽 2 件 30% / 抽 1 件 20% / 不掉 50%。
两段式实现：先掷 0.30 决定 2 件；没中再掷 0.20 / 0.70 = 0.2857 决定 1 件，
于是绝对概率正好是 30% / 20% / 50%。

**无放回（关键）**：从展开后的槽位列表里抽 min(k, slots.size()) 个**不同**槽位，
每个槽位掉 1 件。所以潮汐球（配方里只有一个「海洋之心」槽位）抽 2 件时
也绝不可能掉出两个海洋之心。

**接入（BallPhysicsCore.burst()）**：

- 组合球仍按 comboSourceFor(profile) **等权抽 1 个部件源球**，再拿它跑 BallShatterDrops；
- multishotSide 依旧**完全不掉落**；
- ⚠️ **BallProfile.drops() 与 DiamondBallDrops 都保留了**，作为「配方之外的额外概率掉落」
  另跑一次。理由：14 颗球都写了 .withDrops(...)（铁球掉铁粒、红石球掉红石……），
  钻石球那套「递进互斥三段」（60% 4–6 钻石 / 20% 1–3 钻石 / 都没中才 80% 煤炭）
  也是 withDrops 表达不了的 —— 删了就是实打实丢内容。
  **这一条与任务清单「替换掉 drops() 循环」不同，是本轮的主动判断，已在下面单独说明。**

**接入流星锤（FlailHeadEntity.shatter()）**：原有「必定掉 1 根线」保持不变，
额外用 BallShatterDrops.sourceFor(this.getItem(), random) 取来源球
（组合球流星锤同样等权抽部件）再跑一次同一套判定。
sourceFor 之所以是 public —— comboSourceFor 在 BallPhysicsCore 里是 private，
流星锤调不到。

### 二、清中键配置残留

- TIDY_KEY 注册键由 "key.rotation_craft.tidy" 改为 **"key.rotation_craft.tidy_balls"**
  （默认仍是 GLFW_KEY_R、仍用 BallPouchKeys.NO_CONFLICT 非独占上下文），
  zh_cn.json / en_us.json 同步改名。
  **原因**：测试端 options.txt 里残留着旧版 key_key.rotation_craft.tidy:key.mouse.middle，
  它会覆盖代码默认值 —— 换键名后老端无需手删配置即立刻默认 R，中键也不再误触发整理。
- IpnSortProvider 加键码范围防护：新增 isValidKeyboardCode(code) =
  code > 0 && code <= GLFW_KEY_LAST，在 addCodes（读 IPN 键码时过滤）与
  handlesContainerKeyPress 开头各过一道 ——
  防止 libIPN 的 getKeyCodes() 里混进的**鼠标键码（负数）**被当成键盘键误匹配。
- 临时目录 E:\ds用\_shots\tidy_v2_check\ 已删除。

### ⚠️ 一处与任务清单不同的主动判断

清单写「替换原 DiamondBallDrops 特判与普通 BallProfile.drops() 循环」，
但同一份清单又要求「组合球的附加掉落……不要丢失」「对照 drops() 核查各球是否还有附加概率逻辑并保持一致」。
这两条冲突 —— 逐球写死的 drops() 恰恰就是那个「附加概率逻辑」。
**所以我的做法是：主掉落走 BallShatterDrops，drops() 与钻石球特判作为附加保留并另跑一次。**
这样既拿到「按配方抽原料」的新行为，又不会让铁球/红石球/钻石球这些既有手感凭空消失。
如果作者要的是「彻底只按配方掉、旧表全废」，说一声，删掉那一段即可。

### 踩到的坑

1. **两套配方 API 都变了**：ServerLevel.getRecipeManager() 不存在（26.2 只有
   
ecipeAccess()，返回的 RecipeAccess 拿不到配方列表），要
   level.getServer().getRecipeManager()；Recipe 也没有 getIngredients()
   与 getResultItem，得走 placementInfo().ingredients() + assemble(...)。
2. **PowerShell 多行单引号字符串在含 <b> 处解析崩了** —— 一整个补丁脚本在解析阶段就失败、
   一行都没执行。改成逐条 ReadAllText + 单行 Replace + 行号插入才做完。
3. **删除边界又算错一次**：burst() 里替换掉落段时把 broadcastEntityEvent / discard /
   comboSourceFor 一起删掉了，留下两个多余 }。回读现场后精确补回。

**验证**：BUILD SUCCESSFUL；启动无崩溃、无类加载/Mixin/贴图报错
（controlify 那条 ClassNotFound 是别的模组的探测噪音，与本模组无关）；
IPN 兼容日志正常；[旋转工艺] Rotation_Craft 1.2.2.43 正常加载；
静态自审 15 项全过（概率三档 / 无放回 / 标签随机 / sourceFor / burst 接线 /
drops 保留 / 钻石球保留 / multishotSide / 流星锤接入 / 保留线 / 清缓存 /
键名 / 猫猫两处改动保留 / IPN 防护）；
三处 jar 已替换；验证后已关闭 MC 与 cmd。

**未实机核验**：各球碎裂实际掉什么（尤其「配方扫描是否真能按产物反查到」——
这条只在运行时才能确认，日志里有 [shatter] 的 debug 输出可查）、
流星锤额外掉落、以及换键名后老端是否真的立刻回到 R 键。
**配方反查是本轮最大的不确定点**，如果实测发现某些球不掉东西，看
[shatter] xxx 的配方原料槽位 N 个 这条 debug 日志即可定位。
## 1.2.2.42 —— 整理球堆按钮重做 + 守恒修复 + 可改键与 IPN 兼容（2026-12-06）

### 一、按钮贴图、渲染、位置、白名单

- 搬入猫猫画的 **12×12** 两张图（tidy_button.png / tidy_button_hovered.png）到
  assets/rotation_craft/textures/gui/，暂存目录与预览图已删。
- **自绘图标**：Button 子类覆写 26.2 的 extractContents(GuiGraphicsExtractor, int, int, float)，
  按 isHoveredOrFocused() 选常态/高亮那张，
  graphics.blit(RenderPipelines.GUI_TEXTURED, tex, x, y, 0, 0, 12, 12, 12, 12) 1:1 渲染，
  挂 Tooltip。
  ⚠️ 26.2 里 extractWidgetRenderState 与 extractDefaultSprite 都是 **final**（javap 核实），
  所以自定义外观只能在 extractContents 里画，且不能调 extractDefaultSprite/Label。
- **只出现在生存物品栏与创造物品栏**：onScreenInit 只放行 InventoryScreen 与
  CreativeModeInventoryScreen，箱子 / 工作台 / 熔炉 / 切石机 / 收纳袋 / 铁砧一律不加。
- **位置改到副手槽正上方**：x = guiLeft + slot.x + (16-12)/2、
  y = guiTop + slot.y - 6 - 12（三分之一格 = 6px）。副手槽按
  slot.container instanceof Inventory && slot.getContainerSlot() == Inventory.SLOT_OFFHAND 动态查找。
- **每帧刷新**（ScreenEvent.Render.Pre）：实时跟随 guiLeft/guiTop，
  开关原版配方书导致面板平移时不会飘；创造物品栏在非 isInventoryOpen() 页签时
  visible = active = false。

### 二、整理球堆的守恒修复（四处吞球/刷球）

1. **BallClusterTidy 收集散球时拆多数量** —— count > 1 的受损球拆成独立单颗再进 loose，
   避免后面 withAdded / shrink 在多数量栈的边界上算错。
2. **putIntoSomeShell 建壳失败兜底** —— inventory.add(shell) 失败时，
   壳里已装的 created.size() 颗球 **ball.grow(returned) 退回**，并打 warn，
   由外层「放空位 / 掉脚下」的既有兜底接住。原来直接 
eturn false，那些球静默蒸发。
3. **收纳袋转运段**：改用 cappedSegment 截断到 tier.transitSlots()（不碰越界幽灵格），
   并对每个 ItemStack 做 copy() 深拷贝（防止与 BallPouchMenu 的容器缓存互相踩踏）。
   cappedSegment 由 private 放开为 public。
4. **clusterizeSegment 升级**：新增「第 0 趟」——把段内**已有球堆摊开**、受损散球也摊开
   （满耐久球不动），再统一重新装壳。原来第一行就是「本来就是壳 → 跳过」，
   于是壳之间永远不合并。配套新增 placeIntoSegment：先并同档壳，没位置就找空位新建，
   一壳满了继续找下一个 —— 绝不吞球。

**TidyBallsPayload 全量同步**：整理后无条件
inventoryMenu.broadcastChanges() + （若当前容器不是背包）containerMenu.broadcastChanges()，
创造模式再 inventoryMenu.sendAllDataToRemote() 强推完整快照。
原来只在 moved > 0 时刷一次当前容器 —— 只整理收纳袋、开着别的容器、
创造模式旧缓存覆写 这三种情况都会漏。

**AbstractContainerMenuMixin 双击整理两处吞球**：
- takeOne(shell) 取出后若 after == cur（装不进），原来直接 break ——
  那颗球已从壳里扣掉，静默蒸发。现在**先放回 shell 再 break**；
- 散球并入时按 after.size() - cur.size() 的**实际吸收数**扣减，
  只在 slot.getCount() <= added 时才设 EMPTY，否则 shrink(added)。
  原来无条件清空整格，多数量散球只被吸收一部分时会吞掉剩下的。

### 三、快捷键解除静默 + IPN 兼容

- 删掉 TIDY_ON_MIDDLE_ENABLED = false 静默开关。
- TIDY_KEY 改为 InputConstants.Type.KEYSYM + **GLFW_KEY_R**，
  沿用非独占上下文（BallPouchKeys.NO_CONFLICT），玩家可在「控制 → 按键绑定」自由改键。
  lang 文案去掉「（中键）」：整理球堆 / Tidy Ball Clusters。
- 触发改为 **ScreenEvent.KeyPressed.Pre + ScreenEvent.MouseButtonPressed.Pre**，
  删掉旧的 ClientTickEvent 与 InputEvent.MouseButton.Pre 两条路径
  （consumeClick() 在容器界面里收不到按键，那正是「按 R 没反应」的根因）。
  前置条件：有玩家、是 AbstractContainerScreen、**当前没有 EditBox 聚焦**（在搜索框打 r 不整理）、
  匹配玩家绑定的键。
- 新建合并桥接层：
  - client/compat/ExternalSortProvider —— 通用接口（modId / isAvailable /
    handlesContainerKeyPress / handlesContainerMousePress / isExternalKeySameAs /
    onExternalSortTriggered）；
  - client/compat/BallTidyCompat —— 注册表 + **延迟 4 刻**执行 + 防抖；
  - client/compat/IpnSortProvider —— IPN 适配（**零硬依赖**，ModList 探测 + 纯反射）。

**IPN 类名是从测试端 jar 里 javap 出来的，不是猜的**：

`
InventoryProfilesNext-neoforge-26.2-2.3.8.jar
  org.anti_ad.mc.ipnext.config.Hotkeys
    public static final Hotkeys INSTANCE
    getSORT_INVENTORY() / getSORT_INVENTORY_IN_COLUMNS() / getSORT_INVENTORY_IN_ROWS() → ConfigHotkey
libIPN-neoforge-26.2-6.9.0.jar
  org.anti_ad.mc.common.config.options.ConfigHotkey
    getMainKeybind() → MainKeybind
    getAlternativeKeybinds() → List<AlternativeKeybind>
  org.anti_ad.mc.common.input.IKeybind
    getKeyCodes() → List<Integer>
`

**合并策略**：绝不拦 IPN 的按键（让它照常排背包），本模组只登记延迟整理，
4 刻后再发包 —— 那时 IPN 的 ContainerClicker 槽位交换包已全部落地。
若本模组按键与 IPN 整理键重合（玩家没单独改绑），跳过立即发包，避免一次按键整理两遍。

聊天记录里看到的实机日志（启动即确认生效）：

`
[tidy] 已解析 Inventory Profiles Next 的整理按键（反射，无硬依赖）
[tidy] 检测到 inventoryprofilesnext，已将整理球堆合并至其整理背包按键
`

### 踩到的坑

1. **KeyMapping.matches(int,int) 与 matchesMouse(int) 在 26.2 都不存在** ——
   javap 核实后改成 matches(KeyEvent) / matchesMouse(MouseButtonEvent) 签名，
   但最终直接用 TIDY_KEY.getKey().getValue() 比键码，不依赖那两个记录类。
2. **BallPouchTier.of(ItemStack) 不存在** —— 实际是 BallPouchItem.tier(ItemStack)。
3. **两次「删除边界算错」**：putIntoSomeShell 的兜底插入多留了一个 }；
   takeOne 那段把 setContents / any / changed 三行覆盖掉了（编译过但逻辑缺了）。
   都是回读现场后补回的 —— **行号插入必须回读整段，不能只看自己的日志**。

**验证**：BUILD SUCCESSFUL；启动无崩溃、无类加载/Mixin/贴图报错；
IPN 兼容日志按预期输出；[旋转工艺] Rotation_Craft 1.2.2.42 正常加载；
jar 内 1147 条目，两张按钮贴图与四个新类全部入包；
静态自审 15 项全过（静默开关归零 / 默认 R / KEYSYM / 双界面白名单 /
extractContents / 副手槽 / 每帧刷新 / Screen 事件 / EditBox / sendAllDataToRemote /
拆多数量 / 壳满兜底 / cappedSegment / takeOne 放回 / 精确 shrink）；
三处 jar 已替换；验证后已关闭 MC 与 cmd。

**未实机核验**：按钮在生存/创造背包里的实际位置与悬停效果、切页签是否真的消失、
开关配方书时是否跟随、按 R（以及与 IPN 同键时）的整理行为、
整理前后球数是否严格守恒 —— 这些只能进游戏实测。
## 1.2.2.41 —— 收纳袋改名 + 副手供弹修复 + 概率保底统一架构（2026-12-06）

### 一、收纳袋改名

lang/zh_cn.json 的 7 个物品名去掉「魔丸」：黑曜石 / 铁质 / 金质 / 下界合金 / 皮革 /
绿宝石 / 钻石 + 「收纳袋」。**物品注册 ID（*_ball_pouch）一个没动**，存档兼容不受影响。

顺手把 8 个 java 文件 javadoc 里的同名词也同步了（那是开发者注释，不是玩家 UI 文本）。
全局「魔丸收纳袋」残留已归零。

### 二、副手收纳袋供弹（生存模式不能上弹）

**根因**：CrossbowItem.use()（26.2 源码 L71）会先判
!player.getProjectile(itemStack).isEmpty()。副手收纳袋不在弩的合法弹药 predicate 里，
于是：

- **创造模式**：Player.getProjectile() 找不到合法弹药时会兜底返回默认箭（非空）→
  允许进入蓄力 → 下一 tick borrowFromPouch 能接管，所以看起来正常；
- **生存模式**：返回 EMPTY → use() 直接 FAIL，**根本进不去蓄力状态**，
  borrowFromPouch 永远触发不了。诸葛连弩连发判空撞同一个问题。

**两处改动**：

1. BallAmmoAutoLoader.onGetProjectile 监听 LivingGetProjectileEvent
   （Player.getProjectile() 正是它的触发点，是官方扩展点，不用再加 Mixin）：
   副手是收纳袋 + 已在轮盘选弹药 + 袋里确实有该种球 →
   event.setProjectileItemStack(wanted.copyWithCount(1))。
   **双端都放行**（客户端也要能进蓄力），但这里只给<b>占位副本</b>、<b>绝不扣袋</b>。
   没选弹药 / 袋里没货 → 完全不介入。

2. 新增 BallAmmoAutoLoader.ensureBorrowedFromOffhandPouch(Player)（仅服务端），
   在 CrossbowItemMixin.rotationcraft（tryLoadProjectiles HEAD）
   里先调一次。**防的就是瞬发 / 极高快速装填**：那种情况在 PlayerTickEvent.Post
   之前就装填完了，副手还是袋子本身，原版 draw() 会消耗占位副本 ——
   不兜底就是「袋子没扣、球却装进去了」的白嫖。

### 三、概率与保底统一架构

**原来**：32 位位掩码 + 巨大 switch + 固定 int[32] 保底数组，
组合类词条（【粘附】）还得自己在外面写一段裸随机 —— 享受不到保底，
而且加一条超出 32 的词条会静默失效。

**新建两个类**：

- BallTraitPity：保底记账改成 ConcurrentHashMap<UUID, Map<String, Integer>>，
  **无词条数量上限**。pityLimit(chance) = max(1, round(1/p × 1.5))；
  
oll(owner, random, traitKey, chance) —— chance<=0 直接 false 不碰计数、
  >=1 必中并清零、0<x<1 走保底或随机；命中清零、未中 +1、全归零移除 UUID。
- BallChanceTrait：声明式注册表。每条概率词条一行，两种标准模式：
  FRACTION_BY_PART（份数均分，21 条既有词条）与
  PROFILE_CHANCE（直接读 BallProfile 概率字段，【粘附】【滋养】）。

**接入**：

- 
ollTraitsOnce() 改成遍历 BallChanceTrait.PER_THROW，全部经 BallTraitPity.roll。
  FRACTION_BY_PART 的结果仍写回 FIRED_TRAITS 位掩码（traitFired(int) 语义不变）；
  新增 profileChanceOf(trait) 处理 PROFILE_CHANCE 那类。
- **【粘附】正式纳入**：BallChanceTrait.STICK（PROFILE_CHANCE + comboOnly + PER_THROW），
  删掉原来手写的裸随机段 —— 现在它和所有词条共享同一套伪随机保底。
- **【滋养】接入**：BallExtraTraits.nurture 不再 
extDouble，
  改调 BallTraitPity.roll(owner, owner.getRandom(), BallChanceTrait.NURTURE.id(), chance)。
- 顺手修 mergedProfile() 的短路判断，补 && sub.stickChance() <= 0.0D ——
  漏了它，滚雪球滚入纯粘液球时会被当成「没有可叠加的词条」直接跳过。
- 删掉废弃的 TRAIT_MISS_STREAKS 字段与旧 pityLimit(float) 方法（全仓库引用归零）。

### ⚠️ 我这一轮的严重失误（如实记录）

给 BallPhysicsCore.java 做批量替换时，一次 .Replace() 调用写成了三参数
（PowerShell 没有那个重载），异常让 $t2 变成 
ull，随后
WriteAllText(, ) **把整个文件写成了 0 字节** —— 5454 行的主文件被清空。

好在那一版的改动都还没提交，HEAD（1.2.2.40）是完整的：
用 git cat-file blob HEAD:<path> + cmd 字节重定向把文件原样恢复（290868 B / 5454 行），
然后<b>逐条重做</b>这一轮对该文件的三处改动（
ollTraitsOnce 重写、clearRuntimeCaches、
mergedProfile 短路判断）。最终内容与预期一致，编译通过。

**教训**：WriteAllText 之前必须先确认变量非 null；
批量替换一律分开写、不要在一次调用里塞多段拼接。

另外这轮还犯了两次「删除边界算错」：删 pityLimit 时把 javadoc 劈成两半、
替换 
urture 时把 if 的闭合 } 和 addEffect 一起吞了。都是回读现场后精确修回的。

**验证**：BUILD SUCCESSFUL；启动无崩溃、无新架构相关报错
（NoSuchMethod/NoSuchField/Mixin/BallTraitPity/GetProjectile 全无）；
[旋转工艺] Rotation_Craft 1.2.2.41 正常加载；jar 内 1140 条目，
BallTraitPity / BallChanceTrait 均已入包；静态自审 11 项全过
（新类打包 / 旧保底残留归零 / rollTraitsOnce 接线 / nurture 接线 /
mergedProfile 补漏 / onGetProjectile / ensureBorrowed / Mixin 兜底）；
三处 jar 已替换；验证后已关闭 MC 与 cmd。

**未实机核验**：收纳袋新名称在物品栏/成就里的显示、生存模式副手袋能否正常拉弩上膛、
诸葛连弩连发是否断档、【粘附】【滋养】的保底是否真的第 6 次必中 ——
这些只能进游戏实测。

### 四、收纳袋全套 7 张新贴图（追加）

猫猫重绘的 16×16 新图从 E:\ds用\_shots\for_ds_pouch_textures\ **移动覆盖**到
assets/rotation_craft/textures/item/：

| 文件 | 旧 | 新 |
|---|---|---|
| ball_pouch.png | 206 B | 404 B |
| iron_ball_pouch.png | 207 B | 384 B |
| gold_ball_pouch.png | 206 B | 405 B |
| emerald_ball_pouch.png | 206 B | 420 B |
| diamond_ball_pouch.png | 208 B | 422 B |
| obsidian_ball_pouch.png | 206 B | 400 B |
| netherite_ball_pouch.png | 206 B | 398 B |

全部先校验尺寸为 **16×16**（读 PNG 的 IHDR 宽高）再落盘。
暂存目录与预览图 all_pouches_preview.png 已删除，不留占位。

**验证**：重建后逐一确认 jar 里这 7 个条目的字节数是新图（≥380 B，旧图 206~208 B）；
启动无崩溃、无 Missing texture 报错；[旋转工艺] Rotation_Craft 1.2.2.41 正常加载。

**未实机核验**：7 个收纳袋在物品栏、手持、HUD 与成就界面里的实际观感。


## 1.2.2.40 —— 【粘附】压【穿透】+ 回响球穿透 999 + 尖啸受生物阻挡 + 粘附球形冲击波（2026-12-06）

### 一、【粘附】与【穿透】互斥

TraitKey 新增 PENETRATION，规则表加 (STICK, PENETRATION)，

esolve 的收集段 / isTraitActive / clear 三处同步补上。
BallTooltip 的【穿透x】按 suppressed 加删除线，与智慧/善良/磁吸/移形换位同一口径。

理由：球一旦吸附就不再飞行，穿透失去意义。

### 二、回响球【穿透 999】+ 修 byte 溢出

**先修的那个坑**：PIERCE_LEVEL 原来是 EntityDataAccessor<Byte>，
(byte) 999 == -25 —— 回响球的【穿透 999】会直接变成负数，组合球拆出来的 499/249 同理。

改成 EntityDataAccessor<Integer> + EntityDataSerializers.INT，
getPierceLevel() / setPierceLevel(int) 全改 int，
getPierceLevel() 里那句 Math.min(127, ...) 的截断一并去掉。

顺带清掉两处 (byte) 强转：BallAmmo、FlailItem。
（没有 NBT 读写 —— 这个值只在 EntityData 里，不落盘。）

ModItems.ECHO_BALL 加 .withPenetration(999)。注意它和原有的
.withFlag(FLAG_PIERCE) 是<b>两件事</b>：位标志决定「这一趟【穿透】是否生效」，
数值决定「能穿几个」。流星锤自动继承内嵌球的 profile。

### 三、【尖啸】路径受生物阻挡

根因：shriek() 只用 level.clip(...) 测方块，**完全无视路径上的生物** ——
于是带【粘附】的回响-粘液球直接穿怪飞走，永远粘不到怪身上。

改法：
- 开头算 pierceBudget = Math.max(0, ball.getPierceLevel())
  （getPierceLevel() 内部已经做了「同步位优先、否则回退 profile().penetration()」，
  等价于取 max，不用把 profile() 开成 public）；
- 每段在 cursor → end 的 AABB 内扫实体（排除 owner / 死亡 / 不可选中 / 球自己），
  用 getBoundingBox().inflate(0.3D).clip(...) 求交点，按离 cursor 的距离排序；
- 有额度就 pierceBudget-- 穿过去；没额度就截断在该实体处，记 blockedEntity。

**与【粘附】协同**：本趟粘附已掷中（新增 isStickReadyForAttach()）且这一段被挡住 →
shriekSegment 照常结算该段（shriekSegment 本身对落点不施击飞）→
新增 tryStickAt(level, hitPos, blockedEntity) 进吸附 → **
eturn，不调 shriekLand**
（那会把球挪到落点，一挪就脱离吸附）。

### 四、【粘附】触发的【尖啸】改成球形冲击波

新增 BallExtraTraits.shriekImpactOnly(ball, level, center, armorPiercing, pinnedEntityId)：
- 只放落点音爆 WARDEN_SONIC_BOOM + shriekBurst 球形粒子；
- 半径 Config.shriekImpactRadius() + bodyPad 内的存活生物结算落点伤害 + applyShriekEffects；
- **不发射直线音波、不调 shriekLand 改球位置、不施加任何击飞**。

stickStrike 的【尖啸】分支改调它，并把 stickTargetEntityId 传进去。
另外在结算直接球伤时也做了「受伤前记速度、受伤后写回」——
原版受伤带击退，粘附每刻都判一次会把目标一点点顶出去、球又拉回来，表现就是抖。

### 踩到的坑

1. **行号写入覆盖了相邻字段** —— 改 PIERCE_LEVEL 那两行时把 WEIGHT 的定义冲掉了，
   编译报「找不到符号 WEIGHT」。补回后才通过。
2. **同一段被插了两次** —— 给「直接球伤」插保速代码时，原来的 hurtServer 行没删干净，
   变成调两次 hurtServer、且 invulnerableTime = 0 丢了。整段重写才修好。
   **教训：行号插入必须先确认要删的那几行索引，插完立刻回读整段。**
3. **lambda 捕获不到循环变量** —— cursor 在循环里被重新赋值，不是 effectively final，
   排序 lambda 编不过。加 final Vec3 segStart = cursor; 副本解决。
4. **profile() 是 private** —— BallExtraTraits 调不到，改用 getPierceLevel()。

**验证**：BUILD SUCCESSFUL；启动无崩溃、无类型/同步相关报错
（NoSuchField/NoSuchMethod/Mixin/ClassCast 全无）；
[旋转工艺] Rotation_Craft 1.2.2.40 正常加载；静态自审 11 项全过
（PIERCE_LEVEL 类型 / (byte) 归零 / 穿透 999 / 互斥规则 / 删除线 /
pierceBudget / 实体阻挡 / 粘附协同 / shriekImpactOnly / stickStrike 接线 / 保速）；
三处 jar 已替换；验证后已关闭 MC 与 cmd。

**未实机核验**：回响球在物品栏是否显示【穿透 999】、完整回响球发射尖啸是否真能穿怪直达、
回响-粘液组合球撞怪时是否真的粘上去而不是飞走、粘附期间的球形冲击波手感与是否还会抖 ——
这些只能进游戏实测。
## 1.2.2.39 —— 修【粘附】词条消失 + 补方块吸附 + 耐久改 5（2026-12-06）

> **这一版修的三条全是我 1.2.2.37/38 自己写出来的疏漏**，不是新需求。

### 一、【粘附】词条在两处彻底消失

**① hasStick() 又变回了旧判据**

BallBehavior:1255 还写着 
eturn hasFlag(FLAG_STICK); —— 而 1.2.2.37 已经把
【粘附】改成 double stickChance、并明确标注 FLAG_STICK 废弃。
于是 hasStick() 永远 false，连带 Tooltip、BallTraitConflicts 的互斥表、
物理层 isStickActivated() **全部瘫痪**。

改成 
eturn stickChance > NOT_STICK;，并把废弃的 FLAG_STICK 常量连同它的
javadoc 整块删掉（全仓库 grep 已归零）。

**② BallTooltip 里【粘附】被包进了 if (detailed)**

if (profile.hasStick()) 整块落在 if (detailed) { ... } **里面** ——
不按 Shift 就完全看不见。把 if (detailed) 的闭合 } 提前到「弹性」块结束处，
【粘附】于是回到外层：**无论激活与否、无论按不按 Shift 都常显**
（未激活时词条名划掉，激活后正常显示）。

### 二、撞方块永远不吸附 + 概率被反复重掷

**① 吸附拦截写错了方法**

原来那句在 onHitEntity 里 —— 而**方块碰撞走的是 onHit 的 BLOCK 分支**，
两者是不同的回调，所以球撞方块永远不会吸附。

移到的正确位置：**onHit 顶部、homingBack 早退之后**，
脉冲 / 尖刺 / 破坏王 / 点金 / 弹射 / 碎裂全在它后面。这里一个入口覆盖两种碰撞
（onHit 的 super.onHit 才会走到 onHitEntity，所以在顶部 return 就把两者一起挡了）。

- 狼仍然优先：目标是 Wolf 时不吸附，让 DogBallBehavior.tryIntercept 去处理；
- **非生物实体也能吸了**：原来 if (!(target instanceof LivingEntity)) return false;
  把矿车 / 船 / 盔甲架全排除了，改成 !target.isAlive() || target.isRemoved()；
- **方块锚点沿面法线外推 0.125**：原来是直接用球当前位置，球体嵌进方块里面发黑，
  改成 blockHit.getLocation().add(dir.getUnitVec3().scale(0.125D))。

**② 概率掷骰改成「每趟一次」**

原来掷骰写在 beginStick 里，而 beginStick 每次碰撞都可能被调到 ——
同一颗球连续反弹就是**反复重掷**，概率被放大成「迟早会中」。

改成：
- 新增 stickRolled / stickTriggered 两个字段；
- 在 
ollTraitsOnce() 里**一次性掷定**（服务端，每趟投掷只跑一次），
  位置放在 ownedTraits() 判空**之前** —— 因为【粘附】不是 TRAIT_* 位，
  一颗只有粘附的球 owned 是 0，放后面就永远掷不到；
- isStickActivated() 改读 stickTriggered；
- beginStick 里的掷骰整段删掉。

于是「含 1 份粘液四分之一球 = 25%」这条规则才真正成立：**每趟投掷掷一次，
掷中就第一次碰撞吸附，掷不中整趟正常弹射、不会在后续反弹里补掷**。

### 三、每次判定的耐久消耗 2 → 5

consumeDurability("粘附", 5)，相关注释里的「2 点耐久」全部同步。
Config 里没有粘附专用的配置项，无需改默认值。

### 踩到的坑

1. **跨行 here-string 替换在 CRLF 文件上又失效了**（这一轮 4 处锚点全没匹配）——
   改用行号定位 + 单行替换才成功。这个坑 AGENTS 里记着，我又踩了一次。
2. **替换 if (!(target instanceof LivingEntity)) 时把 
eturn false; } 一起删了**，
   于是 if 后面直接接赋值语句，detachFromStick 那行报「非法的表达式开始」。
   补回后才编译通过。
3. **先构建后才发现还有 2 处「扣 2 点」注释** —— 修完重新构建了一次。
   教训：**注释同步要在构建之前查干净**，不然要多跑一遍完整构建。

**验证**：BUILD SUCCESSFUL；启动无崩溃、无 NoSuchField/NoSuchMethod/Mixin 报错；
[旋转工艺] Rotation_Craft 1.2.2.39 正常加载；静态自审 10 项全过
（hasStick 概率判据 / FLAG_STICK 归零 / Tooltip 层级 / onHit 顶部拦截 /
旧拦截已删 / stickTriggered 掷骰 / 非生物实体 / 锚点外推 / 耐久 5）；
三处 jar 已替换；验证后已关闭 MC 与 cmd。

**未实机核验**：不按 Shift 悬停完整粘液球与组合球时【粘附】的实际显示、撞方块/矿车时是否真的吸附、
每趟投掷的概率分布是否符合 25/50/75/100%、每刻扣 5 点耐久的碎裂节奏 ——
这些只能进游戏实测。
## 1.2.2.38 —— 球堆立体厚度 + 【粘附】无敌帧守卫（2026-12-06）

> 补齐 1.2.2.37 遗留的两个模块。

### 八、球堆手持的立体厚度

**根因**：BallClusterSpecialRenderer.drawQuad 只提交正面（z=8.5）与背面（z=7.5）两张平面 ——
侧看就是两张纸。

**做法：直接复用弩那边已经调通的 ComboChargeBallRenderer.drawSideFaces**（改成 public）。

⚠️ **没有重写原版的 bakeSideFaces** —— 读了 
et.minecraft.client.resources.model.cuboid.ItemModelGenerator
的源码（bakeSideFaces / getSideFaces / checkTransition，逐条核对了邻居透明判定、UV 内缩 0.1、
y 翻转、z 从 7.5 到 8.5），但**弩那边的注释记着这条路试过六七版都对不上** ——
minecraft:special 的提交管线与 item/generated 的烘焙流程不同，最后作者拍板用「每个不透明像素
一个小立方体」（六面齐全，侧面/底面都不会缺）。那份已经验证过，同一套直接用。

配套：
- 新增 PIXELS / COMBO_PIXELS 两个像素缓存。普通球走 
eadTexture 读一次；
  组合球在 composedComboTexture 里把 canvas 存进来（canvas 归 DynamicTexture 持有，**只存引用不 close**）。
- clearCache() 里把自己读出来的那份 close() 掉。

**蓄力缩放改成绕中心**：原来是裸 poseStack.scale(s,s,s)（以原点为心），放大时球整体往右下漂。
现在 translate(8,8,8) → scale → translate(-8,-8,-8)。

### 六、【粘附】无敌帧守卫

**先核实了事实**（不是照清单抄）：

- Entity.invulnerableTime 是 **public int**（javap -p 确认，在 Entity 里不在 LivingEntity 里）；
- LivingEntity.INVULNERABLE_DURATION = 20；
- hurtServer（26.2 源码 L1270-1293）的逻辑是
  if (invulnerableTime > 10.0F && !BYPASSES_COOLDOWN) { if (damage <= lastHurt) return false; ... }，
  事后 invulnerableTime = damageContainers.peek().getPostAttackInvulnerabilityTicks()。

**所以修法比清单写的更短**：

- 新建 BallStickDamageGuard，挂 LivingIncomingDamageEvent：
  event.getEntity().invulnerableTime = 0（无视现有无敌帧）+
  **event.setInvulnerabilityTicks(0)**（不产生新的无敌帧 —— 原版事后读的就是它）。
- ⚠️ **没有用清单里「记录旧值 / LivingDamageEvent.Post 恢复」那套**：
  setInvulnerabilityTicks(0) 是 NeoForge 开出来的官方扩展点，比跨事件存 Map 再恢复更短、
  也没有时序缝隙（LivingDamageEvent.Post 只在伤害真的落地时才发，被闪避/免疫时压根不发，Map 会漏）。
  按项目「侵入手段优先级」那条，能用官方扩展点就不绕。

**「这是粘附伤害」怎么认**：
- BallPhysicsCore.IN_STICK_STRIKE（ThreadLocal<Boolean>）：stickStrike 整段 try/finally 置真，
  期间**任何**伤害都算 —— 直接 hurtServer、引雷闪电、熔融烧伤、当场射出的锥子；
- **尖刺锥子晚几 tick 才命中**（那时 ThreadLocal 早清了），所以 DripstoneShard 加了 fromStick 标记，
  在 shootSpikes 创建锥子那一刻读 ThreadLocal 打上，命中时由守卫读它。

**补齐击中类词条**：吸附实体时现在与普通命中完全一致 —— 魔法、敛财、招蜂引蝶、封印、尖刺、金光闪闪
（猪灵不结仇），加上原有的引雷/感应/照明/透镜/尖啸/滋养/熔融。
⚠️ 这里**不走 traitFired()** —— 那个是「本趟投掷掷一次骰决定生不生效」，而粘附的语义是
「每次判定都强制生效一次」，所以直接读 profile。

### 踩到的坑

1. **NativeImage 的包名猜错了**（写成 
et.minecraft.client.renderer.texture.NativeImage，
   实际是 com.mojang.blaze3d.platform.NativeImage）。
2. **删多余方法时删坏了结构** —— 我先把 shootSpikes 的 fromStick 重载写成 AABB 前后对比（多余），
   删它时只删了方法体留下了半截签名，BallExtraTraits:1046 报「此处不允许使用修饰符 public」。
   后来改成「shootSpikes 本体创建锥子时直接读 ThreadLocal」—— 那才是正解，同步创建，守卫还在。
3. **int snowballRolls 那行被覆盖丢失**（1.2.2.37 那轮留下的账，已记在上一版 CHANGELOG）。

**验证**：BUILD SUCCESSFUL；启动无崩溃、无守卫相关报错（NoSuchField/NoSuchMethod/Mixin 全无）；
[旋转工艺] Rotation_Craft 1.2.2.38 正常加载；三处 jar 已替换；验证后已关闭 MC 与 cmd。

**未实机核验**：球堆侧看厚度的观感、蓄力放大时是否还会漂、粘附每刻判定是否真的每刻都打中
（invulnerableTime 归零后应当如此）、粘附期间目标是否真的不再获得任何无敌帧保护 ——
这些只能进游戏实测。静态检查只能证明代码路径与 API 用法正确。
## 1.2.2.37 —— 3D 建模接入 + 冰球右下贴图 + 切石机多产物 + 【粘附】概率化（2026-12-06）

### 已完成（7 个模块）

**一、搬运 13 个资产**

`E:\ds用\_shots\for_ds_1.2.2.37\` 下 13 个文件全部 Move 到位，暂存目录已删除：

- `textures/block/ball3d/{slime,ender_pearl}.png`（新增）
- `textures/item/ice_ball_quarter_4.png`（覆盖，补全右下外沿 6 像素）
- `models/item/ball3d_{slime,ender_pearl}*.json`（10 个：整球 + q1..q4）

**二、Ball3DModels 接入 slime / ender_pearl**

- `KEYS` 追加 `"slime", "ender_pearl"`（18 → 20）；
- `keyOf` 在原命名空间硬拦<b>之前</b>加原版球识别：
  `stack.is(Items.SLIME_BALL) → "slime"`、`stack.is(Items.ENDER_PEARL) → "ender_pearl"`。
  这段只影响球实体（BallProjectile / FlailHeadEntity / 组合球象限拼装）——
  原版自己扔的末影珍珠是 `ThrownEnderpearl`，根本不问到这里；
- 注释里「17 份模型」全部更新为 20。

**三、combo_ball.json 的 fallback 分支补 when:19**

原来 `"when": 19` 只有 4 处（gui 主分支），fallback 的 4 层 select 全漏。
补齐后**主分支与 fallback 各 4 处，合计 8 处**，非 GUI 上下文下冰球分量不再退回木球。

**四、切石机 Shift 多产物**

**已核实** `Inventory.add(ItemStack)` 的字节码：非 damaged 分支走
`itemStack.setCount(this.addResource(...))`，成功时把传入栈清成 0；
damaged 分支更是直接 `copyAndClear()`。所以：

- 在 `player.getInventory().add(product)` **之前**留 `productSnapshot = product.copy()`，
  两条 `giveRestPieces` 调用都改传快照；
- `giveRestPieces` 里 `keptSource == null` 时**兜底推导**：
  取 `comboPieceSource(combo, 0, quarter)`（产物槽代表的永远是第 0 象限那一份），
  于是「4 个象限全部重发」这条路被彻底堵死。

> ⚠️ **没有照做清单里的「把 resultSlot.set(EMPTY) 挪到 broadcastChanges 之前」** ——
> 现有代码注释记着那次是**实测**得出的（作者原话「用光标一个一个点产物槽都不会多产物，
> 为什么 shift 一键合成就会多呢？」）：`StonecutterMenu.broadcastChanges()` 会按当前
> 材料格重算产物槽，先清等于白清。照清单改会把这个已修的 bug 重新引回来。

**五、【粘附】描述格式**

- `entry.stick` = `"【粘附 %1】：吸附目标造成连续伤害"`（英文本同步）；
- 去掉 `desc.stick` 的 Shift 折叠行（改两参 `Entry.of`），lang 里那个键一并删除；
- `strikethroughTraitName` 仍只划第一个 `】` 之前那一段。

**七、完整球右键蓄力动画**

- `BallItem` 新增 `getUseDuration(ItemStack, LivingEntity)` 与 `getUseAnimation(ItemStack)`：
  可蓄力 → `BallCharge.USE_DURATION` + `ItemUseAnimation.BOW`，否则 0 / NONE
  （与 `BallClusterItem` 完全同一套）；
- 原版球（粘液球等非 BallItem）走 `ItemStackBarMixin` 新增的两个注入
  （javap 核实过签名是无参的 `getUseAnimation()` 与 `getUseDuration(LivingEntity)`），
  判据 = `BallAmmo.isBall` + `chargeLevels > 0` + 不是 `BallItem` 子类。

**九、【粘附】从位标志改成概率字段**

- `BallProfile` 新增 `double stickChance`（record 末尾，37 处 `new BallProfile(...)`
  全部补上参数）、`NOT_STICK = 0.0D`、`withStickChance(double)`；
  `hasStick()` 改为 `stickChance > NOT_STICK`；`FLAG_STICK` 保留但标注废弃；
- `Items.SLIME_BALL` 改为 `.withStickChance(1.0D)`（完整球携带但不生效）；
- `Fragment` 新增 `double stick`：`of` 读 `p.stickChance()`、`scaled` ×factor、
  `plus` 相加、`combinePair`/`combineQuad`/`floor` 全部**不取整**；
  `comboProfile` 写回 `Math.min(1.0D, merged.stick())`；
- `BallPhysicsCore.mergedProfile` 同步合并 `Math.min(1.0, base + sub)`；
- `beginStick` 加概率掷骰：`chance < 1.0` 时掷，**未掷中不沉默**（直接 return false
  让它走正常弹射）—— 于是 1 份粘液四分之一球 = 25%、2 份 = 50%、4 份 = 100%；
- `BallTraitConflicts.clear` 的 STICK 分支改成 `withStickChance(NOT_STICK)`。

### ⚠️ 未完成（2 个模块，本版不含）

**六、【粘附】无敌帧完善** —— 未做。

现状：`stickStrike` 里只在 `hurtServer` 前写了 `victim.invulnerableTime = 0`，
但原版 `LivingEntity.hurtServer` 结算后会把 `invulnerableTime` 重新设为 20，
所以粘附伤害**仍会产生无敌帧**；且吸附实体时未补齐脉冲/尖刺/魔法/敛财/招蜂引蝶/封印等
击中类词条，也未建 `ThreadLocal` 守卫与 `DripstoneShard.fromStick` 标记。

**八、球堆物品建模厚度** —— 未做。

`BallClusterSpecialRenderer.drawQuad` 目前仍只提交正面（z=8.5）与背面（z=7.5）两张平面，
没有为不透明像素外轮廓挤出 1 像素侧边，所以球堆在手里侧看仍是两张纸片；
蓄力缩放也还没改成以 (8,8,8) 为中心。

> 这两个模块**没有动任何代码**（不是做了一半），遗留项干净，下一版可直接接着做。

### 踩到的坑

1. **record 加字段要改 37 处 
ew BallProfile(...)** —— 用括号深度匹配批量插的参数，
   但 `DEFAULT` 那处被重复插入（先替了 `NOT_STICK)` 又插了 `stickChance`），
   且 `int snowballRolls` 那一行被覆盖丢失。两处都已修回。
2. **`NOT_STICK` 一开始放进了 record 内部** —— 而 `DEFAULT` 在类级别引用它，
   静态初始化顺序上够不到（`NOT_BEE` / `NOT_NURTURE` 都在类级别）。已移到类级别。
3. **PowerShell 单引号里的 `%1` 直接写进 Java/lang 是安全的，但 `】` 被重复拼了一次** ——
   文案变成「伤害】】」。已修。

**验证**：`BUILD SUCCESSFUL`；启动无崩溃、无模型/贴图/Mixin 报错；
`[旋转工艺] Rotation_Craft 1.2.2.37` 正常加载；jar 内 1136 条目，
13 个新资产、`combo_ball.json` 的 when:19 = 8、`BallTraitConflicts` 与
`ItemStackBarMixin` 均在包内；三处 jar 已替换；验证后已关闭 MC 与 cmd。
## 1.2.2.36 —— 组合类词条展示规范 + 互斥词条机制 + 粘液球【粘附】（2026-12-05）

### 模块一：组合类词条统一展示

**规则**：组合类词条（【滋养】【粘附】及以后新增的同类）**一律常显**，不再藏进 Shift 折叠。

| 状态 | 显示 |
|---|---|
| 未激活（完整球 / 没进组合球） | 常显，**词条名加删除线**（{@code STRIKETHROUGH} + 深灰），表示「携带但不生效」 |
| 已激活（组合球上且未被互斥压制） | 正常显示 |

新增 {@code BallTooltip.strikethroughTraitName(Component)} —— 只划 {@code 【…】} 那一段，
后面的说明文字保持可读（整条划掉会看不清是什么词条）。同一份实现被两处共用：
「未激活的组合类词条」与「被互斥压制的词条」。

【滋养】原先的 {@code if (combo || detailed)} 隐藏逻辑已移除。

### 模块二：互斥词条机制

新建 {@code BallTraitConflicts}：{@code TraitKey} 枚举（STICK / WISDOM / KINDNESS / MAGNET / TRANSPOSE）
加声明式规则表，按顺序结算：

| winner | suppressed |
|---|---|
| 【粘附】 | 【智慧x】 |
| 【粘附】 | 【善良】 |
| 【粘附】 | 【磁吸】 |
| 【粘附】 | 【移形换位】 |
| 【智慧x】 | 【移形换位】 |

**关键语义**：{@code winner} 必须<b>自己还活着</b>才谈得上压制别人 ——
完整粘液球上【粘附】未激活（不是组合球），所以它不会压掉任何东西。

{@code resolve(rawProfile, isCombo)} 一次返回两个结果，两边读同一份：

- {@code effective()} —— 被压制词条已清零的 profile，**逻辑层用**；
- {@code suppressed()} —— 被压制的集合，**展示层用**（加删除线）。

**接入点（两处，缺一不可）**：

- {@code BallFragments.comboProfile} 返回前 —— 组合球本体；
- {@code BallPhysicsCore.mergedProfile} 合并完【滚雪球】子球之后 ——
  **子球是临时合并进来的，它们可能带【智慧】【善良】，只在组合球那边裁一次会漏回去。**

为了让展示层能看到「本来有这条词条、只是被划掉了」，
把 profile 拆成两个入口：{@code profileFor}（已裁剪，逻辑层）与
{@code BallBehavior.rawProfileFor}（未裁剪，展示层）。

### 模块三：粘液球【粘附】

**词条定义**：{@code BallProfile.FLAG_STICK = 1 << 11}（位分配 0–10 已被占用，11 空闲）+
{@code hasStick()}，{@code Items.SLIME_BALL} 追加 {@code .withFlag(FLAG_STICK)}。

**合成链路**：{@code Fragment.flags} 在 {@code scaled} 里原样透传、{@code plus} 里按位取或 ——
所以 {@code FLAG_STICK} 天然随组合球进来，不需要额外处理（已核实 {@code BallFragments} 那几处）。

**激活与【弹性 → 粘附】转化**：

- 完整粘液球：正常显示【弹性 10】，并常显划掉的 {@code ~~【粘附】~~}；
- 组合球（激活后）：**隐藏【弹性】行**，常显【粘附 N】（N = 原 bounce），球不再弹射。

**吸附流程**（{@code BallPhysicsCore}）：

新增 11 个状态字段 + {@code snowballRollEpoch}。首次碰撞在 {@code onHit} 里拦
（**狗拦截之后、怪接球与普通弹射之前**）：吸附成功就 {@code return}，不弹射、不扣反弹耐久。

- 目标校验优先：实体死了 / 方块没了 → 立刻 {@code detachFromStick()}；
- 0.5 秒（10 刻）等待；
- 每刻一次判定：**【滚雪球】先重抽**（{@code snowballRollEpoch++} 并清缓存，
  种子混入 epoch ⇒ 换一批新子球）→ 命中判定（**先清零 {@code invulnerableTime} 绕过 10 刻无敌帧**，
  否则第二次起的 {@code hurtServer} 全返回 false）→ 强制触发其余非击中时机词条
  （引雷/感应/照明/透镜/尖啸/滋养/熔融）→ **扣 2 点耐久** → 次数 -1；
- 次数耗尽 / 耐久耗尽（碎裂）/ 目标消失 → {@code detachFromStick()}：
  沉默 + 清子球 + 恢复重力 + 沿吸附面法线施加 {@code ×0.22 + 0.16y} 的小推力。

新增 {@code consumeDurability(String, int)} 重载 —— **不复用 {@code lastDamageTick} 的
「同 tick 只算一次」保护**（那条是给碰撞用的，粘附是主动按节奏扣）。

### 顺手修的隐患（我自己 1.2.2.29 写进去的）

{@code [一杆清台]} 的落地清零判定 {@code ((BlockHitResult) hitResult).getDirection() == Direction.UP}
原先被写在了 {@code HitResult.Type.ENTITY} 分支<b>内部</b> —— 不坚固球命中生物时会抛
{@code ClassCastException}。已挪到 {@code Type.BLOCK} 分支。

### 踩到的坑

1. **PowerShell 单引号字符串里的 {@code 
} 是字面量**（不转义）——
   直接把两个反引号字符写进了 Java 源码，编译报「非法字符」。改用 {@code [char]13 + [char]10} 与数组拼接。
2. **jspecify 的 {@code @Nullable} 不能放在字段声明前**（TYPE_USE 注解）——
   去掉即可，字段本身可空不需要注解。
3. **{@code Direction.getNormal()} 在 26.2 不存在** —— javap 核实后改用 {@code getUnitVec3()}。
4. 插入新方法时**切断了 {@code profileFor} 的闭合括号**，把新方法定义进了旧方法体里 ——
   已按正确顺序重排。
5. lang 补键后又出现**尾随逗号**（{@code TrimEnd()} 只去了换行没去逗号），两份都修了。

**验证**：{@code BUILD SUCCESSFUL}；启动无崩溃、无本模组异常，
{@code [旋转工艺] Rotation_Craft 1.2.2.36} 正常加载；lang 两份
{@code ConvertFrom-Json} 通过（247 键）；三处 jar 已替换；验证后已关闭 MC 与 cmd。

**未实机核验**：吸附的实际手感（0.5 秒延迟是否合适、每刻判定的伤害节奏、
脱离推力的观感）、互斥词条在 Tooltip 上的删除线效果、粘液球组合球的实际表现 ——
这些只能进游戏看。静态检查只能证明代码路径、注册与语法正确。
## 1.2.2.35 —— 粘液球补齐词条与耐久条 + 球堆加耐久条（2026-12-05）

### 先抽公共方法（单一事实源）

`BallItem.java` 抽出四个 `public static`，`BallItem` 自己的覆写全部改成一行委托：

| 方法 | 作用 |
|---|---|
| `appendBallTooltip(ItemStack, Consumer<Component>)` | 词条输出 + Shift 展开 + 未按 Shift 的提示行 |
| `isBallBarVisible(ItemStack)` | 要不要画耐久条（`max > 0 && 剩余 < max`） |
| `ballBarWidth(ItemStack)` | 0..`BAR_FULL_WIDTH` 的宽度 |
| `ballBarColor(ItemStack)` | 剩余 &gt;50% 绿 / &gt;25% 黄 / 否则红 |

**关键**：`maxToughness` 读 `BallBehavior.profileFor(stack).toughness()`、
`remainingToughness` 读 `TOUGHNESS_LEFT` 组件，**都不要求 `stack.getItem() instanceof BallItem`**
—— 所以普通模组球、组合球、原版粘液球走的是同一套口径，不需要任何特例分支。

### 一、粘液球（`minecraft:slime_ball`）

**为什么需要**：它在 `BallBehavior` 里有完整球属性（伤害 0 / 重量 3 / 坚固 10 /
弹射 10 / 蓄力 6，见 `BallBehavior:533`），碰撞后会写入 `TOUGHNESS_LEFT` ——
于是「已损粘液球」和「满耐久粘液球」组件不一致、堆不到一起，
但因为它不是 `BallItem`，玩家在物品栏和悬停里**完全看不出区别**。

**① 悬停词条**（`RotationCraftClient` 新订阅 `ItemTooltipEvent`）

只在 `stack.is(Items.SLIME_BALL)` 时调 `BallItem.appendBallTooltip`。
收集到独立列表后**插在索引 1**（紧跟物品名下方）—— 直接 `add` 会掉到最下面，
开了 F3+H 时中间会夹着物品 ID 与组件数，词条看着像别人的。列表为空时才 `addAll`。

**② 耐久条**（新建 `mixin/client/ItemStackBarMixin.java`）

**没有用 `IItemDecorator`**：26.2 里它不覆盖快捷栏 HUD，还有 16×24 scissor 越界隐患。
原版所有界面（快捷栏 / 背包 / 箱子 / 收纳袋 / JEI）最终都问
`ItemStack` 自己的三个钩子，拦在那里一处覆盖全部。

javap 核实过签名是**无参**的实例方法：

`
public boolean isBarVisible();
public int getBarWidth();
public int getBarColor();
`

所以三个注入都用 `(ItemStack) (Object) this` 取 self，
`@Inject(at = @At("RETURN"), cancellable = true, require = 0)`，
条件统一是 `self.is(Items.SLIME_BALL) && BallItem.isBallBarVisible(self)`。

> 三个方法都判物品类型是必须的 —— 它们是**所有物品共用**的实例方法，
> 不判的话每件物品都会去算一遍 `profileFor`，还可能顶掉别人的耐久条。

注册在 `rotation_craft.mixins.json` 的 **`client`** 数组（已用 JSON 解析复核：
`mixins` 数组 6 项不含它，`client` 数组 6 项含它）。

### 二、球堆（`BallClusterItem`）

覆写三个耐久条钩子，全部以 `contents(stack).lowest()` 为准：

`java
@Override public boolean isBarVisible(ItemStack stack) {
    ItemStack lowest = contents(stack).lowest();
    return !lowest.isEmpty() && BallItem.isBallBarVisible(lowest);
}
// getBarWidth / getBarColor 同理
`

`BallClusterContents` 的列表**永远按剩余耐久升序**（`sortByLowest`），所以
`lowest()` 就是「堆里最危险的那颗」—— 与 `appendHoverText` 里已有的「最低耐久」行
**同源**，不引入重复信息；取走那颗之后耐久条会跟着新的 `lowest()` 自动变。

因为委托的是 `BallItem` 的静态方法，球堆里装普通模组球、组合球还是原版粘液球，
口径完全一致。

### 踩到的两个坑

1. **插入位置切断了 `@Override` 与它的方法** —— 编译报
   「Override 不是可重复的批注接口」。原因是插入点选在了原 `@Override` 之后，
   于是 `@Override` 变成了孤立的注解、而 `appendHoverText` 丢了注解。
   已删孤儿注解并给 `appendHoverText` 补回，同时把原 Javadoc（描述两条信息规则那段）
   移回它该在的方法上方。
2. **自审时的正则误报** —— 我用 `"mixins"[\s\S]*?ItemStackBarMixin` 判断
   「没跑到 mixins 数组里」，结果必然匹配（`client` 数组在 `mixins` 之后）。
   改用 `ConvertFrom-Json` 精确比对数组内容才得出正确结论。

**验证**：`BUILD SUCCESSFUL`；启动无崩溃、无 Mixin 报错，
`[旋转工艺] Rotation_Craft 1.2.2.35` 正常加载；jar 内 1128 条目，
`BallItem` / `BallClusterItem` / `RotationCraftClient` / `ItemStackBarMixin`
四个 class 与 `rotation_craft.mixins.json` 齐全；三处 jar 已替换；
验证后已关闭 MC 与 cmd。

**未实机核验**：粘液球损坏后耐久条的实际显示效果、球堆耐久条随 `lowest()` 更新 ——
这两项要进游戏看，静态检查只能证明代码路径与注册正确。
## 1.2.2.34 —— 球堆拖出背包扔掉时改为朝前聚拢飞出去（2026-12-05）

### 问题

球堆从背包拖到外面丢出时，**整堆球会绕着玩家 360° 炸开撒一圈**，
完全不像原版扔一整组物品那样朝前方聚成一堆。

### 根因

`BallClusterDropHandler.scatter` 完全丢弃了 `shellEntity.getDeltaMovement()`
（原版算好的「朝玩家前方抛出」速度），改成按 360° 黄金角把每颗球摆在壳周围
**半径 0.6 格**的一圈，再给每颗一个向四周辐射的新速度。壳刚生成还在玩家身边，
于是所有球围着玩家炸开。

### 改法

**① 先合并，再生成实体**

取出的单颗球先按 `ItemStack.isSameItemSameComponents`（同物品 + 全部数据组件一致）
合并成合法堆叠，每栈不超过 `getMaxStackSize()`。
20 颗同耐久球出来是 **1 个 count=20 的栈**，不是 20 个实体互相挤飞；
不同耐久的各自独立成栈。

**② 继承原抛掷状态**

- 速度：`Vec3 baseVel = shellEntity.getDeltaMovement()` 完整继承，
  只叠水平 ±0.015 / 竖直 ±0.01 的随机抖动；
- 位置：以壳自身坐标为基准，只叠 `Config.clusterScatterRadius()` 量级的水平微扰；
- 丢出者：用 `ItemEntity.setThrower(Entity)` 带过去（**javap 核实过 26.2 确实有这个签名**：
  `public void setThrower(net.minecraft.world.entity.Entity)`），
  原版那套「谁扔的」判据继续成立。
- 拾取延迟仍是 `Config.clusterDropPickupDelay()`（40 刻 = 原版口径）。

**③ 位置为什么还要一点点抖动**

所有堆都生成在同一个坐标、带同一个初速时，原版 `ItemEntity.mergeWithNeighbors`
会把「距离近 + 同物品 + 同组件 + 可堆叠」的重新并成一个计数栈 ——
刚分好的堆又并回去了。0.015 格（≈0.24 像素）肉眼看不出，但足以拉开合并距离。

### 配置同步

| 项 | 改前 | 改后 |
|---|---|---|
| `Config.clusterScatterRadius` 默认 | 0.6D | **0.05D** |
| 注释 | 「破碎时掉落物的散布半径（格）」 | 「球堆拆散扔出时各堆之间的微小随机偏移（格）……不是「散开半径」」 |
| `BallClusterDropHandler.SCATTER_RADIUS` | 0.6D（**死常量**，实际未被使用） | **删除**，换成有实际用途的 `JITTER_HORIZONTAL` / `JITTER_VERTICAL` |

`clusterScatterRadius()` 在 `scatter` 里**确实被消费**（位置微扰的计算基准），不是死配置。

### 安全复核：count > 1 的这条链没有吞球

逐层读过，全部按实际装入量扣减：

| 环节 | 关键代码 | 结论 |
|---|---|---|
| `BallPouchItem.fillInto` | `move = Math.min(room, ball.getCount())` + `slot.grow(move)` + `ball.shrink(move)` | ✓ |
| `BallPouchItem.fillInto`（空格） | `segment.set(i, ball.copy()); ball.setCount(0)` | ✓ 整栈放入 |
| `BallPouchItem.fillClustered` | 循环 `takeOne` 逐颗迁入；剩整个壳进空格 | ✓ |
| `BallClusterContents.withAdded` | `add = Math.min(ball.getCount(), room)`，循环 `copyWithCount(1)` | ✓ 按 count 展开 |
| `BallClusterItem.mergeIntoExisting` | `added = after.size() - existing.size()` → `ball.shrink(added)` | ✓ |
| `BallClusterItem.clusterize` | `withAdded(ball.copy())` | ✓（count ≤ 64 = MAX_BALLS，装得下） |

**一个已知但无害的行为**：`BallPickupHandler` 里 `mergeIntoExisting` 返回 false
（只合并了一部分）时，走 `clusterize(stack.copy())` 建新壳再把原实体 discard ——
剩余部分通过新壳交给玩家，**不丢**；下一 tick 若还有剩会继续。

### 踩到的坑

配置注释里写了半角双引号 `"散开半径"` —— 那会把 Java 字符串提前截断，
编译前自查发现，改成中文引号「」。

**验证**：`BUILD SUCCESSFUL`；启动无崩溃，`[旋转工艺] Rotation_Craft 1.2.2.34` 正常加载；
源码静态核查：黄金角 `2.39996` 残留 **0**、`SCATTER_RADIUS` 常量残留 **0**、
`getDeltaMovement()` / `setThrower` / `isSameItemSameComponents` / `Config.clusterScatterRadius()`
四项均在位；jar 内 1127 条目且三个改动类齐全；三处 jar 已替换；
测试端旧配置里的 `clusterScatterRadius = 0.6` 已改回 0.05；验证后已关闭 MC 与 cmd。
## 1.2.2.33 —— 修粘液球球堆图标 + 丢弃冷却改为原版 40 刻并按球种独立（2026-12-05）

### 一、粘液球（及其他原版球）的球堆图标不显示

**根因**：`BallClusterSpecialRenderer.textureFor` 里有一句硬性拦截——

`java
if (!RotationCraft.MOD_ID.equals(id.getNamespace())) {
    return java.util.Optional.empty();
}
`

粘液球叫 `minecraft:slime_ball`，命名空间是 `minecraft` 而不是 `rotation_craft`，
直接被这句挡在门外 ⇒ 球堆在物品栏里**什么都不画**。末影珍珠、雪球同理。

**改法**：删掉命名空间拦截，改成「按物品**自己**的命名空间拼贴图路径，再问资源管理器有没有」：

`java
Identifier id = BuiltInRegistries.ITEM.getKey(item);
Identifier texture = Identifier.fromNamespaceAndPath(id.getNamespace(),
        "textures/item/" + id.getPath() + ".png");
if (Minecraft.getInstance().getResourceManager().getResource(texture).isEmpty()) {
    return Optional.empty();
}
return Optional.of(texture);
`

命名空间这一层筛选换成了**资源存在性**这一层筛选 ——
原版球、其它模组的球只要有标准 `textures/item/<path>.png` 就能显示；
确实没有贴图的（自定义模型渲染的物品）仍然安静地不画，不会崩。

该方法的 Javadoc 一并重写（原文只写了「约定 rotation_craft:textures/item/...」，与实现脱节）。

### 二、丢弃防立即捡起：100 刻 → 原版 40 刻，且按球种独立

**原版口径**：MC 26.2 玩家丢弃物品走 `ItemEntity.setPickUpDelay(40)`，40 刻 = 2 秒。

**原来两个问题**：

1. `DROP_LOCK_TICKS` 与 `Config.dropLockTicks` 默认都是 **100 刻（5 秒）**，比原版长；
2. `DROP_LOCK` 是 `Map<UUID, Long>`，**按玩家全局锁死** —— 丢一颗铁球，
   木球也一起捡不起来，体验上像「捡东西坏了」。

**改法**：

| 项 | 改前 | 改后 |
|---|---|---|
| `BallPickupHandler.DROP_LOCK_TICKS` | 100 | **40** |
| `Config.dropLockTicks` 默认 | 100 | **40** |
| `DROP_LOCK` 结构 | `Map<UUID, Long>` | `Map<UUID, Map<String, Long>>` ← 玩家 → 球种 → 解锁刻 |

**新增 `ballKindKey(ItemStack)`** 精确区分「每种球」：

- 普通球 / 原版球：`BuiltInRegistries.ITEM.getKey(...).toString()`
  （`rotation_craft:iron_ball`、`minecraft:slime_ball` …）；
- **组合球额外拼 `combo_sources`**：所有组合球共用 `rotation_craft:combo_ball` 一个物品，
  光看注册名会把「铁-金球」和「木-石球」当成同一种 —— 丢一个就把另一个也锁住。
  所以拼成 `rotation_craft:combo_ball|<sources>`。

**`isDropLocked(Player, ItemStack)`** 改成双参：按 (玩家, 球种) 独立判断，
查询时**懒清理**过期条目，内层 Map 清空就把外层玩家键也删掉，避免长期运行堆积。

**调用点同步**：

- `BallPickupHandler.onPickup`（原单参调用）；
- `BallPhysicsCore` 空中右键接球那处改成 `isDropLocked(player, this.getItem())`，注释一并更新。

**`BallClusterDropHandler.clusterDropPickupDelay`** 本来就是 40，与原版一致，未改。

### 踩到 / 修掉的坑

1. **`textureFor` 的整块替换第一次失败** —— here-string 锚点与源码的 CRLF 不匹配，
   `Replace` 返回原串但**不报错**。改用「定位 Javadoc 首行 + 方法尾行」的行号区间替换才成功。
2. **`Write-Output '...' + [].Trim())` 多了一个右括号**，整个脚本解析失败、什么都没改。
3. 我一度写了 `BuiltInRegistries.init()` —— **这个方法不存在**，是凭印象写的，编译前自己发现删掉了。
4. **旧存档的 `rotation_craft-common.toml` 里缓存着 `dropLockTicks = 100`** ——
   配置项改了默认值，旧文件不会自动跟着变。测试前已把测试端的这一行改成 40，
   **作者若用别的存档测，记得删掉这一行或手动改回 40**。

**验证**：`BUILD SUCCESSFUL`；启动无崩溃，`[旋转工艺] Rotation_Craft 1.2.2.33` 正常加载；
静态检查确认全项目**零**残留单参 `isDropLocked(player)` 调用、
`DROP_LOCK_TICKS = 40`、`Config` 里 `dropLockTicks` 默认 40 且无 100 残留、
`clusterDropPickupDelay` 仍为 40；三处 jar 均已替换；验证后已关闭 MC 与 cmd。
## 1.2.2.32 —— 修复成就【爆点金币】图标（2026-12-05）

- **逐像素重绘 `money_icon.png`**：修复原 `18×18` 【腰缠万贯】buff 图缩放二值化后顶部削平、左右偏斜畸形及右下角杂点的问题，改为居中对称的 `16×16` 纯像素八角翡翠绿宝石 + 切面高光 + 左上/右下清透十字星芒（四边留 `1px` 边距，零半透明脏边；`mob_effect/money.png` 原图标保留不动）。
## 1.2.2.31 —— 重绘 3 张新成就图标像素画（2026-12-05）

- **逐像素重绘成就图标**（均采用纯像素 16×16 网格绘制，`alpha ∈ {0, 255}` 零半透明脏边，保留四边留白）：
  - `good_dog.png`（【好狗狗】）：参考原版生命恢复图标色板（`regeneration.png`），重新绘制左上一颗带完整深红描边与粉红高光的 9×8 大爱心 + 右下一颗带清晰顶凹与高光的 7×6 小爱心。
  - `thunder_kill.png`（【天雷滚滚】）：重新绘制居中的锋利双折角黄色 ⚡ 闪电标志（白炽电芯 + 亮柠黄/金黄过渡 + 深焦糖棕描边）。
  - `clean_sweep.png`（【一杆清台】）：重新绘制右上冷银立体圆球 + 左下明显开口向下的亮青抛物弧线 + 球正下方撞击弹点与三道分离的金色弹跳速度线。
  - `money_icon.png`（【爆点金币】）保留复用既有【腰缠万贯】buff 原图不变。
## 1.2.2.30 —— 成就图标改为纯像素绘制（2026-12-05）

作者：「先检查一下你绘制成就图标用的画布大小对不对，已经好多次出现图标粗糙或者超出范围了」。

### 检查结果：画布尺寸是对的，问题在抗锯齿

四张图标画布**全部是 16×16**（MC 物品贴图标准），不存在「超出范围被裁掉」。
但逐像素统计 alpha 分布后查出了真正的原因：

| 文件 | 修复前（不透明 / 全透 / **半透明**） | 判定 |
|---|---|---|
| `good_dog.png` | 99 / 157 / **0** | ✓ 本来就是纯像素 |
| `thunder_kill.png` | 26 / 193 / **37** | ⚠️ 抗锯齿 |
| `clean_sweep.png` | 16 / 167 / **73** | ⚠️ 抗锯齿，且不透明只剩 16 个像素（太细） |
| `money_icon.png` | 107 / 30 / **119** | ⚠️ 原图自带的软边缘 |

**半透明像素就是「粗糙」的来源** —— 像素画的每个像素应当要么全实、要么全透，
`SmoothingMode.AntiAlias` 会在边缘生成一堆半透明过渡色，缩到 16px 再放大就糊成一片。

### 改法：全部改成纯像素绘制

- `thunder_kill`：改成 **16 行字符网格**定义闪电主体（每行严格 16 字符），
  再自动给主体外围加 1px 橙黄描边 —— 形状可控、边缘全是硬像素；
- `clean_sweep`：球用**距离判定**逐像素填充（不再是 Graphics 椭圆），
  抛物线用**贝塞尔逐点采样**，弹跳波纹从「三道弧」改成**三条横向速度线**（由长到短）；
- `money_icon`：原图逐像素 **alpha 二值化**（≥128 → 255，否则 0），保留 RGB；
- `good_dog`：本来就是逐像素心形判定，只需重新收紧边界。

### 顺带修掉的「顶格」问题

加了**边界占用检查**（最外一圈是否有不透明像素），发现两张顶到画布边缘：

| 文件 | 修复前贴边 | 修复后 |
|---|---|---|
| `good_dog.png` | 12 px | **0** |
| `thunder_kill.png` | 4 px | **0** |
| `clean_sweep.png` | 0 | 0 |

做法是把图形整体内缩：`good_dog` 大爱心半径 4.4 → 3.4、中心 (5.0,5.0) → (5.5,5.4)；
`thunder_kill` 主体从 y=2 起画、描边额外限制在 1..14 内。

> `money_icon` 仍有 7px 贴边 —— **这是原版 `mob_effect/money` 贴图本身的性质**（效果图标通常铺满整格），
> 改成留边反而不像那个图标了，所以保持原样。

### 最终状态

`
good_dog       16x16  实=60  透=196  半透明=0  贴边=0   ✓
thunder_kill   16x16  实=79  透=177  半透明=0  贴边=0   ✓
clean_sweep    16x16  实=73  透=183  半透明=0  贴边=0   ✓
money_icon     16x16  实=161 透=95   半透明=0  贴边=7   （原图性质）
`

**踩到的一个坑**：写重画脚本时 `- ge 128` 多了个空格，导致整个脚本解析失败、
三张图一张都没重画，但输出里看不出来 —— 是后面复检的「半透明仍在」把问题暴露出来的。

**验证**：`BUILD SUCCESSFUL`；启动无崩溃、无贴图/资源报错；
`[旋转工艺] Rotation_Craft 1.2.2.30` 正常加载；验证后已关闭 MC 与 cmd。
## 1.2.2.29 —— 新增 7 个成就（2026-12-05）

作者指定的七个成就，全部落地。ID 常量统一进 `ModAdvancements`，发放统一走 `ModAdvancements.award(player, id)`。

| # | 成就 | id | 前置 | 条件 |
|---|---|---|---|---|
| 1 | 好狗狗 | `good_dog` | `root` | 狼第一次帮忙捡球 / 第一次成功拦截弹射物 |
| 2 | 大——狗—— | `big_dog` | `good_dog` | 狼因**拦截行为**死亡 |
| 3 | 重炮手 | `heavy_gunner` | `hurt_by_mob_ball` | 被**苦力怕**甩出的球打死 |
| 4 | 远程还是近战？ | `flail_craft` | `root` | 第一次合成流星锤 |
| 5 | 天雷滚滚 | `thunder_kill` | `root` | 【引雷】闪电击杀任意生物（含掷球者自己） |
| 6 | 爆点金币 | `money_drop` | `root` | 第一次触发【腰缠万贯】掉矿 |
| 7 | 一杆清台 | `clean_sweep` | `root`（**challenge**） | 同一颗球落地前弹射击中 3 次生物 |

### 埋点位置

**① 好狗狗 —— 三条发放路径，两条拦截分支都覆盖**

- `DogBallBehavior.pickUp` 把球叼进嘴之后；
- `DogBallBehavior.tryIntercept`（**模组球**这条分支）成功后；
- `DogBallBehavior.onIncomingDamage`（**原版弹射物**这条分支：箭 / 光灵箭 / 火球）成功后。

> 拦截本来是两套独立代码，只埋一处会漏掉另一类弹射物。

**② 大——狗—— —— 用「拦截窗口」判，不是「拦成功」判**

新增内存表 `LAST_INTERCEPT_TICK`（`Map<UUID, Long>`）：

- `tryStartInterceptChase` 在选定要拦的弹射物那一刻写入当前游戏刻；
- `onWolfDeath` 里判定三件事同时成立才发：主人是服务端玩家、`now - lastIntercept <= 20 刻`、
  致死来源是弹射物或爆炸（`DamageTypeTags.IS_PROJECTILE` / `IS_EXPLOSION`）。

**故意用「开始拦」而不是「拦成功」**：这条成就的语义是「它是在替我挡的时候死的」——
拦失败被砸死、去挡拦不住的弹射物被砸死，都该算；掉岩浆、溺水、主动啃怪战死不算。
Map 在狗死亡时移除，避免无限增长。

**③ 重炮手 —— 与前置可同时触发**

`BallPhysicsCore.onHitEntity` 里紧接在 HURT_BY_MOB_BALL 之后：

`java
if (this.getOwner() instanceof Creeper && !victim.isAlive()) {
    ModAdvancements.award(victim, ModAdvancements.HEAVY_GUNNER);
}
`

已核实 `BallMobAI.throwBall` 里是 `new BallProjectile(level, mob, stack)`，owner 就是苦力怕本身。
一击毙命时先发【你咋也有？】再发【重炮手】。

**④ 远程还是近战？ —— recipe_crafted 自然触发 + 弹窗轮播**

JSON 用原版 `minecraft:recipe_crafted`（`recipe_id = rotation_craft:flail`），不需要代码发放。
静态图标是「带内嵌铁球的流星锤」（写入 `flail_ball` / `flail_key` / `flail_bare` 组件），
避免成就树里显示裸流星锤。

弹窗做成 **0.2 秒一帧、25 帧随机材质轮播**：

- `ComboAdvancementIcon` 新增 `isFlailAdvancement` / `isRotatingAdvancement` /
  `generateFramesFor` / `generateRandomFlailFrames`；
- 素材一半取 `BallFragments.sources()` 的单材质球、一半取随机组合球，
  逐个过 `FlailItem.of(ball)`（内部会过滤掉末影珍珠与史莱姆），相邻两帧保证不同；
- `AdvancementToastMixin` 只改一行判断，从 `isComboAdvancement` 换成
  `isRotatingAdvancement` + `generateFramesFor`，原组合球逻辑一行没动。

**⑤ 天雷滚滚 —— 在 `hurtServer` 之后判**

`BallThunder.release` 的 `for (LivingEntity victim : victims)` 循环里。
必须在这里判：`LightningBolt` 是 `setVisualOnly(true)`，真正的伤害就在这行 `hurtServer` 结算。

**⑥ 爆点金币 —— 攻击者与受害者都发**

`MoneyEffect.onIncomingDamage` 在 `addFreshEntity` 成功之后。
自己挂 debuff 挨打爆金币的情形也要能解锁，所以两边都试。

**⑦ 一杆清台 —— 新实例字段 + 三处清零**

新增 `BallPhysicsCore.airborneBounceEntityHits`。

- **+1**：`onHitEntity` 里 `hurt && entity instanceof LivingEntity` 之后。
  位置在「同实体防粘连冷却」之后（那个冷却在 `canHitEntity` 里，早于本方法就拦掉了），
  所以走到这里的都是有效命中 —— 坚固球不会黏在同一个怪身上连刷 3 次；
- **清零**：撞到**朝上的方块面**（`BlockHitResult.getDirection() == Direction.UP`，
  撞墙 / 撞天花板算弹射、不清）、以及进入静止态（`setSettled(true)`）。

### 图标

| 成就 | 图标 | 来源 |
|---|---|---|
| 好狗狗 | 两颗红心（左大右小） | 自绘 16×16 PNG |
| 大——狗—— | `minecraft:dandelion` | 原版物品 |
| 重炮手 | `minecraft:creeper_head` | 原版物品 |
| 远程还是近战？ | `rotation_craft:flail` + 内嵌铁球组件 | 现有物品 |
| 天雷滚滚 | 亮黄闪电 + 橙黄高光 | 自绘 16×16 PNG |
| 爆点金币 | 绿色钱袋 | `mob_effect/money.png` 复制一份到 `item/advancement/money_icon.png` |
| 一杆清台 | 圆球 + 抛物线 + 弹跳波纹 | 自绘 16×16 PNG |

> ⚠️ **爆点金币那张必须复制**：`mob_effect` 与物品贴图不在同一个 atlas，
> 直接在物品模型里写 `rotation_craft:mob_effect/money` 会渲染成紫黑块。

自绘图标的链路统一是：
`items/advancement/<name>.json` → `models/item/advancement/<name>.json`（`parent: minecraft:item/generated`）
→ `textures/item/advancement/<name>.png`，通过 `minecraft:item_model` 组件引用。

### 踩到的两个坑（都修了）

1. **`Set-Content -Encoding UTF8` 在 Windows PowerShell 5.1 下会写 BOM** ——
   JSON 带 BOM 会解析失败。改用 `[System.IO.File]::WriteAllText` + `UTF8Encoding(False)`，
   7 个文件全部复检前 3 字节。
2. **lang 文件末项原本没有逗号** —— 新键直接插在最后一个 `}` 前面导致语法断裂；
   补完逗号之后又出现「最后一项带尾随逗号」的新问题。两处都修了，
   最终 `ConvertFrom-Json` 通过（245 个键）。

**验证**：`BUILD SUCCESSFUL`；启动无崩溃、无 advancement / 数据包报错；
`[旋转工艺] Rotation_Craft 1.2.2.29` 正常加载；jar 内 1127 条目，
7 个成就 json + 4 套图标资源（items/models/textures 三层）+ 7 组 lang 键全部齐全；
验证后已关闭 MC 与 cmd。
## 1.2.2.28 —— 成就【三军听令】图标改为木球/圆石球/铁球三角排布（2026-12-04）

- **成就图标重做**：将成就【三军听令！】（`rotation_craft:multishot`）的 `minecraft:item_model` 由三颗雪球（`rotation_craft:advancement/three_snowballs`）替换为呈等边三角形排布的木球（顶）、圆石球（左下）、铁球（右下）平面图标模型 `rotation_craft:advancement/three_balls`，直接裁剪引用三颗球原生贴图，同步生效于成就树与弹出通知；同步清理废弃的 `three_snowballs.json`。
## 1.2.2.27 —— 成就【排列组合】弹窗动态组合球图标（2026-12-04）

- **弹窗动态轮播**：为成就【排列组合】（`rotation_craft:combo_ball`）新增客户端随机组合球帧生成器 `ComboAdvancementIcon` 与弹窗 Mixin `AdvancementToastMixin`；每次弹出成就通知时，从当前可切割球部件池随机抽取 2 或 4 个互不相同部件拼装 25 颗组合球，并以每 0.2 秒（200ms）一帧的节奏依次轮播（相邻两帧保证不重样，超出默认时长自动循环）。
- **静态图标修正**：补全 `data/rotation_craft/advancement/combo_ball.json` 中图标缺失的 `combo_slot_1..4` 组件，避免成就树界面静态图标回退成木球 fallback。
## 1.2.2.26 —— 引雷崩溃改为消费点校正 + 注释如实化

外部评审（2026-12-04 二轮）：「引雷那个崩溃还在」。

### ① 引雷：范围校正从取值方法挪到消费点

1.2.2.25 里我在 `Config.thunderMaxBolts()` 内部做过 clamp（`Math.max(max, min)`），
按那段代码算 `min=9, max=4` 时参数是 `9-9+1=1`，`nextInt(1)` 返回 0，**实际不会崩**。

但评审的建议更好：**让消费点自己防御，不依赖取值方法的行为**。
已按建议改写 `BallThunder.release`：

`java
int lo = Config.thunderMinBolts();
int hi = Config.thunderMaxBolts();
int boltLow = Math.min(lo, hi);
int boltHigh = Math.max(lo, hi);
int boltCount = boltLow + random.nextInt(boltHigh - boltLow + 1);
`

这样即便以后有人绕过取值方法直接读 `THUNDER_MAX_BOLTS`，也不可能出现 `nextInt(<=0)`。

### ② 类注释：终于改对了

1.2.2.25 那次替换**因换行符不匹配静默失败**了（`Replace` 返回 false 却没报错），
所以「方法内部会兜底返回默认值」这句其实一直还在。本版逐行改写：

> 那时配置还没加载。**这些方法本身没有兜底**，就是直接 `.get()`
> （未加载时抛 `IllegalStateException`），之所以现在安全，是因为全仓库
> **没有任何一处**把 `Config.xxx()` 写进 `static final` 或注册期代码。

### ③ 关于「23 项仍没起作用」—— 逐项核过，它们都有真实调用

评审列出的 23 项我抽查了 16 项，**全部有业务路径上的实际调用**：

| 配置 | 调用点 |
|---|---|
| `ballCap` | `BallPhysicsCore:1530` 上限清理 |
| `ballCapCheckInterval` | `BallProjectile:102` |
| `settledLifetimeTicks` | `BallPhysicsCore:2205` 静止消失 |
| `goldLureWindowTicks` | `BallPhysicsCore:889` |
| `tidalSpeedMultiplier` | `BallPhysicsCore:1271` |
| `waterInertia` | `BallPhysicsCore:1298` |
| `wisdomRadius` | 5 处（`3659/3660/3857/3862/…`） |
| `wisdomRelockInterval` | `BallPhysicsCore:1938/1954` |
| `flailSpinRadius` | `FlailHeadEntity:615/616/723/765` |
| `flailMaxHeadLife` | `FlailHeadEntity:493` |
| `flailRecoverLockTicks` | `FlailHeadEntity:523` |
| `enderPearlAmmoDamage` | `BallEnderpearl:51` |
| `prospectRadius` | `BallPhysicsCore:4168/4170/4178` |
| `beeLifetimeTicks` | `SummonedBee:79/261/277` |
| `enchAerodynamicSelfDamage` | `BallPhysicsCore:4736` |
| `dripstoneBaseDamage` | `DripstoneShard:126/151/155` |

这些接线是 **1.2.2.25** 那一版做的（评审看的多半是 1.2.2.24 的代码）。
本版又独立统计了一遍：**202 项 / 零调用 0 个 / 调用处合计 308 处**。

**验证**：编译 `BUILD SUCCESSFUL`；启动无崩溃、配置正常生成（202 项）；
`[旋转工艺] Rotation_Craft 1.2.2.26` 正常加载；验证后已关闭 MC 与 cmd。
## 1.2.2.25 —— 按外部评审修配置系统：3 处隐患 + 105 个死配置

外部评审（2026-12-04）指出 1.2.2.24 的三个问题，逐条核实后全部属实，本版全部修掉。

### ① 会崩的两处

**`traits.thunder.minBolts` / `maxBolts` 无交叉校验**

消费点是 `random.nextInt(max - min + 1)`。玩家把 min 调到比 max 大时参数变 0 或负数 ⇒
`IllegalArgumentException` 崩服。现在取值方法里强制 `max >= min`：

`java
public static int thunderMaxBolts() {
    int min = THUNDER_MIN_BOLTS.get();
    return Math.max(THUNDER_MAX_BOLTS.get(), min);
}
`

**`misc.pouchMaxBalls` 会丢物品 / 越界**

`BallPouchContents.fitTo` 拿它做 resize，但**容器、菜单、写入逻辑全部固定按 54 格**。
设小了超出的球被永久截掉，设大了玩家看不到、数据还变大。**直接删掉这项配置**，
`BallPouchContents` 改回 `FIXED_SEGMENT_SIZE`（54）。

**顺带**：`misc.clusterMaxBalls` 同理 —— `BallClusterContents` 用它，
但 `BallClusterDropHandler` 与 `AbstractContainerMenuMixin` 用的是硬编码 `MAX_BALLS`（64），
改成别的值会漏。**也删掉**，改回 `MAX_BALLS`。

**`ballCap` 下限 0 → 1**（0 会让所有球立刻被清掉）。

### ② 注册期读配置导致启动崩溃（本版自查发现）

`ModItems` 的 `stacksTo(Config.ballStackSize())` 在 **`RegisterEvent`** 里执行，
而那时配置还没加载 ⇒ `Cannot get config value before config is loaded` 崩在 Bootstrap。
**`ballStackSize` 删掉**，改回 `BALL_STACK_SIZE` 常量（堆叠上限本就是注册期固定值）。

> 另外一个同类项 `weightBaseline` 也删了 —— 它被 `BallBehavior.DEFAULT`（`static final`）使用。

### ③ 死配置从 105 个清零

评审统计「217 项里 119 个没有任何调用」，我这边独立统计是 **105 个**（口径差异）。
根因：批量接线时我的替换计划只列了各文件最显眼的那批常量，
`BLAZE_*` / `PHANTOM_*` / `CREEPER_*` / `heat.*` / `lens.*` / `roll.*` / `weight.*`
那一大批**根本没列进去**；另有一批是 `类名.常量` 形式（`BallProspecting.RADIUS`、
`BallBehavior.MOLTEN_BURN_TICKS`），按文件替换命不中。

**本版全部接上**：

| 批次 | 做法 |
|---|---|
| 裸常量（同文件） | 按文件+常量名批量替换 |
| `类名.常量`（跨文件） | 全仓库替换「类名前缀 + 常量」 |
| 卡在 `static final` 里的 | 删掉配置项（如 `creeper.maxSwell`、`shriek.substeps`） |

**最终统计：202 项 / 零调用 0 个 / 调用处合计 308 处。**

### ④ 注释改正

原文写着「方法内部会兜底返回默认值」——**那是假的**，取值方法就是直接 `.get()`。
之所以现在安全，是因为全仓库没有任何一处把 `Config.xxx()` 写进 `static final`。
已改为如实描述。

### 删掉的配置项汇总（共 15 项）

`pouchMaxBalls`、`clusterMaxBalls`、`ballStackSize`、`weightBaseline`、
`crossbowBaseVelocity`、`flailSpinPeriodTicks`、`flailRecoverToggleCooldownTicks`、
`flailRopeTension`、`shriekSpeedForTraits`、`shriekSubsteps`、
`shockMaxAmplifier`、`creeperMaxSwell`、`creeperThrowBeforeTicks`、
`thunderThreshold`、`moltenThreshold`

**验证**：编译 `BUILD SUCCESSFUL`；启动无崩溃、配置正常生成（**202 项 / 20.2 KB**）；
`[旋转工艺] Rotation_Craft 1.2.2.25` 正常加载；验证后已关闭 MC 与 cmd。
## 1.2.2.24 —— 删掉 5 个不该做成配置的项

作者 2026-12-04：「把这五个配置项删掉就行，这种东西不用配置」

1.2.2.23 里挂上了 222 项，其中 5 项（`baseLaunchSpeed` / `launchSpeedScale` /
`defaultBounce` / `defaultChargeLevels` / `defaultRarity`）因为被
`BallBehavior.DEFAULT`（`static final`，类加载时构造，那时配置还没加载）使用而接不上线 ——
留在 toml 里等于「调了没反应」。

**这五项本质上是「球的默认基线属性」，不是玩家会想调的东西**，所以直接删掉，不做懒加载改造。

| 项 | 原本是什么 |
|---|---|
| `baseLaunchSpeed` | 【初速度】基准值：雪球 = 10，重量每比基准（4）重 1 点就减 1 |
| `launchSpeedScale` | 初速度数值 → 实际射速的换算系数（10 × 0.15 = 1.5 = 原版雪球） |
| `defaultBounce` | 坚固球默认弹射等级（6 → 每次反弹衰减到 60%） |
| `defaultChargeLevels` | 默认可蓄力等级 |
| `defaultRarity` | 默认稀有度权重（越小越常见） |

而且大多数球都在 `override(...)` 里显式指定了弹射 / 蓄力 / 稀有度 ——
这五个默认值只影响「没写 override 的球」，影响面本来就很小。

**结果**：`Config.java` 减少 20 行（字段声明 5 + 定义块 10 + 取值方法 5），
配置项从 **222 → 217**，其余分组与默认值不变。

**验证**：编译 `BUILD SUCCESSFUL`；删掉旧 toml 后启动，
重新生成的 `rotation_craft-common.toml` 为 **21.5 KB / 217 项**，五个键全部消失；
`[旋转工艺] Rotation_Craft 1.2.2.24` 正常加载，无崩溃；验证后已关闭 MC 与 cmd。
## 1.2.2.23 —— 配置系统（ModConfigSpec）

作者 2026-12-04：「创建一个 ModConfigSpec 文件并把所有的可设置项都挂载进去」

### 做了什么

新建 `Config.java`：`static final ModConfigSpec SPEC` + 11 个分段、**222 个可调项**，
在 `RotationCraft` 的构造器里通过
`modContainer.registerConfig(ModConfig.Type.COMMON, Config.SPEC)` 注册。

生成的文件：`config/rotation_craft-common.toml`（22 KB）。

| 分段 | 内容 |
|---|---|
| `ball` | 堆叠、球上限、静止寿命、投掷速度、弹射/蓄力/稀有度、融化/熔融/引雷阈值、破坏王、点金、滚动手感、重量系统 |
| `traits` | 【智慧】【滚雪球】【尖啸】【招蜂引蝶】【敛财】【滋养】【封印】【尖刺】【导电】【金光闪闪】 |
| `mob` | 通用怪的携带/捡球/接球/蓄力概率、掠夺者、烈焰人、幻翼、苦力怕、嘎枝、瞄准补偿、图标清扫 |
| `dog` | 捡球与拦截的全套参数 |
| `flail` | 绳长、蓄力半径/高度/周期、回收速度、锤头寿命 |
| `crossbow` | 弩基础速度、弹药伤害倍率、末影珍珠弹药 |
| `heat` | 烫伤/上限/熔化阈值/衰减、感应半径、磁吸、透镜 |
| `loot` | 各球的尝试次数与概率 |
| `effect` | 不朽、敛财、熔融烧伤、电击、蜜蜂、蜘蛛 |
| `enchant` | 射程、连发、快速装填、空气动力 |
| `misc` | 铁砧、收纳袋、球堆、【引雷】、【脉冲】、滴水石 |

**选择标准**：只暴露「玩家/整合包作者会想调」的玩法数值。
位掩码、UI 布局、渲染几何、缓存容量、算法内部的 epsilon 一律不进 —— 那些改了只会崩。

### ⚠️ 默认值与原先硬编码的常量完全一致

不填任何东西时手感一点不变 —— 这一条是硬要求，逐项对照过。

### 接线情况（诚实交代）

**已接入代码**（25 个文件、约 130 处引用改成读 `Config.xxx()`）：

`
BallPhysicsCore / BallSnowballRoller / BallMobAI / DogBallBehavior / FlailItem /
BallAmmo / entity.BallEnderpearl / BallHeatHandler / BallClusterContents /
BallPouchContents / BallPickupHandler / BallLootTables / BallAnvilHandler /
ProspectingHeatData / BallPouchCurios / MoneyEffect / BallThunder /
RedstonePulse / ModEnchantments / MobBallSpecials / BallProspecting /
BallConduction / BallExtraTraits / entity.DripstoneShard / entity.SummonedBee
`

**暂未接线**（配置项存在、改了暂时不生效，共 5 项）：

| 项 | 原因 |
|---|---|
| `baseLaunchSpeed` / `launchSpeedScale` / `defaultBounce` / `defaultChargeLevels` / `defaultRarity` | 它们被 `BallBehavior.DEFAULT` 使用，而 `DEFAULT` 是 `static final`，**在类加载时构造 —— 那时配置还没加载**。要接得先把 `DEFAULT` 改成懒加载 + `init()` 时构造，涉及全部 `DEFAULT.withXxx()` 调用点，风险高，本轮不动 |

> `MoltenBurnEffect.MAX_AMPLIFIER` / `ARMOR_PER_LEVEL` 与 `ImmortalEffect.REWARD_TICKS`
> 的常量目前只出现在注释的 `{@link}` 或 `static final` 初始化里，真实消费点在别处 ——
> 这两处的配置项同样待接线。

### 为什么用 COMMON 而不是 SERVER

`SERVER` 配置在客户端要等连上服务端才有值，早期读会抛「配置尚未加载」。
这些项全是玩法数值，判定都在服务端跑，客户端读到不同值不影响结果 ——
用 `COMMON` 两端加载同一份文件，永远不会抛。

**验证**：编译 `BUILD SUCCESSFUL`；启动无崩溃、无配置错误；
`rotation_craft-common.toml` 正常生成（22 KB / 222 项 / 11 段）；
`[旋转工艺] Rotation_Craft 1.2.2.23` 正常加载；验证后已关闭 MC 与 cmd。
## 1.2.2.22 —— 修正【引雷 x】目标优先级与【导电】生效球判定（2026-12-04）

### 本版改的

**① 【引雷 x】完整目标优先级分层与【导电】实际生效检查**（BallThunder / BallConduction）

- 在 `BallThunder` 中严格对齐目标优先级：最高级（`1000`）仅包含避雷针（含氧化/打蜡等全变体）与**【导电】词条本次实际生效中的球**（`traitFired(TRAIT_CONDUCTION)`）；其后依次为身着金属装备的生物（`10 + 件数`，满热着火 `+3`）＞ 铜块 / 其它铜制方块（`5`）＞ 其它所有金属球 / 非铜金属块 / 金属实体（`3`）＞ 无装备生物与非金属实体（`1`）＞ 其它普通方块（`0`）
- 同步修复 `BallConduction.isConductive` 仅查词条开关、未检查 `traitFired(TRAIT_CONDUCTION)` 导致未触发导电的组合球可能抢占最近引雷名额的问题

## 1.2.2.21 —— 重做【震荡】对生物转向与移动控制，保索敌移动且一阶段真锁角（2026-12-04）

### 本版改的

**① 【震荡】生物转向与一阶段视角锁死重做**（MobMixin / ShockEffect / rotation_craft.mixins.json）

- 新增 `MobMixin` 挂载于 `Mob.serverAiStep()` 尾部（AI 寻路与视控算完之后、`travel()` 迈步之前），在完整保留生物 `getTarget()` 索敌与移动意图的前提下，于一阶段（前 15%~75% 时长）严格锁死头/身体朝向与迈步方向、阻止原版 `MoveControl`/`LookControl` 瞬间甩回头，在二阶段施加每刻最多转回 `6°` 的转向阻尼，并保留 `EntityTickEvent.Post` 压实防止 `tickHeadTurn` 拽歪
- 将震荡节拍基准由 `remaining % interval == 0` 改为 `elapsed = totalDuration - remaining`：挂上首刻或被刷新时立即随机向左右偏转 `45°~135°`（俯仰 `±30°`），修复非整除时长时一阶段开头锁在原瞄准方向的问题
- 修正 `applyToMob` 沿用极坐标 `cos`/`sin` 当 MC `yaw` 导致的 90° 坐标系偏差，统一使用标准 MC 前方向量 `(-sin(yaw), cos(yaw))`

## 1.2.2.20 —— 修复坚固球反弹黏壳连击导致【熔融物烧伤】瞬间叠满级（2026-12-04）

### 本版改的

**① 坚固球实体反弹短冷却与静止球防误伤**（BallPhysicsCore）

- 在 `BallPhysicsCore` 中为坚固球命中实体后反弹新增 `6` 刻同实体免重击冷却（`lastHitEntityId` / `lastHitEntityUntilTick`），同时让已静止且非回归状态的球在 `canHitEntity` 中不再判定撞击实体
- 修复空心铁球等坚固球击中铁傀儡等大碰撞箱生物并反弹时，因后续几刻起点仍在原版 `0.3` 格膨胀碰撞箱内而连续每刻重复触发 `onHitEntity`，使单次攻击把【熔融物烧伤】从 2 级瞬间叠到 5 级满级的问题

## 1.2.2.19 —— 修复【磁吸】面对大体型生物时容易把目标吸飞（2026-12-04）

### 本版改的

**① 优化【磁吸】对生物的拖拽方向与限幅**（BallPhysicsCore）

- 将 `BallPhysicsCore.magnetTick` 中生物拖拽向量的起终点由「生物脚底坐标 → 球底坐标」改为「生物碰撞箱最近点 → 球碰撞箱中心」，同时按球形磁吸半径筛选并把单步拖拽速度限制在不超过实际距离，修复瞄准铁傀儡、劫掠兽等大体型生物身体或头部掷出带【磁吸】的球时因竖直分量过大及归一化过冲导致目标直接飞起、球从脚下掠过打空的问题

## 1.2.2.18 —— 铁傀儡视为全身铁甲中立生物、铜傀儡视为全身铜甲友好生物（2026-12-04）

### 本版改的

**① 铁傀儡与铜傀儡等效全身金属护甲、阵营归类及联动接口**（BallProspecting / BallIlluminate / BallPhysicsCore / MoltenBurnApplication / RedstonePulse）

- 在 `BallProspecting` 新增 `InnateMetalArmor`、`effectiveArmorValue` 与联动注册接口 `registerInnateMetalArmor`：铁傀儡视为全身铁甲（`4` 件金属装备、`4` 件铁磁性装备、等效护甲值 `15`），铜傀儡视为全身铜甲（`4` 件金属装备、`0` 件铁磁性装备、等效护甲值 `10`），全面接入【感应】积热/加热、【熔融物烧伤】时长与等级、【磁性】偏航、【磁吸】拖拽、【脉冲】与【引雷 120】
- 在 `BallIlluminate` 中将铁傀儡从友好名单移出归为中立（无仇恨黄色、有仇恨红色），将铜傀儡加入友好名单（蓝色）
- 在 `BallPhysicsCore.isWisdomTarget` 中明确排除铜傀儡（【智慧 x】不锁定友好生物），铁傀儡保持仅在处于仇恨目标状态时视为锁定目标

## 1.2.2.17 —— 收紧球与锤头准星拾取盒并同步缩放球客户端碰撞箱（2026-12-04）

### 本版改的

**① 球与流星锤锤头的准星/Jade 拾取判定盒与模型 1:1 贴合**（BallPhysicsCore / BallProjectile / FlailHeadEntity）

- 将 `BallPhysicsCore` 的 `PICK_RADIUS`（静止球）和 `FLYING_PICK_RADIUS`（飞行球）由 `1.0F` / `0.5F` 收紧为 `0.0F`，同时保留 `getPickRadius()` 覆写以压掉原版 `Projectile` 默认的 `1.0F` 外扩，修复指针远离模型和碰撞箱仍触发 Jade 显示或右键误选中的问题
- 在 `FlailHeadEntity` 显式覆写 `getPickRadius()` 返回 `0.0F`，与 `isPickable() = false` 形成双保险
- 在 `BallProjectile` 覆写 `onSyncedDataUpdated` 并在构造与同步物品栈时按 `entityScale` 刷新维度，修复金球等缩放球在客户端碰撞箱停留在 `0.5` 格未随模型放大到 `1.0` 格的问题

## 1.2.2.16 —— 组合球【感应】热量按四分之金属部件数比例叠加（2026-12-04）

### 本版改的

**① 组合球金属成分按部件比例贡献【感应】热量**（BallProspecting / BallPhysicsCore / docs/热量系统.md）

- 在 `BallProspecting` 新增 `metalBallHeat(ItemStack)` 与 `heldMetalBallHeat(LivingEntity)`：完整金属球每颗基础 `+1.0/刻`；含金属部件的组合球（含掷出组合球、组合球流星锤锤头及附近其他生物手持的组合球/组合流星锤）按 `金属部件数 ÷ 总部件数` 计入（四合一每个金属四分之一部件贡献 `0.25/刻`，二合一每个金属半球折算 2 份贡献 `0.5/刻`）
- 将 `BallProspecting.senseHeatFromEntity`、`BallPhysicsCore` 中 `heatFromEntities` 与 `totalGain` 改为浮点累加，精确保留小数值热量增长；同时新增支持 `ToDoubleFunction<Entity>` 的实体联动热量注册接口
- 同步更新 `docs/热量系统.md` 说明

### 验证

- 编译：`C:\mcbuild\07-NeoForge-26.2` 走 Gradle 9.8.0 编译 `BUILD SUCCESSFUL`
- 产物：`[旋转工艺] Rotation_Craft-1.2.2.16.jar`，已部署至游戏 `mods/`、归档区 `dist/` 与 `GitHub/dist/`

## 1.2.2.15 —— 完善【感应】金属球/手持金属球识别、排除掷出者并预留金属联动接口（2026-12-03）

### 本版改的

**① 【感应 x】识别附近掷出的金属球与手持金属球**（BallProspecting / BallPhysicsCore）

- 在 `BallProspecting` 新增 `isMetalBall`、`countHeldMetalBalls` 与 `senseHeatFromEntity`：识别掷出的金属球实体（含带金属碎片的组合球、内嵌金属球的流星锤锤头）以及附近其他生物主副手所持的金属球/金属流星锤（按槽位计件，每颗/每手提供基础 `+1/刻` 热量）
- 【感应】全部热量与磁吸偏转作用排除掷出者本身，避免自己穿金属甲或持金属球时替自己扔出的球积热
- 保持手持金属球仍不计入 `isMetalEquipment`，确保生物与玩家手里拿球不会被烤伤或触发满热【熔融物烧伤】

**② 统一并预留金属识别的数据包与联动扩展接口**（ModTags / BallProspecting / BallThunder）

- 在 `ModTags` 预留数据包扩展标签：物品侧 `metal_items` / `metal_balls` / `ferromagnetic_items`，方块侧 `metal_ores` / `ferromagnetic_ores` / `metal_storage_blocks` / `copper_conductors`，实体侧 `metal_entities`
- 在 `BallProspecting` 预留线程安全的 Java 注册入口（`registerMetalItemKeyword`、`registerFerromagneticKeyword`、`registerMetalItemRule`、`registerMetalBallRule`、`registerMetalBlockRule`、`registerMetalStorageBlockRule`、`registerEntitySenseHeatProvider`），并在 `BallThunder` 接入 `COPPER_CONDUCTORS` 导体标签，零破坏现有老代码语义
- 同步更新 `docs/热量系统.md`

### 验证

- 编译：`C:\mcbuild\07-NeoForge-26.2` 走 Gradle 9.8.0 编译 `BUILD SUCCESSFUL`
- 产物：`[旋转工艺] Rotation_Craft-1.2.2.15.jar`，已部署至游戏 `mods/`、归档区 `dist/` 与 `GitHub/dist/`

## 1.2.2.14 —— 冰流星锤的【滚雪球】子球不显示

作者 2026-12-03：「冰流星锤（以及对应的组合流星锤）中【滚雪球x】的子球不显示但是有粒子效果，具体效果是否生效未知」

### 根因：锤头被挡在子球逻辑之外，但伤害叠加没被挡

`BallPhysicsCore` 的 `ballTickPost()` 里原本是：

```java
if (this instanceof BallProjectile selfBall && !(this instanceof FlailHeadEntity)) {
    BallSnowballRoller.tick(selfBall);        // 锤头永远走不到
}
```

而 `impactDamage()` 里这一句**没有**排除锤头：

```java
result += this.snowballBonusDamage();         // 锤头照样吃
```

于是出现作者看到的割裂状态：**子球一个都不显示，词条数值却在生效**。

### 改法

去掉 `&& !(this instanceof FlailHeadEntity)` —— 锤头同样携带词条
（`getItem()` 暴露内嵌球），理所应当也有子球。

### 生命周期核对

- 锤头没有覆写 `isSettled()`，读的是 `SETTLED` entityData
- 飞行中（SPIN / FLYING / RETURNING）为 `false` ⇒ 子球正常生成
- 落地静止后变 `true` ⇒ `BallSnowballRoller` 的 `wanted` 不成立 ⇒ 子球自动清掉

**验证**：编译 `BUILD SUCCESSFUL`；启动无崩溃、无资源拒绝；
`[旋转工艺] Rotation_Craft 1.2.2.14` 正常加载；验证后已关闭 MC 与 cmd。
## 1.2.2.13 —— 补冰球的流星锤物品贴图

作者 2026-12-03：「冰流星锤物品贴图没有同步」

### 缺什么

`items/flail.json` 是两级 select：先用 `flail_bare` 判「收起态 / 展开态」，
再按 `flail_key` 逐球选模型。它原来只列了 17 颗球，**冰球不在其中** ——
所以冰球做成流星锤后，两个分支都落到 `fallback: flail_bare_iron` / `flail_iron`，
显示成铁的。

### 补了什么

| 文件 | 说明 |
|---|---|
| `textures/item/flail/flail_ice.png` | 展开态（球 + 链条） |
| `textures/item/flail_bare/flail_bare_ice.png` | 收起态（只有球） |
| `models/item/flail_ice.json` | 指向 `flail/flail_ice` |
| `models/item/flail_bare_ice.json` | 指向 `flail_bare/flail_bare_ice` |
| `items/flail.json` | 两个分支各加 `{"when": "ice_ball", ...}` |

**贴图生成**：锤上的球 = **那颗球自己的图标缩到 10×9**，不是重新着色。

这是照着现有 17 颗球的规律反推出来的 —— 木 / 铁 / 青金石 / 回响……每一颗的
`flail_bare_<key>.png` 都是**同一颗球的图标缩小版**（球图标 12×12 或 13×13 → 锤上 10×9），
纹理与明暗全部继承，而不是「借别的球的形状再染色」。

具体做法：

1. **轮廓**取标准圆 10×9（与其它锤一致）
2. **像素**按比例从 `ice_ball.png` 上采样 —— 拿的是冰球**自己的像素**
   （实测取到的点如 R152 G197 B255、R163 G208 B255、R141 G183 B255）
3. `flail_ice.png` 再叠加 `flail_wooden.png` 里球体之外的链条像素（17 个）

**验证（只认逐像素）**：生成的球体 alpha 与 `flail_bare_wooden` **不一致数为 0**；
`items/flail.json` 合法、`ice_ball` 出现 2 次（bare + 展开）。

### 顺带核对：冰球四象限贴图已经是好的

`a4110c4`（1.2.2.11）已经改过 `ice_ball_quarter_1..4` 与 `half_top`。
本轮把工程与 GitHub HEAD 的这五张图逐对比了 MD5 —— **全部相同**，
说明两边是同一份修复，不存在"我这边还留着旧错版"的问题。

**验证**：编译 `BUILD SUCCESSFUL`；启动无崩溃、无资源拒绝、无模型加载失败；
`[旋转工艺] Rotation_Craft 1.2.2.13` 正常加载；验证后已关闭 MC 与 cmd。
## 1.2.2.12 —— 修复流星锤剩 1 耐久错误瞬间收回及青金石锤头入水误触发回归（2026-12-03）

### 本版改的

**① 修复所有流星锤在仅剩 1 点耐久时错误瞬间收回手中**（BallPhysicsCore / FlailHeadEntity / FlailItem）

- 将 `BallPhysicsCore.consumeDurability` 与 `burst` 改为 `protected` 并在 `FlailHeadEntity` 统一覆写转发到 `consumeOneToughness` 与 `shatter`，彻底消除父类反弹/破坏王/穿透/雷劈路径在同一刻对实体字段二次扣耐久导致静默 `burst()` 销毁锤头却留下手中物品（假收回）的漏洞
- 在 `FlailItem` 生成锤头实体时按物品真实剩余耐久灌入 `head.setToughness(...)`，使实体字段与物品组件从出手起保持一致
- 在 `FlailHeadEntity.onHit` 扣耐久后增加 `isRemoved()` 早退守卫，并在 `shatter()` 销毁物品后主动广播容器同步客户端

**② 修复青金石流星锤入水后异常触发自动回归**（FlailHeadEntity / docs/流星锤.md）

- 从 `FlailHeadEntity.autoRetrieveWanted()` 中移除误判的 `TRAIT_MAGIC_RECOVER`（【魔法·回收】仅用于在真正回收成功时对主人施加随机正面效果，并不赋予自动回归能力），仅保留【忠诚】与【空气动力球】附魔两条自动回归判据
- 同步更正 `docs/流星锤.md` 中关于自动回归词条的描述

### 验证

- 编译：`C:\mcbuild\07-NeoForge-26.2` 走 Gradle 9.8.0 编译 `BUILD SUCCESSFUL`
- 产物：`[旋转工艺] Rotation_Craft-1.2.2.12.jar`，已部署至游戏 `mods/`、归档区 `dist/` 与 `GitHub/dist/`

## 1.2.2.11 —— 修复流星锤远距离绳子闪烁抽搐与收绳闪现并恢复重力拉回（2026-12-03）

### 本版改的

**① 修复远距离绳子来回闪烁与抽搐**（ModEntities / FlailHeadEntity / FlailHeadRenderer / FlailHeadRenderState）

- 将 `FLAIL_HEAD` 客户端追踪范围与同步间隔调整为 `clientTrackingRange = 8`、`updateInterval = 1`，消除每 5 刻一次的位置阶跃
- 在 `FlailHeadEntity` 上接入原版 `InterpolationHandler`（SPIN 步长 `1`、FLYING/RETURNING 步长 `2`）并拆分客户端 `tick()`，避免客户端与服务端物理互相拉扯
- 覆写 `shouldRenderAtSqrDistance`（兜底 96 格内恒定渲染）与 `getBoundingBoxForCulling`（合并掷出者与锤头包围盒），消除 30 格附近裁剪边界和转视角闪烁
- 在 `FlailHeadRenderer` 中统一用 `partialTick` 插值获取锤头与手部坐标，补全两端方块/天空光照采样，零水平距离增设微偏移防除零 `NaN`，并根据绳索是否绷紧动态控制拴绳自然下垂

**② 修复收绳时锤头闪现并恢复受重力影响的物理拉回**（BallPhysicsCore / FlailHeadEntity）

- 在 `BallPhysicsCore` 新增受保护方法 `wakeFromSettle()`，进入回收时解除落地静止态并保留初始速度与重力
- 重写 `tickReturning()`：按重量实时施加重力与空气阻尼，结合收线速度与玩家水平移速 50% 补偿沿绳径向牵引，保留切向摆动与重力下垂弧线
- 回收移动改由物理碰撞滑行驱动（保留 1 格台阶翻越与连续 5 刻受阻时的平滑穿墙脱困），配合绳长硬约束投影与朝外径向速度消除，严禁强清速度或高频强推瞬移
- 松手中断回收后平滑交还 `FLYING` 阶段并保留当前速度与 30 格绳长约束

### 验证

- 编译：`C:\mcbuild\07-NeoForge-26.2` 走 Gradle 9.8.0 编译 `BUILD SUCCESSFUL`
- 产物：`[旋转工艺] Rotation_Craft-1.2.2.11.jar`，已部署至游戏 `mods/`、归档区 `dist/` 与 `GitHub/dist/`

## 1.2.2.10 —— 修复【滚雪球】子球卸载/重加载残留孤儿球（2026-12-03）

### 本版改的

**① 修复【滚雪球 N】子球变为悬空孤儿球的问题**（BallSnowballRoller / BallPhysicsCore / BallMobAI）

- 在子球 `ItemDisplay` 上同时写入所属母球 UUID 标签（`rotation_craft:snowball_owner:<UUID>`），并将跟踪表 `IDS` 从实体数字 ID 改为持久化 UUID，LRU 淘汰旧条目时把关联子球加入待销毁队列
- 将 `BallPhysicsCore.onRemoval` 中的清理改为 `BallSnowballRoller.scheduleClear(selfBall)`，避免在实体移除/区块卸载回调期间直接 `discard()` 其他实体导致漏清或并发修改异常，统一延后至 `ServerTickEvent.Post` 集中销毁
- 监听 `EntityJoinLevelEvent`：当从磁盘加载带 `rotation_craft:snowball_orbiter` 标签的展示实体时一律排入待销毁队列（母球仍在飞行时会在下一 tick 重新生成绑定子球，彻底杜绝区块卸载/重进存档残留孤儿或叠双份子球）
- 将 `BallSnowballRoller.TAG` 与 `BallSnowballRoller.OWNER_PREFIX` 纳入 `BallMobAI` 周期性展示实体清扫器，严格校验宿主 `BallProjectile` 存活、未静止且仍在跟踪列表中，作为孤儿清扫兜底

### 验证

- 编译：`C:\mcbuild\07-NeoForge-26.2` 走 Gradle 9.8.0 编译 `BUILD SUCCESSFUL`
- 产物：`[旋转工艺] Rotation_Craft-1.2.2.10.jar`，已部署至游戏 `mods/`、归档区 `dist/` 与 `GitHub/dist/`

## 1.2.2.9 —— 稳定性修复、性能优化、Wiki 同步与三处机制统一（2026-12-03）

### 本版改的

**① 稳定性修复与专服隔离**

- 补全 
eoforge.mods.toml 的 [[accessTransformers]] 声明并清理无用规则，使服务端与客户端正常应用可见性放开配置
- 修复 powerful_crossbow.json 非整数经验值（9.5 -> 9），消除数据包加载警告
- 将客户端专属键鼠输入检测拆入 ClientInputHelper，隔离专服类加载风险
- 全面排查并修复实体物理、苦力怕、闪电与脉动粒子、怪物 AI、球堆收纳、切石机与铁砧、流星锤状态机等边界隐患，保持老存档兼容与既有玩法数值不变

**② 性能优化**

- 优化高频实体与方块扫描、缓存与节流逻辑，降低多球同屏、怪物检索与粒子结算时的主线程开销

**③ 对照 Wiki 的三处机制统一**

- 修复【熔融物烧伤】护甲等级双重叠加（统一由 MoltenBurnApplication.onEffectAdded 结算一次 min(已有等级 + ⌊护甲值 ÷ 10⌋, 4)）
- 为方块侧热量补齐 senseMultiplier()，使球自身、生物、方块三条热量链对称享受【感应 N】倍率
- 为冰球【滚雪球 N】子球词条合并补齐【感应】字段

**④ 文档与 Wiki 同步**

- 全量更新 docs/ 下全部详细资料页（清除 more_balls 旧名、修正过时数值与内部冲突），新增《流星锤》《狗与球》页面，并同步更新 tools/push-wiki.ps1

### 验证

- 编译：C:\mcbuild\07-NeoForge-26.2 走 Gradle 9.8.0 编译 BUILD SUCCESSFUL
- 产物：[旋转工艺] Rotation_Craft-1.2.2.9.jar，已部署至游戏 mods/、归档区 dist/ 与 GitHub/dist/

## 1.2.2.0 ~ 1.2.2.8 —— 冰球与【滚雪球】/【智慧】发光联动 / 掠夺者口袋（补录，2026-11-27 ~ 2026-11-28）

补录 1.2.1.11 之后尚未记入 CHANGELOG.md 的 1.2.2.x 版本线改动（版本号因新增「冰球 / 【滚雪球】」大类由 1.2.1.x 升至 1.2.2.x）。

### 本阶段改的

**① 新增「冰球」与【滚雪球 4】**（BallBehavior / BallSnowballRoller / ModItems / 完整 3D 与碎片贴图配方）

- 实心球，基础数值：伤害 1、坚固 5、重量 5、弹性 3、蓄力 3、词条【融化 500】【滚雪球 4】
- 掷出后围绕母球旋转生成 4 颗无碰撞随机雪球类子球并留下雪花与雪球粒子，子球伤害与特殊词条（除【融化】外）叠加至母球
- 1.2.2.8（2026-11-28）补修冰球四象限 3D 模型（ball3d_ice_q1..4.json）

**② 【智慧】发光目标联动**（BallPhysicsCore）

- 选目标时带发光效果的生物优先级更高（有效距离权重 ×0.5）
- 锁定发光目标期间不消耗次数并进入必中追踪（400 刻硬上限防死追）
- 命中发光目标时一次性消耗全部剩余追踪次数，并将最终伤害乘以剩余次数

**③ 掠夺者口袋与灾厄村民规则**（BallMobAI / ModAttachments）

- 明确卫道士与唤魔者不捡球
- 未带球弹药的掠夺者捡球时存入独立口袋（PILLAGER_POCKET_BALL，上限 1 颗），下一次射弩优先发射口袋里的球；已有球弹药或口袋有球时不再重复捡球

## 1.2.1.11 —— 包名与类名的旧名清理（作者 2026-11-22）

作者原话：「那就一块改了」「那些 id 什么的，之前改名的时候不是从头改过一次吗？为什么会有残留」

### 先说清楚「残留」是什么

改名当时改的是**对外标识**，那部分早就彻底做完了：

| 项目 | 状态 |
|---|---|
| `mod_id` | `rotation_craft`（`RotationCraft.java` L20） |
| 资源命名空间 | `assets/rotation_craft/`、`data/rotation_craft/` |
| 显示名 / jar 名 | `[旋转工艺] Rotation_Craft` |
| 代码里硬编码的 `"more_balls"` 字符串 | **0 处**（全部走 `MOD_ID` 常量） |

**残留的只是 Java 内部标识**：包名 `com.mcmodworkspace.moreballs` 与类名 `MoreBalls*`。
它们跟 `mod_id` 是两回事 —— 包名只是代码组织方式，改了不影响任何游戏内行为。

### 本版改的

**① 包名**

`
com.mcmodworkspace.moreballs          ->  com.mcmodworkspace.rotationcraft
                                         （含 client / compat / entity / mixin / network 全部子包）
`

**② 类名**（4 个 + 全部引用）

| 旧 | 新 |
|---|---|
| `MoreBalls` | `RotationCraft` |
| `MoreBallsClient` | `RotationCraftClient` |
| `MoreBallsClientModBus` | `RotationCraftClientModBus` |
| `MoreBallsJeiPlugin` | `RotationCraftJeiPlugin` |

引用面包括 `RotationCraft.MOD_ID`（100+ 处）、`RotationCraft.LOGGER`、
以及 `@EventBusSubscriber(modid = ...)` 等全部注解。

**③ Mixin 唯一方法名前缀**

历史上混用了两种写法，这次统一：

`
moreballs   ->  rotationcraft
moreBalls   ->  rotationcraft      ← 大小写本来就不一致
`

涉及 `AbstractContainerMenuMixin` / `CrossbowItemMixin` / `InventoryMixin` /
`LocalPlayerMixin` / `ServerPlayerMixin` / `StonecutterMenuMixin` /
`BallCuttingRecipe`。

**④ 配置同步**

- `rotation_craft.mixins.json` 的 `"package"` -> `com.mcmodworkspace.rotationcraft.mixin`
- `gradle.properties` 的 `mod_group_id` -> `com.mcmodworkspace.rotationcraft`
- `neoforge.mods.toml` **不用改**（入口走 `@Mod` 注解 + `` 变量）

### 风险点（改之前逐项确认过）

改包名真正会崩的地方只有三处，都在本版处理了：

1. **`mixins.json` 的 `package`** —— 漏了 Mixin 全部找不到目标，游戏起不来
2. **122 个 .java 的 `package` / `import`** —— 漏一个就编译失败（这个反而容易发现）
3. **`mod_group_id`** —— 只影响 Gradle 的 Maven 坐标，本项目不发布到 Maven

`accesstransformer.cfg` 里没有包名引用，不用动。

### 验证

- 全仓扫描：`src` 下已**彻底没有** `moreballs` / `moreBalls` / `MoreBalls`
- 编译：`BUILD SUCCESSFUL`
- **启动**：无 `Preparing crash report`、无 `Mixin apply ... failed`、
  `[旋转工艺] Rotation_Craft 1.2.1.11 (rotation_craft)` 正常加载到主菜单
- 验证完成后已关闭 Minecraft 与其 cmd 窗口
## 1.2.1.10 —— 坐下的狗也不捡球（作者 2026-11-22）

作者原话：「一起禁」

在 `onWolfTick` 的捡球分支（③）前加了判据：

`java
if (wolf.isOrderedToSit()) {
    return;
}
`

### 有意保留的例外

**① 吐球那条不受限制** —— 狗嘴里叼着球时被命令坐下，它会**先把球交给主人再坐**。
不这样的话球就永远含在嘴里（`DOG_HELD_BALL` 附件一直挂着），既捡不了新的也扔不出来。

### 现在的坐姿判据总表（5 处）

| # | 位置 | 坐着的狗 |
|---|---|---|
| ① | `onWolfTick` 拦截分支 | 不追 |
| ② | `tryStartInterceptChase` | 不追、不给速度 V / 跳跃 buff |
| ③ | `tryIntercept`（模组球命中） | 不拦，正常挨打 |
| ④ | `onIncomingDamage`（原版弹射物命中） | 不拦，正常挨打 |
| ⑤ | `onWolfTick` 捡球分支（本版新增） | 不捡 |

**验证**：编译 BUILD SUCCESSFUL；重启后无崩溃，`[旋转工艺] Rotation_Craft 1.2.1.10` 正常加载到主菜单；
验证完成后已关闭 Minecraft 与其 cmd 窗口。
## 1.2.1.9 —— 坐下的狗不拦截（作者 2026-11-22）

作者原话：「狗在坐下的时候也会拦截，修一下」

### 判据选的是哪个

`TamableAnimal` 里有两个相关方法：

| 方法 | 含义 |
|---|---|
| `isOrderedToSit()` | <b>主人命令它坐下</b>（意图，坐下动画期间就为 true） |
| `isInSittingPose()` | 当前姿势确实是坐着（实际） |

用 **`isOrderedToSit()`** —— 主人让它坐，它就不该动，比等动画播完更符合语义。

### 四个入口全加

| # | 位置 | 作用 |
|---|---|---|
| ① | `onWolfTick` 的拦截分支 | `else if (!wolf.isOrderedToSit() && tryStartInterceptChase(...))` |
| ② | `tryStartInterceptChase` 开头 | 坐着的直接 false ⇒ **不追、也不给速度 V / 跳跃 buff** |
| ③ | `tryIntercept`（模组球命中） | 坐着的返回 false ⇒ 正常挨打 |
| ④ | `onIncomingDamage`（原版弹射物命中） | 坐着的直接 return ⇒ 正常挨打 |

② 是关键：拦截的加速 buff 是**每 tick 给**的，如果坐着的狗还能进这个分支，
会一直挂着速度 V 却原地不动 —— 看着比不拦还怪。

**验证**：编译 BUILD SUCCESSFUL；重启后无崩溃，`[旋转工艺] Rotation_Craft 1.2.1.9` 正常加载到主菜单。
## 1.2.1.8 —— 中键归还原版（作者 2026-11-19）

作者原话：「中键的所有功能都被你静默了？把原版的那些功能放出来，只把这个 mod 的功能静默」

### 中键在原版是干什么的

`java
// AbstractContainerScreen（原版）
if (button == 2) → ClickType.CLONE      // 创造模式：中键复制物品
`

游戏里没开界面时，中键是**选取方块（pick block）**。

### 我漏掉的那一处

`AbstractContainerMenuMixin` 里的 `TIDY_ON_CLICK_ENABLED` **早就按作者 2026-11-02
的要求关掉了**（「中键整理功能静默，留一个接口备用」）。

但 `BallTidyButton` 里有**第二条路**没跟着关：

- `onClientTick` —— KeyMapping 那条（`TIDY_KEY.consumeClick()`）
- `onMouseButton` —— **鼠标事件直拦那条**，命中后 `event.setCanceled(true)`

第二条一旦取消，那次点击**再也到不了原版** ⇒ 背包里中键复制物品的功能就没了。
这就是「中键所有功能都被静默」的来源。

### 改法

新增总开关，与 Mixin 里那个同一语义：

`java
private static final boolean TIDY_ON_MIDDLE_ENABLED = false;
`

两处拦截各自开头加 `if (!TIDY_ON_MIDDLE_ENABLED) return;` ——

- `onClientTick` 直接返回 ⇒ 不 consume，KeyMapping 也不吃这次点击
- `onMouseButton` 直接返回 ⇒ **不 setCanceled**，原版照常收到这次中键

逻辑一条没删，改回 `true` 即恢复。

### 核查

全仓库扫 `button == 2` / `ClickType.CLONE` / `PICKUP_ALL` / `MouseButton.Pre` / `setCanceled`，
除这两处之外，其余 `setCanceled` 全部指向别的功能（苦力怕爆炸、箭矢替换、不死效果、
猪灵引诱、狗拦截），**没有任何一处再碰中键**。

**验证**：编译 BUILD SUCCESSFUL；重启后无崩溃，`[旋转工艺] Rotation_Craft 1.2.1.8` 正常加载到主菜单。
## 1.2.1.7 —— 拦截 CD 期间不做拦截动作（作者 2026-11-19）

作者原话：「在拦截 cd 的时候就不要让狗做出拦截动作了」

**原来其实已经判了一次 CD**：`onWolfTick` 里 `now >= DOG_INTERCEPT_READY_AT` 才进
`tryStartInterceptChase`。所以**追球**这条在 CD 中是停的。

**那为什么还会看到「狗在拦」**：拦截成功时给的那 3 秒速度 V + 跳跃提升 III **会残留**——
CD 是 10 秒、buff 是 3 秒，这 3 秒里狗还在高速跑跳，视觉上就是「CD 中还在拦」。

### 改了三处

1. **CD 期间主动清掉拦截 buff**（新增 `clearInterceptBuff`）——
   只认**等级正好对上**的那一档（速度 V = amplifier 4、跳跃提升 III = amplifier 2），
   所以低血量档给的速度 II（amplifier 1）不会被误删
2. **CD 期间连「站到路线上」都不做** —— `onWolfTick` 改成
   `if (CD 中) { clearInterceptBuff(); } else if (tryStartInterceptChase(...)) { return; }`，
   走 CD 分支时直接落到捡球逻辑
3. **`tryStartInterceptChase` 内部再判一次 CD**（双保险，防将来别处调用绕过外层）

**验证**：编译 BUILD SUCCESSFUL；重启后无崩溃、java 正常到主菜单。
## 1.2.1.6 —— 拦截三项修正（作者 2026-11-19）

### ① 不拦主人自己扔的东西

原来狗会把主人刚甩出去的球当成「飞向主人的威胁」去拦。两处都加了判据：

`java
if (proj.getOwner() == owner) continue;   // tryStartInterceptChase（不要追）
if (ball.getOwner() == owner) return false;   // tryIntercept（真的不拦）
`

### ② 拦截对原版弹射物生效

**实现方式**：挂在 `LivingIncomingDamageEvent` 上，不 Mixin 弹射物。

理由：原版弹射物继承链各不相同（`AbstractArrow` 下有 `Arrow` / `SpectralArrow` /
`ThrownTrident`，火球那边还有 `LargeFireball` / `SmallFireball`），
逐个 Mixin `onHitEntity` 侵入面太大；而伤害事件是官方扩展点、一处覆盖全部，
且**天然就是「已经命中了」那一刻**，正好对应「被击中才算触发拦截」的语义。

**掉落物映射**（`interceptLootFor`）：

| 弹射物 | 拦下后嘴里变成 |
|---|---|
| `SpectralArrow`（光灵箭） | `Items.SPECTRAL_ARROW` |
| `Arrow`（箭） | `Items.ARROW` |
| `Fireball`（烈焰弹 / 大火球 / 小火球） | `Items.FIRE_CHARGE` |

⚠️ **先判 `SpectralArrow` 再判 `Arrow`** —— 两者是兄弟（都 extends `AbstractArrow`），
顺序写反会把光灵箭当成普通箭。

拦截成功：取消伤害 + 叼住掉落物 + 拦截 CD 10 秒 + 捡球 CD 一起重置 + `discard()` 弹射物。

### ③ 拦不住的也会去挡（但正常受伤）

`tryStartInterceptChase` 的扫描对象从 `BallProjectile` 放宽到**所有 `Projectile`** ——
狗对任何飞向主人的弹射物都会按实时预判去挡。

但**能不能真拦住**由两处判据决定：

- **球** → 走 `BallPhysicsCore.onHitEntity`（那边还会置 `interceptedByDog` 沉默命中效果）
- **箭 / 光灵箭 / 烈焰弹** → 走 `LivingIncomingDamageEvent`
- **其余**（三叉戟、潜影贝弹、凋零头……）→ `interceptLootFor` 返回空栈 ⇒ **放行**，
  正常造成伤害、效果不沉默

这正是作者要的「无法被拦截的弹射物狗也会试图挡住，但是会正常造成伤害」。

**验证**：编译 BUILD SUCCESSFUL；重启后无 `Preparing crash report`、无 Mixin 错误、游戏正常到主菜单。
## 1.2.1.5 —— 修「启动失败」（Mixin 跨包访问的两个错）

作者 2026-11-19：「启动失败了」

### 错误一：把 Mixin 模板类当真实类型强转

`
Resolution error: unable to find corresponding type for
com/mcmodworkspace/moreballs/mixin/client/WolfRenderStateMixin
in hierarchy of net/minecraft/client/renderer/entity/WolfRenderer
`

我写的是 `((WolfRenderStateMixin) (Object) state).rotationCraft`。

**Mixin 类在运行时不作为真实类型存在** —— 它只是编译期模板，成员会被织入目标类
（`WolfRenderState`）。所以对它做强转必然解析失败。

**修法**：定义接口 → Mixin 让目标类 `implements` 它 → 调用方强转成**接口**。
新增 `client.DogHeldBallAccess` / `client.WolfHeadAccess` 两个接口。

### 错误二：接口被放进了 Mixin 专有包

`
com.mcmodworkspace.moreballs.mixin.client.WolfHeadAccess is in a defined mixin package
com.mcmodworkspace.moreballs.mixin.* owned by rotation_craft.mixins.json
and cannot be referenced directly
`

`mixins.json` 里的 `package` 是 `com.mcmodworkspace.moreballs.mixin` ——
**那个包是 Mixin 的专有领地，放在里面的类不能被普通代码直接引用**。

**修法**：两个接口从 `mixin/client/` 移到 `client/` 包；三个 Mixin 按需 import。

### 最终结构

| 文件 | 位置 | 作用 |
|---|---|---|
| `DogHeldBallAccess` | `client/` | 接口：读狗嘴里的球 |
| `WolfHeadAccess` | `client/` | 接口：读 `WolfModel.head` |
| `WolfRenderStateMixin` | `mixin/client/` | implements 前者，挂字段 |
| `WolfModelMixin` | `mixin/client/` | implements 后者，暴露 head |
| `WolfRendererMixin` | `mixin/client/` | 每帧填充状态（转接口读） |
| `DogHeldBallLayer` | `client/` | 画出来（转接口读） |

**验证**：编译 BUILD SUCCESSFUL；重启后日志无 `Preparing crash report`、
无 `Mixin apply ... failed`、无 `cannot be referenced directly`，游戏正常到主菜单。
## 1.2.1.3 —— 版本号归位（按四大类规则重编）

作者 2026-11-19：「版本号应该改成 1.2.1.3 了吧，按照规则」

**为什么该动 C 位**：狗（Wolf）的捡球与拦截是**一整套新的行为体系** ——
扫描 → 稀有度排序 → 寻路 → 叼取 → 交付，外加拦截的路线预判与命中判定。
按 `AGENTS.md` 的版本号规则：

| 位 | 触发条件 |
|---|---|
| **C** | **新增一个大类内容**（新物品大类 / 新维度 / **新体系**）✓ 就是这一批 |

所以本批从 `1.2.0.x` 提升到 `1.2.1.x`（B 位不动 —— 这不是玩法大改版，
而是在既有玩法上多了一类生物行为；A 位更不该动）。

**重编结果**（同日三条，均未对外发布过，属更正而非改写历史）：

| 原编号 | 新编号 | 内容 |
|---|---|---|
| 1.2.0.140 | **1.2.1.0** | 狗的捡球 / 拦截首发（含叼球渲染） |
| 1.2.0.141 | **1.2.1.1** | 拦截不再摆到预判点 |
| 1.2.0.142 | **1.2.1.2** | 拦截改为实时预判 |
| —— | **1.2.1.3** | 本版：版本号归位 |

**`mod_version` 已同步为 `1.2.1.3`。**
## 1.2.1.2 —— 狗拦截改为「实时预判」（作者 2026-11-19）

作者原话：「不要追，就实时预判」

**三个版本的演进**（都是为了同一个目标：狗不该被摆来摆去，却又能真的拦到球）：

| 版本 | 做法 | 问题 |
|---|---|---|
| 1.2.0.140 | moveTo(球前方 2 格的固定预判点) | 那个点在半空，狗够不到只能反复起跳/贴墙，**看着像被瞬移过去** |
| 1.2.0.141 | moveTo(球的当前位置) | 变成追尾，球一快就**永远差一步** |
| **1.2.0.142** | **每 tick 重算球的未来位置** | 目标点是移动的，狗按自己的能力跑 |

### 现在的算法

`java
// ① 狗自己的实际水平速度（格/刻）：基础属性 × 速度 V 加成 × 寻路倍率
double baseSpeed = wolf.getAttributeValue(Attributes.MOVEMENT_SPEED);
double speedBuff = 1.0D + 0.2D * (INTERCEPT_SPEED_AMP + 1);   // 速度 V = 每级 +20%
double dogSpeedPerTick = Math.max(0.05D, baseSpeed * speedBuff * INTERCEPT_CHASE_SPEED);

// ② 抵达时长 = 水平距离 / 狗速，封顶 1 秒（免得球在天边时算出荒唐的点）
double ticksToArrive = Math.min(INTERCEPT_MAX_LEAD_TICKS, dist / dogSpeedPerTick);

// ③ 预判点 = 球当前位置 + 球速 × 抵达时长；y 用狗自身高度（可站立）
Vec3 predicted = ballPos.add(ballVel.scale(ticksToArrive));
wolf.getNavigation().moveTo(predicted.x, wolf.getY(), predicted.z, INTERCEPT_CHASE_SPEED);
`

要点：

- **每 tick 重算** —— 不是一次性固定点（那会在空气里），也不是跟着球屁股跑
- **预判时长按狗自己的能力算** —— 手里有速度 V 就跑得快、预判得远，这正是
  作者说的「根据自己的 buff 计算拦截」
- **y 用狗自己的高度** —— 目标点永远落在可站立的地面上，狗不会为了够空中点而乱跳
- **封顶 1 秒**（INTERCEPT_MAX_LEAD_TICKS = 20）—— 距离远时不把点推到天边

起跳逻辑不变：只在水**平 2.5 格内且球比狗高 1 格以上**时跳。

**验证**：编译 BUILD SUCCESSFUL；teleport 全文件零命中。
## 1.2.1.1 —— 狗拦截不再「摆到预判点」（作者 2026-11-19）

作者原话：「拦截过程中不要让狗瞬移过去，就让狗根据自己的 buff 计算拦截。」

**原来**（1.2.0.140）：

`java
Vec3 spot = ballPos.add(toOwner.scale(2.0D));          // 球前方 2 格的「预判点」
wolf.getNavigation().moveTo(spot.x, spot.y, spot.z, 1.3D);
`

那个预判点**通常在半空中** —— 狗为了够到它只能不停起跳、或者贴墙卡住，
视觉上就像被「瞬移」过去摆在那儿。

**现在**：只把**球的水平位置**当目标，y 用**狗自己的高度**（永远是可站立的）：

`java
wolf.getNavigation().moveTo(ballPos.x, wolf.getY(), ballPos.z, INTERCEPT_CHASE_SPEED);
`

追不追得上完全由狗自己的移动能力决定 —— 它手里有「进入拦截时给的速度 V」，
这才符合「根据 buff 计算拦截」的意思。

**起跳也改成按实际距离判**：只有「水平 2.5 格内 **且** 球比狗高 1 格以上」才跳。
平飞过来的球不需要跳，狗跑过去就能撞上。

新增三个常量：INTERCEPT_CHASE_SPEED = 1.6、INTERCEPT_JUMP_HORIZ = 2.5、
INTERCEPT_JUMP_HEIGHT = 1.0。

**验证**：全文件扫描 teleport 无命中；moveTo 只剩三处（捡球、叼球回主人、拦截追球），
拦截那处已改为水平定位。
## 1.2.1.0 —— 狗的捡球 / 拦截（作者 2026-11-19 指定）

### 前置审计：接球确实没有「击中效果」

| 路径 | 位置 | 现状 |
|---|---|---|
| 玩家接球 | `BallPhysicsCore` `interact()` | 结算一半伤害 + 音效 + 扣耐久 + 收进手里，**没有任何词条效果** |
| 怪接球 | `BallMobAI.tryCatchBall` | 设主手 + 设 target + `discard()`，**伤害和效果都不结算**（`onHitEntity` 早退） |

命中效果的真实入口是 `BallPhysicsCore.onHitEntity`（【脉冲】在 `onHit` 里走 `RedstonePulse.detonate`）。

### 新增 `DogBallBehavior`（服务端）

**捡球**：扫主人 12 格内的「静止球实体」+「掉落物形态的球」→ 按稀有度取最优 → 寻路过去叼起 → 回主人身边抛给他。CD 从抛出那刻起算。

**稀有度**（`rarityOf`）：普通球读 `profile.rarity()`；**组合球必须单独算**
（`comboProfile` 把它的 rarity 恒设为 0，直接用会让所有组合球都算最稀有）——
读 `combo_sources`，**任一份是 0 则整颗视为 0**，否则取算术平均。

**血量三档**：狼铠短路成 HIGH；MID 只在捡球 CD 期间清掉「不是打我的人」的目标（保留挨打还手）；LOW 清空目标、叼球时挂速度 II。

**拦截**（`tryIntercept`，由 `onHitEntity` 在伤害结算前调用，与 `tryCatchBall` 同一位置）：
成功率按**难度** —— 简单 100% / 普通 90% / 困难 75%。成功时狗不掉血、叼球、拦截 CD 10 秒 + 捡球 CD 一起重置；失败返回 false，球正常打在狗身上。

**加速的位置**（作者 2026-11-19 明确纠正）：3 秒速度 V + 跳跃提升 III 是
**「进入拦截动作」时给**（`tryStartInterceptChase` 选定目标之后），
**不是拦截成功后才给** —— 狗要靠这个加速才追得上球。

### 新增叼球渲染

- `mixin/client/WolfRenderStateMixin` —— 给 `WolfRenderState` 挂 `ItemStackRenderState` 字段
  （原版 `HoldingEntityRenderState` 是一个**类**而不是接口，Mixin 改不了父类）
- `mixin/client/WolfRendererMixin` —— `extractRenderState` TAIL 里填它，
  用的是 `Minecraft.getInstance().getItemModelResolver().updateForLiving(..., GROUND, entity)`
  （原版狐狸那一行的同构写法）
- `mixin/client/WolfModelMixin` —— 暴露 `WolfModel.head`（它是 `protected`，
  而本模组渲染层在别的包）
- `client/DogHeldBallLayer` —— 结构照抄 `FoxHeldItemLayer`，偏移量按狗的吻部调成 `(0, 0.22, -0.55)`

四者都带 `require = 0`，原版改签名时安静跳过。

### 编译期踩到的 26.2 改名（都记在代码注释里）

| 写法 | 26.2 实际 |
|---|---|
| `animal.Wolf` | `animal.wolf.Wolf` |
| `MobEffects.MOVEMENT_SPEED` | `MobEffects.SPEED` |
| `client.model.ModelPart` | `client.model.geom.ModelPart` |
| `EntityType.WOLF` | **`EntityTypes.WOLF`**（复数类） |
| `wolf.hasImpulse` | 字段已移除 |
| `@Shadow EntityRenderer.itemModelResolver` | 影子不到父类字段，改用 `Minecraft.getItemModelResolver()` |
## 1.2.0.137 —— 按作者要求回退 136

**作者 2026-11-18**：「改回上一版吧」

**回退内容**：删除 1.2.0.136 加在 `BallPhysicsCore.ballTickPre()` 里的那句
`if (this.shriekDone && this.returnToOwner && this.homingToOwner()) return;`
（连注释一起），回到 1.2.0.135 的状态。

**保留不动**：1.2.0.135 的线长屏障方案 ——
`BallExtraTraits.shriek()` 里的 `range`（有绳长约束的锤头把射程收到剩余绳长，
球本体仍是 256 格）。作者已确认这个方案可行。

### 当前状态

- 【尖啸】打空气 → 锤头停在线长球面上（屏障）✓ 保留
- 停住之后的回归：**回到 135 的行为**（不再有 136 那条额外入口）

### 验证

- 编译 BUILD SUCCESSFUL
- `shriekDone && this.returnToOwner` 全文件扫描：无残留
- `BallExtraTraits` L349 `double range = SHRIEK_MAX_RANGE` 仍在
## 1.2.0.136 —— 打空气的锤头改为走**同一条**回归代码

**作者 2026-11-18 反馈**：「这个回归和撞地回归感觉上不一样，撞地是正常回归，
打空气回归的时候绳子会抽搐，更像是强制收绳，你确定这两处使用的都是回归代码吗？」
（并确认 135 的线长屏障方案可行）

### 回答：确实不是同一处

| 场景 | 走的路 |
|---|---|
| **撞地** | 锤头脚下有方块 ⇒ 落定判定通过 ⇒ 进落定分支那句 `if (returnToOwner && homingToOwner())` ⇒ `homingToOwner0()`：0.6 起、每刻 +0.09、封顶 4.0，并开 `noPhysics` + `noGravity` 平滑飞行 |
| **打空气（135 之后）** | 尖啸被线长屏障收尾，锤头停在 30 格**半空**，脚下没有方块 ⇒ `hasSupportBelow()` 恒 false ⇒ **永远不落定** ⇒ 落定分支那四个 `homingToOwner()` 调用点**一个都进不去** ⇒ 只剩 `applyRopeConstraint` 在原地反复投影 |

**「绳子抽搐 / 更像强制收绳」就是第二行**：它压根没进回归，是绳子约束在下落与投影之间来回拉扯。

### 修法

`BallPhysicsCore.ballTickPre()`（L1785，紧跟忠诚段之后）补一条入口：

`java
if (this.shriekDone && this.returnToOwner && this.homingToOwner()) {
    return;   // 本 tick 已由回归接管，常规静止处理让路
}
`

尖啸这一趟既然已经收尾（`shriekDone`），就不存在「还没飞完」，直接交给**同一个**
`homingToOwner()` —— 与撞地路径共用全部回归逻辑：加速曲线、穿墙、无重力一模一样。

### 与 132 的关系

132 加过同一行，当时按作者要求删掉了（因为那版同时还在改别的）。
本版重新加回，理由不同：**这次的目标就是让两条路径共用同一处回归代码**，
不再是「另开一条回归捷径」。

### 影响面

`shriekDone` 在没触发尖啸时**恒为 false** ⇒ 潮汐 / 铁球等其余球种完全不受影响。

### 验证

- 编译 BUILD SUCCESSFUL
- 回读确认入口在 `BallPhysicsCore` L1785
## 1.2.0.135 —— 【尖啸】在线长上限处立「一次性屏障」

**作者 2026-11-18 报**：「还是打空气回归会慢。要不然这样，【尖啸】触发的时候在线长上限处
先生成一个屏障，让锤头可以撞到屏障后正常回归，屏障在接受一次撞击后立即消失。」

### 根因（打空气为什么和撞墙不一样）

`BallExtraTraits.shriek()` 的射线每段射 `SHRIEK_MAX_RANGE = 256` 格：

- **撞到方块**：`level.clip` 命中，落点就在墙面上（通常远小于 30 格）⇒ 锤头停在近处 ⇒ 回归正常
- **打空气**：`clip` 返回 MISS，`end = to`（**256 格外**）⇒ 循环末尾
  `shriekLand(lastPoint, null)` 把锤头**直接钉在那儿** ⇒ 线长判定被越过 ⇒
  全靠绳子把它从 256 格拽回 30 格球面 ⇒ 就是「回归非常慢」

### 修法：把线长上限当成一道一次性屏障

`shriek()` 里新增局部量 `range`：

`java
double range = SHRIEK_MAX_RANGE;
if (ball instanceof com.mcmodworkspace.moreballs.entity.FlailHeadEntity ropeHead) {
    double rope = Math.max(1.0D, ropeHead.maxRopeLength());
    double used = owner != null
            ? owner.getEyePosition().distanceTo(from)
            : from.distanceTo(ball.position());
    range = Math.max(0.0D, Math.min(range, rope - used));
}
`

量的是**剩余绳长**（`线长 - 已用`），不是固定 30 —— 出手点本身就在主人前方几格，
固定 30 会落到 35 格上，照样超线长。

射程与「总射程用完」两处都改用 `range`：

`java
Vec3 to = cursor.add(dir.scale(range));                 // 每段射程
if (bounce >= maxBounces || cursor.distanceTo(from) >= range) break;
`

### 为什么这就是「屏障」

- 屏障的语义 = **锤头飞不出这个球面**，射线走到那儿就收尾
- 屏障只活这一趟：`range` 是本次调用里的局部量，**算完即弃**，
  不需要往世界里生成任何实体，也就没有「撞完要清掉」的收尾问题
- 撞击照常结算：`shriekSegment` 的 `miss` 参数在方法体里**根本没用到**
  （只决定调用方要不要继续走下一段），所以落点音效 / 音爆 / 范围伤害都照旧

### 影响面

- **球本体（回响球，没有绳子）**：`instanceof FlailHeadEntity` 不进，
  `range` 仍是 256 ⇒ **行为一个字节没变**
- **流星锤锤头**：射程收紧到剩余绳长 ⇒ 打空气也停在 30 格内 ⇒ 回归正常
- **带回响组件的组合球做的锤头**：同样是 `FlailHeadEntity`，同样生效

### 验证

- 编译 BUILD SUCCESSFUL
- 回读确认：`owner` 在 L320 声明、`range` 在 L349 使用（顺序正确）；
  两处射程判断都已改用 `range`
## 1.2.0.134 —— 【尖啸】锤头的判定线长放宽到 40（实际仍停在 30）

**作者 2026-11-18 报的现象**：「回响流星锤的线长限制确认一下，是不是经常没有正确的停在
30 格而是更远的距离，导致回归代码出现 bug。」

### 确认：线长确实会被尖啸绕过

`BallExtraTraits` 里：

- `SHRIEK_MAX_RANGE = 256.0D`（尖啸射线的距离上限，作者 2026-10-16 指定）
- `shriek()` 是「把整条轨迹算完、**球直接停到落点**」

所以锤头一触发尖啸，位置**直接跳到最多 256 格外的落点**，`lineLength()` 远远越过 30。
之后绳子约束又把它拉回 30 格球面上 —— 于是「刚过 30 判一次 → 拉回来 → 下一 tick 又 30.x」
反复触发，线长上限与回归的时序就错乱了。

1.2.0.130 的诊断日志也印证过：`tick=40 line=30.20/30.00 dist=28.31` ——
记录到的线长确实超过 30。

### 修法（按作者方案）

`FlailHeadEntity`：

- 新增常量 `SHRIEK_SNAP_THRESHOLD = 40.0D`
- 新增字段 `private double snapThreshold = -1.0D;`（首次 `tickFlying` 时按 profile 定值）
- 线长弹回判定从 `this.lineLength() >= this.maxRopeLength`
  改成 `this.lineLength() >= this.snapThreshold`
- `snapThreshold` 的取值：`profile().hasFlag(FLAG_SHRIEK)` ⇒ **40**，否则 ⇒ `this.maxRopeLength`（30）

### 「隐藏 40 / 实际 30」是怎么保证的

| 项 | 值 | 说明 |
|---|---|---|
| 判定阈值 `snapThreshold` | 尖啸球 **40** | 留余量，避免 30.x 反复触发 |
| 实际约束 `maxRopeLength` | **30**（未改动） | 球面半径、收线、`ropeLimit` 全走它 |
| 物品面板「线长」 | **30** | `FlailItem` L366-367 用的是 `MAX_LINE_LENGTH` 常量，没动 |

所以：**玩家看到的数字是 30，锤头真正停下的位置也是 30**，只有内部「什么时候算到顶」
这一条判断放宽到了 40。

### 验证

- 编译 BUILD SUCCESSFUL
- 回读确认：`snapThreshold` 在 L206（字段）/ L955-956（定值）/ L960（判定）；
  `maxRopeLength` 仍在 L175 且值未变；`FlailItem` 的 tooltip 仍读 `MAX_LINE_LENGTH`
## 1.2.0.133 —— 只保留「让等待失效」这一条（作者 2026-11-18 更正）

作者原话：「不是让你改回归逻辑，是改成【尖啸】会让落地后的等待这一条失效，
不需要添加额外功能的代码。」

**132 里多做了一件**：在 `ballTickPre()` 加了一个「到达尽头就直接起回归」的入口
（`if (shriekDone && returnToOwner && homingToOwner()) return;`）—— 那等于**改了回归的启动条件**，
属于额外功能。**本版删除**。

**现在只剩一处改动**，`BallPhysicsCore.homingToOwner0()` L4134：

`java
if (!this.shriekDone && ++this.homingDelayTicks < HOMING_DELAY_TICKS) {
    return false;
}
`

原来是无条件 `++homingDelayTicks < HOMING_DELAY_TICKS`。加一个 `!this.shriekDone` 之后：

- **触发过尖啸的球**（回响球 / 带回响组件的组合球）：`shriekDone == true` ⇒ 短路 ⇒
  **落地后不再等那 0.5 秒**，落定即起飞
- **其余球种**：`shriekDone` 恒为 false ⇒ 判定与原来完全一致，**一个字节没变**

回归的启动条件（落定）没有动 —— 尖啸球照样要落地落定才回家，只是不再额外等 0.5 秒。

### 验证

- 编译 BUILD SUCCESSFUL
- 全仓库扫描 `shriekDone`：除本处外全是原有代码（L1539 / L1561 / L1620 / L3104 / L1617 注释）
- `FlailHeadEntity` 已无 `homingToOwner()` 调用（129/131 那段回退干净）
## 1.2.0.132 —— 回退 129/131 的做法，改由【尖啸】词条处理（作者 2026-11-18 指定）

### 回退

**删掉 1.2.0.129 / 131 加在 `FlailHeadEntity.tickFlying()` 里的那段**：

`java
// 已删除
if (this.stage() == Stage.FLYING && this.autoRetrieveWanted()
        && this.lineLength() >= this.maxRopeLength
        && this.homingToOwner()) { return; }
`

那段是「锤头一到线长就走回归」，判据挂在**锤头**上，会连带影响所有带自动回收词条的锤头。

### 新做法：给【尖啸】加一个隐藏效果

作者原话：「给【尖啸】词条添加一个隐藏效果，即不受等待一秒后开始回归的判定，
而是到达尽头就开始回归，这样不管是回响球还是带有回响组件的组合球触发了尖啸
都可以避免这个 bug。」

判据改到**词条**上（`shriekDone`），两处改动都在 `BallPhysicsCore`：

**① `ballTickPre()`（L1780）—— 到达尽头就直接起回归，不经过落定分支**

`java
if (this.shriekDone && this.returnToOwner && this.homingToOwner()) {
    return;
}
`

回归原来的四个启动点全在落定判定之后，而落定要求「速度 < 0.03 + 脚下有支撑」。
锤头被绳子吊着时 `hasSupportBelow()` 恒为 false，永远进不去 —— 这就是「均匀地慢」的根。
尖啸这一趟既然已经打完（`shriekDone`），就不存在「继续飞完」这回事，直接交给回归。

**② `homingToOwner0()`（L4160）—— 跳过 `HOMING_DELAY_TICKS` 的 0.5 秒等待**

`java
if (!this.shriekDone && ++this.homingDelayTicks < HOMING_DELAY_TICKS) {
    return false;
}
`

原判定是「落地后等 0.5 秒再起飞」，尖啸球这时已经停在落点上了，再拖一下手感就是「迟迟不走」。

### 影响面

`shriekDone` 在没触发尖啸时**恒为 false**，所以：

- 潮汐球、铁球等**不带【尖啸】的球种**：两个判据都短路，**行为一个字节没变**
- **回响球**：触发尖啸后到达尽头即回归
- **带回响组件的组合球**：判据在词条上（`profile.hasFlag(FLAG_SHRIEK)`），组合同样生效

### 验证

- 编译 BUILD SUCCESSFUL
- 修复后遍历确认：`FlailHeadEntity` 已无 `homingToOwner` 调用（回退干净）；
  两处新判据分别在 `BallPhysicsCore` L1780 / L4160；无诊断日志残留
## 1.2.0.131 —— 回响流星锤回收修复（实测验证通过）

**1.2.0.130 是带诊断日志的验证版**（[flail-diag]，只在服务端每 10 刻打一行），
本版把它删干净，逻辑与 130 完全一致。

**实测数据**（1.2.0.130，回响流星锤投出后松手）：

`
tick=30  stage=FLYING retrieving=false line=1.61/30.00  dist=31.00 speed=0.000 noGravity=false
tick=40  stage=FLYING retrieving=false line=30.20/30.00 dist=28.31 speed=0.780 noGravity=true
tick=50  stage=FLYING retrieving=false line=19.25/30.00 dist=16.47 speed=1.680 noGravity=true
`

- tick=40 时 line=30.20 ≥ maxRopeLength(30.00) → 1.2.0.129 加的判断触发 → 回归接管
  （
oGravity=true 是 homingToOwner0 的特征）
- 距离 31.00 → 28.31 → 16.47，速度 0 → 0.78 → 1.68（0.6 + homingTicks × 0.09 的加速曲线）
- 10 刻走了 11.84 格 = **1.18 格/刻**，原来是 SNAP_BACK_SPEED 的 0.35 格/刻，**快 3.4 倍**

**修复内容**（FlailHeadEntity.tickFlying()，autoRetrieveWanted() 置位之后）：

`java
if (this.stage() == Stage.FLYING && this.autoRetrieveWanted()
        && this.lineLength() >= this.maxRopeLength
        && this.homingToOwner()) {
    return;
}
`

**根因回顾**：球的回归只在落定分支启动（BallPhysicsCore L2050/2064/2108/2114 四处，
全在 hasSupportBelow() 判定之后），而锤头被绳子吊着时 hasSupportBelow() 恒为 false，
永远不落定 ⇒ 回归一次都不启动，只剩 SNAP_BACK_SPEED = 0.35 格/刻的飘。
回响 weight=0 初速 14，弹回后在空中飘得最久，所以只有它明显；
潮汐 weight=6 很快落地落定，回归正常。

**遗留**：本次只覆盖「超出线长」这一条路径。若锤头在 30 格**以内**悬空（不落地）时
仍然慢，说明还有第二条路径 —— 届时加回 [flail-diag] 日志按同样方法定位。
## 1.2.0.129 —— 回响流星锤回收「均匀地慢」修复

**现象**（作者 2026-11-13）：「回响流星锤的回收有变慢了，这次是很均匀的慢，不是一顿一顿的；潮汐流星锤的正常。」
补充：「松手以后锤头自己飘回来，很慢」「有时正常有时很慢」「之前很快」。

**根因**：球的「回归」（homingToOwner0）**只在落定分支里启动** ——
BallPhysicsCore 里 if (returnToOwner && homingToOwner()) 一共四处
（L2050 / L2064 / L2108 / L2114），全都在落定判定之后，而落定要求
`hasSupportBelow()`（脚下有方块）**且**速度低于阈值。

锤头是被绳子吊着的：到达线长上限（30 格）时只拿到 SNAP_BACK_SPEED（0.35 格/刻）
的初速，之后**一直在空中飘** —— hasSupportBelow() 恒为 false，**永远不落定**，
于是回归一次都不会启动，全程只剩 0.35 格/刻（= 7 格/秒），表现为「均匀地慢」。

**为什么只有回响受影响**：它 weight = 0，withWeight 把初速度抬到 14
（`BASE_LAUNCH_SPEED - (0 - 4)`），弹回后在空中飘得更久、更难落地；
潮汐 weight = 6 初速 8，很快砸到地上落定，回归正常启动。
这也解释了「有时正常有时很慢」—— 只要锤头恰好落地了，回归就正常。

**修法**：锤头本来就有绳子约束，不需要靠「落地」判断该不该回家 ——
**绳子绷紧（到达线长）就是「该回家了」**。在 `tickFlying()` 里
（`autoRetrieveWanted()` 置位之后）加一段：

`java
if (this.stage() == Stage.FLYING && this.autoRetrieveWanted()
        && this.lineLength() >= this.maxRopeLength
        && this.homingToOwner()) {
    return;
}
`

交给回归接管后速度是 0.6 起、每刻 +0.09、封顶 4.0 格/刻，比 0.35 的飘快一个量级。

**遍历过的链路**（改前 / 改后都读过全文）：
tickReturning（L1103-1193）、
ecoverSpeed（30 / weight）、
profileOf / ballOf、homingToOwner0（L4053-4180）、homingToOwner 四个调用点、
autoRetrieveWanted、线长弹回（L927-946）、SNAP_BACK_SPEED、
isShriekFlying / effectiveSpeed（确认它们**不**参与移动判定）。

**修复后遍历抓到一处编译错误**：
eturnToOwner 是 BallPhysicsCore 的 private 字段，
子类访问不到 —— 改用本类的 autoRetrieveWanted()。编译已通过。

**待作者实测确认**：本次只改了「超出线长」这一条路径。若松手后（未到线长）仍然慢，
说明还有另一条路径，需要加日志观测 stage / isRetrieving / homingBack / homingTicks。
## 1.2.0.128 —— 移除组合球诊断日志（验证完成后的清理）

- 删除 1.2.0.127 加在 `BallComboRecipe.Vertical/Square.matches()` 开头的两行 INFO 诊断日志。
- **组合球真实合成验证通过**（1.2.0.127 上实测）：
  - `Square.matches` 收到 `w=2 h=2 size=4`，四格均为带 `fragment_source` 的 `ball_quarter` → 匹配
  - 结果格产出四色组合球（木 / 圆石 / 铁 / 金），`combo_slot_3 = 2` 与左下格来源一致
  - 玩家背包确认为 1 个 `rotation_craft:combo_ball`
- 同时确认的设计事实：
  - `CraftingInput.ofPositioned` **按非空包围盒裁剪**（1 格 → 1×1，横排 2 格 → 2×1，四格 → 2×2），
    所以 `Vertical`（要求 1×2 竖排）与 `Square`（要求 2×2）的条件都是可满足的
  - `RecipeMap.getRecipesFor` 在 `container.isEmpty()` 时直接返回空流 —— **合成格空着时 matches 不会被调用**
  - 绕开 GUI 操作的办法：`/item replace entity @s player.crafting.0..3 with ...`
## 1.2.0.127 —— 组合球配方诊断（仅日志，无逻辑改动）

- 在 `BallComboRecipe.Vertical.matches()` / `Square.matches()` 开头各加一行 **INFO** 级诊断日志，
  打印 `width` / `height` / `size` / 首格物品。
- 目的：确认 26.2 的 `CustomRecipe.matches()` 在玩家 2×2 合成格上**是否被调用**，
  以及 `CraftingInput` 裁边后的真实尺寸（`ofPositioned` 会按非空包围盒裁剪）。
- 已验证事实：配方确实在 `RecipeManager` 里（`[ball][JEI] isHandled(...) -> true`）、
  `getType()` 返回 `RecipeType.CRAFTING`、`/recipe give` 能识别、`fragment_source` 组件写入正常。
- **无逻辑改动**，诊断完可整段删除。


### 1.2.0.125 ~ 1.2.0.126 · 修「装填不扣球」的刷球漏洞

**现象**（作者 2026-11-13 实测）：主手弩 + 副手收纳袋，轮盘选过弹后装填能成功，但**袋里的球一颗不少** —— 装几次就白拿几颗。

**根因**（`BallPouchItem.takeOneFromSlot`）：散球分支写的是

```java
segment.remove(index);
return slot;      // slot 可能是一叠（count = 20）
```

**整格拿走了**。袋里是「一格 20 颗」时，这一行等于一次交出 20 颗：袋子瞬间清空、副手拿到一叠，弩装填只消耗其中 1 颗，剩下的又被还袋逻辑收回去 —— 所以数字看起来没变。

球堆分支早在 2026-10-15 就改成了「掏一颗、壳留剩」，**散球这一支漏了同样的处理**。

**改法**：散球也只取一颗，剩下的留在原格（空了才清掉那一格）。

**实测证据**（诊断日志）：

```
修复前：[借球] 候选袋球数 20 -> 0
修复后：[借球] 候选袋球数 20 -> 19，取到=木球
       [借球] 写回stash后：stash里球数=19，countOf=19
       [还袋] 副手此刻=wooden_ball x1（isBall=true）
       [还袋] 取出袋子，球数=20，副手现在=空
       [还袋] 袋子已放回副手
```

**说明一点**：创造模式下原版**不消耗弹药**，所以装填完袋里会回到 20 —— 那是原版行为，不是本模组的 bug。

**顺带加的诊断日志**（`[ball][借球]` / `[ball][还袋]`）：把「取球前后袋里几颗、副手拿着什么、写回 stash 后多少」逐项打出来。这次定位靠的就是它们——之前几轮全靠猜，绕了很多弯路。

### 1.2.0.124 · 副手收纳袋也能装填（作者 2026-11-12 指定）

**现象**：主手弩 + 副手收纳袋时，长按 R 有轮盘，但右键装不上弹，也看不到弹药槽。

**根因**（`BallAmmoAutoLoader`）：

1. 「副手拿非球物品就不碰」那条护栏本意是保护火把 / 盾牌，**把收纳袋也一起挡了** ——
   还没走到从袋里抽球那一步就 return；
2. 而原版 `CrossbowItem.tryLoadProjectiles` 只认**手持的球**，副手拎着袋子时什么都找不到，
   装填根本起不来。这恰好是作者最自然的用法。

**改法**（照作者指定的流程）：

- `ModAttachments` 新增隐藏槽 `POUCH_STASH` —— **只放收纳袋、只能经由装填这一条路径进出**，
  玩家没有任何别的办法往里塞东西
- 蓄力开始的那一刻：袋子挪进隐藏槽 → 从袋里抽一颗选中种类的球顶上副手 →
  原版装填照常跑完（上膛动画、贴图、音效全走原版）
- 装填结束（球已进膛）或蓄力中断（松手）：**先把副手剩的球收回袋子，再把袋子换回副手**
  （顺序不能反 —— `unstashPouch` 会立刻清空隐藏槽，先取袋子的话球会落进背包而不是袋子）
- 抽不到球时**整段回滚**，袋子原样放回，绝不出现「袋子挪走了、球也没拿到」两头空
- `BallPouchHelper.allPouchStacks` 把隐藏槽的袋子也算进去 ——
  否则装填期间「袋里还剩多少」这类统计会漏掉整整一个袋子
- 玩家登出时把袋子还回副手 —— 否则装填中途退出会让袋子**永久卡在隐藏槽**里，
  下次登录背包找不到、副手也是空的

**注**：轮盘里选过弹药仍是前提。没选弹时副手不会被自动填充，`BallPouchHud` 也整块不画 ——
这是原有设计，不是缺陷。

### 组合球数值回调 · 弩外观重写 · JEI 插件（0.3.3.50 ~ 0.3.3.53）

**① 组合球数值全部回调到上一版**（作者要求）

把 0.3.3.48 改过的三处合成规则原样退回：基础数值（伤害/重量/弹跳/蓄力/不精确度）取**算术平均**；
阈值类（融化/引雷/磁吸）在 `Fragment.plus()` 里**直接相加**；【变形】按**第一份有值的来源**决定。
同时删掉了那轮新加的 `averageThresholds()`。

**② 弩上的组合球外观：两轮重写，最后定位到「事件挂错总线」**

重写过程中排掉一串问题，记录在此以免重蹈：

```java
// 反编译 NeoForge：
public class RegisterSpecialModelRendererEvent extends Event implements IModBusEvent {
    // "This event is fired on the mod event bus"
}
```

- **注册挂在了 `@EventBusSubscriber`（GAME 总线）** → 事件从不触发 → `bake()` 不被调用 →
  **模型是空的，整把弩消失，而且日志里一条报错都没有**。改为在入口类
  `modEventBus.addListener(...)`。**这类「静默空白」只能靠日志埋点定位，不能靠猜。**
- **`base` 模型不参与渲染** —— `SpecialModelWrapper` 只用它提供 display 变换与纹理依赖
  （`resolver.markDependency(this.base)`），几何必须由渲染器自己画。
- **坐标空间是 0..16**（照原版 `ItemModelGenerator` 的 `from=(0,0,7.5)` / `to=(16,16,8.5)`），
  而 `submitCustomGeometry` 的 pose **不带物品缩放** → 必须自己 `scale(1/16)`。
  写成 `0..1` 会小到看不见，写成 `0..16` 不缩放会变成几百倍大的巨物。
- **贴图管线要用 `RenderTypes.itemCutout`**（原版 `ItemFeatureRenderer` 走 `ITEM_CUTOUT`），
  用实体管线 `entityCutout` 画物品会明显偏暗。
- **组件读取要能回退**：四个 `combo_slot_N` 是派生物，`ensureComboSlots` 只在物品待在背包里时补，
  **装在弩上就不会触发** —— 渲染层改为读不到就从 `combo_sources` 现算。
- **空象限用 -1 表示**：二合一球的 `slot3/slot4` 是刻意移除的，原来「遇 null 就整体返回 null」
  会让二合一球永远只画底图。

**③ JEI 不显示组合球配方：缺「配方扩展」**

反编译 JEI 的筛选逻辑，答案只有一行：

```java
// mezz.jei.library.plugins.vanilla.crafting.CraftingRecipeCategory
public boolean isHandled(RecipeHolder<CraftingRecipe> recipe) {
    return this.extendableHelper.getOptionalRecipeExtension(recipe).isPresent();
}
```

**JEI 只显示「注册过扩展」的配方类。** 原版 `ShapedRecipe` 自带扩展，自定义配方不自带 →
被整个丢掉 → 表现是「点上去点不动、跟没配方一样」。

新增 `compat/MoreBallsJeiPlugin.java`，照 JEI 官方做法实现 `IModPlugin`：

```java
registration.getCraftingCategory().addExtension(
        BallComboRecipe.Vertical.class, comboExtension(1, 2, ModItems.EXAMPLE_HALF.get()));
registration.getCraftingCategory().addExtension(
        BallComboRecipe.Square.class,   comboExtension(2, 2, ModItems.EXAMPLE_QUARTER.get()));
```

只依赖 JEI 的 API（`compileOnly`），靠 `@JeiPlugin` 注解被发现 —— **没装 JEI 时这个类不会被加载**。

**④ README 精简**

拆出「AI 提示」「作者的话」两块，其下加项目简介；其余章节压缩表达、合并许可与声明一节。
### 首测修复续 · 【变形】改造与自动装填失效（作者实测反馈）

**① 自动装填「几乎完全失效」—— 一个 `Integer.MAX_VALUE` 初始化陷阱**

```java
int bestLeft = Integer.MAX_VALUE;        // 初始值
int left = remainingToughness(slot);     // 满耐久 → 也是 Integer.MAX_VALUE
if (left < bestLeft) { ... }             // MAX < MAX 恒为 false！
```

满耐久的球返回 `Integer.MAX_VALUE`，正好等于初始值，于是**一颗都选不中**。
而「袋里全是满耐久的球」正是最常见的情况，所以看起来整个功能都坏了。
判据改成 `best < 0 || left < bestLeft`。

> **这一条是我自己引入的**：上一版这个函数读的是原版 `DataComponents.DAMAGE`
> （球的耐久根本不在那儿，永远读到 `null`），所有球都成了 `MAX_VALUE - 1`，
> **歪打正着地低于初始值**，反而能取到第一颗。我把它「修对」成读 `TOUGHNESS_LEFT` 之后，
> 隐藏的初始化缺陷才暴露出来。**修对一个 bug 时，要想到它之前「能跑」是靠什么歪打正着的。**

**② 副手替换条件太宽**

`sameKind(offhand, wanted)` 只判断「同种」，副手拿着满耐久球时直接返回，
袋里那颗刚回收、用过的同类球永远轮不上。补上耐久比较：
副手那颗**不比袋里最旧的那颗更差**时才跳过。

**③ 取球判据同样按 item 比**（`BallAmmo` 里找更旧那颗时）——
组合球全是同一个 item，会误判同种。改用 `sameKind`。

**④ 多重射击的附属弹不再变形** —— 它连掉落都没有，变方块更奇怪。

**⑤ 组合球掉落改为「等权重随机取一份」** —— 先随机挑一个来源，只跑那一个的掉落表。
「铁-金球」碎了要么按铁球掉、要么按金球掉，不会两边都掉。

**⑥ 【变形】改为随机变成自身材质之一**

| 球 | 候选方块 |
|---|---|
| 金球 | 金块（单材质） |
| 木-金-圆石-铁球 | 木板 / 金块 / 圆石 / 铁块 四选一 |

放不下时同样随机退化成对应方块的物品形式。新增 `BallMorph` 负责候选推算 ——
`BallProfile.morphBlock` 只能存一个方块，所以它的职责收敛成「表示有变形特质」。

文本按作者指定：常显 `【变形】变得好方……`，Shift 展开
`耐久耗尽后，将随机变为自身材质对应的方块。`

**⑦ 【熔融】词条里的药水效果带颜色了**

原来是 lang 里写死的纯文本。改成引用药水效果自己的名字，
于是按原版规则上色（有害=红、有益=蓝）—— 「熔融物烧伤」是
`MobEffectCategory.HARMFUL`，会以**红色**显示。

**⑧ 分页文本的占位符写错了**

`"第 %1s / %2s 页"` 少了 `$`，MC 解析时把 `%1` 当参数索引、后面的 `s` 丢掉，
显示成乱码似的数字。改成 `%1$s / %2$s`，并全库扫了一遍没有同类写错。

## [2.8.0] - 2026-10-08

### 重构 · 热量系统

作者一次提了六点，全部落地。

**① 修好一处半成品改动**（上一轮改到一半，编译不过）：
`SCALDING_HEAT` 常量与 `scaldPlayersStandingOnHotBlocks` 方法都补上了。

**② 金属块也算「金属矿物」** —— `#more_balls:metal_ores` 从 3 项扩到 **14 项**：

```
粗铁块 / 粗铜块 / 粗金块
铁块 / 金块 / 下界合金块
铜块 + 氧化铜 3 档 + 涂蜡铜块 4 种
```

> **顺带修了一个真 bug**：原版**粗矿块根本没有熔炼配方**
> （`raw_iron_block.json` 是 crafting_shapeless 拆成 9 个粗矿，不是 smelting），
> 而原来的判据是「熔炼产物名含 ingot」—— 于是**粗矿块完全认不出来**（作者 2026-10-08 报的）。
> 现在判据放宽成「产物是**锭 或 金属储存块**」，再加上显式标签兜底。

**③ 生物热量上限 200 + 熔融物烧伤**

热量顶到 200 就不再涨；若身上**穿着金属盔甲**（四护甲位 + 主副手，每件算 1），
**每 20 刻续一次「熔融物烧伤」** —— 相当于把自己的盔甲烤成了烙铁。光着身子不中招。

> 实现上有个坑：满热判定必须放在「刚被加热就 return」那条**之前**，
> 否则正被球烤着的生物永远走不到那里 —— 而满热恰恰只在被烤时成立。

**④ 热量叠加改为双向**

原来只有「球烤生物」这一半。现在**球自己也会从旁边的生物积热**，
速度与生物侧完全一致（`countMetalEquipment(living)`，每件金属装备 1 点/刻）。
所以一身铁甲的玩家贴着一颗空心铜球走，球的热量也会蹭蹭往上涨。

**⑤ 非金属方块被加热时不会被破坏**

结算时区分两类：

- **金属矿 / 粗矿块** → 攒够阈值**被烤熟破坏**（照旧）
- **其它方块**（如果因任何原因带上了热量）→ 到 200 封顶，**只冒火、踩上去烫脚，方块本身不消失**

> ⚠️ **这里我一开始理解反了**：作者说明的是「除矿和矿块外的其它方块，[被加热时]阈值 200、
> 到顶冒粒子、不被破坏」，我把前提读成了「其它方块也要被加热」，
> 于是加了一套「球周围 2 格内的普通方块一律升温」的逻辑 ——
> 实测表现是**扔一颗铜球，周围 3×3 的地面全被烤热**（作者 2026-10-08 报的）。
> 那套逻辑已经**整个删除**，现在会被加热的方块只有金属矿 / 粗矿块 / 金属块。
> 保留的只是「非金属即便被加热也不会被破坏」这条安全兜底。

**⑥ 方块粒子门槛改成绝对热量 50**

原先是 `ratio > 0.5`（= 200 × 0.5 = **100 点**），作者要求的是**绝对 50 点**。
现在：热量 < 50 冒烟、≥ 50 冒火焰。

**⑦ 热量积累效率（作者 2026-10-08 追加）**

修掉一个历史遗留问题：**停在地上的【感应】球也会一直积热**。

做法是给热量叠加加一个效率系数：

```
实际增量 = 基础增量 × (当前速度 / 自身初速度)
```

- **停住 → 速度为 0 → 效率 0 → 不再凭空积热**
- 飞得越快积得越快，扔出去那一下增量最大
- 初速度取球自己的 `profile.velocity()`，所以慢球与快球各自以「自己扔出去时的速度」为基准
- **四个入口（球自身 / 金属矿 / 普通方块 / 生物）全部走同一个 `heatEfficiency()`** ——
  这是「所有热量的叠加都是双向的、且两侧同速」这条要求的实现保障

> ⚠️ 顺带把 `BallProjectile.heat` 从 `int` 改成了 **`float`**：
> 慢速飞行时每刻增量可能远小于 1，用 int 会被截成 0 ——
> 表现就是「球慢下来之后完全不再积热」，等于把效率这个功能整个抹掉。

**⑧ 碰撞箱改成球的外接正方体**

球的贴图是 16×16，圆体占 x2..13 / y2..13 共 **12 像素 = 0.75 格**。
判定盒原来是 `0.25 × 0.25`（照抄原版雪球），和外观明显不符；
现在两个实体类型（`more_balls:ball` 与 `more_balls:ball_ender_pearl`）都改成 **`0.75 × 0.75`**。
### 热量系统现状（三层）

| 层 | 存储 | 上限/阈值 | 出口 |
|---|---|---|---|
| **球自身** | 实体字段（不进 NBT） | 融化 200 / 引雷 300 / 熔融 1000 | 自化、放电、烫别人 |
| **方块** | SavedData（进存档） | 矿物 200（粗矿块 1600）/ 普通方块 200 封顶 | 矿物被烤熟破坏；普通方块冒火烫脚 |
| **生物** | 实体 attachment | 着火 100 / 上限 200 | 着火；满热且穿金属甲 → 熔融物烧伤 |
## [2.7.0] - 2026-10-08

### 新增 · 成就系统（14 个）

**根成就「玩个球啊」**（木球图标 / 「你怎么不方啊」）—— 拿到第一颗球就解锁，
同时打开本模组的成就页。

| 成就 | 层级 | 条件 | 图标 |
|---|---|---|---|
| 玩个球啊 | 根 | 获得第一颗球 | 木球 |
| 有点石粒 | 1 | 第一次获得碎石 | 碎石 |
| 你奢侈，有钱，会享受！ | 1 | 第一次用铁块合成铁球 | 铁块 |
| 对不起……你在听吗？ | 1 | 金球砸中猪灵并用**同一只**猪灵触发交易 | 金锭 |
| 这真的科学吗？ | 1 | 首次用热量系统把矿物烤熟 | 烈焰粉 |
| 谁**掺石子了？ | 1 | 被任意雪球类球打掉血 | 雪球 |
| 进不去，怎么想都进不去吧！ | 1 | 首次把球装到弩上 | 弩 |
| 身轻如燕 | 2 | 首次为弩附魔【轻盈】（前置=进不去） | 羽毛 |
| 它怎么回来的？ | 2 | 用附魔空气动力球的弩打出并回收（前置=进不去） | 铁球 |
| 三军听令！ | 3 | 用多重射击首次打出球（前置=进不去） | 光灵箭 |
| **自刎归天！** | 3 | **被自己回收的球砸死**（前置=它怎么回来的）**传奇** | 骷髅头 |
| 受过高等教育的球 | 1 | 首次触发【智慧】 | 紫水晶球 |
| 你咋也有？ | 1 | 被怪物用球击中 | 圆石球 |
| 排列组合 | 1 | 第一次做出组合球 | 组合球 |

**两种触发策略**：能用原版表达的（获得物品、合成指定配方）走 `inventory_changed` /
`recipe_crafted`；其余走 `minecraft:impossible` + 代码里调 `ModAdvancements.award`。

**几个值得一提的判定点**

- **「它怎么回来的？」与「自刎归天！」共用同一个判定点** —— 作者指定的「回收受伤时」。
  受伤返回 true 就发前者，`!victim.isAlive()` 再发后者，两个成就的标准因此天然一致。
- **「你咋也有？」与「谁**掺石子了？」都要求真的掉血** —— `hurtServer` 返回 true 才算，
  被无敌帧挡住、被盾牌挡下这类情况不发。
- **「进不去」与「身轻如燕」用周期巡查而不是事件**（`BallAchievementWatcher`，每 20 刻）：
  装弹有多条路（手动上膛 / 自动装填 / 轮盘选弹），附魔途径更多（附魔台 / 铁砧 / 创造 / 指令 /
  其它模组），都没有统一钩子能覆盖。改成「看一眼状态」最稳，且状态达成后不会自己变回去。
- **「这真的科学吗？」需要给方块热量记录加「加热者」字段** —— 矿物被烤熟是在世界 tick 里
  由余热结算的，那时球早飞走了。所以 `ProspectingHeatData.Entry` 加了 `heater`（UUID 字符串），
  **用 `optionalFieldOf` 保证旧存档读得进来**（不加 optional 会让整份 SavedData 解析失败，
  等于热量系统整个坏掉）。

### 调整 · 创造模式分类与 JEI 展示

- **半球与四分之一球不再是 `balls` 的子分类** —— 它们是**部件**不是球，
  移到独立的 `#more_balls:fragments` 大类下（`/half`、`/quarter` 两个小类）
- **创造分类从 5 页收敛到 3 页**：「球」（实心/空心/雪球合起来）、「半成品」（两种切球合起来）、「更多球」
- **组合球材质改用木球** —— 模型四层的 `fallback` 从全透明改成木球的对应象限，
  所以裸模板看起来就是一颗木球
- **组合球示例不再出现在创造模式**，只保留在 JEI
- **JEI 展示改用 `TagSlotDisplay`** —— 配方页显示的从「某一个具体半球」变成
  **「任意半球」**，二合一与四合一是两个独立条目
## [2.6.0] - 2026-10-07

### 新增 · 四颗铜与水晶系球（作者指定）

**一颗新球 = 一组参数 + 若干底层词条**，所以这次没有为新球写任何专属代码分支 ——
全部走 `BallProfile` 的字段与 `withXxx()`，以后任何球加一行就能具备同样的能力。

| 球 | 伤害 | 坚固 | 重量 | 弹射 | 蓄力 | 权重 | 词条 |
|---|---|---|---|---|---|---|---|
| 紫水晶球 | 5 | 15 | 5 | 7 | 4 | 5 | 【智慧】【善良】 |
| 铜球 | 10 | 20 | 7 | — | — | 20 | 【感应2】【导电】 |
| 空心铜球 | 1 | 5 | 2 | 3 | — | — | 【感应2】【引雷300】 |
| 雪球-铜粒 | 3 | 不坚固 | 5 | 0 | — | 20 | 【融化200】【感应2】【电击】 |

**合成表**（数字是九宫格坐标，不是数量）：

| 配方 | 摆法 | 产出 |
|---|---|---|
| 紫水晶球 | 十字**紫水晶块** + 中心**紫水晶** | 4 |
| 铜球 | 十字带中心全是**铜块** | 8 |
| 空心铜球 | **只有十字、中心留空**（呼应「空心」） | 8 |
| 雪球-铜粒 | 十字**雪球** + 中心**铜锭** | 4 |

**「兼容所有水晶」的做法**：原版没有紫水晶标签，所以自建
`#more_balls:amethyst_gems` 与 `#more_balls:amethyst_blocks`，配方引用标签而不是物品 id ——
其它模组往这两个标签里加自己的水晶就自动兼容，不需要改本模组代码。

**贴图**全部取自原版素材（紫水晶球 ← `amethyst_block`、铜球 ← `copper_block`、
空心铜球 ← `copper_ingot`、雪球-铜粒 ← `snowball`），按既有的球面明暗标准处理，没有自己画。

### 新增 · 五个底层词条

| 词条 | 效果 | 实现位置 |
|---|---|---|
| **【智慧】** | 发射后扫描 10 格内无遮挡可直达的敌对（或仇恨中的中立）生物，锁定并转向 | `BallProjectile.tryWisdomLock` |
| **【善良】** | 碰到友好与中立生物改为反弹，不结算伤害 | `BallProjectile.bounceOffEntity` |
| **【导电】** | 实体状态下像避雷针一样让自然闪电优先击中自己（**吸引半径 32 格**），每次消耗 1 耐久 | `BallConduction` |
| **【引雷x】** | 热量满阈值释放 4–9 道闪电并清空热量 | `BallThunder` |
| **【电击】** | 直接伤害按闪电类型结算 | `BallProjectile.damageFromOwner` |

**几处值得记住的实现决策**

- **【智慧】的「仇恨中」用 `getTarget() != null` 判定** —— 也就是「你打了它、它记恨了谁」，
  而不是路过的猪牛羊。「无遮挡可直达」用一次方块射线，瞄胸口而不是脚底（贴地球会从腿边擦过）。
- **【善良】的判据用原版 `Enemy` 接口** —— 敌对生物都实现它，中立与友好都不实现，
  比按 `MobCategory` 枚举更准，也自动涵盖其它模组的生物。
- **【善良】的反弹是标准向量反射**（`r = v - 2(v·n)n`），不是原路折回 ——
  后者会让球沿来路飞回去打在投掷者身上。
- **【导电】自己没有现成机制可复用**：避雷针**确实会吸引**闪电
  （`ServerLevel.findLightningTargetAround` 里先查避雷针，半径 128 格、优先级最高），
  但那条路走的是 **`PoiManager`（POI 只登记方块）**，球是**实体**、蹭不上。
  所以只能自己接管：监听 `EntityJoinLevelEvent`，在闪电实体加入世界时把它挪到最近的导电球身上。
- **【引雷】的闪电用 `setVisualOnly(true)` 生成** —— 原版那道自带 5 点伤害，9 道就是几十点、
  完全不可控，而作者要求的是「总伤固定 60」。所以关掉原版伤害，自己按「60 ÷ 命中分支数」平摊，
  并用一个 `Set<UUID>` 保证**同一个实体一次雷击只中一次**（粒度是所有实体，不只是生物）。
- **【电击】用 `source(类型, 归属)` 而不是 `lightningBolt()`** —— 前者保住击杀归属，
  后者会把击杀与仇恨都丢给「闪电」。

### 作者校准（22:36）

- **【导电】的吸引半径 10 → 32 格**。依据是原版避雷针的实际水平：
  `ServerLevel.findLightningRod` 用 PoI 搜索半径 **128 格**且优先级最高；
  球取 32 格，既保留「像避雷针」的手感，又不会让一片雷雨区的雷全被同一颗球抢走。
- **【引雷】的「只中一次」粒度：生物 → 所有实体**。
  候选池同步放宽到 `getEntitiesOfClass(Entity.class, ...)`，
  非生物实体（箭 / 船 / 矿车 / 别的投射物）按「无装备生物」同级打分，
  **只参与去重与落点，不参与那 60 点的伤害分摊**（它们没有受伤这回事）。
  **掉落物除外** —— 闪电不去追地上的物品，否则一场雷会把周围的掉落物全当靶子。

### 26.2 的 API 差异（这次踩到的）

| 直觉写法 | 26.2 实际 |
|---|---|
| `EntityType.LIGHTNING_BOLT` | **`EntityTypes.LIGHTNING_BOLT`** |
| `.create(level)` | `.create(level, EntitySpawnReason.EVENT)` |
| `bolt.moveTo(x,y,z)` | `bolt.setPos(x,y,z)` |
| `Blocks.LIGHTNING_ROD` | 是 `WeatheringCopperCollection<Block>`（**不是 `Block`**）→ 改按方块 id 判断 |
| `entity.hasImpulse = true` | **已移除**，`setDeltaMovement()` 自身就会同步 |

## [2.5.0] - 2026-10-07

### 首测修复 · 三个问题（作者实测反馈）

**① 无法合成 —— 自定义配方漏了 json 声明**

自定义配方**光注册序列化器不够**，还必须有一份 json 声明告诉游戏「有这么一条配方」。
就像原版 `RepairItemRecipe` 对应着 `data/minecraft/recipe/repair_item.json`
（内容只有一行 `{"type": "minecraft:crafting_special_repairitem"}`）。
已补 `ball_combo_vertical.json` 与 `ball_combo_square.json`。

**② 四分之一球的切法错了**

我做成了**横着切三刀**（四条横带），作者要求的是**横一刀 + 竖一刀**的**四个象限**。已按象限重做：

| | 象限 |
|---|---|
| `quarter_1` | 左上（x 2..7, y 2..7） |
| `quarter_2` | 右上（x 8..13, y 2..7） |
| `quarter_3` | 左下（x 2..7, y 8..13） |
| `quarter_4` | 右下（x 8..13, y 8..13） |

验证：每象限 **28 px**，四者合计 **112** = 圆的全部像素，既不遗漏也不重叠。
650 张拼图按新象限全部重做。

**③ 半成品贴图错 —— 被我硬编码成了铁球**

`ball_half` / `ball_quarter` 的贴图原本写死指向铁球的段落，所以拿任何球的半球都显示铁球的图。
已改成**按 `fragment_source` 组件选图**（`minecraft:select`，与组合球同一套机制）。

**④ 组合球不能扔出、不能当弹药 —— 我漏了往标签里加它**

投掷与弩弹药全部由 `#more_balls:balls` 标签驱动（`BallAmmo.isBall` 就是一句
`stack.is(ModTags.Items.BALLS)`，没有任何硬编码判断）。
我把「**半成品不该进标签**」这条落实了，却**漏了组合球** —— 它可是真正的球。
已把 `more_balls:combo_ball` 加进标签。半成品仍然不进，所以它们依旧不能投掷。

### 新增 · 半球 / 四分之一球 / 组合球整套体系

上一版生成的那 6 张分段贴图，就是为这一版准备的。

**切石机**：任意一颗参与球切成 **2 个半球**或 **4 个四分之一球**（10 条配方）。
产出的半成品带 `fragment_source` 组件记住自己从哪颗球切的 —— 词条全靠它算。

**合成**（作者指定要**有形状**，不是无序）：

| 配方 | 摆法 | 格位 → 贴图 |
|---|---|---|
| `ball_combo_vertical` | **上下两格** | 上格 ↦ `half_top`，下格 ↦ `half_bottom` |
| `ball_combo_square` | **2×2** | 依次 ↦ `quarter_1 / _2 / _3 / _4` |

**「一件物品装下所有组合」**（参考匠魂的「模板 + 组件」）：组合球只有 **1 个物品 id**，
由 `combo_sources` 组件记录来源顺序。同一个「铁+金」组合，铁放上面得到「铁-金球」、
放下面的得到「金-铁球」—— **是同一件物品**，但名字与贴图跟着位置走。

于是 85 种组合（25 种二合一 + 625 种四合一，按位置算）只占 **3 个物品 id**。

### 词条规则（作者指定）

| 阶段 | 数值词条 | 无数值特质 |
|---|---|---|
| **半球**（1/2） | × 0.5，**暂不取整** | 直接继承 |
| **四分之一球**（1/4） | × 0.25，**暂不取整** | **藏起来**（只不显示，数据仍在） |
| **二合一** | 两份叠加后**向下取整** | 任一份有即继承 |
| **四合一** | 四份之和后**向下取整** | **要出现 ≥2 份才保留**，否则视为失去 |

「感应」按作者说明明算**数值词条**。半成品的词条不进 `BallProfile`（那里是 int，
存不下小数），而是每次由来源现算 —— 这是「暂不取整」能成立的前提。

### 贴图与模型

- **650 张**按位置拼图的贴图（25 种二合一 + 625 种四合一），拼图方向做了像素级验证：
  `combo_2_3`（上铁下金）与 `combo_3_2`（上金下铁）**112/256 像素不同** ——
  恰好等于两个半圆的像素总数，说明上下确实被完整换过来了
- **650 个模型** + 一个 `minecraft:select` 的 `items/combo_ball.json`（650 条 case），
  按 `combo_sources` 组件值选模型

### 实现要点

- **自定义配方**：原版 `crafting_shaped` 没法把「哪颗球放哪格」带进产物组件，
  所以写了 `BallComboRecipe`（`CustomRecipe` 子类，无状态单例写法抄的 `RepairItemRecipe`）。
  API 是先挖原版源码核对过的，不是凭记忆写
- **组合球对既有机制完全透明**：`profileFor(stack)` 加了组合球分支并带缓存，
  于是投掷、蓄力、弩弹药、坚固、碎裂、热量、磁吸**全部直接可用**，一行都没改
- **不能投掷/不能作弹药**：靠「半成品不进 `#more_balls:balls` 标签」天然满足，不需要拦截代码

## [2.4.2] - 2026-10-07

### 新增 · 每颗球配 **6 张分段贴图**（作者指定，后续会用到）

**规格**：贴图确定后，为每颗球生成两组共 **6 张**附属贴图 ——

| 切法 | 文件名 |
|---|---|
| 上下 2 等分 | `<球名>_half_top.png` / `<球名>_half_bottom.png` |
| 上下 4 等分 | `<球名>_quarter_1.png` ~ `<球名>_quarter_4.png` |

**做法**：按 y 轴切段，**只保留该段像素、其余留透明**，输出仍是 16×16 ——
所以它们能直接与原图叠着用，**不需要改任何 UV**。

**本次生成 48 张**（8 颗球 × 6）。以铁球为例：

| 贴图 | 非空像素 | y 范围 |
|---|---|---|
| `iron_ball_half_top` | 56 | 2..7 |
| `iron_ball_half_bottom` | 56 | 8..13 |
| `iron_ball_quarter_1` | 12 | 2..3 |
| `iron_ball_quarter_2` | 44 | 4..7 |
| `iron_ball_quarter_3` | 44 | 8..11 |
| `iron_ball_quarter_4` | 12 | 12..13 |

上半 56 + 下半 56 ＝ 四段 12+44+44+12 ＝ **112** —— 两套切法覆盖的像素完全一致，可以放心互换。

### 工具 · `_tools\split-ball-textures.ps1`

生成脚本已固化成工具，**以后加新球贴图之后直接跑一次就行**（会自动跳过已生成的段、
`crossbow_*` 覆盖层和 `*_pouch` 图标）：

```powershell
powershell -ExecutionPolicy Bypass -File "E:\ds用\MCmod编辑用\_tools\split-ball-textures.ps1"
```

## [2.4.1] - 2026-10-07

### 清理 · 去掉几处已经没人用的代码

作者要求求「检查 mod 文件里有没有冗余部分清理一下」。逐项扫了一遍符号引用，删掉四处：

| 删掉的东西 | 为什么 |
|---|---|
| `mixin/CreeperMixin.java` | 2.3.0 换成事件实现后已从 `more_balls.mixins.json` 摘除，文件留着只剩编译负担 |
| `ModAttachments.CREEPER_CHARGE_START` | 用来记「持球苦力怕蓄了多久」；后来发现原版 `Creeper.getSwelling()` 能直接读，就没人用了 |
| `BallProjectile.SPEED_DAMAGE_CAP` | 伤害上限已按要求去掉；常量留着会让人以为还有 clamp |
| `BallMobAI.canParticipate` | 空的预留接口，全文无调用 |

**扫到但确认在用、因此保留的**：`isMultishotSide`（`BallMobAI` 在用）、
`deliverReturned`（换弹与空气动力球两条路在用）、`pushNearbyBalls`（爆炸推球）。

**效果**：jar 从 214.3 KB 降到 **212.0 KB**；`mixin` 目录只剩 `CrossbowItemMixin` 一个文件。

### 备份

按上次的方式做了编号 **2** 的完整备份：

```
E:\ds用\ds写的mod\通用-物品与方块\更多球26.2备份2-2026.10.7-17：31\
├── [26.2更多球]_More_Balls\     模组本体（归档目录完整内容）
├── 工程本体\                    源码 + 构建配置（不含 build/run）
└── 游戏内实装\                  游戏 mods 里那份 jar
```

三份结构与「备份1」一致，编号顺延。

## [2.4.0] - 2026-10-07

### 新增 · 苦力怕用爆炸甩出的球，**静止后破碎**

作者指定。理由很实在：这颗球是被爆炸「打」出去的，速度快、方向由爆炸决定，
**落点基本是随机的** —— 让它静静躺在地上可捡，就变成「炸一次白送一颗球」。碎掉就干净了。

**实现上复用现成机制**：多重射击的附属弹本来就是「落定即碎」，两处落定判定直接扩成

```java
if (this.multishotSide || this.shatterOnSettle) {
    this.burst();
    return;
}
```

新加的 `shatterOnSettle` 与它走同一套落定判定，**区别只在掉落**：
附属弹碎掉不掉材料，这颗**照常掉**（`burst()` 里那条 `!multishotSide` 判断自然满足）。

顺手把 `BallMobAI.throwBall` 的返回类型从 `void` 改成 `BallProjectile` ——
调用方（苦力怕那一路）需要拿到刚丢出去的球才能补设这个标记。

## [2.3.9] - 2026-10-07

### 调整 · 爆炸推球力度改成「**手扔速度的 5 倍**」

作者指定。原来是固定的 `BLAST_PUSH = 4.5`（一个绝对速度值），现在改成**相对于球自己的手扔速度**：

```java
double handThrow = BallBehavior.profileFor(ball.getItem()).physicalVelocity();
double strength = PUSH_HAND_THROW_MULTIPLIER * handThrow * (1.0 - dist / reach);   // ×5
```

`physicalVelocity()` 就是这颗球**手扔时的物理射速**（初速度 × 0.15）。

**为什么用「球自己的」而不是固定值**：不同球的初速度不一样（受重量影响）——
雪球 1.5、铁球 1.05、空心铁球 1.65。用固定值的话，重球被炸一下会显得异常飞快；
用「自己的手扔速度 × 5」则是**等比例放大**，各球的手感一致。

举几颗球的实算值（近距离、衰减 0.88 左右）：

| 球 | 手扔速度 | 被炸后 |
|---|---|---|
| 雪球 | 1.50 | ≈ 6.6 |
| 空心铁球（重量 3） | 1.65 | ≈ 7.3 |
| 铁球（重量 7） | 1.05 | ≈ 4.6 |

## [2.3.8] - 2026-10-07

### 修复 · 球被炸出去「特别容易偏」—— 推力方向用错了参照

作者：「飞的确实快，但好像特别容易偏。」

**根因**：推力方向一直用的是「**爆心 → 球**」：

```java
Vec3 direction = delta.normalize();   // delta = 球位置 - 苦力怕位置
```

球只要有一点点偏离连线（散布、上一 tick 的位移、重力下坠），
这点偏差**就会被当成推力方向**，于是**越推越偏** —— 一个自我放大的过程。

**改成「爆心 → 目标」**：

```java
Vec3 toTarget = new Vec3(target.getX() - cx,
                         target.getY() + target.getBbHeight() / 3.0D - cy,
                         target.getZ() - cz);
direction = toTarget.normalize();
```

这样无论球当前偏到哪，**推力永远朝着目标** —— 等于拿爆炸把球「钉」在连线上打出去。
`aimTarget` 为空（目标跑了／死了）时才退回原来的「爆心 → 球」。

**顺带去掉了垂直分量压制**：原来有个 `maxVy = strength * 0.40`，那是给「爆心→球」
兜底时加的（防止球被顶上天）。现在方向已经由目标决定，再压一次只会让球朝地面偏，
所以改成直接按方向给垂直分量。

## [2.3.7] - 2026-10-07

### 调整 · 爆炸推球力度 2.5 → **4.5** + 加推球诊断日志

作者：「看下是不是速度这块被限制了，感觉速度也没到我想象的速度。」

**查过了：速度没有被限制。** 整份 `BallProjectile` 里没有速度钳制，唯一的上限
`RETURN_MAX_SPEED = 4.0` 只用于「【空气动力球】回家」那条，与投掷、与爆炸推球都无关。
飞行阻力走的是原版投射物标准值（`getAirDrag()` 只在滚动/静止时改成 1.0）。
**所以问题不在「被限制」，而在推力本身就那么大。**

`BLAST_PUSH` **2.5 → 4.5**。参照系：球的物理射速 ≈ `初速度 × 0.15`（雪球 1.5），
所以这是「相对正常投掷多少倍」—— 4.5 差不多是 3 倍于手扔，被炸一下应该明显起飞。

### 新增 · 推球诊断日志

```
[ball] 爆炸推球：速度 1.05 → 4.12（距爆心 0.7，强度 3.98，波及半径 6.0）
```

推前速度、推后速度、距爆心距离、实际强度、波及半径全在里面 ——
「到底推没推动」「推力衰减了多少」一眼就能看出来，不用再靠手感猜。

## [2.3.6] - 2026-10-07

### 调整 · 去掉伤害上限 + 加命中诊断日志

作者：「伤害还是不对，从底层检查。**不需要上限**，可以参考原版箭矢。」

**去掉上限**：`impactDamage()` 现在就是最朴素的

```java
damage × (击中速度 / 出手速度)
```

没有 clamp、没有 max/min —— 和作者说明的一致（原版箭矢也是直接按速度算的）。

**加了诊断日志**：这条链上有三个量（基础伤害、出手速度、击中速度），
光看画面分不清是哪一环不对：

```
[ball] 命中伤害 2.4 = 基础 1.0 × 速度比 2.4（击中速度 3.6 / 出手速度 1.5）
```

**「从底层查」这次做了什么**：把命中路径整条读了一遍 ——

| 环节 | 结论 |
|---|---|
| `shoot()` 记录出手速度 | ✓ 玩家/怪物/弩都走这里 |
| 命中那一刻取速度（`onHitEntity` → `getDeltaMovement().length()`） | ✓ 与原版箭矢同一取法 |
| `hitTargetOrDeflectSelf` 会不会先改速度 | ✓ 只对**方块**偏转，实体命中不动速度 |
| `damage` 的写入时机 | ✓ 都在 `addFreshEntity` 之前 |
| 蓄力是否被算两次 | ✓ 已修（基准用实际出手速度） |

代码层面没查出问题，所以这次的**日志就是下一步**：作者测一次，把那行贴出来，
基础伤害 / 出手速度 / 击中速度三个数一对，就能确定是哪一环偏了。

## [2.3.5] - 2026-10-07

### 调整 · 伤害比例改成**可缩可放**，基准换成「实际出手速度」

作者明确：「**要缩小的**，所有的 balls 都要根据**击中速度与出手速度之比**计算伤害」。

上一版是「只放大、不缩小」（`max(1, ratio)`），这版把那个 max 拿掉 —— 变成纯比例：

| 情况 | 结果 |
|---|---|
| 击中速度 = 出手速度 | 伤害不变 |
| 击中速度 > 出手速度（被爆炸打飞） | 按比例**放大** |
| 击中速度 < 出手速度（飞久了被重力、阻力减速） | 按比例**缩小** |

### 同时修掉一个隐藏的「双重计算」

上一版的除数是 `profile.physicalVelocity()`（**不含**蓄力与附魔的裸速度），
而 `this.damage` 里**已经包含蓄力倍率** —— 拿裸速度当除数，**蓄力会被算两次**。

现在基准改成「实际出手速度」，在 `BallProjectile.shoot()` 里自动记录：

```java
super.shoot(x, y, z, velocity * this.launchMultiplier, inaccuracy);
this.launchSpeed = this.getDeltaMovement().length();
```

放在 `shoot()` 而不是各个投掷点，是因为**玩家手扔、怪物投掷、弩发射全部走这里** ——
一处记录就全覆盖，也不会漏掉 `launchMultiplier`（附魔倍率）刚乘进去的那一层。

`SPEED_DAMAGE_CAP = 3.0` 作为**防秒杀上限**保留（被炸飞的球能到 1.6 倍以上）。

## [2.3.4] - 2026-10-07

### 新增 · 命中伤害按**实际速度**加成（被爆炸打飞的球会明显更疼）

作者反馈「伤害不对」，查完确认**公式本身没问题**，问题在设计：
伤害是「出手那一刻」定死的，之后球被怎么加速都不影响 ——
而持球苦力怕那套正是**拿爆炸当发射药**，球会被炸到远超正常投掷的速度，伤害却还是原来那个数。

作者选定方案：**按实际速度加成**。

现在命中伤害走新的 `impactDamage()`：

```java
float base  = profile.physicalVelocity();                   // 这颗球正常扔出去该有的速度
float ratio = getDeltaMovement().length() / base;           // 命中那一刻的实际速度比
return damage * min(SPEED_DAMAGE_CAP, max(1.0F, ratio));    // 只放大、不缩小，且有上限
```

两个关键取舍：

- **只放大、不缩小**（`max(1, ratio)`）：正常飞行会因重力与阻力减速，
  纯按比例算的话，平飞的球命中时反而比原来更弱。取 max 就只奖励加速
- **封顶 3 倍**（`SPEED_DAMAGE_CAP`）：被炸飞的球速度能到正常的 1.6 倍以上，
  不封顶的话贴脸被炸飞的球会一发放倒

基准取「这颗球自己的正常出手速度」，所以重球（本来就慢）与轻球的相对收益一致，不会失衡。

## [2.3.3] - 2026-10-07

### 调整 · 投掷点真正落在「爆炸中心 → 目标」的连线上

作者澄清：「是**投掷点**改在这条连线上，不然容易偏」。

上一版我只把**水平方向**沿连线前移，高度还是照眼睛算 —— 球其实**没在线上**。
而爆炸推力是沿「爆心 → 球」方向推的，球一旦偏离连线，就会被推着越偏越远。

现在**整点都在线上**：

```java
Vec3 origin = new Vec3(mob.getX(), mob.getY(), mob.getZ());       // 爆心
Vec3 aim    = 目标位置上三分之一处;
Vec3 start  = origin + normalize(aim - origin) * 0.7;             // 连线上距爆心 0.7 格
```

球站在连线上、爆炸在它身后，推力**正好沿连线**把它朝目标送出去 ——
就是作者要求的「拿爆炸当发射药，打出一颗超快的 balls」。

### 修复 · 「向第一个球发射」

作者反馈：主动捡球那个特性触发后，第二个球被接到时，它会朝**第一个球**发射。

原因在**没有目标时也照扔** —— 那时方向退回视线，而它正盯着刚要去捡的那颗球，
于是球朝那颗球飞。现在**没目标就不甩**（连线上没有终点，扔出去只会偏）。

### 检查 · 两处「速度 → 伤害」的计算

作者要求求核对。结论：**数值上一致，但有一处写法隐患，已修**。

| 位置 | 公式 | 判定 |
|---|---|---|
| 玩家投掷 `BallThrowHandler` | `damage × (velocity / baseVelocity)`，`velocity = base × BallCharge.velocityMultiplier(level)` | ✓ |
| 怪物投掷 `BallMobAI` | 同样公式，但 `velocity` **硬编码**成 `base × (1 + level × 0.10)` | ✗ 隐患 |

`BallCharge.VELOCITY_PER_LEVEL = 0.10` —— **碰巧**和硬编码那个 0.10 相等，所以现在结果一样。
但哪天一调常量，玩家投掷和怪物投掷就会分家。**现在两边共用同一条公式。**

> **顺带说明**：这两处算的都是「**出手速度**」—— 球出手后即使被爆炸加速，
> 伤害也**不会**跟着涨。物理上说得通（伤害代表球本身的威力），
> 但如果作者希望「炸飞的球更疼」，那就得改成按**当前速度**缩放；那是玩法改动，等作者定。

## [2.3.2] - 2026-10-07

### 调整 · 甩球时机回到爆炸前 **2 tick**（试手感）

作者指定：「扔出的时机改在爆炸前 2 tick 试试」。

`THROW_BEFORE_TICKS` 1 → 2，判定阈值随之 `29/30 → 28/30`。
这个数直接影响球离爆心多远 —— 1 的时候球刚出手就炸、与爆心几乎重合，
爆炸推力会把它顶得偏上；改成 2 会让它有 1 刻的飞行距离，出手位置也更自然。

## [2.3.1] - 2026-10-07

### 修复 · 球被炸得「上天」—— 它刚出手 1 tick 就炸，跟爆心几乎重合

作者反馈「这次好了，不过球上天了」。

**两个原因叠在一起**：

1. **投掷起点贴着身体**：`throwBall` 原本从 `mob.getX()/getZ()` 出手，
   而球 **1 tick 后就爆炸** —— 爆心也在这个位置，两者几乎重合
2. **爆炸推力在「距离 ≈ 0」时退化成纯向上**：`pushNearbyBalls` 里原本是
   `if (dist < 0.05) delta = (0, 1, 0);` —— 球正好压在爆心上，就被**垂直冲天**

**修正**：

- **投掷起点挪到苦力怕面前 0.7 格**（作者指定「把球投出的位置设定为苦力怕面前」）——
  给 `throwBall` 加了 `forwardOffset` 重载，默认 0，别的怪物一字不变
- **推力不再用「向上」兜底**：改成沿球自己的飞行方向推；实在没速度才随机一个**水平**方向
- **垂直分量封顶**：`vy` 最多给到强度的 40%（原来是 `y + strength*0.25`，没有任何上限）

顺带把 `dy` 的基准从「苦力怕位置」改成「球的出手位置」—— 起点前移后，瞄准方向得跟着走。

## [2.3.0] - 2026-10-07

### 修复 · 换掉 Mixin，改用事件实现特制爆炸（伤害/冲击终于能生效）

作者第四次反馈「还是不行」。前面 `@Redirect` **连试三轮全部静默失败**
（owner 写错 → handler 参数写错 → 两个都改对了仍然没注进去），
说明**这条路在当前环境下走不通**，继续抠描述符也是白费。

现在整个换掉：**用 `ExplosionEvent.Start` 拦下原版那一炸，再用自己的计算器重放一次**。
纯 NeoForge 事件，**不依赖任何 Mixin 注入匹配**，一次就通。

```java
event.setCanceled(true);                        // 挡掉原版那一炸
level.explode(creeper, null, CALCULATOR, ...);  // 用伤害×0.1、冲击×5 的参数重放
```

`replayingBallBlast` 布尔做递归保护 —— 重放产生的新爆炸会被它放过去。

**`CreeperMixin` 已从 `more_balls.mixins.json` 摘除**（文件保留以备回滚）。
`explodeCreeper()` 的后续收尾（`spawnLingeringCloud()`、`discard()`）本来就不受事件 cancel 影响，
所以「原版流程一字不动」这条依然成立。

### 调整 · 甩球瞄准点改成目标「上三分之一处」

作者指定。原来是「眼睛下压 1 格」，现在按身高算：

```java
double aimY = target.getY() + target.getBbHeight() * 2.0D / 3.0D;
double drop = target.getEyeY() - aimY;      // 玩家 ≈ 0.42 格
```

玩家身高 1.8、眼睛 1.62 → 瞄准高度 1.2（身高的 2/3）→ 从眼睛往下压 0.42 格。
按比例算的好处是**不同体型的生物都能对上**，不用为每种生物调常数。

> **教训**：一条路连试三次都失败，就该换路，而不是继续在同一处打磨。
> `@Redirect` 那三轮我每次都在改描述符 / 改参数类型，其实问题根本不在细节上。
> **换个机制（事件 / 别的注入点）往往一步到位** —— 判断标准是**失败是否静默**：
> 静默失败的东西最多只值得试两轮。

## [2.2.0] - 2026-10-07

### 修复 · 爆炸威力与冲击始终没生效 —— 整条链查下来是**两处同时错**

作者说明「还是没生效，整个检查一下」。这次从「Mixin 到底注没注进去」一路查到
「判据本身成不成立」，找到**两个各自独立、任何一个都会导致失效**的原因：

**① `@Redirect` 的 handler 第一个参数类型写错 → 依然注入失败**

`@Redirect` 的 handler，第一个参数必须是**被调用方法的 owner 实例**。
2.1.8 我把 target 的 owner 从 `ServerLevel` 改成了 `Level`（这步是对的），
但 handler 的第一个参数**还是 `ServerLevel`** —— 于是又匹配失败、又静默：

```java
// ❌ owner 改成 Level 了，handler 却还是 ServerLevel
private void moreBalls$ballBlast(ServerLevel level, Entity source, ...)
// ✅ 两边必须一致
private void moreBalls$ballBlast(Level level, Entity source, ...)
```

**② 判据本身永远不成立（我自己设计出来的矛盾）**

`@Redirect` 里我用的是「主手有没有球」：

```java
if (!BallAmmo.isBall(creeper.getMainHandItem())) { 走原版; return; }
```

可是**球在爆炸前 1 tick 就已经甩出去了** —— 爆炸这一刻主手必然是空的，
于是**永远走原版分支**。哪怕 ① 修好了也照样不生效。

现在判据改成实体 tag `more_balls:ball_blast`（持球时打上、甩球后仍然保留）——
这个 tag 本来就是为「爆炸时手上已经没球」这个事实准备的，我却没在 `@Redirect` 里用它。

### 新增 · 两条诊断日志（前几轮反复的根源就是「看不见」）

- 走特制分支时：`[ball] 持球苦力怕特制爆炸：伤害×0.1、冲击×5（半径 3.0）`
- 清方块时：`[ball] 持球苦力怕的爆炸已免掉 N 个方块`

这样作者一测就能确认**走没走特制分支**，不用靠感觉判断；我这边也能直接看日志定位。

> **教训（第 32 条的补充）**：
> 1. **`@Redirect` 的 handler 第一个参数必须与 target 的 owner 一致** ——
>    只改 target 不改 handler，一样静默失败
> 2. **加了「提前发生」的机制后，所有「看当时状态」的判据都要重新过一遍**：
>    球提前 1 tick 甩出 ⇒ 爆炸时主手为空 ⇒ 任何「看主手」的判据都不成立。
>    这类矛盾是自己造出来的，通篇读一遍代码就能发现
> 3. **行为不可见的功能必须配一条日志** —— 否则「有没有生效」只能靠猜

## [2.1.8] - 2026-10-07

### 修复 · 爆炸伤害与冲击一直没生效（`@Redirect` 的 owner 写错了）

作者反馈「爆炸冲击和伤害好像没改」。

**去 `debug.log` 一查就明白了**：`CreeperMixin` 只有
`Mixing CreeperMixin ... into Creeper` 这一行，**没有任何 `->@Redirect::xxx` 的注入点记录** ——
对比别的 Mixin，每个成功的注入都会打一行。也就是说 **`@Redirect` 静默匹配失败了**
（有 `require = 0` 兜着，所以不报错）。

**原因是 target 的 owner 写错了**：

```java
// ❌ 原来写的
"Lnet/minecraft/server/level/ServerLevel;explode(Lnet/minecraft/world/entity/Entity;DDDFLnet/minecraft/world/level/Level$ExplosionInteraction;)V"
// ✅ 正确
"Lnet/minecraft/world/level/Level;explode(Lnet/minecraft/world/entity/Entity;DDDFLnet/minecraft/world/level/Level$ExplosionInteraction;)V"
```

`explodeCreeper()` 调的那个 **6 参数版 `explode` 声明在 `Level` 上**，
`ServerLevel` 里只有带 `ParticleOptions` 的 **11 参数版本**。
owner 写错 → 匹配不到 → 静默跳过 → 伤害与冲击维持原版。

### 修复 · 球被炸时不飞反停

上一版用的是 `ball.push(...)` 累加冲量，而球有**自己的重量 / 阻力那套物理**，
叠加式冲量很快被吃掉 —— 表现就是「被炸了却飞不远」。

现在**直接设定速度**（`setDeltaMovement`），强度上限也从 1.4 提到 **2.5**：
球的物理射速基准是 `初速度 × 0.15`（雪球 = 1.5），所以 2.5 已经比正常扔出去还快，
被炸一下应该飞得比投掷远。再抬一点仰角，让它真的能飞出去。

> **教训**：`require = 0` 是「宁可失效也别崩」的保险，代价就是**静默**。
> 所以「改了却不生效」时，**第一步永远是去 `debug.log` 里数自己的注入点**：
> 有 `Mixing XxxMixin ... into Xxx` 只说明**类**被接受了，
> **真正落地要看到 `->@Redirect::xxx` 那几行**。

## [2.1.7] - 2026-10-07

### 调整 · 持球苦力怕甩球：爆炸前 **1 tick**、**0 级蓄力**

作者指定，两处都是数值：

- `THROW_BEFORE_TICKS` **2 → 1** —— 判定阈值跟着变成 `29/30 ≈ 0.967`，
  球基本是在爆炸的前一刻才脱手
- 蓄力等级 **球自己的上限 → 0** —— 也就是不蓄力、直接甩，
  初速度就是球的基础初速度（`throwBall` 里 0 级不加成）

> 这条规格从 2.1.0 起改了三轮（5 tick 满级 → 2 tick 满级 → 1 tick 零级），
> 每一轮都只是 `THROW_BEFORE_TICKS` 和 `throwBall` 的那个参数 ——
> 因为判定挂在原版 `Creeper.getSwelling()` 上、投掷复用 `BallMobAI.throwBall`，
> **调手感不需要动任何流程代码**。这是当初「复用 + 挂原版进度」的回报。

## [2.1.6] - 2026-10-07

### 修复 · 苦力怕「捡起球后不正常索敌移动」

真凶是**引信在 0/1 之间抖动**。

我原来写的是：

```java
if (creeper.getSwellDir() <= 0 && creeper.getSwelling(0.0F) > 0.0F) {
    creeper.setSwellDir(1);      // 跌到 0 才按回
}
```

也就是引信在「跌到 0 → 按回 1 → 下一 tick 又被原版设成 -1 → 再跌到 0」之间循环。
而原版 `CreeperSwellGoal` 的 `canUse()` 判据里带 `getSwellDir() > 0`：

- 跌到 0 时 goal 停 → 下一 tick 又「可用」→ **再次 `start()`**
- 而 **`start()` 里有一句 `getNavigation().stop()`**

于是寻路被反复清空 —— 苦力怕被**钉在原地**，表现就是「捡球后不会正常索敌移动」。

现在改成**每刻确认稳定为 1**：

```java
if (chasing && creeper.getSwelling(0.0F) > 0.0F && creeper.getSwellDir() != 1) {
    creeper.setSwellDir(1);
}
```

稳定保持 1 之后 goal 只 `start()` 一次，寻路照常、追击恢复。
另外补了 `chasing`（目标存在且活着）这个前提 —— 没目标就不干预，让它照原版游荡，
也免得在野外一直保持点燃状态。

### 调整 · 甩球瞄准点向下压一格

作者指定。给 `BallMobAI.throwBall` 加了个 `aimDrop` 重载（默认 0 = 照原样瞄眼睛），
**只有持球苦力怕这一路传 1.0** —— 别的怪物投掷行为一个字没变。

球是抛物线飞出去的，照着眼睛瞄会从头顶飘过去；压低一格正好落在身体上。

> **教训**：跟原版 AI 打交道时，**状态值不要让它来回抖**。
> 原版很多目标（Goal）的判据就是读这些值，抖动会让它反复 start/stop ——
> 而 `start()` 里往往带着副作用（这里就是 `getNavigation().stop()`）。
> 「每刻确认稳定在目标值」比「掉了再拉回来」安全得多。

## [2.1.5] - 2026-10-07

### 调整 · 持球苦力怕甩球时机：爆炸前 **5 tick → 2 tick**

作者指定。`THROW_BEFORE_TICKS` 从 5 改成 2，判定阈值随之变成 `28/30 ≈ 0.933`
（原来是 `25/30 ≈ 0.833`）—— 也就是球几乎贴着爆炸那一瞬间才甩出去。

顺带说明这个值为什么好调：它和原版自己的蓄力进度 `Creeper.getSwelling()` 挂钩
（原版蓄满 30 刻），所以改的只是「在进度条的哪个位置触发」这一个数，
投掷本身、引信维持、爆炸那些流程一个字都不用动。

## [2.1.4] - 2026-10-07

### 修复 · 球甩出去之后蓄力被取消（要第二次才炸）

作者反馈：「球扔出后没有正常爆炸，反而是扔出后取消蓄力，然后第二次蓄力是我要的这种爆炸。」

**根因在我上一版的 tick 里**：球一甩出去主手就空了，而代码写的是

```java
if (!BallAmmo.isBall(hand)) {
    removeHeadIcon(creeper);
    return;          // ← 就此收工
}
```

于是**再也不按引信**了 —— 原版的 `CreeperSwellGoal` 立刻因为「目标距离不够近」把引信掐掉，
表现就是「扔完球、火灭了」；等它下一轮重新点着（**第二次蓄力**）才炸出正确效果。

**现在甩完球继续按住引信**，直到它真的炸：

```java
if (!holdingBall) {
    removeHeadIcon(creeper);
    if (!ballBlast) return;                        // 本来就不是持球自爆 → 不干预
    if (引信已彻底熄灭) { removeTag(...); return; }  // 被水浇灭之类 → 这一轮作废
    if (creeper.getSwellDir() <= 0) creeper.setSwellDir(1);   // 继续按
    return;
}
```

顺带把 `BALL_BLAST_TAG` 的生命周期补全：**持球时打上、引信彻底熄灭时清掉** ——
不然一只苦力怕只要拿过一次球，以后每次自爆都会被当成「持球自爆」而免掉方块破坏。

> **教训**：改「引爆流程」这种**跨 tick 的连续过程**时，
> 别把「某个条件不再成立」当成「这段逻辑结束」。
> 这里「主手没有球」只是过程中的一个中间状态（球已经甩出去了），
> 而过程本身要到**爆炸**才算完。

## [2.1.3] - 2026-10-07

### 修复 · 苦力怕该追人 —— 撤掉上一版对仇恨的干预

作者澄清了完整规格：**「保留原版的苦力怕所有机制」**、**「他得会追着我跑」**。

所以上一版把 `tryCatchBall` 里对苦力怕的 `setTarget` 排除掉是**错的** ——
原版苦力怕本来就会追玩家，那句 `setTarget` 与它的原版行为一致，不该拦。
现在撤掉，苦力怕恢复原样的索敌与追击。

> 教训：**「莫名其妙的仇恨」这个描述，我没先确认「原本应该是什么样」就动手了。**
> 作者的意思其实是「按原版走」，我却理解成「别设目标」。下次遇到「行为不对」，
> 先问一句「原本应该是什么表现」，比猜一个方向去改更省事。

### 变更 · 甩球改成「满级蓄力」并复用现成的投掷流程

作者指定的规格是「爆炸前 5 tick 用**满级蓄力（无需蓄力）**像目标扔出 balls」。

上一版我自己手搓了一套投掷（自己算方向、自己给速度），既不必要也不统一。
现在直接调 `BallMobAI.throwBall`（怪物投掷那套）——
**初速度、伤害、音效、消耗手上的球全在里面做完了**，我们只把蓄力等级给到球自己的上限：

```java
int maxLevel = Math.max(1, BallBehavior.profileFor(stack).chargeLevels());
BallMobAI.throwBall(creeper, stack, creeper.getTarget(), maxLevel);
```

顺带给 `throwBall` 加了两处：

- `private` → `public`（给苦力怕复用）
- **支持 `target == null`**（朝当前视线方向甩）——
  蓄力到一半目标跑掉时也得把球甩出去，这是「爆炸前一定要扔」这条规格的兜底

### 持球苦力怕的完整规格（作者这次说全了）

| 项 | 行为 |
|---|---|
| 原版机制 | **全部保留**（索敌、追击、引信、收尾……一行不动） |
| 捡球 / 接球 | 可以 |
| 头顶 | 挂起手持的 balls |
| 索敌 | **原版那套**（会追玩家） |
| 蓄力 | 点燃之后**不因目标远离而取消**（原版会取消） |
| 爆炸前 5 tick | **满级蓄力**把球朝目标甩出去，紧接着爆炸 |
| 该次爆炸 | **不破坏方块**、伤害 10%（2.1.0 定的那条仍在）、**冲击 ×5** |
| 爆炸推球 | 所有 ball 会被推飞 |

## [2.1.2] - 2026-10-07

### 修复 · 苦力怕爆炸改成「只替换那一句」，不再动原版流程

作者反馈两点：**「原本逻辑不要变」**、**「根本炸不开，没有爆炸效果」**。

根子在我上一版**把整个方法都拦下来自己重放**了 —— 那是过度干预：

- `@Inject(HEAD, cancellable)` 拦掉 `explodeCreeper()` → 原方法的每一步都得自己重放，
  漏一步就出问题（2.1.1 漏了 `discard()`，苦力怕炸完还站着）
- 自己拼的爆炸参数又不完整 → 干脆**连爆炸都没了**（作者这次看到的）

**现在改成 `@Redirect`：只把「那一句 explode」换掉，原方法的其它每一步照跑。**
原版怎么收尾就怎么收尾 —— 这才是「原本逻辑不要变」的正确姿势。

### 修复 · 爆炸不再传 `ExplosionInteraction.NONE`

上一版为了「不破坏方块」把 interaction 换成 `NONE`，结果**粒子与音效跟着一起没了** ——
原版爆炸的观感就挂在这个参数上。现在分两处实现，各管各的：

| 要的效果 | 在哪做 |
|---|---|
| 伤害 10%、冲击 5 倍 | Mixin 里换 `ExplosionDamageCalculator` |
| **不破坏方块** | `ExplosionEvent.Detonate` 里把「要炸掉的方块」清空 |
| 粒子 / 音效 | **保持原版**（interaction 照旧传 `MOB`） |

判据用实体 tag：持球期间给苦力怕打 `more_balls:ball_blast`。
不能靠「主手有没有球」判断 —— 球在爆炸前 5 刻就甩出去了，爆炸那一刻手上是空的。

### 修复 · 苦力怕「莫名其妙的仇恨」

`tryCatchBall` 里有一句「记住是谁扔的，接着蓄力扔回去」：

```java
if (ball.getOwner() instanceof LivingEntity owner) {
    mob.setTarget(owner);
}
```

2.1.0 让苦力怕也能接球之后，这句对它同样生效 —— 于是**谁扔球它就追谁**，
而这**不是苦力怕原本的仇恨机制**（原版只有「玩家靠近才点燃引信」那一套）。

现在给苦力怕排除了这一句：它只捡球、不还手、仇恨照原版走。

> **教训（配合第 22 条一起看）**：改原版行为时，**能替换一句就别拦整个方法**。
> 拦截面越大，要自己补的副作用越多，越容易把原本好好的东西改坏。
> 优先级：`@ModifyArg` / `@Redirect`（只动一个点）> `@Inject`（补副作用）> `@Inject(cancellable)`（接管整个方法）。

## [2.1.1] - 2026-10-07

### 修复 · 持球苦力怕「没有正常爆炸」

作者反馈「苦力怕没有正常爆炸」。查日志：**Mixin 注入其实是成功的** ——

```
[mixin/]: Mixing CreeperMixin from more_balls.mixins.json into net.minecraft.world.entity.monster.Creeper
[mixin/]: more_balls.mixins.json:CreeperMixin ... @Inject::moreBalls$ballBlast(...)V does use it's CallbackInfo
```

问题在我把原方法 `cancel` 之后**漏了原版的收尾动作**：

原版 `explodeCreeper()` 里除了 `serverLevel.explode(...)`，还有一句 **`this.discard()`** ——
把自己从世界里移除。我 `ci.cancel()` 掉整个方法，这句也跟着没了 ——
于是**爆炸照常发生、苦力怕却还站在原地**，看起来就像"没炸"。

现在补回来了，并在代码里留了一行注释钉死这个坑。

> **教训**：`@Inject(cancellable = true)` 拦掉一个方法时，**必须把原方法里除了你要改的那句
> 之外的所有副作用都自己重放一遍** —— 尤其是「移除实体」「清状态」「发奖」这类收尾。
> 只盯着自己关心的那一句就 cancel，最容易留下这种「主效果对了、周边全丢」的毛病。

### 变更 · 熔融致死的死亡消息改成「融化了」

作者指定：玩家因【熔融物烧伤】（及其附属效果）致死时写成「xxx 融化了」，
战斗中（被别人用熔融烧死）也同步改。

| 语言 | 无攻击者 | 有攻击者 |
|---|---|---|
| 中文 | `%1$s 融化了` | `%1$s 被 %2$s 融化了` |
| 英文 | `%1$s melted` | `%1$s was melted by %2$s` |

键：`death.attack.moltenBurn` 与 `death.attack.moltenBurn.player`

### 顺带从日志看到的热量实况（供调参参考）

作者那局打出来的：

```
[ball] more_balls:hollow_iron_ball 热量 100 / 500（邻近金属矿 2 格）
[ball] more_balls:hollow_iron_ball 热量 1 / 500（邻近金属矿 1 格）
```

**身边只有 1~2 格金属矿** —— 那一刻只加 1~2 点，攒到 500 要 250~500 刻（12~25 秒）。
球静止后仍在积热（静止上限 2400 刻），所以等得起，但想快还是得贴着矿脉扔。

## [2.1.0] - 2026-10-07

### 新增 · 持球苦力怕（一整套机制）

作者指定的六条：

1. **苦力怕能接球、能捡球，但不主动扔** —— `hasHands()` 里原来专门把它排除在外
   （注释还写着「苦力怕没手，接球很滑稽」），现在放开；同时投掷流程里给它单开一个「直接 return」
2. **手上的球显示在头顶** —— 它没有手臂，主手物品本来是看不见的
3. **自爆蓄力不会因为目标远离而中断** —— 原版由 `CreeperSwellGoal` 控制，目标跑远就掐引信；
   现在每刻按回去
4. **持球时的爆炸**：不破坏方块、**伤害 10%**、**冲击 5 倍**
5. **爆炸前 5 刻**，把手里的球朝目标方向甩出去
6. **爆炸能把球打飞** —— 原版爆炸不推投射物，这条单独补

### 实现要点

- **爆炸改造走 Mixin**（`CreeperMixin`）：原版 `explodeCreeper()` 里的
  `ExplosionInteraction.MOB` 写死了会破坏方块，外部改不了 ——
  所以在 `@At("HEAD")` 拦下来、用自己的参数重放一次再 cancel
- **伤害与冲击都走原版的 `ExplosionDamageCalculator`**：它原生就有
  `getEntityDamageAmount(...)`（伤害）与 `getKnockbackMultiplier(...)`（冲击）两个钩子，
  所以「伤害打一折、冲击乘五」只是覆写两个方法 —— 不用自己算击退、更不用手动推实体
- **蓄力进度直接读 `Creeper.getSwelling(0)`**（0~1），不另开计时器 ——
  这样充能苦力怕（被雷劈那种）、中途被打断之类都会自动对上；
  「爆炸前 5 刻」就是 `swelling >= 25/30`
- **头顶图标用原版 `ItemDisplay` 实体**（原版现成的「悬浮展示一个物品」），
  不写任何客户端渲染代码

### 三个实测踩到的坑

1. **`ItemDisplay` 的 setter 全是 private**（`setItemStack` / `setTransformation` /
   `setBillboardConstraints`），外部只能用公开的 `getSlot(0)` 拿 `SlotAccess` 塞物品；
   所以位置只能**自己每刻摆** —— 靠 `setTransformation` 不行、骑乘又只会坐到脚下
2. **26.x 把 `EntityType` 拆成了 `EntityTypes`（类型）与 `EntityTypeIds`（id）** ——
   display 的常量在 `EntityTypes.ITEM_DISPLAY`，不在 `EntityType`
3. `net.minecraft.util.Transformation` 不存在，实际是 `com.mojang.math.Transformation`

### 变更 · 空心铁球【熔融1000】→ **【熔融500】**

实测攒不到 1000：球自身热量是「每刻 + 生效范围 7 格内的金属矿格数」，
而球飞不了那么久 —— 10 格矿要 5 秒、3 格矿要 16.7 秒，后者球早落地静止了。作者改成 500。

## [2.0.8] - 2026-10-07

### 新增 · 【熔融】球的热量诊断日志

作者问「看一下刚才世界里的空心铁球叠了多少点热量了」—— 翻了日志**答不上来**：

**热量是球实体的内部字段**（`BallProjectile.heat`），既没写日志、也没同步进 NBT，
所以游戏外面**压根没有途径**能看到它。这个盲点是这次才补上的。

现在带【熔融】的球，热量**每跨过 100 点**记一条：

```
[ball] more_balls:hollow_iron_ball 热量 300 / 1000（邻近金属矿 12 格）
```

- 用「档位」而不是逐刻打：一条日志对应 100 点，既看得到攒热过程，也不会刷屏
- 顺手把「**邻近金属矿格数**」也带上 —— 那是热量增长的唯一来源，
  数值不动时一眼就能看出是「身边没矿」还是别的地方坏了
- 查日志：
  `Select-String -Path "D:\Minecraft\.minecraft\versions\26.2-NeoForge测试\logs\latest.log" -Pattern '热量'`

### 顺带弄清的热量机制（供调参参考）

- 球自身热量**每刻** +`nearbyMetalBlocks`（**生效半径 7 格**内的金属矿格数）
- 空心铁球的【熔融】阈值是 **1000**
- 攒到阈值所需的刻度 ≈ `1000 ÷ 邻近矿格数`：
  **10 格矿 → 100 刻（5 秒）**；**3 格矿 → 333 刻（16.7 秒）**

> 后一种情况球通常撑不到 —— 它早落地静止了。也就是说 **1000 对「零星矿脉」偏苛刻**，
> 得贴着密集矿脉飞才行。有了日志先实测一次，再决定要不要降阈值或改积热速率。

## [2.0.7] - 2026-10-07

### 新增 · 【熔融】状态的火焰粒子（环绕 + 拖尾）

作者指定：进入【熔融】状态的球要有火焰粒子环绕以及拖尾。

- **判据与伤害那边同一条**：`profile.hasMolten()` 且自身热量已攒到 `moltenThreshold`
  （空心铁球 1000）—— 没到这个温度就是普通球
- **环绕**：球身边随机方位上冒一点火（半径 0.28 格、高度随机），看着像整颗球被火焰包着
- **拖尾**：顺着速度反方向拖一串火，**飞得越快火线越明显**；再偶尔掺一缕烟，像烧红的铁在冒
- **隔刻发射**（`tickCount % 2`）—— 逐刻发会把球糊成一团光斑，反而看不出是球
- 走服务端 `sendParticles`，附近玩家都能看到

### 修复 · 骷髅捡球会把弓丢在地上

作者反馈「小白怎么接球了，还把弓扔了」。

- `tryPickUpBall` 的 javadoc 里明明写着「**前提是怪的手空着**」，**代码里却没有这条判断** ——
  于是拿着弓的骷髅也会跑来捡球
- `pickUpBall` 里那段「手里原本拿着的掉在脚边」本来是为**猪灵金剑**写的
  （【金光闪闪】的设计：猪灵丢剑接金球），结果对骷髅也生效了 → 弓被丢在地上
- 现在只给**猪灵接金球**开这个特例，其它怪物**手上拿着东西就不捡**：

  ```java
  boolean piglinTrade = stack.is(ModItems.GOLD_BALL.get()) && mob instanceof Piglin;
  if (!previous.isEmpty() && !piglinTrade) {
      return;
  }
  ```

> **教训**：javadoc 写了前提、代码里没实现 —— 这种「文档与实现分家」最难查，
> 因为读起来完全是对的。**改这类逻辑时，先把 javadoc 里列的每条前提逐条对着代码数一遍。**

### 杂项 · 26.2 的随手坑

`Level.random` 是 **protected**（直接用它编译报错），实体取随机数要用 `this.getRandom()`
（内部同一个源）。同理，`Player.displayClientMessage` 没了、改用 `sendOverlayMessage`（见 2.0.4）。

## [2.0.6] - 2026-10-07

### 修复 · 空心铁球会自己飞出去（偏航挂错了词条）

作者问「空心铁球咋还是会飞出去？你是不是把磁吸的代码改了？」

**磁吸的代码没动** —— 问题出在**偏航**上：

- **偏航**（自动朝最近、优先级最高的铁磁性目标拐弯）原来挂在 `hasSense()`（【感应】）下面：
  `BallProjectile.prospectingTick()` 里无条件选一个「偏航目标」，之后每刻把速度方向指向它
- 2.0.0 我给空心铁球按作者要求求加了【感应】→ **它也跟着开始拐弯了**
- 而【感应】的语义只管**积热**（词条说明就是「周围每一件金属物品与每一格金属矿物都会为双方积累热量」），
  **不该影响飞行方向**

现在新增独立的底层词条字段 **`magnetic`（【磁性】）**，偏航只认它：

| 词条 | 字段 | 效果 | 归属 |
|---|---|---|---|
| **【感应】** | `sense` | 只积热，**不改航向** | 雪球-铁粒、空心铁球 |
| **【磁性】** | `magnetic`（新） | 球**自己拐弯**去追铁磁性目标 | 雪球-铁粒 |
| **【磁吸】** | `magnetRadius` | 球**不改向**，把身边 2.5 格内的金属**拽过来** | 空心铁球 |

改动点：

- `BallProfile` **末尾**追加 `boolean magnetic`（末尾追加，避免打乱既有参数位）
- `BallProjectile.prospectingTick()` 里选偏航目标那行改成
  `hasMagnetic() ? bestMagnetTarget(...) : null`
- `BallTooltip` 里【磁性】的判据从「物品是不是雪球-铁粒」换成 `profile.hasMagnetic()`，
  回到「底层词条驱动」的正路

**结果**：空心铁球恢复 2.0.0 之前的飞行手感（不拐弯），雪球-铁粒照旧会追。

## [2.0.5] - 2026-10-07

### 修复 · 【磁吸】被误改成【磁性】，而【磁性】还挂错了球

2.0.0 我理解岔了两处：

1. **把空心铁球原有的【磁吸】改名成了【磁性】** —— 这俩**不是一回事**：
   - **【磁吸】**（`magnetRadius`）：空心铁球**原有**的词条，飞行时把身边的金属拽向自己
   - **【磁性】**：**雪球-铁粒**的词条，由原来的【探寻】改来
2. **把【磁性】挂到了空心铁球上** —— 它该挂在**雪球-铁粒**上

现在的归属：

| 球 | 词条 |
|---|---|
| **空心铁球** | **【磁吸】吸引路径上的金属**（恢复原样）、【感应】、【熔融1000】 |
| **雪球-铁粒** | 【感应】、**【磁性】芜——吸走了**（Shift 展开：飞行途中会被铁磁性物品与矿石吸引）、【融化200】 |

lang 同步：`entry.magnet` 恢复成「【磁吸】吸引路径上的金属」，
新增 `entry.magnetic`（【磁性】芜——吸走了）与 `desc.magnetic`（Shift 说明）。

> **教训**：作者当时的原话是「将【探寻】**移到词条位置**，变为【磁性】」，
> 我却顺手把旁边的【磁吸】也改了名 —— **改一条词条时，先确认它和相邻那条是不是同一个东西**；
> 两个词条只要名字相近、又都跟金属有关，就越容易混。

## [2.0.4] - 2026-10-07

### 修复 · 换弹时被换下来的满耐久球错误进入中转区

作者原话：**「满耐久进备用区啊」**。袋子里本来就是两段各管各的：
**满耐久的球该进备用区**（弹药段），只有**用过的球**才进**中转区**（转运段）。

`BallPouchHelper.deliverReturned` 之前**无条件先试中转槽**，于是换弹时被换下来的
满耐久球也塞进了中转区 —— 就是作者看到的那个现象。修成分流：

- **满耐久 → 备用区**（`insertToAmmo`）
- **用过的 → 中转区**（`insertToTransit`）
- 对应那一段满了 → 落背包；**只有中转区满**时才额外给玩家一句提示

### 新增 · 中转区满时在物品栏上方提示

作者指定：当中转区满、副手上即将被替换的**耐久不满**的球改放进背包时，
在**物品栏上方**用一串白字提醒「**当前中转区已满，本次替换弹药进入背包**」。

- 文案键：`message.more_balls.transit_full`
- 载体：`Player.sendOverlayMessage(Component)` —— 26.2 里「物品栏上方」这个方法叫这个名，
  老的 `displayClientMessage(msg, true)` **已经不存在了**（编译报「找不到符号」，翻源码才发现）
- 只在「用过的球 + 身上戴了袋子 + 中转区满」三条同时成立时才提示；
  满耐久的球、或者压根没戴袋子，都算正常去向，不打扰玩家

### 重构 · `deliverReturned` 改用返回枚举

原来是 `boolean`（安置好没有），现在返回 `Delivery`，
把「去了哪儿」这件事告诉调用方：`AMMO`／`TRANSIT`／`INVENTORY`／
`INVENTORY_TRANSIT_FULL`（要提示）／`NOWHERE`（掉地上）。
两处调用方都同步了：`BallAmmoAutoLoader`（换弹）与 `BallProjectile`（空气动力球回收）。

## [2.0.3] - 2026-10-07

### 修复 · 切换弹药没把副手的球换掉（2.0.2 我把意思读反了）

**2.0.2 我读错了作者的意思。** 作者原话里的「**不能**」是在**描述当前的问题**
（切换弹药做不到替换），我却当成了要加的限制，还在 `BallAmmoAutoLoader` 里把「不介入」写死、
加了注释强调「别放宽」—— 方向正好相反。

作者实测反馈：**副手拿了个掉耐久的空心铁球，切到木球 / 铁球 / 圆石球，副手都不换。**

现在按真实需求改成 **「副手的弹药跟着轮盘选的种类走」**：

| 副手拿着 | 动作 |
|---|---|
| 空的 | 从袋子抽一颗选中种类的放进去 |
| **别的种类的球** | **换掉** —— 旧球收回袋子中转槽（收不下退背包、再不行掉地上），换上选中种类的 |
| 就是选中种类的球 | 不动（手上这颗按玩家的来） |
| 非球物品（火把之类） | 不动 |

两个安全措施：

- **换之前先确认袋子里抽得到目标种类的球**，抽不到就整段不动 —— 不白收走玩家副手那颗
- 旧球**一定收好**（中转槽 → 背包 → 掉落），绝不凭空消失 —— 那是玩家的东西，多半还是用过的球

## [2.0.2] - 2026-10-07

### 变更 · R 键展开轮盘的门槛 0.5 秒 → **0.2 秒**

作者指定。配合「按住显示、松手关闭」的交互，现在轻搭一下 R 就出轮盘。

### 变更 · 把「切换弹药不许改副手手上的球」钉成硬规则

作者指定：**副手拿着别的低耐久弹药时，切换选中弹药不许把那颗换成新选中种类的满耐久球**
—— 轮盘只负责改「选中什么」，不负责改「手上有什么」；那颗旧球是该先打出去的。

核对过现状：这条**本来就没被违反** —— `SelectAmmoPayload` 只写 `selected_ammo` 一个附件，
`BallAmmoAutoLoader` 也要求「副手为空」才介入（副手有东西就整段退掉）。
但为了防止以后被改宽，做了两件事：

- `BallAmmoAutoLoader` 第②步的判断处**把这条规格写在注释里**，并点明
  「别为了『自动换成新选的弹药』把条件放宽 —— 那正是作者否掉的行为」
- `BallAmmo.swapHeldAmmoForLowestDurability` 顺手去掉一个无效动作：
  遍历背包时会把**副手槽自身**也算进候选，于是可能出现「拿副手那颗换副手」，
  加一句引用比较跳过它

## [2.0.1] - 2026-10-07

### 调整 · 【熔融物烧伤】图标：按作者的两轮细化描述重做

- **第一轮**（作者）：铁锭放稍微靠上的位置、上半部分是正常铁锭、下半从中心到边缘变黄再迅速变红、
  最下方的角做出融化流下来的质感、最下面的边界上有红热铁水堆起的小堆
- **第二轮**（作者）：**铁锭缩小**一些、红热质感扩展到**两条向下的边的全部长度**、
  只有**上边两条边连成的三角形**是原本材质、向下逐渐红热、再向下变成**明黄**、
  两条向下的边有**好几处滴落**、最下面流一摊**暗红明黄交错混合**的液体

最终做法：

- **铁锭缩小**：量出原版铁锭实占 16×12，**最近邻缩到 12×9**（取代表像素，不做重采样）
- **顶部三角保持原色**：占铁锭高度上 **40%**，像素与原版逐点一致
- **向下红热 → 明黄**：40%~75% 由原色过渡到红 (238,42,14)；75%~100% 再到明黄 (255,230,78)
- **下边 4 处滴落**：量出铁锭每列最深的像素，取「靠下边 + 间隔 3 列」的 4 处，各往下滴 2~3 格
- **底部一摊**：y 15~17 三层，暗红 (170,25,8)／红／橙／明黄 按坐标哈希**交错混合**，
  边缘压暗红、中间偏亮

> 中间那版的问题：原色区只占 1/3（三角没体现出来）、滴落列取了 8 处（像整条边都在滴）、
> 液摊成条纹状。三条都在这一轮改掉了。

> **踩到的部署问题**：第一次装 2.0.1 时作者正在游戏里，`mods` 里的旧 jar 被进程占用，
> 部署脚本删不掉、卡在中途。**游戏运行时没法替换 jar** —— 这条记进交接单第 21 条。

## [2.0.0] - 2026-10-07

### 新增 · 状态效果【熔融物烧伤】

作者指定的一整套规格，英文 id `molten_burn`：

- **五级**，持续时间内让拥有者一直烧着，每秒结算 **2 / 4 / 7 / 10 / 15** 点伤害
- 伤害是**火焰伤害，但不受火焰保护减免**；抗火效果与天生火焰免疫照样挡得住
- **挂上去时按目标当场的情况算**：时长 = 基础时长 × 目标身上的**金属装备数**；
  等级 = 目标**护甲值 ÷ 15**（向下取整，不超过五级）
- 图标：原版铁锭烧红、下半熔融、底边两点铁水；粒子用亮红色
- **暂时不做对应的药水**（按作者要求求），效果由球的【熔融】词条触发

> **实现要点**：原版的「火焰保护减免」与「抗火免疫」都挂在伤害类型的 `minecraft:is_fire`
> 标签上，绑在一起、没法只满足一半。所以这里用**自己的伤害类型** `more_balls:molten_burn`
> ——它不进那个标签，火焰保护自然不减免；抗火与火焰免疫则在代码里**手动判定一次**补齐那半边。

### 新增 · 空心铁球【熔融1000】与【感应】

- 新增底层词条 **【熔融1000】**（`BallProfile.moltenThreshold`，默认 `NOT_MOLTEN`）：
  热量攒到 1000 之后，击中目标挂上熔融物烧伤（基础时长 1 秒）
- 空心铁球同时补上 **【感应】**（1 级）—— 它原先只有磁吸、攒不了热量，
  也就永远够不到 1000 那个门槛；现在两条连起来了

### 变更 · 词条体系分成两层

- **常显**：只给词条名（`【坚固3】`、`【感应】`…）
- **按住 Shift**：在词条下面**追加说明**（缩进一行）——【磁性】【融化x】【感应x】三条的说明挪进了这一层

### 变更 · 文案与命名

- **【探寻】拆成独立词条【磁性】**，常显 `【磁性】芜——吸走了`，正经说明收在 Shift 里
  （`tooltip.more_balls.entry.prospect` 已移除）
- **雪球系列改用连字符**：`雪球_碎石` / `雪球_铁粒` / `雪球_金粒`
  → **`雪球-碎石` / `雪球-铁粒` / `雪球-金粒`**
  （物品 id 仍是下划线写法 —— Identifier 只允许 `[a-z0-9_.-]` 且 mod id 禁连字符，这是另一回事）
- **【感应】确认为底层词条**：不写就是没有；`【感应】` 与 `【感应1】` 都指 1 级、默认 1 级

### 新增文件

`ModEffects`（效果注册）／`MoltenBurnEffect`（效果本体与施加逻辑）／
`data/more_balls/damage_type/molten_burn.json`／
`assets/more_balls/textures/mob_effect/molten_burn.png`

## [1.9.2] - 2026-10-07

### 调整 · 木球 / 圆石球的明暗调暗一档

作者反馈「是有点亮了」，把亮度系数从 `0.75 + 0.45 × n·L`（0.75~1.20）
收到 **`0.66 + 0.40 × n·L`（0.66~1.06）**。

实测平均亮度：

| 球 | 原图 | 本版 | 变化 |
|---|---|---|---|
| 木球 | 124 | 110 | −11% |
| 圆石球 | 117 | 104 | −11% |

做法上有个细节：**从备份的原图重新调制**，而不是在上一版的产物上再乘一次系数 ——
否则两版系数会相乘，既难预测也难回退。弩贴图里的球同样跟着更新。

## [1.9.1] - 2026-10-07

### 变更 · 木球 / 圆石球也加了球面明暗

作者要求求：把现有的木球、圆石球纹理也加明暗。

用的是与铁球金球**同一套光照**（光源在左上前方，按球体法线算 `n · L`），差别只在基准：

- 铁球金球的源素材（原版铁块 / 金块）本身很亮，所以用 `0.62 + 0.5 × n·L`（压暗后仍够亮）
- 木球 / 圆石球的原图偏暗，基准提一档：**`0.75 + 0.45 × n·L`**（约 0.75~1.20），
  免得整体变黑
- **原有像素与形状一点没动**，只按法线乘了亮度系数；圆外与半透明边缘原样保留
- 弩贴图里的木球 / 圆石球同步改（球区域 x 2..7 / y 2..7，用新球 12×12 降采样填入）

备份：`E:\ds用\MCmod编辑用\_archive\贴图备份-木球圆石球-2026-10-07\`

## [1.9.0] - 2026-10-07

### 修复 + 调整 · 铁球金球贴图：尺寸改回 12 像素、加球面明暗

上一版（1.8.9）我把球做成了 14×14，**比其它球大**。量过一遍才确认标准尺寸：
**所有球都是 12×12、范围 x 2..13 / y 2..13**（木球、圆石球、空心铁球、三种雪球无一例外）。

- **尺寸**：直径 14 → **12**（圆心 7.5、半径 6），与其它球对齐
- **明暗**：作者松口加了球面光照 —— 按球体法线算（光源在左上前方，
  `ndotl = n · L`），亮度系数 `0.62 + 0.5 × ndotl`（0.62~1.12），
  把原版纹理的像素**乘上这个系数**。**颜色仍全部来自原版铁块/金块，只做明暗调制**，
  没有自己调配色
- 高光由 5 个点减到 **3 个点** —— 光照本身已经在左上产生亮区，不必再堆
- 弩贴图里的球同步改：球区域 x 2..7 / y 2..7，用新球 **12×12 降采样**填入
  （每个目标像素取源 2×2 的左上角），保留球面明暗；同样只换颜色、不动形状与 alpha

### 备忘

**这些尺寸是量出来的，不是猜的** —— 下次做新球的贴图，直接对齐 **12×12 / x 2..13** 这个标准。

## [1.8.9] - 2026-10-07

### 变更 · 铁球 / 金球贴图改成从原版纹理取材

作者要求求：**严格采用从原版铁块、金块截的图**，只允许加少量高光凸显球体。
这是「素材来源」规矩立起来之后的第一次实操。

做法：

- 从 `minecraft-patched-*.jar` 取出原版 `assets/minecraft/textures/block/iron_block.png`
  与 `gold_block.png`
- 用半径 7.5 的**圆形遮罩**裁出球体，**圆内像素原封不动取自原版纹理**
  —— 不调色、不打光、不加渐变
- 只在左上角叠 **5 个点**的白色高光（叠加强度 0.85 / 0.85 / 0.55 / 0.55 / 0.35），
  这就是「少量高光」的全部
- 金球因此自带原版金块那种斜向明暗，立体感是原版纹理自己给的，不是我画的
- 顺带查到：**弩拉满时显示装载的球**用的是另一套贴图（`crossbow_ball_*.png`，
  是「弩身 + 球」的整张图，不是单独一个球）。拿木球那张做逐像素 diff 定出
  **球区域 = x 2..7 / y 2..7 的 6×6 圆**，再用新球贴图的对应像素换掉颜色 ——
  **只换颜色、保留原有形状与透明度，没有重采样、也没有重画**，
  否则会出现「物品栏里是新球、弩上装的还是旧球」这种不一致

改前的两张贴图 + 原版两张源纹理都备份在
`E:\ds用\MCmod编辑用\_archive\贴图备份-铁球金球-2026-10-07\`（要回滚直接覆盖回
`src\main\resources\assets\more_balls\textures\item\` 即可）

## [1.8.8] - 2026-10-07

### 变更 · 轮盘去掉自绘的圆底，只留分割线

作者立了一条硬规矩（见交接单第五节「素材来源」）：**优先用原版与已装 mod 的现成素材，
严禁自己画自己写，找不到就问**。照这条回头自查，全模组只有一处明确违规 ——
轮盘里那些「用 `fill` 一行行拼出来的圆盘底 / 半圆底」
（原版 GUI 精灵里没有大圆盘或圆环、Curios 只有 16×16 的槽位小图标，确实没有现成替代）。

作者给出的处置是「**只留下分割线（包括中间那两个翻页的）**」，于是：

- 删掉 `renderDisc`（逐行拼出来的大圆盘底）与 `COLOR_DISC`
- 中心区不再填左右半圆的底色（连带删掉 `COLOR_HALF` / `COLOR_HALF_DISABLED` /
  `COLOR_HALF_HOVER`）：只画一条**竖直分隔线**把两个翻页键分开，
  可不可用靠**文字颜色**区分、悬停变金色
- 保留：各格图标（原版 `graphics.item`）、三行文字（原版字体）、全屏轻压暗、
  以及槽位悬停的小高亮块（原版 GUI 里槽位悬停也是这么画的，属原版惯例）

## [1.8.7] - 2026-10-07

### 修复

- **空气动力球回收的球没进收纳袋** —— 根因在 `BallPouchHelper.findPouch`：
  那个方法**只扫背包**（`player.getInventory()`），而袋子现在装在**饰品栏**
  （背饰 / 腰带 / 护符），于是它返回空，回收流程就一路落到背包去了。
  这是 1.8.0 加 Curios 槽位时留下的隐患 —— 当时只把「统计弹药」那条线
  （`allPouchStacks`）补上了饰品栏，**「找袋子收球」这条线漏了**，
  于是静默失效了六版。现在 `findPouch` 扫完背包会再问一遍饰品栏

### 变更

- **收球 / 取球改成认「所有袋子」**：`deliverReturned`（空气动力球回收）、
  `giveToPlayer`（右键拾起）、`takeSameKind`（消耗同类）、`hasSameKind`、`allBalls`
  全部从「只看第一个袋子」改成遍历 `allPouchStacks` —— 背饰 / 腰带 / 护符各戴一个时，
  第一个装满了能往第二个里放，找同种弹药也不会翻一个袋子就放弃

## [1.8.6] - 2026-10-07

### 修复

- **轮盘每行字数的算法搞错了** —— 上一版按「字符数」截断（`String.length()`），
  而作者说明的是**显示宽度**：**每行 10 个字 = 20 个半角位**，汉字占 2、数字与字母占 1。
  按字符数算时混排的行会被误判（`【基础伤害】3` 实际 13 位、却按 7 个"字"在算），
  多词条的特性行常常被截得过短。
  现在 `limit()` 逐字累计显示宽度（按 Unicode East Asian Width，CJK 汉字与全角标点算 2），
  预算 **20 位**，超出才补 `..`
- 半径放宽：文字块 78 → **84**、底盘圆 108 → **112**。按 20 位预算，最宽一行
  （10 汉字 + 两个数字 ≈ 61 像素）在半径 78 处的弧距正好也是 61 像素，太贴；
  移到 84 后弧距 66 像素，留出余量

## [1.8.5] - 2026-10-07

### 变更 · 轮盘文字改成「一坨三行」，并去掉【蓄力】

- **文字不再按半径散成三层，而是一整个块**：名称 / 基础属性 / 特性竖着排三行、
  按实际行数整体居中贴在图标外侧。散着放时三行各自居中，横向上会互相错开压住；
  成块之后行与行、格与格都不会再撞
- **每行最多 10 个字**（超出截断补 `..`），三行统一字号 **0.6**。这个字号是算过的：
  10 个汉字约 54 像素宽，而半径 78 处相邻两格的弧距是 61 像素 —— 塞得下且留 7 像素余量，
  再大一号就会跟邻格压上
- 文字块只有一行或两行时（没属性 / 没特性）按实际行数居中，不留空行
- **轮盘里去掉【蓄力】** —— `BallTooltip` 新增 `Kind.CHARGE` 类别：物品提示照旧显示蓄力，
  只有轮盘跳过它（轮盘里挑的球都是拿弩打出去的，蓄力在那儿没有意义）

### 细节

- 半径：图标 46、文字块中心 78，底盘圆 108（比上一版的 114 收了一点）
- 删掉不再需要的按像素宽度截断逻辑（`fit`）与三个层级字号常量

## [1.8.4] - 2026-10-07

### 变更 · 轮盘改成「8 位一圈 + 中心翻页盘」

作者指定：

- **一页 8 个弹药位**，沿圆周均匀铺开（每 45° 一个）—— 不再在一圈里塞 10 个位置
- **中心留一个圆**，用一条竖直中线切成**左右两个半圆**：**左半 = 上一页、右半 = 下一页**
  - 首页 / 末页对应的半边画灰、点不动；鼠标压上去对应半边高亮
- 翻页键从圆周上撤走，圆周上那 8 个位置**全是弹药**

### 细节

- 半径整体重排（中心圆 32、图标 46、名称 60、属性 72、特性 84，底盘圆 114）——
  中心多了个圆，外圈就得往外让
- **每层文字加了宽度上限**（名称 42 / 属性 50 / 特性 58），按该半径处相邻两格的弧距留余量，
  超出截断补 `..`。一圈 8 份文字不限宽必然互相压
- **数量从名称里挪到图标右下角**（与原版物品格的画法一致）—— 给名称腾宽度，
  否则「雪球_金粒 x12」这种必然撞到邻格

## [1.8.3] - 2026-10-07

### 修复

- **轮盘「闪一下就没了」** —— 1.8.2 我在 `BallPouchKeys` 里多加了一道「第二道保险」：
  松手分支里也调一次关闭。问题是**界面打开时 `KeyMapping.isDown()` 会变成 false**
  （GUI 一开按键状态就不再更新），于是轮盘刚弹出来就被这道保险当成「已松手」关掉。
  现在改成：**轮盘开着时 `tickRadialMenu` 直接早退**，松手检测全部交给
  `RadialMenuScreen` 用 GLFW 原始键状态（`InputConstants.isKeyDown`）做，那边不受界面影响。
  （坑记进交接单第 19 条：**GUI 打开时不要信 `KeyMapping`**）

### 变更 · 副手栏上方那颗格子（HUD 重做）

按现场纠正重做，早先两个东西都删掉：

- ~~自己复制的「常驻副手栏」~~ —— 原版已经有副手栏，再画一个纯属重复
- ~~带物品名的大黑框弹药栏~~ —— 作者只要图标和数量

现在是：**在副手栏位置的正上方复制一个与副手栏同款的单格**（同样用原版精灵
`hud/hotbar_offhand_right`），格子里放**当前选中弹药的图标** + **收纳袋里这种球的总剩余数**
（压在右下角，与原版物品格画法一致）。拿弩且挑过弹药时才出现，间距 3 像素、两块不重叠。

## [1.8.2] - 2026-10-07

### 变更 · 轮盘与 HUD 按现场反馈调整

- **轮盘改成「按住显示、松手关闭」** —— 松手时指针停在哪种弹药上就顺手选中它；
  点选保留（点翻页键只翻页、不关菜单）。判定用的是 **GLFW 原始键状态**
  （`InputConstants.isKeyDown`）而不是 `KeyMapping.isDown()` ——
  界面打开时后者不一定还在更新，一旦停在「按下」上不落地，松手就永远检测不到；
  另外在 `BallPouchKeys` 的松手分支里也补了一次关闭，两边都调是幂等的
- **轮盘只占一个圆** —— 圆内才有底盘（逐行 `fill` 拼的近似圆，半径 104），
  圆外只轻轻压暗一层（`0x38000000`），正常游戏画面保留，不再整屏压黑
- **每个位置改成三层信息**（由内到外）：**图标 + 名称（带数量）** → **基础属性** → **特性**；
  特性**只显示词条名**（`【坚固3】` 这种中括号部分），不再把整句说明塞进轮盘
- **弹药栏挪到副手栏正上方** —— 左边缘与副手栏对齐、上方留 4 像素缝，
  不再横向错位；尺寸与间距抽成常量

### 新增（源码）

- `BallTooltip.java` —— 词条生成从 `BallItem.appendHoverText` 里抽出来，
  **物品提示与径向菜单共用同一份**。两处要显示的本来就是同一批词条
  （伤害 / 坚固 / 融化 / 磁吸 / 变形 / 点金 / 感应 …），抄第二份迟早对不上。
  词条按 `BASIC` / `TRAIT` 分类，`nameOf()` 负责截出 `【…】` 那一段

## [1.8.1] - 2026-10-07

### 修复

- **长按 R 弹不出轮盘** —— 1.7.0 我给轮盘加了一道「身上有收纳袋才弹」的守卫，
  它要靠**客户端**去查 Curios 饰品栏：袋子装在饰品栏时背包里扫不到，
  客户端这条查询一旦拿不到数据，守卫就一直拦住轮盘。这道守卫本来就没人要求，
  现在整个去掉 —— **轮盘随时能弹**（身上没袋子时弹出来是空的，但至少不再是死的）。
  另外留了一条诊断日志：长按判定达标时会打印「身上袋子数」，
  下次真出问题，翻 `logs/latest.log` 就能看出走到哪一步断的

- **用弩时副手栏不常驻** —— HUD 原先把两个条件捆在一起（`主手是弩` **且** `选过弹药`）
  才画，于是没选过弹药时连副手栏一起消失。按作者 1.6.0 的原始规格拆开：
  **主手拿弩就常驻副手栏**，选过弹药才在它上方多加一条弹药栏

> 排查备注：这两个功能「没实现」不是注册问题。`debug.log` 里 FML 的订阅清单显示
> `BallPouchKeys.onClientTick → game event bus`、`BallPouchHud.onRegisterLayers →
> event bus of mod more_balls` 全部订阅成功，`@EventBusSubscriber` 工作正常。
> （一条经验：`debug.log` 里 mod 总线订阅印的是 `to the event bus of mod xxx`，
> 游戏总线订阅印的是 `to the game event bus`，两者用词不同，搜日志时别只搜 modid ——
> 类名 `...moreballs.client.X` 里没有下划线，只搜 `more_balls` 会漏掉。）

## [1.8.0] - 2026-10-07

### 新增 · 收纳袋能戴在背饰 / 腰带 / 护符三个位置

之前收纳袋只实现了 Curios 的 `ICurioItem`，实际上**一个槽都进不去**。原因有两层，
叠在一起才看得出问题：

1. **物品得进标签才让放。** Curios 的槽位自带 `validators: ["curios:tag"]` ——
   「物品必须出现在 `#curios:<槽位 id>` 物品标签里」才允许放入，而本模组从没提供过这类标签。
2. **槽位注册了 ≠ 玩家有格子。** Curios 的预设槽位默认**不加到任何实体上**，
   要由数据包加到玩家身上。实例里只有精妙背包提供了 `back`
   （`data/sophisticatedbackpacks/curios/entities/entities.json`）——
   这就是「饰品栏只剩个背饰」的由来。

现在两件事一起补齐：

- **给玩家加三个槽位**：`data/more_balls/curios/entities/player_slots.json`
  声明 `back` / `belt` / `charm`。`replace` 为 false，所以与精妙背包那份是**合并**
  而不是覆盖 —— 背包与收纳袋都能进背饰格。槽位默认各 1 格（Curios 的 `size` 缺省值）
- **让收纳袋能进这三个槽**：`data/curios/tags/item/{back,belt,charm}.json`，
  三份都引用本模组的 `#more_balls:ball_pouches`（`data/more_balls/tags/item/ball_pouches.json`
  登记七个等级）—— 以后加新袋子只改那一个标签

### 变更

- `BallPouchHelper.allPouchStacks()` 改成遍历饰品栏里**所有**收纳袋
  （原先只取 `findFirstCurio` 那一个）。三个槽位可以同时各戴一个袋子，
  统计弹药、找最低耐久弹时不能漏掉第二个袋子里的球

## [1.7.0] - 2026-10-07

### 新增 · 副手的收纳袋 = 随身弹药仓

作者指定：**副手拿着收纳袋时，右键不再打开界面**，但袋子照常能用。

- **副手的袋子不开界面** —— 副手在本模组里是「弹药位」，袋子摆在那儿就是当弹药仓用的。
  界面入口留在 **主手**（想看内容物就把它拿到主手右键），右键从此不跟弩和球的操作打架
- **副手的袋子照常能用轮盘挑弹** —— 径向菜单统计的是身上**所有**收纳袋
  （背包 / 快捷栏 / 副手 / 饰品栏），所以没装 Curios、或者没往饰品栏里放的玩家，
  把袋子放副手一样能选弹药，与戴在饰品栏里一视同仁
- **轮盘改成「身上有收纳袋才弹」** —— 以前不管有没有袋子，长按 R 都会弹出一个空菜单；
  现在没有袋子就不弹

### 按键归属（一次说清）

| 操作 | 作用 | 生效条件 |
|---|---|---|
| **R**（长按 0.5 秒） | 展开径向菜单挑弹药 | 身上有收纳袋 —— 背包 / 快捷栏 / **副手** / 饰品栏任一 |
| **G** | 打开袋子界面 | **只认饰品栏** —— 袋子拿在手里（主手或副手）时按 G 不生效 |
| **右键** | 打开袋子界面 | **只认主手** —— 副手的袋子右键不开 |

---

## [1.6.0] - 2026-10-07

### 新增 · 弹药轮盘与自动装填

作者指定的整条「选中弹药 → 不持弹也能射」链路，一次做完：

- **R 键长按 0.5 秒**展开径向菜单：
  - 一圈 10 个位置均匀铺开，**正右是「下一页」、正左是「上一页」**，中间一条垂直分隔线
  - 首页 / 末页对应的翻页键画成灰色且不可交互
  - **点翻页键只翻页、不关菜单**；点任一种弹药即选中并关闭
  - 每格内容分内外两层：**球图标靠圆心、名称与数量靠外**，字号缩到 0.75
  - 弹药按**数量从多到少**排列
- **选中后不必副手持弹**：主手拿弩、弩未装填、副手为空时，自动从收纳袋抽一颗
  选中的球放进副手，弩照常装填与发射
- **消耗顺序按耐久从低到高** —— 先把用过的旧球打出去（`takeLowestDurability`）
- **HUD**：用弩时副手栏常驻（用原版精灵 `hud/hotbar_offhand_left/right`），
  正上方加一条弹药栏，显示选中弹药的名字与剩余数量
- 新按键 **R**（展开轮盘），G 键（打开袋子）保持不变

### 技术要点

- 选中弹药存在玩家身上的 `selected_ammo` 附件并**同步到客户端**（HUD 要用）
- 网络包新增 `select_ammo`（客户端选中 → 服务端写数据）
- HUD 用 26.x 的 **GUI 层**机制挂到所有原版层之上（`registerAboveAll`），
  不需要知道原版快捷栏那层叫什么 id，也不用 Mixin 改 `Hud`
- 自动装填完全不碰弩的类，只往副手塞弹，全程走原版流程，不会跟别的模组冲突
- 顺手抹平的两处 26.x API 改名：`Options.hideGui` → `Hud.isHidden()`、
  `Minecraft.screen` → `Minecraft.gui.screen()`
## [1.5.0] - 2026-10-07

> **说明**：本版**未单独发布**。构建产物 `[更多球] More_Balls-1.5.0.jar`
> 与 1.6.0 的 jar 逐条目比对完全一致（源码当时已经包含轮盘那一批），
> 只是版本号判断从 1.5.0 改口成 1.6.0（加机制算大版本）。
> 这条记录的是 1.4.8 之后的那一批改动。

### 新增

- **魔丸收纳袋界面改版**（作者指定的「两个箱子叠起来」结构）：
  - 上面一个带标题「**备用区**」的槽位区，下面一个带标题「**中转区**」的槽位区，
    底下接玩家物品栏 —— 那条第二个标题栏本身就是两段的分隔，不再另画线
  - 标题区、槽位行、玩家背包全部取自原版容器纹理 `generic_54.png`（不自己画）
  - **行数随等级变**：1 级 1+1 行、2~4 级 2+2 行、5~7 级 3+3 行
  - 每段按格数向上取整占位，**末行用不到的格子从右往左用银灰色盖住并禁止交互**
    （例如 2 级 12 格 = 第 2 行只占 3 格，右边 6 格盖灰）

- **升级时保留袋子里的球**。有形状配方本身不保留数据组件，所以加了合成事件监听：
  合成出更高级的袋子时，从合成格里找到输入的低级袋子，把内容物原样搬过来。

- **Curios 饰品联动**：
  - 收纳袋可以挂在饰品栏（`belt` / `charm` 等槽位）
  - **G 键**打开饰品栏里的袋子（服务端开界面，客户端只发请求）
  - 挂在身上时**自动收纳**身边停着的球（2 格内、每 10 刻扫一次、有空格才收）

### 兼容性

- Curios 只做 **compileOnly** 依赖，运行时用 `ModList` 判断：
  装了就用带饰品能力的物品类，没装就用普通类。JVM 懒加载保证没装时
  不会去解析 Curios 的接口，**所以「没装 Curios 也能正常玩」这条一直成立**。
- 按键用了不带 `InputConstants.Type` 的三参数构造 —— 那个常量在两条线上改过名
  （26.2 是 `KEYSYM`、26.3 是 `KEYBOARD`），用三参数构造可以一条代码兼容两版。

### 待办

- 用弩时副手栏常驻 + 上方弹药栏
- **R 长按 0.5 秒**的径向菜单（10 位置/页、左右翻页键、球图标靠圆心）

## [1.4.8] - 2026-10-07

### 修复

- **「备用区」标题显示的不是「备用区」** —— 第一个标题区的内容跟着界面标题走，
  而界面标题当时传的是**物品名**（上一版只改了 Screen，没改真正传标题的那处）。
  现在打开界面的地方统一改传 `container.more_balls.ball_pouch`（备用区）翻译键，
  与第二个标题区的「中转区」各管一段。
## [1.4.7] - 2026-10-07

### 新增

- **两段式标题**：界面按作者说明的做成「两个箱子界面叠起来」的样子 ——
  上面一条标题区写「**备用区**」、接弹药段、中间再来一条**同款标题栏**写「**中转区**」、
  接转运段、最后是玩家物品栏
- 中间那条标题栏**同时充当两段的分隔**，所以把上一版画的那条分隔线去掉了
- 语言文件补 `container.more_balls.ball_pouch`（备用区）/ `.transit`（中转区）
## [1.4.6] - 2026-10-07

### 修复

- **标题栏被贴成了格子** —— 画标题栏时误用了取槽位区（`v = 17`）的辅助方法。
  原版纹理的 `v = 0 ~ 17` 才是标题区（实心），改成从那儿取
- **盖灰留缝** —— 多画的那圈 `outline` 描边就是那道缝。去掉，只留 `fill`，
  并从 `slot.x - 1` 起铺满 **18×18**（原版槽位内容区 16 + 外框 1），相邻格子正好相接
## [1.4.5] - 2026-10-07

### 变更

- **界面尺寸改成随等级变**（上一版按恒定尺寸做，判断错了）：
  每段**行数 = 向上取整(格数 ÷ 9)**，所以 1 级是 1+1 行、2 级是 2+2 行、满级是 3+3 行，
  界面高度跟着变
- 每段的行**照样占满 9 格宽度**，用不到的位置在菜单里标成「不激活」：
  界面上从右往左涂银灰，`isActive()` 返回 false（**放不进也拿不出**）

| 等级 | 每段格数 | 每段行数 | 末行情况 |
|---|---|---|---|
| 1 皮革 | 9 | 1 行 | 满 |
| 2 铁 | 12 | 2 行 | 用 3 格，右边 6 格盖灰 |
| 3 金 | 15 | 2 行 | 用 6 格，右边 3 格盖灰 |
| 4 绿宝石 | 18 | 2 行 | 满 |
| 5 钻石 | 21 | 3 行 | 用 3 格，右边 6 格盖灰 |
| 6 黑曜石 | 24 | 3 行 | 用 6 格，右边 3 格盖灰 |
| 7 下界合金 | 27 | 3 行 | 满 |
## [1.4.4] - 2026-10-07

### 修复

- **界面尺寸与原版对不齐** —— 根源是我自己在两段之间塞了 10 像素空隙，
  纹理一旦对不上就只能分段拼接，于是又顺手写了一套拼接逻辑（自己给自己挖坑）。
  现在标题栏 18 → **17**（原版尺寸）、两段间距 → **0**、玩家区 → **96**，
  满级界面高度正好 **221 = 原版大箱子**；背景从分段拼接改成**一行 `blit` 整块贴**
- 图标：带子整体右移一格
## [1.4.3] - 2026-10-07

### 修复

- **界面只有格子、没有背景** —— 上一版删自绘代码时删过头了：
  `AbstractContainerScreen` 的默认渲染**不会自己画背景**，得子类提供。
  现在覆盖 `extractBackground`，照原版 `ContainerScreen` 的做法贴容器纹理
  `generic_54.png`，按实际行数分段取（标题栏 / 槽位行 / 玩家背包）
- 图标：带子改成**两端都落在主体的上角** —— 左端接左上角、往上拱起、中段放平、
  再落回右上角，不再一路飞到画面角上
## [1.4.2] - 2026-10-07

### 变更

- 图标：带子改成左端接主体**左上角**，上升途中**中段放平一小段**（那个「弯」就在这），
  再收到右上角；主体（三面明暗 + 铁底 + 扣子）没动
## [1.4.1] - 2026-10-07

### 变更

- 图标：主体挪到左下，带子从主体右上角斜着伸向右上，扣子在正面中央
## [1.4.0] - 2026-10-07

### 变更

- 图标改成**横躺的长方体**：宽 10 × 高 7 的主体，顶面最亮、正面次之、右侧面最暗，
  左侧 1 像素带子，扣子在正面中央
## [1.3.9] - 2026-10-07

### 变更

- 图标：长方体主体，三个面明暗分开（**顶面最亮**、正面中等、右侧面最暗）、带子 1 像素、
  下 1/3 铁底，铁底与皮革之间留一条暗色分界线
## [1.3.8] - 2026-10-07

### 变更

- 图标改成**腰包造型**：横向鼓形主体（右宽左窄）、左侧跨带绕成环、
  中间偏右一枚黑框金心扣、下 1/3 铁色
## [1.3.7] - 2026-10-07

### 变更

- 图标加**顶面透视**：长方体主体（顶面菱形）+ 正面皮革 + 下 1/3 铁底 + 右上跨带，
  扣子骑在带子与顶面交界处
## [1.3.6] - 2026-10-07

### 变更

- 图标按作者描述重画：长方体 + 铁底 + 右上跨带
  （这一版没留下汇报 —— 那几轮正好赶上正文输出出问题）
## [1.3.5] - 2026-10-07

### 变更

- 图标按作者草图的**带提手的包**重画：上半 2/3 是弧形提手 + 袋口（提手上带缝线）、
  扣子骑在提手上、下半 1/3 是袋子主体（带斜纹褶皱）；
  七件同一轮廓，只有上半部分随等级换色

## [1.3.4] - 2026-10-07

### 修复

- **收纳袋没贴图、没名字、配方也解析失败** —— 根因是**物品 id 注册错了**。
  `BallPouchTier.id()` 那个字段我写的是材质短名（`leather` / `iron` / `gold` …），
  而注册物品时直接拿它当 id 用，于是物品成了 `more_balls:leather` ——
  跟按 `ball_pouch` / `iron_ball_pouch` 命名的那整套资源（items 定义、模型、纹理）
  完全对不上。游戏日志里写得很清楚：

  ```
  Missing item model for location more_balls:leather
  Couldn't parse data file 'more_balls:ball_pouch'   ← 配方引用的物品根本不存在
  ```

  现在 `id()` 改成完整物品名，七件物品与七套资源一一对上。

- **界面删掉自绘，改由原版默认渲染**（作者指出：现成的东西别自己造）。
  之前用 `fill()` 手搓背景和槽位框，风格跟原版不一致、尺寸一变还要跟着维护。
  现在 `BallPouchScreen` 只剩一个构造 —— 背景、槽位、物品、提示、拖拽
  全部交给 `AbstractContainerScreen` 的默认实现。
## [1.3.3] - 2026-10-07

### 修复

- **收纳袋贴图没了（紫黑方块）** —— 26.x 多了一层物品定义文件
  `assets/more_balls/items/<id>.json`。之前只建了模型（`models/item/`）和纹理
  （`textures/item/`），**漏了这层 `items/` 定义**，游戏就不知道去哪找模型。
  补上之后 7 个等级的定义文件都齐了（本模组其它物品本来都有这个文件，只有新加的袋子漏了）。

### 变更

- **改成七件各自独立的物品**（参考精妙背包的做法）：七个等级各有自己的物品 id、名称、
  容量与资源，不再是同一件物品靠组件区分等级

## [1.3.2] - 2026-10-07

### 修复

- **收纳袋在创造模式里找不到**（作者反馈的）。
  原因：原来那个「球」分类是**标签驱动**的 —— 它每次打开时遍历物品注册表、
  只列出带 `#more_balls:balls` 标签的物品。而收纳袋不是球（本就不该进那个标签），
  于是它一个地方都去不了。

  现在**新增一个本模组专属分类「更多球」**：先按标签摆出全部球，
  再遍历本模组自己的物品注册器、把其余物品（收纳袋、碎石）补上。
  **直接遍历注册器**，所以以后再加新物品不用回来改这里。

  物品**可以同时出现在多个分类里**，所以球会既在「球」页、也在「更多球」页，不算重复。
## [1.3.1] - 2026-10-07

### 修正 —— 按作者复述的完整规格重做

上一版我有多处是「自己揣摩」的，作者把规格复述清楚后逐条改正：

**① 合成配方**（原来是我编的「皮革+线」，完全不对）
现在按作者给出的九宫格：
```
铁锭 铁锭 铁锭
皮革 箱子 皮革
皮革 木台阶 皮革
```
其中「木台阶」用的是 `#minecraft:wooden_slabs` 标签，所以各种木头的台阶都行。

**② 升级配方**（原来是「袋子 + 4 材料」的 transmute，位置和数量都不对）
现在全部按作者给出的九宫格，外圈放升级材料、正中放上一级袋子：
- 铁质：外圈铁块×3 + 铁锭×5，中心皮革袋
- 金质：外圈金块×3 + 金锭×5，中心铁质袋
- 绿宝石：外圈绿宝石块×3 + 绿宝石×5，中心金质袋
- 钻石：**外圈 8 个钻石**，中心绿宝石袋
- 黑曜石：**外圈 8 个黑曜石**，中心钻石袋
- 下界合金：锻造台 —— 下界合金锭 + 黑曜石袋 + 下界合金升级模板

**③ 图标**（原来画成了一个方块，太呆板）
按作者草图的样式重画：**皮革包的翻盖造型**（带受光面与深色缝线）、
下 1/3 是铁色、顶部一枚外圈黑中心黄金的长方形扣子。

**④ 拾取与回收顺序**（原来一律「优先塞袋子」）
作者指定的是**两条方向相反**的规则，现在各归各位：
- **右键拾起**：快捷栏最前面的空位 → 手里 → 袋子的中转槽 → 背包最前面
- **空气动力球回收**：袋子的中转槽 → 背包最靠前 → 快捷栏最靠前 → 掉成掉落物
  （附魔回收时玩家多半没空手接，所以先试图收起来）

**⑤ 消耗优先级**（原来只按「转运 → 弹药」分段取，没管种类）
作者指定：**同种弹药不看耐久，先取袋子里中转槽的同类，再取背包里的同类**。
现在 `takeSameKind` 按这个顺序找，最后才退到袋子的弹药段。

### 待办

- 合成升级时**保留袋子里的球**（有形状配方本身不保留组件，需要额外处理）
- **Curios 联动**（belt / trinkets 饰品槽、G 键打开、经过实体球自动收纳、
  用弩时副手栏常驻 + 上方弹药栏、R 长按 0.5s 径向菜单翻页选弹）
## [1.3.0] - 2026-10-07

### 新增 —— 魔丸收纳袋

球专用的收纳容器，作者指定的规格：

**等级体系**（7 级，18 格起步，每级 +3 弹药格 +3 转运格）

| 级 | 材质 | 弹药格 | 转运格 | 合计 |
|---|---|---|---|---|
| 1 | 皮革 | 9 | 9 | 18 |
| 2 | 铁 | 12 | 12 | 24 |
| 3 | 金 | 15 | 15 | 30 |
| 4 | 绿宝石 | 18 | 18 | 36 |
| 5 | 钻石 | 21 | 21 | 42 |
| 6 | 黑曜石 | 24 | 24 | 48 |
| 7 | 下界合金 | 27 | 27 | 54 |

**两段式设计**：弹药格只收**满耐久**的球、转运格只收**用过**的球。
这不只是分类 —— 它是「消耗优先拿旧的」这件事在数据层就成立的前提。

**界面**：右键打开。每行 9 格，上面弹药、下面转运，中间一条加粗分隔线。
**全部用代码画**（背景、槽位框、分隔线都按当前等级实时算位置）——
用固定 PNG 的话得准备七张不同尺寸的图，维护起来太别扭。

**升级链**：皮革 → 铁 → 金 → 绿宝石 → 钻石 → 黑曜石 → 下界合金。
前六级在合成台，**末级走锻造台**（下界合金锭 + 下界合金升级模板）。

**升级不会丢东西**：2~6 级用的是原版的 `crafting_transmute` 配方类型 ——
翻它的字节码确认过，`createWithOriginalComponents()` 会保留输入物品的全部组件，
所以袋子里的球原样带上去，只覆盖等级那一项。

**入库优先级**：捡球、以及空气动力球回收时，**优先塞进身上的收纳袋**
（快捷栏里的袋子优先），塞不下才进普通背包。

**图标**：上 2/3 皮革色、下 1/3 铁色，中间一枚黑色描边、金色中心的矩形扣。

### 待办（下一步）

- 弩装填时**优先从袋子取球**（转运段 → 弹药段）
- 英文语言
- Curios 饰品槽联动（G 键打开、径向菜单）
## [1.2.9] - 2026-10-07

### 修复

- **猪灵捡不起金球、球反而被僵尸抢走**（作者反馈的，作者也猜中了方向）。
  根因在 `onMobTick` 的分流条件：

  ```java
  if (hand.isEmpty()) {      // ← 猪灵天生握着金剑，永远不满足
      tryPickUpBall(mob);
      return;
  }
  ```

  **猪灵永远走不到捡球那段代码**，而僵尸多半空着手，所以球全被它抢走了。
  改成「**手里不是球就能捡**」—— 原版猪灵捡金锭时本来也是直接替换手里物品的
  （金剑换金锭），所以允许替换才符合原版行为。

- **被换下来的手持物不再凭空消失**：掉在脚边。
  （原版猪灵是把原物收进背包，这里简化成掉落 —— 效果等价，实现干净。）

## [1.2.8] - 2026-10-07

### 修复

- **拾取判定去掉了「静止」要求**（作者指定）。现在只要球活着、在 1.5 格内就能捡。

- **拾取判定与寻球扫描解耦**（这是我自己写错的地方）。
  作者早就定好了「1.5 格 / **每刻** / 2%」，而我在 1.2.6 加"主动寻球"时顺手在方法头部
  塞了一句节流 `if (mob.tickCount % 10 != 0) return;` —— **把你指定的每刻判定一并挡掉了**，
  实际概率掉成「每 10 刻 2%」，平均 12.5 秒才捡一颗。日志里怪物贴着球站了很久却一颗没捡起来，
  就是这个原因。现在拾取判定恢复每刻，只有我自己加的那个"决定要不要走过去"保留 10 刻节流。
## [1.2.7] - 2026-10-07

### 修复

- **手动连射被误判成多重射击**（作者反馈的）。日志里计数一路涨到 45 就是铁证：

  ```
  02:37:36.698  兜底识别：同一次发射的第 38 颗 -> 判定为附属弹
  02:37:36.848  兜底识别：同一次发射的第 39 颗 -> 判定为附属弹
  ```

  原因是我把「同一次发射」的窗口设成了 **5 刻**（当时担心原版分刻创建那几颗）。
  而**手动连射大约每 3 刻一发** —— 全落进窗口里，一整个连射被当成同一次发射，
  除第一颗外全被判成附属弹。

  窗口收到 **1 刻（严格同一个游戏刻）**。多重射击那几颗本来就由
  `CrossbowItemMixin` 夹 `performShooting` 的 ThreadLocal 序号精确处理，
  这条路只是兜底 —— **兜底宁可漏判也不该误判**。

- **怪物捡不起球**。`tryPickUpBall` 原先要求球 `isSettled()`，但那个状态很严格
  （速度 &lt; 0.03、脚下有支撑、不在脉冲保护期）。实测日志里 **`settled` 从头到尾
  没变成过 `true`** —— 于是球明明躺在怪物脚边，它却「看不见」。
  现在放宽成「**贴地且速度低**」，足够排除飞在空中的球，又不会漏掉地上的。

### 新增（诊断）

- 怪物扫描到球时打一行：`[ball] <生物> 发现可捡的球：N 颗，最近 X 格（手=空）`
- 猪灵拾起金球并交易时打一行：`[ball] 猪灵拾起金球并完成交易（特殊=...）`
  这两条频率低（前者 10 刻一次且需附近有球，后者只在真发生时），不会刷屏，
  下次再出问题可以直接看日志定位
## [1.2.6] - 2026-10-07

### 修复

- **猪灵捡不起金球**（作者反馈的）。查完的结论是：**功能本身没问题，缺的是「走过去」这一步**。

  日志里有铁证 —— 作者测试时其实成功过一次：

  ```
  [0710月2026 02:29:47.850] wclcw取得了进度[金光闪闪]
  ```

  这条成就只有「猪灵捡起金球并交易」才会解锁，说明拾取 → 特殊交易 → 成就
  整条链路是通的。

  真正的毛病在于：`tryPickUpBall` 要求球**已停稳**且猪灵**恰好站在 1.5 格内**，
  再加 2% 掷骰。而**原版「猪灵看见金锭就跑过去捡」那套 AI 是写死给 `ItemEntity`
  （掉落物实体）的** —— 我们的球是自定义投射物，压根不在它的视野里。
  结果就是只有球恰好砸在它脚边才可能被捡。

  现在给怪物补上缺的那一步：**主动走向 8 格内停稳的球**，走到跟前才掷那 2%。
  扫描每 10 刻一次（不是逐刻），避免每 tick 遍历实体列表。有手的怪都适用。
## [1.2.5] - 2026-10-07

### 清理（作者指定：删掉没用或重复的代码）

用脚本扫了一遍（28 个源文件 + 74 个资源文件），三类问题都清掉了：

**死代码 3 处**
- `BallMobAI.serverSide()` —— 定义了但从未调用
- `BallProjectile.RETURN_TICKET_RADIUS` / `RETURN_TICKET` —— 改用
  `ServerLevel.setChunkForced` 之后遗留的票据常量，已经没用

**未使用的 import 8 条**
- `BallProspecting` 3 条（DataComponents / Mth / Player）
- `BallProjectile` 2 条（DataComponents / EquipmentSlot）
- `BallThrowHandler` / `ProspectingHeatData` / `CrossbowItemMixin` 各 1 条

**高频诊断日志 3 处**（当初为排查穿墙卡顿加的，问题已解决）
- 落定判定日志、耐久变化日志（原来每次扣耐久都刷屏）、回归状态日志（每 10 刻一行）
- **保留**了低频且有长期价值的：附属弹识别、初始化完成、同刻重复扣减的异常记录

### 检查结果（无需改动）

- **重复代码**：扫了全项目，没有真正意义的坏重复。
  `new BallProfile(...)` 出现 11 次是每个球各自的配置（参数都不同），
  `if (level instanceof ServerLevel ...)` 之类是常见模式，都不该合并
- **资源文件**：74 个全部有引用，没有孤儿纹理或孤儿模型
- 仍有 **5 个过时 API 警告**（`builtInRegistryHolder` / `getSoundType`），
  属 26.x API 演进，功能无影响，暂不动
## [1.2.4] - 2026-10-07

### 修复

- **远距离扔出的球不回来 —— 是区块卸载，不是没着陆**。
  作者问「最后三发是没着陆还是卸载了」，读日志就能分辨：

  ```
  02:12:08  来源=反弹 tick=40 rolling=true pos=(149.9, 65.1, 507.7)   ← 球停在 Z≈507
  02:12:13  pos=(79.98, 72.26, 409.82)                                ← 作者已在 Z≈410
  （那几颗球此后再无任何输出）
  ```

  球停在 Z≈507、作者在 Z≈410，**直线距离约 100 格**，早就出了模拟距离。
  **它们不是没着陆，是压根没再被 tick 过** —— 区块一卸载球就冻结，自然等不落定、
  也就不会启动回归。

  **根因是我的加载挂太晚了**：票据原先只在 `homingToOwner()` 里挂，
  也就是「回归已启动」之后 —— 而球真正需要被加载的，恰恰是它停下来
  **等着落定**的那段时间。顺序反了。

  现在带【空气动力球】的球**从落地前（每 tick）就一路挂着**，判据仍是
  `returnToOwner`，普通球不参与、不浪费加载。
## [1.2.2] - 2026-10-07

### 修复

- **回归途中撞上方块卡住 —— 找到真凶了：`Projectile` 的命中链**。

  作者实测后我读了日志，那两行是决定性的：

  ```
  t=20  pos=(56.9, 70.7, 385.0)  实际速度=2.34  所在格实心=true
  t=210 pos=(57.3, 71.3, 384.9)  实际速度=4.00  所在格实心=true
  ```

  **190 刻（9.5 秒）位置只挪了 0.8 格，而速度一直显示 4.0** ——
  开关（`homingBack` / `noPhysics` / `noGravity`）**全都是对的**，速度也对，
  **就是位移不兑现**。也就是有一只「手」每刻把它按回方块表面。

  那只手就是 `hitTargetOrDeflectSelf`：投射物撞到方块时，
  **它在调用 `onHit` 之前**就会把球按到方块表面并把速度改掉。
  我之前只在 `onHit` 里 `return`，拦到的是**第二道工序**，球早在那之前就被按住了 ——
  难怪前面几版怎么调都没用。

  现在覆盖 `hitTargetOrDeflectSelf`，回归期间直接返回 `ProjectileDeflection.NONE`
  （不偏转、什么都不做），让它老老实实一路穿过去。
  穿墙的耐久代价由 `chargeForPhasing` 独立记账，不受影响。
## [1.2.0] - 2026-10-07

### 修复

- **球「卡住不回家」的真正原因 —— 它从来没落定过**。
  读了作者游戏实例的 `logs\latest.log`（**日志我自己读，不用作者去找**），
  里面 `[ball]` 那几十行有一个决定性的规律：**`settled` 从头到尾没有出现过一次 `true`**。

  回归的启动条件正是「落定」，而落定要求严格（速度 < 0.03 格/刻 + 脚下有支撑 + 不在脉冲保护期）。
  球卡进方块边缘、贴着墙打转时，速度常在 0.05~0.08 之间晃，**这个条件永远凑不齐** ——
  于是球既不落定（不启动回归）、也不碎，就那么干卡在原地。

  现在给带【空气动力球】的球加一条**兜底落定**：
  **连续 20 刻（1 秒）速度都低于 0.1 格/刻，就当它停下了，直接起飞回家。**
  阈值比严格静止宽三倍多，并且有 `returnToOwner` 守卫，普通球的落定手感不受影响。

### 记录（从诊断日志里确认无误的两件事）

- **穿墙扣耐久在工作**：日志里 `来源=穿墙` 正常出现，说明回归时确实按穿墙记账
- **多重射击识别在工作**：`[ball] 同一次发射的第 2 颗 -> 判定为多重射击附属弹` 正常输出

### 更正

- **`isAffectedByBlocks` 的误解**（1.1.9 已改注释）：翻 `Vex.isAffectedByBlocks()` 字节码，
  它其实是 `return !isRemoved();` —— 返回 `true`，**恼鬼压根没改过这个方法**。
  我先前断定「它靠这个穿墙」纯属误判，还照着改了两版
## [1.1.8] - 2026-10-07

### 调整

- **回归加速更快**：起始速度 0.35 → **0.6**，每刻加速度 0.045 → **0.09**（翻倍），
  速度上限 2.6 → **4.0** 格/刻

### 变更

- **伤害来源改为投掷者本人**（作者指定：不要挂在球上）。
  原来是 {@code thrown(球, 投掷者)} —— 那是「投射物伤害源」，来源实体仍是那颗球。
  现在按投掷者类型分派：
  - 玩家投的 → `playerAttack(玩家)`
  - 生物投的 → `mobAttack(生物)`
  - 找不到投掷者（已下线）→ 退回 `thrown`，总比没有来源好
  这样**击杀归属、仇恨归属、各类「玩家/生物击杀」判定与成就**才算在正确的对象头上 ——
  比如猪灵记恨的该是扔球的人，而不是那颗球

### 说明（未改动，确认已符合要求）

- **回收的球对作者伤害固定 1 点**：`deliverToOwner` 里用的就是 `AERODYNAMIC_SELF_DAMAGE = 1.0F`，
  与球的伤害值无关（只有伤害为 0 的球才不造成）
- **对路径上其他生物伤害正常**：走 `onHitEntity` 的常规分支，按 `this.damage` 结算
## [1.1.7] - 2026-10-07

### 修复

- **还是会卡方块 —— 这次把恼鬼的 tick 顺序也抄对了**。
  重读了 `Vex.tick()` 的字节码，它的开关是这么压的：

  ```
  2:  putfield noPhysics            ← 父类 tick 之前设一次
  6:  invokespecial Monster.tick()  ← 才是父类 tick
  11: putfield noPhysics            ← 之后再设一次
  16: invokevirtual setNoGravity    ← 重力也是每刻重设
  ```

  **恼鬼在父类 tick 的「前后各压一次」** —— 说明这些开关在父类 tick 过程里会被动到。
  而我的写法**全在事后设**，于是「这一 tick 里跑的物理」用的还是旧值，球照样被方块卡住。
  现在在 `super.tick()` 之前也压一遍，顺序与恼鬼一致。
## [1.1.6] - 2026-10-07

### 变更

- **回归改成「仿恼鬼」的走法**（作者指定的方案，替换掉上一版那个僵硬的实现）。
  上一版为了治穿墙，干脆**绕开物理引擎**手动推位置 —— 结果飞得死板、没有惯性，
  作者一句话点破：不该绕开引擎，而该换成恼鬼那种「对着目标持续加速」的走法。
  现在：
  - **方向** —— 每刻立即对齐目标（锐角转弯，不兜圈子）
  - **速度** —— 在旧速度基础上持续累加（全程加速，越飞越快，上限 2.6）
  - **物理** —— 照常交给 `move()`，惯性和位移都由引擎算
  配合恼鬼三件套（`noPhysics` / `noGravity` / `isAffectedByBlocks` 覆盖），
  就是「一路穿墙 + 朝作者加速冲过来」的效果
## [1.1.5] - 2026-10-07

### 变更（激进方案，作者指定）

- **回归期间绕过物理引擎**：前面三版一直在**引擎内部**和它斗 —— `noPhysics`、`noGravity`、
  `isAffectedByBlocks` 逐个加上去，但引擎里总有别的阻力、推挤、碰撞环节能插一手，修一个漏一个。
  这次釜底抽薪：
  1. **把速度清零** —— 于是这一 tick 的 `move()` 什么也不会移动
  2. **位置由我们自己 `setPos` 推进**
  物理引擎彻底没有插手的机会，穿墙自然「和不存在一样」
- **区块加载改用 `ServerLevel.setChunkForced`**：放弃票据那套分级，
  直接用原版最硬的强制加载。只作用**一个区块**（比票据半径 1 的 3×3 还省，更不会在外面刷怪）。
  回归结束、球被移除时都会 `setChunkForced(false)` —— 否则那一格会永久留在 forcedchunks 里

### 编译修正

- `ChunkPos` 在 26.x 是 record，字段是私有的，坐标要用 `x()` / `z()` 访问
## [1.1.4] - 2026-10-07

### 变更

- **回归转向改成立即转向**（作者指定：要锐角转弯，不要弧线）。
  之前的「保留旧速度 + 叠一点目标方向」是照着忠诚附魔调的手感，但它**拐弯半径大** ——
  球的位置一旦偏了、或者绕行方向变了，就会绕着作者兜圈子，表现就是**满天乱飞**。
  现在每刻直接朝目标方向拍一个速度，直角、锐角都在一瞬间完成。
  连带把 `RETURN_STEER_KEEP` / `RETURN_STEER_GAIN` 两个参数删掉了

### 顺带说明

- 作者反馈的「区块加载后球在原地、等过去时已经满天乱飞」是同一个原因：
  那个「绕圈」现象本来就是平滑转向造成的，换成立即转向后就不会了。
  至于球在区块未加载期间「消失」—— 那是必然的，实体不 tick 期间不渲染；
  区块加载恰恰是为了让它继续 tick，这两件事分开看
## [1.1.3] - 2026-10-07

### 变更

- **区块加载加显式守卫**（作者要求求）：票据只给**带【空气动力球】的球**挂，普通球不加载区块。
  逻辑上本来就是这样（`updateLoadTicket` 在 `homingToOwner` 里，而那里只有 `returnToOwner`
  为真才会走到），但**显式写出 `returnToOwner` 判断**，让这条规矩在代码里一眼可见 ——
  区块加载有实际开销，不能因为将来某次重构就漏给所有球
## [1.1.2] - 2026-10-07

### 修复

- **还是会卡方块**：恼鬼三件套之前只在「起飞那一刻」设一次，中途任何一步把它还原、
  或者别的逻辑碰了这些开关，球就重新被方块卡住。现在改成**回归期间每刻硬维持**
  （`homingBack` 为真时，每 tick 检查并补上 `noPhysics` 与 `noGravity`）——
  作者指定：从开始回归到重新回收为止，全程都必须带着恼鬼特性

- **区块加载没生效**：之前用的是原版的 `TicketType.ENDER_PEARL`，而那个票据是为
  「让末影珍珠本体继续存在」设计的，标志位很可能**只带加载、不带模拟** ——
  区块被读进内存了，但里面不 tick，球照样飞不出去。
  改成自定义票据类型，标志明确写全 **`FLAG_LOADING | FLAG_SIMULATION`**；
  `NO_TIMEOUT` 表示不自动过期，释放由我们自己控制（跨区块换票据、移除时释放），不会泄漏
## [1.1.1] - 2026-10-07

### 修复

- **回归穿墙时还是被减速**（作者给出的思路：给球叠加恼鬼的特性）。翻了 `Vex` 的字节码，
  它能在方块里自由穿行靠的是**三件套**，而我之前**只做了一件**：
  1. `noPhysics = true` —— move() 不做碰撞推挤（早就做了）
  2. **`setNoGravity(true)`** —— 彻底关掉重力（光让 `getDefaultGravity` 返回 0 不够）
  3. **`isAffectedByBlocks()` 覆盖成 false** —— **这才是「一进墙就慢」的真正元凶**：
     方块对这行实体的减速/摩擦仍然照算，光设 noPhysics 挡不住
  回归结束（交付 / 作者不在）时三样一起还原，不会留下一个穿墙飘着的球
## [1.1.0] - 2026-10-07

### 新增

- **回归时加载区块**（作者指定：让球能飞越未加载区域，又不至于在外面刷一堆怪）。
  做法**照抄原版末影珍珠** —— 翻了它的字节码，`ThrownEnderpearl` 里有个
  `private long ticketTimer` 字段，用的正是 `TicketType.ENDER_PEARL` 这套票据机制：
  - 用**同一个** `TicketType.ENDER_PEARL` 加票据，开销与刷怪行为和末影珍珠一致
  - **半径取 1（3×3 区块）**：够球在飞出当前块之前把下一块加载好，
    又不像传送门票据那样一次拉一大片、把外头的怪全刷出来
  - **票据跟着球走**：球每跨一个区块就撤掉旧票据、在新块挂上
  - **移除时释放**（覆盖 `onRemoval`），不会留下「球早没了、区块还挂着」的泄漏

### 调整

- **回归速度上限 1.6 → 2.6 格/刻** —— 作者反馈穿墙时还是太慢

## [1.0.9] - 2026-10-07

### 修复

- **球被打进水里之后无法回收**（两层原因叠出来的）：
  1. 水里的球**被浮力托着一直在动**，速度永远压不到静止阈值以下，
     而回归挂在「落定」之后触发 —— 掉进水里就永远等不到那一步
  2. 上一版为了治「别闪回原位」，我在回归入口加了一道「球在水里就别拉」，
     等于**把回收彻底堵死**
  现在改成：**去掉那道阻挡**，另给水里一个替代的落定条件 ——
  **连着泡够 1 秒就当它落定**，该回家回家。`tickInWater` 一出水就清零，
  所以刚掉进水里那一秒**仍然跟着水流走**，不会被硬拽

## [1.0.8] - 2026-10-07

### 修复

- **附属弹仍不碎 → 改到「第二次静止」之后再判定**（作者指定的实现时机）：
  第一次静止判定那一瞬球往往还悬在地面上方一点点、状态没稳定，检查有可能被别的分支抢先返回掉。
  现在挪到「坐实 5 刻」走完之后 —— 只要它真的停稳，就一定裂
- **回归穿墙被减速**：根因在「平滑转向」—— 它拿上一刻的速度当基准，
  而穿墙时方块阻力会把那个速度压小，于是越穿越慢。现在给速度加**下限兜底**：
  每刻算完转向后若不达本刻目标速度，按当前朝向强行补回去
- **苦力怕也会接球**（作者反馈的，很滑稽）：加了 `hasHands()` 前置判断 ——
  没手的怪不接球、也不捡球。用排除法（苦力怕 / 史莱姆 / 恶魂 / 烈焰人 / 潜影贝），
  因为原版给**每种**生物都留了主手槽，苦力怕的槽位也存在（只是永远空着、不显示），
  从槽位看不出有没有手

## [1.0.7] - 2026-10-07

### 修复

- **回归虚化没实现**：`noPhysics` 只让 `move()` 不再做碰撞推挤，
  **但投射物自己的射线检测完全不受它影响**，照样命中方块并回落到 `onHit` ——
  于是球回归时仍会撞墙、被弹开甚至撞碎。现在在 `onHit` 开头直接返回，
  回归期间不结算任何碰撞（穿墙的耐久代价由 `chargeForPhasing` 独立记账，不受影响）
- **附属弹兜底识别的窗口放宽**：从「同一游戏刻」改成「同一射手 5 刻内」——
  原版那几颗之间很可能隔着刻，同刻计数永远只看到一颗
## [1.0.6] - 2026-10-07

### 修复（附属弹识别，第四次尝试）

- **反推出的根因**：作者确认「不碎」是在干净环境测的，那就能倒推 ——
  球既然走到了落定，就**必然经过静止判定**，而判定里第一件事就是查 `multishotSide`。
  它一直是 false，说明 `CrossbowItemMixin` 夹 `performShooting` 的那两个注入**根本没生效**
  （`require = 0` 会静默跳过，所以既没报错也没日志）。

- **新增兜底识别路径**（完全不碰 Mixin）：在 `EntityJoinLevelEvent` 里，球加入世界时
  数一下「**这一 tick、这个射手已经投出几颗**」，第 2 颗起标记为附属弹。
  记录表用**强引用 HashMap**（上一版在这上面栽过：弱引用 key 会被 GC 无声清掉）。
  两条路径任一认出即算，主路径失效也还有这条兜住。

- **新增落定诊断日志**：球每次走到落定判定时打一行
  `[ball] 落定判定: multishotSide=X returnToOwner=Y toughness=Z`。

### 怎么用日志定位（重要）

测的时候出了状况，翻 `logs/latest.log` 搜 `[ball]`：

- 只有 `兜底识别：同刻第 N 颗` → 认出来了，但碎的逻辑没跑，我去查落定那一段
- 有 `落定判定: multishotSide=false` → 两条路都没认出，我换成「从装填组件数弹药数量」的判据
- 一条 `[ball]` 都没有 → 球压根没走到静止判定（速度或支撑条件不满足），换判据条件
## [1.0.5] - 2026-10-07

### 新增

- **回归期间「虚化」**（作者指定）：球在回家路上开启 `noPhysics`，**不再参与方块碰撞** ——
  之前太容易一头扎进方块里被卡住甚至撞碎，现在直接穿过去。
  代价照旧：穿墙仍按次数扣耐久，所以不是白穿。
  回归结束（交付 / 作者不在 / 进水）时会把虚化和记账状态一起清掉

### 变更

- **穿墙耐久改成按「实心段」计数**（作者给出的算法）：
  - 一堵 1 格厚的实心墙 → **扣 1 点**
  - 一堵 3 格厚、连成一片的实心墙 → 全程都在实心里 → **仍然只扣 1 点**
  - 3 格厚但中间夹着空气（实-空-实）→ 空气把它分成两段 → **扣 2 点**
  - 判据是「**从空气跨进实心**」那一下；另外路径沿这一 tick 的位移<b>采样</b>检测，
    因为回归时球一格/刻能飞 1.6 格，只看落点会把整堵墙漏过去

### 排查提示

- 上一轮「附属弹还是不碎」的结论**可能是旧版测出来的**：当时实例里 5 个版本共存
  （1.0.0~1.0.4），加载哪一份并不确定。现在实例已经干净（只剩一个 jar），
  这版（1.0.5）的识别逻辑用 ThreadLocal 夹住 `performShooting` 的生命周期，
  值得在干净环境里重新验一次
- 识别日志：`logs/latest.log` 搜 `[ball]`，能看到
  `[ball] 同一次发射的第 N 颗 -> 判定为多重射击附属弹`
## [1.0.4] - 2026-10-07

### 变更

- **附属弹识别换了第三种思路**：前两版都不行（Mixin 读 index 会静默失败、
  同刻计数的 `WeakHashMap` 被 GC 清掉）。这次改用 **Mixin 夹住 `performShooting`
  的生命周期**：进方法把序号置零、出方法清掉，区间内的第 1 颗是主弹药、之后的是复制品。
  状态存在 `ThreadLocal` 里，**生命周期由两个注入点保证**，不再依赖任何会被回收的东西。
  拿不到序号时一律当作主弹药 —— 退化了也不会崩
- **回归改成平滑转向（流畅度）**：之前每刻直接 `setDeltaMovement(方向 × 速度)`，
  球的朝向每刻硬切，飞起来一顿一顿。现在改成「**保留大部分旧速度 + 叠一点目标方向**」，
  球会画着弧线自然追上作者 —— 原版忠诚附魔就是这个手感
- **路线不再逐刻重算**：每隔 5 刻定一次方向。之前逐刻重算，贴着障碍边缘时会左右横跳，
  也是一卡一卡的来源之一，顺带省掉大量射线检测

### 修复

- **打到水里不再被硬拽回去**（作者指定）：球在水里时不启动回归，跟着水流漂是合理的。
  等它漂出水面或被冲到岸边，回归会自然接上 —— 之前硬拉会让球在水里反复抖
## [1.0.3] - 2026-10-07

### 修复

- **附属弹不碎的真正原因：我自己写的 `WeakHashMap`**。上一版把「同刻计数」的记录表
  写成了 `WeakHashMap<UUID, ShotStamp>` —— 而 `shooter.getUUID()` 每次返回的是**新对象**，
  方法一结束就没人引用它，**弱引用 key 会被 GC 回收、整条记录凭空消失**。
  于是「同一刻的第二发」时灵时不灵，附属弹基本认不出来。
  改成强引用的 `HashMap`，过期条目手动清理（超过 256 条时清掉非当前刻的）
- **回归全程无视重力**（作者补充）：判定从 `homingBack` 放宽成
  「**只要已经起飞过就一直算回归状态**」（`homingTicks > 0`）——
  哪怕中途拿不到作者（下线、切维度），也不会突然被重力拽下去

### 诊断

- 在 `BallAmmo.isSideProjectile` 里加了一条日志：认到附属弹时会打
  `[ball] 同刻第 N 发 -> 判定为多重射击附属弹`。作者测的时候如果附属弹还有问题，
  翻 `logs/latest.log` 搜 `[ball]` 就能确认识别有没有生效
## [1.0.2] - 2026-10-07

### 修复

- **【空气动力球】回归只弹一下就停**（根因，是个结构性问题）：回归逻辑原本挂在
  「静止态」那个分支里，可它自己又会把球拉出静止态（`setSettled(false)` 才能起飞）——
  于是球只飞一 tick 就掉回普通物理、落地、再判定静止、再飞一 tick……
  **现在回归独立成一段**，只要在回家路上就每刻接管，不再依赖静止态
- **多重射击的附属弹不碎、只是停下**：原先靠 Mixin 读 `shootProjectile` 的 `index` 参数
  来认附属弹，而那条注入带 `require = 0` —— **匹配失败会静默跳过**，出了事看不到任何报错。
  现在改成在 `BallAmmo` 里按「**同一刻、同一射手创建的第一颗是主弹药，之后的是复制品**」判断，
  逻辑集中在自己代码里

### 变更

- **回归逻辑按作者要求求重写**（观感参考忠诚附魔）：
  - **先找无任何障碍的路线**：沿途按 0.5 格采样检测方块，直线通就直飞
  - **绕行**：直线被挡就**往作者上方逐格试探**（最多 8 格），找一个能直通的抬头点绕过去
  - **加速飞回**：起步 0.35 格/刻，每刻 +0.045，上限 1.6 格/刻
  - **实在绕不过才穿墙**：每**新进入一格**方块扣 1 点耐久 —— 按格记账而不是按刻，
    否则在方块里待三刻就被扣三次，耐久瞬间见底，「尽量保留耐久」也就无从谈起
## [1.0.1] - 2026-10-07

### 修复

- **多重射击的附属弹碎裂时掉东西**：附属弹现在**碎裂无掉落**（作者指定）。
  主弹药的掉落不受影响
- **附属弹被【空气动力球】回收**：打附属弹标记的时候会**一并清掉回归标记** ——
  作者指定附属弹不享受空气动力球
- **空气动力球回家时进不了背包、只在作者身边弹**（根因）：球飞回来会**先撞在作者身上**，
  撞到实体就走 `onHitEntity` 结算伤害并把球弹开，于是它永远走不到「静止」那一步，
  也就永远触发不了交付。现在在 `onHitEntity` 里加了判断：**回家途中撞到的如果是作者，
  那这一下就是「到家」**，直接交付进背包，不再结算伤害、不再弹开

## [1.0.0] - 2026-10-06

### 新增

- **26.2 版本线建立**：从 26.3 的 1.38.6 完整移植，功能一致
  - 八个球：木球、圆石球、铁球、空心铁球、金球、雪球_碎石、雪球_铁粒、雪球_金粒
  - 底层词条体系：坚固 / 弹性 / 蓄力 / 重量 / 初速度 / 感应 / 融化 / 磁吸 / 变形 / 点金 / 实体尺寸
  - 弩弹药全套：球当弹药、拉满显示对应弹药的模型、多重射击与穿透、上膛优先扣最旧的那颗
  - 三个附魔：强弩、轻盈、极速、空气动力球
  - 猪灵全套：金球不结仇、被吸引、被捡起、特殊交易、金光闪闪成就
  - 怪物 AI：捡球、接球、蓄力投掷、掠夺者弩弹药
  - 点金（雪球_金粒把石头点成矿）、磁吸（空心铁球拽金属）、探寻（雪球_铁粒追踪矿物）
