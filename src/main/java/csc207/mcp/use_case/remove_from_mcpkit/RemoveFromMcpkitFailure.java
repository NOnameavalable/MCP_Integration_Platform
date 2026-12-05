package csc207.mcp.use_case.remove_from_mcpkit;

import csc207.mcp.use_case.common.DataAccessException;

/** Why removing a server from the MCP kit failed; the presenter decides how each one is shown. */
public enum RemoveFromMcpkitFailure {
    /** No user is signed in. */
    NOT_LOGGED_IN,
    /** The server could not be reached. */
    SERVER_UNREACHABLE,
    /** The app is missing its gateway configuration. */
    NOT_CONFIGURED,
    /** Any other failure. */
    UNEXPECTED;

    /** Maps a data access failure to the matching remove failure. */
    public static RemoveFromMcpkitFailure from(DataAccessException.Kind kind) {
        return switch (kind) {
            case UNREACHABLE -> SERVER_UNREACHABLE;
            case NOT_CONFIGURED -> NOT_CONFIGURED;
            case UNEXPECTED -> UNEXPECTED;
        };
    }
}
