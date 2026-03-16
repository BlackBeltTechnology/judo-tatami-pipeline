package hu.blackbelt.judo.pipeline;

import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Result from executing a pipeline.
 * <p>
 * Contains the overall status, execution results for each stage, generator results, and any errors.
 */
public class PipelineResult {
    private final PipelineStatus status;
    private final List<ExecutionResult> executionResults;
    private final List<GeneratorResult> generatorResults;
    private final List<PipelineError> errors;

    private PipelineResult(Builder builder) {
        this.status = builder.status;
        this.executionResults = builder.executionResults != null
                ? Collections.unmodifiableList(builder.executionResults)
                : Collections.emptyList();
        this.generatorResults = builder.generatorResults != null
                ? Collections.unmodifiableList(builder.generatorResults)
                : Collections.emptyList();
        this.errors = builder.errors != null
                ? Collections.unmodifiableList(builder.errors)
                : Collections.emptyList();
    }

    /**
     * Gets the overall pipeline status.
     *
     * @return the pipeline status
     */
    public PipelineStatus getStatus() {
        return status;
    }

    /**
     * Gets the execution results for each pipeline stage.
     *
     * @return an unmodifiable list of execution results
     */
    public List<ExecutionResult> getExecutionResults() {
        return executionResults;
    }

    /**
     * Gets the generator results.
     *
     * @return an unmodifiable list of generator results
     */
    public List<GeneratorResult> getGeneratorResults() {
        return generatorResults;
    }

    /**
     * Gets the list of errors that occurred during pipeline execution.
     *
     * @return an unmodifiable list of errors
     */
    public List<PipelineError> getErrors() {
        return errors;
    }

    /**
     * Checks if the pipeline execution was successful.
     *
     * @return true if status is SUCCESS, false otherwise
     */
    public boolean isSuccess() {
        return status == PipelineStatus.SUCCESS;
    }

    /**
     * Checks if any errors occurred during pipeline execution.
     *
     * @return true if there are errors, false otherwise
     */
    public boolean hasErrors() {
        return !errors.isEmpty();
    }

    /**
     * Creates a new builder for PipelineResult.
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
        PipelineResult that = (PipelineResult) o;
        return status == that.status
                && Objects.equals(executionResults, that.executionResults)
                && Objects.equals(generatorResults, that.generatorResults)
                && Objects.equals(errors, that.errors);
    }

    @Override
    public int hashCode() {
        return Objects.hash(status, executionResults, generatorResults, errors);
    }

    @Override
    public String toString() {
        return "PipelineResult{" +
                "status=" + status +
                ", executionResultCount=" + executionResults.size() +
                ", generatorResultCount=" + generatorResults.size() +
                ", errorCount=" + errors.size() +
                '}';
    }

    /**
     * Builder for PipelineResult.
     */
    public static class Builder {
        private PipelineStatus status;
        private List<ExecutionResult> executionResults;
        private List<GeneratorResult> generatorResults;
        private List<PipelineError> errors;

        /**
         * Sets the overall pipeline status.
         *
         * @param status the pipeline status
         * @return this builder
         */
        public Builder status(PipelineStatus status) {
            this.status = status;
            return this;
        }

        /**
         * Sets the execution results.
         *
         * @param executionResults the list of execution results
         * @return this builder
         */
        public Builder executionResults(List<ExecutionResult> executionResults) {
            this.executionResults = executionResults;
            return this;
        }

        /**
         * Sets the generator results.
         *
         * @param generatorResults the list of generator results
         * @return this builder
         */
        public Builder generatorResults(List<GeneratorResult> generatorResults) {
            this.generatorResults = generatorResults;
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
         * Builds the PipelineResult instance.
         *
         * @return the configured PipelineResult
         */
        public PipelineResult build() {
            return new PipelineResult(this);
        }
    }
}
