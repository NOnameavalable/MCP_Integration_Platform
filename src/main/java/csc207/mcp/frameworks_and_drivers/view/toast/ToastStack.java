package csc207.mcp.frameworks_and_drivers.view.toast;

import java.util.List;
import java.util.Objects;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

/**
 * Bottom-right stack of {@link Toast} cards, added as the top child of the scene's root
 * {@link StackPane}.
 *
 * <p>The stack is only as large as the toasts it holds (0 x 0 when empty), and the gaps between
 * toasts let clicks through, so it never blocks the page underneath. At most
 * {@link #MAX_TOASTS} are shown; a new toast closes the oldest one. The newest toast is at the
 * bottom. Call {@link #show} on the JavaFX application thread.
 */
public final class ToastStack extends VBox {
    /** Most toasts visible at once. */
    public static final int MAX_TOASTS = 3;
    /** Default time a success or info toast stays visible. */
    public static final Duration DEFAULT_AUTO_CLOSE = Duration.seconds(4);
    private static final double SPACING = 8;
    private static final Insets MARGIN = new Insets(16);

    private final Duration autoCloseDelay;

    /** Creates a stack whose success and info toasts close after {@link #DEFAULT_AUTO_CLOSE}. */
    public ToastStack() {
        this(DEFAULT_AUTO_CLOSE);
    }

    /**
     * Creates a stack with a custom auto-close delay, mainly for tests.
     *
     * @param autoCloseDelay how long success and info toasts stay visible
     */
    public ToastStack(Duration autoCloseDelay) {
        super(SPACING);
        this.autoCloseDelay = Objects.requireNonNull(autoCloseDelay, "autoCloseDelay");
        getStyleClass().add("toast-stack");
        getStylesheets().add(Objects.requireNonNull(
                ToastStack.class.getResource("/styles/toast.css"),
                "Missing /styles/toast.css").toExternalForm());
        setAlignment(Pos.BOTTOM_RIGHT);
        setFillWidth(false);
        setMaxSize(USE_PREF_SIZE, USE_PREF_SIZE);
        setPickOnBounds(false);
        StackPane.setAlignment(this, Pos.BOTTOM_RIGHT);
        StackPane.setMargin(this, MARGIN);
    }

    /**
     * Shows a new toast at the bottom of the stack, closing the oldest if the limit is exceeded.
     *
     * @param type visual category
     * @param title short headline
     * @param message explanation, or an empty string to show the title only
     * @return the new toast
     */
    public Toast show(ToastType type, String title, String message) {
        Toast toast = new Toast(type, title, message, autoCloseDelay,
                closed -> getChildren().remove(closed));
        getChildren().add(toast);
        toast.appear();
        closeOverflow();
        return toast;
    }

    /** Returns the toasts still on screen and not yet fading out, oldest first. */
    public List<Toast> getVisibleToasts() {
        return getChildren().stream()
                .map(Toast.class::cast)
                .filter(toast -> !toast.isDismissing())
                .toList();
    }

    private void closeOverflow() {
        List<Toast> visible = getVisibleToasts();
        for (int i = 0; i < visible.size() - MAX_TOASTS; i++) {
            visible.get(i).dismiss();
        }
    }
}
