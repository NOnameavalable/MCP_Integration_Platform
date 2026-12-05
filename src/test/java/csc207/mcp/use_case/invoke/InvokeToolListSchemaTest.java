package csc207.mcp.use_case.invoke;

import csc207.mcp.entity.ApiKey;
import csc207.mcp.entity.McpServer;
import csc207.mcp.entity.Tool;
import csc207.mcp.interface_adapter.invoke.GatewayHandler;
import csc207.mcp.interface_adapter.invoke.InvokeResponse;
import csc207.mcp.use_case.mcp_data.McpData;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Base64;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Checks that {@link InvokeInteractor#listTools} exposes {@link McpData.ToolData} DTOs and that
 * {@link GatewayHandler} serializes each tool's {@code inputSchema} as a JSON object.
 */
public final class InvokeToolListSchemaTest {
    private static int checks;

    private InvokeToolListSchemaTest() {}

    public static void main(String[] args) throws Exception {
        String rawKey = "mcp_test_secret_key";
        byte[] digest =
                MessageDigest.getInstance("SHA-256").digest(rawKey.getBytes(StandardCharsets.UTF_8));
        String keyHash = "sha256$" + Base64.getUrlEncoder().withoutPadding().encodeToString(digest);
        ApiKey apiKey =
                new ApiKey("k1", "u1", keyHash, "mcp_test", Instant.parse("2026-01-01T00:00:00Z"));

        String weatherSchema =
                "{\"type\":\"object\",\"properties\":"
                        + "{\"city\":{\"type\":\"string\"},\"days\":{\"type\":\"integer\"}},"
                        + "\"required\":[\"city\"]}";
        McpServer server =
                new McpServer("Weather", "Weather MCP", "m1", "https://weather.example.com/mcp");
        server.addTool(new Tool("get_forecast", "Get forecast", weatherSchema));

        InvokeDataAccessInterface fakeDao =
                new InvokeDataAccessInterface() {
                    @Override
                    public ApiKey findApiKeyByHash(String hash) {
                        return keyHash.equals(hash) ? apiKey : null;
                    }

                    @Override
                    public List<McpServer> getMcpkitByUserId(String userId) {
                        return "u1".equals(userId) ? List.of(server) : List.of();
                    }
                };

        McpToolExecutor unusedExecutor =
                (targetServer, toolName, arguments) -> {
                    throw new AssertionError("tools/list must not invoke toolExecutor");
                };

        InvokeInteractor interactor = new InvokeInteractor(fakeDao, unusedExecutor);

        // 1. Direct Interactor check (protocol-free ToolData DTOs)
        AtomicReference<List<McpData.ToolData>> capturedTools = new AtomicReference<>();
        interactor.listTools(
                new AuthenticatedCaller("u1", "mcp_test"),
                new InvokeOutputBoundary() {
                    @Override
                    public void prepareAuthorized(AuthenticatedCaller caller) {
                        throw new AssertionError("Unexpected prepareAuthorized");
                    }

                    @Override
                    public void prepareUnauthorized(String message) {
                        throw new AssertionError("Unexpected unauthorized: " + message);
                    }

                    @Override
                    public void prepareToolList(List<McpData.ToolData> tools) {
                        capturedTools.set(tools);
                    }

                    @Override
                    public void prepareToolCallResult(ToolCallResult result) {
                        throw new AssertionError("Unexpected tool call result");
                    }

                    @Override
                    public void prepareToolNotFound(String toolName) {
                        throw new AssertionError("Unexpected tool not found: " + toolName);
                    }

                    @Override
                    public void prepareDownstreamUnavailable() {
                        throw new AssertionError("Unexpected downstream unavailable");
                    }

                    @Override
                    public void prepareDownstreamTimeout() {
                        throw new AssertionError("Unexpected downstream timeout");
                    }

                    @Override
                    public void prepareInternalError() {
                        throw new AssertionError("Unexpected internal error");
                    }
                });

        check(
                capturedTools.get() != null && capturedTools.get().size() == 1,
                "interactor publishes one ToolData DTO");
        check(
                weatherSchema.equals(capturedTools.get().get(0).inputSchema()),
                "ToolData carries raw inputSchema");

        // 2. GatewayHandler + InvokePresenter JSON-RPC formatting check
        GatewayHandler gatewayHandler = new GatewayHandler(interactor);
        InvokeResponse gatewayResp =
                gatewayHandler.handleRequest(
                        rawKey, "{\"jsonrpc\":\"2.0\",\"id\":7,\"method\":\"tools/list\"}");

        check("200".equals(gatewayResp.getStatusCode()), "tools/list succeeds with 200");
        JSONObject response = new JSONObject(gatewayResp.getResponse());
        check(response.getInt("id") == 7, "tools/list echoes request id");

        JSONArray tools = response.getJSONObject("result").getJSONArray("tools");
        check(tools.length() == 1, "tools/list returns one tool");
        JSONObject toolJson = tools.getJSONObject(0);
        check("get_forecast".equals(toolJson.getString("name")), "tool name matches");
        check("Get forecast".equals(toolJson.getString("description")), "tool description matches");

        Object rawInputSchema = toolJson.get("inputSchema");
        check(
                rawInputSchema instanceof JSONObject,
                "inputSchema is serialized as a JSON object, not a string");
        JSONObject inputSchema = (JSONObject) rawInputSchema;
        check(
                inputSchema.similar(new JSONObject(weatherSchema)),
                "inputSchema matches tool definition");

        System.out.println("Invoke tools/list schema checks passed: " + checks);
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
        checks++;
    }
}
