# Use Case 5: Login — Class Diagram

[Back to README](../../../README.md#use-cases) · [Sequence diagram](../sequence/05-login.md)

Border colors follow the Clean Architecture layers: blue = frameworks and drivers, green = interface adapters, yellow = use case, orange = entities, gray = app wiring. Only public members are shown.

```mermaid
classDiagram
direction LR
class LoginContent {
 +setOnSubmit(BiConsumer~String,String~) void
 +setOnSignup(Runnable) void
}
class AuthFormContent {
 <<abstract>>
 +setBusy(boolean) void
 +clearPasswords() void
}
class LoginPageBinder {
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
class LoginController {
 +execute(String, String) void
}
class LoginInputBoundary {
 <<interface>>
 +excute(LoginInputData) void
}
class LoginInteractor {
 +excute(LoginInputData) void
}
class LoginOutputBoundary {
 <<interface>>
 +prepareSuccessView(LoginOutputData) void
 +prepareFailView(LoginFailure) void
}
class LoginPresenter {
 +prepareSuccessView(LoginOutputData) void
 +prepareFailView(LoginFailure) void
 +prepareRequestFailureView() void
}
class LoginViewModel {
 +stateProperty() ReadOnlyObjectProperty~Result~
 +getState() Result
 +isSuccessful() boolean
 +getUserId() String
 +getUsername() String
 +getEmail() String
}
class NoticeViewModel {
 +setListener(Consumer~Notice~) void
 +publish(Notice) void
}
class LoginDataAccessInterface {
 <<interface>>
 +findByIdentifier(String) User
}
class HttpUserDataAccessObject {
 +save(User) void
 +findByIdentifier(String) User
}
class SqliteUserDataAccessObject {
 +save(User) void
 +findByIdentifier(String) User
}
class PasswordVerifier {
 <<interface>>
 +matches(String, String) boolean
}
class Pbkdf2PasswordHasher {
 +hash(String) String
 +matches(String, String) boolean
}
class User {
 +getUserId() String
 +getUsername() String
 +getEmail() String
 +getPasswordHash() String
}
class LoginFactory {
 +create(LoginViewModel, NoticeViewModel) WiredController~LoginController~
 +create(LoginDataAccessInterface, LoginViewModel, NoticeViewModel, Consumer~Runnable~) WiredController~LoginController~
}
LoginContent --|> AuthFormContent
LoginPageBinder --|> AsyncPageBinder
LoginPageBinder --> LoginContent
LoginPageBinder --> LoginController
LoginPageBinder --> LoginViewModel
LoginPageBinder --> Session
LoginController --> LoginInputBoundary
LoginInteractor ..|> LoginInputBoundary
LoginInteractor --> LoginDataAccessInterface
LoginInteractor --> LoginOutputBoundary
LoginInteractor --> PasswordVerifier
LoginInteractor ..> User
LoginPresenter ..|> LoginOutputBoundary
LoginPresenter --> LoginViewModel
LoginPresenter --> NoticeViewModel
HttpUserDataAccessObject ..|> LoginDataAccessInterface
HttpUserDataAccessObject ..> User : creates
SqliteUserDataAccessObject ..|> LoginDataAccessInterface
SqliteUserDataAccessObject ..> User : creates
Pbkdf2PasswordHasher ..|> PasswordVerifier
LoginFactory ..> LoginController : creates
LoginFactory ..> LoginInteractor : creates
LoginFactory ..> LoginPresenter : creates
LoginFactory ..> Pbkdf2PasswordHasher : creates
style LoginContent stroke:#3498DB,stroke-width:3px
style AuthFormContent stroke:#3498DB,stroke-width:3px
style LoginPageBinder stroke:#95A5A6,stroke-width:3px
style AsyncPageBinder stroke:#95A5A6,stroke-width:3px
style Session stroke:#27AE60,stroke-width:3px
style LoginController stroke:#27AE60,stroke-width:3px
style LoginInputBoundary stroke:#D4AC0D,stroke-width:3px
style LoginInteractor stroke:#D4AC0D,stroke-width:3px
style LoginOutputBoundary stroke:#D4AC0D,stroke-width:3px
style LoginPresenter stroke:#27AE60,stroke-width:3px
style LoginViewModel stroke:#27AE60,stroke-width:3px
style NoticeViewModel stroke:#27AE60,stroke-width:3px
style LoginDataAccessInterface stroke:#D4AC0D,stroke-width:3px
style HttpUserDataAccessObject stroke:#3498DB,stroke-width:3px
style SqliteUserDataAccessObject stroke:#3498DB,stroke-width:3px
style PasswordVerifier stroke:#D4AC0D,stroke-width:3px
style Pbkdf2PasswordHasher stroke:#3498DB,stroke-width:3px
style User stroke:#E67E22,stroke-width:3px
style LoginFactory stroke:#95A5A6,stroke-width:3px
```
