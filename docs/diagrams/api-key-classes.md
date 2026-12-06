# API key and Gateway classes

```mermaid
classDiagram
class McpGatewayContent {
 -ApiKeyCard apiKeyCard
 +McpGatewayContent()
 +setLoggedIn(boolean loggedIn) void
 +setEndpoint(String endpoint) void
 +showMcpkitSummary(int mcpCount, int toolCount) void
 +getApiKeyCard() ApiKeyCard
 ~claudeCodeCommand(String endpoint, String apiKey) String
 +setOnLogin(Runnable callback) void
}
class ApiKeyCard {
 -Button create
 -TextField keyId
 -Button revoke
 -Label metadata
 -Label message
 -String endpoint
 -Runnable onCreate
 -Consumer~String~ onRevoke
 -boolean busy
 +ApiKeyCard()
 +setEndpoint(String endpoint) void
 +setOnCreateKey(Runnable callback) void
 +setOnRevokeKey(Consumer~String~ callback) void
 +showKeyProgress(boolean creating, boolean revoking) void
 +showKeyMetadata(String id, String prefix, Instant createdAt) void
 +showMessage(String text) void
 +clearRevokeKeyId() void
 +reset() void
 +showCreatedKey(String id, String rawKey) void
 -confirmRevoke() void
 -updateActions() void
 -readOnlyField(String text) TextField
 -field(String title, TextField input) VBox
 -commandField(TextArea command, Button copy) VBox
}
class ApiKeyBinder {
 -ApiKeyCard view
 -Session session
 -Runnable showLogin
 -CreateApiKeyController create
 -RevokeApiKeyController revoke
 -CreateApiKeyViewModel creation
 -RevokeApiKeyViewModel revocation
 -Runnable onRevokeFailure
 +ApiKeyBinder(ApiKeyCard view, Session session, Runnable showLogin, CreateApiKeyController create, RevokeApiKeyController revoke, CreateApiKeyViewModel creation, RevokeApiKeyViewModel revocation, Runnable onCreateFailure, Runnable onRevokeFailure)
 +ApiKeyBinder(ApiKeyCard view, Session session, Runnable showLogin, CreateApiKeyController create, RevokeApiKeyController revoke, CreateApiKeyViewModel creation, RevokeApiKeyViewModel revocation, Runnable onCreateFailure, Runnable onRevokeFailure, Executor executor)
 +bind() void
}
class ApiKey {
 -String keyId
 -String ownerUserId
 -String keyHash
 -String displayPrefix
 -Instant createdAt
 -Instant lastUsedAt
 -Instant revokedAt
 +ApiKey(String keyId, String ownerUserId, String keyHash, String displayPrefix, Instant createdAt)
 +ApiKey(String keyId, String ownerUserId, String keyHash, String displayPrefix, Instant createdAt, Instant lastUsedAt, Instant revokedAt)
 +getKeyId() String
 +getOwnerUserId() String
 +getKeyHash() String
 +getDisplayPrefix() String
 +getCreatedAt() Instant
 +getLastUsedAt() Instant
 +getRevokedAt() Instant
 +isActive() boolean
 +belongsTo(String userId) boolean
 +revoke(Instant at) void
 +markUsed(Instant at) void
 -checkNotBeforeCreation(Instant at, String fieldName) void
 -requireNonBlank(String value, String fieldName) String
 -requireTime(Instant at, String fieldName) Instant
}
class ApiKeyCredentials {
 <<interface>>
 +generateSecret() String
 +hashSecret(String secret) String
}
class CreateApiKeyController {
 -CreateApiKeyInputBoundary useCase
 +CreateApiKeyController(CreateApiKeyInputBoundary useCase)
 +execute(String userId) void
}
class CreateApiKeyDataAccessInterface {
 <<interface>>
 +save(ApiKey apiKey) void
}
class CreateApiKeyInputBoundary {
 <<interface>>
 +execute(CreateApiKeyInputData inputData) void
}
class CreateApiKeyInteractor {
 -CreateApiKeyDataAccessInterface dataAccess
 -CreateApiKeyOutputBoundary presenter
 -ApiKeyCredentials credentials
 -Clock clock
 -Supplier~String~ keyIdGenerator
 +CreateApiKeyInteractor(CreateApiKeyDataAccessInterface dataAccess, CreateApiKeyOutputBoundary presenter, ApiKeyCredentials credentials)
 +CreateApiKeyInteractor(CreateApiKeyDataAccessInterface dataAccess, CreateApiKeyOutputBoundary presenter, ApiKeyCredentials credentials, Clock clock, Supplier~String~ keyIdGenerator)
 +execute(CreateApiKeyInputData input) void
}
class CreateApiKeyOutputBoundary {
 <<interface>>
 +prepareSuccessView(CreateApiKeyOutputData outputData) void
 +prepareFailView(CreateApiKeyFailure failure) void
}
class CreateApiKeyPresenter {
 -CreateApiKeyViewModel viewModel
 -NoticeViewModel notices
 -Consumer~Runnable~ uiDispatcher
 +CreateApiKeyPresenter(CreateApiKeyViewModel viewModel, NoticeViewModel notices)
 +CreateApiKeyPresenter(CreateApiKeyViewModel viewModel, NoticeViewModel notices, Consumer~Runnable~ uiDispatcher)
 +prepareSuccessView(CreateApiKeyOutputData output) void
 +prepareFailView(CreateApiKeyFailure failure) void
 +prepareRequestFailureView() void
 -showAsToast(Notice notice) void
 -dispatchToJavaFx(Runnable action) void
}
class CreateApiKeyViewModel {
 -ReadOnlyObjectWrapper~Result~ state
 -KeyCreatedListener onKeyCreated
 +setOnKeyCreated(KeyCreatedListener listener) void
 +stateProperty() ReadOnlyObjectProperty~Result~
 +getState() Result
 ~showSuccess(String keyId, String displayPrefix, Instant createdAt, String rawKey) void
 ~showFailure(String errorMessage) void
}
class HttpApiKeyDataAccessObject {
 -HttpDbClient client
 +HttpApiKeyDataAccessObject(HttpDbClient client)
 +save(ApiKey apiKey) void
 +findById(String keyId) Optional~ApiKey~
 +revoke(String keyId, String ownerUserId) void
 -parseNullableInstant(JSONObject obj, String key) Instant
}
class RevokeApiKeyController {
 -RevokeApiKeyInputBoundary useCase
 +RevokeApiKeyController(RevokeApiKeyInputBoundary useCase)
 +execute(String userId, String keyId) void
}
class RevokeApiKeyDataAccessInterface {
 <<interface>>
 +findById(String keyId) Optional~ApiKey~
 +revoke(String keyId, String ownerUserId) void
}
class RevokeApiKeyInputBoundary {
 <<interface>>
 +execute(RevokeApiKeyInputData inputData) void
}
class RevokeApiKeyInteractor {
 -RevokeApiKeyDataAccessInterface dataAccess
 -RevokeApiKeyOutputBoundary presenter
 +RevokeApiKeyInteractor(RevokeApiKeyDataAccessInterface dataAccess, RevokeApiKeyOutputBoundary presenter)
 +execute(RevokeApiKeyInputData input) void
}
class RevokeApiKeyOutputBoundary {
 <<interface>>
 +prepareSuccessView(RevokeApiKeyOutputData outputData) void
 +prepareFailView(RevokeApiKeyFailure failure) void
}
class RevokeApiKeyPresenter {
 -RevokeApiKeyViewModel viewModel
 -NoticeViewModel notices
 -Consumer~Runnable~ uiDispatcher
 +RevokeApiKeyPresenter(RevokeApiKeyViewModel viewModel, NoticeViewModel notices)
 +RevokeApiKeyPresenter(RevokeApiKeyViewModel viewModel, NoticeViewModel notices, Consumer~Runnable~ uiDispatcher)
 +prepareSuccessView(RevokeApiKeyOutputData output) void
 +prepareFailView(RevokeApiKeyFailure failure) void
 +prepareRequestFailureView() void
 -showAsToast(Notice notice) void
 -dispatchToJavaFx(Runnable action) void
}
class RevokeApiKeyViewModel {
 -ReadOnlyObjectWrapper~Result~ state
 +stateProperty() ReadOnlyObjectProperty~Result~
 +getState() Result
 ~showSuccess(String keyId, boolean alreadyRevoked) void
 ~showFailure(String errorMessage) void
}
class SecureApiKeyCredentials {
 -SecureRandom random
 +generateSecret() String
 +hashSecret(String secret) String
 +matches(String secret, String encodedHash) boolean
}
class Session {
 -List~AuthStateListener~ authStateListeners
 -LoginOutputData currentUser
 +addAuthStateListener(AuthStateListener listener) void
 +login(LoginOutputData data) void
 +logout() void
 +isLoggedIn() boolean
 +getUserId() String
 +getUsername() String
 +getEmail() String
 -notifyAuthStateChanged(boolean loggedIn) void
}
class SqliteApiKeyDataAccessObject {
 -SqliteDatabaseManager dbManager
 +SqliteApiKeyDataAccessObject(SqliteDatabaseManager dbManager)
 +save(ApiKey apiKey) void
 +findById(String keyId) Optional~ApiKey~
 +revoke(String keyId, String ownerUserId) void
}
CreateApiKeyController --> CreateApiKeyInputBoundary
CreateApiKeyInteractor ..|> CreateApiKeyInputBoundary
CreateApiKeyInteractor --> CreateApiKeyOutputBoundary
CreateApiKeyInteractor --> CreateApiKeyDataAccessInterface
CreateApiKeyInteractor --> ApiKeyCredentials
CreateApiKeyInteractor ..> ApiKey
SecureApiKeyCredentials ..|> ApiKeyCredentials
CreateApiKeyPresenter ..|> CreateApiKeyOutputBoundary
CreateApiKeyPresenter --> CreateApiKeyViewModel
RevokeApiKeyController --> RevokeApiKeyInputBoundary
RevokeApiKeyInteractor ..|> RevokeApiKeyInputBoundary
RevokeApiKeyInteractor --> RevokeApiKeyOutputBoundary
RevokeApiKeyInteractor --> RevokeApiKeyDataAccessInterface
RevokeApiKeyInteractor ..> ApiKey
RevokeApiKeyPresenter ..|> RevokeApiKeyOutputBoundary
RevokeApiKeyPresenter --> RevokeApiKeyViewModel
HttpApiKeyDataAccessObject ..|> CreateApiKeyDataAccessInterface
HttpApiKeyDataAccessObject ..|> RevokeApiKeyDataAccessInterface
SqliteApiKeyDataAccessObject ..|> CreateApiKeyDataAccessInterface
SqliteApiKeyDataAccessObject ..|> RevokeApiKeyDataAccessInterface
McpGatewayContent --> ApiKeyCard
ApiKeyCard ..> McpGatewayContent : builds setup command
ApiKeyBinder --> ApiKeyCard
ApiKeyBinder --> Session
ApiKeyBinder --> CreateApiKeyController
ApiKeyBinder --> RevokeApiKeyController
ApiKeyBinder --> CreateApiKeyViewModel
ApiKeyBinder --> RevokeApiKeyViewModel
```

[Back to README](../../README.md#design-diagrams)
