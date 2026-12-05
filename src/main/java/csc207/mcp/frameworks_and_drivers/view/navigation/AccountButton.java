package csc207.mcp.frameworks_and_drivers.view.navigation;

import csc207.mcp.frameworks_and_drivers.view.component.DashboardStyles;
import java.util.Objects;
import javafx.geometry.Side;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.MenuItem;
import javafx.scene.control.SeparatorMenuItem;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

/**
 * Passive account entry at the bottom of the {@link FixedSidebar}. Signed out, it shows a user
 * icon that opens the login page. Signed in, it shows the user's initial and opens a menu with
 * Profile and Log out.
 */
public final class AccountButton extends StackPane {
    private final Button button = new Button();
    private final ImageView userIcon = icon();
    private final Label avatar = new Label();
    private final MenuItem signedInAs = new MenuItem();
    private final MenuItem profile = new MenuItem("Profile");
    private final MenuItem logout = new MenuItem("Log out");
    private final ContextMenu menu = new ContextMenu(signedInAs, new SeparatorMenuItem(), profile,
            logout);
    private Runnable onLogin;
    private boolean signedIn;

    /** Builds the signed-out button; its actions do nothing until callbacks are bound. */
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
        signedInAs.setDisable(true);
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

    /** Shows the initial of {@code username}; clicking it opens the account menu. */
    public void showSignedIn(String username) {
        signedIn = true;
        String name = Objects.requireNonNullElse(username, "").strip();
        avatar.setText(name.isEmpty() ? "?" : name.substring(0, 1).toUpperCase());
        signedInAs.setText("Signed in as " + name);
        button.setGraphic(avatar);
        setHint("Account");
    }

    /** Binds the signed-out click. */
    public void setOnLogin(Runnable callback) {
        onLogin = callback;
    }

    /** Binds the Profile menu item. */
    public void setOnProfile(Runnable callback) {
        profile.setOnAction(event -> run(callback));
    }

    /** Binds the Log out menu item. */
    public void setOnLogout(Runnable callback) {
        logout.setOnAction(event -> run(callback));
    }

    /** Shows the signed-in user's profile in a dialog and waits until it is closed. */
    public void showProfile(String userId, String username, String email) {
        Dialog<Void> dialog = profileDialog(userId, username, email);
        if (getScene() != null) {
            dialog.initOwner(getScene().getWindow());
        }
        dialog.showAndWait();
    }

    // ====== Helpers ======

    /** Builds the profile dialog; separate from {@link #showProfile} so tests can inspect it. */
    static Dialog<Void> profileDialog(String userId, String username, String email) {
        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle("Profile");
        dialog.setHeaderText(null);
        DashboardStyles.addTo(dialog.getDialogPane());
        dialog.getDialogPane().setContent(new VBox(12,
                field("Username", username, "profile-username"),
                field("Email", email, "profile-email"),
                field("Account ID", userId, "profile-user-id")));
        dialog.getDialogPane().setPrefWidth(420);
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
        return dialog;
    }

    private static VBox field(String title, String value, String id) {
        TextField input = new TextField(Objects.requireNonNullElse(value, ""));
        input.setId(id);
        input.setEditable(false);
        input.setFocusTraversable(false);
        input.getStyleClass().add("code-field");
        Label label = new Label(title);
        label.getStyleClass().add("snippet-title");
        label.setLabelFor(input);
        return new VBox(6, label, input);
    }

    /** Returns the account menu, for tests in this package. */
    ContextMenu menu() {
        return menu;
    }

    private void setHint(String text) {
        button.setAccessibleText(text);
        button.setTooltip(new Tooltip(text));
    }

    private static void run(Runnable callback) {
        if (callback != null) {
            callback.run();
        }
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
