package csc207.mcp.interface_adapter.create_api_key;

import csc207.mcp.use_case.create_api_key.CreateApiKeyInputBoundary;
import csc207.mcp.use_case.create_api_key.CreateApiKeyInputData;
import java.util.Objects;

/** The application supplies the authenticated user ID from login state. */
public final class CreateApiKeyController {
  private final CreateApiKeyInputBoundary useCase;

  /** Creates a controller that sends create-key requests to {@code useCase}. */
  public CreateApiKeyController(CreateApiKeyInputBoundary useCase) {
    this.useCase = Objects.requireNonNull(useCase);
  }

  /** Requests a new API key for the signed-in user {@code userId}. */
  public void execute(String userId) {
    useCase.execute(new CreateApiKeyInputData(userId));
  }
}
