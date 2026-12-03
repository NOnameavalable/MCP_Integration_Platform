package csc207.mcp.frameworks_and_drivers.view.mcpcard;

import csc207.mcp.use_case.mcp_data.McpData;
import java.util.function.Consumer;
import javafx.css.PseudoClass;
import javafx.scene.input.KeyCode;

/**
 * Toolkit-specific selectable {@link McpCard} displayed in the left server column of the Toolkit
 * page without marketplace shortcut badges or add buttons.
 */
public final class ToolkitMcpCard extends McpCard {
    private static final int MAX_TOOL_ROWS = 1;
    private static final double MIN_TOOLKIT_CARD_WIDTH = 180;
    private static final double DEFAULT_TOOLKIT_CARD_WIDTH = 280;
    private static final double TOOLKIT_CARD_HEIGHT = 115;
    private static final double TOOLKIT_CARD_SPACING = 8;
    private static final PseudoClass SELECTED_PSEUDO_CLASS =
            PseudoClass.getPseudoClass("selected");

    private Consumer<ToolkitMcpCard> onSelect;
    private boolean selected;

    /**
     * Constructs a selectable toolkit MCP card backed by immutable {@link McpData} metadata.
     *
     * @param mcpData complete MCP server and tool metadata
     */
    public ToolkitMcpCard(McpData mcpData) {
        this(mcpData, null);
    }

    /**
     * Constructs a selectable toolkit MCP card with an optional selection callback invoked on mouse
     * click or keyboard activation.
     *
     * @param mcpData complete MCP server and tool metadata
     * @param onSelect optional callback invoked when this card is selected
     */
    public ToolkitMcpCard(McpData mcpData, Consumer<ToolkitMcpCard> onSelect) {
        super(mcpData, MAX_TOOL_ROWS);
        this.onSelect = onSelect;

        getStyleClass().add("toolkit-mcp-card");
        setSpacing(TOOLKIT_CARD_SPACING);
        setMinWidth(MIN_TOOLKIT_CARD_WIDTH);
        setPrefWidth(DEFAULT_TOOLKIT_CARD_WIDTH);
        setMinHeight(TOOLKIT_CARD_HEIGHT);
        setPrefHeight(TOOLKIT_CARD_HEIGHT);
        setMaxHeight(TOOLKIT_CARD_HEIGHT);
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
    public void setOnSelect(Consumer<ToolkitMcpCard> onSelect) {
        this.onSelect = onSelect;
    }

    /**
     * Updates the CSS {@code :selected} pseudo-class highlighting the active card in the toolkit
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
