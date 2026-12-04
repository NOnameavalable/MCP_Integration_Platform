package csc207.mcp.frameworks_and_drivers.view.content;

import java.util.Objects;
import java.util.function.Consumer;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;

/** Passive account details and API key management page. */
public final class AccountContent extends ContentView {
  private final VBox profile = new VBox(16);
  private final VBox signedOut = new VBox(16);
  private final Label heading = new Label();
  private final TextField username = value("account-username");
  private final TextField email = value("account-email");
  private final TextField userId = value("account-user-id");
  private final TextField keyId = new TextField();
  private final Label message = new Label();
  private final Button create = new Button("Create API key");
  private final Button revoke = new Button("Revoke key");
  private final Button logout = new Button("Log out");
  private final Button login = new Button("Log in");
  private Runnable onCreate;
  private Runnable onLogout;
  private Consumer<String> onRevoke;
  private boolean busy;

  /** Builds a standalone page; application actions are disabled until bound. */
  public AccountContent() {
    getStylesheets().add(Objects.requireNonNull(getClass().getResource("/styles/account.css")).toExternalForm());
    heading.getStyleClass().add("account-title");
    Label title = new Label("Account");
    title.getStyleClass().add("account-title");
    Label intro = new Label("Log in to see your profile and manage your API keys.");
    intro.setWrapText(true);
    signedOut.getChildren().addAll(title, intro, login);
    signedOut.setAlignment(Pos.CENTER);
    signedOut.setId("account-signed-out");
    Label keys = new Label("API keys");
    keys.getStyleClass().add("account-section-title");
    Label help = new Label("Create a key to connect an agent to MCP Gateway. Save it when shown; the full key cannot be displayed again.");
    help.setWrapText(true);
    keyId.setId("account-key-id");
    keyId.setPromptText("Paste the Key ID to revoke");
    keyId.textProperty().addListener((o, before, after) -> updateActions());
    revoke.setOnAction(event -> {
      if (onRevoke == null || busy || keyId.getText().isBlank()) { return; }
      Alert confirmation = new Alert(Alert.AlertType.CONFIRMATION,
          "Agents using this key will lose access. Revoke it?", ButtonType.CANCEL, ButtonType.OK);
      confirmation.setHeaderText("Revoke API key");
      if (getScene() != null) { confirmation.initOwner(getScene().getWindow()); }
      if (confirmation.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK) {
        onRevoke.accept(keyId.getText().strip());
      }
    });
    create.setOnAction(event -> { if (onCreate != null && !busy) { onCreate.run(); } });
    create.setId("account-create-key");
    revoke.setId("account-revoke-key");
    logout.setId("account-logout");
    login.setId("account-login");
    message.setId("account-message");
    message.setWrapText(true);
    Label scope = new Label("To revoke an existing key, use its Key ID saved at creation. A list of previous keys is not available here yet.");
    scope.setWrapText(true);
    scope.getStyleClass().add("account-muted");
    profile.getChildren().addAll(heading, field("Username", username), field("Email", email),
        field("Account ID", userId), new Separator(), keys, help, create,
        field("Key ID", keyId), revoke, scope, message, new Separator(), logout);
    profile.setId("account-profile");
    VBox body = new VBox(signedOut, profile);
    body.setMaxWidth(520);
    body.getStyleClass().add("account-form");
    VBox wrapper = new VBox(body);
    wrapper.setAlignment(Pos.TOP_CENTER);
    ScrollPane scroll = new ScrollPane(wrapper);
    scroll.setFitToWidth(true);
    scroll.getStyleClass().add("account-scroll");
    scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
    setFillingBodyContent(scroll);
    for (Button button : new Button[] {create, revoke, logout, login}) {
      button.getStyleClass().addAll("overlay-auth-button", "overlay-signup-button");
      button.setMinHeight(40);
    }
    setOnLogin(null);
    setOnLogout(null);
    renderProfile(null, null, null);
    updateActions();
  }

  private static TextField value(String id) {
    TextField input = new TextField();
    input.setEditable(false);
    input.setId(id);
    return input;
  }

  private static VBox field(String title, TextField input) {
    Label label = new Label(title);
    label.setLabelFor(input);
    return new VBox(6, label, input);
  }

  /** Renders session identity; null ID displays the signed-out state. */
  public void renderProfile(String id, String name, String address) {
    boolean authenticated = id != null && !id.isBlank();
    profile.setVisible(authenticated);
    profile.setManaged(authenticated);
    signedOut.setVisible(!authenticated);
    signedOut.setManaged(!authenticated);
    userId.setText(authenticated ? id : "");
    username.setText(authenticated ? name : "");
    email.setText(authenticated ? Objects.requireNonNullElse(address, "") : "");
    heading.setText(authenticated ? "Hi, " + name : "Account");
    keyId.clear();
    message.setText("");
  }

  /** Binds creation without exposing business dependencies to the view. */
  public void setOnCreateKey(Runnable callback) { onCreate = callback; updateActions(); }
  /** Binds revocation of a user-selected ID. */
  public void setOnRevokeKey(Consumer<String> callback) { onRevoke = callback; updateActions(); }
  /** Binds login navigation. */
  public void setOnLogin(Runnable callback) {
    login.setDisable(callback == null);
    login.setOnAction(event -> { if (callback != null) { callback.run(); } });
  }
  /** Binds logout. */
  public void setOnLogout(Runnable callback) {
    onLogout = callback;
    logout.setDisable(callback == null || busy);
    logout.setOnAction(event -> { if (callback != null) { callback.run(); } });
  }
  /** Displays request progress and prevents duplicate operations. */
  public void setBusy(boolean value) {
    busy = value;
    logout.setDisable(value || onLogout == null);
    keyId.setDisable(value);
    create.setText(value ? "Working…" : "Create API key");
    updateActions();
  }
  private void updateActions() {
    create.setDisable(busy || onCreate == null);
    revoke.setDisable(busy || onRevoke == null || keyId.getText().isBlank());
  }
  /** Displays safe result metadata or a failure message. */
  public void showMessage(String text) { message.setText(text); }
  /** Displays a freshly created secret once; closes without retaining it in page state. */
  public void showCreatedKey(String id, String rawKey) {
    keyId.setText(id);
    Dialog<Void> dialog = new Dialog<>();
    dialog.setTitle("API key created");
    if (getScene() != null) { dialog.initOwner(getScene().getWindow()); }
    TextField secret = new TextField(rawKey);
    secret.setEditable(false);
    TextField identifier = new TextField(id);
    identifier.setEditable(false);
    Label note = new Label("Save your API key now. You cannot view it again. Keep the Key ID for revocation.");
    note.setWrapText(true);
    dialog.getDialogPane().setContent(new VBox(12, note, field("API key", secret), field("Key ID", identifier)));
    dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
    dialog.setOnHidden(event -> { secret.clear(); identifier.clear(); });
    dialog.showAndWait();
  }
}
