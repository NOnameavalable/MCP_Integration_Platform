package csc207.mcp.frameworks_and_drivers.view.content;

import java.util.Objects;

import javafx.scene.Node;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

/**
 * Base layout container providing the shared outer background, rounded content panel, and body
 * container used by all desktop content pages.
 */
public abstract class ContentView extends StackPane {

    private final VBox body = new VBox();

    /**
     * Initializes the shared content stylesheet, rounded panel frame, and inner body container.
     */
    protected ContentView() {
        getStyleClass().add("content-view");
        getStylesheets().add(Objects.requireNonNull(
                ContentView.class.getResource("/styles/main-content.css"),
                "Missing /styles/main-content.css").toExternalForm());

        StackPane panel = new StackPane(body);
        panel.getStyleClass().add("content-panel");
        panel.setMinSize(0, 0);

        body.getStyleClass().add("content-body");
        body.setMinWidth(0);
        // Default to wrapping intrinsic content height; filling pages opt in via
        // setFillingBodyContent().
        body.setMaxHeight(USE_PREF_SIZE);
        getChildren().add(panel);
    }

    /**
     * Replaces the page-specific nodes inside the shared body container while retaining its default
     * sizing behavior.
     *
     * @param content the child nodes to place inside the page body
     */
    protected final void setBodyContent(Node... content) {
        body.getChildren().setAll(content);
    }

    /**
     * Mounts a single root node that stretches to fill the full available height of the shared
     * content panel.
     *
     * @param content the filling root node (for example, a scroll pane or layered stack pane)
     */
    protected final void setFillingBodyContent(Node content) {
        body.setMaxHeight(Double.MAX_VALUE);
        VBox.setVgrow(content, Priority.ALWAYS);
        setBodyContent(content);
    }
}
