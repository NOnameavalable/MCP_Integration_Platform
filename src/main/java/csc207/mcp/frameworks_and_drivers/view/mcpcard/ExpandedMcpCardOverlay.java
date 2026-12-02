package csc207.mcp.frameworks_and_drivers.view.mcpcard;

import csc207.mcp.use_case.mcp_data.McpData;
import java.util.Objects;
import java.util.function.Consumer;
import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.css.PseudoClass;
import javafx.geometry.Bounds;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextInputControl;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.stage.Stage;
import javafx.util.Duration;

/**
 * Expanded MCP detail card displayed as a bounded overlay preview (up to 540 x 500 px) centered
 * over the hovered {@link McpCard}, showing the server description, full tool list with parameters
 * and descriptions, and toolkit membership action button.
 */
public final class ExpandedMcpCardOverlay extends McpDetailCard
        implements McpCardOverlay, ToolkitAddable {
    private static final double MAX_CARD_WIDTH = 540;
    private static final double MAX_CARD_HEIGHT = 500;
    private static final double ORIGIN_SCALE = 0.56;
    private static final double EDGE_MARGIN = 16;
    private static final double TOP_SAFE_INSET = 52;
    private static final Duration EXPAND_DURATION = Duration.millis(190);
    private static final Duration COLLAPSE_DURATION = Duration.millis(145);
    private static final Interpolator EXPAND_EASING = Interpolator.SPLINE(0.2, 0.85, 0.25, 1.0);
    private static final PseudoClass ADDED_PSEUDO_CLASS = PseudoClass.getPseudoClass("added");

    private McpCard hoveredCard;
    private McpCard activeSourceCard;
    private McpCard lastAnimatedCard;
    private Timeline activeAnimation;
    private boolean showing;

    private final Button actionButton;
    private Consumer<McpData> onAddAction;
    private boolean added;

    /**
     * Builds the expanded overlay card with bounded dimensions, overlay shadow styling, release
     * hint, and add-to-toolkit action button, hidden and mouse-transparent until opened.
     */
    public ExpandedMcpCardOverlay() {
        getStyleClass().add("expanded-mcp-card");
        setPrefSize(MAX_CARD_WIDTH, MAX_CARD_HEIGHT);
        setMaxSize(MAX_CARD_WIDTH, MAX_CARD_HEIGHT);

        Label releaseHint = new Label("Release Space to close");
        releaseHint.getStyleClass().add("expanded-mcp-release-hint");
        releaseHint.setMinWidth(USE_PREF_SIZE);
        setHeaderTrailing(releaseHint);

        actionButton = new Button();
        actionButton.getStyleClass().add("mcp-add-button");
        actionButton.setOnAction(event -> {
            McpData data = getMcpData();
            if (this.onAddAction != null && data != null) {
                this.onAddAction.accept(data);
            }
        });
        setAdded(false);
        setFooterAction(actionButton);

        setOpacity(0);
        setVisible(false);
        setMouseTransparent(true);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void setOnAddAction(Consumer<McpData> onAddAction) {
        this.onAddAction = onAddAction;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void setAdded(boolean added) {
        this.added = added;
        actionButton.pseudoClassStateChanged(ADDED_PSEUDO_CLASS, added);
        actionButton.setText(added ? "✓ Added" : "+ Add");
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public boolean isAdded() {
        return added;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void attach(Scene scene, Stage stage) {
        Objects.requireNonNull(scene);
        Objects.requireNonNull(stage);

        scene.addEventFilter(KeyEvent.KEY_PRESSED, event -> {
            if (event.getCode() != KeyCode.SPACE) {
                return;
            }
            if (scene.getFocusOwner() instanceof TextInputControl) {
                return;
            }
            if (showing || hoveredCard != null) {
                event.consume();
                if (!showing) {
                    show(hoveredCard);
                }
            }
        });

        scene.addEventFilter(KeyEvent.KEY_RELEASED, event -> {
            if (event.getCode() == KeyCode.SPACE && showing) {
                event.consume();
                hide();
            }
        });

        stage.focusedProperty().addListener((observable, wasFocused, isFocused) -> {
            if (!isFocused && showing) {
                hide();
            }
        });
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void registerCard(McpCard card) {
        Objects.requireNonNull(card);
        if (card.isHover()) {
            hoveredCard = card;
        }
        card.hoverProperty().addListener((observable, wasHovered, isHovered) -> {
            if (isHovered) {
                hoveredCard = card;
            } else if (hoveredCard == card) {
                hoveredCard = null;
            }
        });
        card.sceneProperty().addListener((observable, oldScene, newScene) -> {
            if (newScene == null && hoveredCard == card) {
                hoveredCard = null;
            }
        });
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void show(McpCard sourceCard) {
        Objects.requireNonNull(sourceCard);
        if (activeAnimation != null) {
            activeAnimation.stop();
        }

        final boolean resumingSameCard = isVisible()
                && sourceCard == lastAnimatedCard
                && getOpacity() > 0.01;
        this.activeSourceCard = sourceCard;
        this.lastAnimatedCard = sourceCard;
        this.showing = true;

        setMcpData(sourceCard.getMcpData());
        setAdded(sourceCard instanceof ToolkitAddable addable && addable.isAdded());
        setVisible(true);
        setMouseTransparent(false);

        double[] offsets = computeCardCenteredOffsets(sourceCard);
        if (!resumingSameCard) {
            setTranslateX(offsets[0]);
            setTranslateY(offsets[1]);
            setScaleX(ORIGIN_SCALE);
            setScaleY(ORIGIN_SCALE);
            setOpacity(0);
        }

        activeAnimation = new Timeline(
                new KeyFrame(Duration.ZERO,
                        new KeyValue(translateXProperty(), getTranslateX()),
                        new KeyValue(translateYProperty(), getTranslateY()),
                        new KeyValue(scaleXProperty(), getScaleX()),
                        new KeyValue(scaleYProperty(), getScaleY()),
                        new KeyValue(opacityProperty(), getOpacity())),
                new KeyFrame(EXPAND_DURATION,
                        new KeyValue(translateXProperty(), offsets[2], EXPAND_EASING),
                        new KeyValue(translateYProperty(), offsets[3], EXPAND_EASING),
                        new KeyValue(scaleXProperty(), 1, EXPAND_EASING),
                        new KeyValue(scaleYProperty(), 1, EXPAND_EASING),
                        new KeyValue(opacityProperty(), 1, Interpolator.EASE_OUT)));
        activeAnimation.play();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void hide() {
        if (!showing) {
            return;
        }
        if (activeAnimation != null) {
            activeAnimation.stop();
        }

        final McpCard targetCard = this.activeSourceCard;
        this.showing = false;
        this.activeSourceCard = null;
        setMouseTransparent(true);

        if (!isVisible()) {
            return;
        }

        double[] offsets = computeCardCenteredOffsets(targetCard);
        Timeline collapse = new Timeline(
                new KeyFrame(Duration.ZERO,
                        new KeyValue(translateXProperty(), getTranslateX()),
                        new KeyValue(translateYProperty(), getTranslateY()),
                        new KeyValue(scaleXProperty(), getScaleX()),
                        new KeyValue(scaleYProperty(), getScaleY()),
                        new KeyValue(opacityProperty(), getOpacity())),
                new KeyFrame(COLLAPSE_DURATION,
                        new KeyValue(translateXProperty(), offsets[0], Interpolator.EASE_BOTH),
                        new KeyValue(translateYProperty(), offsets[1], Interpolator.EASE_BOTH),
                        new KeyValue(scaleXProperty(), ORIGIN_SCALE, Interpolator.EASE_BOTH),
                        new KeyValue(scaleYProperty(), ORIGIN_SCALE, Interpolator.EASE_BOTH),
                        new KeyValue(opacityProperty(), 0, Interpolator.EASE_IN)));
        collapse.setOnFinished(event -> {
            if (!showing) {
                setVisible(false);
            }
        });
        activeAnimation = collapse;
        collapse.play();
    }

    /**
     * Computes both the raw origin offset {@code (originDx, originDy)} at {@code card}'s exact
     * center and the clamped expanded target offset {@code (targetDx, targetDy)} relative to this
     * overlay's host container center so edge cards never clip outside the window.
     *
     * @param card the source card to measure, or {@code null}
     * @return {@code {originDx, originDy, targetDx, targetDy}}
     */
    private double[] computeCardCenteredOffsets(McpCard card) {
        Scene scene = getScene();
        Parent host = getParent();
        if (card == null || scene == null || host == null || card.getScene() != scene) {
            return new double[] {getTranslateX(), getTranslateY(), 0, 0};
        }

        Bounds cardBounds = card.localToScene(card.getBoundsInLocal());
        Bounds hostBounds = host.localToScene(host.getBoundsInLocal());

        double hostWidth = hostBounds.getWidth() > 0 ? hostBounds.getWidth() : scene.getWidth();
        double hostHeight = hostBounds.getHeight() > 0 ? hostBounds.getHeight() : scene.getHeight();
        double hostCenterX = hostBounds.getMinX() + hostWidth / 2.0;
        double hostCenterY = hostBounds.getMinY() + hostHeight / 2.0;

        double rawCenterX = cardBounds.getMinX() + cardBounds.getWidth() / 2.0;
        double rawCenterY = cardBounds.getMinY() + cardBounds.getHeight() / 2.0;

        double halfCardWidth = Math.min(MAX_CARD_WIDTH,
                Math.max(0, hostWidth - 2 * EDGE_MARGIN)) / 2.0;
        double halfCardHeight = Math.min(MAX_CARD_HEIGHT,
                Math.max(0, hostHeight - TOP_SAFE_INSET - EDGE_MARGIN)) / 2.0;

        double minCenterX = hostBounds.getMinX() + EDGE_MARGIN + halfCardWidth;
        double maxCenterX = Math.max(minCenterX,
                hostBounds.getMinX() + hostWidth - EDGE_MARGIN - halfCardWidth);
        double minCenterY = hostBounds.getMinY() + TOP_SAFE_INSET + halfCardHeight;
        double maxCenterY = Math.max(minCenterY,
                hostBounds.getMinY() + hostHeight - EDGE_MARGIN - halfCardHeight);

        double clampedCenterX = Math.clamp(rawCenterX, minCenterX, maxCenterX);
        double clampedCenterY = Math.clamp(rawCenterY, minCenterY, maxCenterY);

        return new double[] {
            rawCenterX - hostCenterX,
            rawCenterY - hostCenterY,
            clampedCenterX - hostCenterX,
            clampedCenterY - hostCenterY
        };
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public boolean isShowing() {
        return showing;
    }

    /**
     * Returns the {@link McpCard} currently hovered by the pointer, or {@code null} if none.
     *
     * @return the hovered card, or {@code null}
     */
    public McpCard getHoveredCard() {
        return hoveredCard;
    }

    /**
     * Returns the {@link McpCard} that opened the active preview, or {@code null} when closed.
     *
     * @return the active source card, or {@code null}
     */
    public McpCard getActiveSourceCard() {
        return activeSourceCard;
    }
}
