package csc207.mcp.use_case.invoke;

/** Why a downstream MCP tool call could not be completed. */
public enum ToolFailure {
    /** The downstream server could not be reached or did not complete the call. */
    UNAVAILABLE,
    /** The downstream server did not respond within the allowed time. */
    TIMEOUT
}
