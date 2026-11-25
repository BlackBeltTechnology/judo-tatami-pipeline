package hu.blackbelt.judo.pipeline;

import java.nio.file.InvalidPathException;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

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

    /**
     * Validates only the {@code generators:} entries (design D6). Used by {@code judo-pipeline:execute} and
     * {@code judo-pipeline:generate} before anything runs; {@link #validate(PipelineConfig)} includes it.
     *
     * @param config the pipeline configuration
     * @return the generator errors, empty when every generator entry is valid
     */
    public static List<PipelineError> validateGenerators(PipelineConfig config) {
        List<PipelineError> errors = new java.util.ArrayList<>();
        validateGenerators(config, errors);
        return errors;
    }

    private static void validateGenerators(PipelineConfig config, List<PipelineError> errors) {
        Map<String, Integer> explicitNames = new HashMap<>();
        Map<String, Integer> targetDirectories = new HashMap<>();

        for (int i = 0; i < config.getGenerators().size(); i++) {
            GeneratorConfig generator = config.getGenerators().get(i);
            String location = "generators[" + i + "]";
            String label = generator.getName() != null ? "Generator '" + generator.getName() + "' (" + location + ")"
                    : "Generator at " + location;

            // engine: psm | esm | ui
            String engine = generator.getEngine();
            boolean engineValid = GeneratorPlacement.isEngine(engine);
            if (engine == null || engine.isEmpty()) {
                errors.add(error(location, label + " is missing the required 'engine' field; set 'engine' to one of "
                        + "psm, esm, ui"));
            } else if ("jsl".equalsIgnoreCase(engine)) {
                errors.add(error(location, label + ": JSL generators are not supported by the YAML pipeline; "
                        + "use engine psm, esm or ui"));
            } else if (!engineValid) {
                errors.add(error(location, label + " has an unknown engine '" + engine
                        + "'; set 'engine' to one of psm, esm, ui"));
            }

            // type (+ legacy template:)
            if (generator.getType() == null || generator.getType().isEmpty()) {
                errors.add(error(location, label + " has no 'type'"
                        + (generator.getTemplate() != null ? " (a legacy 'template: " + generator.getTemplate()
                        + "' entry is not enough)" : "")
                        + "; set 'engine', 'type' (the descriptor name of the template) and 'uris'"));
            }

            // uris
            if (generator.getUris().isEmpty()) {
                errors.add(error(location, label + " has no 'uris'; list at least one template URI "
                        + "(mvn:<groupId>:<artifactId>:<version>, a directory or a file: URI)"));
            }

            // discriminator
            if (generator.getDiscriminator() != null && !generator.getDiscriminator().isEmpty()) {
                errors.add(error(location, label + " uses the removed 'discriminator'; "
                        + "use 'actors' / 'applications' instead"));
            }

            // after
            String after = generator.getAfter();
            if (after != null && !after.isEmpty()) {
                if (!GeneratorPlacement.isValidAfter(after)) {
                    errors.add(error(location, label + " has an invalid 'after' value '" + after + "'"
                            + (GeneratorPlacement.parseStage(after).isPresent()
                            ? " (" + after.toLowerCase(java.util.Locale.ROOT) + " has no phase in the YAML pipeline)" : "")
                            + "; use 'load' or one of: " + validAfterNames()));
                } else if (engineValid) {
                    PipelineStage afterStage = GeneratorPlacement.parseStage(after).orElse(null);
                    String earliest = GeneratorPlacement.earliestAfter(engine);
                    PipelineStage earliestStage = GeneratorPlacement.parseStage(earliest).orElse(null);
                    if (GeneratorPlacement.stagePhase(afterStage) < GeneratorPlacement.stagePhase(earliestStage)) {
                        errors.add(error(location, label + ": 'after: " + after + "' is earlier than the stage that "
                                + "produces the " + engine + " model; the earliest allowed stage is '" + earliest + "'"));
                    }
                }
            }

            // duplicate explicit name
            String explicitName = generator.getName();
            if (explicitName != null && !explicitName.isEmpty()) {
                Integer first = explicitNames.putIfAbsent(explicitName, i);
                if (first != null) {
                    errors.add(error(location, label + " duplicates the name of generators[" + first + "]; "
                            + "generator names must be unique"));
                }
            }

            // same normalized targetDirectory (shared .generated-files checksum file)
            if (generator.isEnabled()) {
                String target = normalizeTarget(generator.getTargetDirectory());
                Integer first = targetDirectories.putIfAbsent(target, i);
                if (first != null) {
                    errors.add(error(location, label + " has the same targetDirectory '" + target
                            + "' as generators[" + first + "]; give each enabled generator its own targetDirectory"));
                }
            }
        }
    }

    private static PipelineError error(String location, String message) {
        return PipelineError.builder()
                .category(ErrorCategory.CONFIG)
                .message(message)
                .location(location)
                .build();
    }

    private static String normalizeTarget(String targetDirectory) {
        String target = targetDirectory != null && !targetDirectory.isEmpty()
                ? targetDirectory : GeneratorConfig.DEFAULT_TARGET_DIRECTORY;
        String normalized = target.replace('\\', '/');
        try {
            normalized = Paths.get(normalized).normalize().toString().replace('\\', '/');
        } catch (InvalidPathException e) {
            // keep the textual form
        }
        while (normalized.length() > 1 && normalized.endsWith("/")) {
            normalized = normalized.substring(0, normalized.length() - 1);
        }
        return normalized;
    }

    private static String validAfterNames() {
        return Arrays.stream(PipelineStage.values())
                .filter(s -> s != PipelineStage.JSL2PSM && s != PipelineStage.JSL2UI)
                .map(s -> s.name().toLowerCase(java.util.Locale.ROOT))
                .collect(Collectors.joining(", "));
    }
}
