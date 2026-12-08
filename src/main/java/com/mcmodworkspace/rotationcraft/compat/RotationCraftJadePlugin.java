package com.mcmodworkspace.rotationcraft.compat;

import com.mcmodworkspace.rotationcraft.BallHeatHandler;
import com.mcmodworkspace.rotationcraft.entity.BallPhysicsCore;
import com.mcmodworkspace.rotationcraft.Config;
import com.mcmodworkspace.rotationcraft.ModAttachments;
import com.mcmodworkspace.rotationcraft.ProspectingHeatData;
import com.mcmodworkspace.rotationcraft.RotationCraft;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import snownee.jade.api.BlockAccessor;
import snownee.jade.api.EntityAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.IEntityComponentProvider;
import snownee.jade.api.IServerDataProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaCommonRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;
import snownee.jade.api.config.IPluginConfig;
import snownee.jade.api.ui.BoxStyle;
import snownee.jade.api.ui.JadeUI;
import snownee.jade.api.view.ProgressView;

/**
 * <b>Jade（玉）联动 —— 实时展示方块 / 生物 / 球三套热量</b>（作者 2026-12-08）。
 *
 * <h2>零硬依赖</h2>
 * <p>整个模组只有<b>这一个文件</b>碰 {@code snownee.jade.*}。别处一律不许 import ——
 * 这样没装 Jade 时 JVM 根本不会加载这个类，也就不会有任何
 * {@code NoClassDefFoundError}。{@code neoforge.mods.toml} 里也没有强制依赖。</p>
 *
 * <h2>三个独立开关</h2>
 * <p>每个 Provider 的 UID 会自动变成 Jade 设置界面里的一个开关：</p>
 * <ul>
 *   <li>{@code rotation_craft:block_heat} —— 方块热量</li>
 *   <li>{@code rotation_craft:entity_heat} —— 生物热量</li>
 *   <li>{@code rotation_craft:ball_heat} —— 球（含流星锤头）热量</li>
 * </ul>
 *
 * <p>⚠️ <b>只显示热量，绝不显示球的隐藏血量</b> —— 那 5 点是设计上的暗扣。</p>
 *
 * <h2>数据流</h2>
 * <p>服务端 {@code appendServerData} 每次刷新<b>现读实时值</b>（不缓存），写进
 * {@code CompoundTag} 交给 Jade 的通道；客户端 {@code appendTooltip} 读出来渲染。
 * <b>热量低于 {@value #EPSILON} 时一个键都不写</b> —— 冷却归零或本来没热量的目标
 * 不会白占一行。</p>
 *
 * <h2>为什么服务端 / 客户端的 Provider 要拆成两套内部类</h2>
 * <p>{@code JadeUI} 是纯客户端类。把客户端渲染逻辑塞进同一个 Provider 类里，
 * 服务端加载那个类时就会解析到 {@code JadeUI} 的符号 —— 那会炸。
 * 拆开之后，客户端那几个内部类只在 {@code registerClient} 里被引用，服务端永远碰不到。</p>
 */
@WailaPlugin
public final class RotationCraftJadePlugin implements IWailaPlugin {

    /** 低于这个值就当「没有热量」，不显示也不传（避免 0.0001 点也占一行） */
    private static final float EPSILON = 0.05F;

    private static final Identifier UID_BLOCK =
            Identifier.fromNamespaceAndPath(RotationCraft.MOD_ID, "block_heat");
    private static final Identifier UID_ENTITY =
            Identifier.fromNamespaceAndPath(RotationCraft.MOD_ID, "entity_heat");
    private static final Identifier UID_BALL =
            Identifier.fromNamespaceAndPath(RotationCraft.MOD_ID, "ball_heat");

    // NBT 键名
    private static final String KEY_HEAT = "rc_heat";
    private static final String KEY_MAX = "rc_heat_max";
    private static final String KEY_HOT = "rc_heat_hot";

    // ===== 服务端注册 =====

    @Override
    public void register(IWailaCommonRegistration registration) {
        registration.registerBlockDataProvider(BlockHeat.INSTANCE, Block.class);
        registration.registerEntityDataProvider(EntityHeat.INSTANCE, LivingEntity.class);
        registration.registerEntityDataProvider(BallHeat.INSTANCE, BallPhysicsCore.class);
    }

    // ===== 客户端注册 =====

    @Override
    public void registerClient(IWailaClientRegistration registration) {
        registration.registerBlockComponent(BlockHeatClient.INSTANCE, Block.class);
        registration.registerEntityComponent(EntityHeatClient.INSTANCE, LivingEntity.class);
        registration.registerEntityComponent(BallHeatClient.INSTANCE, BallPhysicsCore.class);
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

    // ============================================================
    // 客户端：渲染进度条 / 数值行
    // ============================================================

    /** 客户端共用的渲染逻辑 */
    private static void renderHeat(ITooltip tooltip, CompoundTag data) {
        float heat = data.getFloatOr(KEY_HEAT, 0.0F);
        if (heat <= EPSILON) {
            return;
        }
        float max = data.getFloatOr(KEY_MAX, 0.0F);
        boolean hot = data.getIntOr(KEY_HOT, 0) != 0;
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
            return UID_BLOCK;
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
            return UID_ENTITY;
        }
    }

    /**
     * 球热量。
     *
     * <p>⚠️ 与 {@code EntityHeatClient} 都绑在「实体」上，但 UID 不同 —— Jade 会按
     * 实体类型挑最匹配的那个（{@code BallPhysicsCore} 比 {@code LivingEntity} 更具体），
     * 而玩家在设置里可以分别关掉。</p>
     */
    enum BallHeatClient implements IEntityComponentProvider {
        INSTANCE;

        @Override
        public void appendTooltip(ITooltip tooltip, EntityAccessor accessor, IPluginConfig config) {
            renderHeat(tooltip, accessor.getServerData());
        }

        @Override
        public Identifier getUid() {
            return UID_BALL;
        }
    }
}
