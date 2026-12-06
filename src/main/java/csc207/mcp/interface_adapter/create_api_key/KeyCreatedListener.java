package csc207.mcp.interface_adapter.create_api_key;

/**
 * Receives the one-time plaintext secret of a newly created API key. The secret is handed over
 * once and never kept in {@link CreateApiKeyViewModel} state.
 */
@FunctionalInterface
public interface KeyCreatedListener {
  /** Called once with the new key's ID and its plaintext secret. */
  void onCreated(String keyId, String rawKey);
}
