package com.mcmodworkspace.rotationcraft;

/**
 * 六面热传导的纯逻辑实现（2.0.0.3 引入，2.0.0.4 性能优化）：
 * - 土 5 / 石 10 / 水 20 / 金属 50 / 其它非空气方块 2
 * - 空气 1 / 雨 5 / 水 20
 * - 实体导热倍率：0 件金属甲 = 5、1 件 = 10、4 件 = 25
 * - 热量只能从高到低；能量严格守恒；多步迭代单调收敛不震荡
 */
public final class BallHeatConduction {

    /** 低于此值直接归零并移除热表条目，避免大量 0.001 残热滞留 */
    public static final float MIN_LIVE_HEAT = 0.5F;
    /** 向原本 0 热的冷邻居新建条目所需的最小源热量 */
    public static final float MIN_SPREAD_SOURCE_HEAT = 2.0F;
    /** 向原本 0 热的冷邻居新建条目所需的最小温差 */
    public static final float MIN_SPREAD_DIFF = 1.0F;

    private BallHeatConduction() {
    }

    public enum Medium {
        AIR(1, false),
        RAIN(5, false),
        WATER(20, false),
        DIRT(5, true),
        STONE(10, true),
        METAL(50, true),
        OTHER_BLOCK(2, true),
        ENTITY(5, true);

        private final int multiplier;
        private final boolean conductor;

        Medium(int multiplier, boolean conductor) {
            this.multiplier = multiplier;
            this.conductor = conductor;
        }

        public int multiplier() {
            return multiplier;
        }

        public boolean conductor() {
            return conductor;
        }
    }

    /** 方块热量自适应步长（刻） */
    public static int blockStepTicks(int activeBlocks) {
        if (activeBlocks <= 256) {
            return 2;
        }
        if (activeBlocks <= 1024) {
            return 4;
        }
        return 10;
    }

    /** 玩家/实体导热倍率：0 件金属甲 = 5、1 件 = 10、4 件 = 25；手持金属物品不加倍率 */
    public static int entityConductMultiplier(int metalArmorPieces) {
        return 5 + 5 * Math.max(0, metalArmorPieces);
    }

    public static float perFaceUnit(float blockHeat, float entityHeat) {
        float base = 0.05F / 6.0F;
        float speedPart = 0.005F * Math.max(0.0F, entityHeat);
        return base + speedPart;
    }

    public static final class FaceSpec {
        public final boolean environment;
        public final int multiplier;
        public final float[] targetHeats;

        private FaceSpec(boolean environment, int multiplier, float[] targetHeats) {
            this.environment = environment;
            this.multiplier = multiplier;
            this.targetHeats = targetHeats;
        }

        public static FaceSpec environment(int multiplier) {
            return new FaceSpec(true, multiplier, new float[0]);
        }

        public static FaceSpec conduction(int multiplier, float... heats) {
            return new FaceSpec(false, multiplier, heats == null ? new float[0] : heats);
        }
    }

    public static final class StepResult {
        public final float nextHeat;
        public final float[] environmentLoss;
        public final float[][] targetFlows;
        public final float totalOut;

        StepResult(float nextHeat, float[] environmentLoss, float[][] targetFlows, float totalOut) {
            this.nextHeat = nextHeat;
            this.environmentLoss = environmentLoss;
            this.targetFlows = targetFlows;
            this.totalOut = totalOut;
        }
    }

    /** 原 4 参数重载：preserveSelfHeat = false，保持兼容 */
    public static StepResult computeSixFaceStep(float selfHeat, float perFaceUnit,
                                                boolean canNaturalDecay, FaceSpec[] faces) {
        return computeSixFaceStep(selfHeat, perFaceUnit, canNaturalDecay, false, faces);
    }

    /**
     * 5 参数重载：preserveSelfHeat=true（狱火球恒温热源）时环境散失全 0、nextHeat 保持 selfHeat，
     * 但导热面仍向严格更冷目标输出 flow = min(share, (selfHeat - t) * 0.5F)。
     */
    public static StepResult computeSixFaceStep(float selfHeat, float perFaceUnit,
                                                boolean canNaturalDecay, boolean preserveSelfHeat,
                                                FaceSpec[] faces) {
        int n = faces == null ? 0 : faces.length;
        float[] envLoss = new float[n];
        float[][] flows = new float[n][];
        if (selfHeat <= 0.0F || n == 0) {
            for (int i = 0; i < n; i++) {
                flows[i] = new float[faces[i].targetHeats.length];
            }
            float kept = Math.max(0.0F, selfHeat);
            if (!preserveSelfHeat && kept < MIN_LIVE_HEAT) {
                kept = 0.0F;
            }
            return new StepResult(kept, envLoss, flows, 0.0F);
        }
        int envFaceCount = 0;
        float rawTotal = 0.0F;
        for (int i = 0; i < n; i++) {
            FaceSpec face = faces[i];
            flows[i] = new float[face.targetHeats.length];
            float unit = perFaceUnit * face.multiplier;
            if (face.environment) {
                envFaceCount++;
                envLoss[i] = (preserveSelfHeat || !canNaturalDecay) ? 0.0F : unit;
                rawTotal += envLoss[i];
                continue;
            }
            int colder = 0;
            for (float t : face.targetHeats) {
                if (canFlow(selfHeat, t)) {
                    colder++;
                }
            }
            if (colder <= 0) {
                continue;
            }
            float share = unit / colder;
            for (int j = 0; j < face.targetHeats.length; j++) {
                float t = face.targetHeats[j];
                if (!canFlow(selfHeat, t)) {
                    continue;
                }
                float flow = Math.min(share, (selfHeat - t) * 0.5F);
                if (flow > 0.0F) {
                    flows[i][j] = flow;
                    rawTotal += flow;
                }
            }
        }
        if (preserveSelfHeat) {
            // 恒温热源：自身热量不因自然消散/导热减少，但把热量正常送给更冷目标
            return new StepResult(selfHeat, envLoss, flows, rawTotal);
        }
        float scale = (rawTotal > selfHeat && selfHeat > 0.0F) ? selfHeat / rawTotal : 1.0F;
        float totalOut = 0.0F;
        for (int i = 0; i < n; i++) {
            envLoss[i] *= scale;
            totalOut += envLoss[i];
            for (int j = 0; j < flows[i].length; j++) {
                flows[i][j] *= scale;
                totalOut += flows[i][j];
            }
        }
        // 地下封闭热团兜底冷却：6 面全为非空气导热方块且出流极小时，按基准速率缓慢向地壳散失
        float baseRate = perFaceUnit * 6.0F;
        if (envFaceCount == 0 && totalOut < baseRate * 0.25F) {
            float extra = Math.min(baseRate, Math.max(0.0F, selfHeat - totalOut));
            if (extra > 0.0F) {
                if (n > 0) {
                    envLoss[0] += extra;
                }
                totalOut += extra;
            }
        }
        float next = selfHeat - totalOut;
        float sum = sumOut(envLoss, flows);
        if (next < MIN_LIVE_HEAT) {
            if (sum > 1.0E-6F) {
                float fix = selfHeat / sum;
                for (int i = 0; i < n; i++) {
                    envLoss[i] *= fix;
                    for (int j = 0; j < flows[i].length; j++) {
                        flows[i][j] *= fix;
                    }
                }
            }
            totalOut = selfHeat;
            next = 0.0F;
        }
        return new StepResult(next, envLoss, flows, totalOut);
    }

    /**
     * 方块↔方块零分配快路径：每面最多一个方块目标。
     * envFace[i]=true 表示该面为环境（空气/雨/水），envLossOut/flowOut 由调用方预分配。
     */
    public static float computeBlockSixFaceStep(float selfHeat, float perFaceUnit,
                                                boolean preserveSelfHeat,
                                                boolean[] envFace, int[] multiplier, float[] targetHeats,
                                                float[] envLossOut, float[] flowOut) {
        for (int i = 0; i < 6; i++) {
            envLossOut[i] = 0.0F;
            flowOut[i] = 0.0F;
        }
        if (selfHeat <= 0.0F) {
            return 0.0F;
        }
        int envFaceCount = 0;
        float rawTotal = 0.0F;
        for (int i = 0; i < 6; i++) {
            int mult = Math.max(1, multiplier[i]);
            float unit = perFaceUnit * mult;
            if (envFace[i]) {
                envFaceCount++;
                if (!preserveSelfHeat) {
                    envLossOut[i] = unit;
                    rawTotal += unit;
                }
                continue;
            }
            float t = targetHeats[i];
            if (!canFlow(selfHeat, t)) {
                continue;
            }
            float flow = Math.min(unit, (selfHeat - t) * 0.5F);
            if (flow > 0.0F) {
                flowOut[i] = flow;
                rawTotal += flow;
            }
        }
        if (preserveSelfHeat) {
            return selfHeat;
        }
        float scale = (rawTotal > selfHeat && selfHeat > 0.0F) ? selfHeat / rawTotal : 1.0F;
        float totalOut = 0.0F;
        for (int i = 0; i < 6; i++) {
            envLossOut[i] *= scale;
            flowOut[i] *= scale;
            totalOut += envLossOut[i] + flowOut[i];
        }
        float baseRate = perFaceUnit * 6.0F;
        if (envFaceCount == 0 && totalOut < baseRate * 0.25F) {
            float extra = Math.min(baseRate, Math.max(0.0F, selfHeat - totalOut));
            if (extra > 0.0F) {
                envLossOut[0] += extra;
                totalOut += extra;
            }
        }
        float next = selfHeat - totalOut;
        if (next < MIN_LIVE_HEAT) {
            float sum = 0.0F;
            for (int i = 0; i < 6; i++) {
                sum += envLossOut[i] + flowOut[i];
            }
            if (sum > 1.0E-6F) {
                float fix = selfHeat / sum;
                for (int i = 0; i < 6; i++) {
                    envLossOut[i] *= fix;
                    flowOut[i] *= fix;
                }
            }
            return 0.0F;
        }
        return next;
    }

    private static float sumOut(float[] env, float[][] flows) {
        float sum = 0.0F;
        for (float v : env) {
            sum += v;
        }
        for (float[] arr : flows) {
            for (float v : arr) {
                sum += v;
            }
        }
        return sum;
    }

    /** 热量只能从高到低，且向 0 热冷邻居扩散受防雪崩门槛保护 */
    private static boolean canFlow(float source, float target) {
        if (!fromHigherToLower(source, target)) {
            return false;
        }
        if (target <= 0.0F) {
            return source >= MIN_SPREAD_SOURCE_HEAT && (source - target) >= MIN_SPREAD_DIFF;
        }
        return true;
    }

    /** 热量只能从高到低（相等或更低时不传热） */
    public static boolean fromHigherToLower(float source, float target) {
        return source > target;
    }

    /** 能量守恒校验：扣除量 = 散失量 + 目标获得量之和 */
    public static boolean isEnergyConserved(float selfHeat, StepResult result) {
        if (selfHeat <= 0.0F) {
            return result.totalOut <= 1.0E-6F;
        }
        float out = 0.0F;
        for (float v : result.environmentLoss) {
            out += v;
        }
        for (float[] arr : result.targetFlows) {
            for (float v : arr) {
                out += v;
            }
        }
        float expectedOut = Math.max(0.0F, selfHeat - result.nextHeat);
        return Math.abs(out - result.totalOut) < 1.0E-4F
                && Math.abs(result.totalOut - expectedOut) < 1.0E-4F;
    }
}
