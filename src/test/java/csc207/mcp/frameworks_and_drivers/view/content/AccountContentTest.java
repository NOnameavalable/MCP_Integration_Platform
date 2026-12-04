package csc207.mcp.frameworks_and_drivers.view.content;

import csc207.mcp.app.CreateApiKeyFactory;
import csc207.mcp.app.RevokeApiKeyFactory;
import csc207.mcp.app.binding.AccountPageBinder;
import csc207.mcp.entity.ApiKey;
import csc207.mcp.interface_adapter.Session;
import csc207.mcp.interface_adapter.account.AccountViewModel;
import csc207.mcp.interface_adapter.create_api_key.CreateApiKeyViewModel;
import csc207.mcp.interface_adapter.revoke_api_key.RevokeApiKeyViewModel;
import csc207.mcp.use_case.login.LoginOutputData;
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

/** Real page and factory-assembled use cases with an isolated in-memory key store. */
public final class AccountContentTest {
  private static int checks;
  private static AccountContent view;
  private static Stage stage;

  private static void check(boolean value, String description) {
    if (!value) { throw new AssertionError(description); }
    checks++;
  }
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
    Platform.runLater(() -> {
      for (Window window : List.copyOf(Window.getWindows())) {
        if (window != stage && window.getScene().getRoot() instanceof DialogPane pane) {
          ((Button) pane.lookupButton(accept ? ButtonType.OK : ButtonType.CANCEL)).fire();
        }
      }
    });
    button("revoke-key").fire();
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

  public static void main(String[] args) throws Exception {
    Platform.startup(() -> { });
    Platform.setImplicitExit(false);
    AtomicReference<Runnable> queued = new AtomicReference<>();
    AtomicReference<ApiKey> saved = new AtomicReference<>();
    AtomicBoolean failCreate = new AtomicBoolean(true);
    AtomicBoolean failRevoke = new AtomicBoolean(false);
    AtomicBoolean reject = new AtomicBoolean(false);
    AtomicInteger saves = new AtomicInteger();
    AtomicInteger revokes = new AtomicInteger();
    Session session = new Session();
    AccountViewModel account = new AccountViewModel();
    CreateApiKeyViewModel creation = new CreateApiKeyViewModel();
    RevokeApiKeyViewModel revocation = new RevokeApiKeyViewModel();
    try {
      fx(() -> {
        view = new AccountContent(); stage = new Stage();
        stage.setScene(new Scene(view, 800, 800)); stage.setResizable(false); stage.show(); view.applyCss();
        check(button("create-key").isDisabled(), "standalone page has no create action");
        var create = CreateApiKeyFactory.create(key -> {
          check(!Platform.isFxApplicationThread(), "save runs off UI thread");
          if (failCreate.get()) { throw new IllegalStateException("private details"); }
          saved.set(key); saves.incrementAndGet();
        }, creation, Platform::runLater);
        var revoke = RevokeApiKeyFactory.create(new RevokeApiKeyDataAccessInterface() {
          public Optional<ApiKey> findById(String id) {
            if (failRevoke.get()) { throw new IllegalStateException("private lookup"); }
            return Optional.ofNullable(saved.get()).filter(key -> key.getKeyId().equals(id));
          }
          public void revoke(String id, String owner) {
            check(!Platform.isFxApplicationThread(), "revoke runs off UI thread");
            check(saved.get().belongsTo(owner), "revoke uses session owner");
            saved.get().revoke(Instant.now()); revokes.incrementAndGet();
          }
        }, revocation, Platform::runLater);
        new AccountPageBinder(view, account, session, () -> { }, create.controller(),
            revoke.controller(), creation, revocation, create.onRequestFailure(),
            revoke.onRequestFailure(), task -> {
              if (reject.get()) { throw new java.util.concurrent.RejectedExecutionException(); }
              check(queued.compareAndSet(null, task), "only one pending request");
            }).bind();
        check(view.lookup("#account-signed-out").isVisible(), "signed-out page shown");
        session.login(new LoginOutputData("u1", "alice", "alice@example.test"));
        check(input("email").getText().equals("alice@example.test"), "profile uses session email");
        button("create-key").fire();
        check(button("create-key").getText().equals("Creating key…"), "create busy label");
        check(button("revoke-key").getText().equals("Revoke key"), "create does not relabel revoke");
        button("create-key").fire();
      });
      queued.getAndSet(null).run();
      fx(() -> {
        check(account.getState().outcome() == AccountViewModel.Outcome.ERROR, "failure in page model");
        check(!message().contains("private"), "internal failure is sanitized");
        check(!button("create-key").isDisabled(), "failure restores controls");
        failCreate.set(false); button("create-key").fire();
      });
      queued.getAndSet(null).run();
      fx(() -> {
        check(saves.get() == 1, "factory use case persisted one key");
        check(account.getState().displayPrefix().equals(saved.get().getDisplayPrefix()), "prefix forwarded");
        check(account.getState().createdAt().equals(saved.get().getCreatedAt()), "timestamp forwarded");
        check(input("key-id").getText().isEmpty(), "creation does not select key for revocation");
        check(button("revoke-key").isDisabled(), "creation does not enable revoke");
        for (Window window : List.copyOf(Window.getWindows())) {
          if (window != stage && window.getScene().getRoot() instanceof DialogPane pane) {
            check(pane.getContent().lookupAll(".text-field").size() == 2, "one-time dialog includes secret and ID");
            ((Button) pane.lookupButton(ButtonType.CLOSE)).fire();
            for (var node : pane.getContent().lookupAll(".text-field")) {
              check(((TextField) node).getText().isEmpty(), "dialog releases secret and ID");
            }
          }
        }
        check(((Label) view.lookup("#account-key-metadata")).getText().contains(saved.get().getDisplayPrefix()), "safe metadata rendered");
        screenshot();
        confirmRevoke(saved.get().getKeyId(), false);
        check(queued.get() == null, "cancel does not invoke use case");
        confirmRevoke(saved.get().getKeyId(), true);
        check(button("revoke-key").getText().equals("Revoking key…"), "revoke busy label");
        check(button("create-key").getText().equals("Create API key"), "revoke does not relabel create");
      });
      queued.getAndSet(null).run();
      fx(() -> {
        check(revokes.get() == 1 && !saved.get().isActive(), "real revoke use case updates store");
        check(message().equals("API key revoked."), "revocation result displayed");
        check(input("key-id").getText().isEmpty(), "revoke clears selection");
        confirmRevoke(saved.get().getKeyId(), true);
      });
      queued.getAndSet(null).run();
      fx(() -> {
        check(message().contains("already revoked"), "already-revoked state displayed distinctly");
        check(revokes.get() == 1, "repeat revoke does not write twice");
        failRevoke.set(true); confirmRevoke(saved.get().getKeyId(), true);
      });
      queued.getAndSet(null).run();
      fx(() -> {
        check(!revocation.getState().isSuccessful(), "revoke failure uses revoke model");
        check(creation.getState().isSuccessful(), "revoke failure leaves creation result intact");
        check(!message().contains("private"), "lookup failure sanitized");
        reject.set(true); confirmRevoke(saved.get().getKeyId(), true);
      });
      fx(() -> {
        check(revocation.getState().getErrorMessage().equals(account.getState().error()), "rejected revoke routes to correct model");
        check(!button("create-key").isDisabled(), "rejected request restores controls");
        reject.set(false); button("create-key").fire();
        ((Task<?>) queued.getAndSet(null)).cancel();
      });
      fx(() -> {
        check(account.getState().operation() == AccountViewModel.Operation.IDLE, "cancelled task resets operation");
        session.logout();
        check(input("email").getText().isEmpty() && account.getState().keyId().isEmpty(), "session change clears page metadata");
        check(view.lookup("#account-logout") == null, "no unscoped logout action");
        stage.close();
      });
      System.out.println("Account checks passed: " + checks);
    } finally { Platform.exit(); }
  }
}
