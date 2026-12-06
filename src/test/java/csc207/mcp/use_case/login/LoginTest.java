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
import csc207.mcp.interface_adapter.notice.CommonNotices;
import csc207.mcp.interface_adapter.notice.Notice;
import csc207.mcp.interface_adapter.notice.NoticeType;
import csc207.mcp.interface_adapter.notice.NoticeViewModel;
import csc207.mcp.use_case.common.DataAccessException;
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
        assertEquals(LoginFailure.USER_NOT_FOUND, result.error);
    }

    @Test
    void wrongPasswordIsRejectedWithADifferentMessage() {
        interactor.excute(new LoginInputData("alice", "wrong"));
        assertEquals(0, result.successes);
        assertEquals(1, result.failures);
        assertEquals(LoginFailure.WRONG_PASSWORD, result.error,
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
    void dataAccessFailuresAreReportedByKind() {
        for (DataAccessException.Kind kind : DataAccessException.Kind.values()) {
            Result out = new Result();
            LoginInteractor failing = new LoginInteractor(identifier -> {
                throw new DataAccessException(kind, "test");
            }, out, (password, hash) -> true);
            failing.excute(new LoginInputData("alice", "secret"));
            assertEquals(1, out.failures);
            assertEquals(LoginFailure.from(kind), out.error, "kind " + kind);
        }
    }

    @Test
    void emptyFieldsAreRejectedBeforeLookingUpTheUser() {
        java.util.concurrent.atomic.AtomicInteger lookups =
                new java.util.concurrent.atomic.AtomicInteger();
        LoginDataAccessInterface dao = identifier -> {
            lookups.incrementAndGet();
            return null;
        };
        Result blankIdentifier = new Result();
        new LoginInteractor(dao, blankIdentifier, (password, hash) -> true)
                .excute(new LoginInputData("  ", "secret"));
        assertEquals(LoginFailure.MISSING_IDENTIFIER, blankIdentifier.error);

        Result emptyPassword = new Result();
        new LoginInteractor(dao, emptyPassword, (password, hash) -> true)
                .excute(new LoginInputData("alice", ""));
        assertEquals(LoginFailure.MISSING_PASSWORD, emptyPassword.error);

        Result nullIdentifier = new Result();
        new LoginInteractor(dao, nullIdentifier, (password, hash) -> true)
                .excute(new LoginInputData(null, "secret"));
        assertEquals(LoginFailure.MISSING_IDENTIFIER, nullIdentifier.error);

        Result nullPassword = new Result();
        new LoginInteractor(dao, nullPassword, (password, hash) -> true)
                .excute(new LoginInputData("alice", null));
        assertEquals(LoginFailure.MISSING_PASSWORD, nullPassword.error);
        assertEquals(0, lookups.get(), "no lookup for an incomplete form");
    }

    @Test
    void presenterShowsEveryFailureAsAToast() {
        LoginViewModel model = new LoginViewModel();
        NoticeViewModel notices = new NoticeViewModel(Runnable::run);
        List<Notice> shown = new ArrayList<>();
        notices.setListener(shown::add);
        var presenter = new csc207.mcp.interface_adapter.login.LoginPresenter(
                model, notices, Runnable::run);

        presenter.prepareFailView(LoginFailure.USER_NOT_FOUND);
        presenter.prepareFailView(LoginFailure.WRONG_PASSWORD);
        assertEquals(2, shown.size());
        assertEquals(shown.get(0), shown.get(1),
                "an unknown account and a wrong password look the same");
        assertEquals(NoticeType.ERROR, shown.get(0).type());
        assertFalse(model.isSuccessful(), "the form leaves its busy state");

        shown.clear();
        presenter.prepareFailView(LoginFailure.MISSING_IDENTIFIER);
        presenter.prepareFailView(LoginFailure.MISSING_PASSWORD);
        assertEquals(List.of("Enter your username or email", "Enter your password"),
                shown.stream().map(Notice::title).toList());

        shown.clear();
        presenter.prepareFailView(LoginFailure.SERVER_UNREACHABLE);
        presenter.prepareFailView(LoginFailure.NOT_CONFIGURED);
        presenter.prepareFailView(LoginFailure.UNEXPECTED);
        assertEquals(List.of(CommonNotices.serverUnreachable(), CommonNotices.notConfigured(),
                CommonNotices.unexpected()), shown);
    }

    @Test
    void factoryAssemblyUpdatesTheViewModel() {
        Pbkdf2PasswordHasher hasher = new Pbkdf2PasswordHasher();
        User carol = new User("u3", "carol", "carol@example.test", hasher.hash("pw"));
        LoginViewModel model = new LoginViewModel();
        NoticeViewModel notices = new NoticeViewModel(Runnable::run);
        List<Notice> shown = new ArrayList<>();
        notices.setListener(shown::add);
        WiredController<LoginController> wired = LoginFactory.create(
                identifier -> "carol".equals(identifier) ? carol : null, model, notices,
                Runnable::run);

        wired.controller().execute("carol", "pw");
        assertTrue(model.isSuccessful(), "real hashing verifies the right password");
        assertEquals("u3", model.getUserId());

        wired.controller().execute("carol", "nope");
        assertFalse(model.isSuccessful());
        assertTrue(model.getUserId().isEmpty(), "a failure clears the previous success");
        assertEquals(List.of("Can't log in"), shown.stream().map(Notice::title).toList(),
                "a wrong password shows one toast");

        shown.clear();
        wired.onRequestFailure().run();
        assertFalse(model.isSuccessful());
        assertEquals(List.of(CommonNotices.unexpected()), shown,
                "a request failure shows one toast");
    }

    private static final class Result implements LoginOutputBoundary {
        int successes;
        int failures;
        LoginFailure error;
        LoginOutputData output;

        @Override
        public void prepareSuccessView(LoginOutputData data) {
            successes++;
            output = data;
        }

        @Override
        public void prepareFailView(LoginFailure failure) {
            failures++;
            error = failure;
        }
    }
}
