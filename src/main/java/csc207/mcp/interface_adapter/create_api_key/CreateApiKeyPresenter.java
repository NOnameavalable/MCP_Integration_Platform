package csc207.mcp.interface_adapter.create_api_key;

import csc207.mcp.use_case.create_api_key.CreateApiKeyOutputBoundary;
import csc207.mcp.use_case.create_api_key.CreateApiKeyOutputData;
import javafx.application.Platform;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * Publishes API key creation results on the JavaFX thread. The transient creation DTO containing
 * the one-time raw secret is forwarded to {@link CreateApiKeyViewModel} without being retained in
 * observable state.
 */
public final class CreateApiKeyPresenter implements CreateApiKeyOutputBoundary {
    private final CreateApiKeyViewModel viewModel;
    private final Consumer<Runnable> uiDispatcher;

    /** Requires a running JavaFX application when results are presented. */
    public CreateApiKeyPresenter(CreateApiKeyViewModel viewModel) {
        this(viewModel, CreateApiKeyPresenter::dispatchToJavaFx);
    }

    /** Allows deterministic dispatch in tests without starting the JavaFX toolkit. */
    public CreateApiKeyPresenter(CreateApiKeyViewModel viewModel, Consumer<Runnable> uiDispatcher) {
        this.viewModel = Objects.requireNonNull(viewModel);
        this.uiDispatcher = Objects.requireNonNull(uiDispatcher);
    }

    @Override
    public void prepareSuccessView(CreateApiKeyOutputData output) {
        Objects.requireNonNull(output);
        uiDispatcher.accept(() -> viewModel.showSuccess(output.getKeyId(),
                output.getDisplayPrefix(), output.getCreatedAt(), output.getRawKey()));
    }

    @Override
    public void prepareFailView(String errorMessage) {
        Objects.requireNonNull(errorMessage);
        uiDispatcher.accept(() -> viewModel.showFailure(errorMessage));
    }

    /** Presents a generic error when an API key creation request cannot complete. */
    public void prepareRequestFailureView() {
        prepareFailView("Unable to create API key. Please try again.");
    }

    private static void dispatchToJavaFx(Runnable action) {
        if (Platform.isFxApplicationThread()) {
            action.run();
        } else {
            Platform.runLater(action);
        }
    }
}
