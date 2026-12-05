package csc207.mcp.frameworks_and_drivers.view.toast;

import java.util.Objects;
import javafx.application.Application;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

/**
 * Manual preview window for {@link ToastStack}. Run {@link #main} from the IDE; each button shows
 * a toast of one type so the look, stacking, auto-close and close button can be checked by eye.
 */
public final class ToastPreview {
    private ToastPreview() { }

    /** Opens the preview window. */
    public static void main(String[] args) {
        System.setProperty("javafx.enablePreview", "true");
        Application.launch(PreviewApp.class, args);
    }

    /** JavaFX application hosting the preview. */
    public static final class PreviewApp extends Application {
        private int count;

        @Override
        public void start(Stage stage) {
            ToastStack toasts = new ToastStack();

            Button success = new Button("Show success");
            success.setOnAction(event -> toasts.show(ToastType.SUCCESS,
                    "Account created " + next(), "You can now log in with your username or email."));
            Button info = new Button("Show info");
            info.setOnAction(event -> toasts.show(ToastType.INFO,
                    "Already added " + next(), "This server is already in your MCP kit."));
            Button error = new Button("Show error");
            error.setOnAction(event -> toasts.show(ToastType.ERROR,
                    "Couldn't add server " + next(),
                    "Check your connection and try again. Errors stay until you close them."));
            Button titleOnly = new Button("Title only");
            titleOnly.setOnAction(event -> toasts.show(ToastType.SUCCESS, "Saved " + next(), ""));

            Label hint = new Label("Success and info close after 4 s (hover to pause). "
                    + "Errors stay until you press ×. At most 3 are shown.");
            hint.setWrapText(true);
            hint.setMaxWidth(420);
            VBox page = new VBox(16, hint, new HBox(8, success, info, error, titleOnly));
            page.setAlignment(Pos.CENTER);
            page.setStyle("-fx-padding: 24;");

            StackPane root = new StackPane(page, toasts);
            root.getStyleClass().add("root-pane");
            Scene scene = new Scene(root, 1000, 700);
            scene.getStylesheets().add(Objects.requireNonNull(
                    PreviewApp.class.getResource("/styles/background.css"),
                    "Missing /styles/background.css").toExternalForm());
            stage.setTitle("Toast preview");
            stage.setScene(scene);
            stage.show();
        }

        private String next() {
            return "#" + (++count);
        }
    }
}
