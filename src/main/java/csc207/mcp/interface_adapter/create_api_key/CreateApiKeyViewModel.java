package csc207.mcp.interface_adapter.create_api_key;

import java.util.Objects;
import java.time.Instant;
import java.util.logging.Logger;
import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;

/**
 * JavaFX-observable presentation state for API key creation results.
 *
 * <p>Snapshots intentionally omit raw API key secrets and hashes; only display metadata is stored.
 * A registered {@link #setOnKeyCreated(KeyCreatedListener)} listener receives each key ID and
 * one-time plaintext secret directly, so the UI can display the secret without retaining it in
 * this view model.
 */
public final class CreateApiKeyViewModel {
    private static final Logger LOGGER = Logger.getLogger(CreateApiKeyViewModel.class.getName());

    private final ReadOnlyObjectWrapper<Result> state = new ReadOnlyObjectWrapper<>(
            this, "state", new Result(false, "", "", null, ""));
    private KeyCreatedListener onKeyCreated;

    /**
     * Registers the listener notified on each successful key creation with the key ID and the
     * one-time plaintext secret.
     *
     * <p>The listener remains registered until replaced; callers should register it during page
     * binding before triggering key creation.
     *
     * @param listener receives each new key ID and its one-time plaintext secret
     */
    public void setOnKeyCreated(KeyCreatedListener listener) {
        this.onKeyCreated = Objects.requireNonNull(listener);
    }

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

    void showSuccess(String keyId, String displayPrefix, Instant createdAt, String rawKey) {
        Objects.requireNonNull(rawKey);
        state.set(new Result(true, keyId, displayPrefix, createdAt, ""));
        if (onKeyCreated != null) {
            onKeyCreated.onCreated(keyId, rawKey);
        } else {
            LOGGER.warning("API key created (" + keyId
                    + ") with no onKeyCreated listener registered; one-time secret was not displayed.");
        }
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
