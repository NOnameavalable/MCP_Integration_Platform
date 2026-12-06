package csc207.mcp.app.binding;

import csc207.mcp.frameworks_and_drivers.view.content.UsageContent;
import csc207.mcp.interface_adapter.Session;
import csc207.mcp.interface_adapter.list_call_history.CallHistoryViewModel;
import csc207.mcp.interface_adapter.list_call_history.ListCallHistoryController;
import java.util.Objects;
import java.util.concurrent.Executor;

/**
 * Connects the Usage page to the session and call history loading. History reloads on log-in,
 * whenever the page is opened, and on Refresh. Each load covers both usage ranges, so switching
 * between them is handled by the page and loads nothing.
 */
public final class UsagePageBinder extends AsyncPageBinder {
  private final UsageContent view;
  private final Session session;
  private final Runnable showLogin;
  private final ListCallHistoryController historyController;
  private final CallHistoryViewModel historyModel;
  private final Runnable onRequestFailure;
  /** Whether a history request is running; read and written on the JavaFX thread only. */
  private boolean requestRunning;

  /** Creates the production binder using a virtual thread for each request. */
  public UsagePageBinder(UsageContent view, Session session, Runnable showLogin,
      ListCallHistoryController historyController, CallHistoryViewModel historyModel,
      Runnable onRequestFailure) {
    this(view, session, showLogin, historyController, historyModel, onRequestFailure,
        virtualExecutor("call-history-request"));
  }

  /** Allows deterministic background execution in tests. */
  public UsagePageBinder(UsageContent view, Session session, Runnable showLogin,
      ListCallHistoryController historyController, CallHistoryViewModel historyModel,
      Runnable onRequestFailure, Executor executor) {
    super(executor, onRequestFailure);
    this.view = Objects.requireNonNull(view);
    this.session = Objects.requireNonNull(session);
    this.showLogin = Objects.requireNonNull(showLogin);
    this.historyController = Objects.requireNonNull(historyController);
    this.historyModel = Objects.requireNonNull(historyModel);
    this.onRequestFailure = Objects.requireNonNull(onRequestFailure);
  }

  @Override
  public void bind() {
    view.setOnLogin(showLogin);
    view.setOnRefresh(this::loadHistory);
    view.setOnShown(this::loadHistory);

    historyModel.stateProperty().addListener((observable, before, state) ->
        view.showHistory(state));
    view.showHistory(historyModel.getState());

    session.addAuthStateListener(this::handleAuthStateChanged);
    handleAuthStateChanged(session.isLoggedIn());
  }

  private void handleAuthStateChanged(boolean loggedIn) {
    view.setLoggedIn(loggedIn);
    if (loggedIn) {
      loadHistory();
    }
  }

  /**
   * Starts loading the history unless a request is already running, so answers cannot arrive out
   * of order. Refresh stays disabled until the answer is on screen.
   */
  private void loadHistory() {
    String userId = session.getUserId();
    if (userId == null || userId.isBlank() || requestRunning) {
      return;
    }
    requestRunning = true;
    view.setRefreshing(true);
    runAsync(() -> historyController.execute(userId), onRequestFailure, () -> {
      requestRunning = false;
      view.setRefreshing(false);
    });
  }
}
