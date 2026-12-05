package csc207.mcp.frameworks_and_drivers.data_access_object;

import static org.junit.jupiter.api.Assertions.assertTrue;

import csc207.mcp.entity.Mcp;
import csc207.mcp.entity.McpServer;
import csc207.mcp.entity.Tool;
import csc207.mcp.entity.User;
import csc207.mcp.use_case.mcp_data.McpData;
import csc207.mcp.use_case.mcp_data.McpDataMapper;
import java.nio.file.Path;
import java.util.List;
import org.json.JSONObject;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Checks for Mcp.url, Tool.inputSchema round-trip through SQLite DAOs. */
class McpUrlSchemaDaoTest {
    @TempDir
    Path dir;

    @Test
    void roundTripUrlAndInputSchema() throws Exception {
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
        assertTrue(catalog.size() == 1, "loadAllMcps returns inserted server");
        Mcp loaded = catalog.get(0);
        assertTrue("https://search.example.com/mcp".equals(loaded.getUrl()), "loadAllMcps preserves url");
        assertTrue(loaded.getTools().size() == 1, "loadAllMcps loads tools");
        Tool tool = loaded.getTools().get(0);
        assertTrue(new JSONObject(tool.getInputSchema()).similar(new JSONObject(schemaJson)),
                "loadAllMcps preserves full inputSchema");

        SqliteMcpkitDataAccessObject mcpkitDao = new SqliteMcpkitDataAccessObject(db);
        McpServer byId = mcpkitDao.getMcpById("m1");
        assertTrue(byId != null && "https://search.example.com/mcp".equals(byId.getUrl())
                && new JSONObject(byId.getTools().get(0).getInputSchema())
                        .similar(new JSONObject(schemaJson)),
                "getMcpById preserves url and inputSchema");

        List<McpServer> kit = mcpkitDao.getMcpkitByUserId("u1");
        assertTrue(kit.size() == 1 && "https://search.example.com/mcp".equals(kit.get(0).getUrl())
                && new JSONObject(kit.get(0).getTools().get(0).getInputSchema())
                        .similar(new JSONObject(schemaJson)),
                "getMcpkitByUserId preserves url and inputSchema");

        McpData dto = McpDataMapper.from(byId);
        assertTrue("https://search.example.com/mcp".equals(dto.url())
                && dto.tools().size() == 1
                && new JSONObject(dto.tools().get(0).inputSchema()).similar(new JSONObject(schemaJson))
                && List.of("limit", "query").equals(dto.tools().get(0).parameterNames()),
                "McpDataMapper preserves url, inputSchema, and derived parameter names");
    }
}
