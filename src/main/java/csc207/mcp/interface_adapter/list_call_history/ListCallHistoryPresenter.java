package csc207.mcp.interface_adapter.list_call_history;

import csc207.mcp.use_case.list_call_history.CallOutcome;
import csc207.mcp.use_case.list_call_history.CallRecordData;
import csc207.mcp.use_case.list_call_history.ListCallHistoryOutputBoundary;
import csc207.mcp.use_case.list_call_history.ListCallHistoryOutputData;
import csc207.mcp.use_case.list_call_history.UsageRange;
import csc207.mcp.use_case.list_call_history.UsageSlot;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.function.Consumer;
import javafx.application.Platform;

/** Formats call history for the gateway page and publishes it on the UI thread. */
public final class ListCallHistoryPresenter implements ListCallHistoryOutputBoundary {
    private static final DateTimeFormatter TIME_FORMAT =
            DateTimeFormatter.ofPattern("MMM d, HH:mm:ss", Locale.ENGLISH);
    private static final DateTimeFormatter HOUR_LABEL =
            DateTimeFormatter.ofPattern("HH:mm", Locale.ENGLISH);
    private static final DateTimeFormatter HOUR_TOOLTIP =
            DateTimeFormatter.ofPattern("MMM d, HH:mm", Locale.ENGLISH);
    private static final DateTimeFormatter DAY_LABEL =
            DateTimeFormatter.ofPattern("MMM d", Locale.ENGLISH);
    private static final DateTimeFormatter DAY_TOOLTIP =
            DateTimeFormatter.ofPattern("EEE, MMM d", Locale.ENGLISH);
    /** Hourly bars are labeled every this many hours to keep the axis readable. */
    private static final int HOUR_LABEL_STEP = 4;

    private final CallHistoryViewModel viewModel;
    private final Consumer<Runnable> uiDispatcher;
    private final ZoneId zone;

    /** Creates a presenter that formats times in the system zone and updates on the FX thread. */
    public ListCallHistoryPresenter(CallHistoryViewModel viewModel) {
        this(viewModel, ListCallHistoryPresenter::dispatchToJavaFx, ZoneId.systemDefault());
    }

    /** Creates a presenter with an explicit dispatcher and time zone, for tests. */
    public ListCallHistoryPresenter(CallHistoryViewModel viewModel,
            Consumer<Runnable> uiDispatcher, ZoneId zone) {
        this.viewModel = Objects.requireNonNull(viewModel);
        this.uiDispatcher = Objects.requireNonNull(uiDispatcher);
        this.zone = Objects.requireNonNull(zone);
    }

    @Override
    public void prepareSuccessView(ListCallHistoryOutputData outputData) {
        Objects.requireNonNull(outputData);
        List<CallHistoryState.Row> rows = new ArrayList<>();
        for (CallRecordData call : outputData.getCalls()) {
            rows.add(new CallHistoryState.Row(
                    TIME_FORMAT.format(call.startedAt().atZone(zone)),
                    call.mcpName(),
                    call.toolName(),
                    call.keyPrefix() + "…",
                    formatLatency(call.durationMillis()),
                    statusLabel(call.outcome()),
                    call.outcome().isSuccess()));
        }
        int count = outputData.getCallCount();
        UsageRange range = outputData.getRange();
        String period = periodLabel(range);
        String successRate = count == 0 ? CallHistoryState.NO_VALUE
                : Math.round(100.0 * outputData.getSuccessCount() / count) + "%";
        String latency = count == 0 ? CallHistoryState.NO_VALUE
                : formatLatency(outputData.getAverageDurationMillis());
        List<CallHistoryState.Bar> bars = new ArrayList<>();
        int peak = 0;
        List<UsageSlot> slots = outputData.getSlots();
        for (int i = 0; i < slots.size(); i++) {
            UsageSlot slot = slots.get(i);
            bars.add(bar(range, slot, i == slots.size() - 1));
            peak = Math.max(peak, slot.callCount());
        }
        String userId = outputData.getUserId();
        publish(userId, new CallHistoryState(userId, true, false, range == UsageRange.DAILY,
                "", rows,
                Integer.toString(count), (count == 1 ? "call" : "calls") + " in the " + period,
                successRate, latency, "over the " + period, bars, chartMax(peak)));
    }

    private CallHistoryState.Bar bar(UsageRange range, UsageSlot slot, boolean current) {
        ZonedDateTime start = slot.start().atZone(zone);
        String label;
        String when;
        if (range == UsageRange.HOURLY) {
            label = start.getHour() % HOUR_LABEL_STEP == 0 ? HOUR_LABEL.format(start) : "";
            when = HOUR_TOOLTIP.format(start);
        } else {
            label = current ? "Today" : DAY_LABEL.format(start);
            when = DAY_TOOLTIP.format(start);
        }
        int calls = slot.callCount();
        String tooltip = when + "\n" + calls + (calls == 1 ? " call" : " calls");
        if (slot.failureCount() > 0) {
            tooltip += ", " + slot.failureCount() + " failed";
        }
        return new CallHistoryState.Bar(label, tooltip, slot.successCount(),
                slot.failureCount());
    }

    private static String periodLabel(UsageRange range) {
        return range == UsageRange.HOURLY ? "last 24 hours" : "last 7 days";
    }

    /** Rounds {@code peak} up to an even axis maximum: 4, 6, 8, 10, 20, 40, 60, 80, 100, … */
    static int chartMax(int peak) {
        int[] steps = {2, 4, 6, 8, 10};
        for (long base = 1; base <= Integer.MAX_VALUE / 10; base *= 10) {
            for (int step : steps) {
                long candidate = step * base;
                if (candidate >= Math.max(peak, CallHistoryState.MIN_CHART_MAX)) {
                    return (int) candidate;
                }
            }
        }
        return Integer.MAX_VALUE - 1;
    }

    @Override
    public void prepareFailView(String userId, String message) {
        String shown = message == null || message.isBlank()
                ? "Unable to load your call history." : message;
        uiDispatcher.accept(() -> {
            CallHistoryState current = viewModel.getState();
            if (current.isLoadingFor(userId)) {
                viewModel.setState(current.withError(shown));
            }
        });
    }

    /**
     * Presents a generic failure when a background request cannot complete. The caller checks
     * that the failed request is still the one the page is waiting for.
     */
    public void prepareRequestFailureView() {
        uiDispatcher.accept(() -> viewModel.setState(viewModel.getState().withError(
                "Couldn't reach the gateway. Check your connection and try again.")));
    }

    /**
     * Publishes {@code state} only if the page is still waiting for {@code userId}'s history, so
     * an answer that arrives after logging out or switching accounts is dropped.
     */
    private void publish(String userId, CallHistoryState state) {
        uiDispatcher.accept(() -> {
            if (viewModel.getState().isLoadingFor(userId)) {
                viewModel.setState(state);
            }
        });
    }

    static String formatLatency(long millis) {
        if (millis < 1000) {
            return millis + " ms";
        }
        return String.format(Locale.ENGLISH, "%.1f s", millis / 1000.0);
    }

    static String statusLabel(CallOutcome outcome) {
        return switch (outcome) {
            case SUCCESS -> "OK";
            case TOOL_ERROR -> "Tool error";
            case TIMEOUT -> "Timeout";
            case UNAVAILABLE -> "Unavailable";
            case INTERNAL_ERROR -> "Gateway error";
        };
    }

    private static void dispatchToJavaFx(Runnable action) {
        if (Platform.isFxApplicationThread()) {
            action.run();
        } else {
            Platform.runLater(action);
        }
    }
}
