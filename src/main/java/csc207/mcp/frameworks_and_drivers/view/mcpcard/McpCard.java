package csc207.mcp.frameworks_and_drivers.view.mcpcard;

import csc207.mcp.use_case.mcp_data.McpData;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.css.PseudoClass;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

/**
 * Compact MCP server card displayed inside {@link McpCardsPane}.
 *
 * <p>Shows the server name, up to two wrapping rows of preview tool chips, a dynamically updated
 * remaining-tool count indicator, and an add/added toggle button, while retaining full
 * {@link McpData} metadata for detail overlays.
 */
public final class McpCard extends VBox {
    private static final double MIN_CARD_WIDTH = 250;
    private static final double DEFAULT_CARD_WIDTH = 280;
    private static final double CARD_HEIGHT = 185;
    private static final double CARD_SPACING = 12;
    private static final int MAX_TOOL_ROWS = 2;
    private static final int MAX_CANDIDATE_CHIPS = 8;
    private static final double CHIP_HGAP = 8;
    private static final double CHIP_VGAP = 10;
    private static final Duration HOVER_DURATION = Duration.millis(150);
    private static final double HOVER_LIFT_Y = -2;
    private static final PseudoClass ADDED_PSEUDO_CLASS = PseudoClass.getPseudoClass("added");

    private final McpData mcpData;
    private final Label moreLabel;
    private final Button actionButton;
    private boolean added;

    /**
     * Constructs a compact MCP card backed by immutable {@link McpData} metadata.
     *
     * @param mcpData complete MCP server and tool metadata
     */
    public McpCard(McpData mcpData) {
        this.mcpData = Objects.requireNonNull(mcpData, "mcpData");

        getStylesheets().add(Objects.requireNonNull(
                McpCard.class.getResource("/styles/mcp-card.css"),
                "Missing /styles/mcp-card.css").toExternalForm());
        getStyleClass().add("mcp-card");
        setSpacing(CARD_SPACING);
        setPrefSize(DEFAULT_CARD_WIDTH, CARD_HEIGHT);
        setMinSize(MIN_CARD_WIDTH, CARD_HEIGHT);
        setMaxSize(Double.MAX_VALUE, CARD_HEIGHT);

        moreLabel = new Label();
        moreLabel.getStyleClass().add("mcp-card-more-label");
        updateMoreLabel(0);

        actionButton = new Button();
        actionButton.getStyleClass().add("mcp-add-button");
        // TODO: Wire actionButton click to AddToToolkit / RemoveFromMcpkit controller callback.
        setAdded(false);

        HBox header = buildHeader();
        Pane toolList = buildToolList();
        HBox footer = buildFooter();
        getChildren().addAll(header, toolList, footer);
    }

    private HBox buildHeader() {
        Label titleLabel = new Label(mcpData.name());
        titleLabel.getStyleClass().add("mcp-card-title");
        titleLabel.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(titleLabel, Priority.ALWAYS);

        Label spaceHint = new Label("Space");
        spaceHint.getStyleClass().add("mcp-card-space-hint");
        spaceHint.setMinWidth(USE_PREF_SIZE);
        spaceHint.setOpacity(0);
        configureHoverAnimation(spaceHint);

        HBox header = new HBox(8, titleLabel, spaceHint);
        header.setAlignment(Pos.CENTER_LEFT);
        return header;
    }

    /**
     * Plays a reversible fade-and-lift transition when the pointer enters or leaves this card.
     *
     * @param spaceHint the {@code Space} badge label faded in on hover
     */
    private void configureHoverAnimation(Label spaceHint) {
        Timeline hoverTimeline = new Timeline(
                new KeyFrame(Duration.ZERO,
                        new KeyValue(spaceHint.opacityProperty(), 0, Interpolator.EASE_BOTH),
                        new KeyValue(translateYProperty(), 0, Interpolator.EASE_BOTH)),
                new KeyFrame(HOVER_DURATION,
                        new KeyValue(spaceHint.opacityProperty(), 1, Interpolator.EASE_BOTH),
                        new KeyValue(translateYProperty(), HOVER_LIFT_Y, Interpolator.EASE_BOTH)));

        hoverProperty().addListener((observable, wasHovered, isHovered) -> {
            Duration target = isHovered ? HOVER_DURATION : Duration.ZERO;
            if (hoverTimeline.getCurrentTime().equals(target)) {
                hoverTimeline.pause();
            } else {
                hoverTimeline.setRate(isHovered ? 1 : -1);
                hoverTimeline.play();
            }
        });
    }

    /**
     * Builds a two-row greedy wrapping container for preview tool chips.
     *
     * <p>Instead of using a {@code FlowPane} (which would wrap overflowing chips onto additional
     * rows and push the footer out of bounds), this custom {@link Pane} packs as many chips left to
     * right as fit within {@code MAX_TOOL_ROWS}, hides any remaining candidate chips cleanly, and
     * synchronizes the footer {@code "+N more"} counter with the exact number of hidden tools.
     *
     * @return the responsive two-row tool chip container
     */
    private Pane buildToolList() {
        List<McpData.ToolData> tools = mcpData.tools();
        int candidateCount = Math.min(tools.size(), MAX_CANDIDATE_CHIPS);
        List<Label> chips = new ArrayList<>(candidateCount);
        for (int i = 0; i < candidateCount; i++) {
            Label chip = new Label(tools.get(i).name());
            chip.getStyleClass().add("mcp-tool-chip");
            chips.add(chip);
        }

        Pane chipFlow = new ToolChipFlow(chips);
        chipFlow.setMinSize(0, 0);
        VBox.setVgrow(chipFlow, Priority.ALWAYS);
        return chipFlow;
    }

    private HBox buildFooter() {
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox footer = new HBox(8, moreLabel, spacer, actionButton);
        footer.setAlignment(Pos.CENTER_LEFT);
        return footer;
    }

    /**
     * Updates the footer tool-count summary based on how many chips currently fit in the preview
     * area.
     *
     * @param shownCount number of tool chips currently visible on the card face
     */
    private void updateMoreLabel(int shownCount) {
        int toolCount = mcpData.tools().size();
        int remaining = Math.max(0, toolCount - shownCount);
        String countText = remaining > 0 ? "+" + remaining + " more" : toolCount + " tools";
        // Guard against redundant setText calls during layout passes to avoid extra invalidations.
        if (!countText.equals(moreLabel.getText())) {
            moreLabel.setText(countText);
        }
    }

    /**
     * Two-row horizontal flow container that greedily packs tool-chip labels within the available
     * card width and hides any chips that would spill onto a third row.
     */
    private final class ToolChipFlow extends Pane {
        private final List<Label> chips;

        private ToolChipFlow(List<Label> chips) {
            this.chips = chips;
            getChildren().setAll(chips);
        }

        @Override
        protected void layoutChildren() {
            double availWidth = getWidth();
            if (availWidth <= 0) {
                return;
            }

            double curX = 0;
            double curY = 0;
            double rowHeight = 0;
            int row = 0;
            int shown = 0;

            for (Label chip : chips) {
                // Size each chip to its natural text width, capped at availWidth so an extra-long
                // tool name truncates with an ellipsis ("...") instead of overflowing the card.
                double chipWidth = Math.min(availWidth, snapSizeX(chip.prefWidth(-1)));
                double chipHeight = snapSizeY(chip.prefHeight(-1));

                // Wrap to the next row if the current row already holds at least one chip and
                // adding this chip would exceed the available row width.
                if (curX > 0 && curX + chipWidth > availWidth) {
                    row++;
                    if (row >= MAX_TOOL_ROWS) {
                        // Stop packing as soon as MAX_TOOL_ROWS are full; remaining tools are
                        // accounted for in the footer "+N more" label.
                        break;
                    }
                    curX = 0;
                    curY += rowHeight + CHIP_VGAP;
                    rowHeight = 0;
                }

                if (!chip.isVisible()) {
                    chip.setVisible(true);
                }
                chip.resizeRelocate(curX, curY, chipWidth, chipHeight);
                curX += chipWidth + CHIP_HGAP;
                rowHeight = Math.max(rowHeight, chipHeight);
                shown++;
            }

            // Hide any candidate chips that did not fit into the allowed rows.
            for (int i = shown; i < chips.size(); i++) {
                Label hiddenChip = chips.get(i);
                if (hiddenChip.isVisible()) {
                    hiddenChip.setVisible(false);
                }
            }

            updateMoreLabel(shown);
        }
    }

    /**
     * Updates the action button label and CSS {@code :added} pseudo-class between {@code "+ Add"}
     * and {@code "✓ Added"}.
     *
     * @param added {@code true} if the server is in the user's toolkit
     */
    public void setAdded(boolean added) {
        this.added = added;
        actionButton.pseudoClassStateChanged(ADDED_PSEUDO_CLASS, added);
        actionButton.setText(added ? "✓ Added" : "+ Add");
    }

    /**
     * Returns whether this card's MCP server is marked as added to the user's toolkit.
     *
     * @return {@code true} if added
     */
    public boolean isAdded() {
        return added;
    }

    /**
     * Returns the full immutable {@link McpData} backing this card.
     *
     * @return the server and tool metadata
     */
    public McpData getMcpData() {
        return mcpData;
    }

    /**
     * Returns the unique identifier of this card's MCP server.
     *
     * @return the MCP server ID
     */
    public String getMcpId() {
        return mcpData.mcpId();
    }

    /**
     * Returns the display name of this card's MCP server.
     *
     * @return the MCP server name
     */
    public String getName() {
        return mcpData.name();
    }

    /**
     * Returns the description text of this card's MCP server.
     *
     * @return the server description, never {@code null}
     */
    public String getDescription() {
        return mcpData.description();
    }

    /**
     * Returns the immutable list of full tool metadata provided by this card's MCP server.
     *
     * @return the tool metadata entries
     */
    public List<McpData.ToolData> getTools() {
        return mcpData.tools();
    }

    /**
     * Returns an unmodifiable list of all tool names provided by this card's MCP server.
     *
     * @return the tool names
     */
    public List<String> getToolNames() {
        return mcpData.tools().stream().map(McpData.ToolData::name).toList();
    }
}
