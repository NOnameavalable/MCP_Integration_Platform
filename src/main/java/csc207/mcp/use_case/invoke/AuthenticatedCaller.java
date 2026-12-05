package csc207.mcp.use_case.invoke;

import java.util.Objects;

/**
 * Who is calling the gateway, as resolved once by {@link InvokeInputBoundary#authenticate}.
 *
 * @param userId the owner of the API key
 * @param keyDisplayPrefix the key's display prefix, recorded in call history
 */
public record AuthenticatedCaller(String userId, String keyDisplayPrefix) {
    public AuthenticatedCaller {
        Objects.requireNonNull(userId, "userId must not be null");
        Objects.requireNonNull(keyDisplayPrefix, "keyDisplayPrefix must not be null");
    }
}
