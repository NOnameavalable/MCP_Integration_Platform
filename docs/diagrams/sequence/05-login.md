# Use Case 5: Login — Sequence Diagram

[Back to README](../../../README.md#use-cases) · [Class diagram](../uml/05-login.md)

```mermaid
sequenceDiagram
actor User
participant View as LoginContent
participant Binder as LoginPageBinder
participant Controller as LoginController
participant UC as LoginInteractor
participant DAO as HttpUserDataAccessObject
participant Server as UserDbHttpHandler / SQLite DAO
participant Verifier as Pbkdf2PasswordHasher
participant Presenter as LoginPresenter
participant VM as LoginViewModel
participant Notices as NoticeViewModel
participant Session
User->>View: Submit username or email and password
View->>Binder: Submit callback
Binder->>View: setBusy(true)
Binder->>Controller: execute(identifier, password) on background worker
Controller->>UC: excute(LoginInputData)
alt Identifier or password missing
 UC->>Presenter: prepareFailView(MISSING_IDENTIFIER or MISSING_PASSWORD)
else Fields present
 UC->>DAO: findByIdentifier(identifier)
 DAO->>Server: POST /db/users/find-by-identifier
 Server-->>DAO: User record or none
 DAO-->>UC: User or null
 alt User found
  UC->>Verifier: matches(password, passwordHash)
  Verifier-->>UC: true or false
 end
 alt Password matches
  UC->>Presenter: prepareSuccessView(userId, username, email)
  Presenter->>VM: showSuccess(...) on JavaFX thread
  VM-->>Binder: State listener
  Binder->>View: clearPasswords(), setBusy(false)
  Binder->>Session: login(userId, username, email)
  Session-->>User: Auth listeners show the signed-in pages
 else Unknown user, wrong password, or server error
  UC->>Presenter: prepareFailView(failure)
 end
end
opt Login failed
 Presenter->>VM: showFailure() on JavaFX thread
 VM-->>Binder: State listener
 Binder->>View: clearPasswords(), setBusy(false)
 Presenter->>Notices: publish(error)
 Notices-->>User: Error toast
end
```
