package io.github.brainage04.buildtools.feedback;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.brainage04.buildtools.feedback.FeedbackHistory.Completion;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

final class FeedbackHistoryTest {
    @TempDir private Path directory;

    private Path file;
    private FeedbackHistory history;

    @BeforeEach
    void openHistory() {
        this.file = this.directory.resolve("buildtools").resolve("feedback-history.txt");
        this.history = new FeedbackHistory(this.file);
    }

    private static List<String> texts(final List<Completion> completions) {
        return completions.stream().map(Completion::text).toList();
    }

    @Test
    void completesTheLastWordAndAddsWhatFollowedItBefore() {
        this.history.record("i would round the bottom out");

        assertEquals(
                List.of(new Completion(8, "round the bottom out")),
                this.history.completions("i would ro"));
    }

    @Test
    void anEntryStartingWithTheTypedTextRanksAboveOneThatOnlyContainsIt() {
        this.history.record("same here i would round it off");
        this.history.record("round the bottom out");

        assertEquals(
                List.of("round the bottom out", "round it off"),
                texts(this.history.completions("round")));
    }

    @Test
    void aMatchInsideAnEntryContinuesFromTheMatchedWord() {
        this.history.record("the gaps that slabs leave look wrong");

        assertEquals(List.of("slabs leave look wrong"), texts(this.history.completions("sl")));
        assertEquals(
                List.of("slabs leave look wrong"), texts(this.history.completions("gaps that sl")));
    }

    @Test
    void theTextGivenMoreOftenRanksFirstThenTheOneGivenLast() {
        this.history.record("i would round the bottom");
        this.history.record("i would round the bottom");
        this.history.record("i would round the roof");
        this.history.record("i would round the rim");

        assertEquals(
                List.of("round the bottom", "round the rim", "round the roof"),
                texts(this.history.completions("i would ro")));
    }

    @Test
    void matchesIgnoringCaseAndKeepsTheTypedLastWord() {
        this.history.record("I would round the bottom");

        assertEquals(List.of("RoUnd the bottom"), texts(this.history.completions("i WOULD RoU")));
    }

    @Test
    void identicalTextsThatDifferInCaseCountTogether() {
        this.history.record("Round it");
        this.history.record("round it");
        this.history.record("round the top");

        assertEquals(List.of("round it", "round the top"), texts(this.history.completions("ro")));
    }

    @Test
    void aContinuationEndsAtAWordNearTheLengthLimit() {
        final String tail = "word ".repeat(30).strip();
        this.history.record("begin " + tail);

        final String completion = texts(this.history.completions("begi")).getFirst();

        assertEquals(("begin " + tail).substring(0, completion.length()), completion);
        assertTrue(completion.length() <= 4 + FeedbackHistory.MAX_CONTINUATION_LENGTH);
        assertTrue(completion.endsWith("word"), completion);
    }

    @Test
    void offersNothingForShortTextOrAnEntryThatIsAlreadyTyped() {
        this.history.record("roof");

        assertEquals(List.of(), this.history.completions("r"));
        assertEquals(List.of(), this.history.completions("roof"));
        assertEquals(List.of(), this.history.completions(""));
    }

    @Test
    void offersAtMostTheListLengthOfTheChatScreen() {
        for (int index = 0; index < 25; index++) {
            this.history.record("roof number " + index);
        }

        assertEquals(FeedbackHistory.MAX_COMPLETIONS, this.history.completions("roof").size());
    }

    @Test
    void aNewHistoryOnTheSameFileHasTheEarlierSessionsFeedback() {
        this.history.record("trapdoors should open against the beams");
        this.history.record("trapdoors should open against the beams");
        this.history.record("trapdoors look fine");

        final FeedbackHistory later = new FeedbackHistory(this.file);

        assertEquals(3, later.size());
        assertEquals(
                List.of("trapdoors should open against the beams", "trapdoors look fine"),
                texts(later.completions("trap")));
    }

    @Test
    void replaceLastSwapsTheFirstPartForTheWholeMessageInMemoryAndOnDisk() throws IOException {
        this.history.record("an older entry");
        this.history.record("first part of a long message");
        this.history.replaceLast("first part of a long message and the rest of it");

        assertEquals(
                List.of("an older entry", "first part of a long message and the rest of it"),
                Files.readAllLines(this.file, StandardCharsets.UTF_8));
        assertEquals(
                List.of("first part of a long message and the rest of it"),
                texts(this.history.completions("first")));
    }

    @Test
    void replaceLastRanksAnEarlierRepeatedTextByItsEarlierOccurrence() {
        this.history.record("round the bottom");
        this.history.record("round the roof");
        this.history.record("round the bottom");

        this.history.replaceLast("round the rim");

        assertEquals(
                List.of("round the rim", "round the roof", "round the bottom"),
                texts(this.history.completions("round")));
    }

    @Test
    void replaceLastRestoresTheEarlierOccurrencesSpelling() {
        this.history.record("round THE bottom");
        this.history.record("round the bottom");

        this.history.replaceLast("round the roof");

        assertEquals(
                List.of("round the roof", "round THE bottom"),
                texts(this.history.completions("round")));
    }

    @Test
    void keepsOnlyTheNewestEntriesAndRewritesAnOversizedFile() throws IOException {
        final List<String> lines = new ArrayList<>();
        for (int index = 0; index < FeedbackHistory.MAX_ENTRIES + 5; index++) {
            lines.add("entry " + index);
        }
        Files.createDirectories(this.file.getParent());
        Files.write(this.file, lines, StandardCharsets.UTF_8);

        final FeedbackHistory loaded = new FeedbackHistory(this.file);

        assertEquals(FeedbackHistory.MAX_ENTRIES, loaded.size());
        assertEquals(
                lines.subList(5, lines.size()),
                Files.readAllLines(this.file, StandardCharsets.UTF_8));
        loaded.record("one more");
        assertEquals(FeedbackHistory.MAX_ENTRIES, loaded.size());
    }

    @Test
    void aMissingFileIsAnEmptyHistoryAndTheFirstEntryCreatesIt() throws IOException {
        assertEquals(0, this.history.size());
        assertTrue(Files.notExists(this.file));

        this.history.record("first ever");

        assertEquals(List.of("first ever"), Files.readAllLines(this.file, StandardCharsets.UTF_8));
    }
}
