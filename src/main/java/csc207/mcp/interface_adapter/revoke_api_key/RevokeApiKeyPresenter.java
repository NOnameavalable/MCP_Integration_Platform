package csc207.mcp.interface_adapter.revoke_api_key;

import csc207.mcp.use_case.revoke_api_key.RevokeApiKeyOutputBoundary;
import csc207.mcp.use_case.revoke_api_key.RevokeApiKeyOutputData;
import javafx.application.Platform;
import java.util.Objects;
import java.util.function.Consumer;

/** Publishes confirmed API key revocation results on the JavaFX thread. */
public final class RevokeApiKeyPresenter implements RevokeApiKeyOutputBoundary {
    private final RevokeApiKeyViewModel viewModel;
    private final Consumer<Runnable> uiDispatcher;

    /** Requires a running JavaFX application when results are presented. */
    public RevokeApiKeyPresenter(RevokeApiKeyViewModel viewModel) {
        this(viewModel, RevokeApiKeyPresenter::dispatchToJavaFx);
    }

    /** Allows deterministic dispatch in tests without starting the JavaFX toolkit. */
    public RevokeApiKeyPresenter(RevokeApiKeyViewModel viewModel, Consumer<Runnable> uiDispatcher) {
        this.viewModel = Objects.requireNonNull(viewModel);
        this.uiDispatcher = Objects.requireNonNull(uiDispatcher);
    }

    @Override
    public void prepareSuccessView(RevokeApiKeyOutputData output) {
        Objects.requireNonNull(output);
        uiDispatcher.accept(() -> viewModel.showSuccess(output.getKeyId(), output.isAlreadyRevoked()));
    }

    @Override
    public void prepareFailView(String errorMessage) {
        Objects.requireNonNull(errorMessage);
        uiDispatcher.accept(() -> viewModel.showFailure(errorMessage));
    }

    /** Presents a generic error when a revocation request cannot complete. */
    public void prepareRequestFailureView() {
        prepareFailView("Unable to revoke API key. Please try again.");
    }

    private static void dispatchToJavaFx(Runnable action) {
        if (Platform.isFxApplicationThread()) {
            action.run();
        } else {
            Platform.runLater(action);
        }
    }
}
