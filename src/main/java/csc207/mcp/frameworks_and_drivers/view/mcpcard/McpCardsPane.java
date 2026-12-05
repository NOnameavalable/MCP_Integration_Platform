package csc207.mcp.frameworks_and_drivers.view.mcpcard;

import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;
import javafx.beans.Observable;
import javafx.beans.binding.Bindings;
import javafx.beans.binding.DoubleBinding;
import javafx.beans.value.ObservableDoubleValue;
import javafx.geometry.Orientation;
import javafx.geometry.Pos;
import javafx.scene.control.ScrollBar;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Rectangle;

/**
 * Scrollable viewport for MCP cards with an external overlay vertical {@link ScrollBar} and
 * optional top-overlay spacer and clip coordination.
 */
public final class McpCardsPane extends VBox {

    private static final double FADE_HEIGHT = 48;

    private final CardContainer cardContainer;
    private final ScrollPane scrollPane;
    private final DoubleBinding scrollOffset;
    private final VBox content;
    private final Pane cardsView;
    private final StackPane placeholderHolder;
    private Consumer<McpCard> cardRegistrar;
    private boolean hasCards;

    /**
     * Creates a scrollable cards pane using a default {@link FlowCardContainer} with no top overlay
     * spacer or clip (suitable for pages like MCP kit).
     */
    public McpCardsPane() {
        this(new FlowCardContainer(), null, null);
    }

    /**
     * Creates a scrollable cards pane with a custom {@link CardContainer} and no top overlay spacer
     * or clip.
     *
     * @param cardContainer layout container responsible for arranging the card nodes
     */
    public McpCardsPane(CardContainer cardContainer) {
        this(cardContainer, null, null);
    }

    /**
     * Creates a scrollable cards pane using a default {@link FlowCardContainer} coordinated with a
     * collapsible top overlay (suitable for the Home marketplace page).
     *
     * @param topSpacerHeight expanded height of the top overlay reserved above the first row of
     *     cards
     * @param clipTop live height of the top overlay used to clip cards scrolling underneath it
     */
    public McpCardsPane(ObservableDoubleValue topSpacerHeight, ObservableDoubleValue clipTop) {
        this(new FlowCardContainer(), topSpacerHeight, clipTop);
    }

    /**
     * Creates a scrollable cards pane with a custom {@link CardContainer} and optional top-overlay
     * spacer and clipping bounds.
     *
     * @param cardContainer layout container responsible for arranging the card nodes
     * @param topSpacerHeight optional observable height reserving space above the cards for an
     *     expanded overlay, or {@code null} for no spacer
     * @param clipTop optional observable top clip offset so cards passing under an overlay are
     *     masked out, or {@code null} for no top clipping
     */
    public McpCardsPane(CardContainer cardContainer,
                        ObservableDoubleValue topSpacerHeight,
                        ObservableDoubleValue clipTop) {
        this.cardContainer = Objects.requireNonNull(cardContainer);
        this.cardsView = Objects.requireNonNull(cardContainer.getView());

        getStylesheets().add(Objects.requireNonNull(
                McpCardsPane.class.getResource("/styles/mcp-cards-scroll.css"),
                "Missing /styles/mcp-cards-scroll.css").toExternalForm());

        content = new VBox();
        if (topSpacerHeight != null) {
            Region topSpacer = new Region();
            // Bind the spacer to the overlay's *expanded* height rather than its live height so the
            // total scrollable height stays constant as the overlay collapses, preventing a layout
            // feedback loop with scrollOffset.
            topSpacer.prefHeightProperty().bind(topSpacerHeight);
            topSpacer.setMinHeight(USE_PREF_SIZE);
            content.getChildren().add(topSpacer);
        }
        VBox.setVgrow(cardsView, Priority.ALWAYS);
        content.getChildren().add(cardsView);

        scrollPane = new ScrollPane(content);
        scrollPane.getStyleClass().add("mcp-cards-scroll-pane");
        scrollPane.setFitToWidth(true);
        // Hide the built-in scrollbars; a custom overlay ScrollBar is rendered on top instead.
        scrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scrollPane.setVbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scrollPane.setMinSize(0, 0);

        DoubleBinding viewportHeight = Bindings.createDoubleBinding(
                () -> scrollPane.getViewportBounds().getHeight(),
                scrollPane.viewportBoundsProperty());

        ObservableDoubleValue visibleHeight;
        if (clipTop != null) {
            // Clip the ScrollPane starting at clipTop so cards visually disappear beneath the
            // collapsing overlay without altering scroll coordinates.
            Rectangle clip = new Rectangle();
            clip.yProperty().bind(clipTop);
            clip.widthProperty().bind(scrollPane.widthProperty());
            clip.heightProperty().bind(
                    Bindings.max(0, Bindings.subtract(scrollPane.heightProperty(), clipTop)));
            scrollPane.setClip(clip);
            visibleHeight = clip.heightProperty();
        } else {
            visibleHeight = scrollPane.heightProperty();
        }

        // Compute total vertical travel in pixels (content height minus viewport height, >= 0).
        DoubleBinding scrollableHeight = Bindings.createDoubleBinding(
                () -> Math.max(0, content.getLayoutBounds().getHeight() - viewportHeight.get()),
                content.layoutBoundsProperty(), viewportHeight);

        // The placeholder fills exactly the space below the spacer, so showing it never makes the
        // content scrollable and a coordinated overlay stays fully expanded.
        placeholderHolder = new StackPane();
        placeholderHolder.setMinWidth(0);
        DoubleBinding placeholderHeight = Bindings.createDoubleBinding(
                () -> Math.max(0, Math.floor(viewportHeight.get()
                        - (topSpacerHeight == null ? 0 : topSpacerHeight.get()))),
                topSpacerHeight == null
                        ? new Observable[] {viewportHeight}
                        : new Observable[] {viewportHeight, topSpacerHeight});
        placeholderHolder.minHeightProperty().bind(placeholderHeight);
        placeholderHolder.prefHeightProperty().bind(placeholderHeight);
        placeholderHolder.maxHeightProperty().bind(placeholderHeight);
        // Convert JavaFX's normalized vvalue (0.0 at top, 1.0 at bottom) into pixel scroll offset.
        scrollOffset = scrollableHeight.multiply(scrollPane.vvalueProperty());
        ScrollBar scrollBar = createVerticalScrollBar(scrollPane, visibleHeight, scrollableHeight);
        StackPane.setAlignment(scrollBar, Pos.BOTTOM_RIGHT);
        StackPane layers = new StackPane(scrollPane);
        if (clipTop != null) {
            addEdgeFades(layers, clipTop, scrollOffset, scrollableHeight);
        }
        layers.getChildren().add(scrollBar);
        layers.setMinSize(0, 0);

        setMinSize(0, 0);
        setVgrow(layers, Priority.ALWAYS);
        getChildren().add(layers);
    }

    /**
     * Configures an optional callback invoked for every {@link McpCard} passed into
     * {@link #setCards(List)} (for example, registering hover tracking with an overlay).
     *
     * @param cardRegistrar callback applied to each newly set card, or {@code null} to clear
     */
    public void setCardRegistrar(Consumer<McpCard> cardRegistrar) {
        this.cardRegistrar = cardRegistrar;
    }

    /**
     * Sets the node shown in place of the cards while there are none, the way
     * {@code ListView.setPlaceholder} works. It fills the visible area below any top spacer.
     *
     * @param placeholder node to show when there are no cards, or {@code null} to show nothing
     */
    public void setPlaceholder(Region placeholder) {
        if (placeholder == null) {
            placeholderHolder.getChildren().clear();
        } else {
            placeholderHolder.getChildren().setAll(placeholder);
        }
        updateBody();
    }

    /**
     * Replaces the displayed cards and resets the vertical scroll position back to the top.
     *
     * @param cards the new {@link McpCard} items to display
     */
    public void setCards(List<? extends McpCard> cards) {
        Objects.requireNonNull(cards);
        if (cardRegistrar != null) {
            cards.forEach(cardRegistrar);
        }
        cardContainer.setCards(cards);
        hasCards = !cards.isEmpty();
        updateBody();
        scrollPane.setVvalue(0);
    }

    private void updateBody() {
        boolean showPlaceholder = !hasCards && !placeholderHolder.getChildren().isEmpty();
        var body = content.getChildren();
        if (showPlaceholder && !body.contains(placeholderHolder)) {
            body.set(body.indexOf(cardsView), placeholderHolder);
        } else if (!showPlaceholder && !body.contains(cardsView)) {
            body.set(body.indexOf(placeholderHolder), cardsView);
        }
    }

    /**
     * Returns an observable value representing the current vertical scroll offset in pixels.
     *
     * @return the vertical scroll offset in pixels ({@code >= 0})
     */
    public ObservableDoubleValue scrollOffset() {
        return scrollOffset;
    }

    /**
     * Overlays soft gradient bands at the top (just under the overlay's clip edge) and bottom of
     * the viewport so cards fade out instead of being cut off. Each band only appears when there
     * is content scrolled past that edge.
     */
    private static void addEdgeFades(StackPane layers, ObservableDoubleValue clipTop,
                                     DoubleBinding scrollOffset,
                                     DoubleBinding scrollableHeight) {
        Region topFade = new Region();
        topFade.getStyleClass().add("mcp-cards-fade-top");
        topFade.setMouseTransparent(true);
        topFade.translateYProperty().bind(clipTop);
        topFade.opacityProperty().bind(Bindings.createDoubleBinding(
                () -> Math.clamp(scrollOffset.get() / FADE_HEIGHT, 0, 1), scrollOffset));
        StackPane.setAlignment(topFade, Pos.TOP_CENTER);

        Region bottomFade = new Region();
        bottomFade.getStyleClass().add("mcp-cards-fade-bottom");
        bottomFade.setMouseTransparent(true);
        bottomFade.opacityProperty().bind(Bindings.createDoubleBinding(
                () -> Math.clamp((scrollableHeight.get() - scrollOffset.get()) / FADE_HEIGHT, 0, 1),
                scrollOffset, scrollableHeight));
        StackPane.setAlignment(bottomFade, Pos.BOTTOM_CENTER);

        for (Region fade : List.of(topFade, bottomFade)) {
            fade.setMinHeight(FADE_HEIGHT);
            fade.setPrefHeight(FADE_HEIGHT);
            fade.setMaxHeight(FADE_HEIGHT);
        }
        layers.getChildren().addAll(topFade, bottomFade);
    }

    private static ScrollBar createVerticalScrollBar(ScrollPane scrollPane,
                                                     ObservableDoubleValue visibleHeight,
                                                     DoubleBinding scrollableHeight) {
        ScrollBar scrollBar = new ScrollBar();
        scrollBar.setOrientation(Orientation.VERTICAL);
        scrollBar.getStyleClass().add("mcp-cards-scroll-bar");
        scrollBar.setAccessibleText("Scroll MCP cards");
        scrollBar.setMaxWidth(USE_PREF_SIZE);
        scrollBar.setMinHeight(0);
        scrollBar.setMaxHeight(USE_PREF_SIZE);
        // Match the scrollbar track height to the unclipped visible area below any top overlay.
        scrollBar.prefHeightProperty().bind(visibleHeight);

        scrollBar.setMax(1);
        scrollBar.setUnitIncrement(0.04);
        scrollBar.setBlockIncrement(0.25);
        scrollBar.valueProperty().bindBidirectional(scrollPane.vvalueProperty());
        scrollBar.visibleProperty().bind(
                scrollableHeight.greaterThan(0).and(Bindings.greaterThan(visibleHeight, 0)));
        // Size the thumb proportionally to visibleHeight / (visibleHeight + scrollableHeight)
        // within the normalized [0, 1] scrollbar range.
        scrollBar.visibleAmountProperty().bind(Bindings.createDoubleBinding(() -> {
            double currentVisibleHeight = visibleHeight.get();
            double totalHeight = currentVisibleHeight + scrollableHeight.get();
            return totalHeight > 0 ? currentVisibleHeight / totalHeight : 1;
        }, visibleHeight, scrollableHeight));
        return scrollBar;
    }
}
