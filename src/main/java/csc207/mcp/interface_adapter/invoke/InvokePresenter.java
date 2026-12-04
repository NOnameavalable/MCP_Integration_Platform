package csc207.mcp.interface_adapter.invoke;

import csc207.mcp.use_case.invoke.InvokeOutputBoundary;
import org.json.JSONObject;

/** Formats {@code Invoke} results, JSON-RPC errors, and 202 notifications into an {@link InvokeResponse}. */
public class InvokePresenter implements InvokeOutputBoundary {
    private InvokeResponse response;

    @Override
    public void prepareSuccessView(String statusCode, String response) {
        this.response = new InvokeResponse(statusCode, response);
    }

    @Override
    public void prepareFailView(String statusCode, String response) {
        this.response = new InvokeResponse(statusCode, response);
    }

    @Override
    public void prepareRpcError(Object id, int code, String message) {
        JSONObject error = new JSONObject();
        error.put("code", code);
        error.put("message", message);

        JSONObject envelope = new JSONObject();
        envelope.put("jsonrpc", "2.0");
        envelope.put("id", id == null ? JSONObject.NULL : id);
        envelope.put("error", error);

        this.response = new InvokeResponse("200", envelope.toString());
    }

    @Override
    public void prepareNoContent() {
        this.response = new InvokeResponse("202", null);
    }

    /** Returns the formatted gateway response produced by the use case. */
    public InvokeResponse getResponse() {
        return this.response;
    }
}
