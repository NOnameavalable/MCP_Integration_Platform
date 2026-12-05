package csc207.mcp.frameworks_and_drivers.view.content;

import csc207.mcp.app.AddToMcpkitFactory;
import csc207.mcp.app.SearchMarketFactory;
import csc207.mcp.app.binding.HomePageBinder;
import csc207.mcp.frameworks_and_drivers.view.mcpcard.McpCard;
import csc207.mcp.entity.McpServer;
import csc207.mcp.interface_adapter.MarketViewModel;
import csc207.mcp.interface_adapter.Session;
import csc207.mcp.interface_adapter.load_mcps.LoadMcpsController;
import csc207.mcp.interface_adapter.load_mcps.LoadMcpsPresenter;
import csc207.mcp.interface_adapter.mcpkit.McpkitViewModel;
import csc207.mcp.interface_adapter.search_market.SearchMarketViewModel;
import csc207.mcp.use_case.add_to_mcpkit.AddToMcpkitDataAccessInterface;
import csc207.mcp.use_case.load_mcps.LoadMcpsOutputData;
import csc207.mcp.use_case.mcp_data.McpData;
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
import javafx.scene.control.TextInputControl;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.Pane;
import javafx.stage.Stage;

/** Regression checks for home navigation, session binding, catalog loading, and search. */
public final class HomeContentTest {
  private static int checks;

  private HomeContentTest() {}

  /**
   * Runs with real JavaFX controls and controlled workers, without a server or database.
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
      catalogAndSession(stage);
      requestFailures(stage);
      presentedFailure(stage);
      System.out.println("Home JavaFX checks passed: " + checks);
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
      check(form.login().isDisabled() && form.signup().isDisabled(),
          "standalone home navigation is disabled until callbacks are provided");
      AtomicInteger logins = new AtomicInteger();
      AtomicInteger signups = new AtomicInteger();
      form.view().setOnLogin(logins::incrementAndGet);
      form.view().setOnSignup(signups::incrementAndGet);
      form.login().fire();
      form.signup().fire();
      check(logins.get() == 1 && signups.get() == 1, "navigation invokes each callback once");
      form.view().setLoggedIn(true);
      check(!form.login().getParent().isVisible() && !form.login().getParent().isManaged(),
          "signed-in layout hides and unmanages authentication controls");
      form.view().setLoggedIn(false);
      check(form.login().getParent().isVisible() && form.login().getParent().isManaged(),
          "signed-out layout restores authentication controls");
      form.view().setOnLogin(null);
      form.view().setOnSignup(null);
      form.login().fire();
      form.signup().fire();
      check(form.login().isDisabled() && form.signup().isDisabled()
          && logins.get() == 1 && signups.get() == 1, "removing callbacks disables navigation");
      return null;
    });
  }

  private static void catalogAndSession(Stage stage) throws Exception {
    AtomicReference<Runnable> queued = new AtomicReference<>();
    AtomicBoolean offFx = new AtomicBoolean();
    AtomicBoolean presentedOnFx = new AtomicBoolean();
    AtomicInteger loads = new AtomicInteger();
    AtomicInteger logins = new AtomicInteger();
    AtomicInteger signups = new AtomicInteger();
    MarketViewModel model = new MarketViewModel();
    Session session = new Session();
    List<McpData> entries = List.of(
        new McpData("weather", "Weather", "", "https://example.test/mcp/weather", List.of()),
        new McpData("browser-1", "Web Browser", "", "https://example.test/mcp/one", List.of()),
        new McpData("web-search", "Web Search", "", "https://example.test/mcp/search", List.of()),
        new McpData("browser-2", "Web Browser", "", "https://example.test/mcp/two", List.of()));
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
            check(queued.compareAndSet(null, task), "exactly one startup load is queued");
          }).bind();
      check(loads.get() == 0 && queued.get() != null,
          "binding queues rather than executes loading");
      check(!current.login().getParent().isVisible(),
          "binding applies an existing signed-in state");
      session.logout();
      check(current.login().getParent().isVisible(), "logout updates the home controls");
      current.login().fire();
      current.signup().fire();
      check(logins.get() == 1 && signups.get() == 1, "binding registers navigation callbacks");
      return current;
    });
    queued.getAndSet(null).run();
    fx(() -> {
      check(offFx.get() && loads.get() == 1, "initial controller call runs once off the FX thread");
      check(model.isLoaded() && model.getMcps().equals(entries), "catalog results reach the model");
      check(presentedOnFx.get(), "catalog results are published on the FX thread");
      check(form.view().lookupAll(".mcp-card").size() == entries.size(),
          "binding renders the loaded catalog");
      TextInputControl search = (TextInputControl) form.view().lookup(".home-search-input");
      Pane cards = (Pane) form.view().lookup(".mcp-cards-flow");
      submitSearch(search, "web");
      check(displayedMcpIds(cards).equals(List.of("browser-1", "web-search", "browser-2", "weather")),
          "search displays ranked cards and preserves the order of tied IDs");
      submitSearch(search, "zzz");
      check(cards.getChildren().isEmpty(), "search with no matches clears the cards");
      submitSearch(search, "");
      check(displayedMcpIds(cards).equals(entries.stream().map(McpData::mcpId).toList()),
          "clearing search restores all cards in catalog order");
      model.showFailure("Catalog unavailable");
      check(form.view().lookupAll(".mcp-card").isEmpty(), "load failure clears the cards");
      model.showSuccess(entries);
      model.showSuccess(List.of());
      check(form.view().lookupAll(".mcp-card").isEmpty(), "an empty catalog clears the cards");
      session.login("u1", "alice", "alice@example.test");
      check(!form.login().getParent().isVisible(), "later login updates the home controls");
      session.logout();
      check(form.login().getParent().isVisible() && !form.login().isDisabled(),
          "logout restores usable navigation");
      check(loads.get() == 1, "authentication changes do not repeat the catalog request");
      return null;
    });
  }

  private static void submitSearch(TextInputControl input, String query) {
    input.setText(query);
    input.fireEvent(new KeyEvent(KeyEvent.KEY_PRESSED, "", "", KeyCode.ENTER,
        false, false, false, false));
  }

  private static List<String> displayedMcpIds(Pane cards) {
    return cards.getChildren().stream().map(McpCard.class::cast).map(McpCard::getMcpId).toList();
  }

  private static void requestFailures(Stage stage) throws Exception {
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

  private static void presentedFailure(Stage stage) throws Exception {
    AtomicReference<Runnable> queued = new AtomicReference<>();
    MarketViewModel model = new MarketViewModel();
    fx(() -> {
      LoadMcpsPresenter presenter = new LoadMcpsPresenter(model);
      binder(open(stage).view(), model,
          new LoadMcpsController(() -> presenter.prepareFailView("Catalog unavailable")),
          presenter::prepareRequestFailureView, new Session(), () -> {}, () -> {}, queued::set)
          .bind();
      return null;
    });
    queued.getAndSet(null).run();
    fx(() -> {
      check(model.getErrorMessage().equals("Catalog unavailable"),
          "normal load failure keeps the presenter's message");
      return null;
    });
  }

  /** Supplies real search and MCP kit wiring whose data access these checks must never reach. */
  private static HomePageBinder binder(HomeContent view, MarketViewModel model,
      LoadMcpsController controller, Runnable onRequestFailure, Session session,
      Runnable showLogin, Runnable showSignup, Executor executor) {
    McpkitViewModel mcpkitModel = new McpkitViewModel();
    SearchMarketViewModel searchModel = new SearchMarketViewModel();
    var add = AddToMcpkitFactory.create(new AddToMcpkitDataAccessInterface() {
      @Override
      public boolean exists(String userId, String serverId) {
        throw new AssertionError("MCP kit must not be queried");
      }

      @Override
      public List<McpServer> save(String userId, String serverId) {
        throw new AssertionError("MCP kit must not be modified");
      }
    }, mcpkitModel, session, Runnable::run);
    return new HomePageBinder(view, model, controller, onRequestFailure, searchModel,
        SearchMarketFactory.create(searchModel, Runnable::run), mcpkitModel, add.controller(),
        add.onRequestFailure(), session, showLogin, showSignup, executor);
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
    check(!model.isLoaded() && model.getMcps().isEmpty(),
        "request failure publishes failure state");
    check(model.getErrorMessage().equals("Unable to load marketplace servers. Please try again."),
        "request failure publishes the existing sanitized fallback message");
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

  private record Form(HomeContent view, Button login, Button signup) {}
}
