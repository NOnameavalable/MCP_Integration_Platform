package csc207.mcp.use_case.create_api_key;

/** Credential generation and verification encoding live outside the business rules. */
public interface ApiKeyCredentials {
  /** Returns a new random secret for an API key. */
  String generateSecret();

  /** Returns the stored hash of {@code secret}. */
  String hashSecret(String secret);
}
