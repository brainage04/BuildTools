package io.github.brainage04.buildtools;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Function;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Difficulty;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Plays the wand in a real NeoForge client, which has no client GameTest framework. The steps run
 * on their own thread, and {@code :neoforge:runClientGameTest} looks for the pass line in the log.
 */
@EventBusSubscriber(modid = BuildTools.MOD_ID, value = Dist.CLIENT)
public final class BuildToolsNeoForgeClientGameTest {
    private static final Logger LOGGER = LoggerFactory.getLogger("BuildTools GameTest");
    private static final String WORLD = "buildtools-client-gametest";
    private static final int STEP_TICKS = 5;
    private static final int WORLD_TICKS = 40;
    private static final int TIMEOUT_SECONDS = 30;
    private static final BlockPos BLOCK_A = new BlockPos(0, 99, 0);
    private static final BlockPos CHEST = new BlockPos(1, 99, 0);
    private static final BlockPos SKY = new BlockPos(0, 120, 0);

    private static final AtomicLong TICKS = new AtomicLong();
    private static boolean worldRequested;
    private static boolean started;

    private BuildToolsNeoForgeClientGameTest() {}

    @SubscribeEvent
    public static void tick(final ClientTickEvent.Post event) {
        if (!Boolean.getBoolean("minecraftmodconventions.neoForgeClientGameTest")) {
            return;
        }
        TICKS.incrementAndGet();
        final Minecraft client = Minecraft.getInstance();
        if (!worldRequested && client.gui.screen() != null) {
            worldRequested = true;
            createWorld(client);
        }
        if (!started && client.player != null && client.gui.screen() == null) {
            started = true;
            Thread.ofVirtual().name(WORLD).start(() -> run(client));
        }
    }

    private static void createWorld(final Minecraft client) {
        client.createWorldOpenFlows()
                .createFreshLevel(
                        WORLD,
                        new LevelSettings(
                                "BuildTools GameTest",
                                GameType.CREATIVE,
                                new LevelSettings.DifficultySettings(
                                        Difficulty.PEACEFUL, false, false),
                                true,
                                WorldDataConfiguration.DEFAULT),
                        new WorldOptions(0L, false, false),
                        registries ->
                                registries
                                        .lookupOrThrow(Registries.WORLD_PRESET)
                                        .getOrThrow(WorldPresets.FLAT)
                                        .value()
                                        .createWorldDimensions(),
                        client.gui.screen());
    }

    private static void run(final Minecraft client) {
        try {
            command(client, "setblock 0 99 0 minecraft:stone");
            command(client, "setblock 1 99 0 minecraft:chest");
            command(client, "tp @s 0.5 100.0 0.5 0 90");
            waitTicks(WORLD_TICKS);
            check(
                    "BuildTools / Toggle Wand Mode / key.keyboard.m"
                            .equals(ask(client, c -> keyText())),
                    "the controls screen names the key and its category");
            command(client, "buildtools wand");
            check(
                    WandUtil.isWand(ask(client, c -> c.player.getMainHandItem()), false),
                    "/buildtools wand gives the wand");

            look(client, BLOCK_A);
            click(client, ask(client, c -> c.options.keyAttack));
            check("0 99 0".equals(clipboard(client)), "a left click copies the block");
            check(
                    ask(client, c -> c.level.getBlockState(BLOCK_A).is(Blocks.STONE)),
                    "a left click leaves the block");

            click(client, ask(client, c -> c.options.keyUse));
            check("0 99 0".equals(clipboard(client)), "both corners on one block copy that block");

            look(client, CHEST);
            click(client, ask(client, c -> c.options.keyUse));
            check("0 99 0 to 1 99 0".equals(clipboard(client)), "a right click copies the range");
            check(ask(client, c -> c.gui.screen() == null), "a right click does not open a chest");

            look(client, SKY);
            sneak(client, true);
            click(client, ask(client, c -> c.options.keyUse));
            sneak(client, false);
            look(client, CHEST);
            click(client, ask(client, c -> c.options.keyUse));
            check("1 99 0".equals(clipboard(client)), "a sneak click in the air cleared Pos 1");

            ask(client, c -> c.player.getInventory().removeItemNoUpdate(0));
            click(client, BuildTools.TOGGLE_WAND_MODE);
            look(client, BLOCK_A);
            click(client, ask(client, c -> c.options.keyAttack));
            check(
                    "0 99 0 to 1 99 0".equals(clipboard(client)),
                    "wand mode turns an empty hand into the wand");
            check(
                    ask(client, c -> c.level.getBlockState(BLOCK_A).is(Blocks.STONE)),
                    "an empty hand leaves the block in wand mode");

            look(client, SKY);
            sneak(client, true);
            click(client, ask(client, c -> c.options.keyUse));
            sneak(client, false);
            look(client, CHEST);
            click(client, ask(client, c -> c.options.keyUse));
            check(
                    "1 99 0".equals(clipboard(client)),
                    "sneak clicking the air with an empty wand hand clears Pos 1");

            ask(client, c -> c.player.getInventory().add(new ItemStack(Items.BREEZE_ROD)));
            look(client, BLOCK_A);
            click(client, ask(client, c -> c.options.keyUse));
            check(
                    "0 99 0".equals(clipboard(client)),
                    "wand mode turns a plain breeze rod into the wand");

            FeedbackSteps.run(
                    new FeedbackSteps.IClient() {
                        @Override
                        public <T> T ask(final Function<Minecraft, T> question) {
                            return BuildToolsNeoForgeClientGameTest.ask(client, question);
                        }

                        @Override
                        public void waitTicks(final int ticks) {
                            BuildToolsNeoForgeClientGameTest.waitTicks(ticks);
                        }
                    },
                    BLOCK_A);
            LOGGER.info("NEOFORGE_CLIENT_GAMETEST_PASS");
            client.execute(client::stop);
        } catch (Throwable failure) {
            LOGGER.error("BUILDTOOLS_NEOFORGE_CLIENT_GAMETEST_FAIL", failure);
            System.exit(1);
        }
    }

    private static void command(final Minecraft client, final String command) {
        ask(
                client,
                c -> {
                    c.player.connection.sendCommand(command);
                    return true;
                });
        waitTicks(STEP_TICKS);
    }

    private static String keyText() {
        final KeyMapping key = BuildTools.TOGGLE_WAND_MODE;
        return key.getCategory().label().getString()
                + " / "
                + Component.translatable(key.getName()).getString()
                + " / "
                + key.getDefaultKey().getName();
    }

    private static void sneak(final Minecraft client, final boolean down) {
        ask(
                client,
                c -> {
                    c.options.keyShift.setDown(down);
                    return true;
                });
        waitTicks(STEP_TICKS);
    }

    private static void look(final Minecraft client, final BlockPos block) {
        ask(
                client,
                c -> {
                    c.player.lookAt(EntityAnchorArgument.Anchor.EYES, Vec3.atCenterOf(block));
                    return true;
                });
        waitTicks(STEP_TICKS);
    }

    private static void click(final Minecraft client, final KeyMapping key) {
        ask(
                client,
                c -> {
                    KeyMapping.click(key.getKey());
                    return true;
                });
        waitTicks(STEP_TICKS);
    }

    private static String clipboard(final Minecraft client) {
        return ask(client, c -> c.keyboardHandler.getClipboard());
    }

    private static <T> T ask(final Minecraft client, final Function<Minecraft, T> question) {
        try {
            return CompletableFuture.supplyAsync(() -> question.apply(client), client)
                    .get(TIMEOUT_SECONDS, TimeUnit.SECONDS);
        } catch (Exception failure) {
            throw new AssertionError("The client did not answer", failure);
        }
    }

    private static void waitTicks(final int ticks) {
        final long target = TICKS.get() + ticks;
        final long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(TIMEOUT_SECONDS);
        while (TICKS.get() < target) {
            check(System.nanoTime() < deadline, "the client keeps ticking");
            try {
                Thread.sleep(5);
            } catch (InterruptedException interrupted) {
                throw new AssertionError("The test was interrupted", interrupted);
            }
        }
    }

    private static void check(final boolean condition, final String expectation) {
        if (!condition) {
            throw new AssertionError("Expected: " + expectation);
        }
    }
}
