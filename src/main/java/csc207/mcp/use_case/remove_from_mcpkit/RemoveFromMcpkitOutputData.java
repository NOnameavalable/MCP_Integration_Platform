package csc207.mcp.use_case.remove_from_mcpkit;

import csc207.mcp.use_case.mcp_data.McpData;
import java.util.List;

public class RemoveFromMcpkitOutputData {
    private final boolean success;
    private final String mcpId;
    private final String mcpName;
    private final String message;
    private final List<McpData> mcplist;

    public RemoveFromMcpkitOutputData(boolean success, String mcpId, String mcpName, List<McpData> mcplist,
            String message) {
        this.success = success;
        this.mcpId = mcpId;
        this.mcpName = mcpName;
        this.message = message;
        this.mcplist = mcplist == null ? List.of() : List.copyOf(mcplist);
    }

    public boolean isSuccess() {
        return success;
    }

    public String getMcpId() {
        return mcpId;
    }

    public String getMcpName() {
        return mcpName;
    }

    public String getMessage() {
        return message;
    }

    public List<McpData> getMcpkitList() {
        return mcplist;
    }
}
