package com.example.triage;

import java.util.ArrayList;
import java.util.List;

import com.google.api.gax.paging.Page;
import com.google.cloud.logging.LogEntry;
import com.google.cloud.logging.Logging;
import com.google.cloud.logging.LoggingOptions;

/**
 * Reads at most MAX_ENTRIES matching entries from Cloud Logging.
 * Credentials: Application Default Credentials (your gcloud login locally,
 * the service account on Cloud Run). The project comes from GOOGLE_CLOUD_PROJECT.
 */
public final class CloudLoggingReader {

    private static Logging logging;

    private CloudLoggingReader() {
    }

    private static synchronized Logging client() {
        if (logging == null) {
            logging = LoggingOptions.getDefaultInstance().getService();
        }
        return logging;
    }

    public static List<String> read(String filter) {
        Page<LogEntry> page = client().listLogEntries(
                Logging.EntryListOption.filter(filter),
                Logging.EntryListOption.sortOrder(Logging.SortingField.TIMESTAMP, Logging.SortingOrder.DESCENDING),
                Logging.EntryListOption.pageSize(LogQueries.MAX_ENTRIES));

        List<String> lines = new ArrayList<>();
        // Only the first page: never more than MAX_ENTRIES lines.
        for (LogEntry entry : page.getValues()) {
            if (lines.size() >= LogQueries.MAX_ENTRIES) {
                break;
            }
            Object data = entry.getPayload() == null ? null : entry.getPayload().getData();
            lines.add(String.valueOf(data));
        }
        return lines;
    }
}
