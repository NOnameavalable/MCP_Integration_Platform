package csc207.mcp.interface_adapter.notice;

import java.util.Objects;

/**
 * One message for the user, written by a presenter and shown once.
 *
 * @param type visual category
 * @param title short headline
 * @param message explanation, or an empty string for a title-only notice
 */
public record Notice(NoticeType type, String title, String message) {
    /** Rejects null fields. */
    public Notice {
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(title, "title");
        Objects.requireNonNull(message, "message");
    }

    /** Creates a success notice. */
    public static Notice success(String title, String message) {
        return new Notice(NoticeType.SUCCESS, title, message);
    }

    /** Creates an error notice. */
    public static Notice error(String title, String message) {
        return new Notice(NoticeType.ERROR, title, message);
    }

    /** Creates an info notice. */
    public static Notice info(String title, String message) {
        return new Notice(NoticeType.INFO, title, message);
    }
}
