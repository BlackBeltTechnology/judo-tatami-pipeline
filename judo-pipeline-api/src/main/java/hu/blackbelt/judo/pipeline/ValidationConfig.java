package hu.blackbelt.judo.pipeline;

import java.util.Objects;

/**
 * Configuration for model validation.
 * <p>
 * Defines which validation framework to use (Zeta or EVL) and whether validation is enabled.
 */
public class ValidationConfig {
    private final String framework;
    private final boolean enabled;

    private ValidationConfig(Builder builder) {
        this.framework = builder.framework;
        this.enabled = builder.enabled;
    }

    /**
     * Gets the validation framework name.
     *
     * @return the framework name ("zeta" or "evl")
     */
    public String getFramework() {
        return framework;
    }

    /**
     * Checks if validation is enabled.
     *
     * @return true if validation is enabled, false otherwise
     */
    public boolean isEnabled() {
        return enabled;
    }

    /**
     * Creates a new builder for ValidationConfig.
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
        ValidationConfig that = (ValidationConfig) o;
        return enabled == that.enabled && Objects.equals(framework, that.framework);
    }

    @Override
    public int hashCode() {
        return Objects.hash(framework, enabled);
    }

    @Override
    public String toString() {
        return "ValidationConfig{" +
                "framework='" + framework + '\'' +
                ", enabled=" + enabled +
                '}';
    }

    /**
     * Builder for ValidationConfig.
     */
    public static class Builder {
        private String framework;
        private boolean enabled = true; // default

        /**
         * Sets the validation framework.
         *
         * @param framework the framework name ("zeta" or "evl")
         * @return this builder
         */
        public Builder framework(String framework) {
            this.framework = framework;
            return this;
        }

        /**
         * Sets whether validation is enabled.
         *
         * @param enabled true to enable, false to disable
         * @return this builder
         */
        public Builder enabled(boolean enabled) {
            this.enabled = enabled;
            return this;
        }

        /**
         * Builds the ValidationConfig instance.
         *
         * @return the configured ValidationConfig
         */
        public ValidationConfig build() {
            return new ValidationConfig(this);
        }
    }
}
