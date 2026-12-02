package csc207.mcp.frameworks_and_drivers.view.mcpcard;

import javafx.scene.Scene;
import javafx.stage.Stage;

/**
 * Overlay lifecycle contract for floating MCP detail previews triggered by hovering a compact
 * {@link McpCard} and holding {@code Space}.
 */
public interface McpCardOverlay extends McpDetailView {

    /**
     * Attaches scene-level key filters and stage focus listeners that drive opening and closing
     * the overlay preview.
     *
     * @param scene the application scene receiving key events
     * @param stage the primary stage monitored for window focus loss
     */
    void attach(Scene scene, Stage stage);

    /**
     * Registers hover tracking on a compact {@link McpCard} so holding {@code Space} while
     * hovering over it previews that card.
     *
     * @param card the compact MCP card to track
     */
    void registerCard(McpCard card);

    /**
     * Closes the currently open overlay preview.
     */
    void hide();

    /**
     * Returns whether the overlay preview is currently open.
     *
     * @return {@code true} while open, {@code false} otherwise
     */
    boolean isShowing();
}
