package csc207.mcp.app;

import csc207.mcp.entity.McpServer;
import csc207.mcp.frameworks_and_drivers.data_access_object.HttpMcpkitDataAccessObject;
import csc207.mcp.interface_adapter.mcpkit.McpkitViewModel;
import csc207.mcp.interface_adapter.remove_from_mcpkit.RemoveFromMcpkitController;
import csc207.mcp.interface_adapter.remove_from_mcpkit.RemoveFromMcpkitPresenter;
import csc207.mcp.use_case.remove_from_mcpkit.RemoveFromMcpkitDataAccessInterface;
import csc207.mcp.use_case.remove_from_mcpkit.RemoveFromMcpkitInteractor;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Assembles the {@code RemoveFromMcpkit} use case with either lazy remote HTTP data access or an
 * injected {@link RemoveFromMcpkitDataAccessInterface} for testing.
 */
public final class RemoveFromMcpkitFactory {
    private RemoveFromMcpkitFactory() {}

    /**
     * Assembles a production {@link RemoveFromMcpkitController} backed by remote HTTP toolkit
     * access.
     *
     * <p>Gateway URL and internal secret configuration are resolved lazily when removal executes so
     * controller construction on startup never blocks or throws.
     *
     * @param viewModel the shared toolkit view model updated by the presenter
     * @return the wired controller and request-failure callback
     */
    public static WiredController<RemoveFromMcpkitController> create(McpkitViewModel viewModel) {
        return assemble(remoteDataAccess(), new RemoveFromMcpkitPresenter(viewModel));
    }

    /**
     * Assembles a {@link RemoveFromMcpkitController} with an injected DAO and custom UI dispatcher
     * for deterministic tests or custom thread scheduling.
     *
     * @param dataAccess data-access gateway updating a user's saved MCP servers
     * @param viewModel the shared toolkit view model updated by the presenter
     * @param uiDispatcher dispatcher used by the presenter to publish state updates
     * @return the wired controller and request-failure callback
     */
    public static WiredController<RemoveFromMcpkitController> create(
            RemoveFromMcpkitDataAccessInterface dataAccess,
            McpkitViewModel viewModel,
            Consumer<Runnable> uiDispatcher) {
        return assemble(dataAccess, new RemoveFromMcpkitPresenter(viewModel, uiDispatcher));
    }

    private static RemoveFromMcpkitDataAccessInterface remoteDataAccess() {
        Supplier<HttpMcpkitDataAccessObject> delegate =
                RemoteDbClientSupplier.lazyDao("toolkit", HttpMcpkitDataAccessObject::new);
        return new RemoveFromMcpkitDataAccessInterface() {
            @Override
            public boolean userExists(String userId) {
                return delegate.get().userExists(userId);
            }

            @Override
            public McpServer getMcpById(String mcpId) {
                return delegate.get().getMcpById(mcpId);
            }

            @Override
            public List<McpServer> getMcpkitByUserId(String userId) {
                return delegate.get().getMcpkitByUserId(userId);
            }

            @Override
            public void removeFromUserMcpkit(String userId, String mcpId) {
                delegate.get().removeFromUserMcpkit(userId, mcpId);
            }
        };
    }

    private static WiredController<RemoveFromMcpkitController> assemble(
            RemoveFromMcpkitDataAccessInterface dataAccess, RemoveFromMcpkitPresenter presenter) {
        RemoveFromMcpkitInteractor interactor =
                new RemoveFromMcpkitInteractor(dataAccess, presenter);
        return new WiredController<>(
                new RemoveFromMcpkitController(interactor),
                presenter::prepareRequestFailureView);
    }
}
