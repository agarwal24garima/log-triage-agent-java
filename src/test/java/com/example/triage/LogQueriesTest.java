package com.example.triage;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.util.Set;

import org.junit.jupiter.api.Test;

class LogQueriesTest {

    private final Set<String> allowed = Set.of("checkout", "tuning-baseline");

    @Test
    void parsesTheAllowList() {
        assertEquals(Set.of("checkout", "inventory"), LogQueries.allowedServices(" checkout, inventory ,"));
        assertTrue(LogQueries.allowedServices(null).isEmpty());
    }

    @Test
    void rejectsServicesNotOnTheList() {
        assertThrows(IllegalArgumentException.class, () -> LogQueries.checkArguments("payments", 30, allowed));
        assertThrows(IllegalArgumentException.class, () -> LogQueries.checkArguments(null, 30, allowed));
    }

    @Test
    void rejectsTimeWindowsOutsideTheLimit() {
        assertThrows(IllegalArgumentException.class, () -> LogQueries.checkArguments("checkout", 0, allowed));
        assertThrows(IllegalArgumentException.class, () -> LogQueries.checkArguments("checkout", 500, allowed));
        assertDoesNotThrow(() -> LogQueries.checkArguments("checkout", 120, allowed));
    }

    @Test
    void filterTargetsOneCloudRunServiceAndErrorsOnly() {
        String f = LogQueries.buildFilter("checkout", Instant.parse("2026-12-01T10:00:00Z"));
        assertTrue(f.contains("resource.type=\"cloud_run_revision\""));
        assertTrue(f.contains("resource.labels.service_name=\"checkout\""));
        assertTrue(f.contains("timestamp>=\"2026-12-01T10:00:00Z\""));
        assertTrue(f.contains("severity>=ERROR"));
    }
}
