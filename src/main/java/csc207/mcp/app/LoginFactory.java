package csc207.mcp.app;

import csc207.mcp.entity.User;
import csc207.mcp.frameworks_and_drivers.data_access_object.HttpDbClient;
import csc207.mcp.frameworks_and_drivers.data_access_object.HttpUserDataAccessObject;
import csc207.mcp.frameworks_and_drivers.security.Pbkdf2PasswordHasher;
import csc207.mcp.interface_adapter.login.LoginController;
import csc207.mcp.interface_adapter.login.LoginPresenter;
import csc207.mcp.interface_adapter.login.LoginViewModel;
import csc207.mcp.use_case.login.LoginDataAccessInterface;
import csc207.mcp.use_case.login.LoginInteractor;
import csc207.mcp.use_case.login.LoginOutputData;
import java.util.function.Consumer;

/** Assembles the login use case with the same gateway as registration. */
public final class LoginFactory {
    private LoginFactory() { }

    /** Resolves gateway configuration when the first login is submitted. */
    public static LoginController create(LoginViewModel viewModel, Consumer<LoginOutputData> onLoginSuccess) {
        LoginPresenter presenter = new LoginPresenter(viewModel, onLoginSuccess);
        LoginInteractor interactor = new LoginInteractor(remoteDataAccess(), presenter, new Pbkdf2PasswordHasher());
        return new LoginController(interactor);
    }

    private static LoginDataAccessInterface remoteDataAccess() {
        return new LoginDataAccessInterface() {
            private HttpUserDataAccessObject delegate;

            @Override
            public User findByIdentifier(String identifier) {
                if (delegate == null) {
                    String baseUrl = System.getProperty("mcp.gateway.url", System.getenv("MCP_GATEWAY_URL"));
                    String secret = System.getProperty("mcp.internal.secret", System.getenv("MCP_INTERNAL_SECRET"));
                    if (baseUrl == null || baseUrl.isBlank() || secret == null || secret.isBlank()) {
                        throw new IllegalStateException("Remote login is not configured");
                    }
                    delegate = new HttpUserDataAccessObject(new HttpDbClient(baseUrl, secret));
                }
                return delegate.findByIdentifier(identifier);
            }
        };
    }
}
