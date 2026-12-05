package csc207.mcp.frameworks_and_drivers.gateway;

import csc207.mcp.entity.CallRecord;
import csc207.mcp.frameworks_and_drivers.data_access_object.HttpCallRecordDataAccessObject;
import csc207.mcp.frameworks_and_drivers.data_access_object.HttpDbClient;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import csc207.mcp.app.InvokeFactory;
import csc207.mcp.entity.ApiKey;
import csc207.mcp.entity.User;
import csc207.mcp.frameworks_and_drivers.data_access_object.SqliteApiKeyDataAccessObject;
import csc207.mcp.frameworks_and_drivers.data_access_object.SqliteDatabaseManager;
import csc207.mcp.frameworks_and_drivers.data_access_object.SqliteMcpkitDataAccessObject;
import csc207.mcp.frameworks_and_drivers.data_access_object.SqliteUserDataAccessObject;
import csc207.mcp.interface_adapter.invoke.GatewayHandler;
import io.modelcontextprotocol.client.McpClient;
import io.modelcontextprotocol.client.McpSyncClient;
import io.modelcontextprotocol.client.transport.HttpClientStreamableHttpTransport;
import io.modelcontextprotocol.spec.McpError;
import io.modelcontextprotocol.spec.McpSchema;
import io.modelcontextprotocol.spec.ProtocolVersions;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.security.MessageDigest;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * End-to-end integration test verifying that a real MCP Java SDK {@link McpSyncClient} can connect
 * to {@link McpGatewayServer} (wired via {@link InvokeFactory} with SQLite and the real
 * {@code McpSdkToolExecutor}), complete the handshake, list tools with {@code inputSchema}, invoke
 * a downstream MCP server, and receive proper authentication and JSON-RPC errors.
 */
public final class McpGatewayEndToEndTest {
    private static int checks;

    private McpGatewayEndToEndTest() {}

    public static void main(String[] args) throws Exception {
        Path tempDir = Files.createTempDirectory("mcp-gateway-e2e-test");
        ExecutorService downstreamPool = Executors.newCachedThreadPool();
        HttpServer downstreamServer = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        downstreamServer.setExecutor(downstreamPool);

        List<String> downstreamObservedMethods = new CopyOnWriteArrayList<>();
        downstreamServer.createContext(
                "/downstream/mcp",
                exchange -> handleFakeDownstreamMcp(exchange, downstreamObservedMethods));
        downstreamServer.start();

        McpGatewayServer gatewayServer = null;
        try {
            int downstreamPort = downstreamServer.getAddress().getPort();
            String downstreamUrl = "http://127.0.0.1:" + downstreamPort + "/downstream/mcp";

            SqliteDatabaseManager db =
                    new SqliteDatabaseManager(tempDir.resolve("e2e.db").toString());
            db.initializeTables();

            String rawApiKey = "mcp_e2e_live_secret_key";
            seedDatabase(db, rawApiKey, downstreamUrl);

            GatewayHandler handler = InvokeFactory.create(db);
            gatewayServer =
                    new McpGatewayServer(handler, 0, 16, db, "e2e-internal-secret");
            gatewayServer.start();

            String gatewayBaseUrl = "http://127.0.0.1:" + gatewayServer.getPort();

            // 1. Happy path with real McpSyncClient: initialize, ping, listTools, callTool
            try (McpSyncClient client = newSdkClient(gatewayBaseUrl, rawApiKey)) {
                McpSchema.InitializeResult initResult = client.initialize();
                check(initResult != null, "McpSyncClient handshake succeeds (notifications 202 works)");
                check(
                        "mcp-integration-platform".equals(initResult.serverInfo().name()),
                        "gateway serverInfo.name matches");

                Object pingResult = client.ping();
                check(pingResult != null, "McpSyncClient ping succeeds");

                McpSchema.ListToolsResult listResult = client.listTools();
                check(listResult.tools().size() == 1, "listTools returns 1 tool from user mcpkit");
                McpSchema.Tool weatherTool = listResult.tools().get(0);
                check("get_weather".equals(weatherTool.name()), "listed tool name matches");
                Map<String, Object> schemaMap = weatherTool.inputSchema();
                check(
                        schemaMap != null
                                && "object".equals(schemaMap.get("type"))
                                && schemaMap.get("properties") instanceof Map<?, ?> props
                                && props.containsKey("city"),
                        "listed tool preserves JSON inputSchema properties");
                check(
                        downstreamObservedMethods.isEmpty(),
                        "initialize, ping, and listTools are served by gateway without hitting downstream");

                McpSchema.CallToolResult callResult =
                        client.callTool(
                                McpSchema.CallToolRequest.builder("get_weather")
                                        .arguments(Map.of("city", "Toronto"))
                                        .build());
                check(
                        Boolean.FALSE.equals(callResult.isError()),
                        "callTool returns non-error result from downstream");
                check(callResult.content().size() == 1, "callTool returns 1 content item");
                McpSchema.TextContent textItem =
                        (McpSchema.TextContent) callResult.content().get(0);
                check(
                        "Forecast for Toronto: 22C and sunny".equals(textItem.text()),
                        "callTool forwards arguments and returns downstream text verbatim");
                check(
                        downstreamObservedMethods.contains("initialize")
                                && downstreamObservedMethods.contains("notifications/initialized")
                                && downstreamObservedMethods.contains("tools/call"),
                        "gateway executor performed full MCP handshake + tools/call on downstream");

                // 2. Calling an unknown tool returns a JSON-RPC error (-32602), NOT an HTTP failure
                try {
                    client.callTool(
                            McpSchema.CallToolRequest.builder("nonexistent_tool")
                                    .arguments(Map.of())
                                    .build());
                    throw new AssertionError("Expected McpError when calling unknown tool");
                } catch (McpError rpcError) {
                    check(
                            rpcError.getJsonRpcError() != null
                                    && rpcError.getJsonRpcError().code() == -32602,
                            "unknown tool surfaces as JSON-RPC error code -32602 to McpSyncClient");
                    check(
                            rpcError.getJsonRpcError().message().contains("nonexistent_tool"),
                            "JSON-RPC error message names unknown tool");
                }
            }

            // 3. Also verify over raw HTTP that unknown tool is HTTP 200 with JSON-RPC error object
            HttpClient rawHttp = HttpClient.newHttpClient();
            HttpResponse<String> unknownToolHttp =
                    rawHttp.send(
                            HttpRequest.newBuilder(URI.create(gatewayBaseUrl + "/mcp"))
                                    .header("Authorization", "Bearer " + rawApiKey)
                                    .header("Content-Type", "application/json")
                                    .POST(
                                            HttpRequest.BodyPublishers.ofString(
                                                    "{\"jsonrpc\":\"2.0\",\"id\":99,"
                                                            + "\"method\":\"tools/call\","
                                                            + "\"params\":{\"name\":\"missing\"}}"))
                                    .build(),
                            HttpResponse.BodyHandlers.ofString());
            check(unknownToolHttp.statusCode() == 200, "unknown tool HTTP status is 200");
            JSONObject unknownToolJson = new JSONObject(unknownToolHttp.body());
            check(
                    unknownToolJson.getInt("id") == 99
                            && unknownToolJson.getJSONObject("error").getInt("code") == -32602,
                    "unknown tool raw payload is JSON-RPC error with echoed id");

            // 4. Bad API key is rejected by both McpSyncClient and raw HTTP (401)
            try (McpSyncClient badClient = newSdkClient(gatewayBaseUrl, "wrong-api-key")) {
                badClient.initialize();
                throw new AssertionError("Expected McpSyncClient with wrong key to fail initialize");
            } catch (Exception expected) {
                check(true, "McpSyncClient with invalid API key is rejected");
            }

            HttpResponse<String> badKeyHttp =
                    rawHttp.send(
                            HttpRequest.newBuilder(URI.create(gatewayBaseUrl + "/mcp"))
                                    .header("Authorization", "Bearer wrong-api-key")
                                    .header("Content-Type", "application/json")
                                    .POST(
                                            HttpRequest.BodyPublishers.ofString(
                                                    "{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"ping\"}"))
                                    .build(),
                            HttpResponse.BodyHandlers.ofString());
            check(badKeyHttp.statusCode() == 401, "wrong API key returns HTTP 401");

            // 5. The routed call was recorded, and the desktop client can read it back through
            //    the internal /db/call-history endpoint. Unknown tools are not recorded.
            HttpCallRecordDataAccessObject historyDao = new HttpCallRecordDataAccessObject(
                    new HttpDbClient(gatewayBaseUrl, "e2e-internal-secret"));
            List<CallRecord> history = historyDao.getRecentCallRecords("u-e2e", 50);
            check(history.size() == 1, "exactly one routed tools/call is recorded");
            CallRecord recorded = history.get(0);
            check("get_weather".equals(recorded.getToolName())
                            && "m-weather".equals(recorded.getMcpId())
                            && "Weather Server".equals(recorded.getMcpName())
                            && "mcp_e2e_".equals(recorded.getKeyPrefix()),
                    "call record names the tool, MCP server, and key prefix");
            check(recorded.getOutcome() == CallRecord.Outcome.SUCCESS,
                    "call record outcome is SUCCESS");
            check(historyDao.getRecentCallRecords("someone-else", 50).isEmpty(),
                    "call history is scoped to the requesting user");
            List<csc207.mcp.use_case.list_call_history.HourlyUsage> usage =
                    historyDao.getHourlyUsage("u-e2e", recorded.getStartedAt().minusSeconds(7200));
            check(usage.size() == 1 && usage.get(0).callCount() == 1
                            && usage.get(0).successCount() == 1,
                    "hourly usage endpoint returns the recorded call");

            HttpResponse<String> historyWithoutSecret =
                    rawHttp.send(
                            HttpRequest.newBuilder(
                                            URI.create(gatewayBaseUrl + "/db/call-history/recent"))
                                    .header("Content-Type", "application/json")
                                    .POST(HttpRequest.BodyPublishers.ofString(
                                            "{\"userId\":\"u-e2e\",\"limit\":5}"))
                                    .build(),
                            HttpResponse.BodyHandlers.ofString());
            check(historyWithoutSecret.statusCode() == 401,
                    "call history endpoint requires the internal secret");

            System.out.println("McpGateway end-to-end checks passed: " + checks);
        } finally {
            if (gatewayServer != null) {
                gatewayServer.stop();
            }
            downstreamServer.stop(0);
            downstreamPool.shutdownNow();
            try (var files = Files.walk(tempDir)) {
                for (Path file : files.sorted(Comparator.reverseOrder()).toList()) {
                    Files.deleteIfExists(file);
                }
            }
        }
    }

    private static McpSyncClient newSdkClient(String gatewayBaseUrl, String apiKey) {
        Duration timeout = Duration.ofSeconds(5);
        HttpClientStreamableHttpTransport transport =
                HttpClientStreamableHttpTransport.builder(gatewayBaseUrl)
                        .endpoint("/mcp")
                        .connectTimeout(timeout)
                        .requestBuilder(
                                HttpRequest.newBuilder()
                                        .timeout(timeout)
                                        .header("Authorization", "Bearer " + apiKey))
                        .openConnectionOnStartup(false)
                        .supportedProtocolVersions(
                                List.of(
                                        ProtocolVersions.MCP_2024_11_05,
                                        ProtocolVersions.MCP_2025_03_26,
                                        ProtocolVersions.MCP_2025_06_18,
                                        ProtocolVersions.MCP_2025_11_25))
                        .build();

        return McpClient.sync(transport)
                .initializationTimeout(timeout)
                .requestTimeout(timeout)
                .clientInfo(McpSchema.Implementation.builder("e2e-test-client", "1.0.0").build())
                .build();
    }

    private static void seedDatabase(
            SqliteDatabaseManager db, String rawApiKey, String downstreamUrl) throws Exception {
        SqliteUserDataAccessObject userDao = new SqliteUserDataAccessObject(db);
        userDao.save(new User("u-e2e", "alice", "alice@example.com", "pw-hash"));

        byte[] digest =
                MessageDigest.getInstance("SHA-256")
                        .digest(rawApiKey.getBytes(StandardCharsets.UTF_8));
        String keyHash = "sha256$" + Base64.getUrlEncoder().withoutPadding().encodeToString(digest);
        SqliteApiKeyDataAccessObject apiKeyDao = new SqliteApiKeyDataAccessObject(db);
        apiKeyDao.save(
                new ApiKey(
                        "k-e2e",
                        "u-e2e",
                        keyHash,
                        "mcp_e2e_",
                        Instant.parse("2026-01-01T00:00:00Z")));

        String weatherSchema =
                "{\"type\":\"object\","
                        + "\"properties\":{\"city\":{\"type\":\"string\"}},"
                        + "\"required\":[\"city\"]}";

        try (Connection conn = db.getConnection();
                PreparedStatement insertServer =
                        conn.prepareStatement(
                                "INSERT INTO mcp_servers (mcp_id, name, description, url) "
                                        + "VALUES (?, ?, ?, ?)");
                PreparedStatement insertTool =
                        conn.prepareStatement(
                                "INSERT INTO tools (mcp_id, name, description, parameters_json) "
                                        + "VALUES (?, ?, ?, ?)")) {
            insertServer.setString(1, "m-weather");
            insertServer.setString(2, "Weather Server");
            insertServer.setString(3, "Live weather forecasts");
            insertServer.setString(4, downstreamUrl);
            insertServer.executeUpdate();

            insertTool.setString(1, "m-weather");
            insertTool.setString(2, "get_weather");
            insertTool.setString(3, "Get weather for a city");
            insertTool.setString(4, weatherSchema);
            insertTool.executeUpdate();
        }

        SqliteMcpkitDataAccessObject mcpkitDao = new SqliteMcpkitDataAccessObject(db);
        mcpkitDao.save("u-e2e", "m-weather");
    }

    private static void handleFakeDownstreamMcp(
            HttpExchange exchange, List<String> observedMethods) throws IOException {
        try {
            if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                exchange.sendResponseHeaders(405, -1);
                return;
            }
            String body =
                    new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            JSONObject rpc = new JSONObject(body);
            String method = rpc.optString("method", "");
            observedMethods.add(method);

            if ("initialize".equals(method)) {
                Object id = rpc.get("id");
                JSONObject params = rpc.optJSONObject("params");
                String protocolVersion =
                        (params != null)
                                ? params.optString("protocolVersion", "2024-11-05")
                                : "2024-11-05";
                JSONObject initResult =
                        new JSONObject()
                                .put("protocolVersion", protocolVersion)
                                .put("capabilities", new JSONObject().put("tools", new JSONObject()))
                                .put(
                                        "serverInfo",
                                        new JSONObject()
                                                .put("name", "fake-downstream-weather")
                                                .put("version", "1.0.0"));
                writeJson(
                        exchange,
                        200,
                        new JSONObject()
                                .put("jsonrpc", "2.0")
                                .put("id", id)
                                .put("result", initResult));
                return;
            }

            if ("notifications/initialized".equals(method)) {
                exchange.sendResponseHeaders(202, -1);
                return;
            }

            if ("tools/call".equals(method)) {
                Object id = rpc.get("id");
                JSONObject params = rpc.getJSONObject("params");
                String city = params.getJSONObject("arguments").getString("city");
                JSONArray content =
                        new JSONArray()
                                .put(
                                        new JSONObject()
                                                .put("type", "text")
                                                .put(
                                                        "text",
                                                        "Forecast for " + city + ": 22C and sunny"));
                JSONObject callResult =
                        new JSONObject().put("content", content).put("isError", false);
                writeJson(
                        exchange,
                        200,
                        new JSONObject()
                                .put("jsonrpc", "2.0")
                                .put("id", id)
                                .put("result", callResult));
                return;
            }

            exchange.sendResponseHeaders(400, -1);
        } finally {
            exchange.close();
        }
    }

    private static void writeJson(HttpExchange exchange, int status, JSONObject body)
            throws IOException {
        byte[] bytes = body.toString().getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream out = exchange.getResponseBody()) {
            out.write(bytes);
        }
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
        checks++;
    }
}
