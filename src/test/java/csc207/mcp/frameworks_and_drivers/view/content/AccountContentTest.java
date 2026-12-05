package csc207.mcp.frameworks_and_drivers.view.content;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import csc207.mcp.app.binding.AccountPageBinder;
import csc207.mcp.frameworks_and_drivers.view.FxToolkit;
import csc207.mcp.interface_adapter.Session;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.stage.Stage;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Drives the real account page through its binder: profile, log out, and the log-in prompt. */
class AccountContentTest {
    private final Session session = new Session();
    private final AtomicBoolean loginShown = new AtomicBoolean();
    private AccountContent view;
    private Stage stage;

    @BeforeAll
    static void startToolkit() {
        FxToolkit.start();
    }

    @BeforeEach
    void showPage() throws Exception {
        fx(() -> {
            view = new AccountContent();
            new AccountPageBinder(view, session, () -> loginShown.set(true)).bind();
            stage = new Stage();
            stage.setScene(new Scene(new BorderPane(view), 900, 700));
            stage.show();
        });
    }

    @AfterEach
    void closePage() {
        Platform.runLater(() -> {
            if (stage != null) {
                stage.close();
            }
        });
    }

    @Test
    void signedOutUsersSeeOnlyTheLogInPrompt() throws Exception {
        fx(() -> {
            assertTrue(shown("signed-out"));
            assertFalse(shown("signed-in"));
            ((Button) node("login")).fire();
            assertTrue(loginShown.get(), "the log in button navigates to the login page");
        });
    }

    @Test
    void signedInPageShowsTheProfileReadOnly() throws Exception {
        fx(() -> session.login("u1", "alice", "alice@example.test"));
        fx(() -> {
            assertTrue(shown("signed-in"));
            assertFalse(shown("signed-out"));
            assertEquals("Hi, alice", ((Label) node("heading")).getText());
            assertEquals("alice", field("username").getText());
            assertEquals("alice@example.test", field("email").getText());
            assertEquals("u1", field("user-id").getText());
            for (String id : new String[] {"username", "email", "user-id"}) {
                assertFalse(field(id).isEditable(), id + " is read-only");
            }
        });
    }

    @Test
    void logOutEndsTheSessionAndShowsThePrompt() throws Exception {
        fx(() -> session.login("u1", "alice", "alice@example.test"));
        fx(() -> ((Button) node("logout")).fire());
        fx(() -> {
            assertFalse(session.isLoggedIn(), "log out ends the session");
            assertTrue(shown("signed-out"), "the log-in prompt is shown again");
            assertTrue(field("username").getText().isEmpty()
                    && field("email").getText().isEmpty()
                    && field("user-id").getText().isEmpty(), "the profile is cleared");
        });
    }

    @Test
    void missingDisplayNameDoesNotAppearAsNull() throws Exception {
        fx(() -> {
            for (String name : new String[] {null, "", "   "}) {
                view.renderProfile("u1", name, null);
                assertEquals("Account", ((Label) node("heading")).getText());
                assertEquals("You are logged in on this device.",
                        ((Label) node("signed-in-as")).getText());
            }
        });
    }

    @Test
    void apiKeysAreNotOnThisPage() throws Exception {
        fx(() -> session.login("u1", "alice", "alice@example.test"));
        fx(() -> {
            view.applyCss();
            assertNull(view.lookup("#api-key-card"), "API keys are on the MCP Gateway page");
        });
    }

    private static void fx(Runnable action) throws Exception {
        FutureTask<Void> task = new FutureTask<>(action, null);
        Platform.runLater(task);
        task.get(15, TimeUnit.SECONDS);
    }

    /** Looks up a page node; applying CSS first creates the scroll pane skin that holds it. */
    private Node node(String id) {
        view.applyCss();
        return view.lookup("#account-" + id);
    }

    private TextField field(String id) {
        return (TextField) node(id);
    }

    private boolean shown(String id) {
        return node(id).isVisible();
    }
}
