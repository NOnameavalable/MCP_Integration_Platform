package csc207.mcp.app;

import csc207.mcp.frameworks_and_drivers.view.content.HomeContent;
import csc207.mcp.frameworks_and_drivers.view.content.LoginContent;
import csc207.mcp.frameworks_and_drivers.view.content.SignupContent;
import csc207.mcp.interface_adapter.MarketViewModel;
import csc207.mcp.interface_adapter.Session;
import csc207.mcp.interface_adapter.load_mcps.LoadMcpsController;
import csc207.mcp.interface_adapter.login.LoginController;
import csc207.mcp.interface_adapter.login.LoginViewModel;
import csc207.mcp.interface_adapter.signup.SignupController;
import csc207.mcp.interface_adapter.signup.SignupViewModel;
import java.util.Objects;
import java.util.concurrent.Executor;
import javafx.concurrent.Task;

/** Connects passive application pages to use cases and observable presentation state. */
public final class AppPageBindings {
  private AppPageBindings() {}

  /**
   * Wires home using a virtual background thread for the initial catalog request.
   *
   * @param view passive home page
   * @param model observable marketplace results
   * @param controller marketplace load controller
   * @param onRequestFailure callback for catalog request failures on the JavaFX thread
   * @param session current authentication session
   * @param showLogin navigation callback for login
   * @param showSignup navigation callback for registration
   */
  public static void bindHome(HomeContent view, MarketViewModel model,
      LoadMcpsController controller, Runnable onRequestFailure, Session session,
      Runnable showLogin, Runnable showSignup) {
    bindHome(view, model, controller, onRequestFailure, session, showLogin, showSignup,
        virtualExecutor("load-mcps-request"));
  }

  /**
   * Wires home and queues the initial catalog load on a caller-owned executor.
   *
   * <p>Call once per page on the JavaFX application thread. The executor must run requests off
   * that thread; it remains owned by the caller. Presenters publish results on the JavaFX thread.
   *
   * @param view passive home page
   * @param model observable marketplace results
   * @param controller marketplace load controller
   * @param onRequestFailure callback for catalog request failures on the JavaFX thread
   * @param session current authentication session
   * @param showLogin navigation callback for login
   * @param showSignup navigation callback for registration
   * @param executor background executor, injectable for deterministic tests
   */
  public static void bindHome(HomeContent view, MarketViewModel model,
      LoadMcpsController controller, Runnable onRequestFailure, Session session,
      Runnable showLogin, Runnable showSignup, Executor executor) {
    Objects.requireNonNull(view);
    Objects.requireNonNull(model);
    Objects.requireNonNull(controller);
    Objects.requireNonNull(onRequestFailure);
    Objects.requireNonNull(session);
    Objects.requireNonNull(showLogin);
    Objects.requireNonNull(showSignup);
    Objects.requireNonNull(executor);
    view.setOnLogin(showLogin);
    view.setOnSignup(showSignup);
    session.addAuthStateListener(view::setLoggedIn);
    view.setLoggedIn(session.isLoggedIn());

    model.stateProperty().addListener((observable, before, state) -> renderMarket(view, state));
    renderMarket(view, model.getState());
    runAsync(executor, controller::execute, onRequestFailure);
  }

  /**
   * Wires login using a virtual background thread for each request.
   *
   * @param view passive login page
   * @param controller login use-case controller
   * @param model observable login results
   * @param onRequestFailure callback for login request failures on the JavaFX thread
   * @param showSignup navigation callback for registration
   */
  public static void bindLogin(LoginContent view, LoginController controller,
      LoginViewModel model, Runnable onRequestFailure, Runnable showSignup) {
    bindLogin(view, controller, model, onRequestFailure, showSignup,
        virtualExecutor("login-request"));
  }

  /**
   * Wires login with an application-owned or test-controlled executor.
   *
   * <p>Call once per page on the JavaFX application thread. The executor must run requests off
   * that thread; it remains owned by the caller. Presenters publish results on the JavaFX thread.
   *
   * @param view passive login page
   * @param controller login use-case controller
   * @param model observable login results
   * @param onRequestFailure callback for login request failures on the JavaFX thread
   * @param showSignup navigation callback for registration
   * @param executor background executor, injectable for deterministic tests
   */
  public static void bindLogin(LoginContent view, LoginController controller,
      LoginViewModel model, Runnable onRequestFailure, Runnable showSignup, Executor executor) {
    Objects.requireNonNull(view);
    Objects.requireNonNull(controller);
    Objects.requireNonNull(model);
    Objects.requireNonNull(onRequestFailure);
    Objects.requireNonNull(showSignup);
    Objects.requireNonNull(executor);
    view.setOnSignup(showSignup);
    model.stateProperty().addListener((observable, before, result) -> {
      view.clearPassword();
      view.setBusy(false);
      view.showError(result.getErrorMessage());
    });
    view.setOnSubmit((identifier, password) -> {
      view.setBusy(true);
      runAsync(executor, () -> controller.execute(identifier, password), onRequestFailure);
    });
  }

  /**
   * Wires signup using a virtual background thread for each request.
   *
   * @param view passive signup page
   * @param controller signup use-case controller
   * @param model observable signup results
   * @param onRequestFailure callback for signup request failures on the JavaFX thread
   * @param showLogin navigation callback for login
   */
  public static void bindSignup(SignupContent view, SignupController controller,
      SignupViewModel model, Runnable onRequestFailure, Runnable showLogin) {
    bindSignup(view, controller, model, onRequestFailure, showLogin,
        virtualExecutor("signup-request"));
  }

  /**
   * Wires signup with an application-owned or test-controlled executor.
   *
   * <p>Call once per page on the JavaFX application thread. The executor must run requests off
   * that thread; it remains owned by the caller. Presenters publish results on the JavaFX thread.
   *
   * @param view passive signup page
   * @param controller signup use-case controller
   * @param model observable signup results
   * @param onRequestFailure callback for signup request failures on the JavaFX thread
   * @param showLogin navigation callback for login
   * @param executor background executor, injectable for deterministic tests
   */
  public static void bindSignup(SignupContent view, SignupController controller,
      SignupViewModel model, Runnable onRequestFailure, Runnable showLogin, Executor executor) {
    Objects.requireNonNull(view);
    Objects.requireNonNull(controller);
    Objects.requireNonNull(model);
    Objects.requireNonNull(onRequestFailure);
    Objects.requireNonNull(showLogin);
    Objects.requireNonNull(executor);
    view.setOnLogin(showLogin);
    model.stateProperty().addListener((observable, before, result) -> {
      view.setBusy(false);
      view.clearPasswords();
      view.showMessage(result.getErrorMessage());
    });
    view.setOnSubmit((username, email, password, repeatPassword) -> {
      view.setBusy(true);
      runAsync(executor, () -> controller.execute(username, email, password, repeatPassword),
          onRequestFailure);
    });
  }

  private static void renderMarket(HomeContent view, MarketViewModel.State state) {
    if (!state.isLoaded() && state.getErrorMessage().isEmpty()) {
      view.showLoading();
    } else if (!state.isLoaded()) {
      view.showMcps(state.getMcps());
      view.showError(state.getErrorMessage());
    } else if (state.getMcps().isEmpty()) {
      view.showEmpty();
    } else {
      view.showMcps(state.getMcps());
    }
  }

  private static void runAsync(Executor executor, Runnable work, Runnable onRequestFailure) {
    Task<Void> request = new Task<>() {
      @Override
      protected Void call() {
        work.run();
        return null;
      }
    };
    request.setOnFailed(event -> onRequestFailure.run());
    request.setOnCancelled(event -> onRequestFailure.run());
    try {
      executor.execute(request);
    } catch (RuntimeException failure) {
      onRequestFailure.run();
    }
  }

  private static Executor virtualExecutor(String threadName) {
    return task -> Thread.ofVirtual().name(threadName).start(task);
  }
}
