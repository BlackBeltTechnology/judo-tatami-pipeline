package hu.blackbelt.judo.pipeline;

import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.error.MarkedYAMLException;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Loader for pipeline configuration from YAML files.
 * <p>
 * Supports loading from InputStream or file path, with property expansion and validation.
 */
public class YamlConfigLoader {

    /**
     * Stages that exist in {@link PipelineStage} but that the workflow's {@code ConfigTranslator} does not map: they
     * have no ignore flag, so a YAML naming them could never take effect.
     */
    private static final Set<PipelineStage> UNSUPPORTED_STAGES = Collections.unmodifiableSet(
            EnumSet.of(PipelineStage.JSL2PSM, PipelineStage.JSL2UI));
    private static final Set<String> VALID_ENGINES = Set.of("ETL", "ZETA");

    private static final Pattern PROPERTY_PATTERN = Pattern.compile("\\$\\{((?:[^{}]|\\$\\{[^{}]*\\})*?)\\}");
    private static final int MAX_EXPANSION_DEPTH = 10;

    /**
     * The stage names a pipeline YAML may list under {@code stages}: exactly the stages the workflow's
     * {@code ConfigTranslator} maps to ignore flags (lower case, in pipeline order).
     *
     * @return the valid stage names
     */
    public static Set<String> validStageNames() {
        Set<String> names = new LinkedHashSet<>();
        for (PipelineStage stage : PipelineStage.values()) {
            if (!UNSUPPORTED_STAGES.contains(stage)) {
                names.add(stage.name().toLowerCase());
            }
        }
        return Collections.unmodifiableSet(names);
    }

    /**
     * Loads pipeline configuration from a file path.
     *
     * @param path the path to the YAML file
     * @return the loaded pipeline configuration
     * @throws ConfigException if the file cannot be read or contains invalid configuration
     */
    public static PipelineConfig load(Path path) {
        if (!Files.exists(path)) {
            throw new ConfigException("Configuration file not found: " + path);
        }

        try (InputStream is = Files.newInputStream(path)) {
            return load(is);
        } catch (IOException e) {
            throw new ConfigException("Failed to read configuration file: " + path, e);
        }
    }

    /**
     * Loads pipeline configuration from a file path with property expansion.
     *
     * @param path the path to the YAML file
     * @param properties properties for ${property.name} expansion (Maven project properties, etc.)
     * @return the loaded pipeline configuration
     * @throws ConfigException if the file cannot be read or contains invalid configuration
     */
    public static PipelineConfig load(Path path, Map<String, String> properties) {
        if (!Files.exists(path)) {
            throw new ConfigException("Configuration file not found: " + path);
        }

        try (InputStream is = Files.newInputStream(path)) {
            return load(is, properties);
        } catch (IOException e) {
            throw new ConfigException("Failed to read configuration file: " + path, e);
        }
    }

    /**
     * Loads pipeline configuration from an input stream with property expansion.
     *
     * @param inputStream the input stream containing YAML configuration
     * @param properties properties for ${property.name} expansion (Maven project properties, etc.)
     * @return the loaded pipeline configuration
     * @throws ConfigException if the YAML is invalid or configuration is invalid
     */
    public static PipelineConfig load(InputStream inputStream, Map<String, String> properties) {
        Yaml yaml = new Yaml();

        Map<String, Object> data;
        try {
            data = yaml.load(inputStream);
        } catch (MarkedYAMLException e) {
            throw new ConfigException(
                "YAML syntax error: " + e.getMessage(),
                e.getProblemMark().getLine() + 1,
                e.getProblemMark().getColumn() + 1,
                e
            );
        } catch (Exception e) {
            throw new ConfigException("Failed to parse YAML: " + e.getMessage(), e);
        }

        if (data == null) {
            data = Collections.emptyMap();
        }

        // Expand properties throughout the entire config map
        data = expandProperties(data, properties != null ? properties : Collections.emptyMap());

        return parseConfig(data);
    }

    /**
     * Loads pipeline configuration from an input stream.
     *
     * @param inputStream the input stream containing YAML configuration
     * @return the loaded pipeline configuration
     * @throws ConfigException if the YAML is invalid or configuration is invalid
     */
    public static PipelineConfig load(InputStream inputStream) {
        Yaml yaml = new Yaml();

        Map<String, Object> data;
        try {
            data = yaml.load(inputStream);
        } catch (MarkedYAMLException e) {
            throw new ConfigException(
                "YAML syntax error: " + e.getMessage(),
                e.getProblemMark().getLine() + 1,
                e.getProblemMark().getColumn() + 1,
                e
            );
        } catch (Exception e) {
            throw new ConfigException("Failed to parse YAML: " + e.getMessage(), e);
        }

        // Handle empty configuration
        if (data == null) {
            data = Collections.emptyMap();
        }

        return parseConfig(data);
    }

    // --- Property Expansion ---

    /**
     * Recursively expands ${property.name} references in all string values of a map.
     */
    @SuppressWarnings("unchecked")
    private static Map<String, Object> expandProperties(Map<String, Object> data, Map<String, String> properties) {
        Map<String, Object> result = new LinkedHashMap<>();
        for (Map.Entry<String, Object> entry : data.entrySet()) {
            result.put(entry.getKey(), expandValue(entry.getValue(), properties));
        }
        return result;
    }

    @SuppressWarnings("unchecked")
    private static Object expandValue(Object value, Map<String, String> properties) {
        if (value instanceof String) {
            return expandString((String) value, properties, 0);
        } else if (value instanceof Map) {
            return expandProperties((Map<String, Object>) value, properties);
        } else if (value instanceof List) {
            List<Object> expanded = new ArrayList<>();
            for (Object item : (List<Object>) value) {
                expanded.add(expandValue(item, properties));
            }
            return expanded;
        }
        return value;
    }

    /**
     * Expands ${property.name} and nested ${${property.name}} references in a string.
     * Resolves from: provided properties map, then system properties.
     * Throws ConfigException for undefined properties.
     */
    private static String expandString(String value, Map<String, String> properties, int depth) {
        if (depth > MAX_EXPANSION_DEPTH) {
            throw new ConfigException("Property expansion exceeded maximum depth (possible cycle): " + value);
        }
        if (!value.contains("${")) {
            return value;
        }

        StringBuffer sb = new StringBuffer();
        Matcher matcher = PROPERTY_PATTERN.matcher(value);

        while (matcher.find()) {
            String key = matcher.group(1);

            // Nested expansion: if the key itself contains ${...}, expand it first
            if (key.contains("${")) {
                key = expandString(key, properties, depth + 1);
            }

            String resolved = resolveProperty(key, properties);
            if (resolved == null) {
                throw new ConfigException("Undefined property: ${" + key + "}");
            }

            // Recursively expand the resolved value in case it contains further references
            resolved = expandString(resolved, properties, depth + 1);
            matcher.appendReplacement(sb, Matcher.quoteReplacement(resolved));
        }
        matcher.appendTail(sb);
        return sb.toString();
    }

    /**
     * Resolves a property key from the provided map, falling back to system properties.
     */
    private static String resolveProperty(String key, Map<String, String> properties) {
        String value = properties.get(key);
        if (value != null) {
            return value;
        }
        return System.getProperty(key);
    }

    // --- Config Parsing ---

    private static PipelineConfig parseConfig(Map<String, Object> data) {
        PipelineConfig.Builder builder = PipelineConfig.builder();

        // Parse engine
        String engineStr = getString(data, "engine", "ZETA");
        TransformationEngine engine = parseEngine(engineStr);
        builder.engine(engine);

        // Parse parallel
        Boolean parallel = getBoolean(data, "parallel", true);
        builder.parallel(parallel);

        // Parse model version (optional; raw, ${...} already expanded; normalized later by the workflow)
        builder.modelVersion(getString(data, "modelVersion", null));

        // Parse stages
        Map<String, Object> stagesData = getMap(data, "stages");
        if (stagesData != null) {
            builder.stages(parseStages(stagesData, engine));
        }

        // Parse generators
        List<Object> generatorsData = getList(data, "generators");
        if (generatorsData != null) {
            builder.generators(parseGenerators(generatorsData));
        }

        // Parse validation
        Map<String, Object> validationData = getMap(data, "validation");
        if (validationData != null) {
            builder.validation(parseValidation(validationData));
        }

        // Parse metrics
        Map<String, Object> metricsData = getMap(data, "metrics");
        if (metricsData != null) {
            builder.metrics(parseMetrics(metricsData));
        }

        // Parse properties
        Map<String, Object> propertiesData = getMap(data, "properties");
        if (propertiesData != null) {
            builder.properties(parseProperties(propertiesData));
        }

        return builder.build();
    }

    private static TransformationEngine parseEngine(String engineStr) {
        try {
            return TransformationEngine.valueOf(engineStr.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new ConfigException(
                "Invalid engine value: " + engineStr + ". Valid values: " + VALID_ENGINES
            );
        }
    }

    private static List<StageConfig> parseStages(Map<String, Object> stagesData, TransformationEngine defaultEngine) {
        List<StageConfig> stages = new ArrayList<>();

        for (Map.Entry<String, Object> entry : stagesData.entrySet()) {
            // the settings are read under the key as written: an upper-case key keeps its enabled flag and dialects
            String stageKey = entry.getKey();
            String stageName = stageKey.toLowerCase();

            // Validate stage name
            PipelineStage stage = Arrays.stream(PipelineStage.values())
                .filter(s -> s.name().equalsIgnoreCase(stageName))
                .findFirst()
                .orElseThrow(() -> new ConfigException(
                    "Invalid stage name: " + stageName + ". Valid stages: " + validStageNames()));
            if (UNSUPPORTED_STAGES.contains(stage)) {
                throw new ConfigException(
                    "Stage " + stageName + " is not supported by this workflow. Valid stages: " + validStageNames());
            }

            Map<String, Object> stageConfig = getMap(stagesData, stageKey);
            if (stageConfig == null) {
                stageConfig = Collections.emptyMap();
            }

            StageConfig.Builder builder = StageConfig.builder()
                .stage(stage)
                .enabled(getBoolean(stageConfig, "enabled", true));

            // Parse engine override
            String engineOverride = getString(stageConfig, "engine", null);
            if (engineOverride != null) {
                builder.engine(parseEngine(engineOverride));
            }

            // Parse dialects for asm2rdbms
            if (stage == PipelineStage.ASM2RDBMS) {
                List<Object> dialectsData = getList(stageConfig, "dialects");
                if (dialectsData != null) {
                    builder.dialects(parseDialects(dialectsData));
                }
            }

            stages.add(builder.build());
        }

        return stages;
    }

    private static List<DialectConfig> parseDialects(List<Object> dialectsData) {
        List<DialectConfig> dialects = new ArrayList<>();

        for (Object obj : dialectsData) {
            if (obj instanceof Map) {
                @SuppressWarnings("unchecked")
                Map<String, Object> dialectData = (Map<String, Object>) obj;

                String name = getString(dialectData, "name", null);
                if (name == null) {
                    throw new ConfigException("Dialect configuration missing required 'name' field");
                }

                DialectConfig dialect = DialectConfig.builder()
                    .name(name)
                    .enabled(getBoolean(dialectData, "enabled", true))
                    .build();

                dialects.add(dialect);
            }
        }

        return dialects;
    }

    private static List<GeneratorConfig> parseGenerators(List<Object> generatorsData) {
        List<GeneratorConfig> generators = new ArrayList<>();

        for (Object obj : generatorsData) {
            if (obj instanceof Map) {
                @SuppressWarnings("unchecked")
                Map<String, Object> genData = (Map<String, Object>) obj;

                GeneratorConfig.Builder builder = GeneratorConfig.builder()
                    .name(getString(genData, "name", null))
                    .engine(getString(genData, "engine", null))
                    .type(getString(genData, "type", null))
                    .template(getString(genData, "template", null))
                    .discriminator(getString(genData, "discriminator", null))
                    .after(getString(genData, "after", null))
                    .targetDirectory(getString(genData, "targetDirectory", null))
                    .contextAccessor(getString(genData, "contextAccessor", null))
                    .uris(getStringList(genData, "uris"))
                    .classpath(getStringList(genData, "classpath"))
                    .actors(getStringList(genData, "actors"))
                    .applications(getStringList(genData, "applications"))
                    .helpers(getStringList(genData, "helpers"))
                    .scanPackages(getStringList(genData, "scanPackages"))
                    .variablePrecedence(getStringList(genData, "variablePrecedence"))
                    .parameterFiles(getStringList(genData, "parameterFiles"))
                    .scanDependencies(getBoolean(genData, "scanDependencies", null))
                    .validateChecksum(getBoolean(genData, "validateChecksum", null))
                    .enabled(getBoolean(genData, "enabled", null));

                // templateParameters keep their YAML order
                Map<String, Object> templateParameters = getMap(genData, "templateParameters");
                if (templateParameters != null) {
                    Map<String, String> parameters = new LinkedHashMap<>();
                    templateParameters.forEach((k, v) -> {
                        if (v != null) {
                            parameters.put(k, String.valueOf(v));
                        }
                    });
                    builder.templateParameters(parameters);
                }

                // Parse config map
                Map<String, Object> configData = getMap(genData, "config");
                if (configData != null) {
                    builder.config(new LinkedHashMap<>(configData));
                }

                generators.add(builder.build());
            }
        }

        return generators;
    }

    private static ValidationConfig parseValidation(Map<String, Object> validationData) {
        return ValidationConfig.builder()
            .framework(getString(validationData, "framework", "zeta"))
            .enabled(getBoolean(validationData, "enabled", true))
            .build();
    }

    private static MetricsConfig parseMetrics(Map<String, Object> metricsData) {
        return MetricsConfig.builder()
            .enabled(getBoolean(metricsData, "enabled", false))
            .output(getString(metricsData, "output", "target/metrics.json"))
            .build();
    }

    private static Map<String, String> parseProperties(Map<String, Object> propertiesData) {
        Map<String, String> properties = new HashMap<>();
        for (Map.Entry<String, Object> entry : propertiesData.entrySet()) {
            if (entry.getValue() != null) {
                properties.put(entry.getKey(), String.valueOf(entry.getValue()));
            }
        }
        return properties;
    }

    // Helper methods for safe data extraction

    @SuppressWarnings("unchecked")
    private static Map<String, Object> getMap(Map<String, Object> data, String key) {
        Object value = data.get(key);
        if (value == null) {
            return null;
        }
        if (value instanceof Map) {
            return (Map<String, Object>) value;
        }
        throw new ConfigException("Expected map for key: " + key);
    }

    @SuppressWarnings("unchecked")
    private static List<Object> getList(Map<String, Object> data, String key) {
        Object value = data.get(key);
        if (value == null) {
            return null;
        }
        if (value instanceof List) {
            return (List<Object>) value;
        }
        throw new ConfigException("Expected list for key: " + key);
    }

    /**
     * Reads a list of strings; a scalar is accepted as a comma separated list, a missing key yields null
     * (so that the {@code config:} fallback applies).
     */
    private static List<String> getStringList(Map<String, Object> data, String key) {
        Object value = data.get(key);
        if (value == null) {
            return null;
        }
        if (value instanceof Map) {
            throw new ConfigException("Expected list for key: " + key);
        }
        return GeneratorConfig.toStringList(value);
    }

    private static String getString(Map<String, Object> data, String key, String defaultValue) {
        Object value = data.get(key);
        if (value == null) {
            return defaultValue;
        }
        return String.valueOf(value);
    }

    private static Boolean getBoolean(Map<String, Object> data, String key, Boolean defaultValue) {
        Object value = data.get(key);
        if (value == null) {
            return defaultValue;
        }
        if (value instanceof Boolean) {
            return (Boolean) value;
        }
        return Boolean.parseBoolean(String.valueOf(value));
    }
}
