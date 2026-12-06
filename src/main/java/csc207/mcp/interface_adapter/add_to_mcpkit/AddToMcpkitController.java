package csc207.mcp.interface_adapter.add_to_mcpkit;

import csc207.mcp.use_case.add_to_mcpkit.AddToMcpkitInputBoundary;
import csc207.mcp.use_case.add_to_mcpkit.AddToMcpkitInputData;
import java.util.Objects;

/** Converts a server ID into use-case input using the caller's captured user ID. */
public final class AddToMcpkitController {
    private final AddToMcpkitInputBoundary interactor;

    public AddToMcpkitController(AddToMcpkitInputBoundary interactor) {
        this.interactor = Objects.requireNonNull(interactor);
    }

    public void execute(String userId, String serverId) {
        interactor.excute(new AddToMcpkitInputData(userId, serverId));
    }
}
