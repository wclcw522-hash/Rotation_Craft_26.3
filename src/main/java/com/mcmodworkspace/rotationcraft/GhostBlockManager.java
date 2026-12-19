package com.mcmodworkspace.rotationcraft;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.ExplosionEvent;
import net.neoforged.neoforge.event.level.PistonEvent;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;

/**
 * <b>幽灵方块</b>（作者 2026-12-18）：由【逆流】虚影倒放「破坏方块」动作时放置的、
 * 不带任何掉落 / 方块实体 NBT 的临时还原方块。
 */
@EventBusSubscriber(modid = RotationCraft.MOD_ID)
public final class GhostBlockManager {

    private GhostBlockManager() {
    }

    private static LongOpenHashSet set(ServerLevel level, BlockPos pos) {
        LevelChunk chunk = level.getChunk(pos.getX() >> 4, pos.getZ() >> 4);
        return chunk.getData(ModAttachments.GHOST_BLOCKS.get());
    }

    public static boolean isGhost(Level level, BlockPos pos) {
        if (!(level instanceof ServerLevel serverLevel) || pos == null) {
            return false;
        }
        if (!serverLevel.isLoaded(pos)) {
            return false;
        }
        return set(serverLevel, pos).contains(pos.asLong());
    }

    /** 倒放「破坏方块」：仅空气 / 可替换方块上放成幽灵方块；成功返回 true */
    public static boolean placeGhost(ServerLevel level, BlockPos pos, BlockState state) {
        if (pos == null || state == null || state.isAir() || !level.isLoaded(pos)) {
            return false;
        }
        if (!Config.allowInvertGhostBlocks()) {
            return false;
        }
        if (!ServerProtectionGuard.canPlaceOrModifyBlock(level, pos, null, false)) {
            return false;
        }
        if (!TimeInvertLogic.ghostAllowsBlockEntity(state.hasBlockEntity())) {
            return false;
        }
        BlockState current = level.getBlockState(pos);
        if (!TimeInvertLogic.ghostMayReplace(current.isAir() || current.canBeReplaced())) {
            return false;
        }
        level.setBlock(pos, state, Block.UPDATE_ALL);
        LevelChunk chunk = level.getChunk(pos.getX() >> 4, pos.getZ() >> 4);
        LongOpenHashSet s = chunk.getData(ModAttachments.GHOST_BLOCKS.get());
        s.add(pos.asLong());
        chunk.markUnsaved();
        net.minecraft.world.level.block.SoundType st = state.getSoundType(level, pos, null);
        level.playSound(null, pos, st.getPlaceSound(), net.minecraft.sounds.SoundSource.BLOCKS,
                (st.getVolume() + 1.0F) * 0.5F, st.getPitch() * 0.8F);
        return true;
    }

    /** 移掉一个幽灵方块（不产生掉落），并清除登记 */
    public static void removeGhost(ServerLevel level, BlockPos pos) {
        if (pos == null || !level.isLoaded(pos)) {
            return;
        }
        LevelChunk chunk = level.getChunk(pos.getX() >> 4, pos.getZ() >> 4);
        LongOpenHashSet s = chunk.getData(ModAttachments.GHOST_BLOCKS.get());
        if (s.remove(pos.asLong())) {
            chunk.markUnsaved();
        }
        if (isGhost(level, pos) || !level.getBlockState(pos).isAir()) {
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        }
    }

    /**
     * 倒放「放置方块」：破坏该处方块。幽灵方块无掉落，真实方块正常掉落
     * （见 {@link TimeInvertLogic#replayBreakDrops(boolean)}）。
     */
    public static void replayBreak(ServerLevel level, BlockPos pos) {
        if (pos == null || !level.isLoaded(pos)) {
            return;
        }
        BlockState state = level.getBlockState(pos);
        if (state.isAir()) {
            return;
        }
        boolean ghost = isGhost(level, pos);
        if (!ghost && state.getDestroySpeed(level, pos) < 0.0F) {
            return;   // 基岩等不可破坏方块
        }
        if (ghost) {
            if (!Config.allowInvertGhostBlocks()) {
                return;
            }
            level.levelEvent(net.minecraft.world.level.block.LevelEvent.PARTICLES_DESTROY_BLOCK,
                    pos, Block.getId(state));
            LevelChunk chunk = level.getChunk(pos.getX() >> 4, pos.getZ() >> 4);
            chunk.getData(ModAttachments.GHOST_BLOCKS.get()).remove(pos.asLong());
            chunk.markUnsaved();
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            return;
        }
        // 真实方块正常掉落
        if (!Config.allowInvertBreakRealBlocks() || !ServerProtectionGuard.canBreakBlock(level, pos, null, false)) {
            return;
        }
        level.destroyBlock(pos, true);
    }

    @SubscribeEvent
    public static void onBreak(BreakBlockEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        BlockPos pos = event.getPos();
        if (isGhost(level, pos)) {
            event.setCanceled(true);
            removeGhost(level, pos);
        }
    }

    @SubscribeEvent
    public static void onRightClick(PlayerInteractEvent.RightClickBlock event) {
        if (!(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        BlockPos pos = event.getPos();
        if (isGhost(level, pos)) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.SUCCESS);
            removeGhost(level, pos);
        }
    }
    @SubscribeEvent
    public static void onPiston(PistonEvent.Pre event) {
        if (!(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        Direction dir = event.getDirection();
        BlockPos pos = event.getFaceOffsetPos();
        for (int i = 0; i < 16 && pos != null; i++) {
            if (isGhost(level, pos)) {
                removeGhost(level, pos);
                event.setCanceled(true);
                return;
            }
            pos = pos.relative(dir);
        }
    }

    @SubscribeEvent
    public static void onExplosion(ExplosionEvent.Detonate event) {
        if (!(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        java.util.List<BlockPos> blocks = event.getAffectedBlocks();
        java.util.Iterator<BlockPos> it = blocks.iterator();
        while (it.hasNext()) {
            BlockPos pos = it.next();
            if (isGhost(level, pos)) {
                it.remove();
                removeGhost(level, pos);
            }
        }
    }

    @SubscribeEvent
    public static void onFallingBlockJoin(EntityJoinLevelEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level) || event.loadedFromDisk()) {
            return;
        }
        if (event.getEntity() instanceof FallingBlockEntity fbe) {
            BlockPos pos = fbe.getStartPos();
            if (pos != null && isGhost(level, pos)) {
                removeGhost(level, pos);
                event.setCanceled(true);
            }
        }
    }
}