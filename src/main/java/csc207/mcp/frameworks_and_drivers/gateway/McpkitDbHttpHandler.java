package csc207.mcp.frameworks_and_drivers.gateway;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import csc207.mcp.entity.McpServer;
import csc207.mcp.entity.Tool;
import csc207.mcp.frameworks_and_drivers.data_access_object.SqliteMcpkitDataAccessObject;
import csc207.mcp.use_case.remove_from_mcpkit.RemoveResult;
import java.io.IOException;
import java.util.List;
import java.util.Objects;
import org.json.JSONArray;
import org.json.JSONObject;

public final class McpkitDbHttpHandler implements HttpHandler {
    private final SqliteMcpkitDataAccessObject mcpkitDao;
    private final String internalSecret;

    public McpkitDbHttpHandler(SqliteMcpkitDataAccessObject mcpkitDao, String internalSecret) {
        this.mcpkitDao = Objects.requireNonNull(mcpkitDao, "mcpkitDao must not be null");
        this.internalSecret = DbHttpSupport.requireSecret(internalSecret);
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        DbHttpSupport.dispatch(exchange, internalSecret, (path, req) -> {
            switch (path) {
                case "/db/mcpkit/exists" -> {
                    boolean exists = mcpkitDao.exists(req.getString("userId"), req.getString("serverId"));
                    DbHttpSupport.sendJson(exchange, 200, new JSONObject().put("exists", exists));
                }
                case "/db/mcpkit/save" -> {
                    List<McpServer> servers =
                            mcpkitDao.save(req.getString("userId"), req.getString("serverId"));
                    DbHttpSupport.sendJson(exchange, 200, new JSONObject().put("servers", toJson(servers)));
                }
                case "/db/mcpkit/get-by-user-id" -> {
                    List<McpServer> servers = mcpkitDao.getMcpkitByUserId(req.getString("userId"));
                    DbHttpSupport.sendJson(exchange, 200, new JSONObject().put("servers", toJson(servers)));
                }
                case "/db/mcpkit/remove" -> {
                    RemoveResult result = mcpkitDao.removeFromUserMcpkit(
                            req.getString("userId"), req.getString("mcpId"));
                    DbHttpSupport.sendJson(exchange, 200, new JSONObject()
                            .put("removed", result.removed())
                            .put("servers", toJson(result.mcpkit())));
                }
                default -> DbHttpSupport.sendError(exchange, 404, "Unknown endpoint: " + path);
            }
        });
    }

    private static JSONArray toJson(List<McpServer> servers) {
        JSONArray array = new JSONArray();
        for (McpServer server : servers) {
            array.put(toJson(server));
        }
        return array;
    }

    private static JSONObject toJson(McpServer server) {
        JSONObject obj = new JSONObject();
        obj.put("mcpId", server.getMcpId());
        obj.put("name", server.getMcpName());
        obj.put("description", server.getDescription());
        obj.put("url", server.getUrl());
        JSONArray toolsArray = new JSONArray();
        for (Tool tool : server.getTools()) {
            JSONObject toolObj = new JSONObject();
            toolObj.put("name", tool.getName());
            toolObj.put("description", tool.getDescription());
            toolObj.put("inputSchema", new JSONObject(tool.getInputSchema()));
            toolsArray.put(toolObj);
        }
        obj.put("tools", toolsArray);
        return obj;
    }
}
