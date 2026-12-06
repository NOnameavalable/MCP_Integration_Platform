package csc207.mcp.use_case.load_mcps;

import csc207.mcp.use_case.mcp_data.McpDataMapper;
import java.util.Objects;

/** Loads every MCP server in the marketplace. */
public final class LoadMcpsInteractor implements LoadMcpsInputBoundary {
  private final LoadMcpsDataAccessInterface dataAccess;
  private final LoadMcpsOutputBoundary presenter;

  /**
   * Creates an interactor that reads through {@code dataAccess} and reports to {@code presenter}.
   */
  public LoadMcpsInteractor(LoadMcpsDataAccessInterface dataAccess,
      LoadMcpsOutputBoundary presenter) {
    this.dataAccess = Objects.requireNonNull(dataAccess);
    this.presenter = Objects.requireNonNull(presenter);
  }

  @Override
  public void execute() {
    LoadMcpsOutputData outputData;
    try {
      outputData = new LoadMcpsOutputData(McpDataMapper.fromAll(dataAccess.loadAllMcps()));
    } catch (RuntimeException failure) {
      presenter.prepareFailView("Unable to load marketplace servers. Please try again.");
      return;
    }
    presenter.prepareSuccessView(outputData);
  }
}
