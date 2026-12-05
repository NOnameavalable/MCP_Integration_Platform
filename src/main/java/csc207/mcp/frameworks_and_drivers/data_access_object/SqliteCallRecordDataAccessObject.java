package csc207.mcp.frameworks_and_drivers.data_access_object;

import csc207.mcp.entity.CallRecord;
import csc207.mcp.use_case.invoke.CallRecordDataAccessInterface;
import csc207.mcp.use_case.list_call_history.HourlyUsage;
import csc207.mcp.use_case.list_call_history.ListCallHistoryDataAccessInterface;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** SQLite DAO for the gateway's per-user tool call history. */
public class SqliteCallRecordDataAccessObject
        implements CallRecordDataAccessInterface, ListCallHistoryDataAccessInterface {
    /** Older calls beyond this many per user are deleted when a new call is saved. */
    public static final int MAX_RECORDS_PER_USER = 500;
    /** Hourly totals older than this are deleted when a new call is saved. */
    public static final Duration USAGE_RETENTION = Duration.ofDays(10);

    private final SqliteDatabaseManager dbManager;

    public SqliteCallRecordDataAccessObject(SqliteDatabaseManager dbManager) {
        this.dbManager = Objects.requireNonNull(dbManager, "dbManager must not be null");
    }

    @Override
    public void saveCallRecord(CallRecord record) {
        String insert = "INSERT INTO call_records (user_id, key_prefix, mcp_id, mcp_name, "
                + "tool_name, started_at, duration_ms, outcome) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        String prune = "DELETE FROM call_records WHERE user_id = ? AND record_id <= "
                + "(SELECT record_id FROM call_records WHERE user_id = ? "
                + "ORDER BY record_id DESC LIMIT 1 OFFSET ?)";
        String upsertUsage = "INSERT INTO call_usage_hourly (user_id, hour_start, call_count, "
                + "success_count, total_duration_ms) VALUES (?, ?, 1, ?, ?) "
                + "ON CONFLICT(user_id, hour_start) DO UPDATE SET "
                + "call_count = call_count + 1, "
                + "success_count = success_count + excluded.success_count, "
                + "total_duration_ms = total_duration_ms + excluded.total_duration_ms";
        String pruneUsage = "DELETE FROM call_usage_hourly WHERE user_id = ? AND hour_start < ?";
        Instant hour = record.getStartedAt().truncatedTo(ChronoUnit.HOURS);
        try (Connection conn = dbManager.getConnection()) {
            conn.setAutoCommit(false);
            try (PreparedStatement ps = conn.prepareStatement(insert);
                    PreparedStatement trim = conn.prepareStatement(prune);
                    PreparedStatement usage = conn.prepareStatement(upsertUsage);
                    PreparedStatement trimUsage = conn.prepareStatement(pruneUsage)) {
                ps.setString(1, record.getUserId());
                ps.setString(2, record.getKeyPrefix());
                ps.setString(3, record.getMcpId());
                ps.setString(4, record.getMcpName());
                ps.setString(5, record.getToolName());
                ps.setString(6, record.getStartedAt().toString());
                ps.setLong(7, record.getDurationMillis());
                ps.setString(8, record.getOutcome().name());
                ps.executeUpdate();

                trim.setString(1, record.getUserId());
                trim.setString(2, record.getUserId());
                trim.setInt(3, MAX_RECORDS_PER_USER);
                trim.executeUpdate();

                usage.setString(1, record.getUserId());
                usage.setString(2, hour.toString());
                usage.setInt(3, record.getOutcome().isSuccess() ? 1 : 0);
                usage.setLong(4, record.getDurationMillis());
                usage.executeUpdate();

                trimUsage.setString(1, record.getUserId());
                trimUsage.setString(2, hour.minus(USAGE_RETENTION).toString());
                trimUsage.executeUpdate();
                conn.commit();
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Failed to save call record", e);
        }
    }

    @Override
    public List<CallRecord> getRecentCallRecords(String userId, int limit) {
        String sql = "SELECT user_id, key_prefix, mcp_id, mcp_name, tool_name, started_at, "
                + "duration_ms, outcome FROM call_records WHERE user_id = ? "
                + "ORDER BY record_id DESC LIMIT ?";
        try (Connection conn = dbManager.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, userId);
            ps.setInt(2, Math.max(limit, 0));
            try (ResultSet rs = ps.executeQuery()) {
                List<CallRecord> records = new ArrayList<>();
                while (rs.next()) {
                    records.add(new CallRecord(
                            rs.getString("user_id"),
                            rs.getString("key_prefix"),
                            rs.getString("mcp_id"),
                            rs.getString("mcp_name"),
                            rs.getString("tool_name"),
                            Instant.parse(rs.getString("started_at")),
                            rs.getLong("duration_ms"),
                            CallRecord.Outcome.valueOf(rs.getString("outcome"))));
                }
                return records;
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Failed to load call records", e);
        }
    }

    @Override
    public List<HourlyUsage> getHourlyUsage(String userId, Instant since) {
        String sql = "SELECT hour_start, call_count, success_count, total_duration_ms "
                + "FROM call_usage_hourly WHERE user_id = ? AND hour_start >= ? "
                + "ORDER BY hour_start";
        try (Connection conn = dbManager.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, userId);
            ps.setString(2, since.truncatedTo(ChronoUnit.HOURS).toString());
            try (ResultSet rs = ps.executeQuery()) {
                List<HourlyUsage> usage = new ArrayList<>();
                while (rs.next()) {
                    usage.add(new HourlyUsage(
                            Instant.parse(rs.getString("hour_start")),
                            rs.getInt("call_count"),
                            rs.getInt("success_count"),
                            rs.getLong("total_duration_ms")));
                }
                return usage;
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Failed to load call usage", e);
        }
    }
}
