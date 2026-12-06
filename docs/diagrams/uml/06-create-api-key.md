# Use Case 6: Create API Key — Class Diagram

[Back to README](../../../README.md#use-cases) · [Sequence diagram](../sequence/06-create-api-key.md)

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
class CreateApiKeyController {
 +execute(String) void
}
class CreateApiKeyInputBoundary {
 <<interface>>
 +execute(CreateApiKeyInputData) void
}
class CreateApiKeyInteractor {
 +execute(CreateApiKeyInputData) void
}
class CreateApiKeyOutputBoundary {
 <<interface>>
 +prepareSuccessView(CreateApiKeyOutputData) void
 +prepareFailView(CreateApiKeyFailure) void
}
class CreateApiKeyPresenter {
 +prepareSuccessView(CreateApiKeyOutputData) void
 +prepareFailView(CreateApiKeyFailure) void
 +prepareRequestFailureView() void
}
class CreateApiKeyViewModel {
 +setOnKeyCreated(KeyCreatedListener) void
 +stateProperty() ReadOnlyObjectProperty~Result~
 +getState() Result
}
class CreateApiKeyDataAccessInterface {
 <<interface>>
 +save(ApiKey) void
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
class ApiKeyCredentials {
 <<interface>>
 +generateSecret() String
 +hashSecret(String) String
}
class SecureApiKeyCredentials {
 +generateSecret() String
 +hashSecret(String) String
 +matches(String, String) boolean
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
class CreateApiKeyFactory {
 +create(CreateApiKeyViewModel, NoticeViewModel) WiredController~CreateApiKeyController~
 +create(CreateApiKeyDataAccessInterface, CreateApiKeyViewModel, NoticeViewModel, Consumer~Runnable~) WiredController~CreateApiKeyController~
}
McpGatewayContent --> ApiKeyCard
ApiKeyBinder --> ApiKeyCard
ApiKeyBinder --> CreateApiKeyController
ApiKeyBinder --> CreateApiKeyViewModel
ApiKeyBinder --> Session
CreateApiKeyController --> CreateApiKeyInputBoundary
CreateApiKeyInteractor ..|> CreateApiKeyInputBoundary
CreateApiKeyInteractor --> ApiKeyCredentials
CreateApiKeyInteractor --> CreateApiKeyDataAccessInterface
CreateApiKeyInteractor --> CreateApiKeyOutputBoundary
CreateApiKeyInteractor ..> ApiKey
CreateApiKeyPresenter ..|> CreateApiKeyOutputBoundary
CreateApiKeyPresenter --> CreateApiKeyViewModel
HttpApiKeyDataAccessObject ..|> CreateApiKeyDataAccessInterface
HttpApiKeyDataAccessObject ..> ApiKey : creates
SqliteApiKeyDataAccessObject ..|> CreateApiKeyDataAccessInterface
SqliteApiKeyDataAccessObject ..> ApiKey : creates
SecureApiKeyCredentials ..|> ApiKeyCredentials
CreateApiKeyFactory ..> CreateApiKeyController : creates
CreateApiKeyFactory ..> CreateApiKeyInteractor : creates
CreateApiKeyFactory ..> CreateApiKeyPresenter : creates
CreateApiKeyFactory ..> SecureApiKeyCredentials : creates
style McpGatewayContent stroke:#3498DB,stroke-width:3px
style ApiKeyCard stroke:#3498DB,stroke-width:3px
style ApiKeyBinder stroke:#95A5A6,stroke-width:3px
style Session stroke:#27AE60,stroke-width:3px
style CreateApiKeyController stroke:#27AE60,stroke-width:3px
style CreateApiKeyInputBoundary stroke:#D4AC0D,stroke-width:3px
style CreateApiKeyInteractor stroke:#D4AC0D,stroke-width:3px
style CreateApiKeyOutputBoundary stroke:#D4AC0D,stroke-width:3px
style CreateApiKeyPresenter stroke:#27AE60,stroke-width:3px
style CreateApiKeyViewModel stroke:#27AE60,stroke-width:3px
style CreateApiKeyDataAccessInterface stroke:#D4AC0D,stroke-width:3px
style HttpApiKeyDataAccessObject stroke:#3498DB,stroke-width:3px
style SqliteApiKeyDataAccessObject stroke:#3498DB,stroke-width:3px
style ApiKeyCredentials stroke:#D4AC0D,stroke-width:3px
style SecureApiKeyCredentials stroke:#3498DB,stroke-width:3px
style ApiKey stroke:#E67E22,stroke-width:3px
style CreateApiKeyFactory stroke:#95A5A6,stroke-width:3px
```
