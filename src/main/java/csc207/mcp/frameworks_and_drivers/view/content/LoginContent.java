package csc207.mcp.frameworks_and_drivers.view.content;

import java.util.Objects;
import java.util.function.BiConsumer;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

/** Passive login form inside the shared content panel. */
public final class LoginContent extends ContentView {
  private final TextField identifierInput = new TextField();
  private final PasswordField passwordInput = new PasswordField();
  private final Button loginButton = new Button();
  private final Label loginButtonText = new Label("Log in");
  private final Hyperlink signupLink = new Hyperlink("Create an account");
  private final Label errorLabel = new Label();
  private final ProgressIndicator progress = new ProgressIndicator();
  private BiConsumer<String, String> onSubmit;
  private Runnable onSignup;
  private boolean submitting;

  /** Builds a standalone login form without business dependencies. */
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

    configureField(identifierInput, "Enter your username or email", "Username or email");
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

    progress.setId("login-progress");
    progress.setAccessibleText("Logging in");
    progress.setMaxSize(20, 20);
    progress.setVisible(false);
    HBox progressRow = new HBox(progress);
    progressRow.setAlignment(Pos.CENTER);
    progressRow.managedProperty().bind(progress.visibleProperty());

    VBox form = new VBox(18, heading,
        fieldGroup("Username or email", identifierInput),
        fieldGroup("Password", passwordInput), loginButton, progressRow, signup, errorLabel);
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
    setSubmitting(false);
  }

  /**
   * Supplies the callback receiving locally validated inputs.
   *
   * @param callback submission callback, or null to disable submission
   */
  public void setOnSubmit(BiConsumer<String, String> callback) {
    onSubmit = callback;
    loginButton.setDisable(submitting || onSubmit == null);
  }

  /**
   * Supplies navigation to the registration page.
   *
   * @param callback navigation callback, or null to disable navigation
   */
  public void setOnSignup(Runnable callback) {
    onSignup = callback;
    signupLink.setOnAction(event -> {
      clearPassword();
      showError("");
      if (onSignup != null) {
        onSignup.run();
      }
    });
    signupLink.setDisable(submitting || onSignup == null);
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
    if (submitting || onSubmit == null) {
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
    onSubmit.accept(identifier, password);
  }

  /**
   * Displays an error without interpreting business state.
   *
   * @param message error text, or an empty string to clear it
   */
  public void showError(String message) {
    errorLabel.setText(message);
  }

  /** Clears the password input. */
  public void clearPassword() {
    passwordInput.clear();
  }

  /**
   * Controls whether the form accepts input or another submission and updates the button label.
   *
   * @param value whether a login request is in progress
   */
  public void setSubmitting(boolean value) {
    submitting = value;
    identifierInput.setDisable(value);
    passwordInput.setDisable(value);
    loginButton.setDisable(value || onSubmit == null);
    signupLink.setDisable(value || onSignup == null);
    loginButtonText.setText(value ? "Logging in…" : "Log in");
  }

  /**
   * Shows the progress indicator and disables the form while a login request is in progress.
   * When the request ends, hides the indicator and restores the available controls.
   *
   * @param value {@code true} while a login request is in progress, {@code false} when it ends
   */
  public void setBusy(boolean value) {
    setSubmitting(value);
    progress.setVisible(value);
  }
}
