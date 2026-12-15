package com.mcmodworkspace.rotationcraft;

import net.minecraft.util.TriState;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.ItemEntityPickupEvent;

/**
 * <b>掉落物形态的球，被玩家捡起时优先进入收纳袋</b>（作者 2026-10-07 指定）。
 *
 * <h2>要解决什么</h2>
 * <p>默认情况下玩家走近掉落物会自动捡进背包 —— 但球本来就该进袋子：
 * 手里拎着袋子时尤其如此（那时候捡球不先占快捷栏才顺手）。原版没有
 * 「捡到别处去」的钩子，所以这里拦 {@link ItemEntityPickupEvent.Pre}：
 * 先把球塞进身上的袋子，塞成功了就告诉原版「这次捡拾由我接管」
 * （{@code setCanPickup(FALSE)}），物品实体再由我们自己收尾。</p>
 *
 * <h2>「优先」的含义</h2>
 * <p>袋子塞不下时<b>不拦</b>，让原版照常把球放进背包 —— 所以是「优先入袋」，
 * 不是「只能入袋」。这样玩家不会遇到「袋满了球就捡不起来」。</p>
 *
 * <h2>边界</h2>
 * <ul>
 *   <li><b>只认本模组的球</b>：走 {@link BallAmmo#isBall}（也就是 {@code #rotation_craft:balls}
 *       标签），原版雪球、末影珍珠这类同样在标签里的东西也一并算是球</li>
 *   <li><b>袋子可以是任何位置</b>：主手 / 副手 / 背包 / 饰品栏都算 ——
 *       球进哪一段由 {@link BallPouchItem#insert} 按耐久决定</li>
 * </ul>
 */
@EventBusSubscriber(modid = RotationCraft.MOD_ID)
public final class BallPickupHandler {

    private BallPickupHandler() {
    }

    // ===== Q 丢球之后的「自动拾取冷却」（作者 2026-10-11 指定，2026-12-05 改为原版时长 + 按球种独立）=====

    /**
     * Q 丢球之后的「自动拾取冷却」时长 —— <b>与原版一致：40 刻（2 秒）</b>。
     *
     * <p>要解决的问题：收纳袋会在球落地后立刻把它吸回去，于是
     * <b>球根本丢不出来</b> —— 想在地上留颗球给怪物捡都做不到。</p>
     *
     * <p>作者 2026-12-05 两点要求：</p>
     * <ul>
     *   <li><b>时长对齐原版</b>：原版玩家丢弃物品走
     *       {@code ItemEntity.setPickUpDelay(40)}，这里也改成 40（原来写的是 100 = 5 秒，比原版长）；</li>
     *   <li><b>按每种球独立计时</b>：原来按玩家全局锁死，丢一颗球会把
     *       所有球都锁住捡不起来。现在丢铁球只锁铁球，木球照样能捡。</li>
     * </ul>
     */
    public static final int DROP_LOCK_TICKS = 40;

    /**
     * 玩家 UUID → （球种 Key → 自动拾取恢复的游戏刻）。
     *
     * <p>内层按<b>球种</b>分开记，所以「丢一颗铁球」只锁铁球，别的球不受影响。</p>
     */
    private static final java.util.Map<java.util.UUID, java.util.Map<String, Long>> DROP_LOCK =
            new java.util.concurrent.ConcurrentHashMap<>();

    public static void clearRuntimeCaches() {
        DROP_LOCK.clear();
    }

    /**
     * 一组球的「球种 Key」—— 用来区分「每种球」的冷却。
     *
     * <p>普通球 / 原版球：直接用注册名，如 {@code rotation_craft:iron_ball}、
     * {@code minecraft:slime_ball}。</p>
     *
     * <p>⚠️ <b>组合球必须额外拼上 {@code combo_sources}</b>：所有组合球共用
     * {@code rotation_craft:combo_ball} 这一个物品，光看注册名会把「铁-金球」
     * 和「木-石球」当成同一种，丢一个就把另一个也锁住。</p>
     */
    private static String ballKindKey(ItemStack stack) {
        net.minecraft.resources.Identifier id =
                net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem());
        if (stack.is(ModItems.COMBO_BALL.get())) {
            String sources = stack.getOrDefault(ModComponents.COMBO_SOURCES.get(), "");
            return id + "|" + sources;
        }
        return id.toString();
    }

    /** Q 丢出的是球 → 记一段「<b>这一种</b>球别再自动捡回来」的冷却 */
    @net.neoforged.bus.api.SubscribeEvent
    public static void onItemToss(net.neoforged.neoforge.event.entity.item.ItemTossEvent event) {
        if (event.getPlayer().level().isClientSide()) {
            return;
        }
        ItemStack tossed = event.getEntity().getItem();
        if (!BallAmmo.isBall(tossed)) {
            return;
        }
        long until = event.getPlayer().level().getGameTime() + Config.dropLockTicks();
        DROP_LOCK.computeIfAbsent(event.getPlayer().getUUID(),
                        k -> new java.util.concurrent.ConcurrentHashMap<>())
                .put(ballKindKey(tossed), until);
        // 原版那 40 刻的拾取延迟也设上 —— 双保险，免得本模组没拦到的路径
        // （别的 mod、漏斗等）又把它吸走。作者 2026-12-05：与原版口径一致。
        event.getEntity().setPickUpDelay(Config.dropLockTicks());
    }

    /**
     * 这个玩家现在是不是还处在「刚丢过<b>这种</b>球」的自动拾取冷却里。
     *
     * <p>按 (玩家, 球种) 独立判断。查询时顺带<b>懒清理</b>过期条目：
     * 内层 Map 清空就把外层玩家键也删掉，避免长期运行堆积。</p>
     *
     * @param player 谁在捡
     * @param ball   正在考虑捡的那颗球（用来算球种 Key）
     */
    public static boolean isDropLocked(Player player, ItemStack ball) {
        java.util.Map<String, Long> byKind = DROP_LOCK.get(player.getUUID());
        if (byKind == null || byKind.isEmpty()) {
            return false;
        }
        long now = player.level().getGameTime();
        byKind.entrySet().removeIf(e -> now >= e.getValue());
        if (byKind.isEmpty()) {
            DROP_LOCK.remove(player.getUUID());
            return false;
        }
        Long until = byKind.get(ballKindKey(ball));
        return until != null && now < until;
    }

    @SubscribeEvent
    public static void onPickup(ItemEntityPickupEvent.Pre event) {
        if (event.canPickup() == net.minecraft.util.TriState.FALSE) {
            return;
        }
        ItemEntity itemEntity = event.getItemEntity();
        if (itemEntity.hasPickUpDelay()) {
            return;
        }
        ItemStack stack = itemEntity.getItem();
        if (!BallAmmo.isBall(stack)) {
            return;   // 不是球，不插手 —— 必须排在丢球冷却前面，否则冷却内全物品捡不起来
        }
        // ⚠️ **先判「刚 Q 丢过同种球」**（作者 2026-10-11 指定，2026-12-05 改为按球种独立 + 原版 40 刻）。
        if (event.getPlayer() instanceof Player p && isDropLocked(p, stack)) {
            event.setCanPickup(net.minecraft.util.TriState.FALSE);
            return;
        }

        Player player = event.getPlayer();

        // ⚠️ 进收纳袋之前必须摘掉「猪灵不理」标记（作者 2026-12-07 修）——
        //    否则交易吐出来的末影珍珠带着组件进袋，跟袋里原有的那堆堆不到一起，
        //    玩家会看到「同一个物品占好几格」。
        stack.remove(ModComponents.PIGLIN_IGNORED.get());

        boolean preferPouch = BallPouchHelper.isPickupToPouchEnabled(player);
        if (preferPouch && BallPouchHelper.insertIntoAnyPouch(player, stack)) {
            finishPickup(event, itemEntity, stack);
            return;
        }

        // 开关关闭、或者袋子已满/没带袋子：用过的球并入背包已有球堆或封成壳；满耐久散球放行进背包。
        if (BallClusterTier.of(stack).isClustered()) {
            if (BallClusterItem.mergeIntoExisting(player, stack)) {
                player.swing(net.minecraft.world.InteractionHand.MAIN_HAND, net.minecraft.world.item.component.SwingAnimation.DEFAULT, true);
                event.setCanPickup(TriState.FALSE);
                if (stack.isEmpty()) {
                    itemEntity.discard();
                }
                return;
            }
            ItemStack shell = BallClusterItem.clusterize(stack.copy());
            if (BallClusterItem.isCluster(shell)) {
                player.swing(net.minecraft.world.InteractionHand.MAIN_HAND, net.minecraft.world.item.component.SwingAnimation.DEFAULT, true);
                event.setCanPickup(TriState.FALSE);
                boolean placed = BallPouchHelper.giveToInventoryOnly(player, shell);
                if (!placed && !preferPouch) {
                    placed = BallPouchHelper.insertIntoAnyPouch(player, shell);
                }
                if (!placed) {
                    player.drop(shell, false, net.minecraft.util.Prediction.SERVER_ONLY);
                }
                itemEntity.discard();
                return;
            }
        }
        // 满耐久 / 没耐久概念 → 放行，让原版将其收入背包
    }

    /**
     * 收尾：告诉原版「这份不用进背包」，并在球被全部收走时把物品实体收掉。
     *
     * <p>{@code insert} 会就地消耗传入的栈，所以它空了就说明一颗不剩。</p>
     */
    private static void finishPickup(ItemEntityPickupEvent.Pre event, ItemEntity itemEntity, ItemStack stack) {
        event.setCanPickup(TriState.FALSE);
        if (stack.isEmpty()) {
            itemEntity.discard();
        }
        if (event.getPlayer() != null && !event.getPlayer().level().isClientSide()) {
            BallPouchHelper.syncPouchToClient(event.getPlayer());
        }
    }
}
