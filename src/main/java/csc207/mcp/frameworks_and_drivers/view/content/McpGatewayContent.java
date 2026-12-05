package csc207.mcp.frameworks_and_drivers.view.content;

import csc207.mcp.frameworks_and_drivers.view.component.CopyButton;
import csc207.mcp.frameworks_and_drivers.view.component.DashboardStyles;
import csc207.mcp.frameworks_and_drivers.view.component.PageHeader;
import csc207.mcp.frameworks_and_drivers.view.component.ScrollingPage;
import csc207.mcp.frameworks_and_drivers.view.component.SignedOutPane;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

/**
 * Passive MCP Gateway page: shows the endpoint agents connect to, the user's API keys, how many
 * tools the endpoint exposes, and ready-to-copy client configuration. Call statistics live on the
 * Usage page.
 */
public final class McpGatewayContent extends ContentView {
    private static final String KEY_PLACEHOLDER = "<your-api-key>";

    private final SignedOutPane signedOutPane = new SignedOutPane("/icons/lucide/network.png",
            "Log in to connect your agents",
            "See your gateway endpoint and copy a ready-made config for your MCP client.",
            "gateway-");
    private final ScrollingPage signedInPane;
    private final TextField endpointField = new TextField();
    private final Button copyEndpoint = new CopyButton(endpointField::getText);
    private final TextArea claudeCodeSnippet = snippetArea(1);
    private final TextArea jsonSnippet = snippetArea(9);
    private final Button copyClaudeCode = new CopyButton(claudeCodeSnippet::getText);
    private final Button copyJson = new CopyButton(jsonSnippet::getText);
    private final Label toolsValue = new Label("—");
    private final Label toolsCaption = new Label("in your MCP kit");
    private final ApiKeyCard apiKeyCard = new ApiKeyCard();

    /** Builds a standalone page; actions do nothing until callbacks are bound. */
    public McpGatewayContent() {
        DashboardStyles.addTo(this);

        signedInPane = new ScrollingPage(new PageHeader("MCP Gateway", "One endpoint for every MCP in your MCP kit. "
                        + "Point any MCP client here with your API key."),
                endpointCard(), apiKeyCard, toolsTile(), connectCard());
        signedInPane.setId("gateway-signed-in");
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
        endpointField.getStyleClass().add("code-field");
        HBox.setHgrow(endpointField, Priority.ALWAYS);
        copyEndpoint.setId("gateway-copy-endpoint");
        HBox endpointRow = new HBox(10, endpointField, copyEndpoint);
        endpointRow.setAlignment(Pos.CENTER_LEFT);
        Label auth = new Label("Authenticate with the header  Authorization: Bearer "
                + KEY_PLACEHOLDER + ". Create a key in API keys below.");
        auth.getStyleClass().add("muted");
        auth.setWrapText(true);
        Label title = new Label("Endpoint");
        title.getStyleClass().add("card-title");
        VBox card = new VBox(title, endpointRow, auth);
        card.getStyleClass().add("card");
        return card;
    }

    private Node toolsTile() {
        toolsValue.setId("gateway-stat-tools");
        Label title = new Label("TOOLS AVAILABLE");
        title.getStyleClass().add("stat-title");
        toolsValue.getStyleClass().add("stat-value");
        toolsCaption.getStyleClass().add("stat-caption");
        toolsCaption.setWrapText(true);
        VBox tile = new VBox(title, toolsValue, toolsCaption);
        tile.getStyleClass().addAll("card", "stat");
        return tile;
    }

    private Node connectCard() {
        claudeCodeSnippet.setId("gateway-snippet-claude-code");
        jsonSnippet.setId("gateway-snippet-json");
        Label note = new Label("Replace " + KEY_PLACEHOLDER
                + " with a key from API keys above. Every tool in your MCP kit "
                + "is exposed through this one server. See your calls on the Usage page.");
        note.getStyleClass().add("muted");
        note.setWrapText(true);
        Label title = new Label("Connect a client");
        title.getStyleClass().add("card-title");
        VBox card = new VBox(title,
                snippet("Claude Code", claudeCodeSnippet, copyClaudeCode),
                snippet("Other clients (mcp.json)", jsonSnippet, copyJson),
                note);
        card.getStyleClass().add("card");
        return card;
    }

    // ====== Public API ======

    /** Shows either the signed-in page or the log-in prompt. */
    public void setLoggedIn(boolean loggedIn) {
        signedInPane.setVisible(loggedIn);
        signedInPane.setManaged(loggedIn);
        signedOutPane.setVisible(!loggedIn);
        signedOutPane.setManaged(!loggedIn);
    }

    /** Shows the public MCP endpoint, or a hint when the desktop client has no gateway URL. */
    public void setEndpoint(String endpoint) {
        boolean endpointConfigured = endpoint != null && !endpoint.isBlank();
        String url = endpointConfigured ? endpoint : "https://<gateway-host>/mcp";
        endpointField.setText(endpointConfigured ? endpoint : "Gateway URL is not configured");
        copyEndpoint.setDisable(!endpointConfigured);
        apiKeyCard.setEndpoint(endpoint);
        claudeCodeSnippet.setText(claudeCodeCommand(endpoint, KEY_PLACEHOLDER));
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

    /** Returns the API key card, which has its own binder. */
    public ApiKeyCard getApiKeyCard() {
        return apiKeyCard;
    }

    /**
     * Builds the Claude Code command that adds this gateway. A missing endpoint falls back to a
     * placeholder host.
     */
    static String claudeCodeCommand(String endpoint, String apiKey) {
        String url = endpoint == null || endpoint.isBlank()
                ? "https://<gateway-host>/mcp" : endpoint;
        return "claude mcp add --transport http mcp-relay " + url
                + " --header \"Authorization: Bearer " + apiKey + "\"";
    }

    /** Binds the log-in button shown to signed-out users. */
    public void setOnLogin(Runnable callback) {
        signedOutPane.setOnLogin(callback);
    }

    // ====== Rendering Helpers ======

    private static VBox snippet(String title, TextArea area, Button copy) {
        Label label = new Label(title);
        label.getStyleClass().add("snippet-title");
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
        area.getStyleClass().add("snippet");
        return area;
    }
}
