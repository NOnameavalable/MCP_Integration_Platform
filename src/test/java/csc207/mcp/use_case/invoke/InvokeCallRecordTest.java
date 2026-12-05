package csc207.mcp.use_case.invoke;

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

/** Checks that {@link InvokeInteractor} records every routed tool call and only those. */
public final class InvokeCallRecordTest {
    private static final String RAW_KEY = "mcp_record_test_key";
    private static int checks;

    private InvokeCallRecordTest() {}

    public static void main(String[] args) throws Exception {
        McpServer server = new McpServer("Weather", "Weather MCP", "m-weather",
                "https://weather.example.com/mcp");
        server.addTool(new Tool("get_forecast", "Get forecast", Tool.DEFAULT_INPUT_SCHEMA));
        ApiKey key = new ApiKey("k1", "u1", sha256Hash(RAW_KEY), "mcp_reco",
                Instant.parse("2026-01-01T00:00:00Z"));
        InvokeDataAccessInterface dao = new InvokeDataAccessInterface() {
            @Override
            public ApiKey findApiKeyByHash(String keyHash) {
                return key.getKeyHash().equals(keyHash) ? key : null;
            }

            @Override
            public List<McpServer> getMcpkitByUserId(String userId) {
                return "u1".equals(userId) ? List.of(server) : List.of();
            }
        };

        // Successful call is recorded with all metadata.
        List<CallRecord> saved = new ArrayList<>();
        Instant before = Instant.now();
        call(dao, (s, t, a) -> new ToolCallResult("{\"content\":[]}"), saved::add, "get_forecast");
        check(saved.size() == 1, "successful call is recorded once");
        CallRecord record = saved.get(0);
        check(record.getOutcome() == CallRecord.Outcome.SUCCESS, "outcome is SUCCESS");
        check("u1".equals(record.getUserId()), "record belongs to the key owner");
        check("mcp_reco".equals(record.getKeyPrefix()), "record keeps the key display prefix");
        check("m-weather".equals(record.getMcpId()) && "Weather".equals(record.getMcpName()),
                "record names the MCP server");
        check("get_forecast".equals(record.getToolName()), "record names the tool");
        check(!record.getStartedAt().isBefore(before), "start time is taken at call time");
        check(record.getDurationMillis() >= 0, "duration is measured");

        // Downstream isError flag becomes TOOL_ERROR, and the result is still returned.
        saved.clear();
        RecordingPresenter presenter = call(dao,
                (s, t, a) -> new ToolCallResult("{\"content\":[],\"isError\":true}", true),
                saved::add, "get_forecast");
        check(saved.get(0).getOutcome() == CallRecord.Outcome.TOOL_ERROR,
                "isError result is recorded as TOOL_ERROR");
        check(presenter.result != null, "tool error result is still passed to the client");

        // Timeouts and unreachable servers.
        saved.clear();
        call(dao, (s, t, a) -> { throw new ToolExecutionException("slow", "504"); },
                saved::add, "get_forecast");
        check(saved.get(0).getOutcome() == CallRecord.Outcome.TIMEOUT, "504 is recorded as TIMEOUT");
        saved.clear();
        call(dao, (s, t, a) -> { throw new ToolExecutionException("down", "502"); },
                saved::add, "get_forecast");
        check(saved.get(0).getOutcome() == CallRecord.Outcome.UNAVAILABLE,
                "502 is recorded as UNAVAILABLE");
        saved.clear();
        call(dao, (s, t, a) -> { throw new IllegalStateException("bug"); },
                saved::add, "get_forecast");
        check(saved.get(0).getOutcome() == CallRecord.Outcome.INTERNAL_ERROR,
                "unexpected exception is recorded as INTERNAL_ERROR");

        // Unknown tools never reach a server, so nothing is recorded.
        saved.clear();
        presenter = call(dao, (s, t, a) -> new ToolCallResult("{}"), saved::add, "no_such_tool");
        check(saved.isEmpty(), "unknown tool is not recorded");
        check("no_such_tool".equals(presenter.notFound), "unknown tool is still reported");

        // A failing recorder must not break the tool call.
        presenter = call(dao, (s, t, a) -> new ToolCallResult("{\"content\":[]}"),
                r -> { throw new IllegalStateException("disk full"); }, "get_forecast");
        check(presenter.result != null, "tool call succeeds even when recording fails");

        // A server with a blank id cannot form a record; the call still succeeds.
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
        saved.clear();
        presenter = call(anonDao, (s, t, a) -> new ToolCallResult("{\"content\":[]}"),
                saved::add, "anon_tool");
        check(presenter.result != null && saved.isEmpty(),
                "invalid record data is skipped without failing the call");

        System.out.println("InvokeCallRecordTest checks passed: " + checks);
    }

    private static RecordingPresenter call(InvokeDataAccessInterface dao, McpToolExecutor executor,
            CallRecordDataAccessInterface recorder, String tool) {
        RecordingPresenter presenter = new RecordingPresenter();
        InvokeInteractor interactor = new InvokeInteractor(dao, executor, recorder);
        interactor.authenticate(RAW_KEY, presenter);
        interactor.callTool(new InvokeInputData(presenter.caller, tool, Map.of()), presenter);
        return presenter;
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
        checks++;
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
