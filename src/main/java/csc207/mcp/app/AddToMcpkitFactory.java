package csc207.mcp.app;

import csc207.mcp.entity.McpServer;
import csc207.mcp.frameworks_and_drivers.data_access_object.HttpMcpkitDataAccessObject;
import csc207.mcp.interface_adapter.Session;
import csc207.mcp.interface_adapter.add_to_mcpkit.AddToMcpkitController;
import csc207.mcp.interface_adapter.add_to_mcpkit.AddToMcpkitPresenter;
import csc207.mcp.interface_adapter.mcpkit.McpkitViewModel;
import csc207.mcp.use_case.add_to_mcpkit.AddToMcpkitDataAccessInterface;
import csc207.mcp.use_case.add_to_mcpkit.AddToMcpkitInteractor;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Assembles the {@code AddToMcpkit} use case with either lazy remote HTTP data access or an
 * injected {@link AddToMcpkitDataAccessInterface} for testing.
 */
public final class AddToMcpkitFactory {
    private AddToMcpkitFactory() {}

    /**
     * Assembles a production {@link AddToMcpkitController} backed by remote HTTP MCP kit access.
     *
     * <p>Gateway URL and internal secret configuration are resolved lazily when adding executes so
     * controller construction on startup never blocks or throws.
     *
     * @param viewModel the shared MCP kit view model updated by the presenter
     * @param session the current desktop session supplying the signed-in user ID
     * @return the wired controller and request-failure callback
     */
    public static WiredController<AddToMcpkitController> create(
            McpkitViewModel viewModel, Session session) {
        return assemble(remoteDataAccess(), new AddToMcpkitPresenter(viewModel), session);
    }

    /**
     * Assembles an {@link AddToMcpkitController} with an injected DAO and custom UI dispatcher
     * for deterministic tests or custom thread scheduling.
     *
     * @param dataAccess data-access gateway persisting MCP kit associations
     * @param viewModel the shared MCP kit view model updated by the presenter
     * @param session the current desktop session supplying the signed-in user ID
     * @param uiDispatcher dispatcher used by the presenter to publish state updates
     * @return the wired controller and request-failure callback
     */
    public static WiredController<AddToMcpkitController> create(
            AddToMcpkitDataAccessInterface dataAccess,
            McpkitViewModel viewModel,
            Session session,
            Consumer<Runnable> uiDispatcher) {
        return assemble(dataAccess, new AddToMcpkitPresenter(viewModel, uiDispatcher), session);
    }

    private static AddToMcpkitDataAccessInterface remoteDataAccess() {
        Supplier<HttpMcpkitDataAccessObject> delegate =
                RemoteDbClientSupplier.lazyDao("mcpkit", HttpMcpkitDataAccessObject::new);
        return new AddToMcpkitDataAccessInterface() {
            @Override
            public boolean exists(String userId, String serverId) {
                return delegate.get().exists(userId, serverId);
            }

            @Override
            public List<McpServer> save(String userId, String serverId) {
                return delegate.get().save(userId, serverId);
            }
        };
    }

    private static WiredController<AddToMcpkitController> assemble(
            AddToMcpkitDataAccessInterface dataAccess,
            AddToMcpkitPresenter presenter,
            Session session) {
        AddToMcpkitInteractor interactor = new AddToMcpkitInteractor(dataAccess, presenter);
        return new WiredController<>(
                new AddToMcpkitController(interactor, session),
                presenter::prepareRequestFailureView);
    }
}
