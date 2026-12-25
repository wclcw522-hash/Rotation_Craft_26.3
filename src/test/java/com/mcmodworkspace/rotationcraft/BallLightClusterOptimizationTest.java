package com.mcmodworkspace.rotationcraft;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.world.phys.AABB;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** 2.0.0.43 照明/荧光区域融合与动态光源网格优化测试 */
class BallLightClusterOptimizationTest {

    private static String read(String rel) throws Exception {
        return Files.readString(Path.of(rel), StandardCharsets.UTF_8);
    }

    @Test
    @DisplayName("clusterIntersectingBounds：相交归并、全部下标不重不漏、unionBounds 外接正确")
    void clusterAndUnionBounds() {
        List<AABB> boxes = List.of(
                new AABB(0, 0, 0, 1, 1, 1),
                new AABB(1.5D, 0, 0, 2.5D, 1, 1),
                new AABB(10, 0, 0, 11, 1, 1));
        List<int[]> clusters = BallIlluminate.clusterIntersectingBounds(boxes, 1.0D);
        assertEquals(2, clusters.size());
        Set<Integer> seen = new HashSet<>();
        List<List<Integer>> groups = new ArrayList<>();
        for (int[] cluster : clusters) {
            List<Integer> g = new ArrayList<>();
            for (int idx : cluster) {
                assertTrue(seen.add(idx), "下标重复 " + idx);
                g.add(idx);
            }
            groups.add(g);
        }
        assertEquals(3, seen.size());
        boolean pairFound = false;
        boolean singleFound = false;
        for (List<Integer> g : groups) {
            if (g.size() == 2 && g.contains(0) && g.contains(1)) pairFound = true;
            if (g.size() == 1 && g.contains(2)) singleFound = true;
        }
        assertTrue(pairFound);
        assertTrue(singleFound);
        AABB union = BallIlluminate.unionBounds(boxes, new int[]{0, 1});
        assertEquals(0.0D, union.minX, 1.0E-9D);
        assertEquals(2.5D, union.maxX, 1.0E-9D);
        assertEquals(0.0D, union.minY, 1.0E-9D);
        assertEquals(1.0D, union.maxY, 1.0E-9D);
        assertTrue(BallIlluminate.clusterIntersectingBounds(List.of(), 4.0D).isEmpty());
        assertEquals(1, BallIlluminate.clusterIntersectingBounds(List.of(new AABB(0, 0, 0, 1, 1, 1)), 4.0D).size());
    }

    @Test
    @DisplayName("lightCellKey：3×3×3 粗网格与负坐标兼容")
    void lightCellKeyAndExpiry() {
        assertEquals(BallLightManager.lightCellKey(-1, 0, 0, 3),
                BallLightManager.lightCellKey(-3, 0, 0, 3));
        assertEquals(BallLightManager.lightCellKey(0, 0, 0, 3),
                BallLightManager.lightCellKey(2, 2, 2, 3));
        assertTrue(BallLightManager.lightCellKey(0, 0, 0, 3)
                != BallLightManager.lightCellKey(3, 0, 0, 3));
        assertEquals(BallLightManager.lightCellKey(0, 0, 0, 0),
                BallLightManager.lightCellKey(0, 0, 0, 3));

        assertFalse(BallLightManager.shouldExpireLightCell(10L, 7L, 4L));
        assertTrue(BallLightManager.shouldExpireLightCell(11L, 7L, 4L));
        assertTrue(BallLightManager.shouldExpireLightCell(12L, 7L, 4L));
        assertEquals(3, BallLightManager.LIGHT_CELL_SIZE);
        assertEquals(4L, BallLightManager.LIGHT_HOLD_TICKS);
        assertEquals(24, BallLightManager.MAX_LIGHT_UPDATES_PER_TICK);
    }

    @Test
    @DisplayName("2.0.0.43 源码契约：区域融合/网格光源/拖尾限频/缓存清理")
    void lightOptimizationSourceContracts() throws Exception {
        String illuminate = read("src/main/java/com/mcmodworkspace/rotationcraft/BallIlluminate.java");
        assertTrue(illuminate.contains("PENDING_BY_DIM"));
        assertTrue(illuminate.contains("PENDING_BY_DIM.remove(level.dimension())"));
        assertTrue(illuminate.contains("clusterIntersectingBounds"));
        assertTrue(illuminate.contains("illuminatedThisTick"));
        assertTrue(illuminate.contains("clearRuntimeCaches"));
        String light = read("src/main/java/com/mcmodworkspace/rotationcraft/BallLightManager.java");
        assertTrue(light.contains("PENDING_BY_DIM"));
        assertTrue(light.contains("CELLS_BY_DIM"));
        assertTrue(light.contains("clusterIntersectingBounds"));
        assertTrue(light.contains("lightCellKey"));
        assertTrue(light.contains("MAX_LIGHT_UPDATES_PER_TICK"));
        assertFalse(light.contains(", 3);"), "动态光源 setBlock 只能使用 flag 2");
        String core = read("src/main/java/com/mcmodworkspace/rotationcraft/entity/BallPhysicsCore.java");
        assertTrue(core.contains("BallIlluminate.clearRuntimeCaches()"));
        assertTrue(core.contains("BallLightManager.clearRuntimeCaches()"));
        assertTrue(core.contains("isMultishotSide() ? 6 : 2"));
        assertTrue(core.contains("tickCount % trailInterval != 0"));
    }
}