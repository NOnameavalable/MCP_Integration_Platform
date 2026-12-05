package csc207.mcp.frameworks_and_drivers.view.content;

import java.time.Instant;
import java.util.function.Consumer;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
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
        help.getStyleClass().add("gateway-muted");
        help.setWrapText(true);

        create.setId("api-key-create");
        create.getStyleClass().addAll("gateway-button", "gateway-primary");
        create.setOnAction(event -> {
            if (onCreate != null && !busy) {
                onCreate.run();
            }
        });

        keyId.setId("api-key-id");
        keyId.setPromptText("Paste the Key ID to revoke");
        keyId.getStyleClass().add("gateway-code-field");
        keyId.textProperty().addListener((observable, before, after) -> updateActions());
        HBox.setHgrow(keyId, Priority.ALWAYS);
        revoke.setId("api-key-revoke");
        revoke.getStyleClass().addAll("gateway-button", "gateway-danger");
        revoke.setOnAction(event -> confirmRevoke());
        HBox revokeRow = new HBox(10, keyId, revoke);
        revokeRow.setAlignment(Pos.CENTER_LEFT);

        metadata.setId("api-key-metadata");
        metadata.getStyleClass().add("gateway-muted");
        metadata.setWrapText(true);
        message.setId("api-key-message");
        message.setWrapText(true);

        getChildren().add(DashboardLayout.card("API keys", null,
                help, create, revokeRow, metadata, message));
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
        if (getScene() != null) {
            dialog.initOwner(getScene().getWindow());
        }
        DashboardLayout.addStylesheet(dialog.getDialogPane());
        TextField secret = readOnlyField(rawKey);
        secret.setId("api-key-dialog-secret");
        TextField identifier = readOnlyField(id);
        identifier.setId("api-key-dialog-identifier");
        TextArea command = new TextArea(McpGatewayContent.claudeCodeCommand(endpoint, rawKey));
        command.setId("api-key-dialog-command");
        command.setEditable(false);
        command.setWrapText(true);
        command.setPrefRowCount(3);
        command.getStyleClass().add("gateway-snippet");
        Button copyCommand = new Button("Copy");
        copyCommand.setId("api-key-dialog-copy-command");
        DashboardLayout.wireCopy(copyCommand, command::getText);

        Label note = new Label("Save your API key now. You cannot view it again. "
                + "Keep the Key ID if you may want to revoke the key later.");
        note.setWrapText(true);
        dialog.getDialogPane().setContent(new VBox(12, note,
                copyableField("API key", secret, "api-key-dialog-copy-key"),
                copyableField("Key ID", identifier, "api-key-dialog-copy-id"),
                commandField(command, copyCommand)));
        dialog.getDialogPane().setPrefWidth(560);
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
        ((Button) dialog.getDialogPane().lookupButton(ButtonType.CLOSE)).setText("Close");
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
                ButtonType.CANCEL, ButtonType.OK);
        confirmation.setTitle("Confirm revocation");
        confirmation.setHeaderText("Revoke API key");
        ((Button) confirmation.getDialogPane().lookupButton(ButtonType.CANCEL)).setText("Cancel");
        ((Button) confirmation.getDialogPane().lookupButton(ButtonType.OK)).setText("OK");
        if (getScene() != null) {
            confirmation.initOwner(getScene().getWindow());
        }
        if (confirmation.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK) {
            onRevoke.accept(keyId.getText().strip());
        }
    }

    private void updateActions() {
        create.setDisable(busy || onCreate == null);
        revoke.setDisable(busy || onRevoke == null || keyId.getText().isBlank());
    }

    private static TextField readOnlyField(String text) {
        TextField field = new TextField(text);
        field.setEditable(false);
        field.getStyleClass().add("gateway-code-field");
        return field;
    }

    private static VBox copyableField(String title, TextField input, String copyId) {
        Label label = new Label(title);
        label.getStyleClass().add("gateway-snippet-title");
        label.setLabelFor(input);
        Button copy = new Button("Copy");
        copy.setId(copyId);
        copy.setAccessibleText("Copy " + title);
        DashboardLayout.wireCopy(copy, input::getText);
        HBox row = new HBox(10, input, copy);
        row.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(input, Priority.ALWAYS);
        return new VBox(6, label, row);
    }

    private static VBox commandField(TextArea command, Button copy) {
        Label label = new Label("Claude Code");
        label.getStyleClass().add("gateway-snippet-title");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox top = new HBox(8, label, spacer, copy);
        top.setAlignment(Pos.CENTER_LEFT);
        return new VBox(6, top, command);
    }
}
