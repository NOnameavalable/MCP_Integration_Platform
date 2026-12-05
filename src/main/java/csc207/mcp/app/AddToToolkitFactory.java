package csc207.mcp.app;

import csc207.mcp.frameworks_and_drivers.data_access_object.HttpMcpkitDataAccessObject;
import csc207.mcp.interface_adapter.Session;
import csc207.mcp.interface_adapter.add_to_toolkit.AddToToolkitController;
import csc207.mcp.interface_adapter.add_to_toolkit.AddToToolkitPresenter;
import csc207.mcp.interface_adapter.mcpkit.McpkitViewModel;
import csc207.mcp.use_case.add_to_toolkit.AddToToolkitDataAccessInterface;
import csc207.mcp.use_case.add_to_toolkit.AddToToolkitInteractor;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Assembles the {@code AddToToolkit} use case with either lazy remote HTTP data access or an
 * injected {@link AddToToolkitDataAccessInterface} for testing.
 */
public final class AddToToolkitFactory {
    private AddToToolkitFactory() {}

    /**
     * Assembles a production {@link AddToToolkitController} backed by remote HTTP toolkit access.
     *
     * <p>Gateway URL and internal secret configuration are resolved lazily when adding executes so
     * controller construction on startup never blocks or throws.
     *
     * @param viewModel the shared toolkit view model updated by the presenter
     * @param session the current desktop session supplying the signed-in user ID
     * @return the wired controller and request-failure callback
     */
    public static WiredController<AddToToolkitController> create(
            McpkitViewModel viewModel, Session session) {
        return assemble(remoteDataAccess(), new AddToToolkitPresenter(viewModel), session);
    }

    /**
     * Assembles an {@link AddToToolkitController} with an injected DAO and custom UI dispatcher
     * for deterministic tests or custom thread scheduling.
     *
     * @param dataAccess data-access gateway persisting toolkit associations
     * @param viewModel the shared toolkit view model updated by the presenter
     * @param session the current desktop session supplying the signed-in user ID
     * @param uiDispatcher dispatcher used by the presenter to publish state updates
     * @return the wired controller and request-failure callback
     */
    public static WiredController<AddToToolkitController> create(
            AddToToolkitDataAccessInterface dataAccess,
            McpkitViewModel viewModel,
            Session session,
            Consumer<Runnable> uiDispatcher) {
        return assemble(dataAccess, new AddToToolkitPresenter(viewModel, uiDispatcher), session);
    }

    private static AddToToolkitDataAccessInterface remoteDataAccess() {
        Supplier<HttpMcpkitDataAccessObject> delegate =
                RemoteDbClientSupplier.lazyDao("toolkit", HttpMcpkitDataAccessObject::new);
        return new AddToToolkitDataAccessInterface() {
            @Override
            public boolean exists(String userId, String serverId) {
                return delegate.get().exists(userId, serverId);
            }

            @Override
            public void save(String userId, String serverId) {
                delegate.get().save(userId, serverId);
            }
        };
    }

    private static WiredController<AddToToolkitController> assemble(
            AddToToolkitDataAccessInterface dataAccess,
            AddToToolkitPresenter presenter,
            Session session) {
        AddToToolkitInteractor interactor = new AddToToolkitInteractor(dataAccess, presenter);
        return new WiredController<>(
                new AddToToolkitController(interactor, session),
                presenter::prepareRequestFailureView);
    }
}
