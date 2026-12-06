package csc207.mcp.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class McpServerTest {
    @Test
    void constructorWithoutIdGeneratesOne() {
        McpServer first = new McpServer("weather", "forecasts", "https://w.example/mcp");
        McpServer second = new McpServer("weather", "forecasts", "https://w.example/mcp");
        assertNotNull(first.getMcpId());
        assertFalse(first.getMcpId().isBlank());
        assertNotEquals(first.getMcpId(), second.getMcpId());
        assertEquals("weather", first.getMcpName());
        assertEquals("forecasts", first.getDescription());
        assertEquals("https://w.example/mcp", first.getUrl());
        assertTrue(first.getTools().isEmpty());
    }

    @Test
    void addToolSkipsToolsWithTheSameName() {
        McpServer server = new McpServer("s", "d", "m1", "https://s.example/mcp");
        server.addTool(new Tool("search", "first", null));
        server.addTool(new Tool("search", "duplicate name", null));
        server.addTool(new Tool("fetch", "", null));
        assertEquals(List.of("search", "fetch"),
                server.getTools().stream().map(Tool::getName).toList());
        assertEquals("first", server.getTools().get(0).getDescription());
    }

    @Test
    void equalityIsByMcpId() {
        McpServer server = new McpServer("a", "d", "m1", "https://a.example/mcp");
        McpServer sameId = new McpServer("b", "other", "m1", "https://b.example/mcp");
        McpServer otherId = new McpServer("a", "d", "m2", "https://a.example/mcp");
        assertEquals(server, server);
        assertEquals(server, sameId);
        assertEquals(server.hashCode(), sameId.hashCode());
        assertNotEquals(server, otherId);
        assertNotEquals(server, "m1");
        assertNotEquals(server, null);
    }
}
