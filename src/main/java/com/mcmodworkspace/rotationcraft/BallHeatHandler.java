package com.mcmodworkspace.rotationcraft;

import com.mcmodworkspace.rotationcraft.entity.BallHeatHelper;
import com.mcmodworkspace.rotationcraft.entity.BallPhysicsCore;

import it.unimi.dsi.fastutil.longs.Long2FloatOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 2.0.0.3 热量系统；2.0.0.4 性能优化：
 * - 方块↔方块导热带零实体查询、零装箱 delta、预分配原始数组、自适应步长
 * - 方块↔实体传热与烫脚反转到实体侧（区块热索引 O(1) 判定）
 * - 实体/球固定 4 刻步长；方块粒子可见性剔除 + 32 包硬上限
 */
@EventBusSubscriber(modid = RotationCraft.MOD_ID)
public final class BallHeatHandler {

    private BallHeatHandler() {
    }

    private static final int IGNITE_TICKS = 20;
    public static final float SCALDING_HEAT = 50.0F;
    public static final float COMMON_BLOCK_MAX_HEAT = 200.0F;
    public static final float MAX_LIVING_HEAT = 200.0F;
    private static final int MOLTEN_REFRESH_INTERVAL = 20;
    private static final double SHELL = 0.05D;
    private static final int MAX_BLOCK_PARTICLES_PER_BURST = 48;
    private static final Direction[] FACE_DIRS = Direction.values();

    // 服务端单线程复用，避免热路径分配
    private static final BlockPos.MutableBlockPos CUR_POS = new BlockPos.MutableBlockPos();
    private static final BlockPos.MutableBlockPos NEIGHBOR_POS = new BlockPos.MutableBlockPos();
    private static final BlockPos.MutableBlockPos ABOVE_POS = new BlockPos.MutableBlockPos();

    private static AABB faceShell(AABB bb, Direction dir) {
        return switch (dir) {
            case DOWN -> new AABB(bb.minX, bb.minY - SHELL, bb.minZ, bb.maxX, bb.minY, bb.maxZ);
            case UP -> new AABB(bb.minX, bb.maxY, bb.minZ, bb.maxX, bb.maxY + SHELL, bb.maxZ);
            case NORTH -> new AABB(bb.minX, bb.minY, bb.minZ - SHELL, bb.maxX, bb.maxY, bb.minZ);
            case SOUTH -> new AABB(bb.minX, bb.minY, bb.maxZ, bb.maxX, bb.maxY, bb.maxZ + SHELL);
            case WEST -> new AABB(bb.minX - SHELL, bb.minY, bb.minZ, bb.minX, bb.maxY, bb.maxZ);
            case EAST -> new AABB(bb.maxX, bb.minY, bb.minZ, bb.maxX + SHELL, bb.maxY, bb.maxZ);
        };
    }

    private static BlockPos probeBlockPos(AABB bb, Direction dir, BlockPos.MutableBlockPos out) {
        double cx = (bb.minX + bb.maxX) * 0.5D;
        double cy = (bb.minY + bb.maxY) * 0.5D;
        double cz = (bb.minZ + bb.maxZ) * 0.5D;
        double x;
        double y;
        double z;
        switch (dir) {
            case DOWN -> { x = cx; y = bb.minY - SHELL; z = cz; }
            case UP -> { x = cx; y = bb.maxY + SHELL; z = cz; }
            case NORTH -> { x = cx; y = cy; z = bb.minZ - SHELL; }
            case SOUTH -> { x = cx; y = cy; z = bb.maxZ + SHELL; }
            case WEST -> { x = bb.minX - SHELL; y = cy; z = cz; }
            default -> { x = bb.maxX + SHELL; y = cy; z = cz; }
        }
        out.set((int) Math.floor(x), (int) Math.floor(y), (int) Math.floor(z));
        return out;
    }

    private static float targetHeatOf(Entity e) {
        if (e instanceof BallPhysicsCore ball) {
            return ball.getHeatValue();
        }
        return e.getData(ModAttachments.PROSPECTING_HEAT.get());
    }

    private static boolean graceElapsed(long lastHeatedTick, long gameTime) {
        return gameTime - lastHeatedTick > Config.heatDecayDelayTicks();
    }

    /**
     * 方块→更冷实体导热（实体侧薄壳 6 面，复用 MutableBlockPos）。
     * 返回更新后的实体热量。
     */
    private static float conductBlocksToEntity(ServerLevel level, ProspectingHeatData data, Entity entity,
                                               float entityHeat, boolean ball, float dt, float perTickBase) {
        AABB bb = entity.getBoundingBox();
        long gameTime = level.getGameTime();
        int metalArmor = 0;
        if (entity instanceof LivingEntity living) {
            metalArmor = BallProspecting.countMetalArmorOnly(living);
        }
        float entityMult = ball ? 5.0F : (entity instanceof LivingEntity
                ? BallHeatConduction.entityConductMultiplier(metalArmor) : 5.0F);
        float cur = entityHeat;
        boolean changedBlocks = false;
        for (Direction dir : FACE_DIRS) {
            BlockPos probe = probeBlockPos(bb, dir, NEIGHBOR_POS);
            if (!level.isLoaded(probe) || !data.contains(probe)) {
                continue;
            }
            if (!graceElapsed(data.lastHeatedTickAt(probe), gameTime)) {
                continue;
            }
            float blockHeat = data.getHeat(probe);
            if (blockHeat <= cur) {
                continue;
            }
            if (cur <= 0.0F && (blockHeat < BallHeatConduction.MIN_SPREAD_SOURCE_HEAT
                    || (blockHeat - cur) < BallHeatConduction.MIN_SPREAD_DIFF)) {
                continue;
            }
            float flow = Math.min(Math.min((perTickBase / 6.0F) * dt * entityMult,
                    (blockHeat - cur) * 0.5F), blockHeat);
            if (flow <= 0.0F) {
                continue;
            }
            data.applyConductedDeltaRaw(probe.asLong(), -flow, gameTime);
            changedBlocks = true;
            if (ball) {
                BallPhysicsCore b = (BallPhysicsCore) entity;
                b.addConductedHeat(flow);
                BallHeatHelper.checkExternalHeatThresholds(b, level);
            } else {
                cur = Math.min(Config.heatLivingMax(), cur + flow);
                entity.setData(ModAttachments.PROSPECTING_HEAT.get(), cur);
            }
            if (ball) {
                cur = ((BallPhysicsCore) entity).getHeat();
            }
        }
        if (changedBlocks) {
            data.markDirty();
        }
        return cur;
    }

    /**
     * 实体→更冷方块/实体导热（单次 getEntities 合并邻居查询，按中心相对位置归面）。
     */
    private static BallHeatConduction.StepResult conductFaces(ServerLevel level, Entity self, AABB bb,
            float selfHeat, float perFaceUnit, boolean canNaturalDecay, boolean preserveSelfHeat,
            Map<Long, Float> blockDeltas, Map<Entity, Float> entityDeltas) {
        ProspectingHeatData data = ProspectingHeatData.get(level);
        BallHeatConduction.FaceSpec[] specs = new BallHeatConduction.FaceSpec[6];
        List<List<Object>> faceTargets = new ArrayList<>(6);
        // 合并实体紧贴查询：只调用 1 次 getEntities(self, bb.inflate(SHELL), ...)
        List<Entity> neighbors = level.getEntities(self, bb.inflate(SHELL), candidate -> candidate != null
                && candidate != self && candidate.isAlive() && !candidate.isRemoved());
        List<List<Entity>> faceEntities = new ArrayList<>(6);
        List<List<Float>> faceEntityHeat = new ArrayList<>(6);
        for (int i = 0; i < 6; i++) {
            faceEntities.add(new ArrayList<>());
            faceEntityHeat.add(new ArrayList<>());
        }
        double scx = (bb.minX + bb.maxX) * 0.5D;
        double scy = (bb.minY + bb.maxY) * 0.5D;
        double scz = (bb.minZ + bb.maxZ) * 0.5D;
        for (Entity e : neighbors) {
            AABB eb = e.getBoundingBox();
            double dx = (eb.minX + eb.maxX) * 0.5D - scx;
            double dy = (eb.minY + eb.maxY) * 0.5D - scy;
            double dz = (eb.minZ + eb.maxZ) * 0.5D - scz;
            double ax = Math.abs(dx);
            double ay = Math.abs(dy);
            double az = Math.abs(dz);
            Direction dir;
            if (ay >= ax && ay >= az) {
                dir = dy >= 0.0D ? Direction.UP : Direction.DOWN;
            } else if (ax >= az) {
                dir = dx >= 0.0D ? Direction.EAST : Direction.WEST;
            } else {
                dir = dz >= 0.0D ? Direction.SOUTH : Direction.NORTH;
            }
            int fi = dir.get3DDataValue();
            faceEntities.get(fi).add(e);
            faceEntityHeat.get(fi).add(targetHeatOf(e));
        }
        int fi = 0;
        for (Direction dir : FACE_DIRS) {
            List<Object> targets = new ArrayList<>();
            List<Float> heats = new ArrayList<>();
            int mult = 0;
            int envMult = 0;
            BlockPos probe = probeBlockPos(bb, dir, NEIGHBOR_POS);
            if (level.isLoaded(probe)) {
                BlockState state = level.getBlockState(probe);
                BallHeatConduction.Medium medium = BallProspecting.heatMediumOf(level, probe, state, dir);
                if (medium.conductor()) {
                    targets.add(probe.immutable());
                    heats.add(data.getHeat(probe));
                    mult = Math.max(mult, medium.multiplier());
                } else {
                    envMult = medium.multiplier();
                }
            }
            List<Entity> fe = faceEntities.get(fi);
            List<Float> fh = faceEntityHeat.get(fi);
            for (int j = 0; j < fe.size(); j++) {
                Entity e = fe.get(j);
                targets.add(e);
                heats.add(fh.get(j));
                int em = e instanceof LivingEntity living
                        ? BallHeatConduction.entityConductMultiplier(BallProspecting.countMetalArmorOnly(living))
                        : 5;
                mult = Math.max(mult, em);
            }
            if (targets.isEmpty()) {
                specs[fi] = BallHeatConduction.FaceSpec.environment(envMult);
            } else {
                float[] arr = new float[heats.size()];
                for (int i = 0; i < arr.length; i++) {
                    arr[i] = heats.get(i);
                }
                specs[fi] = BallHeatConduction.FaceSpec.conduction(Math.max(1, mult), arr);
            }
            faceTargets.add(targets);
            fi++;
        }
        BallHeatConduction.StepResult res = BallHeatConduction.computeSixFaceStep(
                selfHeat, perFaceUnit, canNaturalDecay, preserveSelfHeat, specs);
        for (int i = 0; i < 6; i++) {
            List<Object> ft = faceTargets.get(i);
            for (int j = 0; j < ft.size(); j++) {
                float flow = res.targetFlows[i][j];
                if (flow <= 0.0F) {
                    continue;
                }
                Object target = ft.get(j);
                if (target instanceof BlockPos bp) {
                    blockDeltas.merge(bp.asLong(), flow, Float::sum);
                } else if (target instanceof Entity e) {
                    entityDeltas.merge(e, flow, Float::sum);
                }
            }
        }
        return res;
    }

    private static void applyBlockDeltas(ServerLevel level, ProspectingHeatData data,
            Map<Long, Float> blockDeltas, long gameTime) {
        if (blockDeltas.isEmpty()) {
            return;
        }
        boolean changed = false;
        for (Map.Entry<Long, Float> en : blockDeltas.entrySet()) {
            float delta = en.getValue();
            if (delta == 0.0F) {
                continue;
            }
            BlockPos pos = BlockPos.of(en.getKey());
            if (!level.isLoaded(pos)) {
                continue;
            }
            if (level.getBlockState(pos).isAir()) {
                data.remove(pos);
                continue;
            }
            data.applyConductedDeltaRaw(en.getKey(), delta, gameTime);
            changed = true;
        }
        if (changed) {
            data.markDirty();
        }
    }

    private static void applyEntityDeltas(ServerLevel level, Map<Entity, Float> entityDeltas) {
        for (Map.Entry<Entity, Float> en : entityDeltas.entrySet()) {
            Entity target = en.getKey();
            float delta = en.getValue();
            if (target == null || !target.isAlive() || target.isRemoved() || delta <= 0.0F) {
                continue;
            }
            if (target instanceof BallPhysicsCore ball) {
                ball.addConductedHeat(delta);
                BallHeatHelper.checkExternalHeatThresholds(ball, level);
            } else {
                float next = Math.min(Config.heatLivingMax(),
                        target.getData(ModAttachments.PROSPECTING_HEAT.get()) + delta);
                target.setData(ModAttachments.PROSPECTING_HEAT.get(), next);
            }
        }
    }

    /** 玩家与实体（非球）每刻调度：固定 dt = 4 实体传导 + 10 刻烫脚 */
    @SubscribeEvent
    public static void onEntityTick(EntityTickEvent.Post event) {
        Entity entity = event.getEntity();
        if (!(entity.level() instanceof ServerLevel level) || entity instanceof BallPhysicsCore) {
            return;
        }
        float heat = entity.getData(ModAttachments.PROSPECTING_HEAT.get());
        ProspectingHeatData data = ProspectingHeatData.get(level);
        int cx = entity.blockPosition().getX() >> 4;
        int cz = entity.blockPosition().getZ() >> 4;
        boolean nearHot = !data.isEmpty() && data.isNearHotChunk(cx, cz);
        if (heat <= 0.0F && !nearHot) {
            return;
        }
        // 烫脚：实体侧 O(1) 查脚下方块
        if (nearHot && entity instanceof LivingEntity living
                && entity.tickCount % 10 == 0 && living.onGround()) {
            float floorHeat = data.getHeat(living.getOnPos());
            if (floorHeat >= Config.heatScalding()) {
                living.hurtServer(level, level.damageSources().hotFloor(), 1.0F);
            }
        }
        if (entity instanceof LivingEntity living) {
            checkMoltenOverload(living, heat);
        }
        if (entity.tickCount % 4 != 0) {
            if (entity instanceof LivingEntity living && entity.tickCount % 5 == 0 && heat > 0.0F) {
                emitHeatParticles(entity, heat / Config.heatPlayerIgnite());
            }
            return;
        }
        float dt = 4.0F;
        if (nearHot) {
            heat = conductBlocksToEntity(level, data, entity, heat, false, dt, Config.heatPlayerDecay());
        }
        if (heat > 0.0F) {
            long lastHeated = entity.getData(ModAttachments.LAST_HEATED_TICK.get());
            boolean canNaturalDecay = entity.tickCount - lastHeated > Config.heatDecayDelayTicks();
            Map<Long, Float> blockDeltas = new HashMap<>();
            Map<Entity, Float> entityDeltas = new HashMap<>();
            BallHeatConduction.StepResult res = conductFaces(level, entity, entity.getBoundingBox(), heat,
                    (Config.heatPlayerDecay() / 6.0F) * dt, canNaturalDecay, false, blockDeltas, entityDeltas);
            heat = res.nextHeat;
            if (heat < BallHeatConduction.MIN_LIVE_HEAT) {
                heat = 0.0F;
            }
            entity.setData(ModAttachments.PROSPECTING_HEAT.get(), heat);
            applyBlockDeltas(level, data, blockDeltas, level.getGameTime());
            applyEntityDeltas(level, entityDeltas);
        } else {
            entity.setData(ModAttachments.PROSPECTING_HEAT.get(), 0.0F);
        }
        if (entity instanceof LivingEntity living) {
            if (heat > Config.heatPlayerIgnite()) {
                living.igniteForTicks(IGNITE_TICKS);
            }
            if (entity.tickCount % 5 == 0 && heat > 0.0F) {
                emitHeatParticles(entity, heat / Config.heatPlayerIgnite());
            }
        }
    }

    /** 球实体调度：固定 dt = 4；狱火球 preserveSelfHeat 恒温导热 */
    public static void conductBallHeat(BallPhysicsCore ball, ServerLevel level) {
        float heat = ball.getHeat();
        ProspectingHeatData data = ProspectingHeatData.get(level);
        int cx = ball.blockPosition().getX() >> 4;
        int cz = ball.blockPosition().getZ() >> 4;
        boolean nearHot = !data.isEmpty() && data.isNearHotChunk(cx, cz);
        if (heat <= 0.0F && !nearHot) {
            return;
        }
        if (ball.tickCount % 4 != 0) {
            return;
        }
        float dt = 4.0F;
        if (nearHot) {
            heat = conductBlocksToEntity(level, data, ball, heat, true, dt, Config.heatDecayPerTick());
        }
        if (heat > 0.0F) {
            boolean preserveSelfHeat = ball.profile().hasHellfire();
            boolean canNaturalDecay = !preserveSelfHeat
                    && (ball.tickCount - ball.lastHeatedTick > Config.heatDecayDelayTicks());
            Map<Long, Float> blockDeltas = new HashMap<>();
            Map<Entity, Float> entityDeltas = new HashMap<>();
            BallHeatConduction.StepResult res = conductFaces(level, ball, ball.getBoundingBox(), heat,
                    (Config.heatDecayPerTick() / 6.0F) * dt, canNaturalDecay, preserveSelfHeat,
                    blockDeltas, entityDeltas);
            if (!preserveSelfHeat) {
                float next = res.nextHeat;
                if (next < BallHeatConduction.MIN_LIVE_HEAT) {
                    next = 0.0F;
                }
                ball.setHeatValue(next);
            }
            applyBlockDeltas(level, data, blockDeltas, level.getGameTime());
            applyEntityDeltas(level, entityDeltas);
        }
    }

    /** 方块热量自适应步长传导（零实体查询、预分配原始数组、Long2FloatOpenHashMap 批量写回） */
    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        for (ServerLevel level : event.getServer().getAllLevels()) {
            ProspectingHeatData data = ProspectingHeatData.get(level);
            if (data.isEmpty()) {
                continue;
            }
            long gameTime = level.getGameTime();
            // 粒子与传导步长 dt 解耦：每 5 刻独立执行（且火焰优先两趟环形扫描）
            if (gameTime % 5L == 0L) {
                emitScheduledBlockParticles(level, data, gameTime);
            }
            int dt = BallHeatConduction.blockStepTicks(data.entryCount());
            if (gameTime % dt != 0L) {
                continue;
            }
            boolean levelRaining = level.isRaining();
            float perFace = (Config.heatDecayPerTick() / 6.0F) * dt;
            Long2FloatOpenHashMap blockDeltas = new Long2FloatOpenHashMap();
            boolean[] envFace = new boolean[6];
            int[] mult = new int[6];
            float[] targetHeats = new float[6];
            float[] envLoss = new float[6];
            float[] flow = new float[6];
            long[] neighborKeys = new long[6];
            List<ProspectingHeatData.HeatSnapshot> snaps = data.snapshot();
            for (ProspectingHeatData.HeatSnapshot snap : snaps) {
                CUR_POS.set(BlockPos.of(snap.pos()));
                if (!level.isLoaded(CUR_POS)) {
                    continue;
                }
                BlockState state = level.getBlockState(CUR_POS);
                if (state.isAir()) {
                    data.remove(CUR_POS);
                    continue;
                }
                float heat = snap.heat();
                if (BallProspecting.isBreakableOre(level, state)) {
                    float threshold = Config.heatBreakThreshold() * thresholdMultiplier(state);
                    if (heat >= threshold) {
                        burstOre(level, CUR_POS, data);
                        continue;
                    }
                } else if (heat > Config.heatBlockMax()) {
                    heat = Config.heatBlockMax();
                }
                if (heat <= 0.0F) {
                    continue;
                }
                if (!graceElapsed(snap.lastHeatedTick(), gameTime)) {
                    continue;
                }
                for (int d = 0; d < 6; d++) {
                    Direction dir = FACE_DIRS[d];
                    NEIGHBOR_POS.set(CUR_POS.getX() + dir.getStepX(),
                            CUR_POS.getY() + dir.getStepY(), CUR_POS.getZ() + dir.getStepZ());
                    neighborKeys[d] = NEIGHBOR_POS.asLong();
                    if (!level.isLoaded(NEIGHBOR_POS)) {
                        envFace[d] = true;
                        mult[d] = 0;
                        targetHeats[d] = 0.0F;
                        continue;
                    }
                    BlockState nstate = level.getBlockState(NEIGHBOR_POS);
                    BallHeatConduction.Medium medium = BallProspecting.heatMediumOf(
                            level, NEIGHBOR_POS, nstate, dir, levelRaining);
                    if (medium.conductor()) {
                        envFace[d] = false;
                        mult[d] = medium.multiplier();
                        targetHeats[d] = data.getHeat(NEIGHBOR_POS);
                    } else {
                        envFace[d] = true;
                        mult[d] = medium.multiplier();
                        targetHeats[d] = 0.0F;
                    }
                }
                float next = BallHeatConduction.computeBlockSixFaceStep(heat, perFace, false,
                        envFace, mult, targetHeats, envLoss, flow);
                float selfDelta = next - snap.heat();
                if (selfDelta != 0.0F) {
                    blockDeltas.addTo(snap.pos(), selfDelta);
                }
                for (int d = 0; d < 6; d++) {
                    if (flow[d] > 0.0F) {
                        blockDeltas.addTo(neighborKeys[d], flow[d]);
                    }
                }
            }
            if (!blockDeltas.isEmpty()) {
                boolean changed = false;
                for (it.unimi.dsi.fastutil.longs.Long2FloatMap.Entry en : blockDeltas.long2FloatEntrySet()) {
                    long key = en.getLongKey();
                    float delta = en.getFloatValue();
                    if (delta == 0.0F) {
                        continue;
                    }
                    BlockPos pos = BlockPos.of(key);
                    if (!level.isLoaded(pos)) {
                        continue;
                    }
                    if (level.getBlockState(pos).isAir()) {
                        data.remove(pos);
                        continue;
                    }
                    data.applyConductedDeltaRaw(key, delta, gameTime);
                    changed = true;
                }
                if (changed) {
                    data.markDirty();
                }
            }
        }
    }

    /** 方块粒子：火焰优先两趟环形扫描、可见性剔除（草/花/雪片/铁轨不遮挡）、48 包硬上限 */
    private static void emitScheduledBlockParticles(ServerLevel level, ProspectingHeatData data, long gameTime) {
        List<BlockPos> positions = data.positions();
        int total = positions.size();
        if (total <= 0) {
            return;
        }
        int sent = 0;
        int start = (int) ((gameTime / 5L) % total);
        float scalding = Config.heatScalding();
        // 第一趟：火焰优先
        for (int k = 0; k < total && sent < MAX_BLOCK_PARTICLES_PER_BURST; k++) {
            BlockPos p = positions.get((start + k) % total);
            if (!level.isLoaded(p)) {
                continue;
            }
            float h = data.getHeat(p);
            if (h < scalding) {
                continue;
            }
            ABOVE_POS.set(p.getX(), p.getY() + 1, p.getZ());
            if (level.getBlockState(ABOVE_POS).isSolidRender()) {
                continue;
            }
            level.sendParticles(ParticleTypes.FLAME,
                    p.getX() + 0.5D, p.getY() + 1.05D, p.getZ() + 0.5D,
                    1, 0.25D, 0.05D, 0.25D, 0.005D);
            sent++;
        }
        // 第二趟：烟雾补位
        if (sent < MAX_BLOCK_PARTICLES_PER_BURST) {
            for (int k = 0; k < total && sent < MAX_BLOCK_PARTICLES_PER_BURST; k++) {
                BlockPos p = positions.get((start + k) % total);
                if (!level.isLoaded(p)) {
                    continue;
                }
                float h = data.getHeat(p);
                if (h < 5.0F || h >= scalding) {
                    continue;
                }
                ABOVE_POS.set(p.getX(), p.getY() + 1, p.getZ());
                if (level.getBlockState(ABOVE_POS).isSolidRender()) {
                    continue;
                }
                level.sendParticles(ParticleTypes.SMOKE,
                        p.getX() + 0.5D, p.getY() + 1.05D, p.getZ() + 0.5D,
                        1, 0.25D, 0.05D, 0.25D, 0.005D);
                sent++;
            }
        }
    }

    private static void checkMoltenOverload(LivingEntity living, float heat) {
        if (heat < Config.heatLivingMax()) {
            return;
        }
        if (heat > Config.heatLivingMax()) {
            living.setData(ModAttachments.PROSPECTING_HEAT.get(), Config.heatLivingMax());
        }
        if (BallProspecting.countMetalEquipment(living) <= 0) {
            return;
        }
        if (living.tickCount % MOLTEN_REFRESH_INTERVAL != 0) {
            return;
        }
        if (living.level() instanceof ServerLevel level) {
            MoltenBurnEffect.applyMoltenBurn(level, living, living, Config.moltenBurnTicks());
        }
    }

    private static void emitHeatParticles(Entity living, float ratio) {
        if (!(living.level() instanceof ServerLevel level)) {
            return;
        }
        if (ratio > 0.5F) {
            level.sendParticles(ParticleTypes.FLAME,
                    living.getX(), living.getY() + living.getBbHeight() * 0.75D, living.getZ(),
                    1, 0.2D, 0.2D, 0.2D, 0.005D);
        } else if (ratio > 0.25F) {
            level.sendParticles(ParticleTypes.SMOKE,
                    living.getX(), living.getY() + living.getBbHeight() * 0.75D, living.getZ(),
                    1, 0.2D, 0.2D, 0.2D, 0.005D);
        }
    }

    private static void emitBlockParticles(ServerLevel level, BlockPos pos, float heat) {
        if (heat >= Config.heatScalding()) {
            level.sendParticles(ParticleTypes.FLAME,
                    pos.getX() + 0.5D, pos.getY() + 1.05D, pos.getZ() + 0.5D,
                    1, 0.25D, 0.05D, 0.25D, 0.005D);
        } else if (heat >= 5.0F) {
            level.sendParticles(ParticleTypes.SMOKE,
                    pos.getX() + 0.5D, pos.getY() + 1.05D, pos.getZ() + 0.5D,
                    1, 0.25D, 0.05D, 0.25D, 0.005D);
        }
    }

    public static float blockHeatLimit(ServerLevel level, BlockState state) {
        if (BallProspecting.isBreakableOre(level, state)) {
            return Config.heatBreakThreshold() * thresholdMultiplier(state);
        }
        return Config.heatBlockMax();
    }

    private static float thresholdMultiplier(BlockState state) {
        String path = state.getBlock().builtInRegistryHolder().key().identifier().getPath();
        return path.contains("raw") ? Config.heatRawBlockMultiplier() : 1.0F;
    }

    private static void burstOre(ServerLevel level, BlockPos pos, ProspectingHeatData data) {
        BlockState state = level.getBlockState(pos);
        awardHeatSmelt(level, pos, data);
        data.remove(pos);
        ItemStack product = BallProspecting.heatProduct(level, state);
        if (product.isEmpty()) {
            return;
        }
        int count = level.getRandom().nextFloat() < 0.33F ? 2 : 1;
        if (!Config.allowHeatOreBreak() || !ServerProtectionGuard.canBreakBlock(level, pos, null, false)) {
            return;
        }
        level.destroyBlock(pos, false);
        Block.popResource(level, pos, product.copyWithCount(count));
    }

    private static void awardHeatSmelt(ServerLevel level, BlockPos pos, ProspectingHeatData data) {
        String heater = data.getHeater(pos);
        if (heater.isEmpty() || level.getServer() == null) {
            return;
        }
        UUID id;
        try {
            id = UUID.fromString(heater);
        } catch (IllegalArgumentException ignored) {
            return;
        }
        Player player = level.getServer().getPlayerList().getPlayer(id);
        if (player != null) {
            ModAdvancements.award(player, ModAdvancements.HEAT_SMELT);
        }
    }
}
