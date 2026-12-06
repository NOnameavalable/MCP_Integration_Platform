package csc207.mcp.use_case.add_to_mcpkit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import csc207.mcp.entity.McpServer;
import java.util.List;
import org.junit.jupiter.api.Test;

class AddToMcpkitGapTest {
    private static final class Out implements AddToMcpkitOutputBoundary {
        AddToMcpkitFailure failure;

        @Override
        public void prepareSuccessView(AddToMcpkitOutputData data) {
        }

        @Override
        public void prepareFailView(AddToMcpkitFailure failure) {
            this.failure = failure;
        }
    }

    private static AddToMcpkitDataAccessInterface dao(boolean failExists) {
        return new AddToMcpkitDataAccessInterface() {
            @Override
            public boolean exists(String userId, String serverId) {
                if (failExists) {
                    throw new IllegalStateException("broken lookup");
                }
                return true;
            }

            @Override
            public List<McpServer> save(String userId, String serverId) {
                throw new IllegalStateException("broken save");
            }
        };
    }

    @Test
    void plainIllegalStateBecomesUnexpected() {
        for (boolean failExists : new boolean[] {true, false}) {
            Out out = new Out();
            new AddToMcpkitInteractor(dao(failExists), out)
                    .excute(new AddToMcpkitInputData("u1", "m1"));
            assertEquals(AddToMcpkitFailure.UNEXPECTED, out.failure);
        }
    }

    @Test
    void outputDataTreatsNullListAsEmpty() {
        assertTrue(new AddToMcpkitOutputData(null).getMcpkitList().isEmpty());
    }
}
