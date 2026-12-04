package csc207.mcp.app.binding;

import csc207.mcp.frameworks_and_drivers.view.content.ToolkitContent;
import csc207.mcp.interface_adapter.Session;
import csc207.mcp.interface_adapter.list_mcpkit.ListMcpkitController;
import csc207.mcp.interface_adapter.mcpkit.McpkitState;
import csc207.mcp.interface_adapter.mcpkit.McpkitViewModel;
import java.util.Objects;
import java.util.concurrent.Executor;

/** Connects the toolkit page to the session and the user's saved MCP servers. */
public final class ToolkitPageBinder extends PageBinder {
  private final ToolkitContent view;
  private final McpkitViewModel model;
  private final ListMcpkitController listController;
  private final Session session;
  private final Runnable showLogin;
  private final Runnable showHome;

  /** Creates a binder using a virtual background thread for loading the user's toolkit. */
  public ToolkitPageBinder(ToolkitContent view, McpkitViewModel model,
      ListMcpkitController listController, Runnable onRequestFailure, Session session,
      Runnable showLogin, Runnable showHome) {
    this(view, model, listController, onRequestFailure, session, showLogin, showHome,
        virtualExecutor("list-mcpkit-request"));
  }

  /** Creates a binder using the caller's background executor. */
  public ToolkitPageBinder(ToolkitContent view, McpkitViewModel model,
      ListMcpkitController listController, Runnable onRequestFailure, Session session,
      Runnable showLogin, Runnable showHome, Executor executor) {
    super(executor, onRequestFailure);
    this.view = Objects.requireNonNull(view);
    this.model = Objects.requireNonNull(model);
    this.listController = Objects.requireNonNull(listController);
    this.session = Objects.requireNonNull(session);
    this.showLogin = Objects.requireNonNull(showLogin);
    this.showHome = Objects.requireNonNull(showHome);
  }

  @Override
  public void bind() {
    view.setOnLogin(showLogin);
    view.setOnBrowseMarket(showHome);

    model.stateProperty().addListener((observable, before, state) -> renderToolkit(state));
    renderToolkit(model.getState());

    session.addAuthStateListener(this::handleAuthStateChanged);
    handleAuthStateChanged(session.isLoggedIn());
  }

  private void handleAuthStateChanged(boolean loggedIn) {
    view.setLoggedIn(loggedIn);
    if (loggedIn) {
      String userId = session.getUserId();
      if (userId != null && !userId.isBlank()) {
        runAsync(() -> listController.execute(userId));
      }
    } else {
      model.setState(new McpkitState());
    }
  }

  private void renderToolkit(McpkitState state) {
    if (state == null) {
      view.showEmpty();
    } else if (!state.getStatus()
        && state.getMessage() != null
        && !state.getMessage().isEmpty()) {
      view.showError(state.getMessage());
    } else if (state.getMcpkitList().isEmpty()) {
      view.showEmpty();
    } else {
      view.showMcps(state.getMcpkitList());
    }
  }
}
