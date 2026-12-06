package csc207.mcp.use_case.load_mcps;

import csc207.mcp.use_case.mcp_data.McpData;
import java.util.List;

/** Result of loading the marketplace. */
public final class LoadMcpsOutputData {
  private final List<McpData> mcps;

  /** Creates a result holding the loaded MCP servers. */
  public LoadMcpsOutputData(List<McpData> mcps) {
    this.mcps = List.copyOf(mcps);
  }

  public List<McpData> getMcps() {
    return mcps;
  }
}
