# Use Case 4: Signup — Sequence Diagram

[Back to README](../../../README.md#use-cases) · [Class diagram](../uml/04-signup.md)

```mermaid
sequenceDiagram
actor User
participant View as SignupContent
participant Binder as SignupPageBinder
participant Controller as SignupController
participant UC as SignupInteractor
participant Hash as PasswordHasher
participant DAO as HttpUserDataAccessObject
participant Server as UserDbHttpHandler / SQLite DAO
participant Presenter as SignupPresenter
participant VM as SignupViewModel
participant Notices as NoticeViewModel
User->>View: Submit username, email, password, confirmation
View->>Binder: Registered submit callback
Binder->>View: Set busy
Binder->>Controller: execute(...) on background worker
Controller->>UC: execute(SignupInputData)
UC->>UC: Validate inputs
alt Invalid input
 UC->>Presenter: prepareFailView(failure)
else Valid input
 UC->>Hash: hash(password)
 Hash-->>UC: passwordHash
 UC->>DAO: save(User)
 DAO->>Server: One save request
 Server->>Server: Insert with unique constraints
 alt Saved
  Server-->>DAO: Success
  DAO-->>UC: Return
  UC->>Presenter: prepareSuccessView(SignupOutputData)
 else Conflict or storage failure
  Server-->>DAO: Failure
  DAO-->>UC: Exception
  UC->>Presenter: prepareFailView(failure)
 end
end
Presenter->>VM: Publish result on JavaFX thread
VM-->>Binder: State listener
Binder->>View: Clear passwords and busy state
alt Successful signup
 Binder->>Binder: Navigate to login
 Presenter->>Notices: Publish account-created toast
else Failed signup
 Presenter->>Notices: Publish error toast
end
```
