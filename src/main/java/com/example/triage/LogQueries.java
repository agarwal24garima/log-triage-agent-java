package com.example.triage;

import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * The safety checks and the Cloud Logging filter. Plain Java, so it is unit tested.
 * The service name comes from the model, which got it from a person's message:
 * treat it as untrusted input.
 */
public final class LogQueries {

    public static final int MAX_MINUTES = 120;
    public static final int MAX_ENTRIES = 200;

    private LogQueries() {
    }

    /** Services the agent may look at, from TRIAGE_ALLOWED_SERVICES (comma separated). */
    public static Set<String> allowedServices(String envValue) {
        if (envValue == null || envValue.isBlank()) {
            return Set.of();
        }
        return Arrays.stream(envValue.split(","))
                .map(String::strip)
                .filter(s -> !s.isEmpty())
                .collect(Collectors.toUnmodifiableSet());
    }

    public static void checkArguments(String service, int minutes, Set<String> allowed) {
        if (service == null || !allowed.contains(service)) {
            throw new IllegalArgumentException("Service is not on the allowed list");
        }
        if (minutes < 1 || minutes > MAX_MINUTES) {
            throw new IllegalArgumentException("minutes must be between 1 and " + MAX_MINUTES);
        }
    }

    /** Error entries of one Cloud Run service since a point in time. Call checkArguments first. */
    public static String buildFilter(String service, Instant since) {
        // Plain-text container logs often carry no useful severity,
        // so we also match the words ERROR and Exception in the text.
        return "resource.type=\"cloud_run_revision\""
                + " AND resource.labels.service_name=\"" + service + "\""
                + " AND timestamp>=\"" + since + "\""
                + " AND (severity>=ERROR OR textPayload=~\"ERROR|Exception\")";
    }

    public static Instant since(Instant now, int minutes) {
        return now.minus(Duration.ofMinutes(minutes));
    }
}
