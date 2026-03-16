package hu.blackbelt.judo.pipeline;

/**
 * Adapter interface for transformation engine implementations.
 * <p>
 * Implementations wrap existing transformation frameworks (ETL workflow classes, Zeta)
 * behind a uniform interface used by {@link PipelineAggregator}.
 */
public interface TransformationAdapter {

    /**
     * Executes a single pipeline stage.
     *
     * @param stage the stage to execute
     * @param config the stage configuration
     * @return the execution result
     */
    ExecutionResult execute(PipelineStage stage, StageConfig config);

    /**
     * Returns the transformation engine this adapter wraps.
     *
     * @return the engine type
     */
    TransformationEngine getEngine();

    /**
     * Returns true if this adapter can handle the given stage.
     *
     * @param stage the pipeline stage
     * @return true if supported
     */
    boolean supports(PipelineStage stage);
}
