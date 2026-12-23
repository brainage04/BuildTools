package io.github.brainage04.buildtools.feedback;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

final class FeedbackClipboardTest {
    @Test
    void entryIsFormattedAsDashCoordsColonFeedback() {
        assertEquals(
                "- 1 2 3: too tall", FeedbackClipboard.formatEntry("1 2 3", "too tall"));
        assertEquals(
                "- 0 99 0 to 1 99 0: wrong block",
                FeedbackClipboard.formatEntry("0 99 0 to 1 99 0", "wrong block"));
    }

    @Test
    void emptyBufferCopiesAnEmptyPayload() {
        final FeedbackClipboard clipboard = new FeedbackClipboard();

        assertTrue(clipboard.isEmpty());
        assertEquals("", clipboard.copyPayload());
    }

    @Test
    void addReturnsTheNewSizeAndKeepsInsertionOrder() {
        final FeedbackClipboard clipboard = new FeedbackClipboard();

        assertEquals(1, clipboard.add("- 1 1 1: a"));
        assertEquals(2, clipboard.add("- 2 2 2: b"));

        assertEquals(List.of("- 1 1 1: a", "- 2 2 2: b"), clipboard.entries());
    }

    @Test
    void multipleEntriesCopyAsOneLineEach() {
        final FeedbackClipboard clipboard = new FeedbackClipboard();
        clipboard.add(FeedbackClipboard.formatEntry("1 1 1", "first"));
        clipboard.add(FeedbackClipboard.formatEntry("2 2 2 to 3 3 3", "second"));
        clipboard.add(FeedbackClipboard.formatEntry("-4 -5 -6", "third"));

        assertEquals(
                "- 1 1 1: first\n- 2 2 2 to 3 3 3: second\n- -4 -5 -6: third",
                clipboard.copyPayload());
    }

    @Test
    void undoRemovesOnlyTheLastEntry() {
        final FeedbackClipboard clipboard = new FeedbackClipboard();
        clipboard.add("- 1 1 1: a");
        clipboard.add("- 2 2 2: b");

        assertEquals("- 2 2 2: b", clipboard.removeLast());

        assertEquals(List.of("- 1 1 1: a"), clipboard.entries());
        assertEquals("- 1 1 1: a", clipboard.copyPayload());
    }

    @Test
    void undoOnAnEmptyBufferRemovesNothing() {
        assertNull(new FeedbackClipboard().removeLast());
    }

    @Test
    void clearEmptiesTheBufferAndReportsHowManyWereRemoved() {
        final FeedbackClipboard clipboard = new FeedbackClipboard();
        clipboard.add("- 1 1 1: a");
        clipboard.add("- 2 2 2: b");

        assertEquals(2, clipboard.clear());

        assertTrue(clipboard.isEmpty());
        assertEquals("", clipboard.copyPayload());
        assertEquals(0, clipboard.clear());
    }

    @Test
    void entriesViewCannotBeUsedToEditTheBuffer() {
        final FeedbackClipboard clipboard = new FeedbackClipboard();
        clipboard.add("- 1 1 1: a");

        assertThrows(UnsupportedOperationException.class, () -> clipboard.entries().clear());
        assertEquals(1, clipboard.size());
    }
}
