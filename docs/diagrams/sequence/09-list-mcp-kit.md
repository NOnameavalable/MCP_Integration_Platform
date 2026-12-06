# Use Case 9: List MCP kit — Sequence Diagram

[Back to README](../../../README.md#use-cases) · [Class diagram](../uml/09-list-mcp-kit.md)

```mermaid
sequenceDiagram
actor User
participant View as McpkitContent
participant Binder as McpkitPageBinder
participant Session
participant Controller as ListMcpkitController
participant UC as ListMcpkitInteractor
participant DAO as HttpMcpkitDataAccessObject
participant Server as McpkitDbHttpHandler / SQLite DAO
participant Presenter as ListMcpkitPresenter
participant VM as McpkitViewModel
User->>Session: Log in
Session->>Binder: Auth state listener(loggedIn)
Binder->>Session: getUserId()
Session-->>Binder: userId
Binder->>View: showLoading()
Binder->>Controller: execute(userId) on background worker
Controller->>UC: listMcpkit(ListMcpkitInputData)
UC->>DAO: getMcpkitByUserId(userId)
DAO->>Server: POST /db/mcpkit/get-by-user-id
alt Request succeeds
 Server-->>DAO: Saved servers and tools
 DAO-->>UC: List of McpServer
 UC->>Presenter: prepareView(output)
 Presenter->>VM: setState(McpkitState) on JavaFX thread
 VM-->>Binder: State listener
 alt Servers saved
  Binder->>View: showMcps(servers)
 else MCP kit is empty
  Binder->>View: showEmpty()
 end
 View-->>User: Saved servers and their tools
else Request fails
 Binder->>Presenter: prepareRequestFailureView()
 Presenter->>VM: setState(error state) on JavaFX thread
 VM-->>Binder: State listener
 Binder->>View: showError(message)
 User->>View: Select Retry
 View->>Binder: Retry callback loads the MCP kit again
end
```
