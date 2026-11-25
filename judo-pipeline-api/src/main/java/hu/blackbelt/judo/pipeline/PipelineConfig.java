package hu.blackbelt.judo.pipeline;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * Main pipeline configuration.
 * <p>
 * Defines the transformation engine, parallel execution setting, and all stage/generator configurations.
 */
public class PipelineConfig {
    private final TransformationEngine engine;
    private final boolean parallel;
    private final List<StageConfig> stages;
    private final List<GeneratorConfig> generators;
    private final ValidationConfig validation;
    private final MetricsConfig metrics;
    private final Map<String, String> properties;
    private final String modelVersion;

    private PipelineConfig(Builder builder) {
        this.engine = builder.engine;
        this.parallel = builder.parallel;
        this.stages = builder.stages != null ? Collections.unmodifiableList(builder.stages) : Collections.emptyList();
        this.generators = builder.generators != null ? Collections.unmodifiableList(builder.generators) : Collections.emptyList();
        this.validation = builder.validation;
        this.metrics = builder.metrics;
        this.properties = builder.properties != null ? Collections.unmodifiableMap(builder.properties) : Collections.emptyMap();
        this.modelVersion = builder.modelVersion;
    }

    /**
     * Gets the default transformation engine for the pipeline.
     *
     * @return the transformation engine
     */
    public TransformationEngine getEngine() {
        return engine;
    }

    /**
     * Checks if parallel execution is enabled.
     *
     * @return true if parallel execution is enabled, false otherwise
     */
    public boolean isParallel() {
        return parallel;
    }

    /**
     * Gets the list of stage configurations.
     *
     * @return an unmodifiable list of stage configurations
     */
    public List<StageConfig> getStages() {
        return stages;
    }

    /**
     * Gets a stage configuration by name.
     * <p>
     * The name is case-insensitive and matches the stage's enum name (e.g., "esm2psm", "ESM2PSM").
     *
     * @param name the stage name
     * @return the stage configuration, or null if not found
     */
    public StageConfig getStage(String name) {
        return stages.stream()
                .filter(sc -> sc.getStage().name().equalsIgnoreCase(name))
                .findFirst()
                .orElse(null);
    }

    /**
     * Gets the list of generator configurations.
     *
     * @return an unmodifiable list of generator configurations
     */
    public List<GeneratorConfig> getGenerators() {
        return generators;
    }

    /**
     * Gets the validation configuration.
     *
     * @return the validation configuration, or null if not set
     */
    public ValidationConfig getValidation() {
        return validation;
    }

    /**
     * Gets the metrics configuration.
     *
     * @return the metrics configuration, or null if not set
     */
    public MetricsConfig getMetrics() {
        return metrics;
    }

    /**
     * Gets the custom properties map.
     *
     * @return an unmodifiable map of custom properties
     */
    public Map<String, String> getProperties() {
        return properties;
    }

    /**
     * Gets the configured model version (raw, not normalized).
     *
     * @return the model version, or null if not set
     */
    public String getModelVersion() {
        return modelVersion;
    }

    /**
     * Resolves inherited values for all stages and generators.
     * <p>
     * This method propagates pipeline-level settings (engine, parallel) to
     * stages that don't have explicit overrides, and sets default values
     * for optional generator fields.
     * <p>
     * This method should be called after loading configuration and before
     * executing the pipeline.
     */
    public void resolveInheritance() {
        TransformationEngine defaultEngine = this.engine != null ? this.engine : TransformationEngine.ZETA;

        // Resolve stage inheritance
        for (StageConfig stage : stages) {
            stage.resolveInheritance(defaultEngine, this.parallel);
        }

        // Resolve generator defaults
        for (GeneratorConfig generator : generators) {
            generator.resolveDefaults();
        }
    }

    /**
     * Creates a new builder for PipelineConfig.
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
        PipelineConfig that = (PipelineConfig) o;
        return parallel == that.parallel
                && engine == that.engine
                && Objects.equals(stages, that.stages)
                && Objects.equals(generators, that.generators)
                && Objects.equals(validation, that.validation)
                && Objects.equals(metrics, that.metrics)
                && Objects.equals(properties, that.properties)
                && Objects.equals(modelVersion, that.modelVersion);
    }

    @Override
    public int hashCode() {
        return Objects.hash(engine, parallel, stages, generators, validation, metrics, properties, modelVersion);
    }

    @Override
    public String toString() {
        return "PipelineConfig{" +
                "engine=" + engine +
                ", parallel=" + parallel +
                ", stages=" + stages +
                ", generators=" + generators +
                ", validation=" + validation +
                ", metrics=" + metrics +
                ", properties=" + properties +
                ", modelVersion=" + modelVersion +
                '}';
    }

    /**
     * Builder for PipelineConfig.
     */
    public static class Builder {
        private TransformationEngine engine;
        private boolean parallel = true; // default
        private List<StageConfig> stages;
        private List<GeneratorConfig> generators;
        private ValidationConfig validation;
        private MetricsConfig metrics;
        private Map<String, String> properties;
        private String modelVersion;

        /**
         * Sets the default transformation engine.
         *
         * @param engine the transformation engine
         * @return this builder
         */
        public Builder engine(TransformationEngine engine) {
            this.engine = engine;
            return this;
        }

        /**
         * Sets whether parallel execution is enabled.
         *
         * @param parallel true to enable, false to disable
         * @return this builder
         */
        public Builder parallel(boolean parallel) {
            this.parallel = parallel;
            return this;
        }

        /**
         * Sets the stage configurations.
         *
         * @param stages the list of stage configurations
         * @return this builder
         */
        public Builder stages(List<StageConfig> stages) {
            this.stages = stages;
            return this;
        }

        /**
         * Sets the generator configurations.
         *
         * @param generators the list of generator configurations
         * @return this builder
         */
        public Builder generators(List<GeneratorConfig> generators) {
            this.generators = generators;
            return this;
        }

        /**
         * Sets the validation configuration.
         *
         * @param validation the validation configuration
         * @return this builder
         */
        public Builder validation(ValidationConfig validation) {
            this.validation = validation;
            return this;
        }

        /**
         * Sets the metrics configuration.
         *
         * @param metrics the metrics configuration
         * @return this builder
         */
        public Builder metrics(MetricsConfig metrics) {
            this.metrics = metrics;
            return this;
        }

        /**
         * Sets custom properties.
         *
         * @param properties the custom properties map
         * @return this builder
         */
        public Builder properties(Map<String, String> properties) {
            this.properties = properties;
            return this;
        }

        /**
         * Sets the model version (raw, not normalized; null or blank means unset).
         *
         * @param modelVersion the model version
         * @return this builder
         */
        public Builder modelVersion(String modelVersion) {
            this.modelVersion = modelVersion;
            return this;
        }

        /**
         * Builds the PipelineConfig instance.
         *
         * @return the configured PipelineConfig
         */
        public PipelineConfig build() {
            return new PipelineConfig(this);
        }
    }
}
