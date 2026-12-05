package csc207.mcp.interface_adapter.remove_from_mcpkit;

import csc207.mcp.interface_adapter.mcpkit.McpkitState;
import csc207.mcp.interface_adapter.mcpkit.McpkitViewModel;
import csc207.mcp.use_case.remove_from_mcpkit.RemoveFromMcpkitOutputBoundary;
import csc207.mcp.use_case.remove_from_mcpkit.RemoveFromMcpkitOutputData;
import java.util.Objects;
import java.util.function.Consumer;
import javafx.application.Platform;

/** Updates JavaFX-observable MCP kit state for removal operations on the UI thread. */
public class RemoveFromMcpkitPresenter implements RemoveFromMcpkitOutputBoundary {
    static final String REMOVED_MESSAGE = "Removed from your MCP kit.";
    static final String NOT_IN_MCPKIT_MESSAGE = "This server is not in your MCP kit.";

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
        String message = outputData.isRemoved()
                ? REMOVED_MESSAGE
                : NOT_IN_MCPKIT_MESSAGE;
        uiDispatcher.accept(() -> mcpkitViewModel.setState(
                new McpkitState(message, outputData.isRemoved(), outputData.getMcpkitList())));
    }

    /** Presents a sanitized MCP kit failure message when a background request cannot complete. */
    public void prepareRequestFailureView() {
        uiDispatcher.accept(() -> mcpkitViewModel.setState(new McpkitState(
                "Unable to remove the MCP server from your MCP kit. Please try again.",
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
