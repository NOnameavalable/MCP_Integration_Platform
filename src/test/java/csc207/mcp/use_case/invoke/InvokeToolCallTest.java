package csc207.mcp.use_case.invoke;

import csc207.mcp.entity.ApiKey;
import csc207.mcp.entity.McpServer;
import csc207.mcp.entity.Tool;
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
 * Standalone checks for {@link InvokeInteractor} {@code tools/call} routing, result pass-through,
 * and error status mapping.
 */
public final class InvokeToolCallTest {
    private static int checks;

    private InvokeToolCallTest() {}

    public static void main(String[] args) throws Exception {
        String rawKey = "mcp_invoke_test_key";
        byte[] digest =
                MessageDigest.getInstance("SHA-256").digest(rawKey.getBytes(StandardCharsets.UTF_8));
        String keyHash = "sha256$" + Base64.getUrlEncoder().withoutPadding().encodeToString(digest);
        ApiKey apiKey =
                new ApiKey("k1", "u1", keyHash, "mcp_invo", Instant.parse("2026-01-01T00:00:00Z"));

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
                        return keyHash.equals(hash) ? apiKey : null;
                    }

                    @Override
                    public List<McpServer> getMcpkitByUserId(String userId) {
                        return "u1".equals(userId)
                                ? List.of(weatherServer, githubServer)
                                : List.of();
                    }
                };

        testRoutesToMatchingServerAndPassesResultThrough(rawKey, fakeDao, githubServer);
        testDuplicateToolNamePicksFirstMatchingServer(rawKey, fakeDao, weatherServer);
        testUnauthorizedToolReturns404WithoutCallingExecutor(rawKey, fakeDao);
        testDownstreamIsErrorPassedThroughWith200(rawKey, fakeDao);
        testExecutorStatusCodeAndUnexpectedExceptionMapping(rawKey, fakeDao);

        System.out.println("Invoke tools/call checks passed: " + checks);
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

        CapturingPresenter presenter = new CapturingPresenter();
        InvokeInteractor interactor = new InvokeInteractor(fakeDao, fakeExecutor);
        String request =
                "{\"jsonrpc\":\"2.0\",\"id\":42,\"method\":\"tools/call\","
                        + "\"params\":{\"name\":\"search_issues\",\"arguments\":{\"q\":\"bug\"}}}";
        interactor.execute(new InvokeInputData(rawKey, request), presenter);

        check(presenter.succeeded, "tools/call succeeds");
        check("200".equals(presenter.statusCode), "tools/call returns HTTP 200");
        check(capturedServer.get() == expectedServer, "routes to githubServer owning search_issues");
        check("search_issues".equals(capturedTool.get()), "passes toolName to executor");
        check("bug".equals(capturedArgs.get().get("q")), "passes arguments to executor");

        JSONObject response = new JSONObject(presenter.body);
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

        CapturingPresenter presenter = new CapturingPresenter();
        InvokeInteractor interactor = new InvokeInteractor(fakeDao, fakeExecutor);
        String request =
                "{\"jsonrpc\":\"2.0\",\"id\":2,\"method\":\"tools/call\","
                        + "\"params\":{\"name\":\"shared_ping\"}}";
        interactor.execute(new InvokeInputData(rawKey, request), presenter);

        check(presenter.succeeded && "200".equals(presenter.statusCode), "shared_ping succeeds");
        check(capturedServer.get() == firstServer, "colliding tool name routes to first server");
    }

    private static void testUnauthorizedToolReturns404WithoutCallingExecutor(
            String rawKey, InvokeDataAccessInterface fakeDao) {
        AtomicBoolean called = new AtomicBoolean(false);
        McpToolExecutor fakeExecutor =
                (server, toolName, arguments) -> {
                    called.set(true);
                    return new ToolCallResult("{\"content\":[]}");
                };

        CapturingPresenter presenter = new CapturingPresenter();
        InvokeInteractor interactor = new InvokeInteractor(fakeDao, fakeExecutor);
        String request =
                "{\"jsonrpc\":\"2.0\",\"id\":9,\"method\":\"tools/call\","
                        + "\"params\":{\"name\":\"not_in_mcpkit\",\"arguments\":{}}}";
        interactor.execute(new InvokeInputData(rawKey, request), presenter);

        check(!presenter.succeeded, "missing tool fails");
        check("404".equals(presenter.statusCode), "missing tool returns 404");
        check(!called.get(), "executor is not invoked when tool is absent from user's mcpkit");
    }

    private static void testDownstreamIsErrorPassedThroughWith200(
            String rawKey, InvokeDataAccessInterface fakeDao) {
        String errorResultJson =
                "{\"content\":[{\"type\":\"text\",\"text\":\"Invalid city name\"}],\"isError\":true}";
        McpToolExecutor fakeExecutor =
                (server, toolName, arguments) -> new ToolCallResult(errorResultJson);

        CapturingPresenter presenter = new CapturingPresenter();
        InvokeInteractor interactor = new InvokeInteractor(fakeDao, fakeExecutor);
        String request =
                "{\"jsonrpc\":\"2.0\",\"id\":\"req-err\",\"method\":\"tools/call\","
                        + "\"params\":{\"name\":\"get_forecast\",\"arguments\":{\"city\":\"\"}}}";
        interactor.execute(new InvokeInputData(rawKey, request), presenter);

        check(presenter.succeeded, "downstream isError:true is treated as normal MCP result");
        check("200".equals(presenter.statusCode), "downstream isError:true returns HTTP 200");
        JSONObject response = new JSONObject(presenter.body);
        check("req-err".equals(response.getString("id")), "echoes string id");
        check(
                response.getJSONObject("result").similar(new JSONObject(errorResultJson)),
                "isError:true result payload is preserved verbatim");
    }

    private static void testExecutorStatusCodeAndUnexpectedExceptionMapping(
            String rawKey, InvokeDataAccessInterface fakeDao) {
        String request =
                "{\"jsonrpc\":\"2.0\",\"id\":11,\"method\":\"tools/call\","
                        + "\"params\":{\"name\":\"get_forecast\",\"arguments\":{\"city\":\"Toronto\"}}}";

        // 502 pass-through
        CapturingPresenter p502 = new CapturingPresenter();
        new InvokeInteractor(
                        fakeDao,
                        (s, t, a) -> {
                            throw new ToolExecutionException("Bad Gateway", "502");
                        })
                .execute(new InvokeInputData(rawKey, request), p502);
        check(!p502.succeeded && "502".equals(p502.statusCode), "propagates 502 from executor");
        check("Bad Gateway".equals(p502.errorMessage), "propagates 502 message");

        // 504 pass-through
        CapturingPresenter p504 = new CapturingPresenter();
        new InvokeInteractor(
                        fakeDao,
                        (s, t, a) -> {
                            throw new ToolExecutionException("Gateway Timeout", "504");
                        })
                .execute(new InvokeInputData(rawKey, request), p504);
        check(!p504.succeeded && "504".equals(p504.statusCode), "propagates 504 from executor");
        check("Gateway Timeout".equals(p504.errorMessage), "propagates 504 message");

        // Unexpected RuntimeException -> 500
        CapturingPresenter p500 = new CapturingPresenter();
        new InvokeInteractor(
                        fakeDao,
                        (s, t, a) -> {
                            throw new IllegalStateException("unexpected crash");
                        })
                .execute(new InvokeInputData(rawKey, request), p500);
        check(!p500.succeeded && "500".equals(p500.statusCode), "maps unexpected exception to 500");
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
        checks++;
    }

    private static final class CapturingPresenter implements InvokeOutputBoundary {
        private boolean succeeded;
        private String statusCode;
        private String body;
        private String errorMessage;

        @Override
        public void prepareSuccessView(String statusCode, String response) {
            this.succeeded = true;
            this.statusCode = statusCode;
            this.body = response;
        }

        @Override
        public void prepareFailView(String statusCode, String errorMessage) {
            this.succeeded = false;
            this.statusCode = statusCode;
            this.errorMessage = errorMessage;
        }
    }
}
