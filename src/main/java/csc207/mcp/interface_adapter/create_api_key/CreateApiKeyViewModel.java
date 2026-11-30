package csc207.mcp.interface_adapter.create_api_key;

import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;

/**
 * JavaFX-observable presentation state for API key creation results.
 *
 * <p>Snapshots intentionally omit raw API key secrets and hashes; only display metadata is stored.
 */
public final class CreateApiKeyViewModel {
    private final ReadOnlyObjectWrapper<Result> state = new ReadOnlyObjectWrapper<>(
            this, "state", new Result(false, "", "", null, ""));

    /**
     * Returns the read-only property exposing API key creation result snapshots.
     *
     * @return the read-only creation result property
     */
    public ReadOnlyObjectProperty<Result> stateProperty() {
        return state.getReadOnlyProperty();
    }

    /**
     * Returns the latest API key creation result snapshot.
     *
     * @return the current {@link Result}
     */
    public Result getState() {
        return state.get();
    }

    void showSuccess(String keyId, String displayPrefix, java.time.Instant createdAt) {
        state.set(new Result(true, keyId, displayPrefix, createdAt, ""));
    }

    void showFailure(String errorMessage) {
        state.set(new Result(false, "", "", null, errorMessage));
    }

    /**
     * Immutable snapshot of a single API key creation attempt.
     */
    public static final class Result {
        private final boolean successful;
        private final String keyId;
        private final String displayPrefix;
        private final java.time.Instant createdAt;
        private final String errorMessage;

        private Result(boolean successful, String keyId, String displayPrefix,
                java.time.Instant createdAt, String errorMessage) {
            this.successful = successful;
            this.keyId = keyId;
            this.displayPrefix = displayPrefix;
            this.createdAt = createdAt;
            this.errorMessage = errorMessage;
        }

        /**
         * Returns whether key creation succeeded.
         *
         * @return {@code true} if the key was created successfully
         */
        public boolean isSuccessful() {
            return successful;
        }

        /**
         * Returns the unique identifier of the created API key.
         *
         * @return the key identifier, or an empty string on failure
         */
        public String getKeyId() {
            return keyId;
        }

        /**
         * Returns the error message from a failed creation attempt.
         *
         * @return the error message, or an empty string on success
         */
        public String getErrorMessage() {
            return errorMessage;
        }

        /**
         * Returns the safe, non-secret prefix used to identify the key in the UI.
         *
         * @return the display prefix, or an empty string on failure
         */
        public String getDisplayPrefix() {
            return displayPrefix;
        }

        /**
         * Returns the timestamp when the API key was created.
         *
         * @return the creation instant, or {@code null} on failure
         */
        public java.time.Instant getCreatedAt() {
            return createdAt;
        }
    }
}
