package csc207.mcp.interface_adapter.notice;

/**
 * Notices shared by every presenter for failures that are not specific to one use case: the
 * server cannot be reached, the app is not configured, or something unexpected went wrong.
 *
 * <p>Presenters call these from the matching {@code switch} cases so the wording lives in one
 * place.
 */
public final class CommonNotices {
    private CommonNotices() {
    }

    /** The server could not be reached; retrying later may help. */
    public static Notice serverUnreachable() {
        return Notice.error("Can't reach the server", "Check your connection and try again.");
    }

    /** The gateway address or internal secret is missing or wrong; retrying will not help. */
    public static Notice notConfigured() {
        return Notice.error("Server not configured",
                "Check MCP_GATEWAY_URL and MCP_INTERNAL_SECRET, then restart the app.");
    }

    /** Any other failure; details belong in the log, not in the message. */
    public static Notice unexpected() {
        return Notice.error("Something went wrong", "Please try again.");
    }
}
