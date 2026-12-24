package io.github.brainage04.buildtools;

import com.mojang.blaze3d.platform.InputConstants;
import java.io.IOException;
import java.nio.file.Files;
import java.util.List;
import java.util.function.Function;
import java.util.stream.IntStream;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.multiplayer.chat.ChatLog;
import net.minecraft.client.multiplayer.chat.LoggedChatMessage;
import net.minecraft.core.BlockPos;

/**
 * The feedback prompt in a real client, on every loader: its answer stays out of the server's chat,
 * a split answer becomes one entry, and earlier feedback completes a half-typed one.
 */
final class FeedbackSteps {
    private static final String NOTE = "the second block should be deepslate";
    private static final String NOTE_START = "the second bl";
    private static final String CHAT = "this goes to the server";

    /** What brainage-combat-companion 1.1.0 sent for one message over the 256-character limit. */
    private static final List<String> SPLIT_PARTS =
            List.of(
                    "centers would i for stairs with block looks path would inset should gap beam"
                            + " above path by looks wall for with the looks beam chimney slabs"
                            + " stairs door should block behind by lantern above should aligns"
                            + " centers stairs wrong block centers stairs somewhere",
                    "door one would block chimney chimney towers lantern");

    private static final int ANSWER_TICKS = 10;

    /** How a loader's test reaches the client thread and waits. */
    interface IClient {
        <T> T ask(Function<Minecraft, T> question);

        void waitTicks(int ticks);
    }

    private final IClient client;

    private FeedbackSteps(final IClient client) {
        this.client = client;
    }

    /** Needs the wand in the player's hand. */
    static void run(final IClient client, final BlockPos block) {
        final FeedbackSteps steps = new FeedbackSteps(client);
        final String entry = "- " + block.getX() + " " + block.getY() + " " + block.getZ() + ": ";
        steps.command("deselect");
        steps.command("clear");

        steps.select(block);
        steps.send(NOTE);
        steps.assertCopied(entry + NOTE);
        steps.send(CHAT);
        final List<String> received = steps.receivedChat();
        check(received.contains(CHAT), "chat without a prompt reaches the server: " + received);
        check(!received.contains(NOTE), "the answer stays out of the server's chat: " + received);

        steps.select(block);
        steps.command("deselect");
        assertChatReachesTheServer(client, "after clearing the selection");

        steps.select(block);
        steps.send(SPLIT_PARTS.toArray(String[]::new));
        final String whole = String.join(" ", SPLIT_PARTS);
        steps.assertCopied(entry + NOTE + "\n" + entry + whole);
        check(
                steps.receivedChat().stream().noneMatch(SPLIT_PARTS::contains),
                "no part of a split answer reaches the server");
        check(whole.equals(steps.history().getLast()), "the history keeps the split answer whole");

        check(NOTE_START.equals(steps.typeAndTab()), "without a prompt Tab completes no feedback");
        steps.select(block);
        final String completed = steps.typeAndTab();
        check(NOTE.equals(completed), "Tab completes earlier feedback, but gave " + completed);
        steps.send("cancel");
        steps.command("undo");
        steps.assertCopied(entry + NOTE);
    }

    static void assertChatReachesTheServer(final IClient client, final String message) {
        final FeedbackSteps steps = new FeedbackSteps(client);
        steps.send(message);
        final List<String> received = steps.receivedChat();
        check(received.contains(message), "the server gets \"" + message + "\": " + received);
    }

    private void select(final BlockPos block) {
        this.client.ask(
                game -> {
                    BuildTools.WAND.clearSelection();
                    return BuildTools.WAND.attackBlock(game.player, game.level, block);
                });
    }

    private void send(final String... messages) {
        this.client.ask(
                game -> {
                    for (final String message : messages) {
                        game.getConnection().sendChat(message);
                    }
                    return null;
                });
        this.client.waitTicks(ANSWER_TICKS);
    }

    private void command(final String subcommand) {
        this.client.ask(
                game -> {
                    // As the clickable [Copy All], [Undo] and [Clear] send it.
                    game.getConnection()
                            .sendUnattendedCommand(
                                    BuildToolsCommand.commandLine(subcommand).substring(1), null);
                    return null;
                });
        this.client.waitTicks(ANSWER_TICKS);
    }

    private void assertCopied(final String expected) {
        this.command("copy");
        final String copied = this.client.ask(game -> game.keyboardHandler.getClipboard());
        check(expected.equals(copied), "\"" + expected + "\" copied, but found \"" + copied + "\"");
    }

    private List<String> receivedChat() {
        return this.client.ask(
                game -> {
                    final ChatLog log = game.getReportingContext().chatLog();
                    return IntStream.rangeClosed(log.start(), log.end())
                            .mapToObj(log::lookup)
                            .filter(LoggedChatMessage.Player.class::isInstance)
                            .map(event -> ((LoggedChatMessage.Player) event).message())
                            .map(message -> message.signedContent())
                            .toList();
                });
    }

    private List<String> history() {
        return this.client.ask(
                game -> {
                    try {
                        return Files.readAllLines(
                                game.gameDirectory
                                        .toPath()
                                        .resolve("config/buildtools/feedback-history.txt"));
                    } catch (IOException failure) {
                        throw new AssertionError("Expected a feedback history", failure);
                    }
                });
    }

    /** Types the start of the note in chat, presses Tab and returns the chat box's text. */
    private String typeAndTab() {
        this.client.ask(
                game -> {
                    game.gui.setScreen(new ChatScreen("", false));
                    return null;
                });
        this.client.waitTicks(2);
        final String text =
                this.client.ask(
                        game -> {
                            final ChatScreen chat = (ChatScreen) game.gui.screen();
                            NOTE_START
                                    .chars()
                                    .forEach(letter -> chat.charTyped(new CharacterEvent(letter)));
                            chat.keyPressed(new KeyEvent(InputConstants.KEY_TAB, 0, 0));
                            final String typed =
                                    chat.children().stream()
                                            .filter(EditBox.class::isInstance)
                                            .map(EditBox.class::cast)
                                            .findFirst()
                                            .orElseThrow()
                                            .getValue();
                            game.gui.setScreen(null);
                            return typed;
                        });
        this.client.waitTicks(2);
        return text;
    }

    private static void check(final boolean condition, final String expectation) {
        if (!condition) {
            throw new AssertionError("Expected: " + expectation);
        }
    }
}
