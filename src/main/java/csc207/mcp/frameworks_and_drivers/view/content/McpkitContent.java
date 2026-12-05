package csc207.mcp.frameworks_and_drivers.view.content;

import csc207.mcp.frameworks_and_drivers.view.component.DashboardStyles;
import csc207.mcp.frameworks_and_drivers.view.component.PageHeader;
import csc207.mcp.frameworks_and_drivers.view.component.SignedOutPane;
import csc207.mcp.frameworks_and_drivers.view.mcpcard.McpCardsPane;
import csc207.mcp.frameworks_and_drivers.view.mcpcard.McpDetailView;
import csc207.mcp.frameworks_and_drivers.view.mcpcard.McpkitDetailCard;
import csc207.mcp.frameworks_and_drivers.view.mcpcard.McpkitMcpCard;
import csc207.mcp.frameworks_and_drivers.view.mcpcard.McpkitRemovable;
import csc207.mcp.frameworks_and_drivers.view.mcpcard.VerticalCardContainer;
import csc207.mcp.frameworks_and_drivers.view.status.StatusPane;
import csc207.mcp.use_case.mcp_data.McpData;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

/**
 * Passive MCP kit management page displaying the user's saved MCP servers in a scrollable vertical
 * card list alongside a detail panel supporting two-step removal.
 */
public final class McpkitContent extends ContentView {
    // ====== Layout Constants ======
    private static final double DETAIL_BOTTOM_GAP = 20;
    private static final double LIST_MIN_WIDTH = 240;
    private static final double LIST_MAX_WIDTH = 340;
    private static final double LIST_WIDTH_FRACTION = 0.28;
    private static final String KIT_ICON = "wrench";

    // ====== State & View References ======
    private final StackPane rootPane;
    private final VBox loggedInPane;
    private final StackPane loggedInBodyPane;
    private final Region splitPane;
    private final SignedOutPane signedOutPane = new SignedOutPane("/icons/lucide/lock.png",
            "Log in to see your MCP kit",
            "Your MCP kit lists the MCP servers and tools your API keys can reach.", "mcpkit-");
    private final StatusPane bodyStatus;
    private McpCardsPane cardsPane;
    private McpDetailView detailView;
    private McpkitRemovable removableDetail;
    private Runnable onBrowseMarket;
    private List<McpkitMcpCard> currentCards = List.of();
    private String selectedMcpId;
    private boolean loggedIn;

    // ====== Constructors ======

    /** Constructs the standalone MCP kit layout without business dependencies. */
    public McpkitContent() {
        this(null);
    }

    /**
     * Constructs the MCP kit layout with an optional callback invoked when the user confirms
     * removing an MCP server.
     *
     * @param onRemoveMcp optional callback receiving the removed {@link McpData}
     */
    public McpkitContent(Consumer<McpData> onRemoveMcp) {
        getStyleClass().add("mcpkit-content");
        DashboardStyles.addTo(this);
        getStylesheets().add(Objects.requireNonNull(
                McpkitContent.class.getResource("/styles/mcpkit.css"),
                "Missing /styles/mcpkit.css").toExternalForm());

        // ====== 1. Build Body Panes ======
        this.splitPane = createSplitPane(onRemoveMcp);
        this.bodyStatus = new StatusPane();

        // ====== 2. Assemble Signed-In & Root Containers ======
        this.loggedInBodyPane = new StackPane();
        this.loggedInBodyPane.setMinSize(0, 0);
        VBox.setVgrow(this.loggedInBodyPane, Priority.ALWAYS);

        this.loggedInPane = new VBox(createPageHeader(), this.loggedInBodyPane);
        this.loggedInPane.getStyleClass().add("mcpkit-root");
        this.loggedInPane.setMinSize(0, 0);

        this.rootPane = new StackPane();
        this.rootPane.setMinSize(0, 0);
        setFillingBodyContent(this.rootPane);

        // ====== 3. Initial State ======
        showEmpty();
        setLoggedIn(false);
    }

    // ====== Page Header ======

    private PageHeader createPageHeader() {
        Button browseMarketButton = new Button("Browse marketplace");
        browseMarketButton.setId("mcpkit-browse-market");
        browseMarketButton.getStyleClass().addAll("btn", "btn-primary");
        browseMarketButton.setOnAction(event -> {
            if (onBrowseMarket != null) {
                onBrowseMarket.run();
            }
        });
        return new PageHeader("MCP kit",
                "Servers whose tools your agents can call through the MCP Gateway.",
                browseMarketButton);
    }

    // ====== Populated MCP kit Pane ======

    private Region createSplitPane(Consumer<McpData> onRemoveMcp) {
        Label connectedServersLabel = new Label("CONNECTED SERVERS");
        connectedServersLabel.getStyleClass().add("mcpkit-section-label");
        HBox serverColumnHeader = new HBox(connectedServersLabel);
        serverColumnHeader.setAlignment(Pos.CENTER_LEFT);

        cardsPane = new McpCardsPane(new VerticalCardContainer());
        VBox.setVgrow(cardsPane, Priority.ALWAYS);

        VBox serverColumn = new VBox(serverColumnHeader, cardsPane);
        serverColumn.getStyleClass().add("mcpkit-server-column");
        serverColumn.setMinSize(LIST_MIN_WIDTH, 0);
        serverColumn.setMaxWidth(LIST_MAX_WIDTH);

        McpkitDetailCard detailCard = new McpkitDetailCard(onRemoveMcp);
        detailView = detailCard;
        removableDetail = detailCard;
        Region detailRegion = detailView.getView();
        // The detail panel takes whatever the list leaves. Without a fixed preferred width, its
        // preferred width follows the selected server's longest unwrapped line, so a long
        // description made the HBox shrink the list and push the panel past the window edge.
        detailRegion.setMinWidth(0);
        detailRegion.setPrefWidth(0);
        HBox.setHgrow(detailRegion, Priority.ALWAYS);
        HBox.setMargin(detailRegion, new Insets(0, 0, DETAIL_BOTTOM_GAP, 0));

        HBox split = new HBox(serverColumn, detailRegion);
        split.getStyleClass().add("mcpkit-split");
        split.setMinSize(0, 0);
        serverColumn.prefWidthProperty().bind(
                split.widthProperty().multiply(LIST_WIDTH_FRACTION));
        return split;
    }

    // ====== Public API & Auth Listener ======

    /**
     * Registers or replaces the callback invoked when the user confirms removing an MCP server
     * from their MCP kit.
     *
     * @param onRemoveMcp optional callback receiving the removed {@link McpData}
     */
    public void setOnRemoveMcp(Consumer<McpData> onRemoveMcp) {
        removableDetail.setOnRemoveAction(onRemoveMcp);
    }

    /**
     * Supplies navigation to the login page from the signed-out MCP kit prompt.
     *
     * @param onLogin navigation callback, or {@code null} to disable navigation
     */
    public void setOnLogin(Runnable onLogin) {
        signedOutPane.setOnLogin(onLogin);
    }

    /**
     * Supplies navigation to the Home marketplace page from the MCP kit header button.
     *
     * @param onBrowseMarket navigation callback, or {@code null} to disable navigation
     */
    public void setOnBrowseMarket(Runnable onBrowseMarket) {
        this.onBrowseMarket = onBrowseMarket;
    }

    /**
     * Updates authentication state for the MCP kit page without observing the application session.
     *
     * @param loggedIn {@code true} if a user is currently authenticated
     */
    public void setLoggedIn(boolean loggedIn) {
        this.loggedIn = loggedIn;
        if (!this.loggedIn) {
            removableDetail.resetConfirmState();
        }
        updateVisibleBody();
    }

    /**
     * Returns whether the MCP kit view currently considers a user authenticated.
     *
     * @return {@code true} if signed in, {@code false} otherwise
     */
    public boolean isLoggedIn() {
        return loggedIn;
    }

    /**
     * Supplies the action behind the Retry button shown when the MCP kit fails to load.
     *
     * @param onRetry retry action, or {@code null} to hide the Retry button
     */
    public void setOnRetry(Runnable onRetry) {
        bodyStatus.setOnRetry(onRetry);
    }

    /** Clears the displayed cards and shows that the MCP kit is loading. */
    public void showLoading() {
        clearCards();
        bodyStatus.showLoading(KIT_ICON, "Loading your MCP kit");
        updateVisibleBody();
    }

    /** Clears all displayed MCP kit cards and renders the empty-MCP kit state. */
    public void showEmpty() {
        clearCards();
        bodyStatus.showEmpty(KIT_ICON, "Your MCP kit is empty",
                "Add MCP servers from the marketplace so your API key can expose their tools to"
                        + " Claude Desktop or other MCP clients.");
        updateVisibleBody();
    }

    /**
     * Clears the displayed cards and shows the load failure with a Retry button.
     *
     * @param message human-readable failure description
     */
    public void showError(String message) {
        Objects.requireNonNull(message);
        clearCards();
        bodyStatus.showError("Couldn't load your MCP kit", message);
        updateVisibleBody();
    }

    /**
     * Displays the supplied MCP kit MCP entries as selectable cards and refreshes the detail pane.
     *
     * @param mcps MCP kit entries to display
     */
    public void showMcps(List<McpData> mcps) {
        List<McpData> items = mcps == null ? List.of() : mcps;
        if (items.isEmpty()) {
            showEmpty();
            return;
        }

        List<McpkitMcpCard> cardNodes = items.stream()
                .map(mcp -> new McpkitMcpCard(mcp, this::selectCard))
                .toList();
        currentCards = cardNodes;
        cardsPane.setCards(cardNodes);

        McpkitMcpCard target = findCardById(cardNodes, selectedMcpId);
        selectCard(target != null ? target : cardNodes.getFirst());
        updateVisibleBody();
    }

    // ====== State Sync & Selection ======

    private void updateVisibleBody() {
        if (!loggedIn) {
            setSingleChild(rootPane, signedOutPane);
            return;
        }
        setSingleChild(rootPane, loggedInPane);
        setSingleChild(loggedInBodyPane, currentCards.isEmpty() ? bodyStatus : splitPane);
    }

    private void clearCards() {
        currentCards = List.of();
        selectedMcpId = null;
        cardsPane.setCards(List.of());
        removableDetail.resetConfirmState();
        detailView.getView().setVisible(false);
    }

    private static void setSingleChild(StackPane container, Region child) {
        if (container.getChildren().size() != 1 || container.getChildren().getFirst() != child) {
            container.getChildren().setAll(child);
        }
    }

    private void selectCard(McpkitMcpCard selected) {
        Objects.requireNonNull(selected);
        selectedMcpId = selected.getMcpId();
        for (McpkitMcpCard card : currentCards) {
            card.setSelected(card == selected);
        }
        detailView.show(selected);
    }

    private static McpkitMcpCard findCardById(List<McpkitMcpCard> cards, String mcpId) {
        if (mcpId == null) {
            return null;
        }
        for (McpkitMcpCard card : cards) {
            if (mcpId.equals(card.getMcpId())) {
                return card;
            }
        }
        return null;
    }
}
