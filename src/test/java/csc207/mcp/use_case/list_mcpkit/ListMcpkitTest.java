package csc207.mcp.use_case.list_mcpkit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import csc207.mcp.app.ListMcpkitFactory;
import csc207.mcp.app.WiredController;
import csc207.mcp.entity.McpServer;
import csc207.mcp.entity.Tool;
import csc207.mcp.interface_adapter.list_mcpkit.ListMcpkitController;
import csc207.mcp.interface_adapter.mcpkit.McpkitState;
import csc207.mcp.interface_adapter.mcpkit.McpkitViewModel;
import csc207.mcp.use_case.mcp_data.McpData;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Checks listing a user's MCP kit; no network, database, or UI. */
class ListMcpkitTest {
    private final Map<String, List<McpServer>> kits = new HashMap<>();
    private final List<String> lookups = new ArrayList<>();
    private ListMcpkitOutputData output;
    private ListMcpkitInteractor interactor;

    @BeforeEach
    void setUp() {
        McpServer weather = new McpServer("Weather", "Forecasts", "m1",
                "https://weather.example.com/mcp");
        weather.addTool(new Tool("get_forecast", "Get forecast", Tool.DEFAULT_INPUT_SCHEMA));
        weather.addTool(new Tool("get_alerts", "Get alerts", Tool.DEFAULT_INPUT_SCHEMA));
        kits.put("u1", List.of(weather,
                new McpServer("Search", "Web search", "m2", "https://search.example.com/mcp")));
        kits.put("empty", List.of());
        ListMcpkitDataAccessInterface dao = userId -> {
            lookups.add(userId);
            return kits.get(userId);
        };
        interactor = new ListMcpkitInteractor(dao, data -> output = data);
    }

    @Test
    void listsTheUsersServersAsDtos() {
        interactor.listMcpkit(new ListMcpkitInputData("u1"));
        assertTrue(output.isSuccess());
        List<McpData> kit = output.getMcpkitList();
        assertEquals(List.of("m1", "m2"), kit.stream().map(McpData::mcpId).toList());
        assertEquals(2, kit.get(0).tools().size(), "tools come along with each server");
        assertEquals("https://weather.example.com/mcp", kit.get(0).url());
    }

    @Test
    void emptyKitIsASuccessWithNoServers() {
        interactor.listMcpkit(new ListMcpkitInputData("empty"));
        assertTrue(output.isSuccess());
        assertTrue(output.getMcpkitList().isEmpty());
        assertFalse(output.getMessage().isBlank());
    }

    @Test
    void outputTreatsAMissingListAsEmpty() {
        assertTrue(new ListMcpkitOutputData(null, true, "x").getMcpkitList().isEmpty());
    }

    @Test
    void missingKitIsReportedAsFailure() {
        interactor.listMcpkit(new ListMcpkitInputData("nobody"));
        assertFalse(output.isSuccess(), "a null answer from the DAO is a failure");
        assertTrue(output.getMcpkitList().isEmpty());
    }

    @Test
    void invalidUserIdIsRejectedWithoutCallingTheDao() {
        for (ListMcpkitInputData input : new ListMcpkitInputData[] {null,
                new ListMcpkitInputData(null), new ListMcpkitInputData("  ")}) {
            output = null;
            interactor.listMcpkit(input);
            assertFalse(output.isSuccess(), "invalid input is rejected");
        }
        assertTrue(lookups.isEmpty(), "the DAO is never asked for an invalid user");
    }

    @Test
    void factoryAssemblyUpdatesTheSharedViewModel() {
        McpkitViewModel model = new McpkitViewModel();
        List<Runnable> queue = new ArrayList<>();
        WiredController<ListMcpkitController> wired =
                ListMcpkitFactory.create(kits::get, model, queue::add);

        wired.controller().execute("u1");
        assertTrue(model.getState().getMcpkitList().isEmpty(), "results wait for the UI");
        queue.remove(0).run();
        McpkitState state = model.getState();
        assertTrue(state.getStatus());
        assertEquals(2, state.getMcpCount());
        assertEquals(2, state.getToolCount(), "two tools on Weather, none on Search");

        wired.onRequestFailure().run();
        queue.remove(0).run();
        assertFalse(model.getState().getStatus());
        assertFalse(model.getState().getMessage().isBlank(), "a request failure shows a message");
    }
}
