package csc207.mcp.use_case.remove_from_mcpkit;

/** Request to remove an MCP server from a user's MCP kit. */
public class RemoveFromMcpkitInputData {
  private final String userId;
  private final String mcpId;

  /** Creates a request to remove {@code mcpId} from the MCP kit of user {@code userId}. */
  public RemoveFromMcpkitInputData(String userId, String mcpId) {
    this.userId = userId;
    this.mcpId = mcpId;
  }

  public String getUserId() {
    return userId;
  }

  public String getMcpId() {
    return mcpId;
  }
}
