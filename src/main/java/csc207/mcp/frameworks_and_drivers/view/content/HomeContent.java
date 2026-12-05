package csc207.mcp.frameworks_and_drivers.view.content;

import csc207.mcp.frameworks_and_drivers.view.mcpcard.ExpandedMcpCardOverlay;
import csc207.mcp.frameworks_and_drivers.view.mcpcard.MarketMcpCard;
import csc207.mcp.frameworks_and_drivers.view.mcpcard.McpCardsPane;
import csc207.mcp.frameworks_and_drivers.view.search.OverlayLayer;
import csc207.mcp.use_case.mcp_data.McpData;
import java.util.List;
import java.util.Objects;
import java.util.Set;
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
  private final ExpandedMcpCardOverlay expandedOverlay;
  private Consumer<McpData> onAddToToolkit;
  private Set<String> addedMcpIds = Set.of();
  private List<MarketMcpCard> currentCards = List.of();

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
    this.expandedOverlay = expandedOverlay;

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
   * Supplies the callback invoked when the user clicks {@code + Add} on a marketplace card or the
   * expanded preview overlay.
   *
   * @param callback add-to-toolkit callback receiving the target {@link McpData}, or {@code null}
   */
  public void setOnAddToToolkit(Consumer<McpData> callback) {
    this.onAddToToolkit = callback;
    if (expandedOverlay != null) {
      expandedOverlay.setOnAddAction(callback);
    }
    for (MarketMcpCard card : currentCards) {
      card.setOnAddAction(callback);
    }
  }

  /**
   * Synchronizes toolkit membership visual state across all rendered marketplace cards and any
   * currently displayed expanded preview overlay.
   *
   * @param mcpIds IDs of MCP servers currently in the user's toolkit, or {@code null} when empty
   */
  public void setAddedMcpIds(Set<String> mcpIds) {
    this.addedMcpIds = mcpIds == null ? Set.of() : Set.copyOf(mcpIds);
    for (MarketMcpCard card : currentCards) {
      card.setAdded(this.addedMcpIds.contains(card.getMcpId()));
    }
    if (expandedOverlay != null && expandedOverlay.getMcpData() != null) {
      expandedOverlay.setAdded(this.addedMcpIds.contains(expandedOverlay.getMcpData().mcpId()));
    }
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
    currentCards = List.of();
    cards.setCards(List.of());
    // TODO: Render empty-marketplace state.
  }

  /**
   * Displays the supplied marketplace entries as cards, preserving toolkit membership state and
   * add-to-toolkit callbacks.
   *
   * @param mcps marketplace entries to display
   */
  public void showMcps(List<McpData> mcps) {
    List<MarketMcpCard> cardNodes = mcps.stream()
        .map(mcp -> {
          MarketMcpCard card = new MarketMcpCard(mcp, onAddToToolkit);
          card.setAdded(addedMcpIds.contains(mcp.mcpId()));
          return card;
        })
        .toList();
    currentCards = cardNodes;
    cards.setCards(cardNodes);
  }
}
