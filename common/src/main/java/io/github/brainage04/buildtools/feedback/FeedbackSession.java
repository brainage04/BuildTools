package io.github.brainage04.buildtools.feedback;

import java.util.function.LongSupplier;
import net.minecraft.SharedConstants;
import org.jetbrains.annotations.Nullable;

/**
 * The pending-prompt state machine in front of a {@link FeedbackClipboard}.
 *
 * <p>Selecting blocks arms the prompt with their coordinates. The next chat message either skips
 * the prompt ({@value #CANCEL_WORD}) or becomes a clipboard entry for those coordinates, and in
 * both cases the prompt is disarmed. Arming again replaces the pending coordinates.
 *
 * <p>BrainageCombatCompanion splits a message longer than {@link SharedConstants#MAX_CHAT_LENGTH}
 * into several chat messages and sends them in one loop. The splitter ends a part at the last space
 * within the limit and drops that space, or ends it at the limit when no space precedes it, and it
 * adds no marker. A message in the same client tick as the last part of an entry is the next part
 * of that entry, because a person cannot send two chat messages that fast: Enter closes the chat
 * screen.
 */
public final class FeedbackSession {
    /** The chat message that skips the pending prompt. */
    public static final String CANCEL_WORD = "cancel";

    /** What a chat message did to the session. */
    public enum EnumOutcome {
        /** No prompt was pending, so the message is ordinary chat. */
        NOT_PENDING,
        /** The prompt was pending and the message skipped it. */
        CANCELLED,
        /** The prompt was pending and the message became a clipboard entry. */
        ADDED,
        /** The message is the next part of the entry just added, and was merged into it. */
        CONTINUED
    }

    private final FeedbackClipboard clipboard;
    private final LongSupplier clientTick;
    private @Nullable String pendingCoords;
    private @Nullable String entryCoords;
    private @Nullable String entryFeedback;
    private @Nullable String entryLastPart;
    private long entryLastPartTick;

    public FeedbackSession(final FeedbackClipboard clipboard, final LongSupplier clientTick) {
        this.clipboard = clipboard;
        this.clientTick = clientTick;
    }

    public FeedbackClipboard clipboard() {
        return this.clipboard;
    }

    /** Arms the prompt for the coordinates, replacing any pending prompt. */
    public void prompt(final String coords) {
        this.pendingCoords = coords;
    }

    public boolean hasPending() {
        return this.pendingCoords != null;
    }

    public @Nullable String pendingCoords() {
        return this.pendingCoords;
    }

    /** Disarms the prompt and returns whether one was pending. */
    public boolean cancel() {
        final boolean wasPending = this.pendingCoords != null;
        this.pendingCoords = null;
        this.endBurst();
        return wasPending;
    }

    // A removed entry cannot accept another part, even on the same tick. Keep any new prompt.
    @Nullable
    String undo() {
        this.endBurst();
        return this.clipboard.removeLast();
    }

    int clear() {
        this.endBurst();
        return this.clipboard.clear();
    }

    private void endBurst() {
        this.entryCoords = null;
        this.entryFeedback = null;
        this.entryLastPart = null;
        this.entryLastPartTick = 0L;
    }

    /**
     * The feedback of the entry the last {@link EnumOutcome#ADDED} or {@link EnumOutcome#CONTINUED}
     * made.
     */
    public @Nullable String lastFeedback() {
        return this.entryFeedback;
    }

    /** Feeds a chat message to the pending prompt. */
    public EnumOutcome submit(final String message) {
        final long now = this.clientTick.getAsLong();
        final String coords = this.pendingCoords;
        if (coords == null) {
            return this.continueEntry(message.strip(), now)
                    ? EnumOutcome.CONTINUED
                    : EnumOutcome.NOT_PENDING;
        }
        final String feedback = message.strip();
        if (CANCEL_WORD.equalsIgnoreCase(feedback)) {
            this.cancel();
            return EnumOutcome.CANCELLED;
        }
        this.pendingCoords = null;
        this.clipboard.add(FeedbackClipboard.formatEntry(coords, feedback));
        this.entryCoords = coords;
        this.entryFeedback = feedback;
        this.entryLastPart = feedback;
        this.entryLastPartTick = now;
        return EnumOutcome.ADDED;
    }

    /** Appends the part to the last entry when it follows the previous part within one burst. */
    private boolean continueEntry(final String part, final long now) {
        final String coords = this.entryCoords;
        final String feedback = this.entryFeedback;
        final String lastPart = this.entryLastPart;
        if (feedback == null || coords == null || lastPart == null) {
            return false;
        }
        if (now != this.entryLastPartTick) {
            this.endBurst();
            return false;
        }
        final boolean brokenInsideWord =
                lastPart.length() == SharedConstants.MAX_CHAT_LENGTH && lastPart.indexOf(' ') < 0;
        final String merged = feedback + (brokenInsideWord ? "" : " ") + part;
        this.clipboard.replaceLast(FeedbackClipboard.formatEntry(coords, merged));
        this.entryFeedback = merged;
        this.entryLastPart = part;
        this.entryLastPartTick = now;
        return true;
    }
}
