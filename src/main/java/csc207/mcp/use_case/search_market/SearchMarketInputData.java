package csc207.mcp.use_case.search_market;

import csc207.mcp.use_case.mcp_data.McpData;
import java.util.List;

/**
 * Carries the keyword and the currently loaded marketplace catalog.
 * Input validation and search processing are handled by the search interactor.
 */
public class SearchMarketInputData {
    /** The keyword entered to search for marketplace servers. */
    private final String keyword;
    private final List<McpData> catalog;

    /**
     * Creates the input data for a marketplace search request.
     *
     * @param keyword the keyword used to search for marketplace servers
     * @param catalog the loaded marketplace servers in catalog order
     */
    public SearchMarketInputData(String keyword, List<McpData> catalog) {
        this.keyword = keyword;
        this.catalog = List.copyOf(catalog);
    }

    /**
     * Returns the keyword supplied for the marketplace search.
     *
     * @return the search keyword
     */
    public String getKeyword() {
        return keyword;
    }

    /** Returns the servers in their original catalog order. */
    public List<McpData> getCatalog() {
        return catalog;
    }
}
