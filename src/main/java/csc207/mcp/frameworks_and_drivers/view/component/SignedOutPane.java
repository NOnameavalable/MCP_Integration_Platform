package csc207.mcp.frameworks_and_drivers.view.component;

import java.util.Objects;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.text.TextAlignment;

/**
 * Centered prompt that every dashboard page shows to signed-out users: an icon, a title, a short
 * explanation, and a Log in button.
 */
public final class SignedOutPane extends StackPane {
    private static final double ICON_SIZE = 26;
    private static final double TEXT_MAX_WIDTH = 440;

    private final Button login = new Button("Log in");

    /**
     * Builds the prompt.
     *
     * @param iconPath classpath of the icon, for example {@code /icons/lucide/lock.png}
     * @param title what logging in unlocks
     * @param text one or two sentences about the page
     * @param idPrefix prefix for the node ids: the pane gets {@code <prefix>signed-out} and the
     *     button {@code <prefix>login}
     */
    public SignedOutPane(String iconPath, String title, String text, String idPrefix) {
        getStyleClass().add("state-pane");
        DashboardStyles.addTo(this);
        setId(idPrefix + "signed-out");

        ImageView icon = new ImageView(new Image(Objects.requireNonNull(
                SignedOutPane.class.getResource(iconPath), "Missing " + iconPath)
                .toExternalForm()));
        icon.setFitWidth(ICON_SIZE);
        icon.setFitHeight(ICON_SIZE);
        icon.setPreserveRatio(true);
        icon.setSmooth(true);
        StackPane badge = new StackPane(icon);
        badge.getStyleClass().add("state-icon-badge");

        Label heading = new Label(title);
        heading.getStyleClass().add("state-title");
        Label body = new Label(text);
        body.getStyleClass().add("state-text");
        body.setWrapText(true);
        body.setTextAlignment(TextAlignment.CENTER);
        body.setMaxWidth(TEXT_MAX_WIDTH);

        login.setId(idPrefix + "login");
        login.getStyleClass().addAll("btn", "btn-primary");
        StackPane action = new StackPane(login);
        action.getStyleClass().add("state-action");

        VBox content = new VBox(badge, heading, body, action);
        content.getStyleClass().add("state-content");
        content.setAlignment(Pos.CENTER);
        content.setMaxSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);
        getChildren().add(content);
        setAlignment(Pos.CENTER);
        setMinSize(0, 0);
        setOnLogin(null);
    }

    /** Binds the Log in button; it is disabled while {@code callback} is {@code null}. */
    public void setOnLogin(Runnable callback) {
        login.setDisable(callback == null);
        login.setOnAction(event -> {
            if (callback != null) {
                callback.run();
            }
        });
    }
}
