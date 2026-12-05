package csc207.mcp.app;

import csc207.mcp.frameworks_and_drivers.data_access_object.HttpMcpkitDataAccessObject;
import csc207.mcp.interface_adapter.list_mcpkit.ListMcpkitController;
import csc207.mcp.interface_adapter.list_mcpkit.ListMcpkitPresenter;
import csc207.mcp.interface_adapter.mcpkit.McpkitViewModel;
import csc207.mcp.use_case.list_mcpkit.ListMcpkitDataAccessInterface;
import csc207.mcp.use_case.list_mcpkit.ListMcpkitInteractor;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Assembles the {@code ListMcpkit} use case with either lazy remote HTTP data access or an
 * injected {@link ListMcpkitDataAccessInterface} for testing.
 */
public final class ListMcpkitFactory {
    private ListMcpkitFactory() {}

    /** Creates per-request controllers that share a lazily initialized remote DAO. */
    public static Function<Consumer<Runnable>, WiredController<ListMcpkitController>> remoteRequests(
            McpkitViewModel viewModel) {
        ListMcpkitDataAccessInterface dataAccess = remoteDataAccess();
        return uiDispatcher -> assemble(dataAccess,
                new ListMcpkitPresenter(viewModel, uiDispatcher));
    }

    /**
     * Assembles a {@link ListMcpkitController} with an injected DAO and custom UI dispatcher for
     * deterministic tests or custom thread scheduling.
     *
     * @param dataAccess data-access gateway supplying a user's saved MCP servers
     * @param viewModel the shared MCP kit view model updated by the presenter
     * @param uiDispatcher dispatcher used by the presenter to publish state updates
     * @return the wired controller and request-failure callback
     */
    public static WiredController<ListMcpkitController> create(
            ListMcpkitDataAccessInterface dataAccess,
            McpkitViewModel viewModel,
            Consumer<Runnable> uiDispatcher) {
        return assemble(dataAccess, new ListMcpkitPresenter(viewModel, uiDispatcher));
    }

    private static ListMcpkitDataAccessInterface remoteDataAccess() {
        Supplier<HttpMcpkitDataAccessObject> delegate =
                RemoteDbClientSupplier.lazyDao("mcpkit", HttpMcpkitDataAccessObject::new);
        return userId -> delegate.get().getMcpkitByUserId(userId);
    }

    private static WiredController<ListMcpkitController> assemble(
            ListMcpkitDataAccessInterface dataAccess, ListMcpkitPresenter presenter) {
        ListMcpkitInteractor interactor = new ListMcpkitInteractor(dataAccess, presenter);
        return new WiredController<>(
                new ListMcpkitController(interactor), presenter::prepareRequestFailureView);
    }
}
