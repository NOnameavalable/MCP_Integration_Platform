# Use Case 11: View Usage History — Sequence Diagram

[Back to README](../../../README.md#use-cases) · [Class diagram](../uml/11-view-usage-history.md)

```mermaid
sequenceDiagram
actor User
participant View as UsageContent
participant Binder as UsagePageBinder
participant Session
participant Controller as ListCallHistoryController
participant UC as ListCallHistoryInteractor
participant DAO as HttpCallRecordDataAccessObject
participant Server as CallHistoryDbHttpHandler / SQLite DAO
participant Presenter as ListCallHistoryPresenter
participant VM as CallHistoryViewModel
User->>View: Open Usage or select Refresh
View->>Binder: Shown or refresh callback
Binder->>Session: getUserId()
Session-->>Binder: userId
Binder->>View: setRefreshing(true)
Binder->>Controller: execute(userId) on background worker
Controller->>UC: listCallHistory(ListCallHistoryInputData)
UC->>DAO: getRecentCallRecords(userId, 50)
DAO->>Server: POST /db/call-history/recent
Server-->>DAO: Latest call records
UC->>DAO: getHourlyUsage(userId, since)
DAO->>Server: POST /db/call-history/usage
Server-->>DAO: Hourly totals for the last 7 days
alt Both loaded
 UC->>UC: Build 24-hour and 7-day summaries
 UC->>Presenter: prepareSuccessView(calls, hourly, daily)
 Presenter->>Presenter: Format rows, success rate, latency, chart bars
 Presenter->>VM: setState(CallHistoryState) on JavaFX thread
else Load fails
 UC->>Presenter: prepareFailView(message)
 Presenter->>VM: setState(state with error) on JavaFX thread
end
VM-->>Binder: State listener
Binder->>View: showHistory(state)
Binder->>View: setRefreshing(false)
View-->>User: Calls table, usage chart, success rate, latency
```
