package csc207.mcp.use_case.invoke;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import csc207.mcp.entity.ApiKey;
import csc207.mcp.entity.McpServer;
import csc207.mcp.use_case.mcp_data.McpData;
import java.security.Provider;
import java.security.Security;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class InvokeGapTest {
    private static final AuthenticatedCaller CALLER = new AuthenticatedCaller("u1", "mcp_abc");

    private static final class Out implements InvokeOutputBoundary {
        final List<String> events = new ArrayList<>();
        List<McpData.ToolData> tools;

        @Override
        public void prepareAuthorized(AuthenticatedCaller caller) {
            events.add("authorized");
        }

        @Override
        public void prepareUnauthorized(String message) {
            events.add("unauthorized");
        }

        @Override
        public void prepareToolList(List<McpData.ToolData> tools) {
            this.tools = tools;
            events.add("tools");
        }

        @Override
        public void prepareToolCallResult(ToolCallResult result) {
            events.add("result");
        }

        @Override
        public void prepareToolNotFound(String toolName) {
            events.add("notFound:" + toolName);
        }

        @Override
        public void prepareDownstreamUnavailable() {
            events.add("unavailable");
        }

        @Override
        public void prepareDownstreamTimeout() {
            events.add("timeout");
        }

        @Override
        public void prepareInternalError() {
            events.add("internal");
        }
    }

    /** A data source whose user has no MCP kit at all (null, not empty). */
    private static final InvokeDataAccessInterface NO_KIT = new InvokeDataAccessInterface() {
        @Override
        public ApiKey findApiKeyByHash(String keyHash) {
            return null;
        }

        @Override
        public List<McpServer> getMcpkitByUserId(String userId) {
            return null;
        }
    };

    private static final McpToolExecutor NEVER = (server, tool, args) -> {
        throw new AssertionError("must not execute");
    };

    @Test
    void nullKitListsNoToolsAndFindsNoTool() {
        Out listOut = new Out();
        new InvokeInteractor(NO_KIT, NEVER, listOut).listTools(CALLER);
        assertTrue(listOut.tools.isEmpty());

        Out callOut = new Out();
        new InvokeInteractor(NO_KIT, NEVER, callOut)
                .callTool(new InvokeInputData(CALLER, "search", null));
        assertEquals(List.of("notFound:search"), callOut.events);
    }

    @Test
    void nullKeyIsUnauthorized() {
        Out out = new Out();
        new InvokeInteractor(NO_KIT, NEVER, out).authenticate(null);
        assertEquals(List.of("unauthorized"), out.events);
    }

    @Test
    void nullArgumentsBecomeEmptyMap() {
        assertTrue(new InvokeInputData(CALLER, "t", null).getArguments().isEmpty());
    }

    @Test
    void missingSha256IsReportedAsIllegalState() {
        Provider[] all = Security.getProviders();
        Provider[] sha = Security.getProviders("MessageDigest.SHA-256");
        assertNotNull(sha);
        try {
            for (Provider provider : sha) {
                Security.removeProvider(provider.getName());
            }
            InvokeInteractor interactor = new InvokeInteractor(NO_KIT, NEVER, new Out());
            IllegalStateException failure =
                    assertThrows(IllegalStateException.class, () -> interactor.authenticate("k"));
            assertEquals("SHA-256 not available", failure.getMessage());
        } finally {
            for (Provider provider : sha) {
                for (int i = 0; i < all.length; i++) {
                    if (all[i] == provider) {
                        Security.insertProviderAt(provider, i + 1);
                    }
                }
            }
        }
    }
}
