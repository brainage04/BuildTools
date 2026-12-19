package com.brainage04.buildtools.client;

import com.brainage04.buildtools.client.command.BuildToolsCommand;
import com.brainage04.buildtools.client.render.SelectionRenderer;
import com.brainage04.buildtools.client.selection.Selection;
import com.brainage04.buildtools.client.wand.WandHandler;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;

public final class BuildToolsClient implements ClientModInitializer {
    public static final String MOD_ID = "buildtools";

    @Override
    public void onInitializeClient() {
        final Selection selection = new Selection();
        final WandHandler handler = new WandHandler(selection);
        handler.register();
        new SelectionRenderer(selection).register();
        new BuildToolsCommand(handler).register();

        final KeyMapping toggleWandMode =
                KeyMappingHelper.registerKeyMapping(
                        new KeyMapping(
                                "key." + MOD_ID + ".toggle_wand_mode",
                                InputConstants.Type.KEYBOARD,
                                InputConstants.KEY_B,
                                KeyMapping.Category.register(
                                        Identifier.fromNamespaceAndPath(MOD_ID, "general"))));
        ClientTickEvents.END_CLIENT_TICK.register(
                client -> {
                    while (toggleWandMode.consumeClick()) {
                        handler.toggleWandMode();
                    }
                });
    }
}
