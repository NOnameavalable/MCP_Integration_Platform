package csc207.mcp.frameworks_and_drivers.data_access_object;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

/** Opens connections to the SQLite database file and creates its tables. */
public class SqliteDatabaseManager {
  private final String dbUrl;

  /** Uses the database at {@code dbFilePath}, creating its parent directory if needed. */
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

  /** Creates any tables that do not exist yet. */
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

    // MCP fields are copied, not foreign keys, so history survives catalog changes.
    String createCallRecordsTable = """
                    CREATE TABLE IF NOT EXISTS call_records (
                        record_id INTEGER PRIMARY KEY AUTOINCREMENT,
                        user_id TEXT NOT NULL,
                        key_prefix TEXT NOT NULL,
                        mcp_id TEXT NOT NULL,
                        mcp_name TEXT NOT NULL,
                        tool_name TEXT NOT NULL,
                        started_at TEXT NOT NULL,
                        duration_ms INTEGER NOT NULL,
                        outcome TEXT NOT NULL,
                        FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE
                    );
                """;

    // Hourly totals outlive the per-user call_records cap, so the usage chart stays exact.
    String createCallUsageTable = """
                    CREATE TABLE IF NOT EXISTS call_usage_hourly (
                        user_id TEXT NOT NULL,
                        hour_start TEXT NOT NULL,
                        call_count INTEGER NOT NULL,
                        success_count INTEGER NOT NULL,
                        total_duration_ms INTEGER NOT NULL,
                        PRIMARY KEY (user_id, hour_start),
                        FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE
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
      stmt.execute(createCallRecordsTable);
      stmt.execute("CREATE INDEX IF NOT EXISTS call_records_user_recent "
          + "ON call_records(user_id, record_id DESC)");
      stmt.execute(createCallUsageTable);
    } catch (SQLException e) {
      throw new RuntimeException("Failed to initialize tables", e);
    }
  }

  /** Opens a new connection to the database; the caller closes it. */
  public Connection getConnection() throws SQLException {
    Connection conn = DriverManager.getConnection(dbUrl);
    try (Statement stmt = conn.createStatement()) {
      stmt.execute("PRAGMA foreign_keys = ON;");
      stmt.execute("PRAGMA busy_timeout = 5000;");
    }
    return conn;
  }

}