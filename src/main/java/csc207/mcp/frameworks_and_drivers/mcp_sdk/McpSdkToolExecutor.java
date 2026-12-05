package csc207.mcp.frameworks_and_drivers.mcp_sdk;

import csc207.mcp.entity.McpServer;
import csc207.mcp.use_case.invoke.McpToolExecutor;
import csc207.mcp.use_case.invoke.ToolCallResult;
import csc207.mcp.use_case.invoke.ToolExecutionException;
import io.modelcontextprotocol.client.McpClient;
import io.modelcontextprotocol.client.McpSyncClient;
import io.modelcontextprotocol.client.transport.HttpClientStreamableHttpTransport;
import io.modelcontextprotocol.json.McpJsonDefaults;
import io.modelcontextprotocol.json.McpJsonMapper;
import io.modelcontextprotocol.spec.McpSchema;
import io.modelcontextprotocol.spec.ProtocolVersions;
import java.net.SocketTimeoutException;
import java.net.URI;
import java.net.http.HttpRequest;
import java.net.http.HttpTimeoutException;
import java.time.Duration;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.TimeoutException;

/**
 * {@link McpToolExecutor} implementation backed by the official MCP Java SDK over Streamable HTTP.
 *
 * <p>Each {@link #execute(McpServer, String, Map)} call opens a fresh stateless client session,
 * completes the {@code initialize} handshake, invokes {@code tools/call}, serializes the resulting
 * {@link McpSchema.CallToolResult} with the SDK's JSON mapper, and closes the client.
 */
public class McpSdkToolExecutor implements McpToolExecutor, AutoCloseable {
    /** Default per-stage timeout (connect, initialize, and request) when none is specified. */
    public static final Duration DEFAULT_TIMEOUT = Duration.ofSeconds(30);

    /** Client-facing message for 502 failures; never includes the URL or downstream details. */
    static final String UNAVAILABLE_MESSAGE = "Downstream MCP server unavailable";

    /** Client-facing message for 504 failures. */
    static final String TIMEOUT_MESSAGE = "Downstream MCP server timed out";

    private static final System.Logger LOGGER =
            System.getLogger(McpSdkToolExecutor.class.getName());

    private static final List<String> SUPPORTED_PROTOCOL_VERSIONS =
            List.of(
                    ProtocolVersions.MCP_2024_11_05,
                    ProtocolVersions.MCP_2025_03_26,
                    ProtocolVersions.MCP_2025_06_18,
                    ProtocolVersions.MCP_2025_11_25);

    private final Duration timeout;

    /** Creates an executor with the {@link #DEFAULT_TIMEOUT} of 30 seconds. */
    public McpSdkToolExecutor() {
        this(DEFAULT_TIMEOUT);
    }

    /**
     * Creates an executor with a custom request and handshake timeout.
     *
     * @param timeout positive timeout duration applied to connect, initialize, and tool call stages
     */
    public McpSdkToolExecutor(Duration timeout) {
        Objects.requireNonNull(timeout, "timeout must not be null");
        if (timeout.isZero() || timeout.isNegative()) {
            throw new IllegalArgumentException("timeout must be positive: " + timeout);
        }
        this.timeout = timeout;
    }

    /** Returns the configured timeout duration. */
    public Duration getTimeout() {
        return timeout;
    }

    @Override
    public ToolCallResult execute(
            McpServer server, String toolName, Map<String, Object> arguments)
            throws ToolExecutionException {
        Objects.requireNonNull(server, "server must not be null");
        Objects.requireNonNull(toolName, "toolName must not be null");
        Map<String, Object> safeArguments = (arguments == null) ? Map.of() : arguments;

        final SplitUrl split;
        try {
            split = splitUrl(server.getUrl());
        } catch (IllegalArgumentException e) {
            // The URL may carry secrets (e.g. a token query), so it is only logged by server id.
            LOGGER.log(System.Logger.Level.WARNING,
                    "Invalid URL configured for MCP server " + server.getMcpId(), e);
            throw new ToolExecutionException(UNAVAILABLE_MESSAGE, "502", e);
        }

        McpJsonMapper jsonMapper = McpJsonDefaults.getMapper();
        HttpClientStreamableHttpTransport transport =
                HttpClientStreamableHttpTransport.builder(split.baseUrl())
                        .endpoint(split.endpoint())
                        .connectTimeout(timeout)
                        .requestBuilder(HttpRequest.newBuilder().timeout(timeout))
                        .jsonMapper(jsonMapper)
                        .openConnectionOnStartup(false)
                        .supportedProtocolVersions(SUPPORTED_PROTOCOL_VERSIONS)
                        .build();

        McpSyncClient client =
                McpClient.sync(transport)
                        .initializationTimeout(timeout)
                        .requestTimeout(timeout)
                        .clientInfo(
                                McpSchema.Implementation.builder("mcp-relay-gateway", "1.0.0")
                                        .build())
                        .build();
        try {
            client.initialize();
            McpSchema.CallToolResult result =
                    client.callTool(
                            McpSchema.CallToolRequest.builder(toolName)
                                    .arguments(safeArguments)
                                    .build());
            if (result == null) {
                LOGGER.log(System.Logger.Level.WARNING,
                        "MCP server " + server.getMcpId() + " returned an empty result for tool "
                                + toolName);
                throw new ToolExecutionException(UNAVAILABLE_MESSAGE, "502");
            }
            String resultJson = jsonMapper.writeValueAsString(result);
            return new ToolCallResult(resultJson, Boolean.TRUE.equals(result.isError()));
        } catch (ToolExecutionException e) {
            throw e;
        } catch (Exception e) {
            boolean timedOut = isTimeoutException(e);
            // Details stay in the server log; the client only sees a fixed message.
            LOGGER.log(System.Logger.Level.WARNING,
                    (timedOut ? "Timed out" : "Failed") + " calling tool " + toolName
                            + " on MCP server " + server.getMcpId() + ": " + describeException(e),
                    e);
            if (timedOut) {
                throw new ToolExecutionException(TIMEOUT_MESSAGE, "504", e);
            }
            throw new ToolExecutionException(UNAVAILABLE_MESSAGE, "502", e);
        } finally {
            closeQuietly(client);
        }
    }

    /**
     * Splits a full MCP server HTTP(S) URL into a base origin ({@code scheme://authority}) and an
     * endpoint path (including any query string).
     *
     * <p>For example, {@code https://x.com/mcp?token=1} splits into base {@code https://x.com} and
     * endpoint {@code /mcp?token=1}. An empty path is normalized to {@code /}.
     *
     * @param rawUrl full downstream server URL
     * @return split base URL and relative endpoint
     * @throws IllegalArgumentException if {@code rawUrl} is blank, malformed, or not HTTP(S)
     */
    public static SplitUrl splitUrl(String rawUrl) {
        if (rawUrl == null || rawUrl.isBlank()) {
            throw new IllegalArgumentException("MCP server URL must not be blank");
        }
        final URI uri;
        try {
            uri = URI.create(rawUrl.trim());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Malformed MCP server URL: " + rawUrl, e);
        }

        String scheme = uri.getScheme();
        if (scheme == null) {
            throw new IllegalArgumentException("MCP server URL is missing scheme: " + rawUrl);
        }
        String normalizedScheme = scheme.toLowerCase(Locale.ROOT);
        if (!"http".equals(normalizedScheme) && !"https".equals(normalizedScheme)) {
            throw new IllegalArgumentException(
                    "MCP server URL must use http or https scheme: " + rawUrl);
        }

        String authority = uri.getRawAuthority();
        String host = uri.getHost();
        if (authority == null || authority.isBlank() || host == null || host.isBlank()) {
            throw new IllegalArgumentException("MCP server URL must include a host: " + rawUrl);
        }

        String baseUrl = normalizedScheme + "://" + authority;
        String rawPath = uri.getRawPath();
        String path = (rawPath == null || rawPath.isEmpty()) ? "/" : rawPath;
        String rawQuery = uri.getRawQuery();
        String endpoint = (rawQuery == null) ? path : path + "?" + rawQuery;
        return new SplitUrl(baseUrl, endpoint);
    }

    /**
     * Base origin URL and endpoint path (with optional query) extracted from a server URL.
     *
     * @param baseUrl scheme and authority, e.g. {@code https://x.com}
     * @param endpoint path and optional query, e.g. {@code /mcp?k=v}
     */
    public record SplitUrl(String baseUrl, String endpoint) {
        /** Validates that both {@code baseUrl} and {@code endpoint} are non-null. */
        public SplitUrl {
            Objects.requireNonNull(baseUrl, "baseUrl must not be null");
            Objects.requireNonNull(endpoint, "endpoint must not be null");
        }
    }

    static boolean isTimeoutException(Throwable throwable) {
        Set<Throwable> visited = Collections.newSetFromMap(new IdentityHashMap<>());
        return containsTimeout(throwable, visited);
    }

    private static boolean containsTimeout(Throwable current, Set<Throwable> visited) {
        if (current == null || !visited.add(current)) {
            return false;
        }
        if (current instanceof TimeoutException
                || current instanceof HttpTimeoutException
                || current instanceof SocketTimeoutException) {
            return true;
        }
        if (current instanceof IllegalStateException
                && current.getMessage() != null
                && current.getMessage().startsWith("Timeout on blocking read")) {
            return true;
        }
        if (containsTimeout(current.getCause(), visited)) {
            return true;
        }
        for (Throwable suppressed : current.getSuppressed()) {
            if (containsTimeout(suppressed, visited)) {
                return true;
            }
        }
        return false;
    }

    private static String describeException(Throwable throwable) {
        String message = throwable.getMessage();
        if (message != null && !message.isBlank()) {
            return message;
        }
        return throwable.getClass().getSimpleName();
    }

    private static void closeQuietly(McpSyncClient client) {
        try {
            client.close();
        } catch (RuntimeException ignored) {
            // Best-effort cleanup of per-call stateless client.
        }
    }

    @Override
    public void close() {
        // Stateless per-call executor holds no persistent resources.
    }
}
