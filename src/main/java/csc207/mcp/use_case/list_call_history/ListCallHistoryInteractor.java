package csc207.mcp.use_case.list_call_history;

import csc207.mcp.entity.CallRecord;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Loads a user's most recent gateway calls and their usage over both the last 24 hours and the
 * last 7 days, so switching between the two needs no second request.
 */
public class ListCallHistoryInteractor implements ListCallHistoryInputBoundary {
    /** How many recent calls the history table shows. */
    public static final int HISTORY_LIMIT = 50;
    /** Number of hourly slots in {@link UsageRange#HOURLY}. */
    public static final int HOURLY_SLOTS = 24;
    /** Number of daily slots in {@link UsageRange#DAILY}. */
    public static final int DAILY_SLOTS = 7;

    private final ListCallHistoryDataAccessInterface dataAccess;
    private final ListCallHistoryOutputBoundary presenter;
    private final Clock clock;
    private final ZoneId zone;

    /** Uses the system clock and time zone. */
    public ListCallHistoryInteractor(ListCallHistoryDataAccessInterface dataAccess,
            ListCallHistoryOutputBoundary presenter) {
        this(dataAccess, presenter, Clock.systemUTC(), ZoneId.systemDefault());
    }

    /** Uses an explicit clock and the time zone that decides where each day starts. */
    public ListCallHistoryInteractor(ListCallHistoryDataAccessInterface dataAccess,
            ListCallHistoryOutputBoundary presenter, Clock clock, ZoneId zone) {
        this.dataAccess = Objects.requireNonNull(dataAccess, "dataAccess must not be null");
        this.presenter = Objects.requireNonNull(presenter, "presenter must not be null");
        this.clock = Objects.requireNonNull(clock, "clock must not be null");
        this.zone = Objects.requireNonNull(zone, "zone must not be null");
    }

    @Override
    public void listCallHistory(ListCallHistoryInputData inputData) {
        if (inputData == null || inputData.getUserId() == null
                || inputData.getUserId().isBlank()) {
            presenter.prepareFailView("Log in to see your call history.");
            return;
        }
        String userId = inputData.getUserId();
        List<Instant> hourlyStarts = slotStarts(UsageRange.HOURLY);
        List<Instant> dailyStarts = slotStarts(UsageRange.DAILY);
        // One read covers both ranges: the last 24 hours lie within the last 7 days.
        Instant since = hourlyStarts.get(0).isBefore(dailyStarts.get(0))
                ? hourlyStarts.get(0) : dailyStarts.get(0);
        List<CallRecord> records = dataAccess.getRecentCallRecords(userId, HISTORY_LIMIT);
        List<HourlyUsage> usage = dataAccess.getHourlyUsage(userId, since);
        if (records == null || usage == null) {
            presenter.prepareFailView("Unable to load your call history.");
            return;
        }
        List<CallRecordData> calls = new ArrayList<>(records.size());
        for (CallRecord record : records) {
            calls.add(CallRecordData.from(record));
        }
        presenter.prepareSuccessView(new ListCallHistoryOutputData(calls,
                summarize(UsageRange.HOURLY, hourlyStarts, usage),
                summarize(UsageRange.DAILY, dailyStarts, usage)));
    }

    /** Adds up the hours of {@code usage} that fall into the slots starting at {@code starts}. */
    private UsageSummary summarize(UsageRange range, List<Instant> starts,
            List<HourlyUsage> usage) {
        int[] success = new int[starts.size()];
        int[] failure = new int[starts.size()];
        int callCount = 0;
        int successCount = 0;
        long totalMillis = 0;
        for (HourlyUsage hour : usage) {
            int slot = slotIndex(range, starts.get(0), hour.hourStart());
            if (slot < 0 || slot >= starts.size()) {
                continue;
            }
            success[slot] += hour.successCount();
            failure[slot] += hour.callCount() - hour.successCount();
            callCount += hour.callCount();
            successCount += hour.successCount();
            totalMillis += hour.totalDurationMillis();
        }
        List<UsageSlot> slots = new ArrayList<>(starts.size());
        for (int i = 0; i < starts.size(); i++) {
            slots.add(new UsageSlot(starts.get(i), success[i], failure[i]));
        }
        long average = callCount == 0 ? 0 : Math.round((double) totalMillis / callCount);
        return new UsageSummary(range, slots, callCount, successCount, average);
    }

    /** Returns the start of every slot in {@code range}, oldest first. */
    private List<Instant> slotStarts(UsageRange range) {
        List<Instant> starts = new ArrayList<>();
        if (range == UsageRange.HOURLY) {
            Instant currentHour = clock.instant().truncatedTo(ChronoUnit.HOURS);
            for (int i = HOURLY_SLOTS - 1; i >= 0; i--) {
                starts.add(currentHour.minus(i, ChronoUnit.HOURS));
            }
        } else {
            LocalDate today = LocalDate.ofInstant(clock.instant(), zone);
            for (int i = DAILY_SLOTS - 1; i >= 0; i--) {
                starts.add(today.minusDays(i).atStartOfDay(zone).toInstant());
            }
        }
        return starts;
    }

    private int slotIndex(UsageRange range, Instant firstStart, Instant hourStart) {
        if (range == UsageRange.HOURLY) {
            return (int) Math.floorDiv(ChronoUnit.MINUTES.between(firstStart, hourStart), 60);
        }
        LocalDate firstDay = LocalDate.ofInstant(firstStart, zone);
        return (int) ChronoUnit.DAYS.between(firstDay, LocalDate.ofInstant(hourStart, zone));
    }
}
