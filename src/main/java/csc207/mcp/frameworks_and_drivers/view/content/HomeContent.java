package csc207.mcp.frameworks_and_drivers.view.content;

import csc207.mcp.frameworks_and_drivers.view.mcpcard.ExpandedMcpCardOverlay;
import csc207.mcp.frameworks_and_drivers.view.mcpcard.MarketMcpCard;
import csc207.mcp.frameworks_and_drivers.view.mcpcard.McpCardsPane;
import csc207.mcp.frameworks_and_drivers.view.search.OverlayLayer;
import csc207.mcp.use_case.mcp_data.McpData;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;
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
    this(null);
  }

  /**
   * Constructs the marketplace and connects card previews to the window overlay.
   *
   * @param expandedOverlay card preview overlay, or null when previews are unavailable
   */
  public HomeContent(ExpandedMcpCardOverlay expandedOverlay) {
    StackPane layers = new StackPane();
    layers.setMinSize(0, 0);

    overlay = new OverlayLayer(heightProperty(), layers.heightProperty(), null, null);
    StackPane.setAlignment(overlay, Pos.TOP_CENTER);

    // Keep the card scroller and the collapsing header coordinated entirely within the view.
    cards = new McpCardsPane(overlay.expandedHeight(), overlay.heightProperty());
    if (expandedOverlay != null) {
      cards.setCardRegistrar(expandedOverlay::registerCard);
    }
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
   * Supplies the marketplace search callback independently of the view layout.
   *
   * @param callback search callback receiving the current query text, or {@code null} to clear
   */
  public void setOnSearch(Consumer<String> callback) {
    overlay.setOnSearch(callback);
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
    cards.setCards(List.of());
    // TODO: Render empty-marketplace state.
  }

  /**
   * Displays the supplied marketplace entries as cards.
   *
   * @param mcps marketplace entries to display
   */
  public void showMcps(List<McpData> mcps) {
    // TODO: Retain expandedOverlay reference, listen to McpkitViewModel state changes, and
    // wire ToolkitAddable#setAdded + setOnAddAction on both MarketMcpCard instances and
    // ExpandedMcpCardOverlay.
    List<MarketMcpCard> cardNodes = mcps.stream()
        .map(MarketMcpCard::new)
        .toList();
    cards.setCards(cardNodes);
  }
}
