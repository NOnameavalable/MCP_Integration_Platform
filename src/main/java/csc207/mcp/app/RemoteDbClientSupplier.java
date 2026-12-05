package csc207.mcp.app;

import csc207.mcp.frameworks_and_drivers.data_access_object.HttpDbClient;
import csc207.mcp.use_case.common.DataAccessException;
import java.util.Objects;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Lazily and thread-safely resolves remote gateway configuration ({@code mcp.gateway.url} /
 * {@code MCP_GATEWAY_URL} and {@code mcp.internal.secret} / {@code MCP_INTERNAL_SECRET}) into a
 * shared DAO delegate on first invocation so factory construction never blocks or throws at
 * startup. Also derives the public MCP endpoint shown to users from the same gateway URL.
 */
public final class RemoteDbClientSupplier {
    private RemoteDbClientSupplier() {}

    static <T> Supplier<T> lazyDao(String featureName, Function<HttpDbClient, T> daoFactory) {
        Objects.requireNonNull(featureName, "featureName must not be null");
        Objects.requireNonNull(daoFactory, "daoFactory must not be null");
        return new Supplier<>() {
            private volatile T delegate;

            @Override
            public T get() {
                T current = delegate;
                if (current != null) {
                    return current;
                }
                synchronized (this) {
                    current = delegate;
                    if (current == null) {
                        current = daoFactory.apply(createClient(featureName));
                        delegate = current;
                    }
                    return current;
                }
            }
        };
    }

    /** Returns the configured gateway base URL, or {@code null} when it is not set. */
    static String gatewayBaseUrl() {
        return System.getProperty("mcp.gateway.url", System.getenv("MCP_GATEWAY_URL"));
    }

    /**
     * Returns the public MCP endpoint agents connect to, derived from the configured gateway URL,
     * or {@code null} when the gateway URL is not configured.
     */
    public static String mcpEndpoint() {
        String baseUrl = gatewayBaseUrl();
        if (baseUrl == null || baseUrl.isBlank()) {
            return null;
        }
        String trimmed = baseUrl.strip();
        while (trimmed.endsWith("/")) {
            trimmed = trimmed.substring(0, trimmed.length() - 1);
        }
        return trimmed + "/mcp";
    }

    private static HttpDbClient createClient(String featureName) {
        String baseUrl = gatewayBaseUrl();
        String secret = System.getProperty("mcp.internal.secret",
                System.getenv("MCP_INTERNAL_SECRET"));
        if (baseUrl == null || baseUrl.isBlank() || secret == null || secret.isBlank()) {
            throw new DataAccessException(DataAccessException.Kind.NOT_CONFIGURED,
                    "Remote " + featureName + " is not configured");
        }
        return new HttpDbClient(baseUrl, secret);
    }
}
