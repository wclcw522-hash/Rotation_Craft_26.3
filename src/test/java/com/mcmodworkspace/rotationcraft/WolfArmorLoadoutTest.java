package com.mcmodworkspace.rotationcraft;

import net.minecraft.world.item.ItemStack;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 2.0.1.0 狼铠球筒挂载纯逻辑与源码契约 */
class WolfArmorLoadoutTest {

    @BeforeAll
    static void bootstrap() {
        TestConfigBootstrap.ensureLoaded();
    }

    private static String read(String rel) throws Exception {
        return Files.readString(Path.of(rel), StandardCharsets.UTF_8);
    }

    @Test
    @DisplayName("2.0.1.0：狗球筒轮射 CD 公式")
    void dogTubeCooldownFormula() {
        assertEquals(80, WolfArmorLoadout.dogTubeCooldownTicks(10, 8.0D, 1));
        assertEquals(27, WolfArmorLoadout.dogTubeCooldownTicks(10, 8.0D, 3));
        assertEquals(16, WolfArmorLoadout.dogTubeCooldownTicks(10, 8.0D, 5));
        assertEquals(11, WolfArmorLoadout.dogTubeCooldownTicks(10, 8.0D, 7));
        assertEquals(9, WolfArmorLoadout.dogTubeCooldownTicks(10, 8.0D, 9));
        assertEquals(16, WolfArmorLoadout.dogTubeCooldownTicks(2, 8.0D, 1));
        assertEquals(2, WolfArmorLoadout.dogTubeCooldownTicks(2, 8.0D, 9));
    }

    @Test
    @DisplayName("2.0.1.0：副弹药槽硬门禁")
    void subAmmoSlotGate() {
        assertFalse(WolfArmorLoadout.canAcceptIntoSubSlot(false, false));
        assertFalse(WolfArmorLoadout.canAcceptIntoSubSlot(false, true));
        assertFalse(WolfArmorLoadout.canAcceptIntoSubSlot(true, false));
        assertTrue(WolfArmorLoadout.canAcceptIntoSubSlot(true, true));
    }

    @Test
    @DisplayName("2.0.1.0：主防多重射击容量与 UI 贴图/槽位契约")
    void activeDefenseCapacityAndUiContracts() throws Exception {
        assertEquals(2, ActiveDefenseSlotCap.computeSlotCap(2, false));
        assertEquals(6, ActiveDefenseSlotCap.computeSlotCap(2, true));
        assertEquals(64, ActiveDefenseSlotCap.computeSlotCap(30, true));

        assertTrue(Files.exists(Path.of("src/main/resources/assets/rotation_craft/textures/gui/slot_ball_tube.png")));
        assertTrue(Files.exists(Path.of("src/main/resources/assets/rotation_craft/textures/gui/slot_ball.png")));
        assertTrue(Files.exists(Path.of("src/main/resources/assets/rotation_craft/textures/gui/slot_gunpowder.png")));
        String menu = read("src/main/java/com/mcmodworkspace/rotationcraft/WolfArmorMenu.java");
        assertTrue(menu.contains("return false;"));
        assertTrue(menu.contains("WolfArmorLoadout.SLOT_SUB_AMMO_1"));
        assertTrue(menu.contains("WolfArmorLoadout.SLOT_SUB_AMMO_2"));
        String screen = read("src/main/java/com/mcmodworkspace/rotationcraft/client/WolfArmorScreen.java");
        assertTrue(screen.contains("slot_ball_tube.png"));
    }

    @Test
    @DisplayName("2.0.1.0：狼铠/狗AI/主防实体入口源码契约")
    void wolfArmorSourceContracts() throws Exception {
        String handler = read("src/main/java/com/mcmodworkspace/rotationcraft/WolfArmorHandler.java");
        assertTrue(handler.contains("DOG_RELOAD_GAVE_UP"));
        assertTrue(handler.contains("DOG_RELOAD_END_TICK"));
        assertTrue(handler.contains("LivingDamageEvent.Post"));
        assertTrue(handler.contains("spawnAtLocation"));
        String defense = read("src/main/java/com/mcmodworkspace/rotationcraft/ActiveDefenseSystem.java");
        assertTrue(defense.contains("tickActiveDefenseForEntity"));
        String dog = read("src/main/java/com/mcmodworkspace/rotationcraft/DogBallBehavior.java");
        assertTrue(dog.contains("Tier.LOW"));
        assertTrue(dog.contains("tickNormalOrAirburstTube"));
        assertTrue(dog.contains("tickActiveDefenseTube"));
        String ai = read("src/main/java/com/mcmodworkspace/rotationcraft/WolfTubeAI.java");
        assertTrue(ai.contains("solveBallisticAimDirection"));
        assertTrue(ai.contains("armAirburst"));
        assertTrue(ai.contains("dogTubeCooldownTicks"));
    }
    @Test
    @DisplayName("2.0.1.6：普通/空爆装填触发与取消站起纯判定")
    void tubeReloadSitRules() {
        assertFalse(WolfArmorLoadout.shouldStartTubeReload(true, false, false));
        assertTrue(WolfArmorLoadout.shouldStartTubeReload(true, true, false));
        assertFalse(WolfArmorLoadout.shouldStartTubeReload(true, true, true));
        assertFalse(WolfArmorLoadout.shouldStartTubeReload(false, true, false));
        assertTrue(WolfArmorLoadout.shouldStandUpAfterReloadCancel(true));
        assertFalse(WolfArmorLoadout.shouldStandUpAfterReloadCancel(false));
    }

    @Test
    @DisplayName("2.0.1.6：主防中排三格手放入弹规则")
    void activeDefenseAmmoSlots() {
        int[] ammoSlots = {WolfArmorLoadout.SLOT_MAIN_AMMO,
                WolfArmorLoadout.SLOT_SUB_AMMO_1, WolfArmorLoadout.SLOT_SUB_AMMO_2};
        for (int slot : ammoSlots) {
            assertTrue(WolfArmorLoadout.canManuallyPlaceBallInSlot(slot, true));
        }
        assertTrue(WolfArmorLoadout.canManuallyPlaceBallInSlot(WolfArmorLoadout.SLOT_MAIN_AMMO, false));
        assertFalse(WolfArmorLoadout.canManuallyPlaceBallInSlot(WolfArmorLoadout.SLOT_SUB_AMMO_1, false));
        assertFalse(WolfArmorLoadout.canManuallyPlaceBallInSlot(WolfArmorLoadout.SLOT_SUB_AMMO_2, false));
        for (int slot : new int[]{WolfArmorLoadout.SLOT_TUBE,
                WolfArmorLoadout.SLOT_GUNPOWDER_0, WolfArmorLoadout.SLOT_GUNPOWDER_1,
                WolfArmorLoadout.SLOT_GUNPOWDER_2}) {
            assertFalse(WolfArmorLoadout.canManuallyPlaceBallInSlot(slot, false));
            assertFalse(WolfArmorLoadout.canManuallyPlaceBallInSlot(slot, true));
        }
    }

    @Test
    @DisplayName("2.0.1.6：多球候选稳定选择（稀有度→最近→实体ID）")
    void stablePickupSelection() {
        assertEquals(1, DogBallBehavior.selectBestPickupIndex(
                new int[]{5, 1, 3}, new double[]{1.0D, 9.0D, 2.0D}, new int[]{10, 11, 12}));
        assertEquals(2, DogBallBehavior.selectBestPickupIndex(
                new int[]{2, 2, 2}, new double[]{4.0D, 1.0D, 1.0D}, new int[]{10, 12, 8}));
        assertEquals(1, DogBallBehavior.selectBestPickupIndex(
                new int[]{2, 2}, new double[]{1.0D, 1.0D}, new int[]{9, 4}));
        assertEquals(-1, DogBallBehavior.selectBestPickupIndex(new int[0], new double[0], new int[0]));
    }

    @Test
    @DisplayName("2.0.1.6：装填强坐/主防三格/稳定捡球源码契约")
    void reloadAndPickupSourceContracts() throws Exception {
        String attachments = read("src/main/java/com/mcmodworkspace/rotationcraft/ModAttachments.java");
        assertTrue(attachments.contains("DOG_RELOAD_FORCED_SIT"));
        String ai = read("src/main/java/com/mcmodworkspace/rotationcraft/WolfTubeAI.java");
        assertTrue(ai.contains("hasAnyGunpowder"));
        assertTrue(ai.contains("DOG_RELOAD_FORCED_SIT"));
        assertTrue(ai.contains("shouldStartTubeReload"));
        String menu = read("src/main/java/com/mcmodworkspace/rotationcraft/WolfArmorMenu.java");
        assertTrue(menu.contains("canManuallyPlaceBallInSlot"));
        assertTrue(menu.contains("ActiveDefenseBallTubeItem.isTube"));
        int resetStart = menu.indexOf("private void resetTubeTimers()");
        assertTrue(resetStart > 0 && menu.substring(resetStart, Math.min(menu.length(), resetStart + 700))
                .contains("setOrderedToSit(false)"));
        String dog = read("src/main/java/com/mcmodworkspace/rotationcraft/DogBallBehavior.java");
        assertFalse(dog.contains("nextInt(pool.size())"));
        assertTrue(dog.contains("ownerBox.minmax(wolfBox)"));
        assertTrue(dog.contains("selectBestPickupIndex"));
    }
    @Test
    @DisplayName("2.0.1.7：快速装填间隔、进度步进与起身阈值")
    void autoDefenseQuickChargeMath() {
        assertEquals(100, WolfArmorLoadout.activeDefenseQuickChargeIntervalTicks(0, 100, 20));
        assertEquals(100, WolfArmorLoadout.activeDefenseQuickChargeIntervalTicks(1, 100, 20));
        assertEquals(80, WolfArmorLoadout.activeDefenseQuickChargeIntervalTicks(2, 100, 20));
        assertEquals(60, WolfArmorLoadout.activeDefenseQuickChargeIntervalTicks(3, 100, 20));
        assertEquals(20, WolfArmorLoadout.activeDefenseQuickChargeIntervalTicks(10, 100, 20));
        assertEquals(1, WolfArmorLoadout.dogActiveDefenseProgressStep(false, false));
        assertEquals(2, WolfArmorLoadout.dogActiveDefenseProgressStep(true, false));
        assertEquals(2, WolfArmorLoadout.dogActiveDefenseProgressStep(false, true));
        assertEquals(4, WolfArmorLoadout.dogActiveDefenseProgressStep(true, true));
        assertEquals(2, WolfArmorLoadout.dogActiveDefenseResumeThreshold(2, 0.15D, 2));
        assertEquals(2, WolfArmorLoadout.dogActiveDefenseResumeThreshold(6, 0.15D, 2));
        assertEquals(2, WolfArmorLoadout.dogActiveDefenseResumeThreshold(10, 0.15D, 2));
        assertEquals(3, WolfArmorLoadout.dogActiveDefenseResumeThreshold(14, 0.15D, 2));
        assertEquals(3, WolfArmorLoadout.dogActiveDefenseResumeThreshold(18, 0.15D, 2));
        assertEquals(5, WolfArmorLoadout.dogActiveDefenseResumeThreshold(30, 0.15D, 2));
        assertEquals(9, WolfArmorLoadout.dogActiveDefenseResumeThreshold(54, 0.15D, 2));
    }

    @Test
    @DisplayName("2.0.1.7：自动装弹进度条与最近球种记录纯逻辑")
    void autoReloadStatePure() {
        ActiveDefenseAutoReloadState idle = ActiveDefenseAutoReloadState.EMPTY;
        assertEquals(0.0F, idle.progressAt(100L, 0.0F), 1.0E-6F);
        ActiveDefenseAutoReloadState reloading =
                new ActiveDefenseAutoReloadState(100L, 100, ItemStack.EMPTY, true, List.of());
        assertTrue(reloading.isReloading());
        assertEquals(0.0F, reloading.progressAt(100L, 0.0F), 1.0E-6F);
        assertEquals(0.5F, reloading.progressAt(150L, 0.0F), 1.0E-6F);
        assertEquals(1.0F, reloading.progressAt(200L, 0.0F), 1.0E-6F);
        assertEquals(1.0F, reloading.progressAt(300L, 0.0F), 1.0E-6F);
        assertEquals(0.0F, reloading.progressAt(50L, 0.0F), 1.0E-6F);
        assertTrue(ActiveDefenseAutoReloadState.pushRecentTemplate(List.of(), ItemStack.EMPTY, 2).isEmpty());
        assertEquals(0, reloading.clearedPending().recentBallTemplates().size());
        assertFalse(reloading.clearedPending().isReloading());
    }

    @Test
    @DisplayName("2.0.1.7：快速装填/自动装弹/CD条/主防狗源码契约")
    void quickChargeSourceContracts() throws Exception {
        String item = read("src/main/java/com/mcmodworkspace/rotationcraft/ActiveDefenseBallTubeItem.java");
        assertTrue(item.contains("QUICK_CHARGE"));
        assertTrue(item.contains("shouldCauseReequipAnimation"));
        assertTrue(item.contains("quick_charge"));
        String curio = read("src/main/java/com/mcmodworkspace/rotationcraft/ActiveDefenseCurioAccess.java");
        assertTrue(curio.contains("tickAutoReload"));
        String decorator = read("src/main/java/com/mcmodworkspace/rotationcraft/client/ActiveDefenseTubeDecorator.java");
        assertTrue(decorator.contains("renderTubeOverlay"));
        String hud = read("src/main/java/com/mcmodworkspace/rotationcraft/client/BallPouchHud.java");
        assertTrue(hud.contains("renderTubeOverlay"));
        String ai = read("src/main/java/com/mcmodworkspace/rotationcraft/WolfTubeAI.java");
        assertTrue(ai.contains("DOG_AD_AUTO_SIT"));
        assertTrue(ai.contains("teleportNearOwner"));
    }
}