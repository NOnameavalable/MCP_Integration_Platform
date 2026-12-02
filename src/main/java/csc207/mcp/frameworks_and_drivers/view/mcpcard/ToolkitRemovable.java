package csc207.mcp.frameworks_and_drivers.view.mcpcard;

import csc207.mcp.use_case.mcp_data.McpData;
import java.util.function.Consumer;

/**
 * Role interface for MCP views that support removing an MCP server from the user's toolkit with
 * two-step confirmation.
 */
public interface ToolkitRemovable {

    /**
     * Registers the callback invoked once the user confirms removing the MCP server from their
     * toolkit.
     *
     * @param onRemoveAction optional callback receiving the removed {@link McpData}
     */
    void setOnRemoveAction(Consumer<McpData> onRemoveAction);

    /**
     * Resets any pending remove confirmation back to its initial state.
     */
    void resetConfirmState();
}
