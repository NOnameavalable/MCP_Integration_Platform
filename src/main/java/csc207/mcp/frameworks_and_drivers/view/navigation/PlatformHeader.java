package csc207.mcp.frameworks_and_drivers.view.navigation;

import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.stage.Stage;
import javafx.stage.StageStyle;

/**
 * Platform-styled extended window header displaying the application title in the leading area.
 */
public class PlatformHeader extends Header {

    /**
     * Creates the platform header bar with a mouse-transparent title label so the leading region
     * remains draggable as a native window title bar.
     */
    public PlatformHeader() {
        Label title = new Label("MCP Platform");
        title.getStyleClass().add("header-title");
        title.setMouseTransparent(true);

        setLeading(title);
    }

    /**
     * Switches the stage to {@link StageStyle#EXTENDED}, sets the window title, aligns native
     * window button height to the styled header height, and matches the scene fill to the header
     * background to prevent resize flicker.
     *
     * @param stage the primary stage to configure before showing
     */
    @Override
    public void configureWindow(Stage stage) {
        stage.initStyle(StageStyle.EXTENDED);
        stage.setTitle("MCP Integration Platform");
        Scene scene = stage.getScene();
        // Force CSS evaluation before measuring prefHeight and reading the background fill.
        scene.getRoot().applyCss();

        setPrefButtonHeight(stage, prefHeight(-1));
        scene.setFill(getBackground().getFills().getFirst().getFill());
    }
}
