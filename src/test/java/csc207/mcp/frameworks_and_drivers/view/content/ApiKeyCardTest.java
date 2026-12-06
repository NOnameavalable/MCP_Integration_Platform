package csc207.mcp.frameworks_and_drivers.view.content;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import csc207.mcp.app.CreateApiKeyFactory;
import csc207.mcp.app.RevokeApiKeyFactory;
import csc207.mcp.app.binding.ApiKeyBinder;
import csc207.mcp.entity.ApiKey;
import csc207.mcp.frameworks_and_drivers.view.FxToolkit;
import csc207.mcp.interface_adapter.Session;
import csc207.mcp.interface_adapter.create_api_key.CreateApiKeyViewModel;
import csc207.mcp.interface_adapter.notice.NoticeViewModel;
import csc207.mcp.interface_adapter.revoke_api_key.RevokeApiKeyViewModel;
import csc207.mcp.use_case.revoke_api_key.RevokeApiKeyDataAccessInterface;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.FutureTask;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.DialogPane;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.stage.Stage;
import javafx.stage.Window;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The real API key card and binder with factory-assembled use cases and an in-memory key store. */
class ApiKeyCardTest {
    private static final String ENDPOINT = "https://gateway.example.test/mcp";

    private static ApiKeyCard view;
    private static Stage stage;
    /** The last confirmation dialog the test answered, as "title | button labels". */
    private static final AtomicReference<String> lastConfirmation = new AtomicReference<>();

    @BeforeAll
    static void startToolkit() {
        FxToolkit.start();
    }

    @Test
    void createsAndRevokesKeys() throws Exception {
        AtomicReference<Runnable> queued = new AtomicReference<>();
        AtomicReference<ApiKey> saved = new AtomicReference<>();
        AtomicBoolean failCreate = new AtomicBoolean(true);
        AtomicBoolean failRevoke = new AtomicBoolean(false);
        AtomicBoolean reject = new AtomicBoolean(false);
        AtomicInteger saves = new AtomicInteger();
        AtomicInteger revokes = new AtomicInteger();
        Session session = new Session();
        CreateApiKeyViewModel creation = new CreateApiKeyViewModel();
        RevokeApiKeyViewModel revocation = new RevokeApiKeyViewModel();
        NoticeViewModel notices = new NoticeViewModel(Runnable::run);
        List<String> toasts = new CopyOnWriteArrayList<>();
        notices.setListener(notice -> toasts.add(notice.title()));
        try {
            fx(() -> {
                view = new ApiKeyCard();
                view.setEndpoint(ENDPOINT);
                stage = new Stage();
                stage.setScene(new Scene(new BorderPane(view), 800, 600));
                stage.show();
                view.applyCss();
                assertTrue(button("create").isDisabled(), "a standalone card has no create action");
                var create = CreateApiKeyFactory.create(key -> {
                    assertTrue(!Platform.isFxApplicationThread(), "save runs off the UI thread");
                    if (failCreate.get()) {
                        throw new IllegalStateException("private details");
                    }
                    saved.set(key);
                    saves.incrementAndGet();
                }, creation, notices, Platform::runLater);
                var revoke = RevokeApiKeyFactory.create(new RevokeApiKeyDataAccessInterface() {
                    @Override
                    public Optional<ApiKey> findById(String id) {
                        if (failRevoke.get()) {
                            throw new IllegalStateException("private lookup");
                        }
                        return Optional.ofNullable(saved.get())
                                .filter(key -> key.getKeyId().equals(id));
                    }

                    @Override
                    public void revoke(String id, String owner) {
                        assertTrue(!Platform.isFxApplicationThread(), "revoke runs off the UI thread");
                        assertTrue(saved.get().belongsTo(owner), "revoke uses the session owner");
                        saved.get().revoke(Instant.now());
                        revokes.incrementAndGet();
                    }
                }, revocation, notices, Platform::runLater);
                new ApiKeyBinder(view, session, create.controller(),
                        revoke.controller(), creation, revocation, create.onRequestFailure(),
                        revoke.onRequestFailure(), task -> {
                            if (reject.get()) {
                                throw new RejectedExecutionException();
                            }
                            assertTrue(queued.compareAndSet(null, task), "only one pending request");
                        }).bind();
                session.login("u1", "alice", "alice@example.test");
                button("create").fire();
                assertEquals("Creating key…", button("create").getText(), "create busy label");
                assertEquals("Revoke key", button("revoke").getText(), "create does not relabel revoke");
                button("create").fire();
            });
            queued.getAndSet(null).run();
            fx(() -> {
                assertTrue(message().isEmpty(), "the card shows no inline error");
                assertEquals("Something went wrong", lastToast(toasts),
                        "the creation error is shown as a toast");
                assertTrue(!message().contains("private"), "internal failures are sanitized");
                assertTrue(!button("create").isDisabled(), "a failure restores the controls");
                failCreate.set(false);
                button("create").fire();
            });
            queued.getAndSet(null).run();
            fx(() -> {
                assertEquals(1, saves.get(), "the use case persisted one key");
                String metadata = metadata();
                assertTrue(metadata.contains(saved.get().getDisplayPrefix()), "safe prefix rendered");
                assertTrue(metadata.contains(saved.get().getCreatedAt().toString()),
                        "timestamp rendered");
                assertTrue(input().getText().isEmpty(), "creation does not select a key to revoke");
                assertTrue(button("revoke").isDisabled(), "creation does not enable revoke");
                boolean sawDialog = false;
                for (Window window : List.copyOf(Window.getWindows())) {
                    if (window != stage && dialogPane(window) instanceof DialogPane pane) {
                        sawDialog = true;
                        assertEquals(2, pane.getContent().lookupAll(".text-field").size(),
                                "the one-time dialog shows the secret and the key ID");
                        TextArea command = (TextArea) pane.lookup("#api-key-dialog-command");
                        assertTrue(command.getText().startsWith(
                                "claude mcp add --transport http mcp-relay " + ENDPOINT),
                                "the command points at the gateway");
                        assertTrue(command.getText().matches(
                                ".*Authorization: Bearer mcp_[^<>\"]+\".*"),
                                "the command contains the real key, not the placeholder");
                        for (String copy : List.of("key", "id", "command")) {
                            assertTrue(pane.lookup("#api-key-dialog-copy-" + copy) != null,
                                    "the dialog has a Copy button for the " + copy);
                        }
                        Button close = (Button) pane.lookupButton(ApiKeyCard.CLOSE);
                        assertEquals("Close", close.getText(), "the close label is English");
                        assertTrue(pane.getStyleClass().contains("app-dialog"),
                                "the dialog uses the app's dialog style");
                        close.fire();
                        for (var node : pane.getContent().lookupAll(".text-field")) {
                            assertTrue(((TextField) node).getText().isEmpty(),
                                    "the dialog releases the secret and ID");
                        }
                        assertTrue(command.getText().isEmpty(), "the dialog releases the command");
                    }
                }
                assertTrue(sawDialog, "creating a key opens the one-time dialog");
            });
            // A new step, so the closed one-time dialog's nested event loop can end before the
            // revoke confirmation starts its own.
            fx(() -> {
                // The presenter publishes this once the one-time dialog has closed.
                assertEquals("API key created", lastToast(toasts), "creation is shown as a toast");
                confirmRevoke(saved.get().getKeyId(), false);
                assertTrue(queued.get() == null, "cancel does not invoke the use case");
                assertEquals("Revoke API key | Cancel OK", lastConfirmation.get(),
                        "the revoke confirmation has an English title and buttons");
                confirmRevoke(saved.get().getKeyId(), true);
                assertEquals("Revoking key…", button("revoke").getText(), "revoke busy label");
                assertEquals("Create API key", button("create").getText(),
                        "revoke does not relabel create");
            });
            queued.getAndSet(null).run();
            fx(() -> {
                assertTrue(revokes.get() == 1 && !saved.get().isActive(),
                        "the real revoke use case updates the store");
                assertEquals("API key revoked", lastToast(toasts),
                        "the revocation result is shown as a toast");
                assertTrue(input().getText().isEmpty(), "revoking clears the key ID");
                confirmRevoke(saved.get().getKeyId(), true);
            });
            queued.getAndSet(null).run();
            fx(() -> {
                assertEquals("Already revoked", lastToast(toasts),
                        "an already-revoked key is reported distinctly");
                assertEquals(1, revokes.get(), "a repeated revoke does not write twice");
                failRevoke.set(true);
                confirmRevoke(saved.get().getKeyId(), true);
            });
            queued.getAndSet(null).run();
            fx(() -> {
                assertTrue(!revocation.getState().isSuccessful(), "the failure uses the revoke model");
                assertTrue(creation.getState().isSuccessful(),
                        "a revoke failure leaves the creation result intact");
                assertTrue(!message().contains("private"), "lookup failures are sanitized");
                reject.set(true);
                confirmRevoke(saved.get().getKeyId(), true);
            });
            fx(() -> {
                assertEquals(revocation.getState().getErrorMessage(), message(),
                        "a rejected revoke displays the revoke error");
                assertTrue(!button("create").isDisabled(), "a rejected request restores controls");
                reject.set(false);
                button("create").fire();
                ((Task<?>) queued.getAndSet(null)).cancel();
            });
            fx(() -> {
                assertTrue(!button("create").isDisabled(), "a cancelled task restores controls");
                input().setText("k-typed");
                session.logout();
                assertTrue(metadata().isEmpty() && message().isEmpty() && input().getText().isEmpty(),
                        "logging out clears what the card shows");
            });
        } finally {
            // Not awaited: a failure above may leave the UI thread busy, and waiting here would
            // replace that failure with a timeout.
            Platform.runLater(() -> {
                if (stage != null) {
                    stage.close();
                }
            });
        }
    }

    // ====== Helpers ======

    private static void fx(Runnable action) throws Exception {
        FutureTask<Void> task = new FutureTask<>(action, null);
        Platform.runLater(task);
        task.get(15, TimeUnit.SECONDS);
    }

    private static String lastToast(List<String> toasts) {
        return toasts.isEmpty() ? "" : toasts.get(toasts.size() - 1);
    }

    private static Button button(String id) {
        return (Button) view.lookup("#api-key-" + id);
    }

    private static TextField input() {
        return (TextField) view.lookup("#api-key-id");
    }

    private static String message() {
        return ((Label) view.lookup("#api-key-message")).getText();
    }

    private static String metadata() {
        return ((Label) view.lookup("#api-key-metadata")).getText();
    }

    private static void confirmRevoke(String id, boolean accept) {
        input().setText(id);
        answerDialog(accept ? ApiKeyCard.CONFIRM_REVOKE : ApiKeyCard.CANCEL);
        button("revoke").fire();
    }

    /**
     * Clicks a button in the confirmation dialog once it is showing. The dialog blocks in
     * showAndWait and its window appears only after native events, so a single runLater can run
     * too early and leave it open forever; this checks every 50 ms for up to 10 seconds instead.
     */
    private static void answerDialog(ButtonType choice) {
        Thread.ofVirtual().start(() -> {
            AtomicBoolean clicked = new AtomicBoolean();
            for (int attempt = 0; attempt < 200 && !clicked.get(); attempt++) {
                try {
                    Thread.sleep(50);
                } catch (InterruptedException interrupted) {
                    return;
                }
                Platform.runLater(() -> {
                    for (Window window : List.copyOf(Window.getWindows())) {
                        if (!clicked.get() && window != stage && window.isShowing()
                                && dialogPane(window) instanceof DialogPane pane
                                && pane.lookupButton(choice) instanceof Button choiceButton) {
                            clicked.set(true);
                            lastConfirmation.set(describe((Stage) window, pane));
                            choiceButton.fire();
                        }
                    }
                });
            }
        });
    }

    /** Summarizes a dialog as "title | button labels" so a test can check its wording. */
    private static String describe(Stage window, DialogPane pane) {
        StringBuilder text = new StringBuilder(window.getTitle()).append(" |");
        for (ButtonType type : pane.getButtonTypes()) {
            text.append(' ').append(((Button) pane.lookupButton(type)).getText());
        }
        return text.toString();
    }

    /** Finds a dialog's pane; JavaFX may wrap it, so it is not always the scene root. */
    private static DialogPane dialogPane(Window window) {
        if (window.getScene() == null) {
            return null;
        }
        Parent root = window.getScene().getRoot();
        return root instanceof DialogPane pane ? pane
                : root.lookup(".dialog-pane") instanceof DialogPane pane ? pane : null;
    }
}
