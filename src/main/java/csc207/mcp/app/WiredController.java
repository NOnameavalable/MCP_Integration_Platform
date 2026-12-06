package csc207.mcp.app;

import java.util.Objects;

/**
 * Pairs an assembled use-case controller with its presenter's request-failure fallback callback so
 * callers such as {@code DesktopApp} and {@code PageBinder} never instantiate presenters directly.
 *
 * @param <C> the controller type
 * @param controller the assembled use-case controller
 * @param onRequestFailure fallback callback invoked when an async request fails before reaching the
 *     interactor's output boundary
 */
public record WiredController<C>(C controller, Runnable onRequestFailure) {
  /** Rejects a missing controller or failure callback. */
  public WiredController {
    Objects.requireNonNull(controller, "controller must not be null");
    Objects.requireNonNull(onRequestFailure, "onRequestFailure must not be null");
  }
}
