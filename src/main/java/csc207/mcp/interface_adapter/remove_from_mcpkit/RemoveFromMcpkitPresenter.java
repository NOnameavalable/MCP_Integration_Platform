package csc207.mcp.interface_adapter.remove_from_mcpkit;

import csc207.mcp.interface_adapter.mcpkit.McpkitState;
import csc207.mcp.interface_adapter.mcpkit.McpkitViewModel;
import csc207.mcp.interface_adapter.notice.CommonNotices;
import csc207.mcp.interface_adapter.notice.Notice;
import csc207.mcp.interface_adapter.notice.NoticeViewModel;
import csc207.mcp.use_case.remove_from_mcpkit.RemoveFromMcpkitFailure;
import csc207.mcp.use_case.remove_from_mcpkit.RemoveFromMcpkitOutputBoundary;
import csc207.mcp.use_case.remove_from_mcpkit.RemoveFromMcpkitOutputData;
import java.util.Objects;
import java.util.function.Consumer;
import javafx.application.Platform;

/**
 * Shows the result of removing a server from the MCP kit as a toast, and on success replaces the
 * MCP kit list with the one read after the delete.
 *
 * <p>Failures only publish a toast and leave the list untouched.
 */
public class RemoveFromMcpkitPresenter implements RemoveFromMcpkitOutputBoundary {
    private final NoticeViewModel notices;
    private final McpkitViewModel mcpkitViewModel;
    private final Consumer<Runnable> uiDispatcher;

    public RemoveFromMcpkitPresenter(NoticeViewModel notices, McpkitViewModel mcpkitViewModel) {
        this(notices, mcpkitViewModel, RemoveFromMcpkitPresenter::dispatchToJavaFx);
    }

    /** Allows tests to apply list updates without starting the JavaFX toolkit. */
    public RemoveFromMcpkitPresenter(NoticeViewModel notices, McpkitViewModel mcpkitViewModel,
            Consumer<Runnable> uiDispatcher) {
        this.notices = Objects.requireNonNull(notices);
        this.mcpkitViewModel = Objects.requireNonNull(mcpkitViewModel);
        this.uiDispatcher = Objects.requireNonNull(uiDispatcher);
    }

    @Override
    public void prepareSuccessView(RemoveFromMcpkitOutputData outputData) {
        Objects.requireNonNull(outputData);
        uiDispatcher.accept(() -> mcpkitViewModel.setState(
                new McpkitState("", true, outputData.getMcpkitList())));
        notices.publish(outputData.isRemoved()
                ? Notice.success("Removed from your MCP kit", "")
                : Notice.info("Already removed", "This server was not in your MCP kit."));
    }

    @Override
    public void prepareFailView(RemoveFromMcpkitFailure failure) {
        Objects.requireNonNull(failure);
        notices.publish(switch (failure) {
            case NOT_LOGGED_IN -> Notice.error("Please log in", "Log in to change your MCP kit.");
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
        notices.publish(CommonNotices.unexpected());
    }

    private static void dispatchToJavaFx(Runnable action) {
        if (Platform.isFxApplicationThread()) {
            action.run();
        } else {
            Platform.runLater(action);
        }
    }
}
