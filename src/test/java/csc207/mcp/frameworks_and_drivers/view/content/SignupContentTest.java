package csc207.mcp.frameworks_and_drivers.view.content;

import static org.junit.jupiter.api.Assertions.assertTrue;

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
import csc207.mcp.interface_adapter.notice.CommonNotices;
import csc207.mcp.interface_adapter.notice.Notice;
import csc207.mcp.interface_adapter.notice.NoticeViewModel;
import csc207.mcp.use_case.signup.SignupFailure;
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
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.image.WritableImage;
import javafx.scene.layout.BorderPane;
import javafx.stage.Stage;
import javax.imageio.ImageIO;
import csc207.mcp.frameworks_and_drivers.view.FxToolkit;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Real JavaFX controls with an isolated SQLite database and controlled background execution. */
class SignupContentTest {
    private static SignupContent view;
    private static Stage stage;

    @TempDir
    Path directory;

    @BeforeAll
    static void startToolkit() {
        FxToolkit.start();
    }

    /** Registers through the bound page; the account lives only in a temporary database. */
    @Test
    void registersThroughThePageAndPersistsTheAccount() throws Exception {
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
        List<Notice> toasts = new java.util.concurrent.CopyOnWriteArrayList<>();
        fx(() -> {
            SignupViewModel model = new SignupViewModel();
            NoticeViewModel notices = new NoticeViewModel(Runnable::run);
            notices.setListener(toasts::add);
            var wired = SignupFactory.create(dao, model, notices, Platform::runLater);
            view = new SignupContent();
            new SignupPageBinder(view, wired.controller(), model, wired.onRequestFailure(),
                    navigations::incrementAndGet, task -> {
                        assertTrue(queued.compareAndSet(null, task), "one background submission at a time");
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
            assertTrue(view.lookup("#signup-password") instanceof javafx.scene.control.PasswordField,
                    "password is masked");
            assertTrue(view.lookup("#signup-repeat-password") instanceof javafx.scene.control.PasswordField,
                    "confirmation is masked");
            screenshot("signup-form.png");
            fill("alice", "alice@example.test", "secret", "different");
            button("signup-submit").fire();
            assertTrue(button("signup-submit").isDisabled(), "submit is disabled while queued");
            assertTrue(field("signup-username").isDisabled(), "inputs are disabled while queued");
            assertTrue(link().isDisabled(), "back navigation is disabled while queued");
            button("signup-submit").fire();
            return null;
        });
        Runnable task = queued.getAndSet(null);
        workerOffFx.set(!Platform.isFxApplicationThread());
        task.run();
        fx(() -> {
            assertTrue(lastTitle(toasts).equals("Passwords don't match"), "password mismatch shows a toast");
            assertTrue(!button("signup-submit").isDisabled(), "validation re-enables submission");
            assertTrue(field("signup-password").getText().isEmpty(), "failure clears password fields");
            screenshot("signup-validation.png");
            fill("alice", "alice@example.test", "secret", "secret");
            button("signup-submit").fire();
            return null;
        });
        queued.getAndSet(null).run();
        fx(() -> {
            assertTrue(navigations.get() == 1, "saved registration triggers success navigation once");
            assertTrue(lastTitle(toasts).equals("Account created"), "success shows a toast");
            assertTrue(field("signup-password").getText().isEmpty()
                    && field("signup-repeat-password").getText().isEmpty(), "success clears both passwords");
            assertTrue(field("signup-username").getText().equals("alice")
                    && field("signup-email").getText().equals("alice@example.test"),
                    "success preserves username and email");
            fill("alice", "alice@example.test", "secret", "secret");
            button("signup-submit").fire();
            return null;
        });
        queued.getAndSet(null).run();
        fx(() -> {
            assertTrue(lastTitle(toasts).equals("Account already exists"), "duplicate username shows a toast");
            assertTrue(navigations.get() == 1, "failure does not navigate");
            fill("bob", "invalid-email", "secret", "secret");
            button("signup-submit").fire();
            return null;
        });
        queued.getAndSet(null).run();
        fx(() -> {
            assertTrue(lastTitle(toasts).equals("Enter a valid email address"), "invalid email shows a toast");
            fill("bob", "bob@example.test", "secret", "secret");
            failSave.set(true);
            button("signup-submit").fire();
            return null;
        });
        queued.getAndSet(null).run();
        fx(() -> {
            assertTrue(toasts.get(toasts.size() - 1).equals(CommonNotices.unexpected()),
                    "database failure shows the generic toast");
            stage.setWidth(540);
            stage.setHeight(460);
            return null;
        });
        for (int attempt = 0;
                attempt < 50 && fx(() -> stage.getScene().getWidth()) > 550; attempt++) {
            Thread.sleep(20);
        }
        fx(() -> {
            assertTrue(stage.getScene().getWidth() <= 550, "test window actually resized");
            stage.getScene().getRoot().applyCss();
            stage.getScene().getRoot().layout();
            assertTrue(view.lookup(".scroll-pane") != null, "short windows retain a scrollable form");
            screenshot("signup-small-window.png");
            field("signup-password").setText("clear-on-leave");
            ((BorderPane) stage.getScene().getRoot()).setCenter(new Label("Other page"));
            assertTrue(field("signup-password").getText().isEmpty(), "sidebar departure clears secrets");
            stage.close();
            return null;
        });
        User saved = new SqliteUserDataAccessObject(new SqliteDatabaseManager(
                directory.resolve("users.db").toString())).findByIdentifier("alice");
        assertTrue(saved != null && new Pbkdf2PasswordHasher().matches("secret", saved.getPasswordHash()),
                "account persists and password verifies after reopening DAO");
        assertTrue(realDao.findByIdentifier("bob") == null, "failed save creates no account");
        assertTrue(workerOffFx.get(), "registration runs off the JavaFX thread");
    }

    @Test
    void passiveView() throws Exception {
        fx(() -> {
            openStandalone();
            assertTrue(button("signup-submit").isDisabled(), "unbound submit is disabled");
            assertTrue(link().isDisabled(), "unbound login is disabled");
            field("signup-repeat-password").fireEvent(new ActionEvent());
            view.setBusy(true);
            view.setBusy(false);
            assertTrue(button("signup-submit").isDisabled(), "busy reset keeps unbound submit disabled");

            AtomicReference<List<String>> submitted = new AtomicReference<>();
            view.setOnSubmit((username, email, password, repeatPassword) ->
                    submitted.set(List.of(username, email, password, repeatPassword)));
            fill(" alice ", " alice@example.test ", " secret ", " confirmation ");
            field("signup-repeat-password").fireEvent(new ActionEvent());
            assertTrue(submitted.get().equals(List.of(" alice ", " alice@example.test ",
                    " secret ", " confirmation ")), "view forwards all inputs without normalization");
            view.setBusy(true);
            submitted.set(null);
            field("signup-repeat-password").fireEvent(new ActionEvent());
            assertTrue(submitted.get() == null, "busy Enter does not submit");
            assertTrue(((Label) view.lookup(".auth-submit-text")).getText().equals("Creating account…"),
                    "busy label is retained");
            view.setOnSubmit(null);
            view.setBusy(false);
            assertTrue(button("signup-submit").isDisabled(), "removing callback disables submit");

            AtomicInteger navigations = new AtomicInteger();
            view.setOnLogin(navigations::incrementAndGet);
            link().fire();
            assertTrue(navigations.get() == 1
                    && field("signup-password").getText().isEmpty()
                    && field("signup-repeat-password").getText().isEmpty(),
                    "login navigation clears both passwords");
            assertTrue(field("signup-username").getText().equals(" alice "),
                    "login navigation preserves the username");
            view.setOnLogin(null);
            assertTrue(link().isDisabled(), "removing navigation disables login");
            return null;
        });
    }

    @Test
    void taskFailures() throws Exception {
        AtomicReference<Runnable> queued = new AtomicReference<>();
        AtomicBoolean offFx = new AtomicBoolean();
        SignupViewModel failedModel = new SignupViewModel();
        fx(() -> {
            openStandalone();
            SignupController controller = new SignupController(input -> {
                offFx.set(!Platform.isFxApplicationThread());
                throw new IllegalStateException("private server details");
            });
            SignupPresenter presenter = new SignupPresenter(failedModel, new NoticeViewModel(Runnable::run));
            new SignupPageBinder(view, controller, failedModel,
                    presenter::prepareRequestFailureView, () -> {}, queued::set).bind();
            fill("alice", "alice@example.test", "secret", "secret");
            button("signup-submit").fire();
            return null;
        });
        queued.getAndSet(null).run();
        fx(() -> {
            assertTrue(offFx.get(), "binding runs the controller off the FX thread");
            assertRecovered(failedModel);
            openStandalone();
            SignupViewModel rejectedModel = new SignupViewModel();
            SignupPresenter presenter = new SignupPresenter(rejectedModel, new NoticeViewModel(Runnable::run));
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
            SignupPresenter presenter = new SignupPresenter(cancelledModel, new NoticeViewModel(Runnable::run));
            SignupController controller = new SignupController(input -> started.set(true));
            new SignupPageBinder(view, controller, cancelledModel,
                    presenter::prepareRequestFailureView, () -> {}, queued::set).bind();
            fill("alice", "alice@example.test", "secret", "secret");
            button("signup-submit").fire();
            assertTrue(button("signup-submit").isDisabled(),
                    "pending signup disables submit before cancellation");
            return null;
        });
        Task<?> cancelledRequest = (Task<?>) queued.getAndSet(null);
        assertTrue(cancelledRequest.cancel(), "queued signup accepts cancellation");
        cancelledRequest.run();
        assertTrue(!started.get(), "cancelled signup skips controller execution");
        fx(() -> {
            assertRecovered(cancelledModel);
            return null;
        });
    }

    @Test
    void virtualWorker() throws Exception {
        CountDownLatch ran = new CountDownLatch(1);
        AtomicBoolean virtual = new AtomicBoolean();
        List<Notice> toasts = new java.util.concurrent.CopyOnWriteArrayList<>();
        fx(() -> {
            openStandalone();
            SignupViewModel model = new SignupViewModel();
            NoticeViewModel notices = new NoticeViewModel(Runnable::run);
            notices.setListener(toasts::add);
            SignupPresenter presenter = new SignupPresenter(model, notices);
            SignupController controller = new SignupController(input -> {
                virtual.set(Thread.currentThread().isVirtual() && !Platform.isFxApplicationThread());
                presenter.prepareFailView(SignupFailure.PASSWORDS_DO_NOT_MATCH);
                ran.countDown();
            });
            new SignupPageBinder(view, controller, model, presenter::prepareRequestFailureView,
                    () -> {}).bind();
            fill("alice", "alice@example.test", "secret", "different");
            button("signup-submit").fire();
            return null;
        });
        assertTrue(ran.await(10, TimeUnit.SECONDS), "default signup worker executes");
        fx(() -> {
            assertTrue(virtual.get(), "default binding uses a virtual background thread");
            assertTrue(lastTitle(toasts).equals("Passwords don't match")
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
        assertTrue(!button("signup-submit").isDisabled() && !link().isDisabled(),
                "unexpected failure restores submission and navigation");
        assertTrue(!field("signup-username").isDisabled() && !field("signup-email").isDisabled()
                && !field("signup-password").isDisabled()
                && !field("signup-repeat-password").isDisabled(), "unexpected failure restores inputs");
        assertTrue(field("signup-password").getText().isEmpty()
                && field("signup-repeat-password").getText().isEmpty(),
                "unexpected failure clears both passwords");
        assertTrue(!model.isSuccessful(), "unexpected failure is not a success");
        assertTrue(field("signup-username").getText().equals("alice")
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

    private static Hyperlink link() {
        return (Hyperlink) view.lookup("#signup-switch");
    }

    private static String lastTitle(List<Notice> toasts) {
        return toasts.isEmpty() ? "" : toasts.get(toasts.size() - 1).title();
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
}
