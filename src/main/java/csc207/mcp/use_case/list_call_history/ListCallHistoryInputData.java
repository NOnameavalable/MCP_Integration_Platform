package csc207.mcp.use_case.list_call_history;

/** Identifies whose call history to load and which time range the statistics cover. */
public class ListCallHistoryInputData {
    private final String userId;
    private final UsageRange range;

    public ListCallHistoryInputData(String userId, UsageRange range) {
        this.userId = userId;
        this.range = range == null ? UsageRange.HOURLY : range;
    }

    public String getUserId() {
        return userId;
    }

    public UsageRange getRange() {
        return range;
    }
}
