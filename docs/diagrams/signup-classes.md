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
class AuthFormContent {
 <<abstract>>
 #addField(String id, String label, String prompt, TextField input) void
 #setSubmitAction(Runnable action) void
 #setSwitchAction(Runnable action) void
 +setBusy(boolean value) void
 +clearPasswords() void
}
class SignupContent {
 -TextField username
 -TextField email
 -PasswordField password
 -PasswordField repeatPassword
 +SignupContent()
 +setOnSubmit(SubmitHandler callback) void
 +setOnLogin(Runnable callback) void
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
 +create(SignupViewModel viewModel, NoticeViewModel notices) WiredController~SignupController~
 +create(SignupDataAccessInterface dataAccess, SignupViewModel viewModel, NoticeViewModel notices, Consumer~Runnable~ uiDispatcher) WiredController~SignupController~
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
 -validate(SignupInputData input) SignupFailure
}
class SignupOutputBoundary {
 <<interface>>
 +prepareSuccessView(SignupOutputData outputData) void
 +prepareFailView(SignupFailure failure) void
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
 -NoticeViewModel notices
 -Consumer~Runnable~ uiDispatcher
 +SignupPresenter(SignupViewModel viewModel, NoticeViewModel notices)
 +SignupPresenter(SignupViewModel viewModel, NoticeViewModel notices, Consumer~Runnable~ uiDispatcher)
 +prepareSuccessView(SignupOutputData outputData) void
 +prepareFailView(SignupFailure failure) void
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
 ~showFailure() void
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
 +User(String userId, String username, String email, String passwordHash)
 +getUserId() String
 +getUsername() String
 +getEmail() String
 +getPasswordHash() String
 -requireNonBlank(String value, String fieldName) String
}
SignupContent --|> AuthFormContent
SignupController --> SignupInputBoundary
SignupInteractor ..|> SignupInputBoundary
SignupInteractor --> SignupOutputBoundary
SignupInteractor --> SignupDataAccessInterface
SignupInteractor --> PasswordHasher
SignupInteractor ..> User
SignupPresenter ..|> SignupOutputBoundary
SignupPresenter --> SignupViewModel
SignupPresenter --> NoticeViewModel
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
