package csc207.mcp.use_case.invoke;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import csc207.mcp.entity.ApiKey;
import csc207.mcp.entity.McpServer;
import csc207.mcp.entity.Tool;
import csc207.mcp.interface_adapter.invoke.GatewayHandler;
import csc207.mcp.interface_adapter.invoke.InvokeResponse;
import csc207.mcp.use_case.mcp_data.McpData;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Checks both protocol-agnostic {@link InvokeInteractor} behavior and {@link GatewayHandler}
 * JSON-RPC 2.0 validation, notifications, {@code initialize}/{@code ping}, routing, and error
 * formatting.
 */
class InvokeToolCallTest {
    /** Stand-in for the real SHA-256 hasher; SecureApiKeyCredentials has its own tests. */
    private static final ApiKeyHasher HASHER = key -> "hash:" + key;

    private final String rawKey = "mcp_invoke_test_key";
    private final String revokedRawKey = "mcp_revoked_test_key";
    private String keyHash;
    private ApiKey apiKey;
    private McpServer weatherServer;
    private McpServer githubServer;
    private InvokeDataAccessInterface fakeDao;

    @BeforeEach
    void setUp() throws Exception {
        keyHash = HASHER.hash(rawKey);
        apiKey =
                new ApiKey("k1", "u1", keyHash, "mcp_invo", Instant.parse("2026-01-01T00:00:00Z"));

        String revokedHash = HASHER.hash(revokedRawKey);
        ApiKey revokedKey =
                new ApiKey(
                        "k2",
                        "u1",
                        revokedHash,
                        "mcp_revo",
                        Instant.parse("2026-01-01T00:00:00Z"),
                        null,
                        Instant.parse("2026-02-01T00:00:00Z"));

        weatherServer =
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

        githubServer =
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

        fakeDao =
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
    }

    @Test
    void directInteractorDomainCallbacks() {
        McpServer expectedServer = githubServer;
        AtomicReference<McpServer> capturedServer = new AtomicReference<>();
        McpToolExecutor executor =
                (server, toolName, args) -> {
                    capturedServer.set(server);
                    return new ToolCallResult("{\"content\":[]}");
                };

        RecordingBoundary authOk = new RecordingBoundary();
        new InvokeInteractor(fakeDao, executor, HASHER, authOk).authorize(rawKey);
        assertTrue("authorized".equals(authOk.outcome), "interactor authorizes active key");

        RecordingBoundary authFail = new RecordingBoundary();
        new InvokeInteractor(fakeDao, executor, HASHER, authFail).authorize("bad-key");
        assertTrue("unauthorized".equals(authFail.outcome), "interactor rejects unknown key");

        RecordingBoundary callOk = new RecordingBoundary();
        new InvokeInteractor(fakeDao, executor, HASHER, callOk).callTool(
                new InvokeInputData(rawKey, "search_issues", Map.of("q", "ca")));
        assertTrue("toolCallResult".equals(callOk.outcome), "interactor publishes toolCallResult");
        assertTrue(capturedServer.get() == expectedServer, "interactor routes to owning server");

        RecordingBoundary notFound = new RecordingBoundary();
        new InvokeInteractor(fakeDao, executor, HASHER, notFound)
                .callTool(new InvokeInputData(rawKey, "missing_tool", Map.of()));
        assertTrue("toolNotFound:missing_tool".equals(notFound.outcome), "interactor signals missing tool");
    }

    @Test
    void missingKeyOrKitFindsNothing() {
        InvokeDataAccessInterface noKit = new InvokeDataAccessInterface() {
            @Override
            public ApiKey findApiKeyByHash(String hash) {
                return keyHash.equals(hash) ? apiKey : null;
            }

            @Override
            public List<McpServer> getMcpkitByUserId(String userId) {
                return null;
            }
        };
        McpToolExecutor never = (server, toolName, args) -> {
            throw new AssertionError("Executor must not run without a matching tool");
        };
        RecordingBoundary noKey = new RecordingBoundary();
        new InvokeInteractor(noKit, never, HASHER, noKey).authorize(null);
        assertEquals("unauthorized", noKey.outcome);

        RecordingBoundary list = new RecordingBoundary();
        new InvokeInteractor(noKit, never, HASHER, list).listTools(rawKey);
        assertEquals("toolList:0", list.outcome, "a missing kit lists no tools");

        RecordingBoundary call = new RecordingBoundary();
        new InvokeInteractor(noKit, never, HASHER, call)
                .callTool(new InvokeInputData(rawKey, "search_issues", null));
        assertEquals("toolNotFound:search_issues", call.outcome);
        assertTrue(new InvokeInputData(rawKey, "t", null).getArguments().isEmpty(),
                "missing arguments become an empty map");
    }

    @Test
    void toolOperationsRejectInvalidKeysBeforeTouchingTheKit() {
        InvokeDataAccessInterface keysOnly = new InvokeDataAccessInterface() {
            @Override
            public ApiKey findApiKeyByHash(String hash) {
                return fakeDao.findApiKeyByHash(hash);
            }

            @Override
            public List<McpServer> getMcpkitByUserId(String userId) {
                throw new AssertionError("The kit must not be read for an invalid key");
            }
        };
        McpToolExecutor never = (server, toolName, args) -> {
            throw new AssertionError("Executor must not run for an invalid key");
        };

        for (String badKey : new String[] {null, "  ", "wrong-key", revokedRawKey}) {
            RecordingBoundary list = new RecordingBoundary();
            new InvokeInteractor(keysOnly, never, HASHER, list).listTools(badKey);
            assertEquals("unauthorized", list.outcome, "listTools rejects key " + badKey);

            RecordingBoundary call = new RecordingBoundary();
            new InvokeInteractor(keysOnly, never, HASHER, call)
                    .callTool(new InvokeInputData(badKey, "get_forecast", Map.of()));
            assertEquals("unauthorized", call.outcome, "callTool rejects key " + badKey);
        }
    }

    @Test
    void invalidAndRevokedApiKeysReturn401() {
        GatewayHandler handler =
                new GatewayHandler(
                        presenter -> new InvokeInteractor(
                                fakeDao,
                                (s, t, a) -> {
                                    throw new AssertionError("Executor must not run for bad key");
                                }, HASHER, presenter));
        String validRpc = "{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"ping\"}";

        assertTrue(
                "401".equals(handler.handleRequest("wrong-key", validRpc).getStatusCode()),
                "unknown API key returns HTTP 401");
        assertTrue(
                "401".equals(handler.handleRequest("   ", validRpc).getStatusCode()),
                "blank API key returns HTTP 401");
        assertTrue(
                "401".equals(handler.handleRequest(revokedRawKey, validRpc).getStatusCode()),
                "revoked API key returns HTTP 401");

        // Every request shape is checked by the interactor, so none of them bypasses the key.
        String[] requests = {
            "{\"jsonrpc\":\"2.0\",\"id\":2,\"method\":\"initialize\"}",
            "{\"jsonrpc\":\"2.0\",\"id\":3,\"method\":\"tools/list\"}",
            "{\"jsonrpc\":\"2.0\",\"id\":4,\"method\":\"tools/call\","
                    + "\"params\":{\"name\":\"get_forecast\"}}",
            "{\"jsonrpc\":\"2.0\",\"id\":5,\"method\":\"tools/call\"}",
            "{\"jsonrpc\":\"2.0\",\"method\":\"notifications/initialized\"}",
            "{\"jsonrpc\":\"2.0\",\"id\":6,\"method\":\"no/such\"}",
            "{not json",
            ""
        };
        for (String request : requests) {
            assertEquals("401", handler.handleRequest("wrong-key", request).getStatusCode(),
                    "unknown API key returns HTTP 401 for: " + request);
        }
    }

    @Test
    void parseErrorReturnsMinus32700WithNullId() {
        GatewayHandler handler =
                new GatewayHandler(
                        presenter -> new InvokeInteractor(
                                fakeDao,
                                (s, t, a) -> {
                                    throw new AssertionError("Executor must not run on parse error");
                                }, HASHER, presenter));

        for (String malformed : List.of("{not valid json", "", "   ", "{\"id\":1} trailing")) {
            InvokeResponse resp = handler.handleRequest(rawKey, malformed);
            assertRpcError(resp, JSONObject.NULL, -32700, null);
        }
    }

    @Test
    void jsonRpcVersionAndInvalidRequestReturnMinus32600() {
        GatewayHandler handler =
                new GatewayHandler(
                        presenter -> new InvokeInteractor(
                                fakeDao,
                                (s, t, a) -> {
                                    throw new AssertionError(
                                            "Executor must not run on invalid request");
                                }, HASHER, presenter));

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

    @Test
    void toolsCallMissingOrInvalidParamsReturnMinus32602() {
        AtomicBoolean called = new AtomicBoolean(false);
        GatewayHandler handler =
                new GatewayHandler(
                        presenter -> new InvokeInteractor(
                                fakeDao,
                                (s, t, a) -> {
                                    called.set(true);
                                    return new ToolCallResult("{\"content\":[]}");
                                }, HASHER, presenter));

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

        assertTrue(!called.get(), "executor is never called when tools/call params are invalid");
    }

    @Test
    void initializeReturnsServerInfoAndCapabilities() {
        GatewayHandler handler =
                new GatewayHandler(
                        presenter -> new InvokeInteractor(
                                fakeDao,
                                (s, t, a) -> {
                                    throw new AssertionError("initialize must not invoke executor");
                                }, HASHER, presenter));
        String req =
                "{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"initialize\","
                        + "\"params\":{\"protocolVersion\":\"2024-11-05\"}}";
        InvokeResponse resp = handler.handleRequest(rawKey, req);

        assertTrue("200".equals(resp.getStatusCode()), "initialize returns HTTP 200");
        JSONObject json = new JSONObject(resp.getResponse());
        assertTrue("2.0".equals(json.getString("jsonrpc")), "initialize jsonrpc is 2.0");
        assertTrue(json.getInt("id") == 1, "initialize echoes request id");

        JSONObject result = json.getJSONObject("result");
        assertTrue(
                "2024-11-05".equals(result.getString("protocolVersion")),
                "initialize returns protocolVersion");
        assertTrue(
                result.getJSONObject("capabilities").has("tools"),
                "initialize advertises tools capability");
        JSONObject serverInfo = result.getJSONObject("serverInfo");
        assertTrue(!serverInfo.getString("name").isBlank(), "initialize includes serverInfo.name");
        assertTrue(!serverInfo.getString("version").isBlank(), "initialize includes serverInfo.version");
    }

    @Test
    void notificationsReturn202WithoutTouchingMcpkitDaoOrExecutor() {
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
                        presenter -> new InvokeInteractor(
                                strictDao,
                                (s, t, a) -> {
                                    executorCalled.set(true);
                                    throw new AssertionError("Notifications must not invoke executor");
                                }, HASHER, presenter));

        for (String notificationMethod :
                List.of("notifications/initialized", "notifications/cancelled")) {
            InvokeResponse resp =
                    handler.handleRequest(
                            rawKey,
                            "{\"jsonrpc\":\"2.0\",\"method\":\"" + notificationMethod + "\"}");
            assertTrue("202".equals(resp.getStatusCode()), notificationMethod + " returns HTTP 202");
            assertTrue(resp.getResponse() == null, notificationMethod + " has null body");
            assertTrue(!mcpkitQueried.get(), notificationMethod + " does not query mcpkit DAO");
            assertTrue(!executorCalled.get(), notificationMethod + " does not invoke executor");
        }
    }

    @Test
    void pingReturnsEmptyResult() {
        GatewayHandler handler =
                new GatewayHandler(
                        presenter -> new InvokeInteractor(
                                fakeDao,
                                (s, t, a) -> {
                                    throw new AssertionError("ping must not invoke executor");
                                }, HASHER, presenter));
        InvokeResponse resp =
                handler.handleRequest(
                        rawKey, "{\"jsonrpc\":\"2.0\",\"id\":\"ping-7\",\"method\":\"ping\"}");
        assertTrue("200".equals(resp.getStatusCode()), "ping returns HTTP 200");
        JSONObject json = new JSONObject(resp.getResponse());
        assertTrue("2.0".equals(json.getString("jsonrpc")), "ping jsonrpc is 2.0");
        assertTrue("ping-7".equals(json.getString("id")), "ping echoes string id");
        assertTrue(json.getJSONObject("result").isEmpty(), "ping returns empty result object");
    }

    @Test
    void unknownMethodReturnsMinus32601() {
        GatewayHandler handler =
                new GatewayHandler(
                        presenter -> new InvokeInteractor(
                                fakeDao,
                                (s, t, a) -> {
                                    throw new AssertionError(
                                            "unknown method must not invoke executor");
                                }, HASHER, presenter));
        InvokeResponse resp =
                handler.handleRequest(
                        rawKey, "{\"jsonrpc\":\"2.0\",\"id\":77,\"method\":\"resources/list\"}");
        assertRpcError(resp, 77, -32601, "resources/list");
    }

    @Test
    void routesToMatchingServerAndPassesResultThrough() {
        McpServer expectedServer = githubServer;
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

        GatewayHandler handler = new GatewayHandler(presenter -> new InvokeInteractor(fakeDao, fakeExecutor, HASHER, presenter));
        String request =
                "{\"jsonrpc\":\"2.0\",\"id\":42,\"method\":\"tools/call\","
                        + "\"params\":{\"name\":\"search_issues\",\"arguments\":{\"q\":\"bug\"}}}";
        InvokeResponse invokeResponse = handler.handleRequest(rawKey, request);

        assertTrue("200".equals(invokeResponse.getStatusCode()), "tools/call returns HTTP 200");
        assertTrue(capturedServer.get() == expectedServer, "routes to githubServer owning search_issues");
        assertTrue("search_issues".equals(capturedTool.get()), "passes toolName to executor");
        assertTrue("bug".equals(capturedArgs.get().get("q")), "passes arguments to executor");

        JSONObject response = new JSONObject(invokeResponse.getResponse());
        assertTrue("2.0".equals(response.getString("jsonrpc")), "jsonrpc version is 2.0");
        assertTrue(response.getInt("id") == 42, "echoes request id");

        JSONObject result = response.getJSONObject("result");
        assertTrue(result.similar(new JSONObject(downstreamResultJson)), "result is passed through as-is");
        JSONArray content = result.getJSONArray("content");
        assertTrue(content.length() == 2, "preserves multi-part content");
        assertTrue("image".equals(content.getJSONObject(1).getString("type")), "preserves image item");
    }

    @Test
    void duplicateToolNamePicksFirstMatchingServer() {
        McpServer firstServer = weatherServer;
        AtomicReference<McpServer> capturedServer = new AtomicReference<>();
        McpToolExecutor fakeExecutor =
                (server, toolName, arguments) -> {
                    capturedServer.set(server);
                    return new ToolCallResult("{\"content\":[{\"type\":\"text\",\"text\":\"pong\"}]}");
                };

        GatewayHandler handler = new GatewayHandler(presenter -> new InvokeInteractor(fakeDao, fakeExecutor, HASHER, presenter));
        String request =
                "{\"jsonrpc\":\"2.0\",\"id\":2,\"method\":\"tools/call\","
                        + "\"params\":{\"name\":\"shared_ping\"}}";
        InvokeResponse resp = handler.handleRequest(rawKey, request);

        assertTrue(
                "200".equals(resp.getStatusCode())
                        && new JSONObject(resp.getResponse()).has("result"),
                "shared_ping succeeds");
        assertTrue(capturedServer.get() == firstServer, "colliding tool name routes to first server");
    }

    @Test
    void unknownToolReturnsMinus32602WithoutCallingExecutor() {
        AtomicBoolean called = new AtomicBoolean(false);
        McpToolExecutor fakeExecutor =
                (server, toolName, arguments) -> {
                    called.set(true);
                    return new ToolCallResult("{\"content\":[]}");
                };

        GatewayHandler handler = new GatewayHandler(presenter -> new InvokeInteractor(fakeDao, fakeExecutor, HASHER, presenter));
        String request =
                "{\"jsonrpc\":\"2.0\",\"id\":9,\"method\":\"tools/call\","
                        + "\"params\":{\"name\":\"not_in_mcpkit\",\"arguments\":{}}}";
        InvokeResponse resp = handler.handleRequest(rawKey, request);

        assertRpcError(resp, 9, -32602, "Unknown tool: not_in_mcpkit");
        assertTrue(!called.get(), "executor is not invoked when tool is absent from user's mcpkit");
    }

    @Test
    void downstreamIsErrorPassedThroughWith200() {
        String errorResultJson =
                "{\"content\":[{\"type\":\"text\",\"text\":\"Invalid city name\"}],\"isError\":true}";
        McpToolExecutor fakeExecutor =
                (server, toolName, arguments) -> new ToolCallResult(errorResultJson);

        GatewayHandler handler = new GatewayHandler(presenter -> new InvokeInteractor(fakeDao, fakeExecutor, HASHER, presenter));
        String request =
                "{\"jsonrpc\":\"2.0\",\"id\":\"req-err\",\"method\":\"tools/call\","
                        + "\"params\":{\"name\":\"get_forecast\",\"arguments\":{\"city\":\"\"}}}";
        InvokeResponse invokeResponse = handler.handleRequest(rawKey, request);

        assertTrue("200".equals(invokeResponse.getStatusCode()), "downstream isError:true returns HTTP 200");
        JSONObject response = new JSONObject(invokeResponse.getResponse());
        assertTrue(!response.has("error"), "downstream isError:true is not wrapped as JSON-RPC error");
        assertTrue("req-err".equals(response.getString("id")), "echoes string id");
        assertTrue(
                response.getJSONObject("result").similar(new JSONObject(errorResultJson)),
                "isError:true result payload is preserved verbatim");
    }

    @Test
    void executorFailuresAndUnexpectedExceptionMapToMinus32603() {
        String request =
                "{\"jsonrpc\":\"2.0\",\"id\":11,\"method\":\"tools/call\","
                        + "\"params\":{\"name\":\"get_forecast\",\"arguments\":{\"city\":\"Toronto\"}}}";

        // UNAVAILABLE -> -32603 with fixed message and no downstream URL leaked
        GatewayHandler handler502 =
                new GatewayHandler(
                        presenter -> new InvokeInteractor(
                                fakeDao,
                                (s, t, a) -> {
                                    throw new ToolExecutionException(
                                            "Connect failed to https://weather.example.com/mcp?secret=1",
                                            ToolFailure.UNAVAILABLE);
                                }, HASHER, presenter));
        InvokeResponse resp502 = handler502.handleRequest(rawKey, request);
        assertRpcError(resp502, 11, -32603, "Downstream MCP server unavailable");
        assertTrue(
                !resp502.getResponse().contains("weather.example.com")
                        && !resp502.getResponse().contains("secret=1"),
                "502 RPC error hides downstream URL");

        // TIMEOUT -> -32603 with fixed timeout message and no downstream URL leaked
        GatewayHandler handler504 =
                new GatewayHandler(
                        presenter -> new InvokeInteractor(
                                fakeDao,
                                (s, t, a) -> {
                                    throw new ToolExecutionException(
                                            "Read timed out on https://weather.example.com/mcp",
                                            ToolFailure.TIMEOUT);
                                }, HASHER, presenter));
        InvokeResponse resp504 = handler504.handleRequest(rawKey, request);
        assertRpcError(resp504, 11, -32603, "Downstream MCP server timed out");
        assertTrue(
                !resp504.getResponse().contains("weather.example.com"),
                "504 RPC error hides downstream URL");

        // Unexpected RuntimeException -> -32603 Internal error
        GatewayHandler handlerCrash =
                new GatewayHandler(
                        presenter -> new InvokeInteractor(
                                fakeDao,
                                (s, t, a) -> {
                                    throw new IllegalStateException(
                                            "sensitive internal stack message");
                                }, HASHER, presenter));
        InvokeResponse respCrash = handlerCrash.handleRequest(rawKey, request);
        assertRpcError(respCrash, 11, -32603, "Internal error");
        assertTrue(
                !respCrash.getResponse().contains("sensitive"),
                "unexpected exception details are not leaked");
    }

    private static void assertRpcError(
            InvokeResponse resp, Object expectedId, int expectedCode, String expectedMsgSubstring) {
        assertTrue("200".equals(resp.getStatusCode()), "JSON-RPC errors return HTTP 200");
        JSONObject json = new JSONObject(resp.getResponse());
        assertTrue("2.0".equals(json.getString("jsonrpc")), "JSON-RPC error has jsonrpc=2.0");
        assertTrue(json.has("id"), "JSON-RPC error includes id member");
        if (expectedId == JSONObject.NULL) {
            assertTrue(json.isNull("id"), "JSON-RPC error echoes null id");
        } else {
            assertTrue(expectedId.equals(json.get("id")), "JSON-RPC error echoes original id");
        }
        assertTrue(!json.has("result"), "JSON-RPC error omits result");
        JSONObject err = json.getJSONObject("error");
        assertTrue(err.getInt("code") == expectedCode, "JSON-RPC error code is " + expectedCode);
        String msg = err.getString("message");
        assertTrue(!msg.isBlank(), "JSON-RPC error message is non-blank");
        if (expectedMsgSubstring != null) {
            assertTrue(
                    msg.contains(expectedMsgSubstring),
                    "JSON-RPC error message contains '" + expectedMsgSubstring + "', got: " + msg);
        }
    }

    private static final class RecordingBoundary implements InvokeOutputBoundary {
        private String outcome;

        @Override
        public void prepareAuthorized() {
            this.outcome = "authorized";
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
