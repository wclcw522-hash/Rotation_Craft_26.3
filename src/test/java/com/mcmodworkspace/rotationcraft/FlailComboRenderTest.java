package com.mcmodworkspace.rotationcraft;

import com.mcmodworkspace.rotationcraft.client.FlailComboSpecialRenderer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 2.0.1.11 组合球流星锤 3D 锤头与图标渲染 */
class FlailComboRenderTest {

    private static String read(String rel) throws Exception {
        return Files.readString(Path.of(rel), StandardCharsets.UTF_8);
    }

    private static List<String> shortIds() throws Exception {
        String source = read("src/main/java/com/mcmodworkspace/rotationcraft/BallFragments.java");
        int start = source.indexOf("SHORT_ID =");
        int end = source.indexOf(';', start);
        List<String> ids = new ArrayList<>();
        Matcher m = Pattern.compile("\"([^\"]+)\"").matcher(source.substring(start, end));
        while (m.find()) {
            ids.add(m.group(1));
        }
        return ids;
    }

    @Test
    @DisplayName("2.0.1.11：26 颗球的 3D 象限模型与铁链层资源完整")
    void comboRenderResourcesExist() throws Exception {
        List<String> ids = shortIds();
        assertEquals(27, ids.size());
        for (String id : ids) {
            for (int q = 1; q <= 4; q++) {
                Path p = Path.of("src/main/resources/assets/rotation_craft/models/item/ball3d_" + id + "_q" + q + ".json");
                assertTrue(Files.exists(p), "missing " + p);
            }
        }
        assertTrue(Files.exists(Path.of("src/main/resources/assets/rotation_craft/textures/item/flail_rope_layer.png")));
    }

    @Test
    @DisplayName("2.0.1.11：组合球流星锤图标球头像素映射边界")
    void flailPixelMapping() {
        assertArrayEquals(new int[]{2, 2}, FlailComboSpecialRenderer.mapFlailHeadPixel(1, 1));
        assertArrayEquals(new int[]{13, 13}, FlailComboSpecialRenderer.mapFlailHeadPixel(10, 10));
        assertArrayEquals(new int[]{-1, -1}, FlailComboSpecialRenderer.mapFlailHeadPixel(0, 1));
        assertArrayEquals(new int[]{-1, -1}, FlailComboSpecialRenderer.mapFlailHeadPixel(11, 10));
    }

    @Test
    @DisplayName("2.0.1.11：3D 组合球锤头与物品图标源码/模型契约")
    void comboRenderSourceContracts() throws Exception {
        String models3d = read("src/main/java/com/mcmodworkspace/rotationcraft/client/Ball3DModels.java");
        assertTrue(models3d.contains("comboQuadrantKeys"));
        String state = read("src/main/java/com/mcmodworkspace/rotationcraft/client/FlailHeadRenderState.java");
        assertTrue(state.contains("comboQuadrantKeys"));
        String renderer = read("src/main/java/com/mcmodworkspace/rotationcraft/client/FlailHeadRenderer.java");
        assertTrue(renderer.contains("Ball3DModels.comboQuadrantKeys"));
        assertTrue(renderer.contains("Ball3DModels.quadrantPart"));
        assertTrue(renderer.contains("ChainLinkRenderer.submit"));
        String client = read("src/main/java/com/mcmodworkspace/rotationcraft/client/RotationCraftClient.java");
        assertTrue(client.contains("flail_combo"));
        assertTrue(client.contains("FlailComboSpecialRenderer.clearCache()"));
        String json = read("src/main/resources/assets/rotation_craft/items/flail.json");
        int count = 0;
        int pos = 0;
        while ((pos = json.indexOf("\"combo_ball\"", pos)) >= 0) {
            count++;
            pos += 11;
        }
        assertEquals(2, count);
        int special = 0;
        pos = 0;
        while ((pos = json.indexOf("\"rotation_craft:flail_combo\"", pos)) >= 0) {
            special++;
            pos += 29;
        }
        assertEquals(2, special);
    }
}