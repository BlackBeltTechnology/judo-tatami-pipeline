package hu.blackbelt.judo.pipeline;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Configuration of one entry of the {@code generators:} block.
 * <p>
 * Top-level keys: {@code name}, {@code engine}, {@code type}, {@code uris}, {@code classpath}, {@code after},
 * {@code targetDirectory}, {@code templateParameters}, {@code actors}, {@code applications}, {@code helpers},
 * {@code contextAccessor}, {@code scanDependencies}, {@code scanPackages}, {@code validateChecksum},
 * {@code variablePrecedence}, {@code parameterFiles}, {@code enabled}. The legacy {@code template} and
 * {@code discriminator} keys are still read (so that {@code ConfigValidator} can report them) but are not used.
 * <p>
 * The same keys under the entry's {@code config:} map are a <b>fallback</b>: every getter of a D6 key returns the
 * top-level value when it is set, otherwise the value of the {@code config:} map, otherwise the default
 * ({@code null} / empty / documented boolean default). So every consumer ({@code ConfigValidator},
 * {@code ConfigTranslator}, the mojos) sees the same effective value.
 * See change: yaml-pipeline-generators.
 */
public class GeneratorConfig {
    /** Default target directory for generated files */
    public static final String DEFAULT_TARGET_DIRECTORY = "target/generated-sources";

    private final String name;
    private final String engine;
    private final String type;
    private final String template;
    private final String discriminator;
    private final List<String> uris;
    private final List<String> classpath;
    private final String after;
    private final String targetDirectory;
    private final Map<String, String> templateParameters;
    private final List<String> actors;
    private final List<String> applications;
    private final List<String> helpers;
    private final String contextAccessor;
    private final Boolean scanDependencies;
    private final List<String> scanPackages;
    private final Boolean validateChecksum;
    private final List<String> variablePrecedence;
    private final List<String> parameterFiles;
    private final Boolean enabled;
    private final Map<String, Object> config;

    // Resolved value after defaults applied
    private String effectiveTargetDirectory;

    private GeneratorConfig(Builder builder) {
        this.name = builder.name;
        this.engine = builder.engine;
        this.type = builder.type;
        this.template = builder.template;
        this.discriminator = builder.discriminator;
        this.uris = copyList(builder.uris);
        this.classpath = copyList(builder.classpath);
        this.after = builder.after;
        this.targetDirectory = builder.targetDirectory;
        this.templateParameters = builder.templateParameters != null
                ? Collections.unmodifiableMap(new LinkedHashMap<>(builder.templateParameters)) : null;
        this.actors = copyList(builder.actors);
        this.applications = copyList(builder.applications);
        this.helpers = copyList(builder.helpers);
        this.contextAccessor = builder.contextAccessor;
        this.scanDependencies = builder.scanDependencies;
        this.scanPackages = copyList(builder.scanPackages);
        this.validateChecksum = builder.validateChecksum;
        this.variablePrecedence = copyList(builder.variablePrecedence);
        this.parameterFiles = copyList(builder.parameterFiles);
        this.enabled = builder.enabled;
        this.config = builder.config != null ? Collections.unmodifiableMap(builder.config) : Collections.emptyMap();
    }

    private static List<String> copyList(List<String> list) {
        return list != null ? Collections.unmodifiableList(new ArrayList<>(list)) : null;
    }

    /**
     * Gets the generator name.
     *
     * @return the explicit name (top-level, else {@code config:}), or null when unnamed (the translator derives
     *         {@code <engine>-<type>})
     */
    public String getName() {
        return name != null ? name : configString("name");
    }

    /**
     * Gets the generator engine type.
     *
     * @return the engine type: {@code psm}, {@code esm} or {@code ui}
     */
    public String getEngine() {
        return engine != null ? engine : configString("engine");
    }

    /**
     * Gets the descriptor name in the template archive (e.g. {@code psm-sdk-core}).
     *
     * @return the type (top-level, else {@code config:}), or null
     */
    public String getType() {
        return type != null ? type : configString("type");
    }

    /**
     * Gets the legacy template name.
     *
     * @return the legacy {@code template} value; no longer enough for a generator ({@code ConfigValidator} asks for
     *         {@code engine}, {@code type} and {@code uris})
     */
    public String getTemplate() {
        return template;
    }

    /**
     * Gets the legacy discriminator expression.
     *
     * @return the discriminator expression, or null; a non-null value is rejected by {@code ConfigValidator}
     *         (use {@code actors} / {@code applications})
     */
    public String getDiscriminator() {
        return discriminator;
    }

    /**
     * Gets the ordered template URIs (a later one overrides an earlier one).
     *
     * @return the URIs, never null
     */
    public List<String> getUris() {
        return uris != null ? uris : configList("uris");
    }

    /**
     * Gets the extra {@code mvn:} artifacts added to the generator's class loader.
     *
     * @return the entries, never null
     */
    public List<String> getClasspath() {
        return classpath != null ? classpath : configList("classpath");
    }

    /**
     * Gets the stage after which the generator runs.
     *
     * @return the {@code after} value (a stage name or {@code load}), or null for the engine default
     */
    public String getAfter() {
        return after != null ? after : configString("after");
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
        if (effectiveTargetDirectory != null) {
            return effectiveTargetDirectory;
        }
        return targetDirectory != null ? targetDirectory : configString("targetDirectory");
    }

    /**
     * Gets the template parameters (extra context variables), in YAML order.
     *
     * @return the parameters, never null
     */
    public Map<String, String> getTemplateParameters() {
        if (templateParameters != null) {
            return templateParameters;
        }
        Object raw = config.get("templateParameters");
        if (raw instanceof Map) {
            Map<String, String> result = new LinkedHashMap<>();
            ((Map<?, ?>) raw).forEach((k, v) -> {
                if (k != null && v != null) {
                    result.put(String.valueOf(k), String.valueOf(v));
                }
            });
            return Collections.unmodifiableMap(result);
        }
        return Collections.emptyMap();
    }

    /**
     * Gets the actor type filter ({@code ns::Name}); empty means all.
     *
     * @return the actor names, never null
     */
    public List<String> getActors() {
        return actors != null ? actors : configList("actors");
    }

    /**
     * Gets the application filter (fully qualified names); empty means all.
     *
     * @return the application names, never null
     */
    public List<String> getApplications() {
        return applications != null ? applications : configList("applications");
    }

    /**
     * Gets the explicit helper class names.
     *
     * @return the helper classes, never null
     */
    public List<String> getHelpers() {
        return helpers != null ? helpers : configList("helpers");
    }

    /**
     * Gets the explicit context accessor class name.
     *
     * @return the class name, or null to scan for it
     */
    public String getContextAccessor() {
        return contextAccessor != null ? contextAccessor : configString("contextAccessor");
    }

    /**
     * Whether the helper/context-accessor scan also covers the dependencies of the template archives.
     *
     * @return the value, default {@code true}
     */
    public boolean isScanDependencies() {
        return resolveBoolean(scanDependencies, "scanDependencies", true);
    }

    /**
     * Gets the packages the helper scan is limited to.
     *
     * @return the packages, never null; empty = no limit
     */
    public List<String> getScanPackages() {
        return scanPackages != null ? scanPackages : configList("scanPackages");
    }

    /**
     * Whether the checksum file of the target directory is used to protect hand-edited files.
     *
     * @return the value, default {@code true}
     */
    public boolean isValidateChecksum() {
        return resolveBoolean(validateChecksum, "validateChecksum", true);
    }

    /**
     * Gets the order of the template variable sources ({@code projectProperties}, {@code templateVariables},
     * {@code propertiesFiles}, {@code environmentVariables}, {@code systemProperties}); later wins.
     *
     * @return the tokens, never null; empty = the default order
     */
    public List<String> getVariablePrecedence() {
        return variablePrecedence != null ? variablePrecedence : configList("variablePrecedence");
    }

    /**
     * Gets the property files merged into the template variables.
     *
     * @return the files, never null
     */
    public List<String> getParameterFiles() {
        return parameterFiles != null ? parameterFiles : configList("parameterFiles");
    }

    /**
     * Whether the generator runs.
     *
     * @return the value, default {@code true}; {@code false} is the only non-failing way to switch a generator off
     */
    public boolean isEnabled() {
        return resolveBoolean(enabled, "enabled", true);
    }

    /**
     * Gets the additional custom configuration (also the fallback source of the D6 keys).
     *
     * @return an unmodifiable map of custom configuration parameters
     */
    public Map<String, Object> getConfig() {
        return config;
    }

    private String configString(String key) {
        Object value = config.get(key);
        return value != null ? value.toString() : null;
    }

    private List<String> configList(String key) {
        return toStringList(config.get(key));
    }

    private boolean resolveBoolean(Boolean topLevel, String key, boolean defaultValue) {
        if (topLevel != null) {
            return topLevel;
        }
        Object value = config.get(key);
        if (value == null) {
            return defaultValue;
        }
        return value instanceof Boolean ? (Boolean) value : Boolean.parseBoolean(String.valueOf(value));
    }

    /**
     * Converts a YAML scalar (comma separated) or list into a string list; null becomes an empty list.
     *
     * @param value the raw value
     * @return an unmodifiable list, never null
     */
    static List<String> toStringList(Object value) {
        if (value == null) {
            return Collections.emptyList();
        }
        List<String> result = new ArrayList<>();
        if (value instanceof Collection) {
            for (Object item : (Collection<?>) value) {
                if (item != null) {
                    result.add(String.valueOf(item));
                }
            }
        } else {
            for (String token : String.valueOf(value).split(",")) {
                String trimmed = token.trim();
                if (!trimmed.isEmpty()) {
                    result.add(trimmed);
                }
            }
        }
        return Collections.unmodifiableList(result);
    }

    /**
     * Resolves default values for optional fields.
     * <p>
     * Called by PipelineConfig.resolveInheritance() to set default values.
     */
    void resolveDefaults() {
        String explicit = targetDirectory != null ? targetDirectory : configString("targetDirectory");
        this.effectiveTargetDirectory = explicit != null ? explicit : DEFAULT_TARGET_DIRECTORY;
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
        return Objects.equals(name, that.name)
                && Objects.equals(engine, that.engine)
                && Objects.equals(type, that.type)
                && Objects.equals(template, that.template)
                && Objects.equals(discriminator, that.discriminator)
                && Objects.equals(uris, that.uris)
                && Objects.equals(classpath, that.classpath)
                && Objects.equals(after, that.after)
                && Objects.equals(targetDirectory, that.targetDirectory)
                && Objects.equals(templateParameters, that.templateParameters)
                && Objects.equals(actors, that.actors)
                && Objects.equals(applications, that.applications)
                && Objects.equals(helpers, that.helpers)
                && Objects.equals(contextAccessor, that.contextAccessor)
                && Objects.equals(scanDependencies, that.scanDependencies)
                && Objects.equals(scanPackages, that.scanPackages)
                && Objects.equals(validateChecksum, that.validateChecksum)
                && Objects.equals(variablePrecedence, that.variablePrecedence)
                && Objects.equals(parameterFiles, that.parameterFiles)
                && Objects.equals(enabled, that.enabled)
                && Objects.equals(config, that.config);
    }

    @Override
    public int hashCode() {
        return Objects.hash(name, engine, type, template, discriminator, uris, classpath, after, targetDirectory,
                templateParameters, actors, applications, helpers, contextAccessor, scanDependencies, scanPackages,
                validateChecksum, variablePrecedence, parameterFiles, enabled, config);
    }

    @Override
    public String toString() {
        return "GeneratorConfig{" +
                "name='" + name + '\'' +
                ", engine='" + engine + '\'' +
                ", type='" + type + '\'' +
                ", template='" + template + '\'' +
                ", discriminator='" + discriminator + '\'' +
                ", uris=" + uris +
                ", classpath=" + classpath +
                ", after='" + after + '\'' +
                ", targetDirectory='" + targetDirectory + '\'' +
                ", templateParameters=" + templateParameters +
                ", actors=" + actors +
                ", applications=" + applications +
                ", helpers=" + helpers +
                ", contextAccessor='" + contextAccessor + '\'' +
                ", scanDependencies=" + scanDependencies +
                ", scanPackages=" + scanPackages +
                ", validateChecksum=" + validateChecksum +
                ", variablePrecedence=" + variablePrecedence +
                ", parameterFiles=" + parameterFiles +
                ", enabled=" + enabled +
                ", config=" + config +
                '}';
    }

    /**
     * Builder for GeneratorConfig. Every setter is optional; an unset D6 key falls back to the {@code config:} map.
     */
    public static class Builder {
        private String name;
        private String engine;
        private String type;
        private String template;
        private String discriminator;
        private List<String> uris;
        private List<String> classpath;
        private String after;
        private String targetDirectory;
        private Map<String, String> templateParameters;
        private List<String> actors;
        private List<String> applications;
        private List<String> helpers;
        private String contextAccessor;
        private Boolean scanDependencies;
        private List<String> scanPackages;
        private Boolean validateChecksum;
        private List<String> variablePrecedence;
        private List<String> parameterFiles;
        private Boolean enabled;
        private Map<String, Object> config;

        /** Sets the generator name (default {@code <engine>-<type>}). */
        public Builder name(String name) {
            this.name = name;
            return this;
        }

        /** Sets the generator engine type. */
        public Builder engine(String engine) {
            this.engine = engine;
            return this;
        }

        /** Sets the descriptor name of the template archive. */
        public Builder type(String type) {
            this.type = type;
            return this;
        }

        /** Sets the legacy template name. */
        public Builder template(String template) {
            this.template = template;
            return this;
        }

        /** Sets the legacy discriminator expression (rejected by the validator). */
        public Builder discriminator(String discriminator) {
            this.discriminator = discriminator;
            return this;
        }

        /** Sets the ordered template URIs. */
        public Builder uris(List<String> uris) {
            this.uris = uris;
            return this;
        }

        /** Sets the extra class path artifacts. */
        public Builder classpath(List<String> classpath) {
            this.classpath = classpath;
            return this;
        }

        /** Sets the stage after which the generator runs. */
        public Builder after(String after) {
            this.after = after;
            return this;
        }

        /** Sets the target directory for generated files. */
        public Builder targetDirectory(String targetDirectory) {
            this.targetDirectory = targetDirectory;
            return this;
        }

        /** Sets the template parameters (order is kept). */
        public Builder templateParameters(Map<String, String> templateParameters) {
            this.templateParameters = templateParameters;
            return this;
        }

        /** Sets the actor type filter. */
        public Builder actors(List<String> actors) {
            this.actors = actors;
            return this;
        }

        /** Sets the application filter. */
        public Builder applications(List<String> applications) {
            this.applications = applications;
            return this;
        }

        /** Sets the explicit helper classes. */
        public Builder helpers(List<String> helpers) {
            this.helpers = helpers;
            return this;
        }

        /** Sets the explicit context accessor class. */
        public Builder contextAccessor(String contextAccessor) {
            this.contextAccessor = contextAccessor;
            return this;
        }

        /** Sets whether dependencies of the template archives are scanned (default true). */
        public Builder scanDependencies(Boolean scanDependencies) {
            this.scanDependencies = scanDependencies;
            return this;
        }

        /** Sets the packages the helper scan is limited to. */
        public Builder scanPackages(List<String> scanPackages) {
            this.scanPackages = scanPackages;
            return this;
        }

        /** Sets whether the checksum file protects hand-edited files (default true). */
        public Builder validateChecksum(Boolean validateChecksum) {
            this.validateChecksum = validateChecksum;
            return this;
        }

        /** Sets the template variable source order. */
        public Builder variablePrecedence(List<String> variablePrecedence) {
            this.variablePrecedence = variablePrecedence;
            return this;
        }

        /** Sets the property files merged into the template variables. */
        public Builder parameterFiles(List<String> parameterFiles) {
            this.parameterFiles = parameterFiles;
            return this;
        }

        /** Sets whether the generator runs (default true). */
        public Builder enabled(Boolean enabled) {
            this.enabled = enabled;
            return this;
        }

        /** Sets the additional custom configuration (also the fallback source of the D6 keys). */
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
