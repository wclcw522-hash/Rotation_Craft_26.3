package com.mcmodworkspace.rotationcraft.mixin.client;

import net.minecraft.client.player.ClientInput;
import net.minecraft.world.phys.Vec2;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * 给 {@code MovementInputUpdateEvent} 里的 WASD 反转用：
 * {@code ClientInput.moveVector} 是 protected 字段，只能通过访问器改。
 */
@Mixin(ClientInput.class)
public interface ClientInputAccessor {

    @Accessor("moveVector")
    void rotationcraft$setMoveVector(Vec2 value);
}
