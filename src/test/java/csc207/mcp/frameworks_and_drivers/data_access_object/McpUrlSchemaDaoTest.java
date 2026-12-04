package csc207.mcp.frameworks_and_drivers.data_access_object;

import csc207.mcp.entity.Mcp;
import csc207.mcp.entity.McpServer;
import csc207.mcp.entity.Tool;
import csc207.mcp.entity.User;
import csc207.mcp.use_case.mcp_data.McpData;
import csc207.mcp.use_case.mcp_data.McpDataMapper;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import org.json.JSONObject;

/** Standalone checks for Mcp.url, Tool.inputSchema round-trip through SQLite DAOs. */
public final class McpUrlSchemaDaoTest {
    private static int checks;

    public static void main(String[] args) throws Exception {
        roundTripUrlAndInputSchema();
        System.out.println("MCP URL & Schema DAO checks passed: " + checks);
    }

    private static void roundTripUrlAndInputSchema() throws Exception {
        Path dir = Files.createTempDirectory("mcp-url-schema-roundtrip");
        try {
            SqliteDatabaseManager db = new SqliteDatabaseManager(dir.resolve("test.db").toString());
            db.initializeTables();

            String schemaJson = "{\"type\":\"object\",\"properties\":"
                    + "{\"query\":{\"type\":\"string\",\"description\":\"Search query\"},"
                    + "\"limit\":{\"type\":\"integer\"}},"
                    + "\"required\":[\"query\"]}";

            new SqliteUserDataAccessObject(db).save(new User("u1", "alice", "alice@example.com", "hash"));
            try (var conn = db.getConnection(); var stmt = conn.createStatement()) {
                stmt.execute("INSERT INTO mcp_servers (mcp_id, name, description, url) VALUES "
                        + "('m1', 'Search', 'Search MCP', 'https://search.example.com/mcp')");
                stmt.execute("INSERT INTO tools (mcp_id, name, description, parameters_json) VALUES "
                        + "('m1', 'web_search', 'Search the web', '" + schemaJson + "')");
                stmt.execute("INSERT INTO user_mcpkit (user_id, mcp_id) VALUES ('u1', 'm1')");
            }

            List<Mcp> catalog = new SqliteLoadMcpsDataAccessObject(db).loadAllMcps();
            check(catalog.size() == 1, "loadAllMcps returns inserted server");
            Mcp loaded = catalog.get(0);
            check("https://search.example.com/mcp".equals(loaded.getUrl()), "loadAllMcps preserves url");
            check(loaded.getTools().size() == 1, "loadAllMcps loads tools");
            Tool tool = loaded.getTools().get(0);
            check(new JSONObject(tool.getInputSchema()).similar(new JSONObject(schemaJson)),
                    "loadAllMcps preserves full inputSchema");

            SqliteMcpkitDataAccessObject mcpkitDao = new SqliteMcpkitDataAccessObject(db);
            McpServer byId = mcpkitDao.getMcpById("m1");
            check(byId != null && "https://search.example.com/mcp".equals(byId.getUrl())
                    && new JSONObject(byId.getTools().get(0).getInputSchema())
                            .similar(new JSONObject(schemaJson)),
                    "getMcpById preserves url and inputSchema");

            List<McpServer> kit = mcpkitDao.getMcpkitByUserId("u1");
            check(kit.size() == 1 && "https://search.example.com/mcp".equals(kit.get(0).getUrl())
                    && new JSONObject(kit.get(0).getTools().get(0).getInputSchema())
                            .similar(new JSONObject(schemaJson)),
                    "getMcpkitByUserId preserves url and inputSchema");

            McpData dto = McpDataMapper.from(byId);
            check("https://search.example.com/mcp".equals(dto.url())
                    && dto.tools().size() == 1
                    && new JSONObject(dto.tools().get(0).inputSchema()).similar(new JSONObject(schemaJson))
                    && List.of("limit", "query").equals(dto.tools().get(0).parameterNames()),
                    "McpDataMapper preserves url, inputSchema, and derived parameter names");
        } finally {
            deleteRecursively(dir);
        }
    }

    private static void deleteRecursively(Path dir) throws Exception {
        try (var files = Files.walk(dir)) {
            for (Path file : files.sorted(Comparator.reverseOrder()).toList()) {
                Files.deleteIfExists(file);
            }
        }
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
        checks++;
    }
}
