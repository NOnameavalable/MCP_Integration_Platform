package csc207.mcp.use_case.list_mcpkit;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ListMcpkitGapTest {
    @Test
    void nullListBecomesEmpty() {
        assertTrue(new ListMcpkitOutputData(null, true, "x").getMcpkitList().isEmpty());
    }
}
