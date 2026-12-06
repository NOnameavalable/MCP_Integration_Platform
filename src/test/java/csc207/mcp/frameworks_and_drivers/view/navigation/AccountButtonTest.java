package csc207.mcp.frameworks_and_drivers.view.navigation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import csc207.mcp.app.binding.AccountButtonBinder;
import csc207.mcp.frameworks_and_drivers.view.FxToolkit;
import csc207.mcp.interface_adapter.Session;
import java.util.List;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.CustomMenuItem;
import javafx.scene.control.Label;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.stage.Stage;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Drives the sidebar account button through its binder: log in and the user card. */
class AccountButtonTest {
    private final Session session = new Session();
    private final AtomicBoolean loginShown = new AtomicBoolean();
    private FixedSidebar sidebar;
    private Stage stage;

    @BeforeAll
    static void startToolkit() {
        FxToolkit.start();
    }

    @BeforeEach
    void showSidebar() throws Exception {
        fx(() -> {
            sidebar = new FixedSidebar(() -> { }, () -> { });
            new AccountButtonBinder(sidebar.getAccountButton(), session,
                    () -> loginShown.set(true)).bind();
            stage = new Stage();
            stage.setScene(new Scene(new HBox(sidebar), 300, 600));
            stage.show();
        });
    }

    @AfterEach
    void closeSidebar() {
        Platform.runLater(() -> stage.close());
    }

    @Test
    void accountButtonSitsAtTheBottomOfTheRail() throws Exception {
        fx(() -> {
            List<Node> children = sidebar.getChildren();
            assertSame(sidebar.getAccountButton(), children.getLast());
            sidebar.applyCss();
            sidebar.layout();
            double bottom = sidebar.getAccountButton().getBoundsInParent().getMaxY();
            assertTrue(bottom > sidebar.getHeight() - 40, "the button is pushed to the bottom");
        });
    }

    @Test
    void signedOutClickOpensTheLoginPage() throws Exception {
        fx(() -> {
            assertTrue(button().getGraphic() instanceof ImageView, "signed out shows the user icon");
            button().fire();
            assertTrue(loginShown.get());
            assertFalse(menu().isShowing(), "no menu while signed out");
        });
    }

    @Test
    void signedInShowsTheInitialAndAMenuWithTheUser() throws Exception {
        fx(() -> session.login("u1", "alice", "alice@example.test"));
        fx(() -> {
            assertEquals("A", ((Label) button().getGraphic()).getText());
            button().fire();
            assertTrue(menu().isShowing(), "signed in opens the account menu");
            assertFalse(loginShown.get());
            Node header = ((CustomMenuItem) menu().getItems().getFirst()).getContent();
            assertEquals("alice", ((Label) header.lookup("#account-menu-name")).getText());
            assertEquals("alice@example.test",
                    ((Label) header.lookup("#account-menu-email")).getText());
            assertEquals(1, menu().getItems().size(), "the card only shows the user");
        });
        fx(session::logout);
        fx(() -> {
            assertTrue(button().getGraphic() instanceof ImageView, "the user icon is back");
            assertFalse(menu().isShowing(), "signing out closes the menu");
        });
    }

    @Test
    void aNameStartingWithAnEmojiKeepsTheWholeEmoji() throws Exception {
        fx(() -> session.login("u2", "😀bob", ""));
        fx(() -> assertEquals("😀", ((Label) button().getGraphic()).getText()));
    }

    private Button button() {
        return (Button) sidebar.getAccountButton().getChildren().getFirst();
    }

    private ContextMenu menu() {
        return sidebar.getAccountButton().menu();
    }

    private static void fx(Runnable action) throws Exception {
        FutureTask<Void> task = new FutureTask<>(action, null);
        Platform.runLater(task);
        task.get(15, TimeUnit.SECONDS);
    }
}
