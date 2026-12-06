package csc207.mcp.use_case.remove_from_mcpkit;

import csc207.mcp.use_case.common.DataAccessException;
import csc207.mcp.use_case.mcp_data.McpDataMapper;
import java.util.Objects;

/** Removes one server from the current user's MCP kit. */
public class RemoveFromMcpkitInteractor implements RemoveFromMcpkitInputBoundary {
  private final RemoveFromMcpkitDataAccessInterface dataAccess;
  private final RemoveFromMcpkitOutputBoundary presenter;

  /**
   * Creates an interactor that removes through {@code dataAccess} and reports to {@code
   * presenter}.
   */
  public RemoveFromMcpkitInteractor(RemoveFromMcpkitDataAccessInterface dataAccess,
      RemoveFromMcpkitOutputBoundary presenter) {
    this.dataAccess = Objects.requireNonNull(dataAccess);
    this.presenter = Objects.requireNonNull(presenter);
  }

  @Override
  public void removeFromMcpkit(RemoveFromMcpkitInputData inputData) {
    if (inputData == null || inputData.getUserId() == null || inputData.getUserId().isBlank()) {
      presenter.prepareFailView(RemoveFromMcpkitFailure.NOT_LOGGED_IN);
      return;
    }
    RemoveResult result;
    try {
      result = dataAccess.removeFromUserMcpkit(inputData.getUserId(), inputData.getMcpId());
    } catch (DataAccessException failure) {
      presenter.prepareFailView(RemoveFromMcpkitFailure.from(failure.kind()));
      return;
    } catch (IllegalStateException failure) {
      presenter.prepareFailView(RemoveFromMcpkitFailure.UNEXPECTED);
      return;
    }
    presenter.prepareSuccessView(new RemoveFromMcpkitOutputData(
        result.removed(), inputData.getMcpId(), McpDataMapper.fromAll(result.mcpkit())));
  }
}
