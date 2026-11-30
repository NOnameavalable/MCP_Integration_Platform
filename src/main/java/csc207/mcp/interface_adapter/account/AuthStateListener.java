package csc207.mcp.interface_adapter.account;

/**
 * Listener notified whenever the application's authentication state changes.
 */
@FunctionalInterface
public interface AuthStateListener {

    /**
     * Invoked when the user's login status transitions or is initialized.
     *
     * @param loggedIn {@code true} if a user is currently signed in, {@code false} otherwise
     */
    void onAuthStateChanged(boolean loggedIn);
}
