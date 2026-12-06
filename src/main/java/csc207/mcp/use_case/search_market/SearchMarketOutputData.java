package csc207.mcp.use_case.search_market;

import csc207.mcp.use_case.mcp_data.McpData;
import java.util.List;
import java.util.Objects;

/** Immutable search results containing marketplace servers in ranked order. */
public final class SearchMarketOutputData {
  private final String keyword;
  private final List<McpData> matchedMcps;

  /** Creates a search result for {@code keyword}. */
  public SearchMarketOutputData(String keyword, List<McpData> matchedMcps) {
    this.keyword = Objects.requireNonNull(keyword);
    this.matchedMcps = List.copyOf(matchedMcps);
  }

  public String getKeyword() {
    return keyword;
  }

  public List<McpData> getMatchedMcps() {
    return matchedMcps;
  }
}
