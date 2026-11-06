package hu.blackbelt.judo.pipeline.core;

import hu.blackbelt.judo.tatami.core.workflow.work.WorkReport;

/**
 * Abstraction over the workflow's execution entry point.
 * <p>
 * Wraps {@code AbstractPipelineWorkflow.startPipeline()} so the facade
 * can be tested without real transformation dependencies.
 */
@FunctionalInterface
public interface WorkflowRunner {

    /**
     * Starts the pipeline workflow.
     *
     * @return the work report (may be null for successful runs in some cases)
     * @throws IllegalStateException if the pipeline fails
     */
    WorkReport run();
}
