package hu.blackbelt.judo.pipeline.core;

import hu.blackbelt.judo.pipeline.*;
import hu.blackbelt.judo.tatami.core.workflow.work.TransformationContext;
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

        // 2. Create shared transformation context and workflow
        this.transformationContext = new TransformationContext(null);
        WorkflowRunner runner = workflowFactory.create(parameters, transformationContext);

        // 3. Run workflow (generators are Work classes inside the workflow)
        List<PipelineError> errors = new ArrayList<>();
        boolean workflowSucceeded;
        try {
            runner.run();
            workflowSucceeded = true;
        } catch (IllegalStateException e) {
            log.error("Pipeline workflow failed: {}", e.getMessage(), e);
            errors.add(PipelineError.builder()
                    .category(ErrorCategory.TRANSFORMATION)
                    .message(e.getMessage())
                    .build());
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
