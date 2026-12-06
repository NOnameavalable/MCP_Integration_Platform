# Use Case 11: View Usage History — Class Diagram

[Back to README](../../../README.md#use-cases) · [Sequence diagram](../sequence/11-view-usage-history.md)

Border colors follow the Clean Architecture layers: blue = frameworks and drivers, green = interface adapters, yellow = use case, orange = entities, gray = app wiring. Only public members are shown.

```mermaid
classDiagram
direction LR
class UsageContent {
 +showHistory(CallHistoryState) void
 +setRefreshing(boolean) void
 +setOnRefresh(Runnable) void
 +setOnShown(Runnable) void
}
class UsagePageBinder {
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
class ListCallHistoryController {
 +execute(String) void
}
class ListCallHistoryInputBoundary {
 <<interface>>
 +listCallHistory(ListCallHistoryInputData) void
}
class ListCallHistoryInteractor {
 +int HISTORY_LIMIT
 +int HOURLY_SLOTS
 +int DAILY_SLOTS
 +listCallHistory(ListCallHistoryInputData) void
}
class ListCallHistoryOutputBoundary {
 <<interface>>
 +prepareSuccessView(ListCallHistoryOutputData) void
 +prepareFailView(String) void
}
class ListCallHistoryPresenter {
 +prepareSuccessView(ListCallHistoryOutputData) void
 +prepareFailView(String) void
 +prepareRequestFailureView() void
}
class CallHistoryViewModel {
 +setState(CallHistoryState) void
 +getState() CallHistoryState
 +stateProperty() ReadOnlyObjectProperty~CallHistoryState~
}
class CallHistoryState {
 <<record>>
 +String NO_VALUE
 +int MIN_CHART_MAX
 +initial() CallHistoryState
 +withError(String) CallHistoryState
 +hasError() boolean
 +RangeUsage(String, String, String, String, String, List~Bar~, int) record
 +Row(String, String, String, String, String, String, boolean) record
 +Bar(String, String, int, int) record
}
class ListCallHistoryDataAccessInterface {
 <<interface>>
 +getRecentCallRecords(String, int) List~CallRecord~
 +getHourlyUsage(String, Instant) List~HourlyUsage~
}
class HttpCallRecordDataAccessObject {
 +getRecentCallRecords(String, int) List~CallRecord~
 +getHourlyUsage(String, Instant) List~HourlyUsage~
}
class SqliteCallRecordDataAccessObject {
 +int MAX_RECORDS_PER_USER
 +Duration USAGE_RETENTION
 +saveCallRecord(CallRecord) void
 +getRecentCallRecords(String, int) List~CallRecord~
 +getHourlyUsage(String, Instant) List~HourlyUsage~
}
class CallRecord {
 +getUserId() String
 +getKeyPrefix() String
 +getMcpId() String
 +getMcpName() String
 +getToolName() String
 +getStartedAt() Instant
 +getDurationMillis() long
 +getOutcome() Outcome
}
class ListCallHistoryFactory {
 +create(CallHistoryViewModel) WiredController~ListCallHistoryController~
 +create(ListCallHistoryDataAccessInterface, CallHistoryViewModel, Consumer~Runnable~, Clock, ZoneId) WiredController~ListCallHistoryController~
}
UsagePageBinder --|> AsyncPageBinder
UsagePageBinder --> CallHistoryViewModel
UsagePageBinder --> ListCallHistoryController
UsagePageBinder --> Session
UsagePageBinder --> UsageContent
ListCallHistoryController --> ListCallHistoryInputBoundary
ListCallHistoryInteractor ..|> ListCallHistoryInputBoundary
ListCallHistoryInteractor --> ListCallHistoryDataAccessInterface
ListCallHistoryInteractor --> ListCallHistoryOutputBoundary
ListCallHistoryInteractor ..> CallRecord
ListCallHistoryPresenter ..|> ListCallHistoryOutputBoundary
ListCallHistoryPresenter --> CallHistoryViewModel
ListCallHistoryPresenter ..> CallHistoryState : creates
CallHistoryViewModel --> CallHistoryState
HttpCallRecordDataAccessObject ..|> ListCallHistoryDataAccessInterface
HttpCallRecordDataAccessObject ..> CallRecord : creates
SqliteCallRecordDataAccessObject ..|> ListCallHistoryDataAccessInterface
SqliteCallRecordDataAccessObject ..> CallRecord : creates
ListCallHistoryFactory ..> ListCallHistoryController : creates
ListCallHistoryFactory ..> ListCallHistoryInteractor : creates
ListCallHistoryFactory ..> ListCallHistoryPresenter : creates
ListCallHistoryFactory ..> ListCallHistoryDataAccessInterface : creates
style UsageContent stroke:#3498DB,stroke-width:3px
style UsagePageBinder stroke:#95A5A6,stroke-width:3px
style AsyncPageBinder stroke:#95A5A6,stroke-width:3px
style Session stroke:#27AE60,stroke-width:3px
style ListCallHistoryController stroke:#27AE60,stroke-width:3px
style ListCallHistoryInputBoundary stroke:#D4AC0D,stroke-width:3px
style ListCallHistoryInteractor stroke:#D4AC0D,stroke-width:3px
style ListCallHistoryOutputBoundary stroke:#D4AC0D,stroke-width:3px
style ListCallHistoryPresenter stroke:#27AE60,stroke-width:3px
style CallHistoryViewModel stroke:#27AE60,stroke-width:3px
style CallHistoryState stroke:#27AE60,stroke-width:3px
style ListCallHistoryDataAccessInterface stroke:#D4AC0D,stroke-width:3px
style HttpCallRecordDataAccessObject stroke:#3498DB,stroke-width:3px
style SqliteCallRecordDataAccessObject stroke:#3498DB,stroke-width:3px
style CallRecord stroke:#E67E22,stroke-width:3px
style ListCallHistoryFactory stroke:#95A5A6,stroke-width:3px
```
