package hu.blackbelt.judo.pipeline;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.locks.ReadWriteLock;
import java.util.concurrent.locks.ReentrantReadWriteLock;

/**
 * Default implementation of PipelineAggregator.
 * <p>
 * Thread-safe implementation that supports concurrent reads and synchronized writes.
 * Adapters are selected by matching the effective engine (stage override or pipeline default)
 * and whether the adapter supports the given stage.
 *
 * @deprecated Use {@code hu.blackbelt.judo.pipeline.core.PipelineFacade} from judo-pipeline-core instead.
 *             The facade delegates to the actual workflow pipeline and passes TransformationContext to generators.
 *             Generators run through {@code hu.blackbelt.judo.tatami.workflow.pipeline.generator.GeneratorWork}
 *             (module {@code judo-tatami-workflow-pipeline-generator}) inside the workflow, not as a post-stage
 *             step with a {@code null} context. Scheduled for removal.
 */
@Deprecated(forRemoval = true)
public class PipelineAggregatorImpl implements PipelineAggregator {

    private final PipelineConfig config;
    private TransformationEngine engine;
    private final List<TransformationAdapter> adapters;
    private final List<GeneratorAdapter> generatorAdapters;
    private final ReadWriteLock lock;

    /**
     * Creates a new PipelineAggregatorImpl with the specified configuration.
     *
     * @param config the pipeline configuration
     */
    public PipelineAggregatorImpl(PipelineConfig config) {
        this(config, Collections.emptyList(), Collections.emptyList());
    }

    /**
     * Creates a new PipelineAggregatorImpl with the specified configuration and adapters.
     *
     * @param config   the pipeline configuration
     * @param adapters transformation adapters used for stage execution
     */
    public PipelineAggregatorImpl(PipelineConfig config, List<TransformationAdapter> adapters) {
        this(config, adapters, Collections.emptyList());
    }

    /**
     * Creates a new PipelineAggregatorImpl with transformation and generator adapters.
     *
     * @param config            the pipeline configuration
     * @param adapters          transformation adapters used for stage execution
     * @param generatorAdapters generator adapters used after stages succeed
     */
    public PipelineAggregatorImpl(PipelineConfig config, List<TransformationAdapter> adapters,
            List<GeneratorAdapter> generatorAdapters) {
        if (config == null) {
            throw new IllegalArgumentException("PipelineConfig cannot be null");
        }
        this.config = config;
        this.engine = config.getEngine() != null ? config.getEngine() : TransformationEngine.ZETA;
        this.adapters = adapters != null ? adapters : Collections.emptyList();
        this.generatorAdapters = generatorAdapters != null ? generatorAdapters : Collections.emptyList();
        this.lock = new ReentrantReadWriteLock();
    }

    @Override
    public PipelineResult execute() {
        lock.readLock().lock();
        try {
            List<ExecutionResult> executionResults = new ArrayList<>();
            List<PipelineError> errors = new ArrayList<>();
            PipelineStatus overallStatus = PipelineStatus.SUCCESS;

            // Execute enabled stages in dependency order
            for (StageConfig stageConfig : config.getStages()) {
                if (stageConfig.isEnabled()) {
                    try {
                        ExecutionResult result = executeStageInternal(stageConfig);
                        executionResults.add(result);

                        if (result.getStatus() == PipelineStatus.FAILED) {
                            overallStatus = PipelineStatus.FAILED;
                            // Critical failure - stop pipeline
                            break;
                        } else if (result.getStatus() == PipelineStatus.PARTIAL) {
                            overallStatus = PipelineStatus.PARTIAL;
                        }
                    } catch (UnsupportedOperationException e) {
                        throw e;
                    } catch (Exception e) {
                        errors.add(PipelineError.builder()
                            .category(ErrorCategory.TRANSFORMATION)
                            .message("Stage execution failed: " + e.getMessage())
                            .location(stageConfig.getStage().name())
                            .build());
                        overallStatus = PipelineStatus.FAILED;
                        break;
                    }
                }
            }

            // Run generators only if stages succeeded
            List<GeneratorResult> generatorResults = new ArrayList<>();
            if (overallStatus != PipelineStatus.FAILED) {
                for (GeneratorConfig genConfig : config.getGenerators()) {
                    generatorAdapters.stream()
                        .filter(ga -> ga.supports(genConfig.getTemplate()))
                        .findFirst()
                        .ifPresent(ga -> generatorResults.add(ga.generate(genConfig, null)));
                }
            }

            return PipelineResult.builder()
                .status(overallStatus)
                .executionResults(executionResults)
                .generatorResults(generatorResults)
                .errors(errors)
                .build();

        } finally {
            lock.readLock().unlock();
        }
    }

    @Override
    public ExecutionResult executeStage(String stageName) {
        if (stageName == null || stageName.trim().isEmpty()) {
            throw new IllegalArgumentException("Stage name cannot be null or empty");
        }

        lock.readLock().lock();
        try {
            // Find stage config by name (case-insensitive)
            StageConfig stageConfig = config.getStage(stageName);
            if (stageConfig == null) {
                throw new IllegalArgumentException(
                    "Unknown stage: " + stageName + ". Valid stages: " + YamlConfigLoader.validStageNames());
            }

            return executeStageInternal(stageConfig);

        } finally {
            lock.readLock().unlock();
        }
    }

    @Override
    public void setEngine(TransformationEngine engine) {
        if (engine == null) {
            throw new IllegalArgumentException("Engine cannot be null");
        }

        lock.writeLock().lock();
        try {
            this.engine = engine;
        } finally {
            lock.writeLock().unlock();
        }
    }

    @Override
    public PipelineConfig getConfig() {
        lock.readLock().lock();
        try {
            return config;
        } finally {
            lock.readLock().unlock();
        }
    }

    /**
     * Internal method to execute a single stage.
     * Selects the first adapter that matches the effective engine and supports the stage.
     *
     * @throws UnsupportedOperationException if no adapter matches the stage and engine
     */
    private ExecutionResult executeStageInternal(StageConfig stageConfig) {
        // Determine which engine to use (stage override or pipeline default)
        TransformationEngine engineToUse = stageConfig.getEngine() != null
            ? stageConfig.getEngine()
            : this.engine;

        PipelineStage stage = stageConfig.getStage();

        TransformationAdapter adapter = adapters.stream()
            .filter(a -> a.getEngine() == engineToUse && a.supports(stage))
            .findFirst()
            .orElseThrow(() -> new UnsupportedOperationException(
                "No adapter found for stage " + stage + " with engine " + engineToUse));

        return adapter.execute(stage, stageConfig);
    }
}
