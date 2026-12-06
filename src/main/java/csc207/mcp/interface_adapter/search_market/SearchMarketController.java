package csc207.mcp.interface_adapter.search_market;

import csc207.mcp.use_case.mcp_data.McpData;
import csc207.mcp.use_case.search_market.SearchMarketInputBoundary;
import csc207.mcp.use_case.search_market.SearchMarketInputData;
import java.util.List;
import java.util.Objects;

/** Converts search form values into a request for the search use case. */
public final class SearchMarketController {
  private final SearchMarketInputBoundary searchMarketInteractor;

  /** Creates a controller that sends search requests to {@code searchMarketInteractor}. */
  public SearchMarketController(SearchMarketInputBoundary searchMarketInteractor) {
    this.searchMarketInteractor = Objects.requireNonNull(searchMarketInteractor);
  }

  /** Searches {@code catalog} for MCP servers whose names match {@code keyword}. */
  public void execute(String keyword, List<McpData> catalog) {
    searchMarketInteractor.excute(new SearchMarketInputData(keyword, catalog));
  }
}
