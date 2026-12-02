package csc207.mcp.app;

import csc207.mcp.frameworks_and_drivers.view.content.HomeContent;
import csc207.mcp.frameworks_and_drivers.view.content.LoginContent;
import csc207.mcp.frameworks_and_drivers.view.content.SignupContent;
import csc207.mcp.interface_adapter.Session;
import csc207.mcp.interface_adapter.load_mcps.LoadMcpsController;
import csc207.mcp.interface_adapter.load_mcps.LoadMcpsPresenter;
import csc207.mcp.interface_adapter.login.LoginController;
import csc207.mcp.interface_adapter.login.LoginPresenter;
import csc207.mcp.interface_adapter.login.LoginViewModel;
import csc207.mcp.interface_adapter.signup.SignupController;
import csc207.mcp.interface_adapter.signup.SignupPresenter;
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
   * @param controller marketplace load controller
   * @param presenter presenter for catalog request failures
   * @param session current authentication session
   * @param showLogin navigation callback for login
   * @param showSignup navigation callback for registration
   */
  public static void bindHome(HomeContent view, LoadMcpsController controller,
      LoadMcpsPresenter presenter, Session session,
      Runnable showLogin, Runnable showSignup) {
    bindHome(view, controller, presenter, session, showLogin, showSignup,
        task -> Thread.ofVirtual().name("load-mcps-request").start(task));
  }

  /**
   * Wires home and queues the initial catalog load on a caller-owned executor.
   *
   * <p>Call once per page on the JavaFX application thread. The executor must run requests off
   * that thread; it remains owned by the caller. Presenters publish results on the JavaFX thread.
   *
   * @param view passive home page
   * @param controller marketplace load controller
   * @param presenter presenter for catalog request failures
   * @param session current authentication session
   * @param showLogin navigation callback for login
   * @param showSignup navigation callback for registration
   * @param executor background executor, injectable for deterministic tests
   */
  public static void bindHome(HomeContent view, LoadMcpsController controller,
      LoadMcpsPresenter presenter, Session session,
      Runnable showLogin, Runnable showSignup, Executor executor) {
    Objects.requireNonNull(view);
    Objects.requireNonNull(controller);
    Objects.requireNonNull(presenter);
    Objects.requireNonNull(session);
    Objects.requireNonNull(showLogin);
    Objects.requireNonNull(showSignup);
    Objects.requireNonNull(executor);
    view.setOnLogin(showLogin);
    view.setOnSignup(showSignup);
    session.addAuthStateListener(view::setLoggedIn);
    view.setLoggedIn(session.isLoggedIn());

    Task<Void> request = new Task<>() {
      @Override
      protected Void call() {
        controller.execute();
        return null;
      }
    };
    request.setOnFailed(event -> presenter.prepareRequestFailureView());
    request.setOnCancelled(event -> presenter.prepareRequestFailureView());
    try {
      executor.execute(request);
    } catch (RuntimeException failure) {
      presenter.prepareRequestFailureView();
    }
  }

  /**
   * Wires login using a virtual background thread for each request.
   *
   * @param view passive login page
   * @param controller login use-case controller
   * @param model observable login results
   * @param presenter presenter for login request failures
   * @param showSignup navigation callback for registration
   */
  public static void bindLogin(LoginContent view, LoginController controller,
      LoginViewModel model, LoginPresenter presenter, Runnable showSignup) {
    bindLogin(view, controller, model, presenter, showSignup,
        task -> Thread.ofVirtual().name("login-request").start(task));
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
   * @param presenter presenter for login request failures
   * @param showSignup navigation callback for registration
   * @param executor background executor, injectable for deterministic tests
   */
  public static void bindLogin(LoginContent view, LoginController controller,
      LoginViewModel model, LoginPresenter presenter, Runnable showSignup, Executor executor) {
    Objects.requireNonNull(view);
    Objects.requireNonNull(controller);
    Objects.requireNonNull(model);
    Objects.requireNonNull(presenter);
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
      Task<Void> request = new Task<>() {
        @Override
        protected Void call() {
          controller.execute(identifier, password);
          return null;
        }
      };
      request.setOnFailed(event -> presenter.prepareRequestFailureView());
      request.setOnCancelled(event -> presenter.prepareRequestFailureView());
      try {
        executor.execute(request);
      } catch (RuntimeException failure) {
        // Recover if starting the worker is rejected, including during application shutdown.
        presenter.prepareRequestFailureView();
      }
    });
  }

  /**
   * Wires signup using a virtual background thread for each request.
   *
   * @param view passive signup page
   * @param controller signup use-case controller
   * @param model observable signup results
   * @param presenter presenter for signup request failures
   * @param showLogin navigation callback for login
   */
  public static void bindSignup(SignupContent view, SignupController controller,
      SignupViewModel model, SignupPresenter presenter, Runnable showLogin) {
    bindSignup(view, controller, model, presenter, showLogin,
        task -> Thread.ofVirtual().name("signup-request").start(task));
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
   * @param presenter presenter for signup request failures
   * @param showLogin navigation callback for login
   * @param executor background executor, injectable for deterministic tests
   */
  public static void bindSignup(SignupContent view, SignupController controller,
      SignupViewModel model, SignupPresenter presenter, Runnable showLogin, Executor executor) {
    Objects.requireNonNull(view);
    Objects.requireNonNull(controller);
    Objects.requireNonNull(model);
    Objects.requireNonNull(presenter);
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
      Task<Void> request = new Task<>() {
        @Override
        protected Void call() {
          controller.execute(username, email, password, repeatPassword);
          return null;
        }
      };
      request.setOnFailed(event -> presenter.prepareRequestFailureView());
      request.setOnCancelled(event -> presenter.prepareRequestFailureView());
      try {
        executor.execute(request);
      } catch (RuntimeException failure) {
        // Recover if starting the worker is rejected, including during application shutdown.
        presenter.prepareRequestFailureView();
      }
    });
  }
}
