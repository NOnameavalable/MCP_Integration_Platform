package csc207.mcp.frameworks_and_drivers.view.status;

import csc207.mcp.app.AddToMcpkitFactory;
import csc207.mcp.app.CreateApiKeyFactory;
import csc207.mcp.app.ListCallHistoryFactory;
import csc207.mcp.app.ListMcpkitFactory;
import csc207.mcp.app.LoadMcpsFactory;
import csc207.mcp.app.LoginFactory;
import csc207.mcp.app.RemoveFromMcpkitFactory;
import csc207.mcp.app.RevokeApiKeyFactory;
import csc207.mcp.app.SearchMarketFactory;
import csc207.mcp.app.SignupFactory;
import csc207.mcp.app.binding.AccountPageBinder;
import csc207.mcp.app.binding.ApiKeyBinder;
import csc207.mcp.app.binding.HomePageBinder;
import csc207.mcp.app.binding.LoginPageBinder;
import csc207.mcp.app.binding.McpGatewayPageBinder;
import csc207.mcp.app.binding.McpkitPageBinder;
import csc207.mcp.app.binding.NoticeBinder;
import csc207.mcp.app.binding.SignupPageBinder;
import csc207.mcp.app.binding.UsagePageBinder;
import csc207.mcp.entity.ApiKey;
import csc207.mcp.entity.CallRecord;
import csc207.mcp.entity.McpServer;
import csc207.mcp.frameworks_and_drivers.view.content.AccountContent;
import csc207.mcp.frameworks_and_drivers.view.content.ContentView;
import csc207.mcp.frameworks_and_drivers.view.content.HomeContent;
import csc207.mcp.frameworks_and_drivers.view.content.LoginContent;
import csc207.mcp.frameworks_and_drivers.view.content.McpGatewayContent;
import csc207.mcp.frameworks_and_drivers.view.content.McpkitContent;
import csc207.mcp.frameworks_and_drivers.view.content.SignupContent;
import csc207.mcp.frameworks_and_drivers.view.content.UsageContent;
import csc207.mcp.frameworks_and_drivers.view.mcpcard.ExpandedMcpCardOverlay;
import csc207.mcp.frameworks_and_drivers.view.navigation.ExpandableSidebar;
import csc207.mcp.frameworks_and_drivers.view.navigation.FixedSidebar;
import csc207.mcp.frameworks_and_drivers.view.navigation.Header;
import csc207.mcp.frameworks_and_drivers.view.navigation.PlatformHeader;
import csc207.mcp.frameworks_and_drivers.view.navigation.Sidebar;
import csc207.mcp.frameworks_and_drivers.view.navigation.ToggleableSidebar;
import csc207.mcp.frameworks_and_drivers.view.toast.ToastStack;
import csc207.mcp.interface_adapter.MarketViewModel;
import csc207.mcp.interface_adapter.Session;
import csc207.mcp.interface_adapter.create_api_key.CreateApiKeyViewModel;
import csc207.mcp.interface_adapter.list_call_history.CallHistoryViewModel;
import csc207.mcp.interface_adapter.login.LoginViewModel;
import csc207.mcp.interface_adapter.mcpkit.McpkitViewModel;
import csc207.mcp.interface_adapter.notice.NoticeViewModel;
import csc207.mcp.interface_adapter.revoke_api_key.RevokeApiKeyViewModel;
import csc207.mcp.interface_adapter.search_market.SearchMarketViewModel;
import csc207.mcp.interface_adapter.signup.SignupViewModel;
import csc207.mcp.use_case.add_to_mcpkit.AddToMcpkitDataAccessInterface;
import csc207.mcp.use_case.list_call_history.HourlyUsage;
import csc207.mcp.use_case.list_call_history.ListCallHistoryDataAccessInterface;
import csc207.mcp.use_case.list_mcpkit.ListMcpkitDataAccessInterface;
import csc207.mcp.use_case.load_mcps.LoadMcpsDataAccessInterface;
import csc207.mcp.use_case.remove_from_mcpkit.RemoveFromMcpkitDataAccessInterface;
import csc207.mcp.use_case.remove_from_mcpkit.RemoveResult;
import csc207.mcp.use_case.revoke_api_key.RevokeApiKeyDataAccessInterface;
import java.io.IOException;
import java.io.InputStream;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.css.PseudoClass;
import javafx.scene.Scene;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.text.Font;
import javafx.stage.Stage;

/**
 * The whole desktop app, wired like {@code Main}, but with fake DAOs instead of the gateway
 * database and a user who is already signed in.
 *
 * <p>Each page-state preview chooses the marketplace and MCP kit DAOs, which decide whether the
 * Home and MCP kit pages end up loading, empty, or failed. Every other DAO is an inert fake, so no
 * page ever reaches a server. Requests run on background threads like the real app, so a DAO that
 * blocks or sleeps keeps its page on the loading state for as long as it waits.
 */
public final class StatusPreviewApp extends Application {
    private static final String PREVIEW_ENDPOINT = "http://localhost:8080/mcp";

    private static String scenarioName;
    private static LoadMcpsDataAccessInterface marketDao;
    private static ListMcpkitDataAccessInterface mcpkitDao;

    private final ExecutorService requests = Executors.newVirtualThreadPerTaskExecutor();

    /**
     * Opens the app with the given fake marketplace and MCP kit DAOs.
     *
     * @param name scenario name shown in the window title
     * @param market fake marketplace DAO behind the Home page
     * @param mcpkit fake MCP kit DAO behind the MCP kit page
     * @param args command-line arguments passed to JavaFX
     */
    static void launch(String name, LoadMcpsDataAccessInterface market,
            ListMcpkitDataAccessInterface mcpkit, String[] args) {
        scenarioName = Objects.requireNonNull(name);
        marketDao = Objects.requireNonNull(market);
        mcpkitDao = Objects.requireNonNull(mcpkit);
        // Required by JavaFX 25 for HeaderBar and StageStyle.EXTENDED.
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
    public void start(Stage stage) throws IOException {
        loadFonts();
        Consumer<Runnable> fx = Platform::runLater;
        BorderPane root = new BorderPane();

        // ===== Fake signed-in session & shared state =====
        Session session = new Session();
        session.login("preview-user", "preview", "preview@example.test");
        MarketViewModel marketViewModel = new MarketViewModel();
        McpkitViewModel mcpkitViewModel = new McpkitViewModel();
        NoticeViewModel notices = new NoticeViewModel(fx);

        // -- Auth (Login & Signup): no user can log in, and sign-up saves nowhere --
        LoginContent login = new LoginContent();
        SignupContent signup = new SignupContent();
        Runnable showLogin = () -> root.setCenter(login);
        LoginViewModel loginModel = new LoginViewModel();
        var loginWired = LoginFactory.create(identifier -> null, loginModel, notices, fx);
        SignupViewModel signupModel = new SignupViewModel();
        var signupWired = SignupFactory.create(user -> { }, signupModel, notices, fx);
        new SignupPageBinder(signup, signupWired.controller(), signupModel,
                signupWired.onRequestFailure(), showLogin, requests).bind();
        new LoginPageBinder(login, loginWired.controller(), loginModel,
                loginWired.onRequestFailure(), session, () -> root.setCenter(signup)).bind();

        // -- Home & Marketplace: the scenario's marketplace DAO --
        ExpandedMcpCardOverlay expandedCardOverlay = new ExpandedMcpCardOverlay();
        HomeContent home = new HomeContent(expandedCardOverlay);
        var loadMcpsWired = LoadMcpsFactory.create(marketDao, marketViewModel, fx);
        var addToMcpkitWired = AddToMcpkitFactory.create(
                noAddDao(), notices, mcpkitViewModel, session, fx);
        SearchMarketViewModel searchMarketModel = new SearchMarketViewModel();
        var searchMarketController = SearchMarketFactory.create(searchMarketModel, fx);
        new HomePageBinder(home, marketViewModel, loadMcpsWired.controller(),
                loadMcpsWired.onRequestFailure(), searchMarketModel, searchMarketController,
                mcpkitViewModel, addToMcpkitWired.controller(),
                addToMcpkitWired.onRequestFailure(), session, showLogin,
                () -> root.setCenter(signup), requests).bind();

        // -- Account --
        AccountContent account = new AccountContent();
        new AccountPageBinder(account, session, showLogin).bind();

        // -- MCP kit: the scenario's MCP kit DAO --
        McpkitContent mcpkit = new McpkitContent();
        var listMcpkitWired = ListMcpkitFactory.create(mcpkitDao, mcpkitViewModel, fx);
        var removeWired = RemoveFromMcpkitFactory.create(
                noRemoveDao(), notices, mcpkitViewModel, fx);
        new McpkitPageBinder(mcpkit, mcpkitViewModel, listMcpkitWired.controller(),
                listMcpkitWired.onRequestFailure(), removeWired.controller(),
                removeWired.onRequestFailure(), session, showLogin,
                () -> root.setCenter(home), requests).bind();

        // -- MCP Gateway & API keys: keys are created and revoked nowhere --
        McpGatewayContent gateway = new McpGatewayContent();
        new McpGatewayPageBinder(gateway, session, showLogin, mcpkitViewModel,
                PREVIEW_ENDPOINT).bind();
        CreateApiKeyViewModel createKeyModel = new CreateApiKeyViewModel();
        RevokeApiKeyViewModel revokeKeyModel = new RevokeApiKeyViewModel();
        var createKeyWired = CreateApiKeyFactory.create(apiKey -> { }, createKeyModel, notices, fx);
        var revokeKeyWired = RevokeApiKeyFactory.create(
                noRevokeDao(), revokeKeyModel, notices, fx);
        new ApiKeyBinder(gateway.getApiKeyCard(), session, showLogin,
                createKeyWired.controller(), revokeKeyWired.controller(), createKeyModel,
                revokeKeyModel, createKeyWired.onRequestFailure(),
                revokeKeyWired.onRequestFailure()).bind();

        // -- Usage: no calls recorded --
        UsageContent usage = new UsageContent();
        CallHistoryViewModel callHistoryModel = new CallHistoryViewModel();
        var callHistoryWired = ListCallHistoryFactory.create(noCallHistoryDao(),
                callHistoryModel, fx, Clock.systemDefaultZone(), ZoneId.systemDefault());
        new UsagePageBinder(usage, session, showLogin, callHistoryWired.controller(),
                callHistoryModel, callHistoryWired.onRequestFailure()).bind();

        session.addAuthStateListener(loggedIn -> {
            if (loggedIn && root.getCenter() == login) {
                root.setCenter(home);
            }
        });

        // ===== App shell, same as Main =====
        Header header = new PlatformHeader();
        ToggleableSidebar expandable = new ExpandableSidebar(root.widthProperty(),
                () -> root.setCenter(account), () -> root.setCenter(mcpkit),
                () -> root.setCenter(gateway), () -> root.setCenter(usage));
        Sidebar fixed = new FixedSidebar(expandable::toggle, () -> root.setCenter(home));
        root.getStyleClass().add("root-pane");
        root.setTop(header);
        root.setLeft(new HBox(fixed, expandable));
        root.setCenter(home);

        PseudoClass sidebarVisible = PseudoClass.getPseudoClass("sidebar-visible");
        List<ContentView> pages = List.of(home, login, signup, account, mcpkit, gateway, usage);
        for (ContentView page : pages) {
            page.pseudoClassStateChanged(sidebarVisible, expandable.isVisible());
        }
        expandable.visibleProperty().addListener((observable, wasVisible, isVisible) -> {
            for (ContentView page : pages) {
                page.pseudoClassStateChanged(sidebarVisible, isVisible);
            }
        });

        ToastStack toasts = new ToastStack();
        new NoticeBinder(notices, toasts).bind();

        StackPane sceneRoot = new StackPane(root, expandedCardOverlay, toasts);
        Scene scene = new Scene(sceneRoot, 1000, 700);
        scene.getStylesheets().add(Objects.requireNonNull(
                StatusPreviewApp.class.getResource("/styles/background.css"),
                "Missing /styles/background.css").toExternalForm());
        expandedCardOverlay.attach(scene, stage);

        stage.setTitle("Page state preview: " + scenarioName);
        stage.setScene(scene);
        header.configureWindow(stage);
        stage.show();
    }

    @Override
    public void stop() {
        requests.shutdownNow();
    }

    private static void loadFonts() throws IOException {
        try (InputStream font = StatusPreviewApp.class.getResourceAsStream(
                "/fonts/audiowide/Audiowide-Regular.ttf")) {
            if (font == null || Font.loadFont(font, -1) == null) {
                throw new IOException("Could not load the bundled Audiowide font");
            }
        }
    }

    private static AddToMcpkitDataAccessInterface noAddDao() {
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

    private static RemoveFromMcpkitDataAccessInterface noRemoveDao() {
        return (userId, mcpId) -> new RemoveResult(false, List.of());
    }

    private static RevokeApiKeyDataAccessInterface noRevokeDao() {
        return new RevokeApiKeyDataAccessInterface() {
            @Override
            public Optional<ApiKey> findById(String keyId) {
                return Optional.empty();
            }

            @Override
            public void revoke(String keyId, String ownerUserId) {
                // Nothing to revoke in the preview.
            }
        };
    }

    private static ListCallHistoryDataAccessInterface noCallHistoryDao() {
        return new ListCallHistoryDataAccessInterface() {
            @Override
            public List<CallRecord> getRecentCallRecords(String userId, int limit) {
                return List.of();
            }

            @Override
            public List<HourlyUsage> getHourlyUsage(String userId, Instant since) {
                return List.of();
            }
        };
    }
}
