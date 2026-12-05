package csc207.mcp.app;

import csc207.mcp.entity.McpServer;
import csc207.mcp.frameworks_and_drivers.data_access_object.HttpMcpkitDataAccessObject;
import csc207.mcp.interface_adapter.Session;
import csc207.mcp.interface_adapter.add_to_mcpkit.AddToMcpkitController;
import csc207.mcp.interface_adapter.add_to_mcpkit.AddToMcpkitPresenter;
import csc207.mcp.interface_adapter.mcpkit.McpkitViewModel;
import csc207.mcp.interface_adapter.notice.NoticeViewModel;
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
     * @param notices the shared notice channel the presenter publishes toasts to
     * @param mcpkitViewModel the shared MCP kit list updated after a successful add
     * @param session the current desktop session supplying the signed-in user ID
     * @return the wired controller and request-failure callback
     */
    public static WiredController<AddToMcpkitController> create(
            NoticeViewModel notices, McpkitViewModel mcpkitViewModel, Session session) {
        return assemble(remoteDataAccess(), new AddToMcpkitPresenter(notices, mcpkitViewModel),
                session);
    }

    /**
     * Assembles an {@link AddToMcpkitController} with an injected DAO and UI dispatcher for tests.
     *
     * @param dataAccess data-access gateway persisting MCP kit associations
     * @param notices the shared notice channel the presenter publishes toasts to
     * @param mcpkitViewModel the shared MCP kit list updated after a successful add
     * @param session the current desktop session supplying the signed-in user ID
     * @param uiDispatcher dispatcher used to apply MCP kit list updates
     * @return the wired controller and request-failure callback
     */
    public static WiredController<AddToMcpkitController> create(
            AddToMcpkitDataAccessInterface dataAccess,
            NoticeViewModel notices,
            McpkitViewModel mcpkitViewModel,
            Session session,
            Consumer<Runnable> uiDispatcher) {
        return assemble(dataAccess,
                new AddToMcpkitPresenter(notices, mcpkitViewModel, uiDispatcher), session);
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
