package csc207.mcp.interface_adapter.mcpkit;

import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;

/**
 * JavaFX-observable view model holding the current {@link McpkitState} for the user's toolkit.
 */
public class McpkitViewModel {
    private final ReadOnlyObjectWrapper<McpkitState> state =
            new ReadOnlyObjectWrapper<>(this, "state", new McpkitState());

    /**
     * Replaces the current toolkit state snapshot and notifies observers.
     *
     * @param newState the new {@link McpkitState} snapshot
     */
    public void setState(McpkitState newState) {
        this.state.set(newState);
    }

    /**
     * Returns the current toolkit state snapshot.
     *
     * @return the latest {@link McpkitState}
     */
    public McpkitState getState() {
        return this.state.get();
    }

    /**
     * Returns a read-only view of the observable toolkit state property.
     *
     * @return the observable {@link McpkitState} property
     */
    public ReadOnlyObjectProperty<McpkitState> stateProperty() {
        return this.state.getReadOnlyProperty();
    }
}
