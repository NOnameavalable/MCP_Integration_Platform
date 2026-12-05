package csc207.mcp.app.binding;

import csc207.mcp.frameworks_and_drivers.view.content.UsageContent;
import csc207.mcp.interface_adapter.Session;
import csc207.mcp.interface_adapter.list_call_history.CallHistoryState;
import csc207.mcp.interface_adapter.list_call_history.CallHistoryViewModel;
import csc207.mcp.interface_adapter.list_call_history.ListCallHistoryController;
import csc207.mcp.use_case.list_call_history.UsageRange;
import java.util.Objects;
import java.util.concurrent.Executor;

/**
 * Connects the Usage page to the session and call history loading. History reloads on log-in,
 * whenever the page is opened, on Refresh, and when the usage range changes.
 */
public final class UsagePageBinder extends PageBinder {
  private final UsageContent view;
  private final Session session;
  private final Runnable showLogin;
  private final ListCallHistoryController historyController;
  private final CallHistoryViewModel historyModel;
  private final Runnable onRequestFailure;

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
    } else {
      historyModel.setState(CallHistoryState.initial());
    }
  }

  /** Reloads the range currently shown. */
  private void reloadHistory() {
    loadHistory(historyModel.getState().daily());
  }

  /**
   * Starts loading the given range unless a request is already running, so answers cannot
   * arrive out of order. The presenter ends loading on success and on failure, and drops answers
   * for a user who is no longer the one being loaded.
   */
  private void loadHistory(boolean daily) {
    String userId = session.getUserId();
    CallHistoryState current = historyModel.getState();
    if (userId == null || userId.isBlank() || current.isLoadingFor(userId)) {
      return;
    }
    historyModel.setState(current.withLoading(userId));
    UsageRange range = daily ? UsageRange.DAILY : UsageRange.HOURLY;
    runAsync(() -> historyController.execute(userId, range), () -> {
      if (historyModel.getState().isLoadingFor(userId)) {
        onRequestFailure.run();
      }
    });
  }

}
