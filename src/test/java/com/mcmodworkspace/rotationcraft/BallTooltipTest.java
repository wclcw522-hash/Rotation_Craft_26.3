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
    private static String read(String path) throws Exception {
        return java.nio.file.Files.readString(java.nio.file.Path.of(path),
                java.nio.charset.StandardCharsets.UTF_8);
    }

    @Test
    @DisplayName("新词条 Tooltip：狱火/高热/唤魔/远古无多余 Shift 说明，仅耐热保留；远古单行局部染红")
    void newTraitTooltipRules() throws Exception {
        String src = read("src/main/java/com/mcmodworkspace/rotationcraft/BallTooltip.java");
        assertFalse(src.contains("tooltip.rotation_craft.desc.hellfire"));
        assertFalse(src.contains("tooltip.rotation_craft.desc.high_heat"));
        assertFalse(src.contains("tooltip.rotation_craft.desc.evocation"));
        assertFalse(src.contains("tooltip.rotation_craft.desc.ancient"));
        assertFalse(src.contains("tooltip.rotation_craft.entry.ancient.warning"));
        assertFalse(src.contains("withStyle(ChatFormatting.RED)"));
        assertTrue(src.contains("tooltip.rotation_craft.desc.heat_resistant"));
        assertTrue(src.contains("out.add(Entry.of(text, Kind.TRAIT));"));

        String zh = read("src/main/resources/assets/rotation_craft/lang/zh_cn.json");
        String en = read("src/main/resources/assets/rotation_craft/lang/en_us.json");
        for (String s : new String[]{zh, en}) {
            assertFalse(s.contains("tooltip.rotation_craft.desc.hellfire"));
            assertFalse(s.contains("tooltip.rotation_craft.desc.high_heat"));
            assertFalse(s.contains("tooltip.rotation_craft.desc.evocation"));
            assertFalse(s.contains("tooltip.rotation_craft.desc.ancient"));
            assertFalse(s.contains("tooltip.rotation_craft.entry.ancient.warning"));
            assertTrue(s.contains("tooltip.rotation_craft.desc.heat_resistant"));
            assertTrue(s.contains("tooltip.rotation_craft.entry.ancient"));
        }
        assertTrue(zh.contains("命中后赋予%2$s"));
        assertTrue(zh.contains("若升级后达到%1$s级，则处决"));
    }

    @Test
    @DisplayName("组合球切片模型 combo_piece_21..24 与 items/combo_ball.json 8 处分发覆盖下标 24")
    void comboPieceModelsAndDispatch() throws Exception {
        for (int idx = 21; idx <= 25; idx++) {
            for (int slot = 1; slot <= 4; slot++) {
                String model = "src/main/resources/assets/rotation_craft/models/item/combo_piece_" + idx + "_" + slot + ".json";
                String content = read(model);
                String id = switch (idx) {
                    case 21 -> "hellfire_ball";
                    case 22 -> "magic_quartz_ball";
                    case 23 -> "netherite_ball";
                    case 24 -> "basalt_ball";
                    default -> "glowstone_ball";
                };
                assertTrue(content.contains("rotation_craft:item/" + id + "_quarter_" + slot));
                assertTrue(java.nio.file.Files.exists(java.nio.file.Path.of(
                        "src/main/resources/assets/rotation_craft/textures/item/" + id + "_quarter_" + slot + ".png")));
            }
        }
        String combo = read("src/main/resources/assets/rotation_craft/items/combo_ball.json");
        for (int idx = 21; idx <= 25; idx++) {
            int count = combo.split("combo_piece_" + idx + "_", -1).length - 1;
            assertEquals(8, count, "combo_piece_" + idx + "_ 应在 gui+fallback 的 4+4 处各出现一次");
        }
        long slotBlocks = combo.split("rotation_craft:combo_slot_", -1).length - 1;
        assertEquals(8, slotBlocks);

    }
}