package com.mcmodworkspace.rotationcraft.compat;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import snownee.jade.api.BlockAccessor;
import snownee.jade.api.EntityAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.IEntityComponentProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.config.IPluginConfig;
import snownee.jade.api.ui.BoxStyle;
import snownee.jade.api.ui.JadeUI;
import snownee.jade.api.view.ProgressView;

/**
 * Jade 客户端渲染部分（纯客户端类引用集中在此，外层 @WailaPlugin 不加载它）。
 */
final class RotationCraftJadeClient {

    private RotationCraftJadeClient() {
    }

    static void register(IWailaClientRegistration registration) {
        registration.registerBlockComponent(BlockHeatClient.INSTANCE, net.minecraft.world.level.block.Block.class);
        registration.registerEntityComponent(EntityHeatClient.INSTANCE, net.minecraft.world.entity.LivingEntity.class);
        registration.registerEntityComponent(BallHeatClient.INSTANCE,
                com.mcmodworkspace.rotationcraft.entity.BallPhysicsCore.class);
        registration.registerBlockComponent(GhostBlockClient.INSTANCE, net.minecraft.world.level.block.Block.class);
    }

    /** 客户端共用的渲染逻辑 */
    private static void renderHeat(ITooltip tooltip, CompoundTag data) {
        float heat = data.getFloatOr(RotationCraftJadePlugin.KEY_HEAT, 0.0F);
        if (heat <= RotationCraftJadePlugin.EPSILON) {
            return;
        }
        float max = data.getFloatOr(RotationCraftJadePlugin.KEY_MAX, 0.0F);
        boolean hot = data.getIntOr(RotationCraftJadePlugin.KEY_HOT, 0) != 0;
        String heatStr = fmt(heat);
        if (max > 0.0F) {
            float ratio = Math.max(0.0F, Math.min(1.0F, heat / max));
            int color = barColor(ratio, hot);
            tooltip.add(JadeUI.progress(new ProgressView(
                    ProgressView.Part.of(ratio, 0xFF000000 | color),
                    Component.translatable("jade.rotation_craft.heat_bar", heatStr, fmt(max)),
                    JadeUI.progressStyle(),
                    BoxStyle.nestedBox())));
        } else {
            tooltip.add(Component.translatable("jade.rotation_craft.heat_value", heatStr)
                    .withStyle(ChatFormatting.GOLD));
        }
    }

    /** 暖金 → 橙红 → 炽红：随进度推进，过热时直接顶到炽红 */
    private static int barColor(float ratio, boolean hot) {
        if (hot) {
            return 0xE6392E;
        }
        if (ratio < 0.5F) {
            return 0xE8A817;
        }
        if (ratio < 0.85F) {
            return 0xFF7A18;
        }
        return 0xE6392E;
    }

    private static String fmt(float v) {
        return String.format(java.util.Locale.ROOT, "%.1f", v);
    }

    enum BlockHeatClient implements IBlockComponentProvider {
        INSTANCE;

        @Override
        public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
            renderHeat(tooltip, accessor.getServerData());
        }

        @Override
        public Identifier getUid() {
            return RotationCraftJadePlugin.UID_BLOCK;
        }
    }

    enum EntityHeatClient implements IEntityComponentProvider {
        INSTANCE;

        @Override
        public void appendTooltip(ITooltip tooltip, EntityAccessor accessor, IPluginConfig config) {
            renderHeat(tooltip, accessor.getServerData());
        }

        @Override
        public Identifier getUid() {
            return RotationCraftJadePlugin.UID_ENTITY;
        }
    }

    /**
     * 球热量。与 EntityHeatClient 都绑在「实体」上，但 UID 不同 —— Jade 会按实体类型挑最匹配的那个。
     */
    enum BallHeatClient implements IEntityComponentProvider {
        INSTANCE;

        @Override
        public void appendTooltip(ITooltip tooltip, EntityAccessor accessor, IPluginConfig config) {
            renderHeat(tooltip, accessor.getServerData());
        }

        @Override
        public Identifier getUid() {
            return RotationCraftJadePlugin.UID_BALL;
        }
    }

    enum GhostBlockClient implements IBlockComponentProvider {
        INSTANCE;

        @Override
        public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
            if (accessor.getServerData().getBooleanOr("rc_ghost", false)) {
                tooltip.add(Component.translatable("jade.rotation_craft.ghost_block")
                        .withStyle(ChatFormatting.DARK_PURPLE));
            }
        }

        @Override
        public Identifier getUid() {
            return RotationCraftJadePlugin.UID_GHOST;
        }
    }
}
