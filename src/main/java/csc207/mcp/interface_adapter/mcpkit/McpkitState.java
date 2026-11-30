package csc207.mcp.interface_adapter.mcpkit;

import csc207.mcp.use_case.mcp_data.McpData;
import java.util.List;

/**
 * Stores the UI state for the Mcpkit view.
 */
public class McpkitState {
    private final String message;
    private final boolean status;
    private final List<McpData> mcpkitList;

    public McpkitState() {
        this("", false, List.of());
    }

    public McpkitState(String message, boolean status, List<McpData> mcpkitList) {
        this.message = message;
        this.status = status;
        this.mcpkitList = mcpkitList == null ? List.of() : List.copyOf(mcpkitList);
    }

    public String getMessage() {
        return this.message;
    }

    public boolean getStatus() {
        return this.status;
    }

    public List<McpData> getMcpkitList() {
        return this.mcpkitList;
    }
}
