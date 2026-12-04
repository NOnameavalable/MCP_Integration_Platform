package csc207.mcp.app;

import csc207.mcp.frameworks_and_drivers.data_access_object.SqliteDatabaseManager;
import csc207.mcp.frameworks_and_drivers.gateway.McpGatewayServer;
import csc207.mcp.interface_adapter.invoke.GatewayHandler;
import java.io.IOException;
import java.util.Map;
import java.util.Objects;

/** Cloud entry point that initializes SQLite and starts {@link McpGatewayServer}. */
public final class GatewayLauncher {
    public static final String ENV_INTERNAL_SECRET = "MCP_INTERNAL_SECRET";
    public static final String ENV_PORT = "MCP_GATEWAY_PORT";
    public static final String ENV_DB_PATH = "MCP_DB_PATH";
    public static final String ENV_MAX_CONCURRENT = "MCP_GATEWAY_MAX_CONCURRENT";

    public static final int DEFAULT_PORT = 8080;
    public static final String DEFAULT_DB_PATH = "mcp-relay.db";
    public static final int DEFAULT_MAX_CONCURRENT = 64;

    private static final System.Logger LOGGER =
            System.getLogger(GatewayLauncher.class.getName());

    private GatewayLauncher() {}

    /** Validated runtime configuration parsed from environment variables. */
    public record GatewayConfig(
            String internalSecret, int port, String dbPath, int maxConcurrent) {
        /** Validates non-null fields. */
        public GatewayConfig {
            Objects.requireNonNull(internalSecret, "internalSecret must not be null");
            Objects.requireNonNull(dbPath, "dbPath must not be null");
        }
    }

    /** Parses and validates gateway configuration from an environment variable map. */
    public static GatewayConfig parseConfig(Map<String, String> env) {
        Objects.requireNonNull(env, "env must not be null");

        String rawSecret = env.get(ENV_INTERNAL_SECRET);
        if (rawSecret == null || rawSecret.isBlank()) {
            throw new IllegalArgumentException(
                    ENV_INTERNAL_SECRET
                            + " environment variable is required and must not be blank");
        }
        String secret = rawSecret.trim();

        int port = parsePositiveInt(env.get(ENV_PORT), ENV_PORT, DEFAULT_PORT, 1, 65535);
        int maxConcurrent =
                parsePositiveInt(
                        env.get(ENV_MAX_CONCURRENT),
                        ENV_MAX_CONCURRENT,
                        DEFAULT_MAX_CONCURRENT,
                        1,
                        Integer.MAX_VALUE);

        String rawDbPath = env.get(ENV_DB_PATH);
        String dbPath =
                (rawDbPath == null || rawDbPath.isBlank()) ? DEFAULT_DB_PATH : rawDbPath.trim();

        return new GatewayConfig(secret, port, dbPath, maxConcurrent);
    }

    private static int parsePositiveInt(
            String rawValue, String envName, int defaultValue, int min, int max) {
        if (rawValue == null || rawValue.isBlank()) {
            return defaultValue;
        }
        final int parsed;
        try {
            parsed = Integer.parseInt(rawValue.trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(
                    envName + " must be a valid integer: " + rawValue, e);
        }
        if (parsed < min || parsed > max) {
            throw new IllegalArgumentException(
                    envName + " must be between " + min + " and " + max + ": " + parsed);
        }
        return parsed;
    }

    /** Starts the cloud MCP gateway HTTP server using environment configuration. */
    public static void main(String[] args) throws IOException {
        GatewayConfig config = parseConfig(System.getenv());

        SqliteDatabaseManager databaseManager = new SqliteDatabaseManager(config.dbPath());
        databaseManager.initializeTables();

        GatewayHandler gatewayHandler = InvokeFactory.create(databaseManager);
        McpGatewayServer server =
                new McpGatewayServer(
                        gatewayHandler,
                        config.port(),
                        config.maxConcurrent(),
                        databaseManager,
                        config.internalSecret());

        Runtime.getRuntime()
                .addShutdownHook(new Thread(server::stop, "mcp-gateway-shutdown"));

        server.start();
        LOGGER.log(
                System.Logger.Level.INFO,
                "MCP Gateway listening on port {0,number,#} (db={1}, maxConcurrent={2,number,#})",
                server.getPort(),
                config.dbPath(),
                config.maxConcurrent());
    }
}
