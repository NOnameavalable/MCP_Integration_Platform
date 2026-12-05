package csc207.mcp.app;

import csc207.mcp.entity.ApiKey;
import csc207.mcp.frameworks_and_drivers.data_access_object.HttpApiKeyDataAccessObject;
import csc207.mcp.interface_adapter.revoke_api_key.RevokeApiKeyController;
import csc207.mcp.interface_adapter.revoke_api_key.RevokeApiKeyPresenter;
import csc207.mcp.interface_adapter.revoke_api_key.RevokeApiKeyViewModel;
import csc207.mcp.interface_adapter.notice.NoticeViewModel;
import csc207.mcp.use_case.revoke_api_key.RevokeApiKeyDataAccessInterface;
import csc207.mcp.use_case.revoke_api_key.RevokeApiKeyInteractor;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Supplier;

/** Assembles API key revocation with either lazy remote HTTP data access or an injected DAO. */
public final class RevokeApiKeyFactory {
    private RevokeApiKeyFactory() {}

    /** Production entry point; resolves remote gateway configuration on first revocation. */
    public static WiredController<RevokeApiKeyController> create(
            RevokeApiKeyViewModel viewModel, NoticeViewModel notices) {
        return assemble(remoteDataAccess(), new RevokeApiKeyPresenter(viewModel, notices));
    }

    /** Testing entry point with an injected DAO and custom UI dispatcher. */
    public static WiredController<RevokeApiKeyController> create(
            RevokeApiKeyDataAccessInterface dataAccess,
            RevokeApiKeyViewModel viewModel,
            NoticeViewModel notices,
            Consumer<Runnable> uiDispatcher) {
        return assemble(dataAccess, new RevokeApiKeyPresenter(viewModel, notices, uiDispatcher));
    }

    private static RevokeApiKeyDataAccessInterface remoteDataAccess() {
        Supplier<HttpApiKeyDataAccessObject> delegate =
                RemoteDbClientSupplier.lazyDao("API key management",
                        HttpApiKeyDataAccessObject::new);
        return new RevokeApiKeyDataAccessInterface() {
            @Override
            public Optional<ApiKey> findById(String keyId) {
                return delegate.get().findById(keyId);
            }

            @Override
            public void revoke(String keyId, String ownerUserId) {
                delegate.get().revoke(keyId, ownerUserId);
            }
        };
    }

    private static WiredController<RevokeApiKeyController> assemble(
            RevokeApiKeyDataAccessInterface dataAccess, RevokeApiKeyPresenter presenter) {
        RevokeApiKeyInteractor interactor = new RevokeApiKeyInteractor(dataAccess, presenter);
        return new WiredController<>(
                new RevokeApiKeyController(interactor), presenter::prepareRequestFailureView);
    }
}
