package csc207.mcp.interface_adapter.list_mcpkit;

import csc207.mcp.interface_adapter.mcpkit.McpkitState;
import csc207.mcp.interface_adapter.mcpkit.McpkitViewModel;
import csc207.mcp.use_case.list_mcpkit.ListMcpkitOutputBoundary;
import csc207.mcp.use_case.list_mcpkit.ListMcpkitOutputData;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;
import javafx.application.Platform;

/** Updates JavaFX-observable MCP kit state for list operations on the UI thread. */
public final class ListMcpkitPresenter implements ListMcpkitOutputBoundary {
  private final McpkitViewModel mcpkitViewModel;
  private final Consumer<Runnable> uiDispatcher;

  /** Creates a presenter that updates the view model on the JavaFX application thread. */
  public ListMcpkitPresenter(McpkitViewModel mcpkitViewModel) {
    this(mcpkitViewModel, ListMcpkitPresenter::dispatchToJavaFx);
  }

  /** Creates a presenter that updates the view model through {@code uiDispatcher}. */
  public ListMcpkitPresenter(McpkitViewModel mcpkitViewModel, Consumer<Runnable> uiDispatcher) {
    this.mcpkitViewModel = Objects.requireNonNull(mcpkitViewModel);
    this.uiDispatcher = Objects.requireNonNull(uiDispatcher);
  }

  @Override
  public void prepareView(ListMcpkitOutputData outputdata) {
    Objects.requireNonNull(outputdata);
    uiDispatcher.accept(() -> mcpkitViewModel.setState(new McpkitState(outputdata.getMessage(),
        outputdata.isSuccess(), outputdata.getMcpkitList())));
  }

  /** Presents a sanitized MCP kit failure message when a background request cannot complete. */
  public void prepareRequestFailureView() {
    uiDispatcher.accept(() -> mcpkitViewModel.setState(new McpkitState(
        "Unable to load your MCP kit. Please try again.", false, List.of())));
  }

  private static void dispatchToJavaFx(Runnable action) {
    if (Platform.isFxApplicationThread()) {
      action.run();
    } else {
      Platform.runLater(action);
    }
  }
}
