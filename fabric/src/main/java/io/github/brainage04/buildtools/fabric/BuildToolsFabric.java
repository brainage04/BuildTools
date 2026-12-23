package io.github.brainage04.buildtools.fabric;

import io.github.brainage04.buildtools.BuildTools;
import io.github.brainage04.buildtools.BuildToolsCommand;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionResult;

public final class BuildToolsFabric implements ClientModInitializer {
    private static final Identifier WAND_PHASE =
            Identifier.fromNamespaceAndPath(BuildTools.MOD_ID, "wand");

    @Override
    public void onInitializeClient() {
        KeyMappingHelper.registerKeyMapping(BuildTools.TOGGLE_WAND_MODE);
        BuildTools.FEEDBACK.loadHistory(FabricLoader.getInstance().getConfigDir());
        ClientSendMessageEvents.ALLOW_CHAT.register(BuildTools.FEEDBACK::allowChat);
        ClientPlayConnectionEvents.DISCONNECT.register(
                (handler, client) -> BuildTools.FEEDBACK.disconnect());
        ClientTickEvents.END_CLIENT_TICK.register(client -> BuildTools.tick());
        ClientCommandRegistrationCallback.EVENT.register(
                (dispatcher, registryAccess) -> BuildToolsCommand.register(dispatcher));
        LevelRenderEvents.COLLECT_SUBMITS.register(
                context -> BuildTools.RENDERER.submit(context.submitNodeCollector()));
        registerFirst(
                AttackBlockCallback.EVENT,
                (player, level, hand, pos, direction) ->
                        result(BuildTools.WAND.attackBlock(player, level, pos)));
        registerFirst(
                UseBlockCallback.EVENT,
                (player, level, hand, hit) ->
                        result(BuildTools.WAND.useBlock(player, level, hand, hit.getBlockPos())));
        registerFirst(
                UseItemCallback.EVENT,
                (player, level, hand) -> result(BuildTools.WAND.useItem(player, level, hand)));
    }

    /** Lets the wand take a click before any other mod's listener. */
    private static <T> void registerFirst(final Event<T> event, final T listener) {
        event.register(WAND_PHASE, listener);
        event.addPhaseOrdering(WAND_PHASE, Event.DEFAULT_PHASE);
    }

    private static InteractionResult result(final boolean taken) {
        return taken ? InteractionResult.FAIL : InteractionResult.PASS;
    }
}
