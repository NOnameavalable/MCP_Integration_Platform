package csc207.mcp.use_case.invoke;

import csc207.mcp.entity.CallRecord;

/** Stores a record of each tool call the gateway routes downstream. */
public interface CallRecordDataAccessInterface {
    /** Persists {@code record}. */
    void saveCallRecord(CallRecord record);
}
