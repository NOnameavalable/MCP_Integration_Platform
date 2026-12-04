package csc207.mcp.frameworks_and_drivers.data_access_object;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

public class SqliteDatabaseManager {
    private final String dbUrl;

    public SqliteDatabaseManager(String dbFilePath) {
        this.dbUrl = "jdbc:sqlite:" + dbFilePath;
        ensureParentDirectoryExists(dbFilePath);
    }

    private void ensureParentDirectoryExists(String dbFilePath) {
        Path dbPath = Path.of(dbFilePath);
        Path parentDir = dbPath.getParent();
        if (parentDir != null) {
            try {
                Files.createDirectories(parentDir);
            } catch (IOException e) {
                throw new RuntimeException("Failed to create parent directory: " + parentDir, e);
            }
        }
    }

    public void initializeTables() {
        String createTableSql = """
                    CREATE TABLE IF NOT EXISTS users (
                        user_id TEXT PRIMARY KEY,
                        username TEXT NOT NULL UNIQUE,
                        email TEXT NOT NULL,
                        password_hash TEXT NOT NULL
                    )
                """;

        String createApiKeysTable = """
                    CREATE TABLE IF NOT EXISTS api_keys (
                        key_id TEXT PRIMARY KEY,
                        owner_user_id TEXT NOT NULL,
                        key_hash TEXT NOT NULL UNIQUE,
                        display_prefix TEXT NOT NULL,
                        created_at TEXT NOT NULL,
                        last_used_at TEXT,
                        revoked_at TEXT,
                        FOREIGN KEY (owner_user_id) REFERENCES users(user_id) ON DELETE CASCADE
                    );
                """;

        String createMcpServersTable = """
                    CREATE TABLE IF NOT EXISTS mcp_servers (
                        mcp_id TEXT PRIMARY KEY,
                        name TEXT NOT NULL UNIQUE,
                        description TEXT NOT NULL,
                        url TEXT NOT NULL
                    );
                """;

        String createToolsTable = """
                    CREATE TABLE IF NOT EXISTS tools (
                        mcp_id TEXT NOT NULL,
                        name TEXT NOT NULL,
                        description TEXT NOT NULL,
                        parameters_json TEXT NOT NULL,
                        PRIMARY KEY (mcp_id, name),
                        FOREIGN KEY (mcp_id) REFERENCES mcp_servers(mcp_id) ON DELETE CASCADE
                );
                """;

        String createUserMcpkitTable = """
                    CREATE TABLE IF NOT EXISTS user_mcpkit (
                        user_id TEXT NOT NULL,
                        mcp_id TEXT NOT NULL,
                        PRIMARY KEY (user_id, mcp_id),
                        FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE,
                        FOREIGN KEY (mcp_id) REFERENCES mcp_servers(mcp_id) ON DELETE CASCADE
                    );
                """;

        try (Connection conn = DriverManager.getConnection(dbUrl);
                Statement stmt = conn.createStatement()) {
            stmt.execute("PRAGMA journal_mode = WAL;");
            stmt.execute("PRAGMA busy_timeout = 5000;");
            stmt.execute(createTableSql);
            // Also upgrades existing tables; conflicting accounts are never deleted.
            stmt.execute("CREATE UNIQUE INDEX IF NOT EXISTS users_email_unique "
                    + "ON users(trim(email) COLLATE NOCASE)");
            stmt.execute(createApiKeysTable);
            stmt.execute(createMcpServersTable);
            stmt.execute(createToolsTable);
            stmt.execute(createUserMcpkitTable);
        } catch (SQLException e) {
            throw new RuntimeException("Failed to initialize tables", e);
        }
    }

    public Connection getConnection() throws SQLException {
        Connection conn = DriverManager.getConnection(dbUrl);
        try (Statement stmt = conn.createStatement()) {
            stmt.execute("PRAGMA foreign_keys = ON;");
            stmt.execute("PRAGMA busy_timeout = 5000;");
        }
        return conn;
    }

}