package csc207.mcp.use_case.add_to_mcpkit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import csc207.mcp.entity.McpServer;
import csc207.mcp.interface_adapter.add_to_mcpkit.AddToMcpkitController;
import csc207.mcp.interface_adapter.add_to_mcpkit.AddToMcpkitPresenter;
import csc207.mcp.interface_adapter.notice.CommonNotices;
import csc207.mcp.interface_adapter.notice.Notice;
import csc207.mcp.interface_adapter.notice.NoticeType;
import csc207.mcp.interface_adapter.notice.NoticeViewModel;
import csc207.mcp.use_case.common.DataAccessException;
import java.util.ArrayList;
import java.util.List;
import csc207.mcp.interface_adapter.mcpkit.McpkitState;
import csc207.mcp.interface_adapter.mcpkit.McpkitViewModel;
import csc207.mcp.use_case.mcp_data.McpData;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

/** Standalone business-flow checks; no database or JavaFX application startup needed. */
class AddToMcpkitTest {
    @Test
    void addition() {
        Dao dao = new Dao();
        Result result = new Result();
        new AddToMcpkitInteractor(dao, result).excute(new AddToMcpkitInputData("u1", "m1"));
        assertTrue(dao.saved && result.successes == 1 && result.failures == 0, "saved before success");
        assertEquals(List.of("m1"),
                result.output.getMcpkitList().stream().map(McpData::mcpId).toList(),
                "output carries the MCP kit returned by the save");

        Result duplicate = new Result();
        new AddToMcpkitInteractor(dao, duplicate).excute(new AddToMcpkitInputData("u1", "m1"));
        assertTrue(duplicate.failures == 1 && duplicate.successes == 0 && dao.saves == 2,
                "duplicate rejection comes from saving the association");
    }

    @Test
    void outputTreatsAMissingListAsEmpty() {
        assertTrue(new AddToMcpkitOutputData(null).getMcpkitList().isEmpty());
    }

    @Test
    void failures() {
        for (AddToMcpkitInputData input : new AddToMcpkitInputData[]{null,
                new AddToMcpkitInputData(null, "m1"), new AddToMcpkitInputData(" ", "m1")}) {
            Dao dao = new Dao();
            Result result = new Result();
            new AddToMcpkitInteractor(dao, result).excute(input);
            assertEquals(AddToMcpkitFailure.NOT_LOGGED_IN, result.error);
            assertTrue(dao.lookups == 0 && dao.saves == 0, "invalid input avoids database access");
        }
        for (AddToMcpkitInputData input : new AddToMcpkitInputData[]{
                new AddToMcpkitInputData("u1", null), new AddToMcpkitInputData("u1", " ")}) {
            Dao dao = new Dao();
            Result result = new Result();
            new AddToMcpkitInteractor(dao, result).excute(input);
            assertEquals(AddToMcpkitFailure.NOT_FOUND, result.error);
            assertTrue(dao.lookups == 0 && dao.saves == 0, "invalid input avoids database access");
        }
        for (String failAt : List.of("exists", "save")) {
            for (DataAccessException.Kind kind : DataAccessException.Kind.values()) {
                Dao dao = new Dao();
                dao.failAt = failAt;
                dao.failure = new DataAccessException(kind, "internal database details");
                Result result = new Result();
                new AddToMcpkitInteractor(dao, result).excute(new AddToMcpkitInputData("u1", "m1"));
                assertTrue(result.failures == 1 && result.successes == 0 && !dao.saved,
                        "database errors report only failure");
                assertEquals(AddToMcpkitFailure.from(kind), result.error, failAt + " " + kind);
                assertEquals(failAt.equals("save") ? 1 : 0, dao.saves, "lookup failure does not save");
            }
            Dao dao = new Dao();
            dao.failAt = failAt;
            dao.failure = new IllegalStateException("unexpected state");
            Result result = new Result();
            new AddToMcpkitInteractor(dao, result).excute(new AddToMcpkitInputData("u1", "m1"));
            assertEquals(AddToMcpkitFailure.UNEXPECTED, result.error, failAt + " illegal state");
        }
        for (AddToMcpkitInputData input : List.of(new AddToMcpkitInputData("missing", "m1"),
                new AddToMcpkitInputData("u1", "missing"))) {
            Dao dao = new Dao();
            Result result = new Result();
            new AddToMcpkitInteractor(dao, result).excute(input);
            assertEquals(AddToMcpkitFailure.NOT_FOUND, result.error);
            assertEquals(0, dao.saves, "missing record skips the save");
        }
    }

    @Test
    void duplicateIsReportedAsAlreadyInKit() {
        Dao dao = new Dao();
        new AddToMcpkitInteractor(dao, new Result()).excute(new AddToMcpkitInputData("u1", "m1"));
        Result duplicate = new Result();
        new AddToMcpkitInteractor(dao, duplicate).excute(new AddToMcpkitInputData("u1", "m1"));
        assertEquals(AddToMcpkitFailure.ALREADY_IN_KIT, duplicate.error);
    }

    @Test
    void controllerAndPresentation() {
        Dao dao = new Dao();
        McpkitViewModel model = new McpkitViewModel();
        McpData existingData = new McpData("existing", "Existing", "", "https://existing.example.com/mcp", List.of());
        model.setState(new McpkitState("", false, List.of(existingData)));
        AtomicInteger listUpdates = new AtomicInteger();
        model.stateProperty().addListener((observable, previous, current) -> listUpdates.incrementAndGet());
        List<Runnable> queue = new ArrayList<>();
        NoticeViewModel notices = new NoticeViewModel(Runnable::run);
        List<Notice> shown = new ArrayList<>();
        notices.setListener(shown::add);
        AddToMcpkitPresenter presenter = new AddToMcpkitPresenter(notices, model, queue::add);
        AddToMcpkitController controller =
                new AddToMcpkitController(new AddToMcpkitInteractor(dao, presenter));

        controller.execute("u1", "m1");
        assertEquals(1, dao.saves, "server ID and user ID reach the DAO");
        assertEquals(NoticeType.SUCCESS, shown.get(0).type(), "success shows a success toast");
        assertTrue(queue.size() == 1 && listUpdates.get() == 0
                && model.getState().getMcpkitList().equals(List.of(existingData)),
                "the list update waits for the UI dispatcher");
        queue.remove(0).run();
        assertEquals(List.of("m1"), model.getState().getMcpkitList().stream().map(McpData::mcpId).toList(),
                "success shows the MCP kit returned by the save");
        assertEquals(1, listUpdates.get(), "a successful add updates the MCP kit list once");

        controller.execute("u1", "m1");
        assertEquals(NoticeType.INFO, shown.get(1).type(), "a duplicate is information, not an error");
        assertTrue(queue.isEmpty() && listUpdates.get() == 1, "a failed add leaves the MCP kit list alone");

        int previousLookups = dao.lookups;
        controller.execute(null, "m1");
        assertEquals(previousLookups, dao.lookups, "controller uses the current session on each call");
        assertEquals(NoticeType.ERROR, shown.get(2).type());

        presenter.prepareFailView(AddToMcpkitFailure.SERVER_UNREACHABLE);
        presenter.prepareFailView(AddToMcpkitFailure.NOT_CONFIGURED);
        presenter.prepareFailView(AddToMcpkitFailure.UNEXPECTED);
        presenter.prepareRequestFailureView();
        assertEquals(List.of(CommonNotices.serverUnreachable(), CommonNotices.notConfigured(),
                CommonNotices.unexpected(), CommonNotices.unexpected()), shown.subList(3, 7));
    }

    private static final class Dao implements AddToMcpkitDataAccessInterface {
        private boolean saved;
        private boolean confirmedExists;
        private int saves;
        private int lookups;
        private String failAt = "";
        private RuntimeException failure;

        @Override
        public boolean exists(String userId, String serverId) {
            lookups++;
            failIf("exists");
            confirmedExists = "u1".equals(userId) && "m1".equals(serverId);
            return confirmedExists;
        }

        @Override
        public List<McpServer> save(String userId, String serverId) {
            if (!confirmedExists || !"u1".equals(userId) || !"m1".equals(serverId)) {
                throw new AssertionError("Save must use the same IDs as a successful existence check");
            }
            confirmedExists = false;
            saves++;
            failIf("save");
            if (saved) {
                throw new IllegalArgumentException("Duplicate association");
            }
            saved = true;
            return List.of(new McpServer("Weather", "", "m1", "https://weather.example.com/mcp"));
        }

        private void failIf(String operation) {
            if (failAt.equals(operation)) {
                throw failure;
            }
        }
    }

    private static final class Result implements AddToMcpkitOutputBoundary {
        private int successes;
        private int failures;
        private AddToMcpkitFailure error;
        private AddToMcpkitOutputData output;

        public void prepareSuccessView(AddToMcpkitOutputData data) {
            successes++;
            output = data;
        }

        public void prepareFailView(AddToMcpkitFailure failure) {
            failures++;
            error = failure;
        }
    }
}
