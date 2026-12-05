package csc207.mcp.frameworks_and_drivers.view.mcpcard;

import csc207.mcp.use_case.mcp_data.McpData;
import java.util.function.Consumer;

/**
 * Role interface for MCP views that support removing an MCP server from the user's MCP kit with
 * two-step confirmation.
 */
public interface McpkitRemovable {

    /**
     * Registers the callback invoked once the user confirms removing the MCP server from their
     * MCP kit.
     *
     * @param onRemoveAction optional callback receiving the removed {@link McpData}
     */
    void setOnRemoveAction(Consumer<McpData> onRemoveAction);

    /**
     * Resets any pending remove confirmation back to its initial state.
     */
    void resetConfirmState();
}
