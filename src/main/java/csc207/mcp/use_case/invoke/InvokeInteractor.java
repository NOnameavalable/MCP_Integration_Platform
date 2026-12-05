package csc207.mcp.use_case.invoke;

import csc207.mcp.entity.ApiKey;
import csc207.mcp.entity.CallRecord;
import csc207.mcp.entity.McpServer;
import csc207.mcp.entity.Tool;
import csc207.mcp.use_case.mcp_data.McpData;
import csc207.mcp.use_case.mcp_data.McpDataMapper;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Objects;

/** Validates API keys, resolves tools in a user's mcpkit, and delegates execution. */
public class InvokeInteractor implements InvokeInputBoundary {
    private static final System.Logger LOGGER =
            System.getLogger(InvokeInteractor.class.getName());

    private final InvokeDataAccessInterface dataAccess;
    private final McpToolExecutor toolExecutor;
    private final CallRecordDataAccessInterface callRecordDataAccess;

    /** Creates an interactor that does not record call history. */
    public InvokeInteractor(InvokeDataAccessInterface dataAccess, McpToolExecutor toolExecutor) {
        this(dataAccess, toolExecutor, record -> { });
    }

    /** Creates an interactor that records every routed tool call through {@code callRecords}. */
    public InvokeInteractor(InvokeDataAccessInterface dataAccess, McpToolExecutor toolExecutor,
            CallRecordDataAccessInterface callRecords) {
        this.dataAccess = dataAccess;
        this.toolExecutor = toolExecutor;
        this.callRecordDataAccess = Objects.requireNonNull(callRecords, "callRecords must not be null");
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

        Instant startedAt = Instant.now();
        long startNanos = System.nanoTime();
        CallRecord.Outcome outcome;
        try {
            ToolCallResult result =
                    toolExecutor.execute(server, toolName, inputData.getArguments());
            outcome = result.isError() ? CallRecord.Outcome.TOOL_ERROR : CallRecord.Outcome.SUCCESS;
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
                outcome = CallRecord.Outcome.TIMEOUT;
                presenter.prepareDownstreamTimeout();
            } else {
                outcome = CallRecord.Outcome.UNAVAILABLE;
                presenter.prepareDownstreamUnavailable();
            }
        } catch (Exception e) {
            LOGGER.log(
                    System.Logger.Level.ERROR,
                    "Unexpected error during tool execution for tool=" + toolName,
                    e);
            outcome = CallRecord.Outcome.INTERNAL_ERROR;
            presenter.prepareInternalError();
        }
        long durationMillis = Duration.ofNanos(System.nanoTime() - startNanos).toMillis();
        saveCallRecord(activeKey, server, toolName, startedAt, durationMillis, outcome);
    }

    /** Records a routed call; a recording failure is logged and never fails the tool call. */
    private void saveCallRecord(ApiKey key, McpServer server, String toolName, Instant startedAt,
            long durationMillis, CallRecord.Outcome outcome) {
        try {
            callRecordDataAccess.saveCallRecord(new CallRecord(key.getOwnerUserId(),
                    key.getDisplayPrefix(), server.getMcpId(), server.getMcpName(), toolName,
                    startedAt, durationMillis, outcome));
        } catch (RuntimeException e) {
            LOGGER.log(System.Logger.Level.WARNING,
                    "Failed to save call record for tool=" + toolName, e);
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
