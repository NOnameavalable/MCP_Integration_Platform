package csc207.mcp.app.binding;

import java.util.Objects;
import java.util.concurrent.Executor;
import javafx.concurrent.Task;

/** Connects a page to its use cases and handles background requests. */
public abstract class PageBinder {
  private final Executor executor;
  private final Runnable onRequestFailure;

  /** The caller owns the executor and must run requests off the JavaFX application thread. */
  protected PageBinder(Executor executor, Runnable onRequestFailure) {
    this.executor = Objects.requireNonNull(executor);
    this.onRequestFailure = Objects.requireNonNull(onRequestFailure);
  }

  /** For pages that start no background requests; {@link #runAsync} must not be called. */
  protected PageBinder() {
    this(task -> {
      throw new IllegalStateException("This page does not start background requests");
    }, () -> { });
  }

  /** Registers page callbacks and listeners once on the JavaFX application thread. */
  public abstract void bind();

  /** Submits work from the JavaFX thread and reports failures on that thread. */
  protected final void runAsync(Runnable work) {
    runAsync(work, onRequestFailure);
  }

  /** Routes request failures to the presenter for the selected operation. */
  protected final void runAsync(Runnable work, Runnable failureHandler) {
    Objects.requireNonNull(failureHandler);
    Task<Void> request = new Task<>() {
      @Override
      protected Void call() {
        work.run();
        return null;
      }
    };
    request.setOnFailed(event -> failureHandler.run());
    request.setOnCancelled(event -> failureHandler.run());
    try {
      executor.execute(request);
    } catch (RuntimeException failure) {
      failureHandler.run();
    }
  }

  static Executor virtualExecutor(String threadName) {
    return task -> Thread.ofVirtual().name(threadName).start(task);
  }
}
