package com.example.triage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

class ErrorGrouperTest {

    @Test
    void groupsByExceptionTypeAndSortsByCount() {
        List<String> lines = List.of(
                "java.lang.IllegalStateException: could not reach the inventory database",
                "ERROR java.lang.IllegalStateException: could not reach the inventory database",
                "java.sql.SQLTransientConnectionException: HikariPool-1 - Connection is not available",
                "java.lang.IllegalStateException: could not reach the inventory database");

        List<ErrorGrouper.Group> groups = ErrorGrouper.group(lines);

        assertEquals(2, groups.size());
        assertEquals("IllegalStateException", groups.get(0).type());
        assertEquals(3, groups.get(0).count());
        assertEquals("could not reach the inventory database", groups.get(0).example());
        assertEquals("SQLTransientConnectionException", groups.get(1).type());
        assertEquals(1, groups.get(1).count());
    }

    @Test
    void linesWithoutAnExceptionAreUnclassified() {
        List<ErrorGrouper.Group> groups = ErrorGrouper.group(List.of("ERROR something went wrong", ""));
        assertEquals(1, groups.size());
        assertEquals(ErrorGrouper.UNCLASSIFIED, groups.get(0).type());
    }

    @Test
    void longExamplesAreShortened() {
        String longText = "x".repeat(500);
        var g = ErrorGrouper.group(List.of("RuntimeException: " + longText)).get(0);
        assertTrue(g.example().length() <= ErrorGrouper.MAX_EXAMPLE_LENGTH + 3);
    }

    @Test
    void formatSaysWhenThereAreNoErrors() {
        assertEquals("No errors found.", ErrorGrouper.format(List.of()));
    }
}
