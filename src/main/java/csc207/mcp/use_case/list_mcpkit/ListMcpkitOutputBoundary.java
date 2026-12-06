package csc207.mcp.use_case.list_mcpkit;

/** Receives the result of listing a user's MCP kit. */
public interface ListMcpkitOutputBoundary {
  /** Shows the listed MCP kit, or why it could not be listed. */
  void prepareView(ListMcpkitOutputData outputdata);
}
