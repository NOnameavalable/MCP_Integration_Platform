package csc207.mcp.frameworks_and_drivers.view.search;

import java.util.function.Consumer;
import javafx.animation.Interpolator;
import javafx.beans.binding.Bindings;
import javafx.beans.binding.DoubleBinding;
import javafx.beans.property.ReadOnlyDoubleProperty;
import javafx.beans.value.ObservableDoubleValue;
import javafx.geometry.HPos;
import javafx.geometry.VPos;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.VBox;
import javafx.scene.text.Text;
import javafx.scene.text.TextAlignment;
import javafx.scene.text.TextFlow;

/**
 * Transparent top overlay in the Home view that positions the {@link SearchBar} and signed-out
 * authentication buttons, smoothly collapsing the search bar as the card list scrolls.
 */
public final class OverlayLayer extends Pane {

    public static final double SEARCH_WIDTH_FRACTION = 0.90;
    private static final double SEARCH_HEIGHT_FRACTION = 0.075;
    private static final double MIN_SEARCH_HEIGHT = 44;
    private static final double MAX_SEARCH_HEIGHT = 60;
    private static final double AUTH_BUTTON_HEIGHT_FRACTION = 36.0 / 655.0;
    private static final double MIN_AUTH_BUTTON_HEIGHT = 32;
    private static final double MAX_AUTH_BUTTON_HEIGHT = 44;
    private static final double CONTENT_TOP = 0;
    private static final double COLLAPSED_HEIGHT = 64;
    private static final double SEARCH_RESIZE_LEAD = 16;
    private static final double COLLAPSED_SEARCH_LEFT_INSET = 7;
    private static final double COLLAPSED_SEARCH_WIDTH_FRACTION = 0.9;
    private static final double SEARCH_BUTTON_GAP = 12;
    private static final double SLOGAN_GAP = 22;
    private static final double SLOGAN_FADE_DISTANCE = 90;
    static final String SLOGAN_LEAD = "Make ";
    static final String SLOGAN_HIGHLIGHT = "AI";
    static final String SLOGAN_TRAIL = " Great Again";

    private final SearchBar searchBar = new SearchBar();
    private final HBox authControls = new HBox(4);
    private final VBox slogan = new VBox(6);
    private final Button loginButton = new Button("Log in");
    private final Button signupButton = new Button("Sign up");
    private final DoubleBinding expandedHeight;

    /**
     * Constructs the Home overlay layer and binds responsive search-bar and auth-button sizing.
     *
     * @param contentHeight observable height of the enclosing content view
     * @param availableHeight observable height of the layered body area used to derive the initial
     *     expanded overlay height
     * @param onLogin callback invoked when the Log in button is clicked
     * @param onSignup callback invoked when the Sign up button is clicked
     */
    public OverlayLayer(ReadOnlyDoubleProperty contentHeight,
                        ObservableDoubleValue availableHeight, Runnable onLogin,
                        Runnable onSignup) {
        searchBar.maxWidthProperty().bind(widthProperty().multiply(SEARCH_WIDTH_FRACTION));
        DoubleBinding searchHeight = Bindings.createDoubleBinding(
                () -> Math.clamp(contentHeight.get() * SEARCH_HEIGHT_FRACTION,
                        MIN_SEARCH_HEIGHT, MAX_SEARCH_HEIGHT),
                contentHeight);
        searchBar.prefHeightProperty().bind(searchHeight);
        searchBar.setMaxHeight(USE_PREF_SIZE);

        // Position the expanded overlay's bottom edge roughly one-third down the viewport so the
        // search bar rests visually balanced above the card grid before scrolling starts.
        expandedHeight = Bindings.createDoubleBinding(() -> {
            double height = availableHeight.get();
            return Math.min(height, (height + searchHeight.get()) / 3);
        }, availableHeight, searchHeight);
        prefHeightProperty().bind(expandedHeight);
        setMinHeight(USE_PREF_SIZE);
        setMaxHeight(USE_PREF_SIZE);
        // Allow mouse/scroll events in empty regions of the overlay to pass through to the cards.
        setPickOnBounds(false);

        DoubleBinding authButtonHeight = Bindings.createDoubleBinding(
                () -> Math.clamp(contentHeight.get() * AUTH_BUTTON_HEIGHT_FRACTION,
                        MIN_AUTH_BUTTON_HEIGHT, MAX_AUTH_BUTTON_HEIGHT),
                contentHeight);
        loginButton.getStyleClass().addAll("overlay-auth-button", "overlay-login-button");
        loginButton.prefHeightProperty().bind(authButtonHeight);
        setOnLogin(onLogin);
        signupButton.getStyleClass().addAll("overlay-auth-button", "overlay-signup-button");
        signupButton.prefHeightProperty().bind(authButtonHeight);
        setOnSignup(onSignup);
        authControls.setMaxSize(USE_PREF_SIZE, USE_PREF_SIZE);
        authControls.setPickOnBounds(false);
        authControls.getChildren().addAll(loginButton, signupButton);

        Text lead = new Text(SLOGAN_LEAD);
        Text highlight = new Text(SLOGAN_HIGHLIGHT);
        Text trail = new Text(SLOGAN_TRAIL);
        lead.getStyleClass().add("home-slogan-text");
        highlight.getStyleClass().addAll("home-slogan-text", "home-slogan-highlight");
        trail.getStyleClass().add("home-slogan-text");
        TextFlow sloganTitle = new TextFlow(lead, highlight, trail);
        sloganTitle.setTextAlignment(TextAlignment.CENTER);
        sloganTitle.getStyleClass().add("home-slogan");
        sloganTitle.setAccessibleText(SLOGAN_LEAD + SLOGAN_HIGHLIGHT + SLOGAN_TRAIL);
        slogan.getChildren().add(sloganTitle);
        slogan.setAlignment(Pos.CENTER);
        // Decorative only: let clicks and scrolls fall through to the cards underneath.
        slogan.setMouseTransparent(true);

        getChildren().addAll(slogan, searchBar, authControls);
    }

    /**
     * Supplies the login action independently of the overlay layout.
     *
     * @param callback navigation callback, or null to disable the button
     */
    public void setOnLogin(Runnable callback) {
        loginButton.setOnAction(callback == null ? null : event -> callback.run());
        loginButton.setDisable(callback == null);
    }

    /**
     * Supplies the signup action independently of the overlay layout.
     *
     * @param callback navigation callback, or null to disable the button
     */
    public void setOnSignup(Runnable callback) {
        signupButton.setOnAction(callback == null ? null : event -> callback.run());
        signupButton.setDisable(callback == null);
    }

    /**
     * Supplies the marketplace search callback independently of the overlay layout.
     *
     * @param callback search callback receiving the current query text, or {@code null} to clear
     */
    public void setOnSearch(Consumer<String> callback) {
        searchBar.setOnSearch(callback);
    }

    /**
     * Returns the observable height of this overlay when fully expanded (at scroll offset 0).
     *
     * @return the expanded overlay height in pixels
     */
    public ObservableDoubleValue expandedHeight() {
        return expandedHeight;
    }

    /**
     * Binds this overlay's height to shrink 1:1 with the given vertical scroll offset until it
     * reaches {@code COLLAPSED_HEIGHT}.
     *
     * @param scrollOffset observable vertical scroll offset in pixels
     */
    public void bindScrollOffset(ObservableDoubleValue scrollOffset) {
        prefHeightProperty().bind(Bindings.createDoubleBinding(() -> {
            double initialHeight = expandedHeight.get();
            double minimumHeight = Math.min(initialHeight, COLLAPSED_HEIGHT);
            return Math.max(minimumHeight, initialHeight - scrollOffset.get());
        }, expandedHeight, scrollOffset));
        // Keep prefHeight eagerly validated across layout passes so layoutBounds updates inside the
        // card scroller during a parent layout pass never leave the binding stuck invalid.
        prefHeightProperty().addListener((observable, oldHeight, newHeight) -> {
            requestParentLayout();
            requestLayout();
        });
    }

    /**
     * Shows or hides the Log in / Sign up controls based on authentication state and triggers a
     * re-layout.
     *
     * @param loggedIn {@code true} to hide auth buttons and keep the search bar centered
     */
    public void applyAuthState(boolean loggedIn) {
        if (loggedIn) {
            showSignedInLayout();
        } else {
            showSignedOutLayout();
        }
        requestLayout();
    }

    private void showSignedInLayout() {
        authControls.setVisible(false);
        authControls.setManaged(false);
    }

    private void showSignedOutLayout() {
        authControls.setVisible(true);
        authControls.setManaged(true);
    }

    /**
     * Positions the auth buttons (when signed out) and lays out the search bar according to the
     * current collapse height.
     */
    @Override
    protected void layoutChildren() {
        if (authControls.isManaged()) {
            layoutInArea(authControls, 0, CONTENT_TOP, getWidth(), getHeight(), -1,
                    HPos.RIGHT, VPos.TOP);
            layoutSignedOutSearchBar();
        } else {
            layoutExpandedSearchBar();
        }
        layoutSlogan();
    }

    /**
     * Places the slogan just above the expanded search bar so it rides upward with the overlay,
     * fading out over the first {@code SLOGAN_FADE_DISTANCE} pixels of scrolling. The slogan is
     * hidden when the window is too short to fit it below the auth buttons at rest.
     */
    private void layoutSlogan() {
        double searchHeight = searchBar.getPrefHeight();
        double sloganHeight = slogan.prefHeight(getWidth());
        double minTop = authControls.isManaged()
                ? authControls.getLayoutY() + authControls.getHeight() : 0;
        double restingTop = expandedHeight.get() - searchHeight - SLOGAN_GAP - sloganHeight;
        double scrolled = expandedHeight.get() - getHeight();

        slogan.resizeRelocate(0, restingTop - scrolled, getWidth(), sloganHeight);
        slogan.setVisible(restingTop >= minTop);
        slogan.setOpacity(Math.clamp(1 - scrolled / SLOGAN_FADE_DISTANCE, 0, 1));
    }

    private void layoutExpandedSearchBar() {
        layoutInArea(searchBar, 0, 0, getWidth(), getHeight(), -1, HPos.CENTER, VPos.BOTTOM);
    }

    /**
     * Runs the two-phase scroll-driven layout for the search bar when signed-out auth buttons
     * occupy the top-right corner.
     *
     * <ol>
     *   <li><b>Approach phase</b> ({@code progress <= enterRowAt}): while the search bar is still
     *       below the auth buttons, it rides upward with the overlay bottom while shifting left and
     *       narrowing enough to clear the auth buttons horizontally before reaching their row.</li>
     *   <li><b>Row-entry phase</b> ({@code progress > enterRowAt}): once horizontally clear, it
     *       slides upward into the same top row as the auth buttons, shrinks in height to match the
     *       buttons, and finishes narrowing to leave {@code SEARCH_BUTTON_GAP} spacing.</li>
     * </ol>
     */
    private void layoutSignedOutSearchBar() {
        double searchHeight = searchBar.getPrefHeight();
        double buttonTop = authControls.getLayoutY();
        double buttonHeight = authControls.getHeight();
        double buttonBottom = buttonTop + buttonHeight;

        // Begin the morph SEARCH_RESIZE_LEAD px before the search bar would touch buttonBottom.
        double startHeight = Math.min(expandedHeight.get(),
                buttonBottom + searchHeight + SEARCH_RESIZE_LEAD);
        double endHeight = Math.min(expandedHeight.get(), COLLAPSED_HEIGHT);
        double resizeDistance = startHeight - endHeight;
        if (resizeDistance <= 0 || getHeight() >= startHeight) {
            layoutExpandedSearchBar();
            return;
        }

        // Overall collapse progress in [0, 1] and the split point where the search bar reaches
        // buttonBottom and enters the top button row.
        double progress = Math.clamp((startHeight - getHeight()) / resizeDistance, 0, 1);
        double enterRowAt = Math.clamp(
                (startHeight - buttonBottom - searchHeight) / resizeDistance, 0.2, 0.8);
        double approachProgress = Math.min(1, progress / enterRowAt);
        double rowProgress = Math.max(0, (progress - enterRowAt) / (1 - enterRowAt));

        Interpolator easing = Interpolator.EASE_BOTH;
        double expandedWidth = Math.min(getWidth(), searchBar.maxWidth(-1));
        double widthBesideButtons = Math.max(0,
                authControls.getLayoutX() - COLLAPSED_SEARCH_LEFT_INSET);
        double collapsedWidth = Math.min(expandedWidth * COLLAPSED_SEARCH_WIDTH_FRACTION,
                Math.max(0, widthBesideButtons - SEARCH_BUTTON_GAP));

        // Cap the intermediate width at row entry so the search bar is already clear of the auth
        // buttons (with half a gap margin) while still leaving room to finish narrowing smoothly.
        double widthAtRowEntry = Math.min(
                easing.interpolate(expandedWidth, collapsedWidth, enterRowAt),
                widthBesideButtons - Math.min(SEARCH_BUTTON_GAP, widthBesideButtons) / 2);
        double width = progress <= enterRowAt
                ? easing.interpolate(expandedWidth, widthAtRowEntry, approachProgress)
                : easing.interpolate(widthAtRowEntry, collapsedWidth, rowProgress);
        double x = easing.interpolate((getWidth() - expandedWidth) / 2,
                COLLAPSED_SEARCH_LEFT_INSET, approachProgress);
        double height = easing.interpolate(searchHeight, buttonHeight, rowProgress);
        double yAtRowEntry = Math.max(buttonBottom,
                startHeight - resizeDistance * enterRowAt - searchHeight);
        double y = progress <= enterRowAt
                ? Math.max(buttonBottom, getHeight() - searchHeight)
                : easing.interpolate(yAtRowEntry, CONTENT_TOP, rowProgress);
        searchBar.resizeRelocate(x, y, width, height);
    }
}
