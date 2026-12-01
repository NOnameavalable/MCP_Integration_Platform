package csc207.mcp.interface_adapter.signup;

import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;

/**
 * JavaFX-observable presentation state for user signup attempts.
 *
 * <p>Never stores raw passwords or password hashes.
 */
public final class SignupViewModel {
    private final ReadOnlyObjectWrapper<Result> state = new ReadOnlyObjectWrapper<>(
            this, "state", new Result(false, "", "", "", ""));

    /**
     * Returns the read-only property exposing signup result snapshots.
     *
     * <p>Views may observe or bind to this property without being able to overwrite it.
     *
     * @return the read-only signup result property
     */
    public ReadOnlyObjectProperty<Result> stateProperty() {
        return state.getReadOnlyProperty();
    }

    /**
     * Returns the latest signup result snapshot.
     *
     * @return the current {@link Result}
     */
    public Result getState() {
        return state.get();
    }

    /**
     * Returns whether the most recent signup attempt succeeded.
     *
     * @return {@code true} on success
     */
    public boolean isSuccessful() {
        return getState().isSuccessful();
    }

    /**
     * Returns the newly created user's identifier.
     *
     * @return the user ID, or an empty string on failure or initial state
     */
    public String getUserId() {
        return getState().getUserId();
    }

    /**
     * Returns the newly registered username.
     *
     * @return the username, or an empty string on failure or initial state
     */
    public String getUsername() {
        return getState().getUsername();
    }

    /**
     * Returns the newly registered email address.
     *
     * @return the email address, or an empty string on failure or initial state
     */
    public String getEmail() {
        return getState().getEmail();
    }

    /**
     * Returns the error message from the most recent failed signup attempt.
     *
     * @return the error message, or an empty string on success
     */
    public String getErrorMessage() {
        return getState().getErrorMessage();
    }

    // Presenter calls these on the JavaFX application thread in the running UI.
    void showSuccess(String userId, String username, String email) {
        state.set(new Result(true, userId, username, email, ""));
    }

    void showFailure(String errorMessage) {
        state.set(new Result(false, "", "", "", errorMessage));
    }

    /**
     * Immutable snapshot of a single signup attempt.
     *
     * <p>Allocating a fresh instance per attempt ensures JavaFX fires a change notification even
     * when two consecutive attempts fail with the exact same error message.
     */
    public static final class Result {
        private final boolean successful;
        private final String userId;
        private final String username;
        private final String email;
        private final String errorMessage;

        private Result(boolean successful, String userId, String username,
                       String email, String errorMessage) {
            this.successful = successful;
            this.userId = userId;
            this.username = username;
            this.email = email;
            this.errorMessage = errorMessage;
        }

        /**
         * Returns whether this signup attempt succeeded.
         *
         * @return {@code true} on success
         */
        public boolean isSuccessful() {
            return successful;
        }

        /**
         * Returns the newly created user's identifier.
         *
         * @return the user ID, or an empty string on failure
         */
        public String getUserId() {
            return userId;
        }

        /**
         * Returns the newly registered username.
         *
         * @return the username, or an empty string on failure
         */
        public String getUsername() {
            return username;
        }

        /**
         * Returns the newly registered email address.
         *
         * @return the email address, or an empty string on failure
         */
        public String getEmail() {
            return email;
        }

        /**
         * Returns the error message for a failed signup attempt.
         *
         * @return the error message, or an empty string on success
         */
        public String getErrorMessage() {
            return errorMessage;
        }
    }
}
