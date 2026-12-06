package csc207.mcp.frameworks_and_drivers.view.content;

import static org.junit.jupiter.api.Assertions.assertTrue;

import csc207.mcp.app.binding.LoginPageBinder;
import csc207.mcp.interface_adapter.Session;
import csc207.mcp.interface_adapter.login.LoginController;
import csc207.mcp.interface_adapter.login.LoginPresenter;
import csc207.mcp.interface_adapter.login.LoginViewModel;
import csc207.mcp.interface_adapter.notice.Notice;
import csc207.mcp.interface_adapter.notice.NoticeViewModel;
import csc207.mcp.use_case.login.LoginFailure;
import csc207.mcp.use_case.login.LoginInputData;
import csc207.mcp.use_case.login.LoginOutputData;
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
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.stage.Stage;
import csc207.mcp.frameworks_and_drivers.view.FxToolkit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Desktop JavaFX regression checks for the passive login view and its application binding. */
class LoginContentTest {
    private Stage stage;

    @BeforeAll
    static void startToolkit() {
        FxToolkit.start();
    }

    @BeforeEach
    void openStage() throws Exception {
        stage = fx(Stage::new);
    }

    @AfterEach
    void closeStage() throws Exception {
        fx(() -> {
            stage.close();
            return null;
        });
    }

    @Test
    void passiveView() throws Exception {
        fx(() -> {
            Form form = open(stage);
            assertTrue(form.submit().isDisabled(), "unbound submit is disabled");
            form.password().fireEvent(new ActionEvent());
            form.view().setBusy(false);
            assertTrue(form.signup().isDisabled(), "unbound signup stays disabled after reset");

            AtomicReference<LoginInputData> inputs = new AtomicReference<>();
            form.view().setOnSubmit((identifier, password) ->
                    inputs.set(new LoginInputData(identifier, password)));
            form.identifier().setText("  alice  ");
            form.identifier().fireEvent(new ActionEvent());
            assertTrue(stage.getScene().getFocusOwner() == form.password(),
                    "identifier Enter moves focus to password");
            form.password().setText(" secret ");
            form.password().fireEvent(new ActionEvent());
            assertTrue(inputs.get().getIdentifier().equals("alice"), "identifier is stripped");
            assertTrue(inputs.get().getPassword().equals(" secret "), "password whitespace is preserved");

            AtomicInteger navigations = new AtomicInteger();
            form.view().setOnSignup(navigations::incrementAndGet);
            form.view().setBusy(true);
            form.submit().fire();
            assertTrue(form.identifier().isDisabled() && form.password().isDisabled()
                    && form.submit().isDisabled() && form.signup().isDisabled(),
                    "submitting disables inputs and navigation");
            assertTrue(((Label) form.view().lookup(".auth-submit-text")).getText().equals("Logging in…"),
                    "busy button text is retained");
            form.view().setBusy(false);
            form.signup().fire();
            assertTrue(navigations.get() == 1 && form.password().getText().isEmpty(),
                    "signup navigation clears the password");
            form.view().setOnSubmit(null);
            form.view().setBusy(false);
            assertTrue(form.submit().isDisabled(), "removing submit callback disables the button");
            form.password().setText("clear-on-leave");
            form.root().setCenter(new Label("Other page"));
            assertTrue(form.password().getText().isEmpty(), "leaving the scene clears the password");
            return null;
        });
    }

    @Test
    void presentedResults() throws Exception {
        AtomicReference<Runnable> queued = new AtomicReference<>();
        AtomicInteger successes = new AtomicInteger();
        AtomicBoolean offFx = new AtomicBoolean();
        AtomicReference<LoginInputData> submitted = new AtomicReference<>();
        List<Notice> toasts = new java.util.concurrent.CopyOnWriteArrayList<>();
        Form form = fx(() -> {
            Form current = open(stage);
            LoginViewModel model = new LoginViewModel();
            Session session = new Session();
            session.addAuthStateListener(loggedIn -> {
                if (loggedIn) {
                    successes.incrementAndGet();
                }
            });
            NoticeViewModel notices = new NoticeViewModel(Runnable::run);
            notices.setListener(toasts::add);
            LoginPresenter presenter = new LoginPresenter(model, notices);
            LoginController controller = new LoginController(input -> {
                offFx.set(!Platform.isFxApplicationThread());
                submitted.set(input);
                if (input.getPassword().equals("bad")) {
                    presenter.prepareFailView(LoginFailure.WRONG_PASSWORD);
                } else {
                    presenter.prepareSuccessView(new LoginOutputData("u1", "alice", "a@example.test"));
                }
            });
            new LoginPageBinder(current.view(), controller, model,
                    presenter::prepareRequestFailureView, session, () -> {}, task -> {
                        assertTrue(queued.compareAndSet(null, task), "only one request is queued");
                    }).bind();
            assertTrue(!current.progress().isVisible() && !current.progress().getParent().isManaged(),
                    "idle form hides the progress indicator and its row");
            fill(current, " alice ", "bad");
            assertTrue(current.submit().isDisabled(), "queued login disables submit");
            assertTrue(current.progress().isVisible() && current.progress().getParent().isManaged(),
                    "queued login shows the progress indicator");
            current.password().fireEvent(new ActionEvent());
            assertTrue(successes.get() == 0, "queuing does not authenticate");
            return current;
        });
        queued.getAndSet(null).run();
        fx(() -> {
            assertTrue(offFx.get(), "controller executes off the FX thread");
            assertTrue(submitted.get().getIdentifier().equals("alice"), "binding forwards captured inputs");
            assertTrue(toasts.size() == 1 && toasts.get(0).title().equals("Can't log in"),
                    "domain failure shows a toast");
            assertTrue(!form.submit().isDisabled() && form.password().getText().isEmpty(),
                    "domain failure restores inputs and clears the password");
            assertTrue(!form.progress().isVisible(), "login failure hides the progress indicator");
            fill(form, "alice", "good");
            return null;
        });
        queued.getAndSet(null).run();
        fx(() -> {
            assertTrue(successes.get() == 1, "success handler runs exactly once");
            assertTrue(toasts.size() == 1 && form.password().getText().isEmpty()
                    && !form.submit().isDisabled(), "success adds no toast and restores the form");
            assertTrue(!form.progress().isVisible(), "login success hides the progress indicator");
            return null;
        });
    }

    @Test
    void taskFailures() throws Exception {
        AtomicReference<Runnable> queued = new AtomicReference<>();
        LoginViewModel failedModel = new LoginViewModel();
        Form failed = fx(() -> {
            Form form = open(stage);
            LoginController controller = new LoginController(input -> {
                throw new IllegalStateException("private server details");
            });
            LoginPresenter presenter = new LoginPresenter(failedModel, new NoticeViewModel(Runnable::run));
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
            LoginPresenter presenter = new LoginPresenter(rejectedModel, new NoticeViewModel(Runnable::run));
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
            LoginPresenter presenter = new LoginPresenter(cancelledModel, new NoticeViewModel(Runnable::run));
            LoginController controller = new LoginController(input -> started.set(true));
            new LoginPageBinder(form.view(), controller, cancelledModel,
                    presenter::prepareRequestFailureView, new Session(), () -> {}, queued::set).bind();
            fill(form, "alice", "secret");
            assertTrue(form.submit().isDisabled(), "pending login disables submit before cancellation");
            return form;
        });
        Task<?> cancelledRequest = (Task<?>) queued.getAndSet(null);
        assertTrue(cancelledRequest.cancel(), "queued login accepts cancellation");
        cancelledRequest.run();
        assertTrue(!started.get(), "cancelled login skips controller execution");
        fx(() -> {
            assertRecovered(cancelled, cancelledModel);
            return null;
        });
    }

    @Test
    void virtualWorker() throws Exception {
        CountDownLatch ran = new CountDownLatch(1);
        AtomicBoolean virtual = new AtomicBoolean();
        fx(() -> {
            Form form = open(stage);
            LoginViewModel model = new LoginViewModel();
            LoginPresenter presenter = new LoginPresenter(model, new NoticeViewModel(Runnable::run));
            new LoginPageBinder(form.view(), new LoginController(input -> {
                virtual.set(Thread.currentThread().isVirtual() && !Platform.isFxApplicationThread());
                presenter.prepareFailView(LoginFailure.WRONG_PASSWORD);
                ran.countDown();
            }), model, presenter::prepareRequestFailureView, new Session(), () -> {}).bind();
            fill(form, "alice", "secret");
            return null;
        });
        if (!ran.await(10, TimeUnit.SECONDS)) {
            throw new AssertionError("default login worker did not execute");
        }
        assertTrue(virtual.get(), "default binding executes on a virtual background thread");
    }

    private static Form open(Stage stage) {
        LoginContent view = new LoginContent();
        BorderPane root = new BorderPane(view);
        stage.setScene(new Scene(root, 700, 600));
        stage.show();
        root.applyCss();
        root.layout();
        TextField identifier = (TextField) view.lookupAll(".auth-input").stream()
                .filter(node -> !(node instanceof PasswordField)).findFirst().orElseThrow();
        PasswordField password = (PasswordField) view.lookupAll(".auth-input").stream()
                .filter(PasswordField.class::isInstance).findFirst().orElseThrow();
        return new Form(view, root, identifier, password, (Button) view.lookup("#login-submit"),
                (Hyperlink) view.lookup("#login-switch"),
                (ProgressIndicator) view.lookup("#login-progress"));
    }

    private static void fill(Form form, String identifier, String password) {
        form.identifier().setText(identifier);
        form.password().setText(password);
        form.submit().fire();
    }

    private static void assertRecovered(Form form, LoginViewModel model) {
        assertTrue(!form.submit().isDisabled() && !form.identifier().isDisabled()
                && !form.signup().isDisabled(), "unexpected failure restores the form");
        assertTrue(form.password().getText().isEmpty(), "unexpected failure clears the password");
        assertTrue(!form.progress().isVisible(), "unexpected failure hides the progress indicator");
        assertTrue(!model.isSuccessful(), "unexpected failure is not a success");
    }

    private static <T> T fx(Callable<T> action) throws Exception {
        FutureTask<T> task = new FutureTask<>(action);
        Platform.runLater(task);
        return task.get(15, TimeUnit.SECONDS);
    }

    private record Form(LoginContent view, BorderPane root, TextField identifier,
            PasswordField password, Button submit, Hyperlink signup, ProgressIndicator progress) {}
}
