package csc207.mcp.frameworks_and_drivers.view.navigation;

import javafx.scene.control.Button;
import javafx.scene.control.Tooltip;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.util.Objects;

/**
 * Permanent narrow (50 px) icon rail housing the Home navigation button and the toggle button for
 * the adjacent {@link ExpandableSidebar} at the top, and the {@link AccountButton} at the bottom.
 */
public class FixedSidebar extends Sidebar {

    private static final double WIDTH = 50;

    private final AccountButton accountButton = new AccountButton();

    /**
     * Constructs the fixed icon rail with Home and sidebar-toggle actions.
     *
     * @param onToggle callback invoked to expand or collapse the adjacent sidebar
     * @param onHome callback invoked to navigate back to the Home view
     */
    public FixedSidebar(Runnable onToggle, Runnable onHome) {
        getStyleClass().add("fixed-sidebar");
        var homeIconUrl = Objects.requireNonNull(FixedSidebar.class.getResource("/icons/lucide/house.png"));
        ImageView homeIcon = new ImageView(new Image(homeIconUrl.toExternalForm()));
        homeIcon.setFitWidth(20);
        homeIcon.setFitHeight(20);
        homeIcon.setPreserveRatio(true);
        Button homeButton = new Button();
        homeButton.setGraphic(homeIcon);
        homeButton.getStyleClass().add("sidebar-button");
        homeButton.setAccessibleText("Home");
        homeButton.setTooltip(new Tooltip("Home"));
        homeButton.setOnAction(event -> onHome.run());
        setMinWidth(WIDTH);
        setPrefWidth(WIDTH);
        setMaxWidth(WIDTH);

        var iconUrl = Objects.requireNonNull(FixedSidebar.class.getResource("/icons/lucide/panel-left.png"));
        ImageView icon = new ImageView(new Image(iconUrl.toExternalForm()));
        icon.setFitWidth(20);
        icon.setFitHeight(20);
        icon.setPreserveRatio(true);

        Button toggleButton = new Button();
        toggleButton.getStyleClass().add("sidebar-button");
        toggleButton.setGraphic(icon);
        toggleButton.setAccessibleText("Toggle sidebar");
        toggleButton.setTooltip(new Tooltip("Toggle sidebar"));
        toggleButton.setMaxWidth(Double.MAX_VALUE);
        toggleButton.setOnAction(event -> onToggle.run());
        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);
        getChildren().addAll(homeButton, toggleButton, spacer, accountButton);
    }

    /** Returns the account entry at the bottom of the rail, which has its own binder. */
    public AccountButton getAccountButton() {
        return accountButton;
    }
}
