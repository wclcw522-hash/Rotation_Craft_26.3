package com.mcmodworkspace.rotationcraft;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.type.capability.ICuriosItemHandler;
import top.theillusivec4.curios.api.type.inventory.ICurioStacksHandler;
import top.theillusivec4.curios.api.type.inventory.IDynamicStackHandler;

import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * <b>磁引手环真正触碰 Curios API 的那一层</b>。
 *
 * <h2>为什么单独拆一个类</h2>
 * <p>这个类里出现了 {@code top.theillusivec4.curios.*} 的符号，所以它
 * <b>只有装了 Curios 时才能被加载</b>。所有调用点都先过
 * {@link BallPouchCurios#isLoaded()} 这道判断 —— 为 false 时 JVM 根本不会碰这个类，
 * 于是「没装 Curios 的玩家」不会因为找不到这些接口而报 {@code NoClassDefFoundError}。</p>
 *
 * <p>与 {@code BallPouchCurioAccess} 同一套落地写法（模组兼容性规范里那条
 * 「第三方模组一律 compileOnly + 运行时判断」）。</p>
 *
 * <h2>只看三个槽位</h2>
 * <p>作者 2026-12-07 指定：手镯 {@code bracelet}、手饰 {@code hands}、戒指 {@code ring}，
 * <b>⚠️ 不含腰带 {@code belt}</b>。</p>
 */
final class MagneticBraceletCurioAccess {

    /** 允许佩戴磁引手环的 Curios 槽位（作者定稿，不含 belt） */
    private static final Set<String> ALLOWED_SLOTS = Set.of("bracelet", "hands", "ring");

    private MagneticBraceletCurioAccess() {
    }

    /**
     * 玩家的饰品栏里，{@code bracelet} / {@code hands} / {@code ring} 任一槽位
     * 有没有戴磁引手环。
     *
     * <p>只看这三个槽位 —— 戴在腰带 / 背饰 / 护符上不生效。</p>
     *
     * @return {@code true} 表示戴着
     */
    static boolean isWornInCurios(Player player) {
        Optional<ICuriosItemHandler> handlerOpt = CuriosApi.getCuriosInventory(player);
        if (handlerOpt.isEmpty()) {
            return false;
        }
        Map<String, ICurioStacksHandler> curios = handlerOpt.get().getCurios();
        for (String slotId : ALLOWED_SLOTS) {
            ICurioStacksHandler stacksHandler = curios.get(slotId);
            if (stacksHandler == null) {
                continue;   // 这个存档没启用该槽位（玩家没解锁 / 别的模组没给）
            }
            IDynamicStackHandler inv = stacksHandler.getStacks();
            for (int i = 0; i < inv.getSlots(); i++) {
                ItemStack stack = inv.getStackInSlot(i);
                if (MagneticBraceletItem.isBracelet(stack)) {
                    return true;
                }
            }
        }
        return false;
    }
}
