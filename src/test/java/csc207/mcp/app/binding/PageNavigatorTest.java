package csc207.mcp.app.binding;

import static org.junit.jupiter.api.Assertions.assertSame;

import csc207.mcp.frameworks_and_drivers.view.FxToolkit;
import csc207.mcp.interface_adapter.Session;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import javafx.application.Platform;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.scene.Node;
import javafx.scene.layout.Region;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Checks which page the navigator shows as the user moves around and logs in or out. */
class PageNavigatorTest {
    private final Session session = new Session();
    private final ObjectProperty<Node> center = new SimpleObjectProperty<>();
    private Node home;
    private Node login;
    private Node signup;
    private Node usage;
    private Node gateway;
    private PageNavigator navigator;

    @BeforeAll
    static void startToolkit() {
        FxToolkit.start();
    }

    @BeforeEach
    void setUp() throws Exception {
        fx(() -> {
            home = new Region();
            login = new Region();
            signup = new Region();
            usage = new Region();
            gateway = new Region();
            navigator = new PageNavigator(center, session, home, login, signup);
            navigator.requireLogin(usage, gateway);
            navigator.bind();
            navigator.show(home);
        });
    }

    @Test
    void signedInUsersOpenGuardedPagesDirectly() throws Exception {
        fx(() -> {
            session.login("u1", "alice", "alice@example.test");
            navigator.show(usage);
            assertSame(usage, center.get());
        });
    }

    @Test
    void signedOutUsersSeeTheLoginPageAndReturnAfterLoggingIn() throws Exception {
        fx(() -> {
            navigator.show(usage);
            assertSame(login, center.get(), "a guarded page shows the login page instead");
            session.login("u1", "alice", "alice@example.test");
            assertSame(usage, center.get(), "logging in continues to the page that was asked for");
        });
    }

    @Test
    void theTargetSurvivesAVisitToTheSignupPage() throws Exception {
        fx(() -> {
            navigator.show(gateway);
            navigator.showSignup();
            navigator.showLogin();
            session.login("u1", "alice", "alice@example.test");
            assertSame(gateway, center.get(), "going to signup and back keeps the target");
        });
    }

    @Test
    void openingAPublicPageForgetsTheTarget() throws Exception {
        fx(() -> {
            navigator.show(usage);
            navigator.show(home);
            navigator.showLogin();
            session.login("u1", "alice", "alice@example.test");
            assertSame(home, center.get(), "with no target, logging in continues on Home");
        });
    }

    @Test
    void loggingInFromTheAccountButtonContinuesOnHome() throws Exception {
        fx(() -> {
            navigator.showLogin();
            session.login("u1", "alice", "alice@example.test");
            assertSame(home, center.get());
        });
    }

    @Test
    void loggingOutOnAGuardedPageShowsLoginAndReturnsThere() throws Exception {
        fx(() -> {
            session.login("u1", "alice", "alice@example.test");
            navigator.show(gateway);
            session.logout();
            assertSame(login, center.get(), "logging out leaves the guarded page");
            session.login("u2", "bob", "bob@example.test");
            assertSame(gateway, center.get(), "logging back in returns to that page");
        });
    }

    @Test
    void loggingOutOnAPublicPageStaysThere() throws Exception {
        fx(() -> {
            session.login("u1", "alice", "alice@example.test");
            navigator.show(home);
            session.logout();
            assertSame(home, center.get());
        });
    }

    private static void fx(Runnable action) throws Exception {
        FutureTask<Void> task = new FutureTask<>(action, null);
        Platform.runLater(task);
        task.get(15, TimeUnit.SECONDS);
    }
}
