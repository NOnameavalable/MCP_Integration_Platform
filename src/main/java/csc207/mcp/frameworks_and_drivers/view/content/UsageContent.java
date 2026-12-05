package csc207.mcp.frameworks_and_drivers.view.content;

import csc207.mcp.interface_adapter.list_call_history.CallHistoryState;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

/**
 * Passive Usage page: success rate and latency, a calls chart with an hourly or daily range, and
 * the user's recent tool calls through the MCP Gateway.
 */
public final class UsageContent extends ContentView {
    /** Column widths of the call table: time, MCP, tool, key, latency, status. */
    private static final double[] COLUMN_PERCENTS = {16, 18, 27, 16, 11, 12};

    private final Button login = new Button("Log in");
    private final VBox signedOutPane = DashboardLayout.signedOutPane("Usage",
            "Log in to see how often your agents call tools through the MCP Gateway, "
                    + "how fast the calls are, and which ones failed.", login, "usage-");
    private final ScrollPane signedInPane;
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
    private Runnable onRefresh;
    private Runnable onShown;
    private Consumer<Boolean> onRangeSelected;
    /** Set while the page changes the toggle selection itself, so no request is started. */
    private boolean syncingRange;

    /** Builds a standalone page; actions do nothing until callbacks are bound. */
    public UsageContent() {
        getStyleClass().add("gateway-content");
        DashboardLayout.addStylesheet(this);

        signedInPane = DashboardLayout.scrollingPage("usage-signed-in", header(), statsRow(),
                usageCard(), historyCard());
        VBox root = new VBox(signedOutPane, signedInPane);
        VBox.setVgrow(signedInPane, Priority.ALWAYS);
        VBox.setVgrow(signedOutPane, Priority.ALWAYS);
        setFillingBodyContent(root);

        parentProperty().addListener((observable, before, parent) -> {
            if (parent != null && onShown != null) {
                onShown.run();
            }
        });
        showHistory(CallHistoryState.initial());
        setLoggedIn(false);
    }

    // ====== Sections ======

    private Node header() {
        refresh.getStyleClass().addAll("gateway-button", "gateway-secondary");
        refresh.setId("usage-refresh");
        refresh.setOnAction(event -> {
            if (onRefresh != null) {
                onRefresh.run();
            }
        });
        return DashboardLayout.header("Usage",
                "Tool calls your agents made through the MCP Gateway.", refresh);
    }

    private Node statsRow() {
        successValue.setId("usage-stat-success");
        latencyValue.setId("usage-stat-latency");
        return new HBox(14,
                DashboardLayout.statTile("Success rate", successValue, successCaption),
                DashboardLayout.statTile("Avg latency", latencyValue, latencyCaption));
    }

    private Node usageCard() {
        hourlyToggle.setToggleGroup(rangeGroup);
        dailyToggle.setToggleGroup(rangeGroup);
        hourlyToggle.setId("usage-range-hourly");
        dailyToggle.setId("usage-range-daily");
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

        usageCount.setId("usage-count");
        usageCount.getStyleClass().add("gateway-stat-value");
        usageCaption.setId("usage-caption");
        usageCaption.getStyleClass().add("gateway-muted");
        HBox summary = new HBox(8, usageCount, usageCaption);
        summary.setAlignment(Pos.BASELINE_LEFT);

        usageChart.setId("usage-chart");
        HBox legend = new HBox(16, legendItem("Succeeded", "gateway-chart-success"),
                legendItem("Failed", "gateway-chart-failed"));
        legend.setAlignment(Pos.CENTER);
        return DashboardLayout.card("Calls", segmented, summary, usageChart, legend);
    }

    private Node historyCard() {
        historyCaption.getStyleClass().add("gateway-muted");
        historyMessage.setId("usage-history-message");
        historyMessage.getStyleClass().add("gateway-error");
        historyMessage.setWrapText(true);
        callTable.setId("usage-call-table");
        callTable.getStyleClass().add("gateway-table");
        for (double percent : COLUMN_PERCENTS) {
            ColumnConstraints column = new ColumnConstraints();
            column.setPercentWidth(percent);
            callTable.getColumnConstraints().add(column);
        }
        Label emptyTitle = new Label("No calls yet");
        emptyTitle.getStyleClass().add("gateway-empty-title");
        Label emptyText = new Label("Connect a client on the MCP Gateway page and call a tool. "
                + "Each call shows up here with its latency and result.");
        emptyText.getStyleClass().add("gateway-muted");
        emptyText.setWrapText(true);
        emptyHistory.getChildren().addAll(emptyTitle, emptyText);
        emptyHistory.setId("usage-history-empty");
        emptyHistory.getStyleClass().add("gateway-empty");
        return DashboardLayout.card("Recent calls", historyCaption, historyMessage, callTable,
                emptyHistory);
    }

    // ====== Public API ======

    /** Shows either the signed-in page or the log-in prompt. */
    public void setLoggedIn(boolean loggedIn) {
        DashboardLayout.showSignedIn(signedInPane, signedOutPane, loggedIn);
    }

    /** Renders statistics, the usage chart, and recent calls from {@code state}. */
    public void showHistory(CallHistoryState state) {
        Objects.requireNonNull(state);
        boolean loaded = state.loaded();
        // The toggle matches the data shown, which also moves it back when a range switch failed.
        selectRange(state.daily());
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

    /**
     * Disables Refresh and the range toggle while a request is running, so only one runs at a
     * time, and enables them again once it has finished.
     */
    public void setRefreshing(boolean refreshing) {
        refresh.setDisable(refreshing);
        refresh.setText(refreshing ? "Refreshing…" : "Refresh");
        hourlyToggle.setDisable(refreshing);
        dailyToggle.setDisable(refreshing);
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

    private static HBox legendItem(String text, String swatchClass) {
        Region swatch = new Region();
        swatch.getStyleClass().addAll("gateway-legend-swatch", swatchClass);
        Label label = new Label(text);
        label.getStyleClass().add("gateway-muted");
        HBox item = new HBox(6, swatch, label);
        item.setAlignment(Pos.CENTER_LEFT);
        return item;
    }
}
