package csc207.mcp.frameworks_and_drivers.view.content;

import csc207.mcp.app.binding.LoginPageBinder;
import csc207.mcp.interface_adapter.Session;
import csc207.mcp.interface_adapter.login.LoginController;
import csc207.mcp.interface_adapter.login.LoginPresenter;
import csc207.mcp.interface_adapter.login.LoginViewModel;
import csc207.mcp.use_case.login.LoginInputData;
import csc207.mcp.use_case.login.LoginOutputData;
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
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.stage.Stage;

/** Desktop JavaFX regression checks for the passive login view and its application binding. */
public final class LoginContentTest {
  private static int checks;

  private LoginContentTest() {}

  /**
   * Runs without a server or database using real JavaFX controls and controlled workers.
   *
   * @param args unused command-line arguments
   * @throws Exception if a UI action or assertion fails
   */
  public static void main(String[] args) throws Exception {
    Platform.startup(() -> {});
    Platform.setImplicitExit(false);
    Stage stage = fx(Stage::new);
    try {
      passiveView(stage);
      presentedResults(stage);
      taskFailures(stage);
      virtualWorker(stage);
      System.out.println("Login JavaFX checks passed: " + checks);
    } finally {
      fx(() -> {
        stage.close();
        return null;
      });
      Platform.exit();
    }
  }

  private static void passiveView(Stage stage) throws Exception {
    fx(() -> {
      Form form = open(stage);
      check(form.identifier().getPromptText().equals("Enter your username or email"),
          "login prompt lists both accepted identifiers");
      check(form.submit().isDisabled(), "unbound submit is disabled");
      form.password().fireEvent(new ActionEvent());
      check(form.error().getText().isEmpty(), "unbound Enter does not submit");
      form.view().setSubmitting(false);
      check(form.signup().isDisabled(), "unbound signup stays disabled after reset");

      AtomicReference<LoginInputData> inputs = new AtomicReference<>();
      form.view().setOnSubmit((identifier, password) ->
          inputs.set(new LoginInputData(identifier, password)));
      form.submit().fire();
      check(form.error().getText().equals("Please enter your username or email."),
          "empty identifier retains validation text");
      check(stage.getScene().getFocusOwner() == form.identifier(),
          "empty identifier receives focus");
      form.identifier().setText("  alice  ");
      form.identifier().fireEvent(new ActionEvent());
      check(stage.getScene().getFocusOwner() == form.password(),
          "identifier Enter moves focus to password");
      form.submit().fire();
      check(form.error().getText().equals("Please enter your password."),
          "empty password retains validation text");
      form.password().setText(" secret ");
      form.password().fireEvent(new ActionEvent());
      check(inputs.get().getIdentifier().equals("alice"), "identifier is stripped");
      check(inputs.get().getPassword().equals(" secret "), "password whitespace is preserved");

      AtomicInteger navigations = new AtomicInteger();
      form.view().setOnSignup(navigations::incrementAndGet);
      form.view().setSubmitting(true);
      form.submit().fire();
      check(form.identifier().isDisabled() && form.password().isDisabled()
          && form.submit().isDisabled() && form.signup().isDisabled(),
          "submitting disables inputs and navigation");
      check(((Label) form.view().lookup(".login-submit-text")).getText().equals("Logging in…"),
          "busy button text is retained");
      form.view().setSubmitting(false);
      form.view().showError("previous error");
      form.signup().fire();
      check(navigations.get() == 1 && form.password().getText().isEmpty()
          && form.error().getText().isEmpty(), "signup navigation clears password and error");
      form.view().setOnSubmit(null);
      form.view().setSubmitting(false);
      check(form.submit().isDisabled(), "removing submit callback disables the button");
      form.password().setText("clear-on-leave");
      form.root().setCenter(new Label("Other page"));
      check(form.password().getText().isEmpty(), "leaving the scene clears the password");
      return null;
    });
  }

  private static void presentedResults(Stage stage) throws Exception {
    AtomicReference<Runnable> queued = new AtomicReference<>();
    AtomicInteger successes = new AtomicInteger();
    AtomicBoolean offFx = new AtomicBoolean();
    AtomicReference<LoginInputData> submitted = new AtomicReference<>();
    Form form = fx(() -> {
      Form current = open(stage);
      LoginViewModel model = new LoginViewModel();
      Session session = new Session();
      session.addAuthStateListener(loggedIn -> {
        if (loggedIn) {
          successes.incrementAndGet();
        }
      });
      LoginPresenter presenter = new LoginPresenter(model);
      LoginController controller = new LoginController(input -> {
        offFx.set(!Platform.isFxApplicationThread());
        submitted.set(input);
        if (input.getPassword().equals("bad")) {
          presenter.prepareFailView("Wrong Password");
        } else {
          presenter.prepareSuccessView(new LoginOutputData("u1", "alice", "a@example.test"));
        }
      });
      new LoginPageBinder(current.view(), controller, model,
          presenter::prepareRequestFailureView, session, () -> {}, task -> {
            check(queued.compareAndSet(null, task), "only one request is queued");
          }).bind();
      check(!current.progress().isVisible() && !current.progress().getParent().isManaged(),
          "idle form hides the progress indicator and its row");
      current.password().setText("bad");
      current.submit().fire();
      check(queued.get() == null, "empty identifier does not reach the worker");
      fill(current, " alice ", "bad");
      check(current.submit().isDisabled(), "queued login disables submit");
      check(current.progress().isVisible() && current.progress().getParent().isManaged(),
          "queued login shows the progress indicator");
      current.password().fireEvent(new ActionEvent());
      check(successes.get() == 0, "queuing does not authenticate");
      return current;
    });
    queued.getAndSet(null).run();
    fx(() -> {
      check(offFx.get(), "controller executes off the FX thread");
      check(submitted.get().getIdentifier().equals("alice"), "binding forwards captured inputs");
      check(form.error().getText().equals("Wrong Password"), "domain failure reaches the view");
      check(!form.submit().isDisabled() && form.password().getText().isEmpty(),
          "domain failure restores inputs and clears the password");
      check(!form.progress().isVisible(), "login failure hides the progress indicator");
      fill(form, "alice", "good");
      return null;
    });
    queued.getAndSet(null).run();
    fx(() -> {
      check(successes.get() == 1, "success handler runs exactly once");
      check(form.error().getText().isEmpty() && form.password().getText().isEmpty()
          && !form.submit().isDisabled(), "success clears error and restores the form");
      check(!form.progress().isVisible(), "login success hides the progress indicator");
      return null;
    });
  }

  private static void taskFailures(Stage stage) throws Exception {
    AtomicReference<Runnable> queued = new AtomicReference<>();
    LoginViewModel failedModel = new LoginViewModel();
    Form failed = fx(() -> {
      Form form = open(stage);
      LoginController controller = new LoginController(input -> {
        throw new IllegalStateException("private server details");
      });
      LoginPresenter presenter = new LoginPresenter(failedModel);
      new LoginPageBinder(form.view(), controller, failedModel,
          presenter::prepareRequestFailureView, new Session(), () -> {}, queued::set).bind();
      fill(form, "alice", "secret");
      return form;
    });
    queued.getAndSet(null).run();
    fx(() -> {
      assertRecovered(failed, failedModel);
      Form rejected = open(stage);
      LoginViewModel rejectedModel = new LoginViewModel();
      LoginPresenter presenter = new LoginPresenter(rejectedModel);
      Executor reject = task -> {
        throw new RejectedExecutionException("private executor details");
      };
      new LoginPageBinder(rejected.view(), new LoginController(input -> {
        throw new AssertionError("rejected work must not execute");
      }), rejectedModel, presenter::prepareRequestFailureView, new Session(), () -> {}, reject)
          .bind();
      fill(rejected, "alice", "secret");
      assertRecovered(rejected, rejectedModel);
      return null;
    });

    LoginViewModel cancelledModel = new LoginViewModel();
    AtomicBoolean started = new AtomicBoolean();
    Form cancelled = fx(() -> {
      Form form = open(stage);
      LoginPresenter presenter = new LoginPresenter(cancelledModel);
      LoginController controller = new LoginController(input -> started.set(true));
      new LoginPageBinder(form.view(), controller, cancelledModel,
          presenter::prepareRequestFailureView, new Session(), () -> {}, queued::set).bind();
      fill(form, "alice", "secret");
      check(form.submit().isDisabled(), "pending login disables submit before cancellation");
      return form;
    });
    Task<?> cancelledRequest = (Task<?>) queued.getAndSet(null);
    check(cancelledRequest.cancel(), "queued login accepts cancellation");
    cancelledRequest.run();
    check(!started.get(), "cancelled login skips controller execution");
    fx(() -> {
      assertRecovered(cancelled, cancelledModel);
      return null;
    });
  }

  private static void virtualWorker(Stage stage) throws Exception {
    CountDownLatch ran = new CountDownLatch(1);
    AtomicBoolean virtual = new AtomicBoolean();
    fx(() -> {
      Form form = open(stage);
      LoginViewModel model = new LoginViewModel();
      LoginPresenter presenter = new LoginPresenter(model);
      new LoginPageBinder(form.view(), new LoginController(input -> {
        virtual.set(Thread.currentThread().isVirtual() && !Platform.isFxApplicationThread());
        presenter.prepareFailView("Wrong Password");
        ran.countDown();
      }), model, presenter::prepareRequestFailureView, new Session(), () -> {}).bind();
      fill(form, "alice", "secret");
      return null;
    });
    if (!ran.await(10, TimeUnit.SECONDS)) {
      throw new AssertionError("default login worker did not execute");
    }
    check(virtual.get(), "default binding executes on a virtual background thread");
  }

  private static Form open(Stage stage) {
    LoginContent view = new LoginContent();
    BorderPane root = new BorderPane(view);
    stage.setScene(new Scene(root, 700, 600));
    stage.show();
    root.applyCss();
    root.layout();
    TextField identifier = (TextField) view.lookupAll(".login-input").stream()
        .filter(node -> !(node instanceof PasswordField)).findFirst().orElseThrow();
    PasswordField password = (PasswordField) view.lookupAll(".login-input").stream()
        .filter(PasswordField.class::isInstance).findFirst().orElseThrow();
    return new Form(view, root, identifier, password, (Button) view.lookup(".login-submit"),
        (Hyperlink) view.lookup(".login-signup-link"), (Label) view.lookup("#login-error"),
        (ProgressIndicator) view.lookup("#login-progress"));
  }

  private static void fill(Form form, String identifier, String password) {
    form.identifier().setText(identifier);
    form.password().setText(password);
    form.submit().fire();
  }

  private static void assertRecovered(Form form, LoginViewModel model) {
    check(!form.submit().isDisabled() && !form.identifier().isDisabled()
        && !form.signup().isDisabled(), "unexpected failure restores the form");
    check(form.password().getText().isEmpty(), "unexpected failure clears the password");
    check(!form.progress().isVisible(), "unexpected failure hides the progress indicator");
    check(!model.isSuccessful() && model.getErrorMessage().equals("Unable to log in. Please try again."),
        "unexpected failure is published in the login model");
    check(form.error().getText().equals(model.getErrorMessage()),
        "unexpected failure shows only the existing fallback text");
  }

  private static void check(boolean condition, String message) {
    if (!condition) {
      throw new AssertionError(message);
    }
    checks++;
  }

  private static <T> T fx(Callable<T> action) throws Exception {
    FutureTask<T> task = new FutureTask<>(action);
    Platform.runLater(task);
    return task.get(15, TimeUnit.SECONDS);
  }

  private record Form(LoginContent view, BorderPane root, TextField identifier,
      PasswordField password, Button submit, Hyperlink signup, Label error, ProgressIndicator progress) {}
}
