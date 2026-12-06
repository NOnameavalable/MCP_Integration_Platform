package csc207.mcp.app.binding;

import csc207.mcp.frameworks_and_drivers.view.content.SignupContent;
import csc207.mcp.interface_adapter.signup.SignupController;
import csc207.mcp.interface_adapter.signup.SignupViewModel;
import java.util.Objects;
import java.util.concurrent.Executor;

/** Connects the signup form to the signup use case and its presentation state. */
public final class SignupPageBinder extends AsyncPageBinder {
    private final SignupContent view;
    private final SignupController controller;
    private final SignupViewModel model;
    private final Runnable showLogin;

    /** Creates a binder using a virtual background thread per signup request. */
    public SignupPageBinder(SignupContent view, SignupController controller, SignupViewModel model,
            Runnable onRequestFailure, Runnable showLogin) {
        this(view, controller, model, onRequestFailure, showLogin,
                virtualExecutor("signup-request"));
    }

    /** Creates a binder using the caller's background executor. */
    public SignupPageBinder(SignupContent view, SignupController controller, SignupViewModel model,
            Runnable onRequestFailure, Runnable showLogin, Executor executor) {
        super(executor, onRequestFailure);
        this.view = Objects.requireNonNull(view);
        this.controller = Objects.requireNonNull(controller);
        this.model = Objects.requireNonNull(model);
        this.showLogin = Objects.requireNonNull(showLogin);
    }

    @Override
    public void bind() {
        view.setOnLogin(showLogin);
        model.stateProperty().addListener((observable, before, result) -> {
            view.setBusy(false);
            view.clearPasswords();
            // The presenter has already shown the result as a toast.
            if (result.isSuccessful()) {
                showLogin.run();
            }
        });
        view.setOnSubmit((username, email, password, repeatPassword) -> {
            view.setBusy(true);
            runAsync(() -> controller.execute(username, email, password, repeatPassword));
        });
    }
}
