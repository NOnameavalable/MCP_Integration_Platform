package csc207.mcp.frameworks_and_drivers.view.navigation;

import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.beans.binding.Bindings;
import javafx.beans.property.DoubleProperty;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.beans.value.ObservableDoubleValue;
import javafx.scene.control.Button;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.shape.Rectangle;
import javafx.util.Duration;

import java.util.Objects;

/**
 * Animated navigation sidebar that slides between a responsive expanded width and a fully collapsed
 * state.
 */
public class ExpandableSidebar extends ToggleableSidebar {

    private static final double WIDTH_FRACTION = 0.15;
    private static final double MIN_EXPANDED_WIDTH = 160;
    private static final double MAX_EXPANDED_WIDTH = 280;
    private static final Duration TOGGLE_DURATION = Duration.millis(250);

    private final Timeline animation = new Timeline();
    private final DoubleProperty expansion = new SimpleDoubleProperty(1);
    private boolean expanded = true;

    /**
     * Constructs the expandable sidebar with Account, MCP kit, MCP Gateway, and Usage navigation
     * buttons.
     *
     * @param layoutWidth observable width of the root layout used to size the expanded sidebar
     *     responsively (20% of root width, clamped to 180–280 px)
     * @param onAccount callback invoked when the Account button is clicked
     * @param onMcpkit callback invoked when the MCP kit button is clicked
     * @param onGateway callback invoked when the MCP Gateway button is clicked
     * @param onUsage callback invoked when the Usage button is clicked
     */
    public ExpandableSidebar(ObservableDoubleValue layoutWidth, Runnable onAccount,
                             Runnable onMcpkit, Runnable onGateway, Runnable onUsage) {
        getStyleClass().add("expandable-sidebar");
        setMinWidth(0);
        // Scale the clamped responsive target width by the normalized expansion factor [0, 1] so
        // resizing the window mid-animation or while open always tracks the root width cleanly.
        prefWidthProperty().bind(Bindings.createDoubleBinding(
                () -> expansion.get() * Math.clamp(layoutWidth.get() * WIDTH_FRACTION,
                        MIN_EXPANDED_WIDTH, MAX_EXPANDED_WIDTH),
                layoutWidth, expansion));
        setMaxWidth(USE_PREF_SIZE);

        getChildren().addAll(
                navigationButton("Account", "user-round", onAccount),
                navigationButton("MCP kit", "wrench", onMcpkit),
                navigationButton("MCP Gateway", "network", onGateway),
                navigationButton("Usage", "chart-column", onUsage));

        // Clip children to the live bounds so button labels do not visually spill out while the
        // sidebar collapses toward 0 px.
        Rectangle clip = new Rectangle();
        clip.widthProperty().bind(widthProperty());
        clip.heightProperty().bind(heightProperty());
        setClip(clip);

        // Remove the sidebar from layout participation once a collapse animation finishes.
        animation.setOnFinished(event -> {
            setManaged(expanded);
            setVisible(expanded);
        });
    }

    private static Button navigationButton(String label, String iconName, Runnable onNavigate) {
        var iconUrl = Objects.requireNonNull(
                ExpandableSidebar.class.getResource("/icons/lucide/" + iconName + ".png"));
        ImageView icon = new ImageView(new Image(iconUrl.toExternalForm()));
        icon.setFitWidth(20);
        icon.setFitHeight(20);
        icon.setPreserveRatio(true);
        Button button = new Button(label, icon);
        button.getStyleClass().addAll("sidebar-button", "navigation-button");
        button.setMaxWidth(Double.MAX_VALUE);
        button.setOnAction(event -> onNavigate.run());
        return button;
    }

    /**
     * Smoothly toggles the sidebar between expanded and collapsed states.
     *
     * <p>If a transition is already running, the animation captures the current expansion fraction
     * and reverses seamlessly from that point without snapping.
     */
    @Override
    public void toggle() {
        // Capture live expansion before stopping so mid-flight reversals start seamlessly.
        double currentExpansion = expansion.get();
        animation.stop();
        expansion.set(currentExpansion);

        expanded = !expanded;
        if (expanded) {
            setVisible(true);
            setManaged(true);
        }

        double targetExpansion = expanded ? 1 : 0;
        animation.getKeyFrames().setAll(
                new KeyFrame(Duration.ZERO, new KeyValue(expansion, currentExpansion)),
                new KeyFrame(TOGGLE_DURATION,
                        new KeyValue(expansion, targetExpansion, Interpolator.EASE_BOTH)));
        animation.playFromStart();
    }
}
