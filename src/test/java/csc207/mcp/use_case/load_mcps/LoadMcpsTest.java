package csc207.mcp.use_case.load_mcps;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import csc207.mcp.app.LoadMcpsFactory;
import csc207.mcp.app.WiredController;
import csc207.mcp.entity.Mcp;
import csc207.mcp.entity.Tool;
import csc207.mcp.interface_adapter.MarketViewModel;
import csc207.mcp.interface_adapter.load_mcps.LoadMcpsController;
import csc207.mcp.use_case.mcp_data.McpData;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Checks loading the marketplace catalog; no network, database, or UI. */
class LoadMcpsTest {
    private static final String SCHEMA =
            "{\"type\":\"object\",\"properties\":{\"city\":{\"type\":\"string\"}}}";

    private static Mcp weather() {
        return new Mcp("Weather", "Forecasts", "m1", "https://weather.example.com/mcp",
                List.of(new Tool("get_forecast", "Get forecast", SCHEMA)));
    }

    @Test
    void catalogIsMappedToDtos() {
        Result result = new Result();
        new LoadMcpsInteractor(() -> List.of(weather()), result).execute();
        assertEquals(1, result.successes);
        McpData mcp = result.output.getMcps().get(0);
        assertEquals("m1", mcp.mcpId());
        assertEquals("Weather", mcp.name());
        assertEquals("https://weather.example.com/mcp", mcp.url());
        assertEquals("get_forecast", mcp.tools().get(0).name());
        assertEquals(List.of("city"), mcp.tools().get(0).parameterNames(),
                "parameter names are derived from the input schema");
    }

    @Test
    void emptyCatalogIsASuccess() {
        Result result = new Result();
        new LoadMcpsInteractor(List::of, result).execute();
        assertEquals(1, result.successes);
        assertTrue(result.output.getMcps().isEmpty());
    }

    @Test
    void dataAccessFailureReportsASanitizedMessage() {
        Result result = new Result();
        new LoadMcpsInteractor(() -> {
            throw new IllegalStateException("db password is hunter2");
        }, result).execute();
        assertEquals(0, result.successes);
        assertEquals(1, result.failures);
        assertFalse(result.error.contains("hunter2"), "internal details are not shown");
    }

    @Test
    void nullCatalogIsShownAsEmpty() {
        Result result = new Result();
        new LoadMcpsInteractor(() -> null, result).execute();
        assertEquals(1, result.successes);
        assertTrue(result.output.getMcps().isEmpty());
    }

    @Test
    void outputDataIsACopy() {
        List<McpData> source = new ArrayList<>();
        LoadMcpsOutputData output = new LoadMcpsOutputData(source);
        source.add(new McpData("m2", "Late", "", "https://late.example.com/mcp", List.of()));
        assertTrue(output.getMcps().isEmpty(), "later changes to the input list do not leak in");
        assertThrows(UnsupportedOperationException.class, () -> output.getMcps().clear());
    }

    @Test
    void factoryAssemblyUpdatesTheMarketViewModel() {
        MarketViewModel model = new MarketViewModel();
        List<Runnable> queue = new ArrayList<>();
        WiredController<LoadMcpsController> wired =
                LoadMcpsFactory.create(() -> List.of(weather()), model, queue::add);

        wired.controller().execute();
        assertFalse(model.isLoaded(), "results wait for the UI dispatcher");
        queue.remove(0).run();
        assertTrue(model.isLoaded());
        assertEquals("m1", model.getMcps().get(0).mcpId());

        MarketViewModel.State loaded = model.getState();
        wired.onRequestFailure().run();
        queue.remove(0).run();
        assertFalse(model.isLoaded());
        assertFalse(model.getErrorMessage().isBlank(), "a request failure shows a message");
        assertTrue(loaded.isLoaded(), "earlier snapshots are unchanged");
    }

    private static final class Result implements LoadMcpsOutputBoundary {
        int successes;
        int failures;
        String error;
        LoadMcpsOutputData output;

        @Override
        public void prepareSuccessView(LoadMcpsOutputData data) {
            successes++;
            output = data;
        }

        @Override
        public void prepareFailView(String errorMessage) {
            failures++;
            error = errorMessage;
        }
    }
}
