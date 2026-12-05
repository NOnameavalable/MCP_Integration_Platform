package csc207.mcp.use_case.remove_from_mcpkit;

/** Defines how the remove-from-MCP kit interactor reports results to the presenter. */
public interface RemoveFromMcpkitOutputBoundary {
    /**
     * Presents a completed removal. The server may already have been absent from the MCP kit;
     * {@link RemoveFromMcpkitOutputData#isRemoved()} says which.
     *
     * @param outputData the removal result and the MCP kit afterwards
     */
    void prepareSuccessView(RemoveFromMcpkitOutputData outputData);

    /**
     * Presents a removal that could not be completed.
     *
     * @param failure why the removal failed
     */
    void prepareFailView(RemoveFromMcpkitFailure failure);
}
