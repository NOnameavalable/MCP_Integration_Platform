package csc207.mcp.use_case.list_call_history;

import java.time.Instant;

/**
 * A user's gateway call totals for one UTC hour.
 *
 * @param hourStart start of the hour, truncated to whole hours in UTC
 * @param callCount calls started in that hour
 * @param successCount how many of those calls succeeded
 * @param totalDurationMillis summed duration of those calls, in milliseconds
 */
public record HourlyUsage(Instant hourStart, int callCount, int successCount,
        long totalDurationMillis) {
}
