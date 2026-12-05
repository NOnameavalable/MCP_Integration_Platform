package csc207.mcp.interface_adapter.create_api_key;

import csc207.mcp.interface_adapter.notice.CommonNotices;
import csc207.mcp.interface_adapter.notice.Notice;
import csc207.mcp.interface_adapter.notice.NoticeViewModel;
import csc207.mcp.use_case.create_api_key.CreateApiKeyFailure;
import csc207.mcp.use_case.create_api_key.CreateApiKeyOutputBoundary;
import csc207.mcp.use_case.create_api_key.CreateApiKeyOutputData;
import javafx.application.Platform;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * Publishes API key creation results on the JavaFX thread. The transient creation DTO containing
 * the one-time raw secret is forwarded to {@link CreateApiKeyViewModel} without being retained in
 * observable state.
 *
 * <p>A success stays on the page, because the one-time secret must remain visible to be copied.
 * Failures are shown as toasts through the shared {@link NoticeViewModel}.
 */
public final class CreateApiKeyPresenter implements CreateApiKeyOutputBoundary {
    private final CreateApiKeyViewModel viewModel;
    private final NoticeViewModel notices;
    private final Consumer<Runnable> uiDispatcher;

    /** Requires a running JavaFX application when results are presented. */
    public CreateApiKeyPresenter(CreateApiKeyViewModel viewModel, NoticeViewModel notices) {
        this(viewModel, notices, CreateApiKeyPresenter::dispatchToJavaFx);
    }

    /** Allows deterministic dispatch in tests without starting the JavaFX toolkit. */
    public CreateApiKeyPresenter(CreateApiKeyViewModel viewModel, NoticeViewModel notices,
            Consumer<Runnable> uiDispatcher) {
        this.viewModel = Objects.requireNonNull(viewModel);
        this.notices = Objects.requireNonNull(notices);
        this.uiDispatcher = Objects.requireNonNull(uiDispatcher);
    }

    @Override
    public void prepareSuccessView(CreateApiKeyOutputData output) {
        Objects.requireNonNull(output);
        uiDispatcher.accept(() -> {
            viewModel.showSuccess(output.getKeyId(),
                    output.getDisplayPrefix(), output.getCreatedAt(), output.getRawKey());
            notices.publish(Notice.success("API key created",
                    "Save the secret before closing the dialog."));
        });
    }

    @Override
    public void prepareFailView(CreateApiKeyFailure failure) {
        Objects.requireNonNull(failure);
        showAsToast(switch (failure) {
            case NOT_LOGGED_IN -> Notice.error("Please log in", "Log in to create an API key.");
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

    /** Resets the page with no inline error, so it leaves its busy state, then shows a toast. */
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
