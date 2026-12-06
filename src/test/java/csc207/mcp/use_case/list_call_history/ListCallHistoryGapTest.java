package csc207.mcp.use_case.list_call_history;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import csc207.mcp.entity.CallRecord;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.Test;

class ListCallHistoryGapTest {
    private static final Instant NOW = Instant.parse("2026-01-02T12:30:00Z");

    private static final class Out implements ListCallHistoryOutputBoundary {
        String error;
        ListCallHistoryOutputData data;

        @Override
        public void prepareSuccessView(ListCallHistoryOutputData outputData) {
            this.data = outputData;
        }

        @Override
        public void prepareFailView(String message) {
            this.error = message;
        }
    }

    private static ListCallHistoryDataAccessInterface dao(
            List<CallRecord> records, List<HourlyUsage> usage) {
        return new ListCallHistoryDataAccessInterface() {
            @Override
            public List<CallRecord> getRecentCallRecords(String userId, int limit) {
                return records;
            }

            @Override
            public List<HourlyUsage> getHourlyUsage(String userId, Instant since) {
                return usage;
            }
        };
    }

    @Test
    void defaultConstructorRejectsMissingInputOrUser() {
        for (ListCallHistoryInputData input : new ListCallHistoryInputData[] {
                null, new ListCallHistoryInputData(null, UsageRange.DAILY)}) {
            Out out = new Out();
            new ListCallHistoryInteractor(dao(List.of(), List.of()), out).listCallHistory(input);
            assertEquals("Log in to see your call history.", out.error);
        }
    }

    @Test
    void eitherNullResultFails() {
        Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);
        Out recordsMissing = new Out();
        new ListCallHistoryInteractor(dao(null, List.of()), recordsMissing, clock, ZoneOffset.UTC)
                .listCallHistory(new ListCallHistoryInputData("u1", UsageRange.HOURLY));
        assertEquals("Unable to load your call history.", recordsMissing.error);

        Out usageMissing = new Out();
        new ListCallHistoryInteractor(dao(List.of(), null), usageMissing, clock, ZoneOffset.UTC)
                .listCallHistory(new ListCallHistoryInputData("u1", UsageRange.HOURLY));
        assertEquals("Unable to load your call history.", usageMissing.error);
    }

    @Test
    void usageOutsideTheWindowIsIgnored() {
        List<HourlyUsage> usage = List.of(
                new HourlyUsage(Instant.parse("2026-01-01T10:00:00Z"), 5, 5, 500),
                new HourlyUsage(Instant.parse("2026-01-02T12:00:00Z"), 2, 1, 40),
                new HourlyUsage(Instant.parse("2026-01-02T14:00:00Z"), 7, 7, 700));
        Out out = new Out();
        new ListCallHistoryInteractor(dao(List.of(), usage), out,
                Clock.fixed(NOW, ZoneOffset.UTC), ZoneOffset.UTC)
                .listCallHistory(new ListCallHistoryInputData("u1", UsageRange.HOURLY));
        assertEquals(2, out.data.getCallCount());
        assertEquals(1, out.data.getSuccessCount());
        assertEquals(20, out.data.getAverageDurationMillis());
        UsageSlot last = out.data.getSlots().get(23);
        assertEquals(1, last.successCount());
        assertEquals(1, last.failureCount());
    }

    @Test
    void dataObjectsFillDefaults() {
        assertEquals(UsageRange.HOURLY, new ListCallHistoryInputData("u1", null).getRange());
        ListCallHistoryOutputData empty =
                new ListCallHistoryOutputData(null, UsageRange.DAILY, null, 0, 0, 0);
        assertTrue(empty.getCalls().isEmpty());
        assertTrue(empty.getSlots().isEmpty());
    }
}
