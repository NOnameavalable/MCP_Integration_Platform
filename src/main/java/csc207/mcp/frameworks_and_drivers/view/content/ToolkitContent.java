package csc207.mcp.frameworks_and_drivers.view.content;

import csc207.mcp.frameworks_and_drivers.view.mcpcard.McpCardsPane;
import csc207.mcp.frameworks_and_drivers.view.mcpcard.McpDetailView;
import csc207.mcp.frameworks_and_drivers.view.mcpcard.ToolkitDetailCard;
import csc207.mcp.frameworks_and_drivers.view.mcpcard.ToolkitMcpCard;
import csc207.mcp.frameworks_and_drivers.view.mcpcard.ToolkitRemovable;
import csc207.mcp.frameworks_and_drivers.view.mcpcard.VerticalCardContainer;
import csc207.mcp.interface_adapter.account.AuthStateListener;
import csc207.mcp.interface_adapter.mcpkit.McpkitState;
import csc207.mcp.interface_adapter.mcpkit.McpkitViewModel;
import csc207.mcp.use_case.mcp_data.McpData;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;
import javafx.beans.property.ReadOnlyDoubleProperty;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.geometry.Insets;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;

/**
 * Toolkit management page displaying the user's saved MCP servers in a scrollable vertical card
 * list alongside a detail panel supporting two-step removal.
 */
public final class ToolkitContent extends ContentView implements AuthStateListener {
    private static final double TOP_OVERLAY_HEIGHT = 64;
    private static final double DETAIL_TOP_GAP = 12;
    private static final double DETAIL_BOTTOM_GAP = 20;
    private static final double LIST_MIN_WIDTH = 240;
    private static final double LIST_MAX_WIDTH = 340;
    private static final double LIST_WIDTH_FRACTION = 0.28;

    private final McpkitViewModel mcpkitViewModel;
    private final McpCardsPane cardsPane;
    private final McpDetailView detailView;
    private final ToolkitRemovable removableDetail;
    private List<ToolkitMcpCard> currentCards = List.of();
    private String selectedMcpId;
    private boolean loggedIn;

    /**
     * Constructs a standalone Toolkit view backed by an empty local {@link McpkitViewModel}.
     */
    public ToolkitContent() {
        this(new McpkitViewModel(), null);
    }

    /**
     * Constructs the Toolkit view bound to the shared {@link McpkitViewModel}.
     *
     * @param mcpkitViewModel observable toolkit state
     */
    public ToolkitContent(McpkitViewModel mcpkitViewModel) {
        this(mcpkitViewModel, null);
    }

    /**
     * Constructs the Toolkit view bound to {@link McpkitViewModel} with an optional callback
     * invoked when the user confirms removing an MCP server.
     *
     * @param mcpkitViewModel observable toolkit state
     * @param onRemoveMcp optional callback receiving the removed {@link McpData}
     */
    public ToolkitContent(McpkitViewModel mcpkitViewModel, Consumer<McpData> onRemoveMcp) {
        this.mcpkitViewModel = Objects.requireNonNull(mcpkitViewModel);

        getStyleClass().add("toolkit-content");
        getStylesheets().add(Objects.requireNonNull(
                ToolkitContent.class.getResource("/styles/toolkit.css"),
                "Missing /styles/toolkit.css").toExternalForm());

        // TODO: Bind to the real top overlay's height property once the Toolkit header overlay is
        // added.
        ReadOnlyDoubleProperty topOverlayHeight = new SimpleDoubleProperty(TOP_OVERLAY_HEIGHT);
        cardsPane = new McpCardsPane(
                new VerticalCardContainer(), topOverlayHeight, topOverlayHeight);
        cardsPane.setMinWidth(LIST_MIN_WIDTH);
        cardsPane.setMaxWidth(LIST_MAX_WIDTH);

        ToolkitDetailCard detailCard = new ToolkitDetailCard(onRemoveMcp);
        this.detailView = detailCard;
        this.removableDetail = detailCard;
        Region detailRegion = detailView.getView();
        HBox.setHgrow(detailRegion, Priority.ALWAYS);
        HBox.setMargin(detailRegion,
                new Insets(TOP_OVERLAY_HEIGHT + DETAIL_TOP_GAP, 0, DETAIL_BOTTOM_GAP, 0));

        HBox splitPane = new HBox(cardsPane, detailRegion);
        splitPane.getStyleClass().add("toolkit-split");
        splitPane.setMinSize(0, 0);
        cardsPane.prefWidthProperty().bind(splitPane.widthProperty().multiply(LIST_WIDTH_FRACTION));
        setFillingBodyContent(splitPane);

        this.mcpkitViewModel.stateProperty().addListener(
                (observable, oldState, state) -> onMcpkitStateChanged(state));
        onMcpkitStateChanged(this.mcpkitViewModel.getState());
    }

    /**
     * Registers or replaces the callback invoked when the user confirms removing an MCP server
     * from their toolkit.
     *
     * @param onRemoveMcp optional callback receiving the removed {@link McpData}
     */
    public void setOnRemoveMcp(Consumer<McpData> onRemoveMcp) {
        removableDetail.setOnRemoveAction(onRemoveMcp);
    }

    /**
     * Updates authentication state for the Toolkit page.
     *
     * @param loggedIn {@code true} if a user is currently authenticated
     */
    @Override
    public void onAuthStateChanged(boolean loggedIn) {
        this.loggedIn = loggedIn;
        // TODO: Render a dedicated sign-in prompt when !this.loggedIn.
        if (!this.loggedIn) {
            removableDetail.resetConfirmState();
        }
    }

    /**
     * Returns whether the Toolkit view currently considers a user authenticated.
     *
     * @return {@code true} if signed in, {@code false} otherwise
     */
    public boolean isLoggedIn() {
        return loggedIn;
    }

    private void onMcpkitStateChanged(McpkitState state) {
        List<McpData> mcps = state == null ? List.of() : state.getMcpkitList();
        if (mcps.isEmpty()) {
            currentCards = List.of();
            selectedMcpId = null;
            cardsPane.setCards(List.of());
            removableDetail.resetConfirmState();
            detailView.getView().setVisible(false);
            // TODO: Render empty-toolkit state.
            return;
        }

        List<ToolkitMcpCard> cardNodes = mcps.stream()
                .map(mcp -> new ToolkitMcpCard(mcp, this::selectCard))
                .toList();
        currentCards = cardNodes;
        cardsPane.setCards(cardNodes);

        ToolkitMcpCard target = findCardById(cardNodes, selectedMcpId);
        selectCard(target != null ? target : cardNodes.getFirst());
    }

    private void selectCard(ToolkitMcpCard selected) {
        Objects.requireNonNull(selected);
        selectedMcpId = selected.getMcpId();
        for (ToolkitMcpCard card : currentCards) {
            card.setSelected(card == selected);
        }
        detailView.show(selected);
    }

    private static ToolkitMcpCard findCardById(List<ToolkitMcpCard> cards, String mcpId) {
        if (mcpId == null) {
            return null;
        }
        for (ToolkitMcpCard card : cards) {
            if (mcpId.equals(card.getMcpId())) {
                return card;
            }
        }
        return null;
    }
}
