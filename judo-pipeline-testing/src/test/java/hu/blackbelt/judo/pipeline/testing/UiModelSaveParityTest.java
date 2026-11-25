package hu.blackbelt.judo.pipeline.testing;

import hu.blackbelt.judo.meta.esm.runtime.EsmModel;
import hu.blackbelt.judo.meta.ui.runtime.UiModel;
import hu.blackbelt.judo.tatami.core.workflow.work.TransformationContext;
import hu.blackbelt.judo.tatami.core.workflow.work.WorkStatus;
import hu.blackbelt.judo.tatami.workflow.DefaultWorkflowSave;
import hu.blackbelt.judo.tatami.workflow.pipeline.EpsilonPipelineWorkflow;
import hu.blackbelt.judo.tatami.workflow.pipeline.PipelineParameters;
import hu.blackbelt.judo.tatami.workflow.pipeline.ZetaPipelineWorkflow;
import hu.blackbelt.model.northwind.esm.NorthwindEsmModel;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The ETL engine (Epsilon workflow, ETL aggregate on the test classpath) leaves a UI model in the context, and
 * {@code DefaultWorkflowSave.saveModels} saves it under the same names as for the Zeta engine.
 * See change: yaml-pipeline-output-parity (TP-13).
 */
@DisplayName("UI model save: ETL engine")
class UiModelSaveParityTest {

    @TempDir
    Path tempDir;

    /** Only esm2ui runs: the UI model is what is under test. */
    private static PipelineParameters parameters() {
        return PipelineParameters.pipelineParameters()
                .dialect("hsqldb")
                .modelVersion("1.2.3")
                .ignoreEsm2Psm(true)
                .ignorePsm2Asm(true)
                .ignorePsm2Measure(true)
                .ignoreAsm2Rdbms(true)
                .ignoreAsm2Keycloak(true)
                .ignoreRdbms2Liquibase(true)
                .ignoreAsm2Expression(true)
                .ignoreAsm2Query(true)
                .ignoreAsm2Script(true)
                .ignoreScript2Operation(true)
                .ignoreEsm2Ui(false)
                .runInParallel(false)
                .build();
    }

    private File save(TransformationContext context, String dirName) throws Exception {
        File dir = Files.createDirectories(tempDir.resolve(dirName)).toFile();
        DefaultWorkflowSave.saveModels(false, context, dir, List.of("hsqldb"));
        return dir;
    }

    @Test
    @DisplayName("TP-13 the Epsilon workflow with esm2ui enabled saves -ui.model and -ui.json, named as with the Zeta engine")
    void etlEngineSavesUiModel() throws Exception {
        TransformationContext etlContext = new TransformationContext(null);
        assertThat(new EpsilonPipelineWorkflow(parameters(), NorthwindEsmModel.fullDemo(), etlContext).startPipeline().getStatus())
                .isEqualTo(WorkStatus.COMPLETED);
        TransformationContext zetaContext = new TransformationContext(null);
        assertThat(new ZetaPipelineWorkflow(parameters(), NorthwindEsmModel.fullDemo(), zetaContext).startPipeline().getStatus())
                .isEqualTo(WorkStatus.COMPLETED);

        assertThat(etlContext.getByClass(EsmModel.class)).isPresent();
        assertThat(etlContext.getByClass(UiModel.class)).isPresent();
        String name = etlContext.getModelName();
        assertThat(name).isEqualTo(zetaContext.getModelName());

        File etlDir = save(etlContext, "etl");
        File zetaDir = save(zetaContext, "zeta");

        assertThat(new File(etlDir, name + "-ui.model")).isFile().isNotEmpty();
        assertThat(new File(etlDir, name + "-ui.json")).isFile().isNotEmpty();
        assertThat(etlDir.list()).containsExactlyInAnyOrder(zetaDir.list());
    }
}
