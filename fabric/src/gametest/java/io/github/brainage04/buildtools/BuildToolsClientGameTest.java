package io.github.brainage04.buildtools;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.function.Function;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

@SuppressWarnings("UnstableApiUsage") // Fabric's client GameTest API is experimental
public final class BuildToolsClientGameTest implements FabricClientGameTest {
    private static final BlockPos BLOCK_A = new BlockPos(0, 99, 0);
    private static final BlockPos BLOCK_B = new BlockPos(1, 99, 0);
    private static final String BLOCK_A_TEXT = "0 99 0";
    private static final String BLOCK_B_TEXT = "1 99 0";
    private static final String RANGE_TEXT = BLOCK_A_TEXT + " to " + BLOCK_B_TEXT;

    @Override
    public void runTest(final ClientGameTestContext context) {
        final FeedbackSteps.IClient steps =
                new FeedbackSteps.IClient() {
                    @Override
                    public <T> T ask(final Function<Minecraft, T> question) {
                        return context.computeOnClient(question::apply);
                    }

                    @Override
                    public void waitTicks(final int ticks) {
                        context.waitTicks(ticks);
                    }
                };
        try (TestSingleplayerContext singleplayer = context.worldBuilder().create()) {
            singleplayer.getServer().runCommand("gamemode creative @a");
            singleplayer.getServer().runCommand("forceload add 0 0");
            singleplayer.getServer().runCommand("setblock 0 99 0 minecraft:stone");
            singleplayer.getServer().runCommand("setblock 1 99 0 minecraft:stone");
            singleplayer.getServer().runCommand("tp @a 0.5 100.0 0.5 0 90");
            context.waitTicks(20);
            singleplayer.getConnection().waitForChunksRender(true, 200);

            assertDefaultKey(context);
            singleplayer.getServer().runCommand("gamemode survival @a");
            context.waitTicks(5);
            context.runOnClient(client -> client.getConnection().sendCommand("buildtools wand"));
            context.waitTicks(5);
            context.runOnClient(
                    client -> {
                        if (!client.player.getMainHandItem().isEmpty()) {
                            throw new AssertionError(
                                    "Expected no wand in Survival, where the server ignores it.");
                        }
                    });
            singleplayer.getServer().runCommand("gamemode creative @a");
            context.waitTicks(5);
            context.runOnClient(client -> client.getConnection().sendCommand("buildtools wand"));
            context.waitTicks(5);
            assertMainHandWand(context);

            context.getInput().lookAt(BLOCK_A);
            context.waitTicks(5);
            context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
            context.waitTicks(5);
            assertClipboard(context, BLOCK_A_TEXT);
            assertBlock(context, BLOCK_A);

            context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_RIGHT);
            context.waitTicks(5);
            assertClipboard(context, BLOCK_A_TEXT);

            context.getInput().lookAt(BLOCK_B);
            context.waitTicks(5);
            context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_RIGHT);
            context.waitTicks(5);
            assertClipboard(context, RANGE_TEXT);
            assertBlock(context, BLOCK_B);

            context.getInput().lookAt(0.0F, -90.0F);
            context.waitTicks(5);
            context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_RIGHT);
            context.waitTicks(5);
            context.getInput().lookAt(BLOCK_B);
            context.waitTicks(5);
            context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_RIGHT);
            context.waitTicks(5);
            assertClipboard(context, RANGE_TEXT);

            context.getInput().lookAt(0.0F, -90.0F);
            context.waitTicks(5);
            context.getInput().holdShift();
            context.waitTicks(2);
            context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_RIGHT);
            context.getInput().releaseShift();
            context.waitTicks(5);
            context.getInput().lookAt(BLOCK_A);
            context.waitTicks(5);
            context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
            context.waitTicks(5);
            assertClipboard(context, BLOCK_A_TEXT);

            context.runOnClient(
                    client ->
                            client.player
                                    .getInventory()
                                    .setItem(1, new ItemStack(Items.BREEZE_ROD)));
            context.getInput().pressKey(options -> options.keyHotbarSlots[1]);
            context.waitTicks(5);
            context.getInput().lookAt(BLOCK_B);
            context.waitTicks(5);
            context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_RIGHT);
            context.waitTicks(5);
            assertClipboard(context, BLOCK_A_TEXT);
            context.runOnClient(client -> client.player.getInventory().setItem(1, ItemStack.EMPTY));

            context.getInput().pressKey(KeyMapping.get("key.buildtools.toggle_wand_mode"));
            context.waitTicks(5);
            context.getInput().pressKey(options -> options.keyHotbarSlots[1]);
            context.waitTicks(5);
            context.getInput().lookAt(BLOCK_B);
            context.waitTicks(5);
            context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
            context.waitTicks(5);
            assertClipboard(context, BLOCK_B_TEXT);
            assertBlock(context, BLOCK_B);

            context.runOnClient(
                    client ->
                            client.player
                                    .getInventory()
                                    .setItem(1, new ItemStack(Items.BREEZE_ROD)));
            context.waitTicks(5);
            context.getInput().lookAt(BLOCK_A);
            context.waitTicks(5);
            context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_RIGHT);
            context.waitTicks(5);
            assertClipboard(context, BLOCK_B_TEXT + " to " + BLOCK_A_TEXT);

            context.runOnClient(
                    client ->
                            client.player
                                    .getInventory()
                                    .setItem(1, new ItemStack(Items.DIAMOND_PICKAXE)));
            context.waitTicks(5);
            context.getInput().lookAt(BLOCK_B);
            context.waitTicks(5);
            context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
            context.waitTicks(5);
            assertClipboard(context, BLOCK_B_TEXT + " to " + BLOCK_A_TEXT);
            context.runOnClient(
                    client -> {
                        if (!client.level.getBlockState(BLOCK_B).isAir()) {
                            throw new AssertionError(
                                    "Expected a pickaxe to break blocks in wand mode.");
                        }
                        client.player.getInventory().setItem(1, new ItemStack(Items.BREEZE_ROD));
                    });

            FeedbackSteps.run(steps, BLOCK_A);

            context.runOnClient(
                    client -> BuildTools.WAND.attackBlock(client.player, client.level, BLOCK_A));
        }
        try (TestSingleplayerContext nextWorld = context.worldBuilder().create()) {
            nextWorld.getConnection().waitForChunksRender(true, 200);
            FeedbackSteps.assertChatReachesTheServer(steps, "after leaving with a prompt open");
        }
    }

    /** A mistyped category key once showed its raw translation key in the controls screen. */
    private static void assertDefaultKey(final ClientGameTestContext context) {
        final String shown =
                context.computeOnClient(
                        client -> {
                            final KeyMapping key = BuildTools.TOGGLE_WAND_MODE;
                            return key.getCategory().label().getString()
                                    + " / "
                                    + Component.translatable(key.getName()).getString()
                                    + " / "
                                    + key.getDefaultKey().getName();
                        });
        if (!"BuildTools / Toggle Wand Mode / key.keyboard.m".equals(shown)) {
            throw new AssertionError(
                    "Expected Toggle Wand Mode on M under BuildTools in the controls, but found "
                            + shown
                            + ".");
        }
    }

    private static void assertMainHandWand(final ClientGameTestContext context) {
        context.runOnClient(
                client -> {
                    final ItemStack stack = client.player.getMainHandItem();
                    if (!stack.is(Items.BREEZE_ROD)
                            || !stack.getHoverName().getString().equals("BuildTools Wand")
                            || !WandUtil.isWand(stack, false)) {
                        throw new AssertionError(
                                "Expected /buildtools wand to give a tagged Breeze Rod, but got "
                                        + stack.getHoverName().getString()
                                        + ".");
                    }
                });
    }

    private static void assertClipboard(
            final ClientGameTestContext context, final String expected) {
        final String actual =
                context.computeOnClient(client -> client.keyboardHandler.getClipboard());
        if (!expected.equals(actual)) {
            throw new AssertionError(
                    "Expected the clipboard to hold \""
                            + expected
                            + "\", but it holds \""
                            + actual
                            + "\".");
        }
    }

    private static void assertBlock(final ClientGameTestContext context, final BlockPos pos) {
        final boolean stone =
                context.computeOnClient(client -> client.level.getBlockState(pos).is(Blocks.STONE));
        if (!stone) {
            throw new AssertionError(
                    "Expected the wand click to leave the block at "
                            + pos.toShortString()
                            + " intact.");
        }
    }
}
