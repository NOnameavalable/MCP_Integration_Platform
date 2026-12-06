package csc207.mcp.use_case.list_call_history;

import java.util.List;
import java.util.Objects;

/**
 * A user's recent gateway calls, newest first, plus their usage over both ranges, so the Usage
 * page can switch between the last 24 hours and the last 7 days without loading again.
 */
public class ListCallHistoryOutputData {
    private final List<CallRecordData> calls;
    private final UsageSummary hourly;
    private final UsageSummary daily;

    /**
     * Creates the output.
     *
     * @param calls recent calls, newest first
     * @param hourly usage over the last 24 hours, one slot per hour
     * @param daily usage over the last 7 days, one slot per day
     */
    public ListCallHistoryOutputData(List<CallRecordData> calls, UsageSummary hourly,
            UsageSummary daily) {
        this.calls = calls == null ? List.of() : List.copyOf(calls);
        this.hourly = Objects.requireNonNull(hourly);
        this.daily = Objects.requireNonNull(daily);
    }

    public List<CallRecordData> getCalls() {
        return calls;
    }

    /** Returns usage over the last 24 hours, one slot per hour. */
    public UsageSummary getHourly() {
        return hourly;
    }

    /** Returns usage over the last 7 days, one slot per day. */
    public UsageSummary getDaily() {
        return daily;
    }
}
