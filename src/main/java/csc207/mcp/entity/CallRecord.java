package csc207.mcp.entity;

import java.time.Instant;
import java.util.Objects;

/**
 * One {@code tools/call} that the gateway routed to a downstream MCP server.
 *
 * <p>Only metadata is kept: tool arguments and results are never stored because they may contain
 * user secrets or large payloads. The MCP name and API key prefix are copied at call time so the
 * history stays readable after a server is renamed or a key is revoked.
 */
public final class CallRecord {

    /** How a routed tool call ended. */
    public enum Outcome {
        /** The downstream server returned a normal result. */
        SUCCESS,
        /** The downstream server answered, but flagged the result with {@code isError}. */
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
    }

    private final String userId;
    private final String keyPrefix;
    private final String mcpId;
    private final String mcpName;
    private final String toolName;
    private final Instant startedAt;
    private final long durationMillis;
    private final Outcome outcome;

    /**
     * Creates a call record.
     *
     * @param userId owner of the API key that made the call
     * @param keyPrefix safe display prefix of that API key
     * @param mcpId id of the downstream MCP server
     * @param mcpName display name of the downstream MCP server at call time
     * @param toolName name of the called tool
     * @param startedAt when the gateway started the downstream call
     * @param durationMillis how long the downstream call took, in milliseconds
     * @param outcome how the call ended
     * @throws IllegalArgumentException for blank fields or a negative duration
     */
    public CallRecord(String userId, String keyPrefix, String mcpId, String mcpName,
            String toolName, Instant startedAt, long durationMillis, Outcome outcome) {
        this.userId = requireNonBlank(userId, "userId");
        this.keyPrefix = requireNonBlank(keyPrefix, "keyPrefix");
        this.mcpId = requireNonBlank(mcpId, "mcpId");
        this.mcpName = requireNonBlank(mcpName, "mcpName");
        this.toolName = requireNonBlank(toolName, "toolName");
        this.startedAt = Objects.requireNonNull(startedAt, "startedAt must not be null");
        if (durationMillis < 0) {
            throw new IllegalArgumentException("durationMillis must not be negative");
        }
        this.durationMillis = durationMillis;
        this.outcome = Objects.requireNonNull(outcome, "outcome must not be null");
    }

    private static String requireNonBlank(String value, String name) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(name + " must not be blank");
        }
        return value;
    }

    public String getUserId() {
        return userId;
    }

    public String getKeyPrefix() {
        return keyPrefix;
    }

    public String getMcpId() {
        return mcpId;
    }

    public String getMcpName() {
        return mcpName;
    }

    public String getToolName() {
        return toolName;
    }

    public Instant getStartedAt() {
        return startedAt;
    }

    public long getDurationMillis() {
        return durationMillis;
    }

    public Outcome getOutcome() {
        return outcome;
    }
}
