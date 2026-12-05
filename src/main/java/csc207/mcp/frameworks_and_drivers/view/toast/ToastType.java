package csc207.mcp.frameworks_and_drivers.view.toast;

/** Visual category of a {@link Toast}; decides its colour and whether it closes on its own. */
public enum ToastType {
    /** An operation finished as the user intended. Closes on its own. */
    SUCCESS,
    /** An operation failed. Stays until the user closes it. */
    ERROR,
    /** Neutral information that is not a failure. Closes on its own. */
    INFO
}
