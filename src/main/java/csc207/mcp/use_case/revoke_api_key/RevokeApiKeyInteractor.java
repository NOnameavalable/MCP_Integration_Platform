package csc207.mcp.use_case.revoke_api_key;

import csc207.mcp.entity.ApiKey;
import csc207.mcp.use_case.common.DataAccessException;
import java.util.Objects;
import java.util.Optional;

/** Inspect ownership, then request an ownership-checked persistent revocation. */
public final class RevokeApiKeyInteractor implements RevokeApiKeyInputBoundary {
    private final RevokeApiKeyDataAccessInterface dataAccess;
    private final RevokeApiKeyOutputBoundary presenter;

    public RevokeApiKeyInteractor(RevokeApiKeyDataAccessInterface dataAccess,
            RevokeApiKeyOutputBoundary presenter) {
        this.dataAccess = Objects.requireNonNull(dataAccess);
        this.presenter = Objects.requireNonNull(presenter);
    }

    @Override public void execute(RevokeApiKeyInputData input) {
        if (input == null || input.getKeyId() == null || input.getKeyId().isBlank()) {
            presenter.prepareFailView(RevokeApiKeyFailure.NOT_SELECTED);
            return;
        }
        String owner = input.getUserId();
        if (owner == null || owner.isBlank()) {
            presenter.prepareFailView(RevokeApiKeyFailure.NOT_LOGGED_IN);
            return;
        }
        Optional<ApiKey> found;
        try {
            found = dataAccess.findById(input.getKeyId());
        } catch (DataAccessException failure) {
            presenter.prepareFailView(RevokeApiKeyFailure.from(failure.kind()));
            return;
        } catch (IllegalStateException failure) {
            presenter.prepareFailView(RevokeApiKeyFailure.UNEXPECTED);
            return;
        }
        if (found == null) {
            presenter.prepareFailView(RevokeApiKeyFailure.UNEXPECTED);
            return;
        }
        if (found.isEmpty() || !found.get().belongsTo(owner)) {
            presenter.prepareFailView(RevokeApiKeyFailure.NOT_OWNED);
            return;
        }
        boolean alreadyRevoked = !found.get().isActive();
        if (!alreadyRevoked) {
            try {
                dataAccess.revoke(input.getKeyId(), owner);
            } catch (IllegalArgumentException conflict) {
                presenter.prepareFailView(RevokeApiKeyFailure.NOT_OWNED);
                return;
            } catch (DataAccessException failure) {
                presenter.prepareFailView(RevokeApiKeyFailure.from(failure.kind()));
                return;
            } catch (IllegalStateException failure) {
                presenter.prepareFailView(RevokeApiKeyFailure.UNEXPECTED);
                return;
            }
        }
        presenter.prepareSuccessView(new RevokeApiKeyOutputData(input.getKeyId(), alreadyRevoked));
    }
}
