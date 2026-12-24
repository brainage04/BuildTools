package io.github.brainage04.buildtools;

import com.mojang.blaze3d.platform.NativeImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.BlockPos;
import net.minecraft.util.ARGB;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.Vec3;

/** The box between the corners once drew its white lines over the corners' own outlines. */
@SuppressWarnings("UnstableApiUsage") // Fabric's client GameTest API is experimental
final class OutlineSteps {
    private static final int GREEN = 0xFF55FF55;
    private static final int RED = 0xFFFF5555;
    private static final int COLOUR_TOLERANCE = 48;
    private static final int SAMPLES_PER_EDGE = 20;

    /** The other corner and the box's near lines can cross an edge in the picture. */
    private static final int COLOURED_SAMPLES = 14;

    private static final int NEARBY_PIXELS = 2;

    private OutlineSteps() {}

    /** Needs the wand in the player's hand and the player at 0.5 100 0.5. */
    static void run(final ClientGameTestContext context) {
        context.getInput().lookAt(0.0F, 35.0F);
        // film-setting: the hand and the hotbar would cover the outlines in this test picture
        context.runOnClient(client -> client.gui.hud.toggle());
        check(context, "box", new BlockPos(2, 99, 3), new BlockPos(-2, 96, 6));
        check(context, "row", new BlockPos(2, 98, 4), new BlockPos(-2, 98, 4));
        // film-setting: the hand and the hotbar would cover the outlines in this test picture
        context.runOnClient(client -> client.gui.hud.toggle());
    }

    private static void check(
            final ClientGameTestContext context,
            final String name,
            final BlockPos green,
            final BlockPos red) {
        context.runOnClient(
                client -> {
                    BuildTools.WAND.clearSelection();
                    BuildTools.WAND.attackBlock(client.player, client.level, green);
                    BuildTools.WAND.useBlock(
                            client.player, client.level, InteractionHand.MAIN_HAND, red);
                });
        context.waitTicks(2);
        final Path picture = context.takeScreenshot("buildtools-selection-" + name);
        try (InputStream input = Files.newInputStream(picture);
                NativeImage image = NativeImage.read(input)) {
            assertOutline(context, image, green, GREEN, name + ": the green corner");
            assertOutline(context, image, red, RED, name + ": the red corner");
        } catch (IOException failure) {
            throw new AssertionError("Expected a readable screenshot at " + picture, failure);
        }
    }

    private static void assertOutline(
            final ClientGameTestContext context,
            final NativeImage image,
            final BlockPos corner,
            final int colour,
            final String name) {
        final Vec3 origin = Vec3.atLowerCornerOf(corner);
        for (int edge = 0; edge < 12; edge++) {
            final int axis = edge / 4;
            final int first = edge & 1;
            final int second = (edge >> 1) & 1;
            int coloured = 0;
            for (int sample = 1; sample < SAMPLES_PER_EDGE; sample++) {
                final double along = (double) sample / SAMPLES_PER_EDGE;
                final Vec3 point =
                        origin.add(
                                switch (axis) {
                                    case 0 -> new Vec3(along, first, second);
                                    case 1 -> new Vec3(first, along, second);
                                    default -> new Vec3(first, second, along);
                                });
                final Vec3 screen =
                        context.computeOnClient(
                                client -> client.gameRenderer.projectPointToScreen(point));
                final int x = (int) ((screen.x + 1.0) / 2.0 * image.getWidth());
                final int y = (int) ((1.0 - screen.y) / 2.0 * image.getHeight());
                if (hasColour(image, x, y, colour)) {
                    coloured++;
                }
            }
            if (coloured < COLOURED_SAMPLES) {
                throw new AssertionError(
                        "Expected "
                                + name
                                + " to keep its colour on every edge, but edge "
                                + edge
                                + " shows it at "
                                + coloured
                                + " of "
                                + (SAMPLES_PER_EDGE - 1)
                                + " points");
            }
        }
    }

    private static boolean hasColour(
            final NativeImage image, final int x, final int y, final int colour) {
        for (int dx = -NEARBY_PIXELS; dx <= NEARBY_PIXELS; dx++) {
            for (int dy = -NEARBY_PIXELS; dy <= NEARBY_PIXELS; dy++) {
                final int pixel = image.getPixel(x + dx, y + dy);
                if (Math.abs(ARGB.red(pixel) - ARGB.red(colour)) <= COLOUR_TOLERANCE
                        && Math.abs(ARGB.green(pixel) - ARGB.green(colour)) <= COLOUR_TOLERANCE
                        && Math.abs(ARGB.blue(pixel) - ARGB.blue(colour)) <= COLOUR_TOLERANCE) {
                    return true;
                }
            }
        }
        return false;
    }
}
