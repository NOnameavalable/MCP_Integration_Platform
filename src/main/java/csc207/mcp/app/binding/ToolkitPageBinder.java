package csc207.mcp.app.binding;

import csc207.mcp.frameworks_and_drivers.view.content.ToolkitContent;
import csc207.mcp.interface_adapter.Session;
import csc207.mcp.interface_adapter.list_mcpkit.ListMcpkitController;
import csc207.mcp.interface_adapter.mcpkit.McpkitState;
import csc207.mcp.interface_adapter.mcpkit.McpkitViewModel;
import csc207.mcp.interface_adapter.remove_from_mcpkit.RemoveFromMcpkitController;
import csc207.mcp.use_case.mcp_data.McpData;
import java.util.Objects;
import java.util.concurrent.Executor;

/**
 * Connects the toolkit page to the session, loading the user's saved MCP servers, and removing
 * servers from the toolkit.
 */
public final class ToolkitPageBinder extends PageBinder {
  private final ToolkitContent view;
  private final McpkitViewModel model;
  private final ListMcpkitController listController;
  private final RemoveFromMcpkitController removeController;
  private final Runnable onRemoveFailure;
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

  /** Creates a binder using the caller's background executor without remove wiring. */
  public ToolkitPageBinder(ToolkitContent view, McpkitViewModel model,
      ListMcpkitController listController, Runnable onRequestFailure, Session session,
      Runnable showLogin, Runnable showHome, Executor executor) {
    super(executor, onRequestFailure);
    this.view = Objects.requireNonNull(view);
    this.model = Objects.requireNonNull(model);
    this.listController = Objects.requireNonNull(listController);
    this.removeController = null;
    this.onRemoveFailure = null;
    this.session = Objects.requireNonNull(session);
    this.showLogin = Objects.requireNonNull(showLogin);
    this.showHome = Objects.requireNonNull(showHome);
  }

  /** Creates a binder with remove wiring using a virtual background thread. */
  public ToolkitPageBinder(ToolkitContent view, McpkitViewModel model,
      ListMcpkitController listController, Runnable onRequestFailure,
      RemoveFromMcpkitController removeController, Runnable onRemoveFailure, Session session,
      Runnable showLogin, Runnable showHome) {
    this(view, model, listController, onRequestFailure, removeController, onRemoveFailure,
        session, showLogin, showHome, virtualExecutor("list-mcpkit-request"));
  }

  /** Creates a binder with remove wiring using the caller's background executor. */
  public ToolkitPageBinder(ToolkitContent view, McpkitViewModel model,
      ListMcpkitController listController, Runnable onRequestFailure,
      RemoveFromMcpkitController removeController, Runnable onRemoveFailure, Session session,
      Runnable showLogin, Runnable showHome, Executor executor) {
    super(executor, onRequestFailure);
    this.view = Objects.requireNonNull(view);
    this.model = Objects.requireNonNull(model);
    this.listController = Objects.requireNonNull(listController);
    this.removeController = Objects.requireNonNull(removeController);
    this.onRemoveFailure = Objects.requireNonNull(onRemoveFailure);
    this.session = Objects.requireNonNull(session);
    this.showLogin = Objects.requireNonNull(showLogin);
    this.showHome = Objects.requireNonNull(showHome);
  }

  @Override
  public void bind() {
    view.setOnLogin(showLogin);
    view.setOnBrowseMarket(showHome);
    if (removeController != null) {
      view.setOnRemoveMcp(this::handleRemoveMcp);
    }

    model.stateProperty().addListener((observable, before, state) -> renderToolkit(state));
    renderToolkit(model.getState());

    session.addAuthStateListener(this::handleAuthStateChanged);
    handleAuthStateChanged(session.isLoggedIn());
  }

  private void handleRemoveMcp(McpData mcp) {
    if (mcp == null || !session.isLoggedIn()) {
      return;
    }
    String userId = session.getUserId();
    String mcpId = mcp.mcpId();
    if (userId == null || userId.isBlank() || mcpId == null || mcpId.isBlank()) {
      return;
    }
    runAsync(() -> {
      try {
        removeController.execute(userId, mcpId);
      } catch (RuntimeException failure) {
        onRemoveFailure.run();
      }
    });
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
