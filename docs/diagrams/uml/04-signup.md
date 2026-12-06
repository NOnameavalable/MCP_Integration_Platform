# Use Case 4: Signup — Class Diagram

[Back to README](../../../README.md#use-cases) · [Sequence diagram](../sequence/04-signup.md)

Border colors follow the Clean Architecture layers: blue = frameworks and drivers, green = interface adapters, yellow = use case, orange = entities, gray = app wiring. Only public members are shown.

```mermaid
classDiagram
direction LR
class SignupContent {
 +setOnSubmit(SubmitHandler) void
 +setOnLogin(Runnable) void
}
class AuthFormContent {
 <<abstract>>
 +setBusy(boolean) void
 +clearPasswords() void
}
class SignupPageBinder {
 +bind() void
}
class AsyncPageBinder {
 <<abstract>>
}
class SignupController {
 +execute(String, String, String, String) void
}
class SignupInputBoundary {
 <<interface>>
 +execute(SignupInputData) void
}
class SignupInteractor {
 +execute(SignupInputData) void
}
class SignupOutputBoundary {
 <<interface>>
 +prepareSuccessView(SignupOutputData) void
 +prepareFailView(SignupFailure) void
}
class SignupPresenter {
 +prepareSuccessView(SignupOutputData) void
 +prepareFailView(SignupFailure) void
 +prepareRequestFailureView() void
}
class SignupViewModel {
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
class SignupDataAccessInterface {
 <<interface>>
 +save(User) void
}
class HttpUserDataAccessObject {
 +save(User) void
 +findByIdentifier(String) User
}
class SqliteUserDataAccessObject {
 +save(User) void
 +findByIdentifier(String) User
}
class PasswordHasher {
 <<interface>>
 +hash(String) String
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
class SignupFactory {
 +create(SignupViewModel, NoticeViewModel) WiredController~SignupController~
 +create(SignupDataAccessInterface, SignupViewModel, NoticeViewModel, Consumer~Runnable~) WiredController~SignupController~
}
SignupContent --|> AuthFormContent
SignupPageBinder --|> AsyncPageBinder
SignupPageBinder --> SignupContent
SignupPageBinder --> SignupController
SignupPageBinder --> SignupViewModel
SignupController --> SignupInputBoundary
SignupInteractor ..|> SignupInputBoundary
SignupInteractor --> PasswordHasher
SignupInteractor --> SignupDataAccessInterface
SignupInteractor --> SignupOutputBoundary
SignupInteractor ..> User
SignupPresenter ..|> SignupOutputBoundary
SignupPresenter --> NoticeViewModel
SignupPresenter --> SignupViewModel
HttpUserDataAccessObject ..|> SignupDataAccessInterface
HttpUserDataAccessObject ..> User : creates
SqliteUserDataAccessObject ..|> SignupDataAccessInterface
SqliteUserDataAccessObject ..> User : creates
Pbkdf2PasswordHasher ..|> PasswordHasher
SignupFactory ..> SignupController : creates
SignupFactory ..> SignupInteractor : creates
SignupFactory ..> SignupPresenter : creates
SignupFactory ..> Pbkdf2PasswordHasher : creates
style SignupContent stroke:#3498DB,stroke-width:3px
style AuthFormContent stroke:#3498DB,stroke-width:3px
style SignupPageBinder stroke:#95A5A6,stroke-width:3px
style AsyncPageBinder stroke:#95A5A6,stroke-width:3px
style SignupController stroke:#27AE60,stroke-width:3px
style SignupInputBoundary stroke:#D4AC0D,stroke-width:3px
style SignupInteractor stroke:#D4AC0D,stroke-width:3px
style SignupOutputBoundary stroke:#D4AC0D,stroke-width:3px
style SignupPresenter stroke:#27AE60,stroke-width:3px
style SignupViewModel stroke:#27AE60,stroke-width:3px
style NoticeViewModel stroke:#27AE60,stroke-width:3px
style SignupDataAccessInterface stroke:#D4AC0D,stroke-width:3px
style HttpUserDataAccessObject stroke:#3498DB,stroke-width:3px
style SqliteUserDataAccessObject stroke:#3498DB,stroke-width:3px
style PasswordHasher stroke:#D4AC0D,stroke-width:3px
style Pbkdf2PasswordHasher stroke:#3498DB,stroke-width:3px
style User stroke:#E67E22,stroke-width:3px
style SignupFactory stroke:#95A5A6,stroke-width:3px
```
