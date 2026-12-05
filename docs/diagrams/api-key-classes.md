# API key and Account dependencies

![API key and Account dependencies](api-key-classes.png)

[Full-size SVG](api-key-classes.svg) · [Mermaid source](api-key-classes.mmd)

```mermaid
classDiagram
class CreateApiKeyInputBoundary {
 <<interface>>
}
class CreateApiKeyOutputBoundary {
 <<interface>>
}
class CreateApiKeyDataAccessInterface {
 <<interface>>
 +save(ApiKey key)
}
class ApiKeyCredentials {
 <<interface>>
 +generateSecret() String
 +hashSecret(String secret) String
}
class RevokeApiKeyInputBoundary {
 <<interface>>
}
class RevokeApiKeyOutputBoundary {
 <<interface>>
}
class RevokeApiKeyDataAccessInterface {
 <<interface>>
 +findById(String keyId) Optional~ApiKey~
 +revoke(String keyId, String ownerUserId)
}
CreateApiKeyController --> CreateApiKeyInputBoundary
CreateApiKeyInteractor ..|> CreateApiKeyInputBoundary
CreateApiKeyInteractor --> CreateApiKeyOutputBoundary
CreateApiKeyInteractor --> CreateApiKeyDataAccessInterface
CreateApiKeyInteractor --> ApiKeyCredentials
CreateApiKeyInteractor ..> ApiKey
SecureApiKeyCredentials ..|> ApiKeyCredentials
CreateApiKeyPresenter ..|> CreateApiKeyOutputBoundary
CreateApiKeyPresenter --> CreateApiKeyViewModel
RevokeApiKeyController --> RevokeApiKeyInputBoundary
RevokeApiKeyInteractor ..|> RevokeApiKeyInputBoundary
RevokeApiKeyInteractor --> RevokeApiKeyOutputBoundary
RevokeApiKeyInteractor --> RevokeApiKeyDataAccessInterface
RevokeApiKeyInteractor ..> ApiKey
RevokeApiKeyPresenter ..|> RevokeApiKeyOutputBoundary
RevokeApiKeyPresenter --> RevokeApiKeyViewModel
HttpApiKeyDataAccessObject ..|> CreateApiKeyDataAccessInterface
HttpApiKeyDataAccessObject ..|> RevokeApiKeyDataAccessInterface
SqliteApiKeyDataAccessObject ..|> CreateApiKeyDataAccessInterface
SqliteApiKeyDataAccessObject ..|> RevokeApiKeyDataAccessInterface
AccountPageBinder --> AccountContent
AccountPageBinder --> Session
AccountPageBinder --> CreateApiKeyController
AccountPageBinder --> RevokeApiKeyController
AccountPageBinder --> CreateApiKeyViewModel
AccountPageBinder --> RevokeApiKeyViewModel
```
