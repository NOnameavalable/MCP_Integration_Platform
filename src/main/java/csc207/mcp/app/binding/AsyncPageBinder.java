package csc207.mcp.app.binding;

import java.util.Objects;
import java.util.concurrent.Executor;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import javafx.application.Platform;
import javafx.concurrent.Task;

/** Base class for page binders that run use case requests in the background. */
public abstract class AsyncPageBinder implements PageBinder {
    private final Executor executor;
    private final Runnable onRequestFailure;

    /** The caller owns the executor and must run requests off the JavaFX application thread. */
    protected AsyncPageBinder(Executor executor, Runnable onRequestFailure) {
        this.executor = Objects.requireNonNull(executor);
        this.onRequestFailure = Objects.requireNonNull(onRequestFailure);
    }

    /** Creates a binder whose requests each supply their own failure handler. */
    protected AsyncPageBinder(Executor executor) {
        this(executor, () -> { });
    }

    /** Submits work from the JavaFX thread and reports failures on that thread. */
    protected final void runAsync(Runnable work) {
        runAsync(work, onRequestFailure);
    }

    /** Routes request failures to the presenter for the selected operation. */
    protected final void runAsync(Runnable work, Runnable failureHandler) {
        submit(executor, work, failureHandler, () -> { });
    }

    /**
     * Like {@link #runAsync(Runnable, Runnable)}, then runs {@code onFinished} on the JavaFX thread
     * once the request has ended, whether it succeeded, failed, or could not start. Presenters
     * publish their results with {@link Platform#runLater}, so {@code onFinished} is queued behind
     * them and runs after the result is on screen.
     */
    protected final void runAsync(Runnable work, Runnable failureHandler, Runnable onFinished) {
        Objects.requireNonNull(onFinished);
        submit(executor, work, failureHandler, () -> Platform.runLater(onFinished));
    }

    /** Runs an operation on a separate executor owned by the caller. */
    protected final void runAsyncOn(Executor worker, Runnable work, Runnable failureHandler) {
        submit(worker, work, failureHandler, () -> { });
    }

    /** Checks whether a result is still relevant when it reaches the UI thread. */
    protected static Consumer<Runnable> guardedUiUpdates(BooleanSupplier isCurrent) {
        return update -> {
            Runnable guarded = () -> {
                if (isCurrent.getAsBoolean()) {
                    update.run();
                }
            };
            if (Platform.isFxApplicationThread()) {
                guarded.run();
            } else {
                Platform.runLater(guarded);
            }
        };
    }

    private static void submit(Executor worker, Runnable work, Runnable failureHandler,
            Runnable finish) {
        Objects.requireNonNull(failureHandler);
        Task<Void> request = new Task<>() {
            @Override
            protected Void call() {
                work.run();
                return null;
            }
        };
        request.setOnSucceeded(event -> finish.run());
        request.setOnFailed(event -> {
            failureHandler.run();
            finish.run();
        });
        request.setOnCancelled(event -> {
            failureHandler.run();
            finish.run();
        });
        try {
            worker.execute(request);
        } catch (RuntimeException failure) {
            failureHandler.run();
            finish.run();
        }
    }

    static Executor virtualExecutor(String threadName) {
        return task -> Thread.ofVirtual().name(threadName).start(task);
    }
}
