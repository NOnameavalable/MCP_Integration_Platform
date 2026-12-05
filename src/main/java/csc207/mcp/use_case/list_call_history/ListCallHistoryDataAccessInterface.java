package csc207.mcp.use_case.list_call_history;

import csc207.mcp.entity.CallRecord;
import java.time.Instant;
import java.util.List;

/** Reads a user's gateway call history and hourly usage totals. */
public interface ListCallHistoryDataAccessInterface {
    /** Returns at most {@code limit} of the user's calls, newest first. */
    List<CallRecord> getRecentCallRecords(String userId, int limit);

    /** Returns the user's hourly totals for hours starting at or after {@code since}. */
    List<HourlyUsage> getHourlyUsage(String userId, Instant since);
}
