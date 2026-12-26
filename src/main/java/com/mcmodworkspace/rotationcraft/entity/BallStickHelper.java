package com.mcmodworkspace.rotationcraft.entity;
import com.mcmodworkspace.rotationcraft.BasaltSmokeManager;
import com.mcmodworkspace.rotationcraft.BallLightManager;
import net.minecraft.world.entity.player.Player;
import com.mcmodworkspace.rotationcraft.ProspectingHeatData;
import com.mcmodworkspace.rotationcraft.BallEvocation;
import com.mcmodworkspace.rotationcraft.AncientExecutionTracker;

import com.mcmodworkspace.rotationcraft.BallBehavior;
import com.mcmodworkspace.rotationcraft.BallBreakerTier;
import com.mcmodworkspace.rotationcraft.BallExtraTraits;
import com.mcmodworkspace.rotationcraft.BallIlluminate;
import com.mcmodworkspace.rotationcraft.BallLens;
import com.mcmodworkspace.rotationcraft.BallMagic;
import com.mcmodworkspace.rotationcraft.BallShockChain;
import com.mcmodworkspace.rotationcraft.BallSnowballRoller;
import com.mcmodworkspace.rotationcraft.BallThunder;
import com.mcmodworkspace.rotationcraft.BallTransmute;
import com.mcmodworkspace.rotationcraft.Config;
import com.mcmodworkspace.rotationcraft.ModAttachments;
import com.mcmodworkspace.rotationcraft.MoltenBurnEffect;
import com.mcmodworkspace.rotationcraft.PiglinLure;
import com.mcmodworkspace.rotationcraft.RedstonePulse;
import com.mcmodworkspace.rotationcraft.RotationCraft;
import com.mcmodworkspace.rotationcraft.ServerProtectionGuard;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import org.jetbrains.annotations.Nullable;

/**
 * <b>【粘附】</b>（作者 2026-12-20 从 {@link BallPhysicsCore} 抽出，纯搬家）。
 *
 * <p>语义：球首次碰撞后<b>粘在目标（生物或方块）身上</b>，之后每刻做一次判定
 * （{@code stickValue()} 次机会；每次判定扣 5 点耐久），次数用完或被粘目标消失就
 * <b>脱离并沉默</b>。</p>
 *
 * <p>粘附期间的伤害走 {@code BallPhysicsCore.IN_STICK_STRIKE} 这个 ThreadLocal 标记，
 * 让 {@code BallStickDamageGuard} 认出来「这是粘附伤害」—— 从而无视现有无敌帧、
 * 也不产生新的无敌帧。否则 {@code hurtServer} 结算后原版把 {@code invulnerableTime}
 * 设成 20，接下来 10 刻的判定全被拒，「每刻一次命中」就成了空转。</p>
 *
 * <p>所有状态字段留在 {@link BallPhysicsCore} 里 —— 本类不持有状态。</p>
 */
public final class BallStickHelper {

    private BallStickHelper() {
    }

    /** 这颗球此刻的【粘附】是否**激活**：组合球 + 本趟掷骰掷中 + profile 没被互斥裁掉 */
    static boolean isActivated(BallPhysicsCore ball) {
        return BallExtraTraits.isComboBall(ball.getItem())
                && ball.stickTriggered
                && ball.profile().hasStick();
    }

    /**
     * <b>本趟【粘附】是否已掷中、且还没吸附</b>（供 {@code BallExtraTraits.shriek} 判协同）。
     *
     * <p>尖啸走的是几何射线，路径上如果被生物挡住，而本趟粘附又已经掷中，
     * 就应该<b>直接粘在第一个挡路的生物身上</b>，而不是穿过去。
     */
    static boolean isReadyForAttach(BallPhysicsCore ball) {
        return !ball.stickSilenced && !ball.stickActive && isActivated(ball);
    }

    /**
     * <b>尖啸被挡时进入吸附</b>（作者 2026-12-06）。
     *
     * <p>{@code beginStick} 是 private，{@code BallExtraTraits} 调不到 ——
     * 这里开一个窄口子，只接受「一个世界坐标 + 可能挡路的实体」。</p>
     *
     * @param hitPos  被挡住的那个点（方块或生物的命中位置）
     * @param blocked 挡路的实体；{@code null} 表示是方块
     * @return true = 已进入吸附（调用方应当结束尖啸循环并返回）
     */
    static boolean tryStickAt(BallPhysicsCore ball, ServerLevel level, Vec3 hitPos,
                              @Nullable Entity blocked, @Nullable BlockHitResult blockHit) {
        if (!(ball.level() instanceof ServerLevel actualLevel)) {
            return false;
        }
        HitResult result;
        if (blocked != null) {
            // 吸附生物：**先把球挪到碰撞点**（作者 2026-12-09 热修）——
            // 否则球还停在出手点，`stickEntityOffset = 球位置 - 目标位置` 会被算成十几格，
            // 接下来每刻 setPos(目标 + 那个偏移) 就把球吊在半空，看起来就是「没粘到东西就弹飞」。
            ball.setPos(hitPos.x, hitPos.y, hitPos.z);
            result = new EntityHitResult(blocked, hitPos);
        } else if (blockHit != null) {
            // 吸附方块：**直接用射线给出的精确 BlockHitResult**（作者 2026-12-09 热修）——
            // 原来用 BlockPos.containing(hitPos) 反推 + 硬编码 Direction.UP，
            // 反推出来的经常是方块外面那格空气，于是球贴在空气上、锚点也错。
            BlockPos pos = blockHit.getBlockPos();
            if (!actualLevel.isLoaded(pos)) { return false; }
                var state = actualLevel.getBlockState(pos);
            if (state.isAir() || state.getCollisionShape(actualLevel, pos).isEmpty()) {
                return false;
            }
            result = blockHit;
        } else {
            return false;   // 既没有实体也没有方块命中，无从吸附
        }
        if (!beginStick(ball, actualLevel, result)) {
            return false;
        }
        // 方块：吸附成功后把球贴到表面锚点上（沿面法线外推 0.125，见 beginStick）
        if (blockHit != null) {
            ball.setPos(ball.stickAnchorPos.x, ball.stickAnchorPos.y, ball.stickAnchorPos.z);
        }
        return true;
    }

    /** 【粘附】的判定次数 —— 就是原来的【弹性】值 */
    static int stickValue(BallPhysicsCore ball) {
        return Math.max(0, ball.rawProfile().bounce());
    }

    /** 退化用的水平随机方向（撞点正好重合时用） */
    static Vec3 randomHorizontalDir(ServerLevel level) {
        double a = level.getRandom().nextDouble() * Math.PI * 2.0D;
        return new Vec3(Math.cos(a), 0.0D, Math.sin(a));
    }

    /**
     * <b>首次碰撞 → 进入吸附</b>。
     *
     * @return true = 已进入吸附（调用方应当直接 return，<b>不做弹射、不扣反弹耐久</b>）
     */
    static boolean beginStick(BallPhysicsCore ball, ServerLevel level, HitResult hitResult) {
        int value = stickValue(ball);
        if (value <= 0) {
            // 【粘附】值 0：不吸附，直接沉默 —— 否则会「每刻判定但永远 0 次」地卡住
            ball.stickSilenced = true;
            return false;
        }
        // ⚠️ 概率掷骰**不在这里做** —— 已在 rollTraitsOnce() 里每趟掷定一次
        //    （作者 2026-12-06：原来写在这里会导致每次反弹都重掷，概率被放大）。
        //    调用方（onHit）已经用 isStickActivated() 判过 stickTriggered 了。
        Vec3 detach;
        if (hitResult instanceof EntityHitResult entityHit) {
            Entity target = entityHit.getEntity();
            // 作者 2026-12-06：非生物实体（矿车 / 船 / 盔甲架…）也要能吸 ——
            // 只要它活着且没被移除。箭、掉落物这类通常几刻就没了，靠这个判据自然排除。
            if (!target.isAlive() || target.isRemoved()) {
                return false;
            }
            ball.stickTargetEntityId = target.getUUID();
            ball.stickEntityOffset = ball.position().subtract(target.position());
            Vec3 away = ball.position().subtract(target.position());
            detach = away.lengthSqr() < 1.0E-6D ? randomHorizontalDir(level) : away.normalize();
        } else if (hitResult instanceof BlockHitResult blockHit) {
            ball.stickBlockPos = blockHit.getBlockPos();
            ball.stickBlockFace = blockHit.getDirection();
            // ⚠️ 锚点要沿面法线外推 —— 直接用球当前位置会让球体嵌进方块里发黑
            ball.stickAnchorPos = blockHit.getLocation()
                    .add(blockHit.getDirection().getUnitVec3().scale(0.125D));
            detach = blockHit.getDirection().getUnitVec3();
        } else {
            return false;
        }

        // 作者 2026-12-16：吸附会把速度清零，先记下碰撞瞬间速度（否则 impactDamage 恒 0）
        ball.stickImpactSpeed = Math.max(ball.getDeltaMovement().length(), ball.profile().physicalVelocity());
        ball.stickActive = true;
        ball.stickDelayTicks = 10;          // 0.5 秒
        ball.stickHitsRemaining = value;
        ball.stickDetachDir = detach;
        ball.setDeltaMovement(Vec3.ZERO);
        ball.setNoGravity(true);
        RotationCraft.LOGGER.debug("[ball][粘附] 吸附成功：目标={}，判定次数={}",
                ball.stickTargetEntityId != null ? ball.stickTargetEntityId : ball.stickBlockPos, value);
        return true;
    }

    /**
     * <b>脱离并沉默</b> —— 次数用完 / 目标消失 / 方块被破坏时走这里。
     *
     * <p>沉默之后这个实体不再吸附、不再触发任何词条，只走普通重力落地与拾取；
     * 直到被回收后重新掷出（那是新实体、新状态）才会再次生效。</p>
     */
    static void finishStickForSmokeAnchor(BallPhysicsCore ball) {
        ball.stickActive = false;
        ball.stickSilenced = true;
        ball.stickHitsRemaining = 0;
        ball.stickTargetEntityId = null;
        ball.stickBlockPos = null;
        ball.stickBlockFace = null;
        // 子球一起收掉
        if (ball instanceof BallProjectile projectile) {
            BallSnowballRoller.clear(projectile);
        }
        // 【尖啸】双保险：脱离后这一趟尖啸必须判定为「已收尾」
        if (ball.shriekFired) {
            ball.shriekDone = true;
            ball.shriekWaveFrames = 0;
        }
    }

    static void applyStickDetachImpulse(BallPhysicsCore ball) {
        ball.setNoGravity(false);
        ball.setSettled(false);
        Vec3 push = ball.stickDetachDir.scale(0.22D)
                .add(0.0D, 0.16D, 0.0D);
        ball.setDeltaMovement(push);
    }

    static void detachFromStick(BallPhysicsCore ball) {
        if (ball.level() instanceof ServerLevel smokeLevel && ball.tryAnchorStickSmoke(smokeLevel, false)) {
            return;
        }
        finishStickForSmokeAnchor(ball);
        applyStickDetachImpulse(ball);
        RotationCraft.LOGGER.debug("[ball][粘附] 脱离并沉默");
    }

    /**
     * <b>吸附期每刻驱动</b>（作者 2026-12-05）。
     *
     * <p>顺序刻意如此：<b>先校验目标还在不在</b>，再做 0.5 秒等待，最后才判定 ——
     * 目标中途死亡或方块被拆掉时必须立刻脱离，不能让它对着空气继续打。</p>
     */
    static void stickTick(BallPhysicsCore ball) {
        if (!(ball.level() instanceof ServerLevel level)) {
            return;
        }
        // ① 目标存活 / 方块存在检测（优先执行）
        if (ball.stickTargetEntityId != null) {
            Entity target = level.getEntity(ball.stickTargetEntityId);
            if (target == null || !target.isAlive() || target.isRemoved()) {
                detachFromStick(ball);
                return;
            }
            // 跟着目标走（允许非生物实体 / 球实体）
            ball.setPos(target.position().add(ball.stickEntityOffset));
        } else if (ball.stickBlockPos != null) {
            var state = level.getBlockState(ball.stickBlockPos);
            if (state.isAir() || state.getCollisionShape(level, ball.stickBlockPos).isEmpty()) {
                detachFromStick(ball);
                return;
            }
            ball.setPos(ball.stickAnchorPos);
        } else {
            detachFromStick(ball);
            return;
        }

        // ② 0.5 秒等待（让玩家看清「粘上了」再开始判）
        if (ball.stickDelayTicks > 0) {
            ball.stickDelayTicks--;
            return;
        }

        // ③ A. 【滚雪球】先重抽再合并（作者特别强调）
        //    轮次一变，snowballOrbiterStack 的种子就换一批 ⇒ 这次判定用的是全新的 x 个雪球
        if (ball.snowballRolls() > 0) {
            ball.snowballRollEpoch++;
            ball.snowballMerged = null;
            if (ball instanceof BallProjectile projectile) {
                BallSnowballRoller.clear(projectile);
            }
        }

        // ④ B + C. 命中判定 + 强制其余词条
        stickStrike(ball, level);
        if (ball.isRemoved()) {
            return;   // 词条把自己弄没了（变形变方块 / 破坏王把自己带走）
        }

        // ⑤ D. 每次判定扣 5 点耐久（永久坚固不掉；耗尽即碎裂，剩余次数浪费）
        ball.consumeDurability("粘附", 5);
        if (ball.isRemoved() || ball.isDandruffSpraying()) {
            return;
        }

        // ⑥ E. 次数耗尽 → 脱离并沉默
        ball.stickHitsRemaining--;
        if (ball.stickHitsRemaining <= 0) {
            detachFromStick(ball);
        }
    }

    /**
     * <b>一次粘附判定</b> —— 命中 + 所有「非击中时机」与「击中类」词条强制生效（作者 2026-12-06）。
     *
     * <p>⚠️ <b>整段包在 {@code IN_STICK_STRIKE} 的 try/finally 里</b>：
     * 期间产生的任何伤害都会被 {@code BallStickDamageGuard} 认成粘附伤害，
     * 从而「无视现有无敌帧、且不产生新的无敌帧」。
     * 不加这个的话：{@code hurtServer} 结算后原版把 {@code invulnerableTime} 设成
     * {@code INVULNERABLE_DURATION}(20)，接下来 10 刻内的判定<b>全部被拒</b>，
     * 「每刻一次命中」就成了空转。</p>
     */
    static void stickStrike(BallPhysicsCore ball, ServerLevel level) {
        boolean previous = Boolean.TRUE.equals(BallPhysicsCore.IN_STICK_STRIKE.get());
        BallPhysicsCore.IN_STICK_STRIKE.set(Boolean.TRUE);
        try {
            stickStrikeInner(ball, level);
        } finally {
            BallPhysicsCore.IN_STICK_STRIKE.set(previous);   // 必定清理，绝不留脏标记
        }
    }

    /** {@link #stickStrike} 的本体（拆出来只为让 try/finally 干净） */
    static void stickStrikeInner(BallPhysicsCore ball, ServerLevel level) {
        BallBehavior.BallProfile prof = ball.profile();
        Entity owner = ball.getOwner();
        if (prof.hasTrample()) {
            com.mcmodworkspace.rotationcraft.BallTrampleHelper.triggerTrample(ball, level, ball.position(), ball.impactDamage());
        }

        // ===== B. 命中判定 =====
        if (ball.stickTargetEntityId != null) {
            Entity target = level.getEntity(ball.stickTargetEntityId);
if (target instanceof net.minecraft.world.entity.boss.enderdragon.EnderDragonPart dragonPart) {
    LivingEntity living = dragonPart.parentMob;
    Vec3 stickVelBefore = living.getDeltaMovement();
    float stickDealt = ball.impactDamage();
    living.damageCooldownTime = 0;
    dragonPart.setInvulnerableTime(0);
    boolean stickHurt = dragonPart.hurtServer(level, ball.damageFromOwner(), stickDealt);
    living.damageCooldownTime = 0;
    dragonPart.setInvulnerableTime(0);
    living.setDeltaMovement(stickVelBefore);
    applyStickEntityHitTraits(ball, level, prof, owner, living, stickHurt, stickDealt);
} else if (target instanceof LivingEntity living) {
    Vec3 stickVelBefore = living.getDeltaMovement();
    float stickDealt = ball.impactDamage();
    boolean stickHurt;
    if (ball.isPhantomReplay()) {
        stickHurt = com.mcmodworkspace.rotationcraft.PhantomIFrameTracker.hurtWithIndependentIFrames(
                level, living, ball.getUUID(), ball.damageFromOwner(), stickDealt);
    } else {
        living.damageCooldownTime = 0;
        living.setInvulnerableTime(0);
        stickHurt = living.hurtServer(level, ball.damageFromOwner(), stickDealt);
    }
    living.setDeltaMovement(stickVelBefore);
    applyStickEntityHitTraits(ball, level, prof, owner, living, stickHurt, stickDealt);
}
} else if (ball.stickBlockPos != null && ball.stickBlockFace != null) {
            // 吸附方块：脉冲 / 尖刺 / 破坏王 / 点金
            if (prof.hasFlag(BallBehavior.BallProfile.FLAG_PULSE)) {
                RedstonePulse.detonate(level, ball.stickAnchorPos);
            }
            if (prof.hasFlag(BallBehavior.BallProfile.FLAG_SPIKE)) {
                BallExtraTraits.shootSpikes(level, ball.position(),
                        Vec3.ZERO, owner, ball.piercesArmor());
            }
            if (prof.hasBreaker() && Config.allowBreaker()) {
                // 【粘附】+【破坏王】走**同一套**挖掘力规则（作者 2026-12-08）：
                // 原先是无条件强拆 —— 那意味着粘在基岩上也能把基岩拆掉。
                if (BallBreakerTier.canBreak(level, ball.stickBlockPos,
                        level.getBlockState(ball.stickBlockPos), ball.getItem())
                        && ServerProtectionGuard.canBreakBlock(level, ball.stickBlockPos,
                                owner, ball.isFromDispenser())) {
                    level.destroyBlock(ball.stickBlockPos, false, owner);
                }
            }
            if (prof.transmuteChance() > BallBehavior.NOT_TRANSMUTE) {
                BallTransmute.transmute(level, new BlockHitResult(ball.stickAnchorPos,
                        ball.stickBlockFace, ball.stickBlockPos, false));
            }
        }

        // ===== C. 强制触发其余「非击中时机」词条 =====
        // 【耐热】为被动效果（防火/防岩浆/免疫融化），粘附期间天然生效，无需额外代码。
        if (prof.hasHellfire()) {
            ball.hellfireIgnited = true;   // 先置位，防止多球链式互相引爆无限递归
            BallHeatHelper.triggerHellfireSplash(level, ball, prof.hellfireThreshold());
        }
        if (prof.hasThunder()) {
            BallThunder.release(level, ball, ball.piercesArmor());
        }
        if (prof.hasSense()) {
            ball.addHeat(20.0F);   // 【感应】强制叠一次热量（与飞行时的等效量级）
        }
        if (prof.hasFlag(BallBehavior.BallProfile.FLAG_ILLUMINATE)) {
            BallIlluminate.tick(level, ball.position(), ball.getOwner());
        }
        if (prof.hasFlag(BallBehavior.BallProfile.FLAG_DANDRUFF)) {
            ball.dandruffTriggered = true;
            ball.dandruffStickStacks++;
        }
        if (prof.hasFlag(BallBehavior.BallProfile.FLAG_FLUORESCENCE)) {
            BallLightManager.tickFluorescence(ball, level);
        }
        if (prof.hasFlag(BallBehavior.BallProfile.FLAG_LENS)) {
            BallLens.tick(level, ball.position());
        }
        if (prof.hasNurture() && owner instanceof LivingEntity livingOwner) {
            BallExtraTraits.nurture(livingOwner, ball.getItem(), prof.nurture());
        }
        if (prof.hasFlag(BallBehavior.BallProfile.FLAG_SHRIEK)) {
            // 【尖啸】：粘附期间只放**落点球形冲击波**（作者 2026-12-06）——
            // 不能走 shriek()：那是直线射线，末尾还会 shriekLand 把球挪到落点，一挪就脱离吸附了。
            // 也不施加任何击飞，否则目标被顶出去、球又被拉回来，表现是抖。
            BallExtraTraits.shriekImpactOnly(ball, level, ball.position(),
                    ball.piercesArmor(), ball.stickTargetEntityId);
        }
        // 【熔融】：吸附实体时强制挂一次熔融物烧伤（不等热量阈值 —— 作者要求「强制生效一次」）
        if (prof.hasMolten() && ball.stickTargetEntityId != null) {
            Entity target = level.getEntity(ball.stickTargetEntityId);
            if (target instanceof LivingEntity living) {
                MoltenBurnEffect.applyMoltenBurn(level, living,
                        owner instanceof LivingEntity livingOwner2 ? livingOwner2 : null,
                        Config.moltenBurnTicks());
            }
        }
    }
    private static void applyStickEntityHitTraits(BallPhysicsCore ball, ServerLevel level,
            BallBehavior.BallProfile prof, Entity owner, LivingEntity living, boolean stickHurt, float stickDealt) {
        if (stickHurt && stickDealt > 0.0F && prof.hasAncient()) {
            AncientExecutionTracker.onAncientHit(level, ball, living);
        }
        if (BallEvocation.canAttemptEvocation(prof.hasEvocation(), ball.isMultishotSide(), ball.isPhantomReplay())
                && living != owner
                && (!(living instanceof Player)
                        || ServerProtectionGuard.canHarmOrAffectLiving(level, ball, living, false))) {
            if (BallEvocation.tryStealEnchantment(level, ball, living)) {
                if (prof.hasFlag(BallBehavior.BallProfile.FLAG_DANDRUFF)) {
                    int stacks = ball.dandruffStickStacks + 1;
                    ball.dandruffTriggered = true;
                    ball.dandruffStickStacks = 0;
                    if (!ball.isPhantomReplay()) {
                        BasaltSmokeManager.startStickSpray(level, ball.position(), ball, ball.getId(), stacks);
                    }
                }
                return;
            }
        }
        if (prof.hasShock() && stickDealt > 0.0F) {
            BallShockChain.trigger(level, ball, living, stickDealt, prof.shock());
        }
        if (prof.hasFlag(BallBehavior.BallProfile.FLAG_MAGIC)) {
            BallMagic.applyToVictim(level, living, owner);
        }
        if (prof.hasFlag(BallBehavior.BallProfile.FLAG_MONEY)) {
            BallExtraTraits.applyMoney(living, owner instanceof LivingEntity moneyOwner ? moneyOwner : null);
        }
        if (prof.hasBees()) {
            BallExtraTraits.summonBees(level, living, prof.beeCount(), owner, ball.piercesArmor());
        }
        if (prof.hasFlag(BallBehavior.BallProfile.FLAG_SEAL)
                && (!(living instanceof net.minecraft.server.level.ServerPlayer)
                        || (Config.allowSealPlayers()
                                && ServerProtectionGuard.canHarmOrAffectLiving(level, ball, living, false)))) {
            BallExtraTraits.seal(level, living, owner);
        }
        if (prof.hasFlag(BallBehavior.BallProfile.FLAG_SPIKE)) {
            BallExtraTraits.shootSpikes(level, ball.position(), Vec3.ZERO, owner, ball.piercesArmor());
        }
        if (living instanceof net.minecraft.world.entity.monster.piglin.AbstractPiglin piglin
                && BallBehavior.isGoldShiny(ball.getItem())) {
            piglin.setData(ModAttachments.GOLD_BALL_HURT.get(), true);
            PiglinLure.forgetAnger(piglin);
        }
    }
}