# Create API key sequence

![Create API key sequence](create-key-sequence.png)

[Full-size SVG](create-key-sequence.svg) · [Mermaid source](create-key-sequence.mmd)

```mermaid
sequenceDiagram
actor User
participant View as AccountContent
participant Binder as AccountPageBinder
participant Session
participant Controller as CreateApiKeyController
participant UC as CreateApiKeyInteractor
participant Cred as ApiKeyCredentials
participant DAO as HttpApiKeyDataAccessObject
participant Server as ApiKeyDbHttpHandler / SQLite DAO
participant Presenter as CreateApiKeyPresenter
participant VM as CreateApiKeyViewModel
User->>View: Create API key
View->>Binder: Registered create callback
Binder->>Session: getUserId()
Session-->>Binder: ownerUserId
Binder->>View: Show creation progress
Binder->>Controller: execute(ownerUserId) on background worker
Controller->>UC: execute(input)
UC->>Cred: generateSecret(), hashSecret(secret)
Cred-->>UC: Raw secret and verification hash
UC->>DAO: save(ApiKey with hash and metadata)
DAO->>Server: Save key record
alt Saved
 Server-->>DAO: Success
 DAO-->>UC: Return
 UC->>Presenter: prepareSuccessView(output with raw secret)
 Presenter->>VM: showSuccess(output) on JavaFX thread
 VM-->>Binder: Safe metadata state listener
 Binder->>View: Show ID, prefix, time; finish progress
 VM-->>Binder: One-time key-created callback
 Binder->>View: showCreatedKey(id, rawKey)
 View-->>User: One-time secret dialog
 User->>View: Close dialog
 View->>View: Clear secret and identifier fields
else Preparation or saving fails
 UC->>Presenter: prepareFailView(message)
 Presenter->>VM: Publish failure on JavaFX thread
 VM-->>Binder: State listener
 Binder->>View: Show error; finish progress
end
```
