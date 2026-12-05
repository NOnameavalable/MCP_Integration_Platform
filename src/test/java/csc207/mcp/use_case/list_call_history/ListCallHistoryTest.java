package csc207.mcp.use_case.list_call_history;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import csc207.mcp.app.ListCallHistoryFactory;
import csc207.mcp.app.WiredController;
import csc207.mcp.entity.CallRecord;
import csc207.mcp.interface_adapter.list_call_history.CallHistoryState;
import csc207.mcp.interface_adapter.list_call_history.CallHistoryViewModel;
import csc207.mcp.interface_adapter.list_call_history.ListCallHistoryController;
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

    /** In-memory DAO that remembers what it was asked for. */
    private static final class FakeDao implements ListCallHistoryDataAccessInterface {
        final List<CallRecord> records = new ArrayList<>();
        final List<HourlyUsage> usage = new ArrayList<>();
        boolean returnNull;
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
            List<HourlyUsage> result = new ArrayList<>();
            for (HourlyUsage hour : usage) {
                if (!hour.hourStart().isBefore(since)) {
                    result.add(hour);
                }
            }
            return result;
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

    /** Recent calls and usage: two hours today, one yesterday, one six days ago, one too old. */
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
    }

    @Test
    void startsUnloaded() {
        assertTrue(!model.getState().loaded() && !model.getState().hasError(), "starts unloaded");
    }

    @Test
    void emptyHistoryHasNoStatisticsButFullHourlyBars() {
        load(model, controller, "u1", UsageRange.HOURLY);
        CallHistoryState state = model.getState();
        assertTrue(state.loaded() && state.rows().isEmpty(), "empty history is loaded");
        assertTrue("0".equals(state.callCount()) && !state.loading() && !state.daily(),
                "empty hourly history has zero calls and is not loading");
        assertTrue(CallHistoryState.NO_VALUE.equals(state.successRate())
                        && CallHistoryState.NO_VALUE.equals(state.averageLatency()),
                "empty history shows no success rate or latency");
        assertEquals(ListCallHistoryInteractor.HISTORY_LIMIT, dao.requestedLimit,
                "interactor asks for the history limit");
        assertTrue(state.bars().size() == 24 && state.chartMax() == 4,
                "hourly range has 24 bars and a minimum axis of 4");
        assertTrue("calls in the last 24 hours".equals(state.usageCaption())
                        && "over the last 24 hours".equals(state.statCaption()),
                "hourly captions name the range");
        assertEquals(Instant.parse("2026-12-03T15:00:00Z"), dao.requestedSince,
                "hourly usage starts 23 hours before the current hour");
    }

    @Test
    void hourlyRangeSummarizesTheLast24Hours() {
        seedHistory();
        load(model, controller, "u1", UsageRange.HOURLY);
        CallHistoryState state = model.getState();
        assertEquals(3, state.rows().size(), "recent calls are listed");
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
        load(model, controller, "u1", UsageRange.HOURLY);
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
        load(model, controller, "u1", UsageRange.DAILY);
        CallHistoryState state = model.getState();
        assertEquals(Instant.parse("2026-11-28T00:00:00Z"), dao.requestedSince,
                "daily usage starts at midnight six days ago");
        assertEquals(7, state.bars().size(), "daily range has 7 bars");
        assertTrue("11".equals(state.callCount()) && state.daily(),
                "daily statistics cover the last 7 days");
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
        load(model, torontoController, "u1", UsageRange.DAILY);
        CallHistoryState state = model.getState();
        assertTrue(state.bars().get(6).success() == 1
                        && "Dec 2".equals(state.bars().get(5).label()),
                "a call at 21:00 Toronto time counts toward that local day");
    }

    @Test
    void requestFailureKeepsTheLastDataAndRange() {
        seedHistory();
        load(model, controller, "u1", UsageRange.DAILY);
        model.setState(model.getState().withLoading("u1"));
        assertTrue(model.getState().loading(), "withLoading marks the state as loading");
        wired.onRequestFailure().run();
        CallHistoryState state = model.getState();
        assertTrue(state.hasError() && state.rows().size() == 3 && state.bars().size() == 7,
                "request failure keeps the last loaded rows and bars");
        assertTrue(!state.loading() && state.daily(),
                "request failure ends loading, keeps the range");
        load(model, controller, "u1", UsageRange.DAILY);
        assertFalse(model.getState().hasError(), "a successful reload clears the error");
    }

    @Test
    void answersAreKeptOnlyWhileWaitingForThatUser() {
        seedHistory();
        load(model, controller, "u1", UsageRange.DAILY);
        CallHistoryState loadedU1 = model.getState();
        controller.execute("u1", UsageRange.HOURLY);
        assertSame(loadedU1, model.getState(), "an answer nobody is waiting for is dropped");
        model.setState(CallHistoryState.initial());
        controller.execute("u1", UsageRange.DAILY);
        assertTrue(!model.getState().loaded() && model.getState().rows().isEmpty(),
                "an answer arriving after logout is dropped");
        model.setState(loadedU1.withLoading("u2"));
        assertTrue(model.getState().rows().isEmpty() && !model.getState().loaded(),
                "loading for another user clears the previous user's data");
        controller.execute("u1", UsageRange.DAILY);
        assertTrue(model.getState().isLoadingFor("u2") && model.getState().rows().isEmpty(),
                "the previous user's answer does not reach the new user");
        CallHistoryState u2Loading = model.getState();
        model.setState(u2Loading.withLoading("u2"));
        assertTrue(model.getState().isLoadingFor("u2"), "reloading the same user keeps its state");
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
        load(model, controller, "  ", UsageRange.HOURLY);
        assertTrue(model.getState().hasError(), "blank user id is rejected");
    }

    @Test
    void nullHistoryIsReportedAsFailure() {
        dao.returnNull = true;
        load(model, controller, "u1", UsageRange.HOURLY);
        assertTrue(model.getState().hasError() && !model.getState().loaded(),
                "null history is reported as a failure");
    }

    /** Loads like the page does: mark the state as waiting for {@code userId}, then request. */
    private static void load(CallHistoryViewModel model, ListCallHistoryController controller,
            String userId, UsageRange range) {
        model.setState(model.getState().withLoading(userId));
        controller.execute(userId, range);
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
