package csc207.mcp.use_case.remove_from_mcpkit;

import csc207.mcp.entity.McpServer;
import csc207.mcp.interface_adapter.mcpkit.McpkitState;
import csc207.mcp.interface_adapter.mcpkit.McpkitViewModel;
import csc207.mcp.interface_adapter.remove_from_mcpkit.RemoveFromMcpkitController;
import csc207.mcp.interface_adapter.remove_from_mcpkit.RemoveFromMcpkitPresenter;
import java.util.ArrayList;
import java.util.List;

/** Standalone checks for removing a server; no database or JavaFX application startup needed. */
public final class RemoveFromMcpkitTest {
    private static int checks;

    public static void main(String[] args) {
        removesWithOneCall();
        reportsServerNotInMcpkit();
        databaseErrorsAreThrown();
        System.out.println("Remove-from-MCP kit checks passed: " + checks);
    }

    private static void removesWithOneCall() {
        Dao dao = new Dao(new McpServer("Weather", "", "m1", ""), new McpServer("Search", "", "m2", ""));
        McpkitViewModel viewModel = new McpkitViewModel();
        controller(dao, viewModel).execute("u1", "m1");

        check(dao.calls == 1, "a removal makes exactly one data-access call");
        McpkitState state = viewModel.getState();
        check(state.getStatus() && "Removed from your MCP kit.".equals(state.getMessage()),
                "a removal shows a readable success message");
        check(state.getMcpkitList().size() == 1 && "m2".equals(state.getMcpkitList().get(0).mcpId()),
                "the view receives the list returned with the delete");
    }

    private static void reportsServerNotInMcpkit() {
        Dao dao = new Dao(new McpServer("Search", "", "m2", ""));
        McpkitViewModel viewModel = new McpkitViewModel();
        controller(dao, viewModel).execute("u1", "missing");

        McpkitState state = viewModel.getState();
        check(dao.calls == 1, "a missed removal still makes only one call");
        check(!state.getStatus() && "This server is not in your MCP kit.".equals(state.getMessage()),
                "a missed removal shows a readable message");
        check(state.getMcpkitList().size() == 1, "a missed removal still refreshes the list");
    }

    private static void databaseErrorsAreThrown() {
        RemoveFromMcpkitDataAccessInterface failing = (userId, mcpId) -> {
            throw new IllegalStateException("database down");
        };
        McpkitViewModel viewModel = new McpkitViewModel();
        try {
            controller(failing, viewModel).execute("u1", "m1");
            throw new AssertionError("database errors must not be reported as not-in-kit");
        } catch (IllegalStateException expected) {
            check(viewModel.getState().getMessage().isEmpty(),
                    "a database error leaves the view to the request-failure path");
        }
    }

    private static RemoveFromMcpkitController controller(
            RemoveFromMcpkitDataAccessInterface dao, McpkitViewModel viewModel) {
        RemoveFromMcpkitPresenter presenter = new RemoveFromMcpkitPresenter(viewModel, Runnable::run);
        return new RemoveFromMcpkitController(new RemoveFromMcpkitInteractor(dao, presenter));
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
        checks++;
    }

    private static final class Dao implements RemoveFromMcpkitDataAccessInterface {
        private final List<McpServer> mcpkit;
        private int calls;

        Dao(McpServer... servers) {
            this.mcpkit = new ArrayList<>(List.of(servers));
        }

        @Override
        public RemoveResult removeFromUserMcpkit(String userId, String mcpId) {
            calls++;
            boolean removed = mcpkit.removeIf(server -> server.getMcpId().equals(mcpId));
            return new RemoveResult(removed, mcpkit);
        }
    }
}
