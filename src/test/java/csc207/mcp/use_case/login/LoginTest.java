package csc207.mcp.use_case.login;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import csc207.mcp.app.LoginFactory;
import csc207.mcp.entity.User;
import csc207.mcp.frameworks_and_drivers.security.Pbkdf2PasswordHasher;
import csc207.mcp.app.WiredController;
import csc207.mcp.interface_adapter.login.LoginController;
import csc207.mcp.interface_adapter.login.LoginViewModel;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Checks the login interactor and its presenter wiring; no network, database, or UI. */
class LoginTest {
    private static final User ALICE =
            new User("u1", "alice", "alice@example.test", "hash:secret");

    private final Map<String, User> users = new HashMap<>();
    private final List<String> lookups = new ArrayList<>();
    private Result result;
    private LoginInteractor interactor;

    @BeforeEach
    void setUp() {
        users.put("alice", ALICE);
        users.put("alice@example.test", ALICE);
        result = new Result();
        LoginDataAccessInterface dao = identifier -> {
            lookups.add(identifier);
            return users.get(identifier);
        };
        interactor = new LoginInteractor(dao, result,
                (password, hash) -> ("hash:" + password).equals(hash));
    }

    @Test
    void correctPasswordLogsInWithTheUsersDetails() {
        interactor.excute(new LoginInputData("alice", "secret"));
        assertEquals(1, result.successes);
        assertEquals(0, result.failures);
        assertEquals("u1", result.output.getUserId());
        assertEquals("alice", result.output.getUsername());
        assertEquals("alice@example.test", result.output.getEmail());
    }

    @Test
    void emailWorksAsTheIdentifier() {
        interactor.excute(new LoginInputData("alice@example.test", "secret"));
        assertEquals(1, result.successes, "the DAO resolves the email to the same account");
        assertEquals(List.of("alice@example.test"), lookups,
                "the identifier is passed to the DAO as entered");
    }

    @Test
    void unknownUserIsRejected() {
        interactor.excute(new LoginInputData("mallory", "secret"));
        assertEquals(0, result.successes);
        assertEquals(1, result.failures);
        assertNull(result.output);
        assertFalse(result.error.isBlank(), "an unknown user gets a message");
    }

    @Test
    void wrongPasswordIsRejectedWithADifferentMessage() {
        interactor.excute(new LoginInputData("mallory", "secret"));
        String unknownUserMessage = result.error;
        interactor.excute(new LoginInputData("alice", "wrong"));
        assertEquals(0, result.successes);
        assertEquals(2, result.failures);
        assertFalse(result.error.equals(unknownUserMessage),
                "a wrong password is reported differently from an unknown user");
    }

    @Test
    void passwordIsVerifiedAgainstTheStoredHashNotCompared() {
        users.put("bob", new User("u2", "bob", "bob@example.test", "secret"));
        interactor.excute(new LoginInputData("bob", "secret"));
        assertEquals(1, result.failures,
                "a password equal to the stored value but not matching its hash is rejected");
    }

    @Test
    void factoryAssemblyUpdatesTheViewModel() {
        Pbkdf2PasswordHasher hasher = new Pbkdf2PasswordHasher();
        User carol = new User("u3", "carol", "carol@example.test", hasher.hash("pw"));
        LoginViewModel model = new LoginViewModel();
        WiredController<LoginController> wired = LoginFactory.create(
                identifier -> "carol".equals(identifier) ? carol : null, model, Runnable::run);

        wired.controller().execute("carol", "pw");
        assertTrue(model.isSuccessful(), "real hashing verifies the right password");
        assertEquals("u3", model.getUserId());

        wired.controller().execute("carol", "nope");
        assertFalse(model.isSuccessful());
        assertFalse(model.getErrorMessage().isBlank());
        assertTrue(model.getUserId().isEmpty(), "a failure clears the previous success");

        wired.onRequestFailure().run();
        assertFalse(model.isSuccessful());
        assertFalse(model.getErrorMessage().isBlank(), "a request failure shows a message");
    }

    private static final class Result implements LoginOutputBoundary {
        int successes;
        int failures;
        String error;
        LoginOutputData output;

        @Override
        public void prepareSuccessView(LoginOutputData data) {
            successes++;
            output = data;
        }

        @Override
        public void prepareFailView(String errorMessage) {
            failures++;
            error = errorMessage;
        }
    }
}
