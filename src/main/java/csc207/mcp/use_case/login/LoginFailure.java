package csc207.mcp.use_case.login;

import csc207.mcp.use_case.common.DataAccessException;

/** Why a login attempt failed; the presenter decides how each one is shown. */
public enum LoginFailure {
    /** The username or email field is empty. */
    MISSING_IDENTIFIER,
    /** The password field is empty. */
    MISSING_PASSWORD,
    /** No account matches the identifier. */
    USER_NOT_FOUND,
    /** The account exists but the password does not match. */
    WRONG_PASSWORD,
    /** The server could not be reached. */
    SERVER_UNREACHABLE,
    /** The app is missing its gateway configuration. */
    NOT_CONFIGURED,
    /** Any other failure. */
    UNEXPECTED;

    /** Maps a data access failure to the matching login failure. */
    public static LoginFailure from(DataAccessException.Kind kind) {
        return switch (kind) {
            case UNREACHABLE -> SERVER_UNREACHABLE;
            case NOT_CONFIGURED -> NOT_CONFIGURED;
            case UNEXPECTED -> UNEXPECTED;
        };
    }
}
