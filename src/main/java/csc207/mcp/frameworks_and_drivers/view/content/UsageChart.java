package csc207.mcp.frameworks_and_drivers.view.content;

import csc207.mcp.interface_adapter.list_call_history.CallHistoryState;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import javafx.scene.control.Label;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.Region;
import javafx.util.Duration;

/**
 * Grayscale stacked bar chart of gateway calls: succeeded calls at the bottom of each bar, failed
 * calls on top, with three horizontal grid lines (0, half, max) labeled on the left.
 */
final class UsageChart extends Region {
    private static final double AXIS_WIDTH = 34;
    private static final double TOP_PADDING = 8;
    private static final double LABEL_AREA = 24;
    private static final double MAX_BAR_WIDTH = 26;
    private static final double BAR_FILL = 0.62;
    private static final double PREF_HEIGHT = 190;

    private final List<Region> gridLines = new ArrayList<>();
    private final List<Label> axisLabels = new ArrayList<>();
    private final List<Column> columns = new ArrayList<>();
    private int max = CallHistoryState.MIN_CHART_MAX;

    UsageChart() {
        getStyleClass().add("gateway-chart");
        for (int i = 0; i < 3; i++) {
            Region line = new Region();
            line.getStyleClass().add("gateway-chart-grid");
            Label label = new Label();
            label.getStyleClass().add("gateway-chart-axis");
            gridLines.add(line);
            axisLabels.add(label);
            getChildren().addAll(line, label);
        }
        setMinHeight(PREF_HEIGHT);
        setPrefHeight(PREF_HEIGHT);
        setMaxHeight(PREF_HEIGHT);
    }

    /** Replaces the bars and the axis maximum. */
    void setData(List<CallHistoryState.Bar> bars, int chartMax) {
        Objects.requireNonNull(bars);
        max = Math.max(chartMax, 1);
        axisLabels.get(0).setText(Integer.toString(max));
        axisLabels.get(1).setText(Integer.toString(max / 2));
        axisLabels.get(2).setText("0");
        for (Column column : columns) {
            getChildren().removeAll(column.hover, column.success, column.failed, column.label);
        }
        columns.clear();
        for (CallHistoryState.Bar bar : bars) {
            Column column = new Column(bar);
            columns.add(column);
            getChildren().addAll(column.success, column.failed, column.label, column.hover);
        }
        requestLayout();
    }

    /** Returns how many bars are shown, for tests. */
    int barCount() {
        return columns.size();
    }

    @Override
    protected void layoutChildren() {
        double width = getWidth();
        double plotTop = TOP_PADDING;
        double plotHeight = Math.max(getHeight() - TOP_PADDING - LABEL_AREA, 1);
        double plotBottom = plotTop + plotHeight;
        double plotWidth = Math.max(width - AXIS_WIDTH, 1);

        for (int i = 0; i < 3; i++) {
            double y = snapPositionY(plotTop + plotHeight * i / 2.0);
            gridLines.get(i).resizeRelocate(AXIS_WIDTH, y, plotWidth, 1);
            Label label = axisLabels.get(i);
            double labelWidth = AXIS_WIDTH - 8;
            double labelHeight = label.prefHeight(-1);
            label.resizeRelocate(0, y - labelHeight / 2, labelWidth, labelHeight);
        }

        if (columns.isEmpty()) {
            return;
        }
        double slot = plotWidth / columns.size();
        double barWidth = Math.min(slot * BAR_FILL, MAX_BAR_WIDTH);
        for (int i = 0; i < columns.size(); i++) {
            Column column = columns.get(i);
            double slotX = AXIS_WIDTH + slot * i;
            double barX = snapPositionX(slotX + (slot - barWidth) / 2);
            double successHeight = plotHeight * column.bar.success() / max;
            double failedHeight = plotHeight * column.bar.failed() / max;
            column.success.resizeRelocate(barX, plotBottom - successHeight,
                    barWidth, successHeight);
            column.failed.resizeRelocate(barX, plotBottom - successHeight - failedHeight,
                    barWidth, failedHeight);
            column.hover.resizeRelocate(slotX, plotTop, slot, plotHeight);

            double labelWidth = column.label.prefWidth(-1);
            column.label.resizeRelocate(slotX + (slot - labelWidth) / 2, plotBottom + 6,
                    labelWidth, column.label.prefHeight(-1));
        }
    }

    /** The nodes drawn for one bar. */
    private static final class Column {
        final CallHistoryState.Bar bar;
        final Region success = new Region();
        final Region failed = new Region();
        final Region hover = new Region();
        final Label label;

        Column(CallHistoryState.Bar bar) {
            this.bar = bar;
            boolean onlySuccess = bar.failed() == 0;
            success.getStyleClass().addAll("gateway-chart-success",
                    onlySuccess ? "gateway-chart-top" : "gateway-chart-bottom");
            failed.getStyleClass().addAll("gateway-chart-failed", "gateway-chart-top");
            success.setVisible(bar.success() > 0);
            failed.setVisible(bar.failed() > 0);
            hover.getStyleClass().add("gateway-chart-hover");
            Tooltip tooltip = new Tooltip(bar.tooltip());
            tooltip.setShowDelay(Duration.millis(100));
            Tooltip.install(hover, tooltip);
            label = new Label(bar.label());
            label.getStyleClass().add("gateway-chart-axis");
            label.setVisible(!bar.label().isEmpty());
        }
    }
}
