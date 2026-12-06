package csc207.mcp.app.binding;

/** Connects a page to its use cases. */
public interface PageBinder {
    /** Registers page callbacks and listeners once on the JavaFX application thread. */
    void bind();
}
