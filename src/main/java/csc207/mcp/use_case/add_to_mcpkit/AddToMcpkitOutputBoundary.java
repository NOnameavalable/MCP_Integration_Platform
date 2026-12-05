package csc207.mcp.use_case.add_to_mcpkit;

/**
 * Defines how the add-to-MCP kit interactor reports results to the presenter.
 */
public interface AddToMcpkitOutputBoundary {
    /**
     * Presents a successful MCP kit addition result.
     *
     * @param data the MCP kit addition result
     */
    void prepareSuccessView(AddToMcpkitOutputData data);

    /**
     * Presents a MCP kit addition failure.
     *
     * @param errorMessage the reason the MCP kit addition failed
     */
    void prepareFailView(String errorMessage);
}
