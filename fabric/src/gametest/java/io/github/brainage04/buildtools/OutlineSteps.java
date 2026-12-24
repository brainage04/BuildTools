package io.github.brainage04.buildtools;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.NativeImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.util.ARGB;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** The box between the corners once drew its white lines over the corners' own outlines. */
@SuppressWarnings("UnstableApiUsage") // Fabric's client GameTest API is experimental
final class OutlineSteps {
    private static final int GREEN = 0xFF55FF55;
    private static final int RED = 0xFFFF5555;
    private static final int WHITE = 0xFFFFFFFF;
    private static final int COLOUR_TOLERANCE = 48;
    private static final int SAMPLES_PER_EDGE = 20;

    /** The other corner and the box's near lines can cross an edge in the picture. */
    private static final int COLOURED_SAMPLES = 14;

    private static final double DRAWN_SHARE = 0.7;

    private static final int NEARBY_PIXELS = 2;

    private OutlineSteps() {}

    /** Needs the wand in the player's hand and the player at 0.5 100 0.5. */
    static void run(
            final ClientGameTestContext context, final TestSingleplayerContext singleplayer) {
        check(context, singleplayer, "box", new BlockPos(1, 99, 3), new BlockPos(-1, 98, 4));
        check(context, singleplayer, "row", new BlockPos(2, 99, 3), new BlockPos(-1, 99, 3));
    }

    private static void check(
            final ClientGameTestContext context,
            final TestSingleplayerContext singleplayer,
            final String name,
            final BlockPos green,
            final BlockPos red) {
        context.runOnClient(client -> BuildTools.WAND.clearSelection());
        click(context, singleplayer, green, InputConstants.MOUSE_BUTTON_LEFT);
        photograph(
                context,
                name + "-one-corner",
                image ->
                        assertBox(
                                context,
                                image,
                                green,
                                red,
                                false,
                                name + ": no box with one corner"));
        click(context, singleplayer, red, InputConstants.MOUSE_BUTTON_RIGHT);
        photograph(
                context,
                name,
                image -> {
                    assertOutline(context, image, green, GREEN, name + ": the green corner");
                    assertOutline(context, image, red, RED, name + ": the red corner");
                    assertBox(context, image, green, red, true, name + ": the white box");
                });
    }

    /** Clicks a block and removes it, because it would hide the edges behind it. */
    private static void click(
            final ClientGameTestContext context,
            final TestSingleplayerContext singleplayer,
            final BlockPos block,
            final int button) {
        final String place = block.getX() + " " + block.getY() + " " + block.getZ();
        singleplayer.getServer().runCommand("setblock " + place + " minecraft:stone");
        context.waitTicks(5);
        context.getInput().lookAt(block);
        context.waitTicks(5);
        context.getInput().pressMouse(button);
        context.waitTicks(5);
        singleplayer.getServer().runCommand("setblock " + place + " minecraft:air");
        context.waitTicks(5);
    }

    private static void photograph(
            final ClientGameTestContext context,
            final String name,
            final Consumer<NativeImage> check) {
        context.getInput().lookAt(0.0F, 35.0F);
        // film-setting: the hand and the hotbar would cover the outlines in this test picture
        context.runOnClient(client -> client.gui.hud.toggle());
        context.waitTicks(2);
        final Path picture = context.takeScreenshot("buildtools-selection-" + name);
        try (InputStream input = Files.newInputStream(picture);
                NativeImage image = NativeImage.read(input)) {
            check.accept(image);
        } catch (IOException failure) {
            throw new AssertionError("Expected a readable screenshot at " + picture, failure);
        }
        // film-setting: the hand and the hotbar would cover the outlines in this test picture
        context.runOnClient(client -> client.gui.hud.toggle());
    }

    /** Looks for white between the corners, on the box's own edges. */
    private static void assertBox(
            final ClientGameTestContext context,
            final NativeImage image,
            final BlockPos green,
            final BlockPos red,
            final boolean drawn,
            final String name) {
        final AABB box = AABB.encapsulatingFullBlocks(green, red);
        final AABB greenCorner = new AABB(green);
        final AABB redCorner = new AABB(red);
        int white = 0;
        int samples = 0;
        for (int edge = 0; edge < 12; edge++) {
            for (int sample = 1; sample < SAMPLES_PER_EDGE; sample++) {
                final Vec3 share = pointOnEdge(edge, (double) sample / SAMPLES_PER_EDGE);
                final Vec3 point =
                        box.getMinPosition()
                                .add(
                                        share.x * box.getXsize(),
                                        share.y * box.getYsize(),
                                        share.z * box.getZsize());
                if (greenCorner.distanceToSqr(point) == 0.0
                        || redCorner.distanceToSqr(point) == 0.0) {
                    continue;
                }
                samples++;
                if (isColoured(context, image, point, WHITE)) {
                    white++;
                }
            }
        }
        if (drawn ? white < samples * DRAWN_SHARE : white > 0) {
            throw new AssertionError(
                    "Expected " + name + ", but " + white + " of " + samples + " points are white");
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
            int coloured = 0;
            for (int sample = 1; sample < SAMPLES_PER_EDGE; sample++) {
                final Vec3 point =
                        origin.add(pointOnEdge(edge, (double) sample / SAMPLES_PER_EDGE));
                if (isColoured(context, image, point, colour)) {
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

    /** A point on one of the 12 edges of the cube from 0 0 0 to 1 1 1. */
    private static Vec3 pointOnEdge(final int edge, final double along) {
        final int first = edge & 1;
        final int second = (edge >> 1) & 1;
        return switch (edge / 4) {
            case 0 -> new Vec3(along, first, second);
            case 1 -> new Vec3(first, along, second);
            default -> new Vec3(first, second, along);
        };
    }

    private static boolean isColoured(
            final ClientGameTestContext context,
            final NativeImage image,
            final Vec3 point,
            final int colour) {
        final Vec3 screen =
                context.computeOnClient(client -> client.gameRenderer.projectPointToScreen(point));
        return hasColour(
                image,
                (int) ((screen.x + 1.0) / 2.0 * image.getWidth()),
                (int) ((1.0 - screen.y) / 2.0 * image.getHeight()),
                colour);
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
