package csc207.mcp.frameworks_and_drivers.view.content;

import csc207.mcp.app.ListCallHistoryFactory;
import csc207.mcp.app.WiredController;
import csc207.mcp.app.binding.McpGatewayPageBinder;
import csc207.mcp.entity.CallRecord;
import csc207.mcp.interface_adapter.Session;
import csc207.mcp.interface_adapter.list_call_history.CallHistoryState;
import csc207.mcp.interface_adapter.list_call_history.CallHistoryViewModel;
import csc207.mcp.interface_adapter.list_call_history.ListCallHistoryController;
import csc207.mcp.interface_adapter.mcpkit.McpkitState;
import csc207.mcp.interface_adapter.mcpkit.McpkitViewModel;
import csc207.mcp.use_case.list_call_history.HourlyUsage;
import csc207.mcp.use_case.list_call_history.ListCallHistoryDataAccessInterface;
import csc207.mcp.use_case.login.LoginOutputData;
import csc207.mcp.use_case.mcp_data.McpData;
import java.awt.image.BufferedImage;
import java.io.File;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.image.PixelReader;
import javafx.scene.image.WritableImage;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.stage.Stage;
import javax.imageio.ImageIO;

/**
 * Drives the real MCP Gateway page through its binder and factory-assembled use case with an
 * in-memory call history. Pass {@code -Dgateway.snapshot=/path.png} to also save a screenshot.
 */
public final class McpGatewayContentTest {
  private static final String ENDPOINT = "https://gateway.example.test/mcp";
  private static int checks;
  private static McpGatewayContent view;

  private McpGatewayContentTest() {}

  private static void check(boolean value, String description) {
    if (!value) {
      throw new AssertionError(description);
    }
    checks++;
  }

  private static void fx(Runnable action) throws Exception {
    FutureTask<Void> task = new FutureTask<>(action, null);
    Platform.runLater(task);
    task.get(15, TimeUnit.SECONDS);
  }

  /** Looks up a page node; applying CSS first creates the scroll pane skin that holds it. */
  private static javafx.scene.Node node(String id) {
    view.applyCss();
    return view.lookup("#gateway-" + id);
  }

  private static String text(String id) {
    return ((Label) node(id)).getText();
  }

  private static boolean shown(String id) {
    return node(id).isVisible();
  }

  public static void main(String[] args) throws Exception {
    Platform.startup(() -> { });
    Platform.setImplicitExit(false);
    try {
      List<CallRecord> stored = new ArrayList<>();
      List<HourlyUsage> usage = new ArrayList<>();
      AtomicInteger loads = new AtomicInteger();
      List<Instant> sinces = new ArrayList<>();
      AtomicBoolean failNext = new AtomicBoolean();
      CallHistoryViewModel historyModel = new CallHistoryViewModel();
      McpkitViewModel mcpkitModel = new McpkitViewModel();
      Session session = new Session();
      AtomicBoolean loginShown = new AtomicBoolean();
      ListCallHistoryDataAccessInterface dao = new ListCallHistoryDataAccessInterface() {
        @Override
        public List<CallRecord> getRecentCallRecords(String userId, int limit) {
          loads.incrementAndGet();
          if (failNext.getAndSet(false)) {
            throw new IllegalStateException("gateway down");
          }
          return List.copyOf(stored);
        }

        @Override
        public List<HourlyUsage> getHourlyUsage(String userId, Instant since) {
          sinces.add(since);
          return usage.stream().filter(hour -> !hour.hourStart().isBefore(since)).toList();
        }
      };
      Instant now = Instant.parse("2026-12-04T14:30:00Z");
      WiredController<ListCallHistoryController> wired = ListCallHistoryFactory.create(
          dao, historyModel, Platform::runLater, Clock.fixed(now, ZoneOffset.UTC),
          ZoneOffset.UTC);
      BorderPane root = new BorderPane();

      fx(() -> {
        view = new McpGatewayContent();
        new McpGatewayPageBinder(view, session, () -> loginShown.set(true), wired.controller(),
            historyModel, wired.onRequestFailure(), mcpkitModel, ENDPOINT, Runnable::run).bind();
        Stage stage = new Stage();
        stage.setScene(new Scene(root, 1000, 860));
        stage.show();
      });

      // Signed out: prompt only, and no history request.
      fx(() -> {
        check(shown("signed-out") && !shown("signed-in"), "signed-out prompt is shown");
        ((Button) node("login")).fire();
        check(loginShown.get(), "log in button navigates to login");
        root.setCenter(view);
      });
      check(loads.get() == 0, "opening the page signed out does not load history");

      // Endpoint and snippets.
      fx(() -> {
        check(ENDPOINT.equals(((TextField) node("endpoint")).getText()),
            "endpoint field shows the configured endpoint");
        String claude = ((TextArea) node("snippet-claude-code")).getText();
        check(claude.contains(ENDPOINT) && claude.contains("Authorization: Bearer <your-api-key>"),
            "Claude Code snippet includes the endpoint and key placeholder");
        String json = ((TextArea) node("snippet-json")).getText();
        check(json.contains("\"url\": \"" + ENDPOINT + "\""), "JSON snippet includes the endpoint");
      });

      // Log in with an empty history.
      fx(() -> session.login(new LoginOutputData("u1", "alice", "alice@example.test")));
      fx(() -> { });
      fx(() -> {
        check(shown("signed-in") && !shown("signed-out"), "signed-in page is shown");
        check(loads.get() == 1, "logging in loads the history once");
        check(shown("history-empty"), "empty history message is shown");
        check("0".equals(text("usage-count")), "zero calls");
        check(((UsageChart) node("usage-chart")).barCount() == 24, "hourly chart has 24 bars");
        check(((ToggleButton) node("range-hourly")).isSelected(), "hourly range is the default");
        check(!shown("history-message"), "no error after a successful load");
      });

      // MCP kit summary follows the shared MCP kit state.
      fx(() -> mcpkitModel.setState(new McpkitState("ok", true, List.of(
          mcp("m-1", 3), mcp("m-2", 10)))));
      fx(() -> check("13".equals(text("stat-tools")), "tool count sums the MCP kit"));

      // Refresh picks up new calls.
      Instant at = Instant.parse("2026-12-04T14:03:27Z");
      String[] hours = {"2026-12-04T14:00:00Z", "2026-12-04T13:00:00Z", "2026-12-04T09:00:00Z",
          "2026-12-04T02:00:00Z", "2026-12-03T22:00:00Z", "2026-12-03T17:00:00Z",
          "2026-12-02T12:00:00Z", "2026-11-30T08:00:00Z", "2026-11-29T15:00:00Z"};
      int[][] counts = {{4, 3}, {2, 2}, {6, 5}, {1, 1}, {3, 3}, {5, 4}, {12, 10}, {7, 7},
          {9, 8}};
      for (int i = 0; i < hours.length; i++) {
        usage.add(new HourlyUsage(Instant.parse(hours[i]), counts[i][0], counts[i][1],
            counts[i][0] * 900L));
      }
      stored.add(new CallRecord("u1", "mcp_X8nr", "m-1", "DeepWiki", "read_wiki_structure",
          at, 640, CallRecord.Outcome.SUCCESS));
      stored.add(new CallRecord("u1", "mcp_X8nr", "m-2", "Context7", "resolve-library-id",
          at.minusSeconds(30), 1_850, CallRecord.Outcome.SUCCESS));
      stored.add(new CallRecord("u1", "mcp_X8nr", "m-3", "Microsoft Learn",
          "microsoft_docs_search", at.minusSeconds(95), 2_210, CallRecord.Outcome.SUCCESS));
      stored.add(new CallRecord("u1", "mcp_X8nr", "m-4", "GitMCP",
          "match_common_libs_owner_repo_mapping", at.minusSeconds(160), 30_000,
          CallRecord.Outcome.TIMEOUT));
      fx(() -> ((Button) node("refresh")).fire());
      fx(() -> { });
      fx(() -> {
        check(loads.get() == 2, "refresh loads the history again");
        check("21".equals(text("usage-count")), "calls in the last 24 hours are counted");
        check("86%".equals(text("stat-success")), "success rate is 18 of 21");
        check("900 ms".equals(text("stat-latency")), "average latency covers the range");
        check(text("usage-caption").contains("last 24 hours"), "caption names the range");
        check(!shown("history-empty"), "empty message is hidden when there are calls");
        GridPane table = (GridPane) node("call-table");
        check(table.isVisible() && table.getChildren().size() == 6 * 5,
            "table shows a header row and one row per call");
        check(((Button) node("refresh")).getText().equals("Refresh"),
            "refresh button resets after loading");
      });

      // Refreshing with unchanged data still ends loading (the state is equal, so no change event).
      fx(() -> ((Button) node("refresh")).fire());
      fx(() -> { });
      fx(() -> { });
      fx(() -> {
        check(loads.get() == 3, "refresh with unchanged data loads again");
        Button button = (Button) node("refresh");
        check("Refresh".equals(button.getText()) && !button.isDisabled(),
            "refresh button resets even when the data did not change");
      });

      // Re-opening the page reloads; a failure keeps rows and shows an error.
      failNext.set(true);
      fx(() -> {
        root.setCenter(null);
        root.setCenter(view);
      });
      fx(() -> { });
      fx(() -> {
        check(loads.get() == 4, "re-opening the page reloads history");
        check(shown("history-message"), "a failed load shows an error");
        check("21".equals(text("usage-count")), "a failed load keeps the last statistics");
      });
      fx(() -> ((Button) node("refresh")).fire());
      fx(() -> { });
      fx(() -> { });
      fx(() -> {
        check(!shown("history-message"), "a successful retry clears the error");
        check("Refresh".equals(((Button) node("refresh")).getText()),
            "refresh button resets after a retry");
      });

      // Switching to daily reloads with the 7-day range.
      fx(() -> ((ToggleButton) node("range-daily")).fire());
      fx(() -> { });
      fx(() -> {
        check(sinces.get(sinces.size() - 1).equals(Instant.parse("2026-11-28T00:00:00Z")),
            "daily range asks for usage since six days ago");
        check(((UsageChart) node("usage-chart")).barCount() == 7, "daily chart has 7 bars");
        check("49".equals(text("usage-count")), "daily count covers the 7 days");
        check(text("usage-caption").contains("last 7 days"), "caption follows the range");
        int before = loads.get();
        ((ToggleButton) node("range-daily")).fire();
        check(((ToggleButton) node("range-daily")).isSelected() && loads.get() == before,
            "clicking the selected range keeps it selected without reloading");
      });
      fx(() -> { });

      // Refresh keeps the daily range.
      fx(() -> ((Button) node("refresh")).fire());
      fx(() -> { });
      fx(() -> check(((UsageChart) node("usage-chart")).barCount() == 7
          && sinces.get(sinces.size() - 1).equals(Instant.parse("2026-11-28T00:00:00Z")),
          "refresh reloads the range currently shown"));

      // A failed switch moves the toggle back to the range the data still shows.
      failNext.set(true);
      fx(() -> ((ToggleButton) node("range-hourly")).fire());
      fx(() -> { });
      fx(() -> {
        check(shown("history-message"), "a failed range switch shows an error");
        check(((ToggleButton) node("range-daily")).isSelected()
            && ((UsageChart) node("usage-chart")).barCount() == 7,
            "a failed range switch keeps the daily toggle and chart");
        Button button = (Button) node("refresh");
        check("Refresh".equals(button.getText()) && !button.isDisabled(),
            "a failed range switch ends loading");
      });

      // A request the executor rejects still ends loading.
      CallHistoryViewModel rejectedModel = new CallHistoryViewModel();
      WiredController<ListCallHistoryController> rejectedWired = ListCallHistoryFactory.create(
          dao, rejectedModel, Platform::runLater, Clock.fixed(now, ZoneOffset.UTC),
          ZoneOffset.UTC);
      fx(() -> {
        McpGatewayContent rejectedView = new McpGatewayContent();
        new McpGatewayPageBinder(rejectedView, session, () -> { }, rejectedWired.controller(),
            rejectedModel, rejectedWired.onRequestFailure(), mcpkitModel, ENDPOINT,
            task -> {
              throw new java.util.concurrent.RejectedExecutionException("busy");
            }).bind();
      });
      fx(() -> {
        CallHistoryState state = rejectedModel.getState();
        check(!state.loading() && state.hasError(),
            "a rejected request ends loading and shows an error");
      });

      // Answers and failures that arrive after logging out or switching accounts are dropped.
      ListCallHistoryDataAccessInterface perUserDao = new ListCallHistoryDataAccessInterface() {
        @Override
        public List<CallRecord> getRecentCallRecords(String userId, int limit) {
          if ("broken".equals(userId)) {
            throw new IllegalStateException("gateway down");
          }
          return "alice".equals(userId) ? List.copyOf(stored) : List.of();
        }

        @Override
        public List<HourlyUsage> getHourlyUsage(String userId, Instant since) {
          return List.of();
        }
      };
      CallHistoryViewModel switchModel = new CallHistoryViewModel();
      WiredController<ListCallHistoryController> switchWired = ListCallHistoryFactory.create(
          perUserDao, switchModel, Platform::runLater, Clock.fixed(now, ZoneOffset.UTC),
          ZoneOffset.UTC);
      Session switchSession = new Session();
      List<Runnable> queued = new ArrayList<>();
      fx(() -> new McpGatewayPageBinder(new McpGatewayContent(), switchSession, () -> { },
          switchWired.controller(), switchModel, switchWired.onRequestFailure(), mcpkitModel,
          ENDPOINT, queued::add).bind());
      fx(() -> {
        switchSession.login(new LoginOutputData("alice", "alice", "alice@example.test"));
        switchSession.logout();
        switchSession.login(new LoginOutputData("bob", "bob", "bob@example.test"));
      });
      check(queued.size() == 2, "each login starts its own request");
      queued.get(0).run();
      fx(() -> { });
      fx(() -> check(switchModel.getState().isLoadingFor("bob")
          && switchModel.getState().rows().isEmpty(),
          "alice's late answer is not shown to bob"));
      queued.get(1).run();
      fx(() -> { });
      fx(() -> check("bob".equals(switchModel.getState().owner())
          && switchModel.getState().loaded() && switchModel.getState().rows().isEmpty(),
          "bob's own answer is shown"));

      fx(() -> {
        switchSession.logout();
        switchSession.login(new LoginOutputData("broken", "b", "b@example.test"));
        switchSession.logout();
        switchSession.login(new LoginOutputData("bob", "bob", "bob@example.test"));
      });
      check(queued.size() == 4, "the second round starts two more requests");
      queued.get(2).run();
      fx(() -> { });
      fx(() -> check(switchModel.getState().isLoadingFor("bob")
          && !switchModel.getState().hasError(),
          "a late failure from the previous user does not end bob's loading"));
      queued.get(3).run();
      fx(() -> { });
      fx(() -> check(!switchModel.getState().loading() && !switchModel.getState().hasError(),
          "bob's request still finishes normally"));

      String snapshot = System.getProperty("gateway.snapshot");
      if (snapshot != null) {
        fx(() -> saveSnapshot(
            ((javafx.scene.control.ScrollPane) node("signed-in")).getContent(),
            new File(snapshot)));
      }

      // Logging out hides the page and clears history.
      fx(() -> session.logout());
      fx(() -> {
        check(shown("signed-out"), "logging out shows the prompt again");
        check(historyModel.getState().rows().isEmpty(), "logging out clears the history");
      });
      System.out.println("McpGatewayContentTest checks passed: " + checks);
    } finally {
      Platform.exit();
    }
  }

  private static McpData mcp(String id, int toolCount) {
    List<McpData.ToolData> tools = new ArrayList<>();
    for (int i = 0; i < toolCount; i++) {
      tools.add(new McpData.ToolData("t" + i, "tool", "{}", List.of()));
    }
    return new McpData(id, id, "desc", "https://example.test/mcp", tools);
  }

  private static void saveSnapshot(javafx.scene.Node root, File file) {
    try {
      WritableImage image = root.snapshot(null, null);
      PixelReader reader = image.getPixelReader();
      int width = (int) image.getWidth();
      int height = (int) image.getHeight();
      BufferedImage out = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
      for (int y = 0; y < height; y++) {
        for (int x = 0; x < width; x++) {
          out.setRGB(x, y, reader.getArgb(x, y));
        }
      }
      ImageIO.write(out, "png", file);
    } catch (java.io.IOException e) {
      throw new IllegalStateException(e);
    }
  }
}
