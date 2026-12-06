package csc207.mcp.frameworks_and_drivers.view;

import csc207.mcp.app.AddToMcpkitFactory;
import csc207.mcp.app.CreateApiKeyFactory;
import csc207.mcp.app.ListCallHistoryFactory;
import csc207.mcp.app.ListMcpkitFactory;
import csc207.mcp.app.LoadMcpsFactory;
import csc207.mcp.app.LoginFactory;
import csc207.mcp.app.RemoteDbClientSupplier;
import csc207.mcp.app.RemoveFromMcpkitFactory;
import csc207.mcp.app.RevokeApiKeyFactory;
import csc207.mcp.app.SearchMarketFactory;
import csc207.mcp.app.SignupFactory;
import csc207.mcp.app.binding.AccountButtonBinder;
import csc207.mcp.app.binding.ApiKeyBinder;
import csc207.mcp.app.binding.HomePageBinder;
import csc207.mcp.app.binding.LoginPageBinder;
import csc207.mcp.app.binding.McpGatewayPageBinder;
import csc207.mcp.app.binding.UsagePageBinder;
import csc207.mcp.app.binding.PageBinder;
import csc207.mcp.app.binding.PageNavigator;
import csc207.mcp.app.binding.SignupPageBinder;
import csc207.mcp.app.binding.McpkitPageBinder;
import csc207.mcp.app.binding.NoticeBinder;
import csc207.mcp.frameworks_and_drivers.view.content.ContentView;
import csc207.mcp.frameworks_and_drivers.view.content.HomeContent;
import csc207.mcp.frameworks_and_drivers.view.content.LoginContent;
import csc207.mcp.frameworks_and_drivers.view.content.McpGatewayContent;
import csc207.mcp.frameworks_and_drivers.view.content.UsageContent;
import csc207.mcp.frameworks_and_drivers.view.content.SignupContent;
import csc207.mcp.frameworks_and_drivers.view.content.McpkitContent;
import csc207.mcp.frameworks_and_drivers.view.mcpcard.ExpandedMcpCardOverlay;
import csc207.mcp.frameworks_and_drivers.view.navigation.ExpandableSidebar;
import csc207.mcp.frameworks_and_drivers.view.navigation.FixedSidebar;
import csc207.mcp.frameworks_and_drivers.view.navigation.Header;
import csc207.mcp.frameworks_and_drivers.view.navigation.PlatformHeader;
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
import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import javafx.application.Application;
import javafx.css.PseudoClass;
import javafx.scene.Scene;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.text.Font;
import javafx.stage.Stage;

/**
 * JavaFX application entry point that composes the desktop pages, navigation chrome, shared state,
 * and background workers.
 */
public class Main extends Application {
    // ===== 1. Shared State & Infrastructure =====
    private final Session session = new Session();
    private final ExecutorService virtualRequests = Executors.newSingleThreadExecutor(
            Thread.ofVirtual().name("desktop-requests").factory());
    private final ExecutorService mcpkitMutations = Executors.newSingleThreadExecutor(
            Thread.ofVirtual().name("mcpkit-mutations").factory());
    private final ExecutorService loadMcpkitWorker = Executors.newSingleThreadExecutor(
            Thread.ofPlatform().daemon().name("load-mcpkit-worker").factory());
    private final ExecutorService loadMcpsWorker = Executors.newSingleThreadExecutor(
            Thread.ofPlatform().daemon().name("load-mcps-worker").factory());
    private final MarketViewModel marketViewModel = new MarketViewModel();
    private final McpkitViewModel mcpkitViewModel = new McpkitViewModel();
    /** Shared by the presenters; its notices are shown as toasts. */
    private final NoticeViewModel notices = new NoticeViewModel();

    /**
     * Initializes bundled fonts, wires all content pages and use-case factories, configures the
     * application shell, and displays the primary window.
     *
     * @param stage the primary JavaFX stage provided by the runtime
     * @throws IOException if required bundled resources such as fonts cannot be loaded
     */
    @Override
    public void start(Stage stage) throws IOException {
        loadFonts();
        BorderPane root = new BorderPane();

        // ===== 2. Pages & Use Case Wiring =====
        // -- Navigation --
        // Every page change goes through the navigator, which shows the login page in place of
        // the pages that need a signed-in user.
        LoginContent login = new LoginContent();
        SignupContent signup = new SignupContent();
        ExpandedMcpCardOverlay expandedCardOverlay = new ExpandedMcpCardOverlay();
        HomeContent home = new HomeContent(expandedCardOverlay);
        PageNavigator navigator = new PageNavigator(root.centerProperty(), session, home, login,
                signup);
        navigator.bind();
        Runnable showLogin = navigator::showLogin;

        // -- Auth (Login & Signup) --
        LoginViewModel loginModel = new LoginViewModel();
        var loginWired = LoginFactory.create(loginModel, notices);
        SignupViewModel signupModel = new SignupViewModel();
        var signupWired = SignupFactory.create(signupModel, notices);
        PageBinder signupBinder = new SignupPageBinder(signup, signupWired.controller(),
                signupModel, signupWired.onRequestFailure(), showLogin, virtualRequests);
        signupBinder.bind();
        PageBinder loginBinder = new LoginPageBinder(login, loginWired.controller(), loginModel,
                loginWired.onRequestFailure(), session, navigator::showSignup, virtualRequests);
        loginBinder.bind();

        // -- Home & Marketplace --
        var loadMcpsWired = LoadMcpsFactory.create(marketViewModel);
        var listMcpkitRequests = ListMcpkitFactory.remoteRequests(mcpkitViewModel);
        var addToMcpkitRequests = AddToMcpkitFactory.remoteRequests(notices, mcpkitViewModel);
        SearchMarketViewModel searchMarketModel = new SearchMarketViewModel();
        var searchMarketController = SearchMarketFactory.create(searchMarketModel);
        PageBinder homeBinder = new HomePageBinder(home, marketViewModel,
                loadMcpsWired.controller(), loadMcpsWired.onRequestFailure(), searchMarketModel,
                searchMarketController, mcpkitViewModel, addToMcpkitRequests, session,
                showLogin, navigator::showSignup, loadMcpsWorker, mcpkitMutations);
        homeBinder.bind();

        // -- MCP kit (Mcpkit) --
        McpkitContent mcpkit = new McpkitContent();
        var removeFromMcpkitRequests = RemoveFromMcpkitFactory.remoteRequests(notices, mcpkitViewModel);
        PageBinder mcpkitBinder = new McpkitPageBinder(mcpkit, mcpkitViewModel,
                listMcpkitRequests, removeFromMcpkitRequests, session,
                () -> navigator.show(home), loadMcpkitWorker, mcpkitMutations);
        mcpkitBinder.bind();

        // -- MCP Gateway --
        McpGatewayContent gateway = new McpGatewayContent();
        PageBinder gatewayBinder = new McpGatewayPageBinder(gateway, mcpkitViewModel,
                RemoteDbClientSupplier.mcpEndpoint());
        gatewayBinder.bind();

        // -- API Keys (a card on the MCP Gateway page) --
        CreateApiKeyViewModel createKeyModel = new CreateApiKeyViewModel();
        RevokeApiKeyViewModel revokeKeyModel = new RevokeApiKeyViewModel();
        var createKeyWired = CreateApiKeyFactory.create(createKeyModel, notices);
        var revokeKeyWired = RevokeApiKeyFactory.create(revokeKeyModel, notices);
        PageBinder apiKeyBinder = new ApiKeyBinder(gateway.getApiKeyCard(), session, showLogin,
                createKeyWired.controller(), revokeKeyWired.controller(), createKeyModel,
                revokeKeyModel, createKeyWired.onRequestFailure(), revokeKeyWired.onRequestFailure(),
                virtualRequests);
        apiKeyBinder.bind();

        // -- Usage (Call History) --
        UsageContent usage = new UsageContent();
        CallHistoryViewModel callHistoryModel = new CallHistoryViewModel();
        var callHistoryWired = ListCallHistoryFactory.create(callHistoryModel);
        PageBinder usageBinder = new UsagePageBinder(usage, session,
                callHistoryWired.controller(), callHistoryModel,
                callHistoryWired.onRequestFailure(), virtualRequests);
        usageBinder.bind();

        // ===== 3. Pages That Need a Signed-In User =====
        navigator.requireLogin(mcpkit, gateway, usage);

        // ===== 4. App Shell, Theme & Window =====
        // -- Header & Sidebars --
        Header header = new PlatformHeader();
        ToggleableSidebar expandable = new ExpandableSidebar(root.widthProperty(),
                () -> navigator.show(mcpkit), () -> navigator.show(gateway),
                () -> navigator.show(usage));
        FixedSidebar fixed = new FixedSidebar(expandable::toggle, () -> navigator.show(home));
        // -- Account (log in, profile, and log out at the bottom of the fixed sidebar) --
        PageBinder accountBinder = new AccountButtonBinder(fixed.getAccountButton(), session,
                showLogin);
        accountBinder.bind();

        // -- Root Layout --
        root.getStyleClass().add("root-pane");
        root.setTop(header);
        root.setLeft(new HBox(fixed, expandable));
        navigator.show(home);

        // -- Sidebar Visibility CSS State --
        // Broadcast sidebar visibility as a custom CSS pseudo-class so every page can adjust its
        // outer padding/corner styling consistently regardless of which page is currently mounted.
        PseudoClass sidebarVisible = PseudoClass.getPseudoClass("sidebar-visible");
        List<ContentView> pages = List.of(home, login, signup, mcpkit, gateway, usage);
        for (ContentView page : pages) {
            page.pseudoClassStateChanged(sidebarVisible, expandable.isVisible());
        }
        expandable.visibleProperty().addListener((observable, wasVisible, isVisible) -> {
            for (ContentView page : pages) {
                page.pseudoClassStateChanged(sidebarVisible, isVisible);
            }
        });

        // -- Scene & Stage --
        // -- Toasts --
        ToastStack toasts = new ToastStack();
        new NoticeBinder(notices, toasts).bind();

        StackPane sceneRoot = new StackPane(root, expandedCardOverlay, toasts);
        Scene scene = new Scene(sceneRoot, 1000, 700);
        scene.getStylesheets().add(stylesheet("background.css"));
        expandedCardOverlay.attach(scene, stage);

        stage.setScene(scene);
        header.configureWindow(stage);
        stage.show();
    }

    // ===== 5. Lifecycle & Helpers =====

    /**
     * Shuts down background worker executors when the JavaFX application exits.
     */
    @Override
    public void stop() {
        virtualRequests.shutdownNow();
        mcpkitMutations.shutdownNow();
        loadMcpkitWorker.shutdownNow();
        loadMcpsWorker.shutdownNow();
    }

    private static void loadFonts() throws IOException {
        try (InputStream font = Main.class.getResourceAsStream(
                "/fonts/audiowide/Audiowide-Regular.ttf")) {
            if (font == null || Font.loadFont(font, -1) == null) {
                throw new IOException("Could not load the bundled Audiowide font");
            }
        }
    }

    private static String stylesheet(String name) {
        String path = "/styles/" + name;
        return Objects.requireNonNull(Main.class.getResource(path), "Missing " + path)
                .toExternalForm();
    }
}
