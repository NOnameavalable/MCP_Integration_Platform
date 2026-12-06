package csc207.mcp.use_case.load_mcps;

/** Input boundary of the load MCPs use case. */
public interface LoadMcpsInputBoundary {
  /** Loads every MCP server in the marketplace. */
  void execute();
}
