package com.mcmodworkspace.rotationcraft;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 2.0.1.8 切石机球切片预览与输入同步 */
class StonecutterBallPreviewTest {

    private static String read(String rel) throws Exception {
        return Files.readString(Path.of(rel), StandardCharsets.UTF_8);
    }

    private static List<String> quotedList(String source, String field) {
        int start = source.indexOf(field);
        int end = source.indexOf(';', start);
        String part = source.substring(start, end);
        List<String> out = new ArrayList<>();
        Matcher m = Pattern.compile("\"([^\"]+)\"").matcher(part);
        while (m.find()) {
            out.add(m.group(1));
        }
        return out;
    }

    @Test
    @DisplayName("2.0.1.8：切石机切片条目保留与预览数量纯逻辑")
    void cuttingOptionRules() {
        assertFalse(BallCuttingPreviewLogic.shouldKeepCuttingOption(false, false, true));
        assertFalse(BallCuttingPreviewLogic.shouldKeepCuttingOption(false, true, false));
        assertTrue(BallCuttingPreviewLogic.shouldKeepCuttingOption(true, false, true));
        assertTrue(BallCuttingPreviewLogic.shouldKeepCuttingOption(true, false, false));
        assertTrue(BallCuttingPreviewLogic.shouldKeepCuttingOption(true, true, false));
        assertFalse(BallCuttingPreviewLogic.shouldKeepCuttingOption(true, true, true));
        assertEquals(2, BallCuttingPreviewLogic.previewOptionCount(false, 2));
        assertEquals(4, BallCuttingPreviewLogic.previewOptionCount(false, 4));
        assertEquals(1, BallCuttingPreviewLogic.previewOptionCount(true, 2));
        assertEquals(1, BallCuttingPreviewLogic.previewOptionCount(true, 4));
    }

    @Test
    @DisplayName("2.0.1.8：26 颗来源球碎片模型/物品文件与 SHORT_ID 对齐")
    void fragmentResourcesAligned() throws Exception {
        String fragments = read("src/main/java/com/mcmodworkspace/rotationcraft/BallFragments.java");
        List<String> names = quotedList(fragments, "SHORT_NAME =");
        List<String> ids = quotedList(fragments, "SHORT_ID =");
        assertEquals(names.size(), ids.size());
        assertFalse(ids.isEmpty());
        assertTrue(Files.exists(Path.of("src/main/resources/assets/rotation_craft/items/ball_half.json")));
        assertTrue(Files.exists(Path.of("src/main/resources/assets/rotation_craft/items/ball_quarter.json")));
        for (int i = 0; i < ids.size(); i++) {
            Path half = Path.of("src/main/resources/assets/rotation_craft/models/item/ball_half_" + i + ".json");
            Path quarter = Path.of("src/main/resources/assets/rotation_craft/models/item/ball_quarter_" + i + ".json");
            assertTrue(Files.exists(half), "missing " + half);
            assertTrue(Files.exists(quarter), "missing " + quarter);
            assertTrue(Files.readString(half, StandardCharsets.UTF_8).contains(ids.get(i)), "half texture mismatch " + i);
            assertTrue(Files.readString(quarter, StandardCharsets.UTF_8).contains(ids.get(i)), "quarter texture mismatch " + i);
        }
    }

    @Test
    @DisplayName("2.0.1.8：切石机预览同步源码契约")
    void stonecutterMixinSourceContract() throws Exception {
        String mixin = read("src/main/java/com/mcmodworkspace/rotationcraft/mixin/StonecutterMenuMixin.java");
        assertTrue(mixin.contains("FRAGMENT_SOURCE"));
        assertTrue(mixin.contains("BallCuttingRecipe.sourceIndexFor"));
        assertTrue(mixin.contains("BallClusterItem.asBall"));
        assertTrue(mixin.contains("ItemStack.isSameItemSameComponents"));
        assertTrue(mixin.contains("ItemStackTemplate.fromNonEmptyStack"));
        assertTrue(mixin.contains("setupRecipeList"));
        assertTrue(mixin.contains("previewOptionCount"));
        assertTrue(mixin.contains("shouldKeepCuttingOption"));
    }
}