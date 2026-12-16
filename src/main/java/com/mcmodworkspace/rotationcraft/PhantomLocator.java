package com.mcmodworkspace.rotationcraft;

import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.waypoints.ServerWaypointManager;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Phantom;
import net.minecraft.world.waypoints.Waypoint;
import net.minecraft.world.waypoints.WaypointStyleAsset;
import net.minecraft.world.waypoints.WaypointStyleAssets;

import java.util.Optional;

/**
 * <b>幻翼定位栏方位指示</b>（作者 2026-12-16）——
 * 幻翼「持球爬升 / 俯冲投弹」时在玩家定位栏（Locator Bar）上显示一个幻翼头像方位点。
 *
 * <h2>双端安全</h2>
 * <p>本类<b>严禁</b>引用任何 {@code net.minecraft.client.*} —— 它被服务端的
 * {@link BallMobAI} 状态机直接调用。客户端那边只读它的两个常量
 * （{@link #STYLE_NORMAL} / {@link #STYLE_DIVING}）来判断「这个点是不是幻翼头像」。</p>
 *
 * <h2>为什么要挂瞬态修饰符</h2>
 * <p>原版 {@code Attributes.WAYPOINT_TRANSMIT_RANGE} 决定「多远以内的玩家能看到这个点」。
 * 这里用瞬态修饰符 {@link #LOCATOR_RANGE_MODIFIER_ID}（+{@code Config.phantomLocatorRange()}）
 * 把广播距离放大到配置值；清除时移除该修饰符即可恢复原版数值。
 * 瞬态修饰符不会写进实体存档。</p>
 *
 * <h2>为什么 icon.color 必须传纯白</h2>
 * <p>原版 {@code LocatorBar} 在 {@code icon.color} 为空时会按 UUID 哈希随机染色。
 * 传 {@link #WHITE_COLOR}（0xFFFFFFFF）才能保持贴图原色与红描边。</p>
 */
public final class PhantomLocator {

    /** 幻翼「持球爬升」阶段的定位栏样式 */
    public static final ResourceKey<WaypointStyleAsset> STYLE_NORMAL =
            ResourceKey.create(WaypointStyleAssets.ROOT_ID,
                    Identifier.fromNamespaceAndPath(RotationCraft.MOD_ID, "phantom_head"));

    /** 幻翼「俯冲投弹」阶段的定位栏样式 */
    public static final ResourceKey<WaypointStyleAsset> STYLE_DIVING =
            ResourceKey.create(WaypointStyleAssets.ROOT_ID,
                    Identifier.fromNamespaceAndPath(RotationCraft.MOD_ID, "phantom_head_diving"));

    /** 广播距离修饰符 id（瞬态，不写存档） */
    public static final Identifier LOCATOR_RANGE_MODIFIER_ID =
            Identifier.fromNamespaceAndPath(RotationCraft.MOD_ID, "phantom_ball_locator");

    /**
     * 纯白 —— 原版 LocatorBar 当 {@code icon.color} 为空时会按 UUID 哈希随机染色把头像染花；
     * 传纯白才能保持贴图原色与红描边。
     */
    public static final Optional<Integer> WHITE_COLOR = Optional.of(0xFFFFFFFF);

    /** 视野内区间边界（度）—— 与原版 LocatorBar.VISIBLE_DEGREE_RANGE 同值 */
    private static final double VISIBLE_DEGREE_HALF_RANGE = 60.0D;

    private PhantomLocator() {
    }

    /** 是不是本模组幻翼的定位栏样式（供客户端 LocatorBarMixin 只处理自己的点） */
    public static boolean isPhantomStyle(ResourceKey<WaypointStyleAsset> style) {
        return STYLE_NORMAL.equals(style) || STYLE_DIVING.equals(style);
    }

    /**
     * 视野外钳位（纯函数，便于单测）：
     * <ul>
     *   <li>{@code NaN} → {@code NaN}（跳过）；</li>
     *   <li>视野内（{@code -60 < angle <= 60}，与原版判定一致）→ {@code NaN}（跳过，交给原版画）；</li>
     *   <li>其余 → 钳到 {@code -60} 或 {@code +60}。</li>
     * </ul>
     */
    public static double clampOffscreenAngle(double angle) {
        if (Double.isNaN(angle)
                || (angle > -VISIBLE_DEGREE_HALF_RANGE && angle <= VISIBLE_DEGREE_HALF_RANGE)) {
            return Double.NaN;
        }
        return angle <= -VISIBLE_DEGREE_HALF_RANGE ? -VISIBLE_DEGREE_HALF_RANGE : VISIBLE_DEGREE_HALF_RANGE;
    }

    /**
     * 按当前阶段同步幻翼的定位栏样式与广播距离。
     *
     * @param phase {@link BallMobAI#PHANTOM_PHASE_CLIMB} / {@link BallMobAI#PHANTOM_PHASE_BOMB} 时显示；
     *              其它阶段或配置关闭（range <= 0）→ {@link #clear(Phantom)}
     */
    public static void sync(Phantom phantom, int phase) {
        if (!(phantom.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        double range = Config.phantomLocatorRange();
        if (range <= 0.0D
                || (phase != BallMobAI.PHANTOM_PHASE_CLIMB && phase != BallMobAI.PHANTOM_PHASE_BOMB)) {
            clear(phantom);
            return;
        }
        ResourceKey<WaypointStyleAsset> targetStyle =
                (phase == BallMobAI.PHANTOM_PHASE_BOMB) ? STYLE_DIVING : STYLE_NORMAL;

        AttributeInstance attr = phantom.getAttribute(Attributes.WAYPOINT_TRANSMIT_RANGE);
        if (attr == null) {
            return;
        }
        Waypoint.Icon icon = phantom.waypointIcon();

        AttributeModifier existing = attr.getModifier(LOCATOR_RANGE_MODIFIER_ID);
        boolean needsUpdate = existing == null
                || existing.amount() != range
                || !targetStyle.equals(icon.style)
                || !WHITE_COLOR.equals(icon.color);
        if (!needsUpdate) {
            return;
        }

        // 参照原版 WaypointCommand.mutateIcon 的顺序：先取消追踪 → 改 icon → 重新追踪，
        // 保证客户端立即刷新图标样式。
        ServerWaypointManager manager = serverLevel.getWaypointManager();
        manager.untrackWaypoint(phantom);

        icon.style = targetStyle;
        icon.color = WHITE_COLOR;

        attr.addOrUpdateTransientModifier(
                new AttributeModifier(LOCATOR_RANGE_MODIFIER_ID, range, AttributeModifier.Operation.ADD_VALUE));

        if (phantom.isTransmittingWaypoint()) {
            manager.trackWaypoint(phantom);
        }
    }

    /** 清除幻翼的定位栏样式、广播距离修饰符与追踪（阶段结束 / 死亡时调用） */
    public static void clear(Phantom phantom) {
        if (!(phantom.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        serverLevel.getWaypointManager().untrackWaypoint(phantom);

        AttributeInstance attr = phantom.getAttribute(Attributes.WAYPOINT_TRANSMIT_RANGE);
        if (attr != null) {
            attr.removeModifier(LOCATOR_RANGE_MODIFIER_ID);
        }

        // 重置 icon，防止脏的 locator_bar_icon 被序列化写进普通幻翼的 NBT
        Waypoint.Icon icon = phantom.waypointIcon();
        icon.style = WaypointStyleAssets.DEFAULT;
        icon.color = Optional.empty();
    }
}