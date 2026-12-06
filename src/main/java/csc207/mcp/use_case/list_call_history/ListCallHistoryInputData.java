package csc207.mcp.use_case.list_call_history;

/** Identifies whose call history to load. */
public class ListCallHistoryInputData {
    private final String userId;

    public ListCallHistoryInputData(String userId) {
        this.userId = userId;
    }

    public String getUserId() {
        return userId;
    }
}
