package csc207.mcp.use_case.add_to_mcpkit;

import csc207.mcp.entity.McpServer;
import csc207.mcp.use_case.mcp_data.McpDataMapper;
import java.util.List;
import java.util.Objects;

/** Adds one catalog server to the current user's MCP kit. */
public final class AddToMcpkitInteractor implements AddToMcpkitInputBoundary {
    private final AddToMcpkitDataAccessInterface dataAccess;
    private final AddToMcpkitOutputBoundary presenter;

    public AddToMcpkitInteractor(AddToMcpkitDataAccessInterface dataAccess,
                                  AddToMcpkitOutputBoundary presenter) {
        this.dataAccess = Objects.requireNonNull(dataAccess);
        this.presenter = Objects.requireNonNull(presenter);
    }

    @Override
    public void excute(AddToMcpkitInputData data) {
        if (data == null || data.getUserId() == null || data.getUserId().isBlank()) {
            presenter.prepareFailView("Please log in before adding to your MCP kit.");
            return;
        }
        if (data.getServerId() == null || data.getServerId().isBlank()) {
            presenter.prepareFailView("Please select an MCP server.");
            return;
        }

        String userId = data.getUserId();
        String serverId = data.getServerId();
        boolean recordsExist;
        try {
            recordsExist = dataAccess.exists(userId, serverId);
        } catch (RuntimeException failure) {
            presenter.prepareFailView("Unable to load the MCP server or user. Please try again.");
            return;
        }
        if (!recordsExist) {
            presenter.prepareFailView("User or MCP server not found.");
            return;
        }

        List<McpServer> mcpkit;
        try {
            mcpkit = dataAccess.save(userId, serverId);
        } catch (RuntimeException failure) {
            presenter.prepareFailView("Unable to add the MCP server to your MCP kit. Please try again.");
            return;
        }

        presenter.prepareSuccessView(new AddToMcpkitOutputData(McpDataMapper.fromAll(mcpkit)));
    }
}
