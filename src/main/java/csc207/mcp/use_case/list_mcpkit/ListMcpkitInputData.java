package csc207.mcp.use_case.list_mcpkit;

/** Request to list a user's MCP kit. */
public class ListMcpkitInputData {
  private String userId;

  /** Creates a request to list the MCP kit of user {@code userId}. */
  public ListMcpkitInputData(String userId) {
    this.userId = userId;
  }

  public String getUserId() {
    return userId;
  }
}
