package csc207.mcp.frameworks_and_drivers.view.component;

import java.util.Objects;
import javafx.scene.Parent;

/** Adds the stylesheet shared by the dashboard pages and their components. */
public final class DashboardStyles {
    private static final String PATH = "/styles/dashboard.css";

    private DashboardStyles() { }

    /** Adds {@code dashboard.css} to {@code parent} so it styles the whole subtree. */
    public static void addTo(Parent parent) {
        String url = Objects.requireNonNull(DashboardStyles.class.getResource(PATH),
                "Missing " + PATH).toExternalForm();
        if (!parent.getStylesheets().contains(url)) {
            parent.getStylesheets().add(url);
        }
    }
}
