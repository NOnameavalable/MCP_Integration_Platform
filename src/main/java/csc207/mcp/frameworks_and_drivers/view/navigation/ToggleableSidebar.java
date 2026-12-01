package csc207.mcp.frameworks_and_drivers.view.navigation;

/**
 * {@link Sidebar} variant that can be toggled between expanded and collapsed states.
 */
public abstract class ToggleableSidebar extends Sidebar {

    /**
     * Toggles this sidebar between its expanded and collapsed states.
     */
    public abstract void toggle();
}
