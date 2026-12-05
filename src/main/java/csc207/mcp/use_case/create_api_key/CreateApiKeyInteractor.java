package csc207.mcp.use_case.create_api_key;

import csc207.mcp.entity.ApiKey;
import csc207.mcp.use_case.common.DataAccessException;
import java.time.Clock;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Supplier;

/** Generate and save a credential record before revealing the secret. */
public final class CreateApiKeyInteractor implements CreateApiKeyInputBoundary {
    private final CreateApiKeyDataAccessInterface dataAccess;
    private final CreateApiKeyOutputBoundary presenter;
    private final ApiKeyCredentials credentials;
    private final Clock clock;
    private final Supplier<String> keyIdGenerator;

    public CreateApiKeyInteractor(CreateApiKeyDataAccessInterface dataAccess,
            CreateApiKeyOutputBoundary presenter, ApiKeyCredentials credentials) {
        this(dataAccess, presenter, credentials, Clock.systemUTC(), () -> UUID.randomUUID().toString());
    }
    public CreateApiKeyInteractor(CreateApiKeyDataAccessInterface dataAccess,
            CreateApiKeyOutputBoundary presenter, ApiKeyCredentials credentials,
            Clock clock, Supplier<String> keyIdGenerator) {
        this.dataAccess = Objects.requireNonNull(dataAccess);
        this.presenter = Objects.requireNonNull(presenter);
        this.credentials = Objects.requireNonNull(credentials);
        this.clock = Objects.requireNonNull(clock);
        this.keyIdGenerator = Objects.requireNonNull(keyIdGenerator);
    }
    @Override public void execute(CreateApiKeyInputData input) {
        String owner = input == null ? null : input.getUserId();
        if (owner == null || owner.isBlank()) {
            presenter.prepareFailView(CreateApiKeyFailure.NOT_LOGGED_IN);
            return;
        }
        ApiKey key;
        String secret;
        try {
            secret = credentials.generateSecret();
            if (secret == null || secret.length() < 32 || secret.isBlank()) {
                throw new IllegalStateException("Invalid generated credential");
            }
            String hash = credentials.hashSecret(secret);
            if (secret.equals(hash)) { throw new IllegalStateException("Secret must not be stored as its hash"); }
            key = new ApiKey(keyIdGenerator.get(), owner, hash, secret.substring(0, 12), clock.instant());
        } catch (RuntimeException failure) {
            // Do not expose implementation errors or credential material to the UI.
            presenter.prepareFailView(CreateApiKeyFailure.UNEXPECTED);
            return;
        }
        try {
            dataAccess.save(key);
        } catch (DataAccessException failure) {
            presenter.prepareFailView(CreateApiKeyFailure.from(failure.kind()));
            return;
        } catch (IllegalArgumentException | IllegalStateException failure) {
            // A conflicting record (a generated ID collision) is retried the same way as any other
            // save failure, so it is not told apart.
            presenter.prepareFailView(CreateApiKeyFailure.UNEXPECTED);
            return;
        }
        presenter.prepareSuccessView(new CreateApiKeyOutputData(
                key.getKeyId(), key.getDisplayPrefix(), key.getCreatedAt(), secret));
    }
}
