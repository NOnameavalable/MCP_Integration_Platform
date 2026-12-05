package csc207.mcp.use_case.list_call_history;

import java.time.Instant;

/**
 * Calls in one hour or day of the usage chart.
 *
 * @param start when the slot begins
 * @param successCount calls in the slot that succeeded
 * @param failureCount calls in the slot that failed
 */
public record UsageSlot(Instant start, int successCount, int failureCount) {

    /** Returns all calls in the slot. */
    public int callCount() {
        return successCount + failureCount;
    }
}
