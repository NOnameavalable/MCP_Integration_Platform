package csc207.mcp.app;

import csc207.mcp.app.binding.AccountButtonBinder;
import csc207.mcp.app.binding.ApiKeyBinder;
import csc207.mcp.app.binding.HomePageBinder;
import csc207.mcp.app.binding.LoginPageBinder;
import csc207.mcp.app.binding.McpGatewayPageBinder;
import csc207.mcp.app.binding.McpkitPageBinder;
import csc207.mcp.app.binding.NoticeBinder;
import csc207.mcp.app.binding.PageBinder;
import csc207.mcp.app.binding.PageNavigator;
import csc207.mcp.app.binding.SignupPageBinder;
import csc207.mcp.app.binding.UsagePageBinder;
import csc207.mcp.frameworks_and_drivers.view.MainWindow;
import csc207.mcp.frameworks_and_drivers.view.content.HomeContent;
import csc207.mcp.frameworks_and_drivers.view.content.LoginContent;
import csc207.mcp.frameworks_and_drivers.view.content.McpGatewayContent;
import csc207.mcp.frameworks_and_drivers.view.content.McpkitContent;
import csc207.mcp.frameworks_and_drivers.view.content.SignupContent;
import csc207.mcp.frameworks_and_drivers.view.content.UsageContent;
import csc207.mcp.frameworks_and_drivers.view.mcpcard.ExpandedMcpCardOverlay;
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
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import javafx.application.Application;
import javafx.stage.Stage;

/**
 * JavaFX application that composes the desktop app: it creates the pages and the main window,
 * wires every use case to its page, and owns the shared state and background workers.
 */
public class DesktopApp extends Application {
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
    /** Set in start() before any sidebar callback can run. */
    private PageNavigator navigator;

    /**
     * Creates the pages and main window, wires all use cases, and shows the window.
     *
     * @param stage the primary JavaFX stage provided by the runtime
     * @throws IOException if required bundled resources such as fonts cannot be loaded
     */
    @Override
    public void start(Stage stage) throws IOException {
        // ===== 2. Pages & Main Window =====
        LoginContent login = new LoginContent();
        SignupContent signup = new SignupContent();
        ExpandedMcpCardOverlay expandedCardOverlay = new ExpandedMcpCardOverlay();
        HomeContent home = new HomeContent(expandedCardOverlay);
        McpkitContent mcpkit = new McpkitContent();
        McpGatewayContent gateway = new McpGatewayContent();
        UsageContent usage = new UsageContent();
        MainWindow window = new MainWindow(home, login, signup, mcpkit, gateway, usage,
                expandedCardOverlay, () -> navigator.show(home), () -> navigator.show(mcpkit),
                () -> navigator.show(gateway), () -> navigator.show(usage));

        // ===== 3. Use Case Wiring =====
        // -- Navigation --
        // Every page change goes through the navigator, which shows the login page in place of
        // the pages that need a signed-in user.
        navigator = new PageNavigator(window.centerProperty(), session, home, login, signup);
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
        var removeFromMcpkitRequests = RemoveFromMcpkitFactory.remoteRequests(notices, mcpkitViewModel);
        PageBinder mcpkitBinder = new McpkitPageBinder(mcpkit, mcpkitViewModel,
                listMcpkitRequests, removeFromMcpkitRequests, session,
                () -> navigator.show(home), loadMcpkitWorker, mcpkitMutations);
        mcpkitBinder.bind();

        // -- MCP Gateway --
        PageBinder gatewayBinder = new McpGatewayPageBinder(gateway, mcpkitViewModel,
                RemoteDbClientSupplier.mcpEndpoint());
        gatewayBinder.bind();

        // -- API Keys (a card on the MCP Gateway page) --
        CreateApiKeyViewModel createKeyModel = new CreateApiKeyViewModel();
        RevokeApiKeyViewModel revokeKeyModel = new RevokeApiKeyViewModel();
        var createKeyWired = CreateApiKeyFactory.create(createKeyModel, notices);
        var revokeKeyWired = RevokeApiKeyFactory.create(revokeKeyModel, notices);
        PageBinder apiKeyBinder = new ApiKeyBinder(gateway.getApiKeyCard(), session,
                createKeyWired.controller(), revokeKeyWired.controller(), createKeyModel,
                revokeKeyModel, createKeyWired.onRequestFailure(), revokeKeyWired.onRequestFailure(),
                virtualRequests);
        apiKeyBinder.bind();

        // -- Usage (Call History) --
        CallHistoryViewModel callHistoryModel = new CallHistoryViewModel();
        var callHistoryWired = ListCallHistoryFactory.create(callHistoryModel);
        PageBinder usageBinder = new UsagePageBinder(usage, session,
                callHistoryWired.controller(), callHistoryModel,
                callHistoryWired.onRequestFailure(), virtualRequests);
        usageBinder.bind();

        // -- Pages That Need a Signed-In User --
        navigator.requireLogin(mcpkit, gateway, usage);

        // -- Account (log in, profile, and log out at the bottom of the fixed sidebar) --
        new AccountButtonBinder(window.getAccountButton(), session, showLogin).bind();

        // -- Toasts --
        new NoticeBinder(notices, window.getToasts()).bind();

        // ===== 4. Show the Window =====
        navigator.show(home);
        window.show(stage);
    }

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
}
