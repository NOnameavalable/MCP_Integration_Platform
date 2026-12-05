package csc207.mcp.frameworks_and_drivers.view.status;

import csc207.mcp.app.AddToMcpkitFactory;
import csc207.mcp.app.ListMcpkitFactory;
import csc207.mcp.app.LoadMcpsFactory;
import csc207.mcp.app.RemoveFromMcpkitFactory;
import csc207.mcp.app.SearchMarketFactory;
import csc207.mcp.app.binding.HomePageBinder;
import csc207.mcp.app.binding.McpkitPageBinder;
import csc207.mcp.entity.McpServer;
import csc207.mcp.frameworks_and_drivers.view.content.HomeContent;
import csc207.mcp.frameworks_and_drivers.view.content.McpkitContent;
import csc207.mcp.interface_adapter.MarketViewModel;
import csc207.mcp.interface_adapter.Session;
import csc207.mcp.interface_adapter.mcpkit.McpkitViewModel;
import csc207.mcp.interface_adapter.notice.NoticeViewModel;
import csc207.mcp.interface_adapter.search_market.SearchMarketViewModel;
import csc207.mcp.use_case.add_to_mcpkit.AddToMcpkitDataAccessInterface;
import csc207.mcp.use_case.list_mcpkit.ListMcpkitDataAccessInterface;
import csc207.mcp.use_case.load_mcps.LoadMcpsDataAccessInterface;
import csc207.mcp.use_case.remove_from_mcpkit.RemoveFromMcpkitDataAccessInterface;
import csc207.mcp.use_case.remove_from_mcpkit.RemoveResult;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;
import java.util.function.Consumer;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

/**
 * Shared window for the page-state previews: the Home marketplace and the MCP kit side by side,
 * wired through the real factories, presenters and binders, with a fake signed-in session and
 * fake DAOs chosen by the calling preview.
 *
 * <p>Requests run on virtual threads like the real app, so a DAO that blocks or sleeps shows the
 * loading state for as long as it waits.
 */
public final class StatusPreviewApp extends Application {
    private static final double WIDTH = 1500;
    private static final double HEIGHT = 760;

    private static String scenarioName;
    private static LoadMcpsDataAccessInterface marketDao;
    private static ListMcpkitDataAccessInterface mcpkitDao;

    /**
     * Opens the preview window with the given fake DAOs.
     *
     * @param name scenario name shown in the window title
     * @param market fake marketplace DAO used by the Home page
     * @param mcpkit fake MCP kit DAO used by the MCP kit page
     * @param args command-line arguments passed to JavaFX
     */
    static void launch(String name, LoadMcpsDataAccessInterface market,
            ListMcpkitDataAccessInterface mcpkit, String[] args) {
        scenarioName = Objects.requireNonNull(name);
        marketDao = Objects.requireNonNull(market);
        mcpkitDao = Objects.requireNonNull(mcpkit);
        System.setProperty("javafx.enablePreview", "true");
        Application.launch(StatusPreviewApp.class, args);
    }

    /**
     * Pauses the calling request thread, so the loading state stays on screen for a moment.
     *
     * @param millis how long to wait
     */
    static void pause(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
        }
    }

    @Override
    public void start(Stage stage) {
        Consumer<Runnable> fx = Platform::runLater;
        Executor requests = Executors.newVirtualThreadPerTaskExecutor();

        Session session = new Session();
        session.login("preview-user", "preview", "preview@example.test");
        McpkitViewModel mcpkitModel = new McpkitViewModel();
        NoticeViewModel notices = new NoticeViewModel(fx);

        HomeContent home = new HomeContent();
        MarketViewModel marketModel = new MarketViewModel();
        var loadMcps = LoadMcpsFactory.create(marketDao, marketModel, fx);
        SearchMarketViewModel searchModel = new SearchMarketViewModel();
        var search = SearchMarketFactory.create(searchModel, fx);
        var addToMcpkit = AddToMcpkitFactory.create(
                unusedAddDao(), notices, mcpkitModel, session, fx);
        new HomePageBinder(home, marketModel, loadMcps.controller(), loadMcps.onRequestFailure(),
                searchModel, search, mcpkitModel, addToMcpkit.controller(),
                addToMcpkit.onRequestFailure(), session, () -> { }, () -> { }, requests).bind();

        McpkitContent mcpkit = new McpkitContent();
        var listMcpkit = ListMcpkitFactory.create(mcpkitDao, mcpkitModel, fx);
        var remove = RemoveFromMcpkitFactory.create(unusedRemoveDao(), notices, mcpkitModel, fx);
        new McpkitPageBinder(mcpkit, mcpkitModel, listMcpkit.controller(),
                listMcpkit.onRequestFailure(), remove.controller(), remove.onRequestFailure(),
                session, () -> { }, () -> { }, requests).bind();

        HBox pages = new HBox(12, column("Market (Home)", home), column("MCP kit", mcpkit));
        pages.setPadding(new Insets(12));
        pages.setStyle("-fx-background-color: #ECEFF3;");

        stage.setTitle("Page state preview: " + scenarioName);
        stage.setScene(new Scene(pages, WIDTH, HEIGHT));
        stage.show();
    }

    private static VBox column(String caption, Node page) {
        Label label = new Label(caption);
        label.setStyle("-fx-text-fill: #8A93A2; -fx-font-size: 12px;");
        VBox.setVgrow(page, Priority.ALWAYS);
        VBox column = new VBox(6, label, page);
        HBox.setHgrow(column, Priority.ALWAYS);
        column.setMinWidth(0);
        column.setPrefWidth(WIDTH / 2);
        return column;
    }

    /** The previews never add servers; this keeps the Home binder's add wiring satisfied. */
    private static AddToMcpkitDataAccessInterface unusedAddDao() {
        return new AddToMcpkitDataAccessInterface() {
            @Override
            public boolean exists(String userId, String serverId) {
                return false;
            }

            @Override
            public List<McpServer> save(String userId, String serverId) {
                return List.of();
            }
        };
    }

    /** The previews have no cards to remove; this keeps the MCP kit binder's wiring satisfied. */
    private static RemoveFromMcpkitDataAccessInterface unusedRemoveDao() {
        return (userId, mcpId) -> new RemoveResult(false, List.of());
    }
}
