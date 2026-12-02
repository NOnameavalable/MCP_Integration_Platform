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

/** Assembles catalog loading; callers may inject a DAO for testing. */
public final class LoadMcpsFactory {
    private LoadMcpsFactory() { }

    /** Production entry point; resolves remote configuration when catalog loading runs. */
    public static LoadMcpsController create(MarketViewModel viewModel) {
        return create(remoteDataAccess(), viewModel);
    }

    public static LoadMcpsController create(LoadMcpsDataAccessInterface dataAccess,
                                            MarketViewModel viewModel) {
        return assemble(dataAccess, new LoadMcpsPresenter(viewModel));
    }

    /** For tests or an application-provided UI dispatcher. */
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
