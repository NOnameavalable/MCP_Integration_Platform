package csc207.mcp.use_case.invoke;

import csc207.mcp.entity.ApiKey;
import csc207.mcp.entity.McpServer;
import csc207.mcp.entity.Tool;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import org.json.JSONTokener;

/** Authenticates gateway API keys and dispatches MCP JSON-RPC 2.0 requests and notifications. */
public class InvokeInteractor implements InvokeInputBoundary {
    public static final int RPC_PARSE_ERROR = -32700;
    public static final int RPC_INVALID_REQUEST = -32600;
    public static final int RPC_METHOD_NOT_FOUND = -32601;
    public static final int RPC_INVALID_PARAMS = -32602;
    public static final int RPC_INTERNAL_ERROR = -32603;

    static final String DOWNSTREAM_UNAVAILABLE_MESSAGE = "Downstream MCP server unavailable";
    static final String DOWNSTREAM_TIMEOUT_MESSAGE = "Downstream MCP server timed out";

    private static final System.Logger LOGGER =
            System.getLogger(InvokeInteractor.class.getName());

    private final InvokeDataAccessInterface dataAccess;
    private final McpToolExecutor toolExecutor;

    /** Creates an interactor with the given data access and downstream tool executor. */
    public InvokeInteractor(InvokeDataAccessInterface dataAccess, McpToolExecutor toolExecutor) {
        this.dataAccess = dataAccess;
        this.toolExecutor = toolExecutor;
    }

    @Override
    public void execute(InvokeInputData inputData, InvokeOutputBoundary presenter) {
        String key = inputData.getKey();
        String request = inputData.getRequest();
        if (key == null || key.isBlank()) {
            presenter.prepareFailView("401", "Invalid API Key");
            return;
        }
        String keyHash = hashApiKey(key);
        ApiKey apikey = dataAccess.findApiKeyByHash(keyHash);

        if (apikey == null || !apikey.isActive()) {
            presenter.prepareFailView("401", "Invalid API Key");
            return;
        }

        final JSONObject root;
        try {
            if (request == null || request.isBlank()) {
                presenter.prepareRpcError(null, RPC_PARSE_ERROR, "Parse error");
                return;
            }
            JSONTokener tokener = new JSONTokener(request);
            Object parsed = tokener.nextValue();
            if (tokener.more() && tokener.nextClean() != 0) {
                presenter.prepareRpcError(null, RPC_PARSE_ERROR, "Parse error");
                return;
            }
            if (!(parsed instanceof JSONObject obj)) {
                presenter.prepareRpcError(null, RPC_INVALID_REQUEST, "Invalid Request");
                return;
            }
            root = obj;
        } catch (JSONException e) {
            presenter.prepareRpcError(null, RPC_PARSE_ERROR, "Parse error");
            return;
        }

        boolean hasId = root.has("id");
        Object id = hasId ? root.opt("id") : null;
        Object rawMethod = root.opt("method");
        if (!(rawMethod instanceof String method) || method.isBlank()) {
            presenter.prepareRpcError(id, RPC_INVALID_REQUEST, "Invalid Request");
            return;
        }

        if (!hasId) {
            presenter.prepareNoContent();
            return;
        }

        if ("initialize".equals(method)) {
            JSONObject initializeResponse = initializeRequest(id);
            presenter.prepareSuccessView("200", initializeResponse.toString());
            return;
        }

        if ("ping".equals(method)) {
            JSONObject pingResponse = pingRequest(id);
            presenter.prepareSuccessView("200", pingResponse.toString());
            return;
        }

        String userId = apikey.getOwnerUserId();

        if ("tools/list".equals(method)) {
            JSONObject toolList = toolListRequest(userId, id);
            presenter.prepareSuccessView("200", toolList.toString());
            return;
        }

        if ("tools/call".equals(method)) {
            handleToolsCall(userId, root, id, presenter);
            return;
        }

        presenter.prepareRpcError(id, RPC_METHOD_NOT_FOUND, "Method not found: " + method);
    }

    private void handleToolsCall(
            String userId, JSONObject root, Object id, InvokeOutputBoundary presenter) {
        Object rawParams = root.opt("params");
        if (!(rawParams instanceof JSONObject params)) {
            presenter.prepareRpcError(id, RPC_INVALID_REQUEST, "Invalid Request");
            return;
        }
        Object rawName = params.opt("name");
        if (!(rawName instanceof String toolName) || toolName.isBlank()) {
            presenter.prepareRpcError(id, RPC_INVALID_REQUEST, "Invalid Request");
            return;
        }

        Map<String, Object> arguments = Map.of();
        if (params.has("arguments") && !params.isNull("arguments")) {
            Object rawArgs = params.opt("arguments");
            if (!(rawArgs instanceof JSONObject argsJson)) {
                presenter.prepareRpcError(
                        id, RPC_INVALID_PARAMS, "Invalid params: arguments must be an object");
                return;
            }
            arguments = argsJson.toMap();
        }

        McpServer server = findServerForTool(userId, toolName);
        if (server == null) {
            presenter.prepareRpcError(id, RPC_INVALID_PARAMS, "Unknown tool: " + toolName);
            return;
        }

        try {
            JSONObject toolCall = toolsCallRequest(server, toolName, arguments, id);
            presenter.prepareSuccessView("200", toolCall.toString());
        } catch (ToolExecutionException e) {
            String clientMessage =
                    "504".equals(e.getStatusCode())
                            ? DOWNSTREAM_TIMEOUT_MESSAGE
                            : DOWNSTREAM_UNAVAILABLE_MESSAGE;
            LOGGER.log(
                    System.Logger.Level.WARNING,
                    "Tool execution failed (statusCode="
                            + e.getStatusCode()
                            + ", tool="
                            + toolName
                            + ")",
                    e);
            presenter.prepareRpcError(id, RPC_INTERNAL_ERROR, clientMessage);
        } catch (Exception e) {
            LOGGER.log(
                    System.Logger.Level.ERROR,
                    "Unexpected error during tools/call for tool=" + toolName,
                    e);
            presenter.prepareRpcError(id, RPC_INTERNAL_ERROR, "Internal error");
        }
    }

    private String hashApiKey(String key) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(key.getBytes(StandardCharsets.UTF_8));
            return "sha256$" + Base64.getUrlEncoder().withoutPadding().encodeToString(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 not available", e);
        }
    }

    /**
     * Finds the {@link McpServer} in the user's mcpkit that provides {@code toolName}.
     *
     * <p>If multiple servers in the same user's mcpkit expose a tool with the same name, the
     * first matching server is returned. Disambiguating colliding tool names (for example with a
     * {@code server__tool} prefix) would also alter {@code tools/list} output and is deferred to
     * a separate PR.
     */
    private McpServer findServerForTool(String userId, String toolName) {
        List<McpServer> mcpServers = dataAccess.getMcpkitByUserId(userId);
        if (mcpServers == null) {
            return null;
        }
        for (McpServer mcpServer : mcpServers) {
            for (Tool tool : mcpServer.getTools()) {
                if (toolName.equals(tool.getName())) {
                    return mcpServer;
                }
            }
        }
        return null;
    }

    private JSONObject toolsCallRequest(
            McpServer server, String toolName, Map<String, Object> arguments, Object id) {
        ToolCallResult toolCallResult = toolExecutor.execute(server, toolName, arguments);

        JSONObject response = new JSONObject();
        response.put("jsonrpc", "2.0");
        response.put("id", id);
        response.put("result", new JSONObject(toolCallResult.resultJson()));
        return response;
    }

    private JSONObject toolListRequest(String userId, Object id) {
        List<McpServer> mcpServers = dataAccess.getMcpkitByUserId(userId);
        JSONArray toolsArray = new JSONArray();

        if (mcpServers != null) {
            for (McpServer mcpServer : mcpServers) {
                for (Tool tool : mcpServer.getTools()) {
                    JSONObject toolJson = new JSONObject();
                    toolJson.put("name", tool.getName());
                    toolJson.put("description", tool.getDescription());
                    toolJson.put("inputSchema", new JSONObject(tool.getInputSchema()));
                    toolsArray.put(toolJson);
                }
            }
        }

        JSONObject result = new JSONObject();
        result.put("tools", toolsArray);

        JSONObject response = new JSONObject();
        response.put("jsonrpc", "2.0");
        response.put("id", id);
        response.put("result", result);
        return response;
    }

    private JSONObject pingRequest(Object id) {
        JSONObject response = new JSONObject();
        response.put("jsonrpc", "2.0");
        response.put("id", id);
        response.put("result", new JSONObject());
        return response;
    }

    private JSONObject initializeRequest(Object id) {
        JSONObject serverInfo = new JSONObject();
        serverInfo.put("name", "mcp-integration-platform");
        serverInfo.put("version", "1.0.0");

        JSONObject capabilities = new JSONObject();
        capabilities.put("tools", new JSONObject());

        JSONObject result = new JSONObject();
        result.put("protocolVersion", "2024-11-05");
        result.put("capabilities", capabilities);
        result.put("serverInfo", serverInfo);

        JSONObject response = new JSONObject();
        response.put("jsonrpc", "2.0");
        response.put("id", id);
        response.put("result", result);
        return response;
    }
}
