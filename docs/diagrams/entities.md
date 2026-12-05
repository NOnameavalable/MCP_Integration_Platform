# Domain entities

![Domain entities](entities.png)

[Full-size SVG](entities.svg) · [Mermaid source](entities.mmd)

```mermaid
classDiagram
class User {
 -String userId
 -String username
 -String email
 -String passwordHash
 -Mcpkit mcpkit
 +getUserId() String
 +getUsername() String
 +getEmail() String
 +getMcpkit() Mcpkit
}
class ApiKey {
 -String keyId
 -String ownerUserId
 -String keyHash
 -String displayPrefix
 -Instant createdAt
 -Instant lastUsedAt
 -Instant revokedAt
 +isActive() boolean
 +belongsTo(String userId) boolean
 +revoke(Instant at)
 +markUsed(Instant at)
}
class Mcpkit {
 -String userId
 -List~McpServer~ mcpServers
 +addTool(McpServer server) boolean
 +removeTool(McpServer server) boolean
 +contains(McpServer server) boolean
 +mcpkitGetter() List~McpServer~
}
class Mcp {
 -String name
 -String description
 -String mcpId
 -String url
 -List~Tool~ tools
 +getMcpName() String
 +getUrl() String
 +getTools() List~Tool~
}
class McpServer {
 +addTool(Tool tool)
 +removeTool(String toolName) boolean
}
class Tool {
 -String name
 -String description
 -String inputSchema
 +getName() String
 +getDescription() String
 +getInputSchema() String
}
User "1" --> "1" Mcpkit : owns
ApiKey "0..*" ..> "1" User : ownerUserId identifies
Mcpkit "0..*" o-- "0..*" McpServer : selects
McpServer --|> Mcp
Mcp "1" o-- "0..*" Tool : provides
```
