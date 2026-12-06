# Use Case 7: Revoke API Key — Sequence Diagram

[Back to README](../../../README.md#use-cases) · [Class diagram](../uml/07-revoke-api-key.md)

```mermaid
sequenceDiagram
actor User
participant View as ApiKeyCard
participant Binder as ApiKeyBinder
participant Session
participant Controller as RevokeApiKeyController
participant UC as RevokeApiKeyInteractor
participant DAO as HttpApiKeyDataAccessObject
participant Server as ApiKeyDbHttpHandler / SQLite DAO
participant Presenter as RevokeApiKeyPresenter
participant VM as RevokeApiKeyViewModel
User->>View: Enter Key ID and select Revoke key in Gateway
View-->>User: Ask for confirmation
alt User cancels
 Note over User,View: No use-case request
else User confirms
 View->>Binder: Registered revoke callback(keyId)
 Binder->>Session: getUserId()
 Session-->>Binder: ownerUserId
 Binder->>View: Show revocation progress
 Binder->>Controller: execute(ownerUserId, keyId) on background worker
 Controller->>UC: execute(input)
 UC->>DAO: findById(keyId)
 DAO->>Server: Load key record
 Server-->>DAO: Record or no record
 DAO-->>UC: Optional ApiKey
 alt Missing key or wrong owner
  UC->>Presenter: prepareFailView(unavailable)
 else Already revoked
  UC->>Presenter: prepareSuccessView(alreadyRevoked=true)
 else Active owned key
  UC->>DAO: revoke(keyId, ownerUserId)
  DAO->>Server: Update revocation time with owner check
  alt Saved
   Server-->>DAO: Success
   DAO-->>UC: Return
   UC->>Presenter: prepareSuccessView(alreadyRevoked=false)
  else Save fails
   DAO-->>UC: Exception
   UC->>Presenter: prepareFailView(message)
  end
 end
 Presenter->>VM: Publish result on JavaFX thread
 VM-->>Binder: State listener
 Binder->>View: Finish progress
 Presenter-->>User: Revocation result toast
 opt Successful or already revoked
  Binder->>View: Clear Key ID input
 end
end
```
