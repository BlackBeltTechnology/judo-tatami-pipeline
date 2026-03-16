package hu.blackbelt.judo.pipeline;

import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Result from executing a single pipeline transformation stage.
 * <p>
 * Contains the stage, engine used, status, metrics, and any errors that occurred.
 */
public class ExecutionResult {
    private final PipelineStage stage;
    private final TransformationEngine engine;
    private final PipelineStatus status;
    private final ExecutionMetrics metrics;
    private final List<PipelineError> errors;

    private ExecutionResult(Builder builder) {
        this.stage = builder.stage;
        this.engine = builder.engine;
        this.status = builder.status;
        this.metrics = builder.metrics;
        this.errors = builder.errors != null
                ? Collections.unmodifiableList(builder.errors)
                : Collections.emptyList();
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
     * Gets the transformation engine used.
     *
     * @return the transformation engine
     */
    public TransformationEngine getEngine() {
        return engine;
    }

    /**
     * Gets the execution status.
     *
     * @return the execution status
     */
    public PipelineStatus getStatus() {
        return status;
    }

    /**
     * Gets the execution metrics.
     *
     * @return the metrics, or null if not available
     */
    public ExecutionMetrics getMetrics() {
        return metrics;
    }

    /**
     * Gets the list of errors that occurred.
     *
     * @return an unmodifiable list of errors
     */
    public List<PipelineError> getErrors() {
        return errors;
    }

    /**
     * Checks if execution was successful.
     *
     * @return true if status is SUCCESS, false otherwise
     */
    public boolean isSuccess() {
        return status == PipelineStatus.SUCCESS;
    }

    /**
     * Creates a new builder for ExecutionResult.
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
        ExecutionResult that = (ExecutionResult) o;
        return stage == that.stage
                && engine == that.engine
                && status == that.status
                && Objects.equals(metrics, that.metrics)
                && Objects.equals(errors, that.errors);
    }

    @Override
    public int hashCode() {
        return Objects.hash(stage, engine, status, metrics, errors);
    }

    @Override
    public String toString() {
        return "ExecutionResult{" +
                "stage=" + stage +
                ", engine=" + engine +
                ", status=" + status +
                ", metrics=" + metrics +
                ", errorCount=" + errors.size() +
                '}';
    }

    /**
     * Builder for ExecutionResult.
     */
    public static class Builder {
        private PipelineStage stage;
        private TransformationEngine engine;
        private PipelineStatus status;
        private ExecutionMetrics metrics;
        private List<PipelineError> errors;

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
         * Sets the transformation engine.
         *
         * @param engine the transformation engine
         * @return this builder
         */
        public Builder engine(TransformationEngine engine) {
            this.engine = engine;
            return this;
        }

        /**
         * Sets the execution status.
         *
         * @param status the execution status
         * @return this builder
         */
        public Builder status(PipelineStatus status) {
            this.status = status;
            return this;
        }

        /**
         * Sets the execution metrics.
         *
         * @param metrics the execution metrics
         * @return this builder
         */
        public Builder metrics(ExecutionMetrics metrics) {
            this.metrics = metrics;
            return this;
        }

        /**
         * Sets the list of errors.
         *
         * @param errors the list of errors
         * @return this builder
         */
        public Builder errors(List<PipelineError> errors) {
            this.errors = errors;
            return this;
        }

        /**
         * Builds the ExecutionResult instance.
         *
         * @return the configured ExecutionResult
         */
        public ExecutionResult build() {
            return new ExecutionResult(this);
        }
    }
}
