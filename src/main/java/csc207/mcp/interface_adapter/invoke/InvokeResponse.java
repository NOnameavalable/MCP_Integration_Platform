package csc207.mcp.interface_adapter.invoke;

/** HTTP status code and optional body ({@code null} for 202 notifications) for a gateway response. */
public class InvokeResponse {
    private final String response;
    private final String statusCode;

    /** Creates a response with the given status code and optional body. */
    public InvokeResponse(String statusCode, String response) {
        this.response = response;
        this.statusCode = statusCode;
    }

    public String getResponse() {
        return response;
    }

    public String getStatusCode() {
        return statusCode;
    }
}
