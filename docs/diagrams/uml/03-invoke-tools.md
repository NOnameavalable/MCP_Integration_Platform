# Use Case 3: Invoke Tools — Class Diagram

[Back to README](../../../README.md#use-cases) · [Sequence diagram](../sequence/03-invoke-tools.md)

Border colors follow the Clean Architecture layers: blue = frameworks and drivers, green = interface adapters, yellow = use case, orange = entities, gray = app wiring. Only public members are shown.

```mermaid
classDiagram
direction LR
class McpGatewayServer {
 +getPort() int
 +start() void
 +stop() void
}
class GatewayHandler {
 +handleRequest(String, String) InvokeResponse
}
class InvokeInputBoundary {
 <<interface>>
 +authorize(String) void
 +listTools(String) void
 +callTool(InvokeInputData) void
}
class InvokeInteractor {
 +authorize(String) void
 +listTools(String) void
 +callTool(InvokeInputData) void
}
class InvokeOutputBoundary {
 <<interface>>
 +prepareAuthorized() void
 +prepareUnauthorized(String) void
 +prepareToolList(List~McpData.ToolData~) void
 +prepareToolCallResult(ToolCallResult) void
 +prepareToolNotFound(String) void
 +prepareDownstreamUnavailable() void
 +prepareDownstreamTimeout() void
 +prepareInternalError() void
}
class InvokePresenter {
 +int RPC_PARSE_ERROR
 +int RPC_INVALID_REQUEST
 +int RPC_METHOD_NOT_FOUND
 +int RPC_INVALID_PARAMS
 +int RPC_INTERNAL_ERROR
 +prepareAuthorized() void
 +prepareUnauthorized(String) void
 +prepareToolList(List~McpData.ToolData~) void
 +prepareToolCallResult(ToolCallResult) void
 +prepareToolNotFound(String) void
 +prepareDownstreamUnavailable() void
 +prepareDownstreamTimeout() void
 +prepareInternalError() void
 +getResponse() InvokeResponse
}
class InvokeResponse {
 +getResponse() String
 +getStatusCode() String
}
class InvokeDataAccessInterface {
 <<interface>>
 +findApiKeyByHash(String) ApiKey
 +getMcpkitByUserId(String) List~McpServer~
}
class SqliteInvokeDataAccessObject {
 +findApiKeyByHash(String) ApiKey
 +getMcpkitByUserId(String) List~McpServer~
}
class CallRecordDataAccessInterface {
 <<interface>>
 +saveCallRecord(CallRecord) void
}
class SqliteCallRecordDataAccessObject {
 +int MAX_RECORDS_PER_USER
 +Duration USAGE_RETENTION
 +saveCallRecord(CallRecord) void
 +getRecentCallRecords(String, int) List~CallRecord~
 +getHourlyUsage(String, Instant) List~HourlyUsage~
}
class McpToolExecutor {
 <<interface>>
 +execute(McpServer, String, Map~String,Object~) ToolCallResult
}
class McpSdkToolExecutor {
 +Duration DEFAULT_TIMEOUT
 +execute(McpServer, String, Map~String,Object~) ToolCallResult
 +splitUrl(String) SplitUrl
 +SplitUrl(String, String) record
 +close() void
}
class ToolExecutionException {
 +getFailure() ToolFailure
}
class ToolFailure {
 <<enumeration>>
 UNAVAILABLE
 TIMEOUT
}
class ApiKeyHasher {
 <<interface>>
 +hash(String) String
}
class ApiKey {
 +getKeyId() String
 +getOwnerUserId() String
 +getKeyHash() String
 +getDisplayPrefix() String
 +getCreatedAt() Instant
 +getLastUsedAt() Instant
 +getRevokedAt() Instant
 +isActive() boolean
 +belongsTo(String) boolean
 +revoke(Instant) void
 +markUsed(Instant) void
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
class InvokeFactory {
 +create(SqliteDatabaseManager) GatewayHandler
 +create(InvokeDataAccessInterface, McpToolExecutor) GatewayHandler
 +create(InvokeDataAccessInterface, McpToolExecutor, CallRecordDataAccessInterface) GatewayHandler
}
McpGatewayServer --> GatewayHandler
McpGatewayServer ..> SqliteCallRecordDataAccessObject : creates
GatewayHandler --> InvokeInputBoundary
GatewayHandler --> InvokeOutputBoundary
GatewayHandler ..> InvokePresenter : creates
InvokeInteractor ..|> InvokeInputBoundary
InvokeInteractor --> ApiKeyHasher
InvokeInteractor --> CallRecordDataAccessInterface
InvokeInteractor --> InvokeDataAccessInterface
InvokeInteractor --> InvokeOutputBoundary
InvokeInteractor --> McpToolExecutor
InvokeInteractor ..> ToolExecutionException
InvokeInteractor ..> ToolFailure
InvokeInteractor ..> ApiKey
InvokeInteractor ..> McpServer
InvokeInteractor ..> Tool
InvokeInteractor ..> CallRecord
InvokePresenter ..|> InvokeOutputBoundary
InvokePresenter ..> InvokeResponse : creates
SqliteInvokeDataAccessObject ..|> InvokeDataAccessInterface
SqliteInvokeDataAccessObject ..> ApiKey : creates
SqliteCallRecordDataAccessObject ..|> CallRecordDataAccessInterface
SqliteCallRecordDataAccessObject ..> CallRecord : creates
McpSdkToolExecutor ..|> McpToolExecutor
McpSdkToolExecutor ..> ToolExecutionException : creates
ToolExecutionException --> ToolFailure
InvokeFactory --> ApiKeyHasher
InvokeFactory ..> GatewayHandler : creates
InvokeFactory ..> InvokeInteractor : creates
InvokeFactory ..> SqliteInvokeDataAccessObject : creates
InvokeFactory ..> SqliteCallRecordDataAccessObject : creates
InvokeFactory ..> McpSdkToolExecutor : creates
style McpGatewayServer stroke:#3498DB,stroke-width:3px
style GatewayHandler stroke:#27AE60,stroke-width:3px
style InvokeInputBoundary stroke:#D4AC0D,stroke-width:3px
style InvokeInteractor stroke:#D4AC0D,stroke-width:3px
style InvokeOutputBoundary stroke:#D4AC0D,stroke-width:3px
style InvokePresenter stroke:#27AE60,stroke-width:3px
style InvokeResponse stroke:#27AE60,stroke-width:3px
style InvokeDataAccessInterface stroke:#D4AC0D,stroke-width:3px
style SqliteInvokeDataAccessObject stroke:#3498DB,stroke-width:3px
style CallRecordDataAccessInterface stroke:#D4AC0D,stroke-width:3px
style SqliteCallRecordDataAccessObject stroke:#3498DB,stroke-width:3px
style McpToolExecutor stroke:#D4AC0D,stroke-width:3px
style McpSdkToolExecutor stroke:#3498DB,stroke-width:3px
style ToolExecutionException stroke:#D4AC0D,stroke-width:3px
style ToolFailure stroke:#D4AC0D,stroke-width:3px
style ApiKeyHasher stroke:#D4AC0D,stroke-width:3px
style ApiKey stroke:#E67E22,stroke-width:3px
style McpServer stroke:#E67E22,stroke-width:3px
style Tool stroke:#E67E22,stroke-width:3px
style CallRecord stroke:#E67E22,stroke-width:3px
style InvokeFactory stroke:#95A5A6,stroke-width:3px
```
