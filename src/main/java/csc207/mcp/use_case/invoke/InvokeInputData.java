package csc207.mcp.use_case.invoke;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/** Domain input for invoking a tool with an API key. */
public class InvokeInputData {
    private final String apiKey;
    private final String toolName;
    private final Map<String, Object> arguments;

    /** Creates tool invocation input for a raw API key, target tool name, and arguments. */
    public InvokeInputData(String apiKey, String toolName, Map<String, Object> arguments) {
        this.apiKey = apiKey;
        this.toolName = toolName;
        this.arguments =
                arguments == null
                        ? Map.of()
                        : Collections.unmodifiableMap(new HashMap<>(arguments));
    }

    public String getApiKey() {
        return apiKey;
    }

    public String getToolName() {
        return toolName;
    }

    public Map<String, Object> getArguments() {
        return arguments;
    }
}
