package io.github.brainage04.buildtools.feedback;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Every feedback text given so far, kept in a text file with one entry per line (oldest first), and
 * the completions it offers for a half-typed text.
 *
 * <p>The file holds one line per time a text was given, so a text given three times counts three.
 * The oldest lines are dropped past {@link #MAX_ENTRIES}.
 */
public final class FeedbackHistory {
    /** The most feedback texts kept: each change rewrites the file. */
    public static final int MAX_ENTRIES = 1000;

    /**
     * The most completions offered. The chat screen's suggestion list shows ten lines
     * (ChatScreen.java:69, {@code suggestionLineLimit}).
     */
    public static final int MAX_COMPLETIONS = 10;

    /** Typing less than this offers nothing: one letter matches almost every entry. */
    public static final int MIN_TYPED_LENGTH = 2;

    /**
     * How much of an earlier text one completion adds after the typed part, to keep the list
     * narrow.
     */
    public static final int MAX_CONTINUATION_LENGTH = 48;

    private static final Logger LOGGER = LogManager.getLogger(FeedbackHistory.class);

    /** What the history replaces the text from {@code replaceFrom} to the cursor with. */
    public record Completion(int replaceFrom, String text) {}

    private static final class Stat {
        private String text;
        private int count;
        private long lastSequence;

        private Stat(final String text) {
            this.text = text;
        }
    }

    private record Candidate(int tier, Stat stat, String completion) {}

    private static final Comparator<Candidate> RANKING =
            Comparator.comparingInt(Candidate::tier)
                    .thenComparing(candidate -> -candidate.stat().count)
                    .thenComparing(candidate -> -candidate.stat().lastSequence);

    private final Path file;
    private final ArrayDeque<String> log = new ArrayDeque<>();
    private final Map<String, Stat> stats = new HashMap<>();
    private long sequence;
    private boolean readable = true;

    /** Reads the history from the file, which may not exist yet. */
    public FeedbackHistory(final Path file) {
        this.file = file;
        if (!Files.exists(file)) {
            return;
        }
        final List<String> lines;
        try {
            lines = Files.readAllLines(file, StandardCharsets.UTF_8);
        } catch (final IOException e) {
            LOGGER.warn("Could not read the feedback history {}, leaving it untouched", file, e);
            this.readable = false;
            return;
        }
        for (final String line : lines) {
            if (!line.isBlank()) {
                this.add(line);
            }
        }
        if (this.trim()) {
            this.save();
        }
    }

    /** False when the file could not be read. It is then never written, so nothing in it is lost. */
    public boolean readable() {
        return this.readable;
    }

    public int size() {
        return this.log.size();
    }

    /** Remembers a feedback text. */
    public void record(final String text) {
        this.add(text);
        this.trim();
        this.save();
    }

    /** Replaces the text recorded last, for a message that turned out to be one part of more. */
    public void replaceLast(final String text) {
        this.remove(this.log.removeLast());
        this.record(text);
    }

    /**
     * The completions of the text before the cursor, best first.
     *
     * <p>An earlier text matches when it starts with the typed text (tier 0) or contains it at the
     * start of a word (tier 1), ignoring case. A tier 0 match ranks above a tier 1 match, then the
     * text given more often, then the one given last. The completion keeps the typed last word as
     * typed, adds up to {@link #MAX_CONTINUATION_LENGTH} characters of the earlier text and ends at
     * a word, so it replaces only the last word and the list stays narrow.
     */
    public List<Completion> completions(final String typed) {
        if (typed.length() < MIN_TYPED_LENGTH) {
            return List.of();
        }
        final int wordStart = lastWordStart(typed);
        final String lastWord = typed.substring(wordStart);
        final List<Candidate> candidates = new ArrayList<>();
        for (final Stat stat : this.stats.values()) {
            final int at = matchIndex(stat.text, typed);
            final int typedEnd = at + typed.length();
            if (at < 0 || typedEnd >= stat.text.length()) {
                continue;
            }
            candidates.add(
                    new Candidate(
                            at == 0 ? 0 : 1, stat, lastWord + continuation(stat.text, typedEnd)));
        }
        candidates.sort(RANKING);
        final List<Completion> completions = new ArrayList<>(MAX_COMPLETIONS);
        final Set<String> seen = new HashSet<>();
        for (final Candidate candidate : candidates) {
            if (seen.add(candidate.completion())) {
                completions.add(new Completion(wordStart, candidate.completion()));
                if (completions.size() == MAX_COMPLETIONS) {
                    break;
                }
            }
        }
        return completions;
    }

    /** The index after the last whitespace, the same word start the chat screen uses. */
    static int lastWordStart(final String text) {
        for (int index = text.length() - 1; index >= 0; index--) {
            if (Character.isWhitespace(text.charAt(index))) {
                return index + 1;
            }
        }
        return 0;
    }

    /** The first index where the typed text starts the text or one of its words, else -1. */
    private static int matchIndex(final String text, final String typed) {
        final int length = typed.length();
        for (int index = 0; index + length <= text.length(); index++) {
            final boolean atWordStart = index == 0 || text.charAt(index - 1) == ' ';
            if (atWordStart && text.regionMatches(true, index, typed, 0, length)) {
                return index;
            }
        }
        return -1;
    }

    private static String continuation(final String text, final int from) {
        int end = Math.min(text.length(), from + MAX_CONTINUATION_LENGTH);
        if (end < text.length()) {
            final int space = text.lastIndexOf(' ', end);
            if (space > from) {
                end = space;
            }
        }
        return text.substring(from, end);
    }

    private void add(final String text) {
        this.log.addLast(text);
        final Stat stat = this.stats.computeIfAbsent(key(text), key -> new Stat(text));
        stat.text = text;
        stat.count++;
        stat.lastSequence = ++this.sequence;
    }

    private void remove(final String text) {
        final String key = key(text);
        final Stat stat = this.stats.get(key);
        if (--stat.count == 0) {
            this.stats.remove(key);
        }
    }

    /** Drops the oldest lines past the limit and returns whether it dropped any. */
    private boolean trim() {
        final boolean over = this.log.size() > MAX_ENTRIES;
        while (this.log.size() > MAX_ENTRIES) {
            this.remove(this.log.removeFirst());
        }
        return over;
    }

    private static String key(final String text) {
        return text.toLowerCase(Locale.ROOT);
    }

    private void save() {
        if (!this.readable) {
            return;
        }
        try {
            Files.createDirectories(this.file.toAbsolutePath().getParent());
            Files.write(this.file, this.log, StandardCharsets.UTF_8);
        } catch (final IOException e) {
            LOGGER.warn("Could not save the feedback history to {}", this.file, e);
        }
    }
}
