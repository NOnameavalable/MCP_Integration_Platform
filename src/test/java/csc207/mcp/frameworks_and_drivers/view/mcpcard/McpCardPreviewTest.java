package csc207.mcp.frameworks_and_drivers.view.mcpcard;

import csc207.mcp.app.LoadMcpsFactory;
import csc207.mcp.entity.Mcp;
import csc207.mcp.entity.Tool;
import csc207.mcp.frameworks_and_drivers.view.content.AccountContent;
import csc207.mcp.frameworks_and_drivers.view.content.ContentView;
import csc207.mcp.frameworks_and_drivers.view.content.HomeContent;
import csc207.mcp.frameworks_and_drivers.view.content.LoginContent;
import csc207.mcp.frameworks_and_drivers.view.content.McpGatewayContent;
import csc207.mcp.frameworks_and_drivers.view.content.ToolkitContent;
import csc207.mcp.frameworks_and_drivers.view.navigation.ExpandableSidebar;
import csc207.mcp.frameworks_and_drivers.view.navigation.FixedSidebar;
import csc207.mcp.frameworks_and_drivers.view.navigation.Header;
import csc207.mcp.frameworks_and_drivers.view.navigation.PlatformHeader;
import csc207.mcp.frameworks_and_drivers.view.navigation.Sidebar;
import csc207.mcp.frameworks_and_drivers.view.navigation.ToggleableSidebar;
import csc207.mcp.interface_adapter.MarketViewModel;
import csc207.mcp.use_case.load_mcps.LoadMcpsDataAccessInterface;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Random;
import javafx.application.Application;
import javafx.css.PseudoClass;
import javafx.scene.Scene;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.text.Font;
import javafx.stage.Stage;

/**
 * Interactive visual sandbox for previewing {@link McpCard}, {@link McpCardsPane}, and
 * {@link ExpandedMcpCardOverlay} hover + hold-{@code Space} transitions using dummy {@code "1"}
 * catalog data without a running backend server.
 */
public final class McpCardPreviewTest {
    private static final int DUMMY_CARD_COUNT = 50;

    private McpCardPreviewTest() {}

    /**
     * Launches the interactive desktop preview window directly from an IDE or Maven classpath.
     *
     * @param args optional {@code --smoke} argument to verify the cards and close
     */
    public static void main(String[] args) {
        // Required by JavaFX 25 for HeaderBar and StageStyle.EXTENDED.
        System.setProperty("javafx.enablePreview", "true");
        Application.launch(PreviewApp.class, args);
    }

    /**
     * Standalone JavaFX application hosting the Home card grid populated with dummy {@code "1"}
     * MCP entries.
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
            MarketViewModel marketViewModel = new MarketViewModel();
            ExpandedMcpCardOverlay expandedOverlay = new ExpandedMcpCardOverlay();

            ContentView login = new LoginContent();
            ContentView account = new AccountContent();
            ContentView toolkit = new ToolkitContent();
            ContentView gateway = new McpGatewayContent();
            HomeContent home = new HomeContent(expandedOverlay);
            home.setOnLogin(() -> root.setCenter(login));
            home.setOnSignup(() -> root.setCenter(login));
            home.setLoggedIn(false);
            marketViewModel.stateProperty().addListener(
                    (observable, before, state) -> home.showMcps(state.getMcps()));

            var loadController = LoadMcpsFactory.create(
                    dummyCatalogDao(), marketViewModel, javafx.application.Platform::runLater)
                    .controller();
            loadController.execute();

            Header header = new PlatformHeader();
            ToggleableSidebar expandable = new ExpandableSidebar(
                    root.widthProperty(),
                    () -> root.setCenter(account),
                    () -> root.setCenter(toolkit),
                    () -> root.setCenter(gateway));
            Sidebar fixed = new FixedSidebar(expandable::toggle, () -> root.setCenter(home));

            root.getStyleClass().add("root-pane");
            root.setTop(header);
            root.setLeft(new HBox(fixed, expandable));
            root.setCenter(home);

            PseudoClass sidebarVisible = PseudoClass.getPseudoClass("sidebar-visible");
            List<ContentView> pages = List.of(home, login, account, toolkit, gateway);
            for (ContentView page : pages) {
                page.pseudoClassStateChanged(sidebarVisible, expandable.isVisible());
            }
            expandable.visibleProperty().addListener((obs, wasVisible, isVisible) -> {
                for (ContentView page : pages) {
                    page.pseudoClassStateChanged(sidebarVisible, isVisible);
                }
            });

            StackPane sceneRoot = new StackPane(root, expandedOverlay);
            Scene scene = new Scene(sceneRoot, 1080, 720);
            scene.getStylesheets().add(Objects.requireNonNull(
                    PreviewApp.class.getResource("/styles/background.css"),
                    "Missing /styles/background.css").toExternalForm());
            expandedOverlay.attach(scene, stage);

            stage.setScene(scene);
            header.configureWindow(stage);
            stage.show();
            if (getParameters().getRaw().contains("--smoke")) {
                try {
                    sceneRoot.applyCss();
                    sceneRoot.layout();
                    if (home.lookupAll(".mcp-card").size() != DUMMY_CARD_COUNT) {
                        throw new AssertionError("The marketplace did not display all sample cards");
                    }
                    System.out.println("MCP card preview checks passed");
                } finally {
                    stage.close();
                }
            }
        }
    }

    private static LoadMcpsDataAccessInterface dummyCatalogDao() {
        return () -> {
            Random random = new Random();
            List<Mcp> dummyMcps = new ArrayList<>(DUMMY_CARD_COUNT);
            for (int cardIndex = 1; cardIndex <= DUMMY_CARD_COUNT; cardIndex++) {
                int toolCount = (cardIndex % 8) + 1;
                List<Tool> tools = new ArrayList<>(toolCount);
                for (int toolIndex = 0; toolIndex < toolCount; toolIndex++) {
                    String toolName = "a".repeat(random.nextInt(4, 28));
                    tools.add(new Tool(toolName, "1", "{\"type\":\"object\",\"properties\":{\"a\":{},\"b\":{}}}"));
                }
                dummyMcps.add(new Mcp("1", "1", "1-" + cardIndex, "https://example.com/mcp/" + cardIndex, tools));
            }
            return dummyMcps;
        };
    }
}
