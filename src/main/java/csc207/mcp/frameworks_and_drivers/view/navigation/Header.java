package csc207.mcp.frameworks_and_drivers.view.navigation;

import javafx.scene.layout.HeaderBar;
import javafx.stage.Stage;

/**
 * Base application header bar extending JavaFX's {@link HeaderBar} to integrate custom title chrome
 * with native window controls.
 */
public abstract class Header extends HeaderBar {

    /**
     * Initializes the header bar with the shared {@code header-bar} style class.
     */
    protected Header() {
        getStyleClass().add("header-bar");
    }

    /**
     * Configures this header's window after the scene is attached and before the stage is shown.
     *
     * @param stage the primary stage hosting this header bar
     */
    public abstract void configureWindow(Stage stage);
}
