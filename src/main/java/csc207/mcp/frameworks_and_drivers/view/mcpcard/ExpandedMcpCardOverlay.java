package csc207.mcp.frameworks_and_drivers.view.mcpcard;

import csc207.mcp.use_case.mcp_data.McpData;
import java.util.List;
import java.util.Objects;
import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.css.PseudoClass;
import javafx.geometry.Bounds;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextInputControl;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.util.Duration;

/**
 * Expanded MCP detail card displayed as a bounded overlay preview (up to 540 x 500 px) centered
 * over the hovered {@link McpCard}, showing the server description, full tool list with parameters
 * and descriptions, and toolkit membership action button.
 */
public final class ExpandedMcpCardOverlay extends VBox {
    private static final double MAX_CARD_WIDTH = 540;
    private static final double MAX_CARD_HEIGHT = 500;
    private static final double ORIGIN_SCALE = 0.56;
    private static final double EDGE_MARGIN = 16;
    private static final double TOP_SAFE_INSET = 52;
    private static final Duration EXPAND_DURATION = Duration.millis(190);
    private static final Duration COLLAPSE_DURATION = Duration.millis(145);
    private static final Interpolator EXPAND_EASING = Interpolator.SPLINE(0.2, 0.85, 0.25, 1.0);
    private static final PseudoClass ADDED_PSEUDO_CLASS = PseudoClass.getPseudoClass("added");

    private McpData mcpData;
    private McpCard hoveredCard;
    private McpCard activeSourceCard;
    private McpCard lastAnimatedCard;
    private Timeline activeAnimation;
    private boolean showing;

    private final Label titleLabel;
    private final Label descriptionLabel;
    private final Label toolsHeadingLabel;
    private final VBox toolsContainer;
    private final ScrollPane scrollPane;
    private final Label countLabel;
    private final Button actionButton;
    private boolean added;

    /**
     * Builds the expanded overlay card structure with header, scrollable detail body, and footer,
     * hidden and mouse-transparent until opened.
     */
    public ExpandedMcpCardOverlay() {
        getStylesheets().addAll(
                Objects.requireNonNull(
                        ExpandedMcpCardOverlay.class.getResource("/styles/mcp-card.css"),
                        "Missing /styles/mcp-card.css").toExternalForm(),
                Objects.requireNonNull(
                        ExpandedMcpCardOverlay.class.getResource("/styles/mcp-cards-scroll.css"),
                        "Missing /styles/mcp-cards-scroll.css").toExternalForm());
        getStyleClass().add("expanded-mcp-card");
        setPrefSize(MAX_CARD_WIDTH, MAX_CARD_HEIGHT);
        setMaxSize(MAX_CARD_WIDTH, MAX_CARD_HEIGHT);

        titleLabel = new Label();
        titleLabel.getStyleClass().add("expanded-mcp-title");

        Label releaseHint = new Label("Release Space to close");
        releaseHint.getStyleClass().add("expanded-mcp-release-hint");
        releaseHint.setMinWidth(USE_PREF_SIZE);

        Region headerSpacer = new Region();
        HBox.setHgrow(headerSpacer, Priority.ALWAYS);

        HBox header = new HBox(12, titleLabel, headerSpacer, releaseHint);
        header.getStyleClass().add("expanded-mcp-header");
        header.setAlignment(Pos.CENTER_LEFT);

        Label descHeading = new Label("DESCRIPTION");
        descHeading.getStyleClass().add("expanded-mcp-section-label");

        descriptionLabel = new Label();
        descriptionLabel.getStyleClass().add("expanded-mcp-description");
        descriptionLabel.setWrapText(true);

        toolsHeadingLabel = new Label("TOOLS (0)");
        toolsHeadingLabel.getStyleClass().add("expanded-mcp-section-label");

        toolsContainer = new VBox(10);

        VBox bodyContent = new VBox(
                10, descHeading, descriptionLabel, toolsHeadingLabel, toolsContainer);
        bodyContent.getStyleClass().add("expanded-mcp-body");

        scrollPane = new ScrollPane(bodyContent);
        scrollPane.getStyleClass().add("mcp-cards-scroll-pane");
        scrollPane.setFitToWidth(true);
        scrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scrollPane.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        VBox.setVgrow(scrollPane, Priority.ALWAYS);

        countLabel = new Label("0 tools available");
        countLabel.getStyleClass().add("mcp-card-more-label");

        Region footerSpacer = new Region();
        HBox.setHgrow(footerSpacer, Priority.ALWAYS);

        actionButton = new Button();
        actionButton.getStyleClass().add("mcp-add-button");
        // TODO: Wire actionButton click to toggle toolkit membership and sync with the source McpCard.
        setAdded(false);

        HBox footer = new HBox(12, countLabel, footerSpacer, actionButton);
        footer.getStyleClass().add("expanded-mcp-footer");
        footer.setAlignment(Pos.CENTER_LEFT);

        getChildren().addAll(header, scrollPane, footer);

        setOpacity(0);
        setVisible(false);
        setMouseTransparent(true);
    }

    /**
     * Populates MCP server details from a compact {@link McpCard} without triggering animations.
     *
     * @param card the source card providing {@link McpData} and toolkit membership state
     */
    public void setCardData(McpCard card) {
        Objects.requireNonNull(card);
        setCardData(card.getMcpData(), card.isAdded());
    }

    /**
     * Populates full {@link McpData} server and tool metadata into the overlay without triggering
     * any animations.
     *
     * @param data immutable MCP server and tool metadata
     * @param added whether the server is currently in the user's toolkit
     */
    public void setCardData(McpData data, boolean added) {
        this.mcpData = Objects.requireNonNull(data);
        titleLabel.setText(data.name());
        descriptionLabel.setText(data.description());

        List<McpData.ToolData> tools = data.tools();
        toolsHeadingLabel.setText("TOOLS (" + tools.size() + ")");
        countLabel.setText(tools.size() == 1
                ? "1 tool available"
                : tools.size() + " tools available");

        toolsContainer.getChildren().clear();
        for (McpData.ToolData tool : tools) {
            toolsContainer.getChildren().add(buildToolRow(tool));
        }
        scrollPane.setVvalue(0);
        setAdded(added);
    }

    /**
     * Builds a single tool detail row showing the tool name chip, optional parameter list, and
     * optional description.
     *
     * @param tool the tool metadata to render
     * @return the styled tool row container
     */
    private static VBox buildToolRow(McpData.ToolData tool) {
        VBox row = new VBox(6);
        row.getStyleClass().add("expanded-mcp-tool-row");

        Label chip = new Label(tool.name());
        chip.getStyleClass().add("mcp-tool-chip");
        chip.setMinWidth(USE_PREF_SIZE);

        if (tool.parameters().isEmpty()) {
            row.getChildren().add(chip);
        } else {
            Label paramsLabel = new Label("(" + String.join(", ", tool.parameters()) + ")");
            paramsLabel.getStyleClass().add("expanded-mcp-tool-params");
            paramsLabel.setWrapText(true);
            HBox titleRow = new HBox(8, chip, paramsLabel);
            titleRow.setAlignment(Pos.CENTER_LEFT);
            row.getChildren().add(titleRow);
        }

        if (!tool.description().isBlank()) {
            Label descLabel = new Label(tool.description());
            descLabel.getStyleClass().add("expanded-mcp-tool-desc");
            descLabel.setWrapText(true);
            row.getChildren().add(descLabel);
        }
        return row;
    }

    /**
     * Updates the action button label and CSS {@code :added} pseudo-class between {@code "+ Add"}
     * and {@code "✓ Added"}.
     *
     * @param added {@code true} if the server is in the user's toolkit
     */
    public void setAdded(boolean added) {
        this.added = added;
        actionButton.pseudoClassStateChanged(ADDED_PSEUDO_CLASS, added);
        actionButton.setText(added ? "✓ Added" : "+ Add");
    }

    /**
     * Returns whether the currently displayed MCP server is marked as added to the toolkit.
     *
     * @return {@code true} if added, {@code false} otherwise
     */
    public boolean isAdded() {
        return added;
    }

    /**
     * Returns the {@link McpData} currently populated in this overlay, or {@code null} before data
     * is populated.
     *
     * @return the populated {@link McpData}, or {@code null}
     */
    public McpData getMcpData() {
        return mcpData;
    }

    /**
     * Returns the identifier of the MCP server currently populated in this overlay.
     *
     * @return the MCP server ID, or an empty string before data is populated
     */
    public String getMcpId() {
        return mcpData == null ? "" : mcpData.mcpId();
    }

    /**
     * Attaches scene-level {@code Space} press/release filters and stage focus tracking so holding
     * {@code Space} over a registered {@link McpCard} triggers {@link #show(McpCard)} and releasing
     * {@code Space} (or losing window focus) triggers {@link #hide()}.
     *
     * @param scene the application scene receiving key events
     * @param stage the primary stage monitored for window focus loss
     */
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
     * Registers hover tracking on an {@link McpCard} so holding {@code Space} while hovering over
     * it knows which card to preview.
     *
     * @param card the compact MCP card to track
     */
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
     * Populates the overlay from {@code sourceCard} and animates it open centered directly on
     * {@code sourceCard} (clamped within the window's safe bounds).
     *
     * @param sourceCard the hovered {@link McpCard} triggering the preview
     */
    public void show(McpCard sourceCard) {
        Objects.requireNonNull(sourceCard);
        if (activeAnimation != null) {
            activeAnimation.stop();
        }

        boolean resumingSameCard = isVisible()
                && sourceCard == lastAnimatedCard
                && getOpacity() > 0.01;
        this.activeSourceCard = sourceCard;
        this.lastAnimatedCard = sourceCard;
        this.showing = true;

        setCardData(sourceCard);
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
     * Animates the currently open overlay preview closed back onto its source card's center,
     * immediately restoring pointer pass-through to underlying controls.
     */
    public void hide() {
        if (!showing) {
            return;
        }
        if (activeAnimation != null) {
            activeAnimation.stop();
        }

        McpCard targetCard = this.activeSourceCard;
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
     * Returns whether the overlay preview is currently open.
     *
     * @return {@code true} while held open
     */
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
