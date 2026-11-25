package hu.blackbelt.judo.pipeline.core;

import hu.blackbelt.judo.pipeline.*;
import hu.blackbelt.judo.tatami.workflow.pipeline.PipelineParameters;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Translates {@link PipelineConfig} (YAML-driven) to {@link PipelineParameters} (workflow-driven).
 * <p>
 * Pure stateless mapping — each stage enabled/disabled maps to ignore flags,
 * dialects are extracted from ASM2RDBMS stage, and properties map to typed fields.
 */
public final class ConfigTranslator {

    private static final String DEFAULT_DIALECT = "hsqldb";

    private ConfigTranslator() {
        // utility class
    }

    /**
     * Translates a PipelineConfig to PipelineParameters.
     *
     * @param config the pipeline configuration
     * @return the translated pipeline parameters
     */
    public static PipelineParameters toPipelineParameters(PipelineConfig config) {
        Map<String, String> props = config.getProperties();

        PipelineParameters.PipelineParametersBuilder builder = PipelineParameters.pipelineParameters();

        // Stage ignore flags — absent stages are treated as ignored
        builder.ignoreEsm2Psm(isStageIgnored(config, PipelineStage.ESM2PSM));
        builder.ignorePsm2Asm(isStageIgnored(config, PipelineStage.PSM2ASM));
        builder.ignorePsm2Measure(isStageIgnored(config, PipelineStage.PSM2MEASURE));
        builder.ignoreAsm2Rdbms(isStageIgnored(config, PipelineStage.ASM2RDBMS));
        builder.ignoreAsm2Keycloak(isStageIgnored(config, PipelineStage.ASM2KEYCLOAK));
        builder.ignoreRdbms2Liquibase(isStageIgnored(config, PipelineStage.RDBMS2LIQUIBASE));
        builder.ignoreAsm2Expression(isStageIgnored(config, PipelineStage.ASM2EXPRESSION));
        builder.ignoreAsm2Query(isStageIgnored(config, PipelineStage.ASM2QUERY));
        builder.ignoreAsm2Script(isStageIgnored(config, PipelineStage.ASM2SCRIPT));
        builder.ignoreScript2Operation(isStageIgnored(config, PipelineStage.SCRIPT2OPERATION));
        builder.ignoreEsm2Ui(isStageIgnored(config, PipelineStage.ESM2UI));

        // Dialect list from ASM2RDBMS stage
        List<String> dialects = extractDialects(config);
        dialects.forEach(builder::dialect);

        // Execution settings
        builder.runInParallel(config.isParallel());
        builder.validateModels(config.getValidation() != null && config.getValidation().isEnabled());
        builder.enableMetrics(config.getMetrics() != null ? config.getMetrics().isEnabled() : true);

        // Raw model version; the workflow normalizes it once, where it replaces the ESM placeholder
        builder.modelVersion(config.getModelVersion());

        // Properties → typed fields
        builder.stringMaxLength(getIntProperty(props, "stringMaxLength", 65536));
        builder.rdbmsTablePrefix(getStringProperty(props, "rdbmsTablePrefix", "T_"));
        builder.rdbmsColumnPrefix(getStringProperty(props, "rdbmsColumnPrefix", "C_"));
        builder.rdbmsForeignKeyPrefix(getStringProperty(props, "rdbmsForeignKeyPrefix", "FK_"));
        builder.rdbmsInverseForeignKeyPrefix(getStringProperty(props, "rdbmsInverseForeignKeyPrefix", "FK_INV_"));
        builder.rdbmsJunctionTablePrefix(getStringProperty(props, "rdbmsJunctionTablePrefix", "J_"));
        builder.rdbmsNameSize(getIntProperty(props, "rdbmsNameSize", -1));
        builder.rdbmsShortNameSize(getIntProperty(props, "rdbmsShortNameSize", -1));
        builder.rdbmsTableNameMaxSize(getIntProperty(props, "rdbmsTableNameMaxSize", -1));
        builder.rdbmsColumnMaxNameSize(getIntProperty(props, "rdbmsColumnMaxNameSize", -1));
        builder.rdbmsCreateSimpleName(getBooleanProperty(props, "rdbmsCreateSimpleName", false));

        // ESM2PSM generation flags
        builder.generateActors(getBooleanProperty(props, "generateActors", true));
        builder.generateOperations(getBooleanProperty(props, "generateOperations", true));
        builder.generateBehaviours(getBooleanProperty(props, "generateBehaviours", true));
        builder.generateTransferObjectTypes(getBooleanProperty(props, "generateTransferObjectTypes", true));
        builder.generateDefaultTransferObjectTypes(getBooleanProperty(props, "generateDefaultTransferObjectTypes", true));

        // Generator work configurations: explicit names are reserved first, so that a default name
        // (<engine>-<type>) only gets a -2, -3 ... suffix when it collides with another entry
        Set<String> usedNames = new HashSet<>();
        for (GeneratorConfig gen : config.getGenerators()) {
            if (gen.getName() != null && !gen.getName().isEmpty()) {
                usedNames.add(gen.getName());
            }
        }
        for (GeneratorConfig gen : config.getGenerators()) {
            builder.generator(translateGenerator(gen, usedNames));
        }

        return builder.build();
    }

    /**
     * Translates one generator entry. {@link GeneratorConfig} getters already return the top-level value, else the
     * {@code config:} fallback, so top-level keys win.
     */
    private static GeneratorWorkConfig translateGenerator(GeneratorConfig gen, Set<String> usedNames) {
        String engine = gen.getEngine() != null ? gen.getEngine() : "psm";
        String type = gen.getType() != null ? gen.getType() : gen.getTemplate();
        return GeneratorWorkConfig.builder()
                .name(generatorName(gen, engine, type, usedNames))
                .engine(engine)
                .type(type)
                .after(gen.getAfter())
                .uris(gen.getUris())
                .classpath(gen.getClasspath())
                .targetDirectory(gen.getTargetDirectory() != null
                        ? gen.getTargetDirectory() : GeneratorConfig.DEFAULT_TARGET_DIRECTORY)
                .templateParameters(gen.getTemplateParameters())
                .actors(gen.getActors())
                .applications(gen.getApplications())
                .helpers(gen.getHelpers())
                .contextAccessor(gen.getContextAccessor())
                .scanDependencies(gen.isScanDependencies())
                .scanPackages(gen.getScanPackages())
                .validateChecksum(gen.isValidateChecksum())
                .variablePrecedence(gen.getVariablePrecedence())
                .parameterFiles(gen.getParameterFiles())
                .enabled(gen.isEnabled())
                .build();
    }

    private static String generatorName(GeneratorConfig gen, String engine, String type, Set<String> usedNames) {
        if (gen.getName() != null && !gen.getName().isEmpty()) {
            return gen.getName();
        }
        String base = engine + "-" + type;
        String name = base;
        for (int suffix = 2; !usedNames.add(name); suffix++) {
            name = base + "-" + suffix;
        }
        return name;
    }

    private static boolean isStageIgnored(PipelineConfig config, PipelineStage stage) {
        StageConfig stageConfig = config.getStage(stage.name());
        return stageConfig == null || !stageConfig.isEnabled();
    }

    private static List<String> extractDialects(PipelineConfig config) {
        StageConfig rdbmsStage = config.getStage(PipelineStage.ASM2RDBMS.name());
        if (rdbmsStage == null || rdbmsStage.getDialects().isEmpty()) {
            return List.of(DEFAULT_DIALECT);
        }

        List<String> enabled = rdbmsStage.getDialects().stream()
                .filter(DialectConfig::isEnabled)
                .map(DialectConfig::getName)
                .collect(Collectors.toList());

        return enabled.isEmpty() ? List.of(DEFAULT_DIALECT) : enabled;
    }

    private static String getStringProperty(Map<String, String> props, String key, String defaultValue) {
        if (props == null) return defaultValue;
        return props.getOrDefault(key, defaultValue);
    }

    private static int getIntProperty(Map<String, String> props, String key, int defaultValue) {
        if (props == null) return defaultValue;
        String value = props.get(key);
        if (value == null) return defaultValue;
        return Integer.parseInt(value);
    }

    private static boolean getBooleanProperty(Map<String, String> props, String key, boolean defaultValue) {
        if (props == null) return defaultValue;
        String value = props.get(key);
        if (value == null) return defaultValue;
        return Boolean.parseBoolean(value);
    }
}
