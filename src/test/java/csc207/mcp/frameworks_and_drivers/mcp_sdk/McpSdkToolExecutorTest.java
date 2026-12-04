package csc207.mcp.frameworks_and_drivers.mcp_sdk;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import csc207.mcp.entity.McpServer;
import csc207.mcp.use_case.invoke.ToolCallResult;
import csc207.mcp.use_case.invoke.ToolExecutionException;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Standalone checks for {@link McpSdkToolExecutor} URL splitting, Streamable HTTP invocation,
 * {@code isError} pass-through, connection failure (502), protocol failure (502), and timeout
 * (504) against a local JDK {@link HttpServer} fake MCP server.
 */
public final class McpSdkToolExecutorTest {
    private static int checks;

    private McpSdkToolExecutorTest() {}

    public static void main(String[] args) throws Exception {
        testSplitUrl();
        testSuccessAndIsErrorAndProtocolErrorsAgainstFakeServer();
        testConnectionFailureMapsTo502();
        testInvalidUrlDoesNotLeakSecrets();
        testTimeoutMapsTo504();

        System.out.println("McpSdkToolExecutor checks passed: " + checks);
    }

    private static void testSplitUrl() {
        McpSdkToolExecutor.SplitUrl basic = McpSdkToolExecutor.splitUrl("https://x.com/mcp");
        check("https://x.com".equals(basic.baseUrl()), "basic baseUrl");
        check("/mcp".equals(basic.endpoint()), "basic endpoint");

        McpSdkToolExecutor.SplitUrl withQuery =
                McpSdkToolExecutor.splitUrl("https://x.com/v1/mcp?token=abc%20123&mode=fast");
        check("https://x.com".equals(withQuery.baseUrl()), "query baseUrl");
        check(
                "/v1/mcp?token=abc%20123&mode=fast".equals(withQuery.endpoint()),
                "query preserved in endpoint");

        McpSdkToolExecutor.SplitUrl withPort =
                McpSdkToolExecutor.splitUrl("http://127.0.0.1:8088/custom/endpoint");
        check("http://127.0.0.1:8088".equals(withPort.baseUrl()), "port preserved in baseUrl");
        check("/custom/endpoint".equals(withPort.endpoint()), "nested path preserved in endpoint");

        McpSdkToolExecutor.SplitUrl rootNoSlash = McpSdkToolExecutor.splitUrl("https://x.com");
        check("https://x.com".equals(rootNoSlash.baseUrl()), "root baseUrl");
        check("/".equals(rootNoSlash.endpoint()), "empty path normalized to /");

        McpSdkToolExecutor.SplitUrl rootWithQuery =
                McpSdkToolExecutor.splitUrl("https://x.com?key=1");
        check("https://x.com".equals(rootWithQuery.baseUrl()), "root+query baseUrl");
        check("/?key=1".equals(rootWithQuery.endpoint()), "empty path with query normalized");

        expectIllegalArgument(() -> McpSdkToolExecutor.splitUrl(null), "null url rejected");
        expectIllegalArgument(() -> McpSdkToolExecutor.splitUrl("   "), "blank url rejected");
        expectIllegalArgument(
                () -> McpSdkToolExecutor.splitUrl("ftp://x.com/mcp"), "non-http scheme rejected");
        expectIllegalArgument(
                () -> McpSdkToolExecutor.splitUrl("/relative/mcp"), "relative url rejected");
    }

    private static void testSuccessAndIsErrorAndProtocolErrorsAgainstFakeServer()
            throws Exception {
        List<String> observedMethods = new CopyOnWriteArrayList<>();
        AtomicReference<String> observedRawQuery = new AtomicReference<>();
        AtomicReference<JSONObject> lastCallParams = new AtomicReference<>();
        AtomicReference<ToolCallResponder> responderRef = new AtomicReference<>();

        ExecutorService serverPool = Executors.newCachedThreadPool();
        HttpServer fakeServer = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        fakeServer.setExecutor(serverPool);
        fakeServer.createContext(
                "/custom/mcp",
                exchange ->
                        handleMcpExchange(
                                exchange,
                                observedMethods,
                                observedRawQuery,
                                lastCallParams,
                                responderRef.get()));
        fakeServer.start();

        try (McpSdkToolExecutor executor = new McpSdkToolExecutor(Duration.ofSeconds(5))) {
            int port = fakeServer.getAddress().getPort();
            McpServer server =
                    new McpServer(
                            "FakeMcp",
                            "Local fake MCP server",
                            "m-fake",
                            "http://127.0.0.1:" + port + "/custom/mcp?tenant=csc207&v=2");

            // 1. Successful multi-part tools/call
            responderRef.set(
                    (id, params) -> {
                        JSONArray content = new JSONArray();
                        content.put(
                                new JSONObject()
                                        .put("type", "text")
                                        .put("text", "Sunny in Toronto"));
                        content.put(
                                new JSONObject()
                                        .put("type", "image")
                                        .put("data", "aW1n")
                                        .put("mimeType", "image/png"));
                        JSONObject result =
                                new JSONObject()
                                        .put("content", content)
                                        .put("isError", false)
                                        .put("structuredContent", new JSONObject().put("tempC", 21));
                        return jsonRpcResult(id, result);
                    });

            ToolCallResult okResult =
                    executor.execute(server, "get_weather", Map.of("city", "Toronto", "days", 3));
            check(
                    "tenant=csc207&v=2".equals(observedRawQuery.get()),
                    "endpoint query string is sent to downstream server");
            check(
                    observedMethods.contains("initialize")
                            && observedMethods.contains("notifications/initialized")
                            && observedMethods.contains("tools/call"),
                    "client performs initialize, notifications/initialized, and tools/call");
            check(
                    "get_weather".equals(lastCallParams.get().getString("name")),
                    "downstream receives tool name");
            check(
                    "Toronto"
                            .equals(
                                    lastCallParams
                                            .get()
                                            .getJSONObject("arguments")
                                            .getString("city")),
                    "downstream receives tool arguments");

            JSONObject okJson = new JSONObject(okResult.resultJson());
            check(!okJson.optBoolean("isError", true), "ok result has isError=false");
            check(okJson.getJSONArray("content").length() == 2, "ok result preserves 2 content items");
            check(
                    "Sunny in Toronto"
                            .equals(
                                    okJson.getJSONArray("content")
                                            .getJSONObject(0)
                                            .getString("text")),
                    "ok result preserves text content");
            check(
                    okJson.getJSONObject("structuredContent").getInt("tempC") == 21,
                    "ok result preserves structuredContent");

            // 2. Downstream tool reports isError: true -> returned normally (NOT thrown)
            responderRef.set(
                    (id, params) -> {
                        JSONArray content =
                                new JSONArray()
                                        .put(
                                                new JSONObject()
                                                        .put("type", "text")
                                                        .put("text", "Unknown city: Atlantis"));
                        JSONObject result =
                                new JSONObject().put("content", content).put("isError", true);
                        return jsonRpcResult(id, result);
                    });

            ToolCallResult toolErrorResult =
                    executor.execute(server, "get_weather", Map.of("city", "Atlantis"));
            JSONObject toolErrorJson = new JSONObject(toolErrorResult.resultJson());
            check(toolErrorJson.getBoolean("isError"), "isError:true is preserved in ToolCallResult");
            check(
                    "Unknown city: Atlantis"
                            .equals(
                                    toolErrorJson
                                            .getJSONArray("content")
                                            .getJSONObject(0)
                                            .getString("text")),
                    "isError:true preserves error text for caller AI");

            // 3. Downstream returns JSON-RPC protocol error -> ToolExecutionException("502")
            responderRef.set(
                    (id, params) -> {
                        JSONObject err =
                                new JSONObject()
                                        .put("code", -32602)
                                        .put("message", "Invalid params");
                        return new JSONObject()
                                .put("jsonrpc", "2.0")
                                .put("id", id)
                                .put("error", err);
                    });

            try {
                executor.execute(server, "get_weather", Map.of());
                throw new AssertionError("Expected ToolExecutionException for JSON-RPC error");
            } catch (ToolExecutionException e) {
                check("502".equals(e.getStatusCode()), "JSON-RPC error maps to 502");
                check(McpSdkToolExecutor.UNAVAILABLE_MESSAGE.equals(e.getMessage()),
                        "JSON-RPC error detail is not exposed to the client");
            }
        } finally {
            fakeServer.stop(0);
            serverPool.shutdownNow();
        }
    }

    private static void testConnectionFailureMapsTo502() throws IOException {
        int closedPort;
        try (ServerSocket socket = new ServerSocket(0)) {
            closedPort = socket.getLocalPort();
        }

        McpServer unreachable =
                new McpServer(
                        "DeadServer",
                        "Unreachable MCP server",
                        "m-dead",
                        "http://127.0.0.1:" + closedPort + "/mcp");

        try (McpSdkToolExecutor executor = new McpSdkToolExecutor(Duration.ofSeconds(3))) {
            executor.execute(unreachable, "ping", Map.of());
            throw new AssertionError("Expected ToolExecutionException when connection fails");
        } catch (ToolExecutionException e) {
            check("502".equals(e.getStatusCode()), "connection failure maps to 502");
            check(McpSdkToolExecutor.UNAVAILABLE_MESSAGE.equals(e.getMessage()),
                    "connection failure message is fixed and hides the URL");
        }
    }

    private static void testInvalidUrlDoesNotLeakSecrets() {
        McpServer badUrl =
                new McpServer(
                        "BadUrl",
                        "Misconfigured MCP server",
                        "m-bad",
                        "ftp://secret-host.example.com/mcp?token=top-secret");
        try (McpSdkToolExecutor executor = new McpSdkToolExecutor(Duration.ofSeconds(3))) {
            executor.execute(badUrl, "ping", Map.of());
            throw new AssertionError("Expected ToolExecutionException for invalid URL");
        } catch (ToolExecutionException e) {
            check("502".equals(e.getStatusCode()), "invalid URL maps to 502");
            check(McpSdkToolExecutor.UNAVAILABLE_MESSAGE.equals(e.getMessage()),
                    "invalid URL message is fixed");
            check(!e.getMessage().contains("top-secret") && !e.getMessage().contains("secret-host"),
                    "invalid URL message does not leak the URL or its token");
        }
    }

    private static void testTimeoutMapsTo504() throws Exception {
        CountDownLatch releaseSlowHandler = new CountDownLatch(1);
        ExecutorService serverPool = Executors.newCachedThreadPool();
        HttpServer slowServer = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        slowServer.setExecutor(serverPool);
        slowServer.createContext(
                "/mcp",
                exchange ->
                        handleMcpExchange(
                                exchange,
                                new CopyOnWriteArrayList<>(),
                                new AtomicReference<>(),
                                new AtomicReference<>(),
                                (id, params) -> {
                                    releaseSlowHandler.await(5, TimeUnit.SECONDS);
                                    JSONObject result =
                                            new JSONObject()
                                                    .put("content", new JSONArray())
                                                    .put("isError", false);
                                    return jsonRpcResult(id, result);
                                }));
        slowServer.start();

        try (McpSdkToolExecutor executor = new McpSdkToolExecutor(Duration.ofMillis(300))) {
            int port = slowServer.getAddress().getPort();
            McpServer server =
                    new McpServer(
                            "SlowServer",
                            "Slow MCP server",
                            "m-slow",
                            "http://127.0.0.1:" + port + "/mcp");
            try {
                executor.execute(server, "slow_tool", Map.of());
                throw new AssertionError("Expected ToolExecutionException on timeout");
            } catch (ToolExecutionException e) {
                check("504".equals(e.getStatusCode()), "timeout maps to 504, got " + e.getStatusCode());
                check(McpSdkToolExecutor.TIMEOUT_MESSAGE.equals(e.getMessage()),
                        "timeout message is fixed");
            }
        } finally {
            releaseSlowHandler.countDown();
            slowServer.stop(0);
            serverPool.shutdownNow();
        }
    }

    private static void handleMcpExchange(
            HttpExchange exchange,
            List<String> observedMethods,
            AtomicReference<String> observedRawQuery,
            AtomicReference<JSONObject> lastCallParams,
            ToolCallResponder toolCallResponder)
            throws IOException {
        try {
            observedRawQuery.set(exchange.getRequestURI().getRawQuery());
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
                                ? params.optString("protocolVersion", "2025-03-26")
                                : "2025-03-26";
                JSONObject initResult =
                        new JSONObject()
                                .put("protocolVersion", protocolVersion)
                                .put("capabilities", new JSONObject().put("tools", new JSONObject()))
                                .put(
                                        "serverInfo",
                                        new JSONObject()
                                                .put("name", "fake-mcp-server")
                                                .put("version", "1.0.0"));
                writeJson(exchange, 200, jsonRpcResult(id, initResult));
                return;
            }

            if ("notifications/initialized".equals(method)) {
                exchange.sendResponseHeaders(202, -1);
                return;
            }

            if ("tools/call".equals(method)) {
                Object id = rpc.get("id");
                JSONObject params = rpc.optJSONObject("params");
                lastCallParams.set(params);
                JSONObject response = toolCallResponder.respond(id, params);
                writeJson(exchange, 200, response);
                return;
            }

            exchange.sendResponseHeaders(400, -1);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } finally {
            exchange.close();
        }
    }

    private static JSONObject jsonRpcResult(Object id, JSONObject result) {
        return new JSONObject().put("jsonrpc", "2.0").put("id", id).put("result", result);
    }

    private static void writeJson(HttpExchange exchange, int status, JSONObject body)
            throws IOException {
        byte[] bytes = body.toString().getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json");
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream out = exchange.getResponseBody()) {
            out.write(bytes);
        }
    }

    private static void expectIllegalArgument(Runnable runnable, String message) {
        try {
            runnable.run();
            throw new AssertionError(message);
        } catch (IllegalArgumentException expected) {
            checks++;
        }
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
        checks++;
    }

    @FunctionalInterface
    private interface ToolCallResponder {
        JSONObject respond(Object id, JSONObject params) throws InterruptedException;
    }
}
