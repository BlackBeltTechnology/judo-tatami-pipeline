package hu.blackbelt.judo.pipeline;

import java.util.Objects;

/**
 * Represents an error that occurred during pipeline execution.
 * <p>
 * Contains the error category, message, and optional location information.
 */
public class PipelineError {
    private final ErrorCategory category;
    private final String message;
    private final String location;

    private PipelineError(Builder builder) {
        this.category = builder.category;
        this.message = builder.message;
        this.location = builder.location;
    }

    /**
     * Gets the error category.
     *
     * @return the error category
     */
    public ErrorCategory getCategory() {
        return category;
    }

    /**
     * Gets the error message.
     *
     * @return the error message
     */
    public String getMessage() {
        return message;
    }

    /**
     * Gets the location where the error occurred.
     * <p>
     * Location format depends on error type:
     * <ul>
     *   <li>CONFIG: "file.yaml:line" (e.g., "pipeline.yaml:10")</li>
     *   <li>MODEL: "file.esm:line:column" or model element path</li>
     *   <li>TRANSFORMATION: Stage name (e.g., "ESM2PSM")</li>
     *   <li>GENERATOR: Generator name (e.g., "ESM generator")</li>
     * </ul>
     *
     * @return the error location, or null if not applicable
     */
    public String getLocation() {
        return location;
    }

    /**
     * Creates a new builder for PipelineError.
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
        PipelineError that = (PipelineError) o;
        return category == that.category
                && Objects.equals(message, that.message)
                && Objects.equals(location, that.location);
    }

    @Override
    public int hashCode() {
        return Objects.hash(category, message, location);
    }

    @Override
    public String toString() {
        return "PipelineError{" +
                "category=" + category +
                ", message='" + message + '\'' +
                ", location='" + location + '\'' +
                '}';
    }

    /**
     * Builder for PipelineError.
     */
    public static class Builder {
        private ErrorCategory category;
        private String message;
        private String location;

        /**
         * Sets the error category.
         *
         * @param category the error category
         * @return this builder
         */
        public Builder category(ErrorCategory category) {
            this.category = category;
            return this;
        }

        /**
         * Sets the error message.
         *
         * @param message the error message
         * @return this builder
         */
        public Builder message(String message) {
            this.message = message;
            return this;
        }

        /**
         * Sets the error location.
         *
         * @param location the error location
         * @return this builder
         */
        public Builder location(String location) {
            this.location = location;
            return this;
        }

        /**
         * Builds the PipelineError instance.
         *
         * @return the configured PipelineError
         */
        public PipelineError build() {
            return new PipelineError(this);
        }
    }
}
