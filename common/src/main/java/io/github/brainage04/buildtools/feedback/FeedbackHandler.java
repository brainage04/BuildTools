package io.github.brainage04.buildtools.feedback;

import io.github.brainage04.buildtools.BuildTools;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;

/**
 * Connects the {@link FeedbackSession} to the game: prints the prompt, swallows the answer typed in
 * chat, remembers it in the {@link FeedbackHistory}, and runs the {@code /buildtools} feedback
 * commands.
 */
public final class FeedbackHandler {
    private static final String FEEDBACK_HISTORY_FILE = "feedback-history.txt";

    private final FeedbackSession session =
            new FeedbackSession(new FeedbackClipboard(), () -> this.ticks);
    private FeedbackHistory history;
    private long ticks;
    private boolean unreadableHistoryShown;

    /** Reads the feedback of earlier sessions, before the first prompt. */
    public void loadHistory(final Path configDir) {
        this.history =
                new FeedbackHistory(
                        configDir.resolve(BuildTools.MOD_ID).resolve(FEEDBACK_HISTORY_FILE));
    }

    public void tick() {
        this.ticks++;
    }

    public void disconnect() {
        this.session.cancel();
    }

    /**
     * The completions of the chat text before the cursor while a feedback prompt waits for its
     * answer, and none otherwise, so ordinary chat keeps the vanilla suggestions.
     */
    public List<FeedbackHistory.Completion> completions(final String typed) {
        return this.session.hasPending() ? this.history.completions(typed) : List.of();
    }

    /** Asks for feedback on the coordinates, replacing a prompt that is still pending. */
    public void promptFor(final String coords) {
        if (!this.history.readable() && !this.unreadableHistoryShown) {
            this.unreadableHistoryShown = true;
            this.sendChat(FeedbackMessages.historyUnreadable(FEEDBACK_HISTORY_FILE));
        }
        this.session.prompt(coords);
        this.sendChat(FeedbackMessages.prompt(coords));
    }

    /** Drops a pending prompt, for example when the selection it asked about is gone. */
    public void cancelPrompt() {
        if (this.session.cancel()) {
            this.sendChat(FeedbackMessages.skipped());
        }
    }

    public void copyAll() {
        final FeedbackClipboard clipboard = this.session.clipboard();
        if (clipboard.isEmpty()) {
            this.sendChat(FeedbackMessages.empty());
            return;
        }
        Minecraft.getInstance().keyboardHandler.setClipboard(clipboard.copyPayload());
        this.sendChat(FeedbackMessages.copied(clipboard.size()));
    }

    public void list() {
        final FeedbackClipboard clipboard = this.session.clipboard();
        if (clipboard.isEmpty()) {
            this.sendChat(FeedbackMessages.empty());
            return;
        }
        for (final String line : FeedbackMessages.numberedLines(clipboard.entries())) {
            this.sendChat(Component.literal(line));
        }
    }

    public void undo() {
        final FeedbackClipboard clipboard = this.session.clipboard();
        if (clipboard.removeLast() == null) {
            this.sendChat(FeedbackMessages.empty());
            return;
        }
        this.sendChat(FeedbackMessages.undone(clipboard.size()));
    }

    public void clear() {
        final int removed = this.session.clipboard().clear();
        if (removed == 0) {
            this.sendChat(FeedbackMessages.empty());
            return;
        }
        this.sendChat(FeedbackMessages.cleared(removed));
    }

    /** Returns false for a message the prompt took, so it never reaches the server. */
    public boolean allowChat(final String message) {
        return switch (this.session.submit(message)) {
            case NOT_PENDING -> true;
            case CANCELLED -> {
                this.sendChat(FeedbackMessages.skipped());
                yield false;
            }
            case ADDED -> {
                this.history.record(Objects.requireNonNull(this.session.lastFeedback()));
                this.sendChat(FeedbackMessages.added(this.session.clipboard().size()));
                yield false;
            }
            case CONTINUED -> {
                this.history.replaceLast(Objects.requireNonNull(this.session.lastFeedback()));
                yield false;
            }
        };
    }

    private void sendChat(final Component message) {
        final LocalPlayer player = Minecraft.getInstance().player;
        if (player != null) {
            player.sendSystemMessage(message);
        }
    }
}
