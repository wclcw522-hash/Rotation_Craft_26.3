package com.mcmodworkspace.rotationcraft.entity;

import com.mcmodworkspace.rotationcraft.BallBehavior;
import com.mcmodworkspace.rotationcraft.BallClusterItem;
import com.mcmodworkspace.rotationcraft.BallExtraTraits;
import com.mcmodworkspace.rotationcraft.BallItem;
import com.mcmodworkspace.rotationcraft.BallMagic;
import com.mcmodworkspace.rotationcraft.BallPouchHelper;
import com.mcmodworkspace.rotationcraft.MagneticBraceletItem;
import com.mcmodworkspace.rotationcraft.Config;
import com.mcmodworkspace.rotationcraft.ModAdvancements;
import com.mcmodworkspace.rotationcraft.ModEnchantments;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * <b>【回归】飞回与交付</b>（作者 2026-12-20 从 {@link BallPhysicsCore} 抽出，纯搬家）。
 *
 * <p>三段：</p>
 * <ol>
 *   <li>{@link #homingToOwner} / {@link #homingToOwner0} —— 主流程（10 刻落地缓冲、穿墙蓄力、超时放弃）；</li>
 *   <li>{@link #chooseReturnDirection} / {@link #isPathClear} —— 挑一条尽量不撞墙的回家路线；</li>
 *   <li>{@link #deliverToOwner} —— 交付（滋养 / 回收自伤 / 成就 / 球堆封壳 / 袋子）。</li>
 * </ol>
 *
 * <h2>⚠️ 虚调用多态必须保住</h2>
 * <p>{@code homingToOwner0} 里那句「到家了」调的是
 * {@code ball.deliverToOwner(level, living)} —— <b>必须是实例调用</b>，
 * 因为 {@link FlailHeadEntity} 覆写了它（它有自己的回家动画）。写成静态调用会绕过覆写、
 * 把流星锤的交付流程整个丢掉。</p>
 *
 * <p>同理 {@code homingToOwner} 的缓存复用逻辑也走实例（{@code homingCachedTick} 是实体状态）。</p>
 */
public final class BallReturnHelper {

    private BallReturnHelper() {
    }

    /**
     * 回归主入口 —— 同一 tick 内复用上次结果。
     *
     * @return true 表示这一 tick 已经由回归逻辑接管，常规的静止处理应当让路
     */
public static void deliverHeavyBall(BallPhysicsCore ball, ServerLevel level, net.minecraft.world.entity.LivingEntity living) {
    ball.deliverToOwner(level, living);
}

    static boolean homingToOwner(BallPhysicsCore ball) {
        // 同一 tick 内复用上次结果
        if (ball.homingCachedTick == ball.tickCount) {
            return ball.homingCachedResult;
        }
        ball.homingCachedTick = ball.tickCount;
        ball.homingCachedResult = ball.homingToOwner0();
        return ball.homingCachedResult;
    }

    static boolean homingToOwner0(BallPhysicsCore ball) {
        // 【多重射击的附属弹】—— **永远不真的回家**。
        //
        // returnToOwner 对它是 true（见 ballTickPre），但那只是为了拿到回收体系的兜底：
        // 区块票据、卡住兜底、水里替代落定。它自己的归宿是**落定即碎**（见 burst 那两处调用）。
        //
        // 放在本方法最开头，是因为前面那条【智慧】判据允许「还在锁目标时不回家」，
        // 而附属弹压根不该走到那一步 —— 它没有「还在追目标」这种豁免。
        if (ball.multishotSide) {
            return false;
        }
        // 【智慧x】次数未耗尽时**不启动回归** —— 它还在追目标，不该被拽回主人身边。
        // 次数用完（wisdomUsesLeft == 0）或**空追太久**才解除这条限制，正常掉落并可被回收。
        // （作者 2026-10-09 指定）
        //
        // ⚠️ 判定必须放在**这里**而不是 isReturning()：本方法才是「开始回家」的入口，
        //    它自己不检查 returnToOwner（由调用方检查），所以只有在这里拦才有效。
        //
        // ⚠️⚠️ 拦的判据是「**最近还在锁目标**」，而**不是**去动剩余次数。
        //
        //     0.4.0.3 那版为了解决「没反弹就不回收」，在这里把
        //     `wisdomUsesLeft` **直接清零** —— 结果球只要空追 5 秒就
        //     **永久失去追踪能力**，之后再出现目标也不变向了。
        //     现象正是作者 2026-10-11 报的「**第一次锁定之后不会变向**」。
        //
        //     **次数是【智慧】的本体，任何时候都不能动它。**
        //
        //     正确判据（四条都要满足才拦）：
        //       1. 没在回家的路上（`homingBack`）—— 一旦起飞就得一口气飞完，
        //          否则下面 `setSettled(false)` 会让「停稳」这条立刻失效、来回震荡；
        //       2. 还剩次数（`wisdomStillTracking()`）；
        //       3. 没停稳 —— 停在地上根本不可能再锁目标；
        //       4. **最近还在锁目标**（`wisdomNoTargetTicks < WISDOM_GIVEUP_TICKS`）——
        //          空追 5 秒都锁不到，说明这一轮没戏了，放它回家。
        if (!ball.homingBack
                && BallWisdomHelper.stillTracking(ball)
                && !ball.isSettled()
                && ball.wisdomNoTargetTicks < Config.wisdomGiveUpTicks()) {
            return false;
        }

        Entity owner = ball.getOwner();
        if (!(owner instanceof LivingEntity living)
                || !living.isAlive()
                || living.level() != ball.level()) {
            if (ball.level() instanceof ServerLevel releaseLevel) {
                ball.releaseLoadTicket(releaseLevel);
            }
            return false; // 主人已不在（下线 / 换维度 / 已死），那就老实留在地上
        }

        // 挂区块票据 —— 但<b>只有带【空气动力球】的球才需要</b>（作者指定）。
        //
        // 注意：真正的挂载点已经在 tick() 里（从落地前就挂上），这里这一处算是冗余保险，
        // 留着是因为回归路径上多一道检查没坏处。
        if (ball.returnToOwner && ball.level() instanceof ServerLevel ticketLevel) {
            ball.updateLoadTicket(ticketLevel);
        }

        Vec3 target = living.getEyePosition();
        Vec3 toOwner = target.subtract(ball.position());
        boolean arrived = toOwner.length() <= BallPhysicsCore.RETURN_ARRIVE_DISTANCE
                || living.getBoundingBox().inflate(0.85D).contains(ball.position());
        if (arrived) {
            if (ball.level() instanceof ServerLevel serverLevel) {
                // ⚠️ 必须走实例调用 —— FlailHeadEntity 覆写了 deliverToOwner
                // ⚠️ 球本来就离主人极近、第 1 刻直接进门交付 —— 那时还没走到扣费循环，
                //    这里补扣首点，严格保证「每球每次吸引至少消耗 1 点」（作者 2026-12-15）。
                if (ball.returnSpeedBonus > 0.0D && ball.braceletPassiveDrainTicks == 0) {
                    MagneticBraceletItem.damageWornBracelet(serverLevel, living, 1);
                }
                ball.deliverToOwner(serverLevel, living);
            }
            return true;
        }

        // ===== 落地后先等 0.5 秒（10 刻）再起飞（作者 2026-11-02）=====
        //
        // 作者原话：「为回归功能在落地后添加 0.5s 的等待时间，不要立即回归。」
        //
        // 为什么需要：球一落定就被拽走，玩家根本看不到它停下来的样子，
        // 视觉上像是「掉了就消失」；而且刚落地那几刻位置还在微调（settleDrop 的坐实、
        // 与地面的浮点贴面修正），立刻起飞会把那些微调一起带进飞行轨迹。
        //
        // 计时用 `homingDelayTicks`：`homingBack` 还是 false 时累加，
        // 满了才真正置 `homingBack = true`。改成 false 的那一条路径
        // （`tickHomingReturn` 放弃回归 / 主人不在）会把计数一并清零，
        // 下次落定重新等 —— 见那个方法。
        if (!ball.homingBack && ball.homingTicks == 0) {
            // 【尖啸】的隐藏效果（作者 2026-11-18）：尖啸已经打完（`shriekDone`）
            // ⇒ 这条路直接失效，落地后不再等这 0.5 秒。
            // 没触发尖啸时 `shriekDone` 恒为 false，其余球种一个字节都不变。
            if (!ball.shriekDone && ++ball.homingDelayTicks < BallPhysicsCore.HOMING_DELAY_TICKS) {
                return false;   // 还在等，本刻不起飞（也不碰 speed / noPhysics）
            }
            ball.homingDelayTicks = 0;
        }

        if (ball.profile().hasHeavy()) {
            ball.markHeavyLandedIfNeeded();
            boolean isTurn = com.mcmodworkspace.rotationcraft.BallTrampleHelper
                    .isActiveOrUnclaimedHeavyWinner(living.getUUID(), ball.getUUID());
            if (isTurn) {
                ball.homingTicks++;
                if (ball.returnSpeedBonus > 0.0D && !(ball instanceof FlailHeadEntity)
                        && ball.level() instanceof ServerLevel braceLevel) {
                    int drainTick = ++ball.braceletPassiveDrainTicks;
                    if (MagneticBraceletItem.shouldDrainDurabilityAtTick(drainTick)) {
                        boolean worn = MagneticBraceletItem.damageWornBracelet(braceLevel, living, 1);
                        if (!worn) {
                            ball.returnSpeedBonus = 0.0D;
                            ball.braceletPassiveDrainTicks = 0;
                            if (ball.baseReturnSpeed <= 0.0D) {
                                ball.returnToOwner = false;
                                ball.homingBack = false;
                                ball.noPhysics = false;
                                ball.setNoGravity(false);
                                if (ball.level() instanceof ServerLevel releaseLevel) {
                                    ball.releaseLoadTicket(releaseLevel);
                                }
                                com.mcmodworkspace.rotationcraft.BallTrampleHelper
                                        .releaseHeavyPullWinner(living.getUUID(), ball.getUUID());
                                return false;
                            }
                        }
                    }
                }
                int giveUpLimit = ball.returnGiveUpLimit();
                if (ball.homingTicks > giveUpLimit) {
                    ball.returnToOwner = false;
                    ball.baseReturnSpeed = 0.0D;
                    ball.returnSpeedBonus = 0.0D;
                    if (ball.level() instanceof ServerLevel releaseLevel) {
                        ball.releaseLoadTicket(releaseLevel);
                    }
                    ball.homingTicks = 0;
                    com.mcmodworkspace.rotationcraft.BallTrampleHelper
                            .releaseHeavyPullWinner(living.getUUID(), ball.getUUID());
                    return false;
                }
            }
            double returnScale = ball.effectiveReturnSpeed();
            if (returnScale <= 0.0D) {
                return false;
            }
            double nextSpeed = Math.min(BallPhysicsCore.RETURN_MAX_SPEED,
                    BallPhysicsCore.RETURN_BASE_SPEED + ball.homingTicks * BallPhysicsCore.RETURN_ACCEL) * returnScale;
            com.mcmodworkspace.rotationcraft.BallTrampleHelper.submitHeavyPullRequest(
                    living, ball.getUUID(), ball.position(), nextSpeed,
                    ball.getHeavyLandOrder(),
                    com.mcmodworkspace.rotationcraft.BallTrampleHelper.PRIORITY_BALL);
            return false;
        }
        ball.homingBack = true;
        ball.setSettled(false);

        // 回归期间照抄「恼鬼三件套」（作者给出的思路）：
        //   1. noPhysics           —— 穿过方块不做碰撞推挤
        //   2. setNoGravity(true)  —— 悬空飞行、不吃重力
        //   3. isAffectedByBlocks  —— 见下面的覆盖，这是「穿墙被减速」的元凶
        // 配合上面的「朝目标加速」就是恼鬼那套飞行方式。
        // 代价照旧按穿墙次数扣耐久（见 chargeForPhasing），所以不是白穿。
        ball.noPhysics = true;
        ball.setNoGravity(true);
        ball.homingTicks++;

        // 方向不必每刻重算：贴着障碍物边缘时逐刻重算会左右横跳，
        // 表现就是球在空中一抖一抖。隔几刻定一次就够，也省掉大部分射线检测
        if (ball.returnDirection == null || ball.homingTicks % BallPhysicsCore.RETURN_RETARGET_INTERVAL == 0) {
            ball.returnDirection = chooseReturnDirection(ball, living, toOwner);
        }

        // <b>回归速度：只由「基础速度 + 已飞刻数 × 加速度」决定</b>
        //
        // ⚠️⚠️ **绝不能拿 currentSpeed 来算**（作者 2026-11-01：
        // 「回归速度不应该被重量影响吧」）。
        //
        //   原来这里是 `Math.min(RETURN_MAX_SPEED, currentSpeed + RETURN_ACCEL)` ——
        //   用的是球**当前**的速度，而当前速度受**重量**影响：
        //   `withWeight(0)` 的球（回响球）会按重量把初速度抬到远高于 4.0
        //   （`BASE_LAUNCH_SPEED - (0 - 4)`），于是回归的第一刻就被 4.0 的上限压回去，
        //   表现就是「潮汐流星锤好了、回响流星锤没好」。
        //
        //   而 `RETURN_BASE_SPEED` 这个常量在旧代码里算出来了却**没用上**（死值），
        //   它本来就是为这件事准备的：回归是一段**独立的运动**，与球原本多重、
        //   飞得多快、甚至撞没撞墙都无关 —— 从 RETURN_BASE_SPEED 起，每刻加
        //   RETURN_ACCEL，封顶 RETURN_MAX_SPEED。任何球种一律相同。
        //
        //   重量的影响只保留在「掉落 / 投掷弹道」那些真正该看重量的地方。
        // ⚠️ 作者 2026-12-07：起步速度、加速度、速度上限**整体**按 effectiveReturnSpeed 等比缩放。
        //    所以 0.25 倍就是标准速度的 1/4（磁引手环给不回归的球），
        //    1.25 倍就是比标准更快（附魔/忠诚 + 手环）。
        // ===== 磁引手环被动吸引扣耐久（作者 2026-12-15）=====
        // 手环单独就能让不回归的球飘回来（returnSpeedBonus > 0）—— 那份不白给，按节奏扣耐久。
        // ⚠️ 排除 FlailHeadEntity：锤头有自己的绳子回归，不吃手环这份加成。
        if (ball.returnSpeedBonus > 0.0D && !(ball instanceof FlailHeadEntity)
                && ball.level() instanceof ServerLevel braceLevel) {
            int drainTick = ++ball.braceletPassiveDrainTicks;
            if (MagneticBraceletItem.shouldDrainDurabilityAtTick(drainTick)) {
                boolean worn = MagneticBraceletItem.damageWornBracelet(braceLevel, living, 1);
                if (!worn) {
                    // 手环没了（玩家摘下 / 耐久刚到 0 碎了）—— 收回这份加成
                    ball.returnSpeedBonus = 0.0D;
                    ball.braceletPassiveDrainTicks = 0;
                    if (ball.baseReturnSpeed <= 0.0D) {
                        // 球本来就不带【忠诚】/【空气动力球】⇒ 失去唯一回归来源，停手让它自然落地
                        ball.returnToOwner = false;
                        ball.homingBack = false;
                        ball.noPhysics = false;
                        ball.setNoGravity(false);
                        if (ball.level() instanceof ServerLevel releaseLevel) {
                            ball.releaseLoadTicket(releaseLevel);
                        }
                        return false;
                    }
                    // 带【忠诚】/【空气动力球】的球继续按 baseReturnSpeed 飞回（不 return）
                }
            }
        }

        double returnScale = ball.effectiveReturnSpeed();
        if (returnScale <= 0.0D) {
            return false;   // 没有回归速度就不该走到这里（兜底，防御性）
        }
        // 【慢速超时放宽】（作者 2026-12-07）：0.25 倍速回归比标准慢 4 倍，
        // 远距离时要飞很久。若沿用固定的 600 刻兜底，会「飞到一半被判超时放弃」。
        // 所以按 1/scale 等比放宽；scale >= 1 时维持原上限（快球不需要放宽）。
        int giveUpLimit = ball.returnGiveUpLimit();
        if (ball.homingTicks > giveUpLimit) {
            // 飞太久还没到 —— 放弃回归，交回普通的落定/破碎流程，别让它永远悬在空中
            ball.returnToOwner = false;
            ball.baseReturnSpeed = 0.0D;
            ball.returnSpeedBonus = 0.0D;
            if (ball.level() instanceof ServerLevel releaseLevel) {
                ball.releaseLoadTicket(releaseLevel);
            }
            // 同时把计时清零（作者 2026-12-07 修）—— 不清的话下一个 tick 进来 homingTicks
            // 仍是超限值，会立刻再次「放弃」，表现为每 10 刻抽搐一次。
            ball.homingTicks = 0;
            return false;
        }
        double nextSpeed = Math.min(BallPhysicsCore.RETURN_MAX_SPEED,
                BallPhysicsCore.RETURN_BASE_SPEED + ball.homingTicks * BallPhysicsCore.RETURN_ACCEL) * returnScale;
        ball.setDeltaMovement(ball.returnDirection.scale(nextSpeed));

        // 已经在方块里 = 正在穿墙，按「每穿一个新方块扣一点耐久」记账
        chargeForPhasing(ball);
        return true;
    }

    /**
     * 挑一条尽量不撞墙的回家方向（作者指定：<b>先找无任何障碍的路线，找不到才穿墙</b>）。
     *
     * <p>三步：</p>
     * <ol>
     *   <li>直线通 → 直接朝主人飞</li>
     *   <li>直线被挡 → 往主人上方逐格试探，找一个「球能直通」的抬头点绕过去
     *       （很贴近忠诚附魔那种「从上方绕回来」的观感）</li>
     *   <li>怎么绕都不通 → 硬飞，交给 {@link #chargeForPhasing} 按穿墙次数扣耐久</li>
     * </ol>
     */
    static Vec3 chooseReturnDirection(BallPhysicsCore ball, LivingEntity owner, Vec3 toOwner) {
        Vec3 eyeTarget = owner.getEyePosition();

        if (isPathClear(ball, ball.position(), eyeTarget)) {
            return toOwner.normalize();
        }

        for (int up = 1; up <= BallPhysicsCore.RETURN_CLIMB_STEPS; up++) {
            Vec3 lifted = eyeTarget.add(0.0D, up, 0.0D);
            if (isPathClear(ball, ball.position(), lifted)) {
                return lifted.subtract(ball.position()).normalize();
            }
        }

        return toOwner.normalize();
    }

    /**
     * 两点之间有没有方块挡着。沿直线按 {@code PATH_SAMPLE_STEP} 格采样，
     * 任一点落在有碰撞体积的方块里就算「不通」。
     */
    static boolean isPathClear(BallPhysicsCore ball, Vec3 from, Vec3 to) {
        if (!(ball.level() instanceof ServerLevel level)) {
            return true; // 客户端不参与判定
        }
        Vec3 delta = to.subtract(from);
        double length = delta.length();
        // 超过 64 格（例如玩家远距离传送）不再沿途同步采样未加载区块，防止触发 Watchdog 卡死
        if (length > 64.0D) {
            return false;
        }
        int steps = Math.max(2, (int) Math.ceil(length / BallPhysicsCore.PATH_SAMPLE_STEP));
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();

        for (int i = 1; i < steps; i++) {
            Vec3 point = from.add(delta.scale((double) i / steps));
            cursor.set(point.x, point.y, point.z);
            if (!level.isLoaded(cursor)) {
                return false;
            }
            if (!level.getBlockState(cursor).getCollisionShape(level, cursor).isEmpty()) {
                return false;
            }
        }
        return true;
    }

    /**
     * 穿墙记账 —— 作者指定：<b>每次穿墙消耗一点耐久</b>。
     *
     * <h2>「一次」怎么算</h2>
     * 按<b>连续实心段</b>计，不是按方块格数：
     * <ul>
     *   <li>一堵 1 格厚的实心墙 → 进入实心一次 → <b>扣 1 点</b></li>
     *   <li>一堵 3 格厚、连成一片的实心墙 → 全程都在实心里 → 仍然<b>只扣 1 点</b></li>
     *   <li>3 格厚但中间有空气夹层（实-空-实）→ 空气把它分成两段 → <b>扣 2 点</b></li>
     * </ul>
     * 所以判据是「从空气跨进实心」的那一下。
     *
     * <p>另外路径要<b>采样</b>：球回归时速度上限 {@code RETURN_MAX_SPEED}（4.0 格/刻），
     * 只看落点会把整堵墙漏过去。</p>
     */
    static void chargeForPhasing(BallPhysicsCore ball) {
        if (!(ball.level() instanceof ServerLevel level)) {
            return;
        }
        Vec3 from = new Vec3(ball.xo, ball.yo, ball.zo);
        Vec3 delta = ball.position().subtract(from);
        int steps = Math.max(1, (int) Math.ceil(delta.length() / BallPhysicsCore.PATH_SAMPLE_STEP));

        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int i = 1; i <= steps; i++) {
            Vec3 point = from.add(delta.scale((double) i / steps));
            cursor.set(point.x, point.y, point.z);
            if (!level.isLoaded(cursor)) {
                continue;
            }
            boolean solid = !level.getBlockState(cursor).getCollisionShape(level, cursor).isEmpty();

            // 只在「空气 → 实心」这一下记账，所以连成一片的厚墙只算一次
            if (solid && !ball.wasInsideBlock) {
                ball.consumeDurability("穿墙");
            }
            ball.wasInsideBlock = solid;
        }
    }

    /**
     * 回到主人身边：先结算那一下伤害，再把球放进发射者的背包。
     */
    static void deliverToOwner(BallPhysicsCore ball, ServerLevel level, LivingEntity owner) {
        if (ball == null || com.mcmodworkspace.rotationcraft.TimeInvertManager.isActiveInvertBall(ball.getUUID())) {
            return;
        }
        if (owner != null) {
            com.mcmodworkspace.rotationcraft.BallTrampleHelper.releaseHeavyPullWinner(owner.getUUID(), ball.getUUID());
        }
        // 【魔法】（青金石球）—— <b>回收成功</b>时对主人施加随机正面效果；
        // 另有 0.1% 概率改判成大奖（60 秒【不灭】+ 不死图腾的音效与粒子）。
        //
        // 作者 2026-10-10 规格：正面效果的池子里**不含本模组的效果**
        // （【不灭】是 0.1% 大奖的专属奖励，不该被随机抽到）。排除逻辑在 BallMagic 里。
        //
        // 放在方法最开头 —— 这里是「球已经飞回主人身上」的那一刻，
        // 也就是作者说的「回收成功」。
        if (ball.profile().hasFlag(BallBehavior.BallProfile.FLAG_MAGIC)) {
            // 【魔法】回收本趟是否生效 —— 由 rollTraitsOnce() 在第一个 tick 掷定
            if (ball.traitFired(BallPhysicsCore.TRAIT_MAGIC_RECOVER)) {
                BallMagic.applyToOwner(level, owner);
            }
        }

        // ===== 【滋养】（组合类特性词条，作者 2026-10-15）=====
        //
        // 作者规格：「回收成功、受到伤害判定的瞬间，对主人施加瞬间治疗 I（即时回复 4 点 / 2 颗心）」。
        // 这里就是那一刻。
        //
        // ⚠️ 它是**组合类**：完整球上携带但**不生效** —— 生效判据是「这球是不是组合球」，
        //    由 BallExtraTraits.nurture 内部判；概率取 profile 的 nurture
        //    （完整球 1.0 = 携带但不生效、四分之一球 0.25、四份合起来 1.0）。
        BallExtraTraits.nurture(owner, ball.getItem(), ball.profile().nurture());

        // 作者指定：回归时对主人造成 1 滴血的物理伤害；
        // 本来就没伤害的球（伤害为 0）不造成
        if (ball.getDamage() > 0.0F) {
            // ⚠️ 这一下**不能**用 damageFromOwner()（那是打受害者用的 playerAttack / mobAttack）。
            //    playerAttack 的来源实体就是主人自己，dealDefaultKnockback 算出来的方向是 (0,0)，
            //    但 knockback() 会用随机方向补一个 0.4 的推力、并把水平速度减半 —— 疾跑就是这么断的。
            //    这里改用专属伤害类型，它在 no_knockback 标签里，整段击退会被原版跳过。
            boolean hurt = owner.hurtServer(level, ModEnchantments.returnDamage(level, owner),
                    Config.enchAerodynamicSelfDamage());

            // ===== 这一对成就共用同一个判定点：**回收受伤的那一刻**（作者指定）=====
            if (hurt && owner instanceof Player victim) {
                // 「它怎么回来的？」：用附魔了空气动力球的弩打出、又被它回来砸到
                ModAdvancements.award(victim, ModAdvancements.AERODYNAMIC_RETURN);
                // 「自刎归天！」（传奇）：被自己回收的球**砸死**。
                // 放在这里而不是查死亡事件，是因为「是不是这一下打死的」
                // 在受伤返回之后就能立刻判断，不必再去比对伤害来源。
                if (!victim.isAlive()) {
                    ModAdvancements.award(victim, ModAdvancements.KILLED_BY_OWN_BALL);
                }
            }
        }

        if (ball.ensureMinimumThrowDurabilityCost()) {
            return;
        }
        ItemStack stack = ball.getItem().copy();
        BallItem.stripIntangible(stack);
        BallItem.applyToughness(stack, ball.getToughness());



        // ===== 【球堆】交付前**默认套成球堆**（作者 2026-10-15 纠正的方向）=====
        //
        // ⚠️⚠️ 这里必须排在**交付之前** —— 我原先写的是「袋子优先、袋子收不下才套壳」，
        //    结果带着袋子时袋子永远收得下、套壳那段永远不执行，**球堆成了死代码**
        //    （作者原话：「球堆这个机制就没用」）。
        //
        //    作者要的是「回收时**默认**变成球堆」—— 套壳在前，之后不管进袋子还是进背包，
        //    玩家拿到的都是「一格装一堆」。
        //
        //    满耐久的球会被 clusterize 原样返回（它们本来就能叠成一堆，不需要壳）。
        stack = BallClusterItem.clusterize(stack);

        boolean diagIsShell = BallClusterItem.isCluster(stack);

        // 作者指定的回收顺序：袋子的中转槽 → 背包最前 → 快捷栏最前 → 掉成掉落物。
        // （用附魔回收时玩家多半没空手接，所以和主动拾取的顺序是反的）
        //
        BallPouchHelper.Delivery delivery = BallPouchHelper.Delivery.NOWHERE;
        if (owner instanceof Player player) {
            delivery = BallPouchHelper.deliverReturned(player, stack);
        }

        boolean stored = delivery != BallPouchHelper.Delivery.NOWHERE;
        if (!stored) {
            ball.spawnAtLocation(level, stack, 0.1F);
        }
        ball.discard();
    }
    // ============================================================
    //  磁引手环「长按右键主动吸引」（作者 2026-12-15）
    // ============================================================

    /**
     * <b>磁引手环「长按右键主动吸引」的每刻驱动</b>（作者 2026-12-15）。
     *
     * <p>与被动回归（{@link #homingToOwner0}）是<b>两套独立逻辑</b>：</p>
     * <ul>
     *   <li>被动回归：球自己按 {@code effectiveReturnSpeed()} 飞回来，有 0.5 秒落地缓冲、有超时上限；</li>
     *   <li>主动吸引：玩家长按右键时每刻被 {@code refreshActiveMagneticPull} 刷新标记，
     *       速度按 {@code 0.1} 倍算（{@code Config.magneticBraceletActiveSpeed}）——
     *       <b>没有落地缓冲</b>（长按立刻飘起），松手 <b>2 刻</b>后自动恢复重力。</li>
     * </ul>
     *
     * <p>⚠️ 玩家查找用的是 {@code Level.getPlayerInAnyDimension} 而不是
     * {@code getPlayerByUUID} —— 后者在 26.3 的 ServerLevel 上<b>不存在</b>（已 javap 核实）。
     * 跨维度拿到人之后再用 {@code puller.level() != serverLevel} 判「换维度」。</p>
     *
     * @return {@code true} = 本刻已由主动吸引接管（调用方应当早退，不要再跑常规物理）
     */
    static boolean tickActiveMagneticPull(BallPhysicsCore ball) {
        if (ball.activePullUntilTick <= 0L) {
            return false;   // 从没被主动吸过 —— 零开销短路（绝大多数球走这条）
        }
        if (!(ball.level() instanceof ServerLevel serverLevel)) {
            return false;
        }
        long now = serverLevel.getGameTime();

        // ① 已经松手（超过截止时刻）⇒ 立刻收尾，恢复重力与碰撞
        if (now > ball.activePullUntilTick) {
            stopActivePull(ball);
            return false;
        }

        // ② 拉动者还在不在
        Player puller = serverLevel.getPlayerInAnyDimension(ball.activePullerId);
        if (puller == null
                || !puller.isAlive()
                || puller.isSpectator()
                || puller.level() != serverLevel          // 换维度了
                || !puller.isUsingItem()                   // 松手了
                || !MagneticBraceletItem.isBracelet(puller.getUseItem())) {   // 手里已经不是手环
            stopActivePull(ball);
            return false;
        }

        // 瞄准躯干偏上（作者 2026-12-16）——配「包围盒外扩 0.85 格」判定：
        // 光看眼睛（+1.62）时，停在脚边 1 格的球斜距 1.90 > 1.8，0.1× 主动吸引会慢爬半天。
        Vec3 target = puller.getBoundingBox().getCenter().add(0.0D, 0.25D, 0.0D);
        Vec3 toPuller = target.subtract(ball.position());
        boolean arrived = toPuller.length() <= BallPhysicsCore.RETURN_ARRIVE_DISTANCE
                || puller.getBoundingBox().inflate(0.85D).contains(ball.position());
        if (arrived) {
            ball.deliverToOwner(serverLevel, puller);
            return true;
        }

        // ③ 飞行途中：虚化 + 无重力，**不做 0.5 秒落地等待**（长按立刻飘起）
        ball.setSettled(false);
        ball.noPhysics = true;
        ball.setNoGravity(true);

        // 方向隔几刻重算一次（与 returnDirection 同一套思路，免得逐刻横跳）
        if (ball.activePullDirection == null
                || ball.activePullTicks % BallPhysicsCore.RETURN_RETARGET_INTERVAL == 0) {
            ball.activePullDirection = chooseReturnDirection(ball, puller, toPuller);
        }
        // 速度公式与被动回归完全一致，只是整体再乘 activePullSpeed（默认 0.1）
        double nextSpeed = Math.min(BallPhysicsCore.RETURN_MAX_SPEED,
                BallPhysicsCore.RETURN_BASE_SPEED + ball.activePullTicks * BallPhysicsCore.RETURN_ACCEL)
                * ball.activePullSpeed;
        ball.setDeltaMovement(ball.activePullDirection.scale(nextSpeed));

        // 穿墙记账——与被动回归同一套（每穿一段实心扣 1 点球耐久）
        chargeForPhasing(ball);
        return true;
    }

    /** 退出主动吸引并恢复重力与碰撞 */
    private static void stopActivePull(BallPhysicsCore ball) {
        ball.noPhysics = false;
        ball.setNoGravity(false);
        clearActivePull(ball);
    }

    /** 清掉主动吸引的全部临时状态 */
    private static void clearActivePull(BallPhysicsCore ball) {
        ball.activePullUntilTick = 0L;
        ball.activePullerId = null;
        ball.activePullSpeed = 0.0D;
        ball.activePullTicks = 0;
        ball.activePullDirection = null;
    }
}