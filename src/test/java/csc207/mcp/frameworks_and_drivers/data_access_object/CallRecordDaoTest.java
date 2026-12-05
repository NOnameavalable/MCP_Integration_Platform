package csc207.mcp.frameworks_and_drivers.data_access_object;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import csc207.mcp.entity.CallRecord;
import csc207.mcp.entity.User;
import csc207.mcp.use_case.list_call_history.HourlyUsage;
import java.nio.file.Path;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Checks SQLite storage, ordering, per-user scoping, and pruning of call records. */
class CallRecordDaoTest {
    private static final Instant START = Instant.parse("2026-12-04T10:00:00Z");
    private static final int MAX = SqliteCallRecordDataAccessObject.MAX_RECORDS_PER_USER;

    @TempDir
    Path dir;

    private SqliteCallRecordDataAccessObject dao;

    @BeforeEach
    void setUp() {
        SqliteDatabaseManager db = new SqliteDatabaseManager(dir.resolve("t.db").toString());
        db.initializeTables();
        db.initializeTables(); // table creation is idempotent
        SqliteUserDataAccessObject users = new SqliteUserDataAccessObject(db);
        users.save(new User("u1", "alice", "alice@example.com", "hash"));
        users.save(new User("u2", "bob", "bob@example.com", "hash"));
        dao = new SqliteCallRecordDataAccessObject(db);
    }

    private void saveThreeRecords() {
        dao.saveCallRecord(record("u1", "first", START, CallRecord.Outcome.SUCCESS));
        dao.saveCallRecord(record("u1", "second", START.plusSeconds(1),
                CallRecord.Outcome.TIMEOUT));
        dao.saveCallRecord(record("u2", "other", START, CallRecord.Outcome.SUCCESS));
    }

    private void saveBeyondTheCap() {
        for (int i = 0; i < MAX + 5; i++) {
            dao.saveCallRecord(record("u1", "bulk-" + i, START.plusSeconds(10 + i),
                    CallRecord.Outcome.SUCCESS));
        }
    }

    @Test
    void startsEmpty() {
        assertTrue(dao.getRecentCallRecords("u1", 10).isEmpty(), "no records at first");
    }

    @Test
    void recordsRoundTripNewestFirstPerUser() {
        saveThreeRecords();
        List<CallRecord> u1 = dao.getRecentCallRecords("u1", 10);
        assertEquals(2, u1.size(), "only the user's own records are returned");
        assertEquals("second", u1.get(0).getToolName(), "newest record comes first");
        CallRecord loaded = u1.get(1);
        assertTrue("first".equals(loaded.getToolName())
                        && "mcp_abcd".equals(loaded.getKeyPrefix())
                        && "m-1".equals(loaded.getMcpId())
                        && "Server One".equals(loaded.getMcpName())
                        && START.equals(loaded.getStartedAt())
                        && loaded.getDurationMillis() == 42
                        && loaded.getOutcome() == CallRecord.Outcome.SUCCESS,
                "all fields round-trip");
        assertEquals(CallRecord.Outcome.TIMEOUT, u1.get(0).getOutcome(), "outcome round-trips");
        assertEquals(1, dao.getRecentCallRecords("u1", 1).size(), "limit is applied");
    }

    @Test
    void recordsBeyondThePerUserCapArePruned() {
        saveThreeRecords();
        saveBeyondTheCap();
        List<CallRecord> all = dao.getRecentCallRecords("u1", MAX * 2);
        assertEquals(MAX, all.size(), "older records beyond the per-user cap are pruned");
        assertEquals("bulk-" + (MAX + 4), all.get(0).getToolName(),
                "pruning keeps the newest records");
        assertEquals(1, dao.getRecentCallRecords("u2", 10).size(),
                "pruning one user does not touch another");
    }

    @Test
    void hourlyUsageCountsEveryCall() {
        saveThreeRecords();
        saveBeyondTheCap();
        List<HourlyUsage> u2Usage = dao.getHourlyUsage("u2", START);
        assertTrue(u2Usage.size() == 1 && u2Usage.get(0).callCount() == 1
                        && u2Usage.get(0).successCount() == 1
                        && u2Usage.get(0).totalDurationMillis() == 42
                        && START.equals(u2Usage.get(0).hourStart()),
                "a call is added to its hour's totals");
        List<HourlyUsage> u1Usage = dao.getHourlyUsage("u1", START);
        int u1Calls = u1Usage.stream().mapToInt(HourlyUsage::callCount).sum();
        int u1Successes = u1Usage.stream().mapToInt(HourlyUsage::successCount).sum();
        assertTrue(u1Calls == MAX + 7 && u1Successes == MAX + 6,
                "usage keeps counting past the per-user record cap");
        assertTrue(dao.getHourlyUsage("u1", START.plusSeconds(3600 * 2)).isEmpty(),
                "usage before the requested start is left out");
    }

    @Test
    void usageOlderThanTheRetentionPeriodIsPruned() {
        saveThreeRecords();
        Instant later = START.plus(SqliteCallRecordDataAccessObject.USAGE_RETENTION)
                .plusSeconds(3600 * 2);
        dao.saveCallRecord(record("u1", "much-later", later, CallRecord.Outcome.SUCCESS));
        List<HourlyUsage> afterPrune = dao.getHourlyUsage("u1", Instant.EPOCH);
        assertTrue(afterPrune.size() == 1
                        && afterPrune.get(0).hourStart().equals(later.truncatedTo(ChronoUnit.HOURS)),
                "usage older than the retention period is pruned");
    }

    private static CallRecord record(String user, String tool, Instant at,
            CallRecord.Outcome outcome) {
        return new CallRecord(user, "mcp_abcd", "m-1", "Server One", tool, at, 42, outcome);
    }
}
