package csc207.mcp.frameworks_and_drivers.data_access_object;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import csc207.mcp.entity.User;
import csc207.mcp.use_case.signup.SignupInputData;
import csc207.mcp.use_case.signup.SignupInteractor;
import csc207.mcp.use_case.signup.SignupOutputBoundary;
import csc207.mcp.use_case.signup.SignupOutputData;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Integration checks using disposable SQLite databases, not account data. */
class UniqueEmailTest {
    @TempDir
    Path directory;

    @Test
    void newDatabaseRejectsDuplicateEmails() {
        SqliteDatabaseManager database =
                new SqliteDatabaseManager(directory.resolve("new.db").toString());
        database.initializeTables();
        database.initializeTables();
        SqliteUserDataAccessObject dao = new SqliteUserDataAccessObject(database);
        dao.save(new User("one", "alice", "Alice@example.com", "hash"));
        assertEquals("one", dao.findByIdentifier("ALICE@example.com").getUserId(),
                "Email login agrees with uniqueness");

        Result result = new Result();
        new SignupInteractor(dao, result, password -> "encoded-hash")
                .execute(new SignupInputData("bob", "alice@example.com", "secret", "secret"));
        assertEquals(csc207.mcp.use_case.signup.SignupFailure.ALREADY_REGISTERED, result.error,
                "Use case reports duplicate email");
        assertNull(dao.findByIdentifier("bob"), "Rejected signup creates no account");

        assertThrows(IllegalArgumentException.class,
                () -> dao.save(new User("two", "bob", " alice@EXAMPLE.com ", "other-hash")),
                "Database must reject duplicate email even without precheck");
        assertEquals("hash", dao.findByIdentifier("alice").getPasswordHash(),
                "Original account is preserved");
    }

    @Test
    void upgradingAnExistingTableKeepsAccountsAndAddsUniqueness() throws Exception {
        SqliteDatabaseManager legacy =
                new SqliteDatabaseManager(directory.resolve("legacy.db").toString());
        try (var conn = legacy.getConnection(); var stmt = conn.createStatement()) {
            stmt.execute("CREATE TABLE users (user_id TEXT PRIMARY KEY, username TEXT UNIQUE,"
                    + " email TEXT, password_hash TEXT)");
            stmt.execute("INSERT INTO users VALUES ('1','a','same@example.com','h'),"
                    + "('2','b','SAME@example.com','h')");
        }
        assertThrows(RuntimeException.class, legacy::initializeTables,
                "Legacy conflicting accounts require explicit resolution");
        try (var conn = legacy.getConnection(); var stmt = conn.createStatement();
                var rows = stmt.executeQuery("SELECT count(*) FROM users")) {
            assertTrue(rows.next() && rows.getInt(1) == 2,
                    "Migration never deletes existing accounts");
        }

        try (var conn = legacy.getConnection(); var stmt = conn.createStatement()) {
            stmt.execute("UPDATE users SET email = 'different@example.com' WHERE user_id = '2'");
        }
        legacy.initializeTables();
        SqliteUserDataAccessObject upgraded = new SqliteUserDataAccessObject(legacy);
        assertNotNull(upgraded.findByIdentifier("SAME@example.com"),
                "Existing accounts survive successful upgrade");
        assertThrows(IllegalArgumentException.class,
                () -> upgraded.save(new User("3", "c", "same@example.com", "hash")),
                "Existing databases must gain email uniqueness");
    }

    private static final class Result implements SignupOutputBoundary {
        csc207.mcp.use_case.signup.SignupFailure error;

        @Override
        public void prepareSuccessView(SignupOutputData data) {
            throw new AssertionError("Duplicate email must not succeed");
        }

        @Override
        public void prepareFailView(csc207.mcp.use_case.signup.SignupFailure failure) {
            error = failure;
        }
    }
}
