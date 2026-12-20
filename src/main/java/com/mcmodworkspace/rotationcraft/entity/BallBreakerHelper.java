package com.mcmodworkspace.rotationcraft.entity;

import com.mcmodworkspace.rotationcraft.Config;
import com.mcmodworkspace.rotationcraft.ServerProtectionGuard;

import com.mcmodworkspace.rotationcraft.BallBreakerTier;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;

/**
 * <b>【破坏王】掘进与寻路</b>（作者 2026-12-20 从 {@link BallPhysicsCore} 抽出，纯搬家）。
 *
 * <p>只做两件事：</p>
 * <ol>
 *   <li>{@link #aimAheadOfMotion} —— 沿真实运动方向找「路径上的下一块方块」；</li>
 *   <li>{@link #breakerHit} —— 砸掉它（碎块 → 扣耐久 → 降速），额度用完就收手。</li>
 * </ol>
 *
 * <p>挖掘力的判定统一走 {@link BallBreakerTier}，本类不自己判等级。</p>
 */
public final class BallBreakerHelper {

    private BallBreakerHelper() {
    }

    /** 沿运动方向最多往前扫多少格找「路径上的下一块方块」 */
    static final double BREAKER_SCAN_MAX = 4.0D;

    /** 每砸一块保留多少速度（0.85 = 掉 15%，作者要求保留） */
    static final double BREAKER_SPEED_RETAIN = 0.85D;

    /**
     * <b>【破坏王】：砸掉运动路径上的下一块方块</b>。
     *
     * <p>三件事按顺序做：<b>碎块 → 扣耐久 → 降速</b>（并消耗一次【破坏王】额度）；降速之后如果掉到静止阈值以下，
     * 就把 {@code breakerUsed} 立起来 —— 从此不再破坏，让球按正常流程落定。</p>
     *
     * <p><b>两个刻意的取舍</b>（作者没细说，这里按「最符合直觉」定）：</p>
     * <ul>
     *   <li><b>方块正常掉落</b>（{@code destroyBlock(pos, true)}）——
     *       「砸碎东西」的常规语义就是碎块掉出来；如果不想让它变成挖矿神器，说一声改成不掉落</li>
     *   <li><b>硬度为负的方块砸不动</b>（基岩 / 结界方块那种 {@code getDestroySpeed < 0}）——
     *       原版把这些定义为「不可破坏」，球不该绕过它</li>
     * </ul>
     *
     * <p>砸掉的是<b>运动路径上的下一块方块</b>；没砸掉（额度用完 / 硬度 &lt; 0 /
     * 挖掘力不够）就返回 false，走正常的反弹流程。</p>
     *
     * @return <b>true 表示真的砸掉了</b> —— 调用方据此决定「不反弹、继续飞」。
     */
    static boolean breakerHit(BallPhysicsCore ball, ServerLevel level, BlockHitResult hit) {
        // ===== 破坏目标是「运动路径上的**下一块方块**」，既不是当前命中格、也不是固定往前一格 =====
        //
        // ⚠️ 作者 2026-10-10 指定并**更正过措辞**：「破坏路径上的下一块方块，
        //    不是破坏路径上的下面一块方块」。所以这里是**沿运动方向往前扫，
        //    找第一块真正挡路的方块** —— 球飞得快时正前方那一格往往还是空气，
        //    固定往前一格会扑空。具体见 aimAheadOfMotion。
        // 路径上扫不到方块（整段都是空气）就什么都不砸
        if (!Config.allowBreaker()) {
            return false;
        }
        BlockPos pos = aimAheadOfMotion(ball, level);
        if (pos == null) {
            return false;
        }
                if (!level.isLoaded(pos)) {
            return false;
        }
        BlockState state = level.getBlockState(pos);
        if (state.isAir()) {
            return false;
        }
        // 【破坏王】的挖掘力 = **组件里最高镐材质等级 − 1**（作者 2026-12-08）。
        // 完整钻石球 / 含钻石组合球 = 铁镐级；木球金球 = 空手级；基岩之类的硬度 < 0
        // 由 BallBreakerTier.canBreak 内部兜住，这里不再重复判。
        // 第三方模组可通过 BallBreakerTier 注册高于下界合金的等级，零改代码接入。
        if (!BallBreakerTier.canBreak(level, pos, state, ball.getItem())) {
            return false;
        }
        if (!ServerProtectionGuard.canBreakBlock(level, pos, ball.getOwner(), ball.isFromDispenser())) {
            return false;
        }
        if (!level.destroyBlock(pos, true)) {
            return false;   // 被别的机制挡下了（保护区 / 事件取消），不扣耐久也不减速
        }

        ball.consumeDurability("破坏王");

        // 额度 -1（作者指定的【破坏王10】：一共只有 10 次机会）
        ball.breakerUsed++;

        Vec3 scaled = ball.getDeltaMovement().scale(BREAKER_SPEED_RETAIN);
        ball.setDeltaMovement(scaled);
        // 26.3：原版把 hurtMarked 字段删了；速度变了要立刻同步给客户端，
        // 用 26.3 的 needsSync（public 字段）代替原来那句 hurtMarked = true。
        ball.needsSync = true;

        // 撞不动了 —— 收手，剩下的交给正常的静止流程。
        // 这里把额度一次性用光，等价于「从此不再破坏」。
        //
        // 每砸一块掉 15% 速度（BREAKER_SPEED_RETAIN = 0.85，作者要求保留）——
        // 所以连续开路几块之后球自然会慢下来，这时就该收手了。
        if (scaled.lengthSqr() < BallPhysicsCore.SETTLE_SPEED_SQR) {
            ball.breakerUsed = ball.profile().breaker();
        }
        return true;
    }

    /**
     * 找<b>运动路径上的下一块方块</b>。
     *
     * <p>⚠️ 作者 2026-10-10 更正过措辞：「破坏<b>路径上的下一块方块</b>，
     * 不是<b>路径上的下面一块</b>方块」。也就是 —— 沿运动员方向往前<b>扫</b>，
     * 找**第一块真正挡路的方块**，而不是「固定往前一格」。</p>
     *
     * <p>为什么不能固定往前一格：球飞得快时，正前方那一格往往还是空气 ——
     * 固定一格会扑空，然后退回命中格，等于又变成「砸自己贴着的那一格」。</p>
     *
     * @return 路径上第一块非空气方块的坐标；速度几乎为零、或整段都是空气时返回 {@code null}
     */
    static BlockPos aimAheadOfMotion(BallPhysicsCore ball, ServerLevel level) {
        Vec3 velocity = ball.getDeltaMovement();
        if (velocity.lengthSqr() < 1.0E-6D) {
            return null;
        }
        // ===== 怎么找「路径上的下一块方块」=====
        //
        // ⚠️ 走**原版射线**（{@link ClipContext}），不要自己 normalize 速度后按步长采点：
        //
        //   · 直接用 normalize(velocity)：球一被重力拽着下落，方向就朝下 →
        //     整颗球只会「径直向下挖方块」（作者 2026-10-10 报过）。
        //   · 改成纯水平方向：平飞略向下时又**挖不到斜下方的方块**（作者接着报的）。
        //   · 射线一次就同时解决了这两件事 —— 它沿**真实运动方向**走，
        //     斜向下自然命中斜下方的方块，而且自动跳过空气、直接给到第一块挡路的方块。
        //
        // ⚠️ 最后一个参数是 **CollisionContext**，不是 Entity —— 传 null 会 NPE
        //    （见 BallIlluminate.findGroundY 那次崩服）。
        Vec3 from = ball.position();
        Vec3 to = from.add(velocity.normalize().scale(BREAKER_SCAN_MAX));
        BlockHitResult hit = level.clip(new net.minecraft.world.level.ClipContext(
                from, to, net.minecraft.world.level.ClipContext.Block.COLLIDER,
                net.minecraft.world.level.ClipContext.Fluid.NONE,
                CollisionContext.empty()));
        if (hit.getType() == HitResult.Type.MISS) {
            return null;
        }
        BlockPos pos = hit.getBlockPos();
        return level.getBlockState(pos).isAir() ? null : pos;
    }
}
