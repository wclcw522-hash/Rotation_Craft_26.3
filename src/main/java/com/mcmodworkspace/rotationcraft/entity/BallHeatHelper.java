package com.mcmodworkspace.rotationcraft.entity;

import com.mcmodworkspace.rotationcraft.ServerProtectionGuard;

import com.mcmodworkspace.rotationcraft.BallBehavior;
import com.mcmodworkspace.rotationcraft.BallProspecting;
import com.mcmodworkspace.rotationcraft.BallThunder;
import com.mcmodworkspace.rotationcraft.Config;
import com.mcmodworkspace.rotationcraft.ModAttachments;
import com.mcmodworkspace.rotationcraft.ProspectingHeatData;
import com.mcmodworkspace.rotationcraft.RotationCraft;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * <b>【感应 / 热量 / 磁吸】</b>（作者 2026-12-20 从 {@link BallPhysicsCore} 抽出，纯搬家）。
 *
 * <p>三块内容：</p>
 * <ul>
 *   <li><b>磁吸</b>（{@link #magnetTick}）—— 拽金属掉落物与穿金属的生物；</li>
 *   <li><b>感应积热</b>（{@link #prospectingTick}）—— 扫方块/生物/金属实体，攒热量；</li>
 *   <li><b>热量结算</b>（{@link #melt} / {@link #moltenParticlesTick}）—— 融化与熔融外观。</li>
 * </ul>
 *
 * <p>热量本身（{@code heat} 字段）留在 {@link BallPhysicsCore} 里 —— 它要进 NBT 统计与
 * Jade 读取，本类只负责增减。</p>
 */
public final class BallHeatHelper {

    private BallHeatHelper() {
    }
/**
     * 球的热量上限：
     * - 带【狱火X】的球：上限锁死为 X（完整狱火球【狱火50】即 50.0F）；
     * - 其他球：与玩家/生物/其他实体上限一致（Config.heatLivingMax()，默认 200.0F）。
     */
    public static float ballMaxHeat(boolean hasHellfire, int hellfireValue, int meltThreshold, float entityMaxHeat) {
        if (hasHellfire && hellfireValue > 0) {
            return (float) hellfireValue;
        }
        float base = Math.max(0.0F, entityMaxHeat);
        return meltThreshold > 0 ? Math.max(base, (float) meltThreshold) : base;
    }

    public static float clampBallHeat(float heat, boolean hasHellfire, int hellfireValue,
                                      int meltThreshold, float entityMaxHeat) {
        return Math.max(0.0F, Math.min(heat, ballMaxHeat(hasHellfire, hellfireValue, meltThreshold, entityMaxHeat)));
    }

    public static float ballMaxHeat(boolean hasHellfire, int hellfireValue, float entityMaxHeat) {
        return ballMaxHeat(hasHellfire, hellfireValue, 0, entityMaxHeat);
    }

    public static float clampBallHeat(float heat, boolean hasHellfire, int hellfireValue, float entityMaxHeat) {
        return clampBallHeat(heat, hasHellfire, hellfireValue, 0, entityMaxHeat);
    }

    /** 纯逻辑：狱火球（【狱火X】）扔出初始热量保底 = X */
    public static float hellfireInitialHeat(boolean hasHellfire, int threshold, float currentHeat) {
        if (!hasHellfire) {
            return Math.max(0.0F, currentHeat);
        }
        return Math.max(Math.max(0.0F, currentHeat), (float) threshold);
    }

    /** 纯逻辑：命中（实体/方块）时是否触发【狱火】热量爆发（每趟一次） */
/** 球实体每刻六面导热（由 BallPhysicsCore.tick() 调用） */
    static void ballHeatTick(BallPhysicsCore ball, ServerLevel level) {
        com.mcmodworkspace.rotationcraft.BallHeatHandler.conductBallHeat(ball, level);
    }

    public static boolean shouldTriggerHellfireOnHit(int hellfireValue, boolean alreadyTriggered) {
        return hellfireValue > 0 && !alreadyTriggered;
    }

    /** 【狱火】半径 Config.hellfireIgniteRadius() 内的全实体与非空气方块各注入 amount 热量 */
    public static void triggerHellfireSplash(ServerLevel level, BallPhysicsCore ball, float amount) {
        triggerHellfireSplash(level, ball, null, amount);
    }

    public static void triggerHellfireSplash(ServerLevel level, BallPhysicsCore ball, Vec3 hitCenter, float amount) {
        double radius = Config.hellfireIgniteRadius();
        double rSqr = radius * radius;
        Vec3 center = hitCenter != null ? hitCenter : ball.position();
        Entity owner = ball.getOwner();
        long gameTime = level.getGameTime();
        String heater = owner instanceof Player p ? p.getStringUUID() : "";
        boolean avoidSameSide = owner != null
                && ball.traitFired(BallPhysicsCore.TRAIT_KINDNESS)
                && ball.profile().kindness();

        AABB area = new AABB(center, center).inflate(radius);
        for (Entity e : level.getEntities(ball, area, candidate -> candidate != null
                && candidate.isAlive() && !candidate.isRemoved() && candidate != ball && candidate != owner
                && candidate.getBoundingBox().distanceToSqr(center) <= rSqr)) {
            if (e instanceof BallPhysicsCore otherBall) {
                otherBall.addHeat(amount);
                checkExternalHeatThresholds(otherBall, level);
            } else if (e instanceof LivingEntity living) {
                if (avoidSameSide && BallWisdomHelper.isSameSide(owner, living)) {
                    continue;
                }
                if (!ServerProtectionGuard.canHarmOrAffectLiving(level, ball, living, false)) {
                    continue;
                }
                float nextHeat = Math.min(Config.heatLivingMax(),
                        living.getData(ModAttachments.PROSPECTING_HEAT.get()) + amount);
                living.setData(ModAttachments.PROSPECTING_HEAT.get(), nextHeat);
                living.setData(ModAttachments.LAST_HEATED_TICK.get(), living.tickCount);
                if (nextHeat > Config.heatPlayerIgnite()) {
                    living.igniteForTicks(20);
                }
            } else {
                float nextHeat = Math.min(Config.heatLivingMax(),
                        e.getData(ModAttachments.PROSPECTING_HEAT.get()) + amount);
                e.setData(ModAttachments.PROSPECTING_HEAT.get(), nextHeat);
                e.setData(ModAttachments.LAST_HEATED_TICK.get(), e.tickCount);
                if (nextHeat > Config.heatPlayerIgnite()) {
                    e.igniteForTicks(20);
                }
            }
        }

        BlockPos centerPos = BlockPos.containing(center);
        int ri = Mth.ceil(radius);
        ProspectingHeatData heatData = ProspectingHeatData.get(level);
        boolean canModify = ServerProtectionGuard.canPlaceOrModifyBlock(level, centerPos, owner, ball.isFromDispenser());
        boolean wroteAny = false;
        if (canModify) {
            for (int dx = -ri; dx <= ri; dx++) {
                for (int dy = -ri; dy <= ri; dy++) {
                    for (int dz = -ri; dz <= ri; dz++) {
                        if (dx * dx + dy * dy + dz * dz > rSqr) {
                            continue;
                        }
                        BlockPos pos = centerPos.offset(dx, dy, dz);
                        if (!level.isLoaded(pos) || level.getBlockState(pos).isAir()) {
                            continue;
                        }
                        heatData.addHeatRaw(pos, amount, gameTime, heater);
                        wroteAny = true;
                    }
                }
            }
        }
        if (wroteAny) {
            heatData.markDirty();
        }

        level.sendParticles(ParticleTypes.LAVA, center.x, center.y, center.z,
                34, radius * 0.5D, radius * 0.4D, radius * 0.5D, 0.0D);
        level.sendParticles(ParticleTypes.FALLING_LAVA, center.x, center.y, center.z,
                20, radius * 0.5D, radius * 0.4D, radius * 0.5D, 0.0D);
        level.sendParticles(ParticleTypes.FLAME, center.x, center.y, center.z,
                12, radius * 0.4D, radius * 0.3D, radius * 0.4D, 0.05D);
        level.playSound(null, center.x, center.y, center.z,
                SoundEvents.BLAZE_SHOOT, net.minecraft.sounds.SoundSource.NEUTRAL, 1.0F, 1.0F);
    }

    public static boolean shouldTriggerThunder(float heat, int threshold, boolean alreadyTriggered) {
        return threshold > 0 && heat >= threshold && !alreadyTriggered;
    }

    /** 纯逻辑：【融化】触发判定（耐热球免疫融化） */
    public static boolean shouldMeltFromHeat(boolean phantomReplay, boolean hasMelt, boolean heatResistant,
                                             float heat, int meltThreshold) {
        return !phantomReplay && hasMelt && !heatResistant && meltThreshold > 0 && heat >= meltThreshold;
    }

    /** 外部热源（如【高热】）给目标球加热后立即结算阈值，静止球也能立刻触发 */
    public static void checkExternalHeatThresholds(BallPhysicsCore targetBall, ServerLevel serverLevel) {
        if (targetBall == null || !targetBall.isAlive() || targetBall.isRemoved()) {
            return;
        }
        BallBehavior.BallProfile profile = targetBall.profile();
        if (shouldMeltFromHeat(targetBall.isPhantomReplay(), profile.hasMelt(),
                profile.hasHeatResistant(), targetBall.heat, profile.meltThreshold())) {
            melt(targetBall, serverLevel);
            return;
        }
        if (profile.hasThunder()
                && shouldTriggerThunder(targetBall.heat, profile.thunderThreshold(), targetBall.thunderTriggeredAtFull)) {
            targetBall.thunderTriggeredAtFull = true;
            targetBall.tryClearHeat();
            BallThunder.release(serverLevel, targetBall, targetBall.piercesArmor());
        }
    }
    /** 【狱火】单次点燃：半径内所有存活实体（豁免投掷者/遵守 PVP 保护）点燃并出粒子音效 */

    /** 【感应N】的积热倍率（作者 2026-10-12 指定）。 */
    static float senseMultiplier(BallPhysicsCore ball) {
        return Math.max(1, ball.profile().sense());
    }

    /**
     * 【热量积累效率】—— 实际增量 = 基础增量 × (当前速度 / 初速度)（作者 2026-10-08 指定）。
     */
    static float heatEfficiency(BallPhysicsCore ball) {
        // 分母 = **0 级蓄力的出手速度**（作者 2026-10-08 明确指定）。
        //
        // 这个量在投掷那边叫「无蓄力投掷速度」，就是 profile.physicalVelocity()：
        //   BallThrowHandler 里 baseVelocity = profile.physicalVelocity()，
        //   实际出手速度 = baseVelocity × BallCharge.velocityMultiplier(蓄力等级)。
        // 所以用 0 级（倍率 1.0）的速度当基准，正好是「不蓄力扔出去那一下」的速度。
        //
        // ⚠️ 千万别写成 profile.velocity()：那是**配置量纲**（基准 10），
        //    而 getDeltaMovement() 是**物理量纲**，两者差一个 LAUNCH_SPEED_SCALE（0.15）。
        //    写错的话比值整体缩水 6.7 倍，表现就是「热量积累慢了很多」。
        float base = ball.profile().physicalVelocity();
        if (base <= 0.0F) {
            return 0.0F;   // 没配初速度就别积热，免得除以零
        }
        // ⚠️ 分子用 effectiveSpeed() 而**不是** getDeltaMovement().length()（作者 2026-10-17 定的方案）。
        //
        //    【尖啸】的轨迹已经回到几何射线 —— 球本身**不再以极速飞行**，
        //    所以 getDeltaMovement() 读到的是普通速度。但作者要求
        //    「计算其它词条的相互作用时用 1 刻跑 256 的速度，两边分开算」，
        //    于是让 effectiveSpeed() 在尖啸这一趟里返回 256 格/刻。
        //    这样【感应】的积热效率照样被顶满，而弹道与特效不受影响。
        return (float) (ball.effectiveSpeed() / base);
    }

    /**
     * 【磁吸】每刻结算 —— 拽金属掉落物与穿金属的生物。
     */
    /**
     * 【磁吸】金属掉落物 —— 每 tick 连续路径扫掠（作者 2026-12-16 手感优化）。
     *
     * <p>旧版每 5 刻才扫一次、且把物品速度直接覆写成「朝球心 · 球速×0.5」——
     * 高速球会「跨过去吸不到」，被吸到的物品又会被踹上天或乱飞。</p>
     *
     * <p>新做法（胶囊线段 + 两股分量 + 阻尼限幅）：</p>
     * <ul>
     *   <li>整段「上刻 → 本刻」的位移构造胶囊（半径 = profile.magnetRadius()），高速也不漏；</li>
     *   <li>① 径向向心收束（拉向路径中心线，0.35 格软核内卸力，距离边缘 falloff 衰减）；</li>
     *   <li>② 沿球飞行方向的前向尾流（把物品顺着路径向落点带）；</li>
     *   <li>③ 保留 72% 原速度 + 水平/竖直限幅，绝不乱飞。</li>
     * </ul>
     */
    static void magnetItemsTick(BallPhysicsCore ball, ServerLevel level, Vec3 prevPos) {
        if (!ball.traitFired(BallPhysicsCore.TRAIT_MAGNET)) {
            return;
        }
        BallBehavior.BallProfile profile = ball.profile();
        if (!profile.hasMagnet() || ball.isSettled()) {
            return;
        }
        double speed = ball.effectiveSpeed();
        if (speed < 0.04D) {
            return;   // 低速将停 —— 柔和卸力
        }
        double radius = profile.magnetRadius();
        if (radius <= 0.0D) {
            return;
        }

        Vec3 segB = ball.position();
        Vec3 segA = (prevPos != null) ? prevPos : new Vec3(ball.xo, ball.yo, ball.zo);
        Vec3 segVec = segB.subtract(segA);
        double abLenSqr = segVec.lengthSqr();
        Vec3 moveDir;
        if (abLenSqr < 1.0E-6D) {
            segA = segB;
            Vec3 dm = ball.getDeltaMovement();
            double dl = dm.length();
            moveDir = dl > 1.0E-6D ? dm.scale(1.0D / dl) : Vec3.ZERO;
        } else {
            moveDir = segVec.scale(1.0D / Math.sqrt(abLenSqr));
        }

        AABB sweepBox = new AABB(segA, segB).inflate(radius);
        List<ItemEntity> metals = level.getEntitiesOfClass(ItemEntity.class, sweepBox,
                item -> item.isAlive() && !item.isRemoved()
                        && BallProspecting.isMetalEquipment(item.getItem()));

        for (ItemEntity item : metals) {
            Vec3 itemPos = item.getBoundingBox().getCenter();

            // ===== 最近点（itemPos 到线段 segA→segB）=====
            Vec3 closest;
            if (abLenSqr > 1.0E-8D) {
                double t = Mth.clamp(itemPos.subtract(segA).dot(segVec) / abLenSqr, 0.0D, 1.0D);
                closest = segA.add(segVec.scale(t));
            } else {
                closest = segB;
            }
            Vec3 toAxis = closest.subtract(itemPos);
            double dist = toAxis.length();
            if (dist > radius) {
                continue;   // AABB 角落但超出真实胶囊半径
            }

            double falloff = Mth.clamp(1.0D - (dist / Math.max(0.1D, radius)) * 0.72D, 0.28D, 1.0D);

            // ===== ① 径向向心收束（0.35 格软核内卸力，防按死/过冲）=====
            Vec3 radialDelta = Vec3.ZERO;
            if (dist > 0.35D) {
                double radialStrength = Math.min(dist * 0.28D,
                        Mth.clamp(speed * Config.prospectMagnetSpeedRatio() * 0.24D, 0.05D, 0.22D) * falloff);
                Vec3 dir = toAxis.scale(1.0D / dist);
                double dy = Mth.clamp(dir.y * radialStrength * 0.30D, -0.08D, 0.10D);
                if (item.onGround() && dy < 0.04D) {
                    dy = 0.04D;   // 地面静摩擦 → 微弱抬升助其滑动，但绝不冲天
                }
                radialDelta = new Vec3(dir.x * radialStrength, dy, dir.z * radialStrength);
            }

            // ===== ② 沿球飞行方向的前向尾流 =====
            Vec3 forwardDelta = Vec3.ZERO;
            if (moveDir.lengthSqr() > 1.0E-6D) {
                double forwardStrength = Mth.clamp(speed * Config.prospectMagnetSpeedRatio() * 0.18D, 0.03D, 0.18D) * falloff;
                forwardDelta = new Vec3(
                        moveDir.x * forwardStrength,
                        Mth.clamp(moveDir.y * forwardStrength * 0.25D, -0.05D, 0.06D),
                        moveDir.z * forwardStrength);
            }

            // ===== ③ 叠加 + 阻尼 + 限幅（杜绝乱飞）=====
            Vec3 cur = item.getDeltaMovement();
            Vec3 next = cur.scale(0.72D).add(radialDelta).add(forwardDelta);

            double nx = next.x;
            double nz = next.z;
            double horiz = Math.hypot(nx, nz);
            if (horiz > 0.45D) {
                double s = 0.45D / horiz;
                nx *= s;
                nz *= s;
            }
            double ny = Mth.clamp(next.y, -0.30D, 0.20D);

            item.setDeltaMovement(nx, ny, nz);
        }
    }

    /**
     * 【磁吸】穿金属生物 —— 保持原机制与手感不变，仅把速度读取改用 {@code effectiveSpeed()}
     * （兼容 SPIN 蓄力的「速度清零但仍在高速环绕」）。
     */
    static void magnetEntitiesTick(BallPhysicsCore ball, ServerLevel level) {
        if (!ball.traitFired(BallPhysicsCore.TRAIT_MAGNET)) {
            return;
        }
        BallBehavior.BallProfile profile = ball.profile();
        if (!profile.hasMagnet() || ball.isSettled()) {
            return;
        }
        double speed = ball.effectiveSpeed();
        if (speed < 1.0E-3D) {
            return;
        }
        double pull = speed * Config.prospectMagnetSpeedRatio();

        // ===== 【磁吸】对生物也生效（作者 2026-10-09 指定）=====
        //
        // 方向和基准速度**与掉落物那份完全一致**（从目标指向球、基准 = 球速 × 0.5），
        // 额外再乘一个「(金属装备数 + 1) / 2」的系数：
        //
        //   没穿金属 ×0.5   穿 1 件 ×1.0   穿 3 件 ×2.0   穿 6 件 ×3.5
        //
        // 那个 **+1** 是有意的 —— 让**没穿金属的生物也会被拽**，只是弱一半；
        // 而穿得越多拽得越狠，正好和「金属越多的东西越受磁场影响」对上。
        //
        // ⚠️ 使用**球心到目标碰撞箱最近点**的向量，并用 dist 限幅（作者 2026-12-04 反馈修复）：
        //    原来用 `self.subtract(living.position())`（生物脚底坐标），打大体型怪的胸口/头部时
        //    向量严重朝上，会把铁傀儡之类的大体型生物直接吸飞导致球打空。
        //    改用碰撞箱最近点后，球在目标身高范围内飞过时竖直分量为 0，同时防过冲。
        //
        // ⚠️ 掷出者本人排除在外 —— 和「球不烤自己的主人」同一条规矩，
        //    否则穿着一身铁甲扔铁球，会把自己一起拽飞。
        Vec3 selfCenter = ball.getBoundingBox().getCenter();
        double magnetRadius = profile.magnetRadius();
        double radiusSqr = magnetRadius * magnetRadius;
        List<LivingEntity> pulled = level.getEntitiesOfClass(LivingEntity.class,
                ball.getBoundingBox().inflate(magnetRadius),
                living -> living.isAlive() && living != ball.getOwner());
        for (LivingEntity living : pulled) {
            if (living instanceof net.minecraft.world.entity.player.Player
                    && (!Config.allowMagnetPlayers()
                            || !ServerProtectionGuard.canHarmOrAffectLiving(level, ball, living, false))) {
                continue;
            }
            AABB box = living.getBoundingBox();
            double cx = Mth.clamp(selfCenter.x, box.minX, box.maxX);
            double cy = Mth.clamp(selfCenter.y, box.minY, box.maxY);
            double cz = Mth.clamp(selfCenter.z, box.minZ, box.maxZ);
            Vec3 toSelf = selfCenter.subtract(cx, cy, cz);
            double distSqr = toSelf.lengthSqr();
            if (distSqr < 1.0E-6D || distSqr > radiusSqr) {
                continue;
            }
            double dist = Math.sqrt(distSqr);
            // ⚠️ 这里必须是浮点除法（/ 2.0D）。写成 (metal + 1) / 2 会被整数截断，
            //    穿 2 件和穿 1 件算出来一样，系数表整个失真。
            double factor = (BallProspecting.countMetalEquipment(living) + 1) / 2.0D;
            double pullSpeed = Math.min(pull * factor, dist);
            living.setDeltaMovement(toSelf.scale(pullSpeed / dist));
        }
    }

    /**
     * 【磁吸】兼容入口（旧的 5 刻节奏扫描用）—— 掉落物 + 生物一起结算。
     */
    static void magnetTick(BallPhysicsCore ball, ServerLevel level) {
        magnetItemsTick(ball, level, new Vec3(ball.xo, ball.yo, ball.zo));
        magnetEntitiesTick(ball, level);
    }

    /**
     * 【熔融】状态的外观 —— <b>火焰粒子环绕 + 拖尾</b>（作者 2026-10-07 指定）。
     *
     * <p>判据和伤害那边同一条：{@code profile.hasMolten()} 且自身热量已经攒到
     * {@code moltenThreshold}（空心铁球是 120）。没到这个温度就是普通球，
     * 一旦到了它已经在发红发热，外面也得看得出来。</p>
     *
     * <p>两层观感：</p>
     * <ul>
     *   <li><b>环绕</b>：球身边随机方位上冒一点火，看起来像整颗球被火焰包着</li>
     *   <li><b>拖尾</b>：顺着速度反方向拖一串火，快飞时有明显的火线；
     *       再偶尔掺一缕烟，像烧红的铁在冒</li>
     * </ul>
     *
     * <p>隔刻发射即可 —— 逐刻发会把球糊成一团光斑，反而看不出是球。</p>
     */
    static void moltenParticlesTick(BallPhysicsCore ball) {
        if (!(ball.level() instanceof ServerLevel level)) {
            return;
        }
        BallBehavior.BallProfile profile = ball.profile();
        if (!profile.hasMolten() || ball.heat < profile.moltenThreshold()) {
            return;
        }
        if (ball.tickCount % BallPhysicsCore.MOLTEN_PARTICLE_INTERVAL != 0) {
            return;
        }

        // ① 环绕：球身边随机方位上冒一点火（随机源用实体自带的 —— Level.random 是 protected）
        RandomSource random = ball.getRandom();
        double angle = random.nextDouble() * (Math.PI * 2.0D);
        double ring = 0.28D;
        level.sendParticles(ParticleTypes.FLAME,
                ball.getX() + Math.cos(angle) * ring,
                ball.getY() + 0.05D + random.nextDouble() * 0.22D,
                ball.getZ() + Math.sin(angle) * ring,
                1, 0.0D, 0.0D, 0.0D, 0.0D);

        // ② 拖尾：沿速度反方向拉一串
        Vec3 velocity = ball.getDeltaMovement();
        if (velocity.length() > 0.05D) {
            Vec3 back = velocity.normalize().scale(-0.30D);
            level.sendParticles(ParticleTypes.FLAME,
                    ball.getX() + back.x, ball.getY() + 0.10D + back.y, ball.getZ() + back.z,
                    1, 0.02D, 0.02D, 0.02D, 0.005D);
            if (random.nextFloat() < 0.4F) {
                level.sendParticles(ParticleTypes.SMOKE,
                        ball.getX() + back.x * 1.6D, ball.getY() + 0.12D + back.y * 1.6D,
                        ball.getZ() + back.z * 1.6D,
                        1, 0.01D, 0.01D, 0.01D, 0.0D);
            }
        }
    }

    /**
     * 「探寻」每刻结算 —— 「雪球？（铁粒）」的特殊能力。
     *
     * <p>半径 7 的球形范围约 1419 格（立方体 15³ = 3375 格里一半以上是白读的），每刻全扫太贵，所以每
     * {@link BallProspecting#SCAN_INTERVAL} 刻才重新扫一次，中间的每刻沿用上次结果继续累加热量。</p>
     */
    static void prospectingTick(BallPhysicsCore ball) {
        if (!(ball.level() instanceof ServerLevel serverLevel)) {
            return;
        }

        if (--ball.scanCooldown <= 0) {
            ball.scanCooldown = Config.prospectScanInterval();
            BallProspecting.ScanResult result = BallProspecting.scan(serverLevel, ball.position());
            ball.nearbyMetalBlocks = result.metalBlocks();
            ball.nearbyOres = result.orePositions();

            // ⚠️ AABB 是**立方体**（inflate(7) 的角落离中心 7√3 ≈ 12.1 格），
            //    所以必须再按**实际距离**精筛一次 —— 否则站在斜角上的生物会被误算进积热。
            //    用碰撞箱到球心的最短距离，大个子站在边界上也不会被漏掉。
            double senseRangeSqr = Config.prospectRadius() * Config.prospectRadius();
            ball.nearbyEntities = serverLevel.getEntitiesOfClass(LivingEntity.class,
                            ball.getBoundingBox().inflate(Config.prospectRadius()))
                    .stream()
                    .filter(e -> e.getBoundingBox().distanceToSqr(ball.position()) <= senseRangeSqr)
                    .toList();
            // 磁吸偏转的候选：只有进入 PULL_RADIUS 的才有资格（矿物与生物同一条赛道）。
            // 投掷者本人排除在外 —— 自己扔的球不该往自己身上拐。
            Entity owner = ball.getOwner();
            ball.nearbyExtraSenseEntities = serverLevel.getEntitiesOfClass(Entity.class,
                            ball.getBoundingBox().inflate(Config.prospectRadius()))
                    .stream()
                    .filter(e -> e != ball
                            && e != owner
                            && !e.isRemoved()
                            && !(e instanceof LivingEntity)
                            && !(e instanceof ItemEntity)
                            && e.getBoundingBox().distanceToSqr(ball.position()) <= senseRangeSqr
                            && BallProspecting.senseHeatFromEntity(e) > 0.0F)
                    .toList();
            List<LivingEntity> candidates = ball.nearbyEntities.stream()
                    .filter(e -> e != owner)
                    .toList();
            // 偏航只归【磁性】管 —— 空心铁球只有【感应】（只管积热），不该自己拐弯。
            // 之前这里无条件选目标，于是 2.0.0 给它加上感应之后它就开始「飞出去」了（作者反馈过）。
            // 【磁性】本趟是否生效 —— 同上，由 rollTraitsOnce() 掷定
            ball.magnetTarget = !ball.isPhantomReplay() && ball.profile().hasMagnetic() && ball.traitFired(BallPhysicsCore.TRAIT_MAGNETIC)
                    ? BallProspecting.bestMagnetTarget(serverLevel, ball.position(), ball.nearbyOres, candidates)
                    : null;
        }

        // 磁吸转向：直接把速度方向指向目标 —— 掠过头了也会掉头咬回来，
        // 所以孤零零一格矿物同样追得到（螺旋收敛那套对单格矿物会错过）
        if (ball.magnetTarget != null) {
            ball.setDeltaMovement(BallProspecting.homeToward(
                    ball.getDeltaMovement(), ball.position(), ball.magnetTarget.position()));
        }

        // 玩家与生物热量：先把范围内的目标加热（衰退由 BallHeatHandler 统一处理）
        heatNearbyEntities(ball, serverLevel);

        // ===== 球自身热量：附近金属方块 + 非掷出者生物装备/手持金属球 + 掷出金属球/金属实体 =====
        float heatFromEntities = 0.0F;
        Entity senseOwner = ball.getOwner();
        for (LivingEntity nearby : ball.nearbyEntities) {
            if (!nearby.isAlive() || nearby.isRemoved() || nearby.level() != serverLevel || nearby == senseOwner) {
                continue;
            }
            heatFromEntities += BallProspecting.senseHeatFromEntity(nearby);
        }
        for (Entity extra : ball.nearbyExtraSenseEntities) {
            if (extra == ball || extra == senseOwner || extra.isRemoved() || extra.level() != serverLevel) {
                continue;
            }
            heatFromEntities += BallProspecting.senseHeatFromEntity(extra);
        }

        float totalGain = ball.nearbyMetalBlocks + heatFromEntities;
        if (totalGain <= 0.0F) {
            return;
        }
        // 【热量积累效率】（作者 2026-10-08 指定）：实际增量 = 基础增量 × (当前速度 / 初速度)。
        //
        // 这修掉了一个历史遗留问题 —— 停在【感应】球也会一直积热。
        // 球停下来后速度为 0，效率也就是 0，于是热量不再增长；飞得越快积得越快。
        // 双向的两个来源（方块侧、生物侧）都乘同一个系数，保持对称。
        // 【感应N】倍率（作者 2026-10-12 指定）：不带或 1 级按原版速度积累，n 级就是 n 倍。
        // 原先这个倍率完全没接进热链 —— sense 只在 tooltip 与切分缩放里出现过。
        ball.addHeat(totalGain * heatEfficiency(ball) * senseMultiplier(ball));

        // 同时给范围内的矿升温：每格每刻 +（1 + 紧邻六面矿物数），攒到阈值会被炸开。
        // 这里只负责升温，降温与爆破交给 BallHeatHandler 的世界 tick —— 球飞走后余热也该继续散
        ProspectingHeatData heatData = ProspectingHeatData.get(serverLevel);
        long gameTime = serverLevel.getGameTime();
        int heatedOres = 0;
        boolean heatTick = gameTime % 5L == 0L;
        for (BlockPos ore : ball.nearbyOres) {
            if (!heatTick) {
                break;
            }
            if (heatedOres >= 256) {
                break;
            }
            if (!serverLevel.isLoaded(ore)) {
                continue;
            }
            heatedOres++;
            // 顺手记下加热者：矿物被烤熟是在世界 tick 里结算的，那时候球早飞走了，
            // 只有现在把「谁干的」写进去，成就「这真的科学吗？」才知道该发给谁。
            // 怪物烤熟的不记（它没有成就页），统一留空串。
            String heater = ball.getOwner() instanceof Player heaterPlayer
                    ? heaterPlayer.getStringUUID() : "";
            heatData.addHeat(ore, 5.0F * (1.0F + BallProspecting.countNeighborOres(serverLevel, ore))
                            * heatEfficiency(ball) * senseMultiplier(ball),
                    gameTime, heater);
        }


        // 攒到「融化」阈值就化掉（雪球类默认 200）；没配融化的球不会被热量搞没
        BallBehavior.BallProfile profile = ball.profile();

        // 诊断：带【熔融】的球，热量每跨过 100 点记一条 ——
        // heat 是实体内部字段（不进 NBT、不同步客户端），想让作者「看看攒到多少了」只能靠日志。
        // 用「档位」而不是「每刻」来打，一条日志对应 100 点，既看得到过程也不会刷屏。
        if (profile.hasMolten()) {
            int milestone = (int) (ball.heat / BallPhysicsCore.HEAT_DIAG_STEP);
            if (milestone != ball.heatDiagMilestone) {
                ball.heatDiagMilestone = milestone;
                RotationCraft.LOGGER.info("[ball] {} 热量 {} / {}（邻近金属矿 {} 格）",
                        net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(ball.getItem().getItem()),
                        ball.heat, profile.moltenThreshold(), ball.nearbyMetalBlocks);
            }
        }

        // 【融化】触发概率（当前 100% 必触发；以后调这个常量即可）
        if (!ball.isPhantomReplay() && !profile.hasHeatResistant()
                && profile.hasMelt() && ball.heat >= profile.meltThreshold()) {
            melt(ball, serverLevel);
        }

        // 【引雷】—— 空心铜球：热量攒够阈值就释放一次雷电，并<b>清空自身热量</b>。
        //
        // 和【融化】并列放在这里判断 —— 两者都是热量系词条，区别是
        // 融化让自己消失，引雷把自己打出去（球留着，热量清零重新攒）。
        // 【引雷】触发概率（当前 100% 必触发；以后调这个常量即可）
        if (profile.hasThunder()) {
            if (shouldTriggerThunder(ball.heat, profile.thunderThreshold(), ball.thunderTriggeredAtFull)) {
                ball.thunderTriggeredAtFull = true;
                ball.tryClearHeat();
                BallThunder.release(serverLevel, ball, ball.piercesArmor());
            }
            if (ball.heat < profile.thunderThreshold()) {
                ball.thunderTriggeredAtFull = false;
            }
        }
    }

    /**
     * 给范围内的目标加热 —— <b>玩家与生物一视同仁</b>（作者指定），
     * 但<b>投掷者本人除外</b>：热量机制不该烧到使用者自己。
     *
     * <p>穿/持金属装备 → 每件每刻 +1（全套铁甲 4 点、再加把铁剑 5 点）；
     * 热量超过阈值就把目标点着，每刻续燃直到热量降回去。
     * 僵尸、骷髅戴着铁头盔一样会被烤。
     * 注意这里只负责「加热」，脱离检测后的自然消退在
     * {@code BallHeatHandler} 的实体 tick 事件里统一做 —— 否则球一消失热量就永远留着。</p>
     */
    static void heatNearbyEntities(BallPhysicsCore ball, ServerLevel serverLevel) {
        Entity owner = ball.getOwner();
        for (LivingEntity living : ball.nearbyEntities) {
            if (!living.isAlive() || living.isRemoved() || living.level() != serverLevel) {
                continue;
            }
            // 使用者自己不吃这套（作者指定）
            if (living == owner) {
                continue;
            }
            int metal = BallProspecting.countMetalEquipment(living);
            if (metal <= 0) {
                continue; // 没穿金属的不吃这套，交给衰退逻辑
            }
            living.setData(ModAttachments.LAST_HEATED_TICK.get(), living.tickCount);

            float heat = living.getData(ModAttachments.PROSPECTING_HEAT.get())
                    + metal * heatEfficiency(ball) * senseMultiplier(ball);
            living.setData(ModAttachments.PROSPECTING_HEAT.get(), heat);

            if (heat > Config.heatPlayerIgnite()) {
                living.igniteForTicks(20);
            }
        }
    }

    /**
     * 「融化」：热量攒到阈值时球化掉（雪球类默认 200）。
     *
     * <p>作者指定：感应球积攒的热量到顶不是「炸开」而是<b>融化</b> ——
     * 毕竟是雪做的球。这里走雪片粒子 + 积雪破碎音，然后<b>必掉</b>
     * {@link BallProspecting#BURST_NUGGETS} 个铁粒（这是「探寻」能力本来就有的回报，
     * 保持不变），最后走常规碎裂流程收尾。</p>
     */
    static void melt(BallPhysicsCore ball, ServerLevel serverLevel) {
        serverLevel.sendParticles(ParticleTypes.SNOWFLAKE,
                ball.getX(), ball.getY() + ball.getBbHeight() * 0.5D, ball.getZ(),
                12, 0.25D, 0.25D, 0.25D, 0.02D);
        serverLevel.playSound(null, ball.getX(), ball.getY(), ball.getZ(),
                SoundEvents.SNOW_BREAK, SoundSource.NEUTRAL, 0.8F, 1.2F);
        ball.spawnAtLocation(serverLevel,
                new ItemStack(Items.IRON_NUGGET, Config.prospectBurstNuggets()), 0.1F);
        ball.burst();
    }

    /**
     * <b>【尖啸】整合用</b>：【感应】在尖啸轨迹里参与一次积热（作者 2026-10-16 要求）。
     *
     * <p>积热效率就是 {@code 速度 / physicalVelocity()}（见 {@link #heatEfficiency}）——
     * 尖啸把速度拉到极大时，这一步自然就是<b>满效率</b>：自身与范围内满足条件的金属目标
     * 一次吃满热量。直接复用正常的 {@link #prospectingTick}，不另写一套公式。</p>
     */
    static void shriekStep(BallPhysicsCore ball) {
        if (!(ball.level() instanceof ServerLevel level) || !ball.profile().hasSense()) {
            return;
        }
        prospectingTick(ball);
    }
}
