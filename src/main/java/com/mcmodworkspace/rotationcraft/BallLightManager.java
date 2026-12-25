package com.mcmodworkspace.rotationcraft;

import com.mcmodworkspace.rotationcraft.entity.BallPhysicsCore;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * 【荧光】荧石球：15 级动态光源 + 半径 5 格持续普通发光。
 * 动态光源按 3×3×3 粗网格融合共享并带 4 刻滞后回收；发光扫描按维度缓冲后统一聚类去重。
 */
@EventBusSubscriber(modid = RotationCraft.MOD_ID)
public final class BallLightManager {

    private BallLightManager() {
    }

    /** 3×3×3 粗网格共享 1 盏 15 级动态光源 */
    public static final int LIGHT_CELL_SIZE = 3;
    /** 光源失去覆盖后滞留 4 刻再灭灯，避免跨格高频拆建 */
    public static final long LIGHT_HOLD_TICKS = 4L;
    /** 单维度单刻最多放置/拆除 24 盏光源，削平空爆展开尖峰 */
    public static final int MAX_LIGHT_UPDATES_PER_TICK = 24;

    /** 纯逻辑：方块坐标映射到粗网格键（兼容负坐标） */
    public static long lightCellKey(int blockX, int blockY, int blockZ, int cellSize) {
        int s = Math.max(1, cellSize);
        return BlockPos.asLong(Math.floorDiv(blockX, s), Math.floorDiv(blockY, s), Math.floorDiv(blockZ, s));
    }

    /** 纯逻辑：网格光源是否已过期可回收 */
    public static boolean shouldExpireLightCell(long gameTime, long lastActiveTick, long holdTicks) {
        return gameTime - lastActiveTick >= holdTicks;
    }

    private record FluorescenceSample(int entityId, Vec3 pos, @org.jetbrains.annotations.Nullable Entity owner) {
    }

    private record FluorescenceDedupKey(long voxel, @org.jetbrains.annotations.Nullable UUID ownerId) {
    }

    private static final class LightCell {
        final BlockPos pos;
        final BlockState oldState;
        long lastActiveTick;

        LightCell(BlockPos pos, BlockState oldState, long lastActiveTick) {
            this.pos = pos;
            this.oldState = oldState;
            this.lastActiveTick = lastActiveTick;
        }
    }

    private static final Map<ResourceKey<Level>, List<FluorescenceSample>> PENDING_BY_DIM = new HashMap<>();
    private static final Map<ResourceKey<Level>, Map<Long, LightCell>> CELLS_BY_DIM = new HashMap<>();

    private static boolean canHost(BlockState state) {
        if (state.isAir()) {
            return true;
        }
        return state.getBlock() == Blocks.WATER && state.getFluidState().isSource();
    }

    private static void restore(ServerLevel level, LightCell cell) {
        if (cell == null || !level.isLoaded(cell.pos)) {
            return;
        }
        if (level.getBlockState(cell.pos).is(Blocks.LIGHT)) {
            level.setBlock(cell.pos, cell.oldState, 2);
        }
    }

    /** 兼容旧调用：光源统一由 CELLS_BY_DIM 在失去覆盖 LIGHT_HOLD_TICKS 刻后回收，避免误删共享网格 */
    public static void clearForEntity(Entity entity) {
    }

    /** O(1) 轻量登记；真正的光源融合与发光扫描在维度 tick 末尾统一执行 */
    public static void tickFluorescence(BallPhysicsCore ball, ServerLevel level) {
        PENDING_BY_DIM.computeIfAbsent(level.dimension(), k -> new ArrayList<>())
                .add(new FluorescenceSample(ball.getId(), ball.position(), ball.getOwner()));
    }

    @SubscribeEvent
    public static void onLevelTickPost(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        List<FluorescenceSample> samples = PENDING_BY_DIM.remove(level.dimension());
        long gameTime = level.getGameTime();
        int budget = MAX_LIGHT_UPDATES_PER_TICK;
        Map<Long, LightCell> cells = CELLS_BY_DIM.computeIfAbsent(level.dimension(), k -> new HashMap<>());

        // ① 动态光源：3×3×3 粗网格融合更新
        if (samples != null && !samples.isEmpty()) {
            Set<Long> visitedCells = new HashSet<>();
            for (FluorescenceSample sample : samples) {
                BlockPos bp = BlockPos.containing(sample.pos());
                long cellKey = lightCellKey(bp.getX(), bp.getY(), bp.getZ(), LIGHT_CELL_SIZE);
                if (!visitedCells.add(cellKey)) {
                    continue;
                }
                LightCell existing = cells.get(cellKey);
                if (existing != null) {
                    if (level.isLoaded(existing.pos) && level.getBlockState(existing.pos).is(Blocks.LIGHT)) {
                        existing.lastActiveTick = gameTime;
                        continue;
                    }
                    cells.remove(cellKey);
                    existing = null;
                }
                if (budget <= 0 || !level.isLoaded(bp)) {
                    continue;
                }
                BlockState cur = level.getBlockState(bp);
                if (!canHost(cur)) {
                    continue;
                }
                boolean occupied = false;
                for (LightCell c : cells.values()) {
                    if (c.pos.equals(bp)) {
                        occupied = true;
                        break;
                    }
                }
                if (occupied) {
                    continue;
                }
                level.setBlock(bp, Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, 15), 2);
                cells.put(cellKey, new LightCell(bp.immutable(), cur, gameTime));
                budget--;
            }
        }

        // 失去覆盖的网格光源滞留 LIGHT_HOLD_TICKS 刻后回收
        Iterator<Map.Entry<Long, LightCell>> it = cells.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<Long, LightCell> en = it.next();
            LightCell cell = en.getValue();
            if (!shouldExpireLightCell(gameTime, cell.lastActiveTick, LIGHT_HOLD_TICKS)) {
                continue;
            }
            if (budget <= 0) {
                continue;
            }
            restore(level, cell);
            it.remove();
            budget--;
        }

        // ② 每 5 刻按维度融合扫描一次发光范围
        if (samples != null && !samples.isEmpty() && gameTime % 5L == 0L) {
            double radius = Config.fluorescenceGlowRadius();
            if (radius > 0.0D) {
                double radiusSqr = radius * radius;
                Set<FluorescenceDedupKey> seen = new HashSet<>();
                List<FluorescenceSample> deduped = new ArrayList<>();
                List<AABB> boxes = new ArrayList<>();
                for (FluorescenceSample sample : samples) {
                    UUID ownerId = sample.owner() != null ? sample.owner().getUUID() : null;
                    if (!seen.add(new FluorescenceDedupKey(BallIlluminate.sampleVoxelKey(sample.pos()), ownerId))) {
                        continue;
                    }
                    deduped.add(sample);
                    boxes.add(new AABB(sample.pos(), sample.pos()).inflate(radius));
                }
                if (!boxes.isEmpty()) {
                    List<int[]> clusters = BallIlluminate.clusterIntersectingBounds(boxes, 2.0D);
                    Set<UUID> glowedThisTick = new HashSet<>();
                    for (int[] cluster : clusters) {
                        AABB merged = BallIlluminate.unionBounds(boxes, cluster);
                        for (LivingEntity living : level.getEntitiesOfClass(LivingEntity.class, merged)) {
                            if (!living.isAlive() || glowedThisTick.contains(living.getUUID())) {
                                continue;
                            }
                            boolean hit = false;
                            for (int idx : cluster) {
                                FluorescenceSample sample = deduped.get(idx);
                                if (living == sample.owner()) {
                                    continue;
                                }
                                if (living.getBoundingBox().distanceToSqr(sample.pos()) <= radiusSqr) {
                                    hit = true;
                                    break;
                                }
                            }
                            if (!hit) {
                                continue;
                            }
                            living.addEffect(new MobEffectInstance(MobEffects.GLOWING,
                                    Config.fluorescenceGlowTicks(), 0, false, false, false));
                            glowedThisTick.add(living.getUUID());
                        }
                    }
                }
            }
        }
    }

    @SubscribeEvent
    public static void onLevelUnload(LevelEvent.Unload event) {
        if (!(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        PENDING_BY_DIM.remove(level.dimension());
        Map<Long, LightCell> map = CELLS_BY_DIM.remove(level.dimension());
        if (map != null) {
            for (LightCell cell : map.values()) {
                restore(level, cell);
            }
        }
    }

    public static void clearRuntimeCaches() {
        PENDING_BY_DIM.clear();
        CELLS_BY_DIM.clear();
    }
}
