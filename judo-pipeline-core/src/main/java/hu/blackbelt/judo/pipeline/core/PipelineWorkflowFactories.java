package hu.blackbelt.judo.pipeline.core;

import hu.blackbelt.judo.meta.esm.runtime.EsmModel;
import hu.blackbelt.judo.pipeline.TransformationEngine;
import hu.blackbelt.judo.tatami.workflow.pipeline.EpsilonPipelineWorkflow;
import hu.blackbelt.judo.tatami.workflow.pipeline.ZetaPipelineWorkflow;

import java.util.Objects;

/**
 * The production {@link WorkflowFactory} implementations.
 * <p>
 * The factories pass the context they are given into the workflow, so the {@link PipelineFacade}'s context is the
 * one the pipeline fills. A caller that must prepare the context before the run (e.g. register a resolver) wraps the
 * factory: put the object into {@code context}, then delegate to {@link #forEngine}'s factory.
 */
public final class PipelineWorkflowFactories {

    private PipelineWorkflowFactories() {
    }

    /**
     * Factory of the Zeta ({@link TransformationEngine#ZETA}) or Epsilon ({@link TransformationEngine#ETL}) pipeline
     * workflow over an ESM model. The workflow loads the model into, and works on, the context passed to
     * {@link WorkflowFactory#create}.
     *
     * @param engine   the transformation engine
     * @param esmModel the ESM model to run the pipeline on
     * @return the factory
     * @throws NullPointerException if {@code engine} or {@code esmModel} is null
     */
    public static WorkflowFactory forEngine(TransformationEngine engine, EsmModel esmModel) {
        Objects.requireNonNull(engine, "engine");
        Objects.requireNonNull(esmModel, "esmModel");
        return (parameters, context) -> {
            if (engine == TransformationEngine.ETL) {
                EpsilonPipelineWorkflow workflow = new EpsilonPipelineWorkflow(parameters, esmModel, context);
                return workflow::startPipeline;
            }
            ZetaPipelineWorkflow workflow = new ZetaPipelineWorkflow(parameters, esmModel, context);
            return workflow::startPipeline;
        };
    }
}
