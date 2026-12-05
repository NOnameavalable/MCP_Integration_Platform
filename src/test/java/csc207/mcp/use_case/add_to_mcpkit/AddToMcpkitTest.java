package csc207.mcp.use_case.add_to_mcpkit;

import csc207.mcp.entity.McpServer;
import csc207.mcp.interface_adapter.Session;
import csc207.mcp.interface_adapter.add_to_mcpkit.AddToMcpkitController;
import csc207.mcp.interface_adapter.add_to_mcpkit.AddToMcpkitPresenter;
import csc207.mcp.interface_adapter.mcpkit.McpkitState;
import csc207.mcp.interface_adapter.mcpkit.McpkitViewModel;
import csc207.mcp.use_case.mcp_data.McpData;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

/** Standalone business-flow checks; no database or JavaFX application startup needed. */
public final class AddToMcpkitTest {
    private static int checks;

    public static void main(String[] args) {
        addition();
        failures();
        controllerAndPresentation();
        System.out.println("Add-to-MCP kit checks passed: " + checks);
    }

    private static void addition() {
        Dao dao = new Dao();
        Result result = new Result();
        new AddToMcpkitInteractor(dao, result).excute(new AddToMcpkitInputData("u1", "m1"));
        check(dao.saved && result.successes == 1 && result.failures == 0, "saved before success");
        check(result.output.getMcpkitList().size() == 1
                && "m1".equals(result.output.getMcpkitList().get(0).mcpId()),
                "output carries the MCP kit returned by the save");

        Result duplicate = new Result();
        new AddToMcpkitInteractor(dao, duplicate).excute(new AddToMcpkitInputData("u1", "m1"));
        check(duplicate.failures == 1 && duplicate.successes == 0 && dao.saves == 2,
                "duplicate rejection comes from saving the association");
    }

    private static void failures() {
        for (AddToMcpkitInputData input : new AddToMcpkitInputData[]{null,
                new AddToMcpkitInputData(null, "m1"), new AddToMcpkitInputData(" ", "m1"),
                new AddToMcpkitInputData("u1", null), new AddToMcpkitInputData("u1", " ")}) {
            Dao dao = new Dao();
            Result result = new Result();
            new AddToMcpkitInteractor(dao, result).excute(input);
            check(result.failures == 1 && dao.lookups == 0 && dao.saves == 0,
                    "invalid input avoids database access");
        }
        for (String failAt : List.of("exists", "save")) {
            Dao dao = new Dao();
            dao.failAt = failAt;
            Result result = new Result();
            new AddToMcpkitInteractor(dao, result).excute(new AddToMcpkitInputData("u1", "m1"));
            check(result.failures == 1 && result.successes == 0 && result.output == null && !dao.saved,
                    "database errors report only failure");
            check(!result.error.contains("internal database details") && !result.error.contains("not found"),
                    "database errors use a frontend message distinct from missing records");
            check(dao.saves == (failAt.equals("save") ? 1 : 0), "lookup failure does not save");
        }
        for (AddToMcpkitInputData input : List.of(new AddToMcpkitInputData("missing", "m1"),
                new AddToMcpkitInputData("u1", "missing"))) {
            Dao dao = new Dao();
            Result result = new Result();
            new AddToMcpkitInteractor(dao, result).excute(input);
            check(result.failures == 1 && result.error.contains("not found") && dao.saves == 0,
                    "missing record skips the save");
        }
    }

    private static void controllerAndPresentation() {
        Dao dao = new Dao();
        Session session = new Session();
        session.login("u1", "user", "user@example.com");
        McpkitViewModel model = new McpkitViewModel();
        McpData existingData = new McpData("existing", "Existing", "", "https://existing.example.com/mcp", List.of());
        model.setState(new McpkitState("", false, List.of(existingData)));
        AtomicInteger notifications = new AtomicInteger();
        model.stateProperty().addListener((observable, previous, current) -> notifications.incrementAndGet());
        List<Runnable> queue = new ArrayList<>();
        AddToMcpkitPresenter presenter = new AddToMcpkitPresenter(model, queue::add);
        AddToMcpkitInteractor interactor = new AddToMcpkitInteractor(dao, presenter);
        AddToMcpkitController controller = new AddToMcpkitController(interactor, session);
        controller.execute("m1");
        check(dao.saves == 1 && queue.size() == 1 && !model.getState().getStatus()
                && notifications.get() == 0 && model.getState().getMcpkitList().equals(List.of(existingData)),
                "server ID, session, persistence, and UI dispatch are connected");
        queue.remove(0).run();
        McpkitState success = model.getState();
        check(success.getStatus() && success.getMcpkitList().size() == 1
                && "m1".equals(success.getMcpkitList().get(0).mcpId())
                && !success.getMessage().isBlank(), "presenter shows the list returned by the save");
        check(notifications.get() == 1, "successful addition notifies MCP kit observers once");

        controller.execute("m1");
        queue.remove(0).run();
        check(!model.getState().getStatus() && model.getState().getMcpkitList().equals(success.getMcpkitList())
                && !model.getState().getMessage().isBlank(), "failure preserves current MCP kit and updates message");
        check(notifications.get() == 2, "failed addition notifies MCP kit observers once");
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
                "invalid requests preserve the displayed MCP kit");

        // A failure dispatched later should preserve the state present when it is displayed.
        presenter.prepareFailView("Unable to add.");
        McpData refreshed = new McpData("refreshed", "Refreshed", "", "https://refreshed.example.com/mcp", List.of());
        model.setState(new McpkitState("Loaded", true, List.of(refreshed)));
        queue.remove(0).run();
        check(!model.getState().getStatus() && model.getState().getMcpkitList().equals(List.of(refreshed)),
                "queued failure preserves a newer MCP kit refresh");
    }

    private static final class Dao implements AddToMcpkitDataAccessInterface {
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
                throw new IllegalStateException("internal database details");
            }
        }
    }

    private static final class Result implements AddToMcpkitOutputBoundary {
        private int successes;
        private int failures;
        private String error;
        private AddToMcpkitOutputData output;

        public void prepareSuccessView(AddToMcpkitOutputData data) {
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
