package csc207.mcp.frameworks_and_drivers.view.navigation;

import javafx.scene.layout.VBox;

/**
 * Base vertical sidebar container applying the shared {@code sidebar} CSS style class.
 */
public abstract class Sidebar extends VBox {

    /**
     * Initializes the sidebar with the shared {@code sidebar} style class.
     */
    protected Sidebar() {
        getStyleClass().add("sidebar");
    }
}
