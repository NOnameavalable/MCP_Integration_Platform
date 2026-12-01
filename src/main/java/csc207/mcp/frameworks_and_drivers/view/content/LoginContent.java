package csc207.mcp.frameworks_and_drivers.view.content;

import csc207.mcp.interface_adapter.login.LoginController;
import csc207.mcp.interface_adapter.login.LoginViewModel;
import java.util.Objects;
import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

/** Minimal login form inside the shared content panel. */
public final class LoginContent extends ContentView {
    private final TextField identifierInput = new TextField();
    private final PasswordField passwordInput = new PasswordField();
    private final Button loginButton = new Button();
    private final Label loginButtonText = new Label("Log in");
    private final Hyperlink signupLink = new Hyperlink("Create an account");
    private final Label errorLabel = new Label();
    private LoginController controller;
    private boolean submitting;

    /** Builds the login form. */
    public LoginContent() {
        getStyleClass().add("login-content");
        getStylesheets().add(Objects.requireNonNull(
                LoginContent.class.getResource("/styles/login.css"),
                "Missing /styles/login.css").toExternalForm());

        Label title = new Label("Welcome back.");
        title.getStyleClass().add("login-title");
        title.setWrapText(true);
        Label subtitle = new Label("Your tools, connected.");
        subtitle.getStyleClass().add("login-muted");
        VBox heading = new VBox(6, title, subtitle);
        VBox.setMargin(heading, new Insets(0, 0, 10, 0));

        configureField(identifierInput, "Enter your username", "Username or email");
        configureField(passwordInput, "Enter your password", "Password");
        identifierInput.setOnAction(event -> passwordInput.requestFocus());
        passwordInput.setOnAction(event -> submit());

        loginButtonText.getStyleClass().add("login-submit-text");
        Label arrow = new Label("↗");
        arrow.getStyleClass().add("login-submit-arrow");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox buttonBody = new HBox(loginButtonText, spacer, arrow);
        buttonBody.setAlignment(Pos.CENTER_LEFT);
        buttonBody.setMaxWidth(Double.MAX_VALUE);
        loginButton.setGraphic(buttonBody);
        loginButton.setMaxWidth(Double.MAX_VALUE);
        buttonBody.prefWidthProperty().bind(loginButton.widthProperty().subtract(34));
        loginButton.setMinHeight(46);
        loginButton.setAccessibleText("Log in");
        loginButton.setDefaultButton(true);
        loginButton.setOnAction(event -> submit());
        loginButton.getStyleClass().add("login-submit");

        Label signupPrompt = new Label("New to MCP?");
        signupPrompt.getStyleClass().add("login-muted");
        signupLink.getStyleClass().add("login-signup-link");
        signupLink.setDisable(true);
        HBox signup = new HBox(6, signupPrompt, signupLink);
        signup.setAlignment(Pos.CENTER);

        errorLabel.setId("login-error");
        errorLabel.setWrapText(true);
        errorLabel.setMinHeight(36);
        errorLabel.setMaxWidth(Double.MAX_VALUE);
        errorLabel.setAlignment(Pos.TOP_CENTER);

        VBox form = new VBox(18, heading,
                fieldGroup("Username or email", identifierInput),
                fieldGroup("Password", passwordInput), loginButton, signup, errorLabel);
        form.setMinWidth(0);
        form.setMaxWidth(330);
        form.setMaxHeight(USE_PREF_SIZE);

        StackPane centeredForm = new StackPane(form);
        centeredForm.getStyleClass().add("login-form-wrapper");
        ScrollPane scroll = new ScrollPane(centeredForm);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        scroll.setMinSize(0, 0);
        scroll.getStyleClass().add("login-scroll");
        scroll.viewportBoundsProperty().addListener((observable, before, bounds) ->
                centeredForm.setMinHeight(bounds.getHeight()));
        setFillingBodyContent(scroll);
        sceneProperty().addListener((observable, before, scene) -> {
            if (scene == null) {
                passwordInput.clear();
            }
        });
    }

    /** Enables signup navigation independently of the login service. */
    public LoginContent(Runnable onSignup) {
        this();
        setOnSignup(onSignup);
    }

    /** Supplies the existing login chain and the application's signup navigation. */
    public LoginContent(LoginController controller, LoginViewModel viewModel, Runnable onSignup) {
        this(onSignup);
        this.controller = Objects.requireNonNull(controller);
        Objects.requireNonNull(viewModel).stateProperty().addListener((observable, before, result) -> {
            errorLabel.setText(result.getErrorMessage());
            if (result.isSuccessful()) {
                passwordInput.clear();
            }
        });
    }

    /** Binds the signup link after the destination page is available. */
    public void setOnSignup(Runnable onSignup) {
        Objects.requireNonNull(onSignup);
        signupLink.setOnAction(event -> {
            passwordInput.clear();
            errorLabel.setText("");
            onSignup.run();
        });
        signupLink.setDisable(submitting);
    }

    private static VBox fieldGroup(String text, TextField input) {
        Label label = new Label(text);
        label.setLabelFor(input);
        label.getStyleClass().add("login-field-label");
        VBox group = new VBox(8, label, input);
        group.setMinWidth(0);
        return group;
    }

    private static void configureField(TextField input, String prompt, String accessibleText) {
        input.setPromptText(prompt);
        input.setAccessibleText(accessibleText);
        input.setMinWidth(0);
        input.setMaxWidth(Double.MAX_VALUE);
        input.setMinHeight(46);
        input.getStyleClass().add("login-input");
    }

    private void submit() {
        if (submitting) {
            return;
        }
        errorLabel.setText("");
        String identifier = identifierInput.getText().strip();
        String password = passwordInput.getText();
        if (identifier.isEmpty()) {
            errorLabel.setText("Please enter your username or email.");
            identifierInput.requestFocus();
            return;
        }
        if (password.isEmpty()) {
            errorLabel.setText("Please enter your password.");
            passwordInput.requestFocus();
            return;
        }
        if (controller == null) {
            errorLabel.setText("Sign-in is currently unavailable. Please try again later.");
            return;
        }

        Task<Void> request = new Task<>() {
            @Override
            protected Void call() {
                controller.execute(identifier, password);
                return null;
            }
        };
        setSubmitting(true);
        request.setOnSucceeded(event -> {
            passwordInput.clear();
            setSubmitting(false);
        });
        request.setOnFailed(event -> {
            passwordInput.clear();
            setSubmitting(false);
            errorLabel.setText("Unable to log in. Please try again.");
        });
        Thread.ofVirtual().name("login-request").start(request);
    }

    private void setSubmitting(boolean value) {
        submitting = value;
        identifierInput.setDisable(value);
        passwordInput.setDisable(value);
        loginButton.setDisable(value);
        signupLink.setDisable(value);
        loginButtonText.setText(value ? "Logging in…" : "Log in");
    }
}
