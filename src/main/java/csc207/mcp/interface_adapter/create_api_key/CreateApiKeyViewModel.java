package csc207.mcp.interface_adapter.create_api_key;

import csc207.mcp.use_case.create_api_key.CreateApiKeyOutputData;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.logging.Logger;
import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;

/**
 * JavaFX-observable presentation state for API key creation results.
 *
 * <p>Snapshots intentionally omit raw API key secrets and hashes; only display metadata is stored.
 * A registered {@link #setOnKeyCreated(Consumer)} listener receives each transient creation DTO
 * directly so the UI can display the one-time plaintext secret without retaining it in this view
 * model.
 */
public final class CreateApiKeyViewModel {
    private static final Logger LOGGER = Logger.getLogger(CreateApiKeyViewModel.class.getName());

    private final ReadOnlyObjectWrapper<Result> state = new ReadOnlyObjectWrapper<>(
            this, "state", new Result(false, "", "", null, ""));
    private Consumer<CreateApiKeyOutputData> onKeyCreated;

    /**
     * Registers the listener notified on each successful key creation with the transient
     * {@link CreateApiKeyOutputData} containing the one-time plaintext secret.
     *
     * <p>The listener remains registered until replaced; callers should register it during page
     * binding before triggering key creation.
     *
     * @param listener consumer receiving each transient {@link CreateApiKeyOutputData}
     */
    public void setOnKeyCreated(Consumer<CreateApiKeyOutputData> listener) {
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

    void showSuccess(CreateApiKeyOutputData output) {
        Objects.requireNonNull(output);
        state.set(new Result(true, output.getKeyId(), output.getDisplayPrefix(),
                output.getCreatedAt(), ""));
        if (onKeyCreated != null) {
            onKeyCreated.accept(output);
        } else {
            LOGGER.warning("API key created (" + output.getKeyId()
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
