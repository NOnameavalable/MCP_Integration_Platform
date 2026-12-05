package csc207.mcp.app;

import csc207.mcp.frameworks_and_drivers.data_access_object.HttpMcpkitDataAccessObject;
import csc207.mcp.interface_adapter.mcpkit.McpkitViewModel;
import csc207.mcp.interface_adapter.notice.NoticeViewModel;
import csc207.mcp.interface_adapter.remove_from_mcpkit.RemoveFromMcpkitController;
import csc207.mcp.interface_adapter.remove_from_mcpkit.RemoveFromMcpkitPresenter;
import csc207.mcp.use_case.remove_from_mcpkit.RemoveFromMcpkitDataAccessInterface;
import csc207.mcp.use_case.remove_from_mcpkit.RemoveFromMcpkitInteractor;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Assembles the {@code RemoveFromMcpkit} use case with either lazy remote HTTP data access or an
 * injected {@link RemoveFromMcpkitDataAccessInterface} for testing.
 */
public final class RemoveFromMcpkitFactory {
    private RemoveFromMcpkitFactory() {}

    /** Creates per-request controllers that share a lazily initialized remote DAO. */
    public static Function<Consumer<Runnable>, WiredController<RemoveFromMcpkitController>> remoteRequests(
            NoticeViewModel notices, McpkitViewModel viewModel) {
        RemoveFromMcpkitDataAccessInterface dataAccess = remoteDataAccess();
        return uiDispatcher -> assemble(dataAccess,
                new RemoveFromMcpkitPresenter(notices, viewModel, uiDispatcher));
    }

    /**
     * Assembles a {@link RemoveFromMcpkitController} with an injected DAO and custom UI dispatcher
     * for deterministic tests or custom thread scheduling.
     *
     * @param dataAccess data-access gateway updating a user's saved MCP servers
     * @param notices the shared notice channel the presenter publishes toasts to
     * @param viewModel the shared MCP kit view model updated by the presenter
     * @param uiDispatcher dispatcher used by the presenter to publish state updates
     * @return the wired controller and request-failure callback
     */
    public static WiredController<RemoveFromMcpkitController> create(
            RemoveFromMcpkitDataAccessInterface dataAccess,
            NoticeViewModel notices,
            McpkitViewModel viewModel,
            Consumer<Runnable> uiDispatcher) {
        return assemble(dataAccess,
                new RemoveFromMcpkitPresenter(notices, viewModel, uiDispatcher));
    }

    private static RemoveFromMcpkitDataAccessInterface remoteDataAccess() {
        Supplier<HttpMcpkitDataAccessObject> delegate =
                RemoteDbClientSupplier.lazyDao("mcpkit", HttpMcpkitDataAccessObject::new);
        return (userId, mcpId) -> delegate.get().removeFromUserMcpkit(userId, mcpId);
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
