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
 * <p>Problems the user can fix in the form are shown in the form. A request that cannot complete
 * (for example the server is unreachable) is shown as a toast through the shared
 * {@link NoticeViewModel}, and the form is reset with no in-form error.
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
    }

    @Override
    public void prepareFailView(SignupFailure failure) {
        Objects.requireNonNull(failure);
        switch (failure) {
            case MISSING_USERNAME -> showInForm("Please enter a username.");
            case INVALID_EMAIL -> showInForm("Please enter a valid email address.");
            case MISSING_PASSWORD -> showInForm("Please enter a password.");
            case PASSWORDS_DO_NOT_MATCH -> showInForm("The passwords do not match.");
            case ALREADY_REGISTERED -> showInForm("This username or email is already registered.");
            case SERVER_UNREACHABLE -> showAsToast(CommonNotices.serverUnreachable());
            case NOT_CONFIGURED -> showAsToast(CommonNotices.notConfigured());
            case UNEXPECTED -> showAsToast(CommonNotices.unexpected());
        }
    }

    /**
     * Fallback for an exception that escaped the interactor; network and configuration failures
     * are reported through {@link #prepareFailView}, so what is left is a bug.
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
