package csc207.mcp.frameworks_and_drivers.view.search;

import java.util.List;
import javafx.animation.KeyFrame;
import javafx.animation.PauseTransition;
import javafx.animation.Timeline;
import javafx.geometry.Pos;
import javafx.scene.layout.VBox;
import javafx.scene.text.Text;
import javafx.scene.text.TextAlignment;
import javafx.scene.text.TextFlow;
import javafx.util.Duration;

/**
 * Two-line Home slogan, "Make Your [model] / Great Again", whose model name is typed out,
 * held, deleted, and replaced by the next name in {@link #MODEL_NAMES} in an endless loop.
 */
final class HomeSlogan extends VBox {

  static final String LEAD = "Make Your ";
  static final String TRAIL = "Great Again";
  static final List<String> MODEL_NAMES = List.of(
      "Claude", "GPT", "Gemini", "DeepSeek", "Qwen", "MiniMax", "Grok");

  private static final Duration TYPE_DELAY = Duration.millis(110);
  private static final Duration DELETE_DELAY = Duration.millis(50);
  private static final Duration HOLD_DELAY = Duration.millis(1600);
  private static final Duration NEXT_WORD_DELAY = Duration.millis(400);
  private static final Duration CURSOR_BLINK = Duration.millis(500);

  private final Text model = new Text(MODEL_NAMES.getFirst());
  private final Text cursor = new Text("|");
  private final PauseTransition step = new PauseTransition();
  private final Timeline cursorBlink;
  private int wordIndex;
  private int charCount = MODEL_NAMES.getFirst().length();
  private boolean deleting = true;

  /** Builds the slogan and starts its typing and cursor animations. */
  HomeSlogan() {
    Text lead = new Text(LEAD);
    lead.getStyleClass().addAll("home-slogan-text", "home-slogan-lead");
    model.getStyleClass().addAll("home-slogan-text", "home-slogan-highlight");
    cursor.getStyleClass().addAll("home-slogan-text", "home-slogan-cursor");
    Text trail = new Text(TRAIL);
    trail.getStyleClass().addAll("home-slogan-text", "home-slogan-trail");

    TextFlow firstLine = new TextFlow(lead, model, cursor);
    TextFlow secondLine = new TextFlow(trail);
    for (TextFlow line : List.of(firstLine, secondLine)) {
      line.setTextAlignment(TextAlignment.CENTER);
    }
    getChildren().addAll(firstLine, secondLine);
    getStyleClass().add("home-slogan");
    setAlignment(Pos.CENTER);
    setAccessibleText(LEAD + MODEL_NAMES.getFirst() + " " + TRAIL);

    cursorBlink = new Timeline(
        new KeyFrame(CURSOR_BLINK, event -> cursor.setVisible(!cursor.isVisible())));
    cursorBlink.setCycleCount(Timeline.INDEFINITE);
    cursorBlink.play();

    step.setOnFinished(event -> advance());
    schedule(HOLD_DELAY);
  }

  /** Moves the typewriter one character forward or back, then schedules the next step. */
  private void advance() {
    String word = MODEL_NAMES.get(wordIndex);
    if (!deleting) {
      charCount++;
      model.setText(word.substring(0, charCount));
      deleting = charCount == word.length();
      schedule(deleting ? HOLD_DELAY : TYPE_DELAY);
      return;
    }
    charCount--;
    model.setText(word.substring(0, charCount));
    if (charCount > 0) {
      schedule(DELETE_DELAY);
      return;
    }
    deleting = false;
    wordIndex = (wordIndex + 1) % MODEL_NAMES.size();
    setAccessibleText(LEAD + MODEL_NAMES.get(wordIndex) + " " + TRAIL);
    schedule(NEXT_WORD_DELAY);
  }

  private void schedule(Duration delay) {
    step.setDuration(delay);
    step.playFromStart();
  }
}
