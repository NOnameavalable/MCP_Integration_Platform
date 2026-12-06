package csc207.mcp.app.binding;

import csc207.mcp.app.WiredController;
import csc207.mcp.frameworks_and_drivers.view.content.HomeContent;
import csc207.mcp.interface_adapter.MarketViewModel;
import csc207.mcp.interface_adapter.Session;
import csc207.mcp.interface_adapter.add_to_mcpkit.AddToMcpkitController;
import csc207.mcp.interface_adapter.load_mcps.LoadMcpsController;
import csc207.mcp.interface_adapter.mcpkit.McpkitState;
import csc207.mcp.interface_adapter.mcpkit.McpkitViewModel;
import csc207.mcp.interface_adapter.search_market.SearchMarketController;
import csc207.mcp.interface_adapter.search_market.SearchMarketViewModel;
import csc207.mcp.use_case.mcp_data.McpData;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.Executor;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Connects the home page to the session, marketplace catalog, marketplace search, and
 * add-to-MCP kit actions.
 */
public final class HomePageBinder extends AsyncPageBinder {
    private final HomeContent view;
    private final MarketViewModel model;
    private final LoadMcpsController controller;
    private final SearchMarketViewModel searchModel;
    private final SearchMarketController searchController;
    private final McpkitViewModel mcpkitModel;
    private final Function<Consumer<Runnable>, WiredController<AddToMcpkitController>> addRequests;
    private final Executor mcpkitMutations;
    private final Session session;
    private final Runnable showLogin;
    private final Runnable showSignup;
    private boolean loadingMarket;
    private String currentQuery = "";
    private Set<String> addedMcpIds = Set.of();

    /**
     * Creates a binder with separate executors for marketplace loads and MCP kit changes.
     */
    public HomePageBinder(HomeContent view, MarketViewModel model, LoadMcpsController controller,
            Runnable onRequestFailure, SearchMarketViewModel searchModel,
            SearchMarketController searchController, McpkitViewModel mcpkitModel,
            Function<Consumer<Runnable>, WiredController<AddToMcpkitController>> addRequests,
            Session session, Runnable showLogin, Runnable showSignup, Executor marketLoads,
            Executor mcpkitMutations) {
        super(marketLoads, onRequestFailure);
        this.view = Objects.requireNonNull(view);
        this.model = Objects.requireNonNull(model);
        this.controller = Objects.requireNonNull(controller);
        this.searchModel = Objects.requireNonNull(searchModel);
        this.searchController = Objects.requireNonNull(searchController);
        this.mcpkitModel = Objects.requireNonNull(mcpkitModel);
        this.addRequests = Objects.requireNonNull(addRequests);
        this.mcpkitMutations = Objects.requireNonNull(mcpkitMutations);
        this.session = Objects.requireNonNull(session);
        this.showLogin = Objects.requireNonNull(showLogin);
        this.showSignup = Objects.requireNonNull(showSignup);
    }

    @Override
    public void bind() {
        view.setOnLogin(showLogin);
        view.setOnSignup(showSignup);
        session.addAuthStateListener(view::setLoggedIn);
        view.setLoggedIn(session.isLoggedIn());

        view.setOnSearch(this::handleSearch);
        searchModel.stateProperty().addListener(
                (observable, before, result) -> renderSearch(result));

        view.setOnAddToMcpkit(this::handleAddToMcpkit);
        mcpkitModel.stateProperty().addListener(
                (observable, before, state) -> syncAddedMcps(state));
        syncAddedMcps(mcpkitModel.getState());

        view.setOnRetry(this::loadMarket);
        model.stateProperty().addListener((observable, before, state) -> {
            loadingMarket = false;
            renderMarket(state);
        });
        loadMarket();
    }

    /** Loads the catalog on startup or retry using the same executor. */
    private void loadMarket() {
        if (loadingMarket) {
            return;
        }
        loadingMarket = true;
        view.showLoading();
        runAsync(controller::execute);
    }

    private void handleAddToMcpkit(McpData mcp) {
        if (mcp == null) {
            return;
        }
        // Session only holds a non-blank user ID, and only while signed in.
        String userId = session.getUserId();
        if (userId == null) {
            showLogin.run();
            return;
        }
        String serverId = mcp.mcpId();
        if (addedMcpIds.contains(serverId)) {
            return;
        }
        var request = addRequests.apply(guardedUiUpdates(() -> userId.equals(session.getUserId())));
        runAsyncOn(mcpkitMutations, () -> request.controller().execute(userId, serverId),
                request.onRequestFailure());
    }

    private void syncAddedMcps(McpkitState state) {
        addedMcpIds = state == null
                ? Set.of()
                : state.getMcpkitList().stream()
                        .map(McpData::mcpId)
                        .collect(Collectors.toUnmodifiableSet());
        view.setAddedMcpIds(addedMcpIds);
    }

    private void handleSearch(String query) {
        currentQuery = query == null ? "" : query.trim();
        if (loadingMarket) {
            return;
        }
        if (currentQuery.isEmpty()) {
            renderMarket(model.getState());
            return;
        }
        if (!model.isLoaded()) {
            return;
        }
        searchController.execute(currentQuery, model.getMcps());
    }

    private void renderMarket(MarketViewModel.State state) {
        if (!state.isLoaded() && state.getErrorMessage().isEmpty()) {
            view.showLoading();
        } else if (!state.isLoaded()) {
            view.showError(state.getErrorMessage());
        } else if (state.getMcps().isEmpty()) {
            view.showEmpty();
        } else if (!currentQuery.isEmpty()) {
            searchController.execute(currentQuery, state.getMcps());
        } else {
            view.showMcps(state.getMcps());
        }
    }

    private void renderSearch(SearchMarketViewModel.Result result) {
        // Search ranks the loaded catalog in memory, so it only fails on a programming error.
        if (currentQuery.isEmpty() || !model.isLoaded() || !result.isSuccessful()) {
            return;
        }
        List<McpData> matched = result.getMatchedMcps();
        if (matched.isEmpty()) {
            view.showNoMatch(currentQuery);
        } else {
            view.showMcps(matched);
        }
    }
}
