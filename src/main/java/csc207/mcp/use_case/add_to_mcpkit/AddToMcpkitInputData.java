package csc207.mcp.use_case.add_to_mcpkit;

/**
 * Carries the user and server identifiers for a MCP kit addition request.
 * Input validation and MCP kit updates are handled by the add-to-MCP kit interactor.
 */
public class AddToMcpkitInputData {
    /** The authenticated user whose MCP kit will receive the server. */
    private final String userId;

    /** The marketplace server selected for addition to the MCP kit. */
    private final String serverId;

    /**
     * Creates the input data for a MCP kit addition request.
     *
     * @param userId the user identifier supplied from the authenticated context
     * @param serverId the identifier of the selected marketplace server
     */
    public AddToMcpkitInputData(String userId, String serverId) {
        this.userId = userId;
        this.serverId = serverId;
    }

    /**
     * Returns the identifier of the user whose MCP kit will be updated.
     *
     * @return the user identifier
     */
    public String getUserId() {
        return userId;
    }

    /**
     * Returns the identifier of the server to add to the MCP kit.
     *
     * @return the marketplace server identifier
     */
    public String getServerId() {
        return serverId;
    }
}
