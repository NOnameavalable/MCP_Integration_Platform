package csc207.mcp.use_case.list_mcpkit;

import csc207.mcp.use_case.mcp_data.McpData;
import java.util.List;

/** Result of listing a user's MCP kit. */
public class ListMcpkitOutputData {
  private final List<McpData> mcpkit;
  private final boolean status;
  private final String message;

  /** Creates a result with the MCP kit, whether listing succeeded, and a message. */
  public ListMcpkitOutputData(List<McpData> mcpkit, boolean status, String message) {
    this.mcpkit = mcpkit == null ? List.of() : List.copyOf(mcpkit);
    this.status = status;
    this.message = message;
  }

  public List<McpData> getMcpkitList() {
    return mcpkit;
  }

  public boolean isSuccess() {
    return status;
  }

  public String getMessage() {
    return message;
  }
}
