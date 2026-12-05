package csc207.mcp.use_case.invoke;

import csc207.mcp.use_case.mcp_data.McpData;
import java.util.List;

/** Protocol-agnostic output boundary for the {@code Invoke} use case. */
public interface InvokeOutputBoundary {

    /** Signals that the provided API key is valid and active, and who it belongs to. */
    void prepareAuthorized(AuthenticatedCaller caller);

    /** Signals that the provided API key is missing, unknown, or revoked. */
    void prepareUnauthorized(String message);

    /** Publishes the tools available in the authenticated user's mcpkit. */
    void prepareToolList(List<McpData.ToolData> tools);

    /** Publishes the downstream tool execution result. */
    void prepareToolCallResult(ToolCallResult result);

    /** Signals that the requested tool is not in the user's mcpkit. */
    void prepareToolNotFound(String toolName);

    /** Signals that the downstream MCP server could not be reached or failed at protocol level. */
    void prepareDownstreamUnavailable();

    /** Signals that calling the downstream MCP server timed out. */
    void prepareDownstreamTimeout();

    /** Signals an unexpected internal failure during tool execution. */
    void prepareInternalError();
}
