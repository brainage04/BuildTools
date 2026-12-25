package io.github.brainage04.buildtools;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.brainage04.minecraftmodconventions.ClientGameTestCommands;
import io.github.brainage04.minecraftmodconventions.ClientGameTestPlayerActions;
import io.github.brainage04.minecraftmodconventions.ClientGameTestScenes;
import io.github.brainage04.minecraftmodconventions.GalleryCamp;
import io.github.brainage04.minecraftmodconventions.GalleryView;
import io.github.brainage04.minecraftmodconventions.NaturalGallery;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.CameraType;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Takes the three store pictures of BuildTools: a hut's frame, measured with the wand. */
@SuppressWarnings("UnstableApiUsage") // Fabric marks its client GameTest API experimental
public final class BuildToolsGallery implements FabricClientGameTest {
    // The place is picked for the clearing-frozen-peak-ring world in gallery-worlds.json. It looks
    // along positive z.
    private static final GalleryView VIEW = new GalleryView(104.5D, 93.0D, 0.5D, 0.0F, 6.0F);

    private static final BlockPos NEAR = new BlockPos(101, 93, 6);
    private static final int WIDTH = 6;
    private static final int DEPTH = 5;
    private static final int HEIGHT = 4;
    private static final BlockPos FAR = NEAR.offset(WIDTH, HEIGHT - 1, DEPTH);

    /** Beside the corner and nearly out of reach, so that most of the house is in the frame. */
    private static final Vec3 NEAR_SPOT = Vec3.atBottomCenterOf(NEAR).add(-2.6D, 0.0D, -3.7D);

    /** Outside the frame, because its beams hide the corner from the inside. */
    private static final Vec3 FAR_SPOT =
            Vec3.atBottomCenterOf(FAR.atY(NEAR.getY())).add(3.0D, 0.0D, -1.0D);

    private static final double EYE_HEIGHT = 1.62D;

    private static final int ACTION_BAR_TICKS = 70;
    private static final int ITEM_NAME_TICKS = 45;
    private static final int RESULT_TICKS = 3;
    private static final double MOB_FREE_DISTANCE = 96.0D;
    private static final String NOTE = "make this twice as tall";

    private NaturalGallery gallery;

    @Override
    public void runTest(final ClientGameTestContext context) {
        // film-setting: no hostile mob walks into a picture
        NaturalGallery.run(
                context, Difficulty.PEACEFUL, BuildToolsGallery::build, this::takePictures);
    }

    private static GalleryView build(final ServerLevel level) {
        for (int x = NEAR.getX() - 1; x <= FAR.getX() + 1; x += 4) {
            for (int z = NEAR.getZ() - 1; z <= FAR.getZ() + 1; z += 4) {
                GalleryCamp.levelGround(
                        level,
                        new BlockPos(x, NEAR.getY(), z),
                        level.getBlockState(BlockPos.containing(VIEW.position()).below()));
            }
        }
        for (final BlockPos pos : BlockPos.betweenClosed(NEAR, FAR)) {
            final boolean edgeX = pos.getX() == NEAR.getX() || pos.getX() == FAR.getX();
            final boolean edgeZ = pos.getZ() == NEAR.getZ() || pos.getZ() == FAR.getZ();
            final boolean beam = pos.getY() == FAR.getY() && (edgeX || edgeZ);
            final Block block =
                    edgeX && edgeZ
                            ? Blocks.OAK_LOG
                            : beam
                                    ? Blocks.STRIPPED_OAK_LOG
                                    : pos.getY() == NEAR.getY() ? Blocks.OAK_PLANKS : Blocks.AIR;
            level.setBlockAndUpdate(pos, block.defaultBlockState());
        }
        return VIEW;
    }

    private void takePictures(final NaturalGallery session) {
        this.gallery = session;
        final ClientGameTestContext context = this.gallery.context();
        this.gallery.onServer(
                viewer -> {
                    viewer.setGameMode(GameType.CREATIVE);
                    viewer.getInventory().clearContent();
                });
        this.gallery.look(VIEW, CameraType.FIRST_PERSON);
        this.gallery.settle();
        ClientGameTestCommands.runCommand(context, "buildtools wand");
        context.waitTicks(ITEM_NAME_TICKS);
        ClientGameTestCommands.clearChat(context);

        this.gallery.onServer(
                viewer ->
                        viewer.level()
                                .getEntitiesOfClass(
                                        Mob.class,
                                        viewer.getBoundingBox().inflate(MOB_FREE_DISTANCE))
                                .forEach(Entity::discard));
        this.click(
                NEAR_SPOT,
                NEAR,
                Vec3.atCenterOf(NEAR).add(0.0D, 0.35D, 0.0D),
                InputConstants.MOUSE_BUTTON_LEFT);
        if (this.gallery.wants("01-first-corner")) {
            ClientGameTestCommands.clearChat(context);
            this.gallery.capture("01-first-corner");
        }
        this.click(FAR_SPOT, FAR, Vec3.atCenterOf(FAR), InputConstants.MOUSE_BUTTON_RIGHT);
        ClientGameTestCommands.clearChat(context);
        final String copied =
                context.computeOnClient(client -> client.keyboardHandler.getClipboard());
        ClientGameTestScenes.require(
                copied.equals(text(NEAR) + " to " + text(FAR)), "Copied " + copied);
        if (this.gallery.wants("02-second-corner")) {
            this.gallery.capture("02-second-corner");
        }

        if (this.gallery.wants("03-notes-for-a-spot") || this.gallery.wants("04-note-saved")) {
            // The coordinates above the hotbar fade first, or the chat covers half of them.
            context.waitTicks(ACTION_BAR_TICKS);
            this.click(FAR_SPOT, FAR, Vec3.atCenterOf(FAR), InputConstants.MOUSE_BUTTON_RIGHT);
            context.waitTicks(ACTION_BAR_TICKS);
            context.setScreen(() -> new ChatScreen(NOTE, false));
            context.waitTicks(RESULT_TICKS);
            if (this.gallery.wants("03-notes-for-a-spot")) {
                this.gallery.capture("03-notes-for-a-spot");
            }
            context.getInput().pressKey(InputConstants.KEY_RETURN);
            ClientGameTestCommands.awaitChat(context, "Added");
            if (this.gallery.wants("04-note-saved")) {
                context.waitTicks(RESULT_TICKS);
                this.gallery.capture("04-note-saved");
            }
            ClientGameTestCommands.clearChat(context);
        }
    }

    private static GalleryView lookingAt(final Vec3 feet, final Vec3 point) {
        final Vec3 eye = feet.add(0.0D, EYE_HEIGHT, 0.0D);
        return new GalleryView(
                feet, GalleryView.yawTowards(eye, point), GalleryView.pitchTowards(eye, point));
    }

    private void click(
            final Vec3 spot, final BlockPos target, final Vec3 aim, final int button) {
        this.move(lookingAt(spot, aim));
        final ClientGameTestContext context = this.gallery.context();
        ClientGameTestPlayerActions.requireLookingAtBlock(context, target);
        ClientGameTestPlayerActions.clickMouse(context, button);
        context.waitTicks(RESULT_TICKS);
    }

    private void move(final GalleryView view) {
        this.gallery.onServer(view::place);
        this.gallery.waitForViewer(view.position());
        this.gallery.look(view, CameraType.FIRST_PERSON);
        this.gallery.context().waitTicks(RESULT_TICKS);
    }

    private static String text(final BlockPos pos) {
        return pos.getX() + " " + pos.getY() + " " + pos.getZ();
    }
}
