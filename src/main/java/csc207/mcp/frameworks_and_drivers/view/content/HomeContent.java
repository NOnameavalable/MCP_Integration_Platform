package csc207.mcp.frameworks_and_drivers.view.content;

import csc207.mcp.frameworks_and_drivers.view.mcpcard.McpCardsPane;
import csc207.mcp.frameworks_and_drivers.view.search.OverlayLayer;
import csc207.mcp.interface_adapter.MarketViewModel;
import csc207.mcp.interface_adapter.account.AuthStateListener;
import java.util.Objects;
import javafx.geometry.Pos;
import javafx.scene.layout.StackPane;

/**
 * Home marketplace page combining the collapsible search/auth {@link OverlayLayer} with the
 * scrollable {@link McpCardsPane}.
 */
public final class HomeContent extends ContentView implements AuthStateListener {
    private final MarketViewModel marketViewModel;
    private final OverlayLayer overlay;
    private final McpCardsPane cards;

    /**
     * Constructs the home marketplace view and binds it to the shared {@link MarketViewModel}.
     *
     * @param marketViewModel observable marketplace catalog state
     * @param onLogin callback invoked when the user clicks the log-in button
     * @param onSignup callback invoked when the user clicks the sign-up button
     */
    public HomeContent(MarketViewModel marketViewModel, Runnable onLogin, Runnable onSignup) {
        this.marketViewModel = Objects.requireNonNull(marketViewModel);

        StackPane layers = new StackPane();
        layers.setMinSize(0, 0);

        overlay = new OverlayLayer(widthProperty(), heightProperty(), layers.heightProperty(),
                onLogin, onSignup);
        StackPane.setAlignment(overlay, Pos.TOP_CENTER);

        // Couple the card scroller's top padding to the overlay's expanded height and feed scroll
        // progress back into the overlay so the search header collapses smoothly on scroll.
        cards = new McpCardsPane(overlay.expandedHeight(), overlay.heightProperty());
        overlay.bindScrollOffset(cards.scrollOffset());
        layers.getChildren().addAll(cards, overlay);
        setFillingBodyContent(layers);

        this.marketViewModel.stateProperty().addListener(
                (observable, oldState, state) -> onMarketStateChanged(state));
        onMarketStateChanged(this.marketViewModel.getState());
    }

    private void onMarketStateChanged(MarketViewModel.State state) {
        Objects.requireNonNull(state);
        if (!state.isLoaded() && state.getErrorMessage().isEmpty()) {
            // 1. Initial loading in progress.
            // TODO: Keep placeholder/loading state while catalog request is running.
        } else if (!state.isLoaded()) {
            // 2. Load failed (state.getErrorMessage() is non-empty).
            // TODO: Clear cards and render state.getErrorMessage().
        } else if (state.getMcps().isEmpty()) {
            // 3a. Load succeeded, but marketplace catalog is empty.
            // TODO: Clear cards and render empty-marketplace state.
        } else {
            // 3b. Load succeeded with MCP entries.
            // TODO: Map state.getMcps() to McpCard nodes and call cards.setCards(...).
        }
    }

    /**
     * Updates the overlay's authentication controls when the user logs in or out.
     *
     * @param loggedIn {@code true} if a user is currently authenticated
     */
    @Override
    public void onAuthStateChanged(boolean loggedIn) {
        overlay.applyAuthState(loggedIn);
    }
}
