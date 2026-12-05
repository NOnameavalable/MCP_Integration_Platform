package csc207.mcp.use_case.add_to_mcpkit;

/** Identifies the saved MCP kit association. */
public final class AddToMcpkitOutputData {
    private final String userId;
    private final String serverId;

    public AddToMcpkitOutputData(String userId, String serverId) {
        this.userId = userId;
        this.serverId = serverId;
    }

    public String getUserId() { return userId; }
    public String getServerId() { return serverId; }
}
