package com.aurameter;

import com.mojang.brigadier.arguments.LongArgumentType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

public final class AuraCommands {
    private AuraCommands() {}

    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, access, env) -> dispatcher.register(
                Commands.literal("aura")
                        .then(Commands.literal("get").executes(ctx -> {
                            ServerPlayer p = ctx.getSource().getPlayerOrException();
                            long v = AuraManager.get(p);
                            ctx.getSource().sendSuccess(() -> Component.literal("Aura: " + v + " [" + AuraTier.of(v).label + "]"), false);
                            return 1;
                        }))
                        .then(Commands.literal("set")
                                .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                                .then(Commands.argument("amount", LongArgumentType.longArg()).executes(ctx -> {
                                    ServerPlayer p = ctx.getSource().getPlayerOrException();
                                    long v = LongArgumentType.getLong(ctx, "amount");
                                    AuraManager.set(p, v, "Aura Set");
                                    ctx.getSource().sendSuccess(() -> Component.literal("Aura set to " + v), false);
                                    return 1;
                                })))
                        .then(Commands.literal("add")
                                .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                                .then(Commands.argument("amount", LongArgumentType.longArg()).executes(ctx -> {
                                    ServerPlayer p = ctx.getSource().getPlayerOrException();
                                    long v = LongArgumentType.getLong(ctx, "amount");
                                    AuraManager.set(p, AuraManager.get(p) + v, "Aura Added");
                                    ctx.getSource().sendSuccess(() -> Component.literal("Aura now " + AuraManager.get(p)), false);
                                    return 1;
                                })))
                        .then(Commands.literal("reset")
                                .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                                .executes(ctx -> {
                                    ServerPlayer p = ctx.getSource().getPlayerOrException();
                                    AuraManager.set(p, 0, "Aura Reset");
                                    ctx.getSource().sendSuccess(() -> Component.literal("Aura reset to 0"), false);
                                    return 1;
                                }))));
    }
}
