# Signup classes

```mermaid
classDiagram
class HttpUserDataAccessObject {
 -HttpDbClient client
 +HttpUserDataAccessObject(HttpDbClient client)
 +save(User user) void
 +findByIdentifier(String identifier) User
}
class PasswordHasher {
 <<interface>>
 +hash(String password) String
}
class Pbkdf2PasswordHasher {
 -int ITERATIONS
 -int SALT_BYTES
 -int HASH_BITS
 -String PREFIX
 -SecureRandom random
 +hash(String password) String
 +matches(String password, String encodedHash) boolean
 -derive(String password, byte[] salt) byte[]
}
class SignupContent {
 -TextField username
 -TextField email
 -PasswordField password
 -PasswordField repeatPassword
 -Label message
 -Button submit
 -BooleanProperty busy
 -ObjectProperty~SubmitHandler~ onSubmit
 -ObjectProperty~Runnable~ onLogin
 +SignupContent()
 -field(String text, TextField input) VBox
 -submit() void
 +setOnSubmit(SubmitHandler callback) void
 +setOnLogin(Runnable callback) void
 +setBusy(boolean value) void
 +showMessage(String text) void
 +showAccountCreated(Window owner, String registeredUsername) void
 +clearPasswords() void
}
class SignupController {
 -SignupInputBoundary signup
 +SignupController(SignupInputBoundary signup)
 +execute(String username, String email, String password, String repeatPassword) void
}
class SignupDataAccessInterface {
 <<interface>>
 +save(User user) void
}
class SignupFactory {
 -SignupFactory()
 +create(SignupViewModel viewModel) WiredController~SignupController~
 +create(SignupDataAccessInterface dataAccess, SignupViewModel viewModel, Consumer~Runnable~ uiDispatcher) WiredController~SignupController~
 -remoteDataAccess() SignupDataAccessInterface
 -assemble(SignupDataAccessInterface dataAccess, SignupPresenter presenter) WiredController~SignupController~
}
class SignupInputBoundary {
 <<interface>>
 +execute(SignupInputData inputData) void
}
class SignupInteractor {
 -Pattern EMAIL
 -SignupDataAccessInterface dataAccess
 -SignupOutputBoundary presenter
 -PasswordHasher passwordHasher
 -Supplier~String~ userIdGenerator
 +SignupInteractor(SignupDataAccessInterface dataAccess, SignupOutputBoundary presenter, PasswordHasher passwordHasher)
 +SignupInteractor(SignupDataAccessInterface dataAccess, SignupOutputBoundary presenter, PasswordHasher passwordHasher, Supplier~String~ userIdGenerator)
 +execute(SignupInputData inputData) void
 -validate(SignupInputData input) String
}
class SignupOutputBoundary {
 <<interface>>
 +prepareSuccessView(SignupOutputData outputData) void
 +prepareFailView(String errorMessage) void
}
class SignupPageBinder {
 -SignupContent view
 -SignupController controller
 -SignupViewModel model
 -Runnable showLogin
 +SignupPageBinder(SignupContent view, SignupController controller, SignupViewModel model, Runnable onRequestFailure, Runnable showLogin)
 +SignupPageBinder(SignupContent view, SignupController controller, SignupViewModel model, Runnable onRequestFailure, Runnable showLogin, Executor executor)
 +bind() void
}
class SignupPresenter {
 -SignupViewModel viewModel
 -Consumer~Runnable~ uiDispatcher
 +SignupPresenter(SignupViewModel viewModel)
 +SignupPresenter(SignupViewModel viewModel, Consumer~Runnable~ uiDispatcher)
 +prepareSuccessView(SignupOutputData outputData) void
 +prepareFailView(String errorMessage) void
 +prepareRequestFailureView() void
 -dispatchToJavaFx(Runnable action) void
}
class SignupViewModel {
 -ReadOnlyObjectWrapper~Result~ state
 +stateProperty() ReadOnlyObjectProperty~Result~
 +getState() Result
 +isSuccessful() boolean
 +getUserId() String
 +getUsername() String
 +getEmail() String
 +getErrorMessage() String
 ~showSuccess(String userId, String username, String email) void
 ~showFailure(String errorMessage) void
}
class SqliteUserDataAccessObject {
 -SqliteDatabaseManager dbManager
 +SqliteUserDataAccessObject(SqliteDatabaseManager dbManager)
 +save(User user) void
 +findByIdentifier(String identifier) User
}
class User {
 -String userId
 -String username
 -String email
 -String passwordHash
 -Mcpkit mcpkit
 +User(String userId, String username, String email, String passwordHash)
 +User(String userId, String username, String email, String passwordHash, Mcpkit mcpkit)
 +getUserId() String
 +getUsername() String
 +getEmail() String
 +getPasswordHash() String
 +getMcpkit() Mcpkit
 -requireNonBlank(String value, String fieldName) String
}
SignupController --> SignupInputBoundary
SignupInteractor ..|> SignupInputBoundary
SignupInteractor --> SignupOutputBoundary
SignupInteractor --> SignupDataAccessInterface
SignupInteractor --> PasswordHasher
SignupInteractor ..> User
SignupPresenter ..|> SignupOutputBoundary
SignupPresenter --> SignupViewModel
HttpUserDataAccessObject ..|> SignupDataAccessInterface
SqliteUserDataAccessObject ..|> SignupDataAccessInterface
Pbkdf2PasswordHasher ..|> PasswordHasher
SignupPageBinder --> SignupContent
SignupPageBinder --> SignupController
SignupPageBinder --> SignupViewModel
SignupFactory ..> SignupInteractor : assembles
SignupFactory ..> SignupPresenter : assembles
SignupFactory ..> SignupController : assembles
```

[Back to README](../../README.md#design-diagrams)
