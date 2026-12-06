package csc207.mcp.interface_adapter.list_call_history;

import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;

/** JavaFX-observable view model holding the Usage page's {@link CallHistoryState}. */
public class CallHistoryViewModel {
  private final ReadOnlyObjectWrapper<CallHistoryState> state =
      new ReadOnlyObjectWrapper<>(this, "state", CallHistoryState.initial());

  /** Replaces the current state and notifies observers. */
  public void setState(CallHistoryState newState) {
    state.set(newState);
  }

  public CallHistoryState getState() {
    return state.get();
  }

  /** Returns the read-only call history state that the usage page observes. */
  public ReadOnlyObjectProperty<CallHistoryState> stateProperty() {
    return state.getReadOnlyProperty();
  }
}
