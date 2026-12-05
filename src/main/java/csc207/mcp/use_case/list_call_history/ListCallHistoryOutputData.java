package csc207.mcp.use_case.list_call_history;

import java.util.List;

/**
 * A user's recent gateway calls, newest first, plus usage over the selected range: one slot per
 * hour or day, oldest first, and statistics computed over the whole range.
 */
public class ListCallHistoryOutputData {
    private final String userId;
    private final List<CallRecordData> calls;
    private final UsageRange range;
    private final List<UsageSlot> slots;
    private final int callCount;
    private final int successCount;
    private final long averageDurationMillis;

    /**
     * Creates the output.
     *
     * @param userId the user whose history this is
     * @param calls recent calls, newest first
     * @param range the range the slots and statistics cover
     * @param slots every hour or day of the range, oldest first, empty ones included
     * @param callCount calls in the range
     * @param successCount calls in the range that succeeded
     * @param averageDurationMillis mean duration of calls in the range, or 0 when there are none
     */
    public ListCallHistoryOutputData(String userId, List<CallRecordData> calls,
            UsageRange range, List<UsageSlot> slots, int callCount, int successCount,
            long averageDurationMillis) {
        this.userId = userId;
        this.calls = calls == null ? List.of() : List.copyOf(calls);
        this.range = range;
        this.slots = slots == null ? List.of() : List.copyOf(slots);
        this.callCount = callCount;
        this.successCount = successCount;
        this.averageDurationMillis = averageDurationMillis;
    }

    public String getUserId() {
        return userId;
    }

    public List<CallRecordData> getCalls() {
        return calls;
    }

    public UsageRange getRange() {
        return range;
    }

    public List<UsageSlot> getSlots() {
        return slots;
    }

    public int getCallCount() {
        return callCount;
    }

    public int getSuccessCount() {
        return successCount;
    }

    public long getAverageDurationMillis() {
        return averageDurationMillis;
    }
}
