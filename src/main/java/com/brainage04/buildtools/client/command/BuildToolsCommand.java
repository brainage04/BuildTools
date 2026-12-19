package com.brainage04.buildtools.client.command;

import com.brainage04.buildtools.client.wand.WandHandler;
import com.mojang.brigadier.CommandDispatcher;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import org.jetbrains.annotations.NotNull;

/** Registers {@code /buildtools wand|clear|mode}. */
public final class BuildToolsCommand {
    private final @NotNull WandHandler handler;

    public BuildToolsCommand(final @NotNull WandHandler handler) {
        this.handler = handler;
    }

    public void register() {
        ClientCommandRegistrationCallback.EVENT.register(
                (dispatcher, registryAccess) -> this.build(dispatcher));
    }

    private void build(final @NotNull CommandDispatcher<FabricClientCommandSource> dispatcher) {
        dispatcher.register(
                ClientCommandManager.literal("buildtools")
                        .then(
                                ClientCommandManager.literal("wand")
                                        .executes(
                                                context -> {
                                                    this.handler.giveWand();
                                                    return 1;
                                                }))
                        .then(
                                ClientCommandManager.literal("clear")
                                        .executes(
                                                context -> {
                                                    this.handler.clearSelection();
                                                    return 1;
                                                }))
                        .then(
                                ClientCommandManager.literal("mode")
                                        .executes(
                                                context -> {
                                                    this.handler.toggleWandMode();
                                                    return 1;
                                                })));
    }
}
