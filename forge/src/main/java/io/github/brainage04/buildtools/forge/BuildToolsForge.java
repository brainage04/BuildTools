package io.github.brainage04.buildtools.forge;

import io.github.brainage04.buildtools.BuildTools;
import io.github.brainage04.buildtools.BuildToolsCommand;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientChatEvent;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.RegisterClientCommandsEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.fml.loading.FMLPaths;

@Mod(BuildTools.MOD_ID)
public final class BuildToolsForge {
    public BuildToolsForge() {
        if (FMLEnvironment.dist != Dist.CLIENT) {
            return;
        }
        RegisterKeyMappingsEvent.BUS.addListener(
                event -> event.register(BuildTools.TOGGLE_WAND_MODE));
        BuildTools.FEEDBACK.loadHistory(FMLPaths.CONFIGDIR.get());
        ClientChatEvent.BUS.addListener(
                event -> !BuildTools.FEEDBACK.allowChat(event.getMessage()));
        ClientPlayerNetworkEvent.LoggingOut.BUS.addListener(
                event -> BuildTools.FEEDBACK.disconnect());
        TickEvent.ClientTickEvent.Post.BUS.addListener(event -> BuildTools.tick());
        RegisterClientCommandsEvent.BUS.addListener(
                event -> BuildToolsCommand.register(event.getDispatcher()));
        InputEvent.InteractionKeyMappingTriggered.Attack.BUS.addListener(
                Priority.HIGHEST, BuildToolsForge::onAttack);
        InputEvent.InteractionKeyMappingTriggered.UseItem.BUS.addListener(
                Priority.HIGHEST, BuildToolsForge::onUseItem);
    }

    /**
     * Runs before the game acts on the click. A cancelled {@code PlayerInteractEvent} would still
     * send the click to the server.
     */
    private static boolean onAttack(final InputEvent.InteractionKeyMappingTriggered.Attack event) {
        final Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.hitResult instanceof BlockHitResult block
                && minecraft.hitResult.getType() == HitResult.Type.BLOCK
                && BuildTools.WAND.attackBlock(
                        minecraft.player, minecraft.player.level(), block.getBlockPos())) {
            event.setSwingHand(false);
            return true;
        }
        return false;
    }

    private static boolean onUseItem(
            final InputEvent.InteractionKeyMappingTriggered.UseItem event) {
        final Minecraft minecraft = Minecraft.getInstance();
        final LocalPlayer player = minecraft.player;
        final InteractionHand hand = event.getHand();
        final boolean taken;
        if (minecraft.hitResult instanceof BlockHitResult block
                && minecraft.hitResult.getType() == HitResult.Type.BLOCK) {
            taken = BuildTools.WAND.useBlock(player, player.level(), hand, block.getBlockPos());
        } else {
            taken = BuildTools.WAND.useItem(player, player.level(), hand);
        }
        if (taken) {
            event.setSwingHand(false);
            return true;
        }
        return false;
    }
}
