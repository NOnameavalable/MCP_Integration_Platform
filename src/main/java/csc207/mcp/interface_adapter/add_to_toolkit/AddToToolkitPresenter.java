package csc207.mcp.interface_adapter.add_to_toolkit;

import csc207.mcp.interface_adapter.mcpkit.McpkitState;
import csc207.mcp.interface_adapter.mcpkit.McpkitViewModel;
import csc207.mcp.use_case.add_to_toolkit.AddToToolkitOutputBoundary;
import csc207.mcp.use_case.add_to_toolkit.AddToToolkitOutputData;
import java.util.Objects;
import java.util.function.Consumer;
import javafx.application.Platform;

/** Publishes add feedback while ListMcpkit supplies the toolkit entries. */
public final class AddToToolkitPresenter implements AddToToolkitOutputBoundary {
    private final McpkitViewModel viewModel;
    private final Consumer<Runnable> uiDispatcher;

    public AddToToolkitPresenter(McpkitViewModel viewModel) {
        this(viewModel, AddToToolkitPresenter::dispatchToJavaFx);
    }

    public AddToToolkitPresenter(McpkitViewModel viewModel, Consumer<Runnable> uiDispatcher) {
        this.viewModel = Objects.requireNonNull(viewModel);
        this.uiDispatcher = Objects.requireNonNull(uiDispatcher);
    }

    @Override
    public void prepareSuccessView(AddToToolkitOutputData data) {
        Objects.requireNonNull(data);
        updateStatus("Added to toolkit successfully.", true);
    }

    @Override
    public void prepareFailView(String errorMessage) {
        Objects.requireNonNull(errorMessage);
        updateStatus(errorMessage, false);
    }

    /** Presents a sanitized toolkit failure message when a background request cannot complete. */
    public void prepareRequestFailureView() {
        prepareFailView("Unable to add the MCP server to your toolkit. Please try again.");
    }

    private void updateStatus(String message, boolean success) {
        uiDispatcher.accept(() -> viewModel.setState(new McpkitState(
                message, success, viewModel.getState().getMcpkitList())));
    }

    private static void dispatchToJavaFx(Runnable action) {
        if (Platform.isFxApplicationThread()) {
            action.run();
        } else {
            Platform.runLater(action);
        }
    }
}
