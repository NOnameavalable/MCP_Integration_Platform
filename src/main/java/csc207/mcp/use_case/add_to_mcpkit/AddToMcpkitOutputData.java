package csc207.mcp.use_case.add_to_mcpkit;

import csc207.mcp.use_case.mcp_data.McpData;
import java.util.List;

/** Result of a successful addition: the user's MCP kit as it is after the save. */
public final class AddToMcpkitOutputData {
  private final List<McpData> mcpkitList;

  /** Creates the result of an add, holding the user's MCP kit afterwards. */
  public AddToMcpkitOutputData(List<McpData> mcpkitList) {
    this.mcpkitList = mcpkitList == null ? List.of() : List.copyOf(mcpkitList);
  }

  public List<McpData> getMcpkitList() {
    return mcpkitList;
  }
}
