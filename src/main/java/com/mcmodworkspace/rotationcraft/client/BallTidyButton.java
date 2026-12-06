package com.mcmodworkspace.rotationcraft.client;

import com.mcmodworkspace.rotationcraft.RotationCraft;
import com.mcmodworkspace.rotationcraft.client.compat.BallTidyCompat;
import com.mcmodworkspace.rotationcraft.network.TidyBallsPayload;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

/**
 * <b>背包 / 创造物品栏里的「整理球堆」小按钮 + 快捷键</b>。
 *
 * <h2>这一版（1.2.2.42）改了什么</h2>
 * <ul>
 *   <li><b>自绘 12×12 图标</b>：不再借用原版按钮精灵，改用猫猫画的两张贴图
 *       （{@code gui/tidy_button.png} / {@code gui/tidy_button_hovered.png}），
 *       悬停时换高亮那张。</li>
 *   <li><b>只出现在生存物品栏与创造物品栏</b>：箱子 / 工作台 / 熔炉 / 切石机 / 收纳袋 /
 *       铁砧一律不加（原来只要是个容器界面都会加，那是 bug）。</li>
 *   <li><b>位置改到副手槽正上方</b>：{@code y = guiTop + slot.y - 6 - SIZE}，
 *       水平与副手槽居中对齐；并且每次渲染实时跟随 {@code guiLeft / guiTop}，
 *       开关原版配方书导致面板平移时不会飘。</li>
 *   <li><b>快捷键解除静默、可改键、默认 R</b>，并改成 Screen 事件驱动
 *       （原来的 {@code consumeClick} 在容器界面里收不到键盘键）；
 *       同时接上外部整理模组的合并桥（{@link BallTidyCompat}）。</li>
 * </ul>
 */
@EventBusSubscriber(modid = RotationCraft.MOD_ID, value = Dist.CLIENT)
public final class BallTidyButton {

    /** 按钮边长（贴图也是 12×12，1:1 渲染） */
    private static final int SIZE = 12;

    /** 按钮底边距副手槽内容顶边的空隙：4px（距槽外框顶边 3px，创造模式下顶部恰好贴面板内沿不压边） */
    private static final int OFFHAND_GAP = 4;

    /** 副手槽的内容区边长（原版物品格） */
    private static final int SLOT_SIZE = 16;

    private static final Identifier TEX_NORMAL =
            Identifier.fromNamespaceAndPath(RotationCraft.MOD_ID, "textures/gui/tidy_button.png");
    private static final Identifier TEX_HOVERED =
            Identifier.fromNamespaceAndPath(RotationCraft.MOD_ID, "textures/gui/tidy_button_hovered.png");

    private static final KeyMapping.Category CATEGORY =
            new KeyMapping.Category(Identifier.fromNamespaceAndPath(RotationCraft.MOD_ID, "main"));

    /**
     * <b>整理球堆快捷键</b>（默认 {@code R}，玩家可在「控制 → 按键绑定」自由改键）。
     *
     * <p>用非独占上下文（与 {@code BallPouchKeys.NO_CONFLICT} 同一个），
     * 免得和大世界里的「长按 R 开弹药轮盘」标红冲突。</p>
     */
    public static final KeyMapping TIDY_KEY = new KeyMapping(
            "key.rotation_craft.tidy_balls",
            BallPouchKeys.NO_CONFLICT,
            com.mojang.blaze3d.platform.InputConstants.Type.KEYBOARD,
            com.mojang.blaze3d.platform.InputConstants.KEY_R,
            CATEGORY);

    /** 当前挂在界面里的那个按钮（用它做每帧位置刷新） */
    private static TidyButton activeButton;

    /** 静态初始化时把 IPN 适配器登记进来（没装 IPN 时会自己返回不可用） */
    static {
        BallTidyCompat.register(new com.mcmodworkspace.rotationcraft.client.compat.IpnSortProvider());
        BallTidyCompat.refreshActive();
    }

    private BallTidyButton() {
    }

    @SubscribeEvent
    public static void onRegisterKeys(RegisterKeyMappingsEvent event) {
        event.register(TIDY_KEY);
    }

    // ===================== 按钮本体 =====================

    /**
     * 自绘的 12×12 图标按钮。
     *
     * <p>⚠️ 26.2 的渲染钩子是 {@code extractContents}（{@code AbstractButton} 里是 abstract），
     * 而 {@code extractWidgetRenderState} 与 {@code extractDefaultSprite} 都是 <b>final</b> ——
     * 所以自定义外观只能在 {@code extractContents} 里画，并且<b>不要</b>去调
     * {@code extractDefaultSprite} / {@code extractDefaultLabel}（那会把原版按钮底板画上来）。</p>
     */
    private static final class TidyButton extends Button {

        private TidyButton(Button.Builder builder) {
            super(builder);
        }

        @Override
        protected void extractContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
            Identifier tex = this.isHoveredOrFocused() ? TEX_HOVERED : TEX_NORMAL;
            graphics.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, tex,
                    this.getX(), this.getY(), 0.0F, 0.0F,
                    SIZE, SIZE, SIZE, SIZE);
        }
    }

    // ===================== 界面初始化 =====================

    @SubscribeEvent
    public static void onScreenInit(ScreenEvent.Init.Post event) {
        Screen screen = event.getScreen();

        // ⚠️ 只允许生存物品栏与创造物品栏 —— 别的容器界面一律不加（作者 2026-12-06 指定）。
        boolean allowed = screen instanceof InventoryScreen
                || screen instanceof CreativeModeInventoryScreen;
        if (!allowed) {
            activeButton = null;
            return;   // 箱子 / 工作台 / 熔炉 / 切石机 / 收纳袋 / 铁砧 … 都不加
        }

        AbstractContainerScreen<?> containerScreen = (AbstractContainerScreen<?>) screen;
        TidyButton button = new TidyButton(Button.builder(
                Component.translatable("button.rotation_craft.tidy"),
                pressed -> ClientPacketDistributor.sendToServer(TidyBallsPayload.INSTANCE))
                .bounds(0, 0, SIZE, SIZE));
        button.setTooltip(Tooltip.create(Component.translatable("button.rotation_craft.tidy")));

        // 先摆一次（之后每帧由 refreshPlacement 跟着副手槽走）
        int[] pos = offhandButtonPosition(containerScreen);
        if (pos != null) {
            button.setX(pos[0]);
            button.setY(pos[1]);
            button.visible = true;
            button.active = true;
        } else {
            button.visible = false;
            button.active = false;
        }

        activeButton = button;
        event.addListener(button);
    }

    /**
     * <b>每帧刷新按钮位置与可见性</b>（作者 2026-12-06 指定的「动态更新」）。
     *
     * <p>为什么要每帧刷：开关原版配方书会让面板整体平移（{@code guiLeft} 变），
     * 创造物品栏切页签也会换布局 —— 一次算死的话按钮就会飘到别处，
     * 或者在建筑方块页签上残留。</p>
     */
    @SubscribeEvent
    public static void onScreenRender(ScreenEvent.Render.Pre event) {
        TidyButton button = activeButton;
        if (button == null) {
            return;
        }
        if (!(event.getScreen() instanceof AbstractContainerScreen<?> containerScreen)) {
            return;
        }
        if (!(containerScreen instanceof InventoryScreen)
                && !(containerScreen instanceof CreativeModeInventoryScreen)) {
            return;
        }

        // 创造物品栏：只有「生存物品栏」页签才显示（切到建筑/搜索/其它页签立刻隐藏）
        if (containerScreen instanceof CreativeModeInventoryScreen creative) {
            boolean inventoryTab = creative.isInventoryOpen();
            if (!inventoryTab) {
                button.visible = false;
                button.active = false;
                return;
            }
        }

        int[] pos = offhandButtonPosition(containerScreen);
        if (pos == null) {
            button.visible = false;
            button.active = false;
            return;
        }
        button.setX(pos[0]);
        button.setY(pos[1]);
        button.visible = true;
        button.active = true;
    }

    /** 界面切换时清掉引用，避免下一界面误用旧按钮 */
    @SubscribeEvent
    public static void onScreenClosing(ScreenEvent.Closing event) {
        activeButton = null;
        BallTidyCompat.cancelPending();
    }

    /**
     * <b>算出按钮坐标：副手槽正上方，距槽顶 6px（三分之一格），水平居中</b>。
     *
     * @return {@code {x, y}}；找不到副手槽时返回 {@code null}
     */
    private static int[] offhandButtonPosition(AbstractContainerScreen<?> screen) {
        Slot offhand = findOffhandSlot(screen);
        if (offhand == null) {
            return null;
        }
        int x = screen.getLeftPos() + offhand.x + (SLOT_SIZE - SIZE) / 2;
        int y = screen.getTopPos() + offhand.y - OFFHAND_GAP - SIZE;
        return new int[] { x, y };
    }

    /**
     * 从当前菜单里找玩家自己的副手槽。
     *
     * <p>注意创造物品栏的 {@code SlotWrapper} 会把 {@code InventoryMenu} 的菜单槽位号（{@code SHIELD_SLOT = 45}）
     * 传给 {@link Slot#getContainerSlot()}，此时槽位号 {@code 40} 反而是快捷栏第 5 格；
     * 普通生存背包里才是 {@link Inventory#SLOT_OFFHAND}（40）。</p>
     */
    private static Slot findOffhandSlot(AbstractContainerScreen<?> screen) {
        if (screen instanceof CreativeModeInventoryScreen creative) {
            if (!creative.isInventoryOpen()) {
                return null;
            }
            for (Slot slot : screen.getMenu().slots) {
                if (slot.container instanceof Inventory && slot.getContainerSlot() == InventoryMenu.SHIELD_SLOT) {
                    return slot;
                }
            }
            return null;
        }
        for (Slot slot : screen.getMenu().slots) {
            if (slot.container instanceof Inventory && slot.getContainerSlot() == Inventory.SLOT_OFFHAND) {
                return slot;
            }
        }
        return null;
    }

    // ===================== 快捷键 =====================

    /**
     * 键盘触发（{@code ScreenEvent.KeyPressed.Pre}）。
     *
     * <p>为什么用 Screen 事件而不是 {@code KeyMapping.consumeClick()}：后者在容器界面里
     * 收不到按键（原版把界面打开时的键盘输入先给了界面自己）——
     * 这也是原来「按 R 没反应」的根因。</p>
     */
    @SubscribeEvent
    public static void onKeyPressed(ScreenEvent.KeyPressed.Pre event) {
        if (!(event.getScreen() instanceof AbstractContainerScreen<?> containerScreen)) {
            return;   // 只在背包与容器界面生效
        }
        if (isTypingInTextBox(containerScreen)) {
            return;   // 玩家在搜索框里打 r —— 绝不整理
        }
        // 26.3：ScreenEvent.KeyPressed.Pre 没有 getKeyCode()/getScanCode()，改从 getKeyEvent() 取
        net.minecraft.client.input.KeyEvent keyEvent = event.getKeyEvent();
        // 26.3 的 KeyEvent 是 record(@InputConstants.Value int key, int keycode, int modifiers)：
        //   key     = 物理键码（就是 InputConstants.Key.getValue() 那一套，与 TIDY_KEY 同源）
        //   keycode = 另一套（布局相关），不能当主按键码用 —— 原来写反了，
        //             导致改键或换键盘布局后整理键直接失灵。
        int keyCode = keyEvent.key();
        int scanCode = keyEvent.keycode();
        int modifiers = event.getModifiers();

        // ① 外部整理模组（如 IPN）的整理键：不拦它，只登记延迟整理
        if (BallTidyCompat.isHandledByExternal(containerScreen, keyCode, scanCode, modifiers)) {
            ExternalSortTriggered(containerScreen);
            return;
        }

        // ② 本模组自己的键（用 getKey() 比键码 —— 26.2 的 KeyMapping.matches 要吃 KeyEvent 记录，
        //    这里直接比 InputConstants.Key 更稳，也不受那套记录类变动影响）
        if (!isBoundToKey(keyCode)) {
            return;
        }
        // 若本模组键与外部整理键重合，那一次已经由 IPN 接手 → 不重复发包
        if (BallTidyCompat.isSameAsExternalKey(TIDY_KEY)) {
            ExternalSortTriggered(containerScreen);
            return;
        }
        sendTidy();
    }

    /** 鼠标键版本（玩家可能把 TIDY_KEY 改绑成鼠标键） */
    @SubscribeEvent
    public static void onMousePressed(ScreenEvent.MouseButtonPressed.Pre event) {
        if (!(event.getScreen() instanceof AbstractContainerScreen<?> containerScreen)) {
            return;
        }
        if (isTypingInTextBox(containerScreen)) {
            return;
        }
        int button = event.getButton();
        if (BallTidyCompat.isHandledByExternalMouse(containerScreen, button)) {
            ExternalSortTriggered(containerScreen);
            return;
        }
        if (!isBoundToMouseButton(button)) {
            return;
        }
        sendTidy();
    }

    /** 延迟合并：外部模组已经接手这次按键，本模组等几刻再整理 */
    private static void ExternalSortTriggered(AbstractContainerScreen<?> screen) {
        BallTidyCompat.active();   // 触发一次探测（幂等）
        BallTidyCompat.scheduleDelayedTidy();
    }

    /** 玩家给 TIDY_KEY 绑的是不是这个键盘键 */
    private static boolean isBoundToKey(int keyCode) {
        com.mojang.blaze3d.platform.InputConstants.Key bound = TIDY_KEY.getKey();
        return bound.getType() == com.mojang.blaze3d.platform.InputConstants.Type.KEYBOARD
                && bound.getValue() == keyCode;
    }

    /** 玩家给 TIDY_KEY 绑的是不是这个鼠标键 */
    private static boolean isBoundToMouseButton(int button) {
        com.mojang.blaze3d.platform.InputConstants.Key bound = TIDY_KEY.getKey();
        return bound.getType() == com.mojang.blaze3d.platform.InputConstants.Type.MOUSE
                && bound.getValue() == button;
    }

    private static void sendTidy() {
        if (Minecraft.getInstance().player == null) {
            return;
        }
        ClientPacketDistributor.sendToServer(TidyBallsPayload.INSTANCE);
    }

    /** 当前是否正在文本框里输入（创造物品栏搜索框 / 任何 EditBox 聚焦） */
    private static boolean isTypingInTextBox(AbstractContainerScreen<?> screen) {
        if (screen.getFocused() instanceof EditBox editBox) {
            return editBox.isFocused();
        }
        return false;
    }

    /**
     * 每客户端刻推进「外部整理 → 延迟整理球堆」的计时。
     */
    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        BallTidyCompat.tickPending();
    }
}
