package csc207.mcp.use_case.search_market;

import java.util.List;
import java.util.Objects;

/** Immutable search results containing server names in display order. */
public final class SearchMarketOutputData {
    private final String keyword;
    private final List<String> matchedNames;

    public SearchMarketOutputData(String keyword, List<String> matchedNames) {
        this.keyword = Objects.requireNonNull(keyword);
        this.matchedNames = List.copyOf(matchedNames);
    }

    public String getKeyword() { return keyword; }
    public List<String> getMatchedNames() { return matchedNames; }
}
