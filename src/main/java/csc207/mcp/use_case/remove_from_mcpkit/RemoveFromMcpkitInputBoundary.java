package csc207.mcp.use_case.remove_from_mcpkit;

/** Input boundary of the remove from MCP kit use case. */
public interface RemoveFromMcpkitInputBoundary {
  /** Removes the MCP server in {@code inputData} from the user's MCP kit. */
  void removeFromMcpkit(RemoveFromMcpkitInputData inputData);
}
