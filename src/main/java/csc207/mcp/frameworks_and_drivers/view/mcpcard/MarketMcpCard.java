package csc207.mcp.frameworks_and_drivers.view.mcpcard;

import csc207.mcp.use_case.mcp_data.McpData;
import java.util.function.Consumer;
import javafx.css.PseudoClass;
import javafx.scene.control.Button;
import javafx.scene.control.Label;

/**
 * Marketplace-specific {@link McpCard} displaying a hover-activated {@code Space} preview hint in
 * the header and an {@code + Add} / {@code ✓ Added} action button in the footer.
 */
public final class MarketMcpCard extends McpCard implements ToolkitAddable {
    private static final PseudoClass ADDED_PSEUDO_CLASS = PseudoClass.getPseudoClass("added");

    private final Button actionButton;
    private Consumer<McpData> onAddAction;
    private boolean added;

    /**
     * Constructs a marketplace MCP card backed by immutable {@link McpData} metadata.
     *
     * @param mcpData complete MCP server and tool metadata
     */
    public MarketMcpCard(McpData mcpData) {
        this(mcpData, null);
    }

    /**
     * Constructs a marketplace MCP card with an optional action callback invoked when the footer
     * button is clicked.
     *
     * @param mcpData complete MCP server and tool metadata
     * @param onAddAction optional callback invoked when the user clicks the add button
     */
    public MarketMcpCard(McpData mcpData, Consumer<McpData> onAddAction) {
        super(mcpData);
        this.onAddAction = onAddAction;

        Label spaceHint = new Label("Space");
        spaceHint.getStyleClass().add("mcp-card-space-hint");
        spaceHint.setMinWidth(USE_PREF_SIZE);
        spaceHint.opacityProperty().bind(hoverProgressProperty());
        setHeaderTrailing(spaceHint);

        actionButton = new Button();
        actionButton.getStyleClass().add("mcp-add-button");
        actionButton.setOnAction(event -> {
            if (this.onAddAction != null) {
                this.onAddAction.accept(getMcpData());
            }
        });
        setAdded(false);
        setFooterAction(actionButton);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void setOnAddAction(Consumer<McpData> onAddAction) {
        this.onAddAction = onAddAction;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void setAdded(boolean added) {
        this.added = added;
        actionButton.pseudoClassStateChanged(ADDED_PSEUDO_CLASS, added);
        actionButton.setText(added ? "✓ Added" : "+ Add");
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public boolean isAdded() {
        return added;
    }
}
