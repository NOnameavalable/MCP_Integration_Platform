package csc207.mcp.frameworks_and_drivers.data_access_object;

import csc207.mcp.entity.McpServer;
import csc207.mcp.entity.Tool;
import csc207.mcp.use_case.add_to_mcpkit.AddToMcpkitDataAccessInterface;
import csc207.mcp.use_case.list_mcpkit.ListMcpkitDataAccessInterface;
import csc207.mcp.use_case.remove_from_mcpkit.RemoveFromMcpkitDataAccessInterface;
import csc207.mcp.use_case.remove_from_mcpkit.RemoveResult;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import org.json.JSONArray;
import org.json.JSONObject;

/** Client-side HTTP DAO for user mcpkits and MCP server lookups. */
public final class HttpMcpkitDataAccessObject
        implements ListMcpkitDataAccessInterface, RemoveFromMcpkitDataAccessInterface,
        AddToMcpkitDataAccessInterface {
    private final HttpDbClient client;

    public HttpMcpkitDataAccessObject(HttpDbClient client) {
        this.client = Objects.requireNonNull(client, "client must not be null");
    }

    @Override
    public boolean exists(String userId, String serverId) {
        JSONObject req = new JSONObject().put("userId", userId).put("serverId", serverId);
        return client.post("/db/mcpkit/exists", req).getBoolean("exists");
    }

    @Override
    public List<McpServer> save(String userId, String serverId) {
        JSONObject req = new JSONObject().put("userId", userId).put("serverId", serverId);
        return serversFromJson(client.post("/db/mcpkit/save", req).getJSONArray("servers"));
    }

    @Override
    public List<McpServer> getMcpkitByUserId(String userId) {
        JSONObject req = new JSONObject().put("userId", userId);
        return serversFromJson(client.post("/db/mcpkit/get-by-user-id", req).getJSONArray("servers"));
    }

    @Override
    public RemoveResult removeFromUserMcpkit(String userId, String mcpId) {
        JSONObject req = new JSONObject()
                .put("userId", userId)
                .put("mcpId", mcpId);
        JSONObject res = client.post("/db/mcpkit/remove", req);
        return new RemoveResult(res.getBoolean("removed"), serversFromJson(res.getJSONArray("servers")));
    }

    private static List<McpServer> serversFromJson(JSONArray array) {
        List<McpServer> servers = new ArrayList<>(array.length());
        for (int i = 0; i < array.length(); i++) {
            servers.add(fromJson(array.getJSONObject(i)));
        }
        return servers;
    }

    private static McpServer fromJson(JSONObject obj) {
        McpServer server = new McpServer(
                obj.getString("name"),
                obj.getString("description"),
                obj.getString("mcpId"),
                obj.optString("url", ""));
        JSONArray toolsArray = obj.getJSONArray("tools");
        for (int i = 0; i < toolsArray.length(); i++) {
            JSONObject toolObj = toolsArray.getJSONObject(i);
            String inputSchema = readInputSchema(toolObj);
            server.addTool(new Tool(
                    toolObj.getString("name"),
                    toolObj.getString("description"),
                    inputSchema));
        }
        return server;
    }

    private static String readInputSchema(JSONObject toolObj) {
        return toolObj.getJSONObject("inputSchema").toString();
    }
}
