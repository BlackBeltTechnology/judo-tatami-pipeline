package hu.blackbelt.judo.pipeline.core;

import hu.blackbelt.judo.tatami.workflow.pipeline.AbstractPipelineWorkflow;
import hu.blackbelt.judo.tatami.workflow.pipeline.ZetaPipelineWorkflow;
import hu.blackbelt.judo.tatami.workflow.pipeline.EpsilonPipelineWorkflow;
import hu.blackbelt.judo.tatami.workflow.pipeline.PipelineParameters;
import hu.blackbelt.judo.tatami.core.workflow.work.TransformationContext;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Verifies that judo-pipeline-core can import all required workflow pipeline classes.
 */
class ImportVerificationTest {

    @Test
    void shouldBeAbleToReferenceWorkflowClasses() {
        // Verify classes are accessible (compile-time check, runtime assertion)
        assertThat(AbstractPipelineWorkflow.class).isNotNull();
        assertThat(ZetaPipelineWorkflow.class).isNotNull();
        assertThat(EpsilonPipelineWorkflow.class).isNotNull();
        assertThat(PipelineParameters.class).isNotNull();
        assertThat(TransformationContext.class).isNotNull();
    }
}
