package csc207.mcp.frameworks_and_drivers.view.content;

import java.util.Objects;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

/**
 * Passive account page: the signed-in user's profile and a log-out button. API keys are managed on
 * the MCP Gateway page.
 */
public final class AccountContent extends ContentView {
    private final Button login = new Button("Log in");
    private final VBox signedOutPane = DashboardLayout.signedOutPane("Account",
            "Log in to see your profile.", login, "account-");
    private final ScrollPane signedInPane;
    private final Label heading = new Label("Account");
    private final TextField username = readOnlyField("account-username");
    private final TextField email = readOnlyField("account-email");
    private final TextField userId = readOnlyField("account-user-id");
    private final Label signedInAs = new Label();
    private final Button logout = new Button("Log out");

    /** Builds a standalone page; its buttons do nothing until callbacks are bound. */
    public AccountContent() {
        getStyleClass().add("gateway-content");
        DashboardLayout.addStylesheet(this);
        heading.setId("account-heading");

        signedInPane = DashboardLayout.scrollingPage("account-signed-in",
                DashboardLayout.header(heading, "Your MCP Relay account", null),
                profileCard(), sessionCard());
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
        return DashboardLayout.card("Profile", null, field("Username", username),
                field("Email", email), field("Account ID", userId));
    }

    private Node sessionCard() {
        signedInAs.setId("account-signed-in-as");
        signedInAs.getStyleClass().add("gateway-muted");
        signedInAs.setWrapText(true);
        logout.setId("account-logout");
        logout.getStyleClass().addAll("gateway-button", "gateway-secondary");
        return DashboardLayout.card("Session", null, signedInAs, logout);
    }

    // ====== Public API ======

    /** Shows the profile of the signed-in user; a null ID shows the log-in prompt instead. */
    public void renderProfile(String id, String name, String address) {
        boolean signedIn = id != null && !id.isBlank();
        DashboardLayout.showSignedIn(signedInPane, signedOutPane, signedIn);
        userId.setText(signedIn ? id : "");
        String displayName = Objects.requireNonNullElse(name, "");
        username.setText(signedIn ? displayName : "");
        email.setText(signedIn ? Objects.requireNonNullElse(address, "") : "");
        heading.setText(signedIn && !displayName.isBlank() ? "Hi, " + displayName : "Account");
        signedInAs.setText(!signedIn ? "" : displayName.isBlank()
                ? "You are logged in on this device."
                : "You are logged in as " + displayName + " on this device.");
    }

    /** Binds the log-in button shown to signed-out users. */
    public void setOnLogin(Runnable callback) {
        bind(login, callback);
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
        field.getStyleClass().add("gateway-code-field");
        return field;
    }

    private static VBox field(String title, TextField input) {
        Label label = new Label(title);
        label.getStyleClass().add("gateway-snippet-title");
        label.setLabelFor(input);
        return new VBox(6, label, input);
    }
}
