package csc207.mcp.interface_adapter.list_mcpkit;

import csc207.mcp.use_case.list_mcpkit.ListMcpkitInputBoundary;
import csc207.mcp.use_case.list_mcpkit.ListMcpkitInputData;

/**
 * Controller for the list-mcpkit use case.
 */
public class ListMcpkitController {
  private final ListMcpkitInputBoundary interactor;

  /** Creates a controller that sends list requests to {@code interactor}. */
  public ListMcpkitController(ListMcpkitInputBoundary interactor) {
    this.interactor = interactor;
  }

  /** Requests the MCP kit of user {@code userId}. */
  public void execute(String userId) {
    ListMcpkitInputData inputdata = new ListMcpkitInputData(userId);
    interactor.listMcpkit(inputdata);
  }
}
