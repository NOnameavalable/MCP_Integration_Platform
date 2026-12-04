package csc207.mcp.app;

import csc207.mcp.frameworks_and_drivers.data_access_object.HttpMcpkitDataAccessObject;
import csc207.mcp.interface_adapter.list_mcpkit.ListMcpkitController;
import csc207.mcp.interface_adapter.list_mcpkit.ListMcpkitPresenter;
import csc207.mcp.interface_adapter.mcpkit.McpkitViewModel;
import csc207.mcp.use_case.list_mcpkit.ListMcpkitDataAccessInterface;
import csc207.mcp.use_case.list_mcpkit.ListMcpkitInteractor;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Assembles the {@code ListMcpkit} use case with either lazy remote HTTP data access or an
 * injected {@link ListMcpkitDataAccessInterface} for testing.
 */
public final class ListMcpkitFactory {
    private ListMcpkitFactory() {}

    /**
     * Assembles a production {@link ListMcpkitController} backed by remote HTTP toolkit access.
     *
     * <p>Gateway URL and internal secret configuration are resolved lazily when toolkit loading
     * executes so controller construction on startup never blocks or throws.
     *
     * @param viewModel the shared toolkit view model updated by the presenter
     * @return the wired controller and request-failure callback
     */
    public static WiredController<ListMcpkitController> create(McpkitViewModel viewModel) {
        return assemble(remoteDataAccess(), new ListMcpkitPresenter(viewModel));
    }

    /**
     * Assembles a {@link ListMcpkitController} with an injected DAO and custom UI dispatcher for
     * deterministic tests or custom thread scheduling.
     *
     * @param dataAccess data-access gateway supplying a user's saved MCP servers
     * @param viewModel the shared toolkit view model updated by the presenter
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
                RemoteDbClientSupplier.lazyDao("toolkit", HttpMcpkitDataAccessObject::new);
        return userId -> delegate.get().getMcpkitByUserId(userId);
    }

    private static WiredController<ListMcpkitController> assemble(
            ListMcpkitDataAccessInterface dataAccess, ListMcpkitPresenter presenter) {
        ListMcpkitInteractor interactor = new ListMcpkitInteractor(dataAccess, presenter);
        return new WiredController<>(
                new ListMcpkitController(interactor), presenter::prepareRequestFailureView);
    }
}
