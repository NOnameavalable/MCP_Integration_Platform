package csc207.mcp.use_case.mcp_data;

import java.util.List;
import java.util.Objects;

/** Immutable MCP server metadata exposed across the use-case boundary. */
public record McpData(String mcpId, String name, String description, String url,
    List<ToolData> tools) {
  /** Rejects missing required fields and copies the tool list. */
  public McpData {
    mcpId = Objects.requireNonNull(mcpId, "mcpId");
    name = Objects.requireNonNull(name, "name");
    description = description == null ? "" : description;
    url = Objects.requireNonNull(url, "url");
    tools = tools == null ? List.of() : List.copyOf(tools);
  }

  /**
   * Immutable tool metadata exposed across the use-case boundary.
   *
   * @param inputSchema the tool's full JSON Schema text
   * @param parameterNames top-level parameter names from the schema, sorted
   */
  public record ToolData(String name, String description, String inputSchema,
              List<String> parameterNames) {
    /** Rejects missing required fields and copies the parameter names. */
    public ToolData {
      name = Objects.requireNonNull(name, "name");
      description = description == null ? "" : description;
      inputSchema = Objects.requireNonNull(inputSchema, "inputSchema");
      parameterNames = parameterNames == null ? List.of() : List.copyOf(parameterNames);
    }
  }
}
