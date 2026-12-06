package csc207.mcp.use_case.search_market;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import csc207.mcp.use_case.mcp_data.McpData;
import java.util.List;
import org.junit.jupiter.api.Test;

class SearchMarketGapTest {
    private static final class Out implements SearchMarketOutputBoundary {
        String error;
        SearchMarketOutputData data;

        @Override
        public void prepareSuccessView(SearchMarketOutputData data) {
            this.data = data;
        }

        @Override
        public void prepareFailView(String errorMessage) {
            this.error = errorMessage;
        }
    }

    @Test
    void missingDataOrKeywordFails() {
        for (SearchMarketInputData input : new SearchMarketInputData[] {
                null, new SearchMarketInputData(null, List.of())}) {
            Out out = new Out();
            new SearchMarketInteractor(out, (n, k) -> 1.0).excute(input);
            assertEquals("Please provide a search keyword.", out.error);
        }
    }

    @Test
    void scorerFailureIsReported() {
        Out out = new Out();
        McpData mcp = new McpData("m1", "Weather", "", "https://w.example/mcp", List.of());
        new SearchMarketInteractor(out, (n, k) -> {
            throw new IllegalStateException("scorer broke");
        }).excute(new SearchMarketInputData("wea", List.of(mcp)));
        assertEquals("Unable to search marketplace servers. Please try again.", out.error);
        assertNull(out.data);
    }
}
