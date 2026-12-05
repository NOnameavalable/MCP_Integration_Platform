package csc207.mcp.frameworks_and_drivers.view.content;

import static org.junit.jupiter.api.Assertions.assertTrue;

import csc207.mcp.app.CreateApiKeyFactory;
import csc207.mcp.app.RevokeApiKeyFactory;
import csc207.mcp.app.binding.AccountPageBinder;
import csc207.mcp.entity.ApiKey;
import csc207.mcp.interface_adapter.Session;
import csc207.mcp.interface_adapter.create_api_key.CreateApiKeyViewModel;
import csc207.mcp.interface_adapter.revoke_api_key.RevokeApiKeyViewModel;
import csc207.mcp.use_case.revoke_api_key.RevokeApiKeyDataAccessInterface;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.DialogPane;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.stage.Stage;
import javafx.stage.Window;
import csc207.mcp.frameworks_and_drivers.view.FxToolkit;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Real page and factory-assembled use cases with an isolated in-memory key store. */
class AccountContentTest {
  private static AccountContent view;
  private static Stage stage;

  private static void fx(Runnable action) throws Exception {
    FutureTask<Void> task = new FutureTask<>(action, null);
    Platform.runLater(task);
    task.get(15, TimeUnit.SECONDS);
  }
  private static Button button(String id) { return (Button) view.lookup("#account-" + id); }
  private static TextField input(String id) { return (TextField) view.lookup("#account-" + id); }
  private static String message() { return ((Label) view.lookup("#account-message")).getText(); }
  private static void confirmRevoke(String id, boolean accept) {
    input("key-id").setText(id);
    answerDialog(accept ? ButtonType.OK : ButtonType.CANCEL);
    button("revoke-key").fire();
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
              choiceButton.fire();
            }
          }
        });
      }
    });
  }
  /** Finds a dialog's pane; JavaFX may wrap it, so it is not always the scene root. */
  private static DialogPane dialogPane(Window window) {
    if (window.getScene() == null) {
      return null;
    }
    javafx.scene.Parent root = window.getScene().getRoot();
    return root instanceof DialogPane pane ? pane
        : root.lookup(".dialog-pane") instanceof DialogPane pane ? pane : null;
  }
  private static void screenshot() {
    String path = System.getProperty("account.screenshot");
    if (path == null) { return; }
    view.applyCss(); view.layout();
    var image = view.snapshot(null, null);
    int w = (int) image.getWidth(); int h = (int) image.getHeight();
    var png = new java.awt.image.BufferedImage(w, h, java.awt.image.BufferedImage.TYPE_INT_ARGB);
    int[] pixels = new int[w * h];
    image.getPixelReader().getPixels(0, 0, w, h, javafx.scene.image.PixelFormat.getIntArgbInstance(), pixels, 0, w);
    png.setRGB(0, 0, w, h, pixels, 0, w);
    try { javax.imageio.ImageIO.write(png, "png", new java.io.File(path)); }
    catch (java.io.IOException failure) { throw new RuntimeException(failure); }
  }

  @BeforeAll
  static void startToolkit() {
    FxToolkit.start();
  }

  @Test
  void createsAndRevokesKeysThroughThePage() throws Exception {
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
    csc207.mcp.interface_adapter.notice.NoticeViewModel notices =
        new csc207.mcp.interface_adapter.notice.NoticeViewModel(Runnable::run);
    List<String> toasts = new java.util.concurrent.CopyOnWriteArrayList<>();
    notices.setListener(notice -> toasts.add(notice.title()));
    try {
      fx(() -> {
        view = new AccountContent(); stage = new Stage();
        stage.setScene(new Scene(view, 800, 800)); stage.setResizable(false); stage.show(); view.applyCss();
        assertTrue(button("create-key").isDisabled(), "standalone page has no create action");
        var create = CreateApiKeyFactory.create(key -> {
          assertTrue(!Platform.isFxApplicationThread(), "save runs off UI thread");
          if (failCreate.get()) { throw new IllegalStateException("private details"); }
          saved.set(key); saves.incrementAndGet();
        }, creation, notices, Platform::runLater);
        var revoke = RevokeApiKeyFactory.create(new RevokeApiKeyDataAccessInterface() {
          public Optional<ApiKey> findById(String id) {
            if (failRevoke.get()) { throw new IllegalStateException("private lookup"); }
            return Optional.ofNullable(saved.get()).filter(key -> key.getKeyId().equals(id));
          }
          public void revoke(String id, String owner) {
            assertTrue(!Platform.isFxApplicationThread(), "revoke runs off UI thread");
            assertTrue(saved.get().belongsTo(owner), "revoke uses session owner");
            saved.get().revoke(Instant.now()); revokes.incrementAndGet();
          }
        }, revocation, notices, Platform::runLater);
        new AccountPageBinder(view, session, () -> { }, create.controller(),
            revoke.controller(), creation, revocation, create.onRequestFailure(),
            revoke.onRequestFailure(), task -> {
              if (reject.get()) { throw new java.util.concurrent.RejectedExecutionException(); }
              assertTrue(queued.compareAndSet(null, task), "only one pending request");
            }).bind();
        assertTrue(view.lookup("#account-signed-out").isVisible(), "signed-out page shown");
        session.login("u1", "alice", "alice@example.test");
        assertTrue(input("email").getText().equals("alice@example.test"), "profile uses session email");
        button("create-key").fire();
        assertTrue(button("create-key").getText().equals("Creating key…"), "create busy label");
        assertTrue(button("revoke-key").getText().equals("Revoke key"), "create does not relabel revoke");
        button("create-key").fire();
      });
      queued.getAndSet(null).run();
      fx(() -> {
        assertTrue(message().isEmpty() && toasts.get(toasts.size() - 1).equals("Something went wrong"),
            "creation error is shown as a toast");
        assertTrue(!message().contains("private"), "internal failure is sanitized");
        assertTrue(!button("create-key").isDisabled(), "failure restores controls");
        failCreate.set(false); button("create-key").fire();
      });
      queued.getAndSet(null).run();
      fx(() -> {
        assertTrue(saves.get() == 1, "factory use case persisted one key");
        String metadata = ((Label) view.lookup("#account-key-metadata")).getText();
        assertTrue(metadata.contains(saved.get().getDisplayPrefix()), "safe prefix rendered");
        assertTrue(metadata.contains(saved.get().getCreatedAt().toString()), "timestamp rendered");
        assertTrue(input("key-id").getText().isEmpty(), "creation does not select key for revocation");
        assertTrue(button("revoke-key").isDisabled(), "creation does not enable revoke");
        for (Window window : List.copyOf(Window.getWindows())) {
          if (window != stage && dialogPane(window) instanceof DialogPane pane) {
            assertTrue(pane.getContent().lookupAll(".text-field").size() == 2, "one-time dialog includes secret and ID");
            ((Button) pane.lookupButton(ButtonType.CLOSE)).fire();
            for (var node : pane.getContent().lookupAll(".text-field")) {
              assertTrue(((TextField) node).getText().isEmpty(), "dialog releases secret and ID");
            }
          }
        }
      });
      // A new step, so the closed one-time dialog's nested event loop can end before the
      // revoke confirmation starts its own.
      fx(() -> {
        screenshot();
        confirmRevoke(saved.get().getKeyId(), false);
        assertTrue(queued.get() == null, "cancel does not invoke use case");
        confirmRevoke(saved.get().getKeyId(), true);
        assertTrue(button("revoke-key").getText().equals("Revoking key…"), "revoke busy label");
        assertTrue(button("create-key").getText().equals("Create API key"), "revoke does not relabel create");
      });
      queued.getAndSet(null).run();
      fx(() -> {
        assertTrue(revokes.get() == 1 && !saved.get().isActive(), "real revoke use case updates store");
        assertTrue(toasts.get(toasts.size() - 1).equals("API key revoked"), "revocation result shown as a toast");
        assertTrue(input("key-id").getText().isEmpty(), "revoke clears selection");
        confirmRevoke(saved.get().getKeyId(), true);
      });
      queued.getAndSet(null).run();
      fx(() -> {
        assertTrue(toasts.get(toasts.size() - 1).equals("Already revoked"), "already-revoked state shown distinctly");
        assertTrue(revokes.get() == 1, "repeat revoke does not write twice");
        failRevoke.set(true); confirmRevoke(saved.get().getKeyId(), true);
      });
      queued.getAndSet(null).run();
      fx(() -> {
        assertTrue(!revocation.getState().isSuccessful(), "revoke failure uses revoke model");
        assertTrue(creation.getState().isSuccessful(), "revoke failure leaves creation result intact");
        assertTrue(!message().contains("private"), "lookup failure sanitized");
        reject.set(true); confirmRevoke(saved.get().getKeyId(), true);
      });
      fx(() -> {
        assertTrue(revocation.getState().getErrorMessage().equals(message()), "rejected revoke displays the revoke error");
        assertTrue(!button("create-key").isDisabled(), "rejected request restores controls");
        reject.set(false); button("create-key").fire();
        ((Task<?>) queued.getAndSet(null)).cancel();
      });
      fx(() -> {
        assertTrue(!button("create-key").isDisabled(), "cancelled task restores controls");
        session.logout();
        assertTrue(input("email").getText().isEmpty()
            && ((Label) view.lookup("#account-key-metadata")).getText().isEmpty(), "session change clears page metadata");
        assertTrue(view.lookup("#account-logout") == null, "no unscoped logout action");
        stage.close();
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
}
