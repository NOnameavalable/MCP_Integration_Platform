package csc207.mcp.frameworks_and_drivers.view.content;

import csc207.mcp.frameworks_and_drivers.view.component.PageHeader;
import java.util.function.Supplier;
import javafx.animation.PauseTransition;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

/**
 * Layout pieces shared by the MCP Gateway, Usage, and Account pages: the signed-in page frame,
 * cards, statistic tiles, and copy buttons.
 */
final class DashboardLayout {
    static final double PAGE_MAX_WIDTH = 860;

    private DashboardLayout() { }

    /**
     * Puts {@code header} above the page sections. The header stays in place and the sections
     * scroll beneath it in a centered, width-limited column without visible scroll bars.
     */
    static VBox signedInPage(String id, PageHeader header, Node... sections) {
        VBox page = new VBox(18, sections);
        page.getStyleClass().add("page-column");
        page.setMaxWidth(PAGE_MAX_WIDTH);
        VBox wrapper = new VBox(page);
        wrapper.setAlignment(Pos.TOP_CENTER);
        ScrollPane scroll = new ScrollPane(wrapper);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        // No visible scrollbar; the page still scrolls with the wheel or trackpad.
        scroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.getStyleClass().add("page-scroll");
        header.setMaxWidth(PAGE_MAX_WIDTH);
        VBox signedIn = new VBox(header, scroll);
        signedIn.setAlignment(Pos.TOP_CENTER);
        VBox.setVgrow(scroll, Priority.ALWAYS);
        signedIn.setId(id);
        return signedIn;
    }

    /** Builds a titled card with an optional control at the right of the title. */
    static VBox card(String title, Node accessory, Node... content) {
        Label heading = new Label(title);
        heading.getStyleClass().add("card-title");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox top = accessory == null ? new HBox(heading) : new HBox(8, heading, spacer, accessory);
        top.setAlignment(Pos.CENTER_LEFT);
        VBox card = new VBox(12, top);
        card.getChildren().addAll(content);
        card.getStyleClass().add("card");
        return card;
    }

    /** Builds a statistic tile that grows to share its row with other tiles. */
    static VBox statTile(String title, Label value, Label caption) {
        Label heading = new Label(title.toUpperCase());
        heading.getStyleClass().add("stat-title");
        value.getStyleClass().add("stat-value");
        caption.getStyleClass().add("stat-caption");
        caption.setWrapText(true);
        VBox tile = new VBox(4, heading, value, caption);
        tile.getStyleClass().addAll("card", "stat");
        tile.setMinWidth(0);
        tile.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(tile, Priority.ALWAYS);
        return tile;
    }

    /** Makes {@code button} copy the text from {@code text}, showing "Copied" for a moment. */
    static void wireCopy(Button button, Supplier<String> text) {
        button.getStyleClass().addAll("btn", "btn-secondary");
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
