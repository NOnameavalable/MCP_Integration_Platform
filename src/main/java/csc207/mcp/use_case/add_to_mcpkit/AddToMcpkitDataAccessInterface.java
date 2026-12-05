package csc207.mcp.use_case.add_to_mcpkit;

import csc207.mcp.entity.McpServer;
import java.util.List;

/** Database operations required to add a marketplace server to a user's MCP kit. */
public interface AddToMcpkitDataAccessInterface {
    /** Returns whether both records exist. Throws if the check cannot be completed. */
    boolean exists(String userId, String serverId);

    /**
     * Saves a single MCP kit association and returns the user's MCP kit after the save. Throws if
     * it cannot be added or already exists.
     */
    List<McpServer> save(String userId, String serverId);
}
