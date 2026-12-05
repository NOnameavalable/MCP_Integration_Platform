package csc207.mcp.use_case.create_api_key;

import csc207.mcp.use_case.common.DataAccessException;

/** Why creating an API key failed; the presenter decides how each one is shown. */
public enum CreateApiKeyFailure {
    /** No user is signed in. */
    NOT_LOGGED_IN,
    /** The server could not be reached. */
    SERVER_UNREACHABLE,
    /** The app is missing its gateway configuration. */
    NOT_CONFIGURED,
    /** Any other failure, including a key that could not be generated or saved. */
    UNEXPECTED;

    /** Maps a data access failure to the matching create-key failure. */
    public static CreateApiKeyFailure from(DataAccessException.Kind kind) {
        return switch (kind) {
            case UNREACHABLE -> SERVER_UNREACHABLE;
            case NOT_CONFIGURED -> NOT_CONFIGURED;
            case UNEXPECTED -> UNEXPECTED;
        };
    }
}
