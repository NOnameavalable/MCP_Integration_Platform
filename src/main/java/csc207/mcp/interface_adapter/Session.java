package csc207.mcp.interface_adapter;

import csc207.mcp.interface_adapter.account.AuthStateListener;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Holds the current user's identity. All getters return null when signed out.
 * Access the desktop session on the JavaFX application thread. Notifications are synchronous.
 */
public final class Session {
  private final List<AuthStateListener> authStateListeners = new ArrayList<>();
  private String userId;
  private String username;
  private String email;

  /** Adds a listener that is told each time the user logs in or out. */
  public void addAuthStateListener(AuthStateListener listener) {
    authStateListeners.add(Objects.requireNonNull(listener));
  }

  /** Records the identity returned by a successful login. */
  public void login(String userId, String username, String email) {
    if (userId == null || userId.isBlank()) {
      throw new IllegalArgumentException("User ID must not be blank.");
    }
    if (username == null || username.isBlank()) {
      throw new IllegalArgumentException("Username must not be blank.");
    }
    final boolean wasLoggedIn = isLoggedIn();
    this.userId = userId;
    this.username = username;
    this.email = email;
    if (!wasLoggedIn) {
      notifyAuthStateChanged(true);
    }
  }

  /** Forgets the signed-in user and notifies the listeners; does nothing if no one is signed in. */
  public void logout() {
    if (!isLoggedIn()) {
      return;
    }
    userId = null;
    username = null;
    email = null;
    notifyAuthStateChanged(false);
  }

  public boolean isLoggedIn() {
    return userId != null;
  }

  public String getUserId() {
    return userId;
  }

  public String getUsername() {
    return username;
  }

  /** Returns the authenticated email, or null when signed out. */
  public String getEmail() {
    return email;
  }

  private void notifyAuthStateChanged(boolean loggedIn) {
    for (AuthStateListener listener : List.copyOf(authStateListeners)) {
      listener.onAuthStateChanged(loggedIn);
    }
  }
}
