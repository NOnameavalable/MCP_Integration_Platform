package csc207.mcp.use_case.invoke;

/**
 * Unchecked exception thrown when invoking a downstream MCP tool fails at the transport,
 * handshake, protocol, or timeout level.
 */
public class ToolExecutionException extends RuntimeException {
    private final String statusCode;

    public ToolExecutionException(String message, String statuscode) {
        super(message);
        this.statusCode = statuscode;
    }

    public ToolExecutionException(String message, String statusCode, Throwable cause) {
        super(message, cause);
        this.statusCode = statusCode;
    }

    public String getStatusCode() {
        return this.statusCode;
    }
}
