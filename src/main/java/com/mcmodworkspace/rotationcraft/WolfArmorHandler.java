package com.mcmodworkspace.rotationcraft;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** 狼铠 UI 打开、装填期禁站立与狼铠打碎时掉落内部挂载。 */
@EventBusSubscriber(modid = RotationCraft.MOD_ID)
public final class WolfArmorHandler {

    private static final Map<UUID, WolfArmorLoadout> BREAK_SNAPSHOT = new ConcurrentHashMap<>();

    private WolfArmorHandler() {
    }

    public static WolfArmorLoadout loadoutOf(Wolf wolf) {
        if (wolf == null) {
            return WolfArmorLoadout.EMPTY;
        }
        ItemStack armor = wolf.getBodyArmorItem();
        if (armor.isEmpty()) {
            return WolfArmorLoadout.EMPTY;
        }
        return armor.getOrDefault(ModComponents.WOLF_ARMOR_LOADOUT.get(), WolfArmorLoadout.EMPTY);
    }

    public static void saveLoadout(Wolf wolf, WolfArmorLoadout loadout) {
        if (wolf == null) {
            return;
        }
        ItemStack armor = wolf.getBodyArmorItem();
        if (armor.isEmpty()) {
            return;
        }
        armor.set(ModComponents.WOLF_ARMOR_LOADOUT.get(), loadout);
        wolf.setItemSlot(EquipmentSlot.BODY, armor);
    }

    @SubscribeEvent
    public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        if (!(event.getTarget() instanceof Wolf wolf)
                || !(event.getEntity() instanceof Player player)
                || !wolf.isTame() || wolf.getOwner() != player || !wolf.isWearingBodyArmor()) {
            return;
        }
        if (player.isShiftKeyDown()) {
            if (event.getHand() != InteractionHand.MAIN_HAND) {
                return;
            }
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.SUCCESS);
            if (player instanceof ServerPlayer serverPlayer) {
                wolf.setData(ModAttachments.DOG_RELOAD_GAVE_UP.get(), false);
                serverPlayer.openMenu(new SimpleMenuProvider(
                                (windowId, inventory, p) -> new WolfArmorMenu(windowId, inventory, wolf.getId()),
                                net.minecraft.network.chat.Component.translatable("container.rotation_craft.wolf_armor")),
                        buf -> buf.writeVarInt(wolf.getId()));
            }
            return;
        }
        if (wolf.isOrderedToSit()
                && wolf.level().getGameTime() < wolf.getData(ModAttachments.DOG_RELOAD_END_TICK.get())) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.CONSUME);
        }
    }
    @SubscribeEvent
    public static void onLivingDamagePre(LivingDamageEvent.Pre event) {
        if (!(event.getEntity() instanceof Wolf wolf)
                || !(wolf.level() instanceof ServerLevel)
                || !wolf.isTame()) {
            return;
        }
        WolfArmorLoadout loadout = loadoutOf(wolf);
        if (!loadout.isEmpty()) {
            BREAK_SNAPSHOT.put(wolf.getUUID(), loadout);
        }
    }

    @SubscribeEvent
    public static void onLivingDamagePost(LivingDamageEvent.Post event) {
        if (!(event.getEntity() instanceof Wolf wolf)
                || !(wolf.level() instanceof ServerLevel level)) {
            return;
        }
        WolfArmorLoadout snapshot = BREAK_SNAPSHOT.remove(wolf.getUUID());
        if (snapshot == null) {
            return;
        }
        if (wolf.isAlive() && wolf.getBodyArmorItem().isEmpty()) {
            for (int i = 0; i < WolfArmorLoadout.SLOT_COUNT; i++) {
                ItemStack stack = snapshot.get(i);
                if (!stack.isEmpty()) {
                    wolf.spawnAtLocation(level, stack.copy(), 0.2F);
                }
            }
        }
    }
}
