package csc207.mcp.interface_adapter;

import csc207.mcp.use_case.mcp_data.McpData;
import java.util.List;
import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;

/**
 * JavaFX-observable marketplace state shared by LoadMcps, SearchMarket, and AddToMcpkit.
 */
public final class MarketViewModel {
    private final ReadOnlyObjectWrapper<State> state = new ReadOnlyObjectWrapper<>(
            this, "state", new State(false, List.of(), ""));

    /**
     * Returns the read-only property exposing marketplace state snapshots.
     *
     * <p>Views may observe or bind to this property, but only presenters should replace its state.
     *
     * @return the read-only marketplace state property
     */
    public ReadOnlyObjectProperty<State> stateProperty() {
        return state.getReadOnlyProperty();
    }

    /**
     * Returns the current marketplace state snapshot.
     *
     * @return the latest {@link State} snapshot
     */
    public State getState() {
        return state.get();
    }

    /**
     * Returns whether the marketplace catalog has been loaded successfully.
     *
     * @return {@code true} if the latest load succeeded, {@code false} otherwise
     */
    public boolean isLoaded() {
        return getState().isLoaded();
    }

    /**
     * Returns the unmodifiable list of currently loaded marketplace MCP entries.
     *
     * @return the loaded {@link McpData} entries, or an empty list if none are loaded
     */
    public List<McpData> getMcps() {
        return getState().getMcps();
    }

    /**
     * Returns the error message from the most recent failed load attempt.
     *
     * @return the error message, or an empty string when no error is present
     */
    public String getErrorMessage() {
        return getState().getErrorMessage();
    }

    /**
     * Replaces the current state with a successful catalog load snapshot.
     *
     * <p>Must be invoked on the JavaFX application thread when bound to live UI controls.
     *
     * @param mcps the loaded marketplace MCP entries
     */
    public void showSuccess(List<McpData> mcps) {
        state.set(new State(true, mcps, ""));
    }

    /**
     * Replaces the current state with a load failure snapshot and clears the displayed list.
     *
     * <p>Must be invoked on the JavaFX application thread when bound to live UI controls.
     *
     * @param errorMessage the human-readable failure description
     */
    public void showFailure(String errorMessage) {
        state.set(new State(false, List.of(), errorMessage));
    }

    /**
     * Immutable snapshot of the marketplace catalog state so each completed load emits one atomic
     * change notification.
     *
     * <p>Keep identity equality: do not override {@code equals} or turn this into a record. The
     * page listens for state changes, and JavaFX skips a change whose new value equals the old
     * one, so a retry that failed the same way again would leave the page stuck on loading.
     */
    public static final class State {
        private final boolean loaded;
        private final List<McpData> mcps;
        private final String errorMessage;

        private State(boolean loaded, List<McpData> mcps, String errorMessage) {
            this.loaded = loaded;
            this.mcps = List.copyOf(mcps);
            this.errorMessage = errorMessage;
        }

        /**
         * Returns whether this snapshot represents a successfully loaded catalog.
         *
         * @return {@code true} if loaded successfully
         */
        public boolean isLoaded() {
            return loaded;
        }

        /**
         * Returns the immutable list of marketplace MCP entries in this snapshot.
         *
         * @return an unmodifiable list of {@link McpData}
         */
        public List<McpData> getMcps() {
            return mcps;
        }

        /**
         * Returns the error message associated with this snapshot.
         *
         * @return the error message, or an empty string on success
         */
        public String getErrorMessage() {
            return errorMessage;
        }
    }
}
