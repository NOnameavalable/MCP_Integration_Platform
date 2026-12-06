package csc207.mcp.use_case.remove_from_mcpkit;

import csc207.mcp.entity.McpServer;
import java.util.List;

/**
 * What one removal did: whether a row was deleted, and the user's MCP kit after the delete.
 *
 * @param removed {@code true} if the server was in the user's MCP kit and has been removed
 * @param mcpkit the user's MCP kit read after the delete
 */
public record RemoveResult(boolean removed, List<McpServer> mcpkit) {
  /** Copies the MCP kit, treating {@code null} as empty. */
  public RemoveResult {
    mcpkit = mcpkit == null ? List.of() : List.copyOf(mcpkit);
  }
}
