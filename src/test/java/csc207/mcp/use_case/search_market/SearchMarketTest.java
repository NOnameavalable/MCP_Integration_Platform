package csc207.mcp.use_case.search_market;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import csc207.mcp.app.SearchMarketFactory;
import csc207.mcp.interface_adapter.search_market.SearchMarketController;
import csc207.mcp.interface_adapter.search_market.SearchMarketViewModel;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Checks for the name-only search flow. */
class SearchMarketTest {
    private static final List<String> NAMES =
            List.of("Weather", "Web Browser", "Web Search", "Calendar", "Web Browser");

    private SearchMarketViewModel model;
    private SearchMarketController controller;

    @BeforeEach
    void setUp() {
        model = new SearchMarketViewModel();
        controller = SearchMarketFactory.create(model, Runnable::run);
    }

    @Test
    void ranksCaseInsensitiveMatchesAndRemovesDuplicates() {
        controller.execute(" WEB ", NAMES);
        assertTrue(model.isSuccessful());
        assertEquals(List.of("Web Browser", "Web Search", "Weather"), model.getMatchedNames(),
                "Search is case-insensitive, ranks stronger matches first, and removes duplicates");
    }

    @Test
    void blankSearchLeavesThePreviousResult() {
        controller.execute("web", NAMES);
        SearchMarketViewModel.Result previousResult = model.getState();
        for (String blank : List.of("", "   ")) {
            controller.execute(blank, NAMES);
            assertSame(previousResult, model.getState(),
                    "Blank search leaves the previous result untouched");
        }
    }

    @Test
    void noMatchesGivesAnEmptyResult() {
        controller.execute("zzz", NAMES);
        assertTrue(model.isSuccessful() && model.getMatchedNames().isEmpty(),
                "No matches returns an empty result");
    }

    @Test
    void missingKeywordReportsFailure() {
        controller.execute(null, NAMES);
        assertFalse(model.isSuccessful());
        assertFalse(model.getErrorMessage().isEmpty(), "Missing keyword reports failure");
    }
}
