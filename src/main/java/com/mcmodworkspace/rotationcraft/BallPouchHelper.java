package com.mcmodworkspace.rotationcraft;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * 「球该怎么进出玩家的袋子」这件事的统一入口。
 *
 * <p>作者指定的两条顺序<b>方向相反</b>，这里就是它们的唯一实现处 ——
 * 别再各处各写一份，不然迟早对不上。</p>
 *
 * <h2>一、右键拾起时（玩家主动捡）</h2>
 * <p>优先给玩家「最顺手」的位置：</p>
 * <ol>
 *   <li><b>主手/副手拎着收纳袋 → 直接进袋</b>（优先级最高，见 {@link #holdingPouch}）</li>
 *   <li>快捷栏最前面的空位</li>
 *   <li>手里（主手 → 副手）</li>
 *   <li>收纳袋的<b>中转槽</b></li>
 *   <li>背包里最前面的位置</li>
 * </ol>
 *
 * <h2>二、空气动力球回收时（自己飞回来）</h2>
 * <p>这时玩家多半没空手接，所以反过来 —— 先试图「收起来」，最后才掉地上：</p>
 * <ol>
 *   <li>收纳袋里<b>对应的那一段</b>（满耐久 → 备用区，用过的 → 中转区）</li>
 *   <li>背包 {@code 0..35}（含快捷栏）</li>
 *   <li>变成掉落物（返回 {@link Delivery#NOWHERE}）</li>
 * </ol>
 *
 * <h2>三、消耗时</h2>
 * <p>同种弹药<b>不看耐久</b>，顺序是：袋子中转槽的同类 → 背包里的同类 →
 * 最后才退到袋子的弹药段。见 {@link #takeSameKind}。</p>
 */
public final class BallPouchHelper {

    /**
     * 原版背包的槽位数（快捷栏 9 + 主背包 27）。
     *
     * <p>⚠️ 2026-10-12 审计修正：这里原先用 {@code inventory.getContainerSize()}，
     * 但在 26.x 它返回的是 **43**（36 个背包位 + 7 个装备槽）——
     * 于是「找空位放球」把球写进了脚/腿/胸/头/身体/鞍这些**装备槽**。
     * 现在统一写死 36，只覆盖 0..35。</p>
     */
    public static final int INVENTORY_SIZE = 36;

    private BallPouchHelper() {
    }

    /** 这是不是一个收纳袋 */
    public static boolean isPouch(ItemStack stack) {
        return !stack.isEmpty() && stack.getItem() instanceof BallPouchItem;
    }

    /**
     * 找玩家身上的收纳袋。
     *
     * <p>背包扫的是 {@code 0..35}（含快捷栏 <b>0..8</b>；主手/副手与装备槽不在这个区间），
     * 扫完再看<b>饰品栏</b> —— 袋子挂在背饰 / 腰带 / 护符上时
     * 同样要能被找到，否则「空气动力球回收的球落进袋子」这条会直接失效
     * （作者反馈过：球没进袋子，就是因为这里只扫了背包）。</p>
     *
     * @param requireEquipped 只认快捷栏（{@code 0..8}）里的袋子
     */
    public static ItemStack findPouch(Player player, boolean requireEquipped) {
        Inventory inventory = player.getInventory();
        int limit = requireEquipped ? 9 : 36;
        for (int i = 0; i < limit; i++) {
            ItemStack stack = inventory.getItem(i);
            if (isPouch(stack)) {
                return stack;
            }
        }

        // 背包里没有就问饰品栏（没装 Curios 时返回空列表，自动跳过）
        for (ItemStack worn : BallPouchCurios.findAllWornPouches(player)) {
            if (isPouch(worn)) {
                return worn;
            }
        }
        // ⚠️ 副手（作者 2026-12-15）—— Inventory 的 0..35 不含副手槽，
        //    副手拿着收纳袋时原来这里找不到它（自动捡球/右键拾取都会落空）。
        ItemStack offhand = player.getOffhandItem();
        if (isPouch(offhand)) {
            return offhand;
        }

        return ItemStack.EMPTY;
    }

    // ===== 一、右键拾起 =====

    /**
     * 收纳袋是不是正拿在手上（主手或副手）。
     *
     * <p>作者 2026-10-07 指定：<b>手持收纳袋时捡球直接进袋</b> ——
     * 手里拎着袋子还要球先跑去占快捷栏，那是反直觉的。</p>
     */
    public static boolean holdingPouch(Player player) {
        return isPouch(player.getMainHandItem()) || isPouch(player.getOffhandItem());
    }

    /**
     * 手里那个袋子（主手优先）；没拿袋子时返回空栈。
     */
    public static ItemStack pouchInHand(Player player) {
        if (isPouch(player.getMainHandItem())) {
            return player.getMainHandItem();
        }
        if (isPouch(player.getOffhandItem())) {
            return player.getOffhandItem();
        }
        return ItemStack.EMPTY;
    }

    /** 读取玩家「拾取优先入袋」开关（默认 true；回归的球始终优先入袋，不受此开关影响） */
    public static boolean isPickupToPouchEnabled(Player player) {
        return player != null && player.getData(ModAttachments.POUCH_PICKUP_PRIORITY.get());
    }

    /**
     * 尝试把球直接塞进玩家身上的任意收纳袋（手里拎着的优先，再扫其余位置）。
     *
     * @return {@code true} 表示传入的球已全部收进袋子
     */
    public static boolean insertIntoAnyPouch(Player player, ItemStack ball) {
        if (player == null || ball.isEmpty()) {
            return ball.isEmpty();
        }
        int before = remainingCount(ball);
        ItemStack handPouch = pouchInHand(player);
        if (!handPouch.isEmpty() && BallPouchItem.insert(handPouch, ball)) {
            syncPouchToClient(player);
            return true;
        }
        for (ItemStack pouch : allPouchStacks(player)) {
            if (pouch == handPouch) {
                continue;
            }
            if (BallPouchItem.insert(pouch, ball)) {
                syncPouchToClient(player);
                return true;
            }
        }
        if (remainingCount(ball) < before) {
            syncPouchToClient(player);
        }
        return isDepleted(ball);
    }

    /**
     * 玩家主动捡起（或右键拾起实体球）时的去向：
     * <ul>
     *   <li>开关开启（默认）：优先收入身上的收纳袋（满耐久进备用区，用过的进中转区）；袋满或无袋时才进背包（用过的自动并入或封为球堆）；</li>
     *   <li>开关关闭：优先并入或放入背包（快捷栏 → 主手 → 背包）；背包也全满时才兜底收入收纳袋。</li>
     * </ul>
     *
     * @return true 表示已经安置好了（调用方不用再管）
     */
    public static boolean giveToPlayer(Player player, ItemStack ball) {
        if (ball.isEmpty()) {
            return true;
        }
        if (isPickupToPouchEnabled(player)) {
            if (insertIntoAnyPouch(player, ball)) {
                return true;
            }
            return giveToInventoryOnly(player, ball);
        }
        if (giveToInventoryOnly(player, ball)) {
            return true;
        }
        return insertIntoAnyPouch(player, ball);
    }

    /**
     * 只往玩家背包安置一颗球（绝不触碰收纳袋）：
     * 用过的球先并入背包已有球堆或封成壳；满耐久散球先合并同组件堆叠；随后依次找快捷栏 0..8 → 主手 → 背包 9..35。
     */
    public static boolean giveToInventoryOnly(Player player, ItemStack ball) {
        if (ball.isEmpty()) {
            return true;
        }
        Inventory inventory = player.getInventory();

        // A. 用过的非球堆散球：优先并入已有同档球堆；若仍未放完则封壳后按球堆放进空位
        if (!BallClusterItem.isCluster(ball) && BallClusterTier.of(ball).isClustered()) {
            if (BallClusterItem.mergeIntoExisting(player, ball)) {
                inventory.setChanged();
                return true;
            }
            ItemStack shell = BallClusterItem.clusterize(ball.copy());
            if (BallClusterItem.isCluster(shell)) {
                if (placeInEmptySlot(player, inventory, shell, true)) {
                    ball.setCount(0);
                    return true;
                }
                return false;
            }
        }

        // B. 球堆壳：先并进背包里已有的同类未满壳，剩余再占空位
        if (BallClusterItem.isCluster(ball)) {
            if (mergeClusterIntoInventory(inventory, ball)) {
                ball.setCount(0);
                return true;
            }
            return placeInEmptySlot(player, inventory, ball, true);
        }

        // C. 满耐久 / 无耐久散球：先合并已有同种同组件堆叠，再占空位
        mergeLooseIntoInventory(inventory, ball);
        if (ball.isEmpty()) {
            return true;
        }
        return placeInEmptySlot(player, inventory, ball, true);
    }

    /** 依次尝试快捷栏 0..8 空格 → 主手空（绝不碰副手）→ 背包 9..35 空格。 */
    private static boolean placeInEmptySlot(Player player, Inventory inventory, ItemStack stack, boolean allowMainHand) {
        for (int i = 0; i < 9; i++) {
            if (inventory.getItem(i).isEmpty()) {
                inventory.setItem(i, stack.copy());
                stack.setCount(0);
                return true;
            }
        }
        if (allowMainHand && player.getMainHandItem().isEmpty()) {
            player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, stack.copy());
            stack.setCount(0);
            return true;
        }
        for (int i = 9; i < 36; i++) {
            if (inventory.getItem(i).isEmpty()) {
                inventory.setItem(i, stack.copy());
                stack.setCount(0);
                return true;
            }
        }
        return false;
    }

    private static int remainingCount(ItemStack ball) {
        if (ball.isEmpty()) {
            return 0;
        }
        return BallClusterItem.isCluster(ball) ? BallClusterItem.contents(ball).size() : ball.getCount();
    }

    private static boolean isDepleted(ItemStack ball) {
        return ball.isEmpty() || (BallClusterItem.isCluster(ball) && BallClusterItem.contents(ball).isEmpty());
    }

    // ===== 二、空气动力球回收 =====

    /**
     * 回收的球飞回来时的去向 —— 先收起来，最后才掉地上。
     *
     * <h2>按「球是不是用过的」分流到袋子的对应段（作者 2026-10-07 纠正）</h2>
     * <p>袋子里本来就是两段，各管各的：</p>
     * <ul>
     *   <li><b>满耐久的球 → 备用区</b>（弹药段）</li>
     *   <li><b>耐久不满的球 → 中转区</b>（转运段）</li>
     * </ul>
     * <p>之前这里无条件先试中转槽，于是<b>换弹时被换下来的满耐久球也进了中转区</b> —— 作者反馈过。</p>
     *
     * <h2>中转区满了要吭声</h2>
     * <p>一颗「用过的球」本该进中转区，却因为满了落到背包 ——
     * 这时返回 {@link Delivery#INVENTORY_TRANSIT_FULL}，让调用方给玩家一句提示，
     * 免得玩家事后不知道那颗球去哪儿了。</p>
     */
    public enum Delivery {
        /** 进了<b>备用区</b>（满耐久的球正该去那儿） */
        AMMO,
        /** 进了<b>中转区</b>（用过的球正该去那儿） */
        TRANSIT,
        /** 进了背包 —— 对应那一段满了、或者身上压根没戴袋子，属正常去向，不提示 */
        INVENTORY,
        /** <b>中转区满了</b>，本该进中转区的「用过的球」改放进背包 —— <b>要提醒玩家</b> */
        INVENTORY_TRANSIT_FULL,
        /** 哪儿都放不下，交给调用方掉成掉落物 */
        NOWHERE
    }

    /**
     * 回收交付 —— 外面包一层，只为了在**所有 return 路径**上都补一次客户端同步。
     *
     * <p>袋子的内容是 ItemStack 组件，服务端改了客户端不会自动知道；
     * 不同步的话 HUD 上那个弹药数就一直显示旧值（作者 2026-10-15 反馈
     * 「剩余弹药显示槽有延迟」）。</p>
     */
    public static Delivery deliverReturned(Player player, ItemStack ball) {
        Delivery delivery = deliverReturned0(player, ball);
        syncPouchToClient(player);
        return delivery;
    }

    private static Delivery deliverReturned0(Player player, ItemStack ball) {
        List<ItemStack> pouches = allPouchStacks(player);
        // ⚠️ 顺序改为「供弹装备位优先」（作者 2026-12-16）：
        //    副手 / 主手（pouchInHand）→ equippedPouchStacks（副手/暂存/饰品栏）→ 背包 0..35 其余。
        //    原来按 allPouchStacks 的「背包 0..35 在前、副手在后」顺序，背包里只要还有一只袋子
        //    就会抢先接走磁引手环吸回来的球。
        List<ItemStack> orderedPouches = new ArrayList<>(pouches.size());
        ItemStack inHandPouch = pouchInHand(player);
        if (!inHandPouch.isEmpty()) {
            orderedPouches.add(inHandPouch);
        }
        for (ItemStack equipped : equippedPouchStacks(player)) {
            if (!containsSameStack(orderedPouches, equipped)) {
                orderedPouches.add(equipped);
            }
        }
        for (ItemStack pouch : pouches) {
            if (!containsSameStack(orderedPouches, pouch)) {
                orderedPouches.add(pouch);
            }
        }
        // 满耐久 → 备用区；用过的 → 中转区
        boolean pristine = BallPouchItem.isPristine(ball);

        // ① 塞进袋子里对应的那一段 —— 挨个袋子试（背饰 / 腰带 / 护符可能各戴了一个）
        for (ItemStack pouch : orderedPouches) {
            boolean inserted = pristine
                    ? BallPouchItem.insertToAmmo(pouch, ball)
                    : BallPouchItem.insertToTransit(pouch, ball);
            if (inserted) {
                return pristine ? Delivery.AMMO : Delivery.TRANSIT;
            }
        }

        // ② 背包最靠前的位置（含快捷栏 —— 原版背包就是 0..35）
        Inventory inventory = player.getInventory();

        // ===== ②-0 ★ 先并进背包里**已有的同类壳**（作者 2026-10-15 反馈）=====
        //
        // 「球自己飞回来的情况下还是不会主动并入球堆」—— 根因就在这段：
        // 原先这里**只找空格**，从不看背包里有没有同类的壳，于是飞回来的球
        // 自己新建一个壳占一格，已有的壳原地不动。
        //
        // ⚠️ 比对时用的是 `asBall(ball)`（**壳里那颗球**），不是 ball 本身 ——
        //    传进来的 ball 在回收链上已经 clusterize 过，是个**壳**；
        //    拿壳去 matches 会因为 item 不同而永远失配（这个坑在袋子那边踩过）。
        //
        // ⚠️ `withAdded` 会静默失败（满 64 / 不匹配），必须核对返回值 ——
        //    加不进去就当没成，继续试下一个（这是 1.1.0.21 修「丢球」时立的规矩）。
        if (BallClusterItem.isCluster(ball) && mergeClusterIntoInventory(inventory, ball)) {
            ball.setCount(0);
            return pristine || pouches.isEmpty()
                    ? Delivery.INVENTORY
                    : Delivery.INVENTORY_TRANSIT_FULL;
        }

        // ===== ②-0b ★ 散球（非球堆）也先合并到已有同种同组件的堆叠（作者 2026-12-15）=====
        // 满耐久的普通球回收回来是一颗独立 ItemStack —— 原来这里直接找空格，于是每颗都占一个格。
        mergeLooseIntoInventory(inventory, ball);
        if (ball.isEmpty()) {
            return pristine || pouches.isEmpty()
                    ? Delivery.INVENTORY
                    : Delivery.INVENTORY_TRANSIT_FULL;
        }

        for (int i = 0; i < 36; i++) {
            if (inventory.getItem(i).isEmpty()) {
                inventory.setItem(i, ball.copy());
                ball.setCount(0);
                // 用过的球没能进中转区 → 那就是中转区满了（没戴袋子不算）
                return pristine || pouches.isEmpty()
                        ? Delivery.INVENTORY
                        : Delivery.INVENTORY_TRANSIT_FULL;
            }
        }
        // ③ 实在没地方 → 交给调用方掉成掉落物
        return Delivery.NOWHERE;
    }

    /** 将球堆壳里的球尽可能并入背包 0..35 已有的同类未满球堆，返回是否已全部并完。 */
    private static boolean mergeClusterIntoInventory(Inventory inventory, ItemStack ball) {
        for (int i = 0; i < 36 && !BallClusterItem.contents(ball).isEmpty(); i++) {
            ItemStack slot = inventory.getItem(i);
            if (!BallClusterItem.isCluster(slot)) {
                continue;
            }
            BallClusterContents existing = BallClusterItem.contents(slot);
            ItemStack probe = BallClusterItem.asBall(ball);
            if (probe.isEmpty() || !existing.hasRoom() || !existing.matches(probe)) {
                continue;
            }
            boolean touched = false;
            while (existing.hasRoom() && !BallClusterItem.contents(ball).isEmpty()) {
                ItemStack one = BallClusterItem.takeOne(ball);
                if (one.isEmpty()) {
                    break;
                }
                BallClusterContents after = existing.withAdded(one);
                if (after == existing) {
                    BallClusterItem.setContents(ball, BallClusterItem.contents(ball).withAdded(one));
                    break;
                }
                existing = after;
                touched = true;
            }
            if (touched) {
                BallClusterItem.setContents(slot, existing);
            }
            if (BallClusterItem.contents(ball).isEmpty()) {
                return true;
            }
        }
        return false;
    }

    /** 将非球堆散球先合并到背包 0..35 已有的同种同组件未满堆叠（0..8 快捷栏天然排在前面）。 */
    private static void mergeLooseIntoInventory(Inventory inventory, ItemStack ball) {
        if (BallClusterItem.isCluster(ball) || ball.getMaxStackSize() <= 1 || ball.isEmpty()) {
            return;
        }
        boolean merged = false;
        for (int i = 0; i < 36; i++) {
            ItemStack slot = inventory.getItem(i);
            if (slot.isEmpty() || !ItemStack.isSameItemSameComponents(slot, ball)) {
                continue;
            }
            int cap = slot.getMaxStackSize();
            if (slot.getCount() >= cap) {
                continue;
            }
            int move = Math.min(cap - slot.getCount(), ball.getCount());
            slot.grow(move);
            ball.shrink(move);
            merged = true;
            if (ball.isEmpty()) {
                break;
            }
        }
        if (merged) {
            inventory.setChanged();
        }
    }

    /**
     * <b>让客户端拿到最新的袋子内容</b> —— 改完袋子后必须调一次。
     *
     * <h2>为什么</h2>
     * <p>袋子的内容存在 {@code ItemStack} 的组件里，服务端改了组件<b>不会自动</b>同步给客户端。
     * 于是 {@code BallPouchHud}（副手栏上方那个弹药格）读到的还是旧值 ——
     * 作者 2026-10-15 反馈的「剩余弹药显示槽有延迟，要手动改一下袋子里的球才刷新」
     * 就是这个。</p>
     *
     * <h2>两条路</h2>
     * <ul>
     *   <li>背包 / 快捷栏里的袋子 —— 走原版菜单广播（它只把真正变了的槽发出去）</li>
     *   <li>饰品栏（Curios）里的袋子 —— Curios 只在「栈被换过」时才同步，
     *       所以显式写回一次，见 {@link BallPouchCurios#forceSync}</li>
     * </ul>
     */
    public static void syncPouchToClient(Player player) {
        if (player == null || player.level().isClientSide()) {
            return;
        }
        if (player instanceof net.minecraft.server.level.ServerPlayer serverPlayer) {
            serverPlayer.inventoryMenu.broadcastChanges();

            // 再把「选中弹药的当前数量」写进同步 attachment —— HUD 直接读那一个数。
            //
            // 只靠上面那句广播不够：**挂在饰品栏上的袋子**走的是 Curios 自己的同步，
            // 时机不由我们控制（作者实测「更新依旧不及时」）。而这个 attachment 带
            // `.sync(...)`，由框架保证发到客户端。
            ItemStack selected = BallAmmoSelection.selected(player);
            int count = selected.isEmpty() ? 0 : BallAmmoSelection.countOf(player, selected);
            serverPlayer.setData(ModAttachments.SELECTED_AMMO_COUNT.get(), count);
        }
        BallPouchCurios.forceSync(player);
    }

    // ===== 三、消耗 =====

    /**
     * 取一颗<b>同种</b>的球来用 —— 作者指定：不看耐久，顺序为中转槽同类 → 背包同类 →
     * 袋子弹药段。
     *
     * @param wanted 想要哪种球（只比对物品种类，不比耐久）
     * @return 取到的球；没有则返回 {@link ItemStack#EMPTY}
     */
    public static ItemStack takeSameKind(Player player, ItemStack wanted) {
        if (wanted.isEmpty()) {
            return ItemStack.EMPTY;
        }
        Inventory inventory = player.getInventory();

        // ① 收纳袋的中转槽里找同类 —— 每个袋子都看一遍
        for (ItemStack pouch : allPouchStacks(player)) {
            ItemStack fromTransit = BallPouchItem.takeSameKindFromTransit(pouch, wanted);
            if (!fromTransit.isEmpty()) {
                return fromTransit;
            }
        }

        // ② 背包里找同类（从前往后）
        for (int i = 0; i < 36; i++) {
            ItemStack slot = inventory.getItem(i);
            if (slot.isEmpty() || !BallPouchItem.sameKind(slot, wanted)) {
                continue;
            }
            ItemStack taken = slot.copyWithCount(1);
            slot.shrink(1);
            if (slot.isEmpty()) {
                inventory.setItem(i, ItemStack.EMPTY);
            }
            return taken;
        }

        // ③ 再退一步：收纳袋的弹药段（满耐久那些）
        for (ItemStack pouch : allPouchStacks(player)) {
            ItemStack fromAmmo = BallPouchItem.takeSameKindFromAmmo(pouch, wanted);
            if (!fromAmmo.isEmpty()) {
                return fromAmmo;
            }
        }
        return ItemStack.EMPTY;
    }

    /** 玩家身上（袋子或背包）有没有这种球 */
    public static boolean hasSameKind(Player player, ItemStack wanted) {
        for (ItemStack pouch : allPouchStacks(player)) {
            if (BallPouchItem.hasSameKindInTransit(pouch, wanted)
                    || BallPouchItem.hasSameKindInAmmo(pouch, wanted)) {
                return true;
            }
        }
        Inventory inventory = player.getInventory();
        for (int i = 0; i < 36; i++) {
            if (BallPouchItem.sameKind(inventory.getItem(i), wanted)) {
                return true;
            }
        }
        return false;
    }

    /** 所有收纳袋里的球（两段合起来，供界面统计用） */
    public static List<ItemStack> allBalls(Player player) {
        List<ItemStack> out = new ArrayList<>();
        for (ItemStack pouch : allPouchStacks(player)) {
            BallPouchContents contents = BallPouchItem.contents(pouch);
            out.addAll(contents.ammo());
            out.addAll(contents.transit());
        }
        return out;
    }

    /**
     * 玩家身上<b>所有</b>收纳袋的物品堆 —— 背包、快捷栏、饰品栏都算。
     *
     * <p>跟 {@link #findPouch} 的区别：那个只挑「最优先的一个」，
     * 这个把所有袋子都列出来。径向菜单统计弹药种类、自动装填找最低耐久的那颗，
     * 都需要看遍所有袋子，免得漏掉放在第二个袋子里的球。</p>
     */
    public static List<ItemStack> allPouchStacks(Player player) {
        List<ItemStack> out = new ArrayList<>();

        // 背包 + 快捷栏
        for (int i = 0; i < 36; i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (isPouch(stack)) {
                out.add(stack);
            }
        }

        // 副手 —— ⚠️ 它**不在** getItem(0..35) 里（副手槽是 40），以前这里漏了。
        // 后果很具体：副手拎着袋子打开界面时，菜单与容器的 stillValid 找不到袋子，
        // 每刻都判成「袋子不在了」→ 服务端立刻 closeContainer() → 界面刚开就关
        // （作者 2026-10-16 报的「界面突然关闭、吞球」的其中一条路径）。
        ItemStack offhand = player.getOffhandItem();
        if (isPouch(offhand)) {
            out.add(offhand);
        }

        // 饰品栏（装了 Curios 才有；没装时返回空列表，自动跳过）
        // 背饰 / 腰带 / 护符可以各戴一个袋子，所以这里要把每个都算上
        for (ItemStack worn : BallPouchCurios.findAllWornPouches(player)) {
            if (!containsSameStack(out, worn)) {
                out.add(worn);
            }
        }

        // ④ 装填期间被临时挪进隐藏槽的袋子（作者 2026-11-12 指定）
        //
        // ⚠️ 这一条不能漏：主手弩 + 副手袋子装填时，袋子会被挪进隐藏槽、
        //    副手换成球（见 BallAmmoAutoLoader）。那段时间里袋子**不在**副手，
        //    上面那条就找不到它 —— 于是「这次装填用了袋里哪颗球」「还剩多少」
        //    这类统计会漏掉整整一个袋子，HUD 上的数量会凭空少一截。
        for (ItemStack stashed : stashedPouches(player)) {
            if (!containsSameStack(out, stashed)) {
                out.add(stashed);
            }
        }

        return out;
    }

    /**
     * <b>供弹装备位的收纳袋</b>（作者 2026-12-16）—— 只有这三处算：
     * <ol>
     *   <li>副手；</li>
     *   <li>装填期间临时暂存到隐藏槽的那只副手袋子（{@link #stashedPouches}）；</li>
     *   <li>Curios 饰品栏（未装 Curios 时自然为空）。</li>
     * </ol>
     *
     * <p>⚠️ <b>绝不扫描背包 0..35（含主手与快捷栏）</b> —— 放在背包/快捷栏/主手里的袋子不算装备态，
     * 不能开弹药轮盘、不能给弩供弹、HUD 也不显示。回收/拾取入袋、菜单 stillValid、一键整理
     * 这些仍走 {@link #allPouchStacks}。</p>
     */
    public static List<ItemStack> equippedPouchStacks(Player player) {
        List<ItemStack> out = new ArrayList<>();
        if (player == null) {
            return out;
        }
        // 副手
        ItemStack offhand = player.getOffhandItem();
        if (isPouch(offhand)) {
            out.add(offhand);
        }
        // 装填期间暂存的副手袋子（POUCH_STASH 不向客户端同步，但服务端要统计）
        for (ItemStack stashed : stashedPouches(player)) {
            if (!containsSameStack(out, stashed)) {
                out.add(stashed);
            }
        }
        // 饰品栏（没装 Curios 时返回空列表，自动跳过）
        for (ItemStack worn : BallPouchCurios.findAllWornPouches(player)) {
            if (!containsSameStack(out, worn)) {
                out.add(worn);
            }
        }
        return out;
    }

    /** 供弹装备位（副手 / 暂存槽 / 饰品栏）上有没有收纳袋 */
    public static boolean hasEquippedPouch(Player player) {
        return player != null && !equippedPouchStacks(player).isEmpty();
    }

    // ===== 装填期间的袋子暂存（作者 2026-11-12 指定） =====

    /**
     * 隐藏槽里那个暂存的袋子；没有则返回 {@link ItemStack#EMPTY}。
     *
     * <p>规矩见 {@link ModAttachments#POUCH_STASH}：<b>只放收纳袋、
     * 只能经由装填进出</b>。所以这里的读写一律走下面两个方法，
     * 不在别处直接碰那个 attachment。</p>
     */
    public static ItemStack stashedPouch(Player player) {
        List<ItemStack> stash = player.getData(ModAttachments.POUCH_STASH.get());
        if (stash.isEmpty()) {
            return ItemStack.EMPTY;
        }
        ItemStack first = stash.get(0);
        return isPouch(first) ? first : ItemStack.EMPTY;
    }

    /** 隐藏槽里所有暂存的袋子（正常情况下最多一个） */
    public static List<ItemStack> stashedPouches(Player player) {
        List<ItemStack> stash = player.getData(ModAttachments.POUCH_STASH.get());
        if (stash.isEmpty()) {
            return List.of();
        }
        List<ItemStack> out = new ArrayList<>();
        for (ItemStack stack : stash) {
            if (isPouch(stack)) {
                out.add(stack);
            }
        }
        return out;
    }

    /** 隐藏槽里有没有暂存的袋子 */
    public static boolean hasStashedPouch(Player player) {
        return !stashedPouch(player).isEmpty();
    }

    /**
     * 把袋子放进隐藏槽。
     *
     * <p>⚠️ <b>只收收纳袋</b> —— 传别的物品进来会直接被拒并返回 {@code false}，
     * 这条是作者定的规矩（隐藏槽只装袋子），也防住「手滑把火把塞进去」这种事。</p>
     *
     * <p>⚠⚠️ <b>这里存的是原对象引用，不是 {@code copy()} 出来的副本</b>。
     * 原因是 {@link BallPouchItem#takeLowestDurability} 是<b>就地扣球</b>的 ——
     * 它改的是传进去那个 ItemStack 的组件。存副本的话，扣球扣在副本上，
     * 而副本和玩家手里那份就分了家：袋子里那颗球一颗没少，副手却拿到了一颗全新的，
     * 等于凭空刷球。存引用才能保证「扣球」与「放回副手」说的是同一个袋子。</p>
     *
     * @return true 表示已放进去了
     */
    public static boolean stashPouch(Player player, ItemStack pouch) {
        if (!isPouch(pouch)) {
            return false;
        }
        if (player.level().isClientSide()) {
            return false;
        }
        player.setData(ModAttachments.POUCH_STASH.get(), List.of(pouch));
        return true;
    }

    /**
     * 把隐藏槽里的袋子取出来并清空槽位。
     *
     * <p>取出来后由调用方决定放哪儿（正常是副手）。槽位一定会被清空 ——
     * 哪怕取出来的袋子因为副手被占而落到背包，也不会两边各留一份。</p>
     */
    public static ItemStack unstashPouch(Player player) {
        if (player.level().isClientSide()) {
            return ItemStack.EMPTY;
        }
        ItemStack pouch = stashedPouch(player);
        if (pouch.isEmpty()) {
            return ItemStack.EMPTY;
        }
        player.setData(ModAttachments.POUCH_STASH.get(), List.of());
        return pouch;
    }

    /** 列表里是否已经有同一个物品堆（按引用比，避免重复统计饰品栏那个） */
    private static boolean containsSameStack(List<ItemStack> list, ItemStack target) {
        for (ItemStack stack : list) {
            if (stack == target) {
                return true;
            }
        }
        return false;
    }
}
