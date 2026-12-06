# Use Case 2: Add to MCP kit — Class Diagram

[Back to README](../../../README.md#use-cases) · [Sequence diagram](../sequence/02-add-to-mcp-kit.md)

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
class Session {
 +addAuthStateListener(AuthStateListener) void
 +login(String, String, String) void
 +logout() void
 +isLoggedIn() boolean
 +getUserId() String
 +getUsername() String
 +getEmail() String
}
class AddToMcpkitController {
 +execute(String, String) void
}
class AddToMcpkitInputBoundary {
 <<interface>>
 +excute(AddToMcpkitInputData) void
}
class AddToMcpkitInteractor {
 +excute(AddToMcpkitInputData) void
}
class AddToMcpkitOutputBoundary {
 <<interface>>
 +prepareSuccessView(AddToMcpkitOutputData) void
 +prepareFailView(AddToMcpkitFailure) void
}
class AddToMcpkitPresenter {
 +prepareSuccessView(AddToMcpkitOutputData) void
 +prepareFailView(AddToMcpkitFailure) void
 +prepareRequestFailureView() void
}
class McpkitViewModel {
 +setState(McpkitState) void
 +getState() McpkitState
 +stateProperty() ReadOnlyObjectProperty~McpkitState~
}
class NoticeViewModel {
 +setListener(Consumer~Notice~) void
 +publish(Notice) void
}
class AddToMcpkitDataAccessInterface {
 <<interface>>
 +exists(String, String) boolean
 +save(String, String) List~McpServer~
}
class HttpMcpkitDataAccessObject {
 +exists(String, String) boolean
 +save(String, String) List~McpServer~
 +getMcpkitByUserId(String) List~McpServer~
 +removeFromUserMcpkit(String, String) RemoveResult
}
class SqliteMcpkitDataAccessObject {
 +exists(String, String) boolean
 +save(String, String) List~McpServer~
 +getMcpkitByUserId(String) List~McpServer~
 +removeFromUserMcpkit(String, String) RemoveResult
}
class McpDataMapper {
 +from(Mcp) McpData
 +fromAll(List~?extendsMcp~) List~McpData~
 +from(Tool) McpData.ToolData
}
class McpServer {
 +addTool(Tool) void
}
class AddToMcpkitFactory {
 +remoteRequests(NoticeViewModel, McpkitViewModel) Function~…~
 +create(AddToMcpkitDataAccessInterface, NoticeViewModel, McpkitViewModel, Consumer~Runnable~) WiredController~AddToMcpkitController~
}
HomePageBinder --|> AsyncPageBinder
HomePageBinder --> AddToMcpkitController
HomePageBinder --> HomeContent
HomePageBinder --> McpkitViewModel
HomePageBinder --> Session
AddToMcpkitController --> AddToMcpkitInputBoundary
AddToMcpkitInteractor ..|> AddToMcpkitInputBoundary
AddToMcpkitInteractor --> AddToMcpkitDataAccessInterface
AddToMcpkitInteractor --> AddToMcpkitOutputBoundary
AddToMcpkitInteractor ..> McpDataMapper
AddToMcpkitInteractor ..> McpServer
AddToMcpkitPresenter ..|> AddToMcpkitOutputBoundary
AddToMcpkitPresenter --> McpkitViewModel
AddToMcpkitPresenter --> NoticeViewModel
HttpMcpkitDataAccessObject ..|> AddToMcpkitDataAccessInterface
HttpMcpkitDataAccessObject ..> McpServer : creates
SqliteMcpkitDataAccessObject ..|> AddToMcpkitDataAccessInterface
SqliteMcpkitDataAccessObject ..> McpServer : creates
AddToMcpkitFactory ..> AddToMcpkitController : creates
AddToMcpkitFactory ..> AddToMcpkitInteractor : creates
AddToMcpkitFactory ..> AddToMcpkitPresenter : creates
AddToMcpkitFactory ..> AddToMcpkitDataAccessInterface : creates
style HomeContent stroke:#3498DB,stroke-width:3px
style HomePageBinder stroke:#95A5A6,stroke-width:3px
style AsyncPageBinder stroke:#95A5A6,stroke-width:3px
style Session stroke:#27AE60,stroke-width:3px
style AddToMcpkitController stroke:#27AE60,stroke-width:3px
style AddToMcpkitInputBoundary stroke:#D4AC0D,stroke-width:3px
style AddToMcpkitInteractor stroke:#D4AC0D,stroke-width:3px
style AddToMcpkitOutputBoundary stroke:#D4AC0D,stroke-width:3px
style AddToMcpkitPresenter stroke:#27AE60,stroke-width:3px
style McpkitViewModel stroke:#27AE60,stroke-width:3px
style NoticeViewModel stroke:#27AE60,stroke-width:3px
style AddToMcpkitDataAccessInterface stroke:#D4AC0D,stroke-width:3px
style HttpMcpkitDataAccessObject stroke:#3498DB,stroke-width:3px
style SqliteMcpkitDataAccessObject stroke:#3498DB,stroke-width:3px
style McpDataMapper stroke:#D4AC0D,stroke-width:3px
style McpServer stroke:#E67E22,stroke-width:3px
style AddToMcpkitFactory stroke:#95A5A6,stroke-width:3px
```
