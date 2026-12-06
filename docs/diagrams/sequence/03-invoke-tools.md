# Use Case 3: Invoke Tools — Sequence Diagram

[Back to README](../../../README.md#use-cases) · [Class diagram](../uml/03-invoke-tools.md)

```mermaid
sequenceDiagram
actor Agent as AI agent
participant Server as McpGatewayServer
participant Handler as GatewayHandler
participant Presenter as InvokePresenter
participant UC as InvokeInteractor
participant DAO as SqliteInvokeDataAccessObject
participant Exec as McpSdkToolExecutor
participant MCP as Downstream MCP server
participant Records as SqliteCallRecordDataAccessObject
Agent->>Server: POST /mcp with Bearer API key and JSON-RPC body
alt Missing key, wrong method, or not JSON
 Server-->>Agent: 401 / 405 / 415
else Request accepted
 Server->>Handler: handleRequest(apiKey, body)
 Handler->>Presenter: Create presenter for this request
 Handler->>Handler: Parse and validate JSON-RPC request
 alt tools/list
  Handler->>UC: listTools(apiKey)
  UC->>DAO: findApiKeyByHash(hash(apiKey))
  DAO-->>UC: ApiKey or null
  alt Key unknown or revoked
   UC->>Presenter: prepareUnauthorized(message)
  else Key active
   UC->>DAO: getMcpkitByUserId(ownerUserId)
   DAO-->>UC: Servers in the MCP kit
   UC->>Presenter: prepareToolList(tools)
  end
 else tools/call with valid params
  Handler->>UC: callTool(InvokeInputData with apiKey, tool name, arguments)
  UC->>DAO: findApiKeyByHash(hash(apiKey))
  DAO-->>UC: ApiKey or null
  alt Key unknown or revoked
   UC->>Presenter: prepareUnauthorized(message)
  else Key active
   UC->>DAO: getMcpkitByUserId(ownerUserId)
   DAO-->>UC: Servers in the MCP kit
   alt Tool not in the MCP kit
    UC->>Presenter: prepareToolNotFound(toolName)
   else Tool found
    UC->>Exec: execute(server, toolName, arguments)
    Exec->>MCP: tools/call
    alt Result returned
     MCP-->>Exec: Tool result
     Exec-->>UC: ToolCallResult
     UC->>Presenter: prepareToolCallResult(result)
    else Unavailable or timed out
     Exec-->>UC: ToolExecutionException(ToolFailure)
     UC->>Presenter: prepareDownstreamUnavailable() or prepareDownstreamTimeout()
    end
    UC->>Records: saveCallRecord(CallRecord)
   end
  end
 else initialize, ping, notification, or invalid request
  Handler->>Presenter: prepareInitialize(), preparePing(), or JSON-RPC error
  Handler->>UC: authorize(apiKey)
  UC->>DAO: findApiKeyByHash(hash(apiKey))
  DAO-->>UC: ApiKey or null
  alt Key unknown or revoked
   UC->>Presenter: prepareUnauthorized(message) replaces the reply with 401
  else Key active
   UC->>Presenter: prepareAuthorized() keeps the protocol reply
  end
 end
 Handler->>Presenter: getResponse()
 Handler-->>Server: InvokeResponse
 Server-->>Agent: 401, or JSON-RPC result or error
end
```
