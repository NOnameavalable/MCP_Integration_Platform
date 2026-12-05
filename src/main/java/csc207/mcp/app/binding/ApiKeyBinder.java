package csc207.mcp.app.binding;

import csc207.mcp.frameworks_and_drivers.view.content.ApiKeyCard;
import csc207.mcp.interface_adapter.Session;
import csc207.mcp.interface_adapter.create_api_key.CreateApiKeyController;
import csc207.mcp.interface_adapter.create_api_key.CreateApiKeyViewModel;
import csc207.mcp.interface_adapter.revoke_api_key.RevokeApiKeyController;
import csc207.mcp.interface_adapter.revoke_api_key.RevokeApiKeyViewModel;
import java.util.Objects;
import java.util.concurrent.Executor;

/** Connects the API key card to the session and the create and revoke use cases. */
public final class ApiKeyBinder extends AsyncPageBinder {
    private final ApiKeyCard view;
    private final Session session;
    private final Runnable showLogin;
    private final CreateApiKeyController create;
    private final RevokeApiKeyController revoke;
    private final CreateApiKeyViewModel creation;
    private final RevokeApiKeyViewModel revocation;
    private final Runnable onRevokeFailure;

    /** Creates the production binder using a virtual thread for each request. */
    public ApiKeyBinder(ApiKeyCard view, Session session, Runnable showLogin,
            CreateApiKeyController create, RevokeApiKeyController revoke,
            CreateApiKeyViewModel creation, RevokeApiKeyViewModel revocation,
            Runnable onCreateFailure, Runnable onRevokeFailure) {
        this(view, session, showLogin, create, revoke, creation, revocation,
                onCreateFailure, onRevokeFailure, virtualExecutor("api-key-request"));
    }

    /** Allows deterministic background execution in tests. */
    public ApiKeyBinder(ApiKeyCard view, Session session, Runnable showLogin,
            CreateApiKeyController create, RevokeApiKeyController revoke,
            CreateApiKeyViewModel creation, RevokeApiKeyViewModel revocation,
            Runnable onCreateFailure, Runnable onRevokeFailure, Executor executor) {
        super(executor, onCreateFailure);
        this.view = Objects.requireNonNull(view);
        this.session = Objects.requireNonNull(session);
        this.showLogin = Objects.requireNonNull(showLogin);
        this.create = Objects.requireNonNull(create);
        this.revoke = Objects.requireNonNull(revoke);
        this.creation = Objects.requireNonNull(creation);
        this.revocation = Objects.requireNonNull(revocation);
        this.onRevokeFailure = Objects.requireNonNull(onRevokeFailure);
    }

    @Override
    public void bind() {
        creation.setOnKeyCreated(view::showCreatedKey);
        creation.stateProperty().addListener((observable, before, result) -> {
            view.showKeyProgress(false, false);
            if (result.isSuccessful()) {
                view.showKeyMetadata(result.getKeyId(), result.getDisplayPrefix(),
                        result.getCreatedAt());
                view.showMessage("API key created. Save the secret before closing the dialog.");
            } else {
                view.showMessage(result.getErrorMessage());
            }
        });
        revocation.stateProperty().addListener((observable, before, result) -> {
            view.showKeyProgress(false, false);
            if (result.isSuccessful()) {
                view.clearRevokeKeyId();
                view.showMessage(result.isAlreadyRevoked()
                        ? "This API key was already revoked." : "API key revoked.");
            } else {
                view.showMessage(result.getErrorMessage());
            }
        });
        view.setOnCreateKey(() -> {
            String owner = session.getUserId();
            if (owner == null) {
                showLogin.run();
                return;
            }
            view.showMessage("");
            view.showKeyProgress(true, false);
            runAsync(() -> create.execute(owner));
        });
        view.setOnRevokeKey(id -> {
            String owner = session.getUserId();
            if (owner == null) {
                showLogin.run();
                return;
            }
            view.showMessage("");
            view.showKeyProgress(false, true);
            runAsync(() -> revoke.execute(owner, id), onRevokeFailure);
        });
        // A different user must not see the previous user's key details or messages.
        session.addAuthStateListener(loggedIn -> view.reset());
        view.reset();
    }
}
