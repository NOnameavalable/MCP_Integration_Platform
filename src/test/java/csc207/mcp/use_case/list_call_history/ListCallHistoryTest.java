package csc207.mcp.use_case.list_call_history;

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

/**
 * Checks the list-call-history interactor (recent calls, usage slots, range statistics) and the
 * presenter's display formatting, assembled through {@link ListCallHistoryFactory}.
 */
public final class ListCallHistoryTest {
    private static final Instant NOW = Instant.parse("2026-12-04T14:30:00Z");
    private static int checks;

    private ListCallHistoryTest() {}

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

    public static void main(String[] args) {
        FakeDao dao = new FakeDao();
        CallHistoryViewModel model = new CallHistoryViewModel();
        WiredController<ListCallHistoryController> wired = ListCallHistoryFactory.create(
                dao, model, Runnable::run, Clock.fixed(NOW, ZoneOffset.UTC), ZoneOffset.UTC);
        ListCallHistoryController controller = wired.controller();

        // Initial state.
        check(!model.getState().loaded() && !model.getState().hasError(), "starts unloaded");

        // Empty history: no statistics, but a full set of empty hourly bars.
        load(model, controller, "u1", UsageRange.HOURLY);
        CallHistoryState state = model.getState();
        check(state.loaded() && state.rows().isEmpty(), "empty history is loaded");
        check("0".equals(state.callCount()) && !state.loading() && !state.daily(),
                "empty hourly history has zero calls and is not loading");
        check(CallHistoryState.NO_VALUE.equals(state.successRate())
                        && CallHistoryState.NO_VALUE.equals(state.averageLatency()),
                "empty history shows no success rate or latency");
        check(dao.requestedLimit == ListCallHistoryInteractor.HISTORY_LIMIT,
                "interactor asks for the history limit");
        check(state.bars().size() == 24 && state.chartMax() == 4,
                "hourly range has 24 bars and a minimum axis of 4");
        check("calls in the last 24 hours".equals(state.usageCaption())
                        && "over the last 24 hours".equals(state.statCaption()),
                "hourly captions name the range");
        check(Instant.parse("2026-12-03T15:00:00Z").equals(dao.requestedSince),
                "hourly usage starts 23 hours before the current hour");

        // Recent calls and formatting.
        dao.records.add(record("get_forecast", 1_500, CallRecord.Outcome.TIMEOUT,
                "2026-12-04T14:03:27Z"));
        dao.records.add(record("search_docs", 300, CallRecord.Outcome.SUCCESS,
                "2026-12-04T14:02:00Z"));
        dao.records.add(record("resolve_id", 400, CallRecord.Outcome.TOOL_ERROR,
                "2026-12-04T14:00:00Z"));
        // Usage: two hours today, one yesterday morning, one six days ago, one too old.
        dao.usage.add(usage("2026-11-20T10:00:00Z", 9, 9, 900));
        dao.usage.add(usage("2026-11-28T05:00:00Z", 5, 4, 1_000));
        dao.usage.add(usage("2026-12-03T10:00:00Z", 2, 2, 400));
        dao.usage.add(usage("2026-12-04T13:00:00Z", 1, 1, 200));
        dao.usage.add(usage("2026-12-04T14:00:00Z", 3, 2, 3_000));

        load(model, controller, "u1", UsageRange.HOURLY);
        state = model.getState();
        check(state.rows().size() == 3, "recent calls are listed");
        check("4".equals(state.callCount()), "hourly statistics count only the last 24 hours");
        check("75%".equals(state.successRate()), "hourly success rate is 3 of 4");
        check("800 ms".equals(state.averageLatency()), "hourly latency is (3000+200)/4");
        CallHistoryState.Bar current = state.bars().get(23);
        check(current.success() == 2 && current.failed() == 1, "current hour stacks 2 ok, 1 failed");
        check(current.tooltip().contains("Dec 4, 14:00")
                        && current.tooltip().contains("3 calls, 1 failed"),
                "bar tooltip names the hour and its calls");
        check(state.bars().get(22).success() == 1 && state.bars().get(22).failed() == 0,
                "previous hour has its call");
        check("".equals(state.bars().get(0).label()) && "16:00".equals(state.bars().get(1).label()),
                "hourly labels appear every four hours");

        CallHistoryState.Row first = state.rows().get(0);
        check("Dec 4, 14:03:27".equals(first.time()), "time is formatted in the given zone");
        check("1.5 s".equals(first.latency()), "latency over a second is shown in seconds");
        check("Timeout".equals(first.status()) && !first.success(), "timeout row is a failure");
        check("mcp_test…".equals(first.keyPrefix()), "key prefix ends with an ellipsis");
        check("OK".equals(state.rows().get(1).status()) && state.rows().get(1).success(),
                "successful row is labeled OK");
        check("Tool error".equals(state.rows().get(2).status()), "tool error row is labeled");
        check("300 ms".equals(state.rows().get(1).latency()), "short latency is in ms");

        load(model, controller, "u1", UsageRange.DAILY);
        state = model.getState();
        check(Instant.parse("2026-11-28T00:00:00Z").equals(dao.requestedSince),
                "daily usage starts at midnight six days ago");
        check(state.bars().size() == 7, "daily range has 7 bars");
        check("11".equals(state.callCount()) && state.daily(), "daily statistics cover the last 7 days");
        check("82%".equals(state.successRate()), "daily success rate is 9 of 11");
        check("418 ms".equals(state.averageLatency()), "daily latency is 4600/11 rounded");
        check("Today".equals(state.bars().get(6).label())
                        && "Nov 28".equals(state.bars().get(0).label()),
                "daily labels show dates and Today");
        check(state.bars().get(0).success() == 4 && state.bars().get(0).failed() == 1,
                "oldest day stacks its calls");
        check(state.bars().get(5).success() == 2, "yesterday has its calls");
        check(state.bars().get(6).success() == 3 && state.bars().get(6).failed() == 1,
                "hours of today are merged into one bar");
        check(state.chartMax() == 6, "axis rounds the peak of 5 up to 6");
        check("calls in the last 7 days".equals(state.usageCaption())
                        && "over the last 7 days".equals(state.statCaption()),
                "daily captions name the range");

        // Days follow the user's time zone, not UTC.
        FakeDao torontoDao = new FakeDao();
        torontoDao.usage.add(usage("2026-12-04T02:00:00Z", 1, 1, 100));
        CallHistoryViewModel torontoModel = new CallHistoryViewModel();
        ZoneId toronto = ZoneId.of("America/Toronto");
        load(torontoModel, ListCallHistoryFactory.create(torontoDao, torontoModel, Runnable::run,
                Clock.fixed(Instant.parse("2026-12-04T03:00:00Z"), ZoneOffset.UTC), toronto)
                .controller(), "u1", UsageRange.DAILY);
        CallHistoryState torontoState = torontoModel.getState();
        check(torontoState.bars().get(6).success() == 1
                        && "Dec 2".equals(torontoState.bars().get(5).label()),
                "a call at 21:00 Toronto time counts toward that local day");

        // A failed refresh ends loading, keeps the last data and range, and shows an error.
        model.setState(model.getState().withLoading("u1"));
        check(model.getState().loading(), "withLoading marks the state as loading");
        wired.onRequestFailure().run();
        state = model.getState();
        check(state.hasError() && state.rows().size() == 3 && state.bars().size() == 7,
                "request failure keeps the last loaded rows and bars");
        check(!state.loading() && state.daily(), "request failure ends loading, keeps the range");
        load(model, controller, "u1", UsageRange.DAILY);
        check(!model.getState().hasError(), "a successful reload clears the error");

        // Answers are kept only while the page is waiting for that user's history.
        CallHistoryState loadedU1 = model.getState();
        controller.execute("u1", UsageRange.HOURLY);
        check(model.getState() == loadedU1, "an answer nobody is waiting for is dropped");
        model.setState(CallHistoryState.initial());
        controller.execute("u1", UsageRange.DAILY);
        check(!model.getState().loaded() && model.getState().rows().isEmpty(),
                "an answer arriving after logout is dropped");
        model.setState(loadedU1.withLoading("u2"));
        check(model.getState().rows().isEmpty() && !model.getState().loaded(),
                "loading for another user clears the previous user's data");
        controller.execute("u1", UsageRange.DAILY);
        check(model.getState().isLoadingFor("u2") && model.getState().rows().isEmpty(),
                "the previous user's answer does not reach the new user");
        CallHistoryState u2Loading = model.getState();
        model.setState(u2Loading.withLoading("u2"));
        check(model.getState().isLoadingFor("u2"), "reloading the same user keeps its state");

        // Outcomes are reported with the use case's own type, one for each entity outcome.
        for (CallRecord.Outcome outcome : CallRecord.Outcome.values()) {
            CallOutcome reported = CallRecordData.from(new CallRecord("u1", "k", "m", "M", "t",
                    NOW, 1, outcome)).outcome();
            check(reported.name().equals(outcome.name())
                            && reported.isSuccess() == outcome.isSuccess(),
                    "outcome " + outcome + " maps to the use case outcome");
        }

        // Invalid user and a DAO returning null.
        load(model, controller, "  ", UsageRange.HOURLY);
        check(model.getState().hasError(), "blank user id is rejected");
        FakeDao nullDao = new FakeDao();
        nullDao.returnNull = true;
        CallHistoryViewModel nullModel = new CallHistoryViewModel();
        load(nullModel, ListCallHistoryFactory.create(nullDao, nullModel, Runnable::run,
                Clock.fixed(NOW, ZoneOffset.UTC), ZoneOffset.UTC).controller(),
                "u1", UsageRange.HOURLY);
        check(nullModel.getState().hasError() && !nullModel.getState().loaded(),
                "null history is reported as a failure");

        System.out.println("ListCallHistoryTest checks passed: " + checks);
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

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
        checks++;
    }
}
