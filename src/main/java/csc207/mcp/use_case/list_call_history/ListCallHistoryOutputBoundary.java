package csc207.mcp.use_case.list_call_history;

/** Output boundary for the list-call-history use case. */
public interface ListCallHistoryOutputBoundary {
    /** Publishes the user's recent calls and their summary statistics. */
    void prepareSuccessView(ListCallHistoryOutputData outputData);

    /**
     * Publishes why the history could not be loaded.
     *
     * @param userId the user whose history was requested, or {@code null} if none was given
     * @param message why loading failed
     */
    void prepareFailView(String userId, String message);
}
