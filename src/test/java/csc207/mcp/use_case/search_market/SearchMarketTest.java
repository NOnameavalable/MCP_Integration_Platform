package csc207.mcp.use_case.search_market;

import csc207.mcp.app.SearchMarketFactory;
import csc207.mcp.interface_adapter.search_market.SearchMarketController;
import csc207.mcp.interface_adapter.search_market.SearchMarketViewModel;
import csc207.mcp.use_case.mcp_data.McpData;
import java.util.List;

/** Standalone checks for ranked marketplace search results. */
public final class SearchMarketTest {
    public static void main(String[] args) {
        SearchMarketViewModel model = new SearchMarketViewModel();
        SearchMarketController controller = SearchMarketFactory.create(model, Runnable::run);
        List<McpData> catalog = List.of(
                server("weather", "Weather"),
                server("browser-primary", "Web Browser"),
                server("web-search", "Web Search"),
                server("calendar", "Calendar"),
                server("browser-secondary", "Web Browser"));

        controller.execute(" WEB ", catalog);
        List<String> matchedIds = model.getMatchedMcps().stream().map(McpData::mcpId).toList();
        check(model.isSuccessful() && matchedIds.equals(List.of(
                        "browser-primary", "web-search", "browser-secondary", "weather")),
                "Search ranks stronger matches first and retains catalog order for tied records");

        SearchMarketViewModel.Result previousResult = model.getState();
        for (String blank : List.of("", "   ")) {
            controller.execute(blank, catalog);
            check(model.getState() == previousResult, "Blank search leaves the previous result untouched");
        }

        controller.execute("zzz", catalog);
        check(model.isSuccessful() && model.getMatchedMcps().isEmpty(),
                "No matches returns an empty result");

        controller.execute(null, catalog);
        check(!model.isSuccessful() && !model.getErrorMessage().isEmpty(),
                "Missing keyword reports failure");
        System.out.println("SearchMarket checks passed: 5");
    }

    private static McpData server(String id, String name) {
        return new McpData(id, name, "", "https://example.test/mcp/" + id, List.of());
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
