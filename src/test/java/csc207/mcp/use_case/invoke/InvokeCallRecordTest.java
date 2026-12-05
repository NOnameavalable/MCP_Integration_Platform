package csc207.mcp.use_case.invoke;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import csc207.mcp.entity.ApiKey;
import csc207.mcp.entity.CallRecord;
import csc207.mcp.entity.McpServer;
import csc207.mcp.entity.Tool;
import csc207.mcp.use_case.mcp_data.McpData;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Checks that {@link InvokeInteractor} records every routed tool call and only those. */
class InvokeCallRecordTest {
    private static final String RAW_KEY = "mcp_record_test_key";

    private final List<CallRecord> saved = new ArrayList<>();
    private InvokeDataAccessInterface dao;

    @BeforeEach
    void setUp() throws Exception {
        McpServer server = new McpServer("Weather", "Weather MCP", "m-weather",
                "https://weather.example.com/mcp");
        server.addTool(new Tool("get_forecast", "Get forecast", Tool.DEFAULT_INPUT_SCHEMA));
        ApiKey key = new ApiKey("k1", "u1", sha256Hash(RAW_KEY), "mcp_reco",
                Instant.parse("2026-01-01T00:00:00Z"));
        dao = new InvokeDataAccessInterface() {
            @Override
            public ApiKey findApiKeyByHash(String keyHash) {
                return key.getKeyHash().equals(keyHash) ? key : null;
            }

            @Override
            public List<McpServer> getMcpkitByUserId(String userId) {
                return "u1".equals(userId) ? List.of(server) : List.of();
            }
        };
    }

    @Test
    void successfulCallIsRecordedWithAllMetadata() {
        Instant before = Instant.now();
        call(dao, (s, t, a) -> new ToolCallResult("{\"content\":[]}"), saved::add, "get_forecast");
        assertEquals(1, saved.size(), "successful call is recorded once");
        CallRecord record = saved.get(0);
        assertEquals(CallRecord.Outcome.SUCCESS, record.getOutcome(), "outcome is SUCCESS");
        assertEquals("u1", record.getUserId(), "record belongs to the key owner");
        assertEquals("mcp_reco", record.getKeyPrefix(), "record keeps the key display prefix");
        assertTrue("m-weather".equals(record.getMcpId()) && "Weather".equals(record.getMcpName()),
                "record names the MCP server");
        assertEquals("get_forecast", record.getToolName(), "record names the tool");
        assertFalse(record.getStartedAt().isBefore(before), "start time is taken at call time");
        assertTrue(record.getDurationMillis() >= 0, "duration is measured");
    }

    @Test
    void downstreamIsErrorIsRecordedAsToolError() {
        RecordingPresenter presenter = call(dao,
                (s, t, a) -> new ToolCallResult("{\"content\":[],\"isError\":true}", true),
                saved::add, "get_forecast");
        assertEquals(CallRecord.Outcome.TOOL_ERROR, saved.get(0).getOutcome(),
                "isError result is recorded as TOOL_ERROR");
        assertNotNull(presenter.result, "tool error result is still passed to the client");
    }

    @Test
    void timeoutIsRecorded() {
        call(dao, (s, t, a) -> {
            throw new ToolExecutionException("slow", "504");
        }, saved::add, "get_forecast");
        assertEquals(CallRecord.Outcome.TIMEOUT, saved.get(0).getOutcome(),
                "504 is recorded as TIMEOUT");
    }

    @Test
    void unreachableServerIsRecorded() {
        call(dao, (s, t, a) -> {
            throw new ToolExecutionException("down", "502");
        }, saved::add, "get_forecast");
        assertEquals(CallRecord.Outcome.UNAVAILABLE, saved.get(0).getOutcome(),
                "502 is recorded as UNAVAILABLE");
    }

    @Test
    void unexpectedExceptionIsRecordedAsInternalError() {
        call(dao, (s, t, a) -> {
            throw new IllegalStateException("bug");
        }, saved::add, "get_forecast");
        assertEquals(CallRecord.Outcome.INTERNAL_ERROR, saved.get(0).getOutcome(),
                "unexpected exception is recorded as INTERNAL_ERROR");
    }

    @Test
    void unknownToolIsNotRecorded() {
        RecordingPresenter presenter =
                call(dao, (s, t, a) -> new ToolCallResult("{}"), saved::add, "no_such_tool");
        assertTrue(saved.isEmpty(), "unknown tool is not recorded");
        assertEquals("no_such_tool", presenter.notFound, "unknown tool is still reported");
    }

    @Test
    void failingRecorderDoesNotBreakTheCall() {
        RecordingPresenter presenter = call(dao,
                (s, t, a) -> new ToolCallResult("{\"content\":[]}"),
                r -> {
                    throw new IllegalStateException("disk full");
                }, "get_forecast");
        assertNotNull(presenter.result, "tool call succeeds even when recording fails");
    }

    @Test
    void serverWithoutIdIsCalledButNotRecorded() {
        McpServer anonymous = new McpServer("Anon", "No id", " ", "https://anon.example.com/mcp");
        anonymous.addTool(new Tool("anon_tool", "Anon", Tool.DEFAULT_INPUT_SCHEMA));
        InvokeDataAccessInterface anonDao = new InvokeDataAccessInterface() {
            @Override
            public ApiKey findApiKeyByHash(String keyHash) {
                return dao.findApiKeyByHash(keyHash);
            }

            @Override
            public List<McpServer> getMcpkitByUserId(String userId) {
                return List.of(anonymous);
            }
        };
        RecordingPresenter presenter = call(anonDao,
                (s, t, a) -> new ToolCallResult("{\"content\":[]}"), saved::add, "anon_tool");
        assertTrue(presenter.result != null && saved.isEmpty(),
                "invalid record data is skipped without failing the call");
    }

    private static RecordingPresenter call(InvokeDataAccessInterface dao, McpToolExecutor executor,
            CallRecordDataAccessInterface recorder, String tool) {
        RecordingPresenter presenter = new RecordingPresenter();
        InvokeInteractor interactor = new InvokeInteractor(dao, executor, recorder);
        interactor.authenticate(RAW_KEY, presenter);
        interactor.callTool(new InvokeInputData(presenter.caller, tool, Map.of()), presenter);
        return presenter;
    }

    private static String sha256Hash(String raw) throws Exception {
        byte[] digest = MessageDigest.getInstance("SHA-256")
                .digest(raw.getBytes(StandardCharsets.UTF_8));
        return "sha256$" + Base64.getUrlEncoder().withoutPadding().encodeToString(digest);
    }

    private static final class RecordingPresenter implements InvokeOutputBoundary {
        private ToolCallResult result;
        private String notFound;
        private AuthenticatedCaller caller;

        @Override
        public void prepareAuthorized(AuthenticatedCaller caller) {
            this.caller = caller;
        }

        @Override
        public void prepareUnauthorized(String message) {
            throw new AssertionError("unexpected unauthorized: " + message);
        }

        @Override
        public void prepareToolList(List<McpData.ToolData> tools) { }

        @Override
        public void prepareToolCallResult(ToolCallResult value) {
            result = value;
        }

        @Override
        public void prepareToolNotFound(String toolName) {
            notFound = toolName;
        }

        @Override
        public void prepareDownstreamUnavailable() { }

        @Override
        public void prepareDownstreamTimeout() { }

        @Override
        public void prepareInternalError() { }
    }
}
