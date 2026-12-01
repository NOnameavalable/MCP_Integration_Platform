package csc207.mcp.frameworks_and_drivers.data_access_object;

import csc207.mcp.entity.McpServer;
import csc207.mcp.entity.Tool;
import csc207.mcp.use_case.add_to_toolkit.AddToToolkitDataAccessInterface;
import csc207.mcp.use_case.list_mcpkit.ListMcpkitDataAccessInterface;
import csc207.mcp.use_case.remove_from_mcpkit.RemoveFromMcpkitDataAccessInterface;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import org.json.JSONArray;

/** SQLite DAO for user mcpkits and MCP server catalog lookups. */
public class SqliteMcpkitDataAccessObject
        implements ListMcpkitDataAccessInterface, RemoveFromMcpkitDataAccessInterface,
        AddToToolkitDataAccessInterface {
    private final SqliteDatabaseManager dbManager;

    public SqliteMcpkitDataAccessObject(SqliteDatabaseManager dbManager) {
        this.dbManager = dbManager;
    }

    @Override
    public boolean userExists(String userId) {
        String sql = "SELECT 1 FROM users WHERE user_id = ?";

        try (Connection conn = dbManager.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to check if user exists", e);
        }
    }

    @Override
    public McpServer getMcpById(String mcpId) {
        String sql = "SELECT mcp_id, name, description FROM mcp_servers WHERE mcp_id = ?";

        try (Connection conn = dbManager.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, mcpId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    McpServer server = new McpServer(
                            rs.getString("name"),
                            rs.getString("description"),
                            rs.getString("mcp_id"));
                    loadToolsForServer(conn, server);
                    return server;
                }
                return null;
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Failed to get MCP by ID", e);
        }
    }

    @Override
    public boolean exists(String userId, String serverId) {
        String sql = "SELECT 1 WHERE EXISTS (SELECT 1 FROM users WHERE user_id = ?) "
                + "AND EXISTS (SELECT 1 FROM mcp_servers WHERE mcp_id = ?)";
        try (Connection conn = dbManager.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, userId);
            ps.setString(2, serverId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Failed to check whether the user and MCP server exist", e);
        }
    }

    @Override
    public void save(String userId, String serverId) {
        String sql = "INSERT INTO user_mcpkit (user_id, mcp_id) VALUES (?, ?) "
                + "ON CONFLICT(user_id, mcp_id) DO NOTHING";
        try (Connection conn = dbManager.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, userId);
            ps.setString(2, serverId);
            if (ps.executeUpdate() == 0) {
                throw new IllegalArgumentException("This MCP server is already in your toolkit.");
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Failed to save the toolkit association", e);
        }
    }

    private void loadToolsForServer(Connection conn, McpServer server) throws SQLException {
        String sql = "SELECT name, description, parameters_json FROM tools WHERE mcp_id = ?";

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, server.getMcpId());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    JSONArray paramsJson = new JSONArray(rs.getString("parameters_json"));
                    List<String> parameters = new ArrayList<>();
                    for (int i = 0; i < paramsJson.length(); i++) {
                        parameters.add(paramsJson.getString(i));
                    }
                    server.addTool(new Tool(
                            rs.getString("name"),
                            rs.getString("description"),
                            parameters));
                }
            }
        }
    }

    @Override
    public List<McpServer> getMcpkitByUserId(String userId) {
        try (Connection conn = dbManager.getConnection()) {
            return getMcpkitByUserId(conn, userId);
        } catch (SQLException e) {
            throw new IllegalStateException("Failed to get MCPkits by user ID", e);
        }
    }

    private List<McpServer> getMcpkitByUserId(Connection conn, String userId) throws SQLException {
        String sql = "SELECT m.mcp_id, m.name, m.description "
                + "FROM user_mcpkit um "
                + "JOIN mcp_servers m ON um.mcp_id = m.mcp_id "
                + "WHERE um.user_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                List<McpServer> servers = new ArrayList<>();
                while (rs.next()) {
                    McpServer server = new McpServer(
                            rs.getString("name"),
                            rs.getString("description"),
                            rs.getString("mcp_id"));
                    loadToolsForServer(conn, server);
                    servers.add(server);
                }
                return servers;
            }
        }
    }

    @Override
    public void removeFromUserMcpkit(String userId, String mcpId) {
        String sql = "DELETE FROM user_mcpkit WHERE user_id = ? AND mcp_id = ?";
        try (Connection conn = dbManager.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, userId);
            ps.setString(2, mcpId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("Failed to remove MCP from user's MCPkit", e);
        }
    }
}
