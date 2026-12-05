package csc207.mcp.frameworks_and_drivers.view.component;

import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

/**
 * Signed-in frame of a dashboard page: the {@link PageHeader} stays in place and the page
 * sections scroll beneath it in a centered, width-limited column without visible scroll bars.
 * Each page still lays out its own sections.
 */
public final class ScrollingPage extends VBox {
    /** Widest the header and the sections grow, so long lines stay readable. */
    public static final double MAX_WIDTH = 860;

    /**
     * Builds the frame.
     *
     * @param header the page header
     * @param sections the page body, top to bottom
     */
    public ScrollingPage(PageHeader header, Node... sections) {
        DashboardStyles.addTo(this);
        VBox column = new VBox(18, sections);
        column.getStyleClass().add("page-column");
        column.setMaxWidth(MAX_WIDTH);
        VBox wrapper = new VBox(column);
        wrapper.setAlignment(Pos.TOP_CENTER);

        ScrollPane scroll = new ScrollPane(wrapper);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        // No visible scrollbar; the page still scrolls with the wheel or trackpad.
        scroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.getStyleClass().add("page-scroll");
        VBox.setVgrow(scroll, Priority.ALWAYS);

        header.setMaxWidth(MAX_WIDTH);
        setAlignment(Pos.TOP_CENTER);
        getChildren().addAll(header, scroll);
    }
}
