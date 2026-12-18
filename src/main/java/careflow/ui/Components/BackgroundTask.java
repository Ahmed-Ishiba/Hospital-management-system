package careflow.ui.components;

// Runs long operations in the background and reports completion on the Swing UI thread.

import javax.swing.*;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;

public class BackgroundTask<T> extends SwingWorker<T, Void> {

    private final Runnable onStart;
    private final Consumer<T> onSuccess;
    private final Consumer<Exception> onFailure;
    private final Runnable onFinish;

    public BackgroundTask(
            Runnable onStart,
            TaskOperation<T> operation,
            Consumer<T> onSuccess,
            Consumer<Exception> onFailure,
            Runnable onFinish) {

        this.onStart = onStart == null ? () -> {} : onStart;
        this.onSuccess = onSuccess == null ? value -> {} : onSuccess;
        this.onFailure = onFailure == null ? exception -> {} : onFailure;
        this.onFinish = onFinish == null ? () -> {} : onFinish;

        if (operation == null) {
            throw new IllegalArgumentException(
                    "Task operation cannot be null"
            );
        }

        this.operation = operation;
    }

    private final TaskOperation<T> operation;

    @Override
    protected T doInBackground() throws Exception {
        return operation.run();
    }

    @Override
    protected void done() {
        try {
            onSuccess.accept(get());

        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            onFailure.accept(exception);

        } catch (ExecutionException exception) {
            Throwable cause = exception.getCause();

            if (cause instanceof Exception taskException) {
                onFailure.accept(taskException);
            } else {
                onFailure.accept(new RuntimeException(cause));
            }

        } catch (RuntimeException exception) {
            onFailure.accept(exception);

        } finally {
            onFinish.run();
        }
    }

    @Override
    protected void process(java.util.List<Void> chunks) {
    }

    @Override
    protected void firePropertyChange(
            String propertyName,
            Object oldValue,
            Object newValue) {

        super.firePropertyChange(propertyName, oldValue, newValue);
    }

    public void start() {
        onStart.run();
        execute();
    }

    @FunctionalInterface
    public interface TaskOperation<T> {
        T run() throws Exception;
    }
}