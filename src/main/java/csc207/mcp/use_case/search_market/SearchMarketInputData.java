package csc207.mcp.use_case.search_market;

import java.util.List;

/**
 * Carries the keyword and the currently loaded marketplace server names.
 * Input validation and search processing are handled by the search interactor.
 */
public class SearchMarketInputData {
    /** The keyword entered to search for marketplace servers. */
    private final String keyword;
    private final List<String> serverNames;

    /**
     * Creates the input data for a marketplace search request.
     *
     * @param keyword the keyword used to search for marketplace servers
     * @param serverNames the server names from the loaded marketplace catalog
     */
    public SearchMarketInputData(String keyword, List<String> serverNames) {
        this.keyword = keyword;
        this.serverNames = List.copyOf(serverNames);
    }

    /**
     * Returns the keyword supplied for the marketplace search.
     *
     * @return the search keyword
     */
    public String getKeyword() {
        return keyword;
    }

    /** Returns the names in their original catalog order. */
    public List<String> getServerNames() {
        return serverNames;
    }
}
