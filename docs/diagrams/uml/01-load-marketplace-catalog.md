# Use Case 1: Load Marketplace Catalog — Class Diagram

[Back to README](../../../README.md#use-cases) · [Sequence diagram](../sequence/01-load-marketplace-catalog.md)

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
class LoadMcpsController {
 +execute() void
}
class LoadMcpsInputBoundary {
 <<interface>>
 +execute() void
}
class LoadMcpsInteractor {
 +execute() void
}
class LoadMcpsOutputBoundary {
 <<interface>>
 +prepareSuccessView(LoadMcpsOutputData) void
 +prepareFailView(String) void
}
class LoadMcpsPresenter {
 +prepareSuccessView(LoadMcpsOutputData) void
 +prepareFailView(String) void
 +prepareRequestFailureView() void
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
class LoadMcpsDataAccessInterface {
 <<interface>>
 +loadAllMcps() List~Mcp~
}
class HttpLoadMcpsDataAccessObject {
 +loadAllMcps() List~Mcp~
}
class SqliteLoadMcpsDataAccessObject {
 +loadAllMcps() List~Mcp~
}
class McpDataMapper {
 +from(Mcp) McpData
 +fromAll(List~?extendsMcp~) List~McpData~
 +from(Tool) McpData.ToolData
}
class McpServer {
 +addTool(Tool) void
}
class Tool {
 +String DEFAULT_INPUT_SCHEMA
 +getName() String
 +getDescription() String
 +getInputSchema() String
}
class LoadMcpsFactory {
 +create(MarketViewModel) WiredController~LoadMcpsController~
 +create(LoadMcpsDataAccessInterface, MarketViewModel, Consumer~Runnable~) WiredController~LoadMcpsController~
}
HomePageBinder --|> AsyncPageBinder
HomePageBinder --> HomeContent
HomePageBinder --> LoadMcpsController
HomePageBinder --> MarketViewModel
LoadMcpsController --> LoadMcpsInputBoundary
LoadMcpsInteractor ..|> LoadMcpsInputBoundary
LoadMcpsInteractor --> LoadMcpsDataAccessInterface
LoadMcpsInteractor --> LoadMcpsOutputBoundary
LoadMcpsInteractor ..> McpDataMapper
LoadMcpsPresenter ..|> LoadMcpsOutputBoundary
LoadMcpsPresenter --> MarketViewModel
HttpLoadMcpsDataAccessObject ..|> LoadMcpsDataAccessInterface
HttpLoadMcpsDataAccessObject ..> Tool : creates
SqliteLoadMcpsDataAccessObject ..|> LoadMcpsDataAccessInterface
SqliteLoadMcpsDataAccessObject ..> Tool : creates
LoadMcpsFactory ..> LoadMcpsController : creates
LoadMcpsFactory ..> LoadMcpsInteractor : creates
LoadMcpsFactory ..> LoadMcpsPresenter : creates
style HomeContent stroke:#3498DB,stroke-width:3px
style HomePageBinder stroke:#95A5A6,stroke-width:3px
style AsyncPageBinder stroke:#95A5A6,stroke-width:3px
style LoadMcpsController stroke:#27AE60,stroke-width:3px
style LoadMcpsInputBoundary stroke:#D4AC0D,stroke-width:3px
style LoadMcpsInteractor stroke:#D4AC0D,stroke-width:3px
style LoadMcpsOutputBoundary stroke:#D4AC0D,stroke-width:3px
style LoadMcpsPresenter stroke:#27AE60,stroke-width:3px
style MarketViewModel stroke:#27AE60,stroke-width:3px
style LoadMcpsDataAccessInterface stroke:#D4AC0D,stroke-width:3px
style HttpLoadMcpsDataAccessObject stroke:#3498DB,stroke-width:3px
style SqliteLoadMcpsDataAccessObject stroke:#3498DB,stroke-width:3px
style McpDataMapper stroke:#D4AC0D,stroke-width:3px
style McpServer stroke:#E67E22,stroke-width:3px
style Tool stroke:#E67E22,stroke-width:3px
style LoadMcpsFactory stroke:#95A5A6,stroke-width:3px
```
