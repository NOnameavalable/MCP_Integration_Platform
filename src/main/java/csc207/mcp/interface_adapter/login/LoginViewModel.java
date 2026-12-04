package csc207.mcp.interface_adapter.login;

import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;

/**
 * JavaFX-observable presentation state for login attempts.
 *
 * <p>Never stores raw passwords or password hashes.
 */
public final class LoginViewModel {
    private final ReadOnlyObjectWrapper<Result> state = new ReadOnlyObjectWrapper<>(
            this, "state", new Result(false, "", "", "", ""));

    /**
     * Returns the read-only property exposing login result snapshots.
     *
     * <p>Views may observe or bind to this property without being able to overwrite it.
     *
     * @return the read-only login result property
     */
    public ReadOnlyObjectProperty<Result> stateProperty() {
        return state.getReadOnlyProperty();
    }

    /**
     * Returns the latest login result snapshot.
     *
     * @return the current {@link Result}
     */
    public Result getState() {
        return state.get();
    }

    /**
     * Returns whether the most recent login attempt succeeded.
     *
     * @return {@code true} if login succeeded
     */
    public boolean isSuccessful() {
        return getState().isSuccessful();
    }

    /**
     * Returns the authenticated user's identifier.
     *
     * @return the user ID, or an empty string if not logged in
     */
    public String getUserId() {
        return getState().getUserId();
    }

    /**
     * Returns the authenticated user's username.
     *
     * @return the username, or an empty string if not logged in
     */
    public String getUsername() {
        return getState().getUsername();
    }

    /**
     * Returns the authenticated user's email address.
     *
     * @return the email address, or an empty string if not logged in
     */
    public String getEmail() {
        return getState().getEmail();
    }

    /**
     * Returns the error message from the most recent failed login attempt.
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
     * Immutable snapshot of a single login attempt so observers receive one atomic update.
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
         * Returns whether this login attempt succeeded.
         *
         * @return {@code true} on success
         */
        public boolean isSuccessful() {
            return successful;
        }

        /**
         * Returns the authenticated user's identifier.
         *
         * @return the user ID, or an empty string on failure
         */
        public String getUserId() {
            return userId;
        }

        /**
         * Returns the authenticated user's username.
         *
         * @return the username, or an empty string on failure
         */
        public String getUsername() {
            return username;
        }

        /**
         * Returns the authenticated user's email address.
         *
         * @return the email address, or an empty string on failure
         */
        public String getEmail() {
            return email;
        }

        /**
         * Returns the error message for a failed login attempt.
         *
         * @return the error message, or an empty string on success
         */
        public String getErrorMessage() {
            return errorMessage;
        }
    }
}
