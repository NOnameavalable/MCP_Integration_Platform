package csc207.mcp.use_case.invoke;

import csc207.mcp.entity.ApiKey;
import csc207.mcp.entity.McpServer;
import csc207.mcp.entity.Tool;
import csc207.mcp.interface_adapter.invoke.InvokePresenter;
import csc207.mcp.interface_adapter.invoke.InvokeResponse;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Standalone checks for {@link InvokeInteractor} and {@link InvokePresenter}: authentication,
 * MCP handshake ({@code initialize}, notifications, {@code ping}), {@code tools/call} routing and
 * result pass-through, and JSON-RPC 2.0 error formatting.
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

        testInvalidAndRevokedApiKeysReturn401(revokedRawKey, fakeDao);
        testParseErrorReturnsMinus32700WithNullId(rawKey, fakeDao);
        testInvalidRequestReturnsMinus32600AndEchoesId(rawKey, fakeDao);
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

    private static void testInvalidAndRevokedApiKeysReturn401(
            String revokedRawKey, InvokeDataAccessInterface fakeDao) {
        McpToolExecutor unused =
                (s, t, a) -> {
                    throw new AssertionError("Executor must not be called for invalid key");
                };
        InvokeInteractor interactor = new InvokeInteractor(fakeDao, unused);
        String validRpc = "{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"ping\"}";

        InvokeResponse unknownResp = runWithPresenter(interactor, "wrong-key", validRpc);
        check("401".equals(unknownResp.getStatusCode()), "unknown API key returns HTTP 401");

        InvokeResponse blankResp = runWithPresenter(interactor, "   ", validRpc);
        check("401".equals(blankResp.getStatusCode()), "blank API key returns HTTP 401");

        InvokeResponse revokedResp = runWithPresenter(interactor, revokedRawKey, validRpc);
        check("401".equals(revokedResp.getStatusCode()), "revoked API key returns HTTP 401");
    }

    private static void testParseErrorReturnsMinus32700WithNullId(
            String rawKey, InvokeDataAccessInterface fakeDao) {
        InvokeInteractor interactor =
                new InvokeInteractor(
                        fakeDao,
                        (s, t, a) -> {
                            throw new AssertionError("Executor must not run on parse error");
                        });

        for (String malformed : List.of("{not valid json", "", "   ", "{\"id\":1} trailing")) {
            InvokeResponse resp = runWithPresenter(interactor, rawKey, malformed);
            assertRpcError(resp, JSONObject.NULL, -32700, null);
        }
    }

    private static void testInvalidRequestReturnsMinus32600AndEchoesId(
            String rawKey, InvokeDataAccessInterface fakeDao) {
        InvokeInteractor interactor =
                new InvokeInteractor(
                        fakeDao,
                        (s, t, a) -> {
                            throw new AssertionError("Executor must not run on invalid request");
                        });

        // Missing method with numeric id
        InvokeResponse missingMethod =
                runWithPresenter(interactor, rawKey, "{\"jsonrpc\":\"2.0\",\"id\":15}");
        assertRpcError(missingMethod, 15, -32600, null);

        // Missing both method and id -> still Invalid Request (not treated as notification)
        InvokeResponse emptyObject =
                runWithPresenter(interactor, rawKey, "{\"jsonrpc\":\"2.0\"}");
        assertRpcError(emptyObject, JSONObject.NULL, -32600, null);

        // Non-object JSON literal
        InvokeResponse arrayBody = runWithPresenter(interactor, rawKey, "[1,2,3]");
        assertRpcError(arrayBody, JSONObject.NULL, -32600, null);

        // tools/call missing params
        InvokeResponse missingParams =
                runWithPresenter(
                        interactor,
                        rawKey,
                        "{\"jsonrpc\":\"2.0\",\"id\":\"req-1\",\"method\":\"tools/call\"}");
        assertRpcError(missingParams, "req-1", -32600, null);

        // tools/call missing params.name
        InvokeResponse missingToolName =
                runWithPresenter(
                        interactor,
                        rawKey,
                        "{\"jsonrpc\":\"2.0\",\"id\":16,\"method\":\"tools/call\",\"params\":{}}");
        assertRpcError(missingToolName, 16, -32600, null);
    }

    private static void testInitializeReturnsServerInfoAndCapabilities(
            String rawKey, InvokeDataAccessInterface fakeDao) {
        InvokeInteractor interactor =
                new InvokeInteractor(
                        fakeDao,
                        (s, t, a) -> {
                            throw new AssertionError("initialize must not invoke executor");
                        });
        String req =
                "{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"initialize\","
                        + "\"params\":{\"protocolVersion\":\"2024-11-05\"}}";
        InvokeResponse resp = runWithPresenter(interactor, rawKey, req);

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

        InvokeInteractor interactor =
                new InvokeInteractor(
                        strictDao,
                        (s, t, a) -> {
                            executorCalled.set(true);
                            throw new AssertionError("Notifications must not invoke executor");
                        });

        for (String notificationMethod :
                List.of("notifications/initialized", "notifications/cancelled")) {
            InvokeResponse resp =
                    runWithPresenter(
                            interactor,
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
        InvokeInteractor interactor =
                new InvokeInteractor(
                        fakeDao,
                        (s, t, a) -> {
                            throw new AssertionError("ping must not invoke executor");
                        });
        InvokeResponse resp =
                runWithPresenter(
                        interactor, rawKey, "{\"jsonrpc\":\"2.0\",\"id\":\"ping-7\",\"method\":\"ping\"}");
        check("200".equals(resp.getStatusCode()), "ping returns HTTP 200");
        JSONObject json = new JSONObject(resp.getResponse());
        check("2.0".equals(json.getString("jsonrpc")), "ping jsonrpc is 2.0");
        check("ping-7".equals(json.getString("id")), "ping echoes string id");
        check(json.getJSONObject("result").isEmpty(), "ping returns empty result object");
    }

    private static void testUnknownMethodReturnsMinus32601(
            String rawKey, InvokeDataAccessInterface fakeDao) {
        InvokeInteractor interactor =
                new InvokeInteractor(
                        fakeDao,
                        (s, t, a) -> {
                            throw new AssertionError("unknown method must not invoke executor");
                        });
        InvokeResponse resp =
                runWithPresenter(
                        interactor, rawKey, "{\"jsonrpc\":\"2.0\",\"id\":77,\"method\":\"resources/list\"}");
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

        InvokeInteractor interactor = new InvokeInteractor(fakeDao, fakeExecutor);
        String request =
                "{\"jsonrpc\":\"2.0\",\"id\":42,\"method\":\"tools/call\","
                        + "\"params\":{\"name\":\"search_issues\",\"arguments\":{\"q\":\"bug\"}}}";
        InvokeResponse invokeResponse = runWithPresenter(interactor, rawKey, request);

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

        InvokeInteractor interactor = new InvokeInteractor(fakeDao, fakeExecutor);
        String request =
                "{\"jsonrpc\":\"2.0\",\"id\":2,\"method\":\"tools/call\","
                        + "\"params\":{\"name\":\"shared_ping\"}}";
        InvokeResponse resp = runWithPresenter(interactor, rawKey, request);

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

        InvokeInteractor interactor = new InvokeInteractor(fakeDao, fakeExecutor);
        String request =
                "{\"jsonrpc\":\"2.0\",\"id\":9,\"method\":\"tools/call\","
                        + "\"params\":{\"name\":\"not_in_mcpkit\",\"arguments\":{}}}";
        InvokeResponse resp = runWithPresenter(interactor, rawKey, request);

        assertRpcError(resp, 9, -32602, "Unknown tool: not_in_mcpkit");
        check(!called.get(), "executor is not invoked when tool is absent from user's mcpkit");
    }

    private static void testDownstreamIsErrorPassedThroughWith200(
            String rawKey, InvokeDataAccessInterface fakeDao) {
        String errorResultJson =
                "{\"content\":[{\"type\":\"text\",\"text\":\"Invalid city name\"}],\"isError\":true}";
        McpToolExecutor fakeExecutor =
                (server, toolName, arguments) -> new ToolCallResult(errorResultJson);

        InvokeInteractor interactor = new InvokeInteractor(fakeDao, fakeExecutor);
        String request =
                "{\"jsonrpc\":\"2.0\",\"id\":\"req-err\",\"method\":\"tools/call\","
                        + "\"params\":{\"name\":\"get_forecast\",\"arguments\":{\"city\":\"\"}}}";
        InvokeResponse invokeResponse = runWithPresenter(interactor, rawKey, request);

        check("200".equals(invokeResponse.getStatusCode()), "downstream isError:true returns HTTP 200");
        JSONObject response = new JSONObject(invokeResponse.getResponse());
        check(!response.has("error"), "downstream isError:true is not wrapped as JSON-RPC error");
        check("req-err".equals(response.getString("id")), "echoes string id");
        check(
                response.getJSONObject("result").similar(new JSONObject(errorResultJson)),
                "isError:true result payload is preserved verbatim");
    }

    private static void testExecutorFailuresAndUnexpectedExceptionMapping(
            String rawKey, InvokeDataAccessInterface fakeDao) {
        testExecutorFailuresAndUnexpectedExceptionMapToMinus32603(rawKey, fakeDao);
    }

    private static void testExecutorFailuresAndUnexpectedExceptionMapToMinus32603(
            String rawKey, InvokeDataAccessInterface fakeDao) {
        String request =
                "{\"jsonrpc\":\"2.0\",\"id\":11,\"method\":\"tools/call\","
                        + "\"params\":{\"name\":\"get_forecast\",\"arguments\":{\"city\":\"Toronto\"}}}";

        // 502 -> -32603 with fixed message and no downstream URL leaked
        InvokeInteractor interactor502 =
                new InvokeInteractor(
                        fakeDao,
                        (s, t, a) -> {
                            throw new ToolExecutionException(
                                    "Connect failed to https://weather.example.com/mcp?secret=1",
                                    "502");
                        });
        InvokeResponse resp502 = runWithPresenter(interactor502, rawKey, request);
        assertRpcError(resp502, 11, -32603, "Downstream MCP server unavailable");
        check(
                !resp502.getResponse().contains("weather.example.com")
                        && !resp502.getResponse().contains("secret=1"),
                "502 RPC error hides downstream URL");

        // 504 -> -32603 with fixed timeout message and no downstream URL leaked
        InvokeInteractor interactor504 =
                new InvokeInteractor(
                        fakeDao,
                        (s, t, a) -> {
                            throw new ToolExecutionException(
                                    "Read timed out on https://weather.example.com/mcp", "504");
                        });
        InvokeResponse resp504 = runWithPresenter(interactor504, rawKey, request);
        assertRpcError(resp504, 11, -32603, "Downstream MCP server timed out");
        check(
                !resp504.getResponse().contains("weather.example.com"),
                "504 RPC error hides downstream URL");

        // Unexpected RuntimeException -> -32603 Internal error
        InvokeInteractor interactorCrash =
                new InvokeInteractor(
                        fakeDao,
                        (s, t, a) -> {
                            throw new IllegalStateException("sensitive internal stack message");
                        });
        InvokeResponse respCrash = runWithPresenter(interactorCrash, rawKey, request);
        assertRpcError(respCrash, 11, -32603, "Internal error");
        check(
                !respCrash.getResponse().contains("sensitive"),
                "unexpected exception details are not leaked");
    }

    private static InvokeResponse runWithPresenter(
            InvokeInteractor interactor, String key, String body) {
        InvokePresenter presenter = new InvokePresenter();
        interactor.execute(new InvokeInputData(key, body), presenter);
        return presenter.getResponse();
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
}
