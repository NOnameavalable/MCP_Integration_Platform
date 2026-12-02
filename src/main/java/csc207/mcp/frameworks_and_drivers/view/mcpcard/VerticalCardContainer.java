package csc207.mcp.frameworks_and_drivers.view.mcpcard;

import java.util.List;
import java.util.Objects;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.layout.Pane;
import javafx.scene.layout.VBox;

/**
 * Single-column vertical {@link VBox}-backed {@link CardContainer} that stacks {@link McpCard}
 * instances full-width, suitable for list-detail sidebars such as the Toolkit page.
 */
public final class VerticalCardContainer implements CardContainer {
    private static final double DEFAULT_SPACING = 15;
    private static final Insets DEFAULT_PADDING = new Insets(12, 25, 20, 8);

    private final VBox pane;

    /**
     * Creates a vertical card container with default spacing and padding.
     */
    public VerticalCardContainer() {
        this(DEFAULT_SPACING, DEFAULT_PADDING);
    }

    /**
     * Creates a vertical card container with custom spacing and padding.
     *
     * @param spacing vertical gap between stacked cards in pixels
     * @param padding container padding insets
     */
    public VerticalCardContainer(double spacing, Insets padding) {
        Objects.requireNonNull(padding);
        this.pane = new VBox(spacing);
        this.pane.setPadding(padding);
        this.pane.setFillWidth(true);
        this.pane.setMinWidth(0);
        this.pane.setMaxWidth(Double.MAX_VALUE);
        this.pane.getStyleClass().add("mcp-cards-vertical");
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
            card.prefWidthProperty().unbind();
            card.setMaxWidth(Double.MAX_VALUE);
        }
        pane.getChildren().setAll(cards);
    }
}
