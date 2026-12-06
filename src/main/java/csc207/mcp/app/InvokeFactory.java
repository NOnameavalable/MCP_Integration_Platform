package csc207.mcp.app;

import csc207.mcp.frameworks_and_drivers.data_access_object.SqliteCallRecordDataAccessObject;
import csc207.mcp.frameworks_and_drivers.data_access_object.SqliteDatabaseManager;
import csc207.mcp.frameworks_and_drivers.data_access_object.SqliteInvokeDataAccessObject;
import csc207.mcp.frameworks_and_drivers.data_access_object.SqliteMcpkitDataAccessObject;
import csc207.mcp.frameworks_and_drivers.mcp_sdk.McpSdkToolExecutor;
import csc207.mcp.frameworks_and_drivers.security.SecureApiKeyCredentials;
import csc207.mcp.interface_adapter.invoke.GatewayHandler;
import csc207.mcp.use_case.invoke.ApiKeyHasher;
import csc207.mcp.use_case.invoke.CallRecordDataAccessInterface;
import csc207.mcp.use_case.invoke.InvokeDataAccessInterface;
import csc207.mcp.use_case.invoke.InvokeInteractor;
import csc207.mcp.use_case.invoke.McpToolExecutor;
import java.util.Objects;

/** Assembles the cloud {@code Invoke} use case into a {@link GatewayHandler}. */
public final class InvokeFactory {
    /** Uses the same encoding that stored the key when it was created. */
    private static final ApiKeyHasher KEY_HASHER = new SecureApiKeyCredentials()::hashSecret;

    private InvokeFactory() {}

    /** Creates a production {@link GatewayHandler} backed by SQLite and MCP SDK execution. */
    public static GatewayHandler create(SqliteDatabaseManager databaseManager) {
        Objects.requireNonNull(databaseManager, "databaseManager must not be null");
        SqliteMcpkitDataAccessObject mcpkitDao = new SqliteMcpkitDataAccessObject(databaseManager);
        SqliteInvokeDataAccessObject invokeDao =
                new SqliteInvokeDataAccessObject(databaseManager, mcpkitDao);
        return create(invokeDao, new McpSdkToolExecutor(),
                new SqliteCallRecordDataAccessObject(databaseManager));
    }

    /** Creates a {@link GatewayHandler} that does not record call history, for testing. */
    public static GatewayHandler create(
            InvokeDataAccessInterface dataAccess, McpToolExecutor toolExecutor) {
        return create(dataAccess, toolExecutor, record -> { });
    }

    /** Creates a {@link GatewayHandler} with injected dependencies. */
    public static GatewayHandler create(InvokeDataAccessInterface dataAccess,
            McpToolExecutor toolExecutor, CallRecordDataAccessInterface callRecords) {
        Objects.requireNonNull(dataAccess, "dataAccess must not be null");
        Objects.requireNonNull(toolExecutor, "toolExecutor must not be null");
        Objects.requireNonNull(callRecords, "callRecords must not be null");
        // One interactor per request, each reporting to that request's presenter.
        return new GatewayHandler(presenter ->
                new InvokeInteractor(dataAccess, toolExecutor, KEY_HASHER, callRecords, presenter));
    }
}
