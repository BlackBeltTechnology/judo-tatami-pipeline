package hu.blackbelt.judo.tatami.workflow;

import hu.blackbelt.judo.meta.asm.runtime.AsmModel;
import hu.blackbelt.judo.meta.esm.runtime.EsmModel;
import hu.blackbelt.judo.meta.psm.runtime.PsmModel;
import hu.blackbelt.judo.meta.query.runtime.QueryModel;
import hu.blackbelt.judo.pipeline.ExecutionResult;
import hu.blackbelt.judo.pipeline.PipelineStage;
import hu.blackbelt.judo.pipeline.PipelineStatus;
import hu.blackbelt.judo.pipeline.StageConfig;
import hu.blackbelt.judo.tatami.core.workflow.work.TransformationContext;
import hu.blackbelt.judo.tatami.workflow.pipeline.PipelineParameters;
import hu.blackbelt.judo.tatami.workflow.pipeline.ZetaPipelineWorkflow;
import hu.blackbelt.model.northwind.esm.NorthwindEsmModel;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * TP-50: the single-stage ETL adapter runs one stage only, so the query stage is ignored whatever stage it targets.
 */
@DisplayName("EtlTransformationAdapter single-stage runs ignore the query stage")
class EtlSingleStageQueryTest {

    @Test
    @DisplayName("TP-50 targeting PSM2ASM sets ignoreAsm2Query and puts no QueryModel into the context")
    void psm2asmRunIgnoresTheQueryStage() throws Exception {
        // the PSM of the Northwind ESM, from a Zeta run that stops after esm2psm
        EsmModel esm = NorthwindEsmModel.fullDemo();
        ZetaPipelineWorkflow esm2psm = new ZetaPipelineWorkflow(PipelineParameters.pipelineParameters()
                .dialect("hsqldb").validateModels(false)
                .ignorePsm2Asm(true).ignorePsm2Measure(true).ignoreAsm2Expression(true).ignoreAsm2Query(true)
                .ignoreAsm2Script(true).ignoreAsm2Keycloak(true).ignoreAsm2Rdbms(true)
                .ignoreRdbms2Liquibase(true).ignoreScript2Operation(true).ignoreEsm2Ui(true)
                .build(), esm);
        esm2psm.startPipeline();
        PsmModel psm = esm2psm.getTransformationContext().getByClass(PsmModel.class).orElseThrow();

        EtlTransformationAdapter adapter = new EtlTransformationAdapter(psm);
        ExecutionResult result = adapter.execute(PipelineStage.PSM2ASM,
                StageConfig.builder().stage(PipelineStage.PSM2ASM).enabled(true).build());

        assertThat(result.getStatus()).as(String.valueOf(result.getErrors())).isEqualTo(PipelineStatus.SUCCESS);
        AbstractTatamiPipelineWorkflow workflow = adapter.getLastEsmWorkflow();
        assertThat(workflow).isNotNull();
        assertThat(workflow.getParameters().getIgnoreAsm2Query()).isTrue();
        TransformationContext context = workflow.getTransformationContext();
        assertThat(context.getByClass(AsmModel.class)).as("the targeted stage ran").isPresent();
        assertThat(context.getByClass(QueryModel.class)).isEmpty();
    }

    @Test
    @DisplayName("TP-50 the ETL adapter does not support the ASM2QUERY stage: only the workflow orchestrates it")
    void adapterDoesNotSupportTheQueryStage() {
        assertThat(new EtlTransformationAdapter((EsmModel) null).supports(PipelineStage.ASM2QUERY)).isFalse();
    }
}
