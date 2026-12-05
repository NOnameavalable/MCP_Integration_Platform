package csc207.mcp.frameworks_and_drivers.view.status;

import csc207.mcp.use_case.list_mcpkit.ListMcpkitDataAccessInterface;
import csc207.mcp.use_case.load_mcps.LoadMcpsDataAccessInterface;
import java.util.List;

/**
 * Opens the Home and MCP kit pages with fake DAOs that return no servers, after a short delay so
 * the loading state shows first. Type into the Home search box to see the no-match state.
 */
public final class StatusEmptyPreview {
    private static final long DELAY_MILLIS = 1200;

    private StatusEmptyPreview() {}

    /**
     * Launches the preview window.
     *
     * @param args command-line arguments passed to JavaFX
     */
    public static void main(String[] args) {
        LoadMcpsDataAccessInterface market = () -> {
            StatusPreviewApp.pause(DELAY_MILLIS);
            return List.of();
        };
        ListMcpkitDataAccessInterface mcpkit = userId -> {
            StatusPreviewApp.pause(DELAY_MILLIS);
            return List.of();
        };
        StatusPreviewApp.launch("Empty", market, mcpkit, args);
    }
}
