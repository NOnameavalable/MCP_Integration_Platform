package csc207.mcp.frameworks_and_drivers.view.mcpcard;

import csc207.mcp.use_case.mcp_data.McpData;
import java.util.function.Consumer;
import javafx.css.PseudoClass;
import javafx.scene.input.KeyCode;

/**
 * MCP kit-specific selectable {@link McpCard} displayed in the left server column of the MCP kit
 * page without marketplace shortcut badges or add buttons.
 */
public final class McpkitMcpCard extends McpCard {
    private static final int MAX_TOOL_ROWS = 1;
    private static final double MIN_MCPKIT_CARD_WIDTH = 180;
    private static final double DEFAULT_MCPKIT_CARD_WIDTH = 280;
    private static final double MCPKIT_CARD_HEIGHT = 115;
    private static final double MCPKIT_CARD_SPACING = 8;
    private static final PseudoClass SELECTED_PSEUDO_CLASS =
            PseudoClass.getPseudoClass("selected");

    private Consumer<McpkitMcpCard> onSelect;
    private boolean selected;

    /**
     * Constructs a selectable MCP kit MCP card backed by immutable {@link McpData} metadata.
     *
     * @param mcpData complete MCP server and tool metadata
     */
    public McpkitMcpCard(McpData mcpData) {
        this(mcpData, null);
    }

    /**
     * Constructs a selectable MCP kit MCP card with an optional selection callback invoked on mouse
     * click or keyboard activation.
     *
     * @param mcpData complete MCP server and tool metadata
     * @param onSelect optional callback invoked when this card is selected
     */
    public McpkitMcpCard(McpData mcpData, Consumer<McpkitMcpCard> onSelect) {
        super(mcpData, MAX_TOOL_ROWS);
        this.onSelect = onSelect;

        getStyleClass().add("mcpkit-mcp-card");
        setSpacing(MCPKIT_CARD_SPACING);
        setMinWidth(MIN_MCPKIT_CARD_WIDTH);
        setPrefWidth(DEFAULT_MCPKIT_CARD_WIDTH);
        setMinHeight(MCPKIT_CARD_HEIGHT);
        setPrefHeight(MCPKIT_CARD_HEIGHT);
        setMaxHeight(MCPKIT_CARD_HEIGHT);
        setFocusTraversable(true);

        setOnMouseClicked(event -> fireSelect());
        setOnKeyPressed(event -> {
            if (event.getCode() == KeyCode.ENTER || event.getCode() == KeyCode.SPACE) {
                event.consume();
                fireSelect();
            }
        });
    }

    private void fireSelect() {
        if (onSelect != null) {
            onSelect.accept(this);
        }
    }

    /**
     * Sets or clears the callback invoked when the user clicks or activates this card.
     *
     * @param onSelect callback receiving this card, or {@code null} to clear
     */
    public void setOnSelect(Consumer<McpkitMcpCard> onSelect) {
        this.onSelect = onSelect;
    }

    /**
     * Updates the CSS {@code :selected} pseudo-class highlighting the active card in the MCP kit
     * list.
     *
     * @param selected {@code true} if this card is currently selected
     */
    public void setSelected(boolean selected) {
        this.selected = selected;
        pseudoClassStateChanged(SELECTED_PSEUDO_CLASS, selected);
    }

    /**
     * Returns whether this card is currently marked as selected.
     *
     * @return {@code true} if selected
     */
    public boolean isSelected() {
        return selected;
    }
}
