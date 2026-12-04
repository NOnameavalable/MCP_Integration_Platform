package csc207.mcp.frameworks_and_drivers.view.mcpcard;

import csc207.mcp.use_case.mcp_data.McpData;
import java.util.List;
import java.util.Objects;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

/**
 * Abstract base detail card providing the shared three-part MCP detail layout (header, scrollable
 * description + tool list body, and footer) and template-method data rendering.
 *
 * <p>Subclasses supply role-specific trailing header and footer controls via
 * {@link #setHeaderTrailing(Node)} and {@link #setFooterAction(Node)}, and may override
 * {@link #resetActionState()} or {@link #formatToolCount(int)}.
 */
public abstract class McpDetailCard extends VBox implements McpDetailView {
    private McpData mcpData;
    private final HBox header;
    private final HBox footer;
    private final Label titleLabel;
    private final Label descriptionLabel;
    private final Label toolsHeadingLabel;
    private final VBox toolsContainer;
    private final ScrollPane scrollPane;
    private final Label countLabel;
    private Node headerTrailing;
    private Node footerAction;

    /**
     * Constructs the shared MCP detail card layout with stylesheets, header, scrollable body, and
     * footer.
     */
    protected McpDetailCard() {
        getStylesheets().addAll(
                Objects.requireNonNull(
                        McpDetailCard.class.getResource("/styles/mcp-card.css"),
                        "Missing /styles/mcp-card.css").toExternalForm(),
                Objects.requireNonNull(
                        McpDetailCard.class.getResource("/styles/mcp-cards-scroll.css"),
                        "Missing /styles/mcp-cards-scroll.css").toExternalForm());
        getStyleClass().add("mcp-detail-card");

        titleLabel = new Label();
        titleLabel.getStyleClass().add("expanded-mcp-title");

        Region headerSpacer = new Region();
        HBox.setHgrow(headerSpacer, Priority.ALWAYS);

        header = new HBox(12, titleLabel, headerSpacer);
        header.getStyleClass().add("expanded-mcp-header");
        header.setAlignment(Pos.CENTER_LEFT);

        Label descHeading = new Label("DESCRIPTION");
        descHeading.getStyleClass().add("expanded-mcp-section-label");

        descriptionLabel = new Label();
        descriptionLabel.getStyleClass().add("expanded-mcp-description");
        descriptionLabel.setWrapText(true);

        toolsHeadingLabel = new Label("TOOLS (0)");
        toolsHeadingLabel.getStyleClass().add("expanded-mcp-section-label");

        toolsContainer = new VBox(10);

        VBox bodyContent = new VBox(
                10, descHeading, descriptionLabel, toolsHeadingLabel, toolsContainer);
        bodyContent.getStyleClass().add("expanded-mcp-body");

        scrollPane = new ScrollPane(bodyContent);
        scrollPane.getStyleClass().add("mcp-cards-scroll-pane");
        scrollPane.setFitToWidth(true);
        scrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scrollPane.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        VBox.setVgrow(scrollPane, Priority.ALWAYS);

        countLabel = new Label("0 tools available");
        countLabel.getStyleClass().add("mcp-card-more-label");

        Region footerSpacer = new Region();
        HBox.setHgrow(footerSpacer, Priority.ALWAYS);

        footer = new HBox(12, countLabel, footerSpacer);
        footer.getStyleClass().add("expanded-mcp-footer");
        footer.setAlignment(Pos.CENTER_LEFT);

        getChildren().addAll(header, scrollPane, footer);
    }

    /**
     * Installs or replaces the optional trailing node displayed at the right edge of the header.
     *
     * @param trailing the trailing header node, or {@code null} to clear the slot
     */
    protected final void setHeaderTrailing(Node trailing) {
        if (headerTrailing != null) {
            header.getChildren().remove(headerTrailing);
        }
        headerTrailing = trailing;
        if (trailing != null) {
            header.getChildren().add(trailing);
        }
    }

    /**
     * Installs or replaces the optional action node displayed at the right edge of the footer.
     *
     * @param action the footer action node, or {@code null} to clear the slot
     */
    protected final void setFooterAction(Node action) {
        if (footerAction != null) {
            footer.getChildren().remove(footerAction);
        }
        footerAction = action;
        if (action != null) {
            footer.getChildren().add(action);
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public final Region getView() {
        return this;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public final void setMcpData(McpData data) {
        this.mcpData = Objects.requireNonNull(data);
        List<McpData.ToolData> tools = data.tools();

        titleLabel.setText(data.name());
        descriptionLabel.setText(data.description());
        toolsHeadingLabel.setText("TOOLS (" + tools.size() + ")");
        countLabel.setText(formatToolCount(tools.size()));

        toolsContainer.getChildren().clear();
        for (McpData.ToolData tool : tools) {
            toolsContainer.getChildren().add(buildToolRow(tool));
        }
        scrollPane.setVvalue(0);
        resetActionState();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public final McpData getMcpData() {
        return mcpData;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public final String getMcpId() {
        return mcpData == null ? "" : mcpData.mcpId();
    }

    /**
     * Hook invoked at the end of {@link #setMcpData(McpData)} so subclasses can reset transient
     * button or confirmation state when the displayed MCP changes.
     */
    protected void resetActionState() {
    }

    /**
     * Formats the footer tool count label.
     *
     * @param toolCount number of tools provided by the MCP server
     * @return the formatted footer count text
     */
    protected String formatToolCount(int toolCount) {
        return toolCount == 1 ? "1 tool available" : toolCount + " tools available";
    }

    /**
     * Builds a single tool detail row showing the tool name chip, optional parameter list, and
     * optional description.
     *
     * @param tool the tool metadata to render
     * @return the styled tool row container
     */
    private static VBox buildToolRow(McpData.ToolData tool) {
        VBox row = new VBox(6);
        row.getStyleClass().add("expanded-mcp-tool-row");

        Label chip = new Label(tool.name());
        chip.getStyleClass().add("mcp-tool-chip");
        chip.setMinWidth(USE_PREF_SIZE);

        List<String> parameterNames = tool.parameterNames();
        if (parameterNames.isEmpty()) {
            row.getChildren().add(chip);
        } else {
            Label paramsLabel = new Label("(" + String.join(", ", parameterNames) + ")");
            paramsLabel.getStyleClass().add("expanded-mcp-tool-params");
            paramsLabel.setWrapText(true);
            HBox titleRow = new HBox(8, chip, paramsLabel);
            titleRow.setAlignment(Pos.CENTER_LEFT);
            row.getChildren().add(titleRow);
        }

        if (!tool.description().isBlank()) {
            Label descLabel = new Label(tool.description());
            descLabel.getStyleClass().add("expanded-mcp-tool-desc");
            descLabel.setWrapText(true);
            row.getChildren().add(descLabel);
        }
        return row;
    }
}
