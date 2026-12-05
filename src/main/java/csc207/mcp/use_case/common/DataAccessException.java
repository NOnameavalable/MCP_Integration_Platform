package csc207.mcp.use_case.common;

import java.util.Objects;

/**
 * Thrown by a data access implementation when a request cannot complete for a technical reason.
 *
 * <p>Outer layers translate their own failures (network errors, bad responses, missing
 * configuration) into this type, so interactors can react to the {@link Kind} without knowing
 * about HTTP or SQL. Business outcomes such as "user not found" are return values, not this
 * exception.
 *
 * <p>It extends {@link IllegalStateException} so code that already catches that type keeps
 * working while features move over one at a time.
 */
public class DataAccessException extends IllegalStateException {
    /** Why the request could not complete. */
    public enum Kind {
        /** The server could not be reached; retrying later may help. */
        UNREACHABLE,
        /** The gateway address or secret is missing or rejected; retrying will not help. */
        NOT_CONFIGURED,
        /** Anything else, such as a malformed response or a server error. */
        UNEXPECTED
    }

    private final Kind kind;

    /**
     * Creates the exception.
     *
     * @param kind why the request could not complete
     * @param message detail for the log, never shown to the user
     * @param cause the original failure, or {@code null}
     */
    public DataAccessException(Kind kind, String message, Throwable cause) {
        super(message, cause);
        this.kind = Objects.requireNonNull(kind, "kind");
    }

    /** Creates the exception without a cause. */
    public DataAccessException(Kind kind, String message) {
        this(kind, message, null);
    }

    /** Returns why the request could not complete. */
    public Kind kind() {
        return kind;
    }
}
