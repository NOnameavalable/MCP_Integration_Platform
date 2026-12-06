package csc207.mcp.use_case.list_call_history;

import java.util.List;

/**
 * Usage over one range: every hour or day of it, oldest first, and statistics over the whole
 * range.
 *
 * @param range the range the slots and statistics cover
 * @param slots every hour or day of the range, oldest first, empty ones included
 * @param callCount calls in the range
 * @param successCount calls in the range that succeeded
 * @param averageDurationMillis mean duration of calls in the range, or 0 when there are none
 */
public record UsageSummary(UsageRange range, List<UsageSlot> slots, int callCount,
        int successCount, long averageDurationMillis) {
    /** Copies the slots so the summary cannot change. */
    public UsageSummary {
        slots = slots == null ? List.of() : List.copyOf(slots);
    }
}
