package csc207.mcp.frameworks_and_drivers.view.content;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import csc207.mcp.app.ListMcpkitFactory;
import csc207.mcp.app.RemoveFromMcpkitFactory;
import csc207.mcp.app.binding.McpkitPageBinder;
import csc207.mcp.entity.McpServer;
import csc207.mcp.frameworks_and_drivers.view.FxToolkit;
import csc207.mcp.frameworks_and_drivers.view.mcpcard.McpkitMcpCard;
import csc207.mcp.interface_adapter.Session;
import csc207.mcp.interface_adapter.mcpkit.McpkitViewModel;
import csc207.mcp.interface_adapter.notice.NoticeViewModel;
import csc207.mcp.use_case.mcp_data.McpData;
import csc207.mcp.use_case.remove_from_mcpkit.RemoveResult;
import java.util.List;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import javafx.application.Platform;
import javafx.geometry.Bounds;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.Region;
import javafx.stage.Stage;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Checks the MCP kit page layout while the user selects different servers. */
class McpkitContentTest {
  private static final double WINDOW_WIDTH = 1000;
  private static final String LONG_TEXT = "Retrieves and queries up-to-date documentation and "
      + "code examples for any library. You must call the resolve tool first to obtain a "
      + "library ID unless the user provides one in the format /org/project. Do not call this "
      + "tool more than three times per question.";

  private McpkitContent view;
  private Stage stage;

  @BeforeAll
  static void startToolkit() {
    FxToolkit.start();
  }

  @BeforeEach
  void showPage() throws Exception {
    fx(() -> {
      view = new McpkitContent();
      view.setLoggedIn(true);
      view.showMcps(List.of(
          mcp("m-1", "Short", "Ask questions.", "Read a page."),
          mcp("m-2", "Long", LONG_TEXT, LONG_TEXT)));
      stage = new Stage();
      stage.setScene(new Scene(new BorderPane(view), WINDOW_WIDTH, 700));
      stage.show();
    });
  }

  @AfterEach
  void closePage() {
    Platform.runLater(() -> stage.close());
  }

  @Test
  void selectingAServerDoesNotMoveTheListOrDetailPanel() throws Exception {
    double[] shortLayout = new double[2];
    fx(() -> {
      layout();
      shortLayout[0] = listWidth();
      shortLayout[1] = detailRight();
    });
    fx(() -> click(card("m-2")));
    fx(() -> {
      layout();
      assertEquals(shortLayout[0], listWidth(), 0.5,
          "the server list keeps its width when a server with long text is selected");
      assertEquals(shortLayout[1], detailRight(), 0.5,
          "the detail panel keeps its right edge");
      assertTrue(detailRight() <= WINDOW_WIDTH + 0.5, "the detail panel fits in the window");
    });
    fx(() -> click(card("m-1")));
    fx(() -> {
      layout();
      assertEquals(shortLayout[0], listWidth(), 0.5, "switching back keeps the width too");
    });
  }

  @Test
  void aListResponseArrivingAfterARemoveCannotRestoreTheOldServer() throws Exception {
    McpkitViewModel model = new McpkitViewModel();
    var pendingLoad = new AtomicReference<Runnable>();
    McpServer oldServer = new McpServer("Old", "", "m-1", "https://example.test/old");
    fx(() -> {
      Session session = new Session();
      session.login("u1", "member", "member@example.test");
      NoticeViewModel notices = new NoticeViewModel();
      var remove = RemoveFromMcpkitFactory.create(
          (userId, mcpId) -> new RemoveResult(true, List.of()), notices, model, Runnable::run);
      new McpkitPageBinder(view, model,
          dispatch -> ListMcpkitFactory.create(userId -> List.of(oldServer), model, dispatch),
          dispatch -> remove, session, () -> { }, () -> { }, pendingLoad::set, Runnable::run)
          .bind();

      // Simulate a removal completing while the earlier load is still waiting.
      remove.controller().execute("u1", "m-1");
    });
    pendingLoad.getAndSet(null).run();
    fx(() -> {
      assertTrue(model.getState().getStatus());
      assertTrue(model.getState().getMcpkitList().isEmpty(),
          "the old load response cannot undo the removal on screen");
    });
  }

  @Test
  void signedOutUsersSeeTheSharedLogInPrompt() throws Exception {
    AtomicBoolean loginShown = new AtomicBoolean();
    fx(() -> {
      view.setOnLogin(() -> loginShown.set(true));
      view.setLoggedIn(false);
      view.applyCss();
      assertNotNull(view.lookup("#mcpkit-signed-out"), "the shared prompt is shown");
      assertNull(view.lookup(".mcpkit-split"), "the server list is hidden");
      ((Button) view.lookup("#mcpkit-login")).fire();
    });
    assertTrue(loginShown.get(), "the log in button navigates to the login page");
  }

  private void layout() {
    view.applyCss();
    view.layout();
  }

  private double listWidth() {
    return ((Region) view.lookup(".mcpkit-server-column")).getWidth();
  }

  private double detailRight() {
    Node split = view.lookup(".mcpkit-split");
    Node detail = ((Region) split).getChildrenUnmodifiable().get(1);
    Bounds bounds = detail.localToScene(detail.getBoundsInLocal());
    return bounds.getMaxX();
  }

  private McpkitMcpCard card(String mcpId) {
    return view.lookupAll(".mcp-card").stream()
        .filter(node -> node instanceof McpkitMcpCard card && mcpId.equals(card.getMcpId()))
        .map(McpkitMcpCard.class::cast)
        .findFirst()
        .orElseThrow();
  }

  private static void click(Node node) {
    node.fireEvent(new MouseEvent(MouseEvent.MOUSE_CLICKED, 0, 0, 0, 0, MouseButton.PRIMARY, 1,
        false, false, false, false, true, false, false, true, false, true, null));
  }

  private static void fx(Runnable action) throws Exception {
    FutureTask<Void> task = new FutureTask<>(action, null);
    Platform.runLater(task);
    task.get(15, TimeUnit.SECONDS);
  }

  private static McpData mcp(String id, String name, String description, String toolText) {
    return new McpData(id, name, description, "https://example.test/" + id,
        List.of(new McpData.ToolData("tool_" + id, toolText, "{}", List.of("question"))));
  }
}
