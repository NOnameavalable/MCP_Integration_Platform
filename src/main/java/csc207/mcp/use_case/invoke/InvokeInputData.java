package csc207.mcp.use_case.invoke;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/** Domain input for invoking a tool in the caller's mcpkit. */
public class InvokeInputData {
    private final String key;
    private final String toolName;
    private final Map<String, Object> arguments;

    /** Creates tool invocation input with an API key, target tool name, and arguments map. */
    public InvokeInputData(String key, String toolName, Map<String, Object> arguments) {
        this.key = key;
        this.toolName = toolName;
        this.arguments =
                arguments == null
                        ? Map.of()
                        : Collections.unmodifiableMap(new HashMap<>(arguments));
    }

    public String getKey() {
        return key;
    }

    public String getToolName() {
        return toolName;
    }

    public Map<String, Object> getArguments() {
        return arguments;
    }
}
