package hu.blackbelt.judo.pipeline;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

/**
 * Static scheduling table of the generator engines (design D3), shared by {@code ConfigValidator}, the workflow
 * and the {@code validate} goal.
 * <p>
 * The parallel layout of the pipeline workflow runs these phases:
 * <pre>
 * 1 Source Validations (validateEsm)            5 ASM Validations (validateAsm)
 * 2 ESM Transformations (esm2psm, esm2ui)       6 ASM Transformations (asm2expression, asm2keycloak,
 * 3 PSM Validations (validatePsm)                 asm2script, asm2rdbms)
 * 4 PSM Transformations (psm2asm, psm2measure)  7 Expression Validation / post-processing (script2operation,
 *                                                 rdbms2liquibase)
 *                                               8 asm2query (own step)         9 Generators (final phase)
 * </pre>
 * A generator starts in the phase that follows the phase of its {@code after} stage, but never before the
 * engine's minimum phase: {@code esm} 2, {@code ui} 3, {@code psm} 4 (the first phase in which the model is
 * complete and validated).
 * See change: yaml-pipeline-generators.
 */
public final class GeneratorPlacement {

    /** The {@code after} value for "after the model has been loaded". */
    public static final String LOAD = "load";

    /** Phase number of the extra "Generators" phase that runs after the {@code asm2query} step. */
    public static final int FINAL_PHASE = 9;

    /** Supported generator engines, in documentation order. */
    public static final Set<String> ENGINES = Collections.unmodifiableSet(
            new LinkedHashSet<>(java.util.Arrays.asList("psm", "esm", "ui")));

    private GeneratorPlacement() {
        // utility class
    }

    /**
     * Whether the engine is one of {@code psm}, {@code esm}, {@code ui}.
     *
     * @param engine the engine name, may be null
     * @return true when supported
     */
    public static boolean isEngine(String engine) {
        return engine != null && ENGINES.contains(engine);
    }

    /**
     * Parses an {@code after} value into a pipeline stage.
     *
     * @param after the value (case-insensitive), may be null
     * @return the stage, or empty for {@code load}, null and anything that is not a stage name
     */
    public static Optional<PipelineStage> parseStage(String after) {
        if (after == null) {
            return Optional.empty();
        }
        String normalized = after.trim().toUpperCase(Locale.ROOT);
        for (PipelineStage stage : PipelineStage.values()) {
            if (stage.name().equals(normalized)) {
                return Optional.of(stage);
            }
        }
        return Optional.empty();
    }

    /**
     * Whether an {@code after} value is accepted: {@code load} or the name of a stage that has a phase in the YAML
     * pipeline (not {@code jsl2psm} / {@code jsl2ui}).
     *
     * @param after the value, may be null (null = engine default, accepted)
     * @return true when accepted
     */
    public static boolean isValidAfter(String after) {
        if (after == null) {
            return true;
        }
        if (LOAD.equalsIgnoreCase(after.trim())) {
            return true;
        }
        Optional<PipelineStage> stage = parseStage(after);
        return stage.isPresent() && stage.get() != PipelineStage.JSL2PSM && stage.get() != PipelineStage.JSL2UI;
    }

    /**
     * The default {@code after} of an engine: {@code esm} → {@code load}, {@code ui} → {@code esm2ui},
     * {@code psm} → {@code esm2psm}.
     *
     * @param engine the engine, one of {@link #ENGINES}
     * @return the default stage name (lower case)
     */
    public static String defaultAfter(String engine) {
        requireEngine(engine);
        switch (engine) {
            case "esm":
                return LOAD;
            case "ui":
                return "esm2ui";
            default:
                return "esm2psm";
        }
    }

    /**
     * The earliest allowed {@code after} of an engine, i.e. the stage that produces the model the engine reads
     * (equal to {@link #defaultAfter(String)}).
     *
     * @param engine the engine, one of {@link #ENGINES}
     * @return the stage name (lower case)
     */
    public static String earliestAfter(String engine) {
        return defaultAfter(engine);
    }

    /**
     * The minimum parallel phase of an engine: {@code esm} 2, {@code ui} 3, {@code psm} 4.
     *
     * @param engine the engine, one of {@link #ENGINES}
     * @return the phase number
     */
    public static int minimumPhase(String engine) {
        requireEngine(engine);
        switch (engine) {
            case "esm":
                return 2;
            case "ui":
                return 3;
            default:
                return 4;
        }
    }

    /**
     * The parallel phase of a stage; {@code 0} for {@code load} (before phase 1).
     *
     * @param stage the stage, null = {@code load}
     * @return the phase number
     * @throws IllegalArgumentException for {@code jsl2psm} / {@code jsl2ui}, which have no phase
     */
    public static int stagePhase(PipelineStage stage) {
        if (stage == null) {
            return 0;
        }
        switch (stage) {
            case ESM2PSM:
            case ESM2UI:
                return 2;
            case PSM2ASM:
            case PSM2MEASURE:
                return 4;
            case ASM2EXPRESSION:
            case ASM2KEYCLOAK:
            case ASM2SCRIPT:
            case ASM2RDBMS:
                return 6;
            case SCRIPT2OPERATION:
            case RDBMS2LIQUIBASE:
                return 7;
            case ASM2QUERY:
                return 8;
            default:
                throw new IllegalArgumentException("Stage " + stage.name().toLowerCase(Locale.ROOT)
                        + " has no phase in the YAML pipeline");
        }
    }

    /**
     * The parallel phase a generator runs in: {@code max(minimumPhase(engine), phase(after) + 1)}, and
     * {@link #FINAL_PHASE} when that is behind phase 7.
     *
     * @param engine the engine, one of {@link #ENGINES}
     * @param after  the {@code after} value, null = {@link #defaultAfter(String)}
     * @return the phase number, 2 to {@link #FINAL_PHASE}
     * @throws IllegalArgumentException for an unknown {@code after}, an {@code after} earlier than
     *                                  {@link #earliestAfter(String)} (same rule as {@code ConfigValidator}; never
     *                                  clamped silently) or an unsupported engine
     */
    public static int parallelPhase(String engine, String after) {
        requireEngine(engine);
        String effective = after != null ? after.trim() : defaultAfter(engine);
        int afterPhase;
        if (LOAD.equalsIgnoreCase(effective)) {
            afterPhase = 0;
        } else {
            PipelineStage stage = parseStage(effective).orElseThrow(() -> new IllegalArgumentException(
                    "Unknown 'after' value '" + after + "'"));
            afterPhase = stagePhase(stage);
        }
        int earliestPhase = stagePhase(parseStage(earliestAfter(engine)).orElse(null));
        if (afterPhase < earliestPhase) {
            throw new IllegalArgumentException("'after: " + effective + "' is earlier than the stage that produces the "
                    + engine + " model; the earliest allowed stage is '" + earliestAfter(engine) + "'");
        }
        int phase = Math.max(minimumPhase(engine), afterPhase + 1);
        return phase > 7 ? FINAL_PHASE : phase;
    }

    private static void requireEngine(String engine) {
        if (!isEngine(engine)) {
            throw new IllegalArgumentException("Unsupported generator engine '" + engine + "', expected psm, esm or ui");
        }
    }
}
