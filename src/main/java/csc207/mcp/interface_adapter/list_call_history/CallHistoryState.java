package csc207.mcp.interface_adapter.list_call_history;

import csc207.mcp.use_case.list_call_history.UsageRange;
import java.util.List;

/**
 * Immutable, display-ready snapshot of the Usage page's call history. It holds both ranges, so
 * the page can switch between them without loading again; which range is shown is the page's own
 * state. Whether a request is running is kept by the page binder, not in this snapshot.
 *
 * @param loaded whether the history has been loaded successfully at least once
 * @param errorMessage why the last load failed, or an empty string
 * @param rows recent calls, newest first, already formatted for display
 * @param hourly usage over the last 24 hours
 * @param daily usage over the last 7 days
 */
public record CallHistoryState(boolean loaded, String errorMessage, List<Row> rows,
        RangeUsage hourly, RangeUsage daily) {
    /** Text shown in place of a statistic that has no data. */
    public static final String NO_VALUE = "—";
    /** Smallest axis maximum, so an empty chart still has a scale. */
    public static final int MIN_CHART_MAX = 4;

    /** Copies the rows so the snapshot cannot change and fills in empty ranges. */
    public CallHistoryState {
        errorMessage = errorMessage == null ? "" : errorMessage;
        rows = rows == null ? List.of() : List.copyOf(rows);
        hourly = hourly == null ? RangeUsage.empty("last 24 hours") : hourly;
        daily = daily == null ? RangeUsage.empty("last 7 days") : daily;
    }

    /** Returns the state before anything has been loaded. */
    public static CallHistoryState initial() {
        return new CallHistoryState(false, "", List.of(), null, null);
    }

    /** Returns a copy with {@code message} as the error, keeping the data shown. */
    public CallHistoryState withError(String message) {
        return new CallHistoryState(loaded, message, rows, hourly, daily);
    }

    /** Returns whether the last load failed. */
    public boolean hasError() {
        return !errorMessage.isEmpty();
    }

    /** Returns the usage of {@code range}. */
    public RangeUsage usage(UsageRange range) {
        return switch (range) {
            case HOURLY -> hourly;
            case DAILY -> daily;
        };
    }

    /**
     * Statistics and chart of one range, formatted for display.
     *
     * @param callCount number of calls in the range, or {@code "—"} before the first load
     * @param usageCaption text after the call count, for example {@code "calls in the last 7 days"}
     * @param successRate success rate text such as {@code "92%"}, or {@code "—"} with no calls
     * @param averageLatency average latency text such as {@code "840 ms"}, or {@code "—"}
     * @param statCaption caption under the statistics, for example {@code "over the last 24 hours"}
     * @param bars usage chart bars, oldest first
     * @param chartMax value at the top of the chart's axis; always even and at least 4
     */
    public record RangeUsage(String callCount, String usageCaption, String successRate,
            String averageLatency, String statCaption, List<Bar> bars, int chartMax) {
        /** Copies the bars and fills in missing text. */
        public RangeUsage {
            callCount = callCount == null ? NO_VALUE : callCount;
            usageCaption = usageCaption == null ? "" : usageCaption;
            successRate = successRate == null ? NO_VALUE : successRate;
            averageLatency = averageLatency == null ? NO_VALUE : averageLatency;
            statCaption = statCaption == null ? "" : statCaption;
            bars = bars == null ? List.of() : List.copyOf(bars);
            chartMax = Math.max(chartMax, MIN_CHART_MAX);
        }

        /** Returns a range with no data yet, captioned with {@code period}. */
        static RangeUsage empty(String period) {
            return new RangeUsage(NO_VALUE, "calls in the " + period, NO_VALUE, NO_VALUE,
                    "over the " + period, List.of(), MIN_CHART_MAX);
        }
    }

    /**
     * One formatted call.
     *
     * @param time local start time, for example {@code "Dec 4, 14:03:27"}
     * @param mcpName MCP server that served the call
     * @param toolName called tool
     * @param keyPrefix API key prefix followed by an ellipsis
     * @param latency duration text, for example {@code "1.2 s"}
     * @param status short status label, for example {@code "OK"} or {@code "Timeout"}
     * @param success whether the call succeeded
     */
    public record Row(String time, String mcpName, String toolName, String keyPrefix,
            String latency, String status, boolean success) {
    }

    /**
     * One bar of the usage chart.
     *
     * @param label axis label under the bar, or an empty string to leave it unlabeled
     * @param tooltip full description shown on hover
     * @param success calls that succeeded
     * @param failed calls that failed
     */
    public record Bar(String label, String tooltip, int success, int failed) {
    }
}
