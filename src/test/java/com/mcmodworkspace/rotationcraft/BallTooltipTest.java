package com.mcmodworkspace.rotationcraft;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import net.minecraft.network.chat.Component;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** 词条提示：动态彩虹文本逐字染色，以及 {@code Entry} 多行说明的向后兼容。 */
class BallTooltipTest {

    @Test
    @DisplayName("rainbowText 保留完整文本，并按码点逐字染色")
    void rainbowTextPerCodePoint() {
        String source = "AB";
        Component colored = BallTooltip.rainbowText(source, 0L);
        assertEquals(source, colored.getString());
        List<Component> siblings = colored.getSiblings();
        assertEquals(2, siblings.size());
        assertEquals("A", siblings.get(0).getString());
        assertEquals("B", siblings.get(1).getString());
        assertNotNull(siblings.get(0).getStyle().getColor());
        assertNotNull(siblings.get(1).getStyle().getColor());
        assertNotEquals(siblings.get(0).getStyle().getColor().getValue(),
                siblings.get(1).getStyle().getColor().getValue());
    }

    @Test
    @DisplayName("rainbowText 用 codePoint 处理代理对，空/null 文本安全")
    void rainbowTextUnicode() {
        String source = "A\uD83D\uDE00B";
        Component colored = BallTooltip.rainbowText(source, 12345L);
        assertEquals(source, colored.getString());
        List<Component> siblings = colored.getSiblings();
        assertEquals(3, siblings.size());
        assertEquals("\uD83D\uDE00", siblings.get(1).getString());
        assertEquals("", BallTooltip.rainbowText("", 0L).getString());
        assertEquals("", BallTooltip.rainbowText(null, 0L).getString());
    }

    @Test
    @DisplayName("Entry 多行说明：旧工厂与 detail() 兼容，多行 details() 逐行保留")
    void entryDetailsCompatibility() {
        Component text = Component.literal("x");
        BallTooltip.Entry empty = BallTooltip.Entry.of(text, BallTooltip.Kind.TRAIT);
        assertTrue(empty.details().isEmpty());
        assertNull(empty.detail());

        Component one = Component.literal("line1");
        BallTooltip.Entry single = BallTooltip.Entry.of(text, BallTooltip.Kind.TRAIT, one);
        assertEquals(1, single.details().size());
        assertEquals("line1", single.detail().getString());

        Component two = Component.literal("line2");
        BallTooltip.Entry multi = BallTooltip.Entry.of(text, BallTooltip.Kind.TRAIT, List.of(one, two));
        assertEquals(2, multi.details().size());
        assertEquals("line1", multi.detail().getString());
        assertEquals("line2", multi.details().get(1).getString());
        assertFalse(multi.details().isEmpty());
    }
    @Test
    @DisplayName("Entry 常显附加行：extraLines 独立于 details，旧工厂默认空")
    void entryExtraLines() {
        Component text = Component.literal("【逆流】进入逆流时间");
        Component warning = BallTooltip.rainbowText("7秒之后时空将会错乱", 0L);
        BallTooltip.Entry e = BallTooltip.Entry.of(text, BallTooltip.Kind.TRAIT, List.of(warning), List.of());
        assertEquals(1, e.extraLines().size());
        assertTrue(e.details().isEmpty());
        assertNull(e.detail());
        assertEquals("7秒之后时空将会错乱", e.extraLines().get(0).getString());
        BallTooltip.Entry legacy = BallTooltip.Entry.of(text, BallTooltip.Kind.TRAIT);
        assertTrue(legacy.extraLines().isEmpty());
        assertTrue(legacy.details().isEmpty());
        // 径向菜单只取【逆流】名字段
        assertEquals("【逆流】", BallTooltip.nameOf(text));
    }
    @Test
    @DisplayName("renderLines：常显附加行不按 Shift 也输出，说明行仅 Shift 缩进输出")
    void renderLinesOrder() {
        Component text = Component.literal("【逆流】进入逆流时间");
        Component extra = BallTooltip.rainbowText("7秒之后时空将会错乱", 0L);
        Component detail = Component.literal("说明");
        BallTooltip.Entry e = BallTooltip.Entry.of(text, BallTooltip.Kind.TRAIT,
                List.of(extra), List.of(detail));
        List<Component> noShift = BallTooltip.renderLines(e, false);
        assertEquals(2, noShift.size());
        assertEquals("【逆流】进入逆流时间", noShift.get(0).getString());
        assertEquals("7秒之后时空将会错乱", noShift.get(1).getString());
        List<Component> withShift = BallTooltip.renderLines(e, true);
        assertEquals(3, withShift.size());
        assertEquals("  说明", withShift.get(2).getString());
    }
}