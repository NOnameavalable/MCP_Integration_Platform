package csc207.mcp.interface_adapter.invoke;

import csc207.mcp.use_case.invoke.InvokeInputBoundary;
import csc207.mcp.use_case.invoke.InvokeInputData;
import csc207.mcp.use_case.invoke.InvokeOutputBoundary;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import org.json.JSONException;
import org.json.JSONObject;
import org.json.JSONTokener;

/**
 * Controller for the MCP gateway. It parses JSON-RPC 2.0 requests and passes each one to {@link
 * InvokeInputBoundary} together with the caller's API key.
 *
 * <p>{@code tools/list} and {@code tools/call} go to the matching use case operation. Requests
 * that need no tool data, such as {@code initialize}, {@code ping}, notifications, and malformed
 * requests, get their protocol reply from the presenter and then go to {@code authorize}. The
 * interactor is therefore the only place that checks API keys, and an invalid key always gets a
 * 401.
 *
 * <p>Requests can arrive at the same time and each needs its own response, so every request gets
 * a new presenter and an interactor created with it.
 */
public class GatewayHandler {
    private final Function<InvokeOutputBoundary, InvokeInputBoundary> interactors;

    /**
     * Creates a gateway handler.
     *
     * @param interactors creates the invoke use case for one request, reporting to the given
     *     presenter
     */
    public GatewayHandler(Function<InvokeOutputBoundary, InvokeInputBoundary> interactors) {
        this.interactors = Objects.requireNonNull(interactors, "interactors must not be null");
    }

    /** Handles a raw {@code POST /mcp} request body for the caller presenting {@code key}. */
    public InvokeResponse handleRequest(String key, String request) {
        InvokePresenter presenter = new InvokePresenter();
        InvokeInputBoundary interactor = interactors.apply(presenter);
        if (!routeToToolUseCase(key, request, interactor, presenter)) {
            interactor.authorize(key);
        }
        return presenter.getResponse();
    }

    /**
     * Sends a tool request to the interactor. Returns {@code false} if the request needs no tool
     * data, in which case the presenter already holds its protocol reply.
     */
    private boolean routeToToolUseCase(String key, String request, InvokeInputBoundary interactor,
            InvokePresenter presenter) {
        JSONObject root = parseRequestObject(request, presenter);
        if (root == null) {
            return false;
        }

        boolean hasId = root.has("id");
        Object id = hasId ? root.opt("id") : null;
        presenter.setRequestId(id);

        if (!"2.0".equals(root.opt("jsonrpc"))) {
            presenter.prepareInvalidRequest(id);
            return false;
        }
        Object rawMethod = root.opt("method");
        if (!(rawMethod instanceof String method) || method.isBlank()) {
            presenter.prepareInvalidRequest(id);
            return false;
        }
        if (!hasId) {
            presenter.prepareNoContent();
            return false;
        }

        switch (method) {
            case "tools/list" -> {
                interactor.listTools(key);
                return true;
            }
            case "tools/call" -> {
                return routeToolsCall(key, root, interactor, presenter);
            }
            case "initialize" -> presenter.prepareInitialize();
            case "ping" -> presenter.preparePing();
            default -> presenter.prepareMethodNotFound(method);
        }
        return false;
    }

    /** Returns the request as a JSON object, or {@code null} after preparing a protocol error. */
    private static JSONObject parseRequestObject(String request, InvokePresenter presenter) {
        if (request == null || request.isBlank()) {
            presenter.prepareParseError();
            return null;
        }
        try {
            JSONTokener tokener = new JSONTokener(request);
            Object parsed = tokener.nextValue();
            if (tokener.more() && tokener.nextClean() != 0) {
                presenter.prepareParseError();
                return null;
            }
            if (!(parsed instanceof JSONObject obj)) {
                presenter.prepareInvalidRequest(null);
                return null;
            }
            return obj;
        } catch (JSONException e) {
            presenter.prepareParseError();
            return null;
        }
    }

    /** Sends a valid {@code tools/call} to the interactor, or prepares an invalid-params error. */
    private static boolean routeToolsCall(String key, JSONObject root,
            InvokeInputBoundary interactor, InvokePresenter presenter) {
        Object rawParams = root.opt("params");
        if (!(rawParams instanceof JSONObject params)) {
            presenter.prepareInvalidParams("Invalid params: params object is required");
            return false;
        }
        Object rawName = params.opt("name");
        if (!(rawName instanceof String toolName) || toolName.isBlank()) {
            presenter.prepareInvalidParams("Invalid params: tool name is required");
            return false;
        }

        Map<String, Object> arguments = Map.of();
        if (params.has("arguments") && !params.isNull("arguments")) {
            Object rawArgs = params.opt("arguments");
            if (!(rawArgs instanceof JSONObject argsJson)) {
                presenter.prepareInvalidParams("Invalid params: arguments must be an object");
                return false;
            }
            arguments = argsJson.toMap();
        }
        interactor.callTool(new InvokeInputData(key, toolName, arguments));
        return true;
    }
}
