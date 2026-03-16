package hu.blackbelt.judo.pipeline;

import java.util.Objects;

/**
 * Metrics collected during pipeline execution.
 * <p>
 * Contains execution time and memory usage information.
 */
public class ExecutionMetrics {
    private final long executionTimeMs;
    private final int peakMemoryMb;

    private ExecutionMetrics(Builder builder) {
        this.executionTimeMs = builder.executionTimeMs;
        this.peakMemoryMb = builder.peakMemoryMb;
    }

    /**
     * Gets the execution time in milliseconds.
     *
     * @return the execution time in milliseconds
     */
    public long getExecutionTimeMs() {
        return executionTimeMs;
    }

    /**
     * Gets the peak memory usage in megabytes.
     *
     * @return the peak memory usage in MB
     */
    public int getPeakMemoryMb() {
        return peakMemoryMb;
    }

    /**
     * Creates a new builder for ExecutionMetrics.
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
        ExecutionMetrics that = (ExecutionMetrics) o;
        return executionTimeMs == that.executionTimeMs
                && peakMemoryMb == that.peakMemoryMb;
    }

    @Override
    public int hashCode() {
        return Objects.hash(executionTimeMs, peakMemoryMb);
    }

    @Override
    public String toString() {
        return "ExecutionMetrics{" +
                "executionTimeMs=" + executionTimeMs +
                ", peakMemoryMb=" + peakMemoryMb +
                '}';
    }

    /**
     * Builder for ExecutionMetrics.
     */
    public static class Builder {
        private long executionTimeMs;
        private int peakMemoryMb;

        /**
         * Sets the execution time in milliseconds.
         *
         * @param executionTimeMs the execution time
         * @return this builder
         */
        public Builder executionTimeMs(long executionTimeMs) {
            this.executionTimeMs = executionTimeMs;
            return this;
        }

        /**
         * Sets the peak memory usage in megabytes.
         *
         * @param peakMemoryMb the peak memory usage
         * @return this builder
         */
        public Builder peakMemoryMb(int peakMemoryMb) {
            this.peakMemoryMb = peakMemoryMb;
            return this;
        }

        /**
         * Builds the ExecutionMetrics instance.
         *
         * @return the configured ExecutionMetrics
         */
        public ExecutionMetrics build() {
            return new ExecutionMetrics(this);
        }
    }
}
