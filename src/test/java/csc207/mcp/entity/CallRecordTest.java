package csc207.mcp.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import org.junit.jupiter.api.Test;

class CallRecordTest {
    private static final Instant AT = Instant.parse("2026-01-01T10:00:00Z");

    @Test
    void keepsAllFields() {
        CallRecord record = new CallRecord("u1", "mcp_abc", "m1", "Weather", "forecast",
                AT, 0, CallRecord.Outcome.TIMEOUT);
        assertEquals("u1", record.getUserId());
        assertEquals("mcp_abc", record.getKeyPrefix());
        assertEquals("m1", record.getMcpId());
        assertEquals("Weather", record.getMcpName());
        assertEquals("forecast", record.getToolName());
        assertEquals(AT, record.getStartedAt());
        assertEquals(0, record.getDurationMillis());
        assertEquals(CallRecord.Outcome.TIMEOUT, record.getOutcome());
    }

    @Test
    void onlySuccessCountsAsSuccess() {
        for (CallRecord.Outcome outcome : CallRecord.Outcome.values()) {
            assertEquals(outcome == CallRecord.Outcome.SUCCESS, outcome.isSuccess());
        }
        assertTrue(CallRecord.Outcome.SUCCESS.isSuccess());
        assertFalse(CallRecord.Outcome.TOOL_ERROR.isSuccess());
    }

    @Test
    void rejectsInvalidValues() {
        assertThrows(IllegalArgumentException.class, () -> new CallRecord(null, "p", "m", "n",
                "t", AT, 1, CallRecord.Outcome.SUCCESS));
        assertThrows(IllegalArgumentException.class, () -> new CallRecord("u", " ", "m", "n",
                "t", AT, 1, CallRecord.Outcome.SUCCESS));
        assertThrows(IllegalArgumentException.class, () -> new CallRecord("u", "p", "m", "n",
                "t", AT, -1, CallRecord.Outcome.SUCCESS));
        assertThrows(NullPointerException.class, () -> new CallRecord("u", "p", "m", "n",
                "t", null, 1, CallRecord.Outcome.SUCCESS));
        assertThrows(NullPointerException.class, () -> new CallRecord("u", "p", "m", "n",
                "t", AT, 1, null));
    }
}
