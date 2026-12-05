package csc207.mcp.use_case.search_market;

import csc207.mcp.use_case.mcp_data.McpData;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/** Ranks marketplace servers by how closely their names match the keyword. */
public final class SearchMarketInteractor implements SearchMarketInputBoundary {
    private final SearchMarketOutputBoundary presenter;
    private final NameScorer nameScorer;

    public SearchMarketInteractor(SearchMarketOutputBoundary presenter, NameScorer nameScorer) {
        this.presenter = Objects.requireNonNull(presenter);
        this.nameScorer = Objects.requireNonNull(nameScorer);
    }

    @Override
    public void excute(SearchMarketInputData data) {
        if (data == null || data.getKeyword() == null) {
            presenter.prepareFailView("Please provide a search keyword.");
            return;
        }

        String keyword = data.getKeyword();
        if (keyword.isBlank()) {
            return;
        }
        List<McpData> matchedMcps;
        try {
            matchedMcps = rankMatches(keyword, data.getCatalog());
        } catch (RuntimeException failure) {
            presenter.prepareFailView("Unable to search marketplace servers. Please try again.");
            return;
        }
        presenter.prepareSuccessView(new SearchMarketOutputData(keyword, matchedMcps));
    }

    private List<McpData> rankMatches(String keyword, List<McpData> catalog) {
        List<ScoredMcp> matches = new ArrayList<>();
        for (McpData mcp : catalog) {
            double score = nameScorer.score(mcp.name(), keyword);
            if (score > 0.0) {
                matches.add(new ScoredMcp(mcp, score));
            }
        }
        // List.sort is stable, so equal scores retain their catalog order.
        matches.sort(Comparator.comparingDouble(ScoredMcp::score).reversed());
        return matches.stream().map(ScoredMcp::mcp).toList();
    }

    private record ScoredMcp(McpData mcp, double score) {}
}
