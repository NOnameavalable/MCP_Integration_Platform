package csc207.mcp.app.binding;

import csc207.mcp.frameworks_and_drivers.view.content.AccountContent;
import csc207.mcp.interface_adapter.Session;
import csc207.mcp.interface_adapter.create_api_key.CreateApiKeyController;
import csc207.mcp.interface_adapter.create_api_key.CreateApiKeyViewModel;
import csc207.mcp.interface_adapter.revoke_api_key.RevokeApiKeyController;
import csc207.mcp.interface_adapter.revoke_api_key.RevokeApiKeyViewModel;
import java.util.Objects;
import java.util.concurrent.Executor;

/** Connects the passive account page to identity and key presentation state. */
public final class AccountPageBinder extends PageBinder {
  private final AccountContent view;
  private final Session session;
  private final Runnable showLogin;
  private final CreateApiKeyController create;
  private final RevokeApiKeyController revoke;
  private final CreateApiKeyViewModel creation;
  private final RevokeApiKeyViewModel revocation;
  private final Runnable onRevokeFailure;

  /** Creates the production binder using a virtual thread for each request. */
  public AccountPageBinder(AccountContent view, Session session, Runnable showLogin,
      CreateApiKeyController create, RevokeApiKeyController revoke,
      CreateApiKeyViewModel creation, RevokeApiKeyViewModel revocation,
      Runnable onCreateFailure, Runnable onRevokeFailure) {
    this(view, session, showLogin, create, revoke, creation, revocation,
        onCreateFailure, onRevokeFailure, virtualExecutor("account-request"));
  }

  /** Allows deterministic background execution in tests. */
  public AccountPageBinder(AccountContent view, Session session, Runnable showLogin,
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
    creation.setOnKeyCreated(result -> view.showCreatedKey(result.getKeyId(), result.getRawKey()));
    Runnable render = () -> view.renderProfile(session.getUserId(), session.getUsername(), session.getEmail());
    render.run();
    session.addAuthStateListener(loggedIn -> render.run());
    view.setOnLogin(showLogin);
    view.setOnLogout(session::logout);
    creation.stateProperty().addListener((o, before, result) -> {
      view.setBusy(false);
      view.showMessage(result.isSuccessful()
          ? "API key created. Key ID: " + result.getKeyId() : result.getErrorMessage());
    });
    revocation.stateProperty().addListener((o, before, result) -> {
      view.setBusy(false);
      view.showMessage(result.isSuccessful() ? "API key revoked." : result.getErrorMessage());
    });
    view.setOnCreateKey(() -> {
      String owner = session.getUserId();
      if (owner == null) { showLogin.run(); return; }
      view.showMessage("");
      view.setBusy(true);
      runAsync(() -> create.execute(owner));
    });
    view.setOnRevokeKey(id -> {
      String owner = session.getUserId();
      if (owner == null) { showLogin.run(); return; }
      view.showMessage("");
      view.setBusy(true);
      runAsync(() -> revoke.execute(owner, id), onRevokeFailure);
    });
  }
}
