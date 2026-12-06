package csc207.mcp.use_case.revoke_api_key;

import static org.junit.jupiter.api.Assertions.assertEquals;

import csc207.mcp.entity.ApiKey;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class RevokeApiKeyGapTest {
    @Test
    void nullLookupResultIsUnexpected() {
        RevokeApiKeyFailure[] failure = new RevokeApiKeyFailure[1];
        RevokeApiKeyDataAccessInterface dao = new RevokeApiKeyDataAccessInterface() {
            @Override
            public Optional<ApiKey> findById(String keyId) {
                return null;
            }

            @Override
            public void revoke(String keyId, String ownerUserId) {
                throw new AssertionError("must not revoke");
            }
        };
        RevokeApiKeyOutputBoundary out = new RevokeApiKeyOutputBoundary() {
            @Override
            public void prepareSuccessView(RevokeApiKeyOutputData outputData) {
                throw new AssertionError("must not succeed");
            }

            @Override
            public void prepareFailView(RevokeApiKeyFailure f) {
                failure[0] = f;
            }
        };
        new RevokeApiKeyInteractor(dao, out).execute(new RevokeApiKeyInputData("u1", "k1"));
        assertEquals(RevokeApiKeyFailure.UNEXPECTED, failure[0]);
    }
}
