package com.mcmodworkspace.rotationcraft.entity;

import com.mcmodworkspace.rotationcraft.BallHostility;

import com.mcmodworkspace.rotationcraft.BallIlluminate;
import com.mcmodworkspace.rotationcraft.Config;
import com.mcmodworkspace.rotationcraft.ModAdvancements;
import com.mcmodworkspace.rotationcraft.ModAttachments;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * <b>【智慧 N】索敌与飞行转向</b>（作者 2026-12-20 从 {@link BallPhysicsCore} 抽出，纯搬家）。
 *
 * <p>负责「找目标 → 锁定 → 转向」这条链，外加发光目标的特殊待遇：</p>
 * <ul>
 *   <li>严格三档优先级（红光敌对 &gt; 其它发光 &gt; 普通），档位优先于距离；</li>
 *   <li>发光目标<b>锁定时不扣次数</b>，留到命中时一次性消耗并放大伤害；</li>
 *   <li>400 刻硬上限防止「咬住不放」。</li>
 * </ul>
 *
 * <p>所有状态字段（{@code wisdomUsesLeft} 等）仍留在 {@link BallPhysicsCore} 里 ——
 * 本类是纯函数工具，不持有状态。</p>
 */
public final class BallWisdomHelper {

    private BallWisdomHelper() {
    }

    /** 这颗球是否带【智慧】词条（供 {@code BallExtraTraits} 判断「尖啸至少要拐几段」） */

    /**
     * 统一候选目标优先级：未击中过 > 三档发光 tier > 距离更近 > 敌对生物优先。
     */
    /** 原版 LivingEntity.hurtServer 仅在 invulnerableTime > 10 时拦截伤害（20→11 为无敌帧，<=10 可正常受伤） */
    public static final int INVULNERABLE_FRAME_THRESHOLD = 10;

    /** 候选目标当前是否不处于原版无敌帧 */
    public static boolean isNotInInvulnerableFrame(int invulnerableTime) {
        return invulnerableTime <= INVULNERABLE_FRAME_THRESHOLD;
    }

    static boolean isNotInInvulnerableFrame(LivingEntity entity) {
        return entity != null && isNotInInvulnerableFrame(entity.getInvulnerableTime());
    }

    /**
     * 统一候选目标优先级：不处于无敌帧 > 未击中过 > 三档发光 tier > 距离更近 > 敌对生物优先。
     */
    public static boolean isBetterCandidate(
            boolean candidateNotInIFrame, boolean candidateUnhit, int candidateTier, double candidateDistance, boolean candidateHostile,
            boolean bestNotInIFrame, boolean bestUnhit, int bestTier, double bestDistance, boolean bestHostile) {
        if (candidateNotInIFrame != bestNotInIFrame) {
            return candidateNotInIFrame;
        }
        if (candidateUnhit != bestUnhit) {
            return candidateUnhit;
        }
        if (candidateTier != bestTier) {
            return candidateTier > bestTier;
        }
        if (candidateDistance != bestDistance) {
            return candidateDistance < bestDistance;
        }
        return candidateHostile && !bestHostile;
    }

    /** 旧 8 参重载（向后兼容）：默认双方都不处于无敌帧 */
    public static boolean isBetterCandidate(
            boolean candidateUnhit, int candidateTier, double candidateDistance, boolean candidateHostile,
            boolean bestUnhit, int bestTier, double bestDistance, boolean bestHostile) {
        return isBetterCandidate(
                true, candidateUnhit, candidateTier, candidateDistance, candidateHostile,
                true, bestUnhit, bestTier, bestDistance, bestHostile);
    }

    static boolean hasWisdom(BallPhysicsCore ball) {
        return ball.profile().wisdom() > 0;
    }

    /**
     * 【尖啸】轨迹修正链里<b>【智慧】那一位</b>用：从给定点找 10 格内最近的目标，返回朝它的单位向量。
     *
     * <p>⚠️ 由 {@code BallExtraTraits.steerWisdom}（一个 {@code ShriekPathModifier} 实现）调用，
     * 不再是写死在 {@code shriek()} 里的专用钩子 —— 作者 2026-10-17 指定「要接口不要专用钩子」，
     * 以后任何会改轨迹的词条都往那条修正链里登记一份即可。</p>
     *
     * <p>判据与 {@link #tryWisdomLock} 一致（10 格内、活着、非旁观、非主人、敌人或仇恨中的中立），
     * 只是搜索中心换成传入的 {@code point}。</p>
     *
     * @return 朝目标的单位向量；<b>锁不到目标时返回 {@code null}</b>（表示「这一位不干预」）
     */
    static Vec3 steerToward(BallPhysicsCore ball, Vec3 point) {
        // ⚠️⚠️ **判据不能写 `wisdomUsesLeft <= 0`**（作者 2026-10-17 报「【智慧】还是不能影响轨迹」）。
        //
        //    时间线（三个行号摆在一起就看出来了）：
        //      · `wisdomUsesLeft` 的初值是 **-1**（表示「还没初始化」）；
        //      · 它在 **`ballTickPost()`** 的智慧块里才被设成 `profile().wisdom()`；
        //      · 而【尖啸】的 `shriek()` 在 **`ballTickPre()`** 里就被调用了 ——
        //        **那时 `wisdomUsesLeft` 还是 -1**。
        //    于是 `<= 0` 把「未初始化」当成了「次数用完」，只在第一次就返回 null，
        //    转向永远不生效（轨迹永远走直线）。
        //
        //    正确语义：-1 = 未初始化（当作「有次数、可用」）；0 = 真的用完了（不干预）。
        // ⚠️ 统一走 canSeek()：-1 表示还没初始化（尖啸在 ballTickPre 里算轨迹时就是它），
        //    不能当成「次数用完」—— 详见那个方法的说明。
        if (!canSeek(ball)) {
            return null;
        }
        if (!(ball.level() instanceof ServerLevel steerLevel)) {
            return null;
        }
        LivingEntity best = null;
        // 严格三档优先级（与 tryWisdomLock 同口径，作者 2026-12-08）
        int bestTier = -1;
        double bestDistance = Double.MAX_VALUE;
        double wisdomRange = Config.wisdomRadius();
        AABB box = new AABB(point, point).inflate(Config.wisdomRadius());
        for (LivingEntity candidate : steerLevel.getEntitiesOfClass(LivingEntity.class, box)) {
                        if (candidate.level() != ball.level()
                    || !(ball.level() instanceof net.minecraft.server.level.ServerLevel guardLevel)
                    || !guardLevel.isLoaded(candidate.blockPosition())
                    || candidate.position().distanceToSqr(ball.position())
                            > Math.pow(Math.max(64.0D, Config.wisdomRadius() * 2.0D), 2)) {
                continue;
            }
            if (candidate == ball.getOwner() || candidate == ball.getVehicle()) {
                continue;
            }
            if (!candidate.isAlive() || candidate.isSpectator() || !isTarget(ball, candidate)) {
                continue;
            }
            double distance = point.distanceTo(candidate.position());
            // 硬半径：超出 wisdomRadius 的一律不参与（档位优先也不能突破射程）
            if (distance > wisdomRange) {
                continue;
            }
            int tier = targetTier(candidate);
            boolean better = best == null || isBetterCandidate(
                    isNotInInvulnerableFrame(candidate), !ball.hasWisdomHit(candidate), tier, distance, BallHostility.isHostile(candidate),
                    isNotInInvulnerableFrame(best), !ball.hasWisdomHit(best), bestTier, bestDistance, BallHostility.isHostile(best));
            if (better) {
                bestTier = tier;
                bestDistance = distance;
                best = candidate;
            }
        }
        if (best == null) {
            return null;
        }
        Vec3 to = best.position().add(0.0D, best.getBbHeight() * 0.5D, 0.0D).subtract(point);
        return to.lengthSqr() < 1.0E-6D ? null : to.normalize();
    }

    /**
     * 【智慧】的扫描与锁定。
     *
     * <p>找的是「最近的一个合格目标」：
     * <b>敌对生物</b>（实现了原版 {@link Enemy}），或<b>正处于仇恨中的中立生物</b>
     * （有 {@code getTarget()}）。后者是按作者的说法「处于仇恨中」——
     * 也就是「你打了它、它记恨了谁」，而不是路过的猪牛羊。</p>
     *
     * <p>「没有方块遮挡可以直接抵达」用一次方块射线判定：从球心到目标胸口，
     * 全程不碰到碰撞体才算通。这样隔墙的怪不会被锁。</p>
     *
     * <p>锁定后<b>保留当前速度大小、只换方向</b> —— 球飞得快的还是快，
     * 不会因为锁定突然减速或加速。</p>
     */
    /** 速度自适应重锁间隔：低速保持配置值；高速按 (半径*0.4)/速度 缩短并夹在 [1, 配置值] */
    public static int effectiveRelockInterval(double speed, int configuredInterval, double wisdomRadius) {
        int configured = Math.max(1, configuredInterval);
        if (speed <= 0.6D || wisdomRadius <= 0.0D) {
            return configured;
        }
        int scaled = (int) Math.floor((wisdomRadius * 0.4D) / speed);
        if (scaled < 1) {
            return 1;
        }
        return Math.min(scaled, configured);
    }

    /** 点 p 到线段 [segStart, segEnd] 的最短距离平方（两端点重合时退化为点距平方） */
    public static double pointToSegmentDistanceSqr(Vec3 p, Vec3 segStart, Vec3 segEnd) {
        if (p == null || segStart == null || segEnd == null) {
            return Double.MAX_VALUE;
        }
        double abx = segEnd.x - segStart.x;
        double aby = segEnd.y - segStart.y;
        double abz = segEnd.z - segStart.z;
        double denom = abx * abx + aby * aby + abz * abz;
        if (denom < 1.0E-12D) {
            return p.distanceToSqr(segStart);
        }
        double t = ((p.x - segStart.x) * abx + (p.y - segStart.y) * aby + (p.z - segStart.z) * abz) / denom;
        t = Math.max(0.0D, Math.min(1.0D, t));
        double cx = segStart.x + abx * t;
        double cy = segStart.y + aby * t;
        double cz = segStart.z + abz * t;
        double dx = p.x - cx;
        double dy = p.y - cy;
        double dz = p.z - cz;
        return dx * dx + dy * dy + dz * dz;
    }

    /** 已锁定目标在高速飞行/反弹折返期间的追踪保持距离（受上限封顶） */
    public static double effectiveChaseRange(double wisdomRadius, double speed) {
        return Math.min(Math.max(64.0D, wisdomRadius * 2.0D),
                Math.max(wisdomRadius * 1.5D, wisdomRadius + Math.max(0.0D, speed) * 3.0D));
    }

    static void tryWisdomLock(BallPhysicsCore ball) {
        // 不再有「只在前 40 刻搜索」的硬窗口 —— 只靠上面的重锁间隔限流，
        // 否则球飞过 2 秒后就永远不再识别新目标。
        if (!(ball.level() instanceof ServerLevel level)) {
            return;
        }

        // ===== 怪物持有的【智慧】球：目标与持有者一致（作者 2026-10-07 指定）=====
        //
        // 玩家扔的时候是「自己找最近的敌人」，而怪物扔的时候不该各找各的 ——
        // 它该打谁就打谁。这样一群怪朝你扔【智慧】球时不会散开去打别人。
        if (ball.getOwner() instanceof Mob ownerMob && ownerMob.getTarget() != null) {
            LivingEntity mobTarget = ownerMob.getTarget();
            // 目标可能刚死、或者隔着墙 —— 那就退回下面的通用扫描
            if (mobTarget.isAlive() && !mobTarget.isSpectator()
                    && mobTarget != ball.getOwner()
                    && clearPathTo(ball, level, mobTarget)) {
                lockOnto(ball, mobTarget);
                return;
            }
        }

        LivingEntity best = null;
        // ===== 严格三档优先级（作者 2026-12-08）=====
        //
        // 档位从高到低：红光敌对(2) > 其它发光(1) > 普通(0)。
        // **档位优先于距离** —— 远处一只红光也会压过近处一堆不发光的目标；
        // 同档内才按真实距离比，同档同距时原生 Enemy 优先（比「有仇恨的中立怪」更值得打）。
        int bestTier = -1;
        double bestDistance = Double.MAX_VALUE;
        // AABB 只是粗筛（立方体）。真正的「10 格内」由下面那句
        // `distance < bestDistance` 保证 —— bestDistance 的初值就是 WISDOM_RADIUS，
        // 所以超出半径的候选即使进了循环也选不中。这里保持原写法，
        // 只是把这条隐含约束写在注释里，免得以后有人以为它是立方体范围。
        Vec3 segStart = ball.tickTickStartPos != null ? ball.tickTickStartPos : ball.position();
        Vec3 segEnd = ball.position();
        AABB box = new AABB(segStart, segEnd).inflate(Config.wisdomRadius());
        double wisdomRangeSqr = Config.wisdomRadius() * Config.wisdomRadius();

        for (LivingEntity candidate : level.getEntitiesOfClass(LivingEntity.class, box)) {
            if (ball.isInEntityRehitCooldown(candidate)) {
                continue;
            }
                        if (candidate.level() != ball.level()
                    || !(ball.level() instanceof net.minecraft.server.level.ServerLevel guardLevel)
                    || !guardLevel.isLoaded(candidate.blockPosition())
                    || candidate.position().distanceToSqr(ball.position())
                            > Math.pow(Math.max(64.0D, Config.wisdomRadius() * 2.0D), 2)) {
                continue;
            }
            if (candidate == ball.getOwner() || candidate == ball.getVehicle()) {
                continue;
            }
            if (!candidate.isAlive() || candidate.isSpectator()) {
                continue;
            }
            if (!isTarget(ball, candidate)) {
                continue;
            }
            // 显式判一次距离，和 bestDistance 那道门槛同义，读起来更直白
            // 线段距离扫描：高速球单刻位移大，仅用终点距离会直接跨过目标附近
            double segDistSqr = pointToSegmentDistanceSqr(
                    candidate.getBoundingBox().getCenter(), segStart, segEnd);
            if (segDistSqr > wisdomRangeSqr
                    && candidate.getBoundingBox().distanceToSqr(ball.position()) > wisdomRangeSqr) {
                continue;
            }
            if (!clearPathTo(ball, level, candidate)) {
                continue;
            }
            double distance = ball.position().distanceTo(candidate.position());
            // 档位严格优先；同档才比距离；同档同距时原生 Enemy 优先
            int tier = targetTier(candidate);
            boolean better = best == null || isBetterCandidate(
                    isNotInInvulnerableFrame(candidate), !ball.hasWisdomHit(candidate), tier, distance, BallHostility.isHostile(candidate),
                    isNotInInvulnerableFrame(best), !ball.hasWisdomHit(best), bestTier, bestDistance, BallHostility.isHostile(best));
            if (better) {
                bestTier = tier;
                bestDistance = distance;
                best = candidate;
            }
        }

        if (best == null) {
            return;
        }
        lockOnto(ball, best);
    }

    /**
     * <b>统一的「【智慧】还能不能索敌」判据</b> —— 凡是要判这个的地方都用它。
     *
     * <p>⚠️⚠️ 为什么必须有这么一个方法（作者 2026-10-17：「改的是那个接口吧，别再只改了这一个」）：
     * {@code wisdomUsesLeft} 有<b>三态</b>，而它被散落地判在好几个地方，一不留神就写错：
     * <ul>
     *   <li><b>-1 = 还没初始化</b> —— 初值。它要到 {@code ballTickPost()} 的智慧块里才被设成
     *       {@code profile().wisdom()}；</li>
     *   <li><b>0 = 次数用完了</b> —— 真的不能索敌；</li>
     *   <li><b>&gt;0 = 还有次数</b> —— 可以索敌。</li>
     * </ul>
     * 而【尖啸】的轨迹是<b>在 {@code ballTickPre()} 里一次算完的</b>，那时字段基本还是 -1。
     * 所以**绝不能写 {@code wisdomUsesLeft > 0} 或 {@code <= 0}** —— 那会把「未初始化」当成「用完」，
     * 转向永远不生效。</p>
     *
     * @return {@code true} 表示这颗球带【智慧】、且次数还没用完（-1 按「可用」算）
     */
    static boolean canSeek(BallPhysicsCore ball) {
        return ball.profile().wisdom() > 0 && ball.wisdomUsesLeft != 0;
    }

    /**
     * 【智慧x】是否还在追踪中（次数未耗尽）。
     *
     * <p>追踪期间这颗球<b>不受重力</b>、也<b>不被【空气动力球】回收</b> ——
     * 它会一直追到把「机会」用完为止（作者 2026-10-09 指定）。</p>
     *
     * <p>⚠️ 注意这里与 {@link #canSeek} 的差别：这里问的是「<b>正在追踪中</b>」，
     * 而「未初始化（-1）」并不算在追踪（球刚出手、还没走过 tick），所以仍然要求 {@code > 0}。</p>
     */

    /** 失重判定：锁定中(含最后一次)保持无重力；释放后 uses==0 立刻恢复重力 */
    public static boolean shouldDisableGravity(
            boolean hasActiveLock, boolean targetGlowing,
            int usesLeft, int maxUses, boolean glowChasing,
            int noTargetTicks, int giveUpTicks) {
        boolean tracked = hasActiveLock || targetGlowing || usesLeft < maxUses;
        boolean stillHunting = hasActiveLock || glowChasing || noTargetTicks < giveUpTicks;
        return tracked && (usesLeft > 0 || hasActiveLock) && stillHunting;
    }

    /** 追踪速度保底：低速反弹后自动拉升至 [0.85, 1.25]，高速球不被压低 */
    public static double effectiveTrackingSpeed(double currentSpeed, double basePhysicalVelocity) {
        double minTrackSpeed = Math.max(0.85D,
                Math.min(1.25D, Math.max(0.0D, basePhysicalVelocity) * 0.85D));
        return Math.max(currentSpeed, minTrackSpeed);
    }

    static boolean stillTracking(BallPhysicsCore ball) {
        return ball.profile().wisdom() > 0
                && (ball.wisdomUsesLeft > 0 || ball.wisdomLockedTargetId != null);
    }

    /**
     * <b>【尖啸】整合用</b>：【智慧】在尖啸轨迹里参与一次索敌（作者 2026-10-16 要求）。
     *
     * <p>【尖啸】把整条轨迹一次算完，球的正常 tick 不再跑，于是【智慧】原本根本来不及索敌。
     * 这里让尖啸的每一段都问一次「有没有可锁的目标」：锁到就 <b>改写航向</b>，
     * 于是轨迹自己拐向目标 —— 也就是作者描述的「直线飞出 → 空中索敌转向 → 延伸一段后再拐回来」。</p>
     *
     * <p>复用 {@link #tryWisdomLock} 本体（它只找目标 + 调 {@code lockOnto}，观感与正常飞行一致），
     * 通过「次数有没有被扣」判断这次到底锁没锁到 —— 与球自己的重锁循环同一套判据。</p>
     *
     * @return true 表示这次锁到了目标（航向已被改写）
     */
    static boolean shriekStep(BallPhysicsCore ball) {
        // ⚠️ 用统一判据 canSeek()，别再手写 `wisdomUsesLeft <= 0`
        //    （-1 = 未初始化，会被误判成「用完」，见那个方法的说明）。
        if (!canSeek(ball)) {
            return false;
        }
        ball.wisdomLockedThisRound = false;
        tryWisdomLock(ball);
        return ball.wisdomLockedThisRound;
    }

    /**
     * 锁定到指定目标 —— 把速度改成朝它飞。
     *
     * <p>瞄<b>胸口</b>高度而不是脚底：不然贴地球飞过去会从腿边擦过。</p>
     *
     * <p><b>保留当前速度大小、只换方向</b> —— 球飞得快的还是快，
     * 不会因为锁定突然减速或加速。</p>
     */
    static void lockOnto(BallPhysicsCore ball, LivingEntity target) {
        // 【智慧N】每次成功锁定扣一次 —— 扣到 0 就不再追踪
        // （作者 2026-10-09：数值代表可追踪次数，消耗完就不再锁定）
        // ===== 发光目标的两条特殊待遇（作者 2026-11-27）=====
        boolean glowing = isGlowing(target);
        ball.wisdomTargetGlowing = glowing;
        ball.wisdomLockedTargetId = target.getUUID();
        ball.wisdomLockedTicks = 0;
        ball.wisdomLockedBlockedTicks = 0;
        if (glowing) {
            // ⚠️ 只在**换成另一个目标**时重置计时 —— 同一个目标反复重锁必须保持累计，
            //    否则 400 刻的硬上限永远触发不到（那就是「咬住不放」）。
            if (!target.getUUID().equals(ball.wisdomGlowChaseTargetId)) {
                ball.wisdomGlowChaseTargetId = target.getUUID();
                ball.wisdomGlowChaseTicks = 0;
            }
        } else {
            // 锁到不发光的目标 ⇒ 这一趟的「发光必中」不再成立，计时与目标一并清掉
            ball.wisdomGlowChaseTargetId = null;
            ball.wisdomGlowChaseTicks = 0;
        }
        ball.wisdomLockedThisRound = true;
        // 次数：**发光目标不在这里扣** —— 按作者规格，它要留到「命中时一次性消耗全部剩余次数」。
        // 不发光的目标照旧「锁一次扣一次」。
        if (!glowing && ball.wisdomUsesLeft > 0) {
            ball.wisdomUsesLeft--;
        }
        // 命中后设一段宽限期：这期间不做静止判定，免得被按在地上滑行
        ball.wisdomHitGrace = Config.wisdomHitGraceTicks();

        // 【智慧】成就：首次触发锁定 —— 记在**投掷者**头上（怪物扔的不算，
        // 它没有成就页；作者给出的文案也是给玩家看的）
        if (ball.getOwner() instanceof Player wisdomOwner) {
            ModAdvancements.award(wisdomOwner, ModAdvancements.WISDOM);
        }

        // 【智慧】瞄**上半身**（作者 2026-10-09 指定）—— 原来的 0.5 是身体中部，
        // 锁定瞬间几乎没有抬升动作，看起来不像「抬头锁定」。
        // 取 0.8 倍身高（接近胸部/头部），锁定时会有一个明显的上抬。
        Vec3 aim = target.position().add(0.0, target.getBbHeight() * 0.8, 0.0);
        Vec3 direction = aim.subtract(ball.position());
        if (direction.lengthSqr() < 1.0E-6) {
            return;
        }
        // 【智慧】的锁定 = **只把方向转向目标，速度大小原样保留**。
        //
        // ⚠️ 这里**不要**加任何「向上抬升」之类的人为修正。
        //    作者 2026-10-09 明确：智慧就该是「反弹之后保留速度、无视重力、让球自己飞」——
        //    球在追踪期间本来就不吃重力（见 tick 里的三段式），它会自然保持高度飞过去。
        //    我之前加的上抬分量反而是「直接往天上飞」的元凶，已删除。
        double speed = effectiveTrackingSpeed(ball.getDeltaMovement().length(), ball.profile().physicalVelocity());
        ball.setDeltaMovement(direction.normalize().scale(speed));
        ball.needsSync = true;
    }

    /** 每刻对已锁定目标的持续制导（绝不重复扣 wisdomUsesLeft） */
    static void steerLockedTarget(BallPhysicsCore ball, ServerLevel level) {
        java.util.UUID lockedId = ball.wisdomLockedTargetId;
        if (lockedId == null) {
            return;
        }
        Entity e = level.getEntity(lockedId);
        if (!(e instanceof LivingEntity target)) {
            releaseLock(ball);
            return;
        }
        if (!target.isAlive() || target.isSpectator() || target.level() != ball.level()
                || !level.isLoaded(target.blockPosition())
                || ball.isInEntityRehitCooldown(target) || !isTarget(ball, target)) {
            releaseLock(ball);
            return;
        }
        ball.wisdomLockedTicks++;
        double speed = effectiveTrackingSpeed(ball.getDeltaMovement().length(), ball.profile().physicalVelocity());
        double dist = target.position().distanceTo(ball.position());
        if (isGlowing(target) || ball.wisdomTargetGlowing) {
            if (ball.wisdomGlowChaseTicks > Config.wisdomGlowChaseMaxTicks()) {
                releaseLock(ball);
                return;
            }
        } else {
            if (ball.wisdomLockedTicks > 60
                    || dist > effectiveChaseRange(Config.wisdomRadius(), speed)) {
                releaseLock(ball);
                return;
            }
        }
        if (!clearPathTo(ball, level, target)) {
            if (++ball.wisdomLockedBlockedTicks > 4) {
                releaseLock(ball);
                return;
            }
        } else {
            ball.wisdomLockedBlockedTicks = 0;
        }
        double leadFactor = Math.min(1.0D, (dist / Math.max(0.6D, speed)) * 0.35D);
        Vec3 aim = target.position().add(0.0D, target.getBbHeight() * 0.8D, 0.0D)
                .add(target.getDeltaMovement().scale(leadFactor));
        Vec3 direction = aim.subtract(ball.position());
        if (direction.lengthSqr() > 1.0E-6D) {
            ball.setDeltaMovement(direction.normalize().scale(speed));
            ball.needsSync = true;
        }
        ball.wisdomNoTargetTicks = 0;
        // 普通目标：按自适应间隔检查是否有更高档发光目标抢占
        if (targetTier(target) == 0) {
            int interval = effectiveRelockInterval(speed, Config.wisdomRelockInterval(), Config.wisdomRadius());
            if (ball.wisdomLockedTicks % interval == 0) {
                LivingEntity better = findHigherTierTarget(ball, level);
            if (better != null && isBetterCandidate(
                    isNotInInvulnerableFrame(better), !ball.hasWisdomHit(better), targetTier(better),
                    ball.position().distanceTo(better.position()), BallHostility.isHostile(better),
                    isNotInInvulnerableFrame(target), !ball.hasWisdomHit(target), targetTier(target),
                    dist, BallHostility.isHostile(target))) {
                lockOnto(ball, better);
            }
            }
        }
    }

    private static void releaseLock(BallPhysicsCore ball) {
        ball.wisdomLockedTargetId = null;
        ball.wisdomLockedTicks = 0;
        ball.wisdomLockedBlockedTicks = 0;
    }

    /** 是否存在 tier>0 的发光目标可供抢占 */
    private static LivingEntity findHigherTierTarget(BallPhysicsCore ball, ServerLevel level) {
        Vec3 start = ball.tickTickStartPos != null ? ball.tickTickStartPos : ball.position();
        Vec3 end = ball.position();
        AABB box = new AABB(start, end).inflate(Config.wisdomRadius());
        double rangeSqr = Config.wisdomRadius() * Config.wisdomRadius();
        LivingEntity best = null;
        int bestTier = 0;
        double bestDist = Double.MAX_VALUE;
        for (LivingEntity candidate : level.getEntitiesOfClass(LivingEntity.class, box)) {
            if (candidate == ball.getOwner() || candidate == ball.getVehicle()
                    || !candidate.isAlive() || candidate.isSpectator()
                    || ball.isInEntityRehitCooldown(candidate) || !isTarget(ball, candidate)) {
                continue;
            }
            int tier = targetTier(candidate);
            if (tier <= 0) {
                continue;
            }
            if (candidate.level() != ball.level()
                    || !level.isLoaded(candidate.blockPosition())) {
                continue;
            }
            double d = pointToSegmentDistanceSqr(candidate.getBoundingBox().getCenter(), start, end);
            if (d > rangeSqr
                    && candidate.getBoundingBox().distanceToSqr(ball.position()) > rangeSqr) {
                continue;
            }
            if (!clearPathTo(ball, level, candidate)) {
                continue;
            }
            double dist = ball.position().distanceTo(candidate.position());
            boolean better = best == null || isBetterCandidate(
                    isNotInInvulnerableFrame(candidate), !ball.hasWisdomHit(candidate), tier, dist, BallHostility.isHostile(candidate),
                    isNotInInvulnerableFrame(best), !ball.hasWisdomHit(best), bestTier, bestDist, BallHostility.isHostile(best));
            if (better) {
                bestTier = tier;
                bestDist = dist;
                best = candidate;
            }
        }
        return best;
    }

    /**
     * 发射者与命中目标是不是「同一阵营」。
     *
     * <p>划分依据是原版的 {@link Enemy} 接口 —— 它是「敌对生物」的标记接口：
     * {@code Monster} 与 {@code Piglin} 系都实现它，而动物、村民、铁傀儡、铜傀儡不实现。</p>
     *
     * <ul>
     *   <li>发射者是敌怪 → 命中敌怪算同阵营（不伤害）</li>
     *   <li>发射者不是敌怪（玩家 / 动物 / 没有发射者） → 命中非敌怪算同阵营</li>
     * </ul>
     *
     * <p>没有发射者时按「玩家阵营」算 —— 无主之球不该误伤村民与动物。</p>
     */
    public static boolean isSameSide(Entity owner, LivingEntity target) {
        boolean ownerHostile = BallHostility.isHostile(owner);
        boolean targetHostile = BallHostility.isHostile(target);
        return ownerHostile == targetHostile;
    }

    /**
     * 这颗生物算不算【智慧】的目标。
     *
     * <p>三个来源：<b>敌对生物</b>（原版 {@link Enemy} 接口，自动涵盖模组生物）、
     * <b>有仇恨目标的中立生物</b>，以及<b>玩家</b>。</p>
     *
     * <p>为什么玩家也算 —— 作者 2026-10-08 报的：怪物拿【智慧】球扔玩家时，
     * 球完全不会锁定。原因是玩家既不是 {@link Enemy}、也不是 {@link Mob}，
     * 在上面两条判据里全部落空。把玩家放进来之后：</p>
     * <ul>
     *   <li>玩家扔的球 —— 自己会被 {@code candidate == getOwner()} 排除，不会自锁</li>
     *   <li>怪物扔的球 —— 锁定最近的玩家，正是想要的行为</li>
     *   <li>玩家之间互扔 —— <b>不再互相锁定</b>，见下面那条改动</li>
     * </ul>
     *
     * <p>⚠️ <b>作者 2026-10-14 改动</b>：玩家掷出的球原先会锁定别的玩家，
     * 但追上去也<b>造不成伤害</b>（PvP 默认关、又没有阵营判定），表现就是
     * 「球追着人犯傻」。现在改成：<b>玩家掷出/射出时不把玩家当目标</b>；
     * <b>怪物持有球时照旧锁玩家</b> —— 那正是它存在的意义。</p>
     */
    static boolean isTarget(BallPhysicsCore ball, LivingEntity entity) {
        if (entity instanceof net.minecraft.world.entity.animal.golem.CopperGolem) {
            return false;
        }
        if (BallHostility.isHostile(entity)) {
            return true;
        }
        if (entity instanceof Player) {
            // 玩家掷出的球不锁玩家；怪物掷出的球照常锁
            return !(ball.getOwner() instanceof Player);
        }
        // 否则「目标刚死、还没重新索敌」的中立怪会被误判成红光档（作者 2026-12-08）。
        // 只判 getTarget() 会让【智慧】去锁「正在帮玩家打僵尸的铁傀儡」和「帮主人咬怪的驯服狼」。
        return ball.level() instanceof ServerLevel sl
                && BallIlluminate.isHostileToOwner(sl, entity, ball.getOwner());
    }

    /**
     * <b>这只生物的「发光」是否属于【智慧】认的发光</b>（作者 2026-12-08）。
     *
     * <p>两种来源都算：</p>
     * <ul>
     *   <li>{@code hasGlowingTag()} —— 光灵箭、命令给的发光标记；</li>
     *   <li>{@code hasEffect(GLOWING)} —— 本模组【照明】刚挂上的那几秒。</li>
     * </ul>
     * <p>⚠️ 只判 {@code hasGlowingTag()} 是不够的：【照明】走的是 {@code addEffect}，
     * 刚挂上的那一瞬间 tag 还是 false —— 那就会漏判一整轮。</p>
     */
    static boolean isGlowing(LivingEntity entity) {
        return entity.hasGlowingTag() || entity.hasEffect(MobEffects.GLOWING);
    }

    /**
     * <b>【智慧】的选目标档位</b>（作者 2026-12-08 定的严格三档）。
     *
     * <ul>
     *   <li>{@code 2} —— 最高档：【照明】标成**敌对 / 有仇恨**的红光目标；</li>
     *   <li>{@code 1} —— 次高档：其它发光目标（光灵箭、【尖啸】、别的模组给的发光）；</li>
     *   <li>{@code 0} —— 普通不发光目标。</li>
     * </ul>
     *
     * <p>档位<b>严格优先</b>于距离：远处一只红光也会压过近处一堆白光。</p>
     */
    static int targetTier(LivingEntity entity) {
        if (!isGlowing(entity)) {
            return 0;
        }
        if (entity.getData(ModAttachments.ILLUMINATE_COLOR.get()) == BallIlluminate.COLOR_HOSTILE) {
            return 2;
        }
        return 1;
    }

    /** 从球心到目标胸口有没有方块挡着 */
    static boolean clearPathTo(BallPhysicsCore ball, ServerLevel level, LivingEntity target) {
        Vec3 from = new Vec3(ball.getX(), ball.getY() + ball.getBbHeight() * 0.5, ball.getZ());
        Vec3 to = new Vec3(target.getX(), target.getY() + target.getBbHeight() * 0.5, target.getZ());
        BlockHitResult hit = level.clip(new ClipContext(
                from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, ball));
        return hit.getType() == HitResult.Type.MISS;
    }
}
