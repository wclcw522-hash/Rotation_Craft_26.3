package com.mcmodworkspace.rotationcraft;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.network.chat.Component;

import java.util.function.Consumer;

/**
 * <b>磁引手环</b>（{@code rotation_craft:magnetic_bracelet}）—— 作者 2026-12-07 指定。
 *
 * <h2>作用</h2>
 * <p>让玩家投出的球「回家」。具体是给球加 <b>+0.25 回归速度</b>：</p>
 * <ul>
 *   <li>球本来<b>不回归</b>（没【空气动力球】也没【忠诚】）⇒ 有效速度 {@code 0.25}，
 *       也就是<b>以标准速度的 1/4</b> 慢慢飘回来；</li>
 *   <li>球本来<b>会回归</b>（基础 {@code 1.0}）⇒ 有效速度 {@code 1.25}，<b>加速回归</b>。</li>
 * </ul>
 *
 * <h2>佩戴位置</h2>
 * <p>副手，或者 Curios 的 <b>手镯 / 手饰 / 戒指</b> 三个槽位之一（⚠️ 不含腰带）。</p>
 * <p>同时戴多件<b>不叠加</b> —— 判定侧只返回一次 {@link #DEFAULT_RETURN_SPEED_BONUS}。</p>
 *
 * <h2>零硬依赖</h2>
 * <p>本类<b>不</b> import 任何 {@code top.theillusivec4.curios.*}。
 * 所有 Curios 符号都关在 {@link MagneticBraceletCurioAccess} 里，
 * 调用前先过 {@link BallPouchCurios#isLoaded()} —— 没装 Curios 时 JVM 根本不会加载那个类，
 * 不会出现 {@code NoClassDefFoundError}。</p>
 */
public class MagneticBraceletItem extends Item {

    /** 单件提供的回归速度加成（作者定稿：+0.25） */
    /** 默认加成值（真正取值见 {@code Config.magneticBraceletReturnBonus()}，作者 2026-12-07） */
    public static final double DEFAULT_RETURN_SPEED_BONUS = 0.25D;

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
     * @return 佩戴了返回 {@link #DEFAULT_RETURN_SPEED_BONUS}，否则 {@code 0.0D}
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

    // ===================== Tooltip =====================

    /**
     * 功能说明。
     *
     * <p>⚠️ 26.3 的签名是 {@code appendHoverText(ItemStack, TooltipContext, TooltipDisplay, Consumer, TooltipFlag)}
     * —— 比 1.21 那套多了 {@code TooltipDisplay}，少了 {@code Level}。已按 26.3 字节码核实。</p>
     */
    @Override
    public void appendHoverText(ItemStack stack,
                                Item.TooltipContext context,
                                TooltipDisplay display,
                                Consumer<Component> tooltip,
                                TooltipFlag flag) {
        tooltip.accept(Component.translatable("tooltip.rotation_craft.magnetic_bracelet.desc"));
        tooltip.accept(Component.translatable("tooltip.rotation_craft.magnetic_bracelet.slot"));
    }
}
