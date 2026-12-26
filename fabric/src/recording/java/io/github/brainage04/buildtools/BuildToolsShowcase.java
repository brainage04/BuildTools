package io.github.brainage04.buildtools;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.brainage04.minecraftmodconventions.ClientGameTestCommands;
import io.github.brainage04.minecraftmodconventions.ClientGameTestPlayerActions;
import io.github.brainage04.minecraftmodconventions.ClientGameTestRecorder;
import io.github.brainage04.minecraftmodconventions.ClientGameTestServers;
import io.github.brainage04.minecraftmodconventions.ClientGameTestStages;
import io.github.brainage04.minecraftmodconventions.ClientGameTestTyping;
import io.github.brainage04.minecraftmodconventions.ClientGameTestWaits;
import java.util.Set;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestDedicatedServerContext;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/**
 * The showcase film: a builder measures the frame of a hut on a dedicated server.
 *
 * <p>A click without the wand breaks the corner first, then the same click with the wand copies it.
 */
@SuppressWarnings("UnstableApiUsage") // Fabric's client GameTest API is experimental
public final class BuildToolsShowcase {
    // The vignette starts fully dark on joining and fades by 1% a tick (Hud.java:1057).
    private static final int VIGNETTE_FADE_TICKS = 300;
    private static final int LOAD_TIMEOUT_TICKS = 2400;
    private static final int RENDER_IDLE_TICKS = 40;

    /** A moved entity slides into place over three client ticks. */
    private static final int SCENE_SETTLE_TICKS = 8;

    private static final int SCENE_START_TICKS = 6;
    private static final int CHAT_OPEN_TICKS = 4;

    /** The camera has come down and stands still. */
    private static final int SNEAK_TICKS = 14;

    private static final int READ_TICKS = 25;
    private static final int TURN_TICKS = 12;
    private static final int PASTED_TICKS = 14;
    private static final int RESULT_TICKS = 3;
    private static final double SIDE_DISTANCE = 50.0D;
    private static final int PILLAR_HEIGHT = 3;
    private static final double EYE_HEIGHT = 1.62D;
    private static final float NORTH = 180.0F;
    private static final float LOOK_DOWN = 15.0F;

    /** Over the frame at the sky, away from every block. */
    private static final float LOOK_UP = -8.0F;

    private static final int HAND_SLOT = 1;
    private static final int BRICK_SLOT = 2;

    private static final String NOTE = "Make this pillar taller";

    /** The letters typed before Tab completes the rest. */
    private static final int NOTE_START = 6;

    private final ClientGameTestContext context;
    private final TestDedicatedServerContext server;
    private final int floor;
    private final BlockPos near;
    private final BlockPos far;
    private final BlockPos nearTop;
    private final Vec3 nearSpot;
    private final Vec3 farSpot;
    private final Vec3 viewSpot;

    private BuildToolsShowcase(
            final ClientGameTestContext context,
            final TestDedicatedServerContext server,
            final int floor) {
        this.context = context;
        this.server = server;
        this.floor = floor;
        this.near = new BlockPos(2, floor, 6);
        this.far = new BlockPos(8, floor + PILLAR_HEIGHT - 1, 2);
        this.nearTop = this.near.above(PILLAR_HEIGHT - 1);
        this.nearSpot = new Vec3(3.5D, floor, 9.2D);
        this.farSpot = new Vec3(8.0D, floor, 5.6D);
        this.viewSpot = new Vec3(5.5D, floor, 13.0D);
    }

    public static void run(final ClientGameTestContext context) {
        final int[] floor = new int[1];
        ClientGameTestServers.withDedicatedServer(
                context,
                ClientGameTestServers.flatServerProperties(),
                "BuildTools recording GameTest",
                server ->
                        server.runOnServer(
                                minecraftServer -> {
                                    final ServerLevel level = minecraftServer.overworld();
                                    floor[0] =
                                            level.getHeight(Heightmap.Types.MOTION_BLOCKING, 0, 0);
                                    prepareWorld(minecraftServer);
                                    new BuildToolsShowcase(context, server, floor[0])
                                            .buildFrame(level);
                                }),
                server -> new BuildToolsShowcase(context, server, floor[0]).film());
    }

    private static void prepareWorld(final MinecraftServer server) {
        // film-setting: the whole film is at one time of day
        server.getCommands()
                .performPrefixedCommand(
                        server.createCommandSourceStack().withSuppressedOutput(), "time set noon");
        // film-setting: the whole film is at one time of day
        server.getGameRules().set(GameRules.ADVANCE_TIME, false, server);
        server.getGameRules().set(GameRules.SPAWN_MOBS, false, server);
        server.getGameRules().set(GameRules.RESPAWN_RADIUS, 0, server);
        server.getGameRules().set(GameRules.LOCATOR_BAR, false, server);
    }

    /** A plank floor with a log pillar at each corner. */
    private void buildFrame(final ServerLevel level) {
        for (int x = this.near.getX(); x <= this.far.getX(); x++) {
            for (int z = this.far.getZ(); z <= this.near.getZ(); z++) {
                final boolean corner =
                        (x == this.near.getX() || x == this.far.getX())
                                && (z == this.near.getZ() || z == this.far.getZ());
                level.setBlockAndUpdate(
                        new BlockPos(x, this.floor - 1, z), Blocks.OAK_PLANKS.defaultBlockState());
                for (int y = 0; y < PILLAR_HEIGHT; y++) {
                    level.setBlockAndUpdate(
                            new BlockPos(x, this.floor + y, z),
                            (corner ? Blocks.OAK_LOG : Blocks.AIR).defaultBlockState());
                }
            }
        }
    }

    private void film() {
        // A chunk is first drawn when the camera turns to it, which would show in a scene.
        for (final Direction side : Direction.Plane.HORIZONTAL) {
            ClientGameTestPlayerActions.lookAt(
                    this.context,
                    this.nearSpot.add(
                            side.getStepX() * SIDE_DISTANCE,
                            EYE_HEIGHT,
                            side.getStepZ() * SIDE_DISTANCE));
            ClientGameTestWaits.waitForWholeView(
                    this.context, RENDER_IDLE_TICKS, LOAD_TIMEOUT_TICKS);
        }
        this.context.waitTicks(VIGNETTE_FADE_TICKS);
        this.scene(
                "without",
                "Without the wand",
                "A click breaks the corner you wanted to measure",
                player -> {
                    player.setGameMode(GameType.CREATIVE);
                    player.getInventory().clearContent();
                    this.place(player, this.nearSpot, this.near);
                },
                () -> {
                    this.clickBlock(this.near, InputConstants.MOUSE_BUTTON_LEFT);
                    this.checkBlock(this.near, false);
                });
        this.scene(
                "wand",
                "Take the wand",
                "/buildtools wand puts it in your hand",
                player -> this.place(player, this.nearSpot, this.near),
                () -> {
                    this.command("buildtools wand");
                    this.context.waitTicks(RESULT_TICKS);
                    check(
                            this.context.computeOnClient(
                                    client ->
                                            WandUtil.isWand(
                                                    client.player.getMainHandItem(), false)),
                            "The command must give the wand");
                });
        this.scene(
                "corners",
                "Mark both corners",
                "Left-click one corner and right-click the other, and nothing breaks",
                player -> this.place(player, this.nearSpot, this.near),
                () -> {
                    ClientGameTestStages.allowWalk(
                            this.context, "The corners are farther apart than the player reaches");
                    ClientGameTestStages.allowTurn(
                            this.context, "The player looks at each corner to click it");
                    this.clickBlock(this.near, InputConstants.MOUSE_BUTTON_LEFT);
                    this.checkClipboard(text(this.near));
                    this.checkBlock(this.near, true);
                    this.rest(READ_TICKS);
                    ClientGameTestPlayerActions.turnTowards(
                            this.context, this.farSpot.add(0.0D, EYE_HEIGHT, 0.0D), TURN_TICKS);
                    ClientGameTestPlayerActions.walkTo(this.context, this.farSpot, 0.4D);
                    ClientGameTestPlayerActions.turnTowards(
                            this.context, Vec3.atCenterOf(this.far), TURN_TICKS);
                    this.clickBlock(this.far, InputConstants.MOUSE_BUTTON_RIGHT);
                    this.checkClipboard(this.range());
                });
        this.scene(
                "feedback",
                "Note it down",
                "After a click, your next chat message is a note on that spot, and only you see it",
                player -> this.place(player, this.farSpot, this.far),
                () -> {
                    this.clickBlock(this.far, InputConstants.MOUSE_BUTTON_RIGHT);
                    this.rest(READ_TICKS);
                    this.typeNote(NOTE, false);
                });
        this.scene(
                "again",
                "Same note again",
                "It suggests your earlier notes, and Tab completes them",
                player -> this.place(player, this.nearSpot, this.nearTop),
                () -> {
                    ClientGameTestStages.allowSetting(
                            this.context, "autoSuggestions", "The mod suggests earlier notes");
                    this.showSuggestions(true);
                    this.clickBlock(this.nearTop, InputConstants.MOUSE_BUTTON_LEFT);
                    this.typeNote(NOTE.substring(0, NOTE_START), true);
                    this.showSuggestions(false);
                });
        this.scene(
                "copy",
                "Copy every note",
                "/buildtools copy puts the whole list on your clipboard",
                player -> this.place(player, this.viewSpot),
                () -> {
                    this.command("buildtools copy");
                    this.context.waitTicks(RESULT_TICKS);
                    final String copied =
                            this.context.computeOnClient(
                                    client -> client.keyboardHandler.getClipboard());
                    check(
                            copied.lines().filter(line -> line.endsWith(": " + NOTE)).count() == 2,
                            "Both notes must be copied, found " + copied);
                    // The next scene pastes coordinates, so they go back on the clipboard.
                    this.context.runOnClient(
                            client -> client.keyboardHandler.setClipboard(this.range()));
                });
        this.scene(
                "paste",
                "Already copied",
                "Paste the coordinates in chat, a command or anywhere else",
                player -> this.place(player, this.viewSpot),
                () -> {
                    this.openChat();
                    ClientGameTestStages.allowInstantText(
                            this.context, this.range(), "The player pastes the coordinates");
                    // The GameTest's key presses carry no Ctrl, so the clipboard's text goes in
                    // here.
                    this.context
                            .getInput()
                            // film-setting: a paste arrives at once
                            .typeChars(
                                    this.context.computeOnClient(
                                            client -> client.keyboardHandler.getClipboard()));
                    this.rest(PASTED_TICKS);
                    this.context.getInput().pressKey(InputConstants.KEY_RETURN);
                    ClientGameTestCommands.awaitChat(this.context, this.range());
                });
        this.scene(
                "clear",
                "Start over",
                "Sneak and right-click the air, or use /buildtools deselect",
                player -> this.place(player, this.viewSpot, NORTH, LOOK_UP),
                () -> {
                    this.context.getInput().holdShift();
                    this.rest(SNEAK_TICKS);
                    ClientGameTestPlayerActions.click(this.context, options -> options.keyUse);
                    this.rest(RESULT_TICKS);
                    this.context.getInput().releaseShift();
                });
        this.scene(
                "mode",
                "Wand mode",
                "Press M and your empty hand is the wand",
                player -> {
                    player.getInventory()
                            .setItem(BRICK_SLOT, new ItemStack(Items.STONE_BRICKS, 64));
                    this.place(player, this.nearSpot, this.nearTop);
                },
                () -> {
                    this.context.getInput().pressKey(options -> options.keyHotbarSlots[HAND_SLOT]);
                    this.rest(SCENE_START_TICKS);
                    ClientGameTestPlayerActions.click(
                            this.context, options -> BuildTools.TOGGLE_WAND_MODE);
                    this.rest(READ_TICKS);
                    this.clickBlock(this.nearTop, InputConstants.MOUSE_BUTTON_LEFT);
                    this.checkClipboard(text(this.nearTop));
                    this.checkBlock(this.nearTop, true);
                });
        this.scene(
                "build",
                "Keep building",
                "In wand mode every other item still works as usual",
                player -> this.place(player, this.nearSpot, this.near),
                () -> {
                    this.context.getInput().pressKey(options -> options.keyHotbarSlots[BRICK_SLOT]);
                    this.rest(SCENE_START_TICKS);
                    this.clickBlock(this.near, InputConstants.MOUSE_BUTTON_RIGHT);
                    this.checkClipboard(text(this.nearTop));
                    this.server.runOnServer(
                            minecraftServer ->
                                    check(
                                            minecraftServer
                                                    .overworld()
                                                    .getBlockState(this.near.south())
                                                    .is(Blocks.STONE_BRICKS),
                                            "The bricks must be placed"));
                });
    }

    /** Types a note into chat letter by letter, completes it with Tab if asked, and sends it. */
    private void typeNote(final String typed, final boolean complete) {
        ClientGameTestStages.hold(
                () -> {
                    this.openChat();
                    ClientGameTestTyping.type(this.context, typed);
                    this.context.waitTicks(READ_TICKS);
                    if (complete) {
                        ClientGameTestStages.allowInstantText(
                                this.context, NOTE, "Tab completes the earlier note");
                        this.context.getInput().pressKey(InputConstants.KEY_TAB);
                        this.context.waitTicks(READ_TICKS);
                    }
                    this.context.getInput().pressKey(InputConstants.KEY_RETURN);
                });
        ClientGameTestCommands.awaitChat(this.context, "Added");
    }

    private void clickBlock(final BlockPos pos, final int button) {
        ClientGameTestPlayerActions.requireLookingAtBlock(this.context, pos);
        ClientGameTestPlayerActions.clickMouse(this.context, button);
        this.context.waitTicks(RESULT_TICKS);
    }

    private void checkClipboard(final String expected) {
        final String copied =
                this.context.computeOnClient(client -> client.keyboardHandler.getClipboard());
        check(copied.equals(expected), "Expected " + expected + " copied, found " + copied);
    }

    private void checkBlock(final BlockPos pos, final boolean stands) {
        this.server.runOnServer(
                minecraftServer ->
                        check(
                                minecraftServer.overworld().getBlockState(pos).is(Blocks.OAK_LOG)
                                        == stands,
                                "The log at " + pos + (stands ? " must stay" : " must break")));
    }

    private String range() {
        return text(this.near) + " to " + text(this.far);
    }

    private static String text(final BlockPos pos) {
        return pos.getX() + " " + pos.getY() + " " + pos.getZ();
    }

    /** One scene: puts everything in place off camera, then films {@code play} as one stage. */
    private void scene(
            final String name,
            final String title,
            final String subtitle,
            final Consumer<ServerPlayer> setup,
            final Runnable play) {
        this.server.runOnServer(minecraftServer -> setup.accept(player(minecraftServer)));
        this.context.waitTicks(SCENE_SETTLE_TICKS);
        ClientGameTestWaits.waitForWholeView(this.context, RENDER_IDLE_TICKS, LOAD_TIMEOUT_TICKS);
        ClientGameTestCommands.clearChat(this.context);

        final String id = "buildtools." + name;
        ClientGameTestStages.markStage(id);
        ClientGameTestRecorder.showStep(this.context, id, title, subtitle);
        ClientGameTestStages.allowNewStart(
                this.context, "Each scene starts within reach of the corner it needs");
        play.run();
        ClientGameTestStages.endStage(this.context, id);
    }

    private void command(final String command) {
        ClientGameTestStages.hold(() -> ClientGameTestCommands.typeCommand(this.context, command));
    }

    private void showSuggestions(final boolean shown) {
        this.context.runOnClient(
                // film-setting: only the scene about suggestions shows them
                client -> client.options.autoSuggestions().set(shown));
    }

    private void openChat() {
        this.context.getInput().pressKey(options -> options.keyChat);
        this.context.waitForScreen(ChatScreen.class);
        this.context.waitTicks(CHAT_OPEN_TICKS);
    }

    private void rest(final int ticks) {
        ClientGameTestStages.hold(this.context, ticks);
    }

    private void place(final ServerPlayer player, final Vec3 position) {
        this.place(player, position, NORTH, LOOK_DOWN);
    }

    /** Looks at the block before the scene starts, so the camera stays still in it. */
    private void place(final ServerPlayer player, final Vec3 position, final BlockPos target) {
        final Vec3 way = Vec3.atCenterOf(target).subtract(position.add(0.0D, EYE_HEIGHT, 0.0D));
        this.place(
                player,
                position,
                (float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG) - 90.0F,
                (float) (-Mth.atan2(way.y, way.horizontalDistance()) * Mth.RAD_TO_DEG));
    }

    private void place(
            final ServerPlayer player, final Vec3 position, final float yaw, final float pitch) {
        this.buildFrame(player.level());
        player.teleportTo(
                player.level(), position.x, position.y, position.z, Set.of(), yaw, pitch, true);
        player.setDeltaMovement(Vec3.ZERO);
    }

    private static ServerPlayer player(final MinecraftServer server) {
        return server.getPlayerList().getPlayers().getFirst();
    }

    private static void check(final boolean condition, final String failure) {
        if (!condition) {
            throw new AssertionError(failure);
        }
    }
}
