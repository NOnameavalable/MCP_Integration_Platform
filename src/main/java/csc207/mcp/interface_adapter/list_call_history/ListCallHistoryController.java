package csc207.mcp.interface_adapter.list_call_history;

import csc207.mcp.use_case.list_call_history.ListCallHistoryInputBoundary;
import csc207.mcp.use_case.list_call_history.ListCallHistoryInputData;
import csc207.mcp.use_case.list_call_history.UsageRange;
import java.util.Objects;

/** Controller for the list-call-history use case. */
public class ListCallHistoryController {
    private final ListCallHistoryInputBoundary interactor;

    public ListCallHistoryController(ListCallHistoryInputBoundary interactor) {
        this.interactor = Objects.requireNonNull(interactor, "interactor must not be null");
    }

    /**
     * Loads the recent gateway calls of {@code userId} and their usage over the last 7 days when
     * {@code daily} is true, or the last 24 hours otherwise.
     */
    public void execute(String userId, boolean daily) {
        UsageRange range = daily ? UsageRange.DAILY : UsageRange.HOURLY;
        interactor.listCallHistory(new ListCallHistoryInputData(userId, range));
    }
}
