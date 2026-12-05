package csc207.mcp.interface_adapter.invoke;

import csc207.mcp.use_case.invoke.AuthenticatedCaller;
import csc207.mcp.use_case.invoke.InvokeInputBoundary;
import csc207.mcp.use_case.invoke.InvokeInputData;
import java.util.Map;
import org.json.JSONException;
import org.json.JSONObject;
import org.json.JSONTokener;

/**
 * Gateway adapter that parses MCP JSON-RPC 2.0 requests, handles protocol-level methods and
 * notifications, and delegates authentication, tool listing, and tool execution to {@link
 * InvokeInputBoundary}.
 */
public class GatewayHandler {
    private final InvokeInputBoundary inputBoundary;

    /** Creates a gateway handler backed by the given invoke use case. */
    public GatewayHandler(InvokeInputBoundary inputBoundary) {
        this.inputBoundary = inputBoundary;
    }

    /** Handles a raw {@code POST /mcp} request body for the caller presenting {@code key}. */
    public InvokeResponse handleRequest(String key, String request) {
        InvokePresenter presenter = new InvokePresenter();

        inputBoundary.authenticate(key, presenter);
        AuthenticatedCaller caller = presenter.getCaller();
        if (caller == null) {
            return presenter.getResponse();
        }

        final JSONObject root;
        try {
            if (request == null || request.isBlank()) {
                presenter.prepareParseError();
                return presenter.getResponse();
            }
            JSONTokener tokener = new JSONTokener(request);
            Object parsed = tokener.nextValue();
            if (tokener.more() && tokener.nextClean() != 0) {
                presenter.prepareParseError();
                return presenter.getResponse();
            }
            if (!(parsed instanceof JSONObject obj)) {
                presenter.prepareInvalidRequest(null);
                return presenter.getResponse();
            }
            root = obj;
        } catch (JSONException e) {
            presenter.prepareParseError();
            return presenter.getResponse();
        }

        boolean hasId = root.has("id");
        Object id = hasId ? root.opt("id") : null;
        presenter.setRequestId(id);

        if (!"2.0".equals(root.opt("jsonrpc"))) {
            presenter.prepareInvalidRequest(id);
            return presenter.getResponse();
        }

        Object rawMethod = root.opt("method");
        if (!(rawMethod instanceof String method) || method.isBlank()) {
            presenter.prepareInvalidRequest(id);
            return presenter.getResponse();
        }

        if (!hasId) {
            presenter.prepareNoContent();
            return presenter.getResponse();
        }

        switch (method) {
            case "initialize" -> presenter.prepareInitialize();
            case "ping" -> presenter.preparePing();
            case "tools/list" -> inputBoundary.listTools(caller, presenter);
            case "tools/call" -> handleToolsCall(caller, root, presenter);
            default -> presenter.prepareMethodNotFound(method);
        }

        return presenter.getResponse();
    }

    private void handleToolsCall(AuthenticatedCaller caller, JSONObject root,
            InvokePresenter presenter) {
        Object rawParams = root.opt("params");
        if (!(rawParams instanceof JSONObject params)) {
            presenter.prepareInvalidParams("Invalid params: params object is required");
            return;
        }

        Object rawName = params.opt("name");
        if (!(rawName instanceof String toolName) || toolName.isBlank()) {
            presenter.prepareInvalidParams("Invalid params: tool name is required");
            return;
        }

        Map<String, Object> arguments = Map.of();
        if (params.has("arguments") && !params.isNull("arguments")) {
            Object rawArgs = params.opt("arguments");
            if (!(rawArgs instanceof JSONObject argsJson)) {
                presenter.prepareInvalidParams("Invalid params: arguments must be an object");
                return;
            }
            arguments = argsJson.toMap();
        }

        inputBoundary.callTool(new InvokeInputData(caller, toolName, arguments), presenter);
    }
}
