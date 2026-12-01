package csc207.mcp.use_case.add_to_toolkit;

/** Identifies the saved toolkit association. */
public final class AddToToolkitOutputData {
    private final String userId;
    private final String serverId;

    public AddToToolkitOutputData(String userId, String serverId) {
        this.userId = userId;
        this.serverId = serverId;
    }

    public String getUserId() { return userId; }
    public String getServerId() { return serverId; }
}
