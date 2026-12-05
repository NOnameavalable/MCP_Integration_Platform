package csc207.mcp.frameworks_and_drivers.data_access_object;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import csc207.mcp.entity.ApiKey;
import csc207.mcp.entity.McpServer;
import csc207.mcp.entity.User;
import csc207.mcp.frameworks_and_drivers.gateway.McpGatewayServer;
import csc207.mcp.use_case.add_to_mcpkit.AddToMcpkitInputData;
import csc207.mcp.use_case.add_to_mcpkit.AddToMcpkitInteractor;
import csc207.mcp.use_case.add_to_mcpkit.AddToMcpkitOutputBoundary;
import csc207.mcp.use_case.add_to_mcpkit.AddToMcpkitOutputData;
import csc207.mcp.use_case.remove_from_mcpkit.RemoveResult;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.json.JSONObject;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.api.io.TempDir;

/** Runs the HTTP DAOs against a real gateway server backed by a disposable SQLite database. */
class HttpDaoIntegrationTest {
    private static final String SECRET = "super-secret-internal-key";
    private static final String FORECAST_SCHEMA = "{\"type\":\"object\",\"properties\":"
            + "{\"city\":{\"type\":\"string\"},\"days\":{\"type\":\"integer\"}},"
            + "\"required\":[\"city\"]}";

    @TempDir
    Path tempDir;

    private SqliteDatabaseManager db;
    private McpGatewayServer server;
    private String baseUrl;
    private HttpDbClient client;

    @BeforeEach
    void startServer() throws Exception {
        db = new SqliteDatabaseManager(tempDir.resolve("test.db").toString());
        db.initializeTables();
        server = new McpGatewayServer(null, 0, 16, db, SECRET);
        server.start();
        baseUrl = "http://127.0.0.1:" + server.getPort();
        client = new HttpDbClient(baseUrl, SECRET);
    }

    @AfterEach
    void stopServer() {
        if (server != null) {
            server.stop();
        }
    }

    private void saveAlice() {
        new HttpUserDataAccessObject(client)
                .save(new User("u1", "alice", "Alice@Example.com", "pw-hash-1"));
    }

    private void insertWeatherMcp(boolean inAlicesKit) throws Exception {
        try (var conn = db.getConnection(); var stmt = conn.createStatement()) {
            stmt.execute("INSERT INTO mcp_servers (mcp_id, name, description, url) "
                    + "VALUES ('m1', 'weather', 'Weather MCP', 'https://weather.example.com/mcp')");
            stmt.execute("INSERT INTO tools (mcp_id, name, description, parameters_json) "
                    + "VALUES ('m1', 'get_forecast', 'Get forecast', '" + FORECAST_SCHEMA + "')");
            if (inAlicesKit) {
                stmt.execute("INSERT INTO user_mcpkit (user_id, mcp_id) VALUES ('u1', 'm1')");
            }
        }
    }

    @Test
    void rejectsWrongInternalSecret() {
        HttpUserDataAccessObject badUserDao =
                new HttpUserDataAccessObject(new HttpDbClient(baseUrl, "wrong-secret"));
        assertThrows(IllegalStateException.class,
                () -> badUserDao.save(new User("unauthorized", "denied", "denied@example.com", "h")),
                "Wrong secret must be rejected");
    }

    @Test
    void userDaoSavesAndFindsUsers() {
        HttpUserDataAccessObject userDao = new HttpUserDataAccessObject(client);
        assertNull(userDao.findByIdentifier("alice"), "Unknown identifier returns null");

        saveAlice();
        User foundByName = userDao.findByIdentifier("alice");
        assertTrue(foundByName != null && "u1".equals(foundByName.getUserId()),
                "Find by username works");
        User foundByEmail = userDao.findByIdentifier("ALICE@example.com");
        assertTrue(foundByEmail != null && "pw-hash-1".equals(foundByEmail.getPasswordHash()),
                "Find by email works");

        assertThrows(IllegalArgumentException.class,
                () -> userDao.save(new User("u2", "bob", "alice@example.com", "pw-hash-2")),
                "Duplicate email maps 409 to IllegalArgumentException");
    }

    @Test
    void apiKeyDaoSavesFindsAndRevokesKeys() {
        saveAlice();
        HttpApiKeyDataAccessObject apiKeyDao = new HttpApiKeyDataAccessObject(client);
        apiKeyDao.save(new ApiKey("k1", "u1", "key-hash-1", "mcp_1234",
                Instant.parse("2026-01-01T00:00:00Z")));

        Optional<ApiKey> loadedKey = apiKeyDao.findById("k1");
        assertTrue(loadedKey.isPresent()
                        && "u1".equals(loadedKey.get().getOwnerUserId())
                        && loadedKey.get().isActive(),
                "Saved API key is loaded properly");
        assertTrue(apiKeyDao.findById("missing").isEmpty(),
                "Missing API key returns Optional.empty");

        assertThrows(IllegalArgumentException.class, () -> apiKeyDao.revoke("k1", "wrong-owner"),
                "Revoke with wrong owner maps to IllegalArgumentException");

        apiKeyDao.revoke("k1", "u1");
        Optional<ApiKey> revokedKey = apiKeyDao.findById("k1");
        assertTrue(revokedKey.isPresent() && !revokedKey.get().isActive(),
                "Revoked API key is marked inactive");
    }

    @Test
    void malformedApiKeyTimestampsReturn400() throws Exception {
        saveAlice();
        HttpClient rawHttp = HttpClient.newHttpClient();
        assertMalformedApiKeyTimestampReturns400(rawHttp, "createdAt",
                apiKeyPayload("k-bad-created", "mcp_bad1")
                        .put("createdAt", "not-a-date"));
        assertMalformedApiKeyTimestampReturns400(rawHttp, "lastUsedAt",
                apiKeyPayload("k-bad-last-used", "mcp_bad2")
                        .put("lastUsedAt", "not-a-date"));
        assertMalformedApiKeyTimestampReturns400(rawHttp, "revokedAt",
                apiKeyPayload("k-bad-revoked", "mcp_bad3")
                        .put("revokedAt", "not-a-date"));
    }

    @Test
    void mcpkitAndCatalogDaosReadAndRemoveEntries() throws Exception {
        saveAlice();
        insertWeatherMcp(true);
        HttpMcpkitDataAccessObject mcpkitDao = new HttpMcpkitDataAccessObject(client);
        var catalog = new HttpLoadMcpsDataAccessObject(client).loadAllMcps();
        assertTrue(catalog.size() == 1
                        && "https://weather.example.com/mcp".equals(catalog.get(0).getUrl())
                        && catalog.get(0).getTools().size() == 1
                        && new JSONObject(catalog.get(0).getTools().get(0).getInputSchema())
                                .similar(new JSONObject(FORECAST_SCHEMA)),
                "loadAllMcps deserializes url and tool inputSchema");

        List<McpServer> kit = mcpkitDao.getMcpkitByUserId("u1");
        assertTrue(kit.size() == 1
                        && "m1".equals(kit.get(0).getMcpId())
                        && "weather".equals(kit.get(0).getMcpName())
                        && "https://weather.example.com/mcp".equals(kit.get(0).getUrl())
                        && kit.get(0).getTools().size() == 1
                        && new JSONObject(kit.get(0).getTools().get(0).getInputSchema())
                                .similar(new JSONObject(FORECAST_SCHEMA)),
                "getMcpkitByUserId deserializes server, url, and tool inputSchema");

        RemoveResult removed = mcpkitDao.removeFromUserMcpkit("u1", "m1");
        assertTrue(removed.removed() && removed.mcpkit().isEmpty(),
                "removeFromUserMcpkit reports the delete and returns the list after it");
        RemoveResult missed = mcpkitDao.removeFromUserMcpkit("u1", "m1");
        assertTrue(!missed.removed() && missed.mcpkit().isEmpty(),
                "removing a server that is not in the MCP kit reports removed=false");
        JSONObject rawRemove = client.post("/db/mcpkit/remove",
                new JSONObject().put("userId", "u1").put("mcpId", "m1"));
        assertEquals(Set.of("removed", "servers"), rawRemove.keySet(),
                "/db/mcpkit/remove returns only removed and servers");
    }

    @Test
    void addToMcpkitWorksOverHttp() throws Exception {
        saveAlice();
        insertWeatherMcp(false);
        try (var conn = db.getConnection(); var stmt = conn.createStatement()) {
            stmt.execute("INSERT INTO mcp_servers (mcp_id, name, description, url) "
                    + "VALUES ('m2', 'search', 'Search MCP', 'https://search.example.com/mcp')");
        }
        HttpMcpkitDataAccessObject dao = new HttpMcpkitDataAccessObject(client);
        assertFalse(dao.exists("missing", "m1"),
                "HTTP existence check returns false for unknown user");
        assertFalse(dao.exists("u1", "missing"),
                "HTTP existence check returns false for unknown MCP");
        assertTrue(dao.exists("u1", "m1") && dao.getMcpkitByUserId("u1").isEmpty(),
                "HTTP checks records before any membership is saved");

        JSONObject ids = new JSONObject().put("userId", "u1").put("serverId", "m1");
        JSONObject existence = client.post("/db/mcpkit/exists", ids);
        assertTrue(existence.keySet().equals(Set.of("exists")) && existence.getBoolean("exists"),
                "Existence response contains only a boolean");
        JSONObject saved = client.post("/db/mcpkit/save", ids);
        assertTrue(saved.keySet().equals(Set.of("servers"))
                        && saved.getJSONArray("servers").length() == 1
                        && "m1".equals(saved.getJSONArray("servers").getJSONObject(0).getString("mcpId")),
                "Save response contains only the MCP kit after the save");

        int[] successes = {0};
        int[] failures = {0};
        csc207.mcp.use_case.add_to_mcpkit.AddToMcpkitFailure[] lastFailure = {null};
        AddToMcpkitOutputBoundary presenter = new AddToMcpkitOutputBoundary() {
            @Override
            public void prepareSuccessView(AddToMcpkitOutputData data) {
                successes[0]++;
                assertEquals(List.of("m1", "m2"),
                        data.getMcpkitList().stream().map(mcp -> mcp.mcpId()).sorted().toList(),
                        "Interactor presents the MCP kit returned by the HTTP save");
            }

            @Override
            public void prepareFailView(
                    csc207.mcp.use_case.add_to_mcpkit.AddToMcpkitFailure failure) {
                failures[0]++;
                lastFailure[0] = failure;
            }
        };
        AddToMcpkitInteractor interactor = new AddToMcpkitInteractor(dao, presenter);
        interactor.excute(new AddToMcpkitInputData("u1", "m2"));
        interactor.excute(new AddToMcpkitInputData("u1", "m2"));
        assertTrue(successes[0] == 1 && failures[0] == 1,
                "Interactor adds through HTTP and rejects duplicates");
        assertEquals(csc207.mcp.use_case.add_to_mcpkit.AddToMcpkitFailure.ALREADY_IN_KIT,
                lastFailure[0], "A duplicate over HTTP is reported as already in the kit");
        expectMcpkitFailure(() -> dao.save("u1", "missing"), "HTTP save rejects an unknown MCP");
        expectMcpkitFailure(() -> dao.save("missing", "m1"), "HTTP save rejects an unknown user");
        List<String> idsInKit =
                dao.getMcpkitByUserId("u1").stream().map(McpServer::getMcpId).sorted().toList();
        assertEquals(List.of("m1", "m2"), idsInKit,
                "HTTP saves preserve entries without duplicates");

        User alice = new SqliteUserDataAccessObject(db).findByIdentifier("alice");
        assertTrue(alice.getEmail().equals("Alice@Example.com")
                        && alice.getPasswordHash().equals("pw-hash-1"),
                "HTTP MCP kit writes preserve account fields");
        expectMcpkitFailure(() -> client.post("/db/mcpkit/get-user-by-id",
                        new JSONObject().put("userId", "u1")),
                "The old MCP kit endpoint no longer returns full user records");
        try (var conn = db.getConnection(); var stmt = conn.createStatement()) {
            stmt.execute("ALTER TABLE mcp_servers RENAME TO unavailable_mcp_servers");
        }
        expectMcpkitFailure(() -> dao.exists("u1", "m1"),
                "HTTP existence check propagates a database error");
    }

    @Test
    void disconnectedGatewayFailsInsteadOfReturningFalse() {
        HttpMcpkitDataAccessObject mcpkitDao = new HttpMcpkitDataAccessObject(client);
        server.stop();
        server = null;
        IllegalStateException e = assertThrows(IllegalStateException.class,
                () -> mcpkitDao.exists("u1", "m1"),
                "A disconnected gateway must fail the existence check");
        assertInstanceOf(IOException.class, e.getCause(), "Network failure is not returned as false");
    }

    private static void expectMcpkitFailure(Executable operation, String message) {
        assertThrows(IllegalStateException.class, operation, message);
    }

    private static JSONObject apiKeyPayload(String keyId, String prefix) {
        return new JSONObject()
                .put("keyId", keyId)
                .put("ownerUserId", "u1")
                .put("keyHash", "key-hash-bad")
                .put("displayPrefix", prefix)
                .put("createdAt", "2026-01-01T00:00:00Z")
                .put("lastUsedAt", JSONObject.NULL)
                .put("revokedAt", JSONObject.NULL);
    }

    private void assertMalformedApiKeyTimestampReturns400(
            HttpClient rawHttp, String fieldName, JSONObject payload) throws Exception {
        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + "/db/api-keys/save"))
                .header("Content-Type", "application/json; charset=utf-8")
                .header("X-Internal-Secret", SECRET)
                .POST(HttpRequest.BodyPublishers.ofString(payload.toString(), StandardCharsets.UTF_8))
                .build();
        HttpResponse<String> res =
                rawHttp.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        JSONObject body = new JSONObject(res.body());
        assertTrue(res.statusCode() == 400 && body.has("error"),
                "Malformed " + fieldName + " returns 400 with error payload");
    }
}
