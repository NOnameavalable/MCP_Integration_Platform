package csc207.mcp.interface_adapter.revoke_api_key;

import csc207.mcp.interface_adapter.notice.CommonNotices;
import csc207.mcp.interface_adapter.notice.Notice;
import csc207.mcp.interface_adapter.notice.NoticeViewModel;
import csc207.mcp.use_case.revoke_api_key.RevokeApiKeyFailure;
import csc207.mcp.use_case.revoke_api_key.RevokeApiKeyOutputBoundary;
import csc207.mcp.use_case.revoke_api_key.RevokeApiKeyOutputData;
import javafx.application.Platform;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * Publishes API key revocation results: the page state on the JavaFX thread, and the message as a
 * toast through the shared {@link NoticeViewModel}.
 */
public final class RevokeApiKeyPresenter implements RevokeApiKeyOutputBoundary {
    private final RevokeApiKeyViewModel viewModel;
    private final NoticeViewModel notices;
    private final Consumer<Runnable> uiDispatcher;

    /** Requires a running JavaFX application when results are presented. */
    public RevokeApiKeyPresenter(RevokeApiKeyViewModel viewModel, NoticeViewModel notices) {
        this(viewModel, notices, RevokeApiKeyPresenter::dispatchToJavaFx);
    }

    /** Allows deterministic dispatch in tests without starting the JavaFX toolkit. */
    public RevokeApiKeyPresenter(RevokeApiKeyViewModel viewModel, NoticeViewModel notices,
            Consumer<Runnable> uiDispatcher) {
        this.viewModel = Objects.requireNonNull(viewModel);
        this.notices = Objects.requireNonNull(notices);
        this.uiDispatcher = Objects.requireNonNull(uiDispatcher);
    }

    @Override
    public void prepareSuccessView(RevokeApiKeyOutputData output) {
        Objects.requireNonNull(output);
        uiDispatcher.accept(() -> viewModel.showSuccess(output.getKeyId(), output.isAlreadyRevoked()));
        notices.publish(output.isAlreadyRevoked()
                ? Notice.info("Already revoked", "This API key was already revoked.")
                : Notice.success("API key revoked", ""));
    }

    @Override
    public void prepareFailView(RevokeApiKeyFailure failure) {
        Objects.requireNonNull(failure);
        showAsToast(switch (failure) {
            case NOT_SELECTED -> Notice.error("Select an API key", "Choose the key you want to revoke.");
            case NOT_LOGGED_IN -> Notice.error("Please log in", "Log in to revoke an API key.");
            case NOT_OWNED -> Notice.error("API key unavailable",
                    "This key does not exist or belongs to another account.");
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
