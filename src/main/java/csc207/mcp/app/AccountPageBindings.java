package csc207.mcp.app;

import csc207.mcp.frameworks_and_drivers.view.content.AccountContent;
import csc207.mcp.interface_adapter.Session;
import csc207.mcp.interface_adapter.create_api_key.CreateApiKeyController;
import csc207.mcp.interface_adapter.create_api_key.CreateApiKeyViewModel;
import csc207.mcp.interface_adapter.revoke_api_key.RevokeApiKeyController;
import csc207.mcp.interface_adapter.revoke_api_key.RevokeApiKeyViewModel;
import java.util.concurrent.Executor;
import javafx.concurrent.Task;

/** Connects the passive account page to session identity and API key use cases. */
public final class AccountPageBindings {
  private AccountPageBindings() { }

  /** Builds production dependencies and binds the account page. */
  public static void bind(AccountContent view, Session session, Runnable showLogin) {
    CreateApiKeyViewModel creation = new CreateApiKeyViewModel();
    RevokeApiKeyViewModel revocation = new RevokeApiKeyViewModel();
    var actions = AccountFactory.create(creation, revocation,
        result -> view.showCreatedKey(result.getKeyId(), result.getRawKey()));
    bind(view, session, showLogin, actions.create(), actions.revoke(), creation, revocation,
        task -> Thread.ofVirtual().name("account-request").start(task));
  }

  /** Injectable use cases and executor allow the binding to be verified without HTTP. */
  public static void bind(AccountContent view, Session session, Runnable showLogin,
      CreateApiKeyController create, RevokeApiKeyController revoke,
      CreateApiKeyViewModel creation, RevokeApiKeyViewModel revocation, Executor executor) {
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
      run(view, executor, () -> create.execute(owner));
    });
    view.setOnRevokeKey(id -> {
      String owner = session.getUserId();
      if (owner == null) { showLogin.run(); return; }
      run(view, executor, () -> revoke.execute(owner, id));
    });
  }

  private static void run(AccountContent view, Executor executor, Runnable action) {
    view.showMessage("");
    view.setBusy(true);
    Task<Void> request = new Task<>() {
      @Override protected Void call() { action.run(); return null; }
    };
    Runnable failure = () -> {
      view.setBusy(false);
      view.showMessage("Key management is temporarily unavailable. Please try again.");
    };
    request.setOnFailed(event -> failure.run());
    request.setOnCancelled(event -> failure.run());
    try { executor.execute(request); } catch (RuntimeException rejected) { failure.run(); }
  }
}
