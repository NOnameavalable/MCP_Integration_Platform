package csc207.mcp.use_case.invoke;

/** Input boundary for gateway authentication, tool listing, and tool execution. */
public interface InvokeInputBoundary {

    /** Validates that {@code apiKey} belongs to an active key record. */
    void authenticate(String apiKey, InvokeOutputBoundary presenter);

    /** Lists all tools in the authenticated user's mcpkit. */
    void listTools(String apiKey, InvokeOutputBoundary presenter);

    /** Looks up the server owning the requested tool in the user's mcpkit and executes it. */
    void callTool(InvokeInputData inputData, InvokeOutputBoundary presenter);
}
