package csc207.mcp.app;

import csc207.mcp.frameworks_and_drivers.data_access_object.HttpUserDataAccessObject;
import csc207.mcp.frameworks_and_drivers.security.Pbkdf2PasswordHasher;
import csc207.mcp.interface_adapter.login.LoginController;
import csc207.mcp.interface_adapter.login.LoginPresenter;
import csc207.mcp.interface_adapter.login.LoginViewModel;
import csc207.mcp.interface_adapter.notice.NoticeViewModel;
import csc207.mcp.use_case.login.LoginDataAccessInterface;
import csc207.mcp.use_case.login.LoginInteractor;
import java.util.function.Consumer;
import java.util.function.Supplier;

/** Assembles the login use case with either lazy remote HTTP data access or an injected DAO. */
public final class LoginFactory {
    private LoginFactory() {}

    /** Production entry point; resolves remote gateway configuration when login is submitted. */
    public static WiredController<LoginController> create(
            LoginViewModel viewModel, NoticeViewModel notices) {
        return assemble(remoteDataAccess(), new LoginPresenter(viewModel, notices));
    }

    /** Testing entry point with an injected DAO and custom UI dispatcher. */
    public static WiredController<LoginController> create(
            LoginDataAccessInterface dataAccess,
            LoginViewModel viewModel,
            NoticeViewModel notices,
            Consumer<Runnable> uiDispatcher) {
        return assemble(dataAccess, new LoginPresenter(viewModel, notices, uiDispatcher));
    }

    private static LoginDataAccessInterface remoteDataAccess() {
        Supplier<HttpUserDataAccessObject> delegate =
                RemoteDbClientSupplier.lazyDao("login", HttpUserDataAccessObject::new);
        return identifier -> delegate.get().findByIdentifier(identifier);
    }

    private static WiredController<LoginController> assemble(
            LoginDataAccessInterface dataAccess, LoginPresenter presenter) {
        LoginInteractor interactor =
                new LoginInteractor(dataAccess, presenter, new Pbkdf2PasswordHasher());
        return new WiredController<>(
                new LoginController(interactor), presenter::prepareRequestFailureView);
    }
}
