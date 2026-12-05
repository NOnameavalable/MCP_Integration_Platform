package csc207.mcp.interface_adapter.add_to_mcpkit;

import csc207.mcp.interface_adapter.mcpkit.McpkitState;
import csc207.mcp.interface_adapter.mcpkit.McpkitViewModel;
import csc207.mcp.interface_adapter.notice.CommonNotices;
import csc207.mcp.interface_adapter.notice.Notice;
import csc207.mcp.interface_adapter.notice.NoticeViewModel;
import csc207.mcp.use_case.add_to_mcpkit.AddToMcpkitFailure;
import csc207.mcp.use_case.add_to_mcpkit.AddToMcpkitOutputBoundary;
import csc207.mcp.use_case.add_to_mcpkit.AddToMcpkitOutputData;
import java.util.Objects;
import java.util.function.Consumer;
import javafx.application.Platform;

/**
 * Shows the result of adding a server to the MCP kit as a toast, and on success replaces the MCP
 * kit list with the one returned by the save.
 *
 * <p>Failures only publish a toast and leave the list untouched, so a later list update cannot
 * overwrite the reason the add failed.
 */
public final class AddToMcpkitPresenter implements AddToMcpkitOutputBoundary {
    private final NoticeViewModel notices;
    private final McpkitViewModel mcpkitViewModel;
    private final Consumer<Runnable> uiDispatcher;

    public AddToMcpkitPresenter(NoticeViewModel notices, McpkitViewModel mcpkitViewModel) {
        this(notices, mcpkitViewModel, AddToMcpkitPresenter::dispatchToJavaFx);
    }

    /** Allows tests to apply list updates without starting the JavaFX toolkit. */
    public AddToMcpkitPresenter(NoticeViewModel notices, McpkitViewModel mcpkitViewModel,
                                Consumer<Runnable> uiDispatcher) {
        this.notices = Objects.requireNonNull(notices);
        this.mcpkitViewModel = Objects.requireNonNull(mcpkitViewModel);
        this.uiDispatcher = Objects.requireNonNull(uiDispatcher);
    }

    @Override
    public void prepareSuccessView(AddToMcpkitOutputData data) {
        Objects.requireNonNull(data);
        uiDispatcher.accept(() -> mcpkitViewModel.setState(
                new McpkitState("", true, data.getMcpkitList())));
        notices.publish(Notice.success("Added to MCP kit", ""));
    }

    @Override
    public void prepareFailView(AddToMcpkitFailure failure) {
        Objects.requireNonNull(failure);
        notices.publish(switch (failure) {
            case NOT_LOGGED_IN -> Notice.error("Please log in", "Log in to add servers to your MCP kit.");
            case NOT_FOUND -> Notice.error("Server not found", "This MCP server is no longer available.");
            case ALREADY_IN_KIT -> Notice.info("Already in your MCP kit", "");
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
