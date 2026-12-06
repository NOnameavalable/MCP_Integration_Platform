package csc207.mcp.frameworks_and_drivers.view.component;

import java.util.function.Supplier;
import javafx.animation.PauseTransition;
import javafx.scene.control.Button;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.util.Duration;

/** Button that copies text to the clipboard and shows "Copied" for a moment. */
public final class CopyButton extends Button {
    private static final String LABEL = "Copy";

    /**
     * Builds the button.
     *
     * @param text supplies the text to copy at the moment the button is pressed
     */
    public CopyButton(Supplier<String> text) {
        super(LABEL);
        getStyleClass().addAll("btn", "btn-secondary");
        PauseTransition reset = new PauseTransition(Duration.seconds(1.5));
        reset.setOnFinished(event -> setText(LABEL));
        setOnAction(event -> {
            ClipboardContent content = new ClipboardContent();
            content.putString(text.get());
            Clipboard.getSystemClipboard().setContent(content);
            setText("Copied");
            reset.playFromStart();
        });
    }
}
