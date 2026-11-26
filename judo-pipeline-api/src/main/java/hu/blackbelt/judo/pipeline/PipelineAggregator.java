package hu.blackbelt.judo.pipeline;

/**
 * Main API for pipeline aggregation and execution.
 * <p>
 * Provides unified interface for executing ETL/Zeta transformations and code generation.
 * Supports selective stage execution, runtime engine switching, and concurrent read access.
 *
 * @deprecated Superseded by {@code hu.blackbelt.judo.tatami.workflow.pipeline.generator.GeneratorWork}
 *             (module {@code judo-tatami-workflow-pipeline-generator}), which runs the generators inside the
 *             workflow on the in-memory models of the TransformationContext (no adapter lookup, no {@code null} context).
 *             Scheduled for removal.
 */
@Deprecated(forRemoval = true)
public interface PipelineAggregator {

    /**
     * Executes the full pipeline with all configured stages.
     * <p>
     * Executes all enabled stages in dependency order, followed by any configured generators.
     *
     * @return the pipeline result containing status, stage results, and any errors
     * @throws PipelineException if a critical error occurs during execution
     */
    PipelineResult execute();

    /**
     * Executes a single pipeline stage by name.
     * <p>
     * Stage name is case-insensitive (e.g., "esm2psm", "ESM2PSM", "Esm2Psm" are all valid).
     *
     * @param stageName the name of the stage to execute (e.g., "esm2psm", "psm2asm", "asm2rdbms")
     * @return the execution result for the requested stage
     * @throws IllegalArgumentException if the stage name is invalid
     * @throws PipelineException if a critical error occurs during execution
     */
    ExecutionResult executeStage(String stageName);

    /**
     * Sets the transformation engine for subsequent executions.
     * <p>
     * This is a runtime switch that affects all future execute() and executeStage() calls.
     * The switch does not affect any currently running executions.
     *
     * @param engine the transformation engine to use
     * @throws IllegalArgumentException if engine is null
     */
    void setEngine(TransformationEngine engine);

    /**
     * Gets the current pipeline configuration.
     * <p>
     * Returns an immutable view of the configuration.
     *
     * @return the current pipeline configuration
     */
    PipelineConfig getConfig();

    /**
     * Creates a new builder for PipelineAggregator.
     *
     * @return a new builder instance
     * @deprecated Use {@code PipelineFacade.withEsm()} or {@code PipelineFacade.withJsl()} from judo-pipeline-core.
     *             This builder creates the deprecated {@link PipelineAggregatorImpl}.
     */
    @Deprecated
    static Builder builder() {
        return new Builder();
    }

    /**
     * Builder for PipelineAggregator.
     *
     * @deprecated Use {@code PipelineFacade.withEsm()} or {@code PipelineFacade.withJsl()} from judo-pipeline-core.
     */
    @Deprecated
    class Builder {
        private PipelineConfig config;

        /**
         * Sets the pipeline configuration.
         *
         * @param config the pipeline configuration
         * @return this builder
         */
        public Builder config(PipelineConfig config) {
            this.config = config;
            return this;
        }

        /**
         * Builds the PipelineAggregator instance.
         *
         * @return the configured PipelineAggregator
         * @throws IllegalStateException if config is null
         */
        @SuppressWarnings("deprecation")
        public PipelineAggregator build() {
            if (config == null) {
                throw new IllegalStateException("PipelineConfig is required");
            }
            return new PipelineAggregatorImpl(config);
        }
    }
}
