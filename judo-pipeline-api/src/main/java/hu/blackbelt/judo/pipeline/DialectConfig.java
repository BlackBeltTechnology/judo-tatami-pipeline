package hu.blackbelt.judo.pipeline;

import java.util.Objects;

/**
 * Configuration for a single RDBMS dialect.
 * <p>
 * Used in ASM2RDBMS stage configuration to enable/disable specific database dialects.
 */
public class DialectConfig {
    private final String name;
    private final boolean enabled;

    private DialectConfig(Builder builder) {
        this.name = builder.name;
        this.enabled = builder.enabled;
    }

    /**
     * Gets the dialect name.
     *
     * @return the dialect name (e.g., "postgres", "mysql", "oracle")
     */
    public String getName() {
        return name;
    }

    /**
     * Checks if this dialect is enabled.
     *
     * @return true if the dialect is enabled, false otherwise
     */
    public boolean isEnabled() {
        return enabled;
    }

    /**
     * Creates a new builder for DialectConfig.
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
        DialectConfig that = (DialectConfig) o;
        return enabled == that.enabled && Objects.equals(name, that.name);
    }

    @Override
    public int hashCode() {
        return Objects.hash(name, enabled);
    }

    @Override
    public String toString() {
        return "DialectConfig{" +
                "name='" + name + '\'' +
                ", enabled=" + enabled +
                '}';
    }

    /**
     * Builder for DialectConfig.
     */
    public static class Builder {
        private String name;
        private boolean enabled = true; // default

        /**
         * Sets the dialect name.
         *
         * @param name the dialect name
         * @return this builder
         */
        public Builder name(String name) {
            this.name = name;
            return this;
        }

        /**
         * Sets whether this dialect is enabled.
         *
         * @param enabled true to enable, false to disable
         * @return this builder
         */
        public Builder enabled(boolean enabled) {
            this.enabled = enabled;
            return this;
        }

        /**
         * Builds the DialectConfig instance.
         *
         * @return the configured DialectConfig
         */
        public DialectConfig build() {
            return new DialectConfig(this);
        }
    }
}
