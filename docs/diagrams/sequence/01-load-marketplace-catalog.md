# Use Case 1: Load Marketplace Catalog — Sequence Diagram

[Back to README](../../../README.md#use-cases) · [Class diagram](../uml/01-load-marketplace-catalog.md)

```mermaid
sequenceDiagram
actor User
participant View as HomeContent
participant Binder as HomePageBinder
participant Controller as LoadMcpsController
participant UC as LoadMcpsInteractor
participant DAO as HttpLoadMcpsDataAccessObject
participant Server as LoadMcpsDbHttpHandler / SQLite DAO
participant Presenter as LoadMcpsPresenter
participant VM as MarketViewModel
User->>View: Open the marketplace (Home)
View->>Binder: bind()
Binder->>View: showLoading()
Binder->>Controller: execute() on background worker
Controller->>UC: execute()
UC->>DAO: loadAllMcps()
DAO->>Server: POST /db/mcps/load-all
alt Catalog loaded
 Server-->>DAO: Server and tool records
 DAO-->>UC: List of McpServer
 UC->>UC: McpDataMapper.fromAll(servers)
 UC->>Presenter: prepareSuccessView(output)
 Presenter->>VM: showSuccess(mcps) on JavaFX thread
 VM-->>Binder: State listener
 alt Catalog is empty
  Binder->>View: showEmpty()
 else Servers available
  Binder->>View: showMcps(mcps)
 end
 View-->>User: Marketplace cards with tools
else Loading fails
 UC->>Presenter: prepareFailView(message)
 Presenter->>VM: showFailure(message) on JavaFX thread
 VM-->>Binder: State listener
 Binder->>View: showError(message)
 User->>View: Select Retry
 View->>Binder: Retry callback loads the catalog again
end
```
