package csc207.mcp.frameworks_and_drivers.view.content;

import csc207.mcp.frameworks_and_drivers.view.mcpcard.McpCardsPane;
import csc207.mcp.frameworks_and_drivers.view.search.OverlayLayer;
import csc207.mcp.use_case.mcp_data.McpData;
import java.util.List;
import java.util.Objects;
import javafx.geometry.Pos;
import javafx.scene.layout.StackPane;

/**
 * Passive home marketplace page combining the collapsible search/auth {@link OverlayLayer} with
 * the scrollable {@link McpCardsPane}.
 */
public final class HomeContent extends ContentView {
  private final OverlayLayer overlay;
  private final McpCardsPane cards;

  /** Constructs the standalone marketplace layout without business dependencies. */
  public HomeContent() {
    StackPane layers = new StackPane();
    layers.setMinSize(0, 0);

    overlay = new OverlayLayer(widthProperty(), heightProperty(), layers.heightProperty(),
        null, null);
    StackPane.setAlignment(overlay, Pos.TOP_CENTER);

    // Keep the card scroller and the collapsing header coordinated entirely within the view.
    cards = new McpCardsPane(overlay.expandedHeight(), overlay.heightProperty());
    overlay.bindScrollOffset(cards.scrollOffset());
    layers.getChildren().addAll(cards, overlay);
    setFillingBodyContent(layers);
  }

  /**
   * Supplies navigation to the login page.
   *
   * @param callback navigation callback, or null to disable navigation
   */
  public void setOnLogin(Runnable callback) {
    overlay.setOnLogin(callback);
  }

  /**
   * Supplies navigation to the signup page.
   *
   * @param callback navigation callback, or null to disable navigation
   */
  public void setOnSignup(Runnable callback) {
    overlay.setOnSignup(callback);
  }

  /**
   * Updates authentication controls without observing the application session.
   *
   * @param loggedIn whether a user is currently authenticated
   */
  public void setLoggedIn(boolean loggedIn) {
    overlay.applyAuthState(loggedIn);
  }

  /** Reserves the loading-state presentation entry point; rendering remains deferred. */
  public void showLoading() {
    // TODO: Keep placeholder/loading state while catalog request is running.
  }

  /**
   * Reserves the failure-state presentation entry point; rendering remains deferred.
   *
   * @param message human-readable failure description
   */
  public void showError(String message) {
    Objects.requireNonNull(message);
    // TODO: Clear cards and render the supplied error message.
  }

  /** Reserves the empty-marketplace presentation entry point; rendering remains deferred. */
  public void showEmpty() {
    // TODO: Clear cards and render empty-marketplace state.
  }

  /**
   * Accepts marketplace data without business dependencies; card rendering remains deferred.
   *
   * @param mcps marketplace entries to display when rendering is implemented
   */
  public void showMcps(List<McpData> mcps) {
    Objects.requireNonNull(mcps);
    // TODO: Map the supplied entries to McpCard nodes and call cards.setCards(...).
  }
}
