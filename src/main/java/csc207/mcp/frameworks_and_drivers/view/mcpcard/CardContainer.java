package csc207.mcp.frameworks_and_drivers.view.mcpcard;

import java.util.List;
import javafx.scene.layout.Pane;

/**
 * Layout container responsible for arranging and displaying MCP cards inside {@link McpCardsPane}.
 */
public interface CardContainer {

    /**
     * Returns the JavaFX pane mounted inside the scrollable viewport.
     *
     * @return the underlying container pane
     */
    Pane getView();

    /**
     * Replaces all currently displayed {@link McpCard} items in the container.
     *
     * @param cards the new MCP cards to render
     */
    void setCards(List<? extends McpCard> cards);
}
