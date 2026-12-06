package csc207.mcp.use_case.list_call_history;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import csc207.mcp.app.ListCallHistoryFactory;
import csc207.mcp.app.WiredController;
import csc207.mcp.entity.CallRecord;
import csc207.mcp.interface_adapter.list_call_history.CallHistoryState;
import csc207.mcp.interface_adapter.list_call_history.CallHistoryViewModel;
import csc207.mcp.interface_adapter.list_call_history.ListCallHistoryController;
import csc207.mcp.interface_adapter.list_call_history.ListCallHistoryPresenter;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

/**
 * Checks the list-call-history interactor (recent calls, usage slots, range statistics) and the
 * presenter's display formatting, assembled through {@link ListCallHistoryFactory}.
 */
class ListCallHistoryTest {
    private static final Instant NOW = Instant.parse("2026-12-04T14:30:00Z");

    /**
     * In-memory DAO that remembers what it was asked for. It returns every usage hour, even ones
     * outside the window, so the tests check that the interactor ignores them itself.
     */
    private static final class FakeDao implements ListCallHistoryDataAccessInterface {
        final List<CallRecord> records = new ArrayList<>();
        final List<HourlyUsage> usage = new ArrayList<>();
        boolean returnNull;
        boolean usageNull;
        int requestedLimit;
        Instant requestedSince;

        @Override
        public List<CallRecord> getRecentCallRecords(String userId, int limit) {
            requestedLimit = limit;
            return returnNull ? null : "u1".equals(userId) ? List.copyOf(records) : List.of();
        }

        @Override
        public List<HourlyUsage> getHourlyUsage(String userId, Instant since) {
            requestedSince = since;
            if (usageNull) {
                return null;
            }
            return List.copyOf(usage);
        }
    }

    private FakeDao dao;
    private CallHistoryViewModel model;
    private WiredController<ListCallHistoryController> wired;
    private ListCallHistoryController controller;

    @BeforeEach
    void setUp() {
        dao = new FakeDao();
        model = new CallHistoryViewModel();
        wired = ListCallHistoryFactory.create(
                dao, model, Runnable::run, Clock.fixed(NOW, ZoneOffset.UTC), ZoneOffset.UTC);
        controller = wired.controller();
    }

    /**
     * Recent calls and usage: two hours today, one yesterday, one six days ago, one too old, and
     * one after now that every range must ignore.
     */
    private void seedHistory() {
        dao.records.add(record("get_forecast", 1_500, CallRecord.Outcome.TIMEOUT,
                "2026-12-04T14:03:27Z"));
        dao.records.add(record("search_docs", 300, CallRecord.Outcome.SUCCESS,
                "2026-12-04T14:02:00Z"));
        dao.records.add(record("resolve_id", 400, CallRecord.Outcome.TOOL_ERROR,
                "2026-12-04T14:00:00Z"));
        dao.usage.add(usage("2026-11-20T10:00:00Z", 9, 9, 900));
        dao.usage.add(usage("2026-11-28T05:00:00Z", 5, 4, 1_000));
        dao.usage.add(usage("2026-12-03T10:00:00Z", 2, 2, 400));
        dao.usage.add(usage("2026-12-04T13:00:00Z", 1, 1, 200));
        dao.usage.add(usage("2026-12-04T14:00:00Z", 3, 2, 3_000));
        dao.usage.add(usage("2026-12-05T10:00:00Z", 7, 7, 700));
    }

    @Test
    void startsUnloaded() {
        assertTrue(!model.getState().loaded() && !model.getState().hasError(), "starts unloaded");
    }

    @Test
    void emptyHistoryHasNoStatisticsButFullBars() {
        load(controller, "u1");
        CallHistoryState state = model.getState();
        CallHistoryState.RangeUsage hourly = state.hourly();
        assertTrue(state.loaded() && state.rows().isEmpty(), "empty history is loaded");
        assertEquals("0", hourly.callCount(), "empty hourly history has zero calls");
        assertTrue(CallHistoryState.NO_VALUE.equals(hourly.successRate())
                        && CallHistoryState.NO_VALUE.equals(hourly.averageLatency()),
                "empty history shows no success rate or latency");
        assertEquals(ListCallHistoryInteractor.HISTORY_LIMIT, dao.requestedLimit,
                "interactor asks for the history limit");
        assertTrue(hourly.bars().size() == 24 && hourly.chartMax() == 4,
                "hourly range has 24 bars and a minimum axis of 4");
        assertTrue("calls in the last 24 hours".equals(hourly.usageCaption())
                        && "over the last 24 hours".equals(hourly.statCaption()),
                "hourly captions name the range");
        assertTrue(state.daily().bars().size() == 7 && "0".equals(state.daily().callCount()),
                "the same load fills the 7 daily bars");
    }

    @Test
    void oneReadCoversBothRanges() {
        seedHistory();
        load(controller, "u1");
        assertEquals(Instant.parse("2026-11-28T00:00:00Z"), dao.requestedSince,
                "usage is read once, from midnight six days ago");
        CallHistoryState state = model.getState();
        assertTrue("4".equals(state.hourly().callCount())
                        && "11".equals(state.daily().callCount()),
                "both ranges are summarized from that one read");
    }

    @Test
    void hourlyRangeSummarizesTheLast24Hours() {
        seedHistory();
        load(controller, "u1");
        CallHistoryState.RangeUsage state = model.getState().hourly();
        assertEquals(3, model.getState().rows().size(), "recent calls are listed");
        assertEquals("4", state.callCount(), "hourly statistics count only the last 24 hours");
        assertEquals("75%", state.successRate(), "hourly success rate is 3 of 4");
        assertEquals("800 ms", state.averageLatency(), "hourly latency is (3000+200)/4");
        CallHistoryState.Bar current = state.bars().get(23);
        assertTrue(current.success() == 2 && current.failed() == 1,
                "current hour stacks 2 ok, 1 failed");
        assertTrue(current.tooltip().contains("Dec 4, 14:00")
                        && current.tooltip().contains("3 calls, 1 failed"),
                "bar tooltip names the hour and its calls");
        assertTrue(state.bars().get(22).success() == 1 && state.bars().get(22).failed() == 0,
                "previous hour has its call");
        assertTrue("".equals(state.bars().get(0).label())
                        && "16:00".equals(state.bars().get(1).label()),
                "hourly labels appear every four hours");
    }

    @Test
    void rowsAreFormattedForDisplay() {
        seedHistory();
        load(controller, "u1");
        CallHistoryState state = model.getState();
        CallHistoryState.Row first = state.rows().get(0);
        assertEquals("Dec 4, 14:03:27", first.time(), "time is formatted in the given zone");
        assertEquals("1.5 s", first.latency(), "latency over a second is shown in seconds");
        assertTrue("Timeout".equals(first.status()) && !first.success(),
                "timeout row is a failure");
        assertEquals("mcp_test…", first.keyPrefix(), "key prefix ends with an ellipsis");
        assertTrue("OK".equals(state.rows().get(1).status()) && state.rows().get(1).success(),
                "successful row is labeled OK");
        assertEquals("Tool error", state.rows().get(2).status(), "tool error row is labeled");
        assertEquals("300 ms", state.rows().get(1).latency(), "short latency is in ms");
    }

    @Test
    void dailyRangeSummarizesTheLast7Days() {
        seedHistory();
        load(controller, "u1");
        CallHistoryState.RangeUsage state = model.getState().daily();
        assertEquals(7, state.bars().size(), "daily range has 7 bars");
        assertEquals("11", state.callCount(), "daily statistics cover the last 7 days");
        assertEquals("82%", state.successRate(), "daily success rate is 9 of 11");
        assertEquals("418 ms", state.averageLatency(), "daily latency is 4600/11 rounded");
        assertTrue("Today".equals(state.bars().get(6).label())
                        && "Nov 28".equals(state.bars().get(0).label()),
                "daily labels show dates and Today");
        assertTrue(state.bars().get(0).success() == 4 && state.bars().get(0).failed() == 1,
                "oldest day stacks its calls");
        assertEquals(2, state.bars().get(5).success(), "yesterday has its calls");
        assertTrue(state.bars().get(6).success() == 3 && state.bars().get(6).failed() == 1,
                "hours of today are merged into one bar");
        assertEquals(6, state.chartMax(), "axis rounds the peak of 5 up to 6");
        assertTrue("calls in the last 7 days".equals(state.usageCaption())
                        && "over the last 7 days".equals(state.statCaption()),
                "daily captions name the range");
    }

    @Test
    void daysFollowTheUserTimeZone() {
        dao.usage.add(usage("2026-12-04T02:00:00Z", 1, 1, 100));
        ZoneId toronto = ZoneId.of("America/Toronto");
        ListCallHistoryController torontoController = ListCallHistoryFactory.create(dao, model,
                Runnable::run, Clock.fixed(Instant.parse("2026-12-04T03:00:00Z"), ZoneOffset.UTC),
                toronto).controller();
        load(torontoController, "u1");
        CallHistoryState.RangeUsage state = model.getState().daily();
        assertTrue(state.bars().get(6).success() == 1
                        && "Dec 2".equals(state.bars().get(5).label()),
                "a call at 21:00 Toronto time counts toward that local day");
    }

    @Test
    void requestFailureKeepsTheLastData() {
        seedHistory();
        load(controller, "u1");
        wired.onRequestFailure().run();
        CallHistoryState state = model.getState();
        assertTrue(state.hasError() && state.rows().size() == 3,
                "request failure keeps the last loaded rows");
        assertTrue("4".equals(state.hourly().callCount())
                        && state.daily().bars().size() == 7,
                "request failure keeps both ranges");
        load(controller, "u1");
        assertFalse(model.getState().hasError(), "a successful reload clears the error");
    }

    @ParameterizedTest
    @EnumSource(CallRecord.Outcome.class)
    void outcomeMapsToTheUseCaseOutcome(CallRecord.Outcome outcome) {
        CallOutcome reported = CallRecordData.from(new CallRecord("u1", "k", "m", "M", "t",
                NOW, 1, outcome)).outcome();
        assertEquals(outcome.name(), reported.name());
        assertEquals(outcome.isSuccess(), reported.isSuccess());
    }

    @Test
    void blankUserIdIsRejected() {
        load(controller, "  ");
        assertTrue(model.getState().hasError(), "blank user id is rejected");
    }

    @Test
    void missingRequestOrUserIsRejectedWithoutDataAccess() {
        for (ListCallHistoryInputData input : new ListCallHistoryInputData[] {
                null, new ListCallHistoryInputData(null)}) {
            CallHistoryViewModel fresh = new CallHistoryViewModel();
            new ListCallHistoryInteractor(dao,
                    new ListCallHistoryPresenter(fresh, Runnable::run, ZoneOffset.UTC))
                    .listCallHistory(input);
            assertTrue(fresh.getState().hasError());
        }
        assertNull(dao.requestedSince, "nothing is read without a user");
    }

    @Test
    void resultsTreatMissingListsAsEmpty() {
        UsageSummary noSlots = new UsageSummary(UsageRange.DAILY, null, 0, 0, 0);
        assertTrue(noSlots.slots().isEmpty());
        assertTrue(new ListCallHistoryOutputData(null, noSlots, noSlots).getCalls().isEmpty());
    }

    @Test
    void nullHistoryIsReportedAsFailure() {
        dao.returnNull = true;
        load(controller, "u1");
        assertTrue(model.getState().hasError() && !model.getState().loaded(),
                "null history is reported as a failure");

        dao.returnNull = false;
        dao.usageNull = true;
        load(controller, "u1");
        assertTrue(model.getState().hasError() && !model.getState().loaded(),
                "null usage is reported as a failure");
    }

    /** Requests {@code userId}'s history through the controller. */
    private static void load(ListCallHistoryController controller, String userId) {
        controller.execute(userId);
    }

    private static CallRecord record(String tool, long millis, CallRecord.Outcome outcome,
            String at) {
        return new CallRecord("u1", "mcp_test", "m-deepwiki", "DeepWiki", tool,
                Instant.parse(at), millis, outcome);
    }

    private static HourlyUsage usage(String hour, int calls, int successes, long millis) {
        return new HourlyUsage(Instant.parse(hour), calls, successes, millis);
    }
}
