package csc207.mcp.use_case.signup;

import csc207.mcp.use_case.common.DataAccessException;

/** Why a signup attempt failed; the presenter decides how each one is shown. */
public enum SignupFailure {
    /** The username is missing or blank. */
    MISSING_USERNAME,
    /** The email is missing or not a valid address. */
    INVALID_EMAIL,
    /** The password is missing or blank. */
    MISSING_PASSWORD,
    /** The repeated password does not match the password. */
    PASSWORDS_DO_NOT_MATCH,
    /** The username or email already belongs to an account. */
    ALREADY_REGISTERED,
    /** The server could not be reached. */
    SERVER_UNREACHABLE,
    /** The app is missing its gateway configuration. */
    NOT_CONFIGURED,
    /** Any other failure. */
    UNEXPECTED;

    /** Maps a data access failure to the matching signup failure. */
    public static SignupFailure from(DataAccessException.Kind kind) {
        return switch (kind) {
            case UNREACHABLE -> SERVER_UNREACHABLE;
            case NOT_CONFIGURED -> NOT_CONFIGURED;
            case UNEXPECTED -> UNEXPECTED;
        };
    }
}
