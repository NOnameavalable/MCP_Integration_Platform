package csc207.mcp.frameworks_and_drivers.view.content;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import csc207.mcp.app.binding.McpGatewayPageBinder;
import csc207.mcp.frameworks_and_drivers.view.FxToolkit;
import csc207.mcp.interface_adapter.Session;
import csc207.mcp.interface_adapter.mcpkit.McpkitState;
import csc207.mcp.interface_adapter.mcpkit.McpkitViewModel;
import csc207.mcp.use_case.mcp_data.McpData;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.stage.Stage;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Drives the real MCP Gateway page through its binder: endpoint, client snippets, the MCP kit tool
 * count, and the signed-out prompt. Call statistics are covered by {@link UsageContentTest}.
 */
class McpGatewayContentTest {
  private static final String ENDPOINT = "https://gateway.example.test/mcp";

  private final Session session = new Session();
  private final McpkitViewModel mcpkitModel = new McpkitViewModel();
  private final AtomicBoolean loginShown = new AtomicBoolean();
  private McpGatewayContent view;
  private Stage stage;

  @BeforeAll
  static void startToolkit() {
    FxToolkit.start();
  }

  @BeforeEach
  void showPage() throws Exception {
    fx(() -> {
      view = new McpGatewayContent();
      new McpGatewayPageBinder(view, session, () -> loginShown.set(true), mcpkitModel,
          ENDPOINT).bind();
      stage = new Stage();
      stage.setScene(new Scene(new BorderPane(view), 1000, 860));
      stage.show();
    });
  }

  @AfterEach
  void closePage() {
    Platform.runLater(() -> stage.close());
  }

  @Test
  void signedOutUsersSeeOnlyTheLogInPrompt() throws Exception {
    fx(() -> {
      assertTrue(shown("signed-out"));
      assertFalse(shown("signed-in"));
      ((Button) node("login")).fire();
      assertTrue(loginShown.get(), "the log in button navigates to the login page");
    });
  }

  @Test
  void signedInPageShowsTheEndpointAndClientSnippets() throws Exception {
    fx(() -> session.login("u1", "alice", "alice@example.test"));
    fx(() -> {
      assertTrue(shown("signed-in"));
      assertFalse(shown("signed-out"));
      assertEquals(ENDPOINT, ((TextField) node("endpoint")).getText());
      assertFalse(((Button) node("copy-endpoint")).isDisabled());
      String claude = ((TextArea) node("snippet-claude-code")).getText();
      assertTrue(claude.contains(ENDPOINT), "Claude Code snippet includes the endpoint");
      assertTrue(claude.contains("Authorization: Bearer <your-api-key>"),
          "Claude Code snippet includes the key placeholder");
      String json = ((TextArea) node("snippet-json")).getText();
      assertTrue(json.contains("\"url\": \"" + ENDPOINT + "\""), "JSON snippet has the endpoint");
    });
    fx(() -> session.logout());
    fx(() -> assertTrue(shown("signed-out"), "logging out shows the prompt again"));
  }

  @Test
  void apiKeyCardSitsBetweenTheEndpointAndTheToolCount() throws Exception {
    fx(() -> session.login("u1", "alice", "alice@example.test"));
    fx(() -> {
      Node card = view.getApiKeyCard();
      assertSame(card, node("signed-in").lookup("#api-key-card"), "the page shows the key card");
      List<Node> sections = card.getParent().getChildrenUnmodifiable();
      int keys = sections.indexOf(card);
      assertSame(node("endpoint"), sections.get(keys - 1).lookup("#gateway-endpoint"),
          "the endpoint comes right before the API keys");
      assertSame(node("stat-tools"), sections.get(keys + 1).lookup("#gateway-stat-tools"),
          "the tool count comes right after the API keys");
    });
  }

  @Test
  void callStatisticsAreNotOnThisPage() throws Exception {
    fx(() -> session.login("u1", "alice", "alice@example.test"));
    fx(() -> {
      assertNull(node("refresh"), "no refresh button; the page loads nothing itself");
      assertNull(view.lookup("#usage-chart"), "the calls chart is on the Usage page");
      assertNull(view.lookup("#usage-call-table"), "recent calls are on the Usage page");
    });
  }

  @Test
  void toolCountFollowsTheSharedMcpkit() throws Exception {
    fx(() -> session.login("u1", "alice", "alice@example.test"));
    fx(() -> mcpkitModel.setState(new McpkitState("ok", true,
        List.of(mcp("m-1", 3), mcp("m-2", 10)))));
    fx(() -> {
      assertEquals("13", ((Label) node("stat-tools")).getText(), "tool count sums the MCP kit");
    });
  }

  @Test
  void missingEndpointShowsAHintAndDisablesCopy() throws Exception {
    fx(() -> {
      McpGatewayContent unconfigured = new McpGatewayContent();
      new McpGatewayPageBinder(unconfigured, session, () -> { }, mcpkitModel, null).bind();
      // The scroll pane only creates its content once it is in a scene and shown.
      stage.getScene().setRoot(new BorderPane(unconfigured));
      session.login("u1", "alice", "alice@example.test");
      unconfigured.applyCss();
      TextField endpoint = (TextField) unconfigured.lookup("#gateway-endpoint");
      assertEquals("Gateway URL is not configured", endpoint.getText());
      assertTrue(unconfigured.lookup("#gateway-copy-endpoint").isDisabled());
      String claude = ((TextArea) unconfigured.lookup("#gateway-snippet-claude-code")).getText();
      assertTrue(claude.contains("https://<gateway-host>/mcp"),
          "snippets fall back to a placeholder host");
    });
  }

  private static void fx(Runnable action) throws Exception {
    FutureTask<Void> task = new FutureTask<>(action, null);
    Platform.runLater(task);
    task.get(15, TimeUnit.SECONDS);
  }

  /** Looks up a page node; applying CSS first creates the scroll pane skin that holds it. */
  private Node node(String id) {
    view.applyCss();
    return view.lookup("#gateway-" + id);
  }

  private boolean shown(String id) {
    return node(id).isVisible();
  }

  private static McpData mcp(String id, int toolCount) {
    List<McpData.ToolData> tools = new ArrayList<>();
    for (int i = 0; i < toolCount; i++) {
      tools.add(new McpData.ToolData("t" + i, "tool", "{}", List.of()));
    }
    return new McpData(id, id, "desc", "https://example.test/mcp", tools);
  }
}
