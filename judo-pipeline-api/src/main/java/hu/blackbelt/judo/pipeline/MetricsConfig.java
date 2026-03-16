package hu.blackbelt.judo.pipeline;

import java.util.Objects;

/**
 * Configuration for metrics collection.
 * <p>
 * Defines whether metrics collection is enabled and where to output the results.
 */
public class MetricsConfig {
    private final boolean enabled;
    private final String output;

    private MetricsConfig(Builder builder) {
        this.enabled = builder.enabled;
        this.output = builder.output;
    }

    /**
     * Checks if metrics collection is enabled.
     *
     * @return true if metrics collection is enabled, false otherwise
     */
    public boolean isEnabled() {
        return enabled;
    }

    /**
     * Gets the output file path for metrics.
     *
     * @return the output file path (default: "target/metrics.json")
     */
    public String getOutput() {
        return output;
    }

    /**
     * Creates a new builder for MetricsConfig.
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
        MetricsConfig that = (MetricsConfig) o;
        return enabled == that.enabled && Objects.equals(output, that.output);
    }

    @Override
    public int hashCode() {
        return Objects.hash(enabled, output);
    }

    @Override
    public String toString() {
        return "MetricsConfig{" +
                "enabled=" + enabled +
                ", output='" + output + '\'' +
                '}';
    }

    /**
     * Builder for MetricsConfig.
     */
    public static class Builder {
        private boolean enabled = false; // default
        private String output = "target/metrics.json"; // default

        /**
         * Sets whether metrics collection is enabled.
         *
         * @param enabled true to enable, false to disable
         * @return this builder
         */
        public Builder enabled(boolean enabled) {
            this.enabled = enabled;
            return this;
        }

        /**
         * Sets the output file path for metrics.
         *
         * @param output the output file path
         * @return this builder
         */
        public Builder output(String output) {
            this.output = output;
            return this;
        }

        /**
         * Builds the MetricsConfig instance.
         *
         * @return the configured MetricsConfig
         */
        public MetricsConfig build() {
            return new MetricsConfig(this);
        }
    }
}
