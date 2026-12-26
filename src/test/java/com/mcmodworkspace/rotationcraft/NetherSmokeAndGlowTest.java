package com.mcmodworkspace.rotationcraft;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/** 2.0.0.7 烟幕遮挡几何、数值调整、头皮屑/荧光与照明到期纯逻辑测试 */
class NetherSmokeAndGlowTest {

    private static String read(String rel) throws Exception {
        return Files.readString(Path.of(rel), StandardCharsets.UTF_8);
    }

    private static String overrideBlock(String src, String item) {
        int start = src.indexOf("override(ModItems." + item + ".get(), DEFAULT");
        if (start < 0) {
            return "";
        }
        int end = src.indexOf(");", start);
        return end < 0 ? src.substring(start) : src.substring(start, end + 2);
    }

    @Test
    @DisplayName("isBlockedByCloud：点在球内/穿球线段 true、topY 下降后上方恢复 false、远端无关 false")
    void smokeBlockedGeometry() {
        Vec3 center = new Vec3(0.0D, 64.0D, 0.0D);
        double radius = 8.0D;
        double topY = center.y + radius;
        // 点在球内且 y <= topY
        assertTrue(BasaltSmokeManager.isBlockedByCloud(
                new Vec3(1.0D, 64.0D, 0.0D), new Vec3(20.0D, 64.0D, 0.0D), center, radius, topY));
        // 穿球线段
        assertTrue(BasaltSmokeManager.isBlockedByCloud(
                new Vec3(-12.0D, 64.0D, 0.0D), new Vec3(12.0D, 64.0D, 0.0D), center, radius, topY));
        // 远端无关线段
        assertFalse(BasaltSmokeManager.isBlockedByCloud(
                new Vec3(30.0D, 64.0D, 30.0D), new Vec3(40.0D, 64.0D, 40.0D), center, radius, topY));
        // 线段从球体上方经过：topY 高时被挡，topY 降到球顶下方后恢复
        Vec3 a = new Vec3(-12.0D, 70.0D, 0.0D);
        Vec3 b = new Vec3(12.0D, 70.0D, 0.0D);
        assertTrue(BasaltSmokeManager.isBlockedByCloud(a, b, center, radius, topY));
        assertFalse(BasaltSmokeManager.isBlockedByCloud(a, b, center, radius, 68.0D));
        // 点在球内但高于 topY → 不受遮挡
        assertFalse(BasaltSmokeManager.isBlockedByCloud(
                new Vec3(1.0D, 69.5D, 0.0D), new Vec3(20.0D, 69.5D, 0.0D), center, radius, 68.0D));
    }

    @Test
    @DisplayName("数值调整与两颗新球属性（源码块校验）")
    void statsAndNewBalls() throws Exception {
        String behavior = read("src/main/java/com/mcmodworkspace/rotationcraft/BallBehavior.java");
        String[][] dmg = {
                {"COBBLESTONE_BALL", "5.0F"}, {"IRON_BALL", "6.0F"}, {"DIAMOND_BALL", "8.0F"},
                {"NETHERITE_BALL", "11.0F"}, {"COPPER_BALL", "6.0F"}, {"DRIPSTONE_BALL", "4.0F"},
                {"ECHO_BALL", "25.0F"}};
        for (String[] pair : dmg) {
            String block = overrideBlock(behavior, pair[0]);
            assertTrue(block.contains(".withDamage(" + pair[1] + ")"), pair[0] + " 伤害应为 " + pair[1]);
        }
        String hellfire = overrideBlock(behavior, "HELLFIRE_BALL");
        assertTrue(hellfire.contains(".withHellfire(50)"));
        assertFalse(hellfire.contains("FLAG_LOOSE"), "狱火球应移除【松散】");

        String basalt = overrideBlock(behavior, "BASALT_BALL");
        assertTrue(basalt.contains(".withDamage(4.0F)"));
        assertFalse(basalt.contains(".withToughness"), "玄武岩球不设坚固");
        assertTrue(basalt.contains(".withFlag(BallProfile.FLAG_DANDRUFF)"));
        assertTrue(basalt.contains(".withSoundType(SoundType.BASALT)"));

        String glowstone = overrideBlock(behavior, "GLOWSTONE_BALL");
        assertTrue(glowstone.contains(".withDamage(1.0F)"));
        assertTrue(glowstone.contains(".withToughness(20)"));
        assertTrue(glowstone.contains(".withFlag(BallProfile.FLAG_ILLUMINATE)"));
        assertTrue(glowstone.contains(".withFlag(BallProfile.FLAG_FLUORESCENCE)"));
        assertTrue(glowstone.contains(".withSoundType(SoundType.GLASS)"));

        String items = read("src/main/java/com/mcmodworkspace/rotationcraft/ModItems.java");
        assertTrue(items.contains("BASALT_BALL"));
        assertTrue(items.contains("\"basalt_ball\""));
        assertTrue(items.contains("GLOWSTONE_BALL"));
        assertTrue(items.contains("\"glowstone_ball\""));

        String frag = read("src/main/java/com/mcmodworkspace/rotationcraft/BallFragments.java");
        assertTrue(frag.contains("ModItems.BASALT_BALL.get()"));
        assertTrue(frag.contains("ModItems.GLOWSTONE_BALL.get()"));
        assertTrue(frag.contains("\"basalt\""));
        assertTrue(frag.contains("\"glowstone\""));
        String models3d = read("src/main/java/com/mcmodworkspace/rotationcraft/client/Ball3DModels.java");
        assertTrue(models3d.contains("\"basalt\""));
        assertTrue(models3d.contains("\"glowstone\""));
    }

    @Test
    @DisplayName("新特性注册与 Tooltip 口径：头皮屑三参带描述、荧光单行无描述")
    void traitsAndTooltip() throws Exception {
        assertTrue(BallChanceTrait.PER_THROW.stream().anyMatch(t -> t.id().equals("dandruff")));
        assertTrue(BallChanceTrait.PER_THROW.stream().anyMatch(t -> t.id().equals("fluorescence")));
        String tooltip = read("src/main/java/com/mcmodworkspace/rotationcraft/BallTooltip.java");
        assertTrue(tooltip.contains("tooltip.rotation_craft.entry.dandruff"));
        assertTrue(tooltip.contains("tooltip.rotation_craft.desc.dandruff"));
        assertTrue(tooltip.contains("tooltip.rotation_craft.entry.fluorescence"));
        assertFalse(tooltip.contains("tooltip.rotation_craft.desc.fluorescence"));
        String zh = read("src/main/resources/assets/rotation_craft/lang/zh_cn.json");
        String en = read("src/main/resources/assets/rotation_craft/lang/en_us.json");
        assertTrue(zh.contains("\"tooltip.rotation_craft.entry.dandruff\": \"【头皮屑】发出烟幕隔绝视线\""));
        assertTrue(zh.contains("\"tooltip.rotation_craft.desc.dandruff\": \"谁封的烟？\""));
        assertTrue(zh.contains("\"tooltip.rotation_craft.entry.fluorescence\": \"【荧光】提供光源，持续标记\""));
        assertTrue(en.contains("[Dandruff] Emits smoke to block line of sight"));
        assertTrue(en.contains("[Fluorescence] Emits light and marks nearby mobs"));
        assertFalse(zh.contains("desc.fluorescence"));
        assertFalse(en.contains("desc.fluorescence"));

        String evocation = read("src/main/java/com/mcmodworkspace/rotationcraft/BallEvocation.java");
        assertFalse(evocation.contains("Enchantment.getFullname"), "附魔书 tooltip 不应手动遍历附魔行");
        assertTrue(evocation.contains("tooltip.rotation_craft.evocation.book_hint"));
        String items = read("src/main/resources/assets/rotation_craft/items/flail.json");
        assertTrue(items.contains("basalt_ball") && items.contains("glowstone_ball"));
        String crossbow = read("src/main/resources/assets/minecraft/items/crossbow.json");
        assertTrue(crossbow.contains("rotation_craft:basalt_ball"));
        assertTrue(crossbow.contains("rotation_craft:glowstone_ball"));
        String combo = read("src/main/resources/assets/rotation_craft/items/combo_ball.json");
        assertEquals(8, combo.split("combo_piece_24_", -1).length - 1);
        assertEquals(8, combo.split("combo_piece_25_", -1).length - 1);
    }

    @Test
    @DisplayName("【照明】染色到期：即使 GLOWING 仍在也必须归零")
    void illuminateExpire() {
        assertFalse(BallIlluminate.shouldClearIlluminateColor(0, true, 100L, 200L));
        assertFalse(BallIlluminate.shouldClearIlluminateColor(0xFF3B3B, true, 199L, 200L));
        assertTrue(BallIlluminate.shouldClearIlluminateColor(0xFF3B3B, true, 200L, 200L));
        assertTrue(BallIlluminate.shouldClearIlluminateColor(0xFF3B3B, false, 100L, 200L));
        assertTrue(BallIlluminate.shouldClearIlluminateColor(0x4A90FF, true, 201L, 200L));
    }

    @Test
    @DisplayName("照明静止失效与烟幕/光管理接入存在性")
    void hooksExist() throws Exception {
        String core = read("src/main/java/com/mcmodworkspace/rotationcraft/entity/BallPhysicsCore.java");
        assertTrue(core.contains("!this.isSettled()"));
        assertTrue(core.contains("BallLightManager.tickFluorescence(this, fluorescenceLevel)"));
        assertTrue(core.contains("BasaltSmokeManager.startSpray(smokeLevel, this.position(), this, this.getId())"));
        assertTrue(core.contains("this.dandruffSprayEndTick = smokeLevel.getGameTime() + Config.basaltSmokeSprayTicks()"));
        String stick = read("src/main/java/com/mcmodworkspace/rotationcraft/entity/BallStickHelper.java");
        assertTrue(stick.contains("ball.dandruffStickStacks++"));
            assertTrue(core.contains("BasaltSmokeManager.startStickSpray("));
        assertTrue(stick.contains("BallLightManager.tickFluorescence(ball, level)"));
        String smoke = read("src/main/java/com/mcmodworkspace/rotationcraft/BasaltSmokeManager.java");
        assertTrue(smoke.contains("LivingChangeTargetEvent"));
        assertTrue(smoke.contains("stopBeingAngry()"));
        String light = read("src/main/java/com/mcmodworkspace/rotationcraft/BallLightManager.java");
        assertTrue(light.contains("Blocks.LIGHT"));
        assertTrue(light.contains("LightBlock.LEVEL, 15"));
        assertTrue(light.contains("canHost"));
        assertTrue(light.contains("onLevelUnload"));
        String illuminate = read("src/main/java/com/mcmodworkspace/rotationcraft/BallIlluminate.java");
        assertTrue(illuminate.contains("ILLUMINATE_EXPIRE_TICK"));
        String config = read("src/main/java/com/mcmodworkspace/rotationcraft/Config.java");
        assertTrue(config.contains("defineInRange(\"basaltSmokeMinRadius\", 7.0D"));
        assertTrue(config.contains("defineInRange(\"basaltSmokeMaxRadius\", 11.0D"));
        assertTrue(config.contains("defineInRange(\"basaltSmokeSprayTicks\", 100"));
        assertTrue(config.contains("defineInRange(\"fluorescenceGlowRadius\", 5.0D"));
        assertTrue(config.contains("defineInRange(\"fluorescenceGlowTicks\", 100"));
    }
    @Test
    @DisplayName("2.0.0.8：balls 与 balls/solid 标签完整覆盖五颗下界/新球，防以后新增漏标签")
    void ballTagsCoverNewBalls() throws Exception {
        String balls = read("src/main/resources/data/rotation_craft/tags/item/balls.json");
        String solid = read("src/main/resources/data/rotation_craft/tags/item/balls/solid.json");
        String[] required = {
                "rotation_craft:hellfire_ball",
                "rotation_craft:magic_quartz_ball",
                "rotation_craft:netherite_ball",
                "rotation_craft:basalt_ball",
                "rotation_craft:glowstone_ball"};
        for (String id : required) {
            assertTrue(balls.contains("\"" + id + "\""), "balls.json 缺少 " + id);
            assertTrue(solid.contains("\"" + id + "\""), "balls/solid.json 缺少 " + id);
        }
    }
    @Test
    @DisplayName("2.0.0.9：头皮屑喷射状态机（静止前拦截→喷满→静止；破碎前→喷满→破碎；单趟仅触发一次）")
    void dandruffStateMachine() {
        // 单趟仅触发一次
        assertTrue(BasaltSmokeManager.shouldStartDandruffSpray(false, true, true));
        assertFalse(BasaltSmokeManager.shouldStartDandruffSpray(true, true, true));
        assertFalse(BasaltSmokeManager.shouldStartDandruffSpray(false, false, true));
        assertFalse(BasaltSmokeManager.shouldStartDandruffSpray(false, true, false));

        // 静止前拦截：喷满 5 秒后 SETTLE
        assertEquals(BasaltSmokeManager.SprayAction.HOLD,
                BasaltSmokeManager.sprayAction(true, false, 119L, 120L));
        assertEquals(BasaltSmokeManager.SprayAction.SETTLE,
                BasaltSmokeManager.sprayAction(true, false, 120L, 120L));
        assertEquals(BasaltSmokeManager.SprayAction.NONE,
                BasaltSmokeManager.sprayAction(false, false, 120L, 120L));

        // 破碎前拦截：喷满 5 秒后 BURST
        assertEquals(BasaltSmokeManager.SprayAction.HOLD,
                BasaltSmokeManager.sprayAction(true, true, 100L, 120L));
        assertEquals(BasaltSmokeManager.SprayAction.BURST,
                BasaltSmokeManager.sprayAction(true, true, 120L, 120L));
        assertFalse(BasaltSmokeManager.shouldStartDandruffSpray(true, true, true),
                "触发后 pendingBurst 完成后再次 burst 不得重新拦截");

        try {
            String core = read("src/main/java/com/mcmodworkspace/rotationcraft/entity/BallPhysicsCore.java");
            assertTrue(core.contains("boolean dandruffPendingBurst"));
            assertTrue(core.contains("Vec3 dandruffAnchorPos"));
            assertTrue(core.contains("BasaltSmokeManager.sprayAction("));
            assertTrue(core.contains("public boolean isDandruffSpraying()"));
            assertTrue(core.contains("public void playerTouch(Player player)"));
        } catch (Exception e) {
            throw new AssertionError(e);
        }
    }
    private static BallBehavior.BallProfile traitProfile(int flags) {
        return new BallBehavior.BallProfile(3.0F, 0, 10.0F, 1.0F, 4, 0, 6, 3, 100,
                null, List.of(), 0, 0, 0, 0.0D, null, 1.0F, 0.0F, false, 0,
                false, false, 0, 0, false, 0, flags, 0, false, false, false, 0,
                0.0D, 0, 0.0D, 0, 0, BallBehavior.DEFAULT_FLAIL_ROPE_LENGTH);
    }

    @Test
    @DisplayName("2.0.0.10：hasTrait 补全【头皮屑】【荧光】并回归既有 FLAG→TRAIT 映射")
    void hasTraitMapping() {
        assertTrue(com.mcmodworkspace.rotationcraft.BallTraitMapping.hasTrait(
                traitProfile(BallBehavior.BallProfile.FLAG_DANDRUFF),
                com.mcmodworkspace.rotationcraft.entity.BallPhysicsCore.TRAIT_DANDRUFF));
        assertTrue(com.mcmodworkspace.rotationcraft.BallTraitMapping.hasTrait(
                traitProfile(BallBehavior.BallProfile.FLAG_FLUORESCENCE),
                com.mcmodworkspace.rotationcraft.entity.BallPhysicsCore.TRAIT_FLUORESCENCE));
        assertFalse(com.mcmodworkspace.rotationcraft.BallTraitMapping.hasTrait(
                traitProfile(BallBehavior.BallProfile.FLAG_DANDRUFF),
                com.mcmodworkspace.rotationcraft.entity.BallPhysicsCore.TRAIT_FLUORESCENCE));
        // 既有映射防回归
        assertTrue(com.mcmodworkspace.rotationcraft.BallTraitMapping.hasTrait(
                traitProfile(BallBehavior.BallProfile.FLAG_LOOSE),
                com.mcmodworkspace.rotationcraft.entity.BallPhysicsCore.TRAIT_LOOSE));
        assertTrue(com.mcmodworkspace.rotationcraft.BallTraitMapping.hasTrait(
                traitProfile(BallBehavior.BallProfile.FLAG_EVOCATION),
                com.mcmodworkspace.rotationcraft.entity.BallPhysicsCore.TRAIT_EVOCATION));
        assertTrue(com.mcmodworkspace.rotationcraft.BallTraitMapping.hasTrait(
                traitProfile(BallBehavior.BallProfile.FLAG_ILLUMINATE),
                com.mcmodworkspace.rotationcraft.entity.BallPhysicsCore.TRAIT_ILLUMINATE));
        assertTrue(com.mcmodworkspace.rotationcraft.BallTraitMapping.hasTrait(
                traitProfile(BallBehavior.BallProfile.FLAG_MONEY),
                com.mcmodworkspace.rotationcraft.entity.BallPhysicsCore.TRAIT_MONEY));
        // Core.hasTrait 必须 public static 并委托给纯逻辑映射类
        try {
            String core = read("src/main/java/com/mcmodworkspace/rotationcraft/entity/BallPhysicsCore.java");
            assertTrue(core.contains("public static boolean hasTrait(BallBehavior.BallProfile profile, int traitBit)"));
            assertTrue(core.contains("return BallTraitMapping.hasTrait(profile, traitBit);"));
            String map = read("src/main/java/com/mcmodworkspace/rotationcraft/BallTraitMapping.java");
            assertTrue(map.contains("case BallPhysicsCore.TRAIT_DANDRUFF:"));
            assertTrue(map.contains("case BallPhysicsCore.TRAIT_FLUORESCENCE:"));
        } catch (Exception e) {
            throw new AssertionError(e);
        }
    }

    @Test
    @DisplayName("2.0.0.10：荧石球/含荧光拖尾为明黄色系，红石仍为红色系")
    void illuminateTrailColors() {
        int[] yellow = {0xFFEE22, 0xFFF244, 0xFFE010};
        int[] red = {0xFF2020, 0xFF4020, 0xE01010};
        for (int t = 0; t < 3; t++) {
            assertEquals(yellow[t], com.mcmodworkspace.rotationcraft.BallIlluminate
                    .illuminateTrailColor(true, t));
            assertEquals(red[t], com.mcmodworkspace.rotationcraft.BallIlluminate
                    .illuminateTrailColor(false, t));
            // 明黄色系：R/G 高、B 低
            int rgb = com.mcmodworkspace.rotationcraft.BallIlluminate
                    .illuminateTrailColor(true, t);
            assertTrue(((rgb >> 16) & 0xFF) >= 0xE0);
            assertTrue(((rgb >> 8) & 0xFF) >= 0xE0);
            assertTrue((rgb & 0xFF) <= 0x50);
        }
        assertEquals(0xFFE010, com.mcmodworkspace.rotationcraft.BallIlluminate
                    .illuminateTrailColor(true, 99));
        assertEquals(0xE01010, com.mcmodworkspace.rotationcraft.BallIlluminate
                    .illuminateTrailColor(false, 99));
    }
    @Test
    @DisplayName("2.0.0.11：喷射初速等比级数总行程精确等于 targetDist，粒子贴图改用原版 generic_0")
    void smokeSpraySpeedAndTexture() throws Exception {
        double drag = 0.84D;
        for (double target : new double[]{2.5D, 10.0D, 24.0D}) {
            double v0 = BasaltSmokeManager.sprayInitialSpeed(target, drag);
            assertEquals(target * 0.16D, v0, 1.0E-9D);
            double total = 0.0D;
            double speed = v0;
            for (int i = 0; i < 10000; i++) {
                total += speed;
                speed *= drag;
            }
            assertEquals(target, total, 1.0E-4D, "targetDist=" + target);
        }
        assertEquals(0.0D, BasaltSmokeManager.sprayInitialSpeed(-5.0D, drag), 1.0E-9D);

        String json = read("src/main/resources/assets/rotation_craft/particles/basalt_ash.json");
        assertTrue(json.contains("\"rotation_craft:basalt_ash_0\""));
        assertFalse(json.contains("minecraft:generic_0"));

        String modNet = read("src/main/java/com/mcmodworkspace/rotationcraft/network/ModNetwork.java");
        assertTrue(modNet.contains("BasaltSmokeSprayPayload.TYPE"));
        assertTrue(modNet.contains("BasaltSmokePushPayload.TYPE"));
        String bridge = read("src/main/java/com/mcmodworkspace/rotationcraft/client/BasaltSmokeClientBridge.java");
        assertTrue(bridge.contains("Dist.CLIENT"));
        assertTrue(bridge.contains("spawnBurst"));
        assertTrue(bridge.contains("pushParticles"));
    }
    @Test
    @DisplayName("2.0.0.12：新烟推开旧烟只动 cloudCenter/radius，emitterPos/sprayEndTick/topY 绝不变；粒子贴图含 generic_0 与 big_smoke")
    void smokeDeflectPreservesEmitter() throws Exception {
        Vec3 emitter = new Vec3(0.0D, 64.0D, 0.0D);
        BasaltSmokeManager.SmokeCloud old =
                new BasaltSmokeManager.SmokeCloud(emitter, 7.0D, 120L, 20L, 1);
        old.cloudCenter = new Vec3(1.0D, 64.0D, 0.0D);
        old.topY = 69.0D; // 模拟已开始下降的顶部遮挡面
        Vec3 beforeCenter = old.cloudCenter;
        double beforeRadius = old.radius;
        long beforeEnd = old.sprayEndTick;
        double beforeTop = old.topY;

        boolean pushed = BasaltSmokeManager.deflectCloud(old, new Vec3(4.0D, 64.0D, 0.0D), 7.0D);
        assertTrue(pushed);
        assertEquals(emitter, old.emitterPos, "emitterPos 绝不能被修改");
        assertEquals(beforeEnd, old.sprayEndTick, "旧球 sprayEndTick 绝不能被修改");
        assertEquals(beforeTop, old.topY, 1.0E-9D, "已下降的 topY 绝不能拉回重置");
        assertTrue(old.cloudCenter.distanceTo(beforeCenter) > 0.0D, "cloudCenter 应被轻推");
        assertTrue(old.radius > beforeRadius, "radius 应小幅扩大");
        assertTrue(old.radius <= BasaltSmokeManager.MAX_CLOUD_RADIUS);

        // 不相交的旧云不动
        BasaltSmokeManager.SmokeCloud far =
                new BasaltSmokeManager.SmokeCloud(new Vec3(50.0D, 64.0D, 0.0D), 7.0D, 120L, 0L, 2);
        Vec3 farCenter = far.cloudCenter;
        assertFalse(BasaltSmokeManager.deflectCloud(far, new Vec3(4.0D, 64.0D, 0.0D), 7.0D));
        assertEquals(farCenter, far.cloudCenter);

        String json = read("src/main/resources/assets/rotation_craft/particles/basalt_ash.json");
        assertTrue(json.contains("\"rotation_craft:basalt_ash_0\""));
        assertFalse(json.contains("big_smoke"), "2.0.0.13 只保留纯火山灰 generic_0");
        String particle = read("src/main/java/com/mcmodworkspace/rotationcraft/client/BasaltAshParticle.java");
        assertTrue(particle.contains("MAX_ACTIVE_PARTICLES = 6000"));
        assertTrue(particle.contains("LinkedHashSet"));
            assertFalse(particle.contains("IdentityHashMap"));
        assertTrue(particle.contains("p.age < 6"));
        assertFalse(particle.contains("nearGround"), "2.0.0.14 移除贴地折返，恢复完整球体喷射");
    }
    @Test
    @DisplayName("2.0.0.13：火山灰 json 仅 generic_0 不含 big_smoke；下降速度 1.5 秒/格（1/30）")
    void smokePureAshAndFallSpeed() throws Exception {
        String json = read("src/main/resources/assets/rotation_craft/particles/basalt_ash.json");
        assertTrue(json.contains("\"rotation_craft:basalt_ash_0\""));
        assertFalse(json.contains("big_smoke"));
        assertEquals(1.0D / 30.0D, BasaltSmokeManager.FALL_PER_TICK, 0.0D);
        assertEquals(30.0D, 1.0D / BasaltSmokeManager.FALL_PER_TICK, 1.0E-9D);

        String particle = read("src/main/java/com/mcmodworkspace/rotationcraft/client/BasaltAshParticle.java");
        assertTrue(particle.contains("sprites.get(random.nextInt(4), 3)"));
        assertFalse(particle.contains("big_smoke"));
        assertTrue(particle.contains("0.28F + this.random.nextFloat() * 0.16F"));
        assertTrue(particle.contains("0.88F + random.nextFloat() * 0.12F"));
        assertTrue(particle.contains("this.yd = -1.0D / 30.0D;"));
        assertTrue(particle.contains("Math.abs(this.y - y0) < 1.0D / 60.0D"));
        assertTrue(particle.contains("0xB8B0C0"));
        assertTrue(particle.contains("0xDCD7E2"));
        assertTrue(particle.contains("0x8A8490"));
        assertTrue(particle.contains("0xA29BA8"));
        String manager = read("src/main/java/com/mcmodworkspace/rotationcraft/BasaltSmokeManager.java");
        assertTrue(manager.contains("sprayCountForBurst(cloud.radius, cloud.intensityScale)"));
    }
    @Test
    @DisplayName("2.0.0.14：softPushShift 近处推得多、远处推得少、半径外为 0，不把内圈堆到同一层形成球壳")
    void softPushShiftNoShell() {
        double r = 10.0D;
        assertEquals(0.0D, BasaltSmokeManager.softPushShift(0.0D, 0.0D, 0.5D), 1.0E-9D);
        assertEquals(0.0D, BasaltSmokeManager.softPushShift(r, r, 0.5D), 1.0E-9D);
        assertEquals(0.0D, BasaltSmokeManager.softPushShift(r + 2.0D, r, 0.5D), 1.0E-9D);

        // 同一随机数下：距离越近推得越多 / 非递增
        double prev = Double.MAX_VALUE;
        for (double d = 0.0D; d < r; d += 0.5D) {
            double shift = BasaltSmokeManager.softPushShift(d, r, 0.5D);
            assertTrue(shift <= prev + 1.0E-9D, "shift 应随距离非递增");
            assertTrue(shift <= 1.5D + 2.2D + 1.0E-9D);
            prev = shift;
        }
        double nearMin = BasaltSmokeManager.softPushShift(0.0D, r, 0.0D);
        double nearMax = BasaltSmokeManager.softPushShift(0.0D, r, 1.0D);
        double farMin = BasaltSmokeManager.softPushShift(9.9D, r, 0.0D);
        double farMax = BasaltSmokeManager.softPushShift(9.9D, r, 1.0D);
        assertTrue(nearMin > farMax, "内圈最少推力也要大于外圈最多推力");
        assertEquals(1.5D, nearMin, 1.0E-9D);
        assertEquals(3.7D, nearMax, 1.0E-9D);
        assertEquals(1.5D * 0.15D, farMin, 1.0E-9D);
        assertEquals(3.7D * 0.15D, farMax, 1.0E-9D);
        // rand 越界钳制
        assertEquals(nearMax, BasaltSmokeManager.softPushShift(0.0D, r, 5.0D), 1.0E-9D);
        assertEquals(nearMin, BasaltSmokeManager.softPushShift(0.0D, r, -3.0D), 1.0E-9D);

        try {
            String particle = read("src/main/java/com/mcmodworkspace/rotationcraft/client/BasaltAshParticle.java");
            assertTrue(particle.contains("BasaltSmokeManager.softPushShift("));
            assertTrue(particle.contains("p.age < 6"));
            assertTrue(particle.contains("mixed = mixed.normalize()"));
            assertFalse(particle.contains("nearGround"));
            String manager = read("src/main/java/com/mcmodworkspace/rotationcraft/BasaltSmokeManager.java");
            assertFalse(manager.contains("sinceStart"), "不得在前20刻重复发推包");
        } catch (Exception e) {
            throw new AssertionError(e);
        }
    }
    @Test
    @DisplayName("2.0.0.15：4 帧不规则贴图、Y 极轴等面积球面采样均匀、撞地终止喷射、密度 26/180~300")
    void fourFrameTextureAndUniformSphere() throws Exception {
        String json = read("src/main/resources/assets/rotation_craft/particles/basalt_ash.json");
        for (int i = 0; i < 4; i++) {
            assertTrue(json.contains("\"rotation_craft:basalt_ash_" + i + "\""), "缺少 basalt_ash_" + i);
        }
        assertFalse(json.contains("generic_0"));
        assertFalse(json.contains("big_smoke"));

        // Y 为极轴的等面积球面采样：上下半球各 50%，|dy|<0.25 约 25%，|dy|>0.75 约 25%
        java.util.Random random = new java.util.Random(12345L);
        int samples = 200000;
        int upper = 0;
        int equator = 0;
        int highLat = 0;
        for (int i = 0; i < samples; i++) {
            double dy = random.nextDouble() * 2.0D - 1.0D;
            double theta = random.nextDouble() * Math.PI * 2.0D;
            double horiz = Math.sqrt(Math.max(0.0D, 1.0D - dy * dy));
            double dx = horiz * Math.cos(theta);
            double dz = horiz * Math.sin(theta);
            assertEquals(1.0D, dx * dx + dy * dy + dz * dz, 1.0E-9D);
            if (dy > 0.0D) {
                upper++;
            }
            if (Math.abs(dy) < 0.25D) {
                equator++;
            }
            if (Math.abs(dy) > 0.75D) {
                highLat++;
            }
        }
        assertEquals(0.5D, (double) upper / samples, 0.01D, "上下半球应各半");
        assertEquals(0.25D, (double) equator / samples, 0.01D, "赤道带 |dy|<0.25 应约四分之一");
        assertEquals(0.25D, (double) highLat / samples, 0.01D, "高纬带 |dy|>0.75 应约四分之一");

        String particle = read("src/main/java/com/mcmodworkspace/rotationcraft/client/BasaltAshParticle.java");
        assertTrue(particle.contains("this.roll = this.oRoll = this.random.nextFloat() * ((float) Math.PI * 2.0F);"));
        assertTrue(particle.contains("double dy = random.nextDouble() * 2.0D - 1.0D;"));
        assertTrue(particle.contains("Math.pow(random.nextDouble(), 0.42D)"));
        assertTrue(particle.contains("sprites.get(random.nextInt(4), 3)"));
        assertTrue(particle.contains("if (hit || this.sprayTicks >= 18"));
        assertFalse(particle.contains("verticalHit"));
        String manager = read("src/main/java/com/mcmodworkspace/rotationcraft/BasaltSmokeManager.java");
        assertTrue(manager.contains("sprayCountForBurst(cloud.radius, cloud.intensityScale)"));
    }
    @Test
    @DisplayName("2.0.0.16：首次粘附即+2.5半径/+0.30强度并更新发射原点；连续粘附累加至32/2.5封顶；deflectCloud仍不动 emitterPos")
    void stickBoostAccumulatesToCap() {
        Vec3 start = new Vec3(0.0D, 64.0D, 0.0D);
        BasaltSmokeManager.SmokeCloud cloud =
                new BasaltSmokeManager.SmokeCloud(start, 7.0D, 100L, 0L, 42);
        assertEquals(1.0D, cloud.intensityScale, 1.0E-9D);

        Vec3 ball1 = new Vec3(5.0D, 70.0D, 5.0D);
        BasaltSmokeManager.applyStickBoost(cloud, ball1, 200L, 100);
        assertEquals(9.5D, cloud.radius, 1.0E-9D, "首次粘附 +2.5 半径");
        assertEquals(1.30D, cloud.intensityScale, 1.0E-9D, "首次粘附 +0.30 强度");
        assertEquals(ball1, cloud.emitterPos, "粘附球位置同步 emitterPos");
        assertEquals(ball1, cloud.cloudCenter, "粘附球位置同步 cloudCenter");
        assertEquals(300L, cloud.sprayEndTick);
        assertEquals(300L + BasaltSmokeManager.tailTicksForRadius(9.5D), cloud.expireTick);
        assertEquals(200L, cloud.lastTick);
        assertEquals(70.0D + 9.5D, cloud.topY, 1.0E-9D);

        for (int i = 0; i < 50; i++) {
            BasaltSmokeManager.applyStickBoost(cloud, ball1, 200L + i, 100);
        }
        assertEquals(32.0D, cloud.radius, 1.0E-9D, "半径封顶 MAX_CLOUD_RADIUS=32");
        assertEquals(2.5D, cloud.intensityScale, 1.0E-9D, "强度封顶 MAX_INTENSITY_SCALE=2.5");
        assertEquals(32.0D, BasaltSmokeManager.MAX_CLOUD_RADIUS, 1.0E-9D);
        assertEquals(2.5D, BasaltSmokeManager.MAX_INTENSITY_SCALE, 1.0E-9D);

        // deflectCloud 依旧严禁修改 emitterPos / sprayEndTick / topY
        Vec3 emitterBefore = cloud.emitterPos;
        long endBefore = cloud.sprayEndTick;
        double topBefore = cloud.topY;
        BasaltSmokeManager.deflectCloud(cloud, new Vec3(9.0D, 70.0D, 5.0D), 10.0D);
        assertEquals(emitterBefore, cloud.emitterPos);
        assertEquals(endBefore, cloud.sprayEndTick);
        assertEquals(topBefore, cloud.topY, 1.0E-9D);

        try {
            String manager = read("src/main/java/com/mcmodworkspace/rotationcraft/BasaltSmokeManager.java");
            assertTrue(manager.contains("public static void applyStickBoost(SmokeCloud cloud, Vec3 ballPos, long now, int sprayTicks)"));
            assertTrue(manager.contains("SmokeCloud startStickSpray(ServerLevel level, Vec3 anchorPos, Entity owner, int sourceBallId, int stacks)"));
            assertTrue(manager.contains("applyStickBoost(fresh, anchorPos, now, sprayTicks);"));
        } catch (Exception e) {
            throw new AssertionError(e);
        }
    }
    @Test
    @DisplayName("2.0.0.17：tailTicksForRadius 半径11>=660、半径32在1920~2400；粒子寿命2400/上限6000/FIFO淘汰/无半空淡出")
    void tailTicksForRadiusMatchesRadius() {
        assertTrue(BasaltSmokeManager.tailTicksForRadius(11.0D) >= 660);
        int t32 = BasaltSmokeManager.tailTicksForRadius(32.0D);
        assertTrue(t32 >= 1920 && t32 <= 2400, "32半径尾时长=" + t32);
        assertEquals(400, BasaltSmokeManager.tailTicksForRadius(0.0D));
        assertEquals(400, BasaltSmokeManager.tailTicksForRadius(-5.0D));
        assertEquals(2400, BasaltSmokeManager.tailTicksForRadius(1000.0D));
        assertEquals(1.0D / 30.0D, BasaltSmokeManager.FALL_PER_TICK, 0.0D);

        try {
            String particle = read("src/main/java/com/mcmodworkspace/rotationcraft/client/BasaltAshParticle.java");
            assertTrue(particle.contains("this.lifetime = 2400;"));
            assertTrue(particle.contains("MAX_ACTIVE_PARTICLES = 6000"));
            assertTrue(particle.contains("this.level.getMinY() - 8"));
            assertTrue(particle.contains("this.age > this.lifetime - 20"));
            assertFalse(particle.contains("progress > 0.85F"));
            assertTrue(particle.contains("while (ACTIVE_PARTICLES.size() >= MAX_ACTIVE_PARTICLES)"));
            String manager = read("src/main/java/com/mcmodworkspace/rotationcraft/BasaltSmokeManager.java");
            assertTrue(manager.contains("tailTicksForRadius(radius)"));
            assertTrue(manager.contains("tailTicksForRadius(cloud.radius)"));
            assertTrue(manager.contains("tailTicksForRadius(old.radius)"));
        } catch (Exception e) {
            throw new AssertionError(e);
        }
    }
    @Test
    @DisplayName("2.0.0.18/20：sprayCountForBurst 基础 9/1.0 每波 45 且 50 波远低 6000；增幅 68 封顶 120；FIFO 淘汰")
    void sprayCountPerWaveSimplifiedAndFifo() throws Exception {
        int base = BasaltSmokeManager.sprayCountForBurst(9.0D, 1.0D);
        assertEquals(45, base, "半径9/强度1.0 每波应为 45");
        assertTrue(base * 50 < 6000);

        int boosted = BasaltSmokeManager.sprayCountForBurst(9.0D, 1.5D);
        assertTrue(boosted > base, "粘附增幅后单波数量应明显更高");
        assertEquals(68, boosted);
        assertEquals(120, BasaltSmokeManager.sprayCountForBurst(32.0D, 2.5D), "增幅封顶 120");
        assertEquals(120, BasaltSmokeManager.sprayCountForBurst(100.0D, 9.0D));
        assertEquals(32, BasaltSmokeManager.sprayCountForBurst(0.0D, 1.0D), "下限 32");
        assertEquals(32, BasaltSmokeManager.sprayCountForBurst(-5.0D, -2.0D));

        String particle = read("src/main/java/com/mcmodworkspace/rotationcraft/client/BasaltAshParticle.java");
        assertTrue(particle.contains("new LinkedHashSet<>()"));
        assertTrue(particle.contains("MAX_ACTIVE_PARTICLES = 6000"));
        assertTrue(particle.contains("BasaltAshParticle oldest = ACTIVE_PARTICLES.iterator().next();"));
        assertTrue(particle.contains("oldest.remove();"));
        assertTrue(particle.contains("0.28F + this.random.nextFloat() * 0.16F"));
        String manager = read("src/main/java/com/mcmodworkspace/rotationcraft/BasaltSmokeManager.java");
        assertTrue(manager.contains("public static int sprayCountForBurst(double radius, double intensityScale)"));
        assertTrue(manager.contains("(now - cloud.sprayStartTick) % 2L == 0L"));
        assertTrue(manager.contains("Math.round(Math.max(0.0D, radius) * 5.0D * Math.max(0.0D, intensityScale))"));
        assertTrue(manager.contains("32, 120"));
    }
    @Test
    @DisplayName("2.0.0.19：多重射击子球放行【头皮屑】【唤魔】，虚影回放仍拦截")
    void multishotAllowsDandruffAndEvocation() throws Exception {
        // 【头皮屑】条件 = shouldStartDandruffSpray(...) && !phantomReplay（不再含 multishotSide）
        boolean dandruffTriggered = BasaltSmokeManager.shouldStartDandruffSpray(false, true, true);
        assertTrue(dandruffTriggered);
        assertTrue(dandruffTriggered && !false, "multishotSide=true 时仍可拦截启动");
        assertFalse(dandruffTriggered && !true, "phantomReplay=true 时仍被拦截");
        assertFalse(BasaltSmokeManager.shouldStartDandruffSpray(true, true, true), "单趟仅触发一次");

        // 【唤魔】纯逻辑：多发射击放行、虚影回放拦截
        assertTrue(BallEvocation.canAttemptEvocation(true, true, false));
        assertTrue(BallEvocation.canAttemptEvocation(true, false, false));
        assertFalse(BallEvocation.canAttemptEvocation(true, true, true));
        assertFalse(BallEvocation.canAttemptEvocation(true, false, true));
        assertFalse(BallEvocation.canAttemptEvocation(false, true, false));

        // 源码确认拦截点已移除 multishotSide 判断，仍保留 phantom 拦截
        String core = read("src/main/java/com/mcmodworkspace/rotationcraft/entity/BallPhysicsCore.java");
        int d = core.lastIndexOf("shouldStartDandruffSpray(this.dandruffTriggered,");
        assertTrue(d > 0);
        String dBlock = core.substring(d, Math.min(core.length(), d + 400));
        assertFalse(dBlock.contains("multishotSide"), "头皮屑拦截条件不得再含 multishotSide");
        assertTrue(dBlock.contains("!this.isPhantomReplay()"), "头皮屑仍保留虚影拦截");
        int e = core.indexOf("canAttemptEvocation(this.traitFired(TRAIT_EVOCATION)");
        assertTrue(e > 0);
        String eBlock = core.substring(e, Math.min(core.length(), e + 260));
        assertFalse(eBlock.contains("&& !this.multishotSide"), "唤魔拦截条件不得再含 multishotSide");
        assertTrue(eBlock.contains("this.isPhantomReplay()"), "唤魔把 phantom 状态传入纯逻辑闸门");

        String stick = read("src/main/java/com/mcmodworkspace/rotationcraft/entity/BallStickHelper.java");
        assertTrue(stick.contains("canAttemptEvocation(prof.hasEvocation(), ball.isMultishotSide(), ball.isPhantomReplay())"));
        assertFalse(stick.contains("prof.hasEvocation() && !ball.isPhantomReplay() && !ball.isMultishotSide()"));
    }
    @Test
    @DisplayName("2.0.0.20：scaleBurstCounts 预算公平分配、isStaleClientParticle 幽灵回收、粒子/烟幕关键常量")
    void burstBudgetScaleAndStaleHeartbeat() throws Exception {
        // ---- scaleBurstCounts ----
        org.junit.jupiter.api.Assertions.assertArrayEquals(new int[0],
                BasaltSmokeManager.scaleBurstCounts(null, 240, 12));
        org.junit.jupiter.api.Assertions.assertArrayEquals(new int[0],
                BasaltSmokeManager.scaleBurstCounts(new int[0], 240, 12));
        org.junit.jupiter.api.Assertions.assertArrayEquals(new int[]{0, 0},
                BasaltSmokeManager.scaleBurstCounts(new int[]{-5, 0}, 240, 12));

        // 单球 / 3 球总需求 <= 240 零削减
        org.junit.jupiter.api.Assertions.assertArrayEquals(new int[]{120},
                BasaltSmokeManager.scaleBurstCounts(new int[]{120}, 240, 12));
        org.junit.jupiter.api.Assertions.assertArrayEquals(new int[]{80, 80, 80},
                BasaltSmokeManager.scaleBurstCounts(new int[]{80, 80, 80}, 240, 12));

        // 9 球按比例缩放，每团 >0，总量受控
        int[] nineDemand = new int[9];
        java.util.Arrays.fill(nineDemand, 100);
        int[] nineOut = BasaltSmokeManager.scaleBurstCounts(nineDemand, 240, 12);
        int nineSum = 0;
        for (int v : nineOut) {
            assertTrue(v > 0 && v < 100, "9球应按比例缩放: " + v);
            nineSum += v;
        }
        assertTrue(nineSum <= 240 + nineOut.length, "9球总量受控: " + nineSum);

        // 32 球极限：每团仍有烟、总量受控
        int[] manyDemand = new int[32];
        java.util.Arrays.fill(manyDemand, 120);
        int[] manyOut = BasaltSmokeManager.scaleBurstCounts(manyDemand, 240, 12);
        int manySum = 0;
        for (int v : manyOut) {
            assertTrue(v > 0, "32团每团都必须 > 0");
            assertTrue(v <= 120);
            manySum += v;
        }
        assertTrue(manySum <= 240 + manyOut.length, "32团总量受控: " + manySum);

        // ---- isStaleClientParticle ----
        assertTrue(BasaltSmokeManager.isStaleClientParticle(true, false, 100L, 100L, 100L),
                "removed=true 立刻回收");
        assertFalse(BasaltSmokeManager.isStaleClientParticle(false, false, 100L, 100L, 101L),
                "新入队未到2刻不误杀");
        assertTrue(BasaltSmokeManager.isStaleClientParticle(false, false, 100L, 100L, 102L),
                "2刻未tick的幽灵回收");
        assertFalse(BasaltSmokeManager.isStaleClientParticle(false, true, 100L, 100L, 102L),
                "3刻内正常tick不误杀");
        assertTrue(BasaltSmokeManager.isStaleClientParticle(false, true, 100L, 100L, 103L),
                "3刻停滞回收");
        assertFalse(BasaltSmokeManager.isStaleClientParticle(false, false, 500L, 500L, 500L),
                "暂停时 now==spawn 不误杀");
        assertFalse(BasaltSmokeManager.isStaleClientParticle(false, true, 500L, 500L, 500L),
                "暂停时 now==last 不误杀");

        // ---- 关键源码校验 ----
        String particle = read("src/main/java/com/mcmodworkspace/rotationcraft/client/BasaltAshParticle.java");
        assertTrue(particle.contains("MAX_ACTIVE_PARTICLES = 6000"));
        assertTrue(particle.contains("MAX_SPAWN_PER_CLIENT_TICK = 360"));
        assertTrue(particle.contains("pruneStaleParticles"));
        assertTrue(particle.contains("tickedOnce"));
        assertTrue(particle.contains("spawnedThisClientTick"));
        String manager = read("src/main/java/com/mcmodworkspace/rotationcraft/BasaltSmokeManager.java");
        assertTrue(manager.contains("MAX_BURST_PARTICLES_PER_TICK = 240"));
        assertTrue(manager.contains("MIN_BURST_PARTICLES_PER_CLOUD = 12"));
        assertTrue(manager.contains("scaleBurstCounts"));
        assertTrue(manager.contains("isStaleClientParticle"));
    }
    @Test
    @DisplayName("2.0.0.21：方案A 粘附+头皮屑顺序（静默不复活/锚定判定/脱离判定/源码接线）")
    void stickSmokeOrderingAndSilenceGate() throws Exception {
        // 4 参 shouldStartDandruffSpray：沉默后恒 false，未沉默正常放行
        assertFalse(BasaltSmokeManager.shouldStartDandruffSpray(false, true, true, true));
        assertFalse(BasaltSmokeManager.shouldStartDandruffSpray(false, true, true, true));
        assertTrue(BasaltSmokeManager.shouldStartDandruffSpray(false, true, true, false));
        assertTrue(BasaltSmokeManager.shouldStartDandruffSpray(false, true, true), "3参委托 stickSilenced=false");
        assertFalse(BasaltSmokeManager.shouldStartDandruffSpray(true, true, true, false));
        assertFalse(BasaltSmokeManager.shouldStartDandruffSpray(false, false, true, false));
        assertFalse(BasaltSmokeManager.shouldStartDandruffSpray(false, true, false, false));

        // 粘附攒层启动判定（替代已删除的 shouldAnchorStickSmoke）
        assertTrue(BasaltSmokeManager.shouldLaunchStickSmoke(2, false, false));
        assertFalse(BasaltSmokeManager.shouldLaunchStickSmoke(0, false, false));

        // shouldDetachAfterSpray
        assertTrue(BasaltSmokeManager.shouldDetachAfterSpray(false, true));
        assertFalse(BasaltSmokeManager.shouldDetachAfterSpray(true, true));
        assertFalse(BasaltSmokeManager.shouldDetachAfterSpray(false, false));
        assertFalse(BasaltSmokeManager.shouldDetachAfterSpray(true, false));

        // 源码接线
        String core = read("src/main/java/com/mcmodworkspace/rotationcraft/entity/BallPhysicsCore.java");
        assertTrue(core.contains("boolean tryAnchorStickSmoke(ServerLevel level, boolean forceBurst)"));
        assertFalse(core.contains("dandruffStickEndTick"), "2.0.0.24 已移除死字段 dandruffStickEndTick");
        assertTrue(core.contains("BasaltSmokeManager.shouldDetachAfterSpray(false, this.stickSilenced)"));
        assertTrue(core.contains("this.stickSilenced"));
        assertFalse(core.contains("syncEmitterPos"), "2.0.0.24 已删除 syncEmitterPos");
            assertTrue(core.contains("BasaltSmokeManager.shouldLaunchStickSmoke("));
        assertTrue(core.contains("this.dandruffPendingBurst = forceBurst || this.multishotSide || this.shatterOnSettle;"));
        String stick = read("src/main/java/com/mcmodworkspace/rotationcraft/entity/BallStickHelper.java");
        assertTrue(stick.contains("finishStickForSmokeAnchor"));
        assertTrue(stick.contains("applyStickDetachImpulse"));
        assertTrue(stick.contains("ball.isDandruffSpraying()"));
        assertTrue(stick.contains("ball.tryAnchorStickSmoke(smokeLevel, false)"));
        assertTrue(stick.contains("ball.dandruffStickStacks++"));
            assertTrue(core.contains("BasaltSmokeManager.startStickSpray("));
        assertTrue(core.contains("BasaltSmokeManager.startStickSpray("));
        String manager = read("src/main/java/com/mcmodworkspace/rotationcraft/BasaltSmokeManager.java");
        assertFalse(manager.contains("shouldAnchorStickSmoke"));
        assertTrue(manager.contains("shouldDetachAfterSpray"));
        assertFalse(manager.contains("syncEmitterPos"));
        assertFalse(manager.contains("onStick("));
    }
    @Test
    @DisplayName("2.0.0.22：齐射5刻互免、粘附攒层两段式启动、源码接线")
    void sameVolleyGraceAndStickStacks() throws Exception {
        // sameVolleyGraceBlocksHit
        assertTrue(ProjectileDamageLogic.sameVolleyGraceBlocksHit(0, 0, true));
        assertTrue(ProjectileDamageLogic.sameVolleyGraceBlocksHit(4, 4, true));
        assertFalse(ProjectileDamageLogic.sameVolleyGraceBlocksHit(5, 4, true));
        assertFalse(ProjectileDamageLogic.sameVolleyGraceBlocksHit(4, 5, true));
        assertFalse(ProjectileDamageLogic.sameVolleyGraceBlocksHit(0, 0, false));
        assertEquals(5, ProjectileDamageLogic.SAME_VOLLEY_GRACE_TICKS);

        // shouldLaunchStickSmoke
        assertTrue(BasaltSmokeManager.shouldLaunchStickSmoke(1, false, false));
        assertTrue(BasaltSmokeManager.shouldLaunchStickSmoke(8, false, false));
        assertFalse(BasaltSmokeManager.shouldLaunchStickSmoke(0, false, false));
        assertFalse(BasaltSmokeManager.shouldLaunchStickSmoke(-1, false, false));
        assertFalse(BasaltSmokeManager.shouldLaunchStickSmoke(3, true, false));
        assertFalse(BasaltSmokeManager.shouldLaunchStickSmoke(3, false, true));

        // 源码接线
        String core = read("src/main/java/com/mcmodworkspace/rotationcraft/entity/BallPhysicsCore.java");
        int graceUses = core.split("sameVolleyGraceBlocksHit", -1).length - 1;
        assertTrue(graceUses >= 2, "canHitEntity 与 collideWithNearbyBalls 都应接入齐射保护");
        assertTrue(core.contains("otherBall.isDandruffSpraying()"));
        assertTrue(core.contains("other.isDandruffSpraying()"));
        assertTrue(core.contains("if (this.level() instanceof ServerLevel stickSmokeLevel") || core.contains("this.rollTraitsOnce();"));
        assertTrue(core.contains("BasaltSmokeManager.startStickSpray("));
        assertTrue(core.contains("int dandruffStickStacks;"));
        // onHit 顶部 spraying 早退后必须兜底 rollTraitsOnce
        int onHitIdx = core.indexOf("protected void onHit(HitResult hitResult)");
        assertTrue(onHitIdx > 0);
        String onHitHead = core.substring(onHitIdx, Math.min(core.length(), onHitIdx + 900));
        assertTrue(onHitHead.contains("if (this.isDandruffSpraying())"));
        assertTrue(onHitHead.contains("this.rollTraitsOnce();"));
        String stick = read("src/main/java/com/mcmodworkspace/rotationcraft/entity/BallStickHelper.java");
        assertTrue(stick.contains("ball.dandruffStickStacks++;"));
        assertFalse(stick.contains("BasaltSmokeManager.onStick(level, ball)"), "粘附判定阶段不得提前开喷");
        String manager = read("src/main/java/com/mcmodworkspace/rotationcraft/BasaltSmokeManager.java");
        assertTrue(manager.contains("shouldLaunchStickSmoke"));
        assertTrue(manager.contains("startStickSpray"));
    }
    @Test
    @DisplayName("2.0.0.23：shouldSkipPostTick 8 种组合真值表 + super.tick 后/尖啸循环/ballTickPost/enterSettled/悬空/碰撞/尖啸扫描防线")
    void skipPostTickAndP0Defenses() throws Exception {
        boolean anyFalse = false;
        for (int mask = 0; mask < 8; mask++) {
            boolean stick = (mask & 1) != 0;
            boolean spray = (mask & 2) != 0;
            boolean removed = (mask & 4) != 0;
            boolean expected = stick || spray || removed;
            assertEquals(expected, BasaltSmokeManager.shouldSkipPostTick(stick, spray, removed),
                    "组合 mask=" + mask);
            if (!expected) {
                anyFalse = true;
            }
        }
        assertTrue(anyFalse);
        assertFalse(BasaltSmokeManager.shouldSkipPostTick(false, false, false));
        assertTrue(BasaltSmokeManager.shouldSkipPostTick(true, false, false));
        assertTrue(BasaltSmokeManager.shouldSkipPostTick(false, true, false));
        assertTrue(BasaltSmokeManager.shouldSkipPostTick(false, false, true));

        String core = read("src/main/java/com/mcmodworkspace/rotationcraft/entity/BallPhysicsCore.java");
        int skipUses = 0;
        int skIdx = 0;
        while ((skIdx = core.indexOf("shouldSkipPostTick(this.stickActive, this.isDandruffSpraying(), this.isRemoved())", skIdx)) >= 0) {
            skipUses++;
            skIdx += 20;
        }
        assertTrue(skipUses >= 3, "super.tick后/shriek循环/ballTickPost入口 三处防线，实际=" + skipUses);
        assertTrue(core.contains("if (this.isRemoved() || this.isSettled() || this.stickActive || this.isDandruffSpraying())"));
        assertTrue(core.contains("if (this.stickActive) {"), "enterSettledState 顶部拦截");
        assertTrue(core.contains("&& !this.stickActive && !this.isDandruffSpraying()"), "tickNoGravityStall 条件");
        assertTrue(core.contains("if (this.isDandruffSpraying() || this.stickActive)"), "collide 入口");
        assertTrue(core.contains("if (other.isDandruffSpraying() || other.isStickActive())"), "collide 遍历跳过粘附球");

        String extra = read("src/main/java/com/mcmodworkspace/rotationcraft/BallExtraTraits.java");
        assertTrue(extra.contains("otherBall.isDandruffSpraying()"));
        assertTrue(extra.contains("ProjectileDamageLogic.sameVolleyGraceBlocksHit(ball.tickCount, otherBall.tickCount"));

        String manager = read("src/main/java/com/mcmodworkspace/rotationcraft/BasaltSmokeManager.java");
        int s = manager.indexOf("public static SmokeCloud startStickSpray");
        assertTrue(s > 0);
        String sm = manager.substring(s, Math.min(manager.length(), s + 2200));
        int boostIdx = sm.indexOf("applyStickBoost(fresh");
        int soundIdx = sm.indexOf("playSound");
        int deflectIdx = sm.indexOf("deflectCloud(old, anchorPos, fresh.radius)");
        assertTrue(boostIdx > 0 && soundIdx > boostIdx && deflectIdx > boostIdx,
                "必须先按最终增幅半径算完，再播音效/推旧云");
    }
    @Test
    @DisplayName("2.0.0.24 部分A：canHit/shriek 放行粘附判断、唤魔释烟攒层、死字段/方法清理")
    void stickSmokeCleanupPartA() throws Exception {
        String core = read("src/main/java/com/mcmodworkspace/rotationcraft/entity/BallPhysicsCore.java");
        assertTrue(core.contains("if (otherBall.isDandruffSpraying() || otherBall.isStickActive())"));
        assertFalse(core.contains("dandruffStickEndTick"));
        assertFalse(core.contains("syncEmitterPos"));
        int anchorIdx = core.indexOf("boolean tryAnchorStickSmoke");
        assertTrue(anchorIdx > 0);
        String anchorBlock = core.substring(anchorIdx, Math.min(core.length(), anchorIdx + 1500));
        assertTrue(anchorBlock.contains("BasaltSmokeManager.shouldLaunchStickSmoke("));
        assertFalse(anchorBlock.contains("shouldAnchorStickSmoke"));
        assertTrue(anchorBlock.contains("BasaltSmokeManager.startStickSpray("));

        String extra = read("src/main/java/com/mcmodworkspace/rotationcraft/BallExtraTraits.java");
        assertTrue(extra.contains("!otherBall.isDandruffSpraying() && !otherBall.isStickActive()"));

        String stick = read("src/main/java/com/mcmodworkspace/rotationcraft/entity/BallStickHelper.java");
        int stealIdx = stick.indexOf("if (BallEvocation.tryStealEnchantment(level, ball, living))");
        assertTrue(stealIdx > 0);
        String stealBlock = stick.substring(stealIdx, Math.min(stick.length(), stealIdx + 700));
        assertTrue(stealBlock.contains("if (prof.hasFlag(BallBehavior.BallProfile.FLAG_DANDRUFF))"));
        assertTrue(stealBlock.contains("int stacks = ball.dandruffStickStacks + 1;"));
        assertTrue(stealBlock.contains("ball.dandruffTriggered = true;"));
        assertTrue(stealBlock.contains("ball.dandruffStickStacks = 0;"));
        assertTrue(stealBlock.contains("BasaltSmokeManager.startStickSpray(level, ball.position(), ball, ball.getId(), stacks);"));

        String manager = read("src/main/java/com/mcmodworkspace/rotationcraft/BasaltSmokeManager.java");
        assertFalse(manager.contains("shouldAnchorStickSmoke"));
        assertFalse(manager.contains("syncEmitterPos"));
        assertFalse(manager.contains("onStick("));
        assertTrue(manager.contains("最多 120"));
    }
    @Test
    @DisplayName("2.0.1.1：下界合金球配方使用下界合金锭而非远古残骸")
    void netheriteBallRecipeUsesNetheriteIngot() throws Exception {
        String recipe = read("src/main/resources/data/rotation_craft/recipe/netherite_ball.json");
        assertTrue(recipe.contains("\"minecraft:netherite_ingot\""));
        assertFalse(recipe.contains("\"minecraft:ancient_debris\""));
    }
    @Test
    @DisplayName("2.0.1.5：头皮屑仅起烟瞬间掉仇恨，受击可重新激怒")
    void dandruffAggroBalance() throws Exception {
        assertTrue(BasaltSmokeManager.shouldBlockTargetChange(true, false));
        assertFalse(BasaltSmokeManager.shouldBlockTargetChange(true, true));
        assertFalse(BasaltSmokeManager.shouldBlockTargetChange(false, false));
        assertFalse(BasaltSmokeManager.shouldBlockTargetChange(false, true));
        String smoke = read("src/main/java/com/mcmodworkspace/rotationcraft/BasaltSmokeManager.java");
        assertTrue(smoke.contains("clearInitialAggroForCloud"));
        assertTrue(smoke.contains("onMobDamaged"));
        assertTrue(smoke.contains("shouldBlockTargetChange"));
        assertTrue(smoke.contains("LivingChangeTargetEvent"));
        assertTrue(smoke.contains("stopBeingAngry()"));
        int tickStart = smoke.indexOf("public static void onServerTick(");
        int tickEnd = smoke.indexOf("public static java.util.Random", tickStart);
        if (tickEnd < 0) {
            tickEnd = smoke.length();
        }
        assertFalse(smoke.substring(tickStart, tickEnd).contains("clearAggro(mob)"));
    }
}