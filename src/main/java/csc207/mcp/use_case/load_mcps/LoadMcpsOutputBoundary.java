package csc207.mcp.use_case.load_mcps;

/** Receives the result of loading the marketplace. */
public interface LoadMcpsOutputBoundary {
  /** Shows the loaded MCP servers. */
  void prepareSuccessView(LoadMcpsOutputData data);

  /** Shows why the MCP servers could not be loaded. */
  void prepareFailView(String errorMessage);
}
