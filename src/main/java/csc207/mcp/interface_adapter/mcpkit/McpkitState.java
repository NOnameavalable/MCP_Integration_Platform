package csc207.mcp.interface_adapter.mcpkit;

import csc207.mcp.use_case.mcp_data.McpData;
import java.util.List;

/**
 * Immutable snapshot storing the UI presentation state for the user's Mcpkit view.
 */
public class McpkitState {
    private final String message;
    private final boolean status;
    private final List<McpData> mcpkitList;

    /**
     * Creates an empty initial state with no status message and an empty toolkit list.
     */
    public McpkitState() {
        this("", false, List.of());
    }

    /**
     * Creates a new Mcpkit UI state snapshot.
     *
     * @param message the status or error message to display
     * @param status {@code true} if the last operation succeeded, {@code false} otherwise
     * @param mcpkitList the MCP servers currently in the user's toolkit (may be {@code null})
     */
    public McpkitState(String message, boolean status, List<McpData> mcpkitList) {
        this.message = message;
        this.status = status;
        this.mcpkitList = mcpkitList == null ? List.of() : List.copyOf(mcpkitList);
    }

    /**
     * Returns the feedback or error message from the last toolkit operation.
     *
     * @return the status message
     */
    public String getMessage() {
        return this.message;
    }

    /**
     * Returns whether the last toolkit operation succeeded.
     *
     * @return {@code true} on success, {@code false} on failure or initial state
     */
    public boolean getStatus() {
        return this.status;
    }

    /**
     * Returns an unmodifiable list of MCP entries in the user's toolkit.
     *
     * @return the toolkit's {@link McpData} entries
     */
    public List<McpData> getMcpkitList() {
        return this.mcpkitList;
    }

    /**
     * Returns how many MCP servers are in the user's toolkit.
     *
     * @return the number of toolkit entries
     */
    public int getMcpCount() {
        return this.mcpkitList.size();
    }

    /**
     * Returns how many tools the MCP servers in the user's toolkit expose in total.
     *
     * @return the summed tool count
     */
    public int getToolCount() {
        int tools = 0;
        for (McpData mcp : this.mcpkitList) {
            tools += mcp.tools().size();
        }
        return tools;
    }
}
