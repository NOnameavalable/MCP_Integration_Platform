package csc207.mcp.app.binding;

import csc207.mcp.frameworks_and_drivers.view.toast.ToastStack;
import csc207.mcp.frameworks_and_drivers.view.toast.ToastType;
import csc207.mcp.interface_adapter.notice.NoticeType;
import csc207.mcp.interface_adapter.notice.NoticeViewModel;
import java.util.Objects;

/**
 * Shows every published notice as a toast. Not a {@link PageBinder}: it runs no requests.
 */
public final class NoticeBinder {
  private final NoticeViewModel notices;
  private final ToastStack toasts;

  /**
   * Creates a binder that shows each notice from {@code notices} as a toast.
   *
   * @param notices the app-wide notice channel
   * @param toasts the toast stack on top of the scene
   */
  public NoticeBinder(NoticeViewModel notices, ToastStack toasts) {
    this.notices = Objects.requireNonNull(notices, "notices");
    this.toasts = Objects.requireNonNull(toasts, "toasts");
  }

  /** Registers the toast stack as the notice listener; call once on the JavaFX thread. */
  public void bind() {
    notices.setListener(notice ->
        toasts.show(toToastType(notice.type()), notice.title(), notice.message()));
  }

  static ToastType toToastType(NoticeType type) {
    return switch (type) {
      case SUCCESS -> ToastType.SUCCESS;
      case ERROR -> ToastType.ERROR;
      case INFO -> ToastType.INFO;
    };
  }
}
