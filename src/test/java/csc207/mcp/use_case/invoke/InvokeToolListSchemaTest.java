package csc207.mcp.use_case.invoke;

import csc207.mcp.entity.ApiKey;
import csc207.mcp.entity.McpServer;
import csc207.mcp.entity.Tool;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Base64;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import org.json.JSONArray;
import org.json.JSONObject;

/** Standalone check that tools/list responses include each tool's inputSchema as a JSON object. */
public final class InvokeToolListSchemaTest {
    private static int checks;

    public static void main(String[] args) throws Exception {
        String rawKey = "mcp_test_secret_key";
        byte[] digest = MessageDigest.getInstance("SHA-256")
                .digest(rawKey.getBytes(StandardCharsets.UTF_8));
        String keyHash = "sha256$" + Base64.getUrlEncoder().withoutPadding().encodeToString(digest);
        ApiKey apiKey = new ApiKey("k1", "u1", keyHash, "mcp_test", Instant.parse("2026-01-01T00:00:00Z"));

        String weatherSchema = "{\"type\":\"object\",\"properties\":"
                + "{\"city\":{\"type\":\"string\"},\"days\":{\"type\":\"integer\"}},"
                + "\"required\":[\"city\"]}";
        McpServer server = new McpServer("Weather", "Weather MCP", "m1", "https://weather.example.com/mcp");
        server.addTool(new Tool("get_forecast", "Get forecast", weatherSchema));

        InvokeDataAccessInterface fakeDao = new InvokeDataAccessInterface() {
            @Override
            public ApiKey findApiKeyByHash(String hash) {
                return keyHash.equals(hash) ? apiKey : null;
            }

            @Override
            public List<McpServer> getMcpkitByUserId(String userId) {
                return "u1".equals(userId) ? List.of(server) : List.of();
            }
        };

        McpToolExecutor unusedExecutor = (targetServer, toolName, arguments) -> {
            throw new AssertionError("tools/list must not invoke toolExecutor");
        };

        AtomicReference<String> status = new AtomicReference<>();
        AtomicReference<String> body = new AtomicReference<>();
        InvokeOutputBoundary presenter = new InvokeOutputBoundary() {
            @Override
            public void prepareSuccessView(String statusCode, String response) {
                status.set(statusCode);
                body.set(response);
            }

            @Override
            public void prepareFailView(String statusCode, String errorMessage) {
                throw new AssertionError("Unexpected failure: " + statusCode + " " + errorMessage);
            }

            @Override
            public void prepareRpcError(Object id, int code, String message) {
                throw new AssertionError("Unexpected RPC error: " + code + " " + message);
            }

            @Override
            public void prepareNoContent() {
                throw new AssertionError("Unexpected 202 no-content response");
            }
        };

        InvokeInteractor interactor = new InvokeInteractor(fakeDao, unusedExecutor);
        interactor.execute(new InvokeInputData(rawKey, "{\"jsonrpc\":\"2.0\",\"id\":7,\"method\":\"tools/list\"}"),
                presenter);

        check("200".equals(status.get()), "tools/list succeeds with 200");
        JSONObject response = new JSONObject(body.get());
        check(response.getInt("id") == 7, "tools/list echoes request id");

        JSONArray tools = response.getJSONObject("result").getJSONArray("tools");
        check(tools.length() == 1, "tools/list returns one tool");
        JSONObject toolJson = tools.getJSONObject(0);
        check("get_forecast".equals(toolJson.getString("name")), "tool name matches");
        check("Get forecast".equals(toolJson.getString("description")), "tool description matches");

        Object rawInputSchema = toolJson.get("inputSchema");
        check(rawInputSchema instanceof JSONObject, "inputSchema is serialized as a JSON object, not a string");
        JSONObject inputSchema = (JSONObject) rawInputSchema;
        check(inputSchema.similar(new JSONObject(weatherSchema)), "inputSchema matches tool definition");

        System.out.println("Invoke tools/list schema checks passed: " + checks);
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
        checks++;
    }
}
