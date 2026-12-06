package csc207.mcp.use_case.search_market;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import csc207.mcp.app.SearchMarketFactory;
import csc207.mcp.interface_adapter.search_market.SearchMarketController;
import csc207.mcp.interface_adapter.search_market.SearchMarketPresenter;
import csc207.mcp.interface_adapter.search_market.SearchMarketViewModel;
import csc207.mcp.use_case.mcp_data.McpData;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Checks for the marketplace search flow. */
class SearchMarketTest {
    private static final List<McpData> NAMES = List.of(
            mcp("weather", "Weather"),
            mcp("browser-1", "Web Browser"),
            mcp("web-search", "Web Search"),
            mcp("calendar", "Calendar"),
            mcp("browser-2", "Web Browser"));

    private SearchMarketViewModel model;
    private SearchMarketController controller;

    @BeforeEach
    void setUp() {
        model = new SearchMarketViewModel();
        controller = SearchMarketFactory.create(model, Runnable::run);
    }

    @Test
    void ranksCaseInsensitiveMatchesAndKeepsCatalogOrderForTies() {
        controller.execute(" WEB ", NAMES);
        assertTrue(model.isSuccessful());
        assertEquals(List.of("browser-1", "web-search", "browser-2", "weather"),
                model.getMatchedMcps().stream().map(McpData::mcpId).toList(),
                "Search is case-insensitive, ranks stronger matches first, and keeps catalog "
                        + "order for servers with the same score");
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
        assertTrue(model.isSuccessful() && model.getMatchedMcps().isEmpty(),
                "No matches returns an empty result");
    }

    @Test
    void missingKeywordReportsFailure() {
        controller.execute(null, NAMES);
        assertFalse(model.isSuccessful());
        assertFalse(model.getErrorMessage().isEmpty(), "Missing keyword reports failure");
    }

    @Test
    void missingRequestReportsFailure() {
        controller.execute("web", NAMES);
        interactorScoringWith((name, keyword) -> 1.0).excute(null);
        assertFalse(model.isSuccessful());
    }

    @Test
    void scorerFailureReportsFailure() {
        controller.execute("web", NAMES);
        interactorScoringWith((name, keyword) -> {
            throw new IllegalStateException("scorer broke");
        }).excute(new SearchMarketInputData("web", NAMES));
        assertFalse(model.isSuccessful());
        assertEquals("Unable to search marketplace servers. Please try again.",
                model.getErrorMessage());
    }

    /** Builds the interactor directly, to swap in a scorer, reporting to the shared model. */
    private SearchMarketInteractor interactorScoringWith(NameScorer scorer) {
        return new SearchMarketInteractor(new SearchMarketPresenter(model, Runnable::run), scorer);
    }

    private static McpData mcp(String id, String name) {
        return new McpData(id, name, "", "https://example.test/mcp/" + id, List.of());
    }
}
