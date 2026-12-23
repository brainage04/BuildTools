package io.github.brainage04.buildtools.feedback;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.brainage04.buildtools.feedback.FeedbackSession.EnumOutcome;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.Test;

final class FeedbackSessionTest {
    private final FeedbackClipboard clipboard = new FeedbackClipboard();
    private final AtomicLong nanos = new AtomicLong();
    private final FeedbackSession session = new FeedbackSession(this.clipboard, this.nanos::get);

    @Test
    void messageWithoutAPendingPromptIsOrdinaryChat() {
        assertEquals(EnumOutcome.NOT_PENDING, this.session.submit("hello server"));

        assertTrue(this.clipboard.isEmpty());
        assertFalse(this.session.hasPending());
    }

    @Test
    void messageAnswersThePendingPromptAndDisarmsIt() {
        this.session.prompt("1 2 3");
        assertTrue(this.session.hasPending());
        assertEquals("1 2 3", this.session.pendingCoords());

        assertEquals(EnumOutcome.ADDED, this.session.submit("  the wall is crooked  "));

        assertEquals(List.of("- 1 2 3: the wall is crooked"), this.clipboard.entries());
        assertFalse(this.session.hasPending());
        assertNull(this.session.pendingCoords());
        this.nanos.addAndGet(FeedbackSession.BURST_WINDOW_NANOS + 1);
        assertEquals(EnumOutcome.NOT_PENDING, this.session.submit("next message is ordinary chat"));
        assertEquals(1, this.clipboard.size());
    }

    @Test
    void cancelSkipsThePromptWithoutAddingAnEntryInAnyCase() {
        for (final String word : List.of("cancel", "CANCEL", "Cancel", "  cancel  ")) {
            this.session.prompt("1 2 3");

            assertEquals(EnumOutcome.CANCELLED, this.session.submit(word), word);

            assertFalse(this.session.hasPending(), word);
        }
        assertTrue(this.clipboard.isEmpty());
    }

    @Test
    void cancelInsideAFeedbackSentenceIsFeedback() {
        this.session.prompt("1 2 3");

        assertEquals(EnumOutcome.ADDED, this.session.submit("cancel the second window"));

        assertEquals(List.of("- 1 2 3: cancel the second window"), this.clipboard.entries());
    }

    @Test
    void selectingAgainReplacesThePendingPrompt() {
        this.session.prompt("1 2 3");
        this.session.prompt("1 2 3 to 4 5 6");

        assertEquals("1 2 3 to 4 5 6", this.session.pendingCoords());
        assertEquals(EnumOutcome.ADDED, this.session.submit("range note"));

        assertEquals(List.of("- 1 2 3 to 4 5 6: range note"), this.clipboard.entries());
    }

    @Test
    void cancelPromptReportsWhetherOneWasPending() {
        assertFalse(this.session.cancel());

        this.session.prompt("1 2 3");

        assertTrue(this.session.cancel());
        assertFalse(this.session.hasPending());
        assertEquals(EnumOutcome.NOT_PENDING, this.session.submit("hello"));
    }

    @Test
    void entriesAccumulateAcrossPromptsAndUndoAndClearEditThem() {
        this.session.prompt("1 1 1");
        this.session.submit("a");
        this.session.prompt("2 2 2");
        this.session.submit("b");
        this.session.prompt("3 3 3");
        this.session.submit("c");

        assertEquals("- 1 1 1: a\n- 2 2 2: b\n- 3 3 3: c", this.clipboard.copyPayload());

        this.clipboard.removeLast();
        assertEquals("- 1 1 1: a\n- 2 2 2: b", this.clipboard.copyPayload());

        this.clipboard.clear();
        assertEquals("", this.clipboard.copyPayload());
        assertFalse(this.session.hasPending());
    }
}
