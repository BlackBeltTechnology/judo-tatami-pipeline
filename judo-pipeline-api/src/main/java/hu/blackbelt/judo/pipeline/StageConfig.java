package hu.blackbelt.judo.pipeline;

import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Configuration for a single pipeline transformation stage.
 * <p>
 * Defines stage-specific settings including enabled status, engine selection (can override pipeline default),
 * parallel execution (can override pipeline default), and dialect configurations for RDBMS stages.
 */
public class StageConfig {
    private final PipelineStage stage;
    private final boolean enabled;
    private final Boolean parallel;
    private final TransformationEngine engine;
    private final List<DialectConfig> dialects;

    // Resolved values after inheritance
    private Boolean effectiveParallel;
    private TransformationEngine effectiveEngine;

    private StageConfig(Builder builder) {
        this.stage = builder.stage;
        this.enabled = builder.enabled;
        this.parallel = builder.parallel;
        this.engine = builder.engine;
        this.dialects = builder.dialects != null ? Collections.unmodifiableList(builder.dialects) : Collections.emptyList();
    }

    /**
     * Gets the pipeline stage.
     *
     * @return the pipeline stage
     */
    public PipelineStage getStage() {
        return stage;
    }

    /**
     * Checks if this stage is enabled.
     *
     * @return true if the stage is enabled, false otherwise
     */
    public boolean isEnabled() {
        return enabled;
    }

    /**
     * Gets the parallel execution setting for this stage.
     * <p>
     * If null, the stage inherits the parallel setting from the pipeline configuration.
     *
     * @return the parallel setting, or null to inherit from pipeline
     */
    public Boolean getParallel() {
        return parallel;
    }

    /**
     * Gets the resolved parallel execution setting after inheritance.
     * <p>
     * Returns the stage-specific parallel setting if set, otherwise returns the
     * inherited value from the pipeline. Must call resolveInheritance() first.
     *
     * @return the effective parallel setting
     */
    public boolean isParallel() {
        return effectiveParallel != null ? effectiveParallel : true;
    }

    /**
     * Gets the transformation engine for this stage.
     * <p>
     * If null, the stage inherits the engine from the pipeline configuration.
     *
     * @return the transformation engine, or null to inherit from pipeline
     */
    public TransformationEngine getEngine() {
        return engine;
    }

    /**
     * Gets the resolved transformation engine after inheritance.
     * <p>
     * Returns the stage-specific engine if set, otherwise returns the
     * inherited value from the pipeline. Must call resolveInheritance() first.
     *
     * @return the effective transformation engine
     */
    public TransformationEngine getEffectiveEngine() {
        return effectiveEngine;
    }

    /**
     * Gets the dialect configurations for RDBMS stages.
     * <p>
     * Only applicable for ASM2RDBMS stage. Other stages return an empty list.
     *
     * @return an unmodifiable list of dialect configurations
     */
    public List<DialectConfig> getDialects() {
        return dialects;
    }

    /**
     * Resolves inherited values from the pipeline configuration.
     *
     * @param pipelineEngine the pipeline's default engine
     * @param pipelineParallel the pipeline's default parallel setting
     */
    void resolveInheritance(TransformationEngine pipelineEngine, boolean pipelineParallel) {
        this.effectiveEngine = this.engine != null ? this.engine : pipelineEngine;
        this.effectiveParallel = this.parallel != null ? this.parallel : pipelineParallel;
    }

    /**
     * Creates a new builder for StageConfig.
     *
     * @return a new builder instance
     */
    public static Builder builder() {
        return new Builder();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        StageConfig that = (StageConfig) o;
        return enabled == that.enabled
                && Objects.equals(parallel, that.parallel)
                && stage == that.stage
                && engine == that.engine
                && Objects.equals(dialects, that.dialects);
    }

    @Override
    public int hashCode() {
        return Objects.hash(stage, enabled, parallel, engine, dialects);
    }

    @Override
    public String toString() {
        return "StageConfig{" +
                "stage=" + stage +
                ", enabled=" + enabled +
                ", parallel=" + parallel +
                ", engine=" + engine +
                ", dialects=" + dialects +
                '}';
    }

    /**
     * Builder for StageConfig.
     */
    public static class Builder {
        private PipelineStage stage;
        private boolean enabled = true; // default
        private Boolean parallel;
        private TransformationEngine engine;
        private List<DialectConfig> dialects;

        /**
         * Sets the pipeline stage.
         *
         * @param stage the pipeline stage
         * @return this builder
         */
        public Builder stage(PipelineStage stage) {
            this.stage = stage;
            return this;
        }

        /**
         * Sets whether this stage is enabled.
         *
         * @param enabled true to enable, false to disable
         * @return this builder
         */
        public Builder enabled(boolean enabled) {
            this.enabled = enabled;
            return this;
        }

        /**
         * Sets whether parallel execution is enabled for this stage.
         * <p>
         * If not set, the stage inherits the parallel setting from the pipeline configuration.
         *
         * @param parallel true to enable, false to disable
         * @return this builder
         */
        public Builder parallel(boolean parallel) {
            this.parallel = parallel;
            return this;
        }

        /**
         * Sets the transformation engine for this stage.
         * <p>
         * If not set, the stage inherits the engine from the pipeline configuration.
         *
         * @param engine the transformation engine
         * @return this builder
         */
        public Builder engine(TransformationEngine engine) {
            this.engine = engine;
            return this;
        }

        /**
         * Sets the dialect configurations for RDBMS stages.
         *
         * @param dialects the list of dialect configurations
         * @return this builder
         */
        public Builder dialects(List<DialectConfig> dialects) {
            this.dialects = dialects;
            return this;
        }

        /**
         * Builds the StageConfig instance.
         *
         * @return the configured StageConfig
         */
        public StageConfig build() {
            return new StageConfig(this);
        }
    }
}
