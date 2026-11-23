package hu.blackbelt.judo.pipeline.core;

import hu.blackbelt.judo.meta.esm.runtime.EsmModel;
import hu.blackbelt.judo.pipeline.*;
import hu.blackbelt.judo.tatami.core.workflow.work.DefaultWorkReport;
import hu.blackbelt.judo.tatami.core.workflow.work.TransformationContext;
import hu.blackbelt.judo.tatami.core.workflow.work.WorkStatus;
import hu.blackbelt.judo.tatami.workflow.DefaultWorkflowSave;
import hu.blackbelt.model.northwind.esm.NorthwindEsmModel;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.assertj.core.api.Assertions.*;

@DisplayName("PipelineFacade Tests")
class PipelineFacadeTest {

    private PipelineConfig defaultConfig;

    @BeforeEach
    void setUp() {
        defaultConfig = PipelineConfig.builder()
                .engine(TransformationEngine.ZETA)
                .parallel(false)
                .stages(List.of(
                        StageConfig.builder().stage(PipelineStage.ESM2PSM).enabled(true).build()
                ))
                .build();
    }

    // =========================================================================
    // Factory method creates and runs workflow
    // =========================================================================

    @Test
    @DisplayName("withEsm creates facade that delegates to workflow")
    void withEsmCreatesAndRunsWorkflow() {
        List<String> events = new ArrayList<>();
        WorkflowFactory factory = (params, context) -> {
            events.add("workflow-created");
            return () -> {
                events.add("pipeline-started");
                return null;
            };
        };

        PipelineFacade facade = PipelineFacade.withEsm(defaultConfig, factory);
        PipelineResult result = facade.execute();

        assertThat(events).containsExactly("workflow-created", "pipeline-started");
        assertThat(result.getStatus()).isEqualTo(PipelineStatus.SUCCESS);
    }

    @Test
    @DisplayName("ETL engine config creates facade")
    void etlEngineConfig() {
        PipelineConfig etlConfig = PipelineConfig.builder()
                .engine(TransformationEngine.ETL)
                .stages(List.of(StageConfig.builder().stage(PipelineStage.ESM2PSM).enabled(true).build()))
                .build();

        List<String> events = new ArrayList<>();
        WorkflowFactory factory = (params, context) -> {
            events.add("etl-workflow-created");
            return () -> { events.add("pipeline-started"); return null; };
        };

        PipelineFacade facade = PipelineFacade.withEsm(etlConfig, factory);
        PipelineResult result = facade.execute();

        assertThat(events).containsExactly("etl-workflow-created", "pipeline-started");
        assertThat(result.getStatus()).isEqualTo(PipelineStatus.SUCCESS);
    }

    // =========================================================================
    // Null validation
    // =========================================================================

    @Test
    @DisplayName("null workflow factory throws IllegalArgumentException")
    void nullFactoryThrows() {
        assertThatThrownBy(() -> PipelineFacade.withEsm(defaultConfig, null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("factory");
    }

    @Test
    @DisplayName("null config throws IllegalArgumentException")
    void nullConfigThrows() {
        WorkflowFactory factory = (params, context) -> () -> null;
        assertThatThrownBy(() -> PipelineFacade.withEsm(null, factory))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("config");
    }

    // =========================================================================
    // Workflow failure handling
    // =========================================================================

    @Test
    @DisplayName("workflow failure returns FAILED result with error")
    void workflowFailureReturnsFailed() {
        WorkflowFactory factory = (params, context) -> () -> {
            throw new IllegalStateException("Transformation failed");
        };

        PipelineFacade facade = PipelineFacade.withEsm(defaultConfig, factory);
        PipelineResult result = facade.execute();

        assertThat(result.getStatus()).isEqualTo(PipelineStatus.FAILED);
        assertThat(result.getErrors()).hasSize(1);
        assertThat(result.getErrors().get(0).getMessage()).contains("Transformation failed");
        assertThat(result.getErrors().get(0).getCategory()).isEqualTo(ErrorCategory.TRANSFORMATION);
    }

    // =========================================================================
    // TransformationContext exposure
    // =========================================================================

    @Test
    @DisplayName("getTransformationContext() returns non-null after successful execution")
    void contextAvailableAfterSuccess() {
        WorkflowFactory factory = (params, context) -> () -> null;

        PipelineFacade facade = PipelineFacade.withEsm(defaultConfig, factory);
        facade.execute();

        assertThat(facade.getTransformationContext()).isNotNull();
        assertThat(facade.getTransformationContext()).isInstanceOf(TransformationContext.class);
    }

    @Test
    @DisplayName("getTransformationContext() returns context after failed execution")
    void contextAvailableAfterFailure() {
        WorkflowFactory factory = (params, context) -> () -> {
            throw new IllegalStateException("Pipeline failed");
        };

        PipelineFacade facade = PipelineFacade.withEsm(defaultConfig, factory);
        facade.execute();

        assertThat(facade.getTransformationContext()).isNotNull();
    }

    @Test
    @DisplayName("getTransformationContext() returns null before execute()")
    void contextNullBeforeExecute() {
        WorkflowFactory factory = (params, context) -> () -> null;
        PipelineFacade facade = PipelineFacade.withEsm(defaultConfig, factory);

        assertThat(facade.getTransformationContext()).isNull();
    }

    // =========================================================================
    // Every failure ends as FAILED (yaml-pipeline-adoption-blockers D4)
    // =========================================================================

    @TempDir
    Path tempDir;

    @Test
    @DisplayName("TP-20 a failing run keeps the context it filled, and the save writes the ESM model")
    void saveOnFailureWritesEsm() throws Exception {
        EsmModel northwind = NorthwindEsmModel.fullDemo();
        WorkflowFactory factory = (params, context) -> () -> {
            context.put(northwind);
            context.setModelName("northwind");
            throw new IllegalStateException("Transformation failed");
        };

        PipelineFacade facade = PipelineFacade.withEsm(defaultConfig, factory);
        PipelineResult result = facade.execute();
        DefaultWorkflowSave.saveModels(false, facade.getTransformationContext(), tempDir.toFile(), List.of("hsqldb"));

        assertThat(result.getStatus()).isEqualTo(PipelineStatus.FAILED);
        assertThat(new File(tempDir.toFile(), "northwind-esm.model")).isFile();
    }

    @Test
    @DisplayName("TP-21 (a) a non-IllegalStateException is a FAILED TRANSFORMATION result naming the exception class, nothing escapes")
    void runtimeExceptionBecomesFailed() {
        WorkflowFactory factory = (params, context) -> () -> {
            context.put("partial", "model");
            throw new NullPointerException("boom");
        };

        PipelineFacade facade = PipelineFacade.withEsm(defaultConfig, factory);
        PipelineResult result = facade.execute();

        assertThat(result.getStatus()).isEqualTo(PipelineStatus.FAILED);
        assertThat(result.getErrors()).hasSize(1);
        assertThat(result.getErrors().get(0).getCategory()).isEqualTo(ErrorCategory.TRANSFORMATION);
        assertThat(result.getErrors().get(0).getMessage()).startsWith("java.lang.NullPointerException").contains("boom");
        assertThat(facade.getTransformationContext().get("partial")).contains("model");
    }

    @Test
    @DisplayName("TP-21 (b) a returned FAILED report is a FAILED TRANSFORMATION result carrying the report's error")
    void failedReportBecomesFailed() {
        WorkflowFactory factory = (params, context) -> () -> {
            context.put("partial", "model");
            return new DefaultWorkReport(WorkStatus.FAILED, new IllegalArgumentException("bad stage"));
        };

        PipelineFacade facade = PipelineFacade.withEsm(defaultConfig, factory);
        PipelineResult result = facade.execute();

        assertThat(result.getStatus()).isEqualTo(PipelineStatus.FAILED);
        assertThat(result.getErrors()).hasSize(1);
        assertThat(result.getErrors().get(0).getCategory()).isEqualTo(ErrorCategory.TRANSFORMATION);
        assertThat(result.getErrors().get(0).getMessage()).contains("bad stage");
        assertThat(facade.getTransformationContext().get("partial")).contains("model");
    }

    @Test
    @DisplayName("a FAILED report without an error is still FAILED; a COMPLETED report is SUCCESS")
    void reportStatusDecidesTheResult() {
        PipelineResult failed = PipelineFacade.withEsm(defaultConfig,
                (params, context) -> () -> new DefaultWorkReport(WorkStatus.FAILED)).execute();
        PipelineResult completed = PipelineFacade.withEsm(defaultConfig,
                (params, context) -> () -> new DefaultWorkReport(WorkStatus.COMPLETED)).execute();

        assertThat(failed.getStatus()).isEqualTo(PipelineStatus.FAILED);
        assertThat(failed.getErrors()).hasSize(1);
        assertThat(completed.getStatus()).isEqualTo(PipelineStatus.SUCCESS);
    }
}
