package csc207.mcp.app;

import csc207.mcp.entity.Mcp;
import csc207.mcp.frameworks_and_drivers.data_access_object.HttpDbClient;
import csc207.mcp.frameworks_and_drivers.data_access_object.HttpLoadMcpsDataAccessObject;
import csc207.mcp.interface_adapter.MarketViewModel;
import csc207.mcp.interface_adapter.load_mcps.LoadMcpsController;
import csc207.mcp.interface_adapter.load_mcps.LoadMcpsPresenter;
import csc207.mcp.use_case.load_mcps.LoadMcpsDataAccessInterface;
import csc207.mcp.use_case.load_mcps.LoadMcpsInteractor;
import java.util.List;
import java.util.function.Consumer;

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
     * @return the assembled {@link LoadMcpsController}
     */
    public static LoadMcpsController create(MarketViewModel viewModel) {
        return create(remoteDataAccess(), viewModel);
    }

    /**
     * Assembles a {@link LoadMcpsController} using the provided data-access implementation and the
     * default JavaFX UI thread dispatcher.
     *
     * @param dataAccess data-access gateway supplying marketplace MCP entries
     * @param viewModel the shared marketplace view model updated by the presenter
     * @return the assembled {@link LoadMcpsController}
     */
    public static LoadMcpsController create(LoadMcpsDataAccessInterface dataAccess,
                                            MarketViewModel viewModel) {
        return assemble(dataAccess, new LoadMcpsPresenter(viewModel));
    }

    /**
     * Assembles a {@link LoadMcpsController} with a custom UI dispatcher for deterministic tests or
     * custom thread scheduling.
     *
     * @param dataAccess data-access gateway supplying marketplace MCP entries
     * @param viewModel the shared marketplace view model updated by the presenter
     * @param uiDispatcher dispatcher used by the presenter to publish state updates
     * @return the assembled {@link LoadMcpsController}
     */
    public static LoadMcpsController create(LoadMcpsDataAccessInterface dataAccess,
                                            MarketViewModel viewModel,
                                            Consumer<Runnable> uiDispatcher) {
        return assemble(dataAccess, new LoadMcpsPresenter(viewModel, uiDispatcher));
    }

    /**
     * Assembles catalog loading with an application-provided presenter.
     *
     * @param presenter shared presenter used by the interactor and page binding
     * @return the assembled catalog load controller
     */
    public static LoadMcpsController create(LoadMcpsPresenter presenter) {
        return assemble(remoteDataAccess(), presenter);
    }

    /**
     * Creates a lazy {@link LoadMcpsDataAccessInterface} that initializes an
     * {@link HttpLoadMcpsDataAccessObject} from system properties or environment variables on first
     * invocation.
     *
     * @return lazy remote marketplace data-access adapter
     */
    private static LoadMcpsDataAccessInterface remoteDataAccess() {
        return new LoadMcpsDataAccessInterface() {
            private HttpLoadMcpsDataAccessObject delegate;

            @Override
            public List<Mcp> loadAllMcps() {
                if (delegate == null) {
                    String baseUrl = System.getProperty("mcp.gateway.url",
                            System.getenv("MCP_GATEWAY_URL"));
                    String secret = System.getProperty("mcp.internal.secret",
                            System.getenv("MCP_INTERNAL_SECRET"));
                    if (baseUrl == null || baseUrl.isBlank()
                            || secret == null || secret.isBlank()) {
                        throw new IllegalStateException("Remote marketplace is not configured");
                    }
                    delegate = new HttpLoadMcpsDataAccessObject(new HttpDbClient(baseUrl, secret));
                }
                return delegate.loadAllMcps();
            }
        };
    }

    private static LoadMcpsController assemble(LoadMcpsDataAccessInterface dataAccess,
                                               LoadMcpsPresenter presenter) {
        LoadMcpsInteractor interactor = new LoadMcpsInteractor(dataAccess, presenter);
        return new LoadMcpsController(interactor);
    }
}
