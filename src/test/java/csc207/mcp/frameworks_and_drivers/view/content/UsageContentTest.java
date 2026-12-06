package csc207.mcp.frameworks_and_drivers.view.content;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import csc207.mcp.app.ListCallHistoryFactory;
import csc207.mcp.app.WiredController;
import csc207.mcp.app.binding.UsagePageBinder;
import csc207.mcp.entity.CallRecord;
import csc207.mcp.interface_adapter.Session;
import csc207.mcp.interface_adapter.list_call_history.CallHistoryViewModel;
import csc207.mcp.interface_adapter.list_call_history.ListCallHistoryController;
import csc207.mcp.use_case.list_call_history.HourlyUsage;
import csc207.mcp.use_case.list_call_history.ListCallHistoryDataAccessInterface;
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
import javafx.scene.control.ToggleButton;
import javafx.scene.image.PixelReader;
import javafx.scene.image.WritableImage;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.stage.Stage;
import javax.imageio.ImageIO;
import csc207.mcp.frameworks_and_drivers.view.FxToolkit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * Drives the real Usage page through its binder and factory-assembled use case with an in-memory
 * call history. Pass {@code -Dusage.snapshot=/path.png} to also save a screenshot.
 */
class UsageContentTest {
    private static UsageContent view;
    private final List<Stage> stages = new ArrayList<>();


    private static void fx(Runnable action) throws Exception {
        FutureTask<Void> task = new FutureTask<>(action, null);
        Platform.runLater(task);
        task.get(15, TimeUnit.SECONDS);
    }

    /** Looks up a page node; applying CSS first creates the scroll pane skin that holds it. */
    private static javafx.scene.Node node(String id) {
        view.applyCss();
        return view.lookup("#usage-" + id);
    }

    private static String text(String id) {
        return ((Label) node(id)).getText();
    }

    private static boolean shown(String id) {
        return node(id).isVisible();
    }

    @BeforeAll
    static void startToolkit() {
        FxToolkit.start();
    }

    @AfterEach
    void closeStages() {
        List<Stage> open = List.copyOf(stages);
        Platform.runLater(() -> open.forEach(Stage::close));
    }

    /** Lets queued UI updates run: the presenter's result, then the binder's end of request. */
    private static void settle() throws Exception {
        for (int i = 0; i < 3; i++) {
            fx(() -> { });
        }
    }

    private Stage showStage(BorderPane root) {
        Stage stage = new Stage();
        stage.setScene(new Scene(root, 1000, 860));
        stage.show();
        stages.add(stage);
        return stage;
    }

    @Test
    void showsCallHistoryForTheSignedInUser() throws Exception {
        List<CallRecord> stored = new ArrayList<>();
        List<HourlyUsage> usage = new ArrayList<>();
        AtomicInteger loads = new AtomicInteger();
        List<Instant> sinces = new ArrayList<>();
        AtomicBoolean failNext = new AtomicBoolean();
        CallHistoryViewModel historyModel = new CallHistoryViewModel();
        Session session = new Session();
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
            view = new UsageContent();
            new UsagePageBinder(view, session, wired.controller(),
                    historyModel, wired.onRequestFailure(), Runnable::run).bind();
            showStage(root);
            root.setCenter(view);
        });
        assertTrue(loads.get() == 0, "nothing is loaded while nobody is signed in");


        // Log in with an empty history; the navigator then opens the page again.
        fx(() -> {
            session.login("u1", "alice", "alice@example.test");
            assertTrue(loads.get() == 0, "logging in alone loads nothing");
            root.setCenter(null);
            root.setCenter(view);
        });
        settle();
        fx(() -> {
            assertTrue(loads.get() == 1, "opening the page after logging in loads the history once");
            assertTrue(shown("history-empty"), "empty history message is shown");
            assertTrue("0".equals(text("count")), "zero calls");
            assertTrue(((UsageChart) node("chart")).barCount() == 24, "hourly chart has 24 bars");
            assertTrue(((ToggleButton) node("range-hourly")).isSelected(), "hourly range is the default");
            assertTrue(!shown("history-message"), "no error after a successful load");
        });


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
        settle();
        fx(() -> {
            assertTrue(loads.get() == 2, "refresh loads the history again");
            assertTrue("21".equals(text("count")), "calls in the last 24 hours are counted");
            assertTrue("86%".equals(text("stat-success")), "success rate is 18 of 21");
            assertTrue("900 ms".equals(text("stat-latency")), "average latency covers the range");
            assertTrue(text("caption").contains("last 24 hours"), "caption names the range");
            assertTrue(!shown("history-empty"), "empty message is hidden when there are calls");
            GridPane table = (GridPane) node("call-table");
            assertTrue(table.isVisible() && table.getChildren().size() == 6 * 5,
                    "table shows a header row and one row per call");
            assertTrue(((Button) node("refresh")).getText().equals("Refresh"),
                    "refresh button resets after loading");
        });

        // Refreshing with unchanged data still re-enables the controls.
        fx(() -> ((Button) node("refresh")).fire());
        settle();
        fx(() -> {
            assertTrue(loads.get() == 3, "refresh with unchanged data loads again");
            Button button = (Button) node("refresh");
            assertTrue("Refresh".equals(button.getText()) && !button.isDisabled(),
                    "refresh button resets even when the data did not change");
        });

        // Re-opening the page reloads; a failure keeps rows and shows an error.
        failNext.set(true);
        fx(() -> {
            root.setCenter(null);
            root.setCenter(view);
        });
        settle();
        fx(() -> {
            assertTrue(loads.get() == 4, "re-opening the page reloads history");
            assertTrue(shown("history-message"), "a failed load shows an error");
            assertTrue("21".equals(text("count")), "a failed load keeps the last statistics");
        });
        fx(() -> ((Button) node("refresh")).fire());
        settle();
        fx(() -> {
            assertTrue(!shown("history-message"), "a successful retry clears the error");
            assertTrue("Refresh".equals(((Button) node("refresh")).getText()),
                    "refresh button resets after a retry");
        });

        // Switching to daily shows the 7 days from the same load, without a request.
        int[] loadsBeforeSwitch = new int[1];
        fx(() -> {
            loadsBeforeSwitch[0] = loads.get();
            ((ToggleButton) node("range-daily")).fire();
        });
        settle();
        fx(() -> {
            assertEquals(loadsBeforeSwitch[0], loads.get(), "switching the range loads nothing");
            assertTrue(sinces.stream().allMatch(Instant.parse("2026-11-28T00:00:00Z")::equals),
                    "every load asks for usage since six days ago, which covers both ranges");
            assertTrue(((UsageChart) node("chart")).barCount() == 7, "daily chart has 7 bars");
            assertTrue("49".equals(text("count")), "daily count covers the 7 days");
            assertTrue(text("caption").contains("last 7 days"), "caption follows the range");
            ((ToggleButton) node("range-daily")).fire();
            assertTrue(((ToggleButton) node("range-daily")).isSelected(),
                    "clicking the selected range keeps it selected");
        });

        // Refresh keeps the daily range.
        fx(() -> ((Button) node("refresh")).fire());
        settle();
        fx(() -> {
            assertEquals(loadsBeforeSwitch[0] + 1, loads.get(), "refresh loads again");
            assertTrue(((ToggleButton) node("range-daily")).isSelected()
                    && ((UsageChart) node("chart")).barCount() == 7,
                    "refresh keeps the range the user picked");
        });

        // Switching back shows the 24-hour figures again.
        fx(() -> ((ToggleButton) node("range-hourly")).fire());
        fx(() -> {
            assertTrue(((UsageChart) node("chart")).barCount() == 24, "hourly chart has 24 bars");
            assertTrue("21".equals(text("count")), "hourly count is shown again");
            assertTrue(text("caption").contains("last 24 hours"), "caption follows the range");
        });

        // A failed refresh keeps both ranges, so switching still works.
        failNext.set(true);
        fx(() -> ((Button) node("refresh")).fire());
        settle();
        fx(() -> {
            assertTrue(shown("history-message"), "a failed refresh shows an error");
            assertTrue("21".equals(text("count")), "a failed refresh keeps the hourly figures");
            ((ToggleButton) node("range-daily")).fire();
            assertTrue("49".equals(text("count")), "a failed refresh keeps the daily figures");
            Button button = (Button) node("refresh");
            assertTrue("Refresh".equals(button.getText()) && !button.isDisabled(),
                    "a failed refresh re-enables the button");
        });

        // A request the executor rejects still shows an error and re-enables the controls.
        CallHistoryViewModel rejectedModel = new CallHistoryViewModel();
        WiredController<ListCallHistoryController> rejectedWired = ListCallHistoryFactory.create(
                dao, rejectedModel, Platform::runLater, Clock.fixed(now, ZoneOffset.UTC),
                ZoneOffset.UTC);
        UsageContent[] rejectedView = new UsageContent[1];
        fx(() -> {
            rejectedView[0] = new UsageContent();
            new UsagePageBinder(rejectedView[0], session, rejectedWired.controller(),
                    rejectedModel, rejectedWired.onRequestFailure(),
                    task -> {
                        throw new java.util.concurrent.RejectedExecutionException("busy");
                    }).bind();
            showStage(new BorderPane(rejectedView[0]));
        });
        settle();
        fx(() -> {
            assertTrue(rejectedModel.getState().hasError(), "a rejected request shows an error");
            rejectedView[0].applyCss();
            assertTrue(!rejectedView[0].lookup("#usage-refresh").isDisabled(),
                    "a rejected request re-enables the controls");
        });

        String snapshot = System.getProperty("usage.snapshot");
        if (snapshot != null) {
            fx(() -> saveSnapshot(node("page"), new File(snapshot)));
        }
    }

    @Test
    void refreshStaysDisabledWhileARequestIsRunning() throws Exception {
        CallHistoryViewModel model = new CallHistoryViewModel();
        ListCallHistoryDataAccessInterface dao = new ListCallHistoryDataAccessInterface() {
            @Override
            public List<CallRecord> getRecentCallRecords(String userId, int limit) {
                return List.of();
            }

            @Override
            public List<HourlyUsage> getHourlyUsage(String userId, Instant since) {
                return List.of();
            }
        };
        WiredController<ListCallHistoryController> wired = ListCallHistoryFactory.create(dao, model,
                Platform::runLater, Clock.fixed(Instant.parse("2026-12-04T14:30:00Z"), ZoneOffset.UTC),
                ZoneOffset.UTC);
        Session session = new Session();
        List<Runnable> queued = new ArrayList<>();
        BorderPane root = new BorderPane();
        fx(() -> {
            view = new UsageContent();
            new UsagePageBinder(view, session, wired.controller(), model,
                    wired.onRequestFailure(), queued::add).bind();
            showStage(root);
            session.login("u1", "alice", "alice@example.test");
            root.setCenter(view);
        });
        fx(() -> {
            assertEquals(1, queued.size(), "opening the page starts one request");
            Button refresh = (Button) node("refresh");
            assertTrue(refresh.isDisabled() && "Refreshing…".equals(refresh.getText()),
                    "refresh is disabled while the request runs");
            assertTrue(!node("range-hourly").isDisabled() && !node("range-daily").isDisabled(),
                    "the range toggle stays usable, since switching loads nothing");
            ((ToggleButton) node("range-daily")).fire();
            root.setCenter(null);
            root.setCenter(view);
        });
        assertEquals(1, queued.size(), "re-opening the page during a request starts no second one");

        queued.get(0).run();
        settle();
        fx(() -> {
            Button refresh = (Button) node("refresh");
            assertTrue(!refresh.isDisabled() && "Refresh".equals(refresh.getText()),
                    "refresh is enabled again after the answer arrives");
            assertTrue(((UsageChart) node("chart")).barCount() == 7,
                    "the answer is drawn in the range picked while it was loading");
            assertEquals("0", text("count"), "the answer is shown");
        });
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
