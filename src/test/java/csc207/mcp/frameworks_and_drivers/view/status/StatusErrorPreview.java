package csc207.mcp.frameworks_and_drivers.view.status;

import csc207.mcp.use_case.list_mcpkit.ListMcpkitDataAccessInterface;
import csc207.mcp.use_case.load_mcps.LoadMcpsDataAccessInterface;

/**
 * Opens the whole app, signed in, with fake marketplace and MCP kit DAOs that fail as an
 * unreachable gateway would. Home and the MCP kit page (open it from the sidebar) show the
 * failure; each request waits a moment first, so Retry shows the loading state before failing.
 */
public final class StatusErrorPreview {
    private static final long DELAY_MILLIS = 1200;

    private StatusErrorPreview() {}

    /**
     * Launches the preview window.
     *
     * @param args command-line arguments passed to JavaFX
     */
    public static void main(String[] args) {
        LoadMcpsDataAccessInterface market = () -> {
            StatusPreviewApp.pause(DELAY_MILLIS);
            throw new IllegalStateException("Fake gateway is unreachable");
        };
        ListMcpkitDataAccessInterface mcpkit = userId -> {
            StatusPreviewApp.pause(DELAY_MILLIS);
            throw new IllegalStateException("Fake gateway is unreachable");
        };
        StatusPreviewApp.launch("Error", market, mcpkit, args);
    }
}
