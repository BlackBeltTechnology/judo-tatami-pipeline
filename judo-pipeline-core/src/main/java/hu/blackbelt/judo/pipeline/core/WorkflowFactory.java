package hu.blackbelt.judo.pipeline.core;

import hu.blackbelt.judo.tatami.core.workflow.work.TransformationContext;
import hu.blackbelt.judo.tatami.workflow.pipeline.PipelineParameters;

/**
 * Factory that creates a runnable pipeline workflow from translated parameters.
 * <p>
 * In production, callers create either a {@code ZetaPipelineWorkflow} or
 * {@code EpsilonPipelineWorkflow}. In tests, this can be stubbed.
 */
@FunctionalInterface
public interface WorkflowFactory {

    /**
     * Creates a workflow runner.
     *
     * @param parameters  the translated pipeline parameters
     * @param context     the shared transformation context (populated by the workflow)
     * @return a runner whose {@code run()} executes the pipeline and returns the context
     */
    WorkflowRunner create(PipelineParameters parameters, TransformationContext context);
}
