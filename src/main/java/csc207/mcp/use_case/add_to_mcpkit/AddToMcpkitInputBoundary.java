package csc207.mcp.use_case.add_to_mcpkit;

/**
 * Defines the entry point for the add-to-MCP kit use case.
 * Controllers depend on this interface, which is implemented by the interactor.
 */
public interface AddToMcpkitInputBoundary {
    /**
     * Requests the addition of a marketplace server to a user's MCP kit.
     *
     * @param data the input data for the MCP kit addition
     */
    void excute(AddToMcpkitInputData data);
}
