package csc207.mcp.frameworks_and_drivers.view;

import javafx.application.Platform;

/**
 * Starts the JavaFX toolkit once per test JVM. JUnit runs every test class in the same JVM, and
 * {@link Platform#startup(Runnable)} may only be called once, so UI tests call {@link #start()}
 * from a {@code @BeforeAll} method instead of starting and exiting the platform themselves.
 */
public final class FxToolkit {
    private static boolean started;

    private FxToolkit() { }

    /** Starts the toolkit if no test has started it yet, and keeps it alive between tests. */
    public static synchronized void start() {
        if (started) {
            return;
        }
        // Required by JavaFX 25 for HeaderBar, which the page header uses.
        System.setProperty("javafx.enablePreview", "true");
        try {
            Platform.startup(() -> { });
        } catch (IllegalStateException alreadyRunning) {
            // Started outside this helper, for example by an IDE runner; reuse it.
        }
        Platform.setImplicitExit(false);
        started = true;
    }
}
