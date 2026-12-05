package csc207.mcp.entity;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Represents an MCP server and all the tools it provides.
 */
public class McpServer extends Mcp {
    public McpServer(String name, String description, String url) {
        this(name, description, UUID.randomUUID().toString(), url);
    }

    public McpServer(String name, String description, String mcpId, String url) {
        super(name, description, mcpId, url, List.of());
    }

    public void addTool(Tool tool) {
        List<Tool> tools = getTools();
        if (!tools.contains(tool)) {
            tools.add(tool);
        }
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj)
            return true;
        if (!(obj instanceof McpServer))
            return false;
        McpServer other = (McpServer) obj;
        return Objects.equals(getMcpId(), other.getMcpId());
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(getMcpId());
    }
}
