package csc207.mcp.app.binding;

import csc207.mcp.frameworks_and_drivers.view.content.AccountContent;
import csc207.mcp.interface_adapter.Session;
import csc207.mcp.interface_adapter.account.AccountViewModel;
import csc207.mcp.interface_adapter.create_api_key.CreateApiKeyController;
import csc207.mcp.interface_adapter.create_api_key.CreateApiKeyViewModel;
import csc207.mcp.interface_adapter.revoke_api_key.RevokeApiKeyController;
import csc207.mcp.interface_adapter.revoke_api_key.RevokeApiKeyViewModel;
import java.util.Objects;
import java.util.concurrent.Executor;

/** Connects the passive account page to identity and key presentation state. */
public final class AccountPageBinder extends PageBinder {
  private final AccountContent view;
  private final AccountViewModel account;
  private final Session session;
  private final Runnable showLogin;
  private final CreateApiKeyController create;
  private final RevokeApiKeyController revoke;
  private final CreateApiKeyViewModel creation;
  private final RevokeApiKeyViewModel revocation;
  private final Runnable onRevokeFailure;

  /** Creates the production binder using a virtual thread for each request. */
  public AccountPageBinder(AccountContent view, AccountViewModel account, Session session, Runnable showLogin,
      CreateApiKeyController create, RevokeApiKeyController revoke,
      CreateApiKeyViewModel creation, RevokeApiKeyViewModel revocation,
      Runnable onCreateFailure, Runnable onRevokeFailure) {
    this(view, account, session, showLogin, create, revoke, creation, revocation,
        onCreateFailure, onRevokeFailure, virtualExecutor("account-request"));
  }

  /** Allows deterministic background execution in tests. */
  public AccountPageBinder(AccountContent view, AccountViewModel account, Session session, Runnable showLogin,
      CreateApiKeyController create, RevokeApiKeyController revoke,
      CreateApiKeyViewModel creation, RevokeApiKeyViewModel revocation,
      Runnable onCreateFailure, Runnable onRevokeFailure, Executor executor) {
    super(executor, onCreateFailure);
    this.view = Objects.requireNonNull(view);
    this.account = Objects.requireNonNull(account);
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
    account.stateProperty().addListener((o, before, state) -> view.render(state));
    view.render(account.getState());
    Runnable render = () -> account.showIdentity(session.getUserId(), session.getUsername(), session.getEmail());
    render.run();
    session.addAuthStateListener(loggedIn -> render.run());
    view.setOnLogin(showLogin);
    creation.stateProperty().addListener((o, before, result) -> {
      if (result.isSuccessful()) {
        account.showCreated(result.getKeyId(), result.getDisplayPrefix(), result.getCreatedAt());
      } else {
        account.showFailure(result.getErrorMessage());
      }
    });
    revocation.stateProperty().addListener((o, before, result) -> {
      if (result.isSuccessful()) {
        account.showRevoked(result.isAlreadyRevoked());
      } else {
        account.showFailure(result.getErrorMessage());
      }
    });
    view.setOnCreateKey(() -> {
      String owner = session.getUserId();
      if (owner == null) { showLogin.run(); return; }
      account.begin(AccountViewModel.Operation.CREATING);
      runAsync(() -> create.execute(owner));
    });
    view.setOnRevokeKey(id -> {
      String owner = session.getUserId();
      if (owner == null) { showLogin.run(); return; }
      account.begin(AccountViewModel.Operation.REVOKING);
      runAsync(() -> revoke.execute(owner, id), onRevokeFailure);
    });
  }
}
