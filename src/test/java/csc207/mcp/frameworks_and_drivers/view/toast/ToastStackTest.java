package csc207.mcp.frameworks_and_drivers.view.toast;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import csc207.mcp.frameworks_and_drivers.view.FxToolkit;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.layout.StackPane;
import javafx.util.Duration;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Checks the toast stack's limit, auto-close, manual close and layout. */
class ToastStackTest {
    private static final long AUTO_CLOSE_MS = 200;
    /** Auto-close delay plus the fade-out, with room for a slow machine. */
    private static final long SETTLE_MS = AUTO_CLOSE_MS + 600;

    @BeforeAll
    static void startToolkit() {
        FxToolkit.start();
    }

    @Test
    void emptyStackTakesNoSpaceAndLetsClicksThrough() throws Exception {
        ToastStack stack = fx(() -> mount(new ToastStack()));
        assertTrue(fx(() -> stack.getWidth() == 0 && stack.getHeight() == 0),
                "an empty stack is laid out as 0 x 0 so it covers nothing");
        assertFalse(stack.isPickOnBounds(), "gaps between toasts let clicks through");

        fx(() -> stack.show(ToastType.INFO, "Title", "Message"));
        fx(() -> layout(stack));
        assertEquals(Toast.WIDTH, fx(stack::getWidth), "the stack is as wide as one toast");
        assertTrue(fx(stack::getHeight) < 200, "the stack is only as tall as its toasts");
    }

    @Test
    void keepsTheThreeNewestWithTheNewestAtTheBottom() throws Exception {
        ToastStack stack = fx(() -> mount(new ToastStack()));
        Toast first = fx(() -> stack.show(ToastType.ERROR, "1", ""));
        fx(() -> stack.show(ToastType.ERROR, "2", ""));
        fx(() -> stack.show(ToastType.ERROR, "3", ""));
        fx(() -> stack.show(ToastType.ERROR, "4", ""));

        assertEquals(List.of("2", "3", "4"), fx(() -> titles(stack)),
                "a fourth toast closes the oldest, and the newest is last (bottom)");
        assertTrue(first.isDismissing(), "the oldest toast fades out");

        Thread.sleep(SETTLE_MS);
        assertEquals(3, fx(() -> stack.getChildren().size()),
                "the closed toast is removed after fading");
    }

    @Test
    void rapidToastsStillKeepOnlyThreeVisible() throws Exception {
        ToastStack stack = fx(() -> mount(new ToastStack()));
        fx(() -> {
            for (int i = 1; i <= 6; i++) {
                stack.show(ToastType.ERROR, String.valueOf(i), "");
            }
            return null;
        });
        assertEquals(List.of("4", "5", "6"), fx(() -> titles(stack)),
                "toasts still fading out do not count towards the limit");
    }

    @Test
    void successAndInfoCloseOnTheirOwnButErrorStays() throws Exception {
        ToastStack stack = fx(() -> mount(new ToastStack(Duration.millis(AUTO_CLOSE_MS))));
        fx(() -> stack.show(ToastType.SUCCESS, "Saved", ""));
        fx(() -> stack.show(ToastType.INFO, "Note", ""));
        fx(() -> stack.show(ToastType.ERROR, "Failed", ""));

        Thread.sleep(SETTLE_MS);
        assertEquals(List.of("Failed"), fx(() -> titles(stack)),
                "success and info close on their own; error stays");
        assertEquals(1, fx(() -> stack.getChildren().size()), "auto-closed toasts are removed");
    }

    @Test
    void closeButtonRemovesTheToastAndRepeatedDismissIsIgnored() throws Exception {
        ToastStack stack = fx(() -> mount(new ToastStack()));
        Toast toast = fx(() -> stack.show(ToastType.ERROR, "Failed", "Try again."));
        Button close = fx(() -> (Button) toast.lookup(".toast-close"));
        assertNotNull(close, "every toast has a close button");
        assertEquals("×", close.getText());

        fx(() -> {
            close.fire();
            toast.dismiss();
            return null;
        });
        Thread.sleep(SETTLE_MS);
        assertTrue(fx(() -> stack.getChildren().isEmpty()),
                "the close button removes the toast exactly once");
    }

    @Test
    void emptyMessageShowsTheTitleOnly() throws Exception {
        ToastStack stack = fx(() -> mount(new ToastStack()));
        Toast toast = fx(() -> stack.show(ToastType.SUCCESS, "Added", ""));
        assertFalse(fx(() -> toast.lookup(".toast-message").isManaged()),
                "an empty message takes no space");
        assertEquals(ToastType.SUCCESS, toast.getType());
        assertEquals("Added", toast.getTitle());
    }

    private static ToastStack mount(ToastStack stack) {
        new Scene(new StackPane(new Button("page"), stack), 800, 600);
        layout(stack);
        return stack;
    }

    private static Void layout(ToastStack stack) {
        stack.getScene().getRoot().applyCss();
        stack.getScene().getRoot().layout();
        return null;
    }

    private static List<String> titles(ToastStack stack) {
        return stack.getVisibleToasts().stream().map(Toast::getTitle).toList();
    }

    private static <T> T fx(Callable<T> action) throws Exception {
        FutureTask<T> task = new FutureTask<>(action);
        Platform.runLater(task);
        return task.get(15, TimeUnit.SECONDS);
    }
}
