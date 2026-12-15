package com.mcmodworkspace.rotationcraft.client;

import com.mcmodworkspace.rotationcraft.BallPouchMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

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
 * <h2>用不到的格子盖灰</h2>
 * <p>每段行数按格数向上取整，末行常常用不满（如 2 级 12 格 = 第 2 行只占 3 格）。
 * 那些位置在 {@link BallPouchMenu} 里标成「不激活」，这里从右往左涂成银灰色。</p>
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
     * 宽 = 8×2 + 14×18 + 16 = <b>284</b>，高 = 17 + 6×18 + 96 = <b>221</b>，
     * 分段为「标题 v=0 / 槽位 v=17 / 玩家 v=125」。几何和原版公式一致，只是列数不同。</p>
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

    /** 盖住未解锁格子用的银灰色（与容器边框同色系） */
    private static final int LOCKED_COLOR = 0xFFC6C6C6;

    /** 标题栏右侧计数：未满时的柔和次级深灰（作者 2026-12-15） */
    private static final int COUNT_COLOR = 0xFF6E6E6E;

    /** 标题栏右侧计数：已满时的低饱和暗砖红（作者 2026-12-15） */
    private static final int FULL_COUNT_COLOR = 0xFF8B3A3A;

    /** 标题文字颜色 */
    private static final int TITLE_COLOR = 0xFF404040;

    /** 标题文字距左 / 距顶的位置（与 AbstractContainerScreen 一致） */
    private static final int TITLE_INSET_X = 8;
    private static final int TITLE_INSET_Y = 6;

    /** 未解锁格子的遮罩尺寸（槽位内容 16×16 + 两侧各 1 像素边框 = 18×18） */
    private static final int LOCK_MASK = 18;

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
        return super.mouseClicked(toLocalMouseEvent(event), doubleClick);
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

        // ② 弹药段
        final int ammoHeight = this.menu.ammoRows() * 18;
        drawSlotRows(graphics, x, y, ammoHeight);
        y += ammoHeight;

        // ③ 中段分隔标题条（「中转区」文字改在 extractLabels 里画 —— 作者 2026-12-15）
        drawSectionTitleBar(graphics, x, y);
        y += BallPouchMenu.SECTION_TITLE_HEIGHT;

        // ④ 转运段
        final int transitHeight = this.menu.transitRows() * 18;
        drawSlotRows(graphics, x, y, transitHeight);
        y += transitHeight;

        // ⑤ 玩家背包区（纹理里位置固定）
        drawPlayerArea(graphics, x, y);

        // ⑥ 未解锁的格子 → 柔和浅凹槽
        shadeLockedSlots(graphics, x);

        // ⑦ 当前正在打开的那只收纳袋所在槽位 → 极淡锁定提示
        shadeOpenPouchSlot(graphics, x);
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
     * 从纹理的槽位区取 {@code height} 像素高的一段贴到 (x, y)。
     *
     * <p>守卫理由同上 —— 正常窗口下不触发。</p>
     */
    private void drawSlotRows(GuiGraphicsExtractor graphics, int x, int y, int height) {
        if (height <= 0 || !isRowVisible(y, height)) {
            return;
        }
        graphics.blit(RenderPipelines.GUI_TEXTURED, CONTAINER_TEXTURE,
                x, y, 0.0F, (float) SLOTS_V, this.imageWidth, height, TEX_W, TEX_H);
    }

    /** 贴玩家背包区（含快捷栏）。守卫理由同上。 */
    private void drawPlayerArea(GuiGraphicsExtractor graphics, int x, int y) {
        if (!isRowVisible(y, PLAYER_H)) {
            return;
        }
        graphics.blit(RenderPipelines.GUI_TEXTURED, CONTAINER_TEXTURE,
                x, y, 0.0F, (float) PLAYER_V, this.imageWidth, PLAYER_H, TEX_W, TEX_H);
    }

    /**
     * 把未解锁的格子盖成银灰色。
     *
     * <p>盖的是「槽位框」那一整块：原版槽位内容区 16×16、外面还有 1 像素边框，
     * 所以从 {@code slot.x - 1} 起盖 18×18 正好铺满，相邻槽位之间不留缝。</p>
     *
     * <p>守卫：遮罩中心落在窗口外就跳过（同上，正常窗口下不触发）。</p>
     */
    private void shadeLockedSlots(GuiGraphicsExtractor graphics, int x) {
        for (Slot slot : this.menu.slots) {
            if (slot.isActive() || slot.x < 0) {
                continue;
            }
            final int sx = x + slot.x - 1;
            final int sy = this.topPos + slot.y - 1;
            if (!isRowVisible(sy, LOCK_MASK)) {
                continue;
            }
            // 先清掉原版深凹槽（作者 2026-12-15 精修：改成原版风格的低对比浅凹槽）
            graphics.fill(sx, sy, sx + LOCK_MASK, sy + LOCK_MASK, LOCKED_COLOR);
            graphics.fill(sx, sy, sx + 17, sy + 1, 0xFFB0B0B0);            // 顶边 1px（柔和微凹阴影）
            graphics.fill(sx, sy, sx + 1, sy + 17, 0xFFB0B0B0);            // 左边 1px
            graphics.fill(sx + 1, sy + 17, sx + 18, sy + 18, 0xFFD4D4D4);  // 底边 1px（柔和微高光）
            graphics.fill(sx + 17, sy + 1, sx + 18, sy + 18, 0xFFD4D4D4);  // 右边 1px
            graphics.fill(sx + 1, sy + 1, sx + 17, sy + 17, 0xFFBEBEBE);   // 内部 16×16（比底板沉 1 度）
            graphics.fill(sx + 17, sy, sx + 18, sy + 1, 0xFFBEBEBE);       // 右上角点
            graphics.fill(sx, sy + 17, sx + 1, sy + 18, 0xFFBEBEBE);       // 左下角点
        }
    }

    /**
     * <b>当前正在打开的那只收纳袋所在槽位 → 极淡锁定提示</b>（作者 2026-12-15）。
     *
     * <p>⚠️ 只用 <b>引用相等</b>（{@code slot.getItem() == this.menu.pouch()}）判。
     * 客户端那份 pouch 是网络反序列化新对象，引用往往恒不相等 —— 那就什么都不画，
     * <b>宁缺毋滥</b>：绝不用 isSameItem 把背包里另一只同级袋子也染灰。</p>
     */
    private void shadeOpenPouchSlot(GuiGraphicsExtractor graphics, int x) {
        final var slots = this.menu.slots;
        final int from = this.menu.pouchSlotCount();
        for (int i = from; i < slots.size(); i++) {
            Slot slot = slots.get(i);
            if (slot.x < 0) {
                continue;
            }
            if (slot.getItem() == this.menu.pouch()) {
                graphics.fill(x + slot.x, this.topPos + slot.y,
                        x + slot.x + 16, this.topPos + slot.y + 16, 0x28000000);
            }
        }
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        super.extractLabels(graphics, mouseX, mouseY);

        // 中转区标题（原来画在 extractBackground 里 —— 作者 2026-12-15 挪到这一层）
        graphics.text(this.font,
                Component.translatable("container.rotation_craft.ball_pouch.transit"),
                this.leftPos + TITLE_INSET_X,
                this.topPos + this.menu.sectionTitleTop() + TITLE_INSET_Y,
                TITLE_COLOR, false);

        // ===== 格数占用计数（标题栏右侧）=====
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

        // 顶部标题栏右侧：弹药段
        final String ammoText = ammoUsed + "/" + ammoTotal;
        graphics.text(this.font, ammoText,
                this.leftPos + this.imageWidth - TITLE_INSET_X - this.font.width(ammoText),
                this.topPos + this.titleLabelY,
                ammoUsed >= ammoTotal ? FULL_COUNT_COLOR : COUNT_COLOR, false);

        // 中段标题栏右侧：中转段
        final String transitText = transitUsed + "/" + transitTotal;
        graphics.text(this.font, transitText,
                this.leftPos + this.imageWidth - TITLE_INSET_X - this.font.width(transitText),
                this.topPos + this.menu.sectionTitleTop() + TITLE_INSET_Y,
                transitUsed >= transitTotal ? FULL_COUNT_COLOR : COUNT_COLOR, false);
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
