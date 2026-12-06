package csc207.mcp.use_case.api_key;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import csc207.mcp.app.CreateApiKeyFactory;
import csc207.mcp.app.RevokeApiKeyFactory;
import csc207.mcp.entity.ApiKey;
import csc207.mcp.frameworks_and_drivers.security.SecureApiKeyCredentials;
import csc207.mcp.interface_adapter.create_api_key.*;
import csc207.mcp.interface_adapter.notice.*;
import csc207.mcp.use_case.common.DataAccessException;
import csc207.mcp.interface_adapter.revoke_api_key.*;
import csc207.mcp.use_case.create_api_key.*;
import csc207.mcp.use_case.revoke_api_key.*;
import java.time.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

/** Checks without a database, network, or JavaFX toolkit. */
class ApiKeyManagementTest {
    private static final Instant NOW = Instant.parse("2026-11-19T00:00:00Z");
    private static final String SECRET = "mcp_abcdefghijklmnopqrstuvwxyz0123456789ABCDEFG";
    private static final ApiKeyCredentials CREDENTIALS = new ApiKeyCredentials() {
        public String generateSecret() { return SECRET; }
        public String hashSecret(String secret) { return "encoded-hash"; }
    };
    private static CreateApiKeyInteractor creator(Dao dao, Created result,
            ApiKeyCredentials credentials) {
        return new CreateApiKeyInteractor(dao, result, credentials,
                Clock.fixed(NOW, ZoneOffset.UTC), () -> "k1");
    }
    @Test
    void creation() {
        Dao dao = new Dao(); Created result = new Created();
        creator(dao, result, CREDENTIALS).execute(new CreateApiKeyInputData("u1"));
        assertTrue(result.successes == 1 && result.failures == 0, "create success");
        ApiKey key = dao.keys.get("k1");
        assertTrue(key.belongsTo("u1") && key.isActive(), "session ownership and active key");
        assertTrue(key.getCreatedAt().equals(NOW), "injected clock");
        assertTrue(key.getKeyHash().equals("encoded-hash") && !key.getKeyHash().equals(SECRET), "persist hash only");
        assertTrue(result.output.getRawKey().equals(SECRET), "one-time secret result");
        assertTrue(result.output.getDisplayPrefix().equals(SECRET.substring(0, 12)), "safe prefix");
        for (String user : new String[]{null, "", " "}) {
            Dao rejected = new Dao(); Created error = new Created();
            creator(rejected, error, CREDENTIALS).execute(new CreateApiKeyInputData(user));
            assertTrue(error.failures == 1 && rejected.saves == 0, "unauthenticated request rejected");
        }
        Created absent = new Created(); Dao untouched = new Dao();
        creator(untouched, absent, CREDENTIALS).execute(null);
        assertTrue(absent.failures == 1 && untouched.saves == 0, "null request rejected");
        for (int failure : new int[]{1, 2}) {
            Dao failed = new Dao(); failed.failure = failure; Created error = new Created();
            creator(failed, error, CREDENTIALS).execute(new CreateApiKeyInputData("u1"));
            assertTrue(error.successes == 0 && error.output == null && error.failures == 1, "failed save never reveals secret");
            assertTrue(failed.keys.isEmpty() && error.error == CreateApiKeyFailure.UNEXPECTED,
                    "failed save leaves no record in fake DAO and reports no detail");
        }
        for (String bad : new String[]{null, "short", " " .repeat(40)}) {
            Created error = new Created(); Dao rejected = new Dao();
            creator(rejected, error, new ApiKeyCredentials() {
                public String generateSecret() { return bad; }
                public String hashSecret(String s) { throw new AssertionError("must not hash invalid secret"); }
            }).execute(new CreateApiKeyInputData("u1"));
            assertTrue(error.failures == 1 && rejected.saves == 0, "bad generator output rejected");
        }
        Created badHash = new Created();
        creator(new Dao(), badHash, new ApiKeyCredentials() {
            public String generateSecret() { return SECRET; }
            public String hashSecret(String s) { return s; }
        }).execute(new CreateApiKeyInputData("u1"));
        assertTrue(badHash.failures == 1, "plaintext hash rejected");
        Dao saved = new Dao();
        try {
            creator(saved, new Created() {
                public void prepareSuccessView(CreateApiKeyOutputData out) { throw new IllegalStateException("UI"); }
            }, CREDENTIALS).execute(new CreateApiKeyInputData("u1"));
            throw new AssertionError("expected presenter failure");
        } catch (IllegalStateException expected) { assertTrue(saved.keys.size() == 1, "presentation failure does not undo saved credential"); }
    }
    @Test
    void revocation() {
        Dao dao = new Dao(); dao.keys.put("k1", key("u1")); Revoked result = new Revoked();
        RevokeApiKeyInteractor revoke = new RevokeApiKeyInteractor(dao, result);
        revoke.execute(new RevokeApiKeyInputData("u1", "k1"));
        assertTrue(result.successes == 1 && !result.output.isAlreadyRevoked(), "first revocation confirmed");
        assertTrue(!dao.keys.get("k1").isActive() && dao.revokes == 1, "DAO persisted revocation");
        revoke.execute(new RevokeApiKeyInputData("u1", "k1"));
        assertTrue(result.successes == 2 && result.output.isAlreadyRevoked() && dao.revokes == 1, "idempotent repeated revocation");
        for (String owner : new String[]{"other", null, " "}) {
            Dao denied = new Dao(); denied.keys.put("k1", key("u1")); Revoked error = new Revoked();
            new RevokeApiKeyInteractor(denied, error).execute(new RevokeApiKeyInputData(owner, "k1"));
            assertTrue(error.failures == 1 && denied.revokes == 0 && denied.keys.get("k1").isActive(), "unauthorized owner rejected");
        }
        for (RevokeApiKeyInputData input : new RevokeApiKeyInputData[]{null,
                new RevokeApiKeyInputData("u1", null), new RevokeApiKeyInputData("u1", " ")}) {
            Dao denied = new Dao(); Revoked error = new Revoked();
            new RevokeApiKeyInteractor(denied, error).execute(input);
            assertTrue(error.failures == 1 && denied.lookups == 0, "invalid selection avoids DAO");
        }
        Revoked missing = new Revoked();
        new RevokeApiKeyInteractor(new Dao(), missing).execute(new RevokeApiKeyInputData("u1", "missing"));
        assertTrue(missing.failures == 1, "missing key rejected");
        for (int failure : new int[]{1, 2, 3}) {
            Dao failed = new Dao(); failed.keys.put("k1", key("u1")); failed.failure = failure; Revoked error = new Revoked();
            new RevokeApiKeyInteractor(failed, error).execute(new RevokeApiKeyInputData("u1", "k1"));
            assertTrue(error.failures == 1 && error.successes == 0, "lookup/update/race error reported");
            assertTrue(failed.keys.get("k1").isActive(), "no premature local mutation");
            assertEquals(failure == 3 ? RevokeApiKeyFailure.NOT_OWNED : RevokeApiKeyFailure.UNEXPECTED,
                    error.error, "lookup/update errors are unexpected; a race is not owned");
        }
    }
    @Test
    void revocationReportsUnexpectedFailureWhenLookupReturnsNull() {
        Revoked result = new Revoked();
        RevokeApiKeyDataAccessInterface malformedDao = new RevokeApiKeyDataAccessInterface() {
            @Override
            public Optional<ApiKey> findById(String id) {
                assertEquals("k1", id);
                return null;
            }

            @Override
            public void revoke(String id, String owner) {
                throw new AssertionError("Revocation must not run after a malformed lookup");
            }
        };

        new RevokeApiKeyInteractor(malformedDao, result)
                .execute(new RevokeApiKeyInputData("u1", "k1"));

        assertEquals(1, result.failures);
        assertEquals(RevokeApiKeyFailure.UNEXPECTED, result.error);
        assertEquals(0, result.successes);
    }

    @Test
    void presentation() {
        List<Runnable> queue = new ArrayList<>(); AtomicInteger displayed = new AtomicInteger();
        CreateApiKeyViewModel created = new CreateApiKeyViewModel(); AtomicInteger events = new AtomicInteger();
        created.stateProperty().addListener((o,a,b) -> events.incrementAndGet());
        created.setOnKeyCreated((keyId, rawKey) -> {
            assertTrue(created.getState().isSuccessful(), "state precedes secret display");
            assertEquals(created.getState().getKeyId(), keyId, "listener receives the new key ID");
            assertTrue(rawKey.startsWith("mcp_"), "one-time display receives credential"); displayed.incrementAndGet();
        });
        CreateApiKeyController controller = CreateApiKeyFactory.create(new Dao(), created, new NoticeViewModel(Runnable::run), queue::add).controller();
        controller.execute("u1");
        assertTrue(!created.getState().isSuccessful() && displayed.get() == 0 && queue.size() == 1, "creation waits for UI dispatch");
        queue.remove(0).run();
        assertTrue(displayed.get() == 1 && events.get() == 1, "one confirmed creation presentation");
        CreateApiKeyViewModel.Result prior = created.getState();
        CreateApiKeyPresenter presenter = new CreateApiKeyPresenter(created, new NoticeViewModel(Runnable::run), queue::add);
        presenter.prepareFailView(CreateApiKeyFailure.UNEXPECTED); queue.remove(0).run();
        presenter.prepareFailView(CreateApiKeyFailure.UNEXPECTED); queue.remove(0).run();
        assertTrue(events.get() == 3 && prior.isSuccessful(), "repeated errors notify; previous snapshot immutable");
        assertTrue(created.getState().getKeyId().isEmpty() && !created.getState().isSuccessful(), "failure clears stale key metadata");
        assertTrue(!(created.stateProperty() instanceof javafx.beans.property.Property), "read-only creation state");
        for (var field : CreateApiKeyViewModel.Result.class.getDeclaredFields()) {
            assertTrue(!field.getName().toLowerCase().contains("raw") && !field.getName().toLowerCase().contains("hash"), "no credentials in observable state");
        }
        Dao dao = new Dao(); dao.keys.put("k1", key("u1")); RevokeApiKeyViewModel revoked = new RevokeApiKeyViewModel();
        AtomicInteger refresh = new AtomicInteger();
        revoked.stateProperty().addListener((o, a, b) -> {
            if (b.isSuccessful()) {
                assertTrue(revoked.getState().isSuccessful(), "state precedes profile refresh");
                refresh.incrementAndGet();
            }
        });
        RevokeApiKeyController revoke = RevokeApiKeyFactory.create(dao, revoked, new NoticeViewModel(Runnable::run), queue::add).controller();
        revoke.execute("u1", "k1");
        assertTrue(refresh.get() == 0 && queue.size() == 1, "revocation callback queued"); queue.remove(0).run();
        assertTrue(refresh.get() == 1 && revoked.getState().getKeyId().equals("k1"), "revoke controller/factory/model integration");
        revoke.execute("u1", "missing"); queue.remove(0).run();
        assertTrue(!revoked.getState().isSuccessful() && revoked.getState().getKeyId().isEmpty() && refresh.get() == 1, "failed revoke clears state without refresh");
        assertTrue(!(revoked.stateProperty() instanceof javafx.beans.property.Property), "read-only revocation state");
    }
    @Test
    void dataAccessFailuresAreReportedByKind() {
        for (DataAccessException.Kind kind : DataAccessException.Kind.values()) {
            Created created = new Created();
            new CreateApiKeyInteractor(key -> { throw new DataAccessException(kind, "test"); },
                    created, CREDENTIALS, Clock.fixed(NOW, ZoneOffset.UTC), () -> "k1")
                    .execute(new CreateApiKeyInputData("u1"));
            assertEquals(CreateApiKeyFailure.from(kind), created.error, "create " + kind);

            for (boolean failLookup : new boolean[]{true, false}) {
                Revoked revoked = new Revoked();
                new RevokeApiKeyInteractor(new RevokeApiKeyDataAccessInterface() {
                    public Optional<ApiKey> findById(String id) {
                        if (failLookup) { throw new DataAccessException(kind, "test"); }
                        return Optional.of(key("u1"));
                    }
                    public void revoke(String id, String owner) {
                        throw new DataAccessException(kind, "test");
                    }
                }, revoked).execute(new RevokeApiKeyInputData("u1", "k1"));
                assertEquals(RevokeApiKeyFailure.from(kind), revoked.error,
                        (failLookup ? "lookup " : "revoke ") + kind);
            }
        }
    }

    @Test
    void presentersShowToasts() {
        NoticeViewModel notices = new NoticeViewModel(Runnable::run);
        List<Notice> shown = new ArrayList<>();
        notices.setListener(shown::add);
        CreateApiKeyViewModel created = new CreateApiKeyViewModel();
        CreateApiKeyPresenter create = new CreateApiKeyPresenter(created, notices, Runnable::run);
        create.prepareFailView(CreateApiKeyFailure.SERVER_UNREACHABLE);
        assertTrue(created.getState().getErrorMessage().isEmpty(), "create failure leaves no inline text");
        assertEquals(List.of(CommonNotices.serverUnreachable()), shown);

        RevokeApiKeyViewModel revoked = new RevokeApiKeyViewModel();
        RevokeApiKeyPresenter revoke = new RevokeApiKeyPresenter(revoked, notices, Runnable::run);
        revoke.prepareSuccessView(new RevokeApiKeyOutputData("k1", false));
        revoke.prepareSuccessView(new RevokeApiKeyOutputData("k1", true));
        revoke.prepareFailView(RevokeApiKeyFailure.NOT_CONFIGURED);
        revoke.prepareRequestFailureView();
        assertEquals(NoticeType.SUCCESS, shown.get(1).type());
        assertEquals(NoticeType.INFO, shown.get(2).type(), "already revoked is information");
        assertEquals(List.of(CommonNotices.notConfigured(), CommonNotices.unexpected()),
                shown.subList(3, 5));
        assertTrue(revoked.getState().getErrorMessage().isEmpty(), "revoke failure leaves no inline text");
    }

    @Test
    void credentials() {
        SecureApiKeyCredentials credentials = new SecureApiKeyCredentials();
        String first = credentials.generateSecret(), second = credentials.generateSecret();
        assertTrue(first.matches("mcp_[A-Za-z0-9_-]{43}") && !first.equals(second), "256 random bits and URL-safe encoding");
        String hash = credentials.hashSecret(first);
        assertTrue(hash.startsWith("sha256$") && !hash.contains(first), "encoded verification hash");
        assertTrue(credentials.matches(first, hash), "gateway verification");
        assertTrue(!credentials.matches(second, hash) && !credentials.matches(null, hash)
                && !credentials.matches(first, null), "wrong/missing credentials rejected");
    }
    private static ApiKey key(String owner) { return new ApiKey("k1", owner, "hash", "mcp_prefix", NOW); }
    private static class Created implements CreateApiKeyOutputBoundary {
        int successes, failures; CreateApiKeyFailure error; CreateApiKeyOutputData output;
        public void prepareSuccessView(CreateApiKeyOutputData output) { successes++; this.output = output; }
        public void prepareFailView(CreateApiKeyFailure failure) { failures++; error = failure; }
    }
    private static final class Revoked implements RevokeApiKeyOutputBoundary {
        int successes, failures; RevokeApiKeyFailure error; RevokeApiKeyOutputData output;
        public void prepareSuccessView(RevokeApiKeyOutputData output) { successes++; this.output = output; }
        public void prepareFailView(RevokeApiKeyFailure failure) { failures++; error = failure; }
    }
    private static final class Dao implements CreateApiKeyDataAccessInterface, RevokeApiKeyDataAccessInterface {
        final Map<String,ApiKey> keys = new HashMap<>(); int failure, saves, lookups, revokes;
        public void save(ApiKey key) {
            saves++;
            if (failure == 1) { throw new IllegalArgumentException("sensitive"); }
            if (failure == 2) { throw new IllegalStateException("sensitive"); }
            if (keys.putIfAbsent(key.getKeyId(), key) != null) { throw new IllegalArgumentException("conflict"); }
        }
        public Optional<ApiKey> findById(String id) {
            lookups++; if (failure == 1) { throw new IllegalStateException("sensitive"); }
            return Optional.ofNullable(keys.get(id));
        }
        public void revoke(String id, String owner) {
            revokes++;
            if (failure == 2) { throw new IllegalStateException("sensitive"); }
            if (failure == 3 || !keys.containsKey(id) || !keys.get(id).belongsTo(owner)) {
                throw new IllegalArgumentException("sensitive");
            }
            keys.get(id).revoke(NOW.plusSeconds(1));
        }
    }
}
