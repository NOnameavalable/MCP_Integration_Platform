package csc207.mcp.interface_adapter.add_to_mcpkit;

import csc207.mcp.interface_adapter.mcpkit.McpkitState;
import csc207.mcp.interface_adapter.mcpkit.McpkitViewModel;
import csc207.mcp.use_case.add_to_mcpkit.AddToMcpkitOutputBoundary;
import csc207.mcp.use_case.add_to_mcpkit.AddToMcpkitOutputData;
import java.util.Objects;
import java.util.function.Consumer;
import javafx.application.Platform;

/** Publishes add feedback while ListMcpkit supplies the MCP kit entries. */
public final class AddToMcpkitPresenter implements AddToMcpkitOutputBoundary {
    private final McpkitViewModel viewModel;
    private final Consumer<Runnable> uiDispatcher;

    public AddToMcpkitPresenter(McpkitViewModel viewModel) {
        this(viewModel, AddToMcpkitPresenter::dispatchToJavaFx);
    }

    public AddToMcpkitPresenter(McpkitViewModel viewModel, Consumer<Runnable> uiDispatcher) {
        this.viewModel = Objects.requireNonNull(viewModel);
        this.uiDispatcher = Objects.requireNonNull(uiDispatcher);
    }

    @Override
    public void prepareSuccessView(AddToMcpkitOutputData data) {
        Objects.requireNonNull(data);
        updateStatus("Added to MCP kit successfully.", true);
    }

    @Override
    public void prepareFailView(String errorMessage) {
        Objects.requireNonNull(errorMessage);
        updateStatus(errorMessage, false);
    }

    /** Presents a sanitized MCP kit failure message when a background request cannot complete. */
    public void prepareRequestFailureView() {
        prepareFailView("Unable to add the MCP server to your MCP kit. Please try again.");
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
