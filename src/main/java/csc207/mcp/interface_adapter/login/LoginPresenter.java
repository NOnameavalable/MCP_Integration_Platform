package csc207.mcp.interface_adapter.login;

import csc207.mcp.interface_adapter.notice.CommonNotices;
import csc207.mcp.interface_adapter.notice.NoticeViewModel;
import csc207.mcp.interface_adapter.notice.Notice;
import csc207.mcp.use_case.login.LoginFailure;
import csc207.mcp.use_case.login.LoginOutputBoundary;
import csc207.mcp.use_case.login.LoginOutputData;
import java.util.Objects;
import java.util.function.Consumer;
import javafx.application.Platform;

/**
 * Updates JavaFX-observable login state on the UI thread.
 *
 * <p>Credential errors stay in the login form. A request that cannot complete (for example the
 * server is unreachable) is shown as a toast through the shared {@link NoticeViewModel}, and the
 * form is reset with no in-form error.
 */
public final class LoginPresenter implements LoginOutputBoundary {
    private final LoginViewModel viewModel;
    private final NoticeViewModel notices;
    private final Consumer<Runnable> uiDispatcher;

    /** Requires a running JavaFX application when results are presented. */
    public LoginPresenter(LoginViewModel viewModel, NoticeViewModel notices) {
        this(viewModel, notices, LoginPresenter::dispatchToJavaFx);
    }

    /** Allows tests to dispatch results without starting the JavaFX toolkit. */
    public LoginPresenter(LoginViewModel viewModel, NoticeViewModel notices,
                          Consumer<Runnable> uiDispatcher) {
        this.viewModel = Objects.requireNonNull(viewModel);
        this.notices = Objects.requireNonNull(notices);
        this.uiDispatcher = Objects.requireNonNull(uiDispatcher);
    }

    @Override
    public void prepareSuccessView(LoginOutputData data) {
        Objects.requireNonNull(data);
        uiDispatcher.accept(() -> viewModel.showSuccess(
                data.getUserId(), data.getUsername(), data.getEmail()));
    }

    @Override
    public void prepareFailView(LoginFailure failure) {
        Objects.requireNonNull(failure);
        switch (failure) {
            case USER_NOT_FOUND -> showInForm("Incorrect username/email or password.");
            case WRONG_PASSWORD -> showInForm("Incorrect username/email or password.");
            case SERVER_UNREACHABLE -> showAsToast(CommonNotices.serverUnreachable());
            case NOT_CONFIGURED -> showAsToast(CommonNotices.notConfigured());
            case UNEXPECTED -> showAsToast(CommonNotices.unexpected());
        }
    }

    /**
     * Fallback for an exception that escaped the interactor; by now network and configuration
     * failures are reported through {@link #prepareFailView}, so what is left is a bug.
     */
    public void prepareRequestFailureView() {
        showAsToast(CommonNotices.unexpected());
    }

    private void showInForm(String message) {
        uiDispatcher.accept(() -> viewModel.showFailure(message));
    }

    /** Resets the form with no in-form error, so it leaves its busy state, then shows a toast. */
    private void showAsToast(Notice notice) {
        uiDispatcher.accept(() -> viewModel.showFailure(""));
        notices.publish(notice);
    }

    private static void dispatchToJavaFx(Runnable action) {
        if (Platform.isFxApplicationThread()) {
            action.run();
        } else {
            Platform.runLater(action);
        }
    }
}
