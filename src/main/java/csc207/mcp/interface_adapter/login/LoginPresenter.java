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
 * <p>Every failure, from an empty field to an unreachable server, is shown as a toast through the
 * shared {@link NoticeViewModel}; the form only leaves its busy state.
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
        showAsToast(switch (failure) {
            case MISSING_IDENTIFIER -> Notice.error("Enter your username or email", "");
            case MISSING_PASSWORD -> Notice.error("Enter your password", "");
            // One message for both, so the form does not reveal which accounts exist.
            case USER_NOT_FOUND, WRONG_PASSWORD ->
                    Notice.error("Can't log in", "Incorrect username/email or password.");
            case SERVER_UNREACHABLE -> CommonNotices.serverUnreachable();
            case NOT_CONFIGURED -> CommonNotices.notConfigured();
            case UNEXPECTED -> CommonNotices.unexpected();
        });
    }

    /**
     * Fallback for an exception that escaped the interactor; by now network and configuration
     * failures are reported through {@link #prepareFailView}, so what is left is a bug.
     */
    public void prepareRequestFailureView() {
        showAsToast(CommonNotices.unexpected());
    }

    /** Lets the form leave its busy state, then shows the toast. */
    private void showAsToast(Notice notice) {
        uiDispatcher.accept(viewModel::showFailure);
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
