package com.example.triage;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Groups raw error lines by exception type, in plain Java, before the model sees them.
 * Cheaper (far less text), more accurate (exact counts) and easy to unit test.
 */
public final class ErrorGrouper {

    /** One group: the exception type, how many lines had it, and one example message. */
    public record Group(String type, int count, String example) {
    }

    public static final String UNCLASSIFIED = "Unclassified";
    static final int MAX_EXAMPLE_LENGTH = 200;

    // Matches java.lang.IllegalStateException, SQLTransientConnectionException, OutOfMemoryError ...
    private static final Pattern EXCEPTION =
            Pattern.compile("(?:[a-zA-Z_$][\\w$]*\\.)*([A-Z][\\w$]*(?:Exception|Error))\\b");

    private ErrorGrouper() {
    }

    public static List<Group> group(List<String> lines) {
        Map<String, Integer> counts = new LinkedHashMap<>();
        Map<String, String> examples = new LinkedHashMap<>();

        for (String line : lines) {
            if (line == null || line.isBlank()) {
                continue;
            }
            Matcher m = EXCEPTION.matcher(line);
            String type = m.find() ? m.group(1) : UNCLASSIFIED;
            counts.merge(type, 1, Integer::sum);
            examples.putIfAbsent(type, exampleFrom(line, m, type));
        }

        List<Group> groups = new ArrayList<>();
        counts.forEach((type, count) -> groups.add(new Group(type, count, examples.get(type))));
        groups.sort(Comparator.comparingInt(Group::count).reversed().thenComparing(Group::type));
        return groups;
    }

    /** The text after "SomeException: " if present, else the whole line, shortened. */
    private static String exampleFrom(String line, Matcher m, String type) {
        String text = line.strip();
        if (!UNCLASSIFIED.equals(type)) {
            int after = m.end();
            if (after < line.length() && line.charAt(after) == ':') {
                text = line.substring(after + 1).strip();
            }
        }
        text = text.lines().findFirst().orElse("");
        return text.length() > MAX_EXAMPLE_LENGTH ? text.substring(0, MAX_EXAMPLE_LENGTH) + "..." : text;
    }

    /** The short text the model receives. */
    public static String format(List<Group> groups) {
        if (groups.isEmpty()) {
            return "No errors found.";
        }
        StringBuilder sb = new StringBuilder();
        for (Group g : groups) {
            sb.append(String.format("%-34s %4d times   example: %s%n", g.type(), g.count(), g.example()));
        }
        return sb.toString().stripTrailing();
    }
}
