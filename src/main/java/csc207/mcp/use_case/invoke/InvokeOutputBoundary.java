package csc207.mcp.use_case.invoke;

/** Output boundary for MCP {@code /mcp} invocations. */
public interface InvokeOutputBoundary {

    /** Presents a successful JSON-RPC response. */
    void prepareSuccessView(String statusCode, String response);

    /** Presents an HTTP-level failure (such as 401 for an invalid API key). */
    void prepareFailView(String statusCode, String response);

    /** Presents a JSON-RPC 2.0 error over HTTP 200. */
    void prepareRpcError(Object id, int code, String message);

    /** Presents an empty HTTP 202 acknowledgement for notifications. */
    void prepareNoContent();
}
