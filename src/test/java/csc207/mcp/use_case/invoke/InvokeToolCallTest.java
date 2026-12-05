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
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Checks both protocol-agnostic {@link InvokeInteractor} behavior and {@link GatewayHandler}
 * JSON-RPC 2.0 validation, notifications, {@code initialize}/{@code ping}, routing, and error
 * formatting.
 */
public final class InvokeToolCallTest {
    private static int checks;

    private InvokeToolCallTest() {}

    public static void main(String[] args) throws Exception {
        String rawKey = "mcp_invoke_test_key";
        String keyHash = sha256Hash(rawKey);
        ApiKey apiKey =
                new ApiKey("k1", "u1", keyHash, "mcp_invo", Instant.parse("2026-01-01T00:00:00Z"));

        String revokedRawKey = "mcp_revoked_test_key";
        String revokedHash = sha256Hash(revokedRawKey);
        ApiKey revokedKey =
                new ApiKey(
                        "k2",
                        "u1",
                        revokedHash,
                        "mcp_revo",
                        Instant.parse("2026-01-01T00:00:00Z"),
                        null,
                        Instant.parse("2026-02-01T00:00:00Z"));

        McpServer weatherServer =
                new McpServer(
                        "Weather",
                        "Weather MCP",
                        "m-weather",
                        "https://weather.example.com/mcp");
        weatherServer.addTool(
                new Tool(
                        "get_forecast",
                        "Get forecast",
                        "{\"type\":\"object\",\"properties\":{\"city\":{\"type\":\"string\"}}}"));
        weatherServer.addTool(
                new Tool("shared_ping", "Ping on weather", Tool.DEFAULT_INPUT_SCHEMA));

        McpServer githubServer =
                new McpServer(
                        "GitHub",
                        "GitHub MCP",
                        "m-github",
                        "https://github.example.com/v1/mcp?org=ut");
        githubServer.addTool(
                new Tool(
                        "search_issues",
                        "Search issues",
                        "{\"type\":\"object\",\"properties\":{\"q\":{\"type\":\"string\"}}}"));
        githubServer.addTool(
                new Tool("shared_ping", "Ping on github", Tool.DEFAULT_INPUT_SCHEMA));

        InvokeDataAccessInterface fakeDao =
                new InvokeDataAccessInterface() {
                    @Override
                    public ApiKey findApiKeyByHash(String hash) {
                        if (keyHash.equals(hash)) {
                            return apiKey;
                        }
                        if (revokedHash.equals(hash)) {
                            return revokedKey;
                        }
                        return null;
                    }

                    @Override
                    public List<McpServer> getMcpkitByUserId(String userId) {
                        return "u1".equals(userId)
                                ? List.of(weatherServer, githubServer)
                                : List.of();
                    }
                };

        testDirectInteractorDomainCallbacks(rawKey, fakeDao, githubServer);
        testEachRequestLooksUpApiKeyOnce(rawKey, fakeDao);
        testInvalidAndRevokedApiKeysReturn401(revokedRawKey, fakeDao);
        testParseErrorReturnsMinus32700WithNullId(rawKey, fakeDao);
        testJsonRpcVersionAndInvalidRequestReturnMinus32600(rawKey, fakeDao);
        testToolsCallMissingOrInvalidParamsReturnMinus32602(rawKey, fakeDao);
        testInitializeReturnsServerInfoAndCapabilities(rawKey, fakeDao);
        testNotificationsReturn202WithoutTouchingMcpkitDaoOrExecutor(rawKey, keyHash, apiKey);
        testPingReturnsEmptyResult(rawKey, fakeDao);
        testUnknownMethodReturnsMinus32601(rawKey, fakeDao);
        testRoutesToMatchingServerAndPassesResultThrough(rawKey, fakeDao, githubServer);
        testDuplicateToolNamePicksFirstMatchingServer(rawKey, fakeDao, weatherServer);
        testUnknownToolReturnsMinus32602WithoutCallingExecutor(rawKey, fakeDao);
        testDownstreamIsErrorPassedThroughWith200(rawKey, fakeDao);
        testExecutorFailuresAndUnexpectedExceptionMapToMinus32603(rawKey, fakeDao);

        System.out.println("Invoke protocol & tools/call checks passed: " + checks);
    }

    private static void testDirectInteractorDomainCallbacks(
            String rawKey, InvokeDataAccessInterface fakeDao, McpServer expectedServer) {
        AtomicReference<McpServer> capturedServer = new AtomicReference<>();
        InvokeInteractor interactor =
                new InvokeInteractor(
                        fakeDao,
                        (server, toolName, args) -> {
                            capturedServer.set(server);
                            return new ToolCallResult("{\"content\":[]}");
                        });

        RecordingBoundary authOk = new RecordingBoundary();
        interactor.authenticate(rawKey, authOk);
        check("authorized".equals(authOk.outcome), "interactor authenticates active key");
        check(authOk.caller.equals(new AuthenticatedCaller("u1", "mcp_invo")),
                "authentication hands back the key owner and display prefix");

        RecordingBoundary authFail = new RecordingBoundary();
        interactor.authenticate("bad-key", authFail);
        check("unauthorized".equals(authFail.outcome), "interactor rejects unknown key");

        RecordingBoundary callOk = new RecordingBoundary();
        interactor.callTool(
                new InvokeInputData(authOk.caller, "search_issues", Map.of("q", "ca")), callOk);
        check("toolCallResult".equals(callOk.outcome), "interactor publishes toolCallResult");
        check(capturedServer.get() == expectedServer, "interactor routes to owning server");

        RecordingBoundary notFound = new RecordingBoundary();
        interactor.callTool(new InvokeInputData(authOk.caller, "missing_tool", Map.of()), notFound);
        check("toolNotFound:missing_tool".equals(notFound.outcome), "interactor signals missing tool");
    }

    private static void testEachRequestLooksUpApiKeyOnce(
            String rawKey, InvokeDataAccessInterface fakeDao) {
        AtomicInteger keyLookups = new AtomicInteger();
        InvokeDataAccessInterface countingDao =
                new InvokeDataAccessInterface() {
                    @Override
                    public ApiKey findApiKeyByHash(String hash) {
                        keyLookups.incrementAndGet();
                        return fakeDao.findApiKeyByHash(hash);
                    }

                    @Override
                    public List<McpServer> getMcpkitByUserId(String userId) {
                        return fakeDao.getMcpkitByUserId(userId);
                    }
                };
        GatewayHandler handler =
                new GatewayHandler(
                        new InvokeInteractor(
                                countingDao, (server, toolName, args) ->
                                        new ToolCallResult("{\"content\":[]}")));

        handler.handleRequest(rawKey, "{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"tools/list\"}");
        check(keyLookups.get() == 1, "tools/list looks up the API key once");

        keyLookups.set(0);
        handler.handleRequest(
                rawKey,
                "{\"jsonrpc\":\"2.0\",\"id\":2,\"method\":\"tools/call\","
                        + "\"params\":{\"name\":\"search_issues\"}}");
        check(keyLookups.get() == 1, "tools/call looks up the API key once");
    }

    private static void testInvalidAndRevokedApiKeysReturn401(
            String revokedRawKey, InvokeDataAccessInterface fakeDao) {
        GatewayHandler handler =
                new GatewayHandler(
                        new InvokeInteractor(
                                fakeDao,
                                (s, t, a) -> {
                                    throw new AssertionError("Executor must not run for bad key");
                                }));
        String validRpc = "{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"ping\"}";

        check(
                "401".equals(handler.handleRequest("wrong-key", validRpc).getStatusCode()),
                "unknown API key returns HTTP 401");
        check(
                "401".equals(handler.handleRequest("   ", validRpc).getStatusCode()),
                "blank API key returns HTTP 401");
        check(
                "401".equals(handler.handleRequest(revokedRawKey, validRpc).getStatusCode()),
                "revoked API key returns HTTP 401");
    }

    private static void testParseErrorReturnsMinus32700WithNullId(
            String rawKey, InvokeDataAccessInterface fakeDao) {
        GatewayHandler handler =
                new GatewayHandler(
                        new InvokeInteractor(
                                fakeDao,
                                (s, t, a) -> {
                                    throw new AssertionError("Executor must not run on parse error");
                                }));

        for (String malformed : List.of("{not valid json", "", "   ", "{\"id\":1} trailing")) {
            InvokeResponse resp = handler.handleRequest(rawKey, malformed);
            assertRpcError(resp, JSONObject.NULL, -32700, null);
        }
    }

    private static void testJsonRpcVersionAndInvalidRequestReturnMinus32600(
            String rawKey, InvokeDataAccessInterface fakeDao) {
        GatewayHandler handler =
                new GatewayHandler(
                        new InvokeInteractor(
                                fakeDao,
                                (s, t, a) -> {
                                    throw new AssertionError(
                                            "Executor must not run on invalid request");
                                }));

        // Missing jsonrpc version
        assertRpcError(
                handler.handleRequest(rawKey, "{\"id\":12,\"method\":\"ping\"}"),
                12,
                -32600,
                null);

        // Wrong jsonrpc version string
        assertRpcError(
                handler.handleRequest(
                        rawKey, "{\"jsonrpc\":\"1.0\",\"id\":\"v1\",\"method\":\"ping\"}"),
                "v1",
                -32600,
                null);

        // Non-string jsonrpc version
        assertRpcError(
                handler.handleRequest(rawKey, "{\"jsonrpc\":2.0,\"id\":13,\"method\":\"ping\"}"),
                13,
                -32600,
                null);

        // Notification missing jsonrpc version -> still rejected as -32600, not 202
        assertRpcError(
                handler.handleRequest(rawKey, "{\"method\":\"notifications/initialized\"}"),
                JSONObject.NULL,
                -32600,
                null);

        // Missing method with numeric id
        assertRpcError(
                handler.handleRequest(rawKey, "{\"jsonrpc\":\"2.0\",\"id\":15}"),
                15,
                -32600,
                null);

        // Missing both method and id -> Invalid Request (not treated as notification)
        assertRpcError(
                handler.handleRequest(rawKey, "{\"jsonrpc\":\"2.0\"}"),
                JSONObject.NULL,
                -32600,
                null);

        // Non-object JSON literal
        assertRpcError(handler.handleRequest(rawKey, "[1,2,3]"), JSONObject.NULL, -32600, null);
    }

    private static void testToolsCallMissingOrInvalidParamsReturnMinus32602(
            String rawKey, InvokeDataAccessInterface fakeDao) {
        AtomicBoolean called = new AtomicBoolean(false);
        GatewayHandler handler =
                new GatewayHandler(
                        new InvokeInteractor(
                                fakeDao,
                                (s, t, a) -> {
                                    called.set(true);
                                    return new ToolCallResult("{\"content\":[]}");
                                }));

        // Missing params object -> -32602 Invalid params
        assertRpcError(
                handler.handleRequest(
                        rawKey, "{\"jsonrpc\":\"2.0\",\"id\":\"req-1\",\"method\":\"tools/call\"}"),
                "req-1",
                -32602,
                "params");

        // Non-object params -> -32602 Invalid params
        assertRpcError(
                handler.handleRequest(
                        rawKey,
                        "{\"jsonrpc\":\"2.0\",\"id\":16,\"method\":\"tools/call\",\"params\":[]}"),
                16,
                -32602,
                "params");

        // Missing params.name -> -32602 Invalid params
        assertRpcError(
                handler.handleRequest(
                        rawKey,
                        "{\"jsonrpc\":\"2.0\",\"id\":17,\"method\":\"tools/call\",\"params\":{}}"),
                17,
                -32602,
                "name");

        // Blank params.name -> -32602 Invalid params
        assertRpcError(
                handler.handleRequest(
                        rawKey,
                        "{\"jsonrpc\":\"2.0\",\"id\":18,\"method\":\"tools/call\","
                                + "\"params\":{\"name\":\"   \"}}"),
                18,
                -32602,
                "name");

        // Non-object params.arguments -> -32602 Invalid params
        assertRpcError(
                handler.handleRequest(
                        rawKey,
                        "{\"jsonrpc\":\"2.0\",\"id\":19,\"method\":\"tools/call\","
                                + "\"params\":{\"name\":\"get_forecast\",\"arguments\":\"bad\"}}"),
                19,
                -32602,
                "arguments");

        check(!called.get(), "executor is never called when tools/call params are invalid");
    }

    private static void testInitializeReturnsServerInfoAndCapabilities(
            String rawKey, InvokeDataAccessInterface fakeDao) {
        GatewayHandler handler =
                new GatewayHandler(
                        new InvokeInteractor(
                                fakeDao,
                                (s, t, a) -> {
                                    throw new AssertionError("initialize must not invoke executor");
                                }));
        String req =
                "{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"initialize\","
                        + "\"params\":{\"protocolVersion\":\"2024-11-05\"}}";
        InvokeResponse resp = handler.handleRequest(rawKey, req);

        check("200".equals(resp.getStatusCode()), "initialize returns HTTP 200");
        JSONObject json = new JSONObject(resp.getResponse());
        check("2.0".equals(json.getString("jsonrpc")), "initialize jsonrpc is 2.0");
        check(json.getInt("id") == 1, "initialize echoes request id");

        JSONObject result = json.getJSONObject("result");
        check(
                "2024-11-05".equals(result.getString("protocolVersion")),
                "initialize returns protocolVersion");
        check(
                result.getJSONObject("capabilities").has("tools"),
                "initialize advertises tools capability");
        JSONObject serverInfo = result.getJSONObject("serverInfo");
        check(!serverInfo.getString("name").isBlank(), "initialize includes serverInfo.name");
        check(!serverInfo.getString("version").isBlank(), "initialize includes serverInfo.version");
    }

    private static void testNotificationsReturn202WithoutTouchingMcpkitDaoOrExecutor(
            String rawKey, String keyHash, ApiKey apiKey) {
        AtomicBoolean mcpkitQueried = new AtomicBoolean(false);
        AtomicBoolean executorCalled = new AtomicBoolean(false);

        InvokeDataAccessInterface strictDao =
                new InvokeDataAccessInterface() {
                    @Override
                    public ApiKey findApiKeyByHash(String hash) {
                        return keyHash.equals(hash) ? apiKey : null;
                    }

                    @Override
                    public List<McpServer> getMcpkitByUserId(String userId) {
                        mcpkitQueried.set(true);
                        throw new AssertionError("Notifications must not query user mcpkit");
                    }
                };

        GatewayHandler handler =
                new GatewayHandler(
                        new InvokeInteractor(
                                strictDao,
                                (s, t, a) -> {
                                    executorCalled.set(true);
                                    throw new AssertionError("Notifications must not invoke executor");
                                }));

        for (String notificationMethod :
                List.of("notifications/initialized", "notifications/cancelled")) {
            InvokeResponse resp =
                    handler.handleRequest(
                            rawKey,
                            "{\"jsonrpc\":\"2.0\",\"method\":\"" + notificationMethod + "\"}");
            check("202".equals(resp.getStatusCode()), notificationMethod + " returns HTTP 202");
            check(resp.getResponse() == null, notificationMethod + " has null body");
            check(!mcpkitQueried.get(), notificationMethod + " does not query mcpkit DAO");
            check(!executorCalled.get(), notificationMethod + " does not invoke executor");
        }
    }

    private static void testPingReturnsEmptyResult(
            String rawKey, InvokeDataAccessInterface fakeDao) {
        GatewayHandler handler =
                new GatewayHandler(
                        new InvokeInteractor(
                                fakeDao,
                                (s, t, a) -> {
                                    throw new AssertionError("ping must not invoke executor");
                                }));
        InvokeResponse resp =
                handler.handleRequest(
                        rawKey, "{\"jsonrpc\":\"2.0\",\"id\":\"ping-7\",\"method\":\"ping\"}");
        check("200".equals(resp.getStatusCode()), "ping returns HTTP 200");
        JSONObject json = new JSONObject(resp.getResponse());
        check("2.0".equals(json.getString("jsonrpc")), "ping jsonrpc is 2.0");
        check("ping-7".equals(json.getString("id")), "ping echoes string id");
        check(json.getJSONObject("result").isEmpty(), "ping returns empty result object");
    }

    private static void testUnknownMethodReturnsMinus32601(
            String rawKey, InvokeDataAccessInterface fakeDao) {
        GatewayHandler handler =
                new GatewayHandler(
                        new InvokeInteractor(
                                fakeDao,
                                (s, t, a) -> {
                                    throw new AssertionError(
                                            "unknown method must not invoke executor");
                                }));
        InvokeResponse resp =
                handler.handleRequest(
                        rawKey, "{\"jsonrpc\":\"2.0\",\"id\":77,\"method\":\"resources/list\"}");
        assertRpcError(resp, 77, -32601, "resources/list");
    }

    private static void testRoutesToMatchingServerAndPassesResultThrough(
            String rawKey, InvokeDataAccessInterface fakeDao, McpServer expectedServer) {
        AtomicReference<McpServer> capturedServer = new AtomicReference<>();
        AtomicReference<String> capturedTool = new AtomicReference<>();
        AtomicReference<Map<String, Object>> capturedArgs = new AtomicReference<>();

        String downstreamResultJson =
                "{"
                        + "\"content\":["
                        + "{\"type\":\"text\",\"text\":\"Found 2 issues\"},"
                        + "{\"type\":\"image\",\"data\":\"aGVsbG8=\",\"mimeType\":\"image/png\"}"
                        + "],"
                        + "\"structuredContent\":{\"count\":2},"
                        + "\"isError\":false"
                        + "}";

        McpToolExecutor fakeExecutor =
                (server, toolName, arguments) -> {
                    capturedServer.set(server);
                    capturedTool.set(toolName);
                    capturedArgs.set(arguments);
                    return new ToolCallResult(downstreamResultJson);
                };

        GatewayHandler handler = new GatewayHandler(new InvokeInteractor(fakeDao, fakeExecutor));
        String request =
                "{\"jsonrpc\":\"2.0\",\"id\":42,\"method\":\"tools/call\","
                        + "\"params\":{\"name\":\"search_issues\",\"arguments\":{\"q\":\"bug\"}}}";
        InvokeResponse invokeResponse = handler.handleRequest(rawKey, request);

        check("200".equals(invokeResponse.getStatusCode()), "tools/call returns HTTP 200");
        check(capturedServer.get() == expectedServer, "routes to githubServer owning search_issues");
        check("search_issues".equals(capturedTool.get()), "passes toolName to executor");
        check("bug".equals(capturedArgs.get().get("q")), "passes arguments to executor");

        JSONObject response = new JSONObject(invokeResponse.getResponse());
        check("2.0".equals(response.getString("jsonrpc")), "jsonrpc version is 2.0");
        check(response.getInt("id") == 42, "echoes request id");

        JSONObject result = response.getJSONObject("result");
        check(result.similar(new JSONObject(downstreamResultJson)), "result is passed through as-is");
        JSONArray content = result.getJSONArray("content");
        check(content.length() == 2, "preserves multi-part content");
        check("image".equals(content.getJSONObject(1).getString("type")), "preserves image item");
    }

    private static void testDuplicateToolNamePicksFirstMatchingServer(
            String rawKey, InvokeDataAccessInterface fakeDao, McpServer firstServer) {
        AtomicReference<McpServer> capturedServer = new AtomicReference<>();
        McpToolExecutor fakeExecutor =
                (server, toolName, arguments) -> {
                    capturedServer.set(server);
                    return new ToolCallResult("{\"content\":[{\"type\":\"text\",\"text\":\"pong\"}]}");
                };

        GatewayHandler handler = new GatewayHandler(new InvokeInteractor(fakeDao, fakeExecutor));
        String request =
                "{\"jsonrpc\":\"2.0\",\"id\":2,\"method\":\"tools/call\","
                        + "\"params\":{\"name\":\"shared_ping\"}}";
        InvokeResponse resp = handler.handleRequest(rawKey, request);

        check(
                "200".equals(resp.getStatusCode())
                        && new JSONObject(resp.getResponse()).has("result"),
                "shared_ping succeeds");
        check(capturedServer.get() == firstServer, "colliding tool name routes to first server");
    }

    private static void testUnknownToolReturnsMinus32602WithoutCallingExecutor(
            String rawKey, InvokeDataAccessInterface fakeDao) {
        AtomicBoolean called = new AtomicBoolean(false);
        McpToolExecutor fakeExecutor =
                (server, toolName, arguments) -> {
                    called.set(true);
                    return new ToolCallResult("{\"content\":[]}");
                };

        GatewayHandler handler = new GatewayHandler(new InvokeInteractor(fakeDao, fakeExecutor));
        String request =
                "{\"jsonrpc\":\"2.0\",\"id\":9,\"method\":\"tools/call\","
                        + "\"params\":{\"name\":\"not_in_mcpkit\",\"arguments\":{}}}";
        InvokeResponse resp = handler.handleRequest(rawKey, request);

        assertRpcError(resp, 9, -32602, "Unknown tool: not_in_mcpkit");
        check(!called.get(), "executor is not invoked when tool is absent from user's mcpkit");
    }

    private static void testDownstreamIsErrorPassedThroughWith200(
            String rawKey, InvokeDataAccessInterface fakeDao) {
        String errorResultJson =
                "{\"content\":[{\"type\":\"text\",\"text\":\"Invalid city name\"}],\"isError\":true}";
        McpToolExecutor fakeExecutor =
                (server, toolName, arguments) -> new ToolCallResult(errorResultJson);

        GatewayHandler handler = new GatewayHandler(new InvokeInteractor(fakeDao, fakeExecutor));
        String request =
                "{\"jsonrpc\":\"2.0\",\"id\":\"req-err\",\"method\":\"tools/call\","
                        + "\"params\":{\"name\":\"get_forecast\",\"arguments\":{\"city\":\"\"}}}";
        InvokeResponse invokeResponse = handler.handleRequest(rawKey, request);

        check("200".equals(invokeResponse.getStatusCode()), "downstream isError:true returns HTTP 200");
        JSONObject response = new JSONObject(invokeResponse.getResponse());
        check(!response.has("error"), "downstream isError:true is not wrapped as JSON-RPC error");
        check("req-err".equals(response.getString("id")), "echoes string id");
        check(
                response.getJSONObject("result").similar(new JSONObject(errorResultJson)),
                "isError:true result payload is preserved verbatim");
    }

    private static void testExecutorFailuresAndUnexpectedExceptionMapToMinus32603(
            String rawKey, InvokeDataAccessInterface fakeDao) {
        String request =
                "{\"jsonrpc\":\"2.0\",\"id\":11,\"method\":\"tools/call\","
                        + "\"params\":{\"name\":\"get_forecast\",\"arguments\":{\"city\":\"Toronto\"}}}";

        // 502 -> -32603 with fixed message and no downstream URL leaked
        GatewayHandler handler502 =
                new GatewayHandler(
                        new InvokeInteractor(
                                fakeDao,
                                (s, t, a) -> {
                                    throw new ToolExecutionException(
                                            "Connect failed to https://weather.example.com/mcp?secret=1",
                                            "502");
                                }));
        InvokeResponse resp502 = handler502.handleRequest(rawKey, request);
        assertRpcError(resp502, 11, -32603, "Downstream MCP server unavailable");
        check(
                !resp502.getResponse().contains("weather.example.com")
                        && !resp502.getResponse().contains("secret=1"),
                "502 RPC error hides downstream URL");

        // 504 -> -32603 with fixed timeout message and no downstream URL leaked
        GatewayHandler handler504 =
                new GatewayHandler(
                        new InvokeInteractor(
                                fakeDao,
                                (s, t, a) -> {
                                    throw new ToolExecutionException(
                                            "Read timed out on https://weather.example.com/mcp",
                                            "504");
                                }));
        InvokeResponse resp504 = handler504.handleRequest(rawKey, request);
        assertRpcError(resp504, 11, -32603, "Downstream MCP server timed out");
        check(
                !resp504.getResponse().contains("weather.example.com"),
                "504 RPC error hides downstream URL");

        // Unexpected RuntimeException -> -32603 Internal error
        GatewayHandler handlerCrash =
                new GatewayHandler(
                        new InvokeInteractor(
                                fakeDao,
                                (s, t, a) -> {
                                    throw new IllegalStateException(
                                            "sensitive internal stack message");
                                }));
        InvokeResponse respCrash = handlerCrash.handleRequest(rawKey, request);
        assertRpcError(respCrash, 11, -32603, "Internal error");
        check(
                !respCrash.getResponse().contains("sensitive"),
                "unexpected exception details are not leaked");
    }

    private static void assertRpcError(
            InvokeResponse resp, Object expectedId, int expectedCode, String expectedMsgSubstring) {
        check("200".equals(resp.getStatusCode()), "JSON-RPC errors return HTTP 200");
        JSONObject json = new JSONObject(resp.getResponse());
        check("2.0".equals(json.getString("jsonrpc")), "JSON-RPC error has jsonrpc=2.0");
        check(json.has("id"), "JSON-RPC error includes id member");
        if (expectedId == JSONObject.NULL) {
            check(json.isNull("id"), "JSON-RPC error echoes null id");
        } else {
            check(expectedId.equals(json.get("id")), "JSON-RPC error echoes original id");
        }
        check(!json.has("result"), "JSON-RPC error omits result");
        JSONObject err = json.getJSONObject("error");
        check(err.getInt("code") == expectedCode, "JSON-RPC error code is " + expectedCode);
        String msg = err.getString("message");
        check(!msg.isBlank(), "JSON-RPC error message is non-blank");
        if (expectedMsgSubstring != null) {
            check(
                    msg.contains(expectedMsgSubstring),
                    "JSON-RPC error message contains '" + expectedMsgSubstring + "', got: " + msg);
        }
    }

    private static String sha256Hash(String rawKey) throws Exception {
        byte[] digest =
                MessageDigest.getInstance("SHA-256").digest(rawKey.getBytes(StandardCharsets.UTF_8));
        return "sha256$" + Base64.getUrlEncoder().withoutPadding().encodeToString(digest);
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
        checks++;
    }

    private static final class RecordingBoundary implements InvokeOutputBoundary {
        private String outcome;
        private AuthenticatedCaller caller;

        @Override
        public void prepareAuthorized(AuthenticatedCaller caller) {
            this.outcome = "authorized";
            this.caller = caller;
        }

        @Override
        public void prepareUnauthorized(String message) {
            this.outcome = "unauthorized";
        }

        @Override
        public void prepareToolList(List<McpData.ToolData> tools) {
            this.outcome = "toolList:" + tools.size();
        }

        @Override
        public void prepareToolCallResult(ToolCallResult result) {
            this.outcome = "toolCallResult";
        }

        @Override
        public void prepareToolNotFound(String toolName) {
            this.outcome = "toolNotFound:" + toolName;
        }

        @Override
        public void prepareDownstreamUnavailable() {
            this.outcome = "downstreamUnavailable";
        }

        @Override
        public void prepareDownstreamTimeout() {
            this.outcome = "downstreamTimeout";
        }

        @Override
        public void prepareInternalError() {
            this.outcome = "internalError";
        }
    }
}
