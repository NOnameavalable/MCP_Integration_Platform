# Use Case 2: Add to MCP kit — Sequence Diagram

[Back to README](../../../README.md#use-cases) · [Class diagram](../uml/02-add-to-mcp-kit.md)

```mermaid
sequenceDiagram
actor User
participant View as HomeContent
participant Binder as HomePageBinder
participant Session
participant Controller as AddToMcpkitController
participant UC as AddToMcpkitInteractor
participant DAO as HttpMcpkitDataAccessObject
participant Server as McpkitDbHttpHandler / SQLite DAO
participant Presenter as AddToMcpkitPresenter
participant VM as McpkitViewModel
participant Notices as NoticeViewModel
User->>View: Select Add on a marketplace server
View->>Binder: Add callback(mcp)
Binder->>Session: getUserId()
alt Not logged in
 Session-->>Binder: null
 Binder->>View: Open Login
else Logged in
 Session-->>Binder: userId
 Binder->>Binder: Skip if the server is already marked as added
 Binder->>Controller: execute(userId, serverId) on background worker
 Controller->>UC: excute(AddToMcpkitInputData)
 UC->>DAO: exists(userId, serverId)
 DAO->>Server: POST /db/mcpkit/exists
 Server-->>DAO: exists
 DAO-->>UC: recordsExist
 alt User and server exist
  UC->>DAO: save(userId, serverId)
  DAO->>Server: POST /db/mcpkit/save
  alt Saved
   Server-->>DAO: Updated MCP kit
   DAO-->>UC: List of McpServer
   UC->>Presenter: prepareSuccessView(output with MCP kit)
   Presenter->>VM: setState(McpkitState) on JavaFX thread
   VM-->>Binder: State listener
   Binder->>View: setAddedMcpIds(ids)
   Presenter->>Notices: publish(Added to MCP kit)
  else Already in the MCP kit
   UC->>Presenter: prepareFailView(ALREADY_IN_KIT)
   Presenter->>Notices: publish(info)
  else Storage unavailable
   UC->>Presenter: prepareFailView(failure)
   Presenter->>Notices: publish(error)
  end
 else Server not found
  UC->>Presenter: prepareFailView(NOT_FOUND)
  Presenter->>Notices: publish(error)
 end
 Notices-->>User: Toast
end
```
