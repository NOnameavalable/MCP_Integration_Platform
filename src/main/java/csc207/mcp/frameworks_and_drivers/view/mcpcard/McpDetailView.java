package csc207.mcp.frameworks_and_drivers.view.mcpcard;

import csc207.mcp.use_case.mcp_data.McpData;
import javafx.scene.layout.Region;

/**
 * Common display contract for expanded MCP detail views such as the marketplace preview overlay
 * and the Toolkit detail pane.
 */
public interface McpDetailView {

    /**
     * Returns the JavaFX {@link Region} representing this detail view so it can be mounted in a
     * parent layout.
     *
     * @return the root {@link Region} of this detail view
     */
    Region getView();

    /**
     * Displays the MCP server represented by {@code sourceCard}.
     *
     * @param sourceCard the compact {@link McpCard} selected or hovered by the user
     */
    void show(McpCard sourceCard);

    /**
     * Populates this detail view with the server metadata and tools from {@code data}.
     *
     * @param data immutable MCP server and tool metadata
     */
    void setMcpData(McpData data);

    /**
     * Returns the {@link McpData} currently populated in this detail view, or {@code null} before
     * data is populated.
     *
     * @return the populated {@link McpData}, or {@code null}
     */
    McpData getMcpData();

    /**
     * Returns the identifier of the MCP server currently populated in this detail view.
     *
     * @return the MCP server ID, or an empty string before data is populated
     */
    String getMcpId();
}
