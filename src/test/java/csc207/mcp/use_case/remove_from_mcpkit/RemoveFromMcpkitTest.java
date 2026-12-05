package csc207.mcp.use_case.remove_from_mcpkit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import csc207.mcp.app.RemoveFromMcpkitFactory;
import csc207.mcp.app.WiredController;
import csc207.mcp.entity.McpServer;
import csc207.mcp.interface_adapter.mcpkit.McpkitState;
import csc207.mcp.interface_adapter.mcpkit.McpkitViewModel;
import csc207.mcp.interface_adapter.remove_from_mcpkit.RemoveFromMcpkitController;
import csc207.mcp.use_case.mcp_data.McpData;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Checks removing a server from a user's MCP kit; no network, database, or UI. */
class RemoveFromMcpkitTest {
    private static final McpServer WEATHER =
            new McpServer("Weather", "Forecasts", "m1", "https://weather.example.com/mcp");
    private static final McpServer SEARCH =
            new McpServer("Search", "Web search", "m2", "https://search.example.com/mcp");

    private Dao dao;
    private RemoveFromMcpkitOutputData output;
    private RemoveFromMcpkitInteractor interactor;

    @BeforeEach
    void setUp() {
        dao = new Dao();
        dao.kits.put("u1", new ArrayList<>(List.of(WEATHER, SEARCH)));
        interactor = new RemoveFromMcpkitInteractor(dao, data -> output = data);
    }

    private static List<String> ids(List<McpData> kit) {
        return kit.stream().map(McpData::mcpId).toList();
    }

    @Test
    void removesTheServerAndReturnsTheUpdatedKit() {
        interactor.removeFromMcpkit(new RemoveFromMcpkitInputData("u1", "m1"));
        assertTrue(output.isRemoved());
        assertEquals("m1", output.getMcpId());
        assertEquals(List.of("m2"), ids(output.getMcpkitList()), "the result shows the new kit");
        assertEquals(List.of("u1/m1"), dao.calls, "one data-access call does the whole removal");
    }

    @Test
    void serverNotInTheKitIsNotRemoved() {
        interactor.removeFromMcpkit(new RemoveFromMcpkitInputData("u1", "m3"));
        assertFalse(output.isRemoved());
        assertEquals("m3", output.getMcpId(), "the result still names the server");
        assertEquals(List.of("m1", "m2"), ids(output.getMcpkitList()), "the kit is unchanged");
        assertEquals(1, dao.calls.size());
    }

    @Test
    void unknownServerKeepsTheCurrentKit() {
        interactor.removeFromMcpkit(new RemoveFromMcpkitInputData("u1", "missing"));
        assertFalse(output.isRemoved());
        assertEquals(List.of("m1", "m2"), ids(output.getMcpkitList()),
                "the current kit stays on screen");
        assertEquals(1, dao.calls.size());
    }

    @Test
    void unknownUserGetsAnEmptyKit() {
        interactor.removeFromMcpkit(new RemoveFromMcpkitInputData("nobody", "m1"));
        assertFalse(output.isRemoved());
        assertTrue(output.getMcpkitList().isEmpty());
    }

    @Test
    void factoryAssemblyUpdatesTheSharedViewModel() {
        McpkitViewModel model = new McpkitViewModel();
        List<Runnable> queue = new ArrayList<>();
        WiredController<RemoveFromMcpkitController> wired =
                RemoveFromMcpkitFactory.create(dao, model, queue::add);

        wired.controller().execute("u1", "m2");
        assertTrue(model.getState().getMcpkitList().isEmpty(), "results wait for the UI");
        queue.remove(0).run();
        McpkitState removed = model.getState();
        assertTrue(removed.getStatus());
        assertEquals(List.of("m1"), ids(removed.getMcpkitList()));
        assertEquals("Removed from your MCP kit.", removed.getMessage(),
                "the message is readable text, not debug output");

        wired.controller().execute("u1", "m2");
        queue.remove(0).run();
        assertFalse(model.getState().getStatus());
        assertEquals("This server is not in your MCP kit.", model.getState().getMessage());

        wired.onRequestFailure().run();
        queue.remove(0).run();
        assertFalse(model.getState().getStatus());
        assertEquals(List.of("m1"), ids(model.getState().getMcpkitList()),
                "a request failure keeps the kit that is on screen");
    }

    /** In-memory per-user kits; records every removal request. */
    private static final class Dao implements RemoveFromMcpkitDataAccessInterface {
        final Map<String, List<McpServer>> kits = new HashMap<>();
        final List<String> calls = new ArrayList<>();

        @Override
        public RemoveResult removeFromUserMcpkit(String userId, String mcpId) {
            calls.add(userId + "/" + mcpId);
            List<McpServer> kit = kits.getOrDefault(userId, new ArrayList<>());
            boolean removed = kit.removeIf(server -> server.getMcpId().equals(mcpId));
            return new RemoveResult(removed, kit);
        }
    }
}
