package csc207.mcp.frameworks_and_drivers.view.mcpcard;

import java.util.List;
import java.util.Objects;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.Pane;

/**
 * Responsive wrapping {@link FlowPane}-backed {@link CardContainer} for laying out MCP cards.
 */
public final class FlowCardContainer implements CardContainer {
    private static final double DEFAULT_GAP = 16;
    private static final Insets DEFAULT_PADDING = new Insets(16, 20, 24, 20);

    private final FlowPane pane;

    /**
     * Creates a flow card container using default horizontal/vertical gaps (16 px) and padding.
     */
    public FlowCardContainer() {
        this(DEFAULT_GAP, DEFAULT_GAP, DEFAULT_PADDING);
    }

    /**
     * Creates a flow card container with custom spacing and padding.
     *
     * @param hgap horizontal gap between cards in pixels
     * @param vgap vertical gap between rows in pixels
     * @param padding inner padding around the card grid
     */
    public FlowCardContainer(double hgap, double vgap, Insets padding) {
        this.pane = new FlowPane(hgap, vgap);
        this.pane.setPadding(Objects.requireNonNull(padding));
        this.pane.setMinWidth(0);
        this.pane.setMaxWidth(Double.MAX_VALUE);
        this.pane.getStyleClass().add("mcp-cards-flow");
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
    public void setCards(List<? extends Node> cards) {
        Objects.requireNonNull(cards);
        pane.getChildren().setAll(cards);
    }
}
