package csc207.mcp.frameworks_and_drivers.view.content;

import csc207.mcp.frameworks_and_drivers.view.component.DashboardStyles;
import csc207.mcp.frameworks_and_drivers.view.component.PageHeader;
import csc207.mcp.frameworks_and_drivers.view.component.ScrollingPage;
import csc207.mcp.frameworks_and_drivers.view.component.SignedOutPane;
import java.util.Objects;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

/**
 * Passive account page: the signed-in user's profile and a log-out button. API keys are managed on
 * the MCP Gateway page.
 */
public final class AccountContent extends ContentView {
    private final SignedOutPane signedOutPane = new SignedOutPane("/icons/lucide/user-round.png",
            "Log in to see your account", "See your profile and log out of this device.",
            "account-");
    private final ScrollingPage signedInPane;
    private final PageHeader header = new PageHeader("Account", "Your MCP Relay account");
    private final TextField username = readOnlyField("account-username");
    private final TextField email = readOnlyField("account-email");
    private final TextField userId = readOnlyField("account-user-id");
    private final Label signedInAs = new Label();
    private final Button logout = new Button("Log out");

    /** Builds a standalone page; its buttons do nothing until callbacks are bound. */
    public AccountContent() {
        DashboardStyles.addTo(this);
        header.setId("account-header");

        signedInPane = new ScrollingPage(header, profileCard(), sessionCard());
        signedInPane.setId("account-signed-in");
        VBox root = new VBox(signedOutPane, signedInPane);
        VBox.setVgrow(signedInPane, Priority.ALWAYS);
        VBox.setVgrow(signedOutPane, Priority.ALWAYS);
        setFillingBodyContent(root);

        setOnLogin(null);
        setOnLogout(null);
        renderProfile(null, null, null);
    }

    // ====== Sections ======

    private Node profileCard() {
        Label title = new Label("Profile");
        title.getStyleClass().add("card-title");
        VBox card = new VBox(title, field("Username", username), field("Email", email),
                field("Account ID", userId));
        card.getStyleClass().add("card");
        return card;
    }

    private Node sessionCard() {
        signedInAs.setId("account-signed-in-as");
        signedInAs.getStyleClass().add("muted");
        signedInAs.setWrapText(true);
        logout.setId("account-logout");
        logout.getStyleClass().addAll("btn", "btn-secondary");
        Label title = new Label("Session");
        title.getStyleClass().add("card-title");
        VBox card = new VBox(title, signedInAs, logout);
        card.getStyleClass().add("card");
        return card;
    }

    // ====== Public API ======

    /** Shows the profile of the signed-in user; a null ID shows the log-in prompt instead. */
    public void renderProfile(String id, String name, String address) {
        boolean signedIn = id != null && !id.isBlank();
        signedInPane.setVisible(signedIn);
        signedInPane.setManaged(signedIn);
        signedOutPane.setVisible(!signedIn);
        signedOutPane.setManaged(!signedIn);
        userId.setText(signedIn ? id : "");
        username.setText(signedIn ? Objects.requireNonNullElse(name, "") : "");
        email.setText(signedIn ? Objects.requireNonNullElse(address, "") : "");
        header.setTitle(signedIn ? "Hi, " + name : "Account");
        signedInAs.setText(signedIn ? "You are logged in as " + name + " on this device." : "");
    }

    /** Binds the log-in button shown to signed-out users. */
    public void setOnLogin(Runnable callback) {
        signedOutPane.setOnLogin(callback);
    }

    /** Binds the log-out button. */
    public void setOnLogout(Runnable callback) {
        bind(logout, callback);
    }

    // ====== Helpers ======

    private static void bind(Button button, Runnable callback) {
        button.setDisable(callback == null);
        button.setOnAction(event -> {
            if (callback != null) {
                callback.run();
            }
        });
    }

    private static TextField readOnlyField(String id) {
        TextField field = new TextField();
        field.setEditable(false);
        field.setFocusTraversable(false);
        field.setId(id);
        field.getStyleClass().add("code-field");
        return field;
    }

    private static VBox field(String title, TextField input) {
        Label label = new Label(title);
        label.getStyleClass().add("snippet-title");
        label.setLabelFor(input);
        return new VBox(6, label, input);
    }
}
