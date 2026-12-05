package csc207.mcp.frameworks_and_drivers.view.content;

import java.util.Objects;
import java.util.function.Supplier;
import javafx.animation.PauseTransition;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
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
 * Layout pieces shared by the MCP Gateway, Usage, and Account pages, which use the same
 * stylesheet: the signed-out prompt, the scrolling page body, cards, and statistic tiles.
 */
final class DashboardLayout {
    static final double PAGE_MAX_WIDTH = 860;

    private DashboardLayout() { }

    /** Adds the shared gateway stylesheet to {@code node}, such as a page or a dialog pane. */
    static void addStylesheet(Parent node) {
        node.getStylesheets().add(Objects.requireNonNull(
                DashboardLayout.class.getResource("/styles/gateway.css"),
                "Missing /styles/gateway.css").toExternalForm());
    }

    /** Builds the centered log-in prompt shown to signed-out users. */
    static VBox signedOutPane(String title, String intro, Button login, String idPrefix) {
        Label heading = new Label(title);
        heading.getStyleClass().add("gateway-title");
        Label text = new Label(intro);
        text.getStyleClass().add("gateway-muted");
        text.setWrapText(true);
        text.setMaxWidth(380);
        text.setStyle("-fx-text-alignment: center;");
        login.getStyleClass().addAll("gateway-button", "gateway-primary");
        login.setId(idPrefix + "login");
        VBox pane = new VBox(14, heading, text, login);
        pane.setAlignment(Pos.CENTER);
        pane.setId(idPrefix + "signed-out");
        return pane;
    }

    /** Wraps the page sections in a centered, width-limited column that scrolls without bars. */
    static ScrollPane scrollingPage(String id, Node... sections) {
        VBox page = new VBox(18, sections);
        page.getStyleClass().add("gateway-page");
        page.setMaxWidth(PAGE_MAX_WIDTH);
        VBox wrapper = new VBox(page);
        wrapper.setAlignment(Pos.TOP_CENTER);
        ScrollPane scroll = new ScrollPane(wrapper);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        // No visible scrollbar; the page still scrolls with the wheel or trackpad.
        scroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.getStyleClass().add("gateway-scroll");
        scroll.setId(id);
        return scroll;
    }

    /** Builds the page title with its subtitle, and an optional control on the right. */
    static HBox header(String title, String subtitle, Node accessory) {
        return header(new Label(title), subtitle, accessory);
    }

    /** Like {@link #header(String, String, Node)}, for a title the page changes later. */
    static HBox header(Label heading, String subtitle, Node accessory) {
        heading.getStyleClass().add("gateway-title");
        Label text = new Label(subtitle);
        text.getStyleClass().add("gateway-muted");
        text.setWrapText(true);
        VBox block = new VBox(4, heading, text);
        HBox.setHgrow(block, Priority.ALWAYS);
        HBox header = accessory == null ? new HBox(16, block) : new HBox(16, block, accessory);
        header.setAlignment(Pos.CENTER_LEFT);
        return header;
    }

    /** Builds a titled card with an optional control at the right of the title. */
    static VBox card(String title, Node accessory, Node... content) {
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

    /** Builds a statistic tile that grows to share its row with other tiles. */
    static VBox statTile(String title, Label value, Label caption) {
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

    /** Makes {@code button} copy the text from {@code text}, showing "Copied" for a moment. */
    static void wireCopy(Button button, Supplier<String> text) {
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

    /** Shows one of the two panes and removes the other from layout. */
    static void showSignedIn(Node signedIn, Node signedOut, boolean loggedIn) {
        signedIn.setVisible(loggedIn);
        signedIn.setManaged(loggedIn);
        signedOut.setVisible(!loggedIn);
        signedOut.setManaged(!loggedIn);
    }
}
