package com.mcmodworkspace.rotationcraft;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 2.0.1.12 合成输入允许堆叠材料 */
class StackedRecipeInputContractTest {
    private static String read(String rel) throws Exception {
        return Files.readString(Path.of(rel), StandardCharsets.UTF_8);
    }

    @Test
    @DisplayName("2.0.1.12：流星锤与联装球筒合成不再拒绝堆叠材料")
    void recipesAcceptStackedMaterials() throws Exception {
        String flail = read("src/main/java/com/mcmodworkspace/rotationcraft/FlailRecipe.java");
        assertFalse(flail.contains("getCount() != 1"));
        assertTrue(flail.contains("if (stack.isEmpty()) {"));
        String tube = read("src/main/java/com/mcmodworkspace/rotationcraft/BallTubeUpgradeRecipe.java");
        assertFalse(tube.contains("getCount() != 1"));
        assertTrue(tube.contains("if (stack.isEmpty()) {"));
    }
}