package csc207.mcp.frameworks_and_drivers.view.mcpcard;

import csc207.mcp.use_case.mcp_data.McpData;
import java.util.function.Consumer;

/**
 * Capability interface for MCP card views that display MCP kit membership state ({@code "+ Add"} /
 * {@code "✓ Added"}) and emit add-to-MCP kit actions.
 */
public interface McpkitAddable {

    /**
     * Updates the visual MCP kit membership state of this view.
     *
     * @param added {@code true} if the server is currently in the user's MCP kit
     */
    void setAdded(boolean added);

    /**
     * Returns whether this view's MCP server is currently marked as added to the MCP kit.
     *
     * @return {@code true} if added, {@code false} otherwise
     */
    boolean isAdded();

    /**
     * Sets or clears the callback invoked when the user triggers the add-to-MCP kit action.
     *
     * @param onAddAction callback receiving the target {@link McpData}, or {@code null} to clear
     */
    void setOnAddAction(Consumer<McpData> onAddAction);
}
