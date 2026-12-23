package io.github.brainage04.buildtools.feedback;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import org.junit.jupiter.api.Test;

final class FeedbackMessagesTest {
    @Test
    void promptNamesTheCoordinatesAndTheCancelWord() {
        final String expected =
                "Enter your feedback on 1 2 3 to 4 5 6 in chat (or 'cancel' to skip):";

        assertEquals(expected, FeedbackMessages.promptText("1 2 3 to 4 5 6"));
        assertEquals(expected, FeedbackMessages.prompt("1 2 3 to 4 5 6").getString());
    }

    @Test
    void singleBlockPromptHasNoRange() {
        assertEquals(
                "Enter your feedback on -7 64 12 in chat (or 'cancel' to skip):",
                FeedbackMessages.prompt("-7 64 12").getString());
    }

    @Test
    void confirmationShowsTheCountAndThreeClickableActions() {
        final Component added = FeedbackMessages.added(3);

        assertEquals("Added (#3) [Copy All] [Undo] [Clear]", added.getString());
        assertEquals(
                Map.of(
                        "[Copy All]", "/buildtools copy",
                        "[Undo]", "/buildtools undo",
                        "[Clear]", "/buildtools clear"),
                runCommands(added));
    }

    @Test
    void listLinesAreNumberedFromOne() {
        assertEquals(
                List.of("#1 - 1 1 1: a", "#2 - 2 2 2 to 3 3 3: b"),
                FeedbackMessages.numberedLines(List.of("- 1 1 1: a", "- 2 2 2 to 3 3 3: b")));
        assertEquals(List.of(), FeedbackMessages.numberedLines(List.of()));
    }

    @Test
    void copiedAndClearedCountsAreSingularOrPlural() {
        assertEquals("Copied 1 feedback entry", FeedbackMessages.copied(1).getString());
        assertEquals("Copied 4 feedback entries", FeedbackMessages.copied(4).getString());
        assertEquals("Cleared 1 feedback entry", FeedbackMessages.cleared(1).getString());
        assertEquals("Cleared 2 feedback entries", FeedbackMessages.cleared(2).getString());
    }

    /** Label to command for every sibling of the message that carries a run-command click. */
    private static Map<String, String> runCommands(final Component message) {
        final Map<String, String> commands = new LinkedHashMap<>();
        for (final Component sibling : message.getSiblings()) {
            final ClickEvent click = sibling.getStyle().getClickEvent();
            if (click != null) {
                commands.put(
                        sibling.getString(),
                        assertInstanceOf(ClickEvent.RunCommand.class, click).command());
            }
        }
        return commands;
    }
}
