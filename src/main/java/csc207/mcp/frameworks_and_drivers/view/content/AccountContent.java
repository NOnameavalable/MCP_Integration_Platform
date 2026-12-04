package csc207.mcp.frameworks_and_drivers.view.content;

import csc207.mcp.interface_adapter.account.AccountViewModel;
import java.util.Objects;
import java.util.function.Consumer;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Separator;
import javafx.scene.control.TextField;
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
  private final Label metadata = new Label();
  private final Button create = new Button("Create API key");
  private final Button revoke = new Button("Revoke key");
  private final Button login = new Button("Log in");
  private Runnable onCreate;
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
    login.setId("account-login");
    message.setId("account-message");
    message.setWrapText(true);
    Label scope = new Label("To revoke an existing key, use its Key ID saved at creation. Keep this identifier with your saved key.");
    scope.setWrapText(true);
    scope.getStyleClass().add("account-muted");
    profile.getChildren().addAll(heading, field("Username", username), field("Email", email),
        field("Account ID", userId), new Separator(), keys, help, create,
        field("Key ID", keyId), revoke, scope, metadata, message);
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
    for (Button button : new Button[] {create, revoke, login}) {
      button.getStyleClass().add("account-button");
      button.setMinHeight(40);
    }
    create.getStyleClass().add("account-primary");
    login.getStyleClass().add("account-primary");
    revoke.getStyleClass().add("account-danger");
    metadata.setId("account-key-metadata");
    metadata.setWrapText(true);
    setOnLogin(null);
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
    metadata.setText("");
  }

  /** Renders the complete account snapshot; all user-facing wording stays in the view. */
  public void render(AccountViewModel.State state) {
    if (!Objects.equals(userId.getText(), Objects.requireNonNullElse(state.userId(), ""))) {
      renderProfile(state.userId(), state.username(), state.email());
    }
    setBusy(state.operation() != AccountViewModel.Operation.IDLE);
    create.setText(state.operation() == AccountViewModel.Operation.CREATING
        ? "Creating key…" : "Create API key");
    revoke.setText(state.operation() == AccountViewModel.Operation.REVOKING
        ? "Revoking key…" : "Revoke key");
    metadata.setText(state.createdAt() == null ? ""
        : "Latest created key: " + state.displayPrefix() + "…\nKey ID: " + state.keyId()
            + "\nCreated: " + state.createdAt());
    showMessage(switch (state.outcome()) {
      case NONE -> "";
      case CREATED -> "API key created. Save the secret before closing the dialog.";
      case REVOKED -> "API key revoked.";
      case ALREADY_REVOKED -> "This API key was already revoked.";
      case ERROR -> state.error();
    });
    if (state.outcome() == AccountViewModel.Outcome.REVOKED
        || state.outcome() == AccountViewModel.Outcome.ALREADY_REVOKED) {
      keyId.clear();
    }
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
  /** Displays request progress and prevents duplicate operations. */
  public void setBusy(boolean value) {
    busy = value;
    keyId.setDisable(value);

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
