package csc207.mcp.interface_adapter.list_call_history;

import csc207.mcp.use_case.list_call_history.ListCallHistoryInputBoundary;
import csc207.mcp.use_case.list_call_history.ListCallHistoryInputData;
import java.util.Objects;

/** Controller for the list-call-history use case. */
public class ListCallHistoryController {
  private final ListCallHistoryInputBoundary interactor;

  /** Creates a controller that sends call history requests to {@code interactor}. */
  public ListCallHistoryController(ListCallHistoryInputBoundary interactor) {
    this.interactor = Objects.requireNonNull(interactor, "interactor must not be null");
  }

  /**
   * Loads the recent gateway calls of {@code userId} and their usage over both the last 24
   * hours and the last 7 days.
   */
  public void execute(String userId) {
    interactor.listCallHistory(new ListCallHistoryInputData(userId));
  }
}
