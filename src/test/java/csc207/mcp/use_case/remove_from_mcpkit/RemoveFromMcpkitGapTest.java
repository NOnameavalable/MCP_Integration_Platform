package csc207.mcp.use_case.remove_from_mcpkit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

class RemoveFromMcpkitGapTest {
    private static final class Out implements RemoveFromMcpkitOutputBoundary {
        RemoveFromMcpkitFailure failure;

        @Override
        public void prepareSuccessView(RemoveFromMcpkitOutputData outputData) {
        }

        @Override
        public void prepareFailView(RemoveFromMcpkitFailure failure) {
            this.failure = failure;
        }
    }

    @Test
    void missingInputOrUserIsNotLoggedIn() {
        AtomicInteger calls = new AtomicInteger();
        RemoveFromMcpkitDataAccessInterface dao = (u, m) -> {
            calls.incrementAndGet();
            return new RemoveResult(true, null);
        };
        for (RemoveFromMcpkitInputData input : new RemoveFromMcpkitInputData[] {
                null, new RemoveFromMcpkitInputData(null, "m1")}) {
            Out out = new Out();
            new RemoveFromMcpkitInteractor(dao, out).removeFromMcpkit(input);
            assertEquals(RemoveFromMcpkitFailure.NOT_LOGGED_IN, out.failure);
        }
        assertEquals(0, calls.get());
    }

    @Test
    void plainIllegalStateBecomesUnexpected() {
        Out out = new Out();
        new RemoveFromMcpkitInteractor((u, m) -> {
            throw new IllegalStateException("broken");
        }, out).removeFromMcpkit(new RemoveFromMcpkitInputData("u1", "m1"));
        assertEquals(RemoveFromMcpkitFailure.UNEXPECTED, out.failure);
    }

    @Test
    void nullListsBecomeEmpty() {
        assertTrue(new RemoveResult(false, null).mcpkit().isEmpty());
        assertTrue(new RemoveFromMcpkitOutputData(false, "m1", null).getMcpkitList().isEmpty());
    }
}
