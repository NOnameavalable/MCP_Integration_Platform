package csc207.mcp.frameworks_and_drivers.view.navigation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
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
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.MenuItem;
import javafx.scene.control.TextField;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.stage.Stage;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Drives the sidebar account button through its binder: log in, menu, profile, and log out. */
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
  void signedInShowsTheInitialAndAMenuThatLogsOut() throws Exception {
    fx(() -> session.login("u1", "alice", "alice@example.test"));
    fx(() -> {
      assertEquals("A", ((Label) button().getGraphic()).getText());
      button().fire();
      assertTrue(menu().isShowing(), "signed in opens the account menu");
      assertFalse(loginShown.get());
      assertEquals("Signed in as alice", menu().getItems().getFirst().getText());
      item("Log out").fire();
    });
    fx(() -> {
      assertFalse(session.isLoggedIn(), "Log out ends the session");
      assertTrue(button().getGraphic() instanceof ImageView, "the user icon is back");
      assertFalse(menu().isShowing());
    });
  }

  @Test
  void profileDialogShowsTheUser() throws Exception {
    fx(() -> {
      Dialog<Void> dialog = AccountButton.profileDialog("u1", "alice", "alice@example.test");
      Node content = dialog.getDialogPane().getContent();
      assertEquals("alice", ((TextField) content.lookup("#profile-username")).getText());
      assertEquals("alice@example.test", ((TextField) content.lookup("#profile-email")).getText());
      assertEquals("u1", ((TextField) content.lookup("#profile-user-id")).getText());
      Dialog<Void> missing = AccountButton.profileDialog("u2", "bob", null);
      assertEquals("", ((TextField) missing.getDialogPane().getContent()
          .lookup("#profile-email")).getText(), "a missing email shows as blank");
      assertNull(dialog.getHeaderText());
    });
  }

  private Button button() {
    return (Button) sidebar.getAccountButton().getChildren().getFirst();
  }

  private ContextMenu menu() {
    return sidebar.getAccountButton().menu();
  }

  private MenuItem item(String text) {
    return menu().getItems().stream().filter(item -> text.equals(item.getText())).findFirst()
        .orElseThrow();
  }

  private static void fx(Runnable action) throws Exception {
    FutureTask<Void> task = new FutureTask<>(action, null);
    Platform.runLater(task);
    task.get(15, TimeUnit.SECONDS);
  }
}
