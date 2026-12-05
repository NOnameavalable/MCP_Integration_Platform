package csc207.mcp.use_case.invoke;

import java.util.Objects;

/**
 * Raw JSON string of the {@code result} object from a downstream {@code tools/call} response,
 * for example {@code {"content":[...],"isError":false}}.
 *
 * @param resultJson raw JSON text of the downstream {@code tools/call} result object
 * @param isError whether the downstream server flagged the result as a tool-level error
 */
public record ToolCallResult(String resultJson, boolean isError) {
    /** Creates a {@link ToolCallResult} after validating that {@code resultJson} is non-null. */
    public ToolCallResult {
        Objects.requireNonNull(resultJson, "resultJson must not be null");
    }

    /** Creates a result that the downstream server did not flag as an error. */
    public ToolCallResult(String resultJson) {
        this(resultJson, false);
    }
}
