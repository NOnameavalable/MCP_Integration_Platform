package csc207.mcp.app.binding;

import csc207.mcp.frameworks_and_drivers.view.content.HomeContent;
import csc207.mcp.interface_adapter.MarketViewModel;
import csc207.mcp.interface_adapter.Session;
import csc207.mcp.interface_adapter.load_mcps.LoadMcpsController;
import java.util.Objects;
import java.util.concurrent.Executor;

/** Connects the home page to the session and marketplace catalog. */
public final class HomePageBinder extends PageBinder {
  private final HomeContent view;
  private final MarketViewModel model;
  private final LoadMcpsController controller;
  private final Session session;
  private final Runnable showLogin;
  private final Runnable showSignup;

  /** Creates a binder using a virtual background thread for the initial catalog load. */
  public HomePageBinder(HomeContent view, MarketViewModel model, LoadMcpsController controller,
      Runnable onRequestFailure, Session session, Runnable showLogin, Runnable showSignup) {
    this(view, model, controller, onRequestFailure, session, showLogin, showSignup,
        virtualExecutor("load-mcps-request"));
  }

  /** Creates a binder using the caller's background executor. */
  public HomePageBinder(HomeContent view, MarketViewModel model, LoadMcpsController controller,
      Runnable onRequestFailure, Session session, Runnable showLogin, Runnable showSignup,
      Executor executor) {
    super(executor, onRequestFailure);
    this.view = Objects.requireNonNull(view);
    this.model = Objects.requireNonNull(model);
    this.controller = Objects.requireNonNull(controller);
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

    model.stateProperty().addListener((observable, before, state) -> renderMarket(state));
    renderMarket(model.getState());
    runAsync(controller::execute);
  }

  private void renderMarket(MarketViewModel.State state) {
    if (!state.isLoaded() && state.getErrorMessage().isEmpty()) {
      view.showLoading();
    } else if (!state.isLoaded()) {
      view.showMcps(state.getMcps());
      view.showError(state.getErrorMessage());
    } else if (state.getMcps().isEmpty()) {
      view.showEmpty();
    } else {
      view.showMcps(state.getMcps());
    }
  }
}
