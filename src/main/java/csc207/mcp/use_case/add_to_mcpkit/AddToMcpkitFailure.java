package csc207.mcp.use_case.add_to_mcpkit;

import csc207.mcp.use_case.common.DataAccessException;

/** Why adding a server to the MCP kit failed; the presenter decides how each one is shown. */
public enum AddToMcpkitFailure {
    /** No user is signed in. */
    NOT_LOGGED_IN,
    /** The server or user record does not exist, or no server was given. */
    NOT_FOUND,
    /** The server is already in the user's MCP kit. */
    ALREADY_IN_KIT,
    /** The server could not be reached. */
    SERVER_UNREACHABLE,
    /** The app is missing its gateway configuration. */
    NOT_CONFIGURED,
    /** Any other failure. */
    UNEXPECTED;

    /** Maps a data access failure to the matching add failure. */
    public static AddToMcpkitFailure from(DataAccessException.Kind kind) {
        return switch (kind) {
            case UNREACHABLE -> SERVER_UNREACHABLE;
            case NOT_CONFIGURED -> NOT_CONFIGURED;
            case UNEXPECTED -> UNEXPECTED;
        };
    }
}
