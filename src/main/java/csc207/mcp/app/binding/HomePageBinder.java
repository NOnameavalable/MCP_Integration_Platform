package csc207.mcp.app.binding;

import csc207.mcp.frameworks_and_drivers.view.content.HomeContent;
import csc207.mcp.interface_adapter.MarketViewModel;
import csc207.mcp.interface_adapter.Session;
import csc207.mcp.interface_adapter.add_to_toolkit.AddToToolkitController;
import csc207.mcp.interface_adapter.list_mcpkit.ListMcpkitController;
import csc207.mcp.interface_adapter.load_mcps.LoadMcpsController;
import csc207.mcp.interface_adapter.mcpkit.McpkitState;
import csc207.mcp.interface_adapter.mcpkit.McpkitViewModel;
import csc207.mcp.interface_adapter.search_market.SearchMarketController;
import csc207.mcp.interface_adapter.search_market.SearchMarketViewModel;
import csc207.mcp.use_case.mcp_data.McpData;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.Executor;
import java.util.stream.Collectors;

/**
 * Connects the home page to the session, marketplace catalog, marketplace search, and
 * add-to-toolkit actions.
 */
public final class HomePageBinder extends PageBinder {
  private final HomeContent view;
  private final MarketViewModel model;
  private final LoadMcpsController controller;
  private final SearchMarketViewModel searchModel;
  private final SearchMarketController searchController;
  private final McpkitViewModel mcpkitModel;
  private final AddToToolkitController addToToolkitController;
  private final Runnable onAddToToolkitFailure;
  private final ListMcpkitController listMcpkitController;
  private final Session session;
  private final Runnable showLogin;
  private final Runnable showSignup;
  private String currentQuery = "";
  private Set<String> addedMcpIds = Set.of();

  /** Creates a binder using a virtual background thread for the initial catalog load. */
  public HomePageBinder(HomeContent view, MarketViewModel model, LoadMcpsController controller,
      Runnable onRequestFailure, Session session, Runnable showLogin, Runnable showSignup) {
    this(view, model, controller, onRequestFailure, session, showLogin, showSignup,
        virtualExecutor("load-mcps-request"));
  }

  /** Creates a binder using the caller's background executor without search or toolkit wiring. */
  public HomePageBinder(HomeContent view, MarketViewModel model, LoadMcpsController controller,
      Runnable onRequestFailure, Session session, Runnable showLogin, Runnable showSignup,
      Executor executor) {
    super(executor, onRequestFailure);
    this.view = Objects.requireNonNull(view);
    this.model = Objects.requireNonNull(model);
    this.controller = Objects.requireNonNull(controller);
    this.searchModel = null;
    this.searchController = null;
    this.mcpkitModel = null;
    this.addToToolkitController = null;
    this.onAddToToolkitFailure = null;
    this.listMcpkitController = null;
    this.session = Objects.requireNonNull(session);
    this.showLogin = Objects.requireNonNull(showLogin);
    this.showSignup = Objects.requireNonNull(showSignup);
  }

  /** Creates a binder with marketplace search using a virtual background thread for loading. */
  public HomePageBinder(HomeContent view, MarketViewModel model, LoadMcpsController controller,
      Runnable onRequestFailure, SearchMarketViewModel searchModel,
      SearchMarketController searchController, Session session, Runnable showLogin,
      Runnable showSignup) {
    this(view, model, controller, onRequestFailure, searchModel, searchController, session,
        showLogin, showSignup, virtualExecutor("load-mcps-request"));
  }

  /** Creates a binder with marketplace search using the caller's background executor. */
  public HomePageBinder(HomeContent view, MarketViewModel model, LoadMcpsController controller,
      Runnable onRequestFailure, SearchMarketViewModel searchModel,
      SearchMarketController searchController, Session session, Runnable showLogin,
      Runnable showSignup, Executor executor) {
    super(executor, onRequestFailure);
    this.view = Objects.requireNonNull(view);
    this.model = Objects.requireNonNull(model);
    this.controller = Objects.requireNonNull(controller);
    this.searchModel = Objects.requireNonNull(searchModel);
    this.searchController = Objects.requireNonNull(searchController);
    this.mcpkitModel = null;
    this.addToToolkitController = null;
    this.onAddToToolkitFailure = null;
    this.listMcpkitController = null;
    this.session = Objects.requireNonNull(session);
    this.showLogin = Objects.requireNonNull(showLogin);
    this.showSignup = Objects.requireNonNull(showSignup);
  }

  /**
   * Creates a binder with marketplace search and add-to-toolkit wiring using a virtual background
   * thread.
   */
  public HomePageBinder(HomeContent view, MarketViewModel model, LoadMcpsController controller,
      Runnable onRequestFailure, SearchMarketViewModel searchModel,
      SearchMarketController searchController, McpkitViewModel mcpkitModel,
      AddToToolkitController addToToolkitController, Runnable onAddToToolkitFailure,
      ListMcpkitController listMcpkitController, Session session, Runnable showLogin,
      Runnable showSignup) {
    this(view, model, controller, onRequestFailure, searchModel, searchController, mcpkitModel,
        addToToolkitController, onAddToToolkitFailure, listMcpkitController, session, showLogin,
        showSignup, virtualExecutor("load-mcps-request"));
  }

  /**
   * Creates a binder with marketplace search and add-to-toolkit wiring using the caller's
   * background executor.
   */
  public HomePageBinder(HomeContent view, MarketViewModel model, LoadMcpsController controller,
      Runnable onRequestFailure, SearchMarketViewModel searchModel,
      SearchMarketController searchController, McpkitViewModel mcpkitModel,
      AddToToolkitController addToToolkitController, Runnable onAddToToolkitFailure,
      ListMcpkitController listMcpkitController, Session session, Runnable showLogin,
      Runnable showSignup, Executor executor) {
    super(executor, onRequestFailure);
    this.view = Objects.requireNonNull(view);
    this.model = Objects.requireNonNull(model);
    this.controller = Objects.requireNonNull(controller);
    this.searchModel = Objects.requireNonNull(searchModel);
    this.searchController = Objects.requireNonNull(searchController);
    this.mcpkitModel = Objects.requireNonNull(mcpkitModel);
    this.addToToolkitController = Objects.requireNonNull(addToToolkitController);
    this.onAddToToolkitFailure = Objects.requireNonNull(onAddToToolkitFailure);
    this.listMcpkitController = Objects.requireNonNull(listMcpkitController);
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

    if (searchModel != null && searchController != null) {
      view.setOnSearch(this::handleSearch);
      searchModel.stateProperty().addListener((observable, before, result) -> renderSearch(result));
    }

    if (mcpkitModel != null && addToToolkitController != null && listMcpkitController != null) {
      view.setOnAddToToolkit(this::handleAddToToolkit);
      mcpkitModel.stateProperty().addListener(
          (observable, before, state) -> syncAddedMcps(state));
      syncAddedMcps(mcpkitModel.getState());
    }

    model.stateProperty().addListener((observable, before, state) -> renderMarket(state));
    renderMarket(model.getState());
    runAsync(controller::execute);
  }

  private void handleAddToToolkit(McpData mcp) {
    if (mcp == null) {
      return;
    }
    if (!session.isLoggedIn()) {
      showLogin.run();
      return;
    }
    String serverId = mcp.mcpId();
    if (addedMcpIds.contains(serverId)) {
      return;
    }
    String userId = session.getUserId();
    if (userId == null || userId.isBlank()) {
      showLogin.run();
      return;
    }
    runAsync(() -> {
      try {
        addToToolkitController.execute(serverId);
        listMcpkitController.execute(userId);
      } catch (RuntimeException failure) {
        onAddToToolkitFailure.run();
      }
    });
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
    if (currentQuery.isEmpty()) {
      renderMarket(model.getState());
      return;
    }
    if (!model.isLoaded()) {
      return;
    }
    executeSearch(model.getMcps());
  }

  private void executeSearch(List<McpData> catalog) {
    List<String> serverNames = catalog.stream().map(McpData::name).toList();
    searchController.execute(currentQuery, serverNames);
  }

  private void renderMarket(MarketViewModel.State state) {
    if (!state.isLoaded() && state.getErrorMessage().isEmpty()) {
      view.showLoading();
    } else if (!state.isLoaded()) {
      view.showMcps(state.getMcps());
      view.showError(state.getErrorMessage());
    } else if (state.getMcps().isEmpty()) {
      view.showEmpty();
    } else if (!currentQuery.isEmpty() && searchController != null) {
      executeSearch(state.getMcps());
    } else {
      view.showMcps(state.getMcps());
    }
  }

  private void renderSearch(SearchMarketViewModel.Result result) {
    if (currentQuery.isEmpty() || !model.isLoaded()) {
      return;
    }
    if (!result.isSuccessful()) {
      view.showMcps(List.of());
      view.showError(result.getErrorMessage());
      return;
    }
    List<McpData> matched = matchCatalogByNames(model.getMcps(), result.getMatchedNames());
    if (matched.isEmpty()) {
      view.showEmpty();
    } else {
      view.showMcps(matched);
    }
  }

  private static List<McpData> matchCatalogByNames(List<McpData> catalog,
      List<String> matchedNames) {
    Map<String, List<McpData>> byName = new LinkedHashMap<>();
    for (McpData mcp : catalog) {
      byName.computeIfAbsent(mcp.name(), ignored -> new ArrayList<>()).add(mcp);
    }
    List<McpData> matched = new ArrayList<>();
    for (String name : matchedNames) {
      List<McpData> entries = byName.get(name);
      if (entries != null) {
        matched.addAll(entries);
      }
    }
    return matched;
  }
}
