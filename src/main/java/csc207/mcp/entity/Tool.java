package csc207.mcp.entity;

import java.util.Objects;

/**
 * Represents a single tool provided by an MCP server.
 */
public class Tool {
    /** Schema used when a tool declares no input parameters. */
    public static final String DEFAULT_INPUT_SCHEMA = "{\"type\":\"object\",\"properties\":{}}";

    private final String name;
    private final String description;
    private final String inputSchema;

    public Tool(String name, String description, String inputSchema) {
        this.name = Objects.requireNonNull(name, "name");
        this.description = description == null ? "" : description;
        this.inputSchema = (inputSchema == null || inputSchema.isBlank())
                ? DEFAULT_INPUT_SCHEMA
                : inputSchema;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public String getInputSchema() {
        return inputSchema;
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj)
            return true;
        if (!(obj instanceof Tool))
            return false;
        Tool other = (Tool) obj;
        return this.name.equals(other.name);
    }

    @Override
    public int hashCode() {
        return name.hashCode();
    }
}
