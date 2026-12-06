package csc207.mcp.frameworks_and_drivers.view.content;

import java.util.function.BiConsumer;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;

/** Passive login form: a username or email and a password. */
public final class LoginContent extends AuthFormContent {
    private final TextField identifierInput = new TextField();
    private final PasswordField passwordInput = new PasswordField();

    /** Builds a standalone login form without business dependencies. */
    public LoginContent() {
        super("login", "Welcome back.", "Your tools, connected.", "Log in", "Logging in…",
                "New to MCP?", "Create an account");
        addField("login-identifier", "Username or email", "Enter your username or email",
                identifierInput);
        addField("login-password", "Password", "Enter your password", passwordInput);
    }

    /**
     * Supplies the callback receiving the stripped identifier and the password as typed.
     *
     * @param callback submission callback, or null to disable submission
     */
    public void setOnSubmit(BiConsumer<String, String> callback) {
        setSubmitAction(callback == null ? null : () ->
                callback.accept(identifierInput.getText().strip(), passwordInput.getText()));
    }

    /**
     * Supplies navigation to the registration page.
     *
     * @param callback navigation callback, or null to disable navigation
     */
    public void setOnSignup(Runnable callback) {
        setSwitchAction(callback);
    }
}
