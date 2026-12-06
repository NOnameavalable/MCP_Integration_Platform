package csc207.mcp.app.binding;

import csc207.mcp.frameworks_and_drivers.view.navigation.AccountButton;
import csc207.mcp.interface_adapter.Session;
import java.util.Objects;

/**
 * Connects the sidebar's account button to the session: log in, and the signed-in user's name
 * and email.
 */
public final class AccountButtonBinder implements PageBinder {
    private final AccountButton view;
    private final Session session;
    private final Runnable showLogin;

    /** Creates a binder for {@code view}. */
    public AccountButtonBinder(AccountButton view, Session session, Runnable showLogin) {
        this.view = Objects.requireNonNull(view);
        this.session = Objects.requireNonNull(session);
        this.showLogin = Objects.requireNonNull(showLogin);
    }

    @Override
    public void bind() {
        view.setOnLogin(showLogin);
        session.addAuthStateListener(loggedIn -> render());
        render();
    }

    private void render() {
        if (session.isLoggedIn()) {
            view.showSignedIn(session.getUsername(), session.getEmail());
        } else {
            view.showSignedOut();
        }
    }
}
