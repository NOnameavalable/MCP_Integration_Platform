package csc207.mcp.frameworks_and_drivers.view.status;

import java.util.Objects;
import javafx.animation.Animation;
import javafx.animation.FadeTransition;
import javafx.animation.Interpolator;
import javafx.animation.ParallelTransition;
import javafx.animation.PauseTransition;
import javafx.animation.SequentialTransition;
import javafx.animation.TranslateTransition;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.text.TextAlignment;
import javafx.util.Duration;

/**
 * Centered page state shown in place of a page's content: loading, empty, or a load failure.
 *
 * <p>Each state is an icon badge, a title, an optional explanation, and optionally three bouncing
 * dots (loading) or a Retry button (failure). The page decides when to show this pane; the pane
 * only draws the state it was last given.
 */
public final class StatusPane extends StackPane {
    private static final double ICON_SIZE = 26;
    private static final double SUBTITLE_MAX_WIDTH = 440;
    private static final String ERROR_ICON = "cloud-off";
    private static final Duration DOT_STEP = Duration.millis(160);
    private static final Duration DOT_BOUNCE = Duration.millis(380);
    private static final Duration DOT_REST = Duration.millis(250);

    private final ImageView icon = new ImageView();
    private final Label title = new Label();
    private final Label subtitle = new Label();
    private final HBox dots = new HBox();
    private final Button retryButton = new Button("Retry");
    private final ParallelTransition dotsAnimation = new ParallelTransition();
    private Runnable onRetry;
    private boolean loading;
    private boolean error;

    /** Builds an empty pane; call one of the {@code show} methods to give it content. */
    public StatusPane() {
        getStylesheets().add(Objects.requireNonNull(
                StatusPane.class.getResource("/styles/status.css"),
                "Missing /styles/status.css").toExternalForm());
        getStyleClass().add("status-pane");
        setAlignment(Pos.CENTER);
        setMinSize(0, 0);

        icon.setFitWidth(ICON_SIZE);
        icon.setFitHeight(ICON_SIZE);
        icon.setPreserveRatio(true);
        icon.setSmooth(true);
        StackPane iconBadge = new StackPane(icon);
        iconBadge.getStyleClass().add("status-icon-badge");

        title.getStyleClass().add("status-title");
        title.setWrapText(true);
        title.setTextAlignment(TextAlignment.CENTER);

        subtitle.getStyleClass().add("status-subtitle");
        subtitle.setWrapText(true);
        subtitle.setTextAlignment(TextAlignment.CENTER);
        subtitle.setMaxWidth(SUBTITLE_MAX_WIDTH);

        buildDots();

        retryButton.getStyleClass().add("status-action-button");
        retryButton.setOnAction(event -> {
            if (onRetry != null) {
                onRetry.run();
            }
        });
        VBox.setMargin(retryButton, new Insets(10, 0, 0, 0));

        VBox content = new VBox(iconBadge, title, subtitle, dots, retryButton);
        content.getStyleClass().add("status-content");
        content.setAlignment(Pos.CENTER);
        content.setMaxSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);
        getChildren().add(content);

        // Run the dots only while this pane is on screen, so a hidden pane costs nothing.
        sceneProperty().addListener((observable, before, scene) -> updateAnimation());
        setParts(false, false, false);
    }

    /**
     * Shows a loading state: a static icon, a title, and three bouncing dots.
     *
     * @param iconName Lucide icon name under {@code /icons/lucide/}, without extension
     * @param titleText what is being loaded, for example "Loading MCP servers"
     */
    public void showLoading(String iconName, String titleText) {
        setIcon(iconName);
        title.setText(Objects.requireNonNull(titleText));
        subtitle.setText("");
        error = false;
        setParts(false, true, false);
    }

    /**
     * Shows an informational state, such as an empty list or a search with no matches.
     *
     * @param iconName Lucide icon name under {@code /icons/lucide/}, without extension
     * @param titleText short headline
     * @param subtitleText explanation, or an empty string for none
     */
    public void showEmpty(String iconName, String titleText, String subtitleText) {
        setIcon(iconName);
        title.setText(Objects.requireNonNull(titleText));
        subtitle.setText(Objects.requireNonNull(subtitleText));
        error = false;
        setParts(!subtitleText.isBlank(), false, false);
    }

    /**
     * Supplies the action behind the Retry button shown with a failure.
     *
     * @param retry retry action, or {@code null} to show failures without a Retry button
     */
    public void setOnRetry(Runnable retry) {
        onRetry = retry;
        show(retryButton, error && retry != null);
    }

    /**
     * Shows a load failure with the failure message and, when a retry action is set, a Retry
     * button.
     *
     * @param titleText short headline, for example "Couldn't load MCP servers"
     * @param message human-readable failure description
     */
    public void showError(String titleText, String message) {
        setIcon(ERROR_ICON);
        title.setText(Objects.requireNonNull(titleText));
        subtitle.setText(Objects.requireNonNull(message));
        error = true;
        setParts(!message.isBlank(), false, onRetry != null);
    }

    /**
     * Returns the headline currently shown, mainly for tests.
     *
     * @return the current title text
     */
    public String getTitle() {
        return title.getText();
    }

    /**
     * Returns whether the pane is currently showing the loading state.
     *
     * @return {@code true} while loading
     */
    public boolean isLoading() {
        return loading;
    }

    private void setIcon(String iconName) {
        String path = "/icons/lucide/" + Objects.requireNonNull(iconName) + ".png";
        var url = Objects.requireNonNull(StatusPane.class.getResource(path), "Missing " + path);
        icon.setImage(new Image(url.toExternalForm()));
    }

    private void setParts(boolean showSubtitle, boolean showDots, boolean showRetry) {
        show(subtitle, showSubtitle);
        show(dots, showDots);
        show(retryButton, showRetry);
        loading = showDots;
        setAccessibleText(showSubtitle ? title.getText() + ". " + subtitle.getText()
                : title.getText());
        updateAnimation();
    }

    private static void show(Region part, boolean visible) {
        part.setVisible(visible);
        part.setManaged(visible);
    }

    private void updateAnimation() {
        if (loading && getScene() != null) {
            dotsAnimation.play();
        } else {
            dotsAnimation.stop();
            dots.getChildren().forEach(dot -> {
                dot.setTranslateY(0);
                dot.setOpacity(1);
            });
        }
    }

    /** Three dots that rise and brighten one after another, then rest, on a repeating cycle. */
    private void buildDots() {
        dots.getStyleClass().add("status-dots");
        dots.setAlignment(Pos.CENTER);
        int count = 3;
        for (int i = 0; i < count; i++) {
            Region dot = new Region();
            dot.getStyleClass().add("status-dot");

            TranslateTransition rise = new TranslateTransition(DOT_BOUNCE, dot);
            rise.setFromY(0);
            rise.setToY(-6);
            rise.setAutoReverse(true);
            rise.setCycleCount(2);
            rise.setInterpolator(Interpolator.EASE_OUT);
            FadeTransition brighten = new FadeTransition(DOT_BOUNCE, dot);
            brighten.setFromValue(0.35);
            brighten.setToValue(1);
            brighten.setAutoReverse(true);
            brighten.setCycleCount(2);

            SequentialTransition cycle = new SequentialTransition(dot,
                    new PauseTransition(DOT_STEP.multiply(i)),
                    new ParallelTransition(rise, brighten),
                    new PauseTransition(DOT_STEP.multiply(count - 1 - i).add(DOT_REST)));
            cycle.setCycleCount(Animation.INDEFINITE);
            dotsAnimation.getChildren().add(cycle);
            dots.getChildren().add(dot);
        }
    }
}
