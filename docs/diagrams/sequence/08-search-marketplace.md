# Use Case 8: Search Marketplace — Sequence Diagram

[Back to README](../../../README.md#use-cases) · [Class diagram](../uml/08-search-marketplace.md)

```mermaid
sequenceDiagram
actor User
participant View as HomeContent
participant Binder as HomePageBinder
participant Market as MarketViewModel
participant Controller as SearchMarketController
participant UC as SearchMarketInteractor
participant Scorer as CommonsTextNameScorer
participant Presenter as SearchMarketPresenter
participant VM as SearchMarketViewModel
User->>View: Type a keyword in the search bar
View->>Binder: Search callback(query)
alt Query is empty
 Binder->>Market: getState()
 Binder->>View: showMcps(full catalog)
else Catalog still loading
 Binder->>Binder: Keep the query and search once the catalog loads
else Catalog loaded
 Binder->>Market: getMcps()
 Market-->>Binder: Loaded catalog
 Binder->>Controller: execute(keyword, catalog)
 Controller->>UC: excute(SearchMarketInputData)
 loop Each server in the catalog
  UC->>Scorer: score(name, keyword)
  Scorer-->>UC: Match score
 end
 UC->>UC: Keep scores above 0, sort best first
 UC->>Presenter: prepareSuccessView(keyword, matches)
 Presenter->>VM: showSuccess(keyword, matches) on JavaFX thread
 VM-->>Binder: State listener
 alt No match
  Binder->>View: showNoMatch(query)
 else Matches found
  Binder->>View: showMcps(matches)
 end
 View-->>User: Matching servers, best match first
end
```
