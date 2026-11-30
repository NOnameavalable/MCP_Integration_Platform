package csc207.mcp.frameworks_and_drivers.view.mcpcard;

import java.util.List;
import java.util.Objects;
import javafx.css.PseudoClass;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

/**
 * Compact 3:2 (300 x 200 px) MCP server card displayed inside {@link McpCardsPane}.
 *
 * <p>Shows the server name, up to three preview tool chips, a remaining-tool count indicator, and
 * an add/added toggle button.
 */
public final class McpCard extends VBox {
    private static final double CARD_WIDTH = 300;
    private static final double CARD_HEIGHT = 200;
    private static final int MAX_VISIBLE_TOOLS = 3;
    private static final PseudoClass ADDED_PSEUDO_CLASS = PseudoClass.getPseudoClass("added");

    // TODO: Store the finalized MCP server data model object (with mcpId, description, and full tool details)
    //       so ExpandedMcpCardOverlay can read complete server metadata from this card.
    private final String mcpId;
    private final String name;
    private final String description;
    private final List<String> toolNames;

    private final Button actionButton;
    private boolean added;

    /**
     * Constructs a compact MCP card with immutable server metadata.
     *
     * @param mcpId unique identifier of the MCP server
     * @param name display name of the MCP server
     * @param description server description (treated as empty if {@code null})
     * @param toolNames tool names exposed by the server (treated as empty if {@code null})
     */
    public McpCard(String mcpId, String name, String description, List<String> toolNames) {
        this.mcpId = Objects.requireNonNull(mcpId);
        this.name = Objects.requireNonNull(name);
        this.description = description == null ? "" : description;
        this.toolNames = toolNames == null ? List.of() : List.copyOf(toolNames);

        getStylesheets().add(Objects.requireNonNull(
                McpCard.class.getResource("/styles/mcp-card.css"),
                "Missing /styles/mcp-card.css").toExternalForm());
        getStyleClass().add("mcp-card");
        setPrefSize(CARD_WIDTH, CARD_HEIGHT);
        setMinSize(CARD_WIDTH, CARD_HEIGHT);
        setMaxSize(CARD_WIDTH, CARD_HEIGHT);

        HBox header = buildHeader();
        VBox toolList = buildToolList();
        actionButton = new Button();
        actionButton.getStyleClass().add("mcp-add-button");
        // TODO: Wire actionButton click to AddToToolkit / RemoveFromMcpkit controller callback.
        setAdded(false);

        HBox footer = buildFooter();
        getChildren().addAll(header, toolList, footer);
    }

    private HBox buildHeader() {
        Label titleLabel = new Label(name);
        titleLabel.getStyleClass().add("mcp-card-title");
        titleLabel.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(titleLabel, Priority.ALWAYS);

        Label spaceHint = new Label("Space");
        spaceHint.getStyleClass().add("mcp-card-space-hint");
        spaceHint.setMinWidth(USE_PREF_SIZE);
        // TODO: Show spaceHint smoothly on card hover when preview interaction is wired.

        HBox header = new HBox(8, titleLabel, spaceHint);
        header.setAlignment(Pos.CENTER_LEFT);
        return header;
    }

    private VBox buildToolList() {
        VBox list = new VBox(6);
        list.setAlignment(Pos.TOP_LEFT);
        VBox.setVgrow(list, Priority.ALWAYS);

        int visibleCount = Math.min(toolNames.size(), MAX_VISIBLE_TOOLS);
        for (int i = 0; i < visibleCount; i++) {
            Label chip = new Label(toolNames.get(i));
            chip.getStyleClass().add("mcp-tool-chip");
            chip.setMaxWidth(Double.MAX_VALUE);
            list.getChildren().add(chip);
        }
        return list;
    }

    private HBox buildFooter() {
        int remaining = Math.max(0, toolNames.size() - MAX_VISIBLE_TOOLS);
        String countText = remaining > 0 ? "+" + remaining + " more" : toolNames.size() + " tools";
        Label moreLabel = new Label(countText);
        moreLabel.getStyleClass().add("mcp-card-more-label");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox footer = new HBox(8, moreLabel, spacer, actionButton);
        footer.setAlignment(Pos.CENTER_LEFT);
        return footer;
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
     * Returns the unique identifier of this card's MCP server.
     *
     * @return the MCP server ID
     */
    public String getMcpId() {
        return mcpId;
    }

    /**
     * Returns the display name of this card's MCP server.
     *
     * @return the MCP server name
     */
    public String getName() {
        return name;
    }

    /**
     * Returns the description text of this card's MCP server.
     *
     * @return the server description, never {@code null}
     */
    public String getDescription() {
        return description;
    }

    /**
     * Returns an unmodifiable list of all tool names provided by this card's MCP server.
     *
     * @return the tool names
     */
    public List<String> getToolNames() {
        return toolNames;
    }
}
