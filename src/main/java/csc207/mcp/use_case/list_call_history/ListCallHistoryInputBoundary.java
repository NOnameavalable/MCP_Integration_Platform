package csc207.mcp.use_case.list_call_history;

/** Input boundary for loading a user's recent gateway calls. */
public interface ListCallHistoryInputBoundary {
    /** Loads the recent calls for the user in {@code inputData}. */
    void listCallHistory(ListCallHistoryInputData inputData);
}
