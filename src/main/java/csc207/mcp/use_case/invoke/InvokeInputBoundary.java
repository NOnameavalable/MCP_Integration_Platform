package csc207.mcp.use_case.invoke;

/**
 * Input boundary for the gateway's {@code Invoke} use case. Every operation receives the raw API
 * key and checks it first, so a request cannot reach a user's tools without an active key. Results
 * go to the output boundary the interactor was created with.
 */
public interface InvokeInputBoundary {

    /**
     * Checks {@code apiKey} for a request that needs no tool data, such as a protocol handshake.
     * The presenter receives {@code prepareAuthorized} or {@code prepareUnauthorized}.
     */
    void authorize(String apiKey);

    /** Lists all tools in the mcpkit of the user who owns {@code apiKey}. */
    void listTools(String apiKey);

    /** Finds the server owning the requested tool in the key owner's mcpkit and executes it. */
    void callTool(InvokeInputData inputData);
}
