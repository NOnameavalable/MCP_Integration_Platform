package csc207.mcp.frameworks_and_drivers.view.navigation;

import java.util.Objects;
import javafx.geometry.Pos;
import javafx.geometry.Side;
import javafx.scene.control.Button;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.CustomMenuItem;
import javafx.scene.control.Label;
import javafx.scene.control.Tooltip;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

/**
 * Passive account entry at the bottom of the {@link FixedSidebar}. Signed out, it shows a user
 * icon that opens the login page. Signed in, it shows the user's initial and opens a small card
 * with the user's name and email.
 */
public final class AccountButton extends StackPane {
    private final Button button = new Button();
    private final ImageView userIcon = icon();
    private final Label avatar = new Label();
    private final Label menuAvatar = new Label();
    private final Label menuName = new Label();
    private final Label menuEmail = new Label();
    private final ContextMenu menu = new ContextMenu(header());
    private Runnable onLogin;
    private boolean signedIn;

    /** Builds the signed-out button; clicking it does nothing until a login callback is bound. */
    public AccountButton() {
        setId("account-button");
        avatar.getStyleClass().add("account-avatar");
        button.getStyleClass().add("sidebar-button");
        button.setOnAction(event -> {
            if (signedIn) {
                menu.show(button, Side.RIGHT, 6, 0);
            } else if (onLogin != null) {
                onLogin.run();
            }
        });
        menu.setId("account-menu");
        getChildren().add(button);
        showSignedOut();
    }

    // ====== Public API ======

    /** Shows the user icon; clicking it opens the login page. */
    public void showSignedOut() {
        signedIn = false;
        menu.hide();
        button.setGraphic(userIcon);
        setHint("Log in");
    }

    /**
     * Shows the initial of {@code username}; clicking it opens a card with the user's name and
     * email.
     */
    public void showSignedIn(String username, String email) {
        signedIn = true;
        String name = Objects.requireNonNullElse(username, "").strip();
        // Take a whole code point, so a name starting with an emoji keeps it intact.
        String initial = name.isEmpty() ? "?"
                : Character.toString(name.codePointAt(0)).toUpperCase();
        avatar.setText(initial);
        menuAvatar.setText(initial);
        menuName.setText(name);
        String address = Objects.requireNonNullElse(email, "").strip();
        menuEmail.setText(address);
        menuEmail.setVisible(!address.isEmpty());
        menuEmail.setManaged(!address.isEmpty());
        button.setGraphic(avatar);
        setHint("Account");
    }

    /** Binds the signed-out click. */
    public void setOnLogin(Runnable callback) {
        onLogin = callback;
    }

    // ====== Helpers ======

    /** The card's only row: a larger avatar beside the user's name and email. */
    private CustomMenuItem header() {
        menuAvatar.getStyleClass().addAll("account-avatar", "account-avatar-large");
        menuName.setId("account-menu-name");
        menuName.getStyleClass().add("account-menu-name");
        menuEmail.setId("account-menu-email");
        menuEmail.getStyleClass().add("account-menu-email");
        VBox text = new VBox(2, menuName, menuEmail);
        text.setAlignment(Pos.CENTER_LEFT);
        HBox row = new HBox(10, menuAvatar, text);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setMinWidth(200);
        CustomMenuItem item = new CustomMenuItem(row, false);
        item.getStyleClass().add("account-menu-header");
        return item;
    }

    /** Returns the account menu, for tests in this package. */
    ContextMenu menu() {
        return menu;
    }

    private void setHint(String text) {
        button.setAccessibleText(text);
        button.setTooltip(new Tooltip(text));
    }

    private static ImageView icon() {
        var url = Objects.requireNonNull(
                AccountButton.class.getResource("/icons/lucide/user-round.png"));
        ImageView view = new ImageView(new Image(url.toExternalForm()));
        view.setFitWidth(20);
        view.setFitHeight(20);
        view.setPreserveRatio(true);
        return view;
    }
}
