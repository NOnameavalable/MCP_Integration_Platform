package csc207.mcp.app;

import csc207.mcp.frameworks_and_drivers.security.Pbkdf2PasswordHasher;
import csc207.mcp.entity.User;
import csc207.mcp.frameworks_and_drivers.data_access_object.HttpDbClient;
import csc207.mcp.frameworks_and_drivers.data_access_object.HttpUserDataAccessObject;
import csc207.mcp.interface_adapter.signup.SignupController;
import csc207.mcp.interface_adapter.signup.SignupPresenter;
import csc207.mcp.interface_adapter.signup.SignupViewModel;
import csc207.mcp.use_case.signup.SignupDataAccessInterface;
import csc207.mcp.use_case.signup.SignupInteractor;
import csc207.mcp.use_case.signup.SignupOutputBoundary;
import java.util.function.Consumer;

/** Assembles signup dependencies; callers may inject a DAO for testing. */
public final class SignupFactory {
    private SignupFactory() { }

    /** Production entry point; resolves remote configuration when registration is submitted. */
    public static SignupController create(SignupOutputBoundary presenter) {
        return create(remoteDataAccess(), presenter);
    }

    private static SignupDataAccessInterface remoteDataAccess() {
        return new SignupDataAccessInterface() {
            private HttpUserDataAccessObject delegate;

            @Override
            public void save(User user) {
                if (delegate == null) {
                    String baseUrl = System.getProperty("mcp.gateway.url",
                            System.getenv("MCP_GATEWAY_URL"));
                    String secret = System.getProperty("mcp.internal.secret",
                            System.getenv("MCP_INTERNAL_SECRET"));
                    if (baseUrl == null || baseUrl.isBlank() || secret == null || secret.isBlank()) {
                        throw new IllegalStateException("Remote registration is not configured");
                    }
                    delegate = new HttpUserDataAccessObject(new HttpDbClient(baseUrl, secret));
                }
                delegate.save(user);
            }
        };
    }

    public static SignupController create(SignupDataAccessInterface dataAccess,
                                          SignupViewModel viewModel, Runnable showLoginView) {
        SignupPresenter presenter = new SignupPresenter(viewModel, showLoginView);
        return create(dataAccess, presenter);
    }
    /** For tests or an application-provided UI dispatcher. */
    public static SignupController create(SignupDataAccessInterface dataAccess,
                                          SignupViewModel viewModel, Runnable showLoginView,
                                          Consumer<Runnable> uiDispatcher) {
        return create(dataAccess, new SignupPresenter(viewModel, showLoginView, uiDispatcher));
    }

    /** Creates a controller using the supplied DAO and the page's presenter. */
    public static SignupController create(SignupDataAccessInterface dataAccess, SignupOutputBoundary presenter) {
        SignupInteractor interactor = new SignupInteractor(dataAccess, presenter, new Pbkdf2PasswordHasher());
        return new SignupController(interactor);
    }
}
