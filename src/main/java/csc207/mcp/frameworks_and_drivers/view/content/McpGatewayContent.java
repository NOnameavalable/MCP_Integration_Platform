package csc207.mcp.frameworks_and_drivers.view.content;

import csc207.mcp.interface_adapter.list_call_history.CallHistoryState;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;
import javafx.animation.PauseTransition;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

/**
 * Passive MCP Gateway page: shows the endpoint agents connect to, ready-to-copy client
 * configuration, usage statistics with a calls chart, and the user's recent tool calls.
 */
public final class McpGatewayContent extends ContentView {
    private static final String KEY_PLACEHOLDER = "<your-api-key>";
    private static final double PAGE_MAX_WIDTH = 860;
    /** Column widths of the call table: time, MCP, tool, key, latency, status. */
    private static final double[] COLUMN_PERCENTS = {16, 18, 27, 16, 11, 12};

    private final VBox signedOutPane = new VBox(14);
    private final ScrollPane signedInPane;
    private final TextField endpointField = new TextField();
    private final Button copyEndpoint = new Button("Copy");
    private final TextArea claudeCodeSnippet = snippetArea(1);
    private final TextArea jsonSnippet = snippetArea(9);
    private final Button copyClaudeCode = new Button("Copy");
    private final Button copyJson = new Button("Copy");
    private final Label toolsValue = new Label("—");
    private final Label toolsCaption = new Label("in your MCP kit");
    private final Label successValue = new Label("—");
    private final Label latencyValue = new Label("—");
    private final Label successCaption = new Label();
    private final Label latencyCaption = new Label();
    private final Label usageCount = new Label("—");
    private final Label usageCaption = new Label();
    private final UsageChart usageChart = new UsageChart();
    private final ToggleGroup rangeGroup = new ToggleGroup();
    private final ToggleButton hourlyToggle = new ToggleButton("Hourly");
    private final ToggleButton dailyToggle = new ToggleButton("Daily");
    private final Label historyCaption = new Label();
    private final Label historyMessage = new Label();
    private final GridPane callTable = new GridPane();
    private final VBox emptyHistory = new VBox(6);
    private final Button refresh = new Button("Refresh");
    private final Button login = new Button("Log in");
    private Runnable onRefresh;
    private Runnable onShown;
    private Consumer<Boolean> onRangeSelected;
    /** Set while the page changes the toggle selection itself, so no request is started. */
    private boolean syncingRange;

    /** Builds a standalone page; actions do nothing until callbacks are bound. */
    public McpGatewayContent() {
        getStyleClass().add("gateway-content");
        getStylesheets().add(Objects.requireNonNull(
                McpGatewayContent.class.getResource("/styles/gateway.css"),
                "Missing /styles/gateway.css").toExternalForm());

        buildSignedOutPane();
        VBox page = new VBox(18, header(), endpointCard(), statsRow(), usageCard(),
                connectCard(), historyCard());
        page.getStyleClass().add("gateway-page");
        page.setMaxWidth(PAGE_MAX_WIDTH);
        VBox wrapper = new VBox(page);
        wrapper.setAlignment(Pos.TOP_CENTER);
        signedInPane = new ScrollPane(wrapper);
        signedInPane.setFitToWidth(true);
        signedInPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        // No visible scrollbar; the page still scrolls with the wheel or trackpad.
        signedInPane.setVbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        signedInPane.getStyleClass().add("gateway-scroll");
        signedInPane.setId("gateway-signed-in");

        VBox root = new VBox(signedOutPane, signedInPane);
        VBox.setVgrow(signedInPane, Priority.ALWAYS);
        VBox.setVgrow(signedOutPane, Priority.ALWAYS);
        setFillingBodyContent(root);

        parentProperty().addListener((observable, before, parent) -> {
            if (parent != null && onShown != null) {
                onShown.run();
            }
        });
        setEndpoint(null);
        showHistory(CallHistoryState.initial());
        setLoggedIn(false);
    }

    // ====== Sections ======

    private void buildSignedOutPane() {
        Label title = new Label("MCP Gateway");
        title.getStyleClass().add("gateway-title");
        Label intro = new Label("Log in to see your gateway endpoint, connection setup, "
                + "and the tool calls your agents make.");
        intro.getStyleClass().add("gateway-muted");
        intro.setWrapText(true);
        intro.setMaxWidth(380);
        intro.setStyle("-fx-text-alignment: center;");
        login.getStyleClass().addAll("gateway-button", "gateway-primary");
        login.setId("gateway-login");
        signedOutPane.getChildren().addAll(title, intro, login);
        signedOutPane.setAlignment(Pos.CENTER);
        signedOutPane.setId("gateway-signed-out");
    }

    private Node header() {
        Label title = new Label("MCP Gateway");
        title.getStyleClass().add("gateway-title");
        Label subtitle = new Label("One endpoint for every MCP in your MCP kit. "
                + "Point any MCP client here with your API key.");
        subtitle.getStyleClass().add("gateway-muted");
        subtitle.setWrapText(true);
        VBox text = new VBox(4, title, subtitle);
        HBox.setHgrow(text, Priority.ALWAYS);
        refresh.getStyleClass().addAll("gateway-button", "gateway-secondary");
        refresh.setId("gateway-refresh");
        refresh.setOnAction(event -> {
            if (onRefresh != null) {
                onRefresh.run();
            }
        });
        HBox header = new HBox(16, text, refresh);
        header.setAlignment(Pos.CENTER_LEFT);
        return header;
    }

    private Node endpointCard() {
        endpointField.setEditable(false);
        endpointField.setFocusTraversable(false);
        endpointField.setId("gateway-endpoint");
        endpointField.getStyleClass().add("gateway-code-field");
        HBox.setHgrow(endpointField, Priority.ALWAYS);
        copyEndpoint.setId("gateway-copy-endpoint");
        wireCopy(copyEndpoint, endpointField::getText);
        HBox endpointRow = new HBox(10, endpointField, copyEndpoint);
        endpointRow.setAlignment(Pos.CENTER_LEFT);
        Label auth = new Label("Authenticate with the header  Authorization: Bearer "
                + KEY_PLACEHOLDER + ". Create keys on the Account page.");
        auth.getStyleClass().add("gateway-muted");
        auth.setWrapText(true);
        return card("Endpoint", null, endpointRow, auth);
    }

    private Node statsRow() {
        HBox row = new HBox(14,
                statTile("Tools available", toolsValue, toolsCaption),
                statTile("Success rate", successValue, successCaption),
                statTile("Avg latency", latencyValue, latencyCaption));
        toolsValue.setId("gateway-stat-tools");
        successValue.setId("gateway-stat-success");
        latencyValue.setId("gateway-stat-latency");
        return row;
    }

    private Node usageCard() {
        hourlyToggle.setToggleGroup(rangeGroup);
        dailyToggle.setToggleGroup(rangeGroup);
        hourlyToggle.setId("gateway-range-hourly");
        dailyToggle.setId("gateway-range-daily");
        hourlyToggle.setSelected(true);
        for (ToggleButton toggle : List.of(hourlyToggle, dailyToggle)) {
            toggle.getStyleClass().add("gateway-segment");
            toggle.setFocusTraversable(false);
        }
        rangeGroup.selectedToggleProperty().addListener((observable, before, selected) -> {
            if (selected == null) {
                // Clicking the selected segment again keeps it selected without reloading.
                selectRange(before == dailyToggle);
                return;
            }
            if (!syncingRange && onRangeSelected != null) {
                onRangeSelected.accept(selected == dailyToggle);
            }
        });
        HBox segmented = new HBox(hourlyToggle, dailyToggle);
        segmented.getStyleClass().add("gateway-segmented");

        usageCount.setId("gateway-usage-count");
        usageCount.getStyleClass().add("gateway-stat-value");
        usageCaption.setId("gateway-usage-caption");
        usageCaption.getStyleClass().add("gateway-muted");
        HBox summary = new HBox(8, usageCount, usageCaption);
        summary.setAlignment(Pos.BASELINE_LEFT);

        usageChart.setId("gateway-usage-chart");
        HBox legend = new HBox(16, legendItem("Succeeded", "gateway-chart-success"),
                legendItem("Failed", "gateway-chart-failed"));
        legend.setAlignment(Pos.CENTER);
        return card("Calls", segmented, summary, usageChart, legend);
    }

    private Node connectCard() {
        wireCopy(copyClaudeCode, claudeCodeSnippet::getText);
        wireCopy(copyJson, jsonSnippet::getText);
        claudeCodeSnippet.setId("gateway-snippet-claude-code");
        jsonSnippet.setId("gateway-snippet-json");
        Label note = new Label("Replace " + KEY_PLACEHOLDER
                + " with a key from the Account page. Every tool in your MCP kit "
                + "is exposed through this one server.");
        note.getStyleClass().add("gateway-muted");
        note.setWrapText(true);
        return card("Connect a client", null,
                snippet("Claude Code", claudeCodeSnippet, copyClaudeCode),
                snippet("Other clients (mcp.json)", jsonSnippet, copyJson),
                note);
    }

    private Node historyCard() {
        historyCaption.getStyleClass().add("gateway-muted");
        historyMessage.setId("gateway-history-message");
        historyMessage.getStyleClass().add("gateway-error");
        historyMessage.setWrapText(true);
        callTable.setId("gateway-call-table");
        callTable.getStyleClass().add("gateway-table");
        for (double percent : COLUMN_PERCENTS) {
            ColumnConstraints column = new ColumnConstraints();
            column.setPercentWidth(percent);
            callTable.getColumnConstraints().add(column);
        }
        Label emptyTitle = new Label("No calls yet");
        emptyTitle.getStyleClass().add("gateway-empty-title");
        Label emptyText = new Label("Connect a client with your API key and call a tool. "
                + "Each call shows up here with its latency and result.");
        emptyText.getStyleClass().add("gateway-muted");
        emptyText.setWrapText(true);
        emptyHistory.getChildren().addAll(emptyTitle, emptyText);
        emptyHistory.setId("gateway-history-empty");
        emptyHistory.getStyleClass().add("gateway-empty");
        return card("Recent calls", historyCaption, historyMessage, callTable, emptyHistory);
    }

    // ====== Public API ======

    /** Shows either the signed-in page or the log-in prompt. */
    public void setLoggedIn(boolean loggedIn) {
        signedInPane.setVisible(loggedIn);
        signedInPane.setManaged(loggedIn);
        signedOutPane.setVisible(!loggedIn);
        signedOutPane.setManaged(!loggedIn);
    }

    /** Shows the public MCP endpoint, or a hint when the desktop client has no gateway URL. */
    public void setEndpoint(String endpoint) {
        boolean endpointConfigured = endpoint != null && !endpoint.isBlank();
        String url = endpointConfigured ? endpoint : "https://<gateway-host>/mcp";
        endpointField.setText(endpointConfigured ? endpoint : "Gateway URL is not configured");
        copyEndpoint.setDisable(!endpointConfigured);
        claudeCodeSnippet.setText("claude mcp add --transport http mcp-relay " + url
                + " --header \"Authorization: Bearer " + KEY_PLACEHOLDER + "\"");
        jsonSnippet.setText("""
                {
                  "mcpServers": {
                    "mcp-relay": {
                      "type": "http",
                      "url": "%s",
                      "headers": { "Authorization": "Bearer %s" }
                    }
                  }
                }""".formatted(url, KEY_PLACEHOLDER));
    }

    /** Shows how many MCP servers and tools the gateway currently exposes to the user. */
    public void showMcpkitSummary(int mcpCount, int toolCount) {
        toolsValue.setText(Integer.toString(toolCount));
        toolsCaption.setText("from " + mcpCount + (mcpCount == 1 ? " MCP" : " MCPs")
                + " in your MCP kit");
    }

    /** Renders loading, statistics, the usage chart, and recent calls from {@code state}. */
    public void showHistory(CallHistoryState state) {
        Objects.requireNonNull(state);
        boolean loaded = state.loaded();
        boolean loading = state.loading();
        refresh.setDisable(loading);
        refresh.setText(loading ? "Refreshing…" : "Refresh");
        hourlyToggle.setDisable(loading);
        dailyToggle.setDisable(loading);
        if (!loading) {
            // While loading, the toggle keeps the user's choice; afterwards it matches the data,
            // which also moves it back when switching ranges failed.
            selectRange(state.daily());
        }
        successValue.setText(state.successRate());
        latencyValue.setText(state.averageLatency());
        successCaption.setText(state.statCaption());
        latencyCaption.setText(state.statCaption());
        usageCount.setText(state.callCount());
        usageCaption.setText(state.usageCaption());
        usageChart.setData(state.bars(), state.chartMax());
        historyCaption.setText(state.rows().isEmpty() ? "" : "Newest first");

        historyMessage.setText(state.errorMessage());
        historyMessage.setVisible(state.hasError());
        historyMessage.setManaged(state.hasError());

        renderRows(state.rows());
        boolean empty = loaded && state.rows().isEmpty();
        emptyHistory.setVisible(empty);
        emptyHistory.setManaged(empty);
    }

    /** Binds the refresh button. */
    public void setOnRefresh(Runnable callback) {
        onRefresh = callback;
    }

    /**
     * Runs {@code callback} when the user picks a usage range: {@code true} for daily (last 7
     * days), {@code false} for hourly (last 24 hours).
     */
    public void setOnRangeSelected(Consumer<Boolean> callback) {
        onRangeSelected = callback;
    }

    /** Runs {@code callback} each time the page is placed in the window. */
    public void setOnShown(Runnable callback) {
        onShown = callback;
    }

    /** Binds the log-in button shown to signed-out users. */
    public void setOnLogin(Runnable callback) {
        login.setDisable(callback == null);
        login.setOnAction(event -> {
            if (callback != null) {
                callback.run();
            }
        });
    }

    // ====== Rendering Helpers ======

    private void selectRange(boolean daily) {
        ToggleButton target = daily ? dailyToggle : hourlyToggle;
        if (rangeGroup.getSelectedToggle() == target) {
            return;
        }
        syncingRange = true;
        try {
            rangeGroup.selectToggle(target);
        } finally {
            syncingRange = false;
        }
    }

    private void renderRows(List<CallHistoryState.Row> rows) {
        callTable.getChildren().clear();
        boolean hasRows = !rows.isEmpty();
        callTable.setVisible(hasRows);
        callTable.setManaged(hasRows);
        if (!hasRows) {
            return;
        }
        String[] headings = {"TIME", "MCP", "TOOL", "KEY", "LATENCY", "STATUS"};
        for (int column = 0; column < headings.length; column++) {
            callTable.add(cell(headings[column], "gateway-table-heading"), column, 0);
        }
        for (int i = 0; i < rows.size(); i++) {
            CallHistoryState.Row row = rows.get(i);
            int line = i + 1;
            callTable.add(cell(row.time(), "gateway-cell-muted"), 0, line);
            callTable.add(cell(row.mcpName(), "gateway-cell"), 1, line);
            callTable.add(cell(row.toolName(), "gateway-cell-code"), 2, line);
            callTable.add(cell(row.keyPrefix(), "gateway-cell-code"), 3, line);
            callTable.add(cell(row.latency(), "gateway-cell"), 4, line);
            Label status = new Label(row.status());
            status.getStyleClass().addAll("gateway-pill",
                    row.success() ? "gateway-pill-ok" : "gateway-pill-bad");
            HBox statusCell = new HBox(status);
            statusCell.getStyleClass().add("gateway-table-cell");
            statusCell.setAlignment(Pos.CENTER_LEFT);
            statusCell.setMinWidth(0);
            callTable.add(statusCell, 5, line);
        }
    }

    private static Region cell(String text, String styleClass) {
        Label label = new Label(text);
        label.getStyleClass().add(styleClass);
        label.setMinWidth(0);
        HBox box = new HBox(label);
        box.getStyleClass().add("gateway-table-cell");
        box.setAlignment(Pos.CENTER_LEFT);
        box.setMinWidth(0);
        return box;
    }

    private static VBox card(String title, Node accessory, Node... content) {
        Label heading = new Label(title);
        heading.getStyleClass().add("gateway-card-title");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox top = accessory == null ? new HBox(heading) : new HBox(8, heading, spacer, accessory);
        top.setAlignment(Pos.CENTER_LEFT);
        VBox card = new VBox(12, top);
        card.getChildren().addAll(content);
        card.getStyleClass().add("gateway-card");
        return card;
    }

    private static VBox statTile(String title, Label value, Label caption) {
        Label heading = new Label(title.toUpperCase());
        heading.getStyleClass().add("gateway-stat-title");
        value.getStyleClass().add("gateway-stat-value");
        caption.getStyleClass().add("gateway-stat-caption");
        caption.setWrapText(true);
        VBox tile = new VBox(4, heading, value, caption);
        tile.getStyleClass().addAll("gateway-card", "gateway-stat");
        tile.setMinWidth(0);
        tile.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(tile, Priority.ALWAYS);
        return tile;
    }

    private static HBox legendItem(String text, String swatchClass) {
        Region swatch = new Region();
        swatch.getStyleClass().addAll("gateway-legend-swatch", swatchClass);
        Label label = new Label(text);
        label.getStyleClass().add("gateway-muted");
        HBox item = new HBox(6, swatch, label);
        item.setAlignment(Pos.CENTER_LEFT);
        return item;
    }

    private static VBox snippet(String title, TextArea area, Button copy) {
        Label label = new Label(title);
        label.getStyleClass().add("gateway-snippet-title");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox top = new HBox(8, label, spacer, copy);
        top.setAlignment(Pos.CENTER_LEFT);
        return new VBox(6, top, area);
    }

    private static TextArea snippetArea(int rows) {
        TextArea area = new TextArea();
        area.setEditable(false);
        area.setFocusTraversable(false);
        area.setWrapText(rows == 1);
        area.setPrefRowCount(rows == 1 ? 2 : rows);
        area.getStyleClass().add("gateway-snippet");
        return area;
    }

    private static void wireCopy(Button button, java.util.function.Supplier<String> text) {
        button.getStyleClass().addAll("gateway-button", "gateway-copy");
        PauseTransition reset = new PauseTransition(Duration.seconds(1.5));
        reset.setOnFinished(event -> button.setText("Copy"));
        button.setOnAction(event -> {
            ClipboardContent content = new ClipboardContent();
            content.putString(text.get());
            Clipboard.getSystemClipboard().setContent(content);
            button.setText("Copied");
            reset.playFromStart();
        });
    }
}
