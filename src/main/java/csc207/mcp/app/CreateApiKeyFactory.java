package csc207.mcp.app;

import csc207.mcp.frameworks_and_drivers.data_access_object.HttpApiKeyDataAccessObject;
import csc207.mcp.frameworks_and_drivers.security.SecureApiKeyCredentials;
import csc207.mcp.interface_adapter.create_api_key.CreateApiKeyController;
import csc207.mcp.interface_adapter.create_api_key.CreateApiKeyPresenter;
import csc207.mcp.interface_adapter.create_api_key.CreateApiKeyViewModel;
import csc207.mcp.interface_adapter.notice.NoticeViewModel;
import csc207.mcp.use_case.create_api_key.CreateApiKeyDataAccessInterface;
import csc207.mcp.use_case.create_api_key.CreateApiKeyInteractor;
import java.util.function.Consumer;
import java.util.function.Supplier;

/** Assembles API key creation with either lazy remote HTTP data access or an injected DAO. */
public final class CreateApiKeyFactory {
    private CreateApiKeyFactory() {}

    /** Production entry point; resolves remote gateway configuration on first key creation. */
    public static WiredController<CreateApiKeyController> create(
            CreateApiKeyViewModel viewModel, NoticeViewModel notices) {
        return assemble(remoteDataAccess(), new CreateApiKeyPresenter(viewModel, notices));
    }

    /** Testing entry point with an injected DAO and custom UI dispatcher. */
    public static WiredController<CreateApiKeyController> create(
            CreateApiKeyDataAccessInterface dataAccess,
            CreateApiKeyViewModel viewModel,
            NoticeViewModel notices,
            Consumer<Runnable> uiDispatcher) {
        return assemble(dataAccess, new CreateApiKeyPresenter(viewModel, notices, uiDispatcher));
    }

    private static CreateApiKeyDataAccessInterface remoteDataAccess() {
        Supplier<HttpApiKeyDataAccessObject> delegate =
                RemoteDbClientSupplier.lazyDao("API key management",
                        HttpApiKeyDataAccessObject::new);
        return apiKey -> delegate.get().save(apiKey);
    }

    private static WiredController<CreateApiKeyController> assemble(
            CreateApiKeyDataAccessInterface dataAccess, CreateApiKeyPresenter presenter) {
        CreateApiKeyInteractor interactor =
                new CreateApiKeyInteractor(dataAccess, presenter, new SecureApiKeyCredentials());
        return new WiredController<>(
                new CreateApiKeyController(interactor), presenter::prepareRequestFailureView);
    }
}
