package csc207.mcp.frameworks_and_drivers.view.content;

import csc207.mcp.app.binding.AccountPageBinder;
import csc207.mcp.interface_adapter.Session;
import csc207.mcp.interface_adapter.create_api_key.*;
import csc207.mcp.interface_adapter.revoke_api_key.*;
import csc207.mcp.use_case.login.LoginOutputData;
import csc207.mcp.use_case.create_api_key.CreateApiKeyOutputData;
import java.time.Instant;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

/** Real controls and binding, with controlled requests instead of a remote database. */
public final class AccountContentTest {
  private static int checks;
  private static void check(boolean value) {
    if (!value) { throw new AssertionError("Account check " + (checks + 1)); }
    checks++;
  }
  private static void fx(Runnable action) throws Exception {
    FutureTask<Void> task = new FutureTask<>(action, null);
    Platform.runLater(task);
    task.get(15, TimeUnit.SECONDS);
  }
  private static void screenshot(AccountContent view) {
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
    AtomicReference<AccountContent> page = new AtomicReference<>();
    AtomicReference<Stage> stage = new AtomicReference<>();
    Session session = new Session();
    AtomicInteger navigations = new AtomicInteger();
    AtomicInteger requests = new AtomicInteger();
    try {
      fx(() -> {
        AccountContent view = new AccountContent(); page.set(view);
        Stage window = new Stage(); stage.set(window);
        window.setScene(new Scene(view, 800, 800)); window.show();
        view.applyCss(); view.layout();
        check(((Button) view.lookup("#account-create-key")).isDisabled());
        CreateApiKeyViewModel model = new CreateApiKeyViewModel();
        var presenter = new CreateApiKeyPresenter(model);
        var create = new CreateApiKeyController(input -> {
          check(!Platform.isFxApplicationThread());
          check("u1".equals(input.getUserId()));
          if (requests.getAndIncrement() == 0) { throw new IllegalStateException("private details"); }
          presenter.prepareSuccessView(new CreateApiKeyOutputData("key1", "mcp_123", Instant.now(), "secret"));
        });
        new AccountPageBinder(view, session, navigations::incrementAndGet, create,
            new RevokeApiKeyController(input -> { }), model, new RevokeApiKeyViewModel(),
            presenter::prepareRequestFailureView, presenter::prepareRequestFailureView, queued::set).bind();
        check(view.lookup("#account-signed-out").isVisible());
        ((Button) view.lookup("#account-login")).fire();
        check(navigations.get() == 1);
        session.login(new LoginOutputData("u1", "alice", "alice@example.test"));
        check(view.lookup("#account-profile").isVisible());
        check(((TextField) view.lookup("#account-email")).getText().equals("alice@example.test"));

        screenshot(view);
        ((Button) view.lookup("#account-create-key")).fire();
        check(((Button) view.lookup("#account-create-key")).isDisabled());
        check(((Button) view.lookup("#account-logout")).isDisabled());
        ((Button) view.lookup("#account-create-key")).fire();
      });
      queued.getAndSet(null).run();
      fx(() -> {
        AccountContent view = page.get();
        check(!((Button) view.lookup("#account-create-key")).isDisabled());
        check(!((Label) view.lookup("#account-message")).getText().contains("private"));
        check(requests.get() == 1);
        ((Button) view.lookup("#account-create-key")).fire();
      });
      queued.getAndSet(null).run();
      fx(() -> {
        AccountContent view = page.get();
        for (var window : java.util.List.copyOf(javafx.stage.Window.getWindows())) {
          if (window != stage.get()) { window.hide(); }
        }
        check(((Label) view.lookup("#account-message")).getText().contains("key1"));
        check(!((Label) view.lookup("#account-message")).getText().contains("secret"));
        ((TextField) view.lookup("#account-key-id")).setText("key1");
        check(!((Button) view.lookup("#account-revoke-key")).isDisabled());
        ((Button) view.lookup("#account-logout")).fire();
        check(!session.isLoggedIn());
        check(((TextField) view.lookup("#account-email")).getText().isEmpty());
        check(((TextField) view.lookup("#account-key-id")).getText().isEmpty());
        check(view.lookup("#account-signed-out").isVisible());
        stage.get().close();
      });
      System.out.println("Account checks passed: " + checks);
    } finally { Platform.exit(); }
  }
}
