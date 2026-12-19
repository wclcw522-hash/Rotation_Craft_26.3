package com.mcmodworkspace.rotationcraft;

import net.minecraft.server.level.ServerPlayer;
import com.mcmodworkspace.rotationcraft.entity.BallProjectile;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.List;
import java.util.Optional;

/**
 * Curios 饰品联动的运行时入口。
 *
 * <h2>优雅降级</h2>
 * <p>整个模组<b>不硬依赖 Curios</b>：没装的时候这个类的每个方法都安全返回，
 * 收纳袋照常能拿在手里右键打开，只是少了「挂在饰品栏」「按键打开」这些便利。</p>
 *
 * <h2>提供的联动</h2>
 * <ul>
 *   <li><b>挂在饰品栏</b> —— 见 {@link BallPouchCurioItem}</li>
 *   <li><b>自动收纳</b> —— 佩戴者经过停着的球时自动收进袋子（{@link #autoCollect}）</li>
 *   <li><b>按键打开</b> —— G 键打开佩戴的袋子（{@link #openWornPouch}）</li>
 * </ul>
 */
@net.neoforged.fml.common.EventBusSubscriber(modid = RotationCraft.MOD_ID)
public final class BallPouchCurios {

    private BallPouchCurios() {
    }

    /** Curios 的 mod id */
    public static final String CURIOS_ID = "curios";

    /** 自动收纳的范围（格） */

    /** 每几刻扫一次身边的球 —— 逐刻扫太浪费 */

    /** 这个存档里装没装 Curios */
    public static boolean isLoaded() {
        return ModList.get().isLoaded(CURIOS_ID);
    }

    // ===== 找佩戴的袋子 =====

    /**
     * 找玩家<b>饰品栏里</b>的收纳袋。
     *
     * <p>用 Curios 的 API 遍历装备的饰品槽。没装 Curios 时直接返回空。</p>
     */
    public static ItemStack findWornPouch(Player player) {
        if (!isLoaded()) {
            return ItemStack.EMPTY;
        }
        Optional<ItemStack> found = BallPouchCurioAccess.findWorn(player);
        return found.orElse(ItemStack.EMPTY);
    }

    /**
     * 找玩家<b>饰品栏里所有</b>的收纳袋。
     *
     * <p>收纳袋可以戴在背饰 / 腰带 / 护符三个槽上，玩家可能同时戴好几个 ——
     * 统计弹药种类、自动装填找最低耐久的那颗，都得把每个袋子都看一遍。</p>
     *
     * <p>没装 Curios 时返回空列表（优雅降级一律走这一条）。</p>
     */
    public static List<ItemStack> findAllWornPouches(Player player) {
        if (!isLoaded()) {
            return List.of();
        }
        return BallPouchCurioAccess.findAllWorn(player);
    }

    /**
     * <b>把饰品栏里的收纳袋原样写回槽位</b>，用来触发 Curios 的同步。
     *
     * <p>袋子的内容存在 ItemStack 的组件里，我们改的是组件 —— Curios 只在
     * 「栈被换过」时才认为需要同步，所以改完得写回一次，否则客户端那份一直是旧的
     * （症状：HUD 上那个弹药数不实时更新，作者 2026-10-15 反馈）。</p>
     *
     * <p>没装 Curios 时直接返回（那些袋子的同步走原版背包菜单，与本方法无关）。</p>
     */
    public static void forceSync(Player player) {
        if (!isLoaded()) {
            return;
        }
        BallPouchCurioAccess.forceSync(player);
    }


    // ===== 自动收纳 =====

    /**
     * 把佩戴者身边停着的球收进袋子 —— 由 {@link BallPouchCurioItem#curioTick} 每刻调用。
     *
     * <p>只有袋子里<b>确实有空位</b>时才收（{@code insert} 会返回 false），
     * 收不下的球原样留在地上，不会被吞掉。</p>
     */
    public static void autoCollect(LivingEntity wearer, ItemStack pouch) {
        if (wearer instanceof Player player && !BallPouchHelper.isPickupToPouchEnabled(player)) {
            return;
        }
        // 限流：每 10 刻扫一次足够，逐刻遍历实体列表没必要
        if (wearer.tickCount % Config.pouchCollectIntervalTicks() != 0) {
            return;
        }
        List<BallProjectile> balls = wearer.level().getEntitiesOfClass(
                BallProjectile.class,
                wearer.getBoundingBox().inflate(Config.pouchCollectRadius()),
                // ⚠️ **锤头不能被自动收进袋子**（作者 2026-11-01 明确：锤头不能被收进任何容器）。
                //    它继承了 BallProjectile 以复用物理与词条，所以这个按类型的查询收得下它 ——
                //    必须在过滤条件里挡出去。同理见 BallMobAI 的接球/捡球两处。
                // ⚠️ 还要排除（作者 2026-12-15 加固）：
                //    · 多重射击附属弹（落定即碎，捡走没意义）
                //    · 正在【粘附】的球（它贴在目标身上）
                //    · 正在自动回归的球（它要飞回主人手里）
                //    · 正被磁引手环主动吸引的球（玩家正在拉它）
                ball -> ball.isAlive() && ball.isSettled() && !ball.isPhantomOwned() && !com.mcmodworkspace.rotationcraft.TimeInvertManager.isActiveInvertBall(ball.getUUID())
                        && !(ball instanceof com.mcmodworkspace.rotationcraft.entity.FlailHeadEntity)
                        && !ball.isMultishotSide()
                        && !ball.isStickActive()
                        && !ball.isHomingBack()
                        && !ball.isActiveMagneticPulling());

        boolean collectedAny = false;
        for (BallProjectile ball : balls) {
            ItemStack stack = ball.getItem().copy();
            if (stack.isEmpty()) {
                continue;
            }
            BallItem.stripIntangible(stack);
            BallItem.applyToughness(stack, ball.getToughness());

            if (BallPouchItem.insert(pouch, stack) && stack.isEmpty()) {
                ball.discard();
                collectedAny = true;
            }
        }
        // 只有真的收进了东西才同步 —— 空扫不必给客户端发同步包（作者 2026-12-15）
        if (collectedAny && wearer instanceof Player player) {
            BallPouchHelper.syncPouchToClient(player);
        }
    }

    // ===== 按键打开 =====

    /**
     * 打开饰品栏里那个袋子 —— G 键走这里。
     *
     * @return true 表示确实打开了（饰品栏里有袋子）；false 表示没有可开的袋子
     */
    public static boolean openWornPouch(ServerPlayer player) {
        ItemStack pouch = findWornPouch(player);
        if (pouch.isEmpty()) {
            return false;
        }
        player.openMenu(
                new SimpleMenuProvider(
                        (id, inventory, p) -> new BallPouchMenu(id, inventory, pouch),
                        net.minecraft.network.chat.Component.translatable("container.rotation_craft.ball_pouch")),
                // ⚠️ 与 BallPouchItem.use 同一套写侧保险：先写版本标记字节。
                //    NeoForge 的 openMenu 在「额外数据为空」时会退回原版 ClientboundOpenScreenPacket，
                //    那条路径客户端工厂拿到的是 **null** buf ⇒ 客户端解码 NPE 并被 disconnect
                //    （作者 2026-10-16 报的「联机开收纳袋 → 非主机玩家崩」）。
                buffer -> {
                    buffer.writeByte(BallPouchMenu.POUCH_MENU_DATA_VERSION);
                    ItemStack.STREAM_CODEC.encode(buffer, pouch);
                });
        return true;
    }

    // ===== 副手收纳袋自动捡球（作者 2026-12-15） =====

    /**
     * <b>服务端每刻：副手拿着收纳袋时自动收球</b>。
     *
     * <p>原来只有 Curios 饰品栏那条路（{@link BallPouchCurioItem#curioTick}）会调 {@link #autoCollect}，
     * 副手拿着袋子只能靠右键手动捡。现在补上副手这条 —— <b>不依赖 Curios</b>，
     * 没装 Curios 的玩家副手袋子也能自动捡球。</p>
     */
    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;   // 只有服务端才有实体与物品同步
        }
        if (player.level().isClientSide()) {
            return;
        }
        ItemStack offhand = player.getOffhandItem();
        if (offhand.getItem() instanceof BallPouchItem) {
            autoCollect(player, offhand);
        }
    }
}
