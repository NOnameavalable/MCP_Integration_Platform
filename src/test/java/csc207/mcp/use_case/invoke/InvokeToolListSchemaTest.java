package csc207.mcp.use_case.invoke;

import static org.junit.jupiter.api.Assertions.assertTrue;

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
import java.util.function.Function;
import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Checks that {@link InvokeInteractor#listTools} exposes {@link McpData.ToolData} DTOs and that
 * {@link GatewayHandler} serializes each tool's {@code inputSchema} as a JSON object.
 */
class InvokeToolListSchemaTest {
    private static final String RAW_KEY = "mcp_test_secret_key";
    private static final String WEATHER_SCHEMA =
            "{\"type\":\"object\",\"properties\":"
                    + "{\"city\":{\"type\":\"string\"},\"days\":{\"type\":\"integer\"}},"
                    + "\"required\":[\"city\"]}";

    private Function<InvokeOutputBoundary, InvokeInputBoundary> interactors;

    @BeforeEach
    void setUp() throws Exception {
        byte[] digest =
                MessageDigest.getInstance("SHA-256").digest(RAW_KEY.getBytes(StandardCharsets.UTF_8));
        String keyHash = "sha256$" + Base64.getUrlEncoder().withoutPadding().encodeToString(digest);
        ApiKey apiKey =
                new ApiKey("k1", "u1", keyHash, "mcp_test", Instant.parse("2026-01-01T00:00:00Z"));

        McpServer server =
                new McpServer("Weather", "Weather MCP", "m1", "https://weather.example.com/mcp");
        server.addTool(new Tool("get_forecast", "Get forecast", WEATHER_SCHEMA));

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

        interactors = presenter -> new InvokeInteractor(fakeDao, unusedExecutor, presenter);
    }

    @Test
    void interactorPublishesToolDataWithRawSchema() {
        AtomicReference<List<McpData.ToolData>> capturedTools = new AtomicReference<>();
        InvokeOutputBoundary presenter =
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
                };
        interactors.apply(presenter).listTools(new AuthenticatedCaller("u1", "mcp_test"));

        assertTrue(
                capturedTools.get() != null && capturedTools.get().size() == 1,
                "interactor publishes one ToolData DTO");
        assertTrue(
                WEATHER_SCHEMA.equals(capturedTools.get().get(0).inputSchema()),
                "ToolData carries raw inputSchema");
    }

    @Test
    void gatewaySerializesInputSchemaAsJsonObject() {
        GatewayHandler gatewayHandler = new GatewayHandler(interactors);
        InvokeResponse gatewayResp =
                gatewayHandler.handleRequest(
                        RAW_KEY, "{\"jsonrpc\":\"2.0\",\"id\":7,\"method\":\"tools/list\"}");

        assertTrue("200".equals(gatewayResp.getStatusCode()), "tools/list succeeds with 200");
        JSONObject response = new JSONObject(gatewayResp.getResponse());
        assertTrue(response.getInt("id") == 7, "tools/list echoes request id");

        JSONArray tools = response.getJSONObject("result").getJSONArray("tools");
        assertTrue(tools.length() == 1, "tools/list returns one tool");
        JSONObject toolJson = tools.getJSONObject(0);
        assertTrue("get_forecast".equals(toolJson.getString("name")), "tool name matches");
        assertTrue("Get forecast".equals(toolJson.getString("description")), "tool description matches");

        Object rawInputSchema = toolJson.get("inputSchema");
        assertTrue(
                rawInputSchema instanceof JSONObject,
                "inputSchema is serialized as a JSON object, not a string");
        JSONObject inputSchema = (JSONObject) rawInputSchema;
        assertTrue(
                inputSchema.similar(new JSONObject(WEATHER_SCHEMA)),
                "inputSchema matches tool definition");
    }
}
