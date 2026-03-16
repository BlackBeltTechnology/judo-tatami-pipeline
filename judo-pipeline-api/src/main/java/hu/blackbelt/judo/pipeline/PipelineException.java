package hu.blackbelt.judo.pipeline;

/**
 * Exception thrown when a critical error occurs during pipeline execution.
 * <p>
 * This exception indicates that the pipeline could not complete successfully.
 * For non-critical errors that allow partial completion, see {@link PipelineResult#getStatus()} returning {@link PipelineStatus#PARTIAL}.
 */
public class PipelineException extends RuntimeException {

    private final ErrorCategory category;

    /**
     * Constructs a new pipeline exception with the specified message.
     *
     * @param message the detail message
     */
    public PipelineException(String message) {
        this(message, null, null);
    }

    /**
     * Constructs a new pipeline exception with the specified message and cause.
     *
     * @param message the detail message
     * @param cause the cause of the exception
     */
    public PipelineException(String message, Throwable cause) {
        this(message, null, cause);
    }

    /**
     * Constructs a new pipeline exception with the specified message and category.
     *
     * @param message the detail message
     * @param category the error category
     */
    public PipelineException(String message, ErrorCategory category) {
        this(message, category, null);
    }

    /**
     * Constructs a new pipeline exception with the specified message, category, and cause.
     *
     * @param message the detail message
     * @param category the error category
     * @param cause the cause of the exception
     */
    public PipelineException(String message, ErrorCategory category, Throwable cause) {
        super(message, cause);
        this.category = category;
    }

    /**
     * Gets the error category.
     *
     * @return the error category, or null if not specified
     */
    public ErrorCategory getCategory() {
        return category;
    }
}
