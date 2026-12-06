package csc207.mcp.app.binding;

import csc207.mcp.frameworks_and_drivers.view.content.LoginContent;
import csc207.mcp.interface_adapter.Session;
import csc207.mcp.interface_adapter.login.LoginController;
import csc207.mcp.interface_adapter.login.LoginViewModel;
import java.util.Objects;
import java.util.concurrent.Executor;

/** Connects the login form to the login use case, session state, and presentation state. */
public final class LoginPageBinder extends AsyncPageBinder {
    private final LoginContent view;
    private final LoginController controller;
    private final LoginViewModel model;
    private final Session session;
    private final Runnable showSignup;

    /** Creates a binder using a virtual background thread per login request. */
    public LoginPageBinder(LoginContent view, LoginController controller, LoginViewModel model,
            Runnable onRequestFailure, Session session, Runnable showSignup) {
        this(view, controller, model, onRequestFailure, session, showSignup,
                virtualExecutor("login-request"));
    }

    /** Creates a binder using the caller's background executor. */
    public LoginPageBinder(LoginContent view, LoginController controller, LoginViewModel model,
            Runnable onRequestFailure, Session session, Runnable showSignup, Executor executor) {
        super(executor, onRequestFailure);
        this.view = Objects.requireNonNull(view);
        this.controller = Objects.requireNonNull(controller);
        this.model = Objects.requireNonNull(model);
        this.session = Objects.requireNonNull(session);
        this.showSignup = Objects.requireNonNull(showSignup);
    }

    @Override
    public void bind() {
        view.setOnSignup(showSignup);
        model.stateProperty().addListener((observable, before, result) -> {
            view.clearPasswords();
            view.setBusy(false);
            if (result.isSuccessful()) {
                session.login(result.getUserId(), result.getUsername(), result.getEmail());
            }
        });
        view.setOnSubmit((identifier, password) -> {
            view.setBusy(true);
            runAsync(() -> controller.execute(identifier, password));
        });
    }
}
