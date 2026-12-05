package csc207.mcp.interface_adapter.notice;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class NoticeViewModelTest {

    @Test
    void publishReachesTheListener() {
        NoticeViewModel notices = new NoticeViewModel(Runnable::run);
        List<Notice> received = new ArrayList<>();
        notices.setListener(received::add);

        notices.publish(Notice.success("Added", "GitHub is now in your kit."));

        assertEquals(List.of(new Notice(NoticeType.SUCCESS, "Added",
                "GitHub is now in your kit.")), received);
    }

    @Test
    void identicalNoticesAreEachDelivered() {
        NoticeViewModel notices = new NoticeViewModel(Runnable::run);
        List<Notice> received = new ArrayList<>();
        notices.setListener(received::add);

        notices.publish(Notice.error("Failed", "Try again."));
        notices.publish(Notice.error("Failed", "Try again."));

        assertEquals(2, received.size(), "notices are events, so repeats are not dropped");
    }

    @Test
    void publishGoesThroughTheDispatcher() {
        List<Runnable> queued = new ArrayList<>();
        NoticeViewModel notices = new NoticeViewModel(queued::add);
        List<Notice> received = new ArrayList<>();
        notices.setListener(received::add);

        notices.publish(Notice.info("Note", ""));
        assertTrue(received.isEmpty(), "nothing is delivered until the dispatcher runs it");

        queued.forEach(Runnable::run);
        assertEquals(1, received.size());
    }

    @Test
    void publishWithoutListenerDoesNothing() {
        new NoticeViewModel(Runnable::run).publish(Notice.info("Note", ""));
    }

    @Test
    void factoriesSetTheTypeAndNullsAreRejected() {
        assertEquals(NoticeType.SUCCESS, Notice.success("t", "m").type());
        assertEquals(NoticeType.ERROR, Notice.error("t", "m").type());
        assertEquals(NoticeType.INFO, Notice.info("t", "m").type());
        assertThrows(NullPointerException.class, () -> Notice.info(null, ""));
        NoticeViewModel notices = new NoticeViewModel(Runnable::run);
        assertThrows(NullPointerException.class, () -> notices.publish(null));
        assertThrows(NullPointerException.class, () -> notices.setListener(null));
    }
}
