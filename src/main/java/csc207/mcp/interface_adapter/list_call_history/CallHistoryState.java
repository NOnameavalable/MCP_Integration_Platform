package csc207.mcp.interface_adapter.list_call_history;

import java.util.List;
import java.util.Objects;

/**
 * Immutable, display-ready snapshot of the gateway page's call history.
 *
 * @param owner the user this state belongs to: whose data is shown, or whose request is running;
 *     {@code null} when signed out
 * @param loaded whether the history has been loaded successfully at least once
 * @param loading whether a history request is running
 * @param daily whether the shown usage covers the last 7 days rather than the last 24 hours
 * @param errorMessage why the last load failed, or an empty string
 * @param rows recent calls, newest first, already formatted for display
 * @param callCount number of calls in the shown range, or {@code "—"} before the first load
 * @param usageCaption text after the call count, for example {@code "calls in the last 7 days"}
 * @param successRate success rate text such as {@code "92%"}, or {@code "—"} with no calls
 * @param averageLatency average latency text such as {@code "840 ms"}, or {@code "—"}
 * @param statCaption caption under the statistics, for example {@code "over the last 24 hours"}
 * @param bars usage chart bars, oldest first
 * @param chartMax value at the top of the chart's axis; always even and at least 4
 */
public record CallHistoryState(String owner, boolean loaded, boolean loading, boolean daily,
        String errorMessage, List<Row> rows, String callCount, String usageCaption,
        String successRate, String averageLatency, String statCaption, List<Bar> bars,
        int chartMax) {

    /** Text shown in place of a statistic that has no data. */
    public static final String NO_VALUE = "—";

    /** Smallest axis maximum, so an empty chart still has a scale. */
    public static final int MIN_CHART_MAX = 4;

    /** Copies the lists so the snapshot cannot change. */
    public CallHistoryState {
        errorMessage = errorMessage == null ? "" : errorMessage;
        rows = rows == null ? List.of() : List.copyOf(rows);
        callCount = callCount == null ? NO_VALUE : callCount;
        usageCaption = usageCaption == null ? "" : usageCaption;
        statCaption = statCaption == null ? "" : statCaption;
        bars = bars == null ? List.of() : List.copyOf(bars);
        chartMax = Math.max(chartMax, MIN_CHART_MAX);
    }

    /** Returns the state before anything has been loaded. */
    public static CallHistoryState initial() {
        return new CallHistoryState(null, false, false, false, "", List.of(), NO_VALUE,
                "calls in the last 24 hours", NO_VALUE, NO_VALUE, "over the last 24 hours",
                List.of(), MIN_CHART_MAX);
    }

    /**
     * Returns a copy marked as loading for {@code userId}. The data shown is kept only if it
     * already belongs to that user, so one user's calls never stay on screen for another.
     */
    public CallHistoryState withLoading(String userId) {
        CallHistoryState shown = Objects.equals(userId, owner) ? this : initial();
        return new CallHistoryState(userId, shown.loaded, true, daily, shown.errorMessage,
                shown.rows, shown.callCount, shown.usageCaption, shown.successRate,
                shown.averageLatency, shown.statCaption, shown.bars, shown.chartMax);
    }

    /** Returns whether this state is waiting for {@code userId}'s history. */
    public boolean isLoadingFor(String userId) {
        return loading && userId != null && userId.equals(owner);
    }

    /**
     * Returns a copy that has finished loading with {@code message} as the error, keeping the
     * data and range shown before the request.
     */
    public CallHistoryState withError(String message) {
        return new CallHistoryState(owner, loaded, false, daily, message, rows, callCount,
                usageCaption, successRate, averageLatency, statCaption, bars, chartMax);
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
