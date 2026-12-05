package csc207.mcp.use_case.signup;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import csc207.mcp.app.SignupFactory;
import csc207.mcp.entity.User;
import csc207.mcp.frameworks_and_drivers.security.Pbkdf2PasswordHasher;
import csc207.mcp.interface_adapter.signup.SignupController;
import csc207.mcp.interface_adapter.signup.SignupPresenter;
import csc207.mcp.interface_adapter.signup.SignupViewModel;
import csc207.mcp.interface_adapter.notice.CommonNotices;
import csc207.mcp.interface_adapter.notice.Notice;
import csc207.mcp.interface_adapter.notice.NoticeType;
import csc207.mcp.interface_adapter.notice.NoticeViewModel;
import csc207.mcp.use_case.common.DataAccessException;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

/** Signup checks; no network, database, or UI is required. */
class SignupTest {
    private static SignupInputData valid() {
        return new SignupInputData(" alice ", " alice@example.test ", " secret ", " secret ");
    }

    @Test
    void successfulRegistration() {
        MemoryDao dao = new MemoryDao();
        Result result = new Result();
        SignupInteractor interactor = new SignupInteractor(dao, result, p -> "hash:" + p, () -> "u1");
        interactor.execute(valid());
        User saved = dao.users.get("alice");
        assertTrue(result.successes == 1 && result.failures == 0, "one success");
        assertTrue(saved != null && dao.saves == 1, "saved exactly once");
        assertTrue(saved.getUserId().equals("u1"), "generated identity stored");
        assertTrue(saved.getUsername().equals("alice"), "username stripped");
        assertTrue(saved.getEmail().equals("alice@example.test"), "email stripped");
        assertTrue(saved.getPasswordHash().equals("hash: secret "), "password whitespace preserved for hashing");
        assertTrue(result.output.getUserId().equals("u1"), "safe output identity");
        assertTrue(result.output.getUsername().equals("alice"), "safe output username");
        assertTrue(result.output.getEmail().equals("alice@example.test"), "safe output email");
    }

    @Test
    void validationFailures() {
        SignupInputData[] invalid = {
            null,
            new SignupInputData(null, "a@example.test", "secret", "secret"),
            new SignupInputData("  ", "a@example.test", "secret", "secret"),
            new SignupInputData("alice", null, "secret", "secret"),
            new SignupInputData("alice", "alice", "secret", "secret"),
            new SignupInputData("alice", "a b@example.test", "secret", "secret"),
            new SignupInputData("alice", "a@@example.test", "secret", "secret"),
            new SignupInputData("alice", "a@example.test", null, null),
            new SignupInputData("alice", "a@example.test", "  ", "  "),
            new SignupInputData("alice", "a@example.test", "secret", null),
            new SignupInputData("alice", "a@example.test", "secret", "other")
        };
        for (SignupInputData input : invalid) {
            MemoryDao dao = new MemoryDao();
            Result result = new Result();
            new SignupInteractor(dao, result, p -> { throw new AssertionError("Must not hash invalid input"); })
                    .execute(input);
            assertTrue(result.failures == 1 && result.successes == 0, "validation failure reported");
            assertTrue(dao.saves == 0, "invalid request does not touch DAO");
        }
    }

    @Test
    void duplicateAndStorageFailures() {
        MemoryDao duplicate = new MemoryDao();
        User existing = new User("old", "alice", "old@example.test", "old-hash");
        duplicate.users.put("alice", existing);
        Result result = new Result();
        new SignupInteractor(duplicate, result, p -> "encoded-hash")
                .execute(valid());
        assertTrue(result.failures == 1 && duplicate.saves == 1, "duplicate rejected");
        assertTrue(duplicate.users.get("alice") == existing, "existing account unchanged");

        for (int failure = 1; failure <= 2; failure++) {
            MemoryDao dao = new MemoryDao();
            dao.failure = failure;
            Result output = new Result();
            new SignupInteractor(dao, output, p -> "encoded-hash", () -> "u1").execute(valid());
            assertTrue(output.failures == 1 && output.successes == 0, "save failure or duplicate reported");
            assertTrue(dao.users.isEmpty(), "failed operation saves no user in test DAO");
            assertEquals(failure == 1 ? SignupFailure.UNEXPECTED : SignupFailure.ALREADY_REGISTERED,
                    output.error, "storage failure and duplicate are told apart");
        }
    }

    @Test
    void dataAccessFailuresAreReportedByKind() {
        for (DataAccessException.Kind kind : DataAccessException.Kind.values()) {
            Result out = new Result();
            new SignupInteractor(user -> { throw new DataAccessException(kind, "test"); },
                    out, p -> "hash", () -> "u1").execute(valid());
            assertEquals(1, out.failures);
            assertEquals(SignupFailure.from(kind), out.error, "kind " + kind);
        }
    }

    @Test
    void presenterShowsEveryResultAsAToast() {
        SignupViewModel model = new SignupViewModel();
        NoticeViewModel notices = new NoticeViewModel(Runnable::run);
        java.util.List<Notice> shown = new java.util.ArrayList<>();
        notices.setListener(shown::add);
        SignupPresenter presenter = new SignupPresenter(model, notices, Runnable::run);

        presenter.prepareFailView(SignupFailure.MISSING_USERNAME);
        presenter.prepareFailView(SignupFailure.INVALID_EMAIL);
        presenter.prepareFailView(SignupFailure.MISSING_PASSWORD);
        presenter.prepareFailView(SignupFailure.PASSWORDS_DO_NOT_MATCH);
        presenter.prepareFailView(SignupFailure.ALREADY_REGISTERED);
        assertEquals(java.util.List.of("Enter a username", "Enter a valid email address",
                "Enter a password", "Passwords don't match", "Account already exists"),
                shown.stream().map(Notice::title).toList(), "form errors are toasts");
        assertTrue(shown.stream().allMatch(n -> n.type() == NoticeType.ERROR));
        assertFalse(model.isSuccessful(), "the form leaves its busy state");

        shown.clear();
        presenter.prepareFailView(SignupFailure.SERVER_UNREACHABLE);
        presenter.prepareFailView(SignupFailure.NOT_CONFIGURED);
        presenter.prepareFailView(SignupFailure.UNEXPECTED);
        presenter.prepareRequestFailureView();
        assertEquals(java.util.List.of(CommonNotices.serverUnreachable(), CommonNotices.notConfigured(),
                CommonNotices.unexpected(), CommonNotices.unexpected()), shown);

        shown.clear();
        presenter.prepareSuccessView(new SignupOutputData("u1", "alice", "a@example.test"));
        assertTrue(model.isSuccessful());
        assertEquals(1, shown.size());
        assertEquals(NoticeType.SUCCESS, shown.get(0).type(), "success is a toast");
        assertTrue(shown.get(0).message().contains("alice"), "the welcome names the user");
    }

    @Test
    void hashingAndIdentityFailures() {
        MemoryDao dao = new MemoryDao();
        Result result = new Result();
        new SignupInteractor(dao, result, p -> { throw new IllegalStateException("secret"); })
                .execute(valid());
        assertTrue(result.failures == 1 && dao.saves == 0, "hash failure prevents save");
        assertEquals(SignupFailure.UNEXPECTED, result.error, "hash error reported as unexpected");
        Result identityFailure = new Result();
        new SignupInteractor(dao, identityFailure, p -> "encoded-hash", () -> " ").execute(valid());
        assertTrue(identityFailure.failures == 1 && dao.saves == 0, "invalid generated ID prevents save");
    }

    @Test
    void presentationIntegration() {
        MemoryDao dao = new MemoryDao();
        SignupViewModel model = new SignupViewModel();
        AtomicInteger events = new AtomicInteger();
        AtomicInteger navigation = new AtomicInteger();
        javafx.beans.binding.BooleanBinding successful = javafx.beans.binding.Bindings.createBooleanBinding(
                model::isSuccessful, model.stateProperty());
        assertFalse(successful.get(), "JavaFX binding starts unsuccessful");
        javafx.beans.value.ChangeListener<SignupViewModel.Result> listener = (observable, oldState, newState) -> {
            assertTrue(newState == model.getState(), "JavaFX listener sees complete current state");
            events.incrementAndGet();
            if (newState.isSuccessful()) {
                navigation.incrementAndGet();
            }
        };
        model.stateProperty().addListener(listener);
        SignupPresenter presenter = new SignupPresenter(model, new NoticeViewModel(Runnable::run), Runnable::run);
        SignupController controller = new SignupController(
                new SignupInteractor(dao, presenter, p -> "encoded-hash", () -> "u1"));
        controller.execute("alice", "alice@example.test", "secret", "secret");
        assertTrue(model.isSuccessful() && model.getUserId().equals("u1"), "controller-to-model success");
        assertTrue(successful.get() && navigation.get() == 1, "success navigation once");
        controller.execute("alice", "alice@example.test", "secret", "secret");
        assertFalse(model.isSuccessful(), "failure replaces success");
        assertFalse(successful.get(), "JavaFX binding reflects failure");
        assertTrue(model.getUserId().isEmpty() && model.getEmail().isEmpty(), "stale success cleared");
        controller.execute("alice", "alice@example.test", "secret", "secret");
        assertTrue(events.get() == 3 && navigation.get() == 1, "repeated failure notifies without navigation");
        model.stateProperty().removeListener(listener);
        presenter.prepareFailView(SignupFailure.MISSING_USERNAME);
        assertTrue(events.get() == 3, "listener can be removed");
        successful.dispose();

        Result throwingPresenter = new Result() {
            @Override public void prepareSuccessView(SignupOutputData output) {
                throw new IllegalStateException("presentation failure");
            }
        };
        MemoryDao savedDao = new MemoryDao();
        try {
            new SignupInteractor(savedDao, throwingPresenter, p -> "hash", () -> "u2").execute(valid());
            throw new AssertionError("Expected presenter exception");
        } catch (IllegalStateException expected) {
            assertTrue(savedDao.users.size() == 1 && throwingPresenter.failures == 0,
                    "presentation error is not mislabeled as save failure");
        }
    }

    @Test
    void realHashingAndAssembly() {
        Pbkdf2PasswordHasher hasher = new Pbkdf2PasswordHasher();
        String first = hasher.hash(" secret ");
        String second = hasher.hash(" secret ");
        assertTrue(!first.equals(second), "random salts produce distinct encodings");
        assertTrue(hasher.matches(" secret ", first), "correct password verifies");
        assertTrue(!hasher.matches("secret", first), "password whitespace matters");
        assertTrue(!hasher.matches("wrong", first), "wrong password rejected");
        assertTrue(!hasher.matches(null, first), "null password rejected");
        assertTrue(!hasher.matches("secret", "bad-format"), "malformed encoding rejected");
        assertTrue(!hasher.matches("secret", "pbkdf2-sha256$999999999$xx$xx"), "unbounded work factor rejected");
        MemoryDao dao = new MemoryDao();
        SignupViewModel model = new SignupViewModel();
        AtomicInteger navigation = new AtomicInteger();
        model.stateProperty().addListener((observable, oldState, newState) -> {
            if (newState.isSuccessful()) {
                navigation.incrementAndGet();
            }
        });
        SignupController controller = SignupFactory.create(dao, model, new NoticeViewModel(Runnable::run), Runnable::run).controller();
        controller.execute("bob", "bob@example.test", "password", "password");
        assertTrue(model.isSuccessful() && navigation.get() == 1, "production assembly runs registration");
        assertTrue(hasher.matches("password", dao.users.get("bob").getPasswordHash()), "saved hash usable by login");
        assertTrue(!dao.users.get("bob").getPasswordHash().equals("password"), "plaintext not saved");
    }

    @Test
    void dispatchedPresentation() {
        SignupViewModel model = new SignupViewModel();
        java.util.List<Runnable> queue = new java.util.ArrayList<>();
        AtomicInteger navigation = new AtomicInteger();
        AtomicInteger events = new AtomicInteger();
        model.stateProperty().addListener((observable, oldState, newState) -> {
            events.incrementAndGet();
            if (newState.isSuccessful()) {
                assertTrue(model.isSuccessful(), "success state is set before navigation");
                navigation.incrementAndGet();
            }
        });
        SignupPresenter presenter = new SignupPresenter(model, new NoticeViewModel(Runnable::run), queue::add);
        SignupViewModel.Result initial = model.getState();
        presenter.prepareSuccessView(new SignupOutputData("u1", "alice", "alice@example.test"));
        assertTrue(queue.size() == 1 && model.getState() == initial, "worker result is queued, not applied immediately");
        assertTrue(navigation.get() == 0 && events.get() == 0, "navigation and listeners wait for UI dispatch");
        queue.remove(0).run();
        SignupViewModel.Result success = model.getState();
        assertTrue(navigation.get() == 1 && events.get() == 1, "one dispatched success notification");
        presenter.prepareFailView(SignupFailure.PASSWORDS_DO_NOT_MATCH);
        assertTrue(model.getState() == success, "failure also waits for UI dispatch");
        queue.remove(0).run();
        assertTrue(!model.isSuccessful() && model.getUserId().isEmpty(), "failure atomically clears old success data");
        assertTrue(success.isSuccessful() && success.getUsername().equals("alice"), "previous snapshot is immutable");
        assertTrue(navigation.get() == 1 && events.get() == 2, "failure does not navigate");
        assertTrue(!(model.stateProperty() instanceof javafx.beans.property.Property), "view receives a truly read-only property");
    }

    private static class Result implements SignupOutputBoundary {
        int successes;
        int failures;
        SignupFailure error;
        SignupOutputData output;
        @Override public void prepareSuccessView(SignupOutputData data) { successes++; output = data; }
        @Override public void prepareFailView(SignupFailure failure) { failures++; error = failure; }
    }

    private static final class MemoryDao implements SignupDataAccessInterface {
        final Map<String, User> users = new HashMap<>();
        int saves;
        int failure;
        @Override public void save(User user) {
            saves++;
            if (failure == 1) { throw new IllegalStateException("internal-sensitive-detail"); }
            if (failure == 2 || users.containsKey(user.getUsername())
                    || users.values().stream().anyMatch(existing -> existing.getEmail().equalsIgnoreCase(user.getEmail()))) {
                throw new IllegalArgumentException("internal-sensitive-detail");
            }
            users.put(user.getUsername(), user);
        }
    }
}
