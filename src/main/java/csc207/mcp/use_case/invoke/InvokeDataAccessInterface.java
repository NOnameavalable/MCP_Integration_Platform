package csc207.mcp.use_case.invoke;

import csc207.mcp.entity.ApiKey;
import csc207.mcp.entity.McpServer;
import java.util.List;

/** Data the gateway needs to authenticate a call and check which tools the caller may use. */
public interface InvokeDataAccessInterface {
  /** Returns the API key whose stored hash is {@code keyHash}, or {@code null} if there is none. */
  ApiKey findApiKeyByHash(String keyHash);

  /** Returns the MCP servers in the MCP kit of user {@code userId}. */
  List<McpServer> getMcpkitByUserId(String userId);
}
