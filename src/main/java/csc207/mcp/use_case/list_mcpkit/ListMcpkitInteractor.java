package csc207.mcp.use_case.list_mcpkit;

import csc207.mcp.entity.McpServer;
import csc207.mcp.use_case.mcp_data.McpDataMapper;
import java.util.List;

/** Lists the MCP servers in a user's MCP kit. */
public class ListMcpkitInteractor implements ListMcpkitInputBoundary {
  private final ListMcpkitDataAccessInterface dataAccess;
  private final ListMcpkitOutputBoundary presenter;

  /**
   * Creates an interactor that reads through {@code dataAccess} and reports to {@code presenter}.
   */
  public ListMcpkitInteractor(ListMcpkitDataAccessInterface dataAccess,
      ListMcpkitOutputBoundary presenter) {
    this.dataAccess = dataAccess;
    this.presenter = presenter;
  }

  @Override
  public void listMcpkit(ListMcpkitInputData inputData) {
    if (inputData == null || inputData.getUserId() == null || inputData.getUserId().isBlank()) {
      presenter.prepareView(new ListMcpkitOutputData(List.of(), false, "Invalid user ID"));
      return;
    }

    String userId = inputData.getUserId();
    List<McpServer> mcpkit = dataAccess.getMcpkitByUserId(userId);

    if (mcpkit == null) {
      presenter.prepareView(new ListMcpkitOutputData(List.of(), false, "Failed to load mcpkit"));
    } else if (mcpkit.isEmpty()) {
      presenter.prepareView(new ListMcpkitOutputData(List.of(), true, "Mcpkit is empty"));
    } else {
      presenter.prepareView(
          new ListMcpkitOutputData(McpDataMapper.fromAll(mcpkit), true, "List mcpkit successful"));
    }
  }
}
