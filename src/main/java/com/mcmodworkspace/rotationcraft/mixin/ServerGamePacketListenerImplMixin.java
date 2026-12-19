package com.mcmodworkspace.rotationcraft.mixin;

import com.mcmodworkspace.rotationcraft.TimeInvertManager;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * <b>迷失退服播报改写</b>（作者 2026-12-18）：原版 {@code removePlayerFromWorld}
 * 会广播 {@code multiplayer.player.left}；若该玩家因逆流超时 / 越界被判定【迷失】，
 * 把那条广播的参数换成「%s 迷失在时空里」。
 */
@Mixin(ServerGamePacketListenerImpl.class)
public class ServerGamePacketListenerImplMixin {

    @Shadow
    private ServerPlayer player;

    @ModifyArg(
            method = "removePlayerFromWorld",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/server/players/PlayerList;broadcastSystemMessage(Lnet/minecraft/network/chat/Component;Z)V"),
            index = 0,
            require = 0)
    private Component rotationcraft$lostBroadcast(Component original) {
        if (TimeInvertManager.consumeLostFlag(this.player)) {
            return Component.translatable("message.rotation_craft.lost_broadcast",
                    this.player.getDisplayName());
        }
        return original;
    }
}
