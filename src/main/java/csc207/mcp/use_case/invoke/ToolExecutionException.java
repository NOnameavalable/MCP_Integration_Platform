package csc207.mcp.use_case.invoke;

import java.util.Objects;

/**
 * Unchecked exception thrown when invoking a downstream MCP tool fails at the transport,
 * handshake, protocol, or timeout level.
 */
public class ToolExecutionException extends RuntimeException {
    private final ToolFailure failure;

    /** Creates an exception for {@code failure} with a log message. */
    public ToolExecutionException(String message, ToolFailure failure) {
        super(message);
        this.failure = Objects.requireNonNull(failure, "failure must not be null");
    }

    /** Creates an exception for {@code failure} with a log message and the underlying cause. */
    public ToolExecutionException(String message, ToolFailure failure, Throwable cause) {
        super(message, cause);
        this.failure = Objects.requireNonNull(failure, "failure must not be null");
    }

    public ToolFailure getFailure() {
        return failure;
    }
}
