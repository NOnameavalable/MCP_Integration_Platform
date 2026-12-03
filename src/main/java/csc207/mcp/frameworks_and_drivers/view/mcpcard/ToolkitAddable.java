package csc207.mcp.frameworks_and_drivers.view.mcpcard;

import csc207.mcp.use_case.mcp_data.McpData;
import java.util.function.Consumer;

/**
 * Capability interface for MCP card views that display toolkit membership state ({@code "+ Add"} /
 * {@code "✓ Added"}) and emit add-to-toolkit actions.
 */
public interface ToolkitAddable {

    /**
     * Updates the visual toolkit membership state of this view.
     *
     * @param added {@code true} if the server is currently in the user's toolkit
     */
    void setAdded(boolean added);

    /**
     * Returns whether this view's MCP server is currently marked as added to the toolkit.
     *
     * @return {@code true} if added, {@code false} otherwise
     */
    boolean isAdded();

    /**
     * Sets or clears the callback invoked when the user triggers the add-to-toolkit action.
     *
     * @param onAddAction callback receiving the target {@link McpData}, or {@code null} to clear
     */
    void setOnAddAction(Consumer<McpData> onAddAction);
}
