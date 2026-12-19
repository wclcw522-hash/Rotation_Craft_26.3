package com.mcmodworkspace.rotationcraft.client;

import com.mcmodworkspace.rotationcraft.entity.TimePhantomEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.object.equipment.ElytraModel;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.ArmorModelSet;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.layers.EquipmentLayerRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.client.resources.model.EquipmentClientInfo;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.entity.player.PlayerSkin;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SwingAnimationType;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.item.equipment.Equippable;

import java.util.UUID;

/**
 * <b>时空虚影渲染</b>：真实主人皮肤的 {@link PlayerModel} + 强红/蓝自发光着色 + 外层能量光晕 +
 * 手持物品、装备（含鞘翅）与动作/步态还原、发光轮廓。
 */
public class TimePhantomRenderer extends EntityRenderer<TimePhantomEntity, TimePhantomRenderState> {

    private static final Identifier AURA_TEX =
            Identifier.withDefaultNamespace("textures/entity/beacon/beacon_beam.png");
    private static final int FULL_BRIGHT = 0x00F000F0;

    private final PlayerModel wideModel;
    private final PlayerModel slimModel;
    private final ArmorModelSet<HumanoidModel<TimePhantomRenderState>> wideArmor;
    private final ArmorModelSet<HumanoidModel<TimePhantomRenderState>> slimArmor;
    private final ElytraModel elytraModel;
    private final EquipmentLayerRenderer equipmentRenderer;
    private final ItemModelResolver itemModelResolver;

    public TimePhantomRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.wideModel = new PlayerModel(context.bakeLayer(ModelLayers.PLAYER), false);
        this.slimModel = new PlayerModel(context.bakeLayer(ModelLayers.PLAYER_SLIM), true);
        this.wideArmor = ArmorModelSet.bake(ModelLayers.PLAYER_ARMOR, context.getModelSet(), HumanoidModel::new);
        this.slimArmor = ArmorModelSet.bake(ModelLayers.PLAYER_SLIM_ARMOR, context.getModelSet(), HumanoidModel::new);
        this.elytraModel = new ElytraModel(context.getModelSet().bakeLayer(ModelLayers.ELYTRA));
        this.equipmentRenderer = context.getEquipmentRenderer();
        this.itemModelResolver = context.getItemModelResolver();
    }

    @Override
    public TimePhantomRenderState createRenderState() {
        return new TimePhantomRenderState();
    }

    @Override
    public void extractRenderState(TimePhantomEntity entity, TimePhantomRenderState state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        state.red = entity.isRed();
        state.showHat = true;
        state.showJacket = true;
        state.showLeftSleeve = true;
        state.showRightSleeve = true;
        state.showLeftPants = true;
        state.showRightPants = true;
        state.outlineColor = state.red ? 0xFFFF2424 : 0xFF249CFF;

        float bodyRot = Mth.rotLerp(partialTick, entity.getPrevBodyYaw(), entity.getCurBodyYaw());
        float headRot = Mth.rotLerp(partialTick, entity.getPrevHeadYaw(), entity.getCurHeadYaw());
        state.bodyRot = bodyRot;
        state.yRot = Mth.wrapDegrees(headRot - bodyRot);
        state.xRot = Mth.lerp(partialTick, entity.xRotO, entity.getXRot());

        state.speedValue = 1.0F;
        state.walkAnimationPos = Mth.lerp(partialTick, entity.getPrevWalkPos(), entity.getCurWalkPos());
        state.walkAnimationSpeed = Mth.lerp(partialTick, entity.getPrevWalkSpeed(), entity.getCurWalkSpeed());

        byte flags = entity.getPoseFlagsSynced();
        state.isCrouching = (flags & 1) != 0;
        state.isFallFlying = (flags & 4) != 0;
        state.isVisuallySwimming = (flags & 8) != 0;
        boolean using = (flags & 16) != 0;
        boolean useOffhand = (flags & 32) != 0;
        boolean swingOffhand = (flags & 64) != 0;

        state.swimAmount = Mth.lerp(partialTick, entity.getPrevSwimAmount(), entity.getCurSwimAmount());
        state.isUsingItem = using;
        state.useItemHand = useOffhand ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
        state.ticksUsingItem = using ? entity.getUseTicksSynced() + partialTick : 0.0F;
        state.fallFlyingTimeInTicks = state.isFallFlying ? 20.0F : 0.0F;
        state.pose = state.isCrouching ? Pose.CROUCHING
                : (state.isFallFlying ? Pose.FALL_FLYING
                : (state.isVisuallySwimming ? Pose.SWIMMING : Pose.STANDING));

        state.mainArm = HumanoidArm.RIGHT;
        ItemStack main = entity.getMainHandSynced();
        ItemStack off = entity.getOffHandSynced();
        ItemStack swingStack = swingOffhand ? off : main;
        SwingAnimation anim = swingStack.getAttackAnimation();
        if (anim == null || anim.type() == SwingAnimationType.NONE) {
            anim = SwingAnimation.DEFAULT;
        }
        float swing = Mth.lerp(partialTick, entity.getPrevSwingProgress(), entity.getCurSwingProgress());
        if (swing > 0.001F && anim.type() != SwingAnimationType.NONE) {
            state.swingAnimation = Mth.clamp(swing, 0.0F, 1.0F);
            state.currentSwing = new LivingEntity.SwingDescription(
                    swingOffhand ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND,
                    anim, Math.max(1, anim.duration()));
        } else {
            state.swingAnimation = 0.0F;
            state.currentSwing = null;
        }

        boolean useMain = using && !useOffhand;
        boolean useOff = using && useOffhand;
        state.rightArmPose = resolveArmPose(main, useMain);
        state.leftArmPose = resolveArmPose(off, useOff);
        state.rightHandItemStack = main;
        state.leftHandItemStack = off;
        if (main.isEmpty()) {
            state.rightHandItemState.clear();
        } else {
            this.itemModelResolver.updateForNonLiving(state.rightHandItemState, main,
                    ItemDisplayContext.THIRD_PERSON_RIGHT_HAND, entity);
        }
        if (off.isEmpty()) {
            state.leftHandItemState.clear();
        } else {
            this.itemModelResolver.updateForNonLiving(state.leftHandItemState, off,
                    ItemDisplayContext.THIRD_PERSON_LEFT_HAND, entity);
        }

        state.headEquipment = entity.getHeadSynced().copy();
        state.chestEquipment = entity.getChestSynced().copy();
        state.legsEquipment = entity.getLegsSynced().copy();
        state.feetEquipment = entity.getFeetSynced().copy();

        UUID ownerId = entity.getOwnerId();
        PlayerSkin skin = null;
        if (ownerId != null) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.level != null) {
                var candidate = mc.level.getPlayerByUUID(ownerId);
                if (candidate instanceof AbstractClientPlayer player) {
                    skin = player.getSkin();
                }
            }
            if (skin == null) {
                skin = DefaultPlayerSkin.get(ownerId);
            }
        }
        state.skin = skin == null ? DefaultPlayerSkin.getDefaultSkin() : skin;
    }

    private static HumanoidModel.ArmPose resolveArmPose(ItemStack stack, boolean isUsingThisHand) {
        if (stack == null || stack.isEmpty()) {
            return HumanoidModel.ArmPose.EMPTY;
        }
        if (isUsingThisHand) {
            ItemUseAnimation anim = stack.getUseAnimation();
            return switch (anim) {
                case BLOCK -> HumanoidModel.ArmPose.BLOCK;
                case BOW -> HumanoidModel.ArmPose.BOW_AND_ARROW;
                case TRIDENT -> HumanoidModel.ArmPose.THROW_TRIDENT;
                case CROSSBOW -> HumanoidModel.ArmPose.CROSSBOW_CHARGE;
                case SPYGLASS -> HumanoidModel.ArmPose.SPYGLASS;
                case TOOT_HORN -> HumanoidModel.ArmPose.TOOT_HORN;
                case BRUSH -> HumanoidModel.ArmPose.BRUSH;
                case SPEAR -> HumanoidModel.ArmPose.SPEAR;
                default -> HumanoidModel.ArmPose.ITEM;
            };
        }
        if (stack.getItem() instanceof CrossbowItem && CrossbowItem.isCharged(stack)) {
            return HumanoidModel.ArmPose.CROSSBOW_HOLD;
        }
        return HumanoidModel.ArmPose.ITEM;
    }

    @Override
    public void submit(TimePhantomRenderState state, PoseStack poseStack,
                       SubmitNodeCollector collector, CameraRenderState cameraState) {
        if (state.skin == null) {
            state.skin = DefaultPlayerSkin.getDefaultSkin();
        }
        boolean slim = state.skin.model() == PlayerModelType.SLIM;
        PlayerModel model = slim ? this.slimModel : this.wideModel;

        int bodyTint = state.red ? 0xD0FF2828 : 0xD02896FF;
        int auraTint = state.red ? 0x66FF1818 : 0x66188CFF;
        int outlineColor = state.outlineColor != 0 ? state.outlineColor
                : (state.red ? 0xFFFF2424 : 0xFF249CFF);

        poseStack.pushPose();
        poseStack.scale(0.9375F, 0.9375F, 0.9375F);
        poseStack.rotateDegrees(Axis.YP, 180.0F - state.bodyRot);
        if (state.isFallFlying) {
            poseStack.rotateDegrees(Axis.XP, 90.0F + state.xRot);
        }
        poseStack.scale(-1.0F, -1.0F, 1.0F);
        poseStack.translate(0.0F, -1.501F, 0.0F);

        // 第 1 层：主体皮肤强红/蓝自发光着色 + 原生发光轮廓描边
        collector.submitModel(model, state, poseStack,
                RenderTypes.entityTranslucentEmissive(state.skin.body().texturePath()),
                FULL_BRIGHT, OverlayTexture.NO_OVERLAY, bodyTint, null, outlineColor);

        // 第 2 层：外层红/蓝纯色能量光晕罩
        poseStack.pushPose();
        poseStack.translate(0.0F, 0.75F, 0.0F);
        poseStack.scale(1.035F, 1.02F, 1.035F);
        poseStack.translate(0.0F, -0.75F, 0.0F);
        collector.submitModel(model, state, poseStack,
                RenderTypes.entityTranslucentEmissive(AURA_TEX),
                FULL_BRIGHT, OverlayTexture.NO_OVERLAY, auraTint, null, 0);
        poseStack.popPose();

        // 第 3 层：装备（头盔/胸甲/鞘翅/护腿/靴子）
        submitArmorAndWings(state, poseStack, collector, slim, FULL_BRIGHT, outlineColor);

        // 第 4 层：主副手物品
        model.setupAnim(state);
        submitHandItem(state.rightHandItemState, HumanoidArm.RIGHT, model, state, poseStack, collector, outlineColor);
        submitHandItem(state.leftHandItemState, HumanoidArm.LEFT, model, state, poseStack, collector, outlineColor);

        poseStack.popPose();
    }

    private void submitArmorAndWings(TimePhantomRenderState state, PoseStack poseStack,
                                     SubmitNodeCollector collector, boolean slim,
                                     int fullBright, int outlineColor) {
        ArmorModelSet<HumanoidModel<TimePhantomRenderState>> set = slim ? this.slimArmor : this.wideArmor;
        for (EquipmentSlot slot : new EquipmentSlot[]{
                EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            ItemStack stack = switch (slot) {
                case HEAD -> state.headEquipment;
                case CHEST -> state.chestEquipment;
                case LEGS -> state.legsEquipment;
                case FEET -> state.feetEquipment;
                default -> ItemStack.EMPTY;
            };
            if (stack == null || stack.isEmpty()) {
                continue;
            }
            Equippable eq = stack.get(DataComponents.EQUIPPABLE);
            if (eq == null || eq.assetId().isEmpty() || eq.slot() != slot) {
                continue;
            }
            try {
                if (slot == EquipmentSlot.CHEST && (stack.is(Items.ELYTRA)
                        || stack.has(DataComponents.GLIDER))) {
                    this.equipmentRenderer.renderLayers(EquipmentClientInfo.LayerType.WINGS,
                            eq.assetId().get(), this.elytraModel, state, stack, poseStack,
                            collector, fullBright, outlineColor);
                } else {
                    EquipmentClientInfo.LayerType lt = slot == EquipmentSlot.LEGS
                            ? EquipmentClientInfo.LayerType.HUMANOID_LEGGINGS
                            : EquipmentClientInfo.LayerType.HUMANOID;
                    HumanoidModel<TimePhantomRenderState> armorModel = set.get(slot);
                    this.equipmentRenderer.renderLayers(lt, eq.assetId().get(), armorModel, state, stack,
                            poseStack, collector, fullBright, outlineColor);
                }
            } catch (Throwable ignored) {
                // 第三方模组自定义护甲/头饰异常不得导致虚影每帧崩溃
            }
        }
    }

    private static void submitHandItem(ItemStackRenderState itemState, HumanoidArm arm, PlayerModel model,
                                       TimePhantomRenderState state, PoseStack poseStack,
                                       SubmitNodeCollector collector, int outlineColor) {
        if (itemState == null || itemState.isEmpty()) {
            return;
        }
        poseStack.pushPose();
        model.translateToHand(state, arm, poseStack);
        poseStack.rotateDegrees(Axis.XP, -90.0F);
        poseStack.rotateDegrees(Axis.YP, 180.0F);
        boolean left = arm == HumanoidArm.LEFT;
        poseStack.translate((left ? -1.0F : 1.0F) / 16.0F, 2.0F / 16.0F, -10.0F / 16.0F);
        itemState.submit(poseStack, collector, FULL_BRIGHT, OverlayTexture.NO_OVERLAY, outlineColor);
        poseStack.popPose();
    }
}
