package csc207.mcp.app;

import csc207.mcp.frameworks_and_drivers.data_access_object.HttpUserDataAccessObject;
import csc207.mcp.frameworks_and_drivers.security.Pbkdf2PasswordHasher;
import csc207.mcp.interface_adapter.signup.SignupController;
import csc207.mcp.interface_adapter.signup.SignupPresenter;
import csc207.mcp.interface_adapter.signup.SignupViewModel;
import csc207.mcp.interface_adapter.notice.NoticeViewModel;
import csc207.mcp.use_case.signup.SignupDataAccessInterface;
import csc207.mcp.use_case.signup.SignupInteractor;
import java.util.function.Consumer;
import java.util.function.Supplier;

/** Assembles signup dependencies; callers may inject a DAO for testing. */
public final class SignupFactory {
    private SignupFactory() {}

    /** Production entry point; resolves remote configuration when registration is submitted. */
    public static WiredController<SignupController> create(
            SignupViewModel viewModel, NoticeViewModel notices) {
        return assemble(remoteDataAccess(), new SignupPresenter(viewModel, notices));
    }

    /** Testing entry point with an injected DAO and custom UI dispatcher. */
    public static WiredController<SignupController> create(
            SignupDataAccessInterface dataAccess,
            SignupViewModel viewModel,
            NoticeViewModel notices,
            Consumer<Runnable> uiDispatcher) {
        return assemble(dataAccess, new SignupPresenter(viewModel, notices, uiDispatcher));
    }

    private static SignupDataAccessInterface remoteDataAccess() {
        Supplier<HttpUserDataAccessObject> delegate =
                RemoteDbClientSupplier.lazyDao("registration", HttpUserDataAccessObject::new);
        return user -> delegate.get().save(user);
    }

    private static WiredController<SignupController> assemble(
            SignupDataAccessInterface dataAccess, SignupPresenter presenter) {
        SignupInteractor interactor =
                new SignupInteractor(dataAccess, presenter, new Pbkdf2PasswordHasher());
        return new WiredController<>(
                new SignupController(interactor), presenter::prepareRequestFailureView);
    }
}
