package csc207.mcp.frameworks_and_drivers.view.content;

import csc207.mcp.frameworks_and_drivers.view.component.CopyButton;
import csc207.mcp.frameworks_and_drivers.view.component.DashboardStyles;
import java.time.Instant;
import java.util.function.Consumer;
import java.util.function.Supplier;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar.ButtonData;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Control;
import javafx.scene.control.Dialog;
import javafx.scene.control.DialogPane;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

/**
 * Passive API key card: creates a key, revokes a key by its ID, and shows the latest key's
 * public details. A new key's secret is shown once in a dialog, together with a ready-to-run
 * Claude Code command, and is never kept in the card.
 */
public final class ApiKeyCard extends VBox {
    /*
     * The dialogs use their own button types: JavaFX's built-in ones (ButtonType.CLOSE, CANCEL,
     * OK) take their labels from the system language, and the rest of the app is in English.
     */
    /** Closes the one-time dialog that shows a new key. */
    static final ButtonType CLOSE = new ButtonType("Close", ButtonData.CANCEL_CLOSE);
    /** Dismisses the revoke confirmation without revoking. */
    static final ButtonType CANCEL = new ButtonType("Cancel", ButtonData.CANCEL_CLOSE);
    /** Confirms revoking the key. */
    static final ButtonType CONFIRM_REVOKE = new ButtonType("OK", ButtonData.OK_DONE);

    private final Button create = new Button("Create API key");
    private final TextField keyId = new TextField();
    private final Button revoke = new Button("Revoke key");
    private final Label metadata = new Label();
    private final Label message = new Label();
    private String endpoint;
    private Runnable onCreate;
    private Consumer<String> onRevoke;
    private boolean busy;

    /** Builds a standalone card; its actions are disabled until callbacks are bound. */
    public ApiKeyCard() {
        Label help = new Label("Create a key to connect a client to this gateway. The full key "
                + "is shown only once, so save it when it appears.");
        help.getStyleClass().add("muted");
        help.setWrapText(true);

        create.setId("api-key-create");
        create.getStyleClass().addAll("btn", "btn-primary");
        create.setOnAction(event -> {
            if (onCreate != null && !busy) {
                onCreate.run();
            }
        });

        keyId.setId("api-key-id");
        keyId.setPromptText("Paste the Key ID to revoke");
        keyId.getStyleClass().add("code-field");
        keyId.textProperty().addListener((observable, before, after) -> updateActions());
        HBox.setHgrow(keyId, Priority.ALWAYS);
        revoke.setId("api-key-revoke");
        revoke.getStyleClass().addAll("btn", "btn-danger");
        revoke.setOnAction(event -> confirmRevoke());
        HBox revokeRow = new HBox(10, keyId, revoke);
        revokeRow.setAlignment(Pos.CENTER_LEFT);

        metadata.setId("api-key-metadata");
        metadata.getStyleClass().add("muted");
        metadata.setWrapText(true);
        message.setId("api-key-message");
        message.setWrapText(true);

        Label title = new Label("API keys");
        title.getStyleClass().add("card-title");
        getChildren().addAll(title, help, create, revokeRow, metadata, message);
        getStyleClass().add("card");
        setId("api-key-card");
        setEndpoint(null);
        updateActions();
    }

    // ====== Public API ======

    /** Sets the gateway URL used in the Claude Code command shown with a new key. */
    public void setEndpoint(String endpoint) {
        this.endpoint = endpoint == null || endpoint.isBlank() ? null : endpoint;
    }

    /** Binds the create button. */
    public void setOnCreateKey(Runnable callback) {
        onCreate = callback;
        updateActions();
    }

    /** Binds revocation of the key ID the user entered, after they confirm it. */
    public void setOnRevokeKey(Consumer<String> callback) {
        onRevoke = callback;
        updateActions();
    }

    /** Relabels the buttons and blocks new requests while a request is running. */
    public void showKeyProgress(boolean creating, boolean revoking) {
        busy = creating || revoking;
        keyId.setDisable(busy);
        create.setText(creating ? "Creating key…" : "Create API key");
        revoke.setText(revoking ? "Revoking key…" : "Revoke key");
        updateActions();
    }

    /** Shows the latest created key's public details; never its secret. */
    public void showKeyMetadata(String id, String prefix, Instant createdAt) {
        metadata.setText(createdAt == null ? ""
                : "Latest created key: " + prefix + "…\nKey ID: " + id + "\nCreated: " + createdAt);
    }

    /** Shows a result or failure message. */
    public void showMessage(String text) {
        message.setText(text);
    }

    /** Clears the key ID after a successful revocation. */
    public void clearRevokeKeyId() {
        keyId.clear();
    }

    /** Clears everything the card shows, for example when the user logs out. */
    public void reset() {
        keyId.clear();
        metadata.setText("");
        message.setText("");
        showKeyProgress(false, false);
    }

    /**
     * Shows a new key's secret once, with a Claude Code command that already contains it. The
     * dialog clears its fields when it closes, so the secret is not kept on screen.
     */
    public void showCreatedKey(String id, String rawKey) {
        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle("API key created");
        dialog.setHeaderText("API key created");
        if (getScene() != null) {
            dialog.initOwner(getScene().getWindow());
        }
        TextField secret = readOnlyField(rawKey);
        TextField identifier = readOnlyField(id);
        TextArea command = new TextArea(McpGatewayContent.claudeCodeCommand(endpoint, rawKey));
        command.setId("api-key-dialog-command");
        command.setEditable(false);
        command.setWrapText(true);
        command.setPrefRowCount(3);
        command.getStyleClass().add("snippet");

        Label note = new Label("Save your API key now. You cannot view it again. "
                + "Keep the Key ID if you may want to revoke the key later.");
        note.getStyleClass().add("muted");
        note.setWrapText(true);
        VBox body = new VBox(14, note,
                snippet("API key", secret, copyButton("key", secret::getText)),
                snippet("Key ID", identifier, copyButton("id", identifier::getText)),
                snippet("Claude Code", command, copyButton("command", command::getText)));
        body.getStyleClass().add("dialog-body");
        DialogPane pane = dialog.getDialogPane();
        pane.setContent(body);
        pane.setPrefWidth(560);
        pane.getButtonTypes().add(CLOSE);
        style(pane);
        pane.lookupButton(CLOSE).getStyleClass().addAll("btn", "btn-primary");
        dialog.setOnHidden(event -> {
            secret.clear();
            identifier.clear();
            command.clear();
        });
        dialog.showAndWait();
    }

    // ====== Helpers ======

    private void confirmRevoke() {
        if (onRevoke == null || busy || keyId.getText().isBlank()) {
            return;
        }
        Alert confirmation = new Alert(Alert.AlertType.CONFIRMATION,
                "Agents using this key will lose access. Revoke it?",
                CANCEL, CONFIRM_REVOKE);
        confirmation.setTitle("Revoke API key");
        confirmation.setHeaderText("Revoke API key");
        // The default question-mark icon is Modena's, not the app's.
        confirmation.setGraphic(null);
        if (getScene() != null) {
            confirmation.initOwner(getScene().getWindow());
        }
        DialogPane pane = confirmation.getDialogPane();
        style(pane);
        pane.lookupButton(CANCEL).getStyleClass().addAll("btn", "btn-secondary");
        pane.lookupButton(CONFIRM_REVOKE).getStyleClass().addAll("btn", "btn-danger");
        if (confirmation.showAndWait().orElse(CANCEL) == CONFIRM_REVOKE) {
            onRevoke.accept(keyId.getText().strip());
        }
    }

    /** Gives a dialog the app's look instead of the default JavaFX one. */
    private static void style(DialogPane pane) {
        DashboardStyles.addTo(pane);
        pane.getStyleClass().add("app-dialog");
    }

    private static Button copyButton(String name, Supplier<String> text) {
        Button copy = new CopyButton(text);
        copy.setId("api-key-dialog-copy-" + name);
        return copy;
    }

    private void updateActions() {
        create.setDisable(busy || onCreate == null);
        revoke.setDisable(busy || onRevoke == null || keyId.getText().isBlank());
    }

    private static TextField readOnlyField(String text) {
        TextField field = new TextField(text);
        field.setEditable(false);
        field.getStyleClass().add("code-field");
        return field;
    }

    /** A titled value with its Copy button on the title row. */
    private static VBox snippet(String title, Control value, Button copy) {
        Label label = new Label(title);
        label.getStyleClass().add("snippet-title");
        label.setLabelFor(value);
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox top = new HBox(8, label, spacer, copy);
        top.setAlignment(Pos.CENTER_LEFT);
        return new VBox(6, top, value);
    }
}
