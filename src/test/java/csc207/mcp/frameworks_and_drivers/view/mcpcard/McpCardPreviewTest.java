package csc207.mcp.frameworks_and_drivers.view.mcpcard;

import csc207.mcp.frameworks_and_drivers.view.content.HomeContent;
import csc207.mcp.frameworks_and_drivers.view.content.LoginContent;
import csc207.mcp.use_case.mcp_data.McpData;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.stage.Stage;

/** Standalone UI previews using sample data, without controllers, view models, or a backend. */
public final class McpCardPreviewTest {
  private McpCardPreviewTest() {}

  /**
   * Opens the page and card previews, or closes after verification when passed {@code --smoke}.
   *
   * @param args optional {@code --smoke} for automated verification
   * @throws Exception if the preview cannot be constructed or its controls fail verification
   */
  public static void main(String[] args) throws Exception {
    boolean smoke = Arrays.asList(args).contains("--smoke");
    Platform.startup(() -> {});
    Platform.setImplicitExit(false);
    FutureTask<Void> preview = new FutureTask<>(() -> {
      List<McpData> samples = List.of(
          new McpData("files", "Files", "Browse local files", List.of(
              new McpData.ToolData("list_files", "List a folder", List.of("path")),
              new McpData.ToolData("read_file", "Read a file", List.of("path")))),
          new McpData("notes", "Notes", "Search your notes", List.of(
              new McpData.ToolData("search_notes", "Find notes", List.of("query")))));
      HomeContent home = new HomeContent();
      home.setLoggedIn(false);
      // Home accepts data for future rendering; its four presentation TODOs remain unimplemented.
      home.showMcps(samples);
      LoginContent login = new LoginContent();

      McpCardsPane cards = new McpCardsPane();
      List<McpCard> sampleCards = samples.stream().map(data -> new McpCard(
          data.mcpId(), data.name(), data.description(),
          data.tools().stream().map(McpData.ToolData::name).toList())).toList();
      cards.setCards(sampleCards);
      ExpandedMcpCardOverlay details = new ExpandedMcpCardOverlay();
      McpCard first = sampleCards.getFirst();
      details.setCardData(first.getMcpId(), first.getName(), first.getDescription(),
          first.getToolNames(), false);

      TabPane tabs = new TabPane(new Tab("Home layout", home), new Tab("Login", login),
          new Tab("Sample cards", cards), new Tab("Card details", details));
      tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
      Stage stage = new Stage();
      stage.setTitle("MCP passive view preview");
      stage.setScene(new Scene(tabs, 1000, 700));
      stage.setOnHidden(event -> Platform.exit());
      stage.show();
      tabs.applyCss();
      tabs.layout();
      if (!((Button) home.lookup(".overlay-login-button")).isDisabled()
          || !((Button) home.lookup(".overlay-signup-button")).isDisabled()) {
        throw new AssertionError("Standalone home must not invoke unbound navigation");
      }
      tabs.getSelectionModel().select(1);
      tabs.applyCss();
      tabs.layout();
      if (!((Button) login.lookup(".login-submit")).isDisabled()) {
        throw new AssertionError("Standalone login must not submit without a callback");
      }
      tabs.getSelectionModel().select(2);
      tabs.applyCss();
      tabs.layout();
      if (cards.lookupAll(".mcp-card").size() != samples.size()
          || !first.getToolNames().equals(List.of("list_files", "read_file"))) {
        throw new AssertionError("Standalone cards must display the supplied sample data");
      }
      tabs.getSelectionModel().select(0);
      System.out.println("MCP passive view preview checks passed");
      if (smoke) {
        stage.close();
      }
      return null;
    });
    Platform.runLater(preview);
    boolean completed = false;
    try {
      preview.get(15, TimeUnit.SECONDS);
      completed = true;
    } finally {
      if (smoke || !completed) {
        Platform.exit();
      }
    }
  }
}
