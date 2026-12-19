package com.mcmodworkspace.rotationcraft.mixin.client;

import com.mcmodworkspace.rotationcraft.client.TimeInvertClient;
import net.minecraft.client.multiplayer.ClientCommonPacketListenerImpl;
import net.minecraft.network.DisconnectionDetails;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * 迷失断连提示：服务端踢出时携带 blueCdSlot == -2 哨兵，客户端在 5 秒内
 * 把断连原因替换为「你已迷失」（避免单人服 endOfStream 抢先把画面变成「连接中断」）。
 */
@Mixin(ClientCommonPacketListenerImpl.class)
public class ClientCommonPacketListenerImplMixin {

    @ModifyVariable(method = "createDisconnectScreen", at = @At("HEAD"), argsOnly = true)
    private DisconnectionDetails rotationcraft$overrideLostReason(DisconnectionDetails details) {
        if (TimeInvertClient.consumePendingLost()) {
            return new DisconnectionDetails(Component.translatable("message.rotation_craft.lost"));
        }
        return details;
    }
}