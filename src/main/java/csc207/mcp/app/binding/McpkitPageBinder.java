package csc207.mcp.app.binding;

import csc207.mcp.app.WiredController;
import csc207.mcp.frameworks_and_drivers.view.content.McpkitContent;
import csc207.mcp.interface_adapter.Session;
import csc207.mcp.interface_adapter.list_mcpkit.ListMcpkitController;
import csc207.mcp.interface_adapter.mcpkit.McpkitState;
import csc207.mcp.interface_adapter.mcpkit.McpkitViewModel;
import csc207.mcp.interface_adapter.remove_from_mcpkit.RemoveFromMcpkitController;
import csc207.mcp.use_case.mcp_data.McpData;
import java.util.Objects;
import java.util.concurrent.Executor;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Connects the MCP kit page to the session, loading the user's saved MCP servers, and removing
 * servers from the MCP kit.
 */
public final class McpkitPageBinder extends AsyncPageBinder {
    private final McpkitContent view;
    private final McpkitViewModel model;
    private final Function<Consumer<Runnable>, WiredController<ListMcpkitController>> listRequests;
    private final Function<Consumer<Runnable>, WiredController<RemoveFromMcpkitController>>
            removeRequests;
    private final Executor kitLoads;
    private final Session session;
    private final Runnable showHome;
    private long loadSequence;

    /** Creates a binder with separate executors for kit loads and mutations. */
    public McpkitPageBinder(McpkitContent view, McpkitViewModel model,
            Function<Consumer<Runnable>, WiredController<ListMcpkitController>> listRequests,
            Function<Consumer<Runnable>, WiredController<RemoveFromMcpkitController>>
                    removeRequests,
            Session session, Runnable showHome, Executor kitLoads,
            Executor mcpkitMutations) {
        super(mcpkitMutations);
        this.view = Objects.requireNonNull(view);
        this.model = Objects.requireNonNull(model);
        this.listRequests = Objects.requireNonNull(listRequests);
        this.removeRequests = Objects.requireNonNull(removeRequests);
        this.kitLoads = Objects.requireNonNull(kitLoads);
        this.session = Objects.requireNonNull(session);
        this.showHome = Objects.requireNonNull(showHome);
    }

    @Override
    public void bind() {
        view.setOnBrowseMarket(showHome);
        view.setOnRemoveMcp(this::handleRemoveMcp);
        view.setOnRetry(this::loadMcpkit);

        model.stateProperty().addListener((observable, before, state) -> renderMcpkit(state));
        renderMcpkit(model.getState());

        session.addAuthStateListener(this::handleAuthStateChanged);
        handleAuthStateChanged(session.isLoggedIn());
    }

    private void handleRemoveMcp(McpData mcp) {
        if (mcp == null) {
            return;
        }
        String userId = session.getUserId();
        String mcpId = mcp.mcpId();
        if (userId == null || mcpId == null || mcpId.isBlank()) {
            return;
        }
        var request = removeRequests.apply(
                guardedUiUpdates(() -> userId.equals(session.getUserId())));
        runAsync(() -> request.controller().execute(userId, mcpId), request.onRequestFailure());
    }

    private void handleAuthStateChanged(boolean loggedIn) {
        if (loggedIn) {
            loadMcpkit();
        } else {
            loadSequence++;
            model.setState(new McpkitState());
        }
    }

    /**
     * Shows the loading state and requests the signed-in user's MCP kit; the presenter's next state
     * replaces the loading view with the cards, the empty state, or the failure.
     */
    private void loadMcpkit() {
        String userId = session.getUserId();
        if (userId == null || userId.isBlank()) {
            return;
        }
        long sequence = ++loadSequence;
        McpkitState stateAtStart = model.getState();
        // A mutation already published a newer list if the view model has changed.
        var request = listRequests.apply(guardedUiUpdates(() -> sequence == loadSequence
                && userId.equals(session.getUserId()) && model.getState() == stateAtStart));
        view.showLoading();
        runAsyncOn(kitLoads, () -> request.controller().execute(userId),
                request.onRequestFailure());
    }

    private void renderMcpkit(McpkitState state) {
        if (state == null) {
            view.showEmpty();
        } else if (!state.getMcpkitList().isEmpty()) {
            view.showMcps(state.getMcpkitList());
        } else if (!state.getStatus()
                && state.getMessage() != null
                && !state.getMessage().isEmpty()) {
            view.showError(state.getMessage());
        } else {
            view.showEmpty();
        }
    }
}
