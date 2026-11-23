package hu.blackbelt.judo.pipeline.core;

import hu.blackbelt.judo.pipeline.*;
import hu.blackbelt.judo.tatami.core.workflow.work.TransformationContext;
import hu.blackbelt.judo.tatami.core.workflow.work.WorkReport;
import hu.blackbelt.judo.tatami.core.workflow.work.WorkStatus;
import hu.blackbelt.judo.tatami.workflow.pipeline.PipelineParameters;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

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
 * Generators run as Work classes inside the workflow pipeline, not as a post-pipeline step.
 * After execution, the caller can access {@link #getTransformationContext()} for model saving.
 */
@Slf4j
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

        // 3. Run workflow (generators are Work classes inside the workflow). Every failure — an exception of any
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

        // 4. Build result — context available via getTransformationContext() for model saving
        PipelineStatus status = workflowSucceeded ? PipelineStatus.SUCCESS : PipelineStatus.FAILED;
        return PipelineResult.builder()
                .status(status)
                .executionResults(Collections.emptyList())
                .generatorResults(Collections.emptyList())
                .errors(errors)
                .build();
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
