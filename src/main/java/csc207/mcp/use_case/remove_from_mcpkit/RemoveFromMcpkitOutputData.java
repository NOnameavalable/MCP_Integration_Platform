package csc207.mcp.use_case.remove_from_mcpkit;

import csc207.mcp.use_case.mcp_data.McpData;
import java.util.List;

/** Result of a removal: whether it removed anything, and the user's MCP kit afterwards. */
public class RemoveFromMcpkitOutputData {
  private final boolean removed;
  private final String mcpId;
  private final List<McpData> mcpkitList;

  /** Creates the result of removing {@code mcpId}. */
  public RemoveFromMcpkitOutputData(boolean removed, String mcpId, List<McpData> mcpkitList) {
    this.removed = removed;
    this.mcpId = mcpId;
    this.mcpkitList = mcpkitList == null ? List.of() : List.copyOf(mcpkitList);
  }

  /** Returns {@code true} if the server was in the MCP kit and has been removed. */
  public boolean isRemoved() {
    return removed;
  }

  public String getMcpId() {
    return mcpId;
  }

  public List<McpData> getMcpkitList() {
    return mcpkitList;
  }
}
