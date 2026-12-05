package csc207.mcp.frameworks_and_drivers.data_access_object;

import csc207.mcp.entity.CallRecord;
import csc207.mcp.entity.User;
import csc207.mcp.use_case.list_call_history.HourlyUsage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;

/** Checks SQLite storage, ordering, per-user scoping, and pruning of call records. */
public final class CallRecordDaoTest {
    private static int checks;

    private CallRecordDaoTest() {}

    public static void main(String[] args) throws Exception {
        Path dir = Files.createTempDirectory("call-record-dao-test");
        try {
            SqliteDatabaseManager db = new SqliteDatabaseManager(dir.resolve("t.db").toString());
            db.initializeTables();
            db.initializeTables();
            check(true, "table creation is idempotent");
            SqliteUserDataAccessObject users = new SqliteUserDataAccessObject(db);
            users.save(new User("u1", "alice", "alice@example.com", "hash"));
            users.save(new User("u2", "bob", "bob@example.com", "hash"));
            SqliteCallRecordDataAccessObject dao = new SqliteCallRecordDataAccessObject(db);

            check(dao.getRecentCallRecords("u1", 10).isEmpty(), "no records at first");

            Instant start = Instant.parse("2026-12-04T10:00:00Z");
            dao.saveCallRecord(record("u1", "first", start, CallRecord.Outcome.SUCCESS));
            dao.saveCallRecord(record("u1", "second", start.plusSeconds(1),
                    CallRecord.Outcome.TIMEOUT));
            dao.saveCallRecord(record("u2", "other", start, CallRecord.Outcome.SUCCESS));

            List<CallRecord> u1 = dao.getRecentCallRecords("u1", 10);
            check(u1.size() == 2, "only the user's own records are returned");
            check("second".equals(u1.get(0).getToolName()), "newest record comes first");
            CallRecord loaded = u1.get(1);
            check("first".equals(loaded.getToolName())
                            && "mcp_abcd".equals(loaded.getKeyPrefix())
                            && "m-1".equals(loaded.getMcpId())
                            && "Server One".equals(loaded.getMcpName())
                            && start.equals(loaded.getStartedAt())
                            && loaded.getDurationMillis() == 42
                            && loaded.getOutcome() == CallRecord.Outcome.SUCCESS,
                    "all fields round-trip");
            check(u1.get(0).getOutcome() == CallRecord.Outcome.TIMEOUT, "outcome round-trips");
            check(dao.getRecentCallRecords("u1", 1).size() == 1, "limit is applied");

            int max = SqliteCallRecordDataAccessObject.MAX_RECORDS_PER_USER;
            for (int i = 0; i < max + 5; i++) {
                dao.saveCallRecord(record("u1", "bulk-" + i, start.plusSeconds(10 + i),
                        CallRecord.Outcome.SUCCESS));
            }
            List<CallRecord> all = dao.getRecentCallRecords("u1", max * 2);
            check(all.size() == max, "older records beyond the per-user cap are pruned");
            check(("bulk-" + (max + 4)).equals(all.get(0).getToolName()),
                    "pruning keeps the newest records");
            check(dao.getRecentCallRecords("u2", 10).size() == 1,
                    "pruning one user does not touch another");

            // Hourly usage: every save above was counted, by UTC hour and outcome.
            List<HourlyUsage> u2Usage = dao.getHourlyUsage("u2", start);
            check(u2Usage.size() == 1 && u2Usage.get(0).callCount() == 1
                            && u2Usage.get(0).successCount() == 1
                            && u2Usage.get(0).totalDurationMillis() == 42
                            && start.equals(u2Usage.get(0).hourStart()),
                    "a call is added to its hour's totals");
            List<HourlyUsage> u1Usage = dao.getHourlyUsage("u1", start);
            int u1Calls = u1Usage.stream().mapToInt(HourlyUsage::callCount).sum();
            int u1Successes = u1Usage.stream().mapToInt(HourlyUsage::successCount).sum();
            check(u1Calls == max + 7 && u1Successes == max + 6,
                    "usage keeps counting past the per-user record cap");
            check(dao.getHourlyUsage("u1", start.plusSeconds(3600 * 2)).isEmpty(),
                    "usage before the requested start is left out");

            Instant later = start.plus(SqliteCallRecordDataAccessObject.USAGE_RETENTION)
                    .plusSeconds(3600 * 2);
            dao.saveCallRecord(record("u1", "much-later", later, CallRecord.Outcome.SUCCESS));
            List<HourlyUsage> afterPrune = dao.getHourlyUsage("u1", Instant.EPOCH);
            check(afterPrune.size() == 1 && afterPrune.get(0).hourStart().equals(
                            later.truncatedTo(java.time.temporal.ChronoUnit.HOURS)),
                    "usage older than the retention period is pruned");

            System.out.println("CallRecordDaoTest checks passed: " + checks);
        } finally {
            try (var files = Files.walk(dir)) {
                for (Path file : files.sorted(Comparator.reverseOrder()).toList()) {
                    Files.deleteIfExists(file);
                }
            }
        }
    }

    private static CallRecord record(String user, String tool, Instant at,
            CallRecord.Outcome outcome) {
        return new CallRecord(user, "mcp_abcd", "m-1", "Server One", tool, at, 42, outcome);
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
        checks++;
    }
}
