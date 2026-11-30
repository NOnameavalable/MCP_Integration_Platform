package csc207.mcp.interface_adapter.revoke_api_key;

import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;

/**
 * JavaFX-observable presentation state for API key revocation results.
 *
 * <p>Snapshots never contain raw API key secrets or hashes.
 */
public final class RevokeApiKeyViewModel {
    private final ReadOnlyObjectWrapper<Result> state = new ReadOnlyObjectWrapper<>(
            this, "state", new Result(false, "", false, ""));

    /**
     * Returns the read-only property exposing API key revocation result snapshots.
     *
     * @return the read-only revocation result property
     */
    public ReadOnlyObjectProperty<Result> stateProperty() {
        return state.getReadOnlyProperty();
    }

    /**
     * Returns the latest API key revocation result snapshot.
     *
     * @return the current {@link Result}
     */
    public Result getState() {
        return state.get();
    }

    void showSuccess(String keyId, boolean alreadyRevoked) {
        state.set(new Result(true, keyId, alreadyRevoked, ""));
    }

    void showFailure(String errorMessage) {
        state.set(new Result(false, "", false, errorMessage));
    }

    /**
     * Immutable snapshot of a single API key revocation attempt.
     */
    public static final class Result {
        private final boolean successful;
        private final String keyId;
        private final boolean alreadyRevoked;
        private final String errorMessage;

        private Result(boolean successful, String keyId, boolean alreadyRevoked,
                String errorMessage) {
            this.successful = successful;
            this.keyId = keyId;
            this.alreadyRevoked = alreadyRevoked;
            this.errorMessage = errorMessage;
        }

        /**
         * Returns whether the revocation request completed successfully.
         *
         * @return {@code true} if the key is now revoked
         */
        public boolean isSuccessful() {
            return successful;
        }

        /**
         * Returns the identifier of the revoked API key.
         *
         * @return the key identifier, or an empty string on failure
         */
        public String getKeyId() {
            return keyId;
        }

        /**
         * Returns the error message from a failed revocation attempt.
         *
         * @return the error message, or an empty string on success
         */
        public String getErrorMessage() {
            return errorMessage;
        }

        /**
         * Returns whether the target key had already been revoked prior to this request.
         *
         * @return {@code true} if the key was already revoked
         */
        public boolean isAlreadyRevoked() {
            return alreadyRevoked;
        }
    }
}
