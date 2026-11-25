package hu.blackbelt.judo.pipeline;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Configuration for a generator Work class inside the pipeline workflow.
 * <p>
 * Defines which generator engine to use, which stage it depends on (for parallel scheduling),
 * template URIs, target directory, and template parameters, plus the D6 settings (class path, actor/application
 * filters, helpers, variable precedence, ...).
 * <p>
 * Translated from {@link GeneratorConfig} by the config translator and consumed by
 * {@code GeneratorWork} in the workflow pipeline.
 */
public class GeneratorWorkConfig {

    /** The effective legacy order of the template variable sources, used when {@code variablePrecedence} is empty. */
    public static final List<String> DEFAULT_VARIABLE_PRECEDENCE = Collections.unmodifiableList(Arrays.asList(
            "projectProperties", "templateVariables", "propertiesFiles", "environmentVariables"));

    private final String name;
    private final String engine;
    private final String type;
    private final String after;
    private final List<String> uris;
    private final List<String> classpath;
    private final String targetDirectory;
    private final Map<String, String> templateParameters;
    private final List<String> actors;
    private final List<String> applications;
    private final List<String> helpers;
    private final String contextAccessor;
    private final boolean scanDependencies;
    private final List<String> scanPackages;
    private final boolean validateChecksum;
    private final List<String> variablePrecedence;
    private final List<String> parameterFiles;
    private final boolean enabled;

    private GeneratorWorkConfig(Builder builder) {
        this.name = builder.name;
        this.engine = builder.engine;
        this.type = builder.type;
        this.after = builder.after;
        this.uris = immutable(builder.uris);
        this.classpath = immutable(builder.classpath);
        this.targetDirectory = builder.targetDirectory;
        this.templateParameters = builder.templateParameters != null
                ? Collections.unmodifiableMap(builder.templateParameters) : Collections.emptyMap();
        this.actors = immutable(builder.actors);
        this.applications = immutable(builder.applications);
        this.helpers = immutable(builder.helpers);
        this.contextAccessor = builder.contextAccessor;
        this.scanDependencies = builder.scanDependencies;
        this.scanPackages = immutable(builder.scanPackages);
        this.validateChecksum = builder.validateChecksum;
        this.variablePrecedence = immutable(builder.variablePrecedence);
        this.parameterFiles = immutable(builder.parameterFiles);
        this.enabled = builder.enabled;
    }

    private static List<String> immutable(List<String> list) {
        return list != null ? Collections.unmodifiableList(list) : Collections.emptyList();
    }

    /** Name for logging/metrics; unique within one pipeline run. */
    public String getName() { return name; }

    /** Generator engine type: "psm", "esm", "ui". */
    public String getEngine() { return engine; }

    /** Descriptor name in the template JAR (e.g., "psm-sdk-core"). */
    public String getType() { return type; }

    /** Stage dependency — generator runs after this stage completes. Null = the engine default. */
    public String getAfter() { return after; }

    /** Template URIs (file paths or mvn: coordinates); a later one overrides an earlier one. */
    public List<String> getUris() { return uris; }

    /** Extra {@code mvn:} artifacts added to the generator's own class loader. */
    public List<String> getClasspath() { return classpath; }

    /** Target directory for generated files. */
    public String getTargetDirectory() { return targetDirectory; }

    /** Template parameters passed to the generator engine as extra context variables. */
    public Map<String, String> getTemplateParameters() { return templateParameters; }

    /** Actor types ({@code ns::Name}) to generate for; empty = all. */
    public List<String> getActors() { return actors; }

    /** Applications (fully qualified names) to generate for; empty = all. */
    public List<String> getApplications() { return applications; }

    /** Explicit helper class names. */
    public List<String> getHelpers() { return helpers; }

    /** Explicit context accessor class name; null = scan. */
    public String getContextAccessor() { return contextAccessor; }

    /** Whether the helper/context accessor scan includes the dependencies of the template archives (default true). */
    public boolean isScanDependencies() { return scanDependencies; }

    /** Packages the helper scan is limited to; empty = no limit. */
    public List<String> getScanPackages() { return scanPackages; }

    /** Whether the checksum file protects hand-edited generated files (default true). */
    public boolean isValidateChecksum() { return validateChecksum; }

    /** Order of the template variable sources; empty = {@link #DEFAULT_VARIABLE_PRECEDENCE}. */
    public List<String> getVariablePrecedence() { return variablePrecedence; }

    /** Property files merged into the template variables. */
    public List<String> getParameterFiles() { return parameterFiles; }

    /** Whether the generator runs (default true). */
    public boolean isEnabled() { return enabled; }

    public static Builder builder() { return new Builder(); }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        GeneratorWorkConfig that = (GeneratorWorkConfig) o;
        return scanDependencies == that.scanDependencies && validateChecksum == that.validateChecksum
                && enabled == that.enabled
                && Objects.equals(name, that.name) && Objects.equals(engine, that.engine)
                && Objects.equals(type, that.type) && Objects.equals(after, that.after)
                && Objects.equals(uris, that.uris) && Objects.equals(classpath, that.classpath)
                && Objects.equals(targetDirectory, that.targetDirectory)
                && Objects.equals(templateParameters, that.templateParameters)
                && Objects.equals(actors, that.actors) && Objects.equals(applications, that.applications)
                && Objects.equals(helpers, that.helpers) && Objects.equals(contextAccessor, that.contextAccessor)
                && Objects.equals(scanPackages, that.scanPackages)
                && Objects.equals(variablePrecedence, that.variablePrecedence)
                && Objects.equals(parameterFiles, that.parameterFiles);
    }

    @Override
    public int hashCode() {
        return Objects.hash(name, engine, type, after, uris, classpath, targetDirectory, templateParameters, actors,
                applications, helpers, contextAccessor, scanDependencies, scanPackages, validateChecksum,
                variablePrecedence, parameterFiles, enabled);
    }

    @Override
    public String toString() {
        return "GeneratorWorkConfig{name='" + name + "', engine='" + engine + "', type='" + type
                + "', after='" + after + "', enabled=" + enabled + "}";
    }

    public static class Builder {
        private String name;
        private String engine;
        private String type;
        private String after;
        private List<String> uris;
        private List<String> classpath;
        private String targetDirectory;
        private Map<String, String> templateParameters;
        private List<String> actors;
        private List<String> applications;
        private List<String> helpers;
        private String contextAccessor;
        private boolean scanDependencies = true;
        private List<String> scanPackages;
        private boolean validateChecksum = true;
        private List<String> variablePrecedence;
        private List<String> parameterFiles;
        private boolean enabled = true;

        public Builder name(String name) { this.name = name; return this; }
        public Builder engine(String engine) { this.engine = engine; return this; }
        public Builder type(String type) { this.type = type; return this; }
        public Builder after(String after) { this.after = after; return this; }
        public Builder uris(List<String> uris) { this.uris = uris; return this; }
        public Builder classpath(List<String> classpath) { this.classpath = classpath; return this; }
        public Builder targetDirectory(String targetDirectory) { this.targetDirectory = targetDirectory; return this; }
        public Builder templateParameters(Map<String, String> templateParameters) { this.templateParameters = templateParameters; return this; }
        public Builder actors(List<String> actors) { this.actors = actors; return this; }
        public Builder applications(List<String> applications) { this.applications = applications; return this; }
        public Builder helpers(List<String> helpers) { this.helpers = helpers; return this; }
        public Builder contextAccessor(String contextAccessor) { this.contextAccessor = contextAccessor; return this; }
        public Builder scanDependencies(boolean scanDependencies) { this.scanDependencies = scanDependencies; return this; }
        public Builder scanPackages(List<String> scanPackages) { this.scanPackages = scanPackages; return this; }
        public Builder validateChecksum(boolean validateChecksum) { this.validateChecksum = validateChecksum; return this; }
        public Builder variablePrecedence(List<String> variablePrecedence) { this.variablePrecedence = variablePrecedence; return this; }
        public Builder parameterFiles(List<String> parameterFiles) { this.parameterFiles = parameterFiles; return this; }
        public Builder enabled(boolean enabled) { this.enabled = enabled; return this; }
        public GeneratorWorkConfig build() { return new GeneratorWorkConfig(this); }
    }
}
