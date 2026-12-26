package com.mcmodworkspace.rotationcraft;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 2.0.0.44 主动防御球筒、偏转解析与资源契约测试。 */
class ActiveDefenseAndDeflectionTest {

    @BeforeAll
    static void bootstrap() {
        TestConfigBootstrap.ensureLoaded();
    }

    private static String read(String rel) throws Exception {
        return Files.readString(Path.of(rel), StandardCharsets.UTF_8);
    }

    @Test
    @DisplayName("computeProjectileDeflection：等质量弹性碰撞与保护中心外推")
    void deflection() {
        Vec3 ballPos = new Vec3(0, 0, 0);
        Vec3 otherPos = new Vec3(1, 0, 0);
        ProjectileDamageLogic.DeflectionResult r = ProjectileDamageLogic.computeProjectileDeflection(
                ballPos, new Vec3(1, 0, 0), 1.0D, 10.0D,
                otherPos, new Vec3(-1, 0, 0), 1.0D, false, null);
        assertEquals(-1.0D, r.ballVel().x, 1.0E-6D);
        assertEquals(1.0D, r.otherVel().x, 1.0E-6D);

        Vec3 protectedCenter = new Vec3(3, 0, 0);
        ProjectileDamageLogic.DeflectionResult protectedResult = ProjectileDamageLogic.computeProjectileDeflection(
                ballPos, new Vec3(1, 0, 0), 1.0D, 10.0D,
                otherPos, new Vec3(0, 0, 0), 1.0D, true, protectedCenter);
        Vec3 toProtected = protectedCenter.subtract(otherPos);
        assertTrue(protectedResult.otherVel().dot(toProtected) < 0.0D,
                "被保护者方向的法向分量必须翻转为远离");

        ProjectileDamageLogic.DeflectionResult fallback = ProjectileDamageLogic.computeProjectileDeflection(
                ballPos, new Vec3(0, 2, 0), 0.0D, 1.0D,
                ballPos, new Vec3(0, -1, 0), 0.0D, false, null);
        assertNotNull(fallback);
        assertFalse(Double.isNaN(fallback.ballVel().y));
        assertFalse(Double.isNaN(fallback.otherVel().y));
    }

    @Test
    @DisplayName("ActiveDefenseTubeContents：空组件、0 弹药与联装合并结构")
    void tubeContents() {
        ActiveDefenseTubeContents empty = ActiveDefenseTubeContents.empty(2);
        assertEquals(4, empty.slots().size());
        assertEquals(0, empty.ammoPairs());
        assertNull(empty.consumeOnePair());
        ActiveDefenseTubeContents merged = ActiveDefenseTubeContents.mergeForUpgrade(empty, empty, empty, 4);
        assertEquals(8, merged.slots().size());
        assertEquals(0, merged.ammoPairs());
        assertTrue(merged.slots().stream().allMatch(ItemStack::isEmpty));
    }
    @Test
    @DisplayName("拦截球壳/接近/已尝试纯逻辑")
    void enchantWhitelistAndPureIntercept() throws Exception {
        String item = read("src/main/java/com/mcmodworkspace/rotationcraft/ActiveDefenseBallTubeItem.java");
        assertTrue(item.contains("isAllowedEnchantmentKey"));
        assertTrue(item.contains("unbreaking"));
        assertTrue(item.contains("mending"));
        assertTrue(item.contains("vanishing_curse"));
        assertTrue(item.contains("binding_curse"));
        assertTrue(item.contains("multishot"));
        assertTrue(item.contains("quick_charge"));
        assertFalse(item.contains("piercing"));

        Vec3 center = new Vec3(0, 0, 0);
        assertTrue(ActiveDefenseSystem.segmentIntersectsSphere(
                new Vec3(-2, 0, 0), new Vec3(2, 0, 0), center, 1.0D));
        assertFalse(ActiveDefenseSystem.segmentIntersectsSphere(
                new Vec3(-2, 2, 0), new Vec3(2, 2, 0), center, 1.0D));
        assertTrue(ActiveDefenseSystem.isApproaching(new Vec3(-2, 0, 0), new Vec3(1, 0, 0), center, 5.0D));
        assertFalse(ActiveDefenseSystem.isApproaching(new Vec3(-2, 0, 0), new Vec3(-1, 0, 0), center, 5.0D));

        UUID id = UUID.randomUUID();
        Map<UUID, Long> attempted = new java.util.HashMap<>();
        assertFalse(ActiveDefenseSystem.hasAttempted(attempted, id, 100L, 40L));
        attempted.put(id, 80L);
        assertTrue(ActiveDefenseSystem.hasAttempted(attempted, id, 100L, 40L));
        assertFalse(ActiveDefenseSystem.hasAttempted(attempted, id, 120L, 40L));
    }
    @Test
    @DisplayName("2.0.0.44 主动防御注册/配方/Curios标签/7张贴图与源码契约")
    void sourceAndResourceContracts() throws Exception {
        String modItems = read("src/main/java/com/mcmodworkspace/rotationcraft/ModItems.java");
        String[] ids = {
                "active_defense_ball_tube", "active_defense_ball_tube_3", "active_defense_ball_tube_5",
                "active_defense_ball_tube_7", "active_defense_ball_tube_9"};
        for (String id : ids) {
            assertTrue(modItems.contains('"' + id + '"'), "ModItems 缺 " + id);
            assertTrue(Files.exists(Path.of("src/main/resources/assets/rotation_craft/items/" + id + ".json")));
            assertTrue(Files.exists(Path.of("src/main/resources/assets/rotation_craft/models/item/" + id + ".json")));
            assertTrue(Files.exists(Path.of("src/main/resources/assets/rotation_craft/textures/item/" + id + ".png")));
            for (String tag : List.of("belt", "back", "charm")) {
                String json = read("src/main/resources/data/curios/tags/item/" + tag + ".json");
                assertTrue(json.contains("rotation_craft:" + id), tag + " 缺 " + id);
            }
        }
        assertTrue(Files.exists(Path.of("src/main/resources/assets/rotation_craft/textures/gui/slot_ball.png")));
        assertTrue(Files.exists(Path.of("src/main/resources/assets/rotation_craft/textures/gui/slot_gunpowder.png")));
        String recipe = read("src/main/resources/data/rotation_craft/recipe/active_defense_ball_tube.json");
        assertTrue(recipe.contains("minecraft:iron_ingot"));
        assertTrue(recipe.contains("minecraft:observer"));
        assertTrue(recipe.contains("minecraft:piston"));
        assertTrue(recipe.contains("[") && recipe.contains("P P") && recipe.contains("IOI"));
        for (int i = 3; i <= 9; i += 2) {
            String upgrade = read("src/main/resources/data/rotation_craft/recipe/active_defense_ball_tube_" + i + ".json");
            assertTrue(upgrade.contains("rotation_craft:ball_tube_upgrade"));
            assertTrue(upgrade.contains("active_defense_ball_tube"));
        }
        String curio = read("src/main/java/com/mcmodworkspace/rotationcraft/ActiveDefenseCurioAccess.java");
        assertTrue(curio.contains("hurtAndBreak(1, level, player"));
        assertTrue(curio.contains("broadcastCurioBreakEvent"));
        String system = read("src/main/java/com/mcmodworkspace/rotationcraft/ActiveDefenseSystem.java");
        assertTrue(system.contains("segmentIntersectsSphere"));
        assertTrue(system.contains("isApproaching"));
        assertTrue(system.contains("hasAttempted"));
        assertTrue(system.contains("configureActiveDefenseInterceptor"));
        String core = read("src/main/java/com/mcmodworkspace/rotationcraft/entity/BallPhysicsCore.java");
        assertTrue(core.contains("activeDefenseInterceptor"));
        assertTrue(core.contains("computeInterceptDurability"));
        assertTrue(core.contains("computeProjectileDeflection"));
        assertTrue(core.contains("AbstractHurtingProjectile"));
        String screen = read("src/main/java/com/mcmodworkspace/rotationcraft/client/ActiveDefenseTubeScreen.java");
        assertTrue(screen.contains("slot_ball.png"));
        assertTrue(screen.contains("slot_gunpowder.png"));
        String decorator = read("src/main/java/com/mcmodworkspace/rotationcraft/client/ActiveDefenseTubeDecorator.java");
        assertTrue(decorator.contains("DECORATION_WIDTH = 16"));
        assertTrue(decorator.contains("DECORATION_HEIGHT = 18"));
        String upgrade = read("src/main/java/com/mcmodworkspace/rotationcraft/BallTubeUpgradeRecipe.java");
        assertTrue(upgrade.contains("mergeForUpgrade"));
        assertTrue(upgrade.contains("ActiveDefenseBallTubeItem"));
    }

    @Test
    @DisplayName("2.0.0.45 主动防御球筒界面：原版两行箱子槽位/Y 常量与居中公式")
    void activeDefenseTubeLayout() throws Exception {
        assertEquals(18, ActiveDefenseTubeMenu.UPPER_Y);
        assertEquals(36, ActiveDefenseTubeMenu.LOWER_Y);
        assertEquals(67, ActiveDefenseTubeMenu.PLAYER_Y);
        assertEquals(125, ActiveDefenseTubeMenu.HOTBAR_Y);
        assertEquals(8, ActiveDefenseTubeMenu.slotLeftX(9));
        assertEquals(26, ActiveDefenseTubeMenu.slotLeftX(7));
        assertEquals(44, ActiveDefenseTubeMenu.slotLeftX(5));
        assertEquals(62, ActiveDefenseTubeMenu.slotLeftX(3));
        assertEquals(80, ActiveDefenseTubeMenu.slotLeftX(1));
        String screen = read("src/main/java/com/mcmodworkspace/rotationcraft/client/ActiveDefenseTubeScreen.java");
        assertTrue(screen.contains("126.0F"));
        assertTrue(screen.contains("this.inventoryLabelY = this.imageHeight - 94"));
        assertTrue(screen.contains("this.leftPos + slot.x, this.topPos + slot.y"));
        assertFalse(screen.contains("graphics.text(this.font, this.title"));
        assertEquals(80, ActiveDefenseTubeMenu.slotLeftX(0), "barrels<1 时按 1 处理");
        assertTrue(ActiveDefenseTubeMenu.slotLeftX(20) == 8, "barrels>9 时按 9 处理");
    }

    @Test
    @DisplayName("2.0.0.46 快捷栏视角内计数与内容值相等/防御性拷贝")
    void decoratorViewportAndContentsValueEquality() throws Exception {
        assertTrue(com.mcmodworkspace.rotationcraft.client.ActiveDefenseTubeDecorator
                .isWithinViewport(380, 461, 854, 480));
        assertFalse(com.mcmodworkspace.rotationcraft.client.ActiveDefenseTubeDecorator
                .isWithinViewport(380, 470, 854, 480));
        assertFalse(com.mcmodworkspace.rotationcraft.client.ActiveDefenseTubeDecorator
                .isWithinViewport(380, -1, 854, 480));

        ActiveDefenseTubeContents a = ActiveDefenseTubeContents.empty(2);
        ActiveDefenseTubeContents b = ActiveDefenseTubeContents.empty(2);
        assertEquals(a, b);
        assertEquals(a.hashCode(), b.hashCode());
        java.util.ArrayList<ItemStack> external = new java.util.ArrayList<>(a.slots());
        ActiveDefenseTubeContents c = new ActiveDefenseTubeContents(external);
        external.clear();
        assertEquals(4, c.slots().size());
        String contents = read("src/main/java/com/mcmodworkspace/rotationcraft/ActiveDefenseTubeContents.java");
        assertTrue(contents.contains("stack.copy()"));
        assertTrue(contents.contains("public boolean equals(Object o)"));
        assertTrue(contents.contains("ItemStack.isSameItemSameComponents(a, b)"));
        String menu = read("src/main/java/com/mcmodworkspace/rotationcraft/ActiveDefenseTubeMenu.java");
        assertTrue(menu.contains("liveSlots"));
        assertTrue(menu.contains("playerInventory.setChanged()"));
        String decorator = read("src/main/java/com/mcmodworkspace/rotationcraft/client/ActiveDefenseTubeDecorator.java");
        assertTrue(decorator.contains("DECORATION_HEIGHT = 18"));
        assertTrue(decorator.contains("isWithinViewport(x, y, window.getGuiScaledWidth(), window.getGuiScaledHeight())"));
        assertTrue(decorator.contains("0xFFFFFFFF"));
    }

    @Test
    @DisplayName("2.0.0.46 解析预判 solveIntercept 与刻内即时拦截源码契约")
    void solveInterceptAndImmediateContracts() throws Exception {
        ActiveDefenseSystem.InterceptSolution front = ActiveDefenseSystem.solveIntercept(
                new Vec3(0, 0, 0), new Vec3(4.5, 0, 0), new Vec3(-2.5, 0, 0), 15.0D);
        assertEquals(4.5D / 17.5D, front.timeTicks(), 1.0E-6D);
        assertEquals(0.0D, front.interceptPoint().y, 1.0E-6D);

        ActiveDefenseSystem.InterceptSolution side = ActiveDefenseSystem.solveIntercept(
                new Vec3(0, 0, 0), new Vec3(4, 0, 0), new Vec3(-1, 0, 2), 15.0D);
        assertEquals(15.0D * side.timeTicks(), side.interceptPoint().length(), 1.0E-4D);

        ActiveDefenseSystem.InterceptSolution still = ActiveDefenseSystem.solveIntercept(
                new Vec3(0, 0, 0), new Vec3(3, 4, 0), new Vec3(0, 0, 0), 10.0D);
        assertEquals(0.6D, still.direction().x, 1.0E-6D);
        assertEquals(0.8D, still.direction().y, 1.0E-6D);

        String core = read("src/main/java/com/mcmodworkspace/rotationcraft/entity/BallPhysicsCore.java");
        assertTrue(core.contains("resolveImmediateActiveDefenseIntercept"));
        assertTrue(core.contains("forceCollide"));
        assertTrue(core.contains("new AABB(from, this.position())"));
        String system = read("src/main/java/com/mcmodworkspace/rotationcraft/ActiveDefenseSystem.java");
        assertTrue(system.contains("solveIntercept"));
        assertTrue(system.contains("resolveImmediateActiveDefenseIntercept"));
        assertFalse(system.contains("scale(2.0D)"));
    }

    @Test
    @DisplayName("2.0.0.47 主防拦截即时耐久与碎裂判定全分支")
    void interceptDurabilityBranches() throws Exception {
        ProjectileDamageLogic.InterceptDurabilityResult forever =
                ProjectileDamageLogic.computeInterceptDurability(-1, 50);
        assertEquals(-1, forever.remainingToughness());
        assertFalse(forever.shouldBurst());

        ProjectileDamageLogic.InterceptDurabilityResult notTough =
                ProjectileDamageLogic.computeInterceptDurability(0, 50);
        assertEquals(0, notTough.remainingToughness());
        assertTrue(notTough.shouldBurst());

        ProjectileDamageLogic.InterceptDurabilityResult fifty =
                ProjectileDamageLogic.computeInterceptDurability(50, 50);
        assertEquals(0, fifty.remainingToughness());
        assertTrue(fifty.shouldBurst());

        ProjectileDamageLogic.InterceptDurabilityResult fiftyOne =
                ProjectileDamageLogic.computeInterceptDurability(51, 50);
        assertEquals(0, fiftyOne.remainingToughness());
        assertTrue(fiftyOne.shouldBurst());

        ProjectileDamageLogic.InterceptDurabilityResult twoHundred =
                ProjectileDamageLogic.computeInterceptDurability(200, 50);
        assertEquals(149, twoHundred.remainingToughness());
        assertFalse(twoHundred.shouldBurst());
        assertEquals(149, ProjectileDamageLogic.computeInterceptDurability(200, -10).remainingToughness() - 50);

        String core = read("src/main/java/com/mcmodworkspace/rotationcraft/entity/BallPhysicsCore.java");
        assertTrue(core.contains("computeInterceptDurability"));
        assertTrue(core.contains("tryTriggerHellfireOnceAt"));
        assertTrue(core.contains("ParticleTypes.ITEM"));
        assertTrue(core.contains("target.hasImpulse = true;"));
        int burstBranch = core.indexOf("dur.shouldBurst()");
        assertTrue(burstBranch > 0);
        String branch = core.substring(burstBranch, Math.min(core.length(), burstBranch + 700));
        assertTrue(branch.contains("this.burst()"));
    }

    @Test
    @DisplayName("2.0.0.48 球堆装填主防球筒：拆入数量与源码契约")
    void clusterInsertIntoActiveDefense() throws Exception {
        assertEquals(2, ActiveDefenseTubeMenu.computeClusterInsertCount(0, 2, 15, false));
        assertEquals(1, ActiveDefenseTubeMenu.computeClusterInsertCount(0, 2, 15, true));
        assertEquals(1, ActiveDefenseTubeMenu.computeClusterInsertCount(1, 2, 15, false));
        assertEquals(0, ActiveDefenseTubeMenu.computeClusterInsertCount(2, 2, 15, false));
        assertEquals(1, ActiveDefenseTubeMenu.computeClusterInsertCount(0, 2, 1, false));
        assertEquals(0, ActiveDefenseTubeContents.ballCountInSlot(ItemStack.EMPTY));

        String contents = read("src/main/java/com/mcmodworkspace/rotationcraft/ActiveDefenseTubeContents.java");
        assertTrue(contents.contains("ballCountInSlot"));
        assertTrue(contents.contains("BallClusterItem.isCluster"));
        assertTrue(contents.contains("cc.withoutLowest()"));
        String menu = read("src/main/java/com/mcmodworkspace/rotationcraft/ActiveDefenseTubeMenu.java");
        assertTrue(menu.contains("computeClusterInsertCount"));
        assertTrue(menu.contains("tryInsertFromClusterIntoSlot"));
        assertTrue(menu.contains("public void clicked("));
        assertTrue(menu.contains("QuickMoveStack") || menu.contains("quickMoveStack"));
        int qm = menu.indexOf("quickMoveStack(");
        int qmEnd = menu.indexOf("public boolean stillValid", qm);
        assertTrue(qm > 0 && qmEnd > qm && menu.substring(qm, qmEnd).contains("BallClusterItem.isCluster"));
    }
    @Test
    @DisplayName("2.0.1.0：主动防御多重射击容量翻三倍（封顶64）")
    void activeDefenseMultishotCapacity() throws Exception {
        assertEquals(2, ActiveDefenseSlotCap.computeSlotCap(2, false));
        assertEquals(6, ActiveDefenseSlotCap.computeSlotCap(2, true));
        assertEquals(64, ActiveDefenseSlotCap.computeSlotCap(30, true));
        String menu = read("src/main/java/com/mcmodworkspace/rotationcraft/ActiveDefenseTubeMenu.java");
        assertFalse(menu.contains("Config.activeDefenseMaxSlotStack()"));
        assertTrue(menu.contains("ActiveDefenseBallTubeItem.maxSlotStackOf"));
    }
    @Test
    @DisplayName("2.0.1.4：超音速主防拦截速度上限钳制")
    void interceptSpeedCaps() {
        ProjectileDamageLogic.DeflectionResult r = ProjectileDamageLogic.computeProjectileDeflection(
                new Vec3(0.0D, 0.0D, 0.0D), new Vec3(15.0D, 0.0D, 0.0D), 6.0D, 10.0D,
                new Vec3(1.0D, 0.0D, 0.0D), new Vec3(-1.48D, 0.0D, 0.0D), 1.0D,
                true, null, null);
        assertTrue(r.otherVel().length() <= 1.48D + 1.0E-6D);
        assertTrue(r.ballVel().length() <= 2.0D + 1.0E-6D);
    }

    @Test
    @DisplayName("2.0.1.4：双保护中心（狗 + 主人）避让")
    void dualProtectedCenterDeflection() {
        Vec3 dogCenter = new Vec3(-2.0D, 0.0D, 2.5D);
        Vec3 ownerCenter = new Vec3(2.0D, 0.0D, 4.0D);
        ProjectileDamageLogic.DeflectionResult r = ProjectileDamageLogic.computeProjectileDeflection(
                new Vec3(0.0D, 0.0D, -1.0D), new Vec3(12.0D, 0.0D, 0.0D), 6.0D, 10.0D,
                new Vec3(0.0D, 0.0D, 0.0D), new Vec3(0.0D, 0.0D, 2.0D), 1.0D,
                true, dogCenter, ownerCenter);
        assertFalse(Double.isNaN(r.otherVel().x) || Double.isNaN(r.otherVel().y) || Double.isNaN(r.otherVel().z));
        Vec3 dOwner = ownerCenter.subtract(new Vec3(0.0D, 0.0D, 0.0D)).normalize();
        Vec3 dDog = dogCenter.subtract(new Vec3(0.0D, 0.0D, 0.0D)).normalize();
        assertFalse(r.otherVel().dot(dOwner) > 0.0D && r.otherVel().dot(dDog) > 0.0D,
                "夹缝中不得同时飞向狗与主人");
    }

    @Test
    @DisplayName("2.0.1.4：主防白色轨迹与球撞球拦截源码契约")
    void interceptTrailSourceContracts() throws Exception {
        String defense = read("src/main/java/com/mcmodworkspace/rotationcraft/ActiveDefenseSystem.java");
        assertTrue(defense.contains("spawnInterceptTrail"));
        assertTrue(defense.contains("spawnInterceptTrail(level, eyePos, interceptPoint)"));
        assertTrue(defense.contains("spawnInterceptTrail(level, eyePos,"));
        assertTrue(defense.contains("configureActiveDefenseInterceptor(target.getUUID(), carrier.getUUID(), shooter.getUUID())"));
        String core = read("src/main/java/com/mcmodworkspace/rotationcraft/entity/BallPhysicsCore.java");
        assertTrue(core.contains("computeProjectileDeflection"));
        assertTrue(core.contains("spawnInterceptTrail(trailLevel"));
        assertTrue(core.contains("resolveImmediateActiveDefenseIntercept"));
    }
}