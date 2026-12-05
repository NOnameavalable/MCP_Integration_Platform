package csc207.mcp.frameworks_and_drivers.view.toast;

import java.util.Locale;
import java.util.Objects;
import java.util.function.Consumer;
import javafx.animation.FadeTransition;
import javafx.animation.PauseTransition;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

/**
 * One notification card: a coloured type icon, a title and message, and a close button.
 *
 * <p>Success and info toasts close on their own after a delay that pauses while the pointer is
 * over them; error toasts stay until the user closes them.
 */
public final class Toast extends HBox {
    static final double WIDTH = 360;
    private static final Duration FADE_IN = Duration.millis(160);
    private static final Duration FADE_OUT = Duration.millis(150);

    private final ToastType type;
    private final Label titleLabel = new Label();
    private final Label messageLabel = new Label();
    private final Consumer<Toast> onClosed;
    private final PauseTransition autoClose;
    private boolean dismissing;

    /**
     * Builds a toast; {@link ToastStack} is the only caller.
     *
     * @param type visual category
     * @param title short headline
     * @param message explanation, or an empty string to show the title only
     * @param autoCloseDelay how long a success or info toast stays visible
     * @param onClosed called once, after the fade-out, so the owner can remove this node
     */
    Toast(ToastType type, String title, String message, Duration autoCloseDelay,
          Consumer<Toast> onClosed) {
        this.type = Objects.requireNonNull(type, "type");
        Objects.requireNonNull(title, "title");
        Objects.requireNonNull(message, "message");
        Objects.requireNonNull(autoCloseDelay, "autoCloseDelay");
        this.onClosed = Objects.requireNonNull(onClosed, "onClosed");

        getStyleClass().addAll("toast", "toast-" + type.name().toLowerCase(Locale.ROOT));
        setMinWidth(WIDTH);
        setPrefWidth(WIDTH);
        setMaxWidth(WIDTH);
        setMaxHeight(USE_PREF_SIZE);
        setAlignment(Pos.CENTER_LEFT);

        Label icon = new Label(switch (type) {
            case SUCCESS -> "\u2713";
            case ERROR -> "!";
            case INFO -> "i";
        });
        icon.getStyleClass().add("toast-icon");
        icon.setMinSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);

        titleLabel.setText(title);
        titleLabel.getStyleClass().add("toast-title");
        titleLabel.setWrapText(true);
        messageLabel.setText(message);
        messageLabel.getStyleClass().add("toast-message");
        messageLabel.setWrapText(true);
        boolean hasMessage = !message.isBlank();
        messageLabel.setManaged(hasMessage);
        messageLabel.setVisible(hasMessage);
        VBox text = new VBox(2, titleLabel, messageLabel);
        text.getStyleClass().add("toast-text");
        text.setMinWidth(0);
        HBox.setHgrow(text, Priority.ALWAYS);

        Button close = new Button("×");
        close.getStyleClass().add("toast-close");
        close.setAccessibleText("Dismiss notification");
        close.setFocusTraversable(false);
        close.setOnAction(event -> dismiss());

        getChildren().addAll(icon, text, close);
        setAccessibleText(hasMessage ? title + ". " + message : title);

        if (type == ToastType.ERROR) {
            autoClose = null;
        } else {
            autoClose = new PauseTransition(autoCloseDelay);
            autoClose.setOnFinished(event -> dismiss());
            setOnMouseEntered(event -> autoClose.pause());
            setOnMouseExited(event -> {
                if (!dismissing) {
                    autoClose.play();
                }
            });
        }
    }

    /** Fades the toast in and, for success and info, starts the auto-close timer. */
    void appear() {
        setOpacity(0);
        FadeTransition fade = new FadeTransition(FADE_IN, this);
        fade.setToValue(1);
        fade.play();
        if (autoClose != null) {
            autoClose.playFromStart();
        }
    }

    /** Fades the toast out, then tells the owner to remove it. Later calls do nothing. */
    public void dismiss() {
        if (dismissing) {
            return;
        }
        dismissing = true;
        if (autoClose != null) {
            autoClose.stop();
        }
        setMouseTransparent(true);
        FadeTransition fade = new FadeTransition(FADE_OUT, this);
        fade.setToValue(0);
        fade.setOnFinished(event -> onClosed.accept(this));
        fade.play();
    }

    /** Returns whether this toast is already fading out. */
    public boolean isDismissing() {
        return dismissing;
    }

    /** Returns this toast's visual category. */
    public ToastType getType() {
        return type;
    }

    /** Returns the displayed title. */
    public String getTitle() {
        return titleLabel.getText();
    }

    /** Returns the displayed message, possibly empty. */
    public String getMessage() {
        return messageLabel.getText();
    }
}
