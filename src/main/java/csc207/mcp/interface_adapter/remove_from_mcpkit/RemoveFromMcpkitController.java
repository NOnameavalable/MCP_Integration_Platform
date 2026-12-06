package csc207.mcp.interface_adapter.remove_from_mcpkit;

import csc207.mcp.use_case.remove_from_mcpkit.RemoveFromMcpkitInputBoundary;
import csc207.mcp.use_case.remove_from_mcpkit.RemoveFromMcpkitInputData;

/** Turns a remove click on the MCP kit page into a remove-from-MCP-kit request. */
public class RemoveFromMcpkitController {
  private final RemoveFromMcpkitInputBoundary removeFromMcpkitInteractor;

  /** Creates a controller that sends remove requests to {@code removeFromMcpkitInteractor}. */
  public RemoveFromMcpkitController(RemoveFromMcpkitInputBoundary removeFromMcpkitInteractor) {
    this.removeFromMcpkitInteractor = removeFromMcpkitInteractor;
  }

  /** Removes the MCP server {@code mcpId} from the MCP kit of user {@code userId}. */
  public void execute(String userId, String mcpId) {
    RemoveFromMcpkitInputData inputData = new RemoveFromMcpkitInputData(userId, mcpId);
    removeFromMcpkitInteractor.removeFromMcpkit(inputData);
  }
}
