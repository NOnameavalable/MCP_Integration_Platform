package csc207.mcp.use_case.invoke;

import csc207.mcp.entity.McpServer;
import java.util.Map;

/**
 * Executes an MCP {@code tools/call} request against a downstream {@link McpServer}.
 */
public interface McpToolExecutor {
    /**
     * Executes {@code toolName} on the target downstream {@code server}.
     *
     * @param server target downstream MCP server
     * @param toolName name of the tool to execute
     * @param arguments tool call arguments
     * @return downstream {@code result} JSON wrapped in {@link ToolCallResult}
     * @throws ToolExecutionException if a connection, protocol, or timeout error occurs
     */
    ToolCallResult execute(McpServer server, String toolName, Map<String, Object> arguments)
            throws ToolExecutionException;
}
