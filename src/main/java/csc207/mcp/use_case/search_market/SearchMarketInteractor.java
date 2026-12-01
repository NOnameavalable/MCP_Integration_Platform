package csc207.mcp.use_case.search_market;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** Ranks the server names supplied by the marketplace view. */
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
        List<String> matchedNames;
        try {
            List<String> serverNames = data.getServerNames();
            matchedNames = keyword.isBlank() ? serverNames : searchServerNames(keyword, serverNames);
        } catch (RuntimeException failure) {
            presenter.prepareFailView("Unable to search marketplace servers. Please try again.");
            return;
        }
        presenter.prepareSuccessView(new SearchMarketOutputData(keyword, matchedNames));
    }

    /** Scores each name once and keeps the catalog order for ties. */
    private List<String> searchServerNames(String keyword, List<String> serverNames) {
        Map<String, Double> scores = new LinkedHashMap<>();
        for (String serverName : new LinkedHashSet<>(serverNames)) {
            double score = nameScorer.score(serverName, keyword);
            if (score > 0.0) {
                scores.put(serverName, score);
            }
        }
        return scores.entrySet().stream()
                .sorted(Map.Entry.<String, Double>comparingByValue().reversed())
                .map(Map.Entry::getKey)
                .toList();
    }
}
