# Use Case 10: Remove from MCP kit — Sequence Diagram

[Back to README](../../../README.md#use-cases) · [Class diagram](../uml/10-remove-from-mcp-kit.md)

```mermaid
sequenceDiagram
actor User
participant View as McpkitContent
participant Binder as McpkitPageBinder
participant Session
participant Controller as RemoveFromMcpkitController
participant UC as RemoveFromMcpkitInteractor
participant DAO as HttpMcpkitDataAccessObject
participant Server as McpkitDbHttpHandler / SQLite DAO
participant Presenter as RemoveFromMcpkitPresenter
participant VM as McpkitViewModel
participant Notices as NoticeViewModel
User->>View: Select Remove, then confirm
View->>Binder: Remove callback(mcp)
Binder->>Session: getUserId()
Session-->>Binder: userId
Binder->>Controller: execute(userId, mcpId) on background worker
Controller->>UC: removeFromMcpkit(RemoveFromMcpkitInputData)
alt Not logged in
 UC->>Presenter: prepareFailView(NOT_LOGGED_IN)
 Presenter->>Notices: publish(error)
else Logged in
 UC->>DAO: removeFromUserMcpkit(userId, mcpId)
 DAO->>Server: POST /db/mcpkit/remove
 alt Request succeeds
  Server-->>DAO: Removed flag and updated MCP kit
  DAO-->>UC: RemoveResult
  UC->>Presenter: prepareSuccessView(removed, mcpId, mcpkit)
  Presenter->>VM: setState(McpkitState) on JavaFX thread
  VM-->>Binder: State listener
  Binder->>View: showMcps(mcpkit) or showEmpty()
  Presenter->>Notices: publish(Removed or Already removed)
 else Server unreachable or not configured
  UC->>Presenter: prepareFailView(failure)
  Presenter->>Notices: publish(error)
 end
end
Notices-->>User: Toast
```
