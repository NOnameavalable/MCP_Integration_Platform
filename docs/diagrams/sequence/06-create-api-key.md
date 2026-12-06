# Use Case 6: Create API Key — Sequence Diagram

[Back to README](../../../README.md#use-cases) · [Class diagram](../uml/06-create-api-key.md)

```mermaid
sequenceDiagram
actor User
participant View as ApiKeyCard
participant Binder as ApiKeyBinder
participant Session
participant Controller as CreateApiKeyController
participant UC as CreateApiKeyInteractor
participant Cred as ApiKeyCredentials
participant DAO as HttpApiKeyDataAccessObject
participant Server as ApiKeyDbHttpHandler / SQLite DAO
participant Presenter as CreateApiKeyPresenter
participant VM as CreateApiKeyViewModel
User->>View: Select Create API key in Gateway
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
 Presenter->>VM: showSuccess(id, prefix, createdAt, rawKey) on JavaFX thread
 VM-->>Binder: Safe metadata state listener
 Binder->>View: Show ID, prefix, time, finish progress
 VM-->>Binder: One-time key-created callback
 Binder->>View: showCreatedKey(id, rawKey)
 View-->>User: One-time dialog with API key, Key ID, and Claude Code command
 User->>View: Close dialog
 View->>View: Clear secret, identifier, and setup command fields
else Preparation or saving fails
 UC->>Presenter: prepareFailView(failure)
 Presenter->>VM: Publish failure on JavaFX thread
 VM-->>Binder: State listener
 Binder->>View: Finish progress
 Presenter-->>User: Error toast
end
```
