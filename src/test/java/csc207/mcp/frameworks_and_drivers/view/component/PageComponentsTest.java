package csc207.mcp.frameworks_and_drivers.view.component;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import csc207.mcp.frameworks_and_drivers.view.FxToolkit;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import javafx.application.Platform;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Checks the page header and the signed-out prompt shared by the dashboard pages. */
class PageComponentsTest {

  @BeforeAll
  static void startToolkit() {
    FxToolkit.start();
  }

  @Test
  void headerShowsTitleAndReplacesActions() throws Exception {
    fx(() -> {
      Button refresh = new Button("Refresh");
      PageHeader header = new PageHeader("Usage", "Tool calls.", refresh);
      assertTrue(header.lookupAll(".page-title").stream()
          .anyMatch(node -> "Usage".equals(((Label) node).getText())));
      HBox actions = (HBox) header.getChildren().get(1);
      assertEquals(1, actions.getChildren().size());
      assertTrue(actions.getChildren().contains(refresh));
      header.setActions();
      assertTrue(actions.getChildren().isEmpty(), "actions can be cleared");
    });
  }

  @Test
  void signedOutPaneUsesThePrefixAndRunsTheCallback() throws Exception {
    AtomicBoolean ran = new AtomicBoolean();
    fx(() -> {
      SignedOutPane pane = new SignedOutPane("/icons/lucide/lock.png", "Log in", "Text.", "kit-");
      assertEquals("kit-signed-out", pane.getId());
      Button login = (Button) pane.lookup("#kit-login");
      assertNotNull(login);
      assertTrue(login.isDisabled(), "disabled until a callback is bound");
      pane.setOnLogin(() -> ran.set(true));
      assertFalse(login.isDisabled());
      login.fire();
    });
    assertTrue(ran.get());
  }

  private static void fx(Runnable action) throws Exception {
    FutureTask<Void> task = new FutureTask<>(action, null);
    Platform.runLater(task);
    task.get(15, TimeUnit.SECONDS);
  }
}
