package csc207.mcp.frameworks_and_drivers.data_access_object;

import csc207.mcp.entity.ApiKey;
import csc207.mcp.entity.McpServer;
import csc207.mcp.use_case.remove_from_mcpkit.RemoveResult;
import csc207.mcp.entity.User;
import csc207.mcp.frameworks_and_drivers.gateway.McpGatewayServer;
import csc207.mcp.use_case.add_to_mcpkit.AddToMcpkitInputData;
import csc207.mcp.use_case.add_to_mcpkit.AddToMcpkitInteractor;
import csc207.mcp.use_case.add_to_mcpkit.AddToMcpkitOutputBoundary;
import csc207.mcp.use_case.add_to_mcpkit.AddToMcpkitOutputData;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.json.JSONObject;

public final class HttpDaoIntegrationTest {
    private static int checks;

    public static void main(String[] args) throws Exception {
        Path tempDir = Files.createTempDirectory("http-dao-integration-test");
        McpGatewayServer server = null;
        try {
            SqliteDatabaseManager db = new SqliteDatabaseManager(tempDir.resolve("test.db").toString());
            db.initializeTables();

            String secret = "super-secret-internal-key";
            server = new McpGatewayServer(null, 0, 16, db, secret);
            server.start();
            String baseUrl = "http://127.0.0.1:" + server.getPort();

            // 1. Secret enforcement
            HttpDbClient badClient = new HttpDbClient(baseUrl, "wrong-secret");
            HttpUserDataAccessObject badUserDao = new HttpUserDataAccessObject(badClient);
            try {
                badUserDao.save(new User("unauthorized", "denied", "denied@example.com", "hash"));
                throw new AssertionError("Wrong secret must be rejected");
            } catch (IllegalStateException expected) {
                check(true, "Rejects wrong X-Internal-Secret");
            }

            // 2. User DAO over HTTP
            HttpDbClient client = new HttpDbClient(baseUrl, secret);
            HttpUserDataAccessObject userDao = new HttpUserDataAccessObject(client);
            check(userDao.findByIdentifier("alice") == null, "Unknown identifier returns null");

            userDao.save(new User("u1", "alice", "Alice@Example.com", "pw-hash-1"));

            User foundByName = userDao.findByIdentifier("alice");
            check(foundByName != null && "u1".equals(foundByName.getUserId()), "Find by username works");
            User foundByEmail = userDao.findByIdentifier("ALICE@example.com");
            check(foundByEmail != null && "pw-hash-1".equals(foundByEmail.getPasswordHash()),
                    "Find by email works");

            try {
                userDao.save(new User("u2", "bob", "alice@example.com", "pw-hash-2"));
                throw new AssertionError("Duplicate email must throw IllegalArgumentException");
            } catch (IllegalArgumentException expected) {
                check(true, "Duplicate email maps 409 to IllegalArgumentException");
            }

            // 3. ApiKey DAO over HTTP
            HttpApiKeyDataAccessObject apiKeyDao = new HttpApiKeyDataAccessObject(client);
            Instant createdAt = Instant.parse("2026-01-01T00:00:00Z");
            apiKeyDao.save(new ApiKey("k1", "u1", "key-hash-1", "mcp_1234", createdAt));

            Optional<ApiKey> loadedKey = apiKeyDao.findById("k1");
            check(loadedKey.isPresent()
                    && "u1".equals(loadedKey.get().getOwnerUserId())
                    && loadedKey.get().isActive(),
                    "Saved API key is loaded properly");
            check(apiKeyDao.findById("missing").isEmpty(), "Missing API key returns Optional.empty");

            try {
                apiKeyDao.revoke("k1", "wrong-owner");
                throw new AssertionError("Revoking another user's key must throw IllegalArgumentException");
            } catch (IllegalArgumentException expected) {
                check(true, "Revoke with wrong owner maps to IllegalArgumentException");
            }

            apiKeyDao.revoke("k1", "u1");
            Optional<ApiKey> revokedKey = apiKeyDao.findById("k1");
            check(revokedKey.isPresent() && !revokedKey.get().isActive(), "Revoked API key is marked inactive");

            // Malformed timestamp fields on /db/api-keys/save must return 400 (not 500)
            HttpClient rawHttp = HttpClient.newHttpClient();
            assertMalformedApiKeyTimestampReturns400(rawHttp, baseUrl, secret, "createdAt",
                    new JSONObject()
                            .put("keyId", "k-bad-created")
                            .put("ownerUserId", "u1")
                            .put("keyHash", "key-hash-bad")
                            .put("displayPrefix", "mcp_bad1")
                            .put("createdAt", "not-a-date")
                            .put("lastUsedAt", JSONObject.NULL)
                            .put("revokedAt", JSONObject.NULL));
            assertMalformedApiKeyTimestampReturns400(rawHttp, baseUrl, secret, "lastUsedAt",
                    new JSONObject()
                            .put("keyId", "k-bad-last-used")
                            .put("ownerUserId", "u1")
                            .put("keyHash", "key-hash-bad")
                            .put("displayPrefix", "mcp_bad2")
                            .put("createdAt", "2026-01-01T00:00:00Z")
                            .put("lastUsedAt", "not-a-date")
                            .put("revokedAt", JSONObject.NULL));
            assertMalformedApiKeyTimestampReturns400(rawHttp, baseUrl, secret, "revokedAt",
                    new JSONObject()
                            .put("keyId", "k-bad-revoked")
                            .put("ownerUserId", "u1")
                            .put("keyHash", "key-hash-bad")
                            .put("displayPrefix", "mcp_bad3")
                            .put("createdAt", "2026-01-01T00:00:00Z")
                            .put("lastUsedAt", JSONObject.NULL)
                            .put("revokedAt", "not-a-date"));

            // 4. Mcpkit DAO over HTTP
            String forecastSchema = "{\"type\":\"object\",\"properties\":"
                    + "{\"city\":{\"type\":\"string\"},\"days\":{\"type\":\"integer\"}},"
                    + "\"required\":[\"city\"]}";
            try (var conn = db.getConnection(); var stmt = conn.createStatement()) {
                stmt.execute("INSERT INTO mcp_servers (mcp_id, name, description, url) "
                        + "VALUES ('m1', 'weather', 'Weather MCP', 'https://weather.example.com/mcp')");
                stmt.execute("INSERT INTO tools (mcp_id, name, description, parameters_json) "
                        + "VALUES ('m1', 'get_forecast', 'Get forecast', '" + forecastSchema + "')");
                stmt.execute("INSERT INTO user_mcpkit (user_id, mcp_id) VALUES ('u1', 'm1')");
            }

            HttpMcpkitDataAccessObject mcpkitDao = new HttpMcpkitDataAccessObject(client);
            HttpLoadMcpsDataAccessObject loadMcpsDao = new HttpLoadMcpsDataAccessObject(client);
            var catalog = loadMcpsDao.loadAllMcps();
            check(catalog.size() == 1
                    && "https://weather.example.com/mcp".equals(catalog.get(0).getUrl())
                    && catalog.get(0).getTools().size() == 1
                    && new JSONObject(catalog.get(0).getTools().get(0).getInputSchema())
                            .similar(new JSONObject(forecastSchema)),
                    "loadAllMcps deserializes url and tool inputSchema");

            List<McpServer> kit = mcpkitDao.getMcpkitByUserId("u1");
            check(kit.size() == 1
                    && "m1".equals(kit.get(0).getMcpId())
                    && "weather".equals(kit.get(0).getMcpName())
                    && "https://weather.example.com/mcp".equals(kit.get(0).getUrl())
                    && kit.get(0).getTools().size() == 1
                    && new JSONObject(kit.get(0).getTools().get(0).getInputSchema())
                            .similar(new JSONObject(forecastSchema)),
                    "getMcpkitByUserId deserializes server, url, and tool inputSchema");

            JSONObject removeIds = new JSONObject().put("userId", "u1").put("mcpId", "m1");
            RemoveResult removed = mcpkitDao.removeFromUserMcpkit("u1", "m1");
            check(removed.removed() && removed.mcpkit().isEmpty(),
                    "removeFromUserMcpkit reports the delete and returns the list after it");
            RemoveResult missed = mcpkitDao.removeFromUserMcpkit("u1", "m1");
            check(!missed.removed() && missed.mcpkit().isEmpty(),
                    "Removing a server that is not in the MCP kit reports removed=false");
            JSONObject rawRemove = client.post("/db/mcpkit/remove", removeIds);
            check(rawRemove.keySet().equals(Set.of("removed", "servers")),
                    "/db/mcpkit/remove returns only removed and servers");

            addToMcpkitOverHttp(db, client);
            server.stop();
            server = null;
            try {
                mcpkitDao.exists("u1", "m1");
                throw new AssertionError("A disconnected gateway must fail the existence check");
            } catch (IllegalStateException e) {
                check(e.getCause() instanceof IOException, "Network failure is not returned as false");
            }

            System.out.println("HTTP DAO integration: " + checks + " checks passed");
        } finally {
            if (server != null) {
                server.stop();
            }
            try (var files = Files.walk(tempDir)) {
                for (Path file : files.sorted(Comparator.reverseOrder()).toList()) {
                    Files.deleteIfExists(file);
                }
            }
        }
    }

    private static void addToMcpkitOverHttp(SqliteDatabaseManager db, HttpDbClient client) throws Exception {
        try (var conn = db.getConnection(); var stmt = conn.createStatement()) {
            stmt.execute("INSERT INTO mcp_servers (mcp_id, name, description, url) "
                    + "VALUES ('m2', 'search', 'Search MCP', 'https://search.example.com/mcp')");
        }
        HttpMcpkitDataAccessObject dao = new HttpMcpkitDataAccessObject(client);
        check(!dao.exists("missing", "m1"), "HTTP existence check returns false for unknown user");
        check(!dao.exists("u1", "missing"), "HTTP existence check returns false for unknown MCP");
        check(dao.exists("u1", "m1") && dao.getMcpkitByUserId("u1").isEmpty(),
                "HTTP checks records before any membership is saved");

        JSONObject ids = new JSONObject().put("userId", "u1").put("serverId", "m1");
        JSONObject existence = client.post("/db/mcpkit/exists", ids);
        check(existence.keySet().equals(Set.of("exists")) && existence.getBoolean("exists"),
                "Existence response contains only a boolean");
        JSONObject saved = client.post("/db/mcpkit/save", ids);
        check(saved.keySet().equals(Set.of("servers"))
                && saved.getJSONArray("servers").length() == 1
                && "m1".equals(saved.getJSONArray("servers").getJSONObject(0).getString("mcpId")),
                "Save response contains only the MCP kit after the save");

        int[] successes = {0};
        int[] failures = {0};
        AddToMcpkitOutputBoundary presenter = new AddToMcpkitOutputBoundary() {
            public void prepareSuccessView(AddToMcpkitOutputData data) {
                successes[0]++;
                check(data.getMcpkitList().stream().map(mcp -> mcp.mcpId()).sorted().toList()
                        .equals(List.of("m1", "m2")),
                        "Interactor presents the MCP kit returned by the HTTP save");
            }

            public void prepareFailView(String message) {
                failures[0]++;
            }
        };
        AddToMcpkitInteractor interactor = new AddToMcpkitInteractor(dao, presenter);
        interactor.excute(new AddToMcpkitInputData("u1", "m2"));
        interactor.excute(new AddToMcpkitInputData("u1", "m2"));
        check(successes[0] == 1 && failures[0] == 1, "Interactor adds through HTTP and rejects duplicates");
        expectMcpkitFailure(() -> dao.save("u1", "missing"), "HTTP save rejects an unknown MCP");
        expectMcpkitFailure(() -> dao.save("missing", "m1"), "HTTP save rejects an unknown user");
        List<String> idsInKit = dao.getMcpkitByUserId("u1").stream().map(McpServer::getMcpId).sorted().toList();
        check(idsInKit.equals(List.of("m1", "m2")), "HTTP saves preserve entries without duplicates");

        User alice = new SqliteUserDataAccessObject(db).findByIdentifier("alice");
        check(alice.getEmail().equals("Alice@Example.com") && alice.getPasswordHash().equals("pw-hash-1"),
                "HTTP MCP kit writes preserve account fields");
        expectMcpkitFailure(() -> client.post("/db/mcpkit/get-user-by-id", new JSONObject().put("userId", "u1")),
                "The old MCP kit endpoint no longer returns full user records");
        try (var conn = db.getConnection(); var stmt = conn.createStatement()) {
            stmt.execute("ALTER TABLE mcp_servers RENAME TO unavailable_mcp_servers");
        }
        expectMcpkitFailure(() -> dao.exists("u1", "m1"), "HTTP existence check propagates a database error");
    }

    private static void expectMcpkitFailure(Runnable operation, String message) {
        try {
            operation.run();
            throw new AssertionError(message);
        } catch (IllegalStateException expected) {
            check(true, message);
        }
    }

    private static void assertMalformedApiKeyTimestampReturns400(
            HttpClient rawHttp, String baseUrl, String secret, String fieldName, JSONObject payload)
            throws Exception {
        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + "/db/api-keys/save"))
                .header("Content-Type", "application/json; charset=utf-8")
                .header("X-Internal-Secret", secret)
                .POST(HttpRequest.BodyPublishers.ofString(payload.toString(), StandardCharsets.UTF_8))
                .build();
        HttpResponse<String> res = rawHttp.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        JSONObject body = new JSONObject(res.body());
        check(res.statusCode() == 400 && body.has("error"),
                "Malformed " + fieldName + " returns 400 with error payload");
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
        checks++;
    }
}
