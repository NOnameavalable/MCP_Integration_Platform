package csc207.mcp.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class ToolTest {
    @Test
    void keepsGivenValues() {
        String schema = "{\"type\":\"object\",\"properties\":{\"q\":{\"type\":\"string\"}}}";
        Tool tool = new Tool("search", "Search the web", schema);
        assertEquals("search", tool.getName());
        assertEquals("Search the web", tool.getDescription());
        assertEquals(schema, tool.getInputSchema());
    }

    @Test
    void fillsDefaultsForMissingDescriptionAndSchema() {
        Tool nulls = new Tool("search", null, null);
        assertEquals("", nulls.getDescription());
        assertEquals(Tool.DEFAULT_INPUT_SCHEMA, nulls.getInputSchema());
        assertEquals(Tool.DEFAULT_INPUT_SCHEMA, new Tool("search", "d", "  ").getInputSchema());
    }

    @Test
    void rejectsMissingName() {
        assertThrows(NullPointerException.class, () -> new Tool(null, "d", null));
    }

    @Test
    void equalityIsByName() {
        Tool tool = new Tool("search", "a", null);
        Tool sameName = new Tool("search", "b", "{\"type\":\"object\"}");
        assertEquals(tool, tool);
        assertEquals(tool, sameName);
        assertEquals(tool.hashCode(), sameName.hashCode());
        assertNotEquals(tool, new Tool("fetch", "a", null));
        assertNotEquals(tool, "search");
        assertNotEquals(tool, null);
    }
}
