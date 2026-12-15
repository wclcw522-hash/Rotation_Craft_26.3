package com.mcmodworkspace.rotationcraft.client;

import com.mcmodworkspace.rotationcraft.BallPouchMenu;
import com.mcmodworkspace.rotationcraft.ModAttachments;
import com.mcmodworkspace.rotationcraft.network.TogglePouchPickupPayload;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

import java.util.List;

/**
 * 收纳袋的界面。
 *
 * <h2>结构：两个箱子界面叠起来</h2>
 * <p>作者指定的做法 —— 界面等于「上面一个带标题的容器、下面再来一个带标题的容器」，底下接玩家物品栏：</p>
 *
 * <pre>
 * ┌──────────────────────┐
 * │  备用区               │ ← 第一个标题区（17 像素）
 * ├──────────────────────┤
 * │ [弹药格 若干行]        │
 * ├──────────────────────┤
 * │  中转区               │ ← 第二个标题区，它同时就是两段之间的分隔
 * ├──────────────────────┤
 * │ [转运格 若干行]        │
 * ├──────────────────────┤
 * │  玩家物品栏            │
 * └──────────────────────┘
 * </pre>
 *
 * <p>因为多了第二个标题区，两段之间<b>不需要另画分隔线</b> —— 那条标题栏本身就是分界。</p>
 *
 * <h2>背景全部来自原版纹理</h2>
 * <p>贴的是原版大箱子那张 {@code textures/gui/container/generic_54.png}：
 * 标题区取纹理最顶上那 17 像素（实心）、槽位区取 v=17 起、玩家背包取 v=126 起。
 * 行数随等级变，所以按段取、每段高度按实际行数算。</p>
 *
 * <h2>按行居中绘制有效槽位</h2>
 * <p>每段行数按格数向上取整，末行（或低等级整段）常不满 15 格（如 1 级只有 9 格、2 级只有 12 格）。
 * 这些行只绘制实际解锁数量且连成一体水平居中，左右留白填原版底灰，不露出任何禁用格痕迹。</p>
 *
 * <h2>2026-10-17 的渲染重构（外观与行为零变化）</h2>
 * <p>把原来「一个 60 行的 {@code extractBackground} 从头画到尾」拆成按段推进的小步骤，
 * <b>所有 blit / fill 的参数、顺序、坐标、颜色都与重构前逐字一致</b>，
 * 只是把「当前 y 游标」变成了显式变量、把重复的贴图调用收进一个方法。
 * 另外加了两道**只在异常情况下才会生效**的守卫（正常窗口下完全不触发，见各自注释）。</p>
 */
public class BallPouchScreen extends AbstractContainerScreen<BallPouchMenu> {

    /**
     * <b>收纳袋专属的容器底图</b>（15 列）。
     *
     * <p>⚠️ 不再用原版 {@code generic_54.png}：它只有 176 宽 = 9 列，而且**槽位凹槽是画在纹理里的**，
     * 无论是横向拉伸还是平铺重复，凹槽周期都和 15 列对不上 ⇒ 物品与贴图必然错位
     * （作者 2026-10-17 报的「两个 9 格接起来」就是这么来的）。</p>
     *
     * <p>这张图由 {@code GenPouchTexture} 按 15 列的真实几何逐格生成：
     * 宽 = 8×2 + 14×18 + 16 = <b>284</b>，高 = 17 + 6×18 + 96 + 17 = <b>238</b>，
     * 分段为「顶部标题 v=0 / 槽位 v=17 / 玩家 v=125 / 中段直边框标题 v=221」。几何和原版公式一致，只是列数不同。</p>
     */
    private static final Identifier CONTAINER_TEXTURE =
            Identifier.fromNamespaceAndPath("rotation_craft", "textures/gui/ball_pouch.png");

    /** 底图的实际尺寸（blit 用它归一化 UV —— 必须与图片真实尺寸一致） */
    private static final int TEX_W = 284;
    private static final int TEX_H = 238;

    /** 纹理里中段分隔标题条（「中转区」）的起始 v —— 作者 2026-12-15 新增 */
    private static final int SECTION_TITLE_V = 221;

    /** 纹理里标题区的高度 */
    private static final int TITLE_HEIGHT = 17;

    /** 纹理里槽位区的起始 v */
    private static final int SLOTS_V = 17;

    /** 纹理里玩家背包区的起始 v 与高度 */
    private static final int PLAYER_V = 125;
    private static final int PLAYER_H = 96;

    /** 标题栏计数：未满时的柔和次级深灰 */
    private static final int COUNT_COLOR = 0xFF707070;

    /** 标题栏计数：已满时的低饱和暗砖红 */
    private static final int FULL_COUNT_COLOR = 0xFF943A3A;

    /** 标题文字颜色 */
    private static final int TITLE_COLOR = 0xFF404040;

    /** 标题文字距左 / 距顶的位置（与 AbstractContainerScreen 一致） */
    private static final int TITLE_INSET_X = 8;
    private static final int TITLE_INSET_Y = 6;

    /** 格数统计紧跟在标题文字右侧时的水平间距 */
    private static final int COUNT_GAP = 5;

    /** 物品栏右侧空白处的「拾取入袋」拨动开关布局（仅在收纳袋界面出现） */
    private static final int SWITCH_CENTER_X = 251;
    private static final int SWITCH_W = 28;
    private static final int SWITCH_H = 14;
    private static final int SWITCH_X = SWITCH_CENTER_X - SWITCH_W / 2;
    private static final int SWITCH_Y_OFFSET = 34;
    private static final int SWITCH_TITLE_Y_OFFSET = 22;
    private static final int SWITCH_STATE_Y_OFFSET = 52;
    private static final int SWITCH_HIT_LEFT = 229;
    private static final int SWITCH_HIT_RIGHT = 273;
    private static final int SWITCH_HIT_TOP_OFFSET = 20;
    private static final int SWITCH_HIT_BOTTOM_OFFSET = 62;
    private static final int SWITCH_ON_TEXT_COLOR = 0xFF3F6F36;

    public BallPouchScreen(BallPouchMenu menu, Inventory inventory, Component title) {
        // 尺寸必须走构造参数 —— 26.x 里 imageWidth / imageHeight 是 final 字段。
        // 宽度跟着袋子的列数走（作者 2026-10-17 把每行槽位改成 18 ⇒ 宽度同步变宽），
        // 所以不能再写死 176，改从 menu.guiWidth() 取。
        super(menu, inventory, title, menu.guiWidth(), menu.guiHeight());

        // 「物品栏」标签左缘与居中后的玩家背包第一格严丝合缝对齐（作者 2026-12-15）：
        // 玩家区居中块从 x=58 起，槽位内容再加 4（原版槽位内边距）⇒ 62 = 8 + 54。
        this.inventoryLabelX = TITLE_INSET_X + BallPouchMenu.PLAYER_INSET;
        // inventoryLabelY 用父类默认（imageHeight - 94）—— 自然落在转运段与玩家背包之间的缝隙里。
    }

    /**
     * 「放得下就 1.0，放不下就按比例缩」—— 让界面自动适配原版的 GUI 缩放。
     *
     * <h2>为什么需要它（作者 2026-10-17 要求「自动适配原版的调节尺寸」）</h2>
     * <p>原版会把 {@code guiScale} 自动调到一个能让<b>逻辑分辨率至少 320×240</b> 的值，
     * 但<b>不会更低</b>。而本界面的高度是随袋子等级变的 —— 高等级袋子（两段各 6 行）
     * 能到 260 以上，<b>超过 240 就必然被挤出屏幕</b>：
     * 26.2 的 {@code RenderPass.enableScissor} 对越界<b>不做 clamp</b>，
     * 会直接抛 {@code IllegalArgumentException} 打崩整帧 —— 也就是作者报的联机崩溃。</p>
     *
     * <p>所以这里按「窗口逻辑尺寸」算一个不超过 1 的缩放倍率，
     * 窗口够大时<b>恒为 1.0（什么都不变）</b>，只有真的放不下才等比缩小。</p>
     *
     * @return 1.0 表示不需要缩放
     */
    private float fitScale() {
        final var window = net.minecraft.client.Minecraft.getInstance().getWindow();
        final int screenWidth = window.getGuiScaledWidth();
        final int screenHeight = window.getGuiScaledHeight();
        if (screenWidth <= 2 || screenHeight <= 2) {
            return 0.1F;
        }
        // 留 2 像素余量，避免正好贴边时仍被判越界
        final float byWidth = (screenWidth - 2.0F) / this.imageWidth;
        final float byHeight = (screenHeight - 2.0F) / this.imageHeight;
        return Math.max(0.1F, Math.min(1.0F, Math.min(byWidth, byHeight)));
    }

    private float scaleOffsetX(float scale) {
        final float screenWidth = net.minecraft.client.Minecraft.getInstance().getWindow().getGuiScaledWidth();
        return (screenWidth - this.imageWidth * scale) / 2.0F - this.leftPos * scale;
    }

    private float scaleOffsetY(float scale) {
        final float screenHeight = net.minecraft.client.Minecraft.getInstance().getWindow().getGuiScaledHeight();
        return (screenHeight - this.imageHeight * scale) / 2.0F - this.topPos * scale;
    }

    private MouseButtonEvent toLocalMouseEvent(MouseButtonEvent event) {
        final float scale = this.fitScale();
        if (scale >= 1.0F) {
            return event;
        }
        double localX = (event.x() - scaleOffsetX(scale)) / scale;
        double localY = (event.y() - scaleOffsetY(scale)) / scale;
        return new MouseButtonEvent(localX, localY, event.buttonInfo());
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        final MouseButtonEvent local = toLocalMouseEvent(event);
        if (local.button() == 0 && isInsidePickupSwitch(local.x() - this.leftPos, local.y() - this.topPos)) {
            togglePickupPriority();
            return true;
        }
        return super.mouseClicked(local, doubleClick);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        return super.mouseReleased(toLocalMouseEvent(event));
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
        final float scale = this.fitScale();
        if (scale >= 1.0F) {
            return super.mouseDragged(event, dragX, dragY);
        }
        return super.mouseDragged(toLocalMouseEvent(event), dragX / scale, dragY / scale);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        final float scale = this.fitScale();
        if (scale >= 1.0F) {
            return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
        }
        double localX = (mouseX - scaleOffsetX(scale)) / scale;
        double localY = (mouseY - scaleOffsetY(scale)) / scale;
        return super.mouseScrolled(localX, localY, scrollX, scrollY);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        final float scale = this.fitScale();
        if (scale >= 1.0F) {
            // 放得下 ⇒ 与原来完全相同，一个像素都不动
            super.extractRenderState(graphics, mouseX, mouseY, partialTick);
            return;
        }

        final float offsetX = scaleOffsetX(scale);
        final float offsetY = scaleOffsetY(scale);

        final var pose = graphics.pose();
        pose.pushMatrix();
        try {
            pose.translate(offsetX, offsetY);
            pose.scale(scale, scale);
            final int localMouseX = Math.round((mouseX - offsetX) / scale);
            final int localMouseY = Math.round((mouseY - offsetY) / scale);
            super.extractRenderState(graphics, localMouseX, localMouseY, partialTick);
        } finally {
            pose.popMatrix();
        }
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(graphics, mouseX, mouseY, partialTick);

        final int x = this.leftPos;
        // 纵向游标：从界面顶部往下推，每画完一段就前进对应高度。
        int y = this.topPos;

        // ① 顶部标题区（「备用区」）
        drawTopTitleBar(graphics, x, y);
        y += TITLE_HEIGHT;

        // ② 弹药段（按行绘制：满行贴全宽，不满行底灰居中贴连续有效槽位）
        final int ammoHeight = this.menu.ammoRows() * BallPouchMenu.SLOT_STEP;
        drawSectionSlotRows(graphics, x, y, this.menu.tier().ammoSlots(), this.menu.ammoRows());
        y += ammoHeight;

        // ③ 中段分隔标题条（「中转区」文字画在 extractLabels 里）
        drawSectionTitleBar(graphics, x, y);
        y += BallPouchMenu.SECTION_TITLE_HEIGHT;

        // ④ 转运段
        final int transitHeight = this.menu.transitRows() * BallPouchMenu.SLOT_STEP;
        drawSectionSlotRows(graphics, x, y, this.menu.tier().transitSlots(), this.menu.transitRows());
        y += transitHeight;

        // ⑤ 玩家背包区（纹理里位置固定）
        drawPlayerArea(graphics, x, y);
    }

    /**
     * 贴一条标题栏（纹理 v=0 起那 17 像素，实心区）。
     *
     * <p>⚠️ 守卫：目标区域若整条落在窗口外就跳过 —— 26.2 的 {@code RenderPass.enableScissor}
     * <b>对越界不做 clamp，会直接抛 IllegalArgumentException 打崩整帧</b>。
     * 正常窗口下这条判断永远为假，<b>画面一点都不会变</b>。</p>
     */
    private void drawTopTitleBar(GuiGraphicsExtractor graphics, int x, int y) {
        if (!isRowVisible(y, TITLE_HEIGHT)) {
            return;
        }
        graphics.blit(RenderPipelines.GUI_TEXTURED, CONTAINER_TEXTURE,
                x, y, 0.0F, 0.0F, this.imageWidth, TITLE_HEIGHT, TEX_W, TEX_H);
    }

    /**
     * 贴<b>中段分隔标题条</b>（纹理 v=221 起 17 像素，专供「中转区」）—— 作者 2026-12-15。
     *
     * <p>左右 4px 取原版槽位区的竖直直边框，不再有圆角豁口；末行与「中转区」首行槽位的上深灰边严丝合缝。</p>
     */
    private void drawSectionTitleBar(GuiGraphicsExtractor graphics, int x, int y) {
        if (!isRowVisible(y, TITLE_HEIGHT)) {
            return;
        }
        graphics.blit(RenderPipelines.GUI_TEXTURED, CONTAINER_TEXTURE,
                x, y, 0.0F, (float) SECTION_TITLE_V, this.imageWidth, TITLE_HEIGHT, TEX_W, TEX_H);
    }

    /**
     * 按行绘制一段槽位背景：
     * <ul>
     *   <li>满行（15 格）直接整行 blit；</li>
     *   <li>不满行先用中段干净直边框底板铺纯底灰与左右边框，再把该行 {@code rowCount} 个连续凹槽居中贴上，
     *       彻底不露出任何禁用槽位痕迹。</li>
     * </ul>
     */
    private void drawSectionSlotRows(GuiGraphicsExtractor graphics, int x, int startY, int totalSlots, int rows) {
        final int step = BallPouchMenu.SLOT_STEP;
        for (int row = 0; row < rows; row++) {
            final int rowY = startY + row * step;
            if (!isRowVisible(rowY, step)) {
                continue;
            }
            final int rowCount = BallPouchMenu.rowSlotCount(totalSlots, row);
            if (rowCount >= BallPouchMenu.POUCH_COLUMNS) {
                graphics.blit(RenderPipelines.GUI_TEXTURED, CONTAINER_TEXTURE,
                        x, rowY, 0.0F, (float) SLOTS_V, this.imageWidth, step, TEX_W, TEX_H);
                continue;
            }
            // 用干净直边框纯底灰条铺满 18px 行底板（17px + 1px）
            graphics.blit(RenderPipelines.GUI_TEXTURED, CONTAINER_TEXTURE,
                    x, rowY, 0.0F, (float) SECTION_TITLE_V, this.imageWidth, TITLE_HEIGHT, TEX_W, TEX_H);
            graphics.blit(RenderPipelines.GUI_TEXTURED, CONTAINER_TEXTURE,
                    x, rowY + TITLE_HEIGHT, 0.0F, (float) SECTION_TITLE_V, this.imageWidth, 1, TEX_W, TEX_H);
            if (rowCount > 0) {
                final int frameX = x + (BallPouchMenu.SIDE_PADDING - 1) + BallPouchMenu.centeredRowOffsetX(rowCount);
                graphics.blit(RenderPipelines.GUI_TEXTURED, CONTAINER_TEXTURE,
                        frameX, rowY, (float) (BallPouchMenu.SIDE_PADDING - 1), (float) SLOTS_V,
                        rowCount * step, step, TEX_W, TEX_H);
            }
        }
    }

    /** 贴玩家背包区（含快捷栏）。守卫理由同上。 */
    private void drawPlayerArea(GuiGraphicsExtractor graphics, int x, int y) {
        if (!isRowVisible(y, PLAYER_H)) {
            return;
        }
        graphics.blit(RenderPipelines.GUI_TEXTURED, CONTAINER_TEXTURE,
                x, y, 0.0F, (float) PLAYER_V, this.imageWidth, PLAYER_H, TEX_W, TEX_H);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        super.extractLabels(graphics, mouseX, mouseY);

        // 注意：extractLabels 已处于 pose.translate(leftPos, topPos) 的本地坐标系中，坐标绝不可再加 leftPos / topPos
        final Component transitTitle = Component.translatable("container.rotation_craft.ball_pouch.transit");
        final int transitLabelY = this.menu.sectionTitleTop() + TITLE_INSET_Y;
        graphics.text(this.font, transitTitle, TITLE_INSET_X, transitLabelY, TITLE_COLOR, false);

        // ===== 格数占用计数（紧跟在标题文字右侧，避开 JEI 等右侧面板）=====
        final int ammoTotal = this.menu.tier().ammoSlots();
        final int transitTotal = this.menu.tier().transitSlots();
        final int ammoPositions = this.menu.ammoRows() * BallPouchMenu.POUCH_COLUMNS;

        int ammoUsed = 0;
        for (int i = 0; i < ammoTotal; i++) {
            if (!this.menu.slots.get(i).getItem().isEmpty()) {
                ammoUsed++;
            }
        }
        int transitUsed = 0;
        for (int i = 0; i < transitTotal; i++) {
            if (!this.menu.slots.get(ammoPositions + i).getItem().isEmpty()) {
                transitUsed++;
            }
        }

        // 顶部标题旁：弹药段计数
        final String ammoText = ammoUsed + "/" + ammoTotal;
        final int ammoCountX = this.titleLabelX + this.font.width(this.title) + COUNT_GAP;
        graphics.text(this.font, ammoText, ammoCountX, this.titleLabelY,
                ammoUsed >= ammoTotal ? FULL_COUNT_COLOR : COUNT_COLOR, false);

        // 中段标题旁：中转段计数
        final String transitText = transitUsed + "/" + transitTotal;
        final int transitCountX = TITLE_INSET_X + this.font.width(transitTitle) + COUNT_GAP;
        graphics.text(this.font, transitText, transitCountX, transitLabelY,
                transitUsed >= transitTotal ? FULL_COUNT_COLOR : COUNT_COLOR, false);

        // ===== 玩家物品栏右侧空白处：「拾取入袋」原版风格拨动开关 =====
        drawPickupPrioritySwitch(graphics, mouseX - this.leftPos, mouseY - this.topPos);
    }

    @Override
    protected void extractTooltip(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        super.extractTooltip(graphics, mouseX, mouseY);
        if (!this.menu.getCarried().isEmpty()) {
            return;
        }
        if (isInsidePickupSwitch(mouseX - this.leftPos, mouseY - this.topPos)) {
            final boolean enabled = isPickupPriorityEnabled();
            final Component titleLine = Component.translatable(enabled
                            ? "tooltip.rotation_craft.pouch.pickup_title_on"
                            : "tooltip.rotation_craft.pouch.pickup_title_off")
                    .withStyle(enabled ? ChatFormatting.GREEN : ChatFormatting.GRAY);
            final Component descLine = Component.translatable("tooltip.rotation_craft.pouch.pickup_desc")
                    .withStyle(ChatFormatting.GRAY);
            final Component noteLine = Component.translatable("tooltip.rotation_craft.pouch.pickup_note")
                    .withStyle(ChatFormatting.DARK_GRAY);
            graphics.setComponentTooltipForNextFrame(this.font, List.of(titleLine, descLine, noteLine), mouseX, mouseY);
        }
    }

    private static boolean isPickupPriorityEnabled() {
        final var player = Minecraft.getInstance().player;
        return player == null || player.getData(ModAttachments.POUCH_PICKUP_PRIORITY.get());
    }

    private void togglePickupPriority() {
        final var mc = Minecraft.getInstance();
        mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
        final boolean next = !isPickupPriorityEnabled();
        if (mc.player != null) {
            mc.player.setData(ModAttachments.POUCH_PICKUP_PRIORITY.get(), next);
        }
        ClientPacketDistributor.sendToServer(new TogglePouchPickupPayload(next));
    }

    private boolean isInsidePickupSwitch(double localX, double localY) {
        final int playerAreaY = this.imageHeight - PLAYER_H;
        return localX >= SWITCH_HIT_LEFT && localX <= SWITCH_HIT_RIGHT
                && localY >= playerAreaY + SWITCH_HIT_TOP_OFFSET
                && localY <= playerAreaY + SWITCH_HIT_BOTTOM_OFFSET;
    }

    private void drawPickupPrioritySwitch(GuiGraphicsExtractor graphics, int localMouseX, int localMouseY) {
        final int playerAreaY = this.imageHeight - PLAYER_H;
        final boolean enabled = isPickupPriorityEnabled();
        final boolean hovered = isInsidePickupSwitch(localMouseX, localMouseY);

        // 1. 顶部小标题「拾取入袋」
        final Component header = Component.translatable("gui.rotation_craft.pouch.pickup_priority");
        final int headerX = SWITCH_CENTER_X - this.font.width(header) / 2;
        graphics.text(this.font, header, headerX, playerAreaY + SWITCH_TITLE_Y_OFFSET, TITLE_COLOR, false);

        // 2. 原版像素风横向拨动开关（28×14）
        final int sx = SWITCH_X;
        final int sy = playerAreaY + SWITCH_Y_OFFSET;

        // 1px 原版凹槽外框
        graphics.fill(sx, sy, sx + SWITCH_W - 1, sy + 1, 0xFF373737);
        graphics.fill(sx, sy, sx + 1, sy + SWITCH_H - 1, 0xFF373737);
        graphics.fill(sx + 1, sy + SWITCH_H - 1, sx + SWITCH_W, sy + SWITCH_H, 0xFFFFFFFF);
        graphics.fill(sx + SWITCH_W - 1, sy + 1, sx + SWITCH_W, sy + SWITCH_H, 0xFFFFFFFF);
        graphics.fill(sx + SWITCH_W - 1, sy, sx + SWITCH_W, sy + 1, 0xFF8B8B8B);
        graphics.fill(sx, sy + SWITCH_H - 1, sx + 1, sy + SWITCH_H, 0xFF8B8B8B);

        // 轨道内底（26×12）与顶部 1px 微凹阴影
        final int trackColor = enabled
                ? (hovered ? 0xFF68A35A : 0xFF5B8F4E)
                : (hovered ? 0xFF888888 : 0xFF7B7B7B);
        final int trackTopShadow = enabled ? 0xFF46733B : 0xFF646464;
        graphics.fill(sx + 1, sy + 1, sx + SWITCH_W - 1, sy + SWITCH_H - 1, trackColor);
        graphics.fill(sx + 1, sy + 1, sx + SWITCH_W - 1, sy + 2, trackTopShadow);

        // 立体滑块钮（12×12）
        final int knobX = enabled ? (sx + 15) : (sx + 1);
        final int knobY = sy + 1;
        final int knobW = 12;
        final int knobH = 12;
        final int knobFace = hovered ? 0xFFE4E4E4 : 0xFFD6D6D6;
        graphics.fill(knobX, knobY, knobX + knobW, knobY + knobH, knobFace);
        graphics.fill(knobX, knobY, knobX + knobW - 1, knobY + 1, 0xFFFFFFFF);
        graphics.fill(knobX, knobY, knobX + 1, knobY + knobH - 1, 0xFFFFFFFF);
        graphics.fill(knobX + 1, knobY + knobH - 1, knobX + knobW, knobY + knobH, 0xFF555555);
        graphics.fill(knobX + knobW - 1, knobY + 1, knobX + knobW, knobY + knobH, 0xFF555555);
        graphics.fill(knobX + 4, knobY + 3, knobX + 5, knobY + 9, 0xFFB4B4B4);
        graphics.fill(knobX + 7, knobY + 3, knobX + 8, knobY + 9, 0xFFB4B4B4);

        // 3. 底部状态小字「开启 / 关闭」
        final Component state = Component.translatable(
                enabled ? "gui.rotation_craft.pouch.pickup_on" : "gui.rotation_craft.pouch.pickup_off");
        final int stateX = SWITCH_CENTER_X - this.font.width(state) / 2;
        graphics.text(this.font, state, stateX, playerAreaY + SWITCH_STATE_Y_OFFSET,
                enabled ? SWITCH_ON_TEXT_COLOR : COUNT_COLOR, false);
    }

    /**
     * 给定纵向区间 {@code [y, y + height)} 是否与窗口有交集。
     *
     * <p>⚠️ 这是纯防御判断：**它的存在不会改变任何正常情况下的绘制**
     * （窗口够高时恒为 true）。它只在窗口被压得极小、或者坐标因为 resize 竞态
     * 落到屏幕外时才拦一下，避免把越界的几何交给 26.2 的 scissor 而崩掉整帧。</p>
     *
     * <p>（原先这上面还挂着一段「光标拿着球时画小加号」的说明 —— 那是错位的：
     * 那个功能实现 {@code BallClusterDecorator} 里，本类从未画过加号。）</p>
     */
    private boolean isRowVisible(int y, int height) {
        final int screenHeight = net.minecraft.client.Minecraft.getInstance()
                .getWindow().getGuiScaledHeight();
        final float scale = this.fitScale();
        if (scale >= 1.0F) {
            return y + height > 0 && y < screenHeight;
        }
        final float offsetY = scaleOffsetY(scale);
        final float screenY = y * scale + offsetY;
        final float screenH = height * scale;
        return screenY + screenH > 0.0F && screenY < screenHeight;
    }
}
