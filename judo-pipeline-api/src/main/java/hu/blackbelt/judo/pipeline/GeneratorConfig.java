package hu.blackbelt.judo.pipeline;

import java.util.Collections;
import java.util.Map;
import java.util.Objects;

/**
 * Configuration for a code generator.
 * <p>
 * Defines generator parameters including engine type, template, discriminator expression,
 * target directory, and additional custom configuration.
 */
public class GeneratorConfig {
    /** Default target directory for generated files */
    public static final String DEFAULT_TARGET_DIRECTORY = "target/generated-sources";

    private final String engine;
    private final String template;
    private final String discriminator;
    private final String targetDirectory;
    private final Map<String, Object> config;

    // Resolved value after defaults applied
    private String effectiveTargetDirectory;

    private GeneratorConfig(Builder builder) {
        this.engine = builder.engine;
        this.template = builder.template;
        this.discriminator = builder.discriminator;
        this.targetDirectory = builder.targetDirectory;
        this.config = builder.config != null ? Collections.unmodifiableMap(builder.config) : Collections.emptyMap();
    }

    /**
     * Gets the generator engine type.
     *
     * @return the engine type (e.g., "esm", "psm", "jsl", "ui")
     */
    public String getEngine() {
        return engine;
    }

    /**
     * Gets the template name.
     *
     * @return the template name (e.g., "judo-esm-fullstack-project-template")
     */
    public String getTemplate() {
        return template;
    }

    /**
     * Gets the discriminator expression for filtering elements.
     *
     * @return the discriminator expression, or null if no discriminator
     */
    public String getDiscriminator() {
        return discriminator;
    }

    /**
     * Gets the target directory for generated files.
     * <p>
     * Returns the resolved target directory after defaults have been applied.
     * If no target directory was specified, returns the default "target/generated-sources".
     *
     * @return the target directory path (supports property expansion like ${project.basedir})
     */
    public String getTargetDirectory() {
        return effectiveTargetDirectory != null ? effectiveTargetDirectory : targetDirectory;
    }

    /**
     * Gets the additional custom configuration.
     *
     * @return an unmodifiable map of custom configuration parameters
     */
    public Map<String, Object> getConfig() {
        return config;
    }

    /**
     * Resolves default values for optional fields.
     * <p>
     * Called by PipelineConfig.resolveInheritance() to set default values.
     */
    void resolveDefaults() {
        this.effectiveTargetDirectory = this.targetDirectory != null
            ? this.targetDirectory
            : DEFAULT_TARGET_DIRECTORY;
    }

    /**
     * Creates a new builder for GeneratorConfig.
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
        GeneratorConfig that = (GeneratorConfig) o;
        return Objects.equals(engine, that.engine)
                && Objects.equals(template, that.template)
                && Objects.equals(discriminator, that.discriminator)
                && Objects.equals(targetDirectory, that.targetDirectory)
                && Objects.equals(config, that.config);
    }

    @Override
    public int hashCode() {
        return Objects.hash(engine, template, discriminator, targetDirectory, config);
    }

    @Override
    public String toString() {
        return "GeneratorConfig{" +
                "engine='" + engine + '\'' +
                ", template='" + template + '\'' +
                ", discriminator='" + discriminator + '\'' +
                ", targetDirectory='" + targetDirectory + '\'' +
                ", config=" + config +
                '}';
    }

    /**
     * Builder for GeneratorConfig.
     */
    public static class Builder {
        private String engine;
        private String template;
        private String discriminator;
        private String targetDirectory;
        private Map<String, Object> config;

        /**
         * Sets the generator engine type.
         *
         * @param engine the engine type
         * @return this builder
         */
        public Builder engine(String engine) {
            this.engine = engine;
            return this;
        }

        /**
         * Sets the template name.
         *
         * @param template the template name
         * @return this builder
         */
        public Builder template(String template) {
            this.template = template;
            return this;
        }

        /**
         * Sets the discriminator expression.
         *
         * @param discriminator the discriminator expression
         * @return this builder
         */
        public Builder discriminator(String discriminator) {
            this.discriminator = discriminator;
            return this;
        }

        /**
         * Sets the target directory for generated files.
         *
         * @param targetDirectory the target directory path
         * @return this builder
         */
        public Builder targetDirectory(String targetDirectory) {
            this.targetDirectory = targetDirectory;
            return this;
        }

        /**
         * Sets the additional custom configuration.
         *
         * @param config the custom configuration map
         * @return this builder
         */
        public Builder config(Map<String, Object> config) {
            this.config = config;
            return this;
        }

        /**
         * Builds the GeneratorConfig instance.
         *
         * @return the configured GeneratorConfig
         */
        public GeneratorConfig build() {
            return new GeneratorConfig(this);
        }
    }
}
