# Use Case 7: Revoke API Key — Class Diagram

[Back to README](../../../README.md#use-cases) · [Sequence diagram](../sequence/07-revoke-api-key.md)

Border colors follow the Clean Architecture layers: blue = frameworks and drivers, green = interface adapters, yellow = use case, orange = entities, gray = app wiring. Only public members are shown.

```mermaid
classDiagram
direction LR
class McpGatewayContent {
 +setEndpoint(String) void
 +showMcpkitSummary(int, int) void
 +getApiKeyCard() ApiKeyCard
}
class ApiKeyCard {
 +setEndpoint(String) void
 +setOnCreateKey(Runnable) void
 +setOnRevokeKey(Consumer~String~) void
 +showKeyProgress(boolean, boolean) void
 +showKeyMetadata(String, String, Instant) void
 +showMessage(String) void
 +clearRevokeKeyId() void
 +reset() void
 +showCreatedKey(String, String) void
}
class ApiKeyBinder {
 +bind() void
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
class RevokeApiKeyController {
 +execute(String, String) void
}
class RevokeApiKeyInputBoundary {
 <<interface>>
 +execute(RevokeApiKeyInputData) void
}
class RevokeApiKeyInteractor {
 +execute(RevokeApiKeyInputData) void
}
class RevokeApiKeyOutputBoundary {
 <<interface>>
 +prepareSuccessView(RevokeApiKeyOutputData) void
 +prepareFailView(RevokeApiKeyFailure) void
}
class RevokeApiKeyPresenter {
 +prepareSuccessView(RevokeApiKeyOutputData) void
 +prepareFailView(RevokeApiKeyFailure) void
 +prepareRequestFailureView() void
}
class RevokeApiKeyViewModel {
 +stateProperty() ReadOnlyObjectProperty~Result~
 +getState() Result
}
class RevokeApiKeyDataAccessInterface {
 <<interface>>
 +findById(String) Optional~ApiKey~
 +revoke(String, String) void
}
class HttpApiKeyDataAccessObject {
 +save(ApiKey) void
 +findById(String) Optional~ApiKey~
 +revoke(String, String) void
}
class SqliteApiKeyDataAccessObject {
 +save(ApiKey) void
 +findById(String) Optional~ApiKey~
 +revoke(String, String) void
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
class RevokeApiKeyFactory {
 +create(RevokeApiKeyViewModel, NoticeViewModel) WiredController~RevokeApiKeyController~
 +create(RevokeApiKeyDataAccessInterface, RevokeApiKeyViewModel, NoticeViewModel, Consumer~Runnable~) WiredController~RevokeApiKeyController~
}
McpGatewayContent --> ApiKeyCard
ApiKeyBinder --> ApiKeyCard
ApiKeyBinder --> RevokeApiKeyController
ApiKeyBinder --> RevokeApiKeyViewModel
ApiKeyBinder --> Session
RevokeApiKeyController --> RevokeApiKeyInputBoundary
RevokeApiKeyInteractor ..|> RevokeApiKeyInputBoundary
RevokeApiKeyInteractor --> RevokeApiKeyDataAccessInterface
RevokeApiKeyInteractor --> RevokeApiKeyOutputBoundary
RevokeApiKeyInteractor ..> ApiKey
RevokeApiKeyPresenter ..|> RevokeApiKeyOutputBoundary
RevokeApiKeyPresenter --> RevokeApiKeyViewModel
HttpApiKeyDataAccessObject ..|> RevokeApiKeyDataAccessInterface
HttpApiKeyDataAccessObject ..> ApiKey : creates
SqliteApiKeyDataAccessObject ..|> RevokeApiKeyDataAccessInterface
SqliteApiKeyDataAccessObject ..> ApiKey : creates
RevokeApiKeyFactory ..> RevokeApiKeyController : creates
RevokeApiKeyFactory ..> RevokeApiKeyInteractor : creates
RevokeApiKeyFactory ..> RevokeApiKeyPresenter : creates
RevokeApiKeyFactory ..> RevokeApiKeyDataAccessInterface : creates
style McpGatewayContent stroke:#3498DB,stroke-width:3px
style ApiKeyCard stroke:#3498DB,stroke-width:3px
style ApiKeyBinder stroke:#95A5A6,stroke-width:3px
style Session stroke:#27AE60,stroke-width:3px
style RevokeApiKeyController stroke:#27AE60,stroke-width:3px
style RevokeApiKeyInputBoundary stroke:#D4AC0D,stroke-width:3px
style RevokeApiKeyInteractor stroke:#D4AC0D,stroke-width:3px
style RevokeApiKeyOutputBoundary stroke:#D4AC0D,stroke-width:3px
style RevokeApiKeyPresenter stroke:#27AE60,stroke-width:3px
style RevokeApiKeyViewModel stroke:#27AE60,stroke-width:3px
style RevokeApiKeyDataAccessInterface stroke:#D4AC0D,stroke-width:3px
style HttpApiKeyDataAccessObject stroke:#3498DB,stroke-width:3px
style SqliteApiKeyDataAccessObject stroke:#3498DB,stroke-width:3px
style ApiKey stroke:#E67E22,stroke-width:3px
style RevokeApiKeyFactory stroke:#95A5A6,stroke-width:3px
```
