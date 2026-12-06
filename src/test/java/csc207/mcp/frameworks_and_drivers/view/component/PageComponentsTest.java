package csc207.mcp.frameworks_and_drivers.view.component;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import csc207.mcp.frameworks_and_drivers.view.FxToolkit;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import javafx.application.Platform;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Checks the page header shared by the dashboard pages. */
class PageComponentsTest {

    @BeforeAll
    static void startToolkit() {
        FxToolkit.start();
    }

    @Test
    void headerShowsTitleAndReplacesActions() throws Exception {
        fx(() -> {
            Button refresh = new Button("Refresh");
            PageHeader header = new PageHeader("Usage", "Tool calls.", refresh);
            assertTrue(header.lookupAll(".page-title").stream()
                    .anyMatch(node -> "Usage".equals(((Label) node).getText())));
            HBox actions = (HBox) header.getChildren().get(1);
            assertEquals(1, actions.getChildren().size());
            assertTrue(actions.getChildren().contains(refresh));
            header.setActions();
            assertTrue(actions.getChildren().isEmpty(), "actions can be cleared");
        });
    }

    private static void fx(Runnable action) throws Exception {
        FutureTask<Void> task = new FutureTask<>(action, null);
        Platform.runLater(task);
        task.get(15, TimeUnit.SECONDS);
    }
}
