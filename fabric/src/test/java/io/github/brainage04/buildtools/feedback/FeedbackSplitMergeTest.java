package io.github.brainage04.buildtools.feedback;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.brainage04.buildtools.feedback.FeedbackSession.EnumOutcome;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.TestFactory;

/**
 * A message over 256 characters leaves BrainageCombatCompanion's {@code LongChatSplitter} as
 * several chat messages sent back to back. The fixture holds its real output, so each case checks
 * that the session turns the parts back into the one message that was typed.
 */
final class FeedbackSplitMergeTest {
    private static final String COORDS = "1 2 3";

    private record Case(String message, List<String> chunks) {}

    private static Map<String, Case> loadCases() throws IOException {
        final Map<String, String> messages = new LinkedHashMap<>();
        final Map<String, List<String>> chunks = new LinkedHashMap<>();
        try (InputStream in =
                FeedbackSplitMergeTest.class.getResourceAsStream("real-split-output.tsv")) {
            for (final String line :
                    new String(in.readAllBytes(), StandardCharsets.UTF_8).split("\n")) {
                if (line.startsWith("#") || line.isBlank()) {
                    continue;
                }
                final String[] columns = line.split("\t", 3);
                if (columns[1].equals("message")) {
                    messages.put(columns[0], columns[2]);
                } else {
                    chunks.computeIfAbsent(columns[0], key -> new ArrayList<>()).add(columns[2]);
                }
            }
        }
        final Map<String, Case> cases = new LinkedHashMap<>();
        messages.forEach((name, message) -> cases.put(name, new Case(message, chunks.get(name))));
        return cases;
    }

    @TestFactory
    List<DynamicTest> everyRealSplitComesBackAsTheTypedMessage() throws IOException {
        final List<DynamicTest> tests = new ArrayList<>();
        loadCases()
                .forEach(
                        (name, testCase) ->
                                tests.add(
                                        DynamicTest.dynamicTest(
                                                name, () -> assertMerges(testCase))));
        assertTrue(tests.size() >= 5, "the fixture lost cases");
        return tests;
    }

    private static void assertMerges(final Case testCase) {
        assertTrue(testCase.chunks().size() >= 2, "a case that is not split proves nothing");
        final FeedbackClipboard clipboard = new FeedbackClipboard();
        final FeedbackSession session = new FeedbackSession(clipboard, () -> 0L);
        session.prompt(COORDS);

        assertEquals(EnumOutcome.ADDED, session.submit(testCase.chunks().getFirst()));
        for (final String chunk : testCase.chunks().subList(1, testCase.chunks().size())) {
            assertEquals(
                    EnumOutcome.CONTINUED,
                    session.submit(chunk),
                    "a later part must not reach the server as chat");
        }

        assertEquals(
                List.of(FeedbackClipboard.formatEntry(COORDS, testCase.message())),
                clipboard.entries());
    }
}
