package csc207.mcp.frameworks_and_drivers.view.mcpcard;

import csc207.mcp.use_case.mcp_data.McpData;
import java.util.Objects;
import java.util.function.Consumer;
import javafx.css.PseudoClass;
import javafx.scene.control.Button;

/**
 * Embedded Toolkit detail card that fills its parent pane and provides a two-step confirmation
 * {@code Remove} action in the footer.
 */
public final class ToolkitDetailCard extends McpDetailCard implements ToolkitRemovable {
    private static final PseudoClass CONFIRMING_PSEUDO_CLASS =
            PseudoClass.getPseudoClass("confirming");

    private final Button removeButton;
    private Consumer<McpData> onRemoveAction;
    private boolean confirmingRemove;

    /**
     * Constructs an embedded Toolkit detail card with no remove callback attached yet.
     */
    public ToolkitDetailCard() {
        this(null);
    }

    /**
     * Constructs an embedded Toolkit detail card with an optional callback invoked after the user
     * confirms removal.
     *
     * @param onRemoveAction optional callback receiving the removed {@link McpData}
     */
    public ToolkitDetailCard(Consumer<McpData> onRemoveAction) {
        this.onRemoveAction = onRemoveAction;
        getStyleClass().add("toolkit-detail-card");
        setMinSize(0, 0);
        setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);

        removeButton = new Button("Remove");
        removeButton.getStyleClass().add("mcp-remove-button");
        removeButton.setOnAction(event -> handleRemoveClick());
        setFooterAction(removeButton);
    }

    private void handleRemoveClick() {
        McpData data = getMcpData();
        if (data == null) {
            return;
        }
        if (!confirmingRemove) {
            confirmingRemove = true;
            removeButton.pseudoClassStateChanged(CONFIRMING_PSEUDO_CLASS, true);
            removeButton.setText("Confirm Remove");
            return;
        }
        resetConfirmState();
        if (onRemoveAction != null) {
            onRemoveAction.accept(data);
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void show(McpCard sourceCard) {
        Objects.requireNonNull(sourceCard);
        setMcpData(sourceCard.getMcpData());
        setVisible(true);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void setOnRemoveAction(Consumer<McpData> onRemoveAction) {
        this.onRemoveAction = onRemoveAction;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void resetConfirmState() {
        confirmingRemove = false;
        removeButton.pseudoClassStateChanged(CONFIRMING_PSEUDO_CLASS, false);
        removeButton.setText("Remove");
    }

    /**
     * {@inheritDoc}
     */
    @Override
    protected void resetActionState() {
        resetConfirmState();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    protected String formatToolCount(int toolCount) {
        return toolCount == 1 ? "1 tool active" : toolCount + " tools active";
    }
}
