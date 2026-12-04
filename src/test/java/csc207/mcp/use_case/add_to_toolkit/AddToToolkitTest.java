package csc207.mcp.use_case.add_to_toolkit;

import csc207.mcp.interface_adapter.Session;
import csc207.mcp.interface_adapter.add_to_toolkit.AddToToolkitController;
import csc207.mcp.interface_adapter.add_to_toolkit.AddToToolkitPresenter;
import csc207.mcp.interface_adapter.mcpkit.McpkitState;
import csc207.mcp.interface_adapter.mcpkit.McpkitViewModel;
import csc207.mcp.use_case.login.LoginOutputData;
import csc207.mcp.use_case.mcp_data.McpData;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

/** Standalone business-flow checks; no database or JavaFX application startup needed. */
public final class AddToToolkitTest {
    private static int checks;

    public static void main(String[] args) {
        addition();
        failures();
        controllerAndPresentation();
        System.out.println("Add-to-toolkit checks passed: " + checks);
    }

    private static void addition() {
        Dao dao = new Dao();
        Result result = new Result();
        new AddToToolkitInteractor(dao, result).excute(new AddToToolkitInputData("u1", "m1"));
        check(dao.saved && result.successes == 1 && result.failures == 0, "saved before success");
        check(result.output.getUserId().equals("u1") && result.output.getServerId().equals("m1"),
                "output identifies the saved association");

        Result duplicate = new Result();
        new AddToToolkitInteractor(dao, duplicate).excute(new AddToToolkitInputData("u1", "m1"));
        check(duplicate.failures == 1 && duplicate.successes == 0 && dao.saves == 2,
                "duplicate rejection comes from saving the association");
    }

    private static void failures() {
        for (AddToToolkitInputData input : new AddToToolkitInputData[]{null,
                new AddToToolkitInputData(null, "m1"), new AddToToolkitInputData(" ", "m1"),
                new AddToToolkitInputData("u1", null), new AddToToolkitInputData("u1", " ")}) {
            Dao dao = new Dao();
            Result result = new Result();
            new AddToToolkitInteractor(dao, result).excute(input);
            check(result.failures == 1 && dao.lookups == 0 && dao.saves == 0,
                    "invalid input avoids database access");
        }
        for (String failAt : List.of("exists", "save")) {
            Dao dao = new Dao();
            dao.failAt = failAt;
            Result result = new Result();
            new AddToToolkitInteractor(dao, result).excute(new AddToToolkitInputData("u1", "m1"));
            check(result.failures == 1 && result.successes == 0 && result.output == null && !dao.saved,
                    "database errors report only failure");
            check(!result.error.contains("internal database details") && !result.error.contains("not found"),
                    "database errors use a frontend message distinct from missing records");
            check(dao.saves == (failAt.equals("save") ? 1 : 0), "lookup failure does not save");
        }
        for (AddToToolkitInputData input : List.of(new AddToToolkitInputData("missing", "m1"),
                new AddToToolkitInputData("u1", "missing"))) {
            Dao dao = new Dao();
            Result result = new Result();
            new AddToToolkitInteractor(dao, result).excute(input);
            check(result.failures == 1 && result.error.contains("not found") && dao.saves == 0,
                    "missing record skips the save");
        }
    }

    private static void controllerAndPresentation() {
        Dao dao = new Dao();
        Session session = new Session();
        session.login(new LoginOutputData("u1", "user", "user@example.com"));
        McpkitViewModel model = new McpkitViewModel();
        McpData existingData = new McpData("existing", "Existing", "", "https://existing.example.com/mcp", List.of());
        model.setState(new McpkitState("", false, List.of(existingData)));
        AtomicInteger notifications = new AtomicInteger();
        model.stateProperty().addListener((observable, previous, current) -> notifications.incrementAndGet());
        List<Runnable> queue = new ArrayList<>();
        AddToToolkitPresenter presenter = new AddToToolkitPresenter(model, queue::add);
        AddToToolkitInteractor interactor = new AddToToolkitInteractor(dao, presenter);
        AddToToolkitController controller = new AddToToolkitController(interactor, session);
        controller.execute("m1");
        check(dao.saves == 1 && queue.size() == 1 && !model.getState().getStatus()
                && notifications.get() == 0 && model.getState().getMcpkitList().equals(List.of(existingData)),
                "server ID, session, persistence, and UI dispatch are connected");
        queue.remove(0).run();
        McpkitState success = model.getState();
        check(success.getStatus() && success.getMcpkitList().equals(List.of(existingData))
                && !success.getMessage().isBlank(), "presenter reports success and preserves the displayed list");
        check(notifications.get() == 1, "successful addition notifies toolkit observers once");

        controller.execute("m1");
        queue.remove(0).run();
        check(!model.getState().getStatus() && model.getState().getMcpkitList().equals(success.getMcpkitList())
                && !model.getState().getMessage().isBlank(), "failure preserves current toolkit and updates message");
        check(notifications.get() == 2, "failed addition notifies toolkit observers once");
        check(success.getStatus(), "previous result remains unchanged");
        controller.execute(null);
        queue.remove(0).run();
        check(!model.getState().getStatus() && dao.saves == 2, "null server ID rejected");

        session.logout();
        int previousLookups = dao.lookups;
        controller.execute("m1");
        queue.remove(0).run();
        check(!model.getState().getStatus() && dao.lookups == previousLookups,
                "controller uses current session on each call");
        check(model.getState().getMcpkitList().equals(success.getMcpkitList()),
                "invalid requests preserve the displayed toolkit");

        // A failure dispatched later should preserve the state present when it is displayed.
        presenter.prepareFailView("Unable to add.");
        McpData refreshed = new McpData("refreshed", "Refreshed", "", "https://refreshed.example.com/mcp", List.of());
        model.setState(new McpkitState("Loaded", true, List.of(refreshed)));
        queue.remove(0).run();
        check(!model.getState().getStatus() && model.getState().getMcpkitList().equals(List.of(refreshed)),
                "queued failure preserves a newer toolkit refresh");
    }

    private static final class Dao implements AddToToolkitDataAccessInterface {
        private boolean saved;
        private boolean confirmedExists;
        private int saves;
        private int lookups;
        private String failAt = "";

        @Override
        public boolean exists(String userId, String serverId) {
            lookups++;
            failIf("exists");
            confirmedExists = "u1".equals(userId) && "m1".equals(serverId);
            return confirmedExists;
        }

        @Override
        public void save(String userId, String serverId) {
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
        }

        private void failIf(String operation) {
            if (failAt.equals(operation)) {
                throw new IllegalStateException("internal database details");
            }
        }
    }

    private static final class Result implements AddToToolkitOutputBoundary {
        private int successes;
        private int failures;
        private String error;
        private AddToToolkitOutputData output;

        public void prepareSuccessView(AddToToolkitOutputData data) {
            successes++;
            output = data;
        }

        public void prepareFailView(String errorMessage) {
            failures++;
            error = errorMessage;
        }
    }

    private static void check(boolean condition, String message) {
        if (!condition) { throw new AssertionError(message); }
        checks++;
    }
}
