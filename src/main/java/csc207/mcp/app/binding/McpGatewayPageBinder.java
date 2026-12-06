package csc207.mcp.app.binding;

import csc207.mcp.frameworks_and_drivers.view.content.McpGatewayContent;
import csc207.mcp.interface_adapter.mcpkit.McpkitState;
import csc207.mcp.interface_adapter.mcpkit.McpkitViewModel;
import java.util.Objects;

/**
 * Connects the MCP Gateway page to the configured endpoint and the shared MCP kit state. The page
 * starts no requests of its own; the MCP kit is loaded by the other pages. Only signed-in users
 * reach the page, which {@link PageNavigator} enforces.
 */
public final class McpGatewayPageBinder implements PageBinder {
    private final McpGatewayContent view;
    private final McpkitViewModel mcpkitModel;
    private final String endpoint;

    /** Creates a binder for {@code view}; {@code endpoint} may be null when not configured. */
    public McpGatewayPageBinder(McpGatewayContent view, McpkitViewModel mcpkitModel,
            String endpoint) {
        this.view = Objects.requireNonNull(view);
        this.mcpkitModel = Objects.requireNonNull(mcpkitModel);
        this.endpoint = endpoint;
    }

    @Override
    public void bind() {
        view.setEndpoint(endpoint);

        mcpkitModel.stateProperty().addListener((observable, before, state) -> renderMcpkit(state));
        renderMcpkit(mcpkitModel.getState());
    }

    private void renderMcpkit(McpkitState state) {
        McpkitState shown = state == null ? new McpkitState() : state;
        view.showMcpkitSummary(shown.getMcpCount(), shown.getToolCount());
    }
}
