package csc207.mcp.use_case.invoke;

/** Turns a raw API key into the hash it is stored under; the encoding lives in an outer layer. */
@FunctionalInterface
public interface ApiKeyHasher {
    /**
     * Hashes a raw API key.
     *
     * @param rawKey the key the client sent; never null or blank
     * @return the encoded hash used to look up the key
     */
    String hash(String rawKey);
}
