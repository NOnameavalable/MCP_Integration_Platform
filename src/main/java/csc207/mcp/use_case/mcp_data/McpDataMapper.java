package csc207.mcp.use_case.mcp_data;

import csc207.mcp.entity.Mcp;
import csc207.mcp.entity.Tool;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import org.json.JSONObject;

/** Converts MCP domain entities into immutable use-case DTOs. */
public final class McpDataMapper {
    private McpDataMapper() {
    }

    /** Converts a single MCP entity (including subclasses such as McpServer) to McpData. */
    public static McpData from(Mcp mcp) {
        Objects.requireNonNull(mcp, "mcp");
        List<Tool> rawTools = mcp.getTools();
        List<McpData.ToolData> tools = rawTools == null
                ? List.of()
                : rawTools.stream().map(McpDataMapper::from).toList();
        return new McpData(mcp.getMcpId(), mcp.getMcpName(), mcp.getDescription(), mcp.getUrl(), tools);
    }

    /** Converts a list of MCP entities to an immutable list of McpData. */
    public static List<McpData> fromAll(List<? extends Mcp> mcps) {
        if (mcps == null || mcps.isEmpty()) {
            return List.of();
        }
        return mcps.stream().map(McpDataMapper::from).toList();
    }

    /** Converts a Tool entity to McpData.ToolData. */
    public static McpData.ToolData from(Tool tool) {
        Objects.requireNonNull(tool, "tool");
        return new McpData.ToolData(tool.getName(), tool.getDescription(), tool.getInputSchema(),
                parameterNames(tool.getInputSchema()));
    }

    /** Returns the sorted keys of the schema's top-level {@code properties} object. */
    private static List<String> parameterNames(String inputSchema) {
        JSONObject properties = new JSONObject(inputSchema).optJSONObject("properties");
        if (properties == null) {
            return List.of();
        }
        List<String> names = new ArrayList<>(properties.keySet());
        names.sort(null);
        return names;
    }
}
