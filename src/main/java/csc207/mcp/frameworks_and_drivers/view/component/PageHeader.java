package csc207.mcp.frameworks_and_drivers.view.component;

import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

/**
 * Top row of a dashboard page: the title with its subtitle on the left and the page's own
 * actions (buttons, toggles, a search field) on the right.
 */
public final class PageHeader extends HBox {
    private final Label heading = new Label();
    private final HBox actions = new HBox(8);

    /**
     * Builds a header.
     *
     * @param title page title
     * @param subtitle one-line description under the title
     * @param actions controls shown at the right, in order; may be empty
     */
    public PageHeader(String title, String subtitle, Node... actions) {
        getStyleClass().add("page-header");
        DashboardStyles.addTo(this);
        heading.setText(title);
        heading.getStyleClass().add("page-title");
        Label text = new Label(subtitle);
        text.getStyleClass().add("page-subtitle");
        text.setWrapText(true);
        VBox titleBlock = new VBox(4, heading, text);
        titleBlock.setMinWidth(0);
        HBox.setHgrow(titleBlock, Priority.ALWAYS);

        this.actions.setAlignment(Pos.CENTER_RIGHT);
        this.actions.setMinWidth(USE_PREF_SIZE);
        setAlignment(Pos.CENTER_LEFT);
        getChildren().addAll(titleBlock, this.actions);
        setActions(actions);
    }

    /** Returns the title shown on the left. */
    public String getTitle() {
        return heading.getText();
    }

    /** Changes the title, for a page whose title depends on its data. */
    public void setTitle(String title) {
        heading.setText(title);
    }

    /** Replaces the controls shown at the right of the header. */
    public void setActions(Node... nodes) {
        actions.getChildren().setAll(nodes);
    }
}
