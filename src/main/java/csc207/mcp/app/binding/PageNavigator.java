package csc207.mcp.app.binding;

import csc207.mcp.interface_adapter.Session;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import javafx.beans.property.ObjectProperty;
import javafx.scene.Node;

/**
 * Decides which page fills the window and guards the pages that need a signed-in user.
 *
 * <p>Opening a guarded page while signed out shows the login page instead and remembers the page,
 * so a successful log-in continues there; with nothing remembered it continues on Home. Logging out
 * on a guarded page shows the login page, and logging back in returns to that page. Guarded pages
 * therefore never need a signed-out state of their own.
 */
public final class PageNavigator implements PageBinder {
    private final ObjectProperty<Node> center;
    private final Session session;
    private final Node home;
    private final Node login;
    private final Node signup;
    private final Set<Node> guarded = new HashSet<>();
    /** The guarded page to open after the next log-in, or null to open Home. */
    private Node afterLogin;

    /**
     * Creates a navigator that shows pages in {@code center}.
     *
     * @param center the property holding the page on screen, such as a border pane's center
     * @param session the signed-in user
     * @param home the page shown after a log-in that no guarded page asked for
     * @param login the login page
     * @param signup the signup page, reachable from the login page without losing the target
     */
    public PageNavigator(ObjectProperty<Node> center, Session session, Node home, Node login,
            Node signup) {
        this.center = Objects.requireNonNull(center);
        this.session = Objects.requireNonNull(session);
        this.home = Objects.requireNonNull(home);
        this.login = Objects.requireNonNull(login);
        this.signup = Objects.requireNonNull(signup);
    }

    /** Marks {@code pages} as needing a signed-in user. */
    public void requireLogin(Node... pages) {
        for (Node page : pages) {
            guarded.add(Objects.requireNonNull(page));
        }
    }

    @Override
    public void bind() {
        session.addAuthStateListener(this::handleAuthStateChanged);
    }

    /**
     * Shows {@code page}, or the login page when {@code page} is guarded and nobody is signed in.
     * Going to any page other than login or signup forgets an earlier target.
     */
    public void show(Node page) {
        Objects.requireNonNull(page);
        if (guarded.contains(page) && !session.isLoggedIn()) {
            afterLogin = page;
            center.set(login);
            return;
        }
        if (page != login && page != signup) {
            afterLogin = null;
        }
        center.set(page);
    }

    /** Shows the login page, keeping any page the user was trying to open. */
    public void showLogin() {
        show(login);
    }

    /** Shows the signup page, keeping any page the user was trying to open. */
    public void showSignup() {
        show(signup);
    }

    private void handleAuthStateChanged(boolean loggedIn) {
        Node shown = center.get();
        if (loggedIn) {
            if (shown == login || shown == signup) {
                Node target = afterLogin == null ? home : afterLogin;
                afterLogin = null;
                center.set(target);
            }
        } else if (guarded.contains(shown)) {
            afterLogin = shown;
            center.set(login);
        }
    }
}
