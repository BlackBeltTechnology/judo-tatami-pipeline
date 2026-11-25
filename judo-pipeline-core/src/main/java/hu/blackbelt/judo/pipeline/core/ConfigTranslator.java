package hu.blackbelt.judo.pipeline.core;

import hu.blackbelt.judo.pipeline.*;
import hu.blackbelt.judo.tatami.workflow.pipeline.PipelineParameters;

import java.util.List;
import java.util.Map;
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

        // Generator work configurations
        for (GeneratorConfig gen : config.getGenerators()) {
            builder.generator(translateGenerator(gen));
        }

        return builder.build();
    }

    @SuppressWarnings("unchecked")
    private static GeneratorWorkConfig translateGenerator(GeneratorConfig gen) {
        Map<String, Object> cfg = gen.getConfig();
        return GeneratorWorkConfig.builder()
                .name(getConfigString(cfg, "name", gen.getEngine() + "-" + getConfigString(cfg, "type", gen.getTemplate())))
                .engine(gen.getEngine() != null ? gen.getEngine() : getConfigString(cfg, "engine", "psm"))
                .type(getConfigString(cfg, "type", gen.getTemplate()))
                .after(getConfigString(cfg, "after", null))
                .uris(cfg != null && cfg.get("uris") instanceof List ? (List<String>) cfg.get("uris") : List.of())
                .targetDirectory(gen.getTargetDirectory())
                .templateParameters(extractTemplateParameters(cfg))
                .build();
    }

    @SuppressWarnings("unchecked")
    private static Map<String, String> extractTemplateParameters(Map<String, Object> cfg) {
        if (cfg == null) return Map.of();
        Object params = cfg.get("templateParameters");
        if (params instanceof Map) {
            Map<String, Object> raw = (Map<String, Object>) params;
            return raw.entrySet().stream()
                    .collect(Collectors.toMap(Map.Entry::getKey, e -> String.valueOf(e.getValue())));
        }
        return Map.of();
    }

    private static String getConfigString(Map<String, Object> cfg, String key, String defaultValue) {
        if (cfg == null) return defaultValue;
        Object value = cfg.get(key);
        return value != null ? value.toString() : defaultValue;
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
