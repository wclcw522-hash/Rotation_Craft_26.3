package com.mcmodworkspace.rotationcraft;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotContext;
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
 *
 * <h2>2026-12-15：多了耐久</h2>
 * <p>磁引手环现在有 500 点耐久，吸引球时要扣。{@link #damageWornInCurios} 就是
 * 「扣饰品栏里那一件」—— 只扣<b>生效的第一件</b>（与 {@link #isWornInCurios} 的优先级一致，
 * 多件不叠加），走原版 {@code ItemStack.hurtAndBreak} 所以自动享受【耐久】的概率免扣、
 * 耐久归零时播碎裂音效并销毁。</p>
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

    /**
     * <b>扣饰品栏里那件磁引手环的耐久</b>（作者 2026-12-15）。
     *
     * <p>优先级与 {@link #isWornInCurios} 一致：只扣<b>找到的第一件</b> ——
     * 多件手环不叠加，也就不该同时掉两件耐久。</p>
     *
     * <p>走原版 {@code ItemStack.hurtAndBreak}：自动享受【耐久】附魔的概率免扣、
     * 耐久归零时播碎裂音效并销毁物品。碎掉时清空该槽位并广播
     * {@code CuriosApi.broadcastCurioBreakEvent}（让 Curios 自己处理「饰品碎了」的后续，
     * 比如触发相关进度 / 属性重算）。</p>
     *
     * @return {@code true} 表示确实扣到了（玩家身上有生效的手环）；<b>没有任何一件时返回 false</b>
     */
    static boolean damageWornInCurios(ServerLevel level, Player player, int amount) {
        Optional<ICuriosItemHandler> handlerOpt = CuriosApi.getCuriosInventory(player);
        if (handlerOpt.isEmpty()) {
            return false;
        }
        Map<String, ICurioStacksHandler> curios = handlerOpt.get().getCurios();
        for (String slotId : ALLOWED_SLOTS) {
            ICurioStacksHandler stacksHandler = curios.get(slotId);
            if (stacksHandler == null) {
                continue;
            }
            IDynamicStackHandler inv = stacksHandler.getStacks();
            for (int i = 0; i < inv.getSlots(); i++) {
                ItemStack stack = inv.getStackInSlot(i);
                if (!MagneticBraceletItem.isBracelet(stack)) {
                    continue;
                }
                // 捕获给 lambda 用（i 与 slotId 在循环里会变）
                final String brokenSlotId = slotId;
                final int brokenIndex = i;
                stack.hurtAndBreak(amount, level, player, broken -> {
                    inv.setStackInSlot(brokenIndex, ItemStack.EMPTY);
                    CuriosApi.broadcastCurioBreakEvent(
                            new SlotContext(brokenSlotId, player, brokenIndex, false, true));
                });
                // 没碎的话 hurtAndBreak 已经就地改了 stack 的耐久组件（同一个对象），
                // 槽位里那份自然就是新的；这里再写回一次，纯粹是防「某些实现会 clone」。
                if (!stack.isEmpty()) {
                    inv.setStackInSlot(i, stack);
                }
                return true;
            }
        }
        return false;
    }
}
