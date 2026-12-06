package csc207.mcp.frameworks_and_drivers.view.mcpcard;

import csc207.mcp.use_case.mcp_data.McpData;
import java.util.function.Consumer;
import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.beans.binding.Bindings;
import javafx.beans.binding.DoubleBinding;
import javafx.beans.property.DoubleProperty;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.beans.value.ObservableDoubleValue;
import javafx.css.PseudoClass;
import javafx.scene.effect.BlurType;
import javafx.scene.effect.ColorAdjust;
import javafx.scene.effect.DropShadow;
import javafx.scene.effect.GaussianBlur;
import javafx.scene.input.KeyCode;
import javafx.scene.paint.Color;
import javafx.util.Duration;

/**
 * MCP kit-specific selectable {@link McpCard} displayed in the left server column of the MCP kit
 * page without marketplace shortcut badges or add buttons.
 *
 * <p>The selected card is sharp and lifted with the Home search bar's focus shadow; the others
 * recede behind a soft blur, muted color, and lower opacity. Hovering a receded card brings it
 * partway back into focus as a preview of what selecting it would show.
 */
public final class McpkitMcpCard extends McpCard {
  private static final int MAX_TOOL_ROWS = 1;
  private static final double MIN_MCPKIT_CARD_WIDTH = 180;
  private static final double DEFAULT_MCPKIT_CARD_WIDTH = 280;
  private static final double MCPKIT_CARD_HEIGHT = 115;
  private static final double MCPKIT_CARD_SPACING = 8;
  private static final PseudoClass SELECTED_PSEUDO_CLASS =
      PseudoClass.getPseudoClass("selected");

  // ====== Selection Elevation (same as the Home search bar on focus) ======
  private static final Duration SELECT_DURATION = Duration.millis(180);
  private static final Color RESTING_SHADOW_COLOR = Color.rgb(35, 52, 82, 0.10);
  private static final double RESTING_SHADOW_RADIUS = 12;
  private static final double RESTING_SHADOW_OFFSET_Y = 3;
  private static final Color SELECTED_SHADOW_COLOR = Color.rgb(35, 52, 82, 0.23);
  private static final double SELECTED_SHADOW_RADIUS = 26;
  private static final double SELECTED_SHADOW_OFFSET_Y = 10;

  // ====== Receded Look of Unselected Cards ======
  private static final double RECEDED_BLUR_RADIUS = 2.5;
  private static final double RECEDED_SATURATION = -0.4;
  private static final double RECEDED_OPACITY = 0.68;
  /** How far hovering brings a receded card back toward full clarity, in {@code [0, 1]}. */
  private static final double HOVER_PREVIEW_CLARITY = 0.6;

  private final Consumer<McpkitMcpCard> onSelect;
  /** Animated {@code [0, 1]} progress from unselected to selected. */
  private final DoubleProperty selectProgress =
      new SimpleDoubleProperty(this, "selectProgress", 0);
  private final Timeline selectAnimation;
  private boolean selected;

  /**
   * Constructs a selectable MCP kit MCP card backed by immutable {@link McpData} metadata.
   *
   * @param mcpData complete MCP server and tool metadata
   */
  public McpkitMcpCard(McpData mcpData) {
    this(mcpData, null);
  }

  /**
   * Constructs a selectable MCP kit MCP card with an optional selection callback invoked on mouse
   * click or keyboard activation.
   *
   * @param mcpData complete MCP server and tool metadata
   * @param onSelect optional callback invoked when this card is selected
   */
  public McpkitMcpCard(McpData mcpData, Consumer<McpkitMcpCard> onSelect) {
    super(mcpData, MAX_TOOL_ROWS);
    this.onSelect = onSelect;

    getStyleClass().add("mcpkit-mcp-card");
    setSpacing(MCPKIT_CARD_SPACING);
    setMinWidth(MIN_MCPKIT_CARD_WIDTH);
    setPrefWidth(DEFAULT_MCPKIT_CARD_WIDTH);
    setMinHeight(MCPKIT_CARD_HEIGHT);
    setPrefHeight(MCPKIT_CARD_HEIGHT);
    setMaxHeight(MCPKIT_CARD_HEIGHT);
    setFocusTraversable(true);

    // Kit cards stay in place on hover; hover only sharpens a receded card.
    translateYProperty().unbind();
    setTranslateY(0);
    selectAnimation = new Timeline(
        new KeyFrame(Duration.ZERO, new KeyValue(selectProgress, 0)),
        new KeyFrame(SELECT_DURATION,
            new KeyValue(selectProgress, 1, Interpolator.EASE_BOTH)));
    configureEffects();

    setOnMouseClicked(event -> fireSelect());
    setOnKeyPressed(event -> {
      if (event.getCode() == KeyCode.ENTER || event.getCode() == KeyCode.SPACE) {
        event.consume();
        fireSelect();
      }
    });
  }

  private void fireSelect() {
    if (onSelect != null) {
      onSelect.accept(this);
    }
  }

  /**
   * Updates the CSS {@code :selected} pseudo-class and animates this card into or out of focus:
   * the selected card sharpens and lifts while unselected cards recede.
   *
   * @param selected {@code true} if this card is currently selected
   */
  public void setSelected(boolean selected) {
    pseudoClassStateChanged(SELECTED_PSEUDO_CLASS, selected);
    if (this.selected == selected) {
      return;
    }
    this.selected = selected;
    // Play the same timeline forward on select and in reverse on deselect so rapid switching
    // continues from the current animation timestamp without jumping.
    Duration target = selected ? SELECT_DURATION : Duration.ZERO;
    if (selectAnimation.getCurrentTime().equals(target)) {
      selectAnimation.pause();
    } else {
      selectAnimation.setRate(selected ? 1 : -1);
      selectAnimation.play();
    }
  }

  /**
   * Builds the effect chain {@code content -> ColorAdjust -> GaussianBlur -> DropShadow} and
   * drives it from two animated inputs: selection progress and the inherited hover progress.
   */
  private void configureEffects() {
    ColorAdjust mute = new ColorAdjust();
    GaussianBlur blur = new GaussianBlur();
    blur.setInput(mute);
    DropShadow shadow = new DropShadow(BlurType.GAUSSIAN, RESTING_SHADOW_COLOR,
        RESTING_SHADOW_RADIUS, 0, 0, RESTING_SHADOW_OFFSET_Y);
    setEffect(shadow);

    // Only selection lifts the card; hover never changes its elevation.
    shadow.colorProperty().bind(Bindings.createObjectBinding(
        () -> RESTING_SHADOW_COLOR.interpolate(SELECTED_SHADOW_COLOR, selectProgress.get()),
        selectProgress));
    shadow.radiusProperty().bind(lerp(RESTING_SHADOW_RADIUS, SELECTED_SHADOW_RADIUS,
        selectProgress));
    shadow.offsetYProperty().bind(lerp(RESTING_SHADOW_OFFSET_Y, SELECTED_SHADOW_OFFSET_Y,
        selectProgress));

    // Clarity is 0 for a receded card and 1 for the selected one; hovering previews part of it.
    DoubleBinding clarity = Bindings.createDoubleBinding(
        () -> Math.max(selectProgress.get(),
            HOVER_PREVIEW_CLARITY * hoverProgressProperty().get()),
        selectProgress, hoverProgressProperty());
    DoubleBinding haze = lerp(1, 0, clarity);
    blur.radiusProperty().bind(haze.multiply(RECEDED_BLUR_RADIUS));
    mute.saturationProperty().bind(haze.multiply(RECEDED_SATURATION));
    opacityProperty().bind(lerp(RECEDED_OPACITY, 1, clarity));

    // A fully clear card skips the blur pass so its text renders crisply.
    clarity.addListener((observable, before, now) ->
        shadow.setInput(now.doubleValue() >= 1 ? null : blur));
    shadow.setInput(clarity.get() >= 1 ? null : blur);
  }

  private static DoubleBinding lerp(double from, double to, ObservableDoubleValue progress) {
    return Bindings.createDoubleBinding(
        () -> from + (to - from) * progress.get(), progress);
  }
}
