package csc207.mcp.use_case.revoke_api_key;

import csc207.mcp.use_case.common.DataAccessException;

/** Why revoking an API key failed; the presenter decides how each one is shown. */
public enum RevokeApiKeyFailure {
    /** No key was selected. */
    NOT_SELECTED,
    /** No user is signed in. */
    NOT_LOGGED_IN,
    /** The key does not exist or belongs to another account. */
    NOT_OWNED,
    /** The server could not be reached. */
    SERVER_UNREACHABLE,
    /** The app is missing its gateway configuration. */
    NOT_CONFIGURED,
    /** Any other failure. */
    UNEXPECTED;

    /** Maps a data access failure to the matching revoke failure. */
    public static RevokeApiKeyFailure from(DataAccessException.Kind kind) {
        return switch (kind) {
            case UNREACHABLE -> SERVER_UNREACHABLE;
            case NOT_CONFIGURED -> NOT_CONFIGURED;
            case UNEXPECTED -> UNEXPECTED;
        };
    }
}
