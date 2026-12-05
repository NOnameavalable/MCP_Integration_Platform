package csc207.mcp.interface_adapter.list_call_history;

import java.util.List;

/**
 * Immutable, display-ready snapshot of the gateway page's call history.
 *
 * @param loaded whether the history has been loaded successfully at least once
 * @param errorMessage why the last load failed, or an empty string
 * @param rows recent calls, newest first, already formatted for display
 * @param callCount calls in the selected range
 * @param successRate success rate text such as {@code "92%"}, or {@code "—"} with no calls
 * @param averageLatency average latency text such as {@code "840 ms"}, or {@code "—"}
 * @param periodLabel the selected range in words, for example {@code "last 24 hours"}
 * @param bars usage chart bars, oldest first
 * @param chartMax value at the top of the chart's axis; always even and at least 4
 */
public record CallHistoryState(boolean loaded, String errorMessage, List<Row> rows,
        int callCount, String successRate, String averageLatency, String periodLabel,
        List<Bar> bars, int chartMax) {

    /** Text shown in place of a statistic that has no data. */
    public static final String NO_VALUE = "—";

    /** Smallest axis maximum, so an empty chart still has a scale. */
    public static final int MIN_CHART_MAX = 4;

    /** Copies the lists so the snapshot cannot change. */
    public CallHistoryState {
        errorMessage = errorMessage == null ? "" : errorMessage;
        rows = rows == null ? List.of() : List.copyOf(rows);
        periodLabel = periodLabel == null ? "" : periodLabel;
        bars = bars == null ? List.of() : List.copyOf(bars);
        chartMax = Math.max(chartMax, MIN_CHART_MAX);
    }

    /** Returns the state before anything has been loaded. */
    public static CallHistoryState initial() {
        return new CallHistoryState(false, "", List.of(), 0, NO_VALUE, NO_VALUE,
                "last 24 hours", List.of(), MIN_CHART_MAX);
    }

    /** Returns a copy showing {@code message} as the load error, keeping everything else. */
    public CallHistoryState withError(String message) {
        return new CallHistoryState(loaded, message, rows, callCount, successRate,
                averageLatency, periodLabel, bars, chartMax);
    }

    /** Returns whether the last load failed. */
    public boolean hasError() {
        return !errorMessage.isEmpty();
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
