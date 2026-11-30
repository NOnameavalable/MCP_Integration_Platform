package csc207.mcp.interface_adapter.add_to_toolkit;

import csc207.mcp.interface_adapter.Session;
import csc207.mcp.use_case.add_to_toolkit.AddToToolkitInputBoundary;
import csc207.mcp.use_case.add_to_toolkit.AddToToolkitInputData;
import java.util.Objects;

/** Converts a server ID into use-case input using the current session. */
public final class AddToToolkitController {
    private final AddToToolkitInputBoundary interactor;
    private final Session session;

    public AddToToolkitController(AddToToolkitInputBoundary interactor, Session session) {
        this.interactor = Objects.requireNonNull(interactor);
        this.session = Objects.requireNonNull(session);
    }

    public void execute(String serverId) {
        interactor.excute(new AddToToolkitInputData(session.getUserId(), serverId));
    }
}
