package csc207.mcp.use_case.mcp_data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import csc207.mcp.entity.Mcp;
import csc207.mcp.entity.Tool;
import java.util.List;
import org.junit.jupiter.api.Test;

class McpDataMapperTest {
    @Test
    void recordsFillDefaultsForNulls() {
        McpData mcp = new McpData("m1", "Weather", null, "https://w.example/mcp", null);
        assertEquals("", mcp.description());
        assertTrue(mcp.tools().isEmpty());
        McpData.ToolData tool = new McpData.ToolData("t", null, "{}", null);
        assertEquals("", tool.description());
        assertTrue(tool.parameterNames().isEmpty());
    }

    @Test
    void mapperHandlesMissingToolListAndProperties() {
        Mcp noTools = new Mcp("Weather", "d", "m1", "https://w.example/mcp", List.of()) {
            @Override
            public List<Tool> getTools() {
                return null;
            }
        };
        assertTrue(McpDataMapper.from(noTools).tools().isEmpty());

        McpData.ToolData tool =
                McpDataMapper.from(new Tool("ping", "", "{\"type\":\"object\"}"));
        assertTrue(tool.parameterNames().isEmpty());
    }
}
