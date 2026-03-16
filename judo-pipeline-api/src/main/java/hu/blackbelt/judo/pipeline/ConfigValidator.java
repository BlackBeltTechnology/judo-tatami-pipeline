package hu.blackbelt.judo.pipeline;

import java.util.ArrayList;
import java.util.List;

/**
 * Validator for pipeline configuration.
 * <p>
 * Performs semantic validation of configuration to catch errors early.
 */
public class ConfigValidator {

    /**
     * Validates the pipeline configuration.
     *
     * @param config the pipeline configuration to validate
     * @return a list of validation errors, empty if valid
     * @throws IllegalArgumentException if config is null
     */
    public static List<PipelineError> validate(PipelineConfig config) {
        if (config == null) {
            throw new IllegalArgumentException("PipelineConfig cannot be null");
        }

        List<PipelineError> errors = new ArrayList<>();

        // Validate stages
        validateStages(config, errors);

        // Validate generators
        validateGenerators(config, errors);

        return errors;
    }

    private static void validateStages(PipelineConfig config, List<PipelineError> errors) {
        for (StageConfig stage : config.getStages()) {
            if (stage.isEnabled()) {
                // Validate ASM2RDBMS stage has at least one dialect
                if (stage.getStage() == PipelineStage.ASM2RDBMS) {
                    if (stage.getDialects() == null || stage.getDialects().isEmpty()) {
                        errors.add(PipelineError.builder()
                            .category(ErrorCategory.CONFIG)
                            .message("ASM2RDBMS stage requires at least one dialect configuration")
                            .location("stages.asm2rdbms")
                            .build());
                    } else {
                        // Check if at least one dialect is enabled
                        boolean hasEnabledDialect = stage.getDialects().stream()
                            .anyMatch(DialectConfig::isEnabled);
                        if (!hasEnabledDialect) {
                            errors.add(PipelineError.builder()
                                .category(ErrorCategory.CONFIG)
                                .message("ASM2RDBMS stage requires at least one enabled dialect")
                                .location("stages.asm2rdbms.dialects")
                                .build());
                        }
                    }
                }
            }
        }
    }

    private static void validateGenerators(PipelineConfig config, List<PipelineError> errors) {
        for (int i = 0; i < config.getGenerators().size(); i++) {
            GeneratorConfig generator = config.getGenerators().get(i);

            // Validate generator has template
            if (generator.getTemplate() == null || generator.getTemplate().isEmpty()) {
                errors.add(PipelineError.builder()
                    .category(ErrorCategory.CONFIG)
                    .message("Generator at index " + i + " is missing required 'template' field")
                    .location("generators[" + i + "]")
                    .build());
            }

            // Validate generator has engine
            if (generator.getEngine() == null || generator.getEngine().isEmpty()) {
                errors.add(PipelineError.builder()
                    .category(ErrorCategory.CONFIG)
                    .message("Generator at index " + i + " is missing required 'engine' field")
                    .location("generators[" + i + "]")
                    .build());
            }
        }
    }
}
