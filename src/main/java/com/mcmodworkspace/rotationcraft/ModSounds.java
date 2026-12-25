package com.mcmodworkspace.rotationcraft;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** 本模组自定义音效（体积写在 sounds.json 里，调用时音量传 1.0F）。 */
public final class ModSounds {

    private ModSounds() {
    }

    public static final DeferredRegister<SoundEvent> SOUNDS =
            DeferredRegister.create(Registries.SOUND_EVENT, RotationCraft.MOD_ID);

    public static final DeferredHolder<SoundEvent, SoundEvent> PLAYER_ANNIHILATE =
            SOUNDS.register("player_annihilate", () -> SoundEvent.createVariableRangeEvent(
                    Identifier.fromNamespaceAndPath(RotationCraft.MOD_ID, "player_annihilate")));

public static final DeferredHolder<SoundEvent, SoundEvent> BALL_TUBE_FIRE =
            SOUNDS.register("ball_tube_fire", () -> SoundEvent.createVariableRangeEvent(
                    Identifier.fromNamespaceAndPath(RotationCraft.MOD_ID, "ball_tube_fire")));

public static final DeferredHolder<SoundEvent, SoundEvent> BALL_AIRBURST =
            SOUNDS.register("ball_airburst", () -> SoundEvent.createVariableRangeEvent(
                    Identifier.fromNamespaceAndPath(RotationCraft.MOD_ID, "ball_airburst")));

    public static void register(IEventBus bus) {
        SOUNDS.register(bus);
    }
}
