package csc207.mcp.use_case.search_market;

import csc207.mcp.app.SearchMarketFactory;
import csc207.mcp.interface_adapter.search_market.SearchMarketController;
import csc207.mcp.interface_adapter.search_market.SearchMarketViewModel;
import java.util.List;

/** Standalone checks for the name-only search flow. */
public final class SearchMarketTest {
    public static void main(String[] args) {
        SearchMarketViewModel model = new SearchMarketViewModel();
        SearchMarketController controller = SearchMarketFactory.create(model, Runnable::run);
        List<String> names = List.of("Weather", "Web Browser", "Web Search", "Calendar", "Web Browser");

        controller.execute(" WEB ", names);
        check(model.isSuccessful() && model.getMatchedNames().equals(List.of("Web Browser", "Web Search", "Weather")),
                "Search is case-insensitive, ranks stronger matches first, and removes duplicate names");

        SearchMarketViewModel.Result previousResult = model.getState();
        for (String blank : List.of("", "   ")) {
            controller.execute(blank, names);
            check(model.getState() == previousResult, "Blank search leaves the previous result untouched");
        }

        controller.execute("zzz", names);
        check(model.isSuccessful() && model.getMatchedNames().isEmpty(), "No matches returns an empty result");

        controller.execute(null, names);
        check(!model.isSuccessful() && !model.getErrorMessage().isEmpty(), "Missing keyword reports failure");
        System.out.println("SearchMarket checks passed: 5");
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
