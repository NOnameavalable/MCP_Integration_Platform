# Signup dependencies

![Signup dependencies](signup-classes.png)

[Full-size SVG](signup-classes.svg) · [Mermaid source](signup-classes.mmd)

```mermaid
classDiagram
class SignupInputBoundary {
 <<interface>>
 +execute(SignupInputData input)
}
class SignupOutputBoundary {
 <<interface>>
 +prepareSuccessView(SignupOutputData output)
 +prepareFailView(String error)
}
class SignupDataAccessInterface {
 <<interface>>
 +save(User user)
}
class PasswordHasher {
 <<interface>>
 +hash(String password) String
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
