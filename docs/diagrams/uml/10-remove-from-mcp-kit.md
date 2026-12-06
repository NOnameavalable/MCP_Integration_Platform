# Use Case 10: Remove from MCP kit — Class Diagram

[Back to README](../../../README.md#use-cases) · [Sequence diagram](../sequence/10-remove-from-mcp-kit.md)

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
class RemoveFromMcpkitController {
 +execute(String, String) void
}
class RemoveFromMcpkitInputBoundary {
 <<interface>>
 +removeFromMcpkit(RemoveFromMcpkitInputData) void
}
class RemoveFromMcpkitInteractor {
 +removeFromMcpkit(RemoveFromMcpkitInputData) void
}
class RemoveFromMcpkitOutputBoundary {
 <<interface>>
 +prepareSuccessView(RemoveFromMcpkitOutputData) void
 +prepareFailView(RemoveFromMcpkitFailure) void
}
class RemoveFromMcpkitPresenter {
 +prepareSuccessView(RemoveFromMcpkitOutputData) void
 +prepareFailView(RemoveFromMcpkitFailure) void
 +prepareRequestFailureView() void
}
class RemoveResult {
 <<record>>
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
class RemoveFromMcpkitDataAccessInterface {
 <<interface>>
 +removeFromUserMcpkit(String, String) RemoveResult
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
class RemoveFromMcpkitFactory {
 +remoteRequests(NoticeViewModel, McpkitViewModel) Function~…~
 +create(RemoveFromMcpkitDataAccessInterface, NoticeViewModel, McpkitViewModel, Consumer~Runnable~) WiredController~RemoveFromMcpkitController~
}
McpkitPageBinder --|> AsyncPageBinder
McpkitPageBinder --> McpkitContent
McpkitPageBinder --> McpkitViewModel
McpkitPageBinder --> RemoveFromMcpkitController
McpkitPageBinder --> Session
RemoveFromMcpkitController --> RemoveFromMcpkitInputBoundary
RemoveFromMcpkitInteractor ..|> RemoveFromMcpkitInputBoundary
RemoveFromMcpkitInteractor --> RemoveFromMcpkitDataAccessInterface
RemoveFromMcpkitInteractor --> RemoveFromMcpkitOutputBoundary
RemoveFromMcpkitInteractor ..> McpDataMapper
RemoveFromMcpkitPresenter ..|> RemoveFromMcpkitOutputBoundary
RemoveFromMcpkitPresenter --> McpkitViewModel
RemoveFromMcpkitPresenter --> NoticeViewModel
HttpMcpkitDataAccessObject ..|> RemoveFromMcpkitDataAccessInterface
HttpMcpkitDataAccessObject ..> RemoveResult : creates
HttpMcpkitDataAccessObject ..> McpServer : creates
SqliteMcpkitDataAccessObject ..|> RemoveFromMcpkitDataAccessInterface
SqliteMcpkitDataAccessObject ..> RemoveResult : creates
SqliteMcpkitDataAccessObject ..> McpServer : creates
RemoveFromMcpkitFactory ..> RemoveFromMcpkitController : creates
RemoveFromMcpkitFactory ..> RemoveFromMcpkitInteractor : creates
RemoveFromMcpkitFactory ..> RemoveFromMcpkitPresenter : creates
style McpkitContent stroke:#3498DB,stroke-width:3px
style McpkitPageBinder stroke:#95A5A6,stroke-width:3px
style AsyncPageBinder stroke:#95A5A6,stroke-width:3px
style Session stroke:#27AE60,stroke-width:3px
style RemoveFromMcpkitController stroke:#27AE60,stroke-width:3px
style RemoveFromMcpkitInputBoundary stroke:#D4AC0D,stroke-width:3px
style RemoveFromMcpkitInteractor stroke:#D4AC0D,stroke-width:3px
style RemoveFromMcpkitOutputBoundary stroke:#D4AC0D,stroke-width:3px
style RemoveFromMcpkitPresenter stroke:#27AE60,stroke-width:3px
style RemoveResult stroke:#D4AC0D,stroke-width:3px
style McpkitViewModel stroke:#27AE60,stroke-width:3px
style NoticeViewModel stroke:#27AE60,stroke-width:3px
style RemoveFromMcpkitDataAccessInterface stroke:#D4AC0D,stroke-width:3px
style HttpMcpkitDataAccessObject stroke:#3498DB,stroke-width:3px
style SqliteMcpkitDataAccessObject stroke:#3498DB,stroke-width:3px
style McpDataMapper stroke:#D4AC0D,stroke-width:3px
style McpServer stroke:#E67E22,stroke-width:3px
style RemoveFromMcpkitFactory stroke:#95A5A6,stroke-width:3px
```
