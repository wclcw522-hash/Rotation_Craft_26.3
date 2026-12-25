package com.mcmodworkspace.rotationcraft;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** 2.0.0.3 六面热传导纯逻辑测试 */
class HeatConductionTest {

    private static final float UNIT = 0.2F / 6.0F;

    private static BallHeatConduction.FaceSpec[] airFaces() {
        BallHeatConduction.FaceSpec[] faces = new BallHeatConduction.FaceSpec[6];
        for (int i = 0; i < 6; i++) {
            faces[i] = BallHeatConduction.FaceSpec.environment(BallHeatConduction.Medium.AIR.multiplier());
        }
        return faces;
    }

    @Test
    @DisplayName("6 面全空气总速率精确等于基准 0.2/刻")
    void sixAirFaces() {
        BallHeatConduction.StepResult r = BallHeatConduction.computeSixFaceStep(
                10.0F, UNIT, true, airFaces());
        for (float loss : r.environmentLoss) {
            assertEquals(UNIT, loss, 1.0E-6F);
        }
        assertEquals(0.2F, r.totalOut, 1.0E-5F);
        assertEquals(9.8F, r.nextHeat, 1.0E-5F);
        assertTrue(BallHeatConduction.isEnergyConserved(10.0F, r));
    }

    @Test
    @DisplayName("顶面露天淋雨替换空气 1 → 5")
    void rainTopFace() {
        BallHeatConduction.FaceSpec[] faces = airFaces();
        faces[0] = BallHeatConduction.FaceSpec.environment(BallHeatConduction.Medium.RAIN.multiplier());
        BallHeatConduction.StepResult r = BallHeatConduction.computeSixFaceStep(
                10.0F, UNIT, true, faces);
        assertEquals(UNIT * 5.0F, r.environmentLoss[0], 1.0E-6F);
        assertEquals(UNIT, r.environmentLoss[1], 1.0E-6F);
        assertEquals(0.2F * 10.0F / 6.0F, r.totalOut, 1.0E-5F);
    }

    @Test
    @DisplayName("介质倍率：土5/石10/水20/金属50/其它2 与实体导热 5/10/25")
    void mediumMultipliers() {
        assertEquals(5, BallHeatConduction.Medium.DIRT.multiplier());
        assertEquals(10, BallHeatConduction.Medium.STONE.multiplier());
        assertEquals(20, BallHeatConduction.Medium.WATER.multiplier());
        assertEquals(50, BallHeatConduction.Medium.METAL.multiplier());
        assertEquals(2, BallHeatConduction.Medium.OTHER_BLOCK.multiplier());
        assertEquals(5, BallHeatConduction.Medium.ENTITY.multiplier());

        assertEquals(5, BallHeatConduction.entityConductMultiplier(0));
        assertEquals(10, BallHeatConduction.entityConductMultiplier(1));
        assertEquals(25, BallHeatConduction.entityConductMultiplier(4));
        assertFalse(BallHeatConduction.Medium.AIR.conductor());
        assertFalse(BallHeatConduction.Medium.RAIN.conductor());
        assertFalse(BallHeatConduction.Medium.WATER.conductor());
        assertTrue(BallHeatConduction.Medium.METAL.conductor());

        for (BallHeatConduction.Medium m : new BallHeatConduction.Medium[]{
                BallHeatConduction.Medium.DIRT, BallHeatConduction.Medium.STONE,
                BallHeatConduction.Medium.WATER, BallHeatConduction.Medium.METAL,
                BallHeatConduction.Medium.OTHER_BLOCK}) {
            BallHeatConduction.FaceSpec[] faces = airFaces();
            faces[0] = BallHeatConduction.FaceSpec.environment(m.multiplier());
            BallHeatConduction.StepResult r = BallHeatConduction.computeSixFaceStep(
                    10.0F, UNIT, true, faces);
            assertEquals(UNIT * m.multiplier(), r.environmentLoss[0], 1.0E-6F, m.name());
        }
    }

    @Test
    @DisplayName("热量只能从高到低（等于/高于不传热），且能量严格守恒")
    void onlyHighToLow() {
        assertFalse(BallHeatConduction.fromHigherToLower(10.0F, 10.0F));
        assertFalse(BallHeatConduction.fromHigherToLower(10.0F, 11.0F));
        assertTrue(BallHeatConduction.fromHigherToLower(10.0F, 9.0F));

        BallHeatConduction.FaceSpec[] faces = airFaces();
        faces[0] = BallHeatConduction.FaceSpec.conduction(
                BallHeatConduction.Medium.METAL.multiplier(), 10.0F);
        faces[1] = BallHeatConduction.FaceSpec.conduction(
                BallHeatConduction.Medium.STONE.multiplier(), 12.0F);
        faces[2] = BallHeatConduction.FaceSpec.conduction(
                BallHeatConduction.Medium.ENTITY.multiplier(), 0.0F);
        BallHeatConduction.StepResult r = BallHeatConduction.computeSixFaceStep(
                10.0F, UNIT, true, faces);
        assertEquals(0.0F, r.targetFlows[0][0], 1.0E-6F, "等温不传热");
        assertEquals(0.0F, r.targetFlows[1][0], 1.0E-6F, "更热目标不传热");
        assertTrue(r.targetFlows[2][0] > 0.0F, "更冷目标应得热");
        assertTrue(BallHeatConduction.isEnergyConserved(10.0F, r));
        assertEquals(10.0F - r.totalOut, r.nextHeat, 1.0E-4F);
    }

    @Test
    @DisplayName("热量扣除上限缩放与多步迭代单调收敛不震荡")
    void conservationAndConvergence() {
        // 多目标总需求 > 自身热量时按比例缩放，nextHeat = 0 且守恒
        BallHeatConduction.FaceSpec[] heavy = new BallHeatConduction.FaceSpec[6];
        for (int i = 0; i < 6; i++) {
            heavy[i] = BallHeatConduction.FaceSpec.conduction(
                    BallHeatConduction.Medium.METAL.multiplier(), 0.0F, 0.0F, 0.0F);
        }
        BallHeatConduction.StepResult r0 = BallHeatConduction.computeSixFaceStep(0.05F, UNIT, true, heavy);
        assertEquals(0.0F, r0.nextHeat, 1.0E-5F);
        assertTrue(BallHeatConduction.isEnergyConserved(0.05F, r0));

        // 单一源 -> 固定更冷目标（模拟对方的得热在下一轮读回）：多步单调收敛为 0
        float source = 20.0F;
        float target = 0.0F;
        float prevSource = source;
        float prevTarget = target;
        for (int i = 0; i < 400; i++) {
            BallHeatConduction.FaceSpec[] faces = airFaces();
            faces[0] = BallHeatConduction.FaceSpec.conduction(
                    BallHeatConduction.Medium.METAL.multiplier(), target);
            float totalBefore = source + target;
            BallHeatConduction.StepResult s = BallHeatConduction.computeSixFaceStep(
                    source, UNIT, false, faces);
            float flow = s.targetFlows[0][0];
            source = s.nextHeat;
            target += flow;
            assertEquals(totalBefore, source + target, 1.0E-4F, "能量守恒");
            if (i > 5) {
                assertTrue(source <= prevSource && target >= prevTarget, "单调收敛");
            }
            prevSource = source;
            prevTarget = target;
            if (Math.abs(source - target) < 0.01F) {
                break;
            }
        }
        assertEquals(source, target, 0.05F);
        assertFalse(source > target + 0.1F);
    }

    @Test
    @DisplayName("带【狱火】球 canNaturalDecay=false：空气/水/雨面 0 散失，但更冷石头/金属/实体照常导热")
    void hellfireConduction() {
        BallHeatConduction.FaceSpec[] env = new BallHeatConduction.FaceSpec[6];
        env[0] = BallHeatConduction.FaceSpec.environment(BallHeatConduction.Medium.AIR.multiplier());
        env[1] = BallHeatConduction.FaceSpec.environment(BallHeatConduction.Medium.RAIN.multiplier());
        env[2] = BallHeatConduction.FaceSpec.environment(BallHeatConduction.Medium.WATER.multiplier());
        env[3] = BallHeatConduction.FaceSpec.environment(BallHeatConduction.Medium.AIR.multiplier());
        env[4] = BallHeatConduction.FaceSpec.environment(BallHeatConduction.Medium.AIR.multiplier());
        env[5] = BallHeatConduction.FaceSpec.environment(BallHeatConduction.Medium.AIR.multiplier());
        BallHeatConduction.StepResult r = BallHeatConduction.computeSixFaceStep(
                20.0F, UNIT, false, env);
        assertEquals(0.0F, r.totalOut, 1.0E-6F);
        assertEquals(20.0F, r.nextHeat, 1.0E-6F);

        BallHeatConduction.FaceSpec[] conduct = env.clone();
        conduct[0] = BallHeatConduction.FaceSpec.conduction(
                BallHeatConduction.Medium.STONE.multiplier(), 0.0F);
        conduct[1] = BallHeatConduction.FaceSpec.conduction(
                BallHeatConduction.Medium.METAL.multiplier(), 0.0F);
        conduct[2] = BallHeatConduction.FaceSpec.conduction(
                BallHeatConduction.entityConductMultiplier(0), 0.0F);
        BallHeatConduction.StepResult c = BallHeatConduction.computeSixFaceStep(
                20.0F, UNIT, false, conduct);
        assertTrue(c.targetFlows[0][0] > 0.0F, "更冷石头应得热");
        assertTrue(c.targetFlows[1][0] > 0.0F, "更冷金属应得热");
        assertTrue(c.targetFlows[2][0] > 0.0F, "更冷实体应得热");
        assertTrue(c.totalOut > 0.0F);
        assertTrue(BallHeatConduction.isEnergyConserved(20.0F, c));
        // 目标与源等温时停止
        BallHeatConduction.FaceSpec[] equal = new BallHeatConduction.FaceSpec[6];
        for (int i = 0; i < 6; i++) {
            equal[i] = BallHeatConduction.FaceSpec.conduction(
                    BallHeatConduction.Medium.METAL.multiplier(), 20.0F);
        }
        BallHeatConduction.StepResult eq = BallHeatConduction.computeSixFaceStep(
                20.0F, UNIT, false, equal);
        // 2.0.0.4：6 面同温导热方块触发地下封闭热团兜底冷却
        assertTrue(eq.totalOut > 0.0F);
        assertTrue(eq.nextHeat < 20.0F);
    }

    @Test
    @DisplayName("0 热量不开启散热/传热")
    void zeroHeatInactive() {
        BallHeatConduction.FaceSpec[] faces = airFaces();
        faces[0] = BallHeatConduction.FaceSpec.conduction(
                BallHeatConduction.Medium.METAL.multiplier(), 0.0F);
        BallHeatConduction.StepResult r = BallHeatConduction.computeSixFaceStep(
                0.0F, UNIT, true, faces);
        assertEquals(0.0F, r.nextHeat, 1.0E-6F);
        assertEquals(0.0F, r.totalOut, 1.0E-6F);
        assertEquals(0.0F, r.targetFlows[0][0], 1.0E-6F);
        for (float loss : r.environmentLoss) {
            assertEquals(0.0F, loss, 1.0E-6F);
        }
    }
    @Test
    @DisplayName("2.0.0.4：dt=1/2/4/10 步长每秒散热速率一致、能量守恒、单调收敛")
    void adaptiveDtSameRatePerSecond() {
        BallHeatConduction.FaceSpec[] air = airFaces();
        for (int dt : new int[]{1, 2, 4, 10}) {
            float heat = 100.0F;
            int steps = 20 / dt;
            for (int s = 0; s < steps; s++) {
                float before = heat;
                BallHeatConduction.StepResult r = BallHeatConduction.computeSixFaceStep(
                        heat, (0.2F / 6.0F) * dt, true, air);
                // 6 面空气每秒总散失 4.0（0.2 × 20 刻）
                assertTrue(r.totalOut > 0.0F);
                heat = r.nextHeat;
                assertEquals(before - r.totalOut, heat, 1.0E-3F, "dt=" + dt);
            }
            assertEquals(96.0F, heat, 1.0E-3F, "dt=" + dt + " 每秒散热应一致");
        }

        // 多步迭代单调收敛：源 100 与固定 0 目标（金属面），每步放大 dt 但每秒口径一致
        float heat = 100.0F;
        float prev = heat;
        for (int s = 0; s < 200; s++) {
            BallHeatConduction.FaceSpec[] faces = airFaces();
            faces[0] = BallHeatConduction.FaceSpec.conduction(
                    BallHeatConduction.Medium.METAL.multiplier(), 0.0F);
            BallHeatConduction.StepResult r = BallHeatConduction.computeSixFaceStep(
                    heat, (0.2F / 6.0F) * 4.0F, true, faces);
            heat = r.nextHeat;
            assertTrue(heat <= prev, "单调不增");
            assertTrue(heat >= 0.0F);
            prev = heat;
        }
    }

    @Test
    @DisplayName("2.0.0.4：MIN_LIVE_HEAT/MIN_SPREAD 常量与防雪崩门槛")
    void antiAvalancheThresholds() {
        assertEquals(0.5F, BallHeatConduction.MIN_LIVE_HEAT, 1.0E-6F);
        assertEquals(2.0F, BallHeatConduction.MIN_SPREAD_SOURCE_HEAT, 1.0E-6F);
        assertEquals(1.0F, BallHeatConduction.MIN_SPREAD_DIFF, 1.0E-6F);

        // 源热量 < 2.0 向 0 热邻居不扩散
        BallHeatConduction.FaceSpec[] low = airFaces();
        low[0] = BallHeatConduction.FaceSpec.conduction(
                BallHeatConduction.Medium.METAL.multiplier(), 0.0F);
        BallHeatConduction.StepResult lowR = BallHeatConduction.computeSixFaceStep(1.5F, UNIT, false, low);
        assertEquals(0.0F, lowR.targetFlows[0][0], 1.0E-6F);

        // 源 >= 2 且温差 >= 1 允许向 0 热邻居扩散
        BallHeatConduction.StepResult okR = BallHeatConduction.computeSixFaceStep(2.0F, UNIT, false, low);
        assertTrue(okR.targetFlows[0][0] > 0.0F);

        // 已有热条目之间（目标 >0）正常平衡，不受门槛限制
        BallHeatConduction.FaceSpec[] warm = airFaces();
        warm[0] = BallHeatConduction.FaceSpec.conduction(
                BallHeatConduction.Medium.METAL.multiplier(), 0.4F);
        BallHeatConduction.StepResult warmR = BallHeatConduction.computeSixFaceStep(1.0F, UNIT, false, warm);
        assertTrue(warmR.targetFlows[0][0] > 0.0F);

        // 低于 MIN_LIVE_HEAT 直接归零，且能量守恒（尾差按比例吸收）
        BallHeatConduction.FaceSpec[] allAir = airFaces();
        BallHeatConduction.StepResult tiny = BallHeatConduction.computeSixFaceStep(0.6F, UNIT, true, allAir);
        assertEquals(0.0F, tiny.nextHeat, 1.0E-6F);
        assertTrue(BallHeatConduction.isEnergyConserved(0.6F, tiny));
        assertEquals(0.0F, BallHeatConduction.computeSixFaceStep(0.49F, UNIT, true, new BallHeatConduction.FaceSpec[0]).nextHeat, 1.0E-6F);
    }

    @Test
    @DisplayName("2.0.0.4：地下封闭 6 面同温石头有兜底冷却，不会永久滞留")
    void undergroundClosedCooling() {
        BallHeatConduction.FaceSpec[] closed = new BallHeatConduction.FaceSpec[6];
        for (int i = 0; i < 6; i++) {
            closed[i] = BallHeatConduction.FaceSpec.conduction(
                    BallHeatConduction.Medium.STONE.multiplier(), 20.0F);
        }
        BallHeatConduction.StepResult first = BallHeatConduction.computeSixFaceStep(20.0F, UNIT, true, closed);
        assertEquals(0.0F, first.targetFlows[0][0], 1.0E-6F);
        assertTrue(first.nextHeat < 20.0F, "封闭同温石头应按地壳基准缓慢散失");
        assertTrue(BallHeatConduction.isEnergyConserved(20.0F, first));

        float heat = 20.0F;
        float prev = heat;
        for (int i = 0; i < 500; i++) {
            BallHeatConduction.StepResult r = BallHeatConduction.computeSixFaceStep(heat, UNIT, true, closed);
            heat = r.nextHeat;
            assertTrue(heat <= prev + 1.0E-6F);
            prev = heat;
            if (heat <= 0.0F) {
                break;
            }
        }
        assertEquals(0.0F, heat, 1.0E-6F, "封闭热团必须冷却归零");
    }

    @Test
    @DisplayName("2.0.0.4：blockStepTicks 分档 0/256→2，257/1024→4，1025→10")
    void blockStepTicksBuckets() {
        assertEquals(2, BallHeatConduction.blockStepTicks(0));
        assertEquals(2, BallHeatConduction.blockStepTicks(256));
        assertEquals(4, BallHeatConduction.blockStepTicks(257));
        assertEquals(4, BallHeatConduction.blockStepTicks(1024));
        assertEquals(10, BallHeatConduction.blockStepTicks(1025));
        assertEquals(10, BallHeatConduction.blockStepTicks(99999));
    }

    @Test
    @DisplayName("2.0.0.4：preserveSelfHeat 狱火球恒温 50.0F，冷目标单调收敛不反超")
    void preserveSelfHeatHellfire() {
        BallHeatConduction.FaceSpec[] faces = airFaces();
        faces[0] = BallHeatConduction.FaceSpec.conduction(
                BallHeatConduction.Medium.STONE.multiplier(), 0.0F);
        faces[1] = BallHeatConduction.FaceSpec.conduction(
                BallHeatConduction.Medium.ENTITY.multiplier(), 0.0F);
        float targetA = 0.0F;
        float targetB = 0.0F;
        float self = 50.0F;
        for (int i = 0; i < 4000; i++) {
            faces[0] = BallHeatConduction.FaceSpec.conduction(
                    BallHeatConduction.Medium.STONE.multiplier(), targetA);
            faces[1] = BallHeatConduction.FaceSpec.conduction(
                    BallHeatConduction.Medium.ENTITY.multiplier(), targetB);
            BallHeatConduction.StepResult r = BallHeatConduction.computeSixFaceStep(
                    self, UNIT, true, true, faces);
            assertEquals(50.0F, r.nextHeat, 1.0E-6F);
            for (float loss : r.environmentLoss) {
                assertEquals(0.0F, loss, 1.0E-6F);
            }
            float prevA = targetA;
            float prevB = targetB;
            targetA += r.targetFlows[0][0];
            targetB += r.targetFlows[1][0];
            assertTrue(targetA >= prevA && targetB >= prevB, "目标单调上升");
            assertTrue(targetA <= 50.0F + 1.0E-4F && targetB <= 50.0F + 1.0E-4F, "绝不反超 50");
            self = r.nextHeat;
        }
        assertTrue(targetA > 49.0F, "石头应趋近 50");
        assertTrue(targetB > 49.0F, "实体应趋近 50");
        assertEquals(50.0F, self, 1.0E-6F);
    }

    @Test
    @DisplayName("2.0.0.4：狱火球扔出初始热量 = X（组合球【狱火X】同理）")
    void hellfireInitialHeat() {
        assertEquals(50.0F, com.mcmodworkspace.rotationcraft.entity.BallHeatHelper
                .hellfireInitialHeat(true, 50, 0.0F), 1.0E-6F);
        assertEquals(50.0F, com.mcmodworkspace.rotationcraft.entity.BallHeatHelper
                .hellfireInitialHeat(true, 50, 30.0F), 1.0E-6F);
        assertEquals(75.0F, com.mcmodworkspace.rotationcraft.entity.BallHeatHelper
                .hellfireInitialHeat(true, 75, 0.0F), 1.0E-6F);
        assertEquals(12.0F, com.mcmodworkspace.rotationcraft.entity.BallHeatHelper
                .hellfireInitialHeat(false, 50, 12.0F), 1.0E-6F);
    }
    @Test
    @DisplayName("2.0.0.5：狱火球上限锁 50、组合球【狱火25】锁 25、普通球上限 200、负值归零")
    void ballHeatCapLock() {
        // 完整狱火球【狱火50】上限精确锁 50
        assertEquals(50.0F, com.mcmodworkspace.rotationcraft.entity.BallHeatHelper
                .ballMaxHeat(true, 50, 200.0F), 1.0E-6F);
        assertEquals(50.0F, com.mcmodworkspace.rotationcraft.entity.BallHeatHelper
                .clampBallHeat(120.0F, true, 50, 200.0F), 1.0E-6F);
        assertEquals(50.0F, com.mcmodworkspace.rotationcraft.entity.BallHeatHelper
                .clampBallHeat(50.0F + 999.0F, true, 50, 200.0F), 1.0E-6F);
        // 叠加任意正热量均不超过 50
        float heat = 0.0F;
        for (int i = 0; i < 100; i++) {
            heat = com.mcmodworkspace.rotationcraft.entity.BallHeatHelper
                    .clampBallHeat(heat + 3.0F, true, 50, 200.0F);
            assertTrue(heat <= 50.0F);
        }
        assertEquals(50.0F, heat, 1.0E-6F);

        // 组合球【狱火25】上限锁 25
        assertEquals(25.0F, com.mcmodworkspace.rotationcraft.entity.BallHeatHelper
                .ballMaxHeat(true, 25, 200.0F), 1.0E-6F);
        assertEquals(25.0F, com.mcmodworkspace.rotationcraft.entity.BallHeatHelper
                .clampBallHeat(200.0F, true, 25, 200.0F), 1.0E-6F);

        // 普通球上限 = entityMaxHeat（默认 200）
        assertEquals(200.0F, com.mcmodworkspace.rotationcraft.entity.BallHeatHelper
                .ballMaxHeat(false, 0, 200.0F), 1.0E-6F);
        assertEquals(200.0F, com.mcmodworkspace.rotationcraft.entity.BallHeatHelper
                .clampBallHeat(999.0F, false, 0, 200.0F), 1.0E-6F);
        assertEquals(0.0F, com.mcmodworkspace.rotationcraft.entity.BallHeatHelper
                .ballMaxHeat(false, 0, -10.0F), 1.0E-6F);

        // 负值钳制回 0
        assertEquals(0.0F, com.mcmodworkspace.rotationcraft.entity.BallHeatHelper
                .clampBallHeat(-5.0F, true, 50, 200.0F), 1.0E-6F);
        assertEquals(0.0F, com.mcmodworkspace.rotationcraft.entity.BallHeatHelper
                .clampBallHeat(-5.0F, false, 0, 200.0F), 1.0E-6F);
    }
    @Test
    @DisplayName("2.0.0.6：融化阈值单独放行（冰球500可累积到500、普通球仍200、狱火优先锁50）")
    void meltThresholdAllow() {
        var helper = com.mcmodworkspace.rotationcraft.entity.BallHeatHelper.class;
        // 冰球：hasHellfire=false, meltThreshold=500, entityMax=200 → 上限 500
        assertEquals(500.0F, com.mcmodworkspace.rotationcraft.entity.BallHeatHelper
                .ballMaxHeat(false, 0, 500, 200.0F), 1.0E-6F);
        float heat = 0.0F;
        for (int i = 0; i < 250; i++) {
            heat = com.mcmodworkspace.rotationcraft.entity.BallHeatHelper
                    .clampBallHeat(heat + 2.0F, false, 0, 500, 200.0F);
        }
        assertEquals(500.0F, heat, 1.0E-6F);
        assertEquals(500.0F, com.mcmodworkspace.rotationcraft.entity.BallHeatHelper
                .clampBallHeat(999.0F, false, 0, 500, 200.0F), 1.0E-6F);

        // 普通球：meltThreshold=0 → 上限仍锁死 200
        assertEquals(200.0F, com.mcmodworkspace.rotationcraft.entity.BallHeatHelper
                .ballMaxHeat(false, 0, 0, 200.0F), 1.0E-6F);
        assertEquals(200.0F, com.mcmodworkspace.rotationcraft.entity.BallHeatHelper
                .clampBallHeat(999.0F, false, 0, 0, 200.0F), 1.0E-6F);

        // 狱火+冰球组合球：优先锁死 50
        assertEquals(50.0F, com.mcmodworkspace.rotationcraft.entity.BallHeatHelper
                .ballMaxHeat(true, 50, 500, 200.0F), 1.0E-6F);
        assertEquals(50.0F, com.mcmodworkspace.rotationcraft.entity.BallHeatHelper
                .clampBallHeat(999.0F, true, 50, 500, 200.0F), 1.0E-6F);

        // 负值钳制
        assertEquals(0.0F, com.mcmodworkspace.rotationcraft.entity.BallHeatHelper
                .clampBallHeat(-3.0F, false, 0, 500, 200.0F), 1.0E-6F);

        // 兼容重载仍为 meltThreshold=0 口径
        assertEquals(200.0F, com.mcmodworkspace.rotationcraft.entity.BallHeatHelper
                .ballMaxHeat(false, 0, 200.0F), 1.0E-6F);
        assertEquals(50.0F, com.mcmodworkspace.rotationcraft.entity.BallHeatHelper
                .ballMaxHeat(true, 50, 200.0F), 1.0E-6F);

        // Core.maxHeat 必须传入 meltThreshold
        try {
            String core = java.nio.file.Files.readString(java.nio.file.Path.of(
                    "src/main/java/com/mcmodworkspace/rotationcraft/entity/BallPhysicsCore.java"),
                    java.nio.charset.StandardCharsets.UTF_8);
            assertTrue(core.contains("p.hellfireThreshold(), p.meltThreshold(), Config.heatLivingMax()"));
            String handler = java.nio.file.Files.readString(java.nio.file.Path.of(
                    "src/main/java/com/mcmodworkspace/rotationcraft/BallHeatHandler.java"),
                    java.nio.charset.StandardCharsets.UTF_8);
            assertTrue(handler.contains("isSolidRender()"));
            assertTrue(handler.contains("emitScheduledBlockParticles"));
            assertFalse(handler.contains("i += stride"));
        } catch (Exception e) {
            throw new AssertionError(e);
        }
    }
}