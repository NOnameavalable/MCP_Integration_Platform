package csc207.mcp.interface_adapter.remove_from_mcpkit;

import csc207.mcp.interface_adapter.mcpkit.McpkitState;
import csc207.mcp.interface_adapter.mcpkit.McpkitViewModel;
import csc207.mcp.use_case.remove_from_mcpkit.RemoveFromMcpkitOutputBoundary;
import csc207.mcp.use_case.remove_from_mcpkit.RemoveFromMcpkitOutputData;
import java.util.Objects;
import java.util.function.Consumer;
import javafx.application.Platform;

/** Updates JavaFX-observable toolkit state for removal operations on the UI thread. */
public class RemoveFromMcpkitPresenter implements RemoveFromMcpkitOutputBoundary {
    private final McpkitViewModel mcpkitViewModel;
    private final Consumer<Runnable> uiDispatcher;

    public RemoveFromMcpkitPresenter(McpkitViewModel mcpkitViewModel) {
        this(mcpkitViewModel, RemoveFromMcpkitPresenter::dispatchToJavaFx);
    }

    public RemoveFromMcpkitPresenter(McpkitViewModel mcpkitViewModel, Consumer<Runnable> uiDispatcher) {
        this.mcpkitViewModel = Objects.requireNonNull(mcpkitViewModel);
        this.uiDispatcher = Objects.requireNonNull(uiDispatcher);
    }

    @Override
    public void prepareView(RemoveFromMcpkitOutputData outputData) {
        Objects.requireNonNull(outputData);
        String statusText = outputData.isSuccess() ? "success" : "failed";
        String message = statusText + ", mcp:" + outputData.getMcpName() + ", mcpid:"
                + outputData.getMcpId() + "," + outputData.getMessage();
        uiDispatcher.accept(() -> mcpkitViewModel.setState(
                new McpkitState(message, outputData.isSuccess(), outputData.getMcpkitList())));
    }

    /** Presents a sanitized toolkit failure message when a background request cannot complete. */
    public void prepareRequestFailureView() {
        uiDispatcher.accept(() -> mcpkitViewModel.setState(new McpkitState(
                "Unable to remove the MCP server from your toolkit. Please try again.",
                false, mcpkitViewModel.getState().getMcpkitList())));
    }

    private static void dispatchToJavaFx(Runnable action) {
        if (Platform.isFxApplicationThread()) {
            action.run();
        } else {
            Platform.runLater(action);
        }
    }
}
