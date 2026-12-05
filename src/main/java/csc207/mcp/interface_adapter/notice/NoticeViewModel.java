package csc207.mcp.interface_adapter.notice;

import java.util.Objects;
import java.util.function.Consumer;
import javafx.application.Platform;

/**
 * App-wide channel that presenters publish {@link Notice}s to.
 *
 * <p>Notices are events, not state: each {@link #publish} reaches the listener once, even when it
 * equals the previous notice, and nothing is kept afterwards. One instance is created in the
 * composition root and shared by every presenter; the composition root also sets the single
 * listener (the toast stack).
 */
public final class NoticeViewModel {
    private final Consumer<Runnable> uiDispatcher;
    private Consumer<Notice> listener = notice -> { };

    /** Creates a view model that delivers notices on the JavaFX application thread. */
    public NoticeViewModel() {
        this(NoticeViewModel::runOnFxThread);
    }

    /**
     * Creates a view model with a custom dispatcher; tests pass {@code Runnable::run}.
     *
     * @param uiDispatcher runs each delivery on the UI thread
     */
    public NoticeViewModel(Consumer<Runnable> uiDispatcher) {
        this.uiDispatcher = Objects.requireNonNull(uiDispatcher, "uiDispatcher");
    }

    /**
     * Sets the one listener that receives notices, replacing any earlier one.
     *
     * @param listener receives each published notice on the UI thread
     */
    public void setListener(Consumer<Notice> listener) {
        this.listener = Objects.requireNonNull(listener, "listener");
    }

    /**
     * Sends a notice to the listener. Safe to call from any thread.
     *
     * @param notice the notice to show
     */
    public void publish(Notice notice) {
        Objects.requireNonNull(notice, "notice");
        uiDispatcher.accept(() -> listener.accept(notice));
    }

    private static void runOnFxThread(Runnable action) {
        if (Platform.isFxApplicationThread()) {
            action.run();
        } else {
            Platform.runLater(action);
        }
    }
}
