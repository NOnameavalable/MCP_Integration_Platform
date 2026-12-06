# Use Case 9: List MCP kit — Class Diagram

[Back to README](../../../README.md#use-cases) · [Sequence diagram](../sequence/09-list-mcp-kit.md)

Border colors follow the Clean Architecture layers: blue = frameworks and drivers, green = interface adapters, yellow = use case, orange = entities, gray = app wiring. Only public members are shown.

```mermaid
classDiagram
direction LR
class McpkitContent {
 +setOnRemoveMcp(Consumer~McpData~) void
 +setOnBrowseMarket(Runnable) void
 +setOnRetry(Runnable) void
 +showLoading() void
 +showEmpty() void
 +showError(String) void
 +showMcps(List~McpData~) void
}
class McpkitPageBinder {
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
class ListMcpkitController {
 +execute(String) void
}
class ListMcpkitInputBoundary {
 <<interface>>
 +listMcpkit(ListMcpkitInputData) void
}
class ListMcpkitInteractor {
 +listMcpkit(ListMcpkitInputData) void
}
class ListMcpkitOutputBoundary {
 <<interface>>
 +prepareView(ListMcpkitOutputData) void
}
class ListMcpkitPresenter {
 +prepareView(ListMcpkitOutputData) void
 +prepareRequestFailureView() void
}
class McpkitViewModel {
 +setState(McpkitState) void
 +getState() McpkitState
 +stateProperty() ReadOnlyObjectProperty~McpkitState~
}
class McpkitState {
 +getMessage() String
 +getStatus() boolean
 +getMcpkitList() List~McpData~
 +getMcpCount() int
 +getToolCount() int
}
class ListMcpkitDataAccessInterface {
 <<interface>>
 +getMcpkitByUserId(String) List~McpServer~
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
class ListMcpkitFactory {
 +remoteRequests(McpkitViewModel) Function~…~
 +create(ListMcpkitDataAccessInterface, McpkitViewModel, Consumer~Runnable~) WiredController~ListMcpkitController~
}
McpkitPageBinder --|> AsyncPageBinder
McpkitPageBinder --> ListMcpkitController
McpkitPageBinder --> McpkitContent
McpkitPageBinder --> McpkitViewModel
McpkitPageBinder --> Session
McpkitPageBinder ..> McpkitState : creates
ListMcpkitController --> ListMcpkitInputBoundary
ListMcpkitInteractor ..|> ListMcpkitInputBoundary
ListMcpkitInteractor --> ListMcpkitDataAccessInterface
ListMcpkitInteractor --> ListMcpkitOutputBoundary
ListMcpkitInteractor ..> McpDataMapper
ListMcpkitInteractor ..> McpServer
ListMcpkitPresenter ..|> ListMcpkitOutputBoundary
ListMcpkitPresenter --> McpkitViewModel
ListMcpkitPresenter ..> McpkitState : creates
McpkitViewModel --> McpkitState
HttpMcpkitDataAccessObject ..|> ListMcpkitDataAccessInterface
HttpMcpkitDataAccessObject ..> McpServer : creates
SqliteMcpkitDataAccessObject ..|> ListMcpkitDataAccessInterface
SqliteMcpkitDataAccessObject ..> McpServer : creates
ListMcpkitFactory ..> ListMcpkitController : creates
ListMcpkitFactory ..> ListMcpkitInteractor : creates
ListMcpkitFactory ..> ListMcpkitPresenter : creates
style McpkitContent stroke:#3498DB,stroke-width:3px
style McpkitPageBinder stroke:#95A5A6,stroke-width:3px
style AsyncPageBinder stroke:#95A5A6,stroke-width:3px
style Session stroke:#27AE60,stroke-width:3px
style ListMcpkitController stroke:#27AE60,stroke-width:3px
style ListMcpkitInputBoundary stroke:#D4AC0D,stroke-width:3px
style ListMcpkitInteractor stroke:#D4AC0D,stroke-width:3px
style ListMcpkitOutputBoundary stroke:#D4AC0D,stroke-width:3px
style ListMcpkitPresenter stroke:#27AE60,stroke-width:3px
style McpkitViewModel stroke:#27AE60,stroke-width:3px
style McpkitState stroke:#27AE60,stroke-width:3px
style ListMcpkitDataAccessInterface stroke:#D4AC0D,stroke-width:3px
style HttpMcpkitDataAccessObject stroke:#3498DB,stroke-width:3px
style SqliteMcpkitDataAccessObject stroke:#3498DB,stroke-width:3px
style McpDataMapper stroke:#D4AC0D,stroke-width:3px
style McpServer stroke:#E67E22,stroke-width:3px
style ListMcpkitFactory stroke:#95A5A6,stroke-width:3px
```
