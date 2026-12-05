package csc207.mcp.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

/** Dependency-free checks for the {@link User} entity. */
class UserTest {
    @Test
    void keepsAllFields() {
        User restored = new User("u1", "alice", "alice@example.test", "encoded-hash");
        assertEquals("u1", restored.getUserId(), "identity retained");
        assertEquals("alice", restored.getUsername(), "username retained");
        assertEquals("alice@example.test", restored.getEmail(), "email retained");
        assertEquals("encoded-hash", restored.getPasswordHash(), "hash retained");
    }

    @Test
    void rejectsMissingRequiredValues() {
        for (int field = 0; field < 4; field++) {
            for (String invalid : new String[] {null, "", " \t\n"}) {
                String[] values = {"u1", "alice", "alice@example.test", "encoded-hash"};
                values[field] = invalid;
                assertThrows(IllegalArgumentException.class,
                        () -> new User(values[0], values[1], values[2], values[3]),
                        "field " + field + " rejects \"" + invalid + "\"");
            }
        }
    }

    @Test
    void doesNotNormalizeValues() {
        User unchanged = new User("u4", " Alice ", "Alice@example.test", " hash ");
        assertEquals(" Alice ", unchanged.getUsername(), "normalization is not silently applied");
        assertEquals(" hash ", unchanged.getPasswordHash(), "hash is not modified");
    }
}
