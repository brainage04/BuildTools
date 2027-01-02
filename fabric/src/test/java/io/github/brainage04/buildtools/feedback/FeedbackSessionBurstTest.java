package io.github.brainage04.buildtools.feedback;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import io.github.brainage04.buildtools.feedback.FeedbackSession.EnumOutcome;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.Test;

/** The timing and joining rules for the parts of one split message. */
final class FeedbackSessionBurstTest {
    private final AtomicLong clientTick = new AtomicLong();
    private final FeedbackClipboard clipboard = new FeedbackClipboard();
    private final FeedbackSession session =
            new FeedbackSession(this.clipboard, this.clientTick::get);

    @Test
    void aPartInTheSameBurstIsMergedAndNeverSentToTheServer() {
        this.session.prompt("1 2 3");

        assertEquals(EnumOutcome.ADDED, this.session.submit("first part"));
        assertEquals(EnumOutcome.CONTINUED, this.session.submit("second part"));

        assertEquals(List.of("- 1 2 3: first part second part"), this.clipboard.entries());
        assertEquals("first part second part", this.session.lastFeedback());
    }

    @Test
    void aMessageInALaterTickIsOrdinaryChat() {
        this.session.prompt("1 2 3");
        this.session.submit("first part");
        this.clientTick.incrementAndGet();

        assertEquals(EnumOutcome.NOT_PENDING, this.session.submit("a message typed later"));

        assertEquals(List.of("- 1 2 3: first part"), this.clipboard.entries());
        assertNull(this.session.lastFeedback());
    }

    @Test
    void aSkippedPromptAdoptsNoLaterPart() {
        this.session.prompt("1 2 3");
        this.session.submit("one");
        this.session.prompt("4 5 6");
        assertEquals(EnumOutcome.CANCELLED, this.session.submit("cancel"));

        assertEquals(EnumOutcome.NOT_PENDING, this.session.submit("hello"));

        assertEquals(List.of("- 1 2 3: one"), this.clipboard.entries());
    }

    @Test
    void aMessageAnsweringANewPromptIsANewEntryNotAPart() {
        this.session.prompt("1 2 3");
        this.session.submit("one");
        this.session.prompt("4 5 6");

        assertEquals(EnumOutcome.ADDED, this.session.submit("two"));

        assertEquals(List.of("- 1 2 3: one", "- 4 5 6: two"), this.clipboard.entries());
    }

    @Test
    void undoDoesNotLetAnotherPartOverwriteAnOlderNote() {
        this.session.prompt("1 2 3");
        this.session.submit("keep");
        this.session.prompt("4 5 6");
        this.session.submit("discard");
        this.session.undo();

        assertEquals(EnumOutcome.NOT_PENDING, this.session.submit("ordinary chat"));
        assertEquals(List.of("- 1 2 3: keep"), this.clipboard.entries());
    }

    @Test
    void clearingNotesEndsTheBurstButDoesNotCancelANewPrompt() {
        this.session.prompt("1 2 3");
        this.session.submit("discard");
        this.session.clear();
        assertEquals(EnumOutcome.NOT_PENDING, this.session.submit("chat"));

        this.session.prompt("4 5 6");
        this.session.clear();
        assertEquals(EnumOutcome.ADDED, this.session.submit("new"));
        assertEquals(List.of("- 4 5 6: new"), this.clipboard.entries());
    }

    @Test
    void cancellingEndsTheBurst() {
        this.session.prompt("1 2 3");
        this.session.submit("one");
        this.session.cancel();

        assertEquals(EnumOutcome.NOT_PENDING, this.session.submit("two"));
    }
}
