package csc207.mcp.frameworks_and_drivers.data_access_object;

import csc207.mcp.entity.CallRecord;
import csc207.mcp.use_case.list_call_history.HourlyUsage;
import csc207.mcp.use_case.list_call_history.ListCallHistoryDataAccessInterface;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import org.json.JSONArray;
import org.json.JSONObject;

/** Client-side HTTP DAO that reads a user's call history and usage from the gateway. */
public final class HttpCallRecordDataAccessObject implements ListCallHistoryDataAccessInterface {
    private final HttpDbClient client;

    public HttpCallRecordDataAccessObject(HttpDbClient client) {
        this.client = Objects.requireNonNull(client, "client must not be null");
    }

    @Override
    public List<CallRecord> getRecentCallRecords(String userId, int limit) {
        JSONObject req = new JSONObject().put("userId", userId).put("limit", limit);
        JSONArray array = client.post("/db/call-history/recent", req).getJSONArray("records");
        List<CallRecord> records = new ArrayList<>(array.length());
        for (int i = 0; i < array.length(); i++) {
            JSONObject obj = array.getJSONObject(i);
            records.add(new CallRecord(
                    obj.getString("userId"),
                    obj.getString("keyPrefix"),
                    obj.getString("mcpId"),
                    obj.getString("mcpName"),
                    obj.getString("toolName"),
                    Instant.parse(obj.getString("startedAt")),
                    obj.getLong("durationMillis"),
                    CallRecord.Outcome.valueOf(obj.getString("outcome"))));
        }
        return records;
    }

    @Override
    public List<HourlyUsage> getHourlyUsage(String userId, Instant since) {
        JSONObject req = new JSONObject().put("userId", userId).put("since", since.toString());
        JSONArray array = client.post("/db/call-history/usage", req).getJSONArray("usage");
        List<HourlyUsage> usage = new ArrayList<>(array.length());
        for (int i = 0; i < array.length(); i++) {
            JSONObject obj = array.getJSONObject(i);
            usage.add(new HourlyUsage(
                    Instant.parse(obj.getString("hourStart")),
                    obj.getInt("callCount"),
                    obj.getInt("successCount"),
                    obj.getLong("totalDurationMillis")));
        }
        return usage;
    }
}
