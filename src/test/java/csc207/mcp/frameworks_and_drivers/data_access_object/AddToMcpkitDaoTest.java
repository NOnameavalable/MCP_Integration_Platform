package csc207.mcp.frameworks_and_drivers.data_access_object;

import csc207.mcp.entity.McpServer;
import csc207.mcp.entity.User;
import csc207.mcp.interface_adapter.list_mcpkit.ListMcpkitController;
import csc207.mcp.interface_adapter.list_mcpkit.ListMcpkitPresenter;
import csc207.mcp.interface_adapter.mcpkit.McpkitViewModel;
import csc207.mcp.use_case.add_to_mcpkit.AddToMcpkitInputData;
import csc207.mcp.use_case.add_to_mcpkit.AddToMcpkitInteractor;
import csc207.mcp.use_case.add_to_mcpkit.AddToMcpkitOutputBoundary;
import csc207.mcp.use_case.add_to_mcpkit.AddToMcpkitOutputData;
import csc207.mcp.use_case.list_mcpkit.ListMcpkitDataAccessInterface;
import csc207.mcp.use_case.list_mcpkit.ListMcpkitInteractor;
import csc207.mcp.use_case.mcp_data.McpData;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.Comparator;
import java.util.List;
import org.json.JSONObject;

/** Integration checks against a disposable SQLite database. Run through main(). */
public final class AddToMcpkitDaoTest {
    private static int checks;

    public static void main(String[] args) throws Exception {
        Path directory = Files.createTempDirectory("add-to-mcpkit-dao-test");
        try {
            SqliteDatabaseManager database = new SqliteDatabaseManager(directory.resolve("test.db").toString());
            database.initializeTables();
            SqliteUserDataAccessObject users = new SqliteUserDataAccessObject(database);
            users.save(new User("u1", "alice", "alice@example.com", "hash"));
            users.save(new User("u2", "bob", "bob@example.com", "other-hash"));
            try (var conn = database.getConnection(); var stmt = conn.createStatement()) {
                stmt.execute("INSERT INTO mcp_servers (mcp_id, name, description, url) VALUES "
                        + "('m1', 'Weather', 'Weather MCP', 'https://weather.example.com/mcp'), "
                        + "('m2', 'Search', 'Search MCP', 'https://search.example.com/mcp')");
                stmt.execute("INSERT INTO tools VALUES ('m1', 'forecast', 'Get forecast', "
                        + "'{\"type\":\"object\",\"properties\":{\"city\":{\"type\":\"string\"}},\"required\":[\"city\"]}')");
            }

            SqliteMcpkitDataAccessObject dao = new SqliteMcpkitDataAccessObject(database);
            check(!dao.exists("missing", "m1"), "missing user returns false");
            check(!dao.exists("u1", "missing"), "missing MCP returns false");
            check(dao.exists("u1", "m1") && dao.getMcpkitByUserId("u1").isEmpty(),
                    "existence check does not require an existing membership");

            List<McpServer> returned = dao.save("u1", "m1");
            check(returned.size() == 1 && returned.get(0).getMcpId().equals("m1"),
                    "save returns the MCP kit including the new entry");
            McpServer weather = dao.getMcpkitByUserId("u1").getFirst();
            check(weather.getMcpId().equals("m1") && weather.getDescription().equals("Weather MCP")
                    && weather.getUrl().equals("https://weather.example.com/mcp")
                    && weather.getTools().get(0).getName().equals("forecast")
                    && new JSONObject(weather.getTools().get(0).getInputSchema())
                            .getJSONObject("properties").has("city"),
                    "restores MCP metadata, url, tools, and inputSchema");

            Result result = new Result(dao);
            AddToMcpkitInteractor interactor = new AddToMcpkitInteractor(dao, result);
            interactor.excute(new AddToMcpkitInputData("u1", "m2"));
            interactor.excute(new AddToMcpkitInputData("u1", "m2"));
            check(result.successes == 1 && result.failures == 1, "real DAO supports addition and duplicate rejection");

            expectSqlFailure(() -> dao.save("u1", "missing"), "foreign key rejects an unknown MCP");
            expectSqlFailure(() -> dao.save("missing", "m1"), "foreign key rejects an unknown user");
            check(dao.getMcpkitByUserId("u2").isEmpty(), "other user's MCP kit is unchanged");
            User alice = users.findByIdentifier("alice");
            check(alice.getEmail().equals("alice@example.com") && alice.getPasswordHash().equals("hash"),
                    "MCP kit writes preserve account fields");

            McpkitViewModel model = new McpkitViewModel();
            new ListMcpkitController(new ListMcpkitInteractor(dao, new ListMcpkitPresenter(model, Runnable::run)))
                    .execute("u1");
            List<String> listedIds = model.getState().getMcpkitList().stream().map(McpData::mcpId).sorted().toList();
            check(model.getState().getStatus() && listedIds.equals(List.of("m1", "m2")),
                    "ListMcpkit refreshes the view with both persisted entries and no duplicate");

            SqliteDatabaseManager emptyDatabase = new SqliteDatabaseManager(directory.resolve("empty.db").toString());
            SqliteMcpkitDataAccessObject unavailableDao = new SqliteMcpkitDataAccessObject(emptyDatabase);
            expectSqlFailure(() -> unavailableDao.exists("u1", "m1"), "existence check propagates a database error");
            System.out.println("Add-to-MCP kit DAO checks passed: " + checks);
        } finally {
            try (var files = Files.walk(directory)) {
                for (Path file : files.sorted(Comparator.reverseOrder()).toList()) {
                    Files.deleteIfExists(file);
                }
            }
        }
    }

    private static final class Result implements AddToMcpkitOutputBoundary {
        private final ListMcpkitDataAccessInterface dao;
        private int successes;
        private int failures;

        private Result(ListMcpkitDataAccessInterface dao) {
            this.dao = dao;
        }

        public void prepareSuccessView(AddToMcpkitOutputData data) {
            successes++;
            check(data.getMcpkitList().stream().map(mcp -> mcp.mcpId()).toList()
                    .equals(dao.getMcpkitByUserId("u1").stream().map(McpServer::getMcpId).toList()),
                    "success presents the committed MCP kit");
        }

        public void prepareFailView(String message) {
            failures++;
        }
    }

    private static void expectSqlFailure(Runnable operation, String message) {
        try {
            operation.run();
            throw new AssertionError(message);
        } catch (IllegalStateException e) {
            check(e.getCause() instanceof SQLException, message);
        }
    }

    private static void check(boolean condition, String message) {
        if (!condition) { throw new AssertionError(message); }
        checks++;
    }
}
