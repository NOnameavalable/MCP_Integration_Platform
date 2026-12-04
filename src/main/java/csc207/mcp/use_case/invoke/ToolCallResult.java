package csc207.mcp.use_case.invoke;

import java.util.Objects;

/**
 * Raw JSON string of the {@code result} object from a downstream {@code tools/call} response,
 * for example {@code {"content":[...],"isError":false}}.
 *
 * @param resultJson raw JSON text of the downstream {@code tools/call} result object
 */
public record ToolCallResult(String resultJson) {
    /** Creates a {@link ToolCallResult} after validating that {@code resultJson} is non-null. */
    public ToolCallResult {
        Objects.requireNonNull(resultJson, "resultJson must not be null");
    }
}
