package csc207.mcp.frameworks_and_drivers.data_access_object;

import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sun.net.httpserver.HttpServer;
import csc207.mcp.frameworks_and_drivers.gateway.UserDbHttpHandler;
import csc207.mcp.use_case.signup.SignupInputData;
import csc207.mcp.use_case.signup.SignupInteractor;
import csc207.mcp.use_case.signup.SignupOutputBoundary;
import csc207.mcp.use_case.signup.SignupOutputData;
import java.net.InetSocketAddress;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Exercises signup through real HTTP and SQLite, counting network requests. */
class SignupSingleRequestTest {
    @TempDir
    Path directory;

    private HttpServer server;

    @AfterEach
    void stopServer() {
        if (server != null) {
            server.stop(0);
        }
    }

    @Test
    void eachSignupSendsAtMostOneRequest() throws Exception {
        var database = new SqliteDatabaseManager(directory.resolve("users.db").toString());
        database.initializeTables();
        var sqlite = new SqliteUserDataAccessObject(database);
        var requests = new AtomicInteger();
        var handler = new UserDbHttpHandler(sqlite, "test-secret");
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/db/users", exchange -> {
            requests.incrementAndGet();
            handler.handle(exchange);
        });
        server.start();
        var http = new HttpUserDataAccessObject(new HttpDbClient(
                "http://127.0.0.1:" + server.getAddress().getPort(), "test-secret"));
        Result result = new Result();
        AtomicInteger identifiers = new AtomicInteger();
        var signup = new SignupInteractor(http, result, password -> "hash:" + password,
                () -> "user-" + identifiers.incrementAndGet());
        signup.execute(new SignupInputData("alice", "Alice@example.com", "secret", "secret"));
        assertTrue(requests.get() == 1, "Successful signup sends exactly one HTTP request");
        assertTrue(result.successes == 1 && result.failures == 0, "Saved account reports success");
        assertTrue(sqlite.findByIdentifier("alice") != null, "Account was persisted");

        signup.execute(new SignupInputData("alice", "other@example.com", "other", "other"));
        assertTrue(requests.get() == 2, "Duplicate username sends one save request");
        assertTrue(result.failures == 1 && result.successes == 1, "409 username conflict reports failure");
        signup.execute(new SignupInputData("bob", " alice@EXAMPLE.com ", "other", "other"));
        assertTrue(requests.get() == 3, "Duplicate email sends one save request");
        assertTrue(result.failures == 2 && result.successes == 1, "409 email conflict reports failure");
        assertTrue(result.error == csc207.mcp.use_case.signup.SignupFailure.ALREADY_REGISTERED,
                "Duplicate-account message is presented");
        assertTrue(sqlite.findByIdentifier("alice").getPasswordHash().equals("hash:secret"),
                "Duplicate attempts preserve the original credentials");
        assertTrue(sqlite.findByIdentifier("bob") == null, "Duplicate email creates no second account");
        signup.execute(new SignupInputData("carol", "carol@example.com", "secret", "different"));
        assertTrue(requests.get() == 3, "Invalid local input sends no HTTP request");
        assertTrue(result.failures == 3, "Invalid local input reports failure");
    }

    private static final class Result implements SignupOutputBoundary {
        int successes;
        int failures;
        csc207.mcp.use_case.signup.SignupFailure error;
        @Override public void prepareSuccessView(SignupOutputData data) { successes++; }
        @Override public void prepareFailView(csc207.mcp.use_case.signup.SignupFailure failure) {
            failures++;
            error = failure;
        }
    }
}
