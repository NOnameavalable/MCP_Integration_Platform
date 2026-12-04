package csc207.mcp.interface_adapter.create_api_key;

import csc207.mcp.use_case.create_api_key.CreateApiKeyOutputData;
import java.util.Objects;
import java.util.function.Consumer;
import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;

/**
 * JavaFX-observable presentation state for API key creation results.
 *
 * <p>Snapshots intentionally omit raw API key secrets and hashes; only display metadata is stored.
 * A one-shot {@link #setOnKeyCreated(Consumer)} listener receives the transient creation DTO
 * directly without retaining the secret in this view model.
 */
public final class CreateApiKeyViewModel {
    private final ReadOnlyObjectWrapper<Result> state = new ReadOnlyObjectWrapper<>(
            this, "state", new Result(false, "", "", null, ""));
    private Consumer<CreateApiKeyOutputData> onKeyCreated;

    /**
     * Registers the one-shot listener that displays the newly created raw API key secret once.
     *
     * <p>Must be registered before a key creation succeeds so the one-time secret is never silently
     * dropped.
     *
     * @param listener consumer receiving the transient {@link CreateApiKeyOutputData}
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
        if (onKeyCreated == null) {
            throw new IllegalStateException(
                    "CreateApiKeyViewModel.setOnKeyCreated(...) must be registered before key creation succeeds");
        }
        state.set(new Result(true, output.getKeyId(), output.getDisplayPrefix(),
                output.getCreatedAt(), ""));
        onKeyCreated.accept(output);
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
