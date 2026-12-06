package csc207.mcp.frameworks_and_drivers.view;

import csc207.mcp.frameworks_and_drivers.view.content.ContentView;
import csc207.mcp.frameworks_and_drivers.view.content.HomeContent;
import csc207.mcp.frameworks_and_drivers.view.content.LoginContent;
import csc207.mcp.frameworks_and_drivers.view.content.McpGatewayContent;
import csc207.mcp.frameworks_and_drivers.view.content.McpkitContent;
import csc207.mcp.frameworks_and_drivers.view.content.SignupContent;
import csc207.mcp.frameworks_and_drivers.view.content.UsageContent;
import csc207.mcp.frameworks_and_drivers.view.mcpcard.ExpandedMcpCardOverlay;
import csc207.mcp.frameworks_and_drivers.view.navigation.AccountButton;
import csc207.mcp.frameworks_and_drivers.view.navigation.ExpandableSidebar;
import csc207.mcp.frameworks_and_drivers.view.navigation.FixedSidebar;
import csc207.mcp.frameworks_and_drivers.view.navigation.Header;
import csc207.mcp.frameworks_and_drivers.view.navigation.PlatformHeader;
import csc207.mcp.frameworks_and_drivers.view.navigation.ToggleableSidebar;
import csc207.mcp.frameworks_and_drivers.view.toast.ToastStack;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.Objects;
import javafx.beans.property.ObjectProperty;
import javafx.css.PseudoClass;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.text.Font;
import javafx.stage.Stage;

/**
 * The desktop application's main window: header, sidebars, the area that shows the current page,
 * the expanded-card overlay, and toasts. It holds no use case wiring.
 */
public class MainWindow {
    private final BorderPane root = new BorderPane();
    private final Header header = new PlatformHeader();
    private final FixedSidebar fixed;
    private final ExpandedMcpCardOverlay expandedCardOverlay;
    private final ToastStack toasts = new ToastStack();

    /**
     * Builds the window chrome around the given pages.
     *
     * @param home the home (marketplace) page
     * @param login the login page
     * @param signup the signup page
     * @param mcpkit the MCP kit page
     * @param gateway the MCP gateway page
     * @param usage the usage page
     * @param expandedCardOverlay the overlay that shows an expanded MCP card
     * @param showHome runs when the user opens the home page
     * @param showMcpkit runs when the user opens the MCP kit page
     * @param showGateway runs when the user opens the MCP gateway page
     * @param showUsage runs when the user opens the usage page
     */
    public MainWindow(HomeContent home, LoginContent login, SignupContent signup,
            McpkitContent mcpkit, McpGatewayContent gateway, UsageContent usage,
            ExpandedMcpCardOverlay expandedCardOverlay, Runnable showHome, Runnable showMcpkit,
            Runnable showGateway, Runnable showUsage) {
        this.expandedCardOverlay = expandedCardOverlay;

        // -- Header & Sidebars --
        ToggleableSidebar expandable = new ExpandableSidebar(root.widthProperty(), showMcpkit,
                showGateway, showUsage);
        fixed = new FixedSidebar(expandable::toggle, showHome);

        // -- Root Layout --
        root.getStyleClass().add("root-pane");
        root.setTop(header);
        root.setLeft(new HBox(fixed, expandable));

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
    }

    /**
     * Returns the property holding the page shown in the middle of the window.
     *
     * @return the center property of the root layout
     */
    public ObjectProperty<Node> centerProperty() {
        return root.centerProperty();
    }

    /**
     * Returns the account button at the bottom of the fixed sidebar.
     *
     * @return the account button
     */
    public AccountButton getAccountButton() {
        return fixed.getAccountButton();
    }

    /**
     * Returns the stack that shows toasts over the window.
     *
     * @return the toast stack
     */
    public ToastStack getToasts() {
        return toasts;
    }

    /**
     * Loads bundled fonts, builds the scene, and shows it on the given stage.
     *
     * @param stage the primary JavaFX stage
     * @throws IOException if required bundled resources such as fonts cannot be loaded
     */
    public void show(Stage stage) throws IOException {
        loadFonts();
        StackPane sceneRoot = new StackPane(root, expandedCardOverlay, toasts);
        Scene scene = new Scene(sceneRoot, 1000, 700);
        scene.getStylesheets().add(stylesheet("background.css"));
        expandedCardOverlay.attach(scene, stage);

        stage.setScene(scene);
        header.configureWindow(stage);
        stage.show();
    }

    private static void loadFonts() throws IOException {
        try (InputStream font = MainWindow.class.getResourceAsStream(
                "/fonts/audiowide/Audiowide-Regular.ttf")) {
            if (font == null || Font.loadFont(font, -1) == null) {
                throw new IOException("Could not load the bundled Audiowide font");
            }
        }
    }

    private static String stylesheet(String name) {
        String path = "/styles/" + name;
        return Objects.requireNonNull(MainWindow.class.getResource(path), "Missing " + path)
                .toExternalForm();
    }
}
