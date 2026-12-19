package com.mcmodworkspace.rotationcraft.compat;

import com.mcmodworkspace.rotationcraft.BallHeatHandler;
import com.mcmodworkspace.rotationcraft.entity.BallPhysicsCore;
import com.mcmodworkspace.rotationcraft.Config;
import com.mcmodworkspace.rotationcraft.ModAttachments;
import com.mcmodworkspace.rotationcraft.ProspectingHeatData;
import com.mcmodworkspace.rotationcraft.RotationCraft;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import snownee.jade.api.BlockAccessor;
import snownee.jade.api.EntityAccessor;
import snownee.jade.api.IServerDataProvider;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaCommonRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;

/**
 * <b>Jade（玉）联动 —— 服务端数据提供</b>（作者 2026-12-08）。
 *
 * <p>客户端 tooltip 渲染（JadeUI / ProgressView / BoxStyle 等纯客户端类）
 * 已拆分到包私有的 {@link RotationCraftJadeClient}，外层类不再引用任何客户端类，
 * 专用服安装 Jade 时不会触发 {@code NoClassDefFoundError}。</p>
 */
@WailaPlugin
public final class RotationCraftJadePlugin implements IWailaPlugin {

    /** 低于这个值就当「没有热量」，不显示也不传（避免 0.0001 点也占一行） */
    static final float EPSILON = 0.05F;

    static final Identifier UID_BLOCK =
            Identifier.fromNamespaceAndPath(RotationCraft.MOD_ID, "block_heat");
    static final Identifier UID_ENTITY =
            Identifier.fromNamespaceAndPath(RotationCraft.MOD_ID, "entity_heat");
    static final Identifier UID_BALL =
            Identifier.fromNamespaceAndPath(RotationCraft.MOD_ID, "ball_heat");
    static final Identifier UID_GHOST =
            Identifier.fromNamespaceAndPath(RotationCraft.MOD_ID, "ghost_block");

    // NBT 键名
    static final String KEY_HEAT = "rc_heat";
    static final String KEY_MAX = "rc_heat_max";
    static final String KEY_HOT = "rc_heat_hot";

    // ===== 服务端注册 =====

    @Override
    public void register(IWailaCommonRegistration registration) {
        registration.registerBlockDataProvider(BlockHeat.INSTANCE, Block.class);
        registration.registerEntityDataProvider(EntityHeat.INSTANCE, LivingEntity.class);
        registration.registerEntityDataProvider(BallHeat.INSTANCE, BallPhysicsCore.class);
        registration.registerBlockDataProvider(GhostBlockData.INSTANCE, Block.class);
    }

    // ===== 客户端注册（委托给隔离的客户端类）=====

    @Override
    public void registerClient(IWailaClientRegistration registration) {
        RotationCraftJadeClient.register(registration);
    }

    // ============================================================
    // 服务端：把实时热量塞进服务器数据
    // ============================================================

    /** 方块热量 */
    enum BlockHeat implements IServerDataProvider<BlockAccessor> {
        INSTANCE;

        @Override
        public void appendServerData(CompoundTag data, BlockAccessor accessor) {
            if (!(accessor.getLevel() instanceof ServerLevel level)) {
                return;
            }
            BlockPos pos = accessor.getPosition();
            float heat = ProspectingHeatData.get(level).getHeat(pos);
            if (heat <= EPSILON) {
                return;   // 没热量 —— 一个键都不写
            }
            BlockState state = accessor.getBlockState();
            data.putFloat(KEY_HEAT, heat);
            data.putFloat(KEY_MAX, BallHeatHandler.blockHeatLimit(level, state));
            data.putInt(KEY_HOT, heat >= Config.heatScalding() ? 1 : 0);
        }

        @Override
        public Identifier getUid() {
            return UID_BLOCK;
        }
    }

    /** 生物热量 */
    enum EntityHeat implements IServerDataProvider<EntityAccessor> {
        INSTANCE;

        @Override
        public void appendServerData(CompoundTag data, EntityAccessor accessor) {
            if (!(accessor.getEntity() instanceof LivingEntity living)) {
                return;
            }
            float heat = living.getData(ModAttachments.PROSPECTING_HEAT.get());
            if (heat <= EPSILON) {
                return;
            }
            data.putFloat(KEY_HEAT, heat);
            data.putFloat(KEY_MAX, Config.heatLivingMax());
            data.putInt(KEY_HOT, heat > Config.heatPlayerIgnite() ? 1 : 0);
        }

        @Override
        public Identifier getUid() {
            return UID_ENTITY;
        }
    }

    /** 球 / 流星锤头的热量 —— 上限取它自己的词条阈值里最小的那个 */
    enum BallHeat implements IServerDataProvider<EntityAccessor> {
        INSTANCE;

        @Override
        public void appendServerData(CompoundTag data, EntityAccessor accessor) {
            if (!(accessor.getEntity() instanceof BallPhysicsCore ball)) {
                return;
            }
            float heat = ball.getHeat();
            if (heat <= EPSILON) {
                return;
            }
            float limit = ball.heatThresholdLimit();
            data.putFloat(KEY_HEAT, heat);
            data.putFloat(KEY_MAX, limit);
            data.putInt(KEY_HOT, (limit > 0.0F && heat >= limit) ? 1 : 0);
        }

        @Override
        public Identifier getUid() {
            return UID_BALL;
        }
    }

    /** 幽灵方块（逆流） */
    enum GhostBlockData implements IServerDataProvider<BlockAccessor> {
        INSTANCE;

        @Override
        public void appendServerData(CompoundTag data, BlockAccessor accessor) {
            if (com.mcmodworkspace.rotationcraft.GhostBlockManager.isGhost(
                    accessor.getLevel(), accessor.getPosition())) {
                data.putBoolean("rc_ghost", true);
            }
        }

        @Override
        public Identifier getUid() {
            return UID_GHOST;
        }
    }
}
