package csc207.mcp.use_case.invoke;

/**
 * Input boundary for gateway authentication, tool listing, and tool execution. Results go to the
 * output boundary the interactor was created with.
 */
public interface InvokeInputBoundary {

    /**
     * Looks up {@code apiKey} once. If it belongs to an active key, the presenter receives the
     * {@link AuthenticatedCaller} that later calls use instead of the raw key.
     */
    void authenticate(String apiKey);

    /** Lists all tools in the authenticated caller's mcpkit. */
    void listTools(AuthenticatedCaller caller);

    /** Looks up the server owning the requested tool in the user's mcpkit and executes it. */
    void callTool(InvokeInputData inputData);
}
