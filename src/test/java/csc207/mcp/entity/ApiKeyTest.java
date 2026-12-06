package csc207.mcp.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import org.junit.jupiter.api.Test;

/** Dependency-free business-rule checks for the {@link ApiKey} entity. */
class ApiKeyTest {
    private static final Instant CREATED = Instant.parse("2026-11-17T00:00:00Z");

    @Test
    void newKeyKeepsFieldsAndIsActive() {
        ApiKey key = fresh();
        assertEquals("k1", key.getKeyId(), "record identifier");
        assertEquals("u1", key.getOwnerUserId(), "owner identifier");
        assertEquals("encoded-hash", key.getKeyHash(), "verification hash");
        assertEquals("mcpr_ab12", key.getDisplayPrefix(), "display prefix");
        assertEquals(CREATED, key.getCreatedAt(), "creation time");
        assertTrue(key.isActive(), "new key active");
        assertNull(key.getLastUsedAt(), "new key unused");
        assertNull(key.getRevokedAt(), "new key not revoked");
        assertTrue(key.belongsTo("u1"), "owner recognized");
        assertTrue(!key.belongsTo("u2") && !key.belongsTo(null), "other or absent owner rejected");
    }

    @Test
    void usageAndRevocationFollowTheRules() {
        ApiKey key = fresh();
        key.markUsed(CREATED.plusSeconds(10));
        key.markUsed(CREATED.plusSeconds(5));
        assertEquals(CREATED.plusSeconds(10), key.getLastUsedAt(),
                "latest use never moves backwards");
        key.markUsed(CREATED.plusSeconds(10));
        assertEquals(CREATED.plusSeconds(10), key.getLastUsedAt(), "the same time is a no-op");
        key.markUsed(CREATED.plusSeconds(15));
        assertEquals(CREATED.plusSeconds(15), key.getLastUsedAt(), "a later use moves it forward");
        assertThrows(IllegalArgumentException.class, () -> key.revoke(CREATED.plusSeconds(9)));
        assertTrue(key.isActive(), "failed revocation leaves active state");
        key.revoke(CREATED.plusSeconds(20));
        assertFalse(key.isActive(), "revoked key inactive");
        key.revoke(CREATED.plusSeconds(30));
        assertEquals(CREATED.plusSeconds(20), key.getRevokedAt(),
                "repeat revocation retains first time");
        assertThrows(IllegalStateException.class, () -> key.markUsed(CREATED.plusSeconds(40)));
        assertEquals(CREATED.plusSeconds(15), key.getLastUsedAt(),
                "rejected use leaves history unchanged");
    }

    @Test
    void restoredKeysKeepTheirHistory() {
        ApiKey restored = new ApiKey("k1", "u1", "encoded-hash", "mcpr_ab12", CREATED,
                CREATED.plusSeconds(10), CREATED.plusSeconds(20));
        assertFalse(restored.isActive(), "restored revocation retained");
        assertEquals(CREATED.plusSeconds(10), restored.getLastUsedAt(), "restored usage retained");
        ApiKey restoredActive = new ApiKey("k2", "u1", "hash", "mcpr_cd34", CREATED,
                CREATED, null);
        assertTrue(restoredActive.isActive(), "restored active key");
        restoredActive.revoke(CREATED);
        assertFalse(restoredActive.isActive(), "equal timestamps allowed");
    }

    @Test
    void rejectsInvalidConstruction() {
        for (int field = 0; field < 4; field++) {
            for (String invalid : new String[] {null, "", " \t\n"}) {
                String[] values = {"k1", "u1", "hash", "mcpr_ab12"};
                values[field] = invalid;
                assertThrows(IllegalArgumentException.class,
                        () -> new ApiKey(values[0], values[1], values[2], values[3], CREATED));
            }
        }
        assertThrows(IllegalArgumentException.class,
                () -> new ApiKey("k1", "u1", "hash", "prefix", null));
        assertThrows(IllegalArgumentException.class, () -> new ApiKey("k1", "u1", "hash", "prefix",
                CREATED, CREATED.minusSeconds(1), null));
        assertThrows(IllegalArgumentException.class, () -> new ApiKey("k1", "u1", "hash", "prefix",
                CREATED, null, CREATED.minusSeconds(1)));
        assertThrows(IllegalArgumentException.class, () -> new ApiKey("k1", "u1", "hash", "prefix",
                CREATED, CREATED.plusSeconds(2), CREATED.plusSeconds(1)));
    }

    @Test
    void rejectsInvalidActionsWithoutChangingState() {
        ApiKey key = fresh();
        assertThrows(IllegalArgumentException.class, () -> key.markUsed(CREATED.minusSeconds(1)));
        assertThrows(IllegalArgumentException.class, () -> key.markUsed(null));
        assertThrows(IllegalArgumentException.class, () -> key.revoke(CREATED.minusSeconds(1)));
        assertThrows(IllegalArgumentException.class, () -> key.revoke(null));
        assertTrue(key.isActive() && key.getLastUsedAt() == null,
                "invalid actions leave state unchanged");
    }

    private static ApiKey fresh() {
        return new ApiKey("k1", "u1", "encoded-hash", "mcpr_ab12", CREATED);
    }
}
