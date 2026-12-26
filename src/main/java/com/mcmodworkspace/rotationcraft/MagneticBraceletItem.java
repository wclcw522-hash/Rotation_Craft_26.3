package com.mcmodworkspace.rotationcraft;

import com.mcmodworkspace.rotationcraft.entity.BallProjectile;
import com.mcmodworkspace.rotationcraft.entity.FlailHeadEntity;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;


/**
 * <b>磁引手环</b>（{@code rotation_craft:magnetic_bracelet}）—— 作者 2026-12-07 指定。
 *
 * <h2>作用一：被动吸引</h2>
 * <p>佩戴时投出的球「回家」的回归速度 <b>+0.20</b>（作者 2026-12-15 由 0.25 调整）：</p>
 * <ul>
 *   <li>球本来<b>不回归</b>（没【空气动力球】也没【忠诚】）⇒ 有效速度 {@code 0.20}，
 *       也就是<b>以标准速度的 1/5</b> 慢慢飘回来；</li>
 *   <li>球本来<b>会回归</b>（基础 {@code 1.0}）⇒ 有效速度 {@code 1.20}，<b>加速回归</b>。</li>
 * </ul>
 *
 * <h2>作用二：长按右键主动吸引（作者 2026-12-15 新增）</h2>
 * <p>长按右键（拉弓动作）会把 {@code traits.misc.magneticBraceletActiveRadius}
 * （默认 <b>32 格</b>）内的球<b>以 0.1 倍回归速度</b>拽过来。蓄力动画借用原版的 {@code BOW}，
 * 与球类蓄力、流星锤蓄力完全一致。</p>
 *
 * <h2>耐久（作者 2026-12-15 新增）</h2>
 * <p>手环有 <b>800</b> 点耐久，可附魔【耐久】与【经验修补】。吸引球会扣耐久：</p>
 * <ul>
 *   <li><b>被动吸引</b>：回归途中按 {@link #shouldDrainDurabilityAtTick} 的节奏扣
 *       （第 1 刻扣首点，之后每 100 刻 1 点）；</li>
 *   <li><b>主动吸引</b>：每颗球<b>各自独立</b>计时扣费（同样走那个节奏）—— 所以吸引 3 颗球就是 3 倍消耗。</li>
 * </ul>
 * <p>全部走原版 {@code ItemStack.hurtAndBreak} —— 自动享受【耐久】的概率免扣、
 * 归零时正常播碎裂音效并销毁。</p>
 *
 * <h2>佩戴位置</h2>
 * <p>副手，或者 Curios 的 <b>手镯 / 手饰 / 戒指</b> 三个槽位之一（⚠️ 不含腰带）。
 * 同时戴多件<b>不叠加</b> —— 判定侧只返回一次。</p>
 *
 * <h2>零硬依赖</h2>
 * <p>本类<b>不</b> import 任何 {@code top.theillusivec4.curios.*}。
 * 所有 Curios 符号都关在 {@link MagneticBraceletCurioAccess} 里，
 * 调用前先过 {@link BallPouchCurios#isLoaded()} —— 没装 Curios 时 JVM 根本不会加载那个类，
 * 不会出现 {@code NoClassDefFoundError}。</p>
 */
public class MagneticBraceletItem extends Item {

    /** 默认加成值（真正取值见 {@code Config.magneticBraceletReturnBonus()}，作者 2026-12-07） */
    public static final double DEFAULT_RETURN_SPEED_BONUS = 0.20D;

    /** 长按右键的最长使用时长（刻）—— 与球类蓄力、流星锤蓄力同一套（借用「使用中」状态） */
    private static final int MAX_USE_TICKS = 72000;

    public MagneticBraceletItem(Properties properties) {
        super(properties);
    }

    /**
     * <b>这个生物身上有没有生效的磁引手环</b>。
     *
     * <p>满足任一即算：</p>
     * <ol>
     *   <li>副手拿着 {@code magnetic_bracelet}；</li>
     *   <li>装了 Curios 且在 {@code bracelet} / {@code hands} / {@code ring} 任一槽位戴着它。</li>
     * </ol>
     *
     * @param wearer 要检查的生物（一般就是射手）
     * @return {@code true} 表示生效
     */
    public static boolean isWornBy(LivingEntity wearer) {
        if (wearer == null) {
            return false;
        }
        // ① 副手（对所有 LivingEntity 都有效，不只是玩家）
        if (isBracelet(wearer.getOffhandItem())) {
            return true;
        }
        // ② Curios 饰品栏 —— 只有玩家才有饰品栏
        if (wearer instanceof Player player && BallPouchCurios.isLoaded()) {
            return MagneticBraceletCurioAccess.isWornInCurios(player);
        }
        return false;
    }

    /**
     * <b>回归速度加成</b> —— 投掷 / 发射路径在出手那一刻调它，把结果写进球实体。
     *
     * <p>⚠️ 这是<b>唯一</b>的对外入口：球实体自己绝不扫描「谁戴了手环」，
     * 只在出手瞬间结算一次（作者明确要求：不做每刻全服扫球）。</p>
     *
     * @return 佩戴了返回配置值（默认 0.20），否则 {@code 0.0D}
     */
    public static double returnSpeedBonus(LivingEntity shooter) {
        // 运行时读配置 —— 绝不能在 static final 里调 Config
        return isWornBy(shooter) ? Config.magneticBraceletReturnBonus() : 0.0D;
    }

    /** 这一叠东西是不是磁引手环 */
    public static boolean isBracelet(ItemStack stack) {
        return stack != null
                && !stack.isEmpty()
                && stack.getItem() instanceof MagneticBraceletItem;
    }

    // ===================== 耐久扣费（作者 2026-12-15） =====================

    /**
     * <b>持续吸引的第 {@code pullTick} 刻是否应扣 1 点耐久</b>。
     *
     * <p>节奏：<b>第 1 刻立刻扣首点</b>（保底至少消耗 1 点 —— 不能白吸），
     * 之后<b>每满 100 刻（5 秒）</b>再扣 1 点。</p>
     *
     * <ul>
     *   <li>吸引 0.2 秒（4 刻）→ 扣 1 点</li>
     *   <li>吸引 5.0 秒（100 刻）→ 扣 1 点</li>
     *   <li>吸引 5.05 秒（101 刻）→ 扣 2 点</li>
     *   <li>吸引 12.5 秒（250 刻）→ 扣 3 点</li>
     * </ul>
     *
     * <p>多颗球并发时各自独立计时、分别扣费（每颗球有自己的 {@code pullTick} 序列）。</p>
     *
     * <p>纯静态 —— 方便单测直接验。</p>
     */
    public static boolean shouldDrainDurabilityAtTick(int pullTick) {
        // 口径已抽到零依赖的 MagneticBraceletDrain（本类继承 Item，类初始化要 MC Bootstrap，
        // 纯单测里调不了这个静态方法 —— 所以真正的判定搬到那边，这里保留为转发）
        return MagneticBraceletDrain.shouldDrainAtTick(pullTick, Config.magneticBraceletDrainIntervalTicks());
    }

    /**
     * <b>扣佩戴中的那件磁引手环的耐久</b>（作者 2026-12-15）。
     *
     * <p>优先级与 {@link #isWornBy} 一致（多件不叠加，只扣生效的那一件）：</p>
     * <ol>
     *   <li>副手是磁引手环 → 扣副手那件；</li>
     *   <li>否则装了 Curios → 委托 {@link MagneticBraceletCurioAccess#damageWornInCurios}；</li>
     *   <li>都没佩戴 → 返回 {@code false}。</li>
     * </ol>
     *
     * @return {@code true} 表示确实扣到了；没有生效的手环时返回 {@code false}
     */
    public static boolean damageWornBracelet(ServerLevel level, LivingEntity wearer, int amount) {
        if (wearer == null || amount <= 0) {
            return false;
        }
        // ① 副手优先（与 isWornBy 的判定顺序一致）
        ItemStack offhand = wearer.getOffhandItem();
        if (isBracelet(offhand)) {
            offhand.hurtAndBreak(amount, wearer, EquipmentSlot.OFFHAND);
            return true;
        }
        // ② Curios 饰品栏
        if (wearer instanceof Player player && BallPouchCurios.isLoaded()) {
            return MagneticBraceletCurioAccess.damageWornInCurios(level, player, amount);
        }
        return false;
    }

    // ===================== 长按右键：主动吸引（作者 2026-12-15） =====================

    /**
     * 开始使用 —— 长按右键把球吸过来。
     *
     * <p>只是把「使用中」状态打开；真正的每刻驱动在 {@link #onUseTick}。</p>
     */
    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!isBracelet(stack)) {
            return InteractionResult.PASS;
        }
        player.startUsingItem(hand);
        return InteractionResult.CONSUME;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return MAX_USE_TICKS;
    }

    /**
     * <b>蓄力动画 = 拉弓</b> —— 与球类蓄力、流星锤蓄力完全一致，原版据此画那条进度条。
     */
    @Override
    public ItemUseAnimation getUseAnimation(ItemStack stack) {
        return ItemUseAnimation.BOW;
    }

    /**
     * <b>长按右键每刻驱动</b>：把半径内的球拽过来，并按节奏扣手里这件的耐久。
     *
     * <p>每颗球各自独立计时（见 {@code BallProjectile#refreshActiveMagneticPull}），
     * 所以同时吸 3 颗球就是 3 倍消耗。</p>
     */
    @Override
    public void onUseTick(Level level, LivingEntity living, ItemStack stack, int remainingUseDuration) {
        if (level.isClientSide() || !(living instanceof Player player)
                || !(level instanceof ServerLevel serverLevel)) {
            return;
        }
        if (stack.isEmpty()) {
            return;
        }
        double radius = Config.magneticBraceletActiveRadius();
        double activeSpeed = Config.magneticBraceletActiveSpeed();
        double radiusSqr = radius * radius;
        AABB area = new AABB(player.position(), player.position()).inflate(radius);

        BallProjectile selected = null;
        long bestOrder = Long.MAX_VALUE;
        double nearestHeavyDist = Double.MAX_VALUE;
        for (BallProjectile candidate : serverLevel.getEntitiesOfClass(BallProjectile.class, area)) {
            if (!candidate.isAlive() || candidate.isRemoved() || !candidate.profile().hasHeavy()
                    || candidate instanceof FlailHeadEntity || candidate.isMultishotSide()
                    || candidate.isStickActive()
                    || candidate.position().distanceToSqr(player.position()) > radiusSqr) {
                continue;
            }
            long order = candidate.getHeavyLandOrder();
            if (order > 0L) {
                if (order < bestOrder) {
                    bestOrder = order;
                    selected = candidate;
                }
            } else if (bestOrder == Long.MAX_VALUE) {
                double dist = candidate.position().distanceToSqr(player.position());
                if (selected == null || selected.getHeavyLandOrder() <= 0L && dist < nearestHeavyDist) {
                    nearestHeavyDist = dist;
                    selected = candidate;
                }
            }
        }
        if (selected != null) {
            double distSqr = selected.position().distanceToSqr(player.position());
            if (distSqr <= 2.25D
                    || selected.getBoundingBox().inflate(0.85D).intersects(player.getBoundingBox())) {
                com.mcmodworkspace.rotationcraft.entity.BallReturnHelper.deliverHeavyBall(
                        selected, serverLevel, player);
                BallTrampleHelper.releaseHeavyPullWinner(player.getUUID(), selected.getUUID());
            } else {
                BallTrampleHelper.submitHeavyPullRequest(player, selected.getUUID(),
                        selected.position(), activeSpeed, selected.getHeavyLandOrder(),
                        BallTrampleHelper.PRIORITY_BALL);
            }
        }        for (BallProjectile ball : serverLevel.getEntitiesOfClass(BallProjectile.class, area)) {
            if (ball.profile().hasHeavy()) {
                continue;
            }
            // 绝不自吸流星锤锤头（它有绳子拴着，吸它会一团乱）
            if (ball instanceof FlailHeadEntity) {
                continue;
            }
            if (!ball.isAlive() || ball.isRemoved()) {
                continue;
            }
            // 多重射击附属弹落定即碎，吸过来没意义
            if (ball.isMultishotSide()) {
                continue;
            }
            // 正在【粘附】中的球不能被吸
            if (ball.isStickActive()) {
                continue;
            }
            // 已经在向本玩家以更高速度回归 —— 不要把它拖慢成 0.1 倍，也不要双重扣耐久
            if (ball.isHomingBack() && ball.getOwner() == player
                    && ball.effectiveReturnSpeed() >= activeSpeed) {
                continue;
            }
            // AABB 是立方体，按真实球形距离精判
            if (ball.position().distanceToSqr(player.position()) > radiusSqr) {
                continue;
            }
            int pullTick = ball.refreshActiveMagneticPull(player, serverLevel.getGameTime(), activeSpeed);
            if (shouldDrainDurabilityAtTick(pullTick)) {
                stack.hurtAndBreak(1, player, player.getUsedItemHand());
                if (stack.isEmpty()) {
                    // 手里这件刚刚碎了 —— 停止吸引，这一批后面的球不再处理
                    player.stopUsingItem();
                    return;
                }
            }
        }
    }
}
