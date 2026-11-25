package hu.blackbelt.judo.pipeline.core;

import hu.blackbelt.judo.pipeline.*;
import hu.blackbelt.judo.tatami.core.workflow.work.TransformationContext;
import hu.blackbelt.judo.tatami.core.workflow.work.WorkReport;
import hu.blackbelt.judo.tatami.core.workflow.work.WorkStatus;
import hu.blackbelt.judo.tatami.workflow.pipeline.PipelineParameters;
import hu.blackbelt.judo.tatami.workflow.pipeline.generator.GeneratorResults;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

/**
 * Facade that delegates stage execution to the workflow pipeline.
 * <p>
 * This is the bridge between the YAML-driven {@link PipelineConfig} API and the
 * workflow pipeline ({@code AbstractPipelineWorkflow}). The facade:
 * <ol>
 *   <li>Translates {@link PipelineConfig} → {@code PipelineParameters} via {@link ConfigTranslator}</li>
 *   <li>Creates and runs the workflow via {@link WorkflowFactory}</li>
 *   <li>Returns a unified {@link PipelineResult}</li>
 * </ol>
 * <p>
 * Generators are configured here (they travel in {@code PipelineParameters.generators}) but are created and run by
 * the workflow itself, as Work classes placed in its phases; the facade neither creates nor runs them. After the
 * workflow it builds {@link PipelineResult#getGeneratorResults()} from the {@link GeneratorResults} collector the
 * workflow put into the context: a generator without an entry (disabled, or its phase was never reached because a
 * transformation failed) is {@code SKIPPED}, and a {@code FAILED} generator makes the result {@code FAILED} even when
 * every transformation succeeded (design D1b). Generators that are configured while no generator support is on the
 * class path fail the run (the workflow refuses to start).
 * After execution, the caller can access {@link #getTransformationContext()} for model saving; the models are in it
 * whatever the outcome, so the caller saves them before it reports the failure.
 */
@Slf4j
@SuppressWarnings("removal") // implements the deprecated PipelineAggregator; the facade is the supported entry point
public class PipelineFacade implements PipelineAggregator {

    private final PipelineConfig config;
    private final WorkflowFactory workflowFactory;
    private TransformationContext transformationContext;

    private PipelineFacade(PipelineConfig config, WorkflowFactory workflowFactory) {
        if (config == null) {
            throw new IllegalArgumentException("PipelineConfig (config) cannot be null");
        }
        if (workflowFactory == null) {
            throw new IllegalArgumentException("WorkflowFactory (factory) cannot be null");
        }
        this.config = config;
        this.workflowFactory = workflowFactory;
    }

    /**
     * Creates a facade for ESM-based pipelines.
     *
     * @param config          the pipeline configuration
     * @param workflowFactory factory that creates the appropriate workflow (Zeta or ETL)
     * @return the configured facade
     */
    public static PipelineFacade withEsm(PipelineConfig config, WorkflowFactory workflowFactory) {
        return new PipelineFacade(config, workflowFactory);
    }

    /**
     * Creates a facade for JSL-based pipelines.
     *
     * @param config          the pipeline configuration
     * @param workflowFactory factory that creates the appropriate workflow (Zeta or ETL)
     * @return the configured facade
     */
    public static PipelineFacade withJsl(PipelineConfig config, WorkflowFactory workflowFactory) {
        return new PipelineFacade(config, workflowFactory);
    }

    /**
     * Returns the {@link TransformationContext} created during {@link #execute()}.
     * Available after execution (success or failure) — contains all models produced before any failure.
     *
     * @return the transformation context, or null if execute() has not been called
     */
    public TransformationContext getTransformationContext() {
        return transformationContext;
    }

    @Override
    public PipelineResult execute() {
        // 1. Translate config → parameters
        PipelineParameters parameters = ConfigTranslator.toPipelineParameters(config);

        // 2. Create the shared transformation context; the factory hands it to the workflow
        this.transformationContext = new TransformationContext(null);

        // 3. Run workflow (the workflow creates and runs the generator Works; see generatorResults below). Every failure — an exception of any
        //    RuntimeException type or a returned FAILED report — ends as a FAILED result, so the caller always
        //    reaches its save step with the (partial) models in the context.
        List<PipelineError> errors = new ArrayList<>();
        boolean workflowSucceeded;
        try {
            WorkflowRunner runner = workflowFactory.create(parameters, transformationContext);
            WorkReport report = runner.run();
            if (report != null && report.getStatus() == WorkStatus.FAILED) {
                Throwable cause = report.getError();
                if (cause != null) {
                    log.error("Pipeline workflow reported FAILED: {}", describe(cause), cause);
                } else {
                    log.error("Pipeline workflow reported FAILED without an error");
                }
                errors.add(transformationError(cause != null ? describe(cause) : "Pipeline workflow reported FAILED"));
                workflowSucceeded = false;
            } else {
                workflowSucceeded = true;
            }
        } catch (IllegalStateException e) {
            log.error("Pipeline workflow failed: {}", e.getMessage(), e);
            errors.add(transformationError(e.getMessage()));
            workflowSucceeded = false;
        } catch (RuntimeException e) {
            // outside work execution (model loading, flow assembly): a failing work already arrives as IllegalStateException
            log.error("Pipeline workflow failed: {}", describe(e), e);
            errors.add(transformationError(describe(e)));
            workflowSucceeded = false;
        }

        // 4. Generator results come from the collector the workflow filled; a FAILED generator fails the run
        List<GeneratorResult> generatorResults = generatorResults(parameters);
        boolean generatorFailed = false;
        for (GeneratorResult generatorResult : generatorResults) {
            if (generatorResult.getStatus() == GeneratorStatus.FAILED) {
                generatorFailed = true;
                errors.add(PipelineError.builder()
                        .category(ErrorCategory.GENERATOR)
                        .location(generatorResult.getGeneratorName())
                        .message(generatorResult.getError() != null ? generatorResult.getError()
                                : "generator '" + generatorResult.getGeneratorName() + "' failed")
                        .build());
            }
        }

        // 5. Build result — context available via getTransformationContext() for model saving
        PipelineStatus status = workflowSucceeded && !generatorFailed ? PipelineStatus.SUCCESS : PipelineStatus.FAILED;
        return PipelineResult.builder()
                .status(status)
                .executionResults(Collections.emptyList())
                .generatorResults(generatorResults)
                .errors(errors)
                .build();
    }

    /**
     * One result per configured generator, in configuration order: the recorded one, else {@code SKIPPED} (disabled,
     * or its phase was never reached).
     */
    private List<GeneratorResult> generatorResults(PipelineParameters parameters) {
        List<GeneratorWorkConfig> configured = parameters.getGenerators();
        if (configured == null || configured.isEmpty()) {
            return Collections.emptyList();
        }
        GeneratorResults recorded = transformationContext.getByClass(GeneratorResults.class).orElse(null);
        List<GeneratorResult> results = new ArrayList<>();
        for (GeneratorWorkConfig generator : configured) {
            Optional<GeneratorResult> result = generator.isEnabled() && recorded != null
                    ? recorded.get(generator.getName()) : Optional.empty();
            results.add(result.orElseGet(() -> GeneratorResult.builder()
                    .generatorName(generator.getName())
                    .status(GeneratorStatus.SKIPPED)
                    .build()));
        }
        return results;
    }

    private static PipelineError transformationError(String message) {
        return PipelineError.builder()
                .category(ErrorCategory.TRANSFORMATION)
                .message(message)
                .build();
    }

    /** {@code IllegalStateException} (what a failing work becomes) keeps its message; any other type is named. */
    private static String describe(Throwable error) {
        return error instanceof IllegalStateException
                ? error.getMessage()
                : error.getClass().getName() + ": " + error.getMessage();
    }

    @Override
    public ExecutionResult executeStage(String stageName) {
        throw new UnsupportedOperationException("Single stage execution not supported by facade — use workflow directly");
    }

    @Override
    public void setEngine(TransformationEngine engine) {
        throw new UnsupportedOperationException("Engine is set via config, not at runtime");
    }

    @Override
    public PipelineConfig getConfig() {
        return config;
    }
}
