# Use Case 8: Search Marketplace — Class Diagram

[Back to README](../../../README.md#use-cases) · [Sequence diagram](../sequence/08-search-marketplace.md)

Border colors follow the Clean Architecture layers: blue = frameworks and drivers, green = interface adapters, yellow = use case, orange = entities, gray = app wiring. Only public members are shown.

```mermaid
classDiagram
direction LR
class HomeContent {
 +setOnLogin(Runnable) void
 +setOnSignup(Runnable) void
 +setOnSearch(Consumer~String~) void
 +setOnAddToMcpkit(Consumer~McpData~) void
 +setAddedMcpIds(Set~String~) void
 +setLoggedIn(boolean) void
 +setOnRetry(Runnable) void
 +showLoading() void
 +showError(String) void
 +showEmpty() void
 +showNoMatch(String) void
 +showMcps(List~McpData~) void
}
class HomePageBinder {
 +bind() void
}
class AsyncPageBinder {
 <<abstract>>
}
class MarketViewModel {
 +stateProperty() ReadOnlyObjectProperty~State~
 +getState() State
 +isLoaded() boolean
 +getMcps() List~McpData~
 +getErrorMessage() String
 +showSuccess(List~McpData~) void
 +showFailure(String) void
}
class SearchMarketController {
 +execute(String, List~McpData~) void
}
class SearchMarketInputBoundary {
 <<interface>>
 +excute(SearchMarketInputData) void
}
class SearchMarketInteractor {
 +excute(SearchMarketInputData) void
}
class SearchMarketOutputBoundary {
 <<interface>>
 +prepareSuccessView(SearchMarketOutputData) void
 +prepareFailView(String) void
}
class SearchMarketPresenter {
 +prepareSuccessView(SearchMarketOutputData) void
 +prepareFailView(String) void
}
class SearchMarketViewModel {
 +stateProperty() ReadOnlyObjectProperty~Result~
 +getState() Result
 +isSuccessful() boolean
 +getKeyword() String
 +getMatchedMcps() List~McpData~
 +getErrorMessage() String
}
class NameScorer {
 <<interface>>
 +score(String, String) double
}
class CommonsTextNameScorer {
 +score(String, String) double
}
class SearchMarketFactory {
 +create(SearchMarketViewModel) SearchMarketController
 +create(SearchMarketViewModel, Consumer~Runnable~) SearchMarketController
}
HomePageBinder --|> AsyncPageBinder
HomePageBinder --> HomeContent
HomePageBinder --> MarketViewModel
HomePageBinder --> SearchMarketController
HomePageBinder --> SearchMarketViewModel
SearchMarketController --> SearchMarketInputBoundary
SearchMarketInteractor ..|> SearchMarketInputBoundary
SearchMarketInteractor --> NameScorer
SearchMarketInteractor --> SearchMarketOutputBoundary
SearchMarketPresenter ..|> SearchMarketOutputBoundary
SearchMarketPresenter --> SearchMarketViewModel
CommonsTextNameScorer ..|> NameScorer
SearchMarketFactory ..> SearchMarketController : creates
SearchMarketFactory ..> SearchMarketInteractor : creates
SearchMarketFactory ..> SearchMarketPresenter : creates
SearchMarketFactory ..> CommonsTextNameScorer : creates
style HomeContent stroke:#3498DB,stroke-width:3px
style HomePageBinder stroke:#95A5A6,stroke-width:3px
style AsyncPageBinder stroke:#95A5A6,stroke-width:3px
style MarketViewModel stroke:#27AE60,stroke-width:3px
style SearchMarketController stroke:#27AE60,stroke-width:3px
style SearchMarketInputBoundary stroke:#D4AC0D,stroke-width:3px
style SearchMarketInteractor stroke:#D4AC0D,stroke-width:3px
style SearchMarketOutputBoundary stroke:#D4AC0D,stroke-width:3px
style SearchMarketPresenter stroke:#27AE60,stroke-width:3px
style SearchMarketViewModel stroke:#27AE60,stroke-width:3px
style NameScorer stroke:#D4AC0D,stroke-width:3px
style CommonsTextNameScorer stroke:#3498DB,stroke-width:3px
style SearchMarketFactory stroke:#95A5A6,stroke-width:3px
```
