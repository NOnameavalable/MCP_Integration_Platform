package csc207.mcp.app.binding;

import csc207.mcp.frameworks_and_drivers.view.content.UsageContent;
import csc207.mcp.interface_adapter.Session;
import csc207.mcp.interface_adapter.list_call_history.CallHistoryViewModel;
import csc207.mcp.interface_adapter.list_call_history.ListCallHistoryController;
import java.util.Objects;
import java.util.concurrent.Executor;

/**
 * Connects the Usage page to the session and call history loading. History reloads on log-in,
 * whenever the page is opened, on Refresh, and when the usage range changes.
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
    view.setOnRefresh(this::reloadHistory);
    view.setOnShown(this::reloadHistory);
    view.setOnRangeSelected(this::loadHistory);

    historyModel.stateProperty().addListener((observable, before, state) ->
        view.showHistory(state));
    view.showHistory(historyModel.getState());

    session.addAuthStateListener(this::handleAuthStateChanged);
    handleAuthStateChanged(session.isLoggedIn());
  }

  private void handleAuthStateChanged(boolean loggedIn) {
    view.setLoggedIn(loggedIn);
    if (loggedIn) {
      reloadHistory();
    }
  }

  /** Reloads the range currently shown. */
  private void reloadHistory() {
    loadHistory(historyModel.getState().daily());
  }

  /**
   * Starts loading the given range unless a request is already running, so answers cannot
   * arrive out of order. The page's controls stay disabled until the answer is on screen.
   */
  private void loadHistory(boolean daily) {
    String userId = session.getUserId();
    if (userId == null || userId.isBlank() || requestRunning) {
      return;
    }
    requestRunning = true;
    view.setRefreshing(true);
    runAsync(() -> historyController.execute(userId, daily), onRequestFailure, () -> {
      requestRunning = false;
      view.setRefreshing(false);
      // Re-render so the range toggle matches the data even when a failed switch left the
      // state unchanged and no change event fired.
      view.showHistory(historyModel.getState());
    });
  }
}
