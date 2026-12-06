package csc207.mcp.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.Instant;
import org.junit.jupiter.api.Test;

class ApiKeyUsageOrderTest {
    @Test
    void olderUseDoesNotMoveLastUsedBackwards() {
        Instant created = Instant.parse("2026-01-01T00:00:00Z");
        Instant later = created.plusSeconds(600);
        ApiKey key = new ApiKey("k1", "u1", "sha256$hash", "mcp_abcdefgh", created);
        key.markUsed(later);
        key.markUsed(created.plusSeconds(60));
        assertEquals(later, key.getLastUsedAt());
        key.markUsed(later);
        assertEquals(later, key.getLastUsedAt());
        Instant newest = later.plusSeconds(60);
        key.markUsed(newest);
        assertEquals(newest, key.getLastUsedAt());
    }
}
