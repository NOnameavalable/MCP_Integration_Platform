package csc207.mcp.app.binding;

import static org.junit.jupiter.api.Assertions.assertEquals;

import csc207.mcp.frameworks_and_drivers.view.FxToolkit;
import csc207.mcp.frameworks_and_drivers.view.toast.Toast;
import csc207.mcp.frameworks_and_drivers.view.toast.ToastStack;
import csc207.mcp.frameworks_and_drivers.view.toast.ToastType;
import csc207.mcp.interface_adapter.notice.Notice;
import csc207.mcp.interface_adapter.notice.NoticeType;
import csc207.mcp.interface_adapter.notice.NoticeViewModel;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import javafx.application.Platform;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class NoticeBinderTest {

    @BeforeAll
    static void startToolkit() {
        FxToolkit.start();
    }

    @Test
    void everyNoticeTypeMapsToTheSameToastType() {
        for (NoticeType type : NoticeType.values()) {
            assertEquals(type.name(), NoticeBinder.toToastType(type).name());
        }
    }

    @Test
    void publishedNoticeAppearsAsToast() throws Exception {
        FutureTask<Toast> task = new FutureTask<>(() -> {
            NoticeViewModel notices = new NoticeViewModel(Runnable::run);
            ToastStack toasts = new ToastStack();
            new NoticeBinder(notices, toasts).bind();
            notices.publish(Notice.error("Failed", "Try again."));
            return toasts.getVisibleToasts().get(0);
        });
        Platform.runLater(task);
        Toast toast = task.get(15, TimeUnit.SECONDS);

        assertEquals(ToastType.ERROR, toast.getType());
        assertEquals("Failed", toast.getTitle());
        assertEquals("Try again.", toast.getMessage());
    }
}
