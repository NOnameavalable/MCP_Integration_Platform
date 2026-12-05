package csc207.mcp.app.binding;

import csc207.mcp.frameworks_and_drivers.view.content.McpGatewayContent;
import csc207.mcp.interface_adapter.Session;
import csc207.mcp.interface_adapter.list_call_history.CallHistoryState;
import csc207.mcp.interface_adapter.list_call_history.CallHistoryViewModel;
import csc207.mcp.interface_adapter.list_call_history.ListCallHistoryController;
import csc207.mcp.interface_adapter.mcpkit.McpkitState;
import csc207.mcp.interface_adapter.mcpkit.McpkitViewModel;
import csc207.mcp.use_case.list_call_history.UsageRange;
import csc207.mcp.use_case.mcp_data.McpData;
import java.util.Objects;
import java.util.concurrent.Executor;
import javafx.application.Platform;

/**
 * Connects the MCP Gateway page to the session, the shared toolkit state, and call history
 * loading. History reloads on log-in, whenever the page is opened, on Refresh, and when the
 * usage range changes.
 */
public final class McpGatewayPageBinder extends PageBinder {
  private final McpGatewayContent view;
  private final Session session;
  private final Runnable showLogin;
  private final ListCallHistoryController historyController;
  private final CallHistoryViewModel historyModel;
  private final McpkitViewModel mcpkitModel;
  private final String endpoint;
  /** History requests still running; the page shows loading until this drops to zero. */
  private int pendingLoads;

  /** Creates the production binder using a virtual thread for each request. */
  public McpGatewayPageBinder(McpGatewayContent view, Session session, Runnable showLogin,
      ListCallHistoryController historyController, CallHistoryViewModel historyModel,
      Runnable onRequestFailure, McpkitViewModel mcpkitModel, String endpoint) {
    this(view, session, showLogin, historyController, historyModel, onRequestFailure,
        mcpkitModel, endpoint, virtualExecutor("call-history-request"));
  }

  /** Allows deterministic background execution in tests. */
  public McpGatewayPageBinder(McpGatewayContent view, Session session, Runnable showLogin,
      ListCallHistoryController historyController, CallHistoryViewModel historyModel,
      Runnable onRequestFailure, McpkitViewModel mcpkitModel, String endpoint,
      Executor executor) {
    super(executor, onRequestFailure);
    this.view = Objects.requireNonNull(view);
    this.session = Objects.requireNonNull(session);
    this.showLogin = Objects.requireNonNull(showLogin);
    this.historyController = Objects.requireNonNull(historyController);
    this.historyModel = Objects.requireNonNull(historyModel);
    this.mcpkitModel = Objects.requireNonNull(mcpkitModel);
    this.endpoint = endpoint;
  }

  @Override
  public void bind() {
    view.setEndpoint(endpoint);
    view.setOnLogin(showLogin);
    view.setOnRefresh(this::loadHistory);
    view.setOnShown(this::loadHistory);
    view.setOnRangeChanged(this::loadHistory);

    // Loading ends when the request finishes, not here: an unchanged reload produces an equal
    // state, and change listeners are not notified for equal values.
    historyModel.stateProperty().addListener((observable, before, state) ->
        view.showHistory(state));
    view.showHistory(historyModel.getState());

    mcpkitModel.stateProperty().addListener((observable, before, state) -> renderToolkit(state));
    renderToolkit(mcpkitModel.getState());

    session.addAuthStateListener(this::handleAuthStateChanged);
    handleAuthStateChanged(session.isLoggedIn());
  }

  private void handleAuthStateChanged(boolean loggedIn) {
    view.setLoggedIn(loggedIn);
    if (loggedIn) {
      loadHistory();
    } else {
      historyModel.setState(CallHistoryState.initial());
    }
  }

  private void loadHistory() {
    String userId = session.getUserId();
    if (userId == null || userId.isBlank()) {
      return;
    }
    pendingLoads++;
    view.showLoading(true);
    UsageRange range = view.isDailyRange() ? UsageRange.DAILY : UsageRange.HOURLY;
    runAsync(() -> {
      try {
        historyController.execute(userId, range);
      } finally {
        // Queued after the presenter's update, so the new data is shown before loading ends.
        Platform.runLater(this::finishLoad);
      }
    });
  }

  private void finishLoad() {
    pendingLoads = Math.max(0, pendingLoads - 1);
    if (pendingLoads == 0) {
      view.showLoading(false);
    }
  }

  private void renderToolkit(McpkitState state) {
    int mcps = 0;
    int tools = 0;
    if (state != null) {
      for (McpData mcp : state.getMcpkitList()) {
        mcps++;
        tools += mcp.tools().size();
      }
    }
    view.showToolkitSummary(mcps, tools);
  }
}
