package csc207.mcp.frameworks_and_drivers.view.status;

import csc207.mcp.use_case.list_mcpkit.ListMcpkitDataAccessInterface;
import csc207.mcp.use_case.load_mcps.LoadMcpsDataAccessInterface;
import java.util.List;
import java.util.concurrent.CountDownLatch;

/**
 * Opens the Home and MCP kit pages while both requests are still running: the fake DAOs never
 * return, so each page stays on its loading state (static icon and bouncing dots).
 */
public final class StatusLoadingPreview {
    private StatusLoadingPreview() {}

    /**
     * Launches the preview window.
     *
     * @param args command-line arguments passed to JavaFX
     */
    public static void main(String[] args) {
        CountDownLatch never = new CountDownLatch(1);
        LoadMcpsDataAccessInterface market = () -> {
            awaitForever(never);
            return List.of();
        };
        ListMcpkitDataAccessInterface mcpkit = userId -> {
            awaitForever(never);
            return List.of();
        };
        StatusPreviewApp.launch("Loading", market, mcpkit, args);
    }

    private static void awaitForever(CountDownLatch never) {
        try {
            never.await();
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
        }
    }
}
