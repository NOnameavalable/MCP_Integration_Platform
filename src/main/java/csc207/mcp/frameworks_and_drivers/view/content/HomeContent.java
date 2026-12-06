package csc207.mcp.frameworks_and_drivers.view.content;

import csc207.mcp.frameworks_and_drivers.view.mcpcard.ExpandedMcpCardOverlay;
import csc207.mcp.frameworks_and_drivers.view.mcpcard.MarketMcpCard;
import csc207.mcp.frameworks_and_drivers.view.mcpcard.McpCardsPane;
import csc207.mcp.frameworks_and_drivers.view.search.OverlayLayer;
import csc207.mcp.frameworks_and_drivers.view.status.StatusPane;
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
    private static final String MARKET_ICON = "store";

    private final OverlayLayer overlay;
    private final McpCardsPane cards;
    private final StatusPane status = new StatusPane();
    private final ExpandedMcpCardOverlay expandedOverlay;
    private Consumer<McpData> onAddToMcpkit;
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
        // Loading, empty and failure states take the cards' place below the search header.
        cards.setPlaceholder(status);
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
     * @param callback add-to-MCP kit callback receiving the target {@link McpData}, or {@code null}
     */
    public void setOnAddToMcpkit(Consumer<McpData> callback) {
        this.onAddToMcpkit = callback;
        if (expandedOverlay != null) {
            expandedOverlay.setOnAddAction(callback);
        }
        for (MarketMcpCard card : currentCards) {
            card.setOnAddAction(callback);
        }
    }

    /**
     * Synchronizes MCP kit membership visual state across all rendered marketplace cards and any
     * currently displayed expanded preview overlay.
     *
     * @param mcpIds IDs of MCP servers currently in the user's MCP kit, or {@code null} when empty
     */
    public void setAddedMcpIds(Set<String> mcpIds) {
        this.addedMcpIds = mcpIds == null ? Set.of() : Set.copyOf(mcpIds);
        for (MarketMcpCard card : currentCards) {
            card.setAdded(this.addedMcpIds.contains(card.getMcpId()));
        }
        if (expandedOverlay != null && expandedOverlay.getMcpData() != null) {
            expandedOverlay.setAdded(
                    this.addedMcpIds.contains(expandedOverlay.getMcpData().mcpId()));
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

    /**
     * Supplies the action behind the Retry button shown with a load failure.
     *
     * @param callback retry action, or {@code null} to hide the Retry button
     */
    public void setOnRetry(Runnable callback) {
        status.setOnRetry(callback);
    }

    /** Clears the cards and shows that the marketplace is loading. */
    public void showLoading() {
        clearCards();
        status.showLoading(MARKET_ICON, "Loading MCP servers");
    }

    /**
     * Clears the cards and shows a load failure with a Retry button.
     *
     * @param message human-readable failure description
     */
    public void showError(String message) {
        Objects.requireNonNull(message);
        clearCards();
        status.showError("Couldn't load MCP servers", message);
    }

    /** Clears the cards and shows that the marketplace has no servers. */
    public void showEmpty() {
        clearCards();
        status.showEmpty(MARKET_ICON, "No MCP servers yet",
                "The marketplace has no servers right now. Check back later.");
    }

    /**
     * Clears the cards and shows that no server matches the search.
     *
     * @param query the search text that found nothing
     */
    public void showNoMatch(String query) {
        clearCards();
        status.showEmpty("search-x", "No matching servers",
                "Nothing matches \u201c" + Objects.requireNonNull(query).trim()
                        + "\u201d. Try a different keyword.");
    }

    /**
     * Displays the supplied marketplace entries as cards, preserving MCP kit membership state and
     * add-to-MCP kit callbacks.
     *
     * @param mcps marketplace entries to display
     */
    public void showMcps(List<McpData> mcps) {
        List<MarketMcpCard> cardNodes = mcps.stream()
                .map(mcp -> {
                    MarketMcpCard card = new MarketMcpCard(mcp, onAddToMcpkit);
                    card.setAdded(addedMcpIds.contains(mcp.mcpId()));
                    return card;
                })
                .toList();
        currentCards = cardNodes;
        cards.setCards(cardNodes);
    }

    private void clearCards() {
        currentCards = List.of();
        cards.setCards(List.of());
    }
}
