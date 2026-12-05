package csc207.mcp.interface_adapter.add_to_mcpkit;

import csc207.mcp.interface_adapter.Session;
import csc207.mcp.use_case.add_to_mcpkit.AddToMcpkitInputBoundary;
import csc207.mcp.use_case.add_to_mcpkit.AddToMcpkitInputData;
import java.util.Objects;

/** Converts a server ID into use-case input using the current session. */
public final class AddToMcpkitController {
    private final AddToMcpkitInputBoundary interactor;
    private final Session session;

    public AddToMcpkitController(AddToMcpkitInputBoundary interactor, Session session) {
        this.interactor = Objects.requireNonNull(interactor);
        this.session = Objects.requireNonNull(session);
    }

    public void execute(String serverId) {
        interactor.excute(new AddToMcpkitInputData(session.getUserId(), serverId));
    }
}
