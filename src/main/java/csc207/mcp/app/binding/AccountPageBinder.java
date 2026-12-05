package csc207.mcp.app.binding;

import csc207.mcp.frameworks_and_drivers.view.content.AccountContent;
import csc207.mcp.interface_adapter.Session;
import java.util.Objects;

/**
 * Connects the account page to the session: shows the signed-in profile and logs out. Logging out
 * only changes what the app shows, so it calls the session directly instead of a use case.
 */
public final class AccountPageBinder implements PageBinder {
    private final AccountContent view;
    private final Session session;
    private final Runnable showLogin;

    /** Creates a binder for {@code view}. */
    public AccountPageBinder(AccountContent view, Session session, Runnable showLogin) {
        this.view = Objects.requireNonNull(view);
        this.session = Objects.requireNonNull(session);
        this.showLogin = Objects.requireNonNull(showLogin);
    }

    @Override
    public void bind() {
        view.setOnLogin(showLogin);
        view.setOnLogout(session::logout);
        session.addAuthStateListener(loggedIn -> renderProfile());
        renderProfile();
    }

    private void renderProfile() {
        view.renderProfile(session.getUserId(), session.getUsername(), session.getEmail());
    }
}
