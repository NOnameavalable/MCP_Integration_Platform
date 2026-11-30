package csc207.mcp.use_case.mcp_data;

import java.util.List;
import java.util.Objects;

/** Immutable MCP server metadata exposed across the use-case boundary. */
public record McpData(String mcpId, String name, String description, List<ToolData> tools) {
    public McpData {
        mcpId = Objects.requireNonNull(mcpId, "mcpId");
        name = Objects.requireNonNull(name, "name");
        description = description == null ? "" : description;
        tools = tools == null ? List.of() : List.copyOf(tools);
    }

    /** Immutable tool metadata exposed across the use-case boundary. */
    public record ToolData(String name, String description, List<String> parameters) {
        public ToolData {
            name = Objects.requireNonNull(name, "name");
            description = description == null ? "" : description;
            parameters = parameters == null ? List.of() : List.copyOf(parameters);
        }
    }
}
