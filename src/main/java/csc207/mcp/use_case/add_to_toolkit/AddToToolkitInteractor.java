package csc207.mcp.use_case.add_to_toolkit;

import java.util.Objects;

/** Adds one catalog server to the current user's toolkit. */
public final class AddToToolkitInteractor implements AddToToolkitInputBoundary {
    private final AddToToolkitDataAccessInterface dataAccess;
    private final AddToToolkitOutputBoundary presenter;

    public AddToToolkitInteractor(AddToToolkitDataAccessInterface dataAccess,
                                  AddToToolkitOutputBoundary presenter) {
        this.dataAccess = Objects.requireNonNull(dataAccess);
        this.presenter = Objects.requireNonNull(presenter);
    }

    @Override
    public void excute(AddToToolkitInputData data) {
        if (data == null || data.getUserId() == null || data.getUserId().isBlank()) {
            presenter.prepareFailView("Please log in before adding to your toolkit.");
            return;
        }
        if (data.getServerId() == null || data.getServerId().isBlank()) {
            presenter.prepareFailView("Please select an MCP server.");
            return;
        }

        String userId = data.getUserId();
        String serverId = data.getServerId();
        boolean recordsExist;
        try {
            recordsExist = dataAccess.exists(userId, serverId);
        } catch (RuntimeException failure) {
            presenter.prepareFailView("Unable to load the MCP server or user. Please try again.");
            return;
        }
        if (!recordsExist) {
            presenter.prepareFailView("User or MCP server not found.");
            return;
        }

        try {
            dataAccess.save(userId, serverId);
        } catch (RuntimeException failure) {
            presenter.prepareFailView("Unable to add the MCP server to your toolkit. Please try again.");
            return;
        }

        presenter.prepareSuccessView(new AddToToolkitOutputData(userId, serverId));
    }
}
