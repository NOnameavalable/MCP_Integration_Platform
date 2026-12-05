package csc207.mcp.use_case.list_call_history;

import csc207.mcp.entity.CallRecord;
import java.time.Instant;

/**
 * Plain snapshot of one gateway call for outer layers.
 *
 * @param startedAt when the call started
 * @param mcpName display name of the MCP server that served the call
 * @param toolName name of the called tool
 * @param keyPrefix display prefix of the API key that made the call
 * @param durationMillis how long the call took, in milliseconds
 * @param outcome how the call ended
 */
public record CallRecordData(Instant startedAt, String mcpName, String toolName,
        String keyPrefix, long durationMillis, CallOutcome outcome) {

    /** Copies the fields outer layers need from {@code record}. */
    public static CallRecordData from(CallRecord record) {
        return new CallRecordData(record.getStartedAt(), record.getMcpName(),
                record.getToolName(), record.getKeyPrefix(), record.getDurationMillis(),
                CallOutcome.from(record.getOutcome()));
    }
}
