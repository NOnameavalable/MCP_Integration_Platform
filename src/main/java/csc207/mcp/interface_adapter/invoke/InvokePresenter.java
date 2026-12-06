package csc207.mcp.interface_adapter.invoke;

import csc207.mcp.use_case.invoke.InvokeOutputBoundary;
import csc207.mcp.use_case.invoke.ToolCallResult;
import csc207.mcp.use_case.mcp_data.McpData;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Formats {@code Invoke} domain outcomes and MCP protocol responses into HTTP status codes and
 * JSON-RPC 2.0 envelopes.
 *
 * <p>For a request that needs no tool data, the gateway prepares the protocol reply first and then
 * asks the interactor to check the API key; {@link #prepareUnauthorized} replaces that reply with
 * a 401 if the key is not valid.
 */
public class InvokePresenter implements InvokeOutputBoundary {
    public static final int RPC_PARSE_ERROR = -32700;
    public static final int RPC_INVALID_REQUEST = -32600;
    public static final int RPC_METHOD_NOT_FOUND = -32601;
    public static final int RPC_INVALID_PARAMS = -32602;
    public static final int RPC_INTERNAL_ERROR = -32603;

    static final String DOWNSTREAM_UNAVAILABLE_MESSAGE = "Downstream MCP server unavailable";
    static final String DOWNSTREAM_TIMEOUT_MESSAGE = "Downstream MCP server timed out";

    private Object requestId;
    private InvokeResponse response;

    void setRequestId(Object requestId) {
        this.requestId = requestId;
    }

    /**
     * Keeps the reply the gateway prepared for a request that needs no tool data, such as
     * {@code initialize} or {@code ping}.
     */
    @Override
    public void prepareAuthorized() {
        // The protocol reply is already in place; a valid key leaves it unchanged.
    }

    @Override
    public void prepareUnauthorized(String message) {
        this.response = new InvokeResponse("401", message);
    }

    @Override
    public void prepareToolList(List<McpData.ToolData> tools) {
        JSONArray toolsArray = new JSONArray();
        for (McpData.ToolData tool : tools) {
            JSONObject toolJson = new JSONObject();
            toolJson.put("name", tool.name());
            toolJson.put("description", tool.description());
            toolJson.put("inputSchema", new JSONObject(tool.inputSchema()));
            toolsArray.put(toolJson);
        }

        JSONObject result = new JSONObject();
        result.put("tools", toolsArray);
        this.response = new InvokeResponse("200", jsonRpcResult(result));
    }

    @Override
    public void prepareToolCallResult(ToolCallResult result) {
        this.response =
                new InvokeResponse("200", jsonRpcResult(new JSONObject(result.resultJson())));
    }

    @Override
    public void prepareToolNotFound(String toolName) {
        prepareRpcError(requestId, RPC_INVALID_PARAMS, "Unknown tool: " + toolName);
    }

    @Override
    public void prepareDownstreamUnavailable() {
        prepareRpcError(requestId, RPC_INTERNAL_ERROR, DOWNSTREAM_UNAVAILABLE_MESSAGE);
    }

    @Override
    public void prepareDownstreamTimeout() {
        prepareRpcError(requestId, RPC_INTERNAL_ERROR, DOWNSTREAM_TIMEOUT_MESSAGE);
    }

    @Override
    public void prepareInternalError() {
        prepareRpcError(requestId, RPC_INTERNAL_ERROR, "Internal error");
    }

    void prepareInitialize() {
        JSONObject serverInfo = new JSONObject();
        serverInfo.put("name", "mcp-integration-platform");
        serverInfo.put("version", "1.0.0");

        JSONObject capabilities = new JSONObject();
        capabilities.put("tools", new JSONObject());

        JSONObject result = new JSONObject();
        result.put("protocolVersion", "2024-11-05");
        result.put("capabilities", capabilities);
        result.put("serverInfo", serverInfo);

        this.response = new InvokeResponse("200", jsonRpcResult(result));
    }

    void preparePing() {
        this.response = new InvokeResponse("200", jsonRpcResult(new JSONObject()));
    }

    void prepareNoContent() {
        this.response = new InvokeResponse("202", null);
    }

    void prepareParseError() {
        prepareRpcError(null, RPC_PARSE_ERROR, "Parse error");
    }

    void prepareInvalidRequest(Object id) {
        prepareRpcError(id, RPC_INVALID_REQUEST, "Invalid Request");
    }

    void prepareMethodNotFound(String method) {
        prepareRpcError(requestId, RPC_METHOD_NOT_FOUND, "Method not found: " + method);
    }

    void prepareInvalidParams(String message) {
        prepareRpcError(requestId, RPC_INVALID_PARAMS, message);
    }

    private void prepareRpcError(Object id, int code, String message) {
        JSONObject error = new JSONObject();
        error.put("code", code);
        error.put("message", message);

        JSONObject envelope = new JSONObject();
        envelope.put("jsonrpc", "2.0");
        envelope.put("id", id == null ? JSONObject.NULL : id);
        envelope.put("error", error);

        this.response = new InvokeResponse("200", envelope.toString());
    }

    private String jsonRpcResult(JSONObject result) {
        JSONObject envelope = new JSONObject();
        envelope.put("jsonrpc", "2.0");
        envelope.put("id", requestId == null ? JSONObject.NULL : requestId);
        envelope.put("result", result);
        return envelope.toString();
    }

    /** Returns the formatted gateway response produced for the current request. */
    public InvokeResponse getResponse() {
        return this.response;
    }
}
