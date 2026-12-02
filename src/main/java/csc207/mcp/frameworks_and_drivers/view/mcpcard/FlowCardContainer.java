package csc207.mcp.frameworks_and_drivers.view.mcpcard;

import csc207.mcp.frameworks_and_drivers.view.search.OverlayLayer;
import java.util.List;
import java.util.Objects;
import javafx.beans.property.DoubleProperty;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.Pane;

/**
 * Responsive wrapping {@link FlowPane}-backed {@link CardContainer} that aligns its horizontal
 * margins with the Home search bar and evenly distributes row width across dynamic card columns.
 */
public final class FlowCardContainer implements CardContainer {
    private static final double DEFAULT_GAP = 16;
    private static final double DEFAULT_TOP_PADDING = 16;
    private static final double DEFAULT_BOTTOM_PADDING = 24;
    private static final double MIN_CARD_WIDTH = 260;
    private static final int MAX_COLS = 4;
    private static final double CONTENT_WIDTH_FRACTION = OverlayLayer.SEARCH_WIDTH_FRACTION;

    private final FlowPane pane;
    private final DoubleProperty cardWidth = new SimpleDoubleProperty(MIN_CARD_WIDTH);
    private final double hgap;
    private final double topPadding;
    private final double bottomPadding;

    /**
     * Creates a flow card container using fixed 16 px gaps and responsive horizontal insets aligned
     * with the search bar.
     */
    public FlowCardContainer() {
        this(DEFAULT_GAP, DEFAULT_GAP,
                new Insets(DEFAULT_TOP_PADDING, 0, DEFAULT_BOTTOM_PADDING, 0));
    }

    /**
     * Creates a flow card container with custom spacing and vertical padding while dynamically
     * aligning horizontal insets and card column widths to the container width.
     *
     * @param hgap horizontal gap between cards in pixels
     * @param vgap vertical gap between rows in pixels
     * @param padding initial padding whose top and bottom insets are preserved across resizes
     */
    public FlowCardContainer(double hgap, double vgap, Insets padding) {
        Objects.requireNonNull(padding);
        this.hgap = hgap;
        this.topPadding = padding.getTop();
        this.bottomPadding = padding.getBottom();

        this.pane = new FlowPane(hgap, vgap) {
            @Override
            protected double computePrefHeight(double forWidth) {
                if (forWidth > 0) {
                    updateResponsiveLayout(forWidth);
                }
                return super.computePrefHeight(forWidth);
            }
        };
        this.pane.setPadding(padding);
        this.pane.setMinWidth(0);
        this.pane.setMaxWidth(Double.MAX_VALUE);
        this.pane.getStyleClass().add("mcp-cards-flow");

        this.pane.widthProperty().addListener(
                (observable, oldWidth, newWidth) -> updateResponsiveLayout(newWidth.doubleValue()));
    }

    private void updateResponsiveLayout(double width) {
        if (width <= 0) {
            return;
        }
        double sideInset = Math.floor(width * (1.0 - CONTENT_WIDTH_FRACTION) / 2.0);
        if (pane.getPadding().getLeft() != sideInset || pane.getPadding().getRight() != sideInset) {
            pane.setPadding(new Insets(topPadding, sideInset, bottomPadding, sideInset));
        }

        double availWidth = Math.max(0, Math.floor(width) - 2 * sideInset);
        int cols = Math.clamp((int) ((availWidth + hgap) / (MIN_CARD_WIDTH + hgap)), 1, MAX_COLS);
        double targetCardWidth = Math.max(0, Math.floor((availWidth - (cols - 1) * hgap) / cols));
        if (Double.compare(cardWidth.get(), targetCardWidth) != 0) {
            cardWidth.set(targetCardWidth);
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Pane getView() {
        return pane;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void setCards(List<? extends McpCard> cards) {
        Objects.requireNonNull(cards);
        for (Node child : pane.getChildren()) {
            if (child instanceof McpCard existingCard) {
                existingCard.prefWidthProperty().unbind();
            }
        }
        for (McpCard card : cards) {
            Objects.requireNonNull(card, "card");
            card.prefWidthProperty().bind(cardWidth);
        }
        pane.getChildren().setAll(cards);
    }
}
