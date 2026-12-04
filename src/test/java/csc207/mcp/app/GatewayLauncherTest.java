package csc207.mcp.app;

import csc207.mcp.app.GatewayLauncher.GatewayConfig;
import csc207.mcp.entity.ApiKey;
import csc207.mcp.entity.McpServer;
import csc207.mcp.interface_adapter.invoke.GatewayHandler;
import csc207.mcp.interface_adapter.invoke.InvokeResponse;
import csc207.mcp.use_case.invoke.InvokeDataAccessInterface;
import csc207.mcp.use_case.invoke.ToolCallResult;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Standalone checks for {@link GatewayLauncher#parseConfig(Map)} and {@link InvokeFactory}.
 */
public final class GatewayLauncherTest {
    private static int checks;

    private GatewayLauncherTest() {}

    public static void main(String[] args) throws Exception {
        testDefaultsWhenOnlySecretSet();
        testCustomOverridesAndBlankFallbacks();
        testMissingOrBlankSecretThrows();
        testInvalidPortAndConcurrencyThrow();
        testInvokeFactoryWithInjectedDependencies();

        System.out.println("GatewayLauncher & InvokeFactory checks passed: " + checks);
    }

    private static void testDefaultsWhenOnlySecretSet() {
        GatewayConfig config =
                GatewayLauncher.parseConfig(
                        Map.of(GatewayLauncher.ENV_INTERNAL_SECRET, "my-secret"));
        check("my-secret".equals(config.internalSecret()), "parses required secret");
        check(config.port() == GatewayLauncher.DEFAULT_PORT, "defaults port to 8080");
        check(
                GatewayLauncher.DEFAULT_DB_PATH.equals(config.dbPath()),
                "defaults dbPath to mcp-relay.db");
        check(
                config.maxConcurrent() == GatewayLauncher.DEFAULT_MAX_CONCURRENT,
                "defaults maxConcurrent to 64");
    }

    private static void testCustomOverridesAndBlankFallbacks() {
        GatewayConfig custom =
                GatewayLauncher.parseConfig(
                        Map.of(
                                GatewayLauncher.ENV_INTERNAL_SECRET, "  s3cr3t  ",
                                GatewayLauncher.ENV_PORT, " 9090 ",
                                GatewayLauncher.ENV_DB_PATH, " /tmp/custom.db ",
                                GatewayLauncher.ENV_MAX_CONCURRENT, " 128 "));
        check("s3cr3t".equals(custom.internalSecret()), "trims secret");
        check(custom.port() == 9090, "parses custom port");
        check("/tmp/custom.db".equals(custom.dbPath()), "parses custom dbPath");
        check(custom.maxConcurrent() == 128, "parses custom maxConcurrent");

        Map<String, String> blankOptional = new HashMap<>();
        blankOptional.put(GatewayLauncher.ENV_INTERNAL_SECRET, "secret");
        blankOptional.put(GatewayLauncher.ENV_PORT, "   ");
        blankOptional.put(GatewayLauncher.ENV_DB_PATH, "");
        blankOptional.put(GatewayLauncher.ENV_MAX_CONCURRENT, " ");
        GatewayConfig fallback = GatewayLauncher.parseConfig(blankOptional);
        check(fallback.port() == 8080, "blank port falls back to default");
        check("mcp-relay.db".equals(fallback.dbPath()), "blank dbPath falls back to default");
        check(fallback.maxConcurrent() == 64, "blank maxConcurrent falls back to default");
    }

    private static void testMissingOrBlankSecretThrows() {
        expectIllegalArgument(
                () -> GatewayLauncher.parseConfig(Map.of()), "missing secret throws");
        expectIllegalArgument(
                () ->
                        GatewayLauncher.parseConfig(
                                Map.of(GatewayLauncher.ENV_INTERNAL_SECRET, "   ")),
                "blank secret throws");
    }

    private static void testInvalidPortAndConcurrencyThrow() {
        for (String badPort : List.of("0", "-1", "65536", "abc")) {
            expectIllegalArgument(
                    () ->
                            GatewayLauncher.parseConfig(
                                    Map.of(
                                            GatewayLauncher.ENV_INTERNAL_SECRET, "secret",
                                            GatewayLauncher.ENV_PORT, badPort)),
                    "invalid port rejected: " + badPort);
        }

        for (String badMax : List.of("0", "-10", "xyz")) {
            expectIllegalArgument(
                    () ->
                            GatewayLauncher.parseConfig(
                                    Map.of(
                                            GatewayLauncher.ENV_INTERNAL_SECRET, "secret",
                                            GatewayLauncher.ENV_MAX_CONCURRENT, badMax)),
                    "invalid maxConcurrent rejected: " + badMax);
        }
    }

    private static void testInvokeFactoryWithInjectedDependencies() throws Exception {
        String rawKey = "factory-test-key";
        byte[] digest =
                MessageDigest.getInstance("SHA-256").digest(rawKey.getBytes(StandardCharsets.UTF_8));
        String keyHash = "sha256$" + Base64.getUrlEncoder().withoutPadding().encodeToString(digest);
        ApiKey apiKey =
                new ApiKey("k1", "u1", keyHash, "fact", Instant.parse("2026-01-01T00:00:00Z"));

        InvokeDataAccessInterface fakeDao =
                new InvokeDataAccessInterface() {
                    @Override
                    public ApiKey findApiKeyByHash(String hash) {
                        return keyHash.equals(hash) ? apiKey : null;
                    }

                    @Override
                    public List<McpServer> getMcpkitByUserId(String userId) {
                        return List.of();
                    }
                };

        GatewayHandler handler =
                InvokeFactory.create(
                        fakeDao, (server, tool, args) -> new ToolCallResult("{\"content\":[]}"));
        InvokeResponse pingResp =
                handler.handleRequest(rawKey, "{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"ping\"}");
        check("200".equals(pingResp.getStatusCode()), "InvokeFactory handler handles ping");

        InvokeResponse notifResp =
                handler.handleRequest(
                        rawKey, "{\"jsonrpc\":\"2.0\",\"method\":\"notifications/initialized\"}");
        check(
                "202".equals(notifResp.getStatusCode()) && notifResp.getResponse() == null,
                "InvokeFactory handler returns 202 empty for notification");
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
}
