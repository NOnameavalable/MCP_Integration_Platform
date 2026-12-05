# API key and Account classes

```mermaid
classDiagram
class AccountContent {
 -VBox profile
 -VBox signedOut
 -Label heading
 -TextField username
 -TextField email
 -TextField userId
 -TextField keyId
 -Label message
 -Label metadata
 -Button create
 -Button revoke
 -Button login
 -Runnable onCreate
 -Consumer~String~ onRevoke
 -boolean busy
 +AccountContent()
 -value(String id) TextField
 -field(String title, TextField input) VBox
 +renderProfile(String id, String name, String address) void
 +showKeyProgress(boolean creating, boolean revoking) void
 +showKeyMetadata(String id, String prefix, Instant createdAt) void
 +clearRevokeKeyId() void
 +setOnCreateKey(Runnable callback) void
 +setOnRevokeKey(Consumer~String~ callback) void
 +setOnLogin(Runnable callback) void
 +setBusy(boolean value) void
 -updateActions() void
 +showMessage(String text) void
 +showCreatedKey(String id, String rawKey) void
}
class AccountPageBinder {
 -AccountContent view
 -Session session
 -Runnable showLogin
 -CreateApiKeyController create
 -RevokeApiKeyController revoke
 -CreateApiKeyViewModel creation
 -RevokeApiKeyViewModel revocation
 -Runnable onRevokeFailure
 +AccountPageBinder(AccountContent view, Session session, Runnable showLogin, CreateApiKeyController create, RevokeApiKeyController revoke, CreateApiKeyViewModel creation, RevokeApiKeyViewModel revocation, Runnable onCreateFailure, Runnable onRevokeFailure)
 +AccountPageBinder(AccountContent view, Session session, Runnable showLogin, CreateApiKeyController create, RevokeApiKeyController revoke, CreateApiKeyViewModel creation, RevokeApiKeyViewModel revocation, Runnable onCreateFailure, Runnable onRevokeFailure, Executor executor)
 +bind() void
 -renderProfile() void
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
 +prepareFailView(String errorMessage) void
}
class CreateApiKeyPresenter {
 -CreateApiKeyViewModel viewModel
 -Consumer~Runnable~ uiDispatcher
 +CreateApiKeyPresenter(CreateApiKeyViewModel viewModel)
 +CreateApiKeyPresenter(CreateApiKeyViewModel viewModel, Consumer~Runnable~ uiDispatcher)
 +prepareSuccessView(CreateApiKeyOutputData output) void
 +prepareFailView(String errorMessage) void
 +prepareRequestFailureView() void
 -dispatchToJavaFx(Runnable action) void
}
class CreateApiKeyViewModel {
 -ReadOnlyObjectWrapper~Result~ state
 -Consumer~CreateApiKeyOutputData~ onKeyCreated
 +setOnKeyCreated(Consumer~CreateApiKeyOutputData~ listener) void
 +stateProperty() ReadOnlyObjectProperty~Result~
 +getState() Result
 ~showSuccess(CreateApiKeyOutputData output) void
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
 +prepareFailView(String errorMessage) void
}
class RevokeApiKeyPresenter {
 -RevokeApiKeyViewModel viewModel
 -Consumer~Runnable~ uiDispatcher
 +RevokeApiKeyPresenter(RevokeApiKeyViewModel viewModel)
 +RevokeApiKeyPresenter(RevokeApiKeyViewModel viewModel, Consumer~Runnable~ uiDispatcher)
 +prepareSuccessView(RevokeApiKeyOutputData output) void
 +prepareFailView(String errorMessage) void
 +prepareRequestFailureView() void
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
AccountPageBinder --> AccountContent
AccountPageBinder --> Session
AccountPageBinder --> CreateApiKeyController
AccountPageBinder --> RevokeApiKeyController
AccountPageBinder --> CreateApiKeyViewModel
AccountPageBinder --> RevokeApiKeyViewModel
```

[Back to README](../../README.md#design-diagrams)
