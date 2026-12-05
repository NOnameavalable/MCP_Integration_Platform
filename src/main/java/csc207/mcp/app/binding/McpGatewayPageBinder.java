package csc207.mcp.app.binding;

import csc207.mcp.frameworks_and_drivers.view.content.McpGatewayContent;
import csc207.mcp.interface_adapter.Session;
import csc207.mcp.interface_adapter.mcpkit.McpkitState;
import csc207.mcp.interface_adapter.mcpkit.McpkitViewModel;
import java.util.Objects;

/**
 * Connects the MCP Gateway page to the session, the configured endpoint, and the shared MCP kit
 * state. The page starts no requests of its own; the MCP kit is loaded by the other pages.
 */
public final class McpGatewayPageBinder implements PageBinder {
  private final McpGatewayContent view;
  private final Session session;
  private final Runnable showLogin;
  private final McpkitViewModel mcpkitModel;
  private final String endpoint;

  /** Creates a binder for {@code view}; {@code endpoint} may be null when not configured. */
  public McpGatewayPageBinder(McpGatewayContent view, Session session, Runnable showLogin,
      McpkitViewModel mcpkitModel, String endpoint) {
    this.view = Objects.requireNonNull(view);
    this.session = Objects.requireNonNull(session);
    this.showLogin = Objects.requireNonNull(showLogin);
    this.mcpkitModel = Objects.requireNonNull(mcpkitModel);
    this.endpoint = endpoint;
  }

  @Override
  public void bind() {
    view.setEndpoint(endpoint);
    view.setOnLogin(showLogin);

    mcpkitModel.stateProperty().addListener((observable, before, state) -> renderMcpkit(state));
    renderMcpkit(mcpkitModel.getState());

    session.addAuthStateListener(view::setLoggedIn);
    view.setLoggedIn(session.isLoggedIn());
  }

  private void renderMcpkit(McpkitState state) {
    McpkitState shown = state == null ? new McpkitState() : state;
    view.showMcpkitSummary(shown.getMcpCount(), shown.getToolCount());
  }
}
