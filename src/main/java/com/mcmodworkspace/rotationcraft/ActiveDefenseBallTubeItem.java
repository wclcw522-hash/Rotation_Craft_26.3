package com.mcmodworkspace.rotationcraft;

import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.Level;

import java.util.Set;
import java.util.function.Consumer;

/** 主动防御球筒：右键打开球/火药槽界面，佩戴在 Curios 时自动拦截来袭弹射物。 */
public class ActiveDefenseBallTubeItem extends Item {

    private static final Set<String> ALLOWED_ENCHANTMENT_PATHS = Set.of(
            "unbreaking", "mending", "vanishing_curse", "binding_curse", "multishot", "quick_charge");

    private final int barrels;

    public ActiveDefenseBallTubeItem(Properties properties, int barrels) {
        super(properties);
        this.barrels = barrels;
    }

    public int barrels() {
        return this.barrels;
    }

    public static boolean isAllowedEnchantmentKey(String key) {
        if (key == null || key.isEmpty()) {
            return false;
        }
        int colon = key.indexOf(':');
        String path = colon >= 0 ? key.substring(colon + 1) : key;
        return ALLOWED_ENCHANTMENT_PATHS.contains(path);
    }

    @Override
    public boolean supportsEnchantment(ItemStack stack, Holder<Enchantment> enchantment) {
        return enchantment.is(net.minecraft.world.item.enchantment.Enchantments.UNBREAKING)
                || enchantment.is(net.minecraft.world.item.enchantment.Enchantments.MENDING)
                || enchantment.is(net.minecraft.world.item.enchantment.Enchantments.VANISHING_CURSE)
                || enchantment.is(net.minecraft.world.item.enchantment.Enchantments.BINDING_CURSE)
                || enchantment.is(net.minecraft.world.item.enchantment.Enchantments.MULTISHOT)
                || enchantment.is(net.minecraft.world.item.enchantment.Enchantments.QUICK_CHARGE);
    }

    public static int computeSlotCap(int baseMaxPerSlot, boolean hasMultishot) {
        return ActiveDefenseSlotCap.computeSlotCap(baseMaxPerSlot, hasMultishot);
    }

    public static boolean hasMultishot(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return false;
        }
        var ench = stack.getOrDefault(
                net.minecraft.core.component.DataComponents.ENCHANTMENTS,
                net.minecraft.world.item.enchantment.ItemEnchantments.EMPTY);
        for (var entry : ench.entrySet()) {
            if (entry.getKey().is(net.minecraft.world.item.enchantment.Enchantments.MULTISHOT)
                    && entry.getIntValue() > 0) {
                return true;
            }
        }
        return false;
    }

    public static int maxSlotStackOf(ItemStack stack) {
        return computeSlotCap(Config.activeDefenseMaxSlotStack(), hasMultishot(stack));
    }
    public static int quickChargeLevel(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return 0;
        }
        var ench = stack.getOrDefault(
                net.minecraft.core.component.DataComponents.ENCHANTMENTS,
                net.minecraft.world.item.enchantment.ItemEnchantments.EMPTY);
        for (var entry : ench.entrySet()) {
            if (entry.getKey().is(net.minecraft.world.item.enchantment.Enchantments.QUICK_CHARGE)) {
                return Math.max(0, entry.getIntValue());
            }
        }
        return 0;
    }

    public static ActiveDefenseAutoReloadState autoReloadState(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return ActiveDefenseAutoReloadState.EMPTY;
        }
        return stack.getOrDefault(ModComponents.ACTIVE_DEFENSE_AUTO_RELOAD.get(),
                ActiveDefenseAutoReloadState.EMPTY);
    }

    public static void setAutoReloadState(ItemStack stack, ActiveDefenseAutoReloadState state) {
        if (stack == null || stack.isEmpty()) {
            return;
        }
        stack.set(ModComponents.ACTIVE_DEFENSE_AUTO_RELOAD.get(),
                state == null ? ActiveDefenseAutoReloadState.EMPTY : state);
    }

    public static void recordRecentBallTemplate(ItemStack tubeStack, ItemStack ball) {
        if (tubeStack == null || tubeStack.isEmpty() || ball == null || ball.isEmpty()) {
            return;
        }
        ActiveDefenseAutoReloadState state = autoReloadState(tubeStack);
        setAutoReloadState(tubeStack, state.withRecordedTemplate(ball));
    }
    public static boolean isTube(ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.getItem() instanceof ActiveDefenseBallTubeItem;
    }

    public static ActiveDefenseTubeContents contents(ItemStack stack) {
        if (stack == null || stack.isEmpty() || !(stack.getItem() instanceof ActiveDefenseBallTubeItem tube)) {
            return ActiveDefenseTubeContents.empty(1);
        }
        ActiveDefenseTubeContents stored = stack.get(ModComponents.ACTIVE_DEFENSE_TUBE_CONTENTS.get());
        if (stored == null || stored.barrels() != tube.barrels) {
            return ActiveDefenseTubeContents.empty(tube.barrels);
        }
        return stored;
    }

    public static void setContents(ItemStack stack, ActiveDefenseTubeContents contents) {
        if (stack == null || stack.isEmpty() || !(stack.getItem() instanceof ActiveDefenseBallTubeItem)) {
            return;
        }
        stack.set(ModComponents.ACTIVE_DEFENSE_TUBE_CONTENTS.get(), contents);
    }

    public static int ammoPairsOf(ItemStack stack) {
        return contents(stack).ammoPairs();
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!(stack.getItem() instanceof ActiveDefenseBallTubeItem tube)) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer) {
            serverPlayer.openMenu(new SimpleMenuProvider(
                            (id, inventory, p) -> new ActiveDefenseTubeMenu(id, inventory, hand, tube.barrels),
                            Component.translatable("container.rotation_craft.active_defense_tube")),
                    buf -> {
                        buf.writeByte(hand.ordinal());
                        buf.writeVarInt(tube.barrels);
                    });
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                Consumer<Component> tooltip, TooltipFlag flag) {
        tooltip.accept(Component.translatable("tooltip.rotation_craft.active_defense.ammo", ammoPairsOf(stack))
                .withStyle(ChatFormatting.GRAY));
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        if (!slotChanged && oldStack != null && newStack != null
                && oldStack.getItem() == newStack.getItem()) {
            return false;
        }
        return super.shouldCauseReequipAnimation(oldStack, newStack, slotChanged);
    }
}
