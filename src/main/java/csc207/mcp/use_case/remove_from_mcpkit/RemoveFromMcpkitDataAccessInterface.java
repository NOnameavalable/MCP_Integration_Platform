package csc207.mcp.use_case.remove_from_mcpkit;

/** Data operations required to remove an MCP server from a user's mcpkit. */
public interface RemoveFromMcpkitDataAccessInterface {
    /**
     * Removes one server from the user's MCP kit and returns the kit as it is after the delete.
     * Database failures are thrown, never reported as {@code removed == false}.
     */
    RemoveResult removeFromUserMcpkit(String userId, String mcpId);
}
