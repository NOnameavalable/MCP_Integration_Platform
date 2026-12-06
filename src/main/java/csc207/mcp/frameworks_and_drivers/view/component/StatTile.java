package csc207.mcp.frameworks_and_drivers.view.component;

import javafx.scene.control.Label;
import javafx.scene.layout.VBox;

/** Card showing one statistic: a small heading, a large value, and a caption below it. */
public final class StatTile extends VBox {
    private final Label value = new Label("—");
    private final Label caption = new Label();

    /**
     * Builds a tile showing "—" until a value is set.
     *
     * @param valueId id of the value label, for lookups in tests
     * @param title the heading, such as "SUCCESS RATE"
     */
    public StatTile(String valueId, String title) {
        Label heading = new Label(title);
        heading.getStyleClass().add("stat-title");
        value.setId(valueId);
        value.getStyleClass().add("stat-value");
        caption.getStyleClass().add("stat-caption");
        caption.setWrapText(true);
        getChildren().addAll(heading, value, caption);
        getStyleClass().addAll("card", "stat");
    }

    /** Shows {@code text} as the statistic. */
    public void setValue(String text) {
        value.setText(text);
    }

    /** Shows {@code text} under the statistic. */
    public void setCaption(String text) {
        caption.setText(text);
    }
}
