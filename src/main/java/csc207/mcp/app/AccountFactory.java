package csc207.mcp.app;

import csc207.mcp.entity.ApiKey;
import csc207.mcp.frameworks_and_drivers.data_access_object.HttpApiKeyDataAccessObject;
import csc207.mcp.frameworks_and_drivers.data_access_object.HttpDbClient;
import csc207.mcp.interface_adapter.create_api_key.CreateApiKeyController;
import csc207.mcp.interface_adapter.create_api_key.CreateApiKeyViewModel;
import csc207.mcp.interface_adapter.revoke_api_key.RevokeApiKeyController;
import csc207.mcp.interface_adapter.revoke_api_key.RevokeApiKeyViewModel;
import csc207.mcp.use_case.create_api_key.CreateApiKeyDataAccessInterface;
import csc207.mcp.use_case.create_api_key.CreateApiKeyOutputData;
import csc207.mcp.use_case.revoke_api_key.RevokeApiKeyDataAccessInterface;
import java.util.Optional;
import java.util.function.Consumer;

/** Assembles key management against the same remote database as login. */
public final class AccountFactory {
  private AccountFactory() { }

  /** Creates key controllers without contacting the server at page construction. */
  public static Actions create(CreateApiKeyViewModel createModel, RevokeApiKeyViewModel revokeModel,
      Consumer<CreateApiKeyOutputData> onCreated) {
    RemoteKeys dao = new RemoteKeys();
    return new Actions(CreateApiKeyFactory.create(dao, createModel, onCreated),
        RevokeApiKeyFactory.create(dao, revokeModel, () -> { }));
  }

  /** Controllers supplied to the page binding. */
  public record Actions(CreateApiKeyController create, RevokeApiKeyController revoke) { }

  private static final class RemoteKeys
      implements CreateApiKeyDataAccessInterface, RevokeApiKeyDataAccessInterface {
    private HttpApiKeyDataAccessObject delegate;
    private synchronized HttpApiKeyDataAccessObject dao() {
      if (delegate == null) {
        String url = System.getProperty("mcp.gateway.url", System.getenv("MCP_GATEWAY_URL"));
        String secret = System.getProperty("mcp.internal.secret", System.getenv("MCP_INTERNAL_SECRET"));
        if (url == null || url.isBlank() || secret == null || secret.isBlank()) {
          throw new IllegalStateException("Remote key management is not configured");
        }
        delegate = new HttpApiKeyDataAccessObject(new HttpDbClient(url, secret));
      }
      return delegate;
    }
    @Override public void save(ApiKey key) { dao().save(key); }
    @Override public Optional<ApiKey> findById(String id) { return dao().findById(id); }
    @Override public void revoke(String id, String owner) { dao().revoke(id, owner); }
  }
}
