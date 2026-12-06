package csc207.mcp.use_case.list_mcpkit;

import csc207.mcp.entity.McpServer;
import java.util.List;

/** Reads a user's MCP kit for the list MCP kit use case. */
public interface ListMcpkitDataAccessInterface {
  /** Returns the MCP servers in the MCP kit of user {@code userId}. */
  List<McpServer> getMcpkitByUserId(String userId);
}
