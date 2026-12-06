package csc207.mcp.frameworks_and_drivers.view.content;

import static org.junit.jupiter.api.Assertions.assertTrue;

import csc207.mcp.app.AddToMcpkitFactory;
import csc207.mcp.app.SearchMarketFactory;
import csc207.mcp.app.binding.HomePageBinder;
import csc207.mcp.entity.McpServer;
import csc207.mcp.frameworks_and_drivers.view.FxToolkit;
import csc207.mcp.interface_adapter.MarketViewModel;
import csc207.mcp.interface_adapter.Session;
import csc207.mcp.interface_adapter.load_mcps.LoadMcpsController;
import csc207.mcp.interface_adapter.load_mcps.LoadMcpsPresenter;
import csc207.mcp.interface_adapter.mcpkit.McpkitViewModel;
import csc207.mcp.interface_adapter.search_market.SearchMarketViewModel;
import csc207.mcp.use_case.add_to_mcpkit.AddToMcpkitDataAccessInterface;
import csc207.mcp.use_case.load_mcps.LoadMcpsOutputData;
import csc207.mcp.use_case.mcp_data.McpData;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.Executor;
import java.util.concurrent.FutureTask;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.stage.Stage;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Regression checks for passive home navigation, session binding, and background loading. */
class HomeContentTest {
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
            assertTrue(form.login().isDisabled() && form.signup().isDisabled(),
                    "standalone home navigation is disabled until callbacks are provided");
            AtomicInteger logins = new AtomicInteger();
            AtomicInteger signups = new AtomicInteger();
            form.view().setOnLogin(logins::incrementAndGet);
            form.view().setOnSignup(signups::incrementAndGet);
            form.login().fire();
            form.signup().fire();
            assertTrue(logins.get() == 1 && signups.get() == 1, "navigation invokes each callback once");
            form.view().setLoggedIn(true);
            assertTrue(!form.login().getParent().isVisible() && !form.login().getParent().isManaged(),
                    "signed-in layout hides and unmanages authentication controls");
            form.view().setLoggedIn(false);
            assertTrue(form.login().getParent().isVisible() && form.login().getParent().isManaged(),
                    "signed-out layout restores authentication controls");
            form.view().setOnLogin(null);
            form.view().setOnSignup(null);
            form.login().fire();
            form.signup().fire();
            assertTrue(form.login().isDisabled() && form.signup().isDisabled()
                    && logins.get() == 1 && signups.get() == 1, "removing callbacks disables navigation");
            return null;
        });
    }

    @Test
    void catalogAndSession() throws Exception {
        AtomicReference<Runnable> queued = new AtomicReference<>();
        AtomicBoolean offFx = new AtomicBoolean();
        AtomicBoolean presentedOnFx = new AtomicBoolean();
        AtomicInteger loads = new AtomicInteger();
        AtomicInteger logins = new AtomicInteger();
        AtomicInteger signups = new AtomicInteger();
        MarketViewModel model = new MarketViewModel();
        Session session = new Session();
        List<McpData> entries = List.of(
                new McpData("m1", "Example", "Example server", "https://example.test/mcp", List.of()));
        Form form = fx(() -> {
            Form current = open(stage);
            session.login("u1", "alice", "alice@example.test");
            LoadMcpsPresenter presenter = new LoadMcpsPresenter(model);
            model.stateProperty().addListener((observable, before, state) ->
                    presentedOnFx.set(Platform.isFxApplicationThread()));
            LoadMcpsController controller = new LoadMcpsController(() -> {
                offFx.set(!Platform.isFxApplicationThread());
                loads.incrementAndGet();
                presenter.prepareSuccessView(new LoadMcpsOutputData(entries));
            });
            binder(current.view(), model, controller,
                    presenter::prepareRequestFailureView, session, logins::incrementAndGet,
                    signups::incrementAndGet, task -> {
                        assertTrue(queued.compareAndSet(null, task), "exactly one startup load is queued");
                    }).bind();
            assertTrue(loads.get() == 0 && queued.get() != null,
                    "binding queues rather than executes loading");
            assertTrue(!current.login().getParent().isVisible(),
                    "binding applies an existing signed-in state");
            session.logout();
            assertTrue(current.login().getParent().isVisible(), "logout updates the home controls");
            current.login().fire();
            current.signup().fire();
            assertTrue(logins.get() == 1 && signups.get() == 1, "binding registers navigation callbacks");
            return current;
        });
        queued.getAndSet(null).run();
        fx(() -> {
            assertTrue(offFx.get() && loads.get() == 1, "initial controller call runs once off the FX thread");
            assertTrue(model.isLoaded() && model.getMcps().equals(entries), "catalog results reach the model");
            assertTrue(presentedOnFx.get(), "catalog results are published on the FX thread");
            assertTrue(form.view().lookupAll(".mcp-card").size() == entries.size(),
                    "binding renders the loaded catalog");
            model.showFailure("Catalog unavailable");
            assertTrue(form.view().lookupAll(".mcp-card").isEmpty(), "load failure clears the cards");
            model.showSuccess(entries);
            model.showSuccess(List.of());
            assertTrue(form.view().lookupAll(".mcp-card").isEmpty(), "an empty catalog clears the cards");
            session.login("u1", "alice", "alice@example.test");
            assertTrue(!form.login().getParent().isVisible(), "later login updates the home controls");
            session.logout();
            assertTrue(form.login().getParent().isVisible() && !form.login().isDisabled(),
                    "logout restores usable navigation");
            assertTrue(loads.get() == 1, "authentication changes do not repeat the catalog request");
            return null;
        });
    }

    @Test
    void requestFailures() throws Exception {
        AtomicReference<Runnable> queued = new AtomicReference<>();
        MarketViewModel failed = new MarketViewModel();
        fx(() -> {
            LoadMcpsPresenter presenter = new LoadMcpsPresenter(failed);
            binder(open(stage).view(), failed, new LoadMcpsController(() -> {
                throw new IllegalStateException("private controller details");
            }), presenter::prepareRequestFailureView, new Session(), () -> {}, () -> {}, queued::set)
                    .bind();
            return null;
        });
        queued.getAndSet(null).run();
        fx(() -> {
            assertFailure(failed);
            MarketViewModel rejected = new MarketViewModel();
            LoadMcpsPresenter presenter = new LoadMcpsPresenter(rejected);
            binder(open(stage).view(), rejected, new LoadMcpsController(() -> {
                throw new AssertionError("rejected work must not execute");
            }), presenter::prepareRequestFailureView, new Session(), () -> {}, () -> {}, task -> {
                throw new RejectedExecutionException("private executor details");
            }).bind();
            assertFailure(rejected);
            return null;
        });

        MarketViewModel cancelled = new MarketViewModel();
        fx(() -> {
            LoadMcpsPresenter presenter = new LoadMcpsPresenter(cancelled);
            binder(open(stage).view(), cancelled, new LoadMcpsController(() -> {
                throw new AssertionError("cancelled work must not execute");
            }), presenter::prepareRequestFailureView, new Session(),
                    () -> {}, () -> {}, queued::set).bind();
            ((Task<?>) queued.getAndSet(null)).cancel();
            return null;
        });
        fx(() -> {
            assertFailure(cancelled);
            return null;
        });
    }

    @Test
    void retryQueuesOneNewLoadAndReplacesTheFailure() throws Exception {
        List<Runnable> queued = new ArrayList<>();
        AtomicInteger attempts = new AtomicInteger();
        MarketViewModel model = new MarketViewModel();
        HomeContent view = fx(() -> {
            LoadMcpsPresenter presenter = new LoadMcpsPresenter(model);
            HomeContent home = open(stage).view();
            binder(home, model, new LoadMcpsController(() -> {
                if (attempts.incrementAndGet() == 1) {
                    presenter.prepareFailView("Catalog unavailable");
                } else {
                    presenter.prepareSuccessView(new LoadMcpsOutputData(List.of()));
                }
            }), presenter::prepareRequestFailureView, new Session(), () -> {}, () -> {}, queued::add)
                    .bind();
            return home;
        });
        queued.removeFirst().run();
        fx(() -> {
            assertTrue(model.getErrorMessage().equals("Catalog unavailable"),
                    "normal load failure keeps the presenter's message");
            view.applyCss();
            Button retry = (Button) view.lookup(".status-action-button");
            assertTrue(retry.isVisible());
            retry.fire();
            retry.fire();
            assertTrue(!retry.isVisible() && queued.size() == 1,
                    "retry schedules exactly one request on the catalog executor");
            return null;
        });
        queued.removeFirst().run();
        fx(() -> {
            assertTrue(model.isLoaded() && model.getErrorMessage().isEmpty(),
                    "a successful retry replaces the failure");
            return null;
        });
    }

    /** Supplies real search and MCP kit wiring whose data access these checks must never reach. */
    private static HomePageBinder binder(HomeContent view, MarketViewModel model,
            LoadMcpsController controller, Runnable onRequestFailure, Session session,
            Runnable showLogin, Runnable showSignup, Executor executor) {
        McpkitViewModel mcpkitModel = new McpkitViewModel();
        SearchMarketViewModel searchModel = new SearchMarketViewModel();
        var dao = new AddToMcpkitDataAccessInterface() {
            @Override
            public boolean exists(String userId, String serverId) {
                throw new AssertionError("MCP kit must not be queried");
            }

            @Override
            public List<McpServer> save(String userId, String serverId) {
                throw new AssertionError("MCP kit must not be modified");
            }
        };
        var notices = new csc207.mcp.interface_adapter.notice.NoticeViewModel(Runnable::run);
        return new HomePageBinder(view, model, controller, onRequestFailure, searchModel,
                SearchMarketFactory.create(searchModel, Runnable::run), mcpkitModel,
                dispatch -> AddToMcpkitFactory.create(dao, notices, mcpkitModel, dispatch),
                session, showLogin, showSignup, executor, executor);
    }

    private static Form open(Stage stage) {
        HomeContent home = new HomeContent();
        stage.setScene(new Scene(home, 900, 650));
        stage.show();
        home.applyCss();
        home.layout();
        return new Form(home, (Button) home.lookup(".overlay-login-button"),
                (Button) home.lookup(".overlay-signup-button"));
    }

    private static void assertFailure(MarketViewModel model) {
        assertTrue(!model.isLoaded() && model.getMcps().isEmpty(),
                "request failure publishes failure state");
        assertTrue(model.getErrorMessage().equals("Unable to load marketplace servers. Please try again."),
                "request failure publishes the existing sanitized fallback message");
    }

    private static <T> T fx(Callable<T> action) throws Exception {
        FutureTask<T> task = new FutureTask<>(action);
        Platform.runLater(task);
        return task.get(15, TimeUnit.SECONDS);
    }

    private record Form(HomeContent view, Button login, Button signup) {}
}
