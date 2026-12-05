package csc207.mcp.interface_adapter.signup;

import csc207.mcp.interface_adapter.notice.CommonNotices;
import csc207.mcp.interface_adapter.notice.Notice;
import csc207.mcp.interface_adapter.notice.NoticeViewModel;
import csc207.mcp.use_case.signup.SignupFailure;
import csc207.mcp.use_case.signup.SignupOutputBoundary;
import csc207.mcp.use_case.signup.SignupOutputData;
import javafx.application.Platform;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * Updates JavaFX-observable signup state on the UI thread.
 *
 * <p>The result is always shown as a toast through the shared {@link NoticeViewModel}: a welcome
 * on success, and every failure, from an invalid field to an unreachable server.
 */
public final class SignupPresenter implements SignupOutputBoundary {
    private final SignupViewModel viewModel;
    private final NoticeViewModel notices;
    private final Consumer<Runnable> uiDispatcher;

    /** Requires a running JavaFX application when results are presented. */
    public SignupPresenter(SignupViewModel viewModel, NoticeViewModel notices) {
        this(viewModel, notices, SignupPresenter::dispatchToJavaFx);
    }

    /** Allows deterministic dispatch in tests without starting the JavaFX toolkit. */
    public SignupPresenter(SignupViewModel viewModel, NoticeViewModel notices,
                           Consumer<Runnable> uiDispatcher) {
        this.viewModel = Objects.requireNonNull(viewModel);
        this.notices = Objects.requireNonNull(notices);
        this.uiDispatcher = Objects.requireNonNull(uiDispatcher);
    }

    @Override
    public void prepareSuccessView(SignupOutputData outputData) {
        Objects.requireNonNull(outputData);
        uiDispatcher.accept(() -> viewModel.showSuccess(
                outputData.getUserId(), outputData.getUsername(), outputData.getEmail()));
        notices.publish(Notice.success("Account created", "Welcome, " + outputData.getUsername()
                + "! Log in with your username or email."));
    }

    @Override
    public void prepareFailView(SignupFailure failure) {
        Objects.requireNonNull(failure);
        showAsToast(switch (failure) {
            case MISSING_USERNAME -> Notice.error("Enter a username", "");
            case INVALID_EMAIL -> Notice.error("Enter a valid email address", "");
            case MISSING_PASSWORD -> Notice.error("Enter a password", "");
            case PASSWORDS_DO_NOT_MATCH ->
                    Notice.error("Passwords don't match", "Enter the same password in both fields.");
            case ALREADY_REGISTERED -> Notice.error("Account already exists",
                    "This username or email is already registered. Log in instead.");
            case SERVER_UNREACHABLE -> CommonNotices.serverUnreachable();
            case NOT_CONFIGURED -> CommonNotices.notConfigured();
            case UNEXPECTED -> CommonNotices.unexpected();
        });
    }

    /**
     * Fallback for an exception that escaped the interactor; network and configuration failures
     * are reported through {@link #prepareFailView}, so what is left is a bug.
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
