package csc207.mcp.use_case.invoke;

import csc207.mcp.entity.ApiKey;
import csc207.mcp.entity.McpServer;
import csc207.mcp.entity.Tool;
import csc207.mcp.use_case.mcp_data.McpData;
import csc207.mcp.use_case.mcp_data.McpDataMapper;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;

/** Validates API keys, resolves tools in a user's mcpkit, and delegates execution. */
public class InvokeInteractor implements InvokeInputBoundary {
    private static final System.Logger LOGGER =
            System.getLogger(InvokeInteractor.class.getName());

    private final InvokeDataAccessInterface dataAccess;
    private final McpToolExecutor toolExecutor;

    /** Creates an interactor with the given data access and downstream tool executor. */
    public InvokeInteractor(InvokeDataAccessInterface dataAccess, McpToolExecutor toolExecutor) {
        this.dataAccess = dataAccess;
        this.toolExecutor = toolExecutor;
    }

    @Override
    public void authenticate(String apiKey, InvokeOutputBoundary presenter) {
        if (resolveActiveApiKey(apiKey, presenter) != null) {
            presenter.prepareAuthorized();
        }
    }

    @Override
    public void listTools(String apiKey, InvokeOutputBoundary presenter) {
        ApiKey activeKey = resolveActiveApiKey(apiKey, presenter);
        if (activeKey == null) {
            return;
        }

        List<McpServer> mcpServers = dataAccess.getMcpkitByUserId(activeKey.getOwnerUserId());
        List<McpData.ToolData> tools = new ArrayList<>();
        if (mcpServers != null) {
            for (McpServer mcpServer : mcpServers) {
                for (Tool tool : mcpServer.getTools()) {
                    tools.add(McpDataMapper.from(tool));
                }
            }
        }
        presenter.prepareToolList(List.copyOf(tools));
    }

    @Override
    public void callTool(InvokeInputData inputData, InvokeOutputBoundary presenter) {
        ApiKey activeKey = resolveActiveApiKey(inputData.getKey(), presenter);
        if (activeKey == null) {
            return;
        }

        String toolName = inputData.getToolName();
        McpServer server = findServerForTool(activeKey.getOwnerUserId(), toolName);
        if (server == null) {
            presenter.prepareToolNotFound(toolName);
            return;
        }

        try {
            ToolCallResult result =
                    toolExecutor.execute(server, toolName, inputData.getArguments());
            presenter.prepareToolCallResult(result);
        } catch (ToolExecutionException e) {
            LOGGER.log(
                    System.Logger.Level.WARNING,
                    "Tool execution failed (statusCode="
                            + e.getStatusCode()
                            + ", tool="
                            + toolName
                            + ")",
                    e);
            if ("504".equals(e.getStatusCode())) {
                presenter.prepareDownstreamTimeout();
            } else {
                presenter.prepareDownstreamUnavailable();
            }
        } catch (Exception e) {
            LOGGER.log(
                    System.Logger.Level.ERROR,
                    "Unexpected error during tool execution for tool=" + toolName,
                    e);
            presenter.prepareInternalError();
        }
    }

    private ApiKey resolveActiveApiKey(String key, InvokeOutputBoundary presenter) {
        if (key == null || key.isBlank()) {
            presenter.prepareUnauthorized("Invalid API Key");
            return null;
        }
        ApiKey apiKey = dataAccess.findApiKeyByHash(hashApiKey(key));
        if (apiKey == null || !apiKey.isActive()) {
            presenter.prepareUnauthorized("Invalid API Key");
            return null;
        }
        return apiKey;
    }

    private String hashApiKey(String key) {
        try {
            byte[] digest =
                    MessageDigest.getInstance("SHA-256")
                            .digest(key.getBytes(StandardCharsets.UTF_8));
            return "sha256$" + Base64.getUrlEncoder().withoutPadding().encodeToString(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 not available", e);
        }
    }

    /**
     * Finds the {@link McpServer} in the user's mcpkit that provides {@code toolName}. If multiple
     * servers expose a tool with the same name, the first matching server is returned.
     */
    private McpServer findServerForTool(String userId, String toolName) {
        List<McpServer> mcpServers = dataAccess.getMcpkitByUserId(userId);
        if (mcpServers == null) {
            return null;
        }
        for (McpServer mcpServer : mcpServers) {
            for (Tool tool : mcpServer.getTools()) {
                if (toolName.equals(tool.getName())) {
                    return mcpServer;
                }
            }
        }
        return null;
    }
}
