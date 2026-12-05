package csc207.mcp.frameworks_and_drivers.view.content;

import java.util.function.Supplier;
import javafx.animation.PauseTransition;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

/**
 * Passive MCP Gateway page: shows the endpoint agents connect to, how many tools it exposes, and
 * ready-to-copy client configuration. Call statistics live on the Usage page.
 */
public final class McpGatewayContent extends ContentView {
    private static final String KEY_PLACEHOLDER = "<your-api-key>";

    private final Button login = new Button("Log in");
    private final VBox signedOutPane = DashboardLayout.signedOutPane("MCP Gateway",
            "Log in to see your gateway endpoint and how to connect an MCP client.", login,
            "gateway-");
    private final ScrollPane signedInPane;
    private final TextField endpointField = new TextField();
    private final Button copyEndpoint = new Button("Copy");
    private final TextArea claudeCodeSnippet = snippetArea(1);
    private final TextArea jsonSnippet = snippetArea(9);
    private final Button copyClaudeCode = new Button("Copy");
    private final Button copyJson = new Button("Copy");
    private final Label toolsValue = new Label("—");
    private final Label toolsCaption = new Label("in your MCP kit");

    /** Builds a standalone page; actions do nothing until callbacks are bound. */
    public McpGatewayContent() {
        getStyleClass().add("gateway-content");
        DashboardLayout.addStylesheet(this);

        signedInPane = DashboardLayout.scrollingPage("gateway-signed-in",
                DashboardLayout.header("MCP Gateway", "One endpoint for every MCP in your MCP kit. "
                        + "Point any MCP client here with your API key.", null),
                endpointCard(), toolsTile(), connectCard());
        VBox root = new VBox(signedOutPane, signedInPane);
        VBox.setVgrow(signedInPane, Priority.ALWAYS);
        VBox.setVgrow(signedOutPane, Priority.ALWAYS);
        setFillingBodyContent(root);

        setEndpoint(null);
        setLoggedIn(false);
    }

    // ====== Sections ======

    private Node endpointCard() {
        endpointField.setEditable(false);
        endpointField.setFocusTraversable(false);
        endpointField.setId("gateway-endpoint");
        endpointField.getStyleClass().add("gateway-code-field");
        HBox.setHgrow(endpointField, Priority.ALWAYS);
        copyEndpoint.setId("gateway-copy-endpoint");
        wireCopy(copyEndpoint, endpointField::getText);
        HBox endpointRow = new HBox(10, endpointField, copyEndpoint);
        endpointRow.setAlignment(Pos.CENTER_LEFT);
        Label auth = new Label("Authenticate with the header  Authorization: Bearer "
                + KEY_PLACEHOLDER + ". Create keys on the Account page.");
        auth.getStyleClass().add("gateway-muted");
        auth.setWrapText(true);
        return DashboardLayout.card("Endpoint", null, endpointRow, auth);
    }

    private Node toolsTile() {
        toolsValue.setId("gateway-stat-tools");
        return new HBox(DashboardLayout.statTile("Tools available", toolsValue, toolsCaption));
    }

    private Node connectCard() {
        wireCopy(copyClaudeCode, claudeCodeSnippet::getText);
        wireCopy(copyJson, jsonSnippet::getText);
        claudeCodeSnippet.setId("gateway-snippet-claude-code");
        jsonSnippet.setId("gateway-snippet-json");
        Label note = new Label("Replace " + KEY_PLACEHOLDER
                + " with a key from the Account page. Every tool in your MCP kit "
                + "is exposed through this one server. See your calls on the Usage page.");
        note.getStyleClass().add("gateway-muted");
        note.setWrapText(true);
        return DashboardLayout.card("Connect a client", null,
                snippet("Claude Code", claudeCodeSnippet, copyClaudeCode),
                snippet("Other clients (mcp.json)", jsonSnippet, copyJson),
                note);
    }

    // ====== Public API ======

    /** Shows either the signed-in page or the log-in prompt. */
    public void setLoggedIn(boolean loggedIn) {
        DashboardLayout.showSignedIn(signedInPane, signedOutPane, loggedIn);
    }

    /** Shows the public MCP endpoint, or a hint when the desktop client has no gateway URL. */
    public void setEndpoint(String endpoint) {
        boolean endpointConfigured = endpoint != null && !endpoint.isBlank();
        String url = endpointConfigured ? endpoint : "https://<gateway-host>/mcp";
        endpointField.setText(endpointConfigured ? endpoint : "Gateway URL is not configured");
        copyEndpoint.setDisable(!endpointConfigured);
        claudeCodeSnippet.setText("claude mcp add --transport http mcp-relay " + url
                + " --header \"Authorization: Bearer " + KEY_PLACEHOLDER + "\"");
        jsonSnippet.setText("""
                {
                  "mcpServers": {
                    "mcp-relay": {
                      "type": "http",
                      "url": "%s",
                      "headers": { "Authorization": "Bearer %s" }
                    }
                  }
                }""".formatted(url, KEY_PLACEHOLDER));
    }

    /** Shows how many MCP servers and tools the gateway currently exposes to the user. */
    public void showMcpkitSummary(int mcpCount, int toolCount) {
        toolsValue.setText(Integer.toString(toolCount));
        toolsCaption.setText("from " + mcpCount + (mcpCount == 1 ? " MCP" : " MCPs")
                + " in your MCP kit");
    }

    /** Binds the log-in button shown to signed-out users. */
    public void setOnLogin(Runnable callback) {
        login.setDisable(callback == null);
        login.setOnAction(event -> {
            if (callback != null) {
                callback.run();
            }
        });
    }

    // ====== Rendering Helpers ======

    private static VBox snippet(String title, TextArea area, Button copy) {
        Label label = new Label(title);
        label.getStyleClass().add("gateway-snippet-title");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox top = new HBox(8, label, spacer, copy);
        top.setAlignment(Pos.CENTER_LEFT);
        return new VBox(6, top, area);
    }

    private static TextArea snippetArea(int rows) {
        TextArea area = new TextArea();
        area.setEditable(false);
        area.setFocusTraversable(false);
        area.setWrapText(rows == 1);
        area.setPrefRowCount(rows == 1 ? 2 : rows);
        area.getStyleClass().add("gateway-snippet");
        return area;
    }

    private static void wireCopy(Button button, Supplier<String> text) {
        button.getStyleClass().addAll("gateway-button", "gateway-copy");
        PauseTransition reset = new PauseTransition(Duration.seconds(1.5));
        reset.setOnFinished(event -> button.setText("Copy"));
        button.setOnAction(event -> {
            ClipboardContent content = new ClipboardContent();
            content.putString(text.get());
            Clipboard.getSystemClipboard().setContent(content);
            button.setText("Copied");
            reset.playFromStart();
        });
    }
}
