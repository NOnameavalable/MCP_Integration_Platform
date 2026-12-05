package csc207.mcp.frameworks_and_drivers.view.content;

import java.util.Objects;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Window;

/**
 * Passive registration form using the shared {@link ContentView} panel.
 */
public final class SignupContent extends ContentView {
  private final TextField username = new TextField();
  private final TextField email = new TextField();
  private final PasswordField password = new PasswordField();
  private final PasswordField repeatPassword = new PasswordField();
  private final Label message = new Label();
  private final Button submit = new Button("Create account");
  private final BooleanProperty busy = new SimpleBooleanProperty(false);
  private final ObjectProperty<SubmitHandler> onSubmit = new SimpleObjectProperty<>();
  private final ObjectProperty<Runnable> onLogin = new SimpleObjectProperty<>();

  /**
   * Constructs a standalone signup form with submission disabled until a callback is supplied.
   */
  public SignupContent() {
    getStylesheets().add(Objects.requireNonNull(
        getClass().getResource("/styles/signup.css")).toExternalForm());

    Label title = new Label("Create your account");
    title.getStyleClass().add("signup-title");
    Label subtitle = new Label("Your MCP kit. Your keys. One place.");
    subtitle.getStyleClass().add("signup-subtitle");
    subtitle.setWrapText(true);
    username.setId("signup-username");
    email.setId("signup-email");
    password.setId("signup-password");
    repeatPassword.setId("signup-repeat-password");
    username.setPromptText("Choose a username");
    email.setPromptText("you@example.com");
    password.setPromptText("Enter a password");
    repeatPassword.setPromptText("Enter your password again");

    message.setId("signup-message");
    message.getStyleClass().add("signup-message");
    message.setWrapText(true);
    message.managedProperty().bind(message.textProperty().isNotEmpty());
    message.visibleProperty().bind(message.managedProperty());
    message.setMaxWidth(Double.MAX_VALUE);
    submit.setId("signup-submit");
    submit.setMaxWidth(Double.MAX_VALUE);
    submit.setMinHeight(46);
    submit.disableProperty().bind(busy.or(onSubmit.isNull()));
    submit.textProperty().bind(javafx.beans.binding.Bindings.when(busy)
        .then("Creating account…").otherwise("Create account"));
    submit.setOnAction(event -> submit());
    repeatPassword.setOnAction(event -> submit());

    Button login = new Button("Log in");
    login.setId("signup-login");
    login.disableProperty().bind(busy.or(onLogin.isNull()));
    login.setOnAction(event -> {
      if (busy.get() || onLogin.get() == null) {
        return;
      }
      clearPasswords();
      message.setText("");
      onLogin.get().run();
    });
    HBox loginRow = new HBox(4, new Label("Already have an account?"), login);
    loginRow.setAlignment(Pos.CENTER);
    ProgressIndicator progress = new ProgressIndicator();
    progress.setMaxSize(20, 20);
    progress.visibleProperty().bind(busy);
    progress.managedProperty().bind(busy);
    HBox progressRow = new HBox(progress);
    progressRow.setAlignment(Pos.CENTER);

    progressRow.managedProperty().bind(busy);
    VBox form = new VBox(14, title, subtitle,
        field("Username", username), field("Email", email),
        field("Password", password), field("Confirm password", repeatPassword),
        message, submit, progressRow, loginRow);
    form.getStyleClass().add("signup-form");
    form.setMinWidth(0);
    form.setMaxWidth(330);
    form.setMaxHeight(USE_PREF_SIZE);
    StackPane wrapper = new StackPane(form);
    wrapper.getStyleClass().add("signup-wrapper");
    ScrollPane scroll = new ScrollPane(wrapper);
    scroll.setFitToWidth(true);
    scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
    scroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
    scroll.getStyleClass().add("signup-scroll");
    scroll.setMinSize(0, 0);
    scroll.viewportBoundsProperty().addListener((observable, before, bounds) ->
        wrapper.setMinHeight(bounds.getHeight()));
    setFillingBodyContent(scroll);

    for (TextField field : new TextField[] {username, email, password, repeatPassword}) {
      field.disableProperty().bind(busy);
    }
    // Leaving through the sidebar must not leave password fields populated.
    parentProperty().addListener((observable, oldParent, newParent) -> {
      if (newParent == null) {
        clearPasswords();
      }
    });
  }

  private VBox field(String text, TextField input) {
    Label label = new Label(text);
    label.setLabelFor(input);
    label.getStyleClass().add("signup-field-label");
    input.getStyleClass().add("signup-input");
    input.setMinWidth(0);
    input.setMinHeight(46);
    input.setMaxWidth(Double.MAX_VALUE);
    return new VBox(6, label, input);
  }

  private void submit() {
    if (busy.get() || onSubmit.get() == null) {
      return;
    }
    message.setText("");
    onSubmit.get().submit(username.getText(), email.getText(), password.getText(),
        repeatPassword.getText());
  }

  /**
   * Supplies the callback receiving the four input values without business validation.
   *
   * @param callback submission callback, or null to disable submission
   */
  public void setOnSubmit(SubmitHandler callback) {
    onSubmit.set(callback);
  }

  /**
   * Supplies navigation to the login page.
   *
   * @param callback navigation callback, or null to disable navigation
   */
  public void setOnLogin(Runnable callback) {
    onLogin.set(callback);
  }

  /**
   * Updates input availability, progress visibility, and the submission button label.
   *
   * @param value whether a registration request is in progress
   */
  public void setBusy(boolean value) {
    busy.set(value);
  }

  /**
   * Displays a message without interpreting business state.
   *
   * @param text message text, or an empty string to clear it
   */
  public void showMessage(String text) {
    message.setText(text);
  }

  /**
   * Shows a confirmation after an account has been created.
   *
   * @param owner window that owns the confirmation dialog
   * @param registeredUsername username for the new account
   */
  public void showAccountCreated(Window owner, String registeredUsername) {
    Alert confirmation = new Alert(Alert.AlertType.INFORMATION);
    confirmation.initOwner(owner);
    confirmation.setTitle("Account created");
    confirmation.setHeaderText("Welcome, " + registeredUsername + "!");
    confirmation.setContentText("You can now log in with your username or email.");
    confirmation.getDialogPane().getStylesheets().add(Objects.requireNonNull(
        getClass().getResource("/styles/signup.css")).toExternalForm());
    confirmation.getDialogPane().getStyleClass().add("signup-confirmation");
    confirmation.getDialogPane().setPrefWidth(460);
    confirmation.setGraphic(null);
    Button ok = (Button) confirmation.getDialogPane().lookupButton(ButtonType.OK);
    ok.setText("OK");
    confirmation.show();
  }

  /** Clears both password inputs. */
  public void clearPasswords() {
    password.clear();
    repeatPassword.clear();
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
