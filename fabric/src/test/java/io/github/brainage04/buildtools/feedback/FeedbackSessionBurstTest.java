package io.github.brainage04.buildtools.feedback;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import io.github.brainage04.buildtools.feedback.FeedbackSession.EnumOutcome;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;
import net.minecraft.SharedConstants;
import org.junit.jupiter.api.Test;

/** The timing and joining rules for the parts of one split message. */
final class FeedbackSessionBurstTest {
    private final AtomicLong nanos = new AtomicLong(1_000_000_000L);
    private final FeedbackClipboard clipboard = new FeedbackClipboard();
    private final FeedbackSession session = new FeedbackSession(this.clipboard, this.nanos::get);

    @Test
    void aPartInTheSameBurstIsMergedAndNeverSentToTheServer() {
        this.session.prompt("1 2 3");

        assertEquals(EnumOutcome.ADDED, this.session.submit("first part"));
        assertEquals(EnumOutcome.CONTINUED, this.session.submit("second part"));

        assertEquals(List.of("- 1 2 3: first part second part"), this.clipboard.entries());
        assertEquals("first part second part", this.session.lastFeedback());
    }

    @Test
    void aPartAfterTheBurstWindowIsOrdinaryChat() {
        this.session.prompt("1 2 3");
        this.session.submit("first part");
        this.nanos.addAndGet(FeedbackSession.BURST_WINDOW_NANOS + 1);

        assertEquals(EnumOutcome.NOT_PENDING, this.session.submit("a message typed later"));

        assertEquals(List.of("- 1 2 3: first part"), this.clipboard.entries());
        assertNull(this.session.lastFeedback());
    }

    @Test
    void aPartExactlyOnTheBurstWindowStillMerges() {
        this.session.prompt("1 2 3");
        this.session.submit("first part");
        this.nanos.addAndGet(FeedbackSession.BURST_WINDOW_NANOS);

        assertEquals(EnumOutcome.CONTINUED, this.session.submit("second part"));
    }

    @Test
    void theWindowRestartsAtEachPartSoALongBurstMerges() {
        this.session.prompt("1 2 3");
        this.session.submit("one");
        final long step = FeedbackSession.BURST_WINDOW_NANOS - 1;
        this.nanos.addAndGet(step);
        assertEquals(EnumOutcome.CONTINUED, this.session.submit("two"));
        this.nanos.addAndGet(step);
        assertEquals(EnumOutcome.CONTINUED, this.session.submit("three"));
        this.nanos.addAndGet(step);
        assertEquals(EnumOutcome.CONTINUED, this.session.submit("four"));

        assertEquals(List.of("- 1 2 3: one two three four"), this.clipboard.entries());
    }

    @Test
    void aPartBrokenInsideAnUnbrokenTokenJoinsWithoutASpace() {
        final String token = "x".repeat(SharedConstants.MAX_CHAT_LENGTH);
        this.session.prompt("1 2 3");
        this.session.submit(token);

        this.session.submit("yy zz");

        assertEquals(List.of("- 1 2 3: " + token + "yy zz"), this.clipboard.entries());
    }

    @Test
    void aFullLengthPartThatHasSpacesWasEndedAtASpaceSoItJoinsWithOne() {
        final String part = "ab ".repeat(SharedConstants.MAX_CHAT_LENGTH / 3) + "a";
        assertEquals(SharedConstants.MAX_CHAT_LENGTH, part.length());
        this.session.prompt("1 2 3");
        this.session.submit(part);

        this.session.submit("next");

        assertEquals(List.of("- 1 2 3: " + part + " next"), this.clipboard.entries());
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
    void cancellingEndsTheBurst() {
        this.session.prompt("1 2 3");
        this.session.submit("one");
        this.session.cancel();

        assertEquals(EnumOutcome.NOT_PENDING, this.session.submit("two"));
    }
}
