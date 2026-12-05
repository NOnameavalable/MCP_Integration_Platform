package csc207.mcp.frameworks_and_drivers.gateway;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import csc207.mcp.entity.CallRecord;
import csc207.mcp.frameworks_and_drivers.data_access_object.SqliteCallRecordDataAccessObject;
import csc207.mcp.use_case.list_call_history.HourlyUsage;
import java.io.IOException;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import org.json.JSONArray;
import org.json.JSONObject;

/** Internal endpoints that let the desktop client read a user's gateway calls and usage. */
public final class CallHistoryDbHttpHandler implements HttpHandler {
    private final SqliteCallRecordDataAccessObject callRecordDao;
    private final String internalSecret;

    public CallHistoryDbHttpHandler(SqliteCallRecordDataAccessObject callRecordDao,
            String internalSecret) {
        this.callRecordDao = Objects.requireNonNull(callRecordDao, "callRecordDao must not be null");
        this.internalSecret = DbHttpSupport.requireSecret(internalSecret);
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        DbHttpSupport.dispatch(exchange, internalSecret, (path, req) -> {
            if ("/db/call-history/usage".equals(path)) {
                JSONArray usage = new JSONArray();
                for (HourlyUsage hour : callRecordDao.getHourlyUsage(req.getString("userId"),
                        Instant.parse(req.getString("since")))) {
                    usage.put(new JSONObject()
                            .put("hourStart", hour.hourStart().toString())
                            .put("callCount", hour.callCount())
                            .put("successCount", hour.successCount())
                            .put("totalDurationMillis", hour.totalDurationMillis()));
                }
                DbHttpSupport.sendJson(exchange, 200, new JSONObject().put("usage", usage));
                return;
            }
            if (!"/db/call-history/recent".equals(path)) {
                DbHttpSupport.sendError(exchange, 404, "Unknown endpoint: " + path);
                return;
            }
            int limit = Math.min(req.getInt("limit"),
                    SqliteCallRecordDataAccessObject.MAX_RECORDS_PER_USER);
            List<CallRecord> records =
                    callRecordDao.getRecentCallRecords(req.getString("userId"), limit);
            JSONArray array = new JSONArray();
            for (CallRecord record : records) {
                array.put(new JSONObject()
                        .put("userId", record.getUserId())
                        .put("keyPrefix", record.getKeyPrefix())
                        .put("mcpId", record.getMcpId())
                        .put("mcpName", record.getMcpName())
                        .put("toolName", record.getToolName())
                        .put("startedAt", record.getStartedAt().toString())
                        .put("durationMillis", record.getDurationMillis())
                        .put("outcome", record.getOutcome().name()));
            }
            DbHttpSupport.sendJson(exchange, 200, new JSONObject().put("records", array));
        });
    }
}
