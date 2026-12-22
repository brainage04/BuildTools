package com.brainage04.buildtools;

import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/**
 * Every translation key the Java sources reference must exist in {@code en_us.json}. Vanilla builds
 * a keybind category label as {@code key.category.<namespace>.<path>} ({@code
 * KeyMapping.Category.label()} in 26.3), so a typo such as {@code key.categories.*} shows the raw
 * key in the controls screen.
 */
final class LangCompletenessTest {
    private static final Path REPOSITORY = Path.of("..");
    private static final List<Path> SOURCE_ROOTS =
            List.of(
                    REPOSITORY.resolve("common/src/main/java"),
                    REPOSITORY.resolve("fabric/src/main/java"));
    private static final Path LANG_FILE =
            REPOSITORY.resolve("common/src/main/resources/assets/buildtools/lang/en_us.json");
    private static final String CATEGORY_PREFIX = "key.category.";
    private static final String MISSPELLED_CATEGORY_PREFIX = "key.categories.";

    private static final Pattern STRING_CONSTANT =
            Pattern.compile("static\\s+final\\s+String\\s+(\\w+)\\s*=\\s*([^;]+);");
    private static final Pattern STRING_LITERAL = Pattern.compile("\"((?:[^\"\\\\]|\\\\.)*)\"");
    private static final Pattern IDENTIFIER = Pattern.compile("(?:\\w+\\.)*(\\w+)");
    private static final Pattern IDENTIFIER_CALL =
            Pattern.compile("Identifier\\s*\\.\\s*fromNamespaceAndPath\\s*\\(");

    private static final int MAX_CONSTANT_DEPTH = 8;

    private static final String KEY_MAPPING_CALL = "new\\s+KeyMapping\\s*\\(";
    private static final String CATEGORY_CALL =
            "KeyMapping\\s*\\.\\s*Category\\s*\\.\\s*register\\s*\\(";
    private static final String TRANSLATABLE_CALL = "Component\\s*\\.\\s*translatable\\s*\\(";

    @Test
    void everyReferencedKeyIsTranslated() throws IOException {
        final Map<String, String> sources = readSources();
        final Map<String, String> constants = collectConstants(sources);
        final Set<String> referenced = new TreeSet<>();
        for (final Map.Entry<String, String> source : sources.entrySet()) {
            final String file = source.getKey();
            final String code = source.getValue();
            for (final List<String> args : callArguments(code, KEY_MAPPING_CALL)) {
                referenced.add(resolve(args.get(0), constants, file));
            }
            for (final List<String> args : callArguments(code, CATEGORY_CALL)) {
                referenced.add(categoryKey(args.get(0), constants, file));
            }
            for (final List<String> args : callArguments(code, TRANSLATABLE_CALL)) {
                referenced.add(resolve(args.get(0), constants, file));
            }
        }

        final Set<String> translated = translatedKeys();
        final Set<String> missing = new TreeSet<>(referenced);
        missing.removeAll(translated);
        assertTrue(
                missing.isEmpty(),
                () ->
                        "keys used in "
                                + SOURCE_ROOTS
                                + " but absent from "
                                + LANG_FILE
                                + ": "
                                + missing);
    }

    @Test
    void noMisspelledCategoryKeys() throws IOException {
        final List<String> misspelled = new ArrayList<>();
        for (final String key : translatedKeys()) {
            if (key.startsWith(MISSPELLED_CATEGORY_PREFIX)) {
                misspelled.add(key);
            }
        }
        assertTrue(
                misspelled.isEmpty(),
                () -> "use " + CATEGORY_PREFIX + "<namespace>.<path>, found: " + misspelled);
    }

    private static Set<String> translatedKeys() throws IOException {
        final String json = Files.readString(LANG_FILE, StandardCharsets.UTF_8);
        return new TreeSet<>(JsonParser.parseString(json).getAsJsonObject().keySet());
    }

    private static Map<String, String> readSources() throws IOException {
        final Map<String, String> sources = new HashMap<>();
        for (final Path root : SOURCE_ROOTS) {
            try (Stream<Path> paths = Files.walk(root)) {
                for (final Path path :
                        (Iterable<Path>)
                                paths.filter(p -> p.toString().endsWith(".java"))::iterator) {
                    sources.put(
                            root.relativize(path).toString(),
                            stripComments(Files.readString(path, StandardCharsets.UTF_8)));
                }
            }
        }
        return sources;
    }

    private static Map<String, String> collectConstants(final Map<String, String> sources) {
        final Map<String, String> expressions = new HashMap<>();
        for (final String code : sources.values()) {
            final Matcher matcher = STRING_CONSTANT.matcher(code);
            while (matcher.find()) {
                expressions.put(matcher.group(1), matcher.group(2));
            }
        }
        return expressions;
    }

    /**
     * Resolves {@code "a" + CONST + "b"} to its value, failing on anything not statically known.
     * {@code constants} maps constant names to their initializer expressions.
     */
    private static String resolve(
            final String expression, final Map<String, String> constants, final String where) {
        return resolve(expression, constants, where, 0);
    }

    private static String resolve(
            final String expression,
            final Map<String, String> constants,
            final String where,
            final int depth) {
        final StringBuilder value = new StringBuilder();
        for (final String term : splitTopLevel(expression, '+')) {
            final String trimmed = term.trim();
            final Matcher literal = STRING_LITERAL.matcher(trimmed);
            final Matcher identifier = IDENTIFIER.matcher(trimmed);
            if (literal.matches()) {
                value.append(literal.group(1));
            } else if (depth < MAX_CONSTANT_DEPTH
                    && identifier.matches()
                    && constants.containsKey(identifier.group(1))) {
                value.append(
                        resolve(constants.get(identifier.group(1)), constants, where, depth + 1));
            } else {
                throw new AssertionError(
                        "cannot statically resolve translation key expression '"
                                + expression.trim()
                                + "' in "
                                + where
                                + "; use string literals or static final String constants");
            }
        }
        return value.toString();
    }

    private static String categoryKey(
            final String identifierExpression,
            final Map<String, String> constants,
            final String file) {
        final Matcher call = IDENTIFIER_CALL.matcher(identifierExpression);
        if (!call.find()) {
            throw new AssertionError(
                    "KeyMapping.Category.register in "
                            + file
                            + " must take Identifier.fromNamespaceAndPath(...), got: "
                            + identifierExpression.trim());
        }
        final List<String> args =
                splitTopLevel(balancedArguments(identifierExpression, call.end() - 1), ',');
        if (args.size() != 2) {
            throw new AssertionError("fromNamespaceAndPath needs 2 arguments in " + file);
        }
        return CATEGORY_PREFIX
                + resolve(args.get(0), constants, file)
                + "."
                + resolve(args.get(1), constants, file);
    }

    /**
     * Argument lists of every call matching {@code callRegex} (which ends at the opening paren).
     */
    private static List<List<String>> callArguments(final String code, final String callRegex) {
        final List<List<String>> calls = new ArrayList<>();
        final Matcher matcher = Pattern.compile(callRegex).matcher(code);
        while (matcher.find()) {
            calls.add(splitTopLevel(balancedArguments(code, matcher.end() - 1), ','));
        }
        return calls;
    }

    /** Text between the paren at {@code open} and its matching close paren. */
    private static String balancedArguments(final String code, final int open) {
        int depth = 0;
        for (int i = open; i < code.length(); i++) {
            final char c = code.charAt(i);
            if (c == '"') {
                i = skipString(code, i);
            } else if (c == '(') {
                depth++;
            } else if (c == ')' && --depth == 0) {
                return code.substring(open + 1, i);
            }
        }
        throw new AssertionError("unbalanced parentheses at offset " + open);
    }

    private static List<String> splitTopLevel(final String text, final char separator) {
        final List<String> parts = new ArrayList<>();
        int depth = 0;
        int start = 0;
        for (int i = 0; i < text.length(); i++) {
            final char c = text.charAt(i);
            if (c == '"') {
                i = skipString(text, i);
            } else if (c == '(') {
                depth++;
            } else if (c == ')') {
                depth--;
            } else if (c == separator && depth == 0) {
                parts.add(text.substring(start, i));
                start = i + 1;
            }
        }
        parts.add(text.substring(start));
        return parts;
    }

    /** Index of the closing quote of the string literal starting at {@code open}. */
    private static int skipString(final String text, final int open) {
        int i = open + 1;
        while (text.charAt(i) != '"') {
            i += text.charAt(i) == '\\' ? 2 : 1;
        }
        return i;
    }

    /** Blanks out comments while keeping string literals intact. */
    private static String stripComments(final String code) {
        final StringBuilder out = new StringBuilder(code.length());
        int i = 0;
        while (i < code.length()) {
            final char c = code.charAt(i);
            if (c == '"') {
                final int end = skipString(code, i);
                out.append(code, i, end + 1);
                i = end + 1;
            } else if (code.startsWith("//", i)) {
                while (i < code.length() && code.charAt(i) != '\n') {
                    i++;
                }
            } else if (code.startsWith("/*", i)) {
                final int end = code.indexOf("*/", i + 2);
                i = end < 0 ? code.length() : end + 2;
                out.append(' ');
            } else {
                out.append(c);
                i++;
            }
        }
        return out.toString();
    }
}
