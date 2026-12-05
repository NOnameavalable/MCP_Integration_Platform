package csc207.mcp.use_case.list_call_history;

import csc207.mcp.entity.CallRecord;

/** How a gateway call ended, as this use case reports it to outer layers. */
public enum CallOutcome {
    /** The downstream server returned a normal result. */
    SUCCESS,
    /** The downstream server answered, but flagged the result as an error. */
    TOOL_ERROR,
    /** The downstream server did not answer in time. */
    TIMEOUT,
    /** The downstream server could not be reached or broke the MCP protocol. */
    UNAVAILABLE,
    /** The gateway itself failed while handling the call. */
    INTERNAL_ERROR;

    /** Returns whether the call completed without any kind of error. */
    public boolean isSuccess() {
        return this == SUCCESS;
    }

    /** Converts the entity's outcome, so outer layers never need the entity. */
    static CallOutcome from(CallRecord.Outcome outcome) {
        return switch (outcome) {
            case SUCCESS -> SUCCESS;
            case TOOL_ERROR -> TOOL_ERROR;
            case TIMEOUT -> TIMEOUT;
            case UNAVAILABLE -> UNAVAILABLE;
            case INTERNAL_ERROR -> INTERNAL_ERROR;
        };
    }
}
