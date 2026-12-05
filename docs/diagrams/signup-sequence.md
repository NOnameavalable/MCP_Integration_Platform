# Signup sequence

![Signup sequence](signup-sequence.png)

[Full-size SVG](signup-sequence.svg) · [Mermaid source](signup-sequence.mmd)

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
User->>View: Submit username, email, password, confirmation
View->>Binder: Registered submit callback
Binder->>View: Set busy
Binder->>Controller: execute(...) on background worker
Controller->>UC: execute(SignupInputData)
UC->>UC: Validate inputs
alt Invalid input
 UC->>Presenter: prepareFailView(message)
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
  UC->>Presenter: prepareFailView(message)
 end
end
Presenter->>VM: Publish result on JavaFX thread
VM-->>Binder: State listener
Binder->>View: Clear passwords and busy state; display result
opt Successful signup
 Binder->>Binder: Navigate to login
 Binder->>View: Show welcome confirmation with username
end
```
