package csc207.mcp.frameworks_and_drivers.view.content;

import csc207.mcp.app.SignupFactory;
import csc207.mcp.app.binding.SignupPageBinder;
import csc207.mcp.entity.User;
import csc207.mcp.frameworks_and_drivers.data_access_object.SqliteDatabaseManager;
import csc207.mcp.frameworks_and_drivers.data_access_object.SqliteUserDataAccessObject;
import csc207.mcp.frameworks_and_drivers.security.Pbkdf2PasswordHasher;
import csc207.mcp.frameworks_and_drivers.view.navigation.PlatformHeader;
import csc207.mcp.interface_adapter.signup.SignupController;
import csc207.mcp.interface_adapter.signup.SignupPresenter;
import csc207.mcp.interface_adapter.signup.SignupViewModel;
import csc207.mcp.use_case.signup.SignupDataAccessInterface;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executor;
import java.util.concurrent.FutureTask;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.event.ActionEvent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.image.WritableImage;
import javafx.scene.layout.BorderPane;
import javafx.stage.Stage;
import javax.imageio.ImageIO;

/** Real JavaFX controls with an isolated SQLite database and controlled background execution. */
public final class SignupContentTest {
  private static int checks;
  private static SignupContent view;
  private static Stage stage;

  private SignupContentTest() {}

  /**
   * Runs on a desktop with JavaFX available; leaves no accounts in the application's database.
   *
   * @param args unused command-line arguments
   * @throws Exception if a UI action or assertion fails
   */
  public static void main(String[] args) throws Exception {
    Path directory = Files.createTempDirectory("signup-ui-test-");
    SqliteDatabaseManager database =
        new SqliteDatabaseManager(directory.resolve("users.db").toString());
    database.initializeTables();
    SqliteUserDataAccessObject realDao = new SqliteUserDataAccessObject(database);
    AtomicBoolean failSave = new AtomicBoolean();
    SignupDataAccessInterface dao = new SignupDataAccessInterface() {
      public void save(User user) {
        if (failSave.get()) {
          throw new IllegalStateException("private database details");
        }
        realDao.save(user);
      }
    };
    AtomicReference<Runnable> queued = new AtomicReference<>();
    AtomicInteger navigations = new AtomicInteger();
    AtomicBoolean workerOffFx = new AtomicBoolean();
    Platform.startup(() -> {});
    Platform.setImplicitExit(false);
    try {
      passiveView();
      fx(() -> {
        SignupViewModel model = new SignupViewModel();
        SignupPresenter presenter = new SignupPresenter(model, navigations::incrementAndGet);
        var controller = SignupFactory.create(dao, presenter);
        view = new SignupContent();
        new SignupPageBinder(view, controller, model, presenter::prepareRequestFailureView,
            navigations::incrementAndGet, task -> {
              check(queued.compareAndSet(null, task), "one background submission at a time");
            }).bind();
        BorderPane root = new BorderPane(view);
        root.setTop(new PlatformHeader());
        Scene scene = new Scene(root, 1000, 700);
        scene.getStylesheets().add(SignupContentTest.class
            .getResource("/styles/background.css").toExternalForm());
        stage = new Stage();
        stage.setTitle("Signup UI verification");
        stage.setScene(scene);
        stage.show();
        root.applyCss();
        root.layout();
        check(view.lookup("#signup-password") instanceof javafx.scene.control.PasswordField,
            "password is masked");
        check(view.lookup("#signup-repeat-password") instanceof javafx.scene.control.PasswordField,
            "confirmation is masked");
        screenshot("signup-form.png");
        fill("alice", "alice@example.test", "secret", "different");
        button("signup-submit").fire();
        check(button("signup-submit").isDisabled(), "submit is disabled while queued");
        check(field("signup-username").isDisabled(), "inputs are disabled while queued");
        check(button("signup-login").isDisabled(), "back navigation is disabled while queued");
        button("signup-submit").fire();
        return null;
      });
      Runnable task = queued.getAndSet(null);
      workerOffFx.set(!Platform.isFxApplicationThread());
      task.run();
      fx(() -> {
        check(message().contains("do not match"), "password mismatch appears in the actual view");
        check(!button("signup-submit").isDisabled(), "validation re-enables submission");
        check(field("signup-password").getText().isEmpty(), "failure clears password fields");
        screenshot("signup-validation.png");
        fill("alice", "alice@example.test", "secret", "secret");
        button("signup-submit").fire();
        return null;
      });
      queued.getAndSet(null).run();
      fx(() -> {
        check(navigations.get() == 1, "saved registration triggers success navigation once");
        check(field("signup-password").getText().isEmpty()
            && field("signup-repeat-password").getText().isEmpty(), "success clears both passwords");
        check(field("signup-username").getText().equals("alice")
            && field("signup-email").getText().equals("alice@example.test"),
            "success preserves username and email");
        fill("alice", "alice@example.test", "secret", "secret");
        button("signup-submit").fire();
        return null;
      });
      queued.getAndSet(null).run();
      fx(() -> {
        check(message().contains("already registered"), "duplicate username reaches view");
        check(navigations.get() == 1, "failure does not navigate");
        fill("bob", "invalid-email", "secret", "secret");
        button("signup-submit").fire();
        return null;
      });
      queued.getAndSet(null).run();
      fx(() -> {
        check(message().contains("valid email"), "invalid email reaches view");
        fill("bob", "bob@example.test", "secret", "secret");
        failSave.set(true);
        button("signup-submit").fire();
        return null;
      });
      queued.getAndSet(null).run();
      fx(() -> {
        check(message().contains("could not be saved") && !message().contains("private"),
            "database failure is sanitized");
        stage.setWidth(540);
        stage.setHeight(460);
        return null;
      });
      for (int attempt = 0;
          attempt < 50 && fx(() -> stage.getScene().getWidth()) > 550; attempt++) {
        Thread.sleep(20);
      }
      fx(() -> {
        check(stage.getScene().getWidth() <= 550, "test window actually resized");
        stage.getScene().getRoot().applyCss();
        stage.getScene().getRoot().layout();
        check(view.lookup(".scroll-pane") != null, "short windows retain a scrollable form");
        screenshot("signup-small-window.png");
        field("signup-password").setText("clear-on-leave");
        ((BorderPane) stage.getScene().getRoot()).setCenter(new Label("Other page"));
        check(field("signup-password").getText().isEmpty(), "sidebar departure clears secrets");
        stage.close();
        return null;
      });
      User saved = new SqliteUserDataAccessObject(new SqliteDatabaseManager(
          directory.resolve("users.db").toString())).findByIdentifier("alice");
      check(saved != null && new Pbkdf2PasswordHasher().matches("secret", saved.getPasswordHash()),
          "account persists and password verifies after reopening DAO");
      check(realDao.findByIdentifier("bob") == null, "failed save creates no account");
      check(workerOffFx.get(), "registration runs off the JavaFX thread");
      taskFailures();
      virtualWorker();
      System.out.println("Signup JavaFX/SQLite checks passed: " + checks);
    } finally {
      Platform.exit();
    }
  }

  private static void passiveView() throws Exception {
    fx(() -> {
      openStandalone();
      check(button("signup-submit").isDisabled(), "unbound submit is disabled");
      check(button("signup-login").isDisabled(), "unbound login is disabled");
      view.showMessage("preview message");
      field("signup-repeat-password").fireEvent(new ActionEvent());
      check(message().equals("preview message"), "unbound Enter does not submit");
      view.setBusy(true);
      view.setBusy(false);
      check(button("signup-submit").isDisabled(), "busy reset keeps unbound submit disabled");

      AtomicReference<List<String>> submitted = new AtomicReference<>();
      view.setOnSubmit((username, email, password, repeatPassword) ->
          submitted.set(List.of(username, email, password, repeatPassword)));
      fill(" alice ", " alice@example.test ", " secret ", " confirmation ");
      field("signup-repeat-password").fireEvent(new ActionEvent());
      check(submitted.get().equals(List.of(" alice ", " alice@example.test ",
          " secret ", " confirmation ")), "view forwards all inputs without normalization");
      check(message().isEmpty(), "submitting clears the previous message");
      view.setBusy(true);
      submitted.set(null);
      field("signup-repeat-password").fireEvent(new ActionEvent());
      check(submitted.get() == null, "busy Enter does not submit");
      check(button("signup-submit").getText().equals("Creating account…"),
          "busy label is retained");
      view.setOnSubmit(null);
      view.setBusy(false);
      check(button("signup-submit").isDisabled(), "removing callback disables submit");

      AtomicInteger navigations = new AtomicInteger();
      view.setOnLogin(navigations::incrementAndGet);
      view.showMessage("previous error");
      button("signup-login").fire();
      check(navigations.get() == 1 && message().isEmpty()
          && field("signup-password").getText().isEmpty()
          && field("signup-repeat-password").getText().isEmpty(),
          "login navigation clears both passwords and the message");
      check(field("signup-username").getText().equals(" alice "),
          "login navigation preserves the username");
      view.setOnLogin(null);
      check(button("signup-login").isDisabled(), "removing navigation disables login");
      return null;
    });
  }

  private static void taskFailures() throws Exception {
    AtomicReference<Runnable> queued = new AtomicReference<>();
    AtomicBoolean offFx = new AtomicBoolean();
    SignupViewModel failedModel = new SignupViewModel();
    fx(() -> {
      openStandalone();
      SignupController controller = new SignupController(input -> {
        offFx.set(!Platform.isFxApplicationThread());
        throw new IllegalStateException("private server details");
      });
      SignupPresenter presenter = new SignupPresenter(failedModel, () -> {});
      new SignupPageBinder(view, controller, failedModel,
          presenter::prepareRequestFailureView, () -> {}, queued::set).bind();
      fill("alice", "alice@example.test", "secret", "secret");
      button("signup-submit").fire();
      return null;
    });
    queued.getAndSet(null).run();
    fx(() -> {
      check(offFx.get(), "binding runs the controller off the FX thread");
      assertRecovered(failedModel);
      openStandalone();
      SignupViewModel rejectedModel = new SignupViewModel();
      SignupPresenter presenter = new SignupPresenter(rejectedModel, () -> {});
      Executor reject = task -> {
        throw new RejectedExecutionException("private executor details");
      };
      new SignupPageBinder(view, new SignupController(input -> {
        throw new AssertionError("rejected work must not execute");
      }), rejectedModel, presenter::prepareRequestFailureView, () -> {}, reject).bind();
      fill("alice", "alice@example.test", "secret", "secret");
      button("signup-submit").fire();
      assertRecovered(rejectedModel);
      return null;
    });

    SignupViewModel cancelledModel = new SignupViewModel();
    AtomicBoolean started = new AtomicBoolean();
    fx(() -> {
      openStandalone();
      SignupPresenter presenter = new SignupPresenter(cancelledModel, () -> {});
      SignupController controller = new SignupController(input -> started.set(true));
      new SignupPageBinder(view, controller, cancelledModel,
          presenter::prepareRequestFailureView, () -> {}, queued::set).bind();
      fill("alice", "alice@example.test", "secret", "secret");
      button("signup-submit").fire();
      check(button("signup-submit").isDisabled(),
          "pending signup disables submit before cancellation");
      return null;
    });
    Task<?> cancelledRequest = (Task<?>) queued.getAndSet(null);
    check(cancelledRequest.cancel(), "queued signup accepts cancellation");
    cancelledRequest.run();
    check(!started.get(), "cancelled signup skips controller execution");
    fx(() -> {
      assertRecovered(cancelledModel);
      return null;
    });
  }

  private static void virtualWorker() throws Exception {
    CountDownLatch ran = new CountDownLatch(1);
    AtomicBoolean virtual = new AtomicBoolean();
    fx(() -> {
      openStandalone();
      SignupViewModel model = new SignupViewModel();
      SignupPresenter presenter = new SignupPresenter(model, () -> {});
      SignupController controller = new SignupController(input -> {
        virtual.set(Thread.currentThread().isVirtual() && !Platform.isFxApplicationThread());
        presenter.prepareFailView("The passwords do not match.");
        ran.countDown();
      });
      new SignupPageBinder(view, controller, model, presenter::prepareRequestFailureView,
          () -> {}).bind();
      fill("alice", "alice@example.test", "secret", "different");
      button("signup-submit").fire();
      return null;
    });
    check(ran.await(10, TimeUnit.SECONDS), "default signup worker executes");
    fx(() -> {
      check(virtual.get(), "default binding uses a virtual background thread");
      check(message().equals("The passwords do not match.")
          && !button("signup-submit").isDisabled(), "default worker presents the result");
      return null;
    });
  }

  private static void openStandalone() {
    view = new SignupContent();
    BorderPane root = new BorderPane(view);
    new Scene(root, 700, 600);
    root.applyCss();
    root.layout();
  }

  private static void assertRecovered(SignupViewModel model) {
    check(!button("signup-submit").isDisabled() && !button("signup-login").isDisabled(),
        "unexpected failure restores submission and navigation");
    check(!field("signup-username").isDisabled() && !field("signup-email").isDisabled()
        && !field("signup-password").isDisabled()
        && !field("signup-repeat-password").isDisabled(), "unexpected failure restores inputs");
    check(field("signup-password").getText().isEmpty()
        && field("signup-repeat-password").getText().isEmpty(),
        "unexpected failure clears both passwords");
    check(model.getErrorMessage().equals("Registration is temporarily unavailable. Please try again."),
        "unexpected failure is published in the signup model");
    check(message().equals(model.getErrorMessage()),
        "unexpected failure shows only the existing fallback text");
    check(field("signup-username").getText().equals("alice")
        && field("signup-email").getText().equals("alice@example.test"),
        "unexpected failure preserves non-secret inputs");
  }

  private static void fill(String username, String email, String password, String repeated) {
    field("signup-username").setText(username);
    field("signup-email").setText(email);
    field("signup-password").setText(password);
    field("signup-repeat-password").setText(repeated);
  }

  private static TextField field(String id) {
    return (TextField) view.lookup("#" + id);
  }

  private static Button button(String id) {
    return (Button) view.lookup("#" + id);
  }

  private static String message() {
    return ((Label) view.lookup("#signup-message")).getText();
  }

  private static <T> T fx(Callable<T> action) throws Exception {
    FutureTask<T> task = new FutureTask<>(action);
    Platform.runLater(task);
    return task.get(15, TimeUnit.SECONDS);
  }

  private static void screenshot(String name) throws Exception {
    String output = System.getProperty("signup.screenshot.dir");
    if (output == null) {
      return;
    }
    stage.getScene().getRoot().applyCss();
    stage.getScene().getRoot().layout();
    WritableImage image = stage.getScene().snapshot(null);
    BufferedImage png = new BufferedImage((int) image.getWidth(), (int) image.getHeight(),
        BufferedImage.TYPE_INT_ARGB);
    int[] pixels = new int[png.getWidth() * png.getHeight()];
    image.getPixelReader().getPixels(0, 0, png.getWidth(), png.getHeight(),
        javafx.scene.image.PixelFormat.getIntArgbInstance(), pixels, 0, png.getWidth());
    png.setRGB(0, 0, png.getWidth(), png.getHeight(), pixels, 0, png.getWidth());
    Files.createDirectories(Path.of(output));
    ImageIO.write(png, "png", Path.of(output, name).toFile());
  }

  private static void check(boolean condition, String message) {
    if (!condition) {
      throw new AssertionError(message);
    }
    checks++;
  }
}
