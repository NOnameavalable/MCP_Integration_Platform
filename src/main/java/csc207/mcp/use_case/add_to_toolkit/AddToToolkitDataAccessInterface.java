package csc207.mcp.use_case.add_to_toolkit;

/** Database operations required to add a marketplace server to a user's toolkit. */
public interface AddToToolkitDataAccessInterface {
    /** Returns whether both records exist. Throws if the check cannot be completed. */
    boolean exists(String userId, String serverId);

    /** Saves a single toolkit association. Throws if it cannot be added or already exists. */
    void save(String userId, String serverId);
}
