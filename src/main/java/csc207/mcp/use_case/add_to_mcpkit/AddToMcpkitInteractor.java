package csc207.mcp.use_case.add_to_mcpkit;

import csc207.mcp.entity.McpServer;
import csc207.mcp.use_case.mcp_data.McpDataMapper;
import java.util.List;
import csc207.mcp.use_case.common.DataAccessException;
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
            presenter.prepareFailView(AddToMcpkitFailure.NOT_LOGGED_IN);
            return;
        }
        if (data.getServerId() == null || data.getServerId().isBlank()) {
            presenter.prepareFailView(AddToMcpkitFailure.NOT_FOUND);
            return;
        }

        String userId = data.getUserId();
        String serverId = data.getServerId();
        boolean recordsExist;
        try {
            recordsExist = dataAccess.exists(userId, serverId);
        } catch (DataAccessException failure) {
            presenter.prepareFailView(AddToMcpkitFailure.from(failure.kind()));
            return;
        } catch (IllegalStateException failure) {
            presenter.prepareFailView(AddToMcpkitFailure.UNEXPECTED);
            return;
        }
        if (!recordsExist) {
            presenter.prepareFailView(AddToMcpkitFailure.NOT_FOUND);
            return;
        }

        List<McpServer> mcpkit;
        try {
            mcpkit = dataAccess.save(userId, serverId);
        } catch (IllegalArgumentException duplicate) {
            // The DAO rejects an association that already exists.
            presenter.prepareFailView(AddToMcpkitFailure.ALREADY_IN_KIT);
            return;
        } catch (DataAccessException failure) {
            presenter.prepareFailView(AddToMcpkitFailure.from(failure.kind()));
            return;
        } catch (IllegalStateException failure) {
            presenter.prepareFailView(AddToMcpkitFailure.UNEXPECTED);
            return;
        }

        presenter.prepareSuccessView(new AddToMcpkitOutputData(McpDataMapper.fromAll(mcpkit)));
    }
}
