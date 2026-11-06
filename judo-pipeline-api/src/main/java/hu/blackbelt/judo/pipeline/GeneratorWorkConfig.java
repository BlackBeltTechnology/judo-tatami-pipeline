package hu.blackbelt.judo.pipeline;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Configuration for a generator Work class inside the pipeline workflow.
 * <p>
 * Defines which generator engine to use, which stage it depends on (for parallel scheduling),
 * template URIs, target directory, and template parameters.
 * <p>
 * Translated from {@link GeneratorConfig} by the config translator and consumed by
 * {@code GeneratorWork} in the workflow pipeline.
 */
public class GeneratorWorkConfig {

    private final String name;
    private final String engine;
    private final String type;
    private final String after;
    private final List<String> uris;
    private final String targetDirectory;
    private final Map<String, String> templateParameters;

    private GeneratorWorkConfig(Builder builder) {
        this.name = builder.name;
        this.engine = builder.engine;
        this.type = builder.type;
        this.after = builder.after;
        this.uris = builder.uris != null ? Collections.unmodifiableList(builder.uris) : Collections.emptyList();
        this.targetDirectory = builder.targetDirectory;
        this.templateParameters = builder.templateParameters != null
                ? Collections.unmodifiableMap(builder.templateParameters) : Collections.emptyMap();
    }

    /** Optional name for logging/metrics. */
    public String getName() { return name; }

    /** Generator engine type: "psm", "esm", "ui". */
    public String getEngine() { return engine; }

    /** Descriptor name in the template JAR (e.g., "psm-sdk-core"). */
    public String getType() { return type; }

    /** Stage dependency — generator runs after this stage completes. Null = earliest phase. */
    public String getAfter() { return after; }

    /** Template URIs (file paths or mvn: coordinates). */
    public List<String> getUris() { return uris; }

    /** Target directory for generated files. */
    public String getTargetDirectory() { return targetDirectory; }

    /** Template parameters passed to the generator engine as extra context variables. */
    public Map<String, String> getTemplateParameters() { return templateParameters; }

    public static Builder builder() { return new Builder(); }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        GeneratorWorkConfig that = (GeneratorWorkConfig) o;
        return Objects.equals(name, that.name) && Objects.equals(engine, that.engine)
                && Objects.equals(type, that.type) && Objects.equals(after, that.after)
                && Objects.equals(uris, that.uris) && Objects.equals(targetDirectory, that.targetDirectory)
                && Objects.equals(templateParameters, that.templateParameters);
    }

    @Override
    public int hashCode() {
        return Objects.hash(name, engine, type, after, uris, targetDirectory, templateParameters);
    }

    @Override
    public String toString() {
        return "GeneratorWorkConfig{name='" + name + "', engine='" + engine + "', type='" + type
                + "', after='" + after + "'}";
    }

    public static class Builder {
        private String name;
        private String engine;
        private String type;
        private String after;
        private List<String> uris;
        private String targetDirectory;
        private Map<String, String> templateParameters;

        public Builder name(String name) { this.name = name; return this; }
        public Builder engine(String engine) { this.engine = engine; return this; }
        public Builder type(String type) { this.type = type; return this; }
        public Builder after(String after) { this.after = after; return this; }
        public Builder uris(List<String> uris) { this.uris = uris; return this; }
        public Builder targetDirectory(String targetDirectory) { this.targetDirectory = targetDirectory; return this; }
        public Builder templateParameters(Map<String, String> templateParameters) { this.templateParameters = templateParameters; return this; }
        public GeneratorWorkConfig build() { return new GeneratorWorkConfig(this); }
    }
}
