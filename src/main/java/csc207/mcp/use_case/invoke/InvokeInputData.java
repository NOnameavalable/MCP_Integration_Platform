package csc207.mcp.use_case.invoke;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/** Domain input for invoking a tool in the authenticated caller's mcpkit. */
public class InvokeInputData {
    private final AuthenticatedCaller caller;
    private final String toolName;
    private final Map<String, Object> arguments;

    /** Creates tool invocation input for an authenticated caller, target tool name, and arguments. */
    public InvokeInputData(AuthenticatedCaller caller, String toolName, Map<String, Object> arguments) {
        this.caller = Objects.requireNonNull(caller, "caller must not be null");
        this.toolName = toolName;
        this.arguments =
                arguments == null
                        ? Map.of()
                        : Collections.unmodifiableMap(new HashMap<>(arguments));
    }

    public AuthenticatedCaller getCaller() {
        return caller;
    }

    public String getToolName() {
        return toolName;
    }

    public Map<String, Object> getArguments() {
        return arguments;
    }
}
