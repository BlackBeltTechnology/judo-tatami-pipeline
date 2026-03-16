package hu.blackbelt.judo.pipeline;

/**
 * Status of pipeline execution.
 * <p>
 * Indicates the outcome of pipeline operations:
 * <ul>
 *   <li>{@link #SUCCESS} - All operations completed successfully</li>
 *   <li>{@link #PARTIAL} - Some operations failed but pipeline continued</li>
 *   <li>{@link #FAILED} - Critical failure, pipeline could not continue</li>
 * </ul>
 */
public enum PipelineStatus {
    /**
     * All pipeline operations completed successfully.
     * All stages, generators, and validations passed without errors.
     */
    SUCCESS,

    /**
     * Some operations failed but pipeline continued execution.
     * Non-critical errors occurred that did not prevent pipeline completion.
     * Failed operations are recorded in the result.
     */
    PARTIAL,

    /**
     * Pipeline execution failed critically.
     * A critical error occurred that prevented pipeline completion.
     * The pipeline was aborted and could not continue.
     */
    FAILED
}
