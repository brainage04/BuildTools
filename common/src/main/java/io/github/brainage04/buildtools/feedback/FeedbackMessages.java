package io.github.brainage04.buildtools.feedback;

import io.github.brainage04.buildtools.BuildToolsCommand;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;

/** The chat lines of the feedback clipboard, including the clickable actions. */
public enum FeedbackMessages {
    ;

    public static final String COPY_ALL_LABEL = "[Copy All]";
    public static final String UNDO_LABEL = "[Undo]";
    public static final String CLEAR_LABEL = "[Clear]";

    private static final String PROMPT_PREFIX = "Enter your feedback on ";
    private static final String PROMPT_SUFFIX =
            " in chat (or '" + FeedbackSession.CANCEL_WORD + "' to skip):";

    /** The plain text of the prompt printed after every wand selection. */
    public static String promptText(final String coords) {
        return PROMPT_PREFIX + coords + PROMPT_SUFFIX;
    }

    public static Component prompt(final String coords) {
        return Component.literal(PROMPT_PREFIX)
                .withStyle(ChatFormatting.YELLOW)
                .append(Component.literal(coords).withStyle(ChatFormatting.AQUA))
                .append(Component.literal(PROMPT_SUFFIX).withStyle(ChatFormatting.YELLOW));
    }

    /** {@code Added (#N) [Copy All] [Undo] [Clear]}, each bracketed label a click action. */
    public static Component added(final int count) {
        return Component.literal("Added (#" + count + ")")
                .withStyle(ChatFormatting.GREEN)
                .append(" ")
                .append(
                        action(
                                COPY_ALL_LABEL,
                                BuildToolsCommand.COPY,
                                "Copy every feedback entry to the clipboard",
                                ChatFormatting.AQUA))
                .append(" ")
                .append(
                        action(
                                UNDO_LABEL,
                                BuildToolsCommand.UNDO,
                                "Remove the last feedback entry",
                                ChatFormatting.YELLOW))
                .append(" ")
                .append(
                        action(
                                CLEAR_LABEL,
                                BuildToolsCommand.CLEAR,
                                "Remove every feedback entry",
                                ChatFormatting.RED));
    }

    public static Component historyUnreadable(final String file) {
        return Component.literal(
                        "Could not read "
                                + file
                                + ", so earlier feedback is not suggested and new feedback is not remembered")
                .withStyle(ChatFormatting.RED);
    }

    public static Component skipped() {
        return Component.literal("Feedback skipped").withStyle(ChatFormatting.GRAY);
    }

    public static Component copied(final int count) {
        return Component.literal("Copied " + plural(count, "feedback entry", "feedback entries"))
                .withStyle(ChatFormatting.GREEN);
    }

    public static Component empty() {
        return Component.literal("No feedback entries yet").withStyle(ChatFormatting.GRAY);
    }

    public static Component undone(final int remaining) {
        return Component.literal("Removed the last feedback entry (" + remaining + " left)")
                .withStyle(ChatFormatting.YELLOW);
    }

    public static Component cleared(final int removed) {
        return Component.literal("Cleared " + plural(removed, "feedback entry", "feedback entries"))
                .withStyle(ChatFormatting.YELLOW);
    }

    /** One line per entry, numbered from 1: {@code #1 - X Y Z: text}. */
    public static List<String> numberedLines(final List<String> entries) {
        final List<String> lines = new ArrayList<>(entries.size());
        for (int index = 0; index < entries.size(); index++) {
            lines.add("#" + (index + 1) + " " + entries.get(index));
        }
        return lines;
    }

    private static MutableComponent action(
            final String label,
            final String subcommand,
            final String hover,
            final ChatFormatting color) {
        return Component.literal(label)
                .withStyle(
                        style ->
                                style.withColor(color)
                                        .withClickEvent(
                                                new ClickEvent.RunCommand(
                                                        BuildToolsCommand.commandLine(subcommand)))
                                        .withHoverEvent(
                                                new HoverEvent.ShowText(Component.literal(hover))));
    }

    private static String plural(final int count, final String one, final String many) {
        return count + " " + (count == 1 ? one : many);
    }
}
