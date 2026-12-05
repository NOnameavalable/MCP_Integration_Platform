package csc207.mcp.app;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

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
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

/**
 * Checks for {@link GatewayLauncher#parseConfig(Map)} and {@link InvokeFactory}.
 */
class GatewayLauncherTest {
    @Test
    void defaultsWhenOnlySecretSet() {
        GatewayConfig config =
                GatewayLauncher.parseConfig(
                        Map.of(GatewayLauncher.ENV_INTERNAL_SECRET, "my-secret"));
        assertTrue("my-secret".equals(config.internalSecret()), "parses required secret");
        assertTrue(config.port() == GatewayLauncher.DEFAULT_PORT, "defaults port to 8080");
        assertTrue(
                GatewayLauncher.DEFAULT_DB_PATH.equals(config.dbPath()),
                "defaults dbPath to mcp-relay.db");
        assertTrue(
                config.maxConcurrent() == GatewayLauncher.DEFAULT_MAX_CONCURRENT,
                "defaults maxConcurrent to 64");
    }

    @Test
    void customOverridesAndBlankFallbacks() {
        GatewayConfig custom =
                GatewayLauncher.parseConfig(
                        Map.of(
                                GatewayLauncher.ENV_INTERNAL_SECRET, "  s3cr3t  ",
                                GatewayLauncher.ENV_PORT, " 9090 ",
                                GatewayLauncher.ENV_DB_PATH, " /tmp/custom.db ",
                                GatewayLauncher.ENV_MAX_CONCURRENT, " 128 "));
        assertTrue("s3cr3t".equals(custom.internalSecret()), "trims secret");
        assertTrue(custom.port() == 9090, "parses custom port");
        assertTrue("/tmp/custom.db".equals(custom.dbPath()), "parses custom dbPath");
        assertTrue(custom.maxConcurrent() == 128, "parses custom maxConcurrent");

        Map<String, String> blankOptional = new HashMap<>();
        blankOptional.put(GatewayLauncher.ENV_INTERNAL_SECRET, "secret");
        blankOptional.put(GatewayLauncher.ENV_PORT, "   ");
        blankOptional.put(GatewayLauncher.ENV_DB_PATH, "");
        blankOptional.put(GatewayLauncher.ENV_MAX_CONCURRENT, " ");
        GatewayConfig fallback = GatewayLauncher.parseConfig(blankOptional);
        assertTrue(fallback.port() == 8080, "blank port falls back to default");
        assertTrue("mcp-relay.db".equals(fallback.dbPath()), "blank dbPath falls back to default");
        assertTrue(fallback.maxConcurrent() == 64, "blank maxConcurrent falls back to default");
    }

    @Test
    void missingOrBlankSecretThrows() {
        expectIllegalArgument(
                () -> GatewayLauncher.parseConfig(Map.of()), "missing secret throws");
        expectIllegalArgument(
                () ->
                        GatewayLauncher.parseConfig(
                                Map.of(GatewayLauncher.ENV_INTERNAL_SECRET, "   ")),
                "blank secret throws");
    }

    @Test
    void invalidPortAndConcurrencyThrow() {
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

    @Test
    void invokeFactoryWithInjectedDependencies() throws Exception {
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
        assertTrue("200".equals(pingResp.getStatusCode()), "InvokeFactory handler handles ping");

        InvokeResponse notifResp =
                handler.handleRequest(
                        rawKey, "{\"jsonrpc\":\"2.0\",\"method\":\"notifications/initialized\"}");
        assertTrue(
                "202".equals(notifResp.getStatusCode()) && notifResp.getResponse() == null,
                "InvokeFactory handler returns 202 empty for notification");
    }

    private static void expectIllegalArgument(Executable executable, String message) {
        assertThrows(IllegalArgumentException.class, executable, message);
    }
}
