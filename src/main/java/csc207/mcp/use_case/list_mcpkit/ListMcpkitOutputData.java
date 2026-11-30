package csc207.mcp.use_case.list_mcpkit;

import csc207.mcp.use_case.mcp_data.McpData;
import java.util.List;

public class ListMcpkitOutputData {
    private final List<McpData> mcpkit;
    private final boolean status;
    private final String message;

    public ListMcpkitOutputData(List<McpData> mcpkit, boolean status, String message) {
        this.mcpkit = mcpkit == null ? List.of() : List.copyOf(mcpkit);
        this.status = status;
        this.message = message;
    }

    public List<McpData> getMcpkitList() {
        return mcpkit;
    }

    public boolean isSuccess() {
        return status;
    }

    public String getMessage() {
        return message;
    }
}
