package io.github.brainage04.buildtools;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.brainage04.buildtools.feedback.FeedbackHandler;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;

/** The mod's parts. A loader registers the key and the command, and forwards its events here. */
public final class BuildTools {
    public static final String MOD_ID = "buildtools";
    public static final String MOD_NAME = "BuildTools";
    public static final KeyMapping TOGGLE_WAND_MODE =
            new KeyMapping(
                    "key.buildtools.toggle_wand_mode",
                    InputConstants.Type.KEYBOARD,
                    InputConstants.KEY_M,
                    KeyMapping.Category.register(
                            Identifier.fromNamespaceAndPath(MOD_ID, "general")));

    private static final Selection SELECTION = new Selection();
    public static final FeedbackHandler FEEDBACK = new FeedbackHandler();
    public static final WandHandler WAND = new WandHandler(SELECTION, FEEDBACK);
    public static final SelectionRenderer RENDERER = new SelectionRenderer(SELECTION);

    private BuildTools() {}

    public static void tick() {
        FEEDBACK.tick();
        while (TOGGLE_WAND_MODE.consumeClick()) {
            WAND.toggleWandMode();
        }
    }

    /** Drops every piece of state that belongs to the world being left. */
    public static void disconnect() {
        WAND.reset();
        FEEDBACK.disconnect();
    }
}
