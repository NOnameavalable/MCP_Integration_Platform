package csc207.mcp.frameworks_and_drivers.view.content;

import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;

/** Passive registration form: username, email, password, and its confirmation. */
public final class SignupContent extends AuthFormContent {
    private final TextField username = new TextField();
    private final TextField email = new TextField();
    private final PasswordField password = new PasswordField();
    private final PasswordField repeatPassword = new PasswordField();

    /** Builds a standalone signup form with submission disabled until a callback is supplied. */
    public SignupContent() {
        super("signup", "Create your account", "Your MCP kit. Your keys. One place.",
                "Create account", "Creating account…", "Already have an account?", "Log in");
        addField("signup-username", "Username", "Choose a username", username);
        addField("signup-email", "Email", "you@example.com", email);
        addField("signup-password", "Password", "Enter a password", password);
        addField("signup-repeat-password", "Confirm password", "Enter your password again",
                repeatPassword);
    }

    /**
     * Supplies the callback receiving the four input values without business validation.
     *
     * @param callback submission callback, or null to disable submission
     */
    public void setOnSubmit(SubmitHandler callback) {
        setSubmitAction(callback == null ? null : () -> callback.submit(username.getText(),
                email.getText(), password.getText(), repeatPassword.getText()));
    }

    /**
     * Supplies navigation to the login page.
     *
     * @param callback navigation callback, or null to disable navigation
     */
    public void setOnLogin(Runnable callback) {
        setSwitchAction(callback);
    }

    /** Receives a snapshot of the signup form inputs on the JavaFX application thread. */
    @FunctionalInterface
    public interface SubmitHandler {
        /**
         * Handles a submission without retaining or modifying the form controls.
         *
         * @param username entered username
         * @param email entered email address
         * @param password entered password
         * @param repeatPassword entered password confirmation
         */
        void submit(String username, String email, String password, String repeatPassword);
    }
}
