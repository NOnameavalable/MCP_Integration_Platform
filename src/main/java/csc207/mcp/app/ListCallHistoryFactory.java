package csc207.mcp.app;

import csc207.mcp.frameworks_and_drivers.data_access_object.HttpCallRecordDataAccessObject;
import csc207.mcp.interface_adapter.list_call_history.CallHistoryViewModel;
import csc207.mcp.interface_adapter.list_call_history.ListCallHistoryController;
import csc207.mcp.interface_adapter.list_call_history.ListCallHistoryPresenter;
import csc207.mcp.entity.CallRecord;
import csc207.mcp.use_case.list_call_history.HourlyUsage;
import csc207.mcp.use_case.list_call_history.ListCallHistoryDataAccessInterface;
import csc207.mcp.use_case.list_call_history.ListCallHistoryInteractor;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Assembles the {@code ListCallHistory} use case with either lazy remote HTTP data access or an
 * injected {@link ListCallHistoryDataAccessInterface} for testing.
 */
public final class ListCallHistoryFactory {
    private ListCallHistoryFactory() {}

    /**
     * Assembles a production controller backed by the remote gateway.
     *
     * <p>Gateway configuration is resolved lazily when history loading executes so controller
     * construction on startup never blocks or throws.
     */
    public static WiredController<ListCallHistoryController> create(CallHistoryViewModel viewModel) {
        Supplier<HttpCallRecordDataAccessObject> delegate =
                RemoteDbClientSupplier.lazyDao("call history", HttpCallRecordDataAccessObject::new);
        ListCallHistoryDataAccessInterface dataAccess = new ListCallHistoryDataAccessInterface() {
            @Override
            public List<CallRecord> getRecentCallRecords(String userId, int limit) {
                return delegate.get().getRecentCallRecords(userId, limit);
            }

            @Override
            public List<HourlyUsage> getHourlyUsage(String userId, Instant since) {
                return delegate.get().getHourlyUsage(userId, since);
            }
        };
        ListCallHistoryPresenter presenter = new ListCallHistoryPresenter(viewModel);
        return assemble(new ListCallHistoryInteractor(dataAccess, presenter), presenter);
    }

    /** Assembles a controller with an injected DAO, dispatcher, clock, and time zone for tests. */
    public static WiredController<ListCallHistoryController> create(
            ListCallHistoryDataAccessInterface dataAccess, CallHistoryViewModel viewModel,
            Consumer<Runnable> uiDispatcher, Clock clock, ZoneId zone) {
        ListCallHistoryPresenter presenter =
                new ListCallHistoryPresenter(viewModel, uiDispatcher, zone);
        return assemble(new ListCallHistoryInteractor(dataAccess, presenter, clock, zone),
                presenter);
    }

    /**
     * Returns the public MCP endpoint agents connect to, derived from the configured gateway URL,
     * or {@code null} when the gateway URL is not configured.
     */
    public static String mcpEndpoint() {
        String baseUrl = RemoteDbClientSupplier.gatewayBaseUrl();
        if (baseUrl == null || baseUrl.isBlank()) {
            return null;
        }
        String trimmed = baseUrl.strip();
        while (trimmed.endsWith("/")) {
            trimmed = trimmed.substring(0, trimmed.length() - 1);
        }
        return trimmed + "/mcp";
    }

    private static WiredController<ListCallHistoryController> assemble(
            ListCallHistoryInteractor interactor, ListCallHistoryPresenter presenter) {
        return new WiredController<>(
                new ListCallHistoryController(interactor), presenter::prepareRequestFailureView);
    }
}
