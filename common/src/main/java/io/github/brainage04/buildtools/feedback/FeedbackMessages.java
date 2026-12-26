package io.github.brainage04.buildtools.feedback;

import io.github.brainage04.buildtools.BuildTools;
import io.github.brainage04.buildtools.BuildToolsCommand;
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
            " in chat, or type '" + FeedbackSession.CANCEL_WORD + "' to skip.";

    /** The question after every wand selection. */
    public static Component prompt(final String coords) {
        return labelled(
                Component.literal(PROMPT_PREFIX + coords + PROMPT_SUFFIX)
                        .withStyle(ChatFormatting.WHITE));
    }

    /** {@code Added (#N) [Copy All] [Undo] [Clear]}, each bracketed label a click action. */
    public static Component added(final int count) {
        return labelled(Component.literal("Added (#" + count + ")").withStyle(ChatFormatting.GREEN))
                .append(" ")
                .append(
                        action(
                                COPY_ALL_LABEL,
                                BuildToolsCommand.COPY,
                                "Copy every feedback entry to the clipboard"))
                .append(" ")
                .append(
                        action(
                                UNDO_LABEL,
                                BuildToolsCommand.UNDO,
                                "Remove the last feedback entry"))
                .append(" ")
                .append(
                        action(
                                CLEAR_LABEL,
                                BuildToolsCommand.CLEAR,
                                "Remove every feedback entry"));
    }

    public static Component skipped() {
        return labelled(Component.literal("Feedback skipped").withStyle(ChatFormatting.WHITE));
    }

    public static Component copied(final int count) {
        return labelled(
                Component.literal("Copied " + plural(count, "feedback entry", "feedback entries"))
                        .withStyle(ChatFormatting.GREEN));
    }

    public static Component empty() {
        return labelled(
                Component.literal("No feedback entries yet").withStyle(ChatFormatting.WHITE));
    }

    public static Component undone(final int remaining) {
        return labelled(
                Component.literal("Removed the last feedback entry (" + remaining + " left)")
                        .withStyle(ChatFormatting.GREEN));
    }

    public static Component cleared(final int removed) {
        return labelled(
                Component.literal(
                                "Cleared " + plural(removed, "feedback entry", "feedback entries"))
                        .withStyle(ChatFormatting.GREEN));
    }

    /** One line per entry, numbered from 1: {@code #1 - X Y Z: text}. */
    public static Component list(final List<String> entries) {
        final MutableComponent list =
                labelled(Component.literal("Feedback entries:").withStyle(ChatFormatting.GRAY));
        for (int index = 0; index < entries.size(); index++) {
            final String entry = entries.get(index);
            final int text =
                    entry.indexOf(FeedbackClipboard.TEXT_SEPARATOR)
                            + FeedbackClipboard.TEXT_SEPARATOR.length();
            list.append(
                            Component.literal("\n#" + (index + 1) + " " + entry.substring(0, text))
                                    .withStyle(ChatFormatting.GRAY))
                    .append(
                            Component.literal(entry.substring(text))
                                    .withStyle(ChatFormatting.WHITE));
        }
        return list;
    }

    private static MutableComponent labelled(final Component message) {
        return Component.empty()
                .append(
                        Component.literal("[" + BuildTools.MOD_NAME + "] ")
                                .withStyle(ChatFormatting.GRAY))
                .append(message);
    }

    private static MutableComponent action(
            final String label, final String subcommand, final String hover) {
        return Component.literal(label)
                .withStyle(
                        style ->
                                style.withColor(ChatFormatting.AQUA)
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
