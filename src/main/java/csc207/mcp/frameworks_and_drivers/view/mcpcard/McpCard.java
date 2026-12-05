package csc207.mcp.frameworks_and_drivers.view.mcpcard;

import csc207.mcp.use_case.mcp_data.McpData;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.beans.property.DoubleProperty;
import javafx.beans.property.ReadOnlyDoubleProperty;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

/**
 * Abstract compact MCP server card displayed inside {@link McpCardsPane}.
 *
 * <p>Renders the shared three-row card skeleton—header with server title and optional trailing
 * slot, two-row greedy wrapping preview tool chips, and footer with remaining-tool summary and
 * optional action slot—while subclasses supply context-specific badges, buttons, and selection
 * behavior.
 */
public abstract class McpCard extends VBox {
    private static final double MIN_CARD_WIDTH = 250;
    private static final double DEFAULT_CARD_WIDTH = 280;
    private static final double CARD_HEIGHT = 185;
    private static final double CARD_SPACING = 12;
    private static final int DEFAULT_MAX_TOOL_ROWS = 2;
    private static final int MAX_CANDIDATE_CHIPS = 8;
    private static final double CHIP_HGAP = 8;
    private static final double CHIP_VGAP = 10;
    private static final Duration HOVER_DURATION = Duration.millis(150);
    private static final double HOVER_LIFT_Y = -2;

    private final McpData mcpData;
    private final int maxToolRows;
    private final StackPane headerTrailingSlot;
    private final StackPane footerActionSlot;
    private final Label moreLabel;
    private final DoubleProperty hoverProgress = new SimpleDoubleProperty(this, "hoverProgress", 0);

    /**
     * Constructs the shared compact MCP card layout backed by immutable {@link McpData} metadata
     * using the default two-row tool-chip limit.
     *
     * @param mcpData complete MCP server and tool metadata
     */
    protected McpCard(McpData mcpData) {
        this(mcpData, DEFAULT_MAX_TOOL_ROWS);
    }

    /**
     * Constructs the shared compact MCP card layout backed by immutable {@link McpData} metadata
     * with a custom maximum number of preview tool-chip rows.
     *
     * @param mcpData complete MCP server and tool metadata
     * @param maxToolRows maximum number of tool-chip rows shown before overflowing to
     *     {@code +N more}
     */
    protected McpCard(McpData mcpData, int maxToolRows) {
        this.mcpData = Objects.requireNonNull(mcpData, "mcpData");
        if (maxToolRows < 1) {
            throw new IllegalArgumentException("maxToolRows must be at least 1");
        }
        this.maxToolRows = maxToolRows;

        getStylesheets().add(Objects.requireNonNull(
                McpCard.class.getResource("/styles/mcp-card.css"),
                "Missing /styles/mcp-card.css").toExternalForm());
        getStyleClass().add("mcp-card");
        setSpacing(CARD_SPACING);
        setPrefSize(DEFAULT_CARD_WIDTH, CARD_HEIGHT);
        setMinSize(MIN_CARD_WIDTH, CARD_HEIGHT);
        setMaxSize(Double.MAX_VALUE, CARD_HEIGHT);

        headerTrailingSlot = new StackPane();
        headerTrailingSlot.setAlignment(Pos.CENTER_RIGHT);
        headerTrailingSlot.setManaged(false);
        headerTrailingSlot.setVisible(false);

        footerActionSlot = new StackPane();
        footerActionSlot.setAlignment(Pos.CENTER_RIGHT);
        footerActionSlot.setManaged(false);
        footerActionSlot.setVisible(false);

        moreLabel = new Label();
        moreLabel.getStyleClass().add("mcp-card-more-label");
        updateMoreLabel(0);

        HBox header = buildHeader();
        Pane toolList = buildToolList();
        HBox footer = buildFooter();
        getChildren().addAll(header, toolList, footer);

        configureHoverAnimation();
    }

    private HBox buildHeader() {
        Label titleLabel = new Label(mcpData.name());
        titleLabel.getStyleClass().add("mcp-card-title");
        titleLabel.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(titleLabel, Priority.ALWAYS);

        HBox header = new HBox(8, titleLabel, headerTrailingSlot);
        header.setAlignment(Pos.CENTER_LEFT);
        return header;
    }

    private HBox buildFooter() {
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox footer = new HBox(8, moreLabel, spacer, footerActionSlot);
        footer.setAlignment(Pos.CENTER_LEFT);
        return footer;
    }

    /**
     * Installs or clears the optional node displayed on the right side of the card header.
     *
     * @param node the trailing header control (such as a shortcut hint), or {@code null} to clear
     */
    protected final void setHeaderTrailing(Node node) {
        updateSlot(headerTrailingSlot, node);
    }

    /**
     * Installs or clears the optional control displayed on the right side of the card footer.
     *
     * @param node the trailing footer control (such as an action button), or {@code null} to clear
     */
    protected final void setFooterAction(Node node) {
        updateSlot(footerActionSlot, node);
    }

    private static void updateSlot(StackPane slot, Node node) {
        if (node == null) {
            slot.getChildren().clear();
            slot.setManaged(false);
            slot.setVisible(false);
        } else {
            slot.getChildren().setAll(node);
            slot.setMinWidth(USE_PREF_SIZE);
            slot.setManaged(true);
            slot.setVisible(true);
        }
    }

    /**
     * Returns a normalized {@code [0.0, 1.0]} hover progress property animated smoothly as the
     * pointer enters or leaves this card.
     *
     * @return read-only hover progress property
     */
    protected final ReadOnlyDoubleProperty hoverProgressProperty() {
        return hoverProgress;
    }

    private void configureHoverAnimation() {
        translateYProperty().bind(hoverProgress.multiply(HOVER_LIFT_Y));

        Timeline hoverTimeline = new Timeline(
                new KeyFrame(Duration.ZERO,
                        new KeyValue(hoverProgress, 0, Interpolator.EASE_BOTH)),
                new KeyFrame(HOVER_DURATION,
                        new KeyValue(hoverProgress, 1, Interpolator.EASE_BOTH)));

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
     * <p>Packs as many chips left to right as fit within {@code MAX_TOOL_ROWS}, hides any remaining
     * candidate chips cleanly, and synchronizes the footer {@code "+N more"} counter with the exact
     * number of hidden tools.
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

    /**
     * Updates the footer tool-count summary based on how many chips currently fit in the preview
     * area.
     *
     * @param shownCount number of tool chips currently visible on the card face
     */
    private void updateMoreLabel(int shownCount) {
        int toolCount = mcpData.tools().size();
        int remaining = Math.max(0, toolCount - shownCount);
        String countText = remaining > 0 ? "+" + remaining + " more"
                : toolCount + (toolCount == 1 ? " tool" : " tools");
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
                double chipWidth = Math.min(availWidth, snapSizeX(chip.prefWidth(-1)));
                double chipHeight = snapSizeY(chip.prefHeight(-1));

                if (curX > 0 && curX + chipWidth > availWidth) {
                    row++;
                    if (row >= maxToolRows) {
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
     * Returns the full immutable {@link McpData} backing this card.
     *
     * @return the server and tool metadata
     */
    public final McpData getMcpData() {
        return mcpData;
    }

    /**
     * Returns the unique identifier of this card's MCP server.
     *
     * @return the MCP server ID
     */
    public final String getMcpId() {
        return mcpData.mcpId();
    }
}
