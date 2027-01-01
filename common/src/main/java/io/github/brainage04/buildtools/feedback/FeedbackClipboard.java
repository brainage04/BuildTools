package io.github.brainage04.buildtools.feedback;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.jetbrains.annotations.Nullable;

/** The in-game feedback buffer: one line per entry, copied to the system clipboard as one text. */
public final class FeedbackClipboard {
    /** Stands between the coordinates of an entry and its text. */
    static final String TEXT_SEPARATOR = ": ";

    private static final String LINE_SEPARATOR = "\n";

    private final List<String> entries = new ArrayList<>();

    /** Formats one entry as {@code "- <coords>: <feedback>"}. */
    public static String formatEntry(final String coords, final String feedback) {
        return "- " + coords + TEXT_SEPARATOR + feedback;
    }

    /** Appends the entry and returns how many entries the buffer holds now. */
    public int add(final String entry) {
        this.entries.add(entry);
        return this.entries.size();
    }

    /** Replaces the last entry, which must exist. */
    public void replaceLast(final String entry) {
        this.entries.set(this.entries.size() - 1, entry);
    }

    /** Removes and returns the last entry, or null when the buffer is empty. */
    public @Nullable String removeLast() {
        return this.entries.isEmpty() ? null : this.entries.removeLast();
    }

    /** Empties the buffer and returns how many entries it held. */
    public int clear() {
        final int removed = this.entries.size();
        this.entries.clear();
        return removed;
    }

    public int size() {
        return this.entries.size();
    }

    public boolean isEmpty() {
        return this.entries.isEmpty();
    }

    /** A read-only view of the entries, oldest first. */
    public List<String> entries() {
        return Collections.unmodifiableList(this.entries);
    }

    /** Every entry on its own line, in the order they were added. */
    public String copyPayload() {
        return String.join(LINE_SEPARATOR, this.entries);
    }
}
