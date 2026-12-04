package csc207.mcp.entity;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** Catalog information shared by marketplace loading and search. */
public class Mcp {
    private final String name;
    private final String description;
    private final String mcpId;
    private final String url;
    private final List<Tool> tools;

    public Mcp(String name, String description, String mcpId, String url, List<Tool> tools) {
        this.name = name;
        this.description = description;
        this.mcpId = mcpId;
        this.url = Objects.requireNonNull(url, "url");
        this.tools = new ArrayList<>(tools);
    }

    public String getMcpName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public String getMcpId() {
        return mcpId;
    }

    public String getUrl() {
        return url;
    }

    /** Returns the live list of tools provided by this server. */
    public List<Tool> getTools() {
        return tools;
    }
}
