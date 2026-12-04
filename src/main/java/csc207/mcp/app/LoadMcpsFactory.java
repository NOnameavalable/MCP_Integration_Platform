package csc207.mcp.app;

import csc207.mcp.frameworks_and_drivers.data_access_object.HttpLoadMcpsDataAccessObject;
import csc207.mcp.interface_adapter.MarketViewModel;
import csc207.mcp.interface_adapter.load_mcps.LoadMcpsController;
import csc207.mcp.interface_adapter.load_mcps.LoadMcpsPresenter;
import csc207.mcp.use_case.load_mcps.LoadMcpsDataAccessInterface;
import csc207.mcp.use_case.load_mcps.LoadMcpsInteractor;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Assembles the {@code LoadMcps} use case with either lazy remote HTTP data access or an injected
 * {@link LoadMcpsDataAccessInterface} for testing.
 */
public final class LoadMcpsFactory {
    private LoadMcpsFactory() {}

    /**
     * Assembles a production {@link LoadMcpsController} backed by remote HTTP catalog access.
     *
     * <p>Gateway URL and internal secret configuration are resolved lazily when catalog loading
     * executes so controller construction on startup never blocks or throws.
     *
     * @param viewModel the shared marketplace view model updated by the presenter
     * @return the wired controller and request-failure callback
     */
    public static WiredController<LoadMcpsController> create(MarketViewModel viewModel) {
        return assemble(remoteDataAccess(), new LoadMcpsPresenter(viewModel));
    }

    /**
     * Assembles a {@link LoadMcpsController} with an injected DAO and custom UI dispatcher for
     * deterministic tests or custom thread scheduling.
     *
     * @param dataAccess data-access gateway supplying marketplace MCP entries
     * @param viewModel the shared marketplace view model updated by the presenter
     * @param uiDispatcher dispatcher used by the presenter to publish state updates
     * @return the wired controller and request-failure callback
     */
    public static WiredController<LoadMcpsController> create(
            LoadMcpsDataAccessInterface dataAccess,
            MarketViewModel viewModel,
            Consumer<Runnable> uiDispatcher) {
        return assemble(dataAccess, new LoadMcpsPresenter(viewModel, uiDispatcher));
    }

    private static LoadMcpsDataAccessInterface remoteDataAccess() {
        Supplier<HttpLoadMcpsDataAccessObject> delegate =
                RemoteDbClientSupplier.lazyDao("marketplace", HttpLoadMcpsDataAccessObject::new);
        return () -> delegate.get().loadAllMcps();
    }

    private static WiredController<LoadMcpsController> assemble(
            LoadMcpsDataAccessInterface dataAccess, LoadMcpsPresenter presenter) {
        LoadMcpsInteractor interactor = new LoadMcpsInteractor(dataAccess, presenter);
        return new WiredController<>(
                new LoadMcpsController(interactor), presenter::prepareRequestFailureView);
    }
}
