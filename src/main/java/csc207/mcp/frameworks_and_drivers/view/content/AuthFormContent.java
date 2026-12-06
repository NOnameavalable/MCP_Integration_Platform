package csc207.mcp.frameworks_and_drivers.view.content;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

/**
 * Shared layout and behavior of the login and signup pages: a centered column with a heading,
 * labeled fields, a submit button, a progress indicator, and a link to the other page.
 *
 * <p>Subclasses add their fields with {@link #addField} and supply the submit action. Enter in a
 * field moves to the next one and submits from the last. Password fields are cleared when the
 * page leaves the scene or the user follows the link to the other page.
 */
public abstract class AuthFormContent extends ContentView {
    private static final double FORM_MAX_WIDTH = 360;
    private static final double CONTROL_HEIGHT = 44;

    private final VBox form = new VBox();
    private final VBox fields = new VBox();
    private final List<TextField> inputs = new ArrayList<>();
    private final Button submitButton = new Button();
    private final Label submitText = new Label();
    private final Hyperlink switchLink = new Hyperlink();
    private final ProgressIndicator progress = new ProgressIndicator();
    private final String submitLabel;
    private final String busyLabel;
    private Runnable submitAction;
    private Runnable switchAction;
    private boolean busy;

    /**
     * Builds the page frame without fields.
     *
     * @param idPrefix prefix of the submit, link, and progress ids, such as {@code login}
     * @param title page heading
     * @param subtitle one line under the heading
     * @param submitLabel submit button text
     * @param busyLabel submit button text while a request runs
     * @param switchPrompt text before the link to the other page
     * @param switchLabel text of the link to the other page
     */
    protected AuthFormContent(String idPrefix, String title, String subtitle, String submitLabel,
            String busyLabel, String switchPrompt, String switchLabel) {
        this.submitLabel = Objects.requireNonNull(submitLabel);
        this.busyLabel = Objects.requireNonNull(busyLabel);
        getStyleClass().add("auth-content");
        getStylesheets().add(Objects.requireNonNull(
                AuthFormContent.class.getResource("/styles/auth.css"),
                "Missing /styles/auth.css").toExternalForm());

        Label heading = new Label(title);
        heading.getStyleClass().add("auth-title");
        heading.setWrapText(true);
        Label caption = new Label(subtitle);
        caption.getStyleClass().add("auth-muted");
        caption.setWrapText(true);
        VBox header = new VBox(6, heading, caption);
        VBox.setMargin(header, new Insets(0, 0, 8, 0));

        fields.getStyleClass().add("auth-fields");
        configureSubmit(idPrefix);

        progress.setId(idPrefix + "-progress");
        progress.getStyleClass().add("auth-progress");
        progress.setMaxSize(20, 20);
        progress.setVisible(false);
        HBox progressRow = new HBox(progress);
        progressRow.setAlignment(Pos.CENTER);
        progressRow.managedProperty().bind(progress.visibleProperty());

        Label prompt = new Label(switchPrompt);
        prompt.getStyleClass().add("auth-muted");
        switchLink.setText(switchLabel);
        switchLink.setId(idPrefix + "-switch");
        switchLink.getStyleClass().add("auth-switch-link");
        switchLink.setOnAction(event -> followSwitch());
        HBox switchRow = new HBox(6, prompt, switchLink);
        switchRow.setAlignment(Pos.CENTER);

        form.getChildren().setAll(header, fields, submitButton, progressRow, switchRow);
        form.getStyleClass().add("auth-form");
        form.setMinWidth(0);
        form.setMaxWidth(FORM_MAX_WIDTH);
        form.setMaxHeight(USE_PREF_SIZE);

        // The wrapper is at least as tall as the viewport, so the form stays centered vertically
        // when it fits and the page scrolls when the window is shorter than the form.
        StackPane centered = new StackPane(form);
        centered.getStyleClass().add("auth-wrapper");
        ScrollPane scroll = new ScrollPane(centered);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        scroll.setMinSize(0, 0);
        scroll.getStyleClass().add("auth-scroll");
        scroll.viewportBoundsProperty().addListener((observable, before, bounds) ->
                centered.setMinHeight(bounds.getHeight()));
        setFillingBodyContent(scroll);

        sceneProperty().addListener((observable, before, scene) -> {
            if (scene == null) {
                clearPasswords();
            } else if (!inputs.isEmpty() && !busy) {
                inputs.getFirst().requestFocus();
            }
        });
        refreshControls();
    }

    private void configureSubmit(String idPrefix) {
        submitText.setText(submitLabel);
        submitText.getStyleClass().add("auth-submit-text");
        Label arrow = new Label("↗");
        arrow.getStyleClass().add("auth-submit-arrow");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox body = new HBox(submitText, spacer, arrow);
        body.setAlignment(Pos.CENTER_LEFT);
        body.setMaxWidth(Double.MAX_VALUE);
        submitButton.setGraphic(body);
        submitButton.setId(idPrefix + "-submit");
        submitButton.getStyleClass().add("auth-submit");
        submitButton.setMaxWidth(Double.MAX_VALUE);
        submitButton.setMinHeight(CONTROL_HEIGHT);
        body.prefWidthProperty().bind(submitButton.widthProperty().subtract(34));
        submitButton.setAccessibleText(submitLabel);
        submitButton.setDefaultButton(true);
        submitButton.setOnAction(event -> submit());
    }

    /**
     * Appends a labeled field below the previous ones.
     *
     * @param id node id of the input
     * @param label text above the input
     * @param prompt placeholder inside the empty input
     * @param input the input to add
     */
    protected final void addField(String id, String label, String prompt, TextField input) {
        input.setId(id);
        input.setPromptText(prompt);
        input.setAccessibleText(label);
        input.setMinWidth(0);
        input.setMaxWidth(Double.MAX_VALUE);
        input.setMinHeight(CONTROL_HEIGHT);
        input.getStyleClass().add("auth-input");

        Label text = new Label(label);
        text.setLabelFor(input);
        text.getStyleClass().add("auth-field-label");
        VBox group = new VBox(6, text, input);
        group.setMinWidth(0);
        fields.getChildren().add(group);

        if (!inputs.isEmpty()) {
            inputs.getLast().setOnAction(event -> input.requestFocus());
        }
        input.setOnAction(event -> submit());
        inputs.add(input);
        refreshControls();
    }

    /**
     * Sets the action run when the user submits, or {@code null} to disable submission.
     *
     * @param action submit action
     */
    protected final void setSubmitAction(Runnable action) {
        submitAction = action;
        refreshControls();
    }

    /**
     * Sets the navigation behind the link to the other page, or {@code null} to disable the link.
     *
     * @param action navigation action
     */
    protected final void setSwitchAction(Runnable action) {
        switchAction = action;
        refreshControls();
    }

    /**
     * Disables the form and shows the progress indicator while a request runs, and restores both
     * when it ends.
     *
     * @param value {@code true} while a request runs
     */
    public final void setBusy(boolean value) {
        busy = value;
        progress.setVisible(value);
        refreshControls();
    }

    /** Clears every password field of the form. */
    public final void clearPasswords() {
        for (TextField input : inputs) {
            if (input instanceof PasswordField) {
                input.clear();
            }
        }
    }

    private void refreshControls() {
        for (TextField input : inputs) {
            input.setDisable(busy);
        }
        submitButton.setDisable(busy || submitAction == null);
        switchLink.setDisable(busy || switchAction == null);
        submitText.setText(busy ? busyLabel : submitLabel);
    }

    private void submit() {
        if (!busy && submitAction != null) {
            submitAction.run();
        }
    }

    private void followSwitch() {
        if (busy || switchAction == null) {
            return;
        }
        clearPasswords();
        switchAction.run();
    }
}
