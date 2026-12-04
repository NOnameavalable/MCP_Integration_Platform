package csc207.mcp.interface_adapter.account;

import java.time.Instant;
import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;

/** Observable account-page state. Never stores full API keys or password hashes. */
public final class AccountViewModel {
  public enum Operation { IDLE, CREATING, REVOKING }
  public enum Outcome { NONE, CREATED, REVOKED, ALREADY_REVOKED, ERROR }

  /** One immutable page snapshot, containing safe identity and key metadata only. */
  public record State(String userId, String username, String email, Operation operation,
      Outcome outcome, String keyId, String displayPrefix, Instant createdAt, String error) { }

  private final ReadOnlyObjectWrapper<State> state = new ReadOnlyObjectWrapper<>(
      new State(null, "", "", Operation.IDLE, Outcome.NONE, "", "", null, ""));

  public ReadOnlyObjectProperty<State> stateProperty() { return state.getReadOnlyProperty(); }
  public State getState() { return state.get(); }

  /** Replaces page identity and clears results from any previous account. */
  public void showIdentity(String id, String username, String email) {
    state.set(new State(id, username, email, Operation.IDLE, Outcome.NONE, "", "", null, ""));
  }

  public void begin(Operation operation) { publish(operation, Outcome.NONE, ""); }
  public void showFailure(String error) { publish(Operation.IDLE, Outcome.ERROR, error); }
  public void showCreated(String id, String prefix, Instant time) {
    State old = getState();
    state.set(new State(old.userId(), old.username(), old.email(), Operation.IDLE,
        Outcome.CREATED, id, prefix, time, ""));
  }
  public void showRevoked(boolean alreadyRevoked) {
    State old = getState();
    state.set(new State(old.userId(), old.username(), old.email(), Operation.IDLE,
        alreadyRevoked ? Outcome.ALREADY_REVOKED : Outcome.REVOKED,
        old.keyId(), old.displayPrefix(), old.createdAt(), ""));
  }
  private void publish(Operation operation, Outcome outcome, String error) {
    State old = getState();
    state.set(new State(old.userId(), old.username(), old.email(), operation, outcome,
        old.keyId(), old.displayPrefix(), old.createdAt(), error));
  }
}
