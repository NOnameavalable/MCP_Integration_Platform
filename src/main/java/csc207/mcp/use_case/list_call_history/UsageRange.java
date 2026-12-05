package csc207.mcp.use_case.list_call_history;

/** Time span and granularity of the usage chart and statistics. */
public enum UsageRange {
    /** The last 24 hours, one slot per hour, the current hour included. */
    HOURLY,
    /** The last 7 days in the user's time zone, one slot per day, today included. */
    DAILY
}
