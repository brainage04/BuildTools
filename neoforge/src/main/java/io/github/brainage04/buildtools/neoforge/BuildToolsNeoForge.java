package io.github.brainage04.buildtools.neoforge;

import io.github.brainage04.buildtools.BuildTools;
import io.github.brainage04.buildtools.BuildToolsCommand;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.client.event.ClientChatEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent;
import net.neoforged.neoforge.common.NeoForge;

@Mod(value = BuildTools.MOD_ID, dist = Dist.CLIENT)
public final class BuildToolsNeoForge {
    public BuildToolsNeoForge(final IEventBus modBus) {
        modBus.addListener(
                RegisterKeyMappingsEvent.class,
                event -> event.register(BuildTools.TOGGLE_WAND_MODE));
        BuildTools.FEEDBACK.loadHistory(FMLPaths.CONFIGDIR.get());
        NeoForge.EVENT_BUS.addListener(
                ClientChatEvent.class,
                event -> {
                    if (!BuildTools.FEEDBACK.allowChat(event.getMessage())) {
                        event.setCanceled(true);
                    }
                });
        NeoForge.EVENT_BUS.addListener(
                ClientPlayerNetworkEvent.LoggingOut.class,
                event -> BuildTools.FEEDBACK.disconnect());
        NeoForge.EVENT_BUS.addListener(ClientTickEvent.Post.class, event -> BuildTools.tick());
        NeoForge.EVENT_BUS.addListener(
                RegisterClientCommandsEvent.class,
                event -> BuildToolsCommand.register(event.getDispatcher()));
        NeoForge.EVENT_BUS.addListener(
                SubmitCustomGeometryEvent.class,
                event -> BuildTools.RENDERER.submit(event.getSubmitNodeCollector()));
        NeoForge.EVENT_BUS.addListener(
                EventPriority.HIGHEST,
                InputEvent.InteractionKeyMappingTriggered.class,
                BuildToolsNeoForge::onClick);
    }

    /**
     * Runs before the game acts on the click. A cancelled {@code PlayerInteractEvent} would still
     * send the click to the server.
     */
    private static void onClick(final InputEvent.InteractionKeyMappingTriggered event) {
        final Minecraft minecraft = Minecraft.getInstance();
        if (takes(event, minecraft.player, minecraft.hitResult)) {
            event.setSwingHand(false);
            event.setCanceled(true);
        }
    }

    private static boolean takes(
            final InputEvent.InteractionKeyMappingTriggered event,
            final LocalPlayer player,
            final HitResult hit) {
        final InteractionHand hand = event.getHand();
        if (hit instanceof BlockHitResult block && hit.getType() == HitResult.Type.BLOCK) {
            if (event.isAttack()) {
                return BuildTools.WAND.attackBlock(player, player.level(), block.getBlockPos());
            }
            return event.isUseItem()
                    && BuildTools.WAND.useBlock(player, player.level(), hand, block.getBlockPos());
        }
        return event.isUseItem() && BuildTools.WAND.useItem(player, player.level(), hand);
    }
}
