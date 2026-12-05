package csc207.mcp.use_case.remove_from_mcpkit;

import csc207.mcp.use_case.mcp_data.McpDataMapper;

public class RemoveFromMcpkitInteractor implements RemoveFromMcpkitInputBoundary {
    private final RemoveFromMcpkitDataAccessInterface dataAccess;
    private final RemoveFromMcpkitOutputBoundary presenter;

    public RemoveFromMcpkitInteractor(RemoveFromMcpkitDataAccessInterface dataAccess,
            RemoveFromMcpkitOutputBoundary presenter) {
        this.dataAccess = dataAccess;
        this.presenter = presenter;
    }

    @Override
    public void removeFromMcpkit(RemoveFromMcpkitInputData inputData) {
        RemoveResult result = dataAccess.removeFromUserMcpkit(
                inputData.getUserId(), inputData.getMcpId());
        presenter.prepareView(new RemoveFromMcpkitOutputData(
                result.removed(), inputData.getMcpId(), McpDataMapper.fromAll(result.mcpkit())));
    }
}
