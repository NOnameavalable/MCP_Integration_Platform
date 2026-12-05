package csc207.mcp.interface_adapter.notice;

/** Category of a user-facing notice, chosen by a presenter. */
public enum NoticeType {
    /** An action finished as asked. */
    SUCCESS,
    /** An action failed and the user needs to act. */
    ERROR,
    /** Neutral information that is not a failure. */
    INFO
}
