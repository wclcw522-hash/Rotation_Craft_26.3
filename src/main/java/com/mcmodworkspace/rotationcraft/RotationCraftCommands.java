package com.mcmodworkspace.rotationcraft;

import com.mojang.brigadier.arguments.BoolArgumentType;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;

/** `/rotation_craft debug <true|false>`：开关词条 100% 触发的调试模式。 */
@EventBusSubscriber(modid = RotationCraft.MOD_ID)
public final class RotationCraftCommands {

    private RotationCraftCommands() {
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("rotation_craft")
                .then(Commands.literal("debug")
                        .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                        .executes(ctx -> {
                            boolean on = RotationCraftDebug.isDebugMode();
                            ctx.getSource().sendSuccess(() -> Component.translatable(
                                    on ? "command.rotation_craft.debug.status_on"
                                            : "command.rotation_craft.debug.status_off"), false);
                            return 1;
                        })
                        .then(Commands.argument("enabled", BoolArgumentType.bool())
                                .executes(ctx -> {
                                    boolean enabled = BoolArgumentType.getBool(ctx, "enabled");
                                    RotationCraftDebug.setDebugMode(enabled);
                                    ctx.getSource().sendSuccess(() -> Component.translatable(
                                            enabled ? "command.rotation_craft.debug.enabled"
                                                    : "command.rotation_craft.debug.disabled"), true);
                                    return 1;
                                })))
                .then(Commands.literal("dismissed")
                        .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                        .executes(ctx -> {
                            boolean on = LostDismissData.isEnabled(ctx.getSource().getLevel());
                            ctx.getSource().sendSuccess(() -> Component.translatable(
                                    on ? "command.rotation_craft.dismissed.status_on"
                                            : "command.rotation_craft.dismissed.status_off"), false);
                            return 1;
                        })
                        .then(Commands.argument("enabled", BoolArgumentType.bool())
                                .executes(ctx -> {
                                    boolean enabled = BoolArgumentType.getBool(ctx, "enabled");
                                    LostDismissData.setEnabled(ctx.getSource().getLevel(), enabled);
            TimeInvertManager.setLostDismissEnabled(enabled);
                                    ctx.getSource().sendSuccess(() -> Component.translatable(
                                            enabled ? "command.rotation_craft.dismissed.enabled"
                                                    : "command.rotation_craft.dismissed.disabled"), true);
                                    return 1;
                                }))));
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        RotationCraftDebug.reset();
    }
}
