# Domain entities

```mermaid
classDiagram
class ApiKey {
 -String keyId
 -String ownerUserId
 -String keyHash
 -String displayPrefix
 -Instant createdAt
 -Instant lastUsedAt
 -Instant revokedAt
 +ApiKey(String keyId, String ownerUserId, String keyHash, String displayPrefix, Instant createdAt)
 +ApiKey(String keyId, String ownerUserId, String keyHash, String displayPrefix, Instant createdAt, Instant lastUsedAt, Instant revokedAt)
 +getKeyId() String
 +getOwnerUserId() String
 +getKeyHash() String
 +getDisplayPrefix() String
 +getCreatedAt() Instant
 +getLastUsedAt() Instant
 +getRevokedAt() Instant
 +isActive() boolean
 +belongsTo(String userId) boolean
 +revoke(Instant at) void
 +markUsed(Instant at) void
 -checkNotBeforeCreation(Instant at, String fieldName) void
 -requireNonBlank(String value, String fieldName) String
 -requireTime(Instant at, String fieldName) Instant
}
class Mcp {
 -String name
 -String description
 -String mcpId
 -String url
 -List~Tool~ tools
 +Mcp(String name, String description, String mcpId, String url, List~Tool~ tools)
 +getMcpName() String
 +getDescription() String
 +getMcpId() String
 +getUrl() String
 +getTools() List~Tool~
}
class McpServer {
 +McpServer(String name, String description, String url)
 +McpServer(String name, String description, String mcpId, String url)
 +addTool(Tool tool) void
 +removeTool(String toolName) boolean
 +equals(Object obj) boolean
 +hashCode() int
}
class Mcpkit {
 -String userId
 -List~McpServer~ mcpServers
 +Mcpkit(String userId)
 +addTool(McpServer mcpServer) boolean
 +removeTool(McpServer mcpServer) boolean
 +mcpkitGetter() List~McpServer~
 +userIdGetter() String
 +contains(McpServer mcpServer) boolean
}
class Tool {
 +String DEFAULT_INPUT_SCHEMA
 -String name
 -String description
 -String inputSchema
 +Tool(String name, String description, String inputSchema)
 +getName() String
 +getDescription() String
 +getInputSchema() String
 +equals(Object obj) boolean
 +hashCode() int
}
class User {
 -String userId
 -String username
 -String email
 -String passwordHash
 -Mcpkit mcpkit
 +User(String userId, String username, String email, String passwordHash)
 +User(String userId, String username, String email, String passwordHash, Mcpkit mcpkit)
 +getUserId() String
 +getUsername() String
 +getEmail() String
 +getPasswordHash() String
 +getMcpkit() Mcpkit
 -requireNonBlank(String value, String fieldName) String
}
User "1" --> "1" Mcpkit : owns
ApiKey "0..*" ..> "1" User : ownerUserId identifies
Mcpkit "0..*" o-- "0..*" McpServer : selects
McpServer --|> Mcp
Mcp "1" o-- "0..*" Tool : provides
```

[Back to README](../../README.md#design-diagrams)
