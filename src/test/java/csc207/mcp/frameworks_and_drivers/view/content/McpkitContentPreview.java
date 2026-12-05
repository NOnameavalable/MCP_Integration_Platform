package csc207.mcp.frameworks_and_drivers.view.content;

import csc207.mcp.app.ListMcpkitFactory;
import csc207.mcp.app.RemoveFromMcpkitFactory;
import csc207.mcp.app.binding.PageBinder;
import csc207.mcp.app.binding.McpkitPageBinder;
import csc207.mcp.entity.McpServer;
import csc207.mcp.entity.Tool;
import csc207.mcp.frameworks_and_drivers.view.navigation.ExpandableSidebar;
import csc207.mcp.frameworks_and_drivers.view.navigation.FixedSidebar;
import csc207.mcp.frameworks_and_drivers.view.navigation.Header;
import csc207.mcp.frameworks_and_drivers.view.navigation.PlatformHeader;
import csc207.mcp.frameworks_and_drivers.view.navigation.Sidebar;
import csc207.mcp.frameworks_and_drivers.view.navigation.ToggleableSidebar;
import csc207.mcp.interface_adapter.Session;
import csc207.mcp.interface_adapter.mcpkit.McpkitViewModel;
import csc207.mcp.use_case.list_mcpkit.ListMcpkitDataAccessInterface;
import csc207.mcp.use_case.remove_from_mcpkit.RemoveFromMcpkitDataAccessInterface;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import javafx.application.Application;
import javafx.css.PseudoClass;
import javafx.scene.Scene;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.text.Font;
import javafx.stage.Stage;

/**
 * Interactive visual sandbox for previewing {@link McpkitContent} populated through
 * {@link ListMcpkitFactory} and an in-memory dummy {@link ListMcpkitDataAccessInterface}
 * without a running backend server.
 */
public final class McpkitContentPreview {
    private static final int DUMMY_SERVER_COUNT = 10;

    private McpkitContentPreview() {}

    /**
     * Launches the interactive MCP kit preview window directly from an IDE or Maven classpath.
     *
     * @param args command-line arguments passed to JavaFX
     */
    public static void main(String[] args) {
        // Required by JavaFX 25 for HeaderBar and StageStyle.EXTENDED.
        System.setProperty("javafx.enablePreview", "true");
        Application.launch(PreviewApp.class, args);
    }

    /**
     * Standalone JavaFX application hosting {@link McpkitContent} populated via
     * {@link ListMcpkitFactory}.
     */
    public static final class PreviewApp extends Application {
        @Override
        public void start(Stage stage) throws IOException {
            try (InputStream font = PreviewApp.class.getResourceAsStream(
                    "/fonts/audiowide/Audiowide-Regular.ttf")) {
                if (font == null || Font.loadFont(font, -1) == null) {
                    throw new IOException("Could not load bundled Audiowide font");
                }
            }

            BorderPane root = new BorderPane();
            McpkitViewModel mcpkitViewModel = new McpkitViewModel();

            ContentView login = new LoginContent();
            ContentView account = new AccountContent();
            ContentView gateway = new McpGatewayContent();
            ContentView usage = new UsageContent();
            HomeContent home = new HomeContent();
            home.setOnLogin(() -> root.setCenter(login));
            home.setOnSignup(() -> root.setCenter(login));

            McpkitContent mcpkit = new McpkitContent();
            Session session = new Session();
            session.login("preview-user", "preview", "preview@example.test");
            List<McpServer> savedMcpkit = new ArrayList<>(
                    dummyMcpkitDao().getMcpkitByUserId("preview-user"));
            var listMcpkitWired = ListMcpkitFactory.create(
                    userId -> List.copyOf(savedMcpkit), mcpkitViewModel, Runnable::run);
            var removeWired = RemoveFromMcpkitFactory.create(
                    inMemoryRemoveDao(savedMcpkit), mcpkitViewModel, Runnable::run);
            PageBinder mcpkitBinder = new McpkitPageBinder(mcpkit, mcpkitViewModel,
                    listMcpkitWired.controller(), listMcpkitWired.onRequestFailure(),
                    removeWired.controller(), removeWired.onRequestFailure(), session,
                    () -> root.setCenter(login), () -> root.setCenter(home), Runnable::run);
            mcpkitBinder.bind();

            Header header = new PlatformHeader();
            ToggleableSidebar expandable = new ExpandableSidebar(
                    root.widthProperty(),
                    () -> root.setCenter(account),
                    () -> root.setCenter(mcpkit),
                    () -> root.setCenter(gateway),
                    () -> root.setCenter(usage));
            Sidebar fixed = new FixedSidebar(expandable::toggle, () -> root.setCenter(home));

            root.getStyleClass().add("root-pane");
            root.setTop(header);
            root.setLeft(new HBox(fixed, expandable));
            root.setCenter(mcpkit);

            PseudoClass sidebarVisible = PseudoClass.getPseudoClass("sidebar-visible");
            List<ContentView> pages = List.of(home, login, account, mcpkit, gateway, usage);
            for (ContentView page : pages) {
                page.pseudoClassStateChanged(sidebarVisible, expandable.isVisible());
            }
            expandable.visibleProperty().addListener((obs, wasVisible, isVisible) -> {
                for (ContentView page : pages) {
                    page.pseudoClassStateChanged(sidebarVisible, isVisible);
                }
            });

            Scene scene = new Scene(root, 1080, 720);
            scene.getStylesheets().add(Objects.requireNonNull(
                    PreviewApp.class.getResource("/styles/background.css"),
                    "Missing /styles/background.css").toExternalForm());

            stage.setScene(scene);
            header.configureWindow(stage);
            stage.show();
        }
    }

    private static ListMcpkitDataAccessInterface dummyMcpkitDao() {
        return userId -> {
            List<McpServer> servers = new ArrayList<>(DUMMY_SERVER_COUNT);
            for (int index = 1; index <= DUMMY_SERVER_COUNT; index++) {
                int toolCount = (index % 6) + 2;
                McpServer server = new McpServer(
                        "MCP Server " + index,
                        "Sample MCP integration server #" + index
                                + " exposing " + toolCount
                                + " tools for testing the MCP kit split view.",
                        "mcp-" + index,
                        "https://mcp-" + index + ".example.com/mcp");
                for (int toolIndex = 1; toolIndex <= toolCount; toolIndex++) {
                    server.addTool(new Tool(
                            "tool_" + index + "_" + toolIndex,
                            "Executes sample action " + toolIndex
                                    + " on MCP server " + index + ".",
                            "{\"type\":\"object\",\"properties\":{\"query\":{\"type\":\"string\"},\"limit\":{\"type\":\"integer\"}}}"));
                }
                servers.add(server);
            }
            return servers;
        };
    }

    private static RemoveFromMcpkitDataAccessInterface inMemoryRemoveDao(
            List<McpServer> savedMcpkit) {
        return new RemoveFromMcpkitDataAccessInterface() {
            @Override
            public boolean userExists(String userId) {
                return true;
            }

            @Override
            public McpServer getMcpById(String mcpId) {
                return savedMcpkit.stream()
                        .filter(server -> server.getMcpId().equals(mcpId))
                        .findFirst()
                        .orElse(null);
            }

            @Override
            public List<McpServer> getMcpkitByUserId(String userId) {
                return List.copyOf(savedMcpkit);
            }

            @Override
            public void removeFromUserMcpkit(String userId, String mcpId) {
                savedMcpkit.removeIf(server -> server.getMcpId().equals(mcpId));
            }
        };
    }
}
