package csc207.mcp.use_case.load_mcps;

import csc207.mcp.entity.Mcp;
import java.util.List;

/** Reads the marketplace catalog for the load MCPs use case. */
public interface LoadMcpsDataAccessInterface {
  /** Returns every MCP server in the marketplace. */
  List<Mcp> loadAllMcps();
}
